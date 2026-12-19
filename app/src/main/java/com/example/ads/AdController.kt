package com.example.ads

import android.content.Context
import com.example.BuildConfig

/**
 * Strongly typed ad placements across Shri Sanatanam.
 *
 * Strict exclusions (never permitted to display any advertisement) are explicitly modeled
 * so that accidental ad placement inside scripture reading, media playback, empty, error,
 * loading, or under-construction screens is blocked globally in one place.
 */
enum class AdPlacement(
    val id: String,
    val isReadingOrPlaybackExperience: Boolean = false,
    val isStrictlyExcluded: Boolean = false
) {
    // Eligible content-bearing placements
    HOME_MAIN("home_main"),
    SANGAM_FEED("sangam_feed"),
    SANGAM_COLLECTION("sangam_collection"),
    GRANTHALAY_HOME("granthalay_home"),
    GRANTHALAY_ALL_BOOKS("granthalay_all_books"),
    GRANTHALAY_CATEGORY("granthalay_category"),
    GRANTHALAY_MY_BOOKS("granthalay_my_books"),
    GRANTHALAY_FALLBACK_GRID("granthalay_fallback_grid"),
    GRANTHALAY_SEARCH("granthalay_search"),
    GRANTHALAY_HISTORY("granthalay_history"),

    // Non-native / excluded surfaces
    GRANTHALAY_BOOK_DETAIL("granthalay_book_detail", isStrictlyExcluded = true),
    DASHBOARD("dashboard", isStrictlyExcluded = true),

    // STRICT EXCLUSION — reading & playback experiences (always ad-free)
    GRANTHALAY_READER("granthalay_reader", isReadingOrPlaybackExperience = true, isStrictlyExcluded = true),
    AUDIO_PLAYER("audio_player", isReadingOrPlaybackExperience = true, isStrictlyExcluded = true),
    VIDEO_PLAYER("video_player", isReadingOrPlaybackExperience = true, isStrictlyExcluded = true),
    STORY_VIEWER("story_viewer", isReadingOrPlaybackExperience = true, isStrictlyExcluded = true),

    // STRICT EXCLUSION — empty, under-construction, error, loading, navigation-only, auth
    EMPTY_OR_PLACEHOLDER("empty_or_placeholder", isStrictlyExcluded = true),
    ERROR_OR_LOADING("error_or_loading", isStrictlyExcluded = true),
    AUTH_OR_SPLASH("auth_or_splash", isStrictlyExcluded = true)
}

/**
 * Centralized runtime configuration for Shri Sanatanam's AdMob Native Advanced integration.
 */
