package com.example.ads

import android.content.Context
import com.google.android.gms.ads.MobileAds
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Centralized Google AdMob configuration and single-shot SDK initialization.
 *
 * - Debug builds automatically use Google's Official Test Ad Unit IDs.
 * - Release builds automatically use Shri Sanatanam's Production Ad Unit IDs.
 */
object AdMobManager {
    const val ADMOB_APP_ID = "ca-app-pub-5402925418465544~5733222023"
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
    const val PRODUCTION_BANNER_AD_UNIT_ID = "ca-app-pub-5402925418465544/6620083236"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val PRODUCTION_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-5402925418465544/4895938021"
    const val TEST_NATIVE_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"
    const val PRODUCTION_NATIVE_AD_UNIT_ID = "ca-app-pub-5402925418465544/5127758346"

    private val sdkInitAttempted = AtomicBoolean(false)

    /**
     * Resolves the active Banner Ad Unit ID.
     * Uses Test ID in debug builds and Production ID in release builds.
     */
    fun resolveBannerAdUnitId(useTestAds: Boolean = AdController.isTestModeEnabled()): String {
        return if (useTestAds) TEST_BANNER_AD_UNIT_ID else PRODUCTION_BANNER_AD_UNIT_ID
    }

    /**
     * Resolves the active Interstitial Ad Unit ID.
     * Uses Google's Official Test ID in debug builds and Production ID in release builds.
     */
    fun resolveInterstitialAdUnitId(useTestAds: Boolean = AdController.isTestModeEnabled()): String {
        return if (useTestAds) TEST_INTERSTITIAL_AD_UNIT_ID else PRODUCTION_INTERSTITIAL_AD_UNIT_ID
    }

    /**
     * Resolves the active Native Advanced Ad Unit ID.
     * Uses Google's Official Native Advanced Test ID in debug/test mode and Production ID otherwise.
     */
    fun resolveNativeAdUnitId(useTestAds: Boolean = AdController.isTestModeEnabled()): String {
        return if (useTestAds) TEST_NATIVE_AD_UNIT_ID else PRODUCTION_NATIVE_AD_UNIT_ID
    }

    /**
     * Initializes Google Mobile Ads SDK once per application process without crashing
     * when Google Play Services or network connectivity is unavailable.
     */
    fun initializeOnce(context: Context) {
        if (!sdkInitAttempted.compareAndSet(false, true)) return
        val appContext = context.applicationContext ?: context
        runCatching {
            MobileAds.initialize(appContext) { /* Initialization complete callback */ }
        }
    }
}
