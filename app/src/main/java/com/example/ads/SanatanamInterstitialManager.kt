package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import com.example.util.NetworkBandwidthHelper
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

data class InterstitialStatus(
    val isReady: Boolean = false,
    val isLoading: Boolean = false,
    val isShowing: Boolean = false,
    val lastErrorMessage: String? = null,
    val voluntaryShownCount: Int = 0
)

/**
 * Brand-new Interstitial Ad Manager for Shri Sanatanam.
 *
 * Two clear modes:
 * 1) showOnNaturalTransition() -> Safe policy-compliant 5-minute grace + 5-minute cooldown
 *    for normal app screen transitions (never blocks back, exit, reading, login, or payments).
 * 2) showVoluntaryInAdCenter() -> ZERO waiting lock! Used ONLY when the user explicitly
 *    clicks "पूर्ण-स्क्रीन विज्ञापन देखें" inside Ad Center, and immediately preloads the next ad.
 */
object SanatanamInterstitialManager {
    private const val TAG = "SanatanamInterstitial"
    private const val MAX_RETRY_DELAY_MS = 90_000L
    private const val BASE_RETRY_DELAY_MS = 30_000L

    private val mainHandler = Handler(Looper.getMainLooper())
    private val isLoadingFlag = AtomicBoolean(false)
    private val isShowingFlag = AtomicBoolean(false)

    private var interstitialAd: InterstitialAd? = null
    private var appSessionStartElapsedMs: Long = SystemClock.elapsedRealtime()
    private var lastShownElapsedMs: Long = 0L
    private var retryAttempt = 0
    private var appContextRef: Context? = null

    private val _status = MutableStateFlow(InterstitialStatus())
    val status: StateFlow<InterstitialStatus> = _status.asStateFlow()

    fun isShowing(): Boolean = isShowingFlag.get()

    fun onActivityStarted(context: Context) {
        appContextRef = context.applicationContext
        if (interstitialAd == null) {
            preload(context.applicationContext)
        }
    }

    fun preload(context: Context, forceReload: Boolean = false) {
        val appContext = context.applicationContext
        appContextRef = appContext
        if (forceReload) {
            retryAttempt = 0
        }
        if (!forceReload && !NetworkBandwidthHelper.shouldPreloadBackgroundAds(appContext)) return
        if (forceReload && isLoadingFlag.get()) return
        if (!forceReload && (interstitialAd != null || isLoadingFlag.get())) return

        SanatanamAdSdk.initializeOnce(appContext) {
            if (!isLoadingFlag.compareAndSet(false, true)) return@initializeOnce
            _status.update { it.copy(isLoading = true, lastErrorMessage = null) }

            mainHandler.post {
                try {
                    InterstitialAd.load(
                        appContext,
                        SanatanamAdConfig.INTERSTITIAL_AD_UNIT_ID,
                        SanatanamAdSdk.buildAdRequest(),
                        object : InterstitialAdLoadCallback() {
                            override fun onAdLoaded(ad: InterstitialAd) {
                                isLoadingFlag.set(false)
                                retryAttempt = 0
                                interstitialAd = ad
                                _status.update {
                                    it.copy(
                                        isReady = true,
                                        isLoading = false,
                                        lastErrorMessage = null
                                    )
                                }
                                Log.d(TAG, "Interstitial preloaded and ready")
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                isLoadingFlag.set(false)
                                interstitialAd = null
                                Log.w(
                                    TAG,
                                    "Interstitial failed to load (${SanatanamAdConfig.INTERSTITIAL_AD_UNIT_ID}): code=${error.code}, domain=${error.domain}, message=${error.message}"
                                )
                                _status.update {
                                    it.copy(
                                        isReady = false,
                                        isLoading = false,
                                        lastErrorMessage = error.message
                                    )
                                }
                                scheduleRetryPreload(appContext)
                            }
                        }
                    )
                } catch (t: Throwable) {
                    isLoadingFlag.set(false)
                    Log.e(TAG, "Interstitial load exception: ${t.message}", t)
                    _status.update {
                        it.copy(isReady = false, isLoading = false, lastErrorMessage = t.message)
                    }
                    scheduleRetryPreload(appContext)
                }
            }
        }
    }

