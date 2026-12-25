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
import com.google.android.gms.ads.appopen.AppOpenAd
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean

data class AppOpenAdStatus(
    val isReady: Boolean = false,
    val isLoading: Boolean = false,
    val isShowing: Boolean = false,
    val lastErrorMessage: String? = null
)

/**
 * Official Google AdMob App Open Ad Manager for com.shrisanatanam.app.
 * Unit ID: ca-app-pub-5402925418465544/5127758346
 *
 * Follows Google AdMob best practices:
 * - Expires cached ads after 4 hours.
 * - Never overlaps with Interstitial ads.
 * - Enforces a safe 5-minute cooldown between automatic foreground displays.
 * - Skips sensitive screens (login, registration, edit profile, delete account, wallet).
 */
object SanatanamAppOpenManager {
    private const val TAG = "SanatanamAppOpen"
    private const val MAX_RETRY_DELAY_MS = 90_000L
    private const val BASE_RETRY_DELAY_MS = 30_000L

    private val mainHandler = Handler(Looper.getMainLooper())
    private val isLoadingFlag = AtomicBoolean(false)
    private val isShowingFlag = AtomicBoolean(false)

    private var appOpenAd: AppOpenAd? = null
    private var loadTimeMs: Long = 0L
    private var lastShownElapsedMs: Long = 0L
    private var retryAttempt = 0
    private var currentScreenAllowed: Boolean = true
    private var hasCompletedInitialLaunch: Boolean = false

    private val _status = MutableStateFlow(AppOpenAdStatus())
    val status: StateFlow<AppOpenAdStatus> = _status.asStateFlow()

    fun setCurrentScreenAllowed(allowed: Boolean) {
        currentScreenAllowed = allowed
    }

    fun isAdAvailable(): Boolean {
        return appOpenAd != null && isWithinExpiryWindow(
            loadTimeMs = loadTimeMs,
            nowMs = System.currentTimeMillis(),
            maxHours = SanatanamAdConfig.APP_OPEN_EXPIRY_HOURS
        )
    }

    internal fun isWithinExpiryWindow(loadTimeMs: Long, nowMs: Long, maxHours: Long): Boolean {
        if (loadTimeMs <= 0L || nowMs < loadTimeMs) return false
        val numMilliSecondsPerHour = 3_600_000L
        return (nowMs - loadTimeMs) < (numMilliSecondsPerHour * maxHours)
    }

