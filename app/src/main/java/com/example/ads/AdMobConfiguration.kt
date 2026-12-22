package com.example.ads

import com.google.android.gms.ads.RequestConfiguration

/**
 * Runtime environment selector separating official test IDs from production IDs.
 */
enum class AdEnvironment {
    TEST,
    PRODUCTION
}

/**
 * Supported AdMob ad formats in Shri Sanatanam.
 */
enum class AdFormat {
    BANNER,
    NATIVE_ADVANCED,
    INTERSTITIAL
}

/**
 * Lifecycle-visible state for banner ad containers.
 */
sealed interface BannerAdState {
    data object Idle : BannerAdState
    data object Loading : BannerAdState
    data object Loaded : BannerAdState
    data class Refreshed(val refreshCount: Int) : BannerAdState
    data class Failed(val errorCode: Int, val message: String) : BannerAdState
}

/**
 * Declarative definition for a single AdMob placement unit.
 */
data class AdUnitConfig(
    val placement: AdPlacement,
    val format: AdFormat,
    val unitName: String,
    val testAdUnitId: String,
    val productionAdUnitId: String
) {
    fun resolveId(environment: AdEnvironment): String {
        return when (environment) {
            AdEnvironment.TEST -> testAdUnitId
            AdEnvironment.PRODUCTION -> productionAdUnitId
        }
    }
}

/**
 * Future-ready server/admin payload model for remotely controlling section ads without app updates.
 */
data class RemoteAdConfigSnapshot(
    val globalAdsEnabled: Boolean? = null,
    val consentAllowed: Boolean? = null,
    val homeAdsEnabled: Boolean? = null,
    val feedAdsEnabled: Boolean? = null,
    val granthalayAdsEnabled: Boolean? = null,
    val jyotishAdsEnabled: Boolean? = null,
    val profileAdsEnabled: Boolean? = null,
    val registrationAdsEnabled: Boolean? = null,
    val feedAdFrequency: Int? = null,
    val granthalayAdFrequency: Int? = null,
    val jyotishAdFrequency: Int? = null,
    val profileMaxNativeAds: Int? = null,
    val registrationMaxNativeAds: Int? = null,
    val placementUnitOverrides: Map<AdPlacement, String> = emptyMap()
)

/**
 * Single centralized AdMob configuration for Shri Sanatanam.
 *
 * Strictly separates:
 * - AdMob App ID
 * - Ad Unit IDs (test vs. production)
 * - Ad Format
 * - Placement mapping
 * - Content rating policy (`MAX_AD_CONTENT_RATING_G` for culturally respectful, family-safe delivery)
 *
 * Additional ad units can be registered in [unitRegistry] or overridden dynamically via
 * [AdController.applyRemoteConfig] without modifying UI screens.
 */
object AdMobConfiguration {
    /** Official Google Mobile Ads Application ID (must match AndroidManifest meta-data). */
    const val ADMOB_APP_ID = "ca-app-pub-5402925418465544~9818309832"

    /** Official Google Android Banner Test ID (always used during development/debug). */
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"

    /** Official Production Home Banner Ad Unit ID ("Shri Sanatanam - Home Banner"). */
    const val HOME_BANNER_UNIT_NAME = "Shri Sanatanam - Home Banner"
    const val PRODUCTION_HOME_BANNER_AD_UNIT_ID = "ca-app-pub-5402925418465544/3869501660"

    /** Official Google Android Interstitial Test ID & Shri Sanatanam Time-Based Interstitial ID. */
    const val INTERSTITIAL_UNIT_NAME = "Shri Sanatanam - Time-Based Interstitial"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val PRODUCTION_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-5402925418465544/8331636647"

    /** Official Google Android Native Advanced Test ID (used automatically in debug/test mode). */
    const val TEST_NATIVE_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"

    /** Official Production Native Advanced Ad Unit ID for Shri Sanatanam. */
    const val SMART_NATIVE_UNIT_NAME = "Shri Sanatanam - Smart Native Advanced"
    const val PRODUCTION_NATIVE_AD_UNIT_ID = "ca-app-pub-5402925418465544/3587585586"

    /**
     * Strictest family-safe rating supported by Google Mobile Ads SDK for a peaceful,
     * Sanatan Dharma-oriented cultural environment.
     *
     * Note: Additional sensitive-category blocking (e.g. gambling, dating, alcohol, sensational ads)
     * must also be enabled in the AdMob Console -> Blocking controls.
     */
    const val MAX_AD_CONTENT_RATING: String = RequestConfiguration.MAX_AD_CONTENT_RATING_G

    private fun nativeUnit(placement: AdPlacement, label: String): Pair<Pair<AdPlacement, AdFormat>, AdUnitConfig> {
        return (placement to AdFormat.NATIVE_ADVANCED) to AdUnitConfig(
            placement = placement,
            format = AdFormat.NATIVE_ADVANCED,
            unitName = label,
            testAdUnitId = TEST_NATIVE_AD_UNIT_ID,
            productionAdUnitId = PRODUCTION_NATIVE_AD_UNIT_ID
        )
    }

