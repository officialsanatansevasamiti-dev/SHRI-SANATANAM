package com.example.ads

/**
 * Official Shri Sanatanam Google AdMob Configuration.
 * Centralized single source of truth for App ID, Ad Unit IDs, and placement rules.
 */
object SanatanamAdConfig {
    const val ADMOB_APP_ID = "ca-app-pub-5402925418465544~9818309832"

    // Shri Sanatanam - Home Banner
    const val BANNER_HOME_AD_UNIT_ID = "ca-app-pub-5402925418465544/3869501660"

    // Shri Sanatanam - Interstitial Ads
    const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-5402925418465544/8331636647"

    // Shri Sanatanam - Native Feed Ads
    const val NATIVE_FEED_AD_UNIT_ID = "ca-app-pub-5402925418465544/3587585586"

    // Safe pacing for automatic natural navigation transitions outside Ad Center.
    // Inside Ad Center, voluntary user-initiated ads have NO 5-minute waiting lock.
    const val NAV_INTERSTITIAL_INITIAL_GRACE_MS = 2L * 60L * 1000L
    const val NAV_INTERSTITIAL_COOLDOWN_MS = 2L * 60L * 1000L
}

enum class AdPlacement(
    val frequency: Int,
    val maxNativeAds: Int,
    val allowFirstAfterIndex: Int
) {
    HOME_MAIN(frequency = 0, maxNativeAds = 0, allowFirstAfterIndex = Int.MAX_VALUE),
    SANGAM_FEED(frequency = 6, maxNativeAds = 4, allowFirstAfterIndex = 3),
    SANGAM_COLLECTION(frequency = 5, maxNativeAds = 3, allowFirstAfterIndex = 2),
    USER_PROFILE(frequency = 1, maxNativeAds = 2, allowFirstAfterIndex = 0),
    GRANTHALAY_HOME(frequency = 1, maxNativeAds = 1, allowFirstAfterIndex = 0),
    GRANTHALAY_ALL_BOOKS(frequency = 6, maxNativeAds = 4, allowFirstAfterIndex = 3),
    GRANTHALAY_MY_BOOKS(frequency = 6, maxNativeAds = 3, allowFirstAfterIndex = 3),
    GRANTHALAY_CATEGORY(frequency = 6, maxNativeAds = 4, allowFirstAfterIndex = 5),
    GRANTHALAY_HISTORY(frequency = 6, maxNativeAds = 3, allowFirstAfterIndex = 3),
    GRANTHALAY_SEARCH(frequency = 5, maxNativeAds = 3, allowFirstAfterIndex = 2),
    GRANTHALAY_BOOK_DETAIL(frequency = 1, maxNativeAds = 1, allowFirstAfterIndex = 0),
    GRANTHALAY_FALLBACK_GRID(frequency = 6, maxNativeAds = 3, allowFirstAfterIndex = 5),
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

enum class NativeAdStyle {
    FEED_MEDIUM,
    LISTING_COMPACT,
    CENTER_FEATURED
}

enum class AdLoadState {
    IDLE,
    LOADING,
    LOADED,
    FAILED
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