    internal fun shouldAllowAutoShow(
        nowElapsedMs: Long,
        sessionStartElapsedMs: Long,
        lastShownElapsedMs: Long,
        initialGraceMs: Long = SanatanamAdConfig.NAV_INTERSTITIAL_INITIAL_GRACE_MS,
        cooldownMs: Long = SanatanamAdConfig.NAV_INTERSTITIAL_COOLDOWN_MS
    ): Boolean {
        val elapsedSinceStart = nowElapsedMs - sessionStartElapsedMs
        val elapsedSinceLast = if (lastShownElapsedMs == 0L) Long.MAX_VALUE else nowElapsedMs - lastShownElapsedMs
        return elapsedSinceStart >= initialGraceMs && elapsedSinceLast >= cooldownMs
    }

    /**
     * Used during natural navigation transitions outside Ad Center.
     * Never delays or blocks navigation if no ad is ready or 5-minute cooldown is active.
     */
    fun showOnNaturalTransition(
        activity: Activity?,
        source: InterstitialTransitionSource,
        onContinue: () -> Unit
    ) {
        val now = SystemClock.elapsedRealtime()
        val ad = interstitialAd

        val canShow = activity != null &&
            !activity.isFinishing &&
            !activity.isDestroyed &&
            ad != null &&
            !isShowingFlag.get() &&
            shouldAllowAutoShow(
                nowElapsedMs = now,
                sessionStartElapsedMs = appSessionStartElapsedMs,
                lastShownElapsedMs = lastShownElapsedMs
            )

        if (!canShow) {
            appContextRef?.let { preload(it) }
            onContinue()
            return
        }

        presentAd(
            activity = activity,
            ad = ad,
            isVoluntaryAdCenter = false,
            onFinished = onContinue
        )
    }

    /**
     * Explicit user-triggered fullscreen ad inside Ad Center.
     * NO 5-minute lock — shows immediately when loaded, and immediately reloads the next ad.
     */
    fun showVoluntaryInAdCenter(
        activity: Activity?,
        onUnavailable: () -> Unit = {},
        onFinished: () -> Unit = {}
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            return
        }
        val ad = interstitialAd
        if (ad == null || isShowingFlag.get()) {
            preload(activity.applicationContext, forceReload = true)
            onUnavailable()
            return
        }
        presentAd(
            activity = activity,
            ad = ad,
            isVoluntaryAdCenter = true,
            onFinished = onFinished
        )
    }

    private fun presentAd(
        activity: Activity,
        ad: InterstitialAd,
        isVoluntaryAdCenter: Boolean,
        onFinished: () -> Unit
    ) {
        if (!isShowingFlag.compareAndSet(false, true)) {
            onFinished()
            return
        }
        interstitialAd = null
        _status.update { it.copy(isReady = false, isShowing = true) }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                lastShownElapsedMs = SystemClock.elapsedRealtime()
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFlag.set(false)
                _status.update {
                    it.copy(
                        isShowing = false,
                        isReady = false,
                        voluntaryShownCount = if (isVoluntaryAdCenter) it.voluntaryShownCount + 1 else it.voluntaryShownCount
                    )
                }
                preload(activity.applicationContext)
                onFinished()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                isShowingFlag.set(false)
                Log.w(TAG, "Interstitial failed to show: code=${error.code}, message=${error.message}")
                _status.update {
                    it.copy(
                        isShowing = false,
                        isReady = false,
                        lastErrorMessage = error.message
                    )
                }
                preload(activity.applicationContext)
                onFinished()
            }
        }

        try {
            ad.show(activity)
        } catch (t: Throwable) {
            isShowingFlag.set(false)
            _status.update { it.copy(isShowing = false, isReady = false, lastErrorMessage = t.message) }
            preload(activity.applicationContext)
            onFinished()
        }
    }

    private fun scheduleRetryPreload(context: Context) {
        val maxRetries = NetworkBandwidthHelper.maxAdRetryAttempts(context)
        if (retryAttempt >= maxRetries) {
            Log.d(TAG, "Interstitial retry cap reached ($retryAttempt/$maxRetries); pausing background retries to save data")
            return
        }
        val delayMs = (BASE_RETRY_DELAY_MS * (1 shl retryAttempt.coerceAtMost(2))).coerceAtMost(MAX_RETRY_DELAY_MS)
        retryAttempt++
        mainHandler.postDelayed({
            if (interstitialAd == null && !isLoadingFlag.get() && NetworkBandwidthHelper.shouldPreloadBackgroundAds(context)) {
                preload(context)
            }
        }, delayMs)
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        interstitialAd = null
        isLoadingFlag.set(false)
        isShowingFlag.set(false)
        _status.update { it.copy(isReady = false, isLoading = false, isShowing = false) }
    }
}
