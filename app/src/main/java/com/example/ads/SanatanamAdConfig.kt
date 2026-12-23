package com.example.ads

import com.example.BuildConfig

/**
 * Official Shri Sanatanam Google AdMob Configuration.
 * Centralized single source of truth for App ID, Ad Unit IDs, and placement rules.
 */
object SanatanamAdConfig {
    // Official AdMob App ID for com.shrisanatanam.app
    const val ADMOB_APP_ID = "ca-app-pub-5402925418465544~5733222023"

    // Shri Sanatanam - App Open Ad
    const val APP_OPEN_AD_UNIT_ID = "ca-app-pub-5402925418465544/5127758346"

    // Shri Sanatanam - Home Banner
    const val BANNER_HOME_AD_UNIT_ID = "ca-app-pub-5402925418465544/6620083236"

    // Shri Sanatanam - Interstitial
    const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-5402925418465544/4895938021"

    // Requested Native Advanced Ad Unit ID for production
    // Note: format-mismatch failover automatically falls back to Hh -> Tt if AdMob flags this ID as non-Native.
    const val NATIVE_FEED_AD_UNIT_ID = "ca-app-pub-5402925418465544/5127758346"

    // Hh — Secondary Native Advanced fallback unit
    const val SECONDARY_AD_UNIT_ID = "ca-app-pub-5402925418465544/7185612915"

    // Tt — Tertiary ad unit (extra variety in Ad Center & format-mismatch fallback)
    const val TERTIARY_AD_UNIT_ID = "ca-app-pub-5402925418465544/9677567395"

    // Official Google AdMob sample Test Ad Unit IDs (used automatically in Debug builds only)
    const val TEST_NATIVE_AD_UNIT_ID = "ca-app-pub-3940256099942544/2247696110"
    const val TEST_NATIVE_VIDEO_AD_UNIT_ID = "ca-app-pub-3940256099942544/1044960115"
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

    fun effectiveNativeAdUnitId(
        productionUnitId: String = NATIVE_FEED_AD_UNIT_ID,
        preferVideoTestAd: Boolean = false,
        isDebug: Boolean = BuildConfig.DEBUG
    ): String {
        return if (isDebug) {
            if (preferVideoTestAd) TEST_NATIVE_VIDEO_AD_UNIT_ID else TEST_NATIVE_AD_UNIT_ID
        } else {
            productionUnitId
        }
    }

    fun effectiveBannerAdUnitId(
        productionUnitId: String = BANNER_HOME_AD_UNIT_ID,
        isDebug: Boolean = BuildConfig.DEBUG
    ): String {
        return if (isDebug) TEST_BANNER_AD_UNIT_ID else productionUnitId
    }

    // Safe pacing for automatic App Open ads (4-hour cache expiration per official AdMob guide)
    const val APP_OPEN_EXPIRY_HOURS = 4L
    const val APP_OPEN_COOLDOWN_MS = 5L * 60L * 1000L

    // Exact 5-minute pacing for automatic fullscreen Interstitial ads outside Ad Center.
    // Inside Ad Center, voluntary user-initiated ads have NO waiting lock.
    const val NAV_INTERSTITIAL_INITIAL_GRACE_MS = 5L * 60L * 1000L
    const val NAV_INTERSTITIAL_COOLDOWN_MS = 5L * 60L * 1000L
}

enum class AdPlacement(
    val frequency: Int,
    val maxNativeAds: Int,
    val allowFirstAfterIndex: Int
) {
    HOME_MAIN(frequency = 0, maxNativeAds = 0, allowFirstAfterIndex = Int.MAX_VALUE),
    // Feed Page: first Native Ad after 4th post (index 3), then every 6 posts (max 3 per feed)
    SANGAM_FEED(frequency = 6, maxNativeAds = 3, allowFirstAfterIndex = 3),
    SANGAM_COLLECTION(frequency = 6, maxNativeAds = 2, allowFirstAfterIndex = 3),
    USER_PROFILE(frequency = 1, maxNativeAds = 1, allowFirstAfterIndex = 0),
    GRANTHALAY_HOME(frequency = 1, maxNativeAds = 2, allowFirstAfterIndex = 0),
    GRANTHALAY_ALL_BOOKS(frequency = 6, maxNativeAds = 3, allowFirstAfterIndex = 3),
    GRANTHALAY_MY_BOOKS(frequency = 7, maxNativeAds = 2, allowFirstAfterIndex = 3),
    GRANTHALAY_CATEGORY(frequency = 7, maxNativeAds = 3, allowFirstAfterIndex = 4),
    GRANTHALAY_HISTORY(frequency = 7, maxNativeAds = 2, allowFirstAfterIndex = 3),
    GRANTHALAY_SEARCH(frequency = 6, maxNativeAds = 2, allowFirstAfterIndex = 3),
    GRANTHALAY_BOOK_DETAIL(frequency = 1, maxNativeAds = 1, allowFirstAfterIndex = 0),
    GRANTHALAY_FALLBACK_GRID(frequency = 7, maxNativeAds = 2, allowFirstAfterIndex = 4),
    VEDIC_ASTROLOGY(frequency = 1, maxNativeAds = 2, allowFirstAfterIndex = 0),
    AD_CENTER(frequency = 1, maxNativeAds = 60, allowFirstAfterIndex = 0)
}