    private val unitRegistry: Map<Pair<AdPlacement, AdFormat>, AdUnitConfig> = mapOf(
        (AdPlacement.HOME_MAIN to AdFormat.BANNER) to AdUnitConfig(
            placement = AdPlacement.HOME_MAIN,
            format = AdFormat.BANNER,
            unitName = HOME_BANNER_UNIT_NAME,
            testAdUnitId = TEST_BANNER_AD_UNIT_ID,
            productionAdUnitId = PRODUCTION_HOME_BANNER_AD_UNIT_ID
        ),
        (AdPlacement.HOME_MAIN to AdFormat.INTERSTITIAL) to AdUnitConfig(
            placement = AdPlacement.HOME_MAIN,
            format = AdFormat.INTERSTITIAL,
            unitName = INTERSTITIAL_UNIT_NAME,
            testAdUnitId = TEST_INTERSTITIAL_AD_UNIT_ID,
            productionAdUnitId = PRODUCTION_INTERSTITIAL_AD_UNIT_ID
        ),
        nativeUnit(AdPlacement.HOME_MAIN, "Home Native"),
        nativeUnit(AdPlacement.SANGAM_FEED, "Sangam Feed Native"),
        nativeUnit(AdPlacement.SANGAM_COLLECTION, "Sangam Collection Native"),
        nativeUnit(AdPlacement.GRANTHALAY_HOME, "Granthalay Home Native"),
        nativeUnit(AdPlacement.GRANTHALAY_ALL_BOOKS, "Granthalay All Books Native"),
        nativeUnit(AdPlacement.GRANTHALAY_CATEGORY, "Granthalay Category Native"),
        nativeUnit(AdPlacement.GRANTHALAY_MY_BOOKS, "Granthalay My Books Native"),
        nativeUnit(AdPlacement.GRANTHALAY_FALLBACK_GRID, "Granthalay Fallback Grid Native"),
        nativeUnit(AdPlacement.GRANTHALAY_SEARCH, "Granthalay Search Native"),
        nativeUnit(AdPlacement.GRANTHALAY_HISTORY, "Granthalay History Native"),
        nativeUnit(AdPlacement.GRANTHALAY_BOOK_DETAIL, "Granthalay Book Detail Native"),
        nativeUnit(AdPlacement.JYOTISH_ASTROLOGY, "Jyotish Astrology Native"),
        nativeUnit(AdPlacement.USER_PROFILE, "User Profile Native"),
        nativeUnit(AdPlacement.REGISTRATION_SUCCESS, "Registration Success Native"),
        nativeUnit(AdPlacement.AD_CENTER, "Ad Center Native"),
        (AdPlacement.AD_CENTER to AdFormat.BANNER) to AdUnitConfig(
            placement = AdPlacement.AD_CENTER,
            format = AdFormat.BANNER,
            unitName = "Shri Sanatanam - Ad Center Banner",
            testAdUnitId = TEST_BANNER_AD_UNIT_ID,
            productionAdUnitId = PRODUCTION_HOME_BANNER_AD_UNIT_ID
        )
    )

    fun currentEnvironment(useTestAds: Boolean = AdController.isTestModeEnabled()): AdEnvironment {
        return if (useTestAds) AdEnvironment.TEST else AdEnvironment.PRODUCTION
    }

    fun getRegisteredUnit(placement: AdPlacement, format: AdFormat): AdUnitConfig? {
        return unitRegistry[placement to format]
    }

    fun resolveAdUnitId(
        placement: AdPlacement,
        format: AdFormat,
        environment: AdEnvironment = currentEnvironment()
    ): String {
        val registered = unitRegistry[placement to format]
        if (registered != null) {
            return registered.resolveId(environment)
        }
        return when (format) {
            AdFormat.BANNER -> if (environment == AdEnvironment.TEST) {
                TEST_BANNER_AD_UNIT_ID
            } else {
                PRODUCTION_HOME_BANNER_AD_UNIT_ID
            }
            AdFormat.NATIVE_ADVANCED -> if (environment == AdEnvironment.TEST) {
                TEST_NATIVE_AD_UNIT_ID
            } else {
                PRODUCTION_NATIVE_AD_UNIT_ID
            }
            AdFormat.INTERSTITIAL -> if (environment == AdEnvironment.TEST) {
                TEST_INTERSTITIAL_AD_UNIT_ID
            } else {
                PRODUCTION_INTERSTITIAL_AD_UNIT_ID
            }
        }
    }

    @Volatile
    private var configuredTestDeviceIds: List<String> = emptyList()

    /**
     * Registers hashed test device IDs printed by Google Mobile Ads SDK in Logcat
     * (`setTestDeviceIds(Arrays.asList("..."))`) so real devices receive safe test ads.
     */
    fun setTestDeviceIds(deviceIds: List<String>) {
        configuredTestDeviceIds = deviceIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    fun getTestDeviceIds(): List<String> = configuredTestDeviceIds

    fun buildRequestConfiguration(): RequestConfiguration {
        val builder = RequestConfiguration.Builder()
            .setMaxAdContentRating(MAX_AD_CONTENT_RATING)
        val devices = configuredTestDeviceIds
        if (devices.isNotEmpty()) {
            builder.setTestDeviceIds(devices)
        }
        return builder.build()
    }
}
