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
 * Lifecycle-safe, non-blocking Google AdMob Interstitial Ad controller.
 *
 * Design guarantees:
 * - Preloads using `applicationContext` so no destroyed `Activity` is ever retained.
 * - Never triggers duplicate concurrent `InterstitialAd.load` calls (`isLoading` / `loadedAd` guards).
 * - Respects offline/no-fill failure retry backoff (`RETRY_COOLDOWN_MILLIS = 30s`).
 * - Immediately executes `onContinue()` if no ad is loaded, cooldown is active, Activity is invalid,
 *   or showing fails — never blocks user navigation with a loading dialog or crash.
 * - Clears `FullScreenContentCallback` on dismiss, show failure, and Activity destruction.
 */
object AdMobInterstitialManager {

    private const val PRELOAD_RETRY_COOLDOWN_MILLIS = 30_000L

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val frequencyController = InterstitialFrequencyController()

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
     * Preloads the next Interstitial Ad if none is cached, no load is currently in flight,
     * and failure retry cooldown has elapsed.
     */
    fun preload(context: Context, forceIgnoreBackoff: Boolean = false) {
        val appContext = context.applicationContext ?: context
        AdMobManager.initializeOnce(appContext)

        synchronized(lock) {
            if (loadedAd != null || isLoading) return
            if (!forceIgnoreBackoff && lastLoadFailedAtMillis != Long.MIN_VALUE) {
                val elapsed = SystemClock.elapsedRealtime() - lastLoadFailedAtMillis
                if (elapsed < PRELOAD_RETRY_COOLDOWN_MILLIS) return
            }
            isLoading = true
        }

        val adUnitId = AdMobManager.resolveInterstitialAdUnitId()
        val request = AdRequest.Builder().build()

        val loadAction = Runnable {
            runCatching {
                InterstitialAd.load(
                    appContext,
                    adUnitId,
                    request,
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            synchronized(lock) {
                                loadedAd = ad
                                isLoading = false
                                lastLoadFailedAtMillis = Long.MIN_VALUE
                            }
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            synchronized(lock) {
                                loadedAd = null
                                isLoading = false
                                lastLoadFailedAtMillis = SystemClock.elapsedRealtime()
                            }
                        }
                    }
                )
            }.onFailure {
                synchronized(lock) {
                    loadedAd = null
                    isLoading = false
                    lastLoadFailedAtMillis = SystemClock.elapsedRealtime()
                }
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) {
            loadAction.run()
        } else {
            mainHandler.post(loadAction)
        }
    }

    /**
     * Attempts to show a preloaded Interstitial Ad during a safe, natural navigation break.
     * Guarantees [onContinue] is invoked at most once and never blocks navigation if unavailable.
     */
    fun showIfEligible(
        activity: Activity?,
        onContinue: () -> Unit
    ) {
        val continued = AtomicBoolean(false)
        fun continueOnce() {
            if (continued.compareAndSet(false, true)) {
                onContinue()
            }
        }

        val canTransition = frequencyController.onEligibleTransitionAndCheckAllowed()

        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            continueOnce()
            return
        }

        val appContext = activity.applicationContext ?: activity

        if (!canTransition) {
            // Silently keep cache warm without forcing show during warmup/cooldown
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
                    clearActiveAd(adToShow)
                    frequencyController.recordDismissed()
                    continueOnce()
                    preload(appContext, forceIgnoreBackoff = true)
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    clearActiveAd(adToShow)
                    frequencyController.recordShowFailed()
                    continueOnce()
                    preload(appContext)
                }

                override fun onAdShowedFullScreenContent() {
                    // Wait until dismiss/fail before continuing user transition cleanly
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
