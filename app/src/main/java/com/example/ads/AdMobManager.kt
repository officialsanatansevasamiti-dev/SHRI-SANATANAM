package com.example.ads

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.android.gms.ads.MobileAds
import java.util.concurrent.Executors

/**
 * Centralized Google AdMob facade and race-free SDK initialization coordinator.
 *
 * Delegates App ID, Ad Unit IDs, environment selection, and content-rating policy
 * to [AdMobConfiguration] so no ad IDs are scattered across screens.
 *
 * - Debug/test builds automatically use Google's Official Test Ad Unit IDs.
 * - Release builds automatically use Shri Sanatanam's Production Ad Unit IDs.
 * - Queues early ad-load requests safely until `MobileAds.initialize` completes
 *   (with a bounded fallback timeout so ad surfaces never stall indefinitely).
 * - Retries safely if a transient initialization error occurs.
 */
object AdMobManager {
    const val ADMOB_APP_ID = AdMobConfiguration.ADMOB_APP_ID
    const val TEST_BANNER_AD_UNIT_ID = AdMobConfiguration.TEST_BANNER_AD_UNIT_ID
    const val PRODUCTION_BANNER_AD_UNIT_ID = AdMobConfiguration.PRODUCTION_HOME_BANNER_AD_UNIT_ID
    const val PRODUCTION_HOME_BANNER_AD_UNIT_ID = AdMobConfiguration.PRODUCTION_HOME_BANNER_AD_UNIT_ID
    const val TEST_INTERSTITIAL_AD_UNIT_ID = AdMobConfiguration.TEST_INTERSTITIAL_AD_UNIT_ID
    const val PRODUCTION_INTERSTITIAL_AD_UNIT_ID = AdMobConfiguration.PRODUCTION_INTERSTITIAL_AD_UNIT_ID
    const val TEST_NATIVE_AD_UNIT_ID = AdMobConfiguration.TEST_NATIVE_AD_UNIT_ID
    const val PRODUCTION_NATIVE_AD_UNIT_ID = AdMobConfiguration.PRODUCTION_NATIVE_AD_UNIT_ID

    private const val INIT_CALLBACK_TIMEOUT_MILLIS = 4_000L

