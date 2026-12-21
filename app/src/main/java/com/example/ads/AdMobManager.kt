package com.example.ads

import android.content.Context
import com.google.android.gms.ads.MobileAds
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Centralized Google AdMob facade and single-shot SDK initialization.
 *
 * Delegates App ID, Ad Unit IDs, environment selection, and content-rating policy
 * to [AdMobConfiguration] so no ad IDs are scattered across screens.
 *
 * - Debug/test builds automatically use Google's Official Test Ad Unit IDs.
 * - Release builds automatically use Shri Sanatanam's Production Ad Unit IDs.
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

    private val sdkInitAttempted = AtomicBoolean(false)

    val isInitializationAttempted: Boolean
        get() = sdkInitAttempted.get()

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
     * Initializes Google Mobile Ads SDK once per application process with family-safe
     * content rating (`MAX_AD_CONTENT_RATING_G`) without crashing when Play Services
     * or network connectivity is unavailable.
     */
    fun initializeOnce(context: Context) {
        if (!sdkInitAttempted.compareAndSet(false, true)) return
        val appContext = context.applicationContext ?: context
        runCatching {
            MobileAds.setRequestConfiguration(AdMobConfiguration.buildRequestConfiguration())
            MobileAds.initialize(appContext) { /* Initialization complete callback */ }
        }
    }
}