    fun preload(context: Context, forceReload: Boolean = false) {
        val adUnitId = SanatanamAdConfig.APP_OPEN_AD_UNIT_ID
        if (adUnitId.isBlank()) return
        val appContext = context.applicationContext
        if (forceReload) {
            retryAttempt = 0
        }
        if (!forceReload && !NetworkBandwidthHelper.shouldPreloadBackgroundAds(appContext)) return
        if (forceReload && isLoadingFlag.get()) return
        if (!forceReload && (isAdAvailable() || isLoadingFlag.get())) return

        SanatanamAdSdk.initializeOnce(appContext) {
            if (!isLoadingFlag.compareAndSet(false, true)) return@initializeOnce
            _status.update { it.copy(isLoading = true, lastErrorMessage = null) }

            mainHandler.post {
                try {
                    AppOpenAd.load(
                        appContext,
                        adUnitId,
                        SanatanamAdSdk.buildAdRequest(),
                        object : AppOpenAd.AppOpenAdLoadCallback() {
                            override fun onAdLoaded(ad: AppOpenAd) {
                                isLoadingFlag.set(false)
                                retryAttempt = 0
                                appOpenAd = ad
                                loadTimeMs = System.currentTimeMillis()
                                _status.update {
                                    it.copy(
                                        isReady = true,
                                        isLoading = false,
                                        lastErrorMessage = null
                                    )
                                }
                                Log.d(TAG, "App Open ad loaded ($adUnitId)")
                            }

                            override fun onAdFailedToLoad(error: LoadAdError) {
                                isLoadingFlag.set(false)
                                appOpenAd = null
                                loadTimeMs = 0L
                                Log.w(
                                    TAG,
                                    "App Open failed to load ($adUnitId): code=${error.code}, domain=${error.domain}, message=${error.message}"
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
                    Log.e(TAG, "App Open load exception: ${t.message}", t)
                    _status.update {
                        it.copy(isReady = false, isLoading = false, lastErrorMessage = t.message)
                    }
                    scheduleRetryPreload(appContext)
                }
            }
        }
    }

    /**
     * Call from MainActivity.onStart(). Preloads on cold start and displays safely on warm resumes
     * when on an eligible screen and cooldown has elapsed.
     */
    fun onActivityStarted(activity: Activity) {
        val appContext = activity.applicationContext
        if (!hasCompletedInitialLaunch) {
            hasCompletedInitialLaunch = true
            preload(appContext)
            return
        }
        showAdIfAvailable(activity, respectCooldown = true)
    }

    fun showAdIfAvailable(
        activity: Activity?,
        respectCooldown: Boolean = true,
        onUnavailable: () -> Unit = {},
        onComplete: () -> Unit = {}
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onUnavailable()
            onComplete()
            return
        }
        if (isShowingFlag.get() || SanatanamInterstitialManager.isShowing()) {
            onComplete()
            return
        }
        if (respectCooldown && !currentScreenAllowed) {
            preload(activity.applicationContext)
            onComplete()
            return
        }

        val nowElapsed = SystemClock.elapsedRealtime()
        val elapsedSinceLast = if (lastShownElapsedMs == 0L) Long.MAX_VALUE else nowElapsed - lastShownElapsedMs
        if (respectCooldown && elapsedSinceLast < SanatanamAdConfig.APP_OPEN_COOLDOWN_MS) {
            preload(activity.applicationContext)
            onComplete()
            return
        }

        if (!isAdAvailable()) {
            appOpenAd = null
            loadTimeMs = 0L
            _status.update { it.copy(isReady = false) }
            preload(activity.applicationContext)
            onUnavailable()
            onComplete()
            return
        }

        val ad = appOpenAd ?: run {
            onUnavailable()
            onComplete()
            return
        }

        if (!isShowingFlag.compareAndSet(false, true)) {
            onComplete()
            return
        }
        appOpenAd = null
        loadTimeMs = 0L
        _status.update { it.copy(isReady = false, isShowing = true) }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                lastShownElapsedMs = SystemClock.elapsedRealtime()
            }

            override fun onAdDismissedFullScreenContent() {
                isShowingFlag.set(false)
                _status.update { it.copy(isShowing = false, isReady = false) }
                preload(activity.applicationContext)
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                isShowingFlag.set(false)
                Log.w(TAG, "App Open failed to show: code=${error.code}, message=${error.message}")
                _status.update {
                    it.copy(
                        isShowing = false,
                        isReady = false,
                        lastErrorMessage = error.message
                    )
                }
                preload(activity.applicationContext)
                onComplete()
            }
        }

        try {
            ad.show(activity)
        } catch (t: Throwable) {
            isShowingFlag.set(false)
            Log.e(TAG, "App Open show exception: ${t.message}", t)
            _status.update { it.copy(isShowing = false, isReady = false, lastErrorMessage = t.message) }
            preload(activity.applicationContext)
            onComplete()
        }
    }

    private fun scheduleRetryPreload(context: Context) {
        val maxRetries = NetworkBandwidthHelper.maxAdRetryAttempts(context)
        if (retryAttempt >= maxRetries) {
            Log.d(TAG, "App Open retry cap reached ($retryAttempt/$maxRetries); pausing background retries to save data")
            return
        }
        val delayMs = (BASE_RETRY_DELAY_MS * (1 shl retryAttempt.coerceAtMost(2))).coerceAtMost(MAX_RETRY_DELAY_MS)
        retryAttempt++
        mainHandler.postDelayed({
            if (!isAdAvailable() && !isLoadingFlag.get() && NetworkBandwidthHelper.shouldPreloadBackgroundAds(context)) {
                preload(context)
            }
        }, delayMs)
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        appOpenAd = null
        loadTimeMs = 0L
        isLoadingFlag.set(false)
        isShowingFlag.set(false)
        _status.update { it.copy(isReady = false, isLoading = false, isShowing = false) }
    }
}