data class AdConfig(
    val adsEnabled: Boolean = true,
    val useTestMode: Boolean = BuildConfig.DEBUG,
    /** Organic posts between native ads in Sangam Feed & collections (recommended: 6..8). */
    val feedAdFrequency: Int = DEFAULT_FEED_AD_FREQUENCY,
    /** Book cards between native ads in Granthalay listing grids/lists. */
    val granthalayAdFrequency: Int = DEFAULT_GRANTHALAY_AD_FREQUENCY,
    /** Maximum native ads allowed on the main Home screen. */
    val homeMaxNativeAds: Int = DEFAULT_HOME_MAX_NATIVE_ADS,
    /** Maximum native ads allowed on Granthalay Home screen. */
    val granthalayHomeMaxNativeAds: Int = DEFAULT_GRANTHALAY_HOME_MAX_NATIVE_ADS,
    /** Maximum native ads allowed in a single scrollable feed session. */
    val feedMaxNativeAds: Int = DEFAULT_FEED_MAX_NATIVE_ADS,
    /** Global safety lock keeping all reading & media playback surfaces 100% ad-free. */
    val readingSectionExcluded: Boolean = true,
    /** Minimum time before an existing slot may be refreshed (prevents excessive ad requests). */
    val minRefreshCooldownMillis: Long = DEFAULT_MIN_REFRESH_COOLDOWN_MILLIS,
    /** Retry backoff after a load failure so scrolling never hammers AdMob. */
    val failureRetryCooldownMillis: Long = DEFAULT_FAILURE_RETRY_COOLDOWN_MILLIS,
    /** AdMob native ad expiry buffer (official expiry is 60 min; keep cache at 55 min). */
    val adExpirationMillis: Long = DEFAULT_AD_EXPIRATION_MILLIS,
    /** Bounded native ad cache capacity per placement to keep memory usage tight. */
    val maxCachedAdsPerPlacement: Int = DEFAULT_MAX_CACHED_ADS_PER_PLACEMENT,
    /** Page-wise native ad toggles. */
    val pageEnabled: Map<AdPlacement, Boolean> = DEFAULT_PAGE_ENABLED
) {
    companion object {
        const val DEFAULT_FEED_AD_FREQUENCY = 7
        const val DEFAULT_GRANTHALAY_AD_FREQUENCY = 6
        const val DEFAULT_HOME_MAX_NATIVE_ADS = 1
        const val DEFAULT_GRANTHALAY_HOME_MAX_NATIVE_ADS = 1
        const val DEFAULT_FEED_MAX_NATIVE_ADS = 6
        const val DEFAULT_MIN_REFRESH_COOLDOWN_MILLIS = 60_000L
        const val DEFAULT_FAILURE_RETRY_COOLDOWN_MILLIS = 45_000L
        const val DEFAULT_AD_EXPIRATION_MILLIS = 55L * 60_000L
        const val DEFAULT_MAX_CACHED_ADS_PER_PLACEMENT = 4

        val DEFAULT_PAGE_ENABLED: Map<AdPlacement, Boolean> = mapOf(
            AdPlacement.HOME_MAIN to true,
            AdPlacement.SANGAM_FEED to true,
            AdPlacement.SANGAM_COLLECTION to true,
            AdPlacement.GRANTHALAY_HOME to true,
            AdPlacement.GRANTHALAY_ALL_BOOKS to true,
            AdPlacement.GRANTHALAY_CATEGORY to true,
            AdPlacement.GRANTHALAY_MY_BOOKS to true,
            AdPlacement.GRANTHALAY_FALLBACK_GRID to true,
            AdPlacement.GRANTHALAY_SEARCH to true,
            AdPlacement.GRANTHALAY_HISTORY to true,
            // Explicitly disabled surfaces
            AdPlacement.GRANTHALAY_BOOK_DETAIL to false,
            AdPlacement.DASHBOARD to false,
            AdPlacement.GRANTHALAY_READER to false,
            AdPlacement.AUDIO_PLAYER to false,
            AdPlacement.VIDEO_PLAYER to false,
            AdPlacement.STORY_VIEWER to false,
            AdPlacement.EMPTY_OR_PLACEHOLDER to false,
            AdPlacement.ERROR_OR_LOADING to false,
            AdPlacement.AUTH_OR_SPLASH to false
        )
    }
}

/**
 * Single centralized Ad Controller governing all native & reading-exclusion ad policies
 * across the Shri Sanatanam Android application.
 */
object AdController {

    private val EXCLUDED_ROUTE_TOKENS = listOf(
        "read.php",
        "/read",
        "reader",
        "abooks",
        "vbooks",
        "audio",
        "video",
        "shruti",
        "drishyam",
        "story_viewer",
        "lightbox",
        "qr_scanner",
        "scan-search",
        "wallet",
        "login",
        "register",
        "splash",
        "welcome",
        "placeholder",
        "coming_soon",
        "empty",
        "error",
        "loading"
    )

    @Volatile
    private var currentConfig: AdConfig = AdConfig()

    val config: AdConfig
        get() = currentConfig

    fun isTestModeEnabled(): Boolean = currentConfig.useTestMode

