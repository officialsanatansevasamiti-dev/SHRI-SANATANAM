package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import java.lang.ref.WeakReference
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Centralized, lifecycle-safe, time-based Google AdMob Interstitial Ad manager.
 *
 * Strictly independent from Native Ads and Banner Ads.
 *
 * Guarantees:
 * - Uses official Production Interstitial ID (`ca-app-pub-5402925418465544/8331636647`)
 *   in release builds and Google's Official Test ID in debug/test builds.
 * - Requires 5 minutes cumulative foreground app engagement before the first eligible ad.
 * - Enforces a minimum 5-minute cooldown after every dismissed ad (persisted across process
 *   restarts via lightweight SharedPreferences).
 * - Never triggers automatically on a timer — only during explicit, natural forward navigation
 *   transitions when both time eligibility and transition eligibility are satisfied.
 * - Never interrupts reading, video/audio playback, login, registration, forms, payment/wallet,
 *   back-button presses, or app exit.
 * - Never blocks navigation if no ad is loaded; never duplicates loads or impressions.
 * - Cleans up Activity references & callbacks properly to prevent memory leaks.
 */
object AdMobInterstitialManager {

    private const val PREFS_NAME = "sanatanam_interstitial_prefs"
    private const val KEY_LAST_DISMISSED_WALL_MS = "last_dismissed_wall_ms"
    private const val PRELOAD_RETRY_COOLDOWN_MILLIS = 30_000L

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val frequencyController = InterstitialFrequencyController()

    @Volatile
    private var prefsLoaded: Boolean = false

    @Volatile
    private var startedActivityCount: Int = 0

    @Volatile
    private var loadedAd: InterstitialAd? = null

    @Volatile
    private var activeShowingAd: InterstitialAd? = null

    private var activeShowingActivityRef: WeakReference<Activity>? = null

    @Volatile
    private var isLoading: Boolean = false

    @Volatile
    private var lastLoadFailedAtMillis: Long = Long.MIN_VALUE

    /**
     * Call from `Activity.onStart()` so foreground engagement time accumulates accurately across
     * screen changes and background/foreground transitions without resetting during rotation.
     */
    fun onActivityStarted(context: Context) {
        val appContext = context.applicationContext ?: context
        ensurePrefsLoaded(appContext)
        synchronized(lock) {
            startedActivityCount += 1
            if (startedActivityCount == 1) {
                frequencyController.onAppForegrounded()
            }
        }
        preload(appContext)
    }

    /**
     * Call from `Activity.onStop()` so background duration is NOT counted toward foreground engagement.
     */
    fun onActivityStopped() {
        synchronized(lock) {
            startedActivityCount = (startedActivityCount - 1).coerceAtLeast(0)
            if (startedActivityCount == 0) {
                frequencyController.onAppBackgrounded()
            }
        }
    }

    fun getRemainingInitialEngagementMillis(): Long = frequencyController.getRemainingInitialEngagementMillis()

    fun getRemainingCooldownMillis(): Long = frequencyController.getRemainingCooldownMillis()