    enum class InitState {
        NOT_STARTED,
        INITIALIZING,
        INITIALIZED,
        FAILED
    }

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val initExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "Sanatanam-AdMob-CoreInit").apply { isDaemon = true }
    }
    private val pendingCallbacks = mutableListOf<() -> Unit>()

    @Volatile
    private var _initState: InitState = InitState.NOT_STARTED

    val initState: InitState
        get() = _initState

    val isInitializationAttempted: Boolean
        get() = _initState != InitState.NOT_STARTED

    val isInitialized: Boolean
        get() = _initState == InitState.INITIALIZED

    /**
     * Resolves the official Home Banner Ad Unit ID ("Shri Sanatanam - Home Banner").
     */
    fun resolveHomeBannerAdUnitId(useTestAds: Boolean = AdController.isTestModeEnabled()): String {
        return AdMobConfiguration.resolveAdUnitId(
            placement = AdPlacement.HOME_MAIN,
            format = AdFormat.BANNER,
            environment = AdMobConfiguration.currentEnvironment(useTestAds)
        )
    }

    /**
     * Resolves the active Banner Ad Unit ID.
     * Uses Test ID in debug builds and official Home Banner Production ID in release builds.
     */
    fun resolveBannerAdUnitId(useTestAds: Boolean = AdController.isTestModeEnabled()): String {
        return resolveHomeBannerAdUnitId(useTestAds)
    }

    /**
     * Resolves the active Interstitial Ad Unit ID.
     * Uses Google's Official Test ID in debug builds and Production ID in release builds.
     */
    fun resolveInterstitialAdUnitId(useTestAds: Boolean = AdController.isTestModeEnabled()): String {
        return AdMobConfiguration.resolveAdUnitId(
            placement = AdPlacement.HOME_MAIN,
            format = AdFormat.INTERSTITIAL,
            environment = AdMobConfiguration.currentEnvironment(useTestAds)
        )
    }

    /**
     * Resolves the active Native Advanced Ad Unit ID.
     * Uses Google's Official Native Advanced Test ID in debug/test mode and Production ID otherwise.
     */
    fun resolveNativeAdUnitId(useTestAds: Boolean = AdController.isTestModeEnabled()): String {
        return AdMobConfiguration.resolveAdUnitId(
            placement = AdPlacement.HOME_MAIN,
            format = AdFormat.NATIVE_ADVANCED,
            environment = AdMobConfiguration.currentEnvironment(useTestAds)
        )
    }

    /**
     * Applies updated request configuration (content rating + optional test device IDs).
     */
    fun applyRequestConfiguration() {
        runCatching {
            MobileAds.setRequestConfiguration(AdMobConfiguration.buildRequestConfiguration())
        }
    }

    /**
     * Initializes Google Mobile Ads SDK once per process with family-safe content rating
     * (`MAX_AD_CONTENT_RATING_G`) and full adapter diagnostics, without crashing when Play
     * Services or network connectivity is unavailable. Allows retry if a previous attempt failed.
     */
    fun initializeOnce(context: Context) {
        runWhenInitialized(context = context, onReady = null)
    }

    /**
     * Ensures Google Mobile Ads SDK is initialized on a background thread and invokes [onReady]
     * on the main thread once initialization finishes (or immediately if already complete/timed out).
     */
    fun runWhenInitialized(context: Context, onReady: (() -> Unit)?) {
        val shouldStartInit: Boolean
        val runImmediately: Boolean

        synchronized(lock) {
            when (_initState) {
                InitState.INITIALIZED -> {
                    shouldStartInit = false
                    runImmediately = true
                }
                InitState.INITIALIZING -> {
                    if (onReady != null) {
                        pendingCallbacks += onReady
                    }
                    shouldStartInit = false
                    runImmediately = false
                }
                InitState.NOT_STARTED, InitState.FAILED -> {
                    _initState = InitState.INITIALIZING
                    if (onReady != null) {
                        pendingCallbacks += onReady
                    }
                    shouldStartInit = true
                    runImmediately = false
                }
            }
        }

        if (runImmediately) {
            if (onReady != null) {
                postToMain(onReady)
            }
            return
        }

        if (!shouldStartInit) return

        val appContext = context.applicationContext ?: context
        AdMobDiagnostics.logSdkInitStarted()

        // Safety fallback so a slow/unresponsive Play Services callback never stalls UI ad slots forever
        val timeoutToken = Runnable {
            val timedOut = synchronized(lock) { _initState == InitState.INITIALIZING }
            if (timedOut) {
                drainPendingCallbacks()
            }
        }
        mainHandler.postDelayed(timeoutToken, INIT_CALLBACK_TIMEOUT_MILLIS)

        initExecutor.execute {
            runCatching {
                MobileAds.setRequestConfiguration(AdMobConfiguration.buildRequestConfiguration())
                MobileAds.initialize(appContext) { status ->
                    mainHandler.removeCallbacks(timeoutToken)
                    synchronized(lock) {
                        _initState = InitState.INITIALIZED
                    }
                    AdMobDiagnostics.logSdkInitComplete(status)
                    drainPendingCallbacks()
                }
            }.onFailure { error ->
                mainHandler.removeCallbacks(timeoutToken)
                synchronized(lock) {
                    _initState = InitState.FAILED
                }
                AdMobDiagnostics.logSdkInitFailed(error)
                drainPendingCallbacks()
            }
        }
    }

    private fun drainPendingCallbacks() {
        val callbacks = synchronized(lock) {
            val copy = pendingCallbacks.toList()
            pendingCallbacks.clear()
            copy
        }
        if (callbacks.isEmpty()) return
        postToMain {
            callbacks.forEach { cb -> runCatching { cb() } }
        }
    }

    private fun postToMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }

    internal fun resetForTest() {
        synchronized(lock) {
            _initState = InitState.NOT_STARTED
            pendingCallbacks.clear()
        }
    }
}