    fun updateConfig(transform: (AdConfig) -> AdConfig) {
        val updated = transform(currentConfig)
        currentConfig = updated.copy(
            feedAdFrequency = updated.feedAdFrequency.coerceAtLeast(1),
            granthalayAdFrequency = updated.granthalayAdFrequency.coerceAtLeast(1),
            homeMaxNativeAds = updated.homeMaxNativeAds.coerceIn(0, 1),
            granthalayHomeMaxNativeAds = updated.granthalayHomeMaxNativeAds.coerceIn(0, 1),
            feedMaxNativeAds = updated.feedMaxNativeAds.coerceAtLeast(0),
            maxCachedAdsPerPlacement = updated.maxCachedAdsPerPlacement.coerceAtLeast(1),
            readingSectionExcluded = true // Hard global invariant: reading screens never show ads
        )
        if (!currentConfig.adsEnabled) {
            NativeAdCache.destroyAll()
        } else {
            currentConfig.pageEnabled.forEach { (placement, enabled) ->
                if (!enabled || placement.isStrictlyExcluded || placement.isReadingOrPlaybackExperience) {
                    NativeAdCache.destroyPlacement(placement)
                }
            }
        }
    }

    fun setAdsEnabled(enabled: Boolean) {
        updateConfig { it.copy(adsEnabled = enabled) }
    }

    fun setTestMode(useTestMode: Boolean) {
        updateConfig { it.copy(useTestMode = useTestMode) }
        NativeAdCache.destroyAll()
    }

    fun setPlacementEnabled(placement: AdPlacement, enabled: Boolean) {
        if (placement.isStrictlyExcluded || placement.isReadingOrPlaybackExperience) return
        updateConfig { cfg ->
            cfg.copy(pageEnabled = cfg.pageEnabled + (placement to enabled))
        }
    }

    /**
     * Checks whether a URL or navigation route matches any strictly excluded reading,
     * playback, empty, error, loading, or auth experience.
     */
    fun isRouteExcluded(routeOrUrl: String?): Boolean {
        val normalized = routeOrUrl?.trim()?.lowercase().orEmpty()
        if (normalized.isEmpty()) return false
        return EXCLUDED_ROUTE_TOKENS.any { token -> normalized.contains(token) }
    }

    /**
     * Master gate determining whether a given placement may request or render a native ad.
     */
    fun isPlacementAllowed(
        placement: AdPlacement,
        hasContent: Boolean = true,
        isLoading: Boolean = false,
        isError: Boolean = false
    ): Boolean {
        val cfg = currentConfig
        if (!cfg.adsEnabled) return false
        if (cfg.readingSectionExcluded && placement.isReadingOrPlaybackExperience) return false
        if (placement.isStrictlyExcluded) return false
        if (cfg.pageEnabled[placement] != true) return false
        if (isLoading || isError || !hasContent) return false
        return true
    }

    /**
     * Returns the configured frequency (items per ad) for list/grid placements.
     */
    fun frequencyFor(placement: AdPlacement): Int {
        val cfg = currentConfig
        return when (placement) {
            AdPlacement.SANGAM_FEED,
            AdPlacement.SANGAM_COLLECTION -> cfg.feedAdFrequency
            AdPlacement.GRANTHALAY_ALL_BOOKS,
            AdPlacement.GRANTHALAY_CATEGORY,
            AdPlacement.GRANTHALAY_MY_BOOKS,
            AdPlacement.GRANTHALAY_FALLBACK_GRID,
            AdPlacement.GRANTHALAY_SEARCH,
            AdPlacement.GRANTHALAY_HISTORY -> cfg.granthalayAdFrequency
            AdPlacement.HOME_MAIN,
            AdPlacement.GRANTHALAY_HOME -> Int.MAX_VALUE
            else -> Int.MAX_VALUE
        }
    }

    /**
     * Maximum number of native ad slots allowed for a single screen render.
     */
    fun maxNativeAdsFor(placement: AdPlacement): Int {
        val cfg = currentConfig
        return when (placement) {
            AdPlacement.HOME_MAIN -> cfg.homeMaxNativeAds
            AdPlacement.GRANTHALAY_HOME -> cfg.granthalayHomeMaxNativeAds
            AdPlacement.SANGAM_FEED -> cfg.feedMaxNativeAds
            AdPlacement.SANGAM_COLLECTION -> cfg.feedMaxNativeAds.coerceAtMost(3)
            AdPlacement.GRANTHALAY_ALL_BOOKS,
            AdPlacement.GRANTHALAY_CATEGORY,
            AdPlacement.GRANTHALAY_MY_BOOKS,
            AdPlacement.GRANTHALAY_FALLBACK_GRID -> 4
            AdPlacement.GRANTHALAY_SEARCH,
            AdPlacement.GRANTHALAY_HISTORY -> 2
            else -> 0
        }
    }