    /**
     * Silently preloads the next Interstitial Ad if ads & consent are enabled, none is cached,
     * no load is currently in flight, and failure retry cooldown has elapsed.
     */
    fun preload(context: Context, forceIgnoreBackoff: Boolean = false) {
        if (!AdController.config.adsEnabled || !AdController.config.consentAllowed) return

        val appContext = context.applicationContext ?: context
        ensurePrefsLoaded(appContext)

        synchronized(lock) {
            if (loadedAd != null || isLoading) return
            if (!forceIgnoreBackoff && lastLoadFailedAtMillis != Long.MIN_VALUE) {
                val elapsed = SystemClock.elapsedRealtime() - lastLoadFailedAtMillis
                if (elapsed < PRELOAD_RETRY_COOLDOWN_MILLIS) return
            }
            isLoading = true
        }

        val adUnitId = AdMobManager.resolveInterstitialAdUnitId()

        AdMobManager.runWhenInitialized(appContext) {
            if (!AdController.config.adsEnabled || !AdController.config.consentAllowed) {
                synchronized(lock) { isLoading = false }
                return@runWhenInitialized
            }
            AdMobDiagnostics.logAdRequestStarted(
                format = "INTERSTITIAL",
                placement = "global_transition",
                adUnitId = adUnitId,
                networkAvailable = AdMobDiagnostics.isNetworkAvailable(appContext)
            )
            val request = AdRequest.Builder().build()
            runCatching {
                InterstitialAd.load(
                    appContext,
                    adUnitId,
                    request,
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            AdMobDiagnostics.logAdLoadSuccess(
                                format = "INTERSTITIAL",
                                placement = "global_transition",
                                adUnitId = adUnitId,
                                responseInfo = ad.responseInfo
                            )
                            synchronized(lock) {
                                loadedAd = ad
                                isLoading = false
                                lastLoadFailedAtMillis = Long.MIN_VALUE
                            }
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            AdMobDiagnostics.logAdLoadFailed(
                                format = "INTERSTITIAL",
                                placement = "global_transition",
                                adUnitId = adUnitId,
                                loadAdError = error
                            )
                            synchronized(lock) {
                                loadedAd = null
                                isLoading = false
                                lastLoadFailedAtMillis = SystemClock.elapsedRealtime()
                            }
                        }
                    }
                )
            }.onFailure { error ->
                AdMobDiagnostics.logAdLoadFailedException(
                    format = "INTERSTITIAL",
                    placement = "global_transition",
                    adUnitId = adUnitId,
                    throwable = error
                )
                synchronized(lock) {
                    loadedAd = null
                    isLoading = false
                    lastLoadFailedAtMillis = SystemClock.elapsedRealtime()
                }
            }
        }
    }

    /**
     * Attempts to show a preloaded Interstitial Ad during a safe, natural forward navigation break.
     * Guarantees [onContinue] is invoked at most once and never blocks navigation if unavailable.
     */
    fun showIfEligible(
        activity: Activity?,
        source: InterstitialTransitionSource = InterstitialTransitionSource.NAV_HOME,
        onContinue: () -> Unit
    ) {
        val continued = AtomicBoolean(false)
        fun continueOnce() {
            if (continued.compareAndSet(false, true)) {
                onContinue()
            }
        }

        if (!AdController.config.adsEnabled || !AdController.config.consentAllowed) {
            continueOnce()
            return
        }

        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            continueOnce()
            return
        }

        val appContext = activity.applicationContext ?: activity
        ensurePrefsLoaded(appContext)

        val canTransition = frequencyController.onEligibleTransitionAndCheckAllowed(source)
        if (!canTransition) {
            preload(appContext)
            continueOnce()
            return
        }

        val adToShow: InterstitialAd? = synchronized(lock) {
            val current = loadedAd
            if (current != null && frequencyController.tryAcquireShowSlot()) {
                loadedAd = null
                current
            } else {
                null
            }
        }

        if (adToShow == null) {
            preload(appContext)
            continueOnce()
            return
        }

        val showBlock = Runnable {
            if (activity.isFinishing || activity.isDestroyed) {
                frequencyController.recordShowFailed()
                continueOnce()
                return@Runnable
            }

            synchronized(lock) {
                activeShowingAd = adToShow
                activeShowingActivityRef = WeakReference(activity)
            }

            adToShow.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    AdMobDiagnostics.logAdDismissed(
                        format = "INTERSTITIAL",
                        placement = source.name,
                        adUnitId = adToShow.adUnitId
                    )
                    clearActiveAd(adToShow)
                    val dismissedWallMs = frequencyController.recordDismissed()
                    persistLastDismissedWallClock(appContext, dismissedWallMs)
                    continueOnce()
                    preload(appContext, forceIgnoreBackoff = true)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    AdMobDiagnostics.logAdShowFailed(
                        format = "INTERSTITIAL",
                        placement = source.name,
                        adUnitId = adToShow.adUnitId,
                        adError = adError
                    )
                    clearActiveAd(adToShow)
                    frequencyController.recordShowFailed()
                    continueOnce()
                    preload(appContext)
                }

                override fun onAdShowedFullScreenContent() {
                    AdMobDiagnostics.logAdShowSuccess(
                        format = "INTERSTITIAL",
                        placement = source.name,
                        adUnitId = adToShow.adUnitId
                    )
                }

                override fun onAdImpression() {
                    AdMobDiagnostics.logAdImpression(
                        format = "INTERSTITIAL",
                        placement = source.name,
                        adUnitId = adToShow.adUnitId
                    )
                }

                override fun onAdClicked() {
                    AdMobDiagnostics.logAdClicked(
                        format = "INTERSTITIAL",
                        placement = source.name,
                        adUnitId = adToShow.adUnitId
                    )
                }
            }

            val showResult = runCatching {
                adToShow.show(activity)
            }
            if (showResult.isFailure) {
                clearActiveAd(adToShow)
                frequencyController.recordShowFailed()
                continueOnce()
                preload(appContext)
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            showBlock.run()
        } else {
            mainHandler.post(showBlock)
        }
    }

    /**
     * Releases any callbacks attached to an Activity being destroyed so no Activity reference leaks.
     */
    fun onActivityDestroyed(activity: Activity) {
        synchronized(lock) {
            val trackedActivity = activeShowingActivityRef?.get()
            if (trackedActivity === activity || trackedActivity == null) {
                activeShowingAd?.fullScreenContentCallback = null
                activeShowingAd = null
                activeShowingActivityRef = null
            }
        }
    }

    private fun ensurePrefsLoaded(appContext: Context) {
        if (prefsLoaded) return
        synchronized(lock) {
            if (prefsLoaded) return
            runCatching {
                val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val savedWallMs = prefs.getLong(KEY_LAST_DISMISSED_WALL_MS, 0L)
                frequencyController.seedLastDismissedWallClock(savedWallMs)
            }
            prefsLoaded = true
        }
    }

    private fun persistLastDismissedWallClock(appContext: Context, wallMs: Long) {
        runCatching {
            appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong(KEY_LAST_DISMISSED_WALL_MS, wallMs)
                .apply()
        }
    }

    private fun clearActiveAd(ad: InterstitialAd) {
        runCatching { ad.fullScreenContentCallback = null }
        synchronized(lock) {
            if (activeShowingAd === ad) {
                activeShowingAd = null
                activeShowingActivityRef = null
            }
        }
    }

    internal fun resetStateForTest() {
        synchronized(lock) {
            startedActivityCount = 0
            prefsLoaded = false
            loadedAd?.fullScreenContentCallback = null
            loadedAd = null
            activeShowingAd?.fullScreenContentCallback = null
            activeShowingAd = null
            activeShowingActivityRef = null
            isLoading = false
            lastLoadFailedAtMillis = Long.MIN_VALUE
        }
        frequencyController.resetForTest()
    }
}

tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}