enum class InterstitialTransitionSource {
    NAV_HOME,
    NAV_DASHBOARD,
    NAV_GRANTHALAY,
    NAV_SANGAM,
    NAV_ASTROLOGY
}

enum class BannerContainerStyle {
    PREMIUM_FRAME,
    COMPACT_BAR
}

enum class BannerSizeMode {
    COMPACT_BANNER,   // Standard slim 320x50dp footer banner
    LARGE_BANNER,     // 320x100dp variety banner for Ad Center
    ADAPTIVE_BANNER   // Anchored adaptive banner
}

enum class NativeAdStyle {
    FEED_MEDIUM,      // Layout A: Image Banner Card
    LISTING_COMPACT,  // Layout B: Compact Content Card
    VIDEO_CARD,       // Layout C: Video Advertisement Card (SDK MediaView + controls)
    CENTER_FEATURED   // Featured showcase card for Ad Center
}

enum class AdLoadState {
    IDLE,
    LOADING,
    LOADED,
    FAILED
}

/**
 * In-memory tracker for AdMob unit format mismatches so the app never spams
 * incompatible requests (for example if an unnamed unit turns out to be Banner vs Native).
 */
object SanatanamAdFormatCache {
    private val nonNativeUnits = mutableSetOf<String>()
    private val nonBannerUnits = mutableSetOf<String>()

    fun isFormatMismatchMessage(message: String?): Boolean {
        val lower = message?.lowercase().orEmpty()
        return lower.contains("doesn't match format") ||
            lower.contains("does not match format") ||
            lower.contains("invalid ad format") ||
            lower.contains("wrong format") ||
            lower.contains("ad unit type")
    }

    @Synchronized
    fun markNonNative(unitId: String) {
        if (unitId.isNotBlank()) nonNativeUnits.add(unitId)
    }

    @Synchronized
    fun isMarkedNonNative(unitId: String): Boolean = nonNativeUnits.contains(unitId)

    @Synchronized
    fun markNonBanner(unitId: String) {
        if (unitId.isNotBlank()) nonBannerUnits.add(unitId)
    }

    @Synchronized
    fun isMarkedNonBanner(unitId: String): Boolean = nonBannerUnits.contains(unitId)

    @Synchronized
    fun clear() {
        nonNativeUnits.clear()
        nonBannerUnits.clear()
    }
}

object SanatanamAdRules {
    fun shouldShowNativeAfter(
        placement: AdPlacement,
        itemIndexZeroBased: Int,
        totalItems: Int,
        isLoading: Boolean = false,
        isError: Boolean = false
    ): Boolean {
        if (isLoading || isError || totalItems <= 0 || placement.frequency <= 0 || placement.maxNativeAds <= 0) {
            return false
        }
        val positionOneBased = itemIndexZeroBased + 1
        if (itemIndexZeroBased < placement.allowFirstAfterIndex) return false
        val afterFirst = itemIndexZeroBased - placement.allowFirstAfterIndex
        if (afterFirst % placement.frequency != 0) return false
        val slotNumber = (afterFirst / placement.frequency) + 1
        return slotNumber <= placement.maxNativeAds && positionOneBased <= totalItems
    }

    fun slotKey(placement: AdPlacement, index: Int, scopeId: String = "default"): String {
        return "${placement.name.lowercase()}_${scopeId.ifBlank { "default" }}_$index"
    }
}