    /**
     * Determines whether a native ad should be inserted immediately AFTER the item at
     * [itemIndexZeroBased] inside a content list of size [totalItems].
     *
     * Rules:
     * - Never inserts ads if the placement is excluded or disabled.
     * - Never inserts an ad if the list has fewer items than the configured frequency.
     * - Never inserts more than [maxNativeAdsFor] ads in the same list.
     * - Inserts cleanly after organic items at multiples of `frequency` (e.g., index 6 -> after 7th post).
     */
    fun shouldShowNativeAdAfterItem(
        placement: AdPlacement,
        itemIndexZeroBased: Int,
        totalItems: Int,
        isLoading: Boolean = false,
        isError: Boolean = false
    ): Boolean {
        if (!isPlacementAllowed(placement, hasContent = totalItems > 0, isLoading = isLoading, isError = isError)) {
            return false
        }
        val freq = frequencyFor(placement)
        if (freq <= 0 || freq == Int.MAX_VALUE) return false
        if (itemIndexZeroBased < 0 || itemIndexZeroBased >= totalItems) return false
        if (totalItems < freq) return false

        val oneBasedPosition = itemIndexZeroBased + 1
        if (oneBasedPosition % freq != 0) return false

        val slotIndex = (oneBasedPosition / freq) - 1
        if (slotIndex >= maxNativeAdsFor(placement)) return false

        // Avoid trailing duplicate ad right below the very last item when list size is short
        if (placement == AdPlacement.SANGAM_FEED && oneBasedPosition == totalItems && totalItems < freq * 2) {
            return false
        }
        return true
    }

    /**
     * Builds a deterministic cache key so scrolling back and forth reuses the exact cached NativeAd
     * without making duplicate ad requests.
     */
    fun slotKey(
        placement: AdPlacement,
        itemIndexZeroBased: Int,
        scopeId: String = "default"
    ): String {
        val freq = frequencyFor(placement)
        val slotIndex = if (freq > 0 && freq != Int.MAX_VALUE) {
            ((itemIndexZeroBased + 1) / freq - 1).coerceAtLeast(0)
        } else {
            itemIndexZeroBased.coerceAtLeast(0)
        }
        val safeScope = scopeId.trim().lowercase().replace(Regex("[^a-z0-9_]+"), "_").ifBlank { "default" }
        return "${placement.id}_${safeScope}_slot_$slotIndex"
    }

    /**
     * Resolves the Native Advanced Ad Unit ID for an allowed placement, or `null` if excluded.
     */
    fun resolveNativeAdUnitId(
        placement: AdPlacement,
        hasContent: Boolean = true,
        isLoading: Boolean = false,
        isError: Boolean = false
    ): String? {
        if (!isPlacementAllowed(placement, hasContent, isLoading, isError)) return null
        return AdMobManager.resolveNativeAdUnitId(useTestAds = currentConfig.useTestMode)
    }

    /**
     * Preloads a native ad slot without blocking the UI thread.
     */
    fun loadNativeAdIfNeeded(
        context: Context,
        placement: AdPlacement,
        slotKey: String
    ) {
        val adUnitId = resolveNativeAdUnitId(placement) ?: return
        NativeAdCache.loadIfNeeded(
            context = context,
            placement = placement,
            slotKey = slotKey,
            adUnitId = adUnitId
        )
    }

    fun releasePlacement(placement: AdPlacement) {
        NativeAdCache.destroyPlacement(placement)
    }

    fun releaseAll() {
        NativeAdCache.destroyAll()
    }

    internal fun resetForTest(config: AdConfig = AdConfig()) {
        currentConfig = config
        NativeAdCache.destroyAll()
    }
}
