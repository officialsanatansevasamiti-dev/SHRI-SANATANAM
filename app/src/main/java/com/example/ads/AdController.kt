package com.example.ads

import android.content.Context
import com.example.BuildConfig

/**
 * Strongly typed ad placements across Shri Sanatanam.
 *
 * Strict exclusions (never permitted to display any advertisement) are explicitly modeled
 * so that accidental ad placement inside scripture reading, media playback, login/registration
 * forms, empty, error, loading, or under-construction screens is blocked globally in one place.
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
    GRANTHALAY_BOOK_DETAIL("granthalay_book_detail"),
    JYOTISH_ASTROLOGY("jyotish_astrology"),
    USER_PROFILE("user_profile"),
    REGISTRATION_SUCCESS("registration_success"),
    AD_CENTER("ad_center"),

    // Non-native / excluded surfaces
    DASHBOARD("dashboard", isStrictlyExcluded = true),

    // STRICT EXCLUSION — reading & playback experiences (always ad-free)
    GRANTHALAY_READER("granthalay_reader", isReadingOrPlaybackExperience = true, isStrictlyExcluded = true),
    AUDIO_PLAYER("audio_player", isReadingOrPlaybackExperience = true, isStrictlyExcluded = true),
    VIDEO_PLAYER("video_player", isReadingOrPlaybackExperience = true, isStrictlyExcluded = true),
    STORY_VIEWER("story_viewer", isReadingOrPlaybackExperience = true, isStrictlyExcluded = true),

    // STRICT EXCLUSION — empty, under-construction, error, loading, navigation-only, auth/OTP forms
    EMPTY_OR_PLACEHOLDER("empty_or_placeholder", isStrictlyExcluded = true),
    ERROR_OR_LOADING("error_or_loading", isStrictlyExcluded = true),
    AUTH_OR_SPLASH("auth_or_splash", isStrictlyExcluded = true)
}

/**
 * Centralized runtime configuration for Shri Sanatanam's AdMob Smart Native & Banner system.
 * Ready to be driven directly by a future server/admin configuration endpoint.
 */
data class AdConfig(
    val adsEnabled: Boolean = true,
    /** UMP / Privacy Consent gate: when false, no ads are requested or displayed. */
    val consentAllowed: Boolean = true,
    val useTestMode: Boolean = BuildConfig.DEBUG,
    /** Organic posts between native ads in Sangam Feed & collections (recommended: 6..8). */
    val feedAdFrequency: Int = DEFAULT_FEED_AD_FREQUENCY,
    /** Book cards between native ads in Granthalay listing grids/lists (recommended: 6..8). */
    val granthalayAdFrequency: Int = DEFAULT_GRANTHALAY_AD_FREQUENCY,
    /** Content items between native ads in Jyotish / Astrology sections (recommended: 6..8). */
    val jyotishAdFrequency: Int = DEFAULT_JYOTISH_AD_FREQUENCY,
    /** Maximum native ads allowed on the main Home screen. */
    val homeMaxNativeAds: Int = DEFAULT_HOME_MAX_NATIVE_ADS,
    /** Maximum native ads allowed on Granthalay Home screen. */
    val granthalayHomeMaxNativeAds: Int = DEFAULT_GRANTHALAY_HOME_MAX_NATIVE_ADS,
    /** Maximum native ads allowed in a single scrollable feed session. */
    val feedMaxNativeAds: Int = DEFAULT_FEED_MAX_NATIVE_ADS,
    /** Maximum native ads allowed inside the User Profile bottom advertisement section. */
    val profileMaxNativeAds: Int = DEFAULT_PROFILE_MAX_NATIVE_ADS,
    /** Maximum native ads allowed on the post-registration success receipt screen. */
    val registrationMaxNativeAds: Int = DEFAULT_REGISTRATION_MAX_NATIVE_ADS,
    /** Maximum native ads allowed on Jyotish / Astrology dashboard. */
    val jyotishMaxNativeAds: Int = DEFAULT_JYOTISH_MAX_NATIVE_ADS,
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
    /** Optional per-section Ad Unit ID overrides (for future server/admin configuration). */
    val perPlacementUnitOverrides: Map<AdPlacement, String> = emptyMap(),
    /** Page-wise native ad toggles. */
    val pageEnabled: Map<AdPlacement, Boolean> = DEFAULT_PAGE_ENABLED
) {
    companion object {
        const val DEFAULT_FEED_AD_FREQUENCY = 7
        const val DEFAULT_GRANTHALAY_AD_FREQUENCY = 6
        const val DEFAULT_JYOTISH_AD_FREQUENCY = 7
        const val DEFAULT_HOME_MAX_NATIVE_ADS = 1
        const val DEFAULT_GRANTHALAY_HOME_MAX_NATIVE_ADS = 1
        const val DEFAULT_FEED_MAX_NATIVE_ADS = 6
        const val DEFAULT_PROFILE_MAX_NATIVE_ADS = 2
        const val DEFAULT_REGISTRATION_MAX_NATIVE_ADS = 1
        const val DEFAULT_JYOTISH_MAX_NATIVE_ADS = 2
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
            AdPlacement.GRANTHALAY_BOOK_DETAIL to true,
            AdPlacement.JYOTISH_ASTROLOGY to true,
            AdPlacement.USER_PROFILE to true,
            AdPlacement.REGISTRATION_SUCCESS to true,
            AdPlacement.AD_CENTER to true,
            // Explicitly disabled surfaces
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
 * Single centralized Ad Controller governing all Smart Native, Banner, Consent,
 * Frequency, Admin Controls, and Reading-Exclusion policies across Shri Sanatanam.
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

    private val GRANTHALAY_PLACEMENTS = listOf(
        AdPlacement.GRANTHALAY_HOME,
        AdPlacement.GRANTHALAY_ALL_BOOKS,
        AdPlacement.GRANTHALAY_CATEGORY,
        AdPlacement.GRANTHALAY_MY_BOOKS,
        AdPlacement.GRANTHALAY_FALLBACK_GRID,
        AdPlacement.GRANTHALAY_SEARCH,
        AdPlacement.GRANTHALAY_HISTORY,
        AdPlacement.GRANTHALAY_BOOK_DETAIL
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
            jyotishAdFrequency = updated.jyotishAdFrequency.coerceAtLeast(1),
            homeMaxNativeAds = updated.homeMaxNativeAds.coerceIn(0, 1),
            granthalayHomeMaxNativeAds = updated.granthalayHomeMaxNativeAds.coerceIn(0, 1),
            feedMaxNativeAds = updated.feedMaxNativeAds.coerceAtLeast(0),
            profileMaxNativeAds = updated.profileMaxNativeAds.coerceIn(0, 2),
            registrationMaxNativeAds = updated.registrationMaxNativeAds.coerceIn(0, 1),
            jyotishMaxNativeAds = updated.jyotishMaxNativeAds.coerceIn(0, 3),
            maxCachedAdsPerPlacement = updated.maxCachedAdsPerPlacement.coerceAtLeast(1),
            readingSectionExcluded = true // Hard global invariant: reading screens never show ads
        )
        if (!currentConfig.adsEnabled || !currentConfig.consentAllowed) {
            NativeAdCache.destroyAll()
            AdCenterManager.releaseAll()
        } else {
            currentConfig.pageEnabled.forEach { (placement, enabled) ->
                if (!enabled || placement.isStrictlyExcluded || placement.isReadingOrPlaybackExperience) {
                    NativeAdCache.destroyPlacement(placement)
                    if (placement == AdPlacement.AD_CENTER) {
                        AdCenterManager.releaseAll()
                    }
                }
            }
        }
    }

    // ---- Central Admin Control API (future remote/admin panel ready) ----

    fun setAdsEnabled(enabled: Boolean) {
        updateConfig { it.copy(adsEnabled = enabled) }
    }

    fun setConsentAllowed(allowed: Boolean) {
        updateConfig { it.copy(consentAllowed = allowed) }
    }

    fun setTestMode(useTestMode: Boolean) {
        updateConfig { it.copy(useTestMode = useTestMode) }
        NativeAdCache.destroyAll()
        AdCenterManager.releaseAll()
    }

    fun setPlacementEnabled(placement: AdPlacement, enabled: Boolean) {
        if (placement.isStrictlyExcluded || placement.isReadingOrPlaybackExperience) return
        updateConfig { cfg ->
            cfg.copy(pageEnabled = cfg.pageEnabled + (placement to enabled))
        }
    }

    fun setHomeAdsEnabled(enabled: Boolean) = setPlacementEnabled(AdPlacement.HOME_MAIN, enabled)

    fun setFeedAdsEnabled(enabled: Boolean) {
        updateConfig { cfg ->
            cfg.copy(
                pageEnabled = cfg.pageEnabled +
                    (AdPlacement.SANGAM_FEED to enabled) +
                    (AdPlacement.SANGAM_COLLECTION to enabled)
            )
        }
    }

    fun setGranthalayAdsEnabled(enabled: Boolean) {
        updateConfig { cfg ->
            val updatedMap = cfg.pageEnabled.toMutableMap()
            GRANTHALAY_PLACEMENTS.forEach { updatedMap[it] = enabled }
            cfg.copy(pageEnabled = updatedMap)
        }
    }

    fun setJyotishAdsEnabled(enabled: Boolean) = setPlacementEnabled(AdPlacement.JYOTISH_ASTROLOGY, enabled)

    fun setProfileAdsEnabled(enabled: Boolean) = setPlacementEnabled(AdPlacement.USER_PROFILE, enabled)

    fun setRegistrationAdsEnabled(enabled: Boolean) =
        setPlacementEnabled(AdPlacement.REGISTRATION_SUCCESS, enabled)

    fun setAdCenterAdsEnabled(enabled: Boolean) =
        setPlacementEnabled(AdPlacement.AD_CENTER, enabled)

    /**
     * Applies a future server/API configuration snapshot while preserving all hard safety locks
     * (reading screens, OTP/login forms, empty/error states remain strictly ad-free).
     */
    fun applyRemoteConfig(snapshot: RemoteAdConfigSnapshot) {
        updateConfig { cfg ->
            val updatedPages = cfg.pageEnabled.toMutableMap()
            snapshot.homeAdsEnabled?.let { updatedPages[AdPlacement.HOME_MAIN] = it }
            snapshot.feedAdsEnabled?.let {
                updatedPages[AdPlacement.SANGAM_FEED] = it
                updatedPages[AdPlacement.SANGAM_COLLECTION] = it
            }
            snapshot.granthalayAdsEnabled?.let { enabled ->
                GRANTHALAY_PLACEMENTS.forEach { updatedPages[it] = enabled }
            }
            snapshot.jyotishAdsEnabled?.let { updatedPages[AdPlacement.JYOTISH_ASTROLOGY] = it }
            snapshot.profileAdsEnabled?.let { updatedPages[AdPlacement.USER_PROFILE] = it }
            snapshot.registrationAdsEnabled?.let { updatedPages[AdPlacement.REGISTRATION_SUCCESS] = it }

            val sanitizedOverrides = cfg.perPlacementUnitOverrides.toMutableMap()
            snapshot.placementUnitOverrides.forEach { (placement, unitId) ->
                if (!placement.isStrictlyExcluded && !placement.isReadingOrPlaybackExperience && unitId.isNotBlank()) {
                    sanitizedOverrides[placement] = unitId.trim()
                }
            }

            cfg.copy(
                adsEnabled = snapshot.globalAdsEnabled ?: cfg.adsEnabled,
                consentAllowed = snapshot.consentAllowed ?: cfg.consentAllowed,
                feedAdFrequency = snapshot.feedAdFrequency ?: cfg.feedAdFrequency,
                granthalayAdFrequency = snapshot.granthalayAdFrequency ?: cfg.granthalayAdFrequency,
                jyotishAdFrequency = snapshot.jyotishAdFrequency ?: cfg.jyotishAdFrequency,
                profileMaxNativeAds = snapshot.profileMaxNativeAds ?: cfg.profileMaxNativeAds,
                registrationMaxNativeAds = snapshot.registrationMaxNativeAds ?: cfg.registrationMaxNativeAds,
                perPlacementUnitOverrides = sanitizedOverrides,
                pageEnabled = updatedPages
            )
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
     * Master gate determining whether a given placement may request or render an ad.
     */
    fun isPlacementAllowed(
        placement: AdPlacement,
        hasContent: Boolean = true,
        isLoading: Boolean = false,
        isError: Boolean = false
    ): Boolean {
        val cfg = currentConfig
        if (!cfg.adsEnabled || !cfg.consentAllowed) return false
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
            AdPlacement.JYOTISH_ASTROLOGY -> cfg.jyotishAdFrequency
            AdPlacement.HOME_MAIN,
            AdPlacement.GRANTHALAY_HOME,
            AdPlacement.GRANTHALAY_BOOK_DETAIL,
            AdPlacement.USER_PROFILE,
            AdPlacement.REGISTRATION_SUCCESS -> Int.MAX_VALUE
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
            AdPlacement.GRANTHALAY_BOOK_DETAIL -> 1
            AdPlacement.SANGAM_FEED -> cfg.feedMaxNativeAds
            AdPlacement.SANGAM_COLLECTION -> cfg.feedMaxNativeAds.coerceAtMost(3)
            AdPlacement.GRANTHALAY_ALL_BOOKS,
            AdPlacement.GRANTHALAY_CATEGORY,
            AdPlacement.GRANTHALAY_MY_BOOKS,
            AdPlacement.GRANTHALAY_FALLBACK_GRID -> 4
            AdPlacement.GRANTHALAY_SEARCH,
            AdPlacement.GRANTHALAY_HISTORY -> 2
            AdPlacement.JYOTISH_ASTROLOGY -> cfg.jyotishMaxNativeAds
            AdPlacement.USER_PROFILE -> cfg.profileMaxNativeAds
            AdPlacement.REGISTRATION_SUCCESS -> cfg.registrationMaxNativeAds
            AdPlacement.AD_CENTER -> 5
            else -> 0
        }
    }

    /**
     * Determines whether a native ad should be inserted immediately AFTER the item at
     * [itemIndexZeroBased] inside a content list of size [totalItems].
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

        // Avoid trailing ad right below the very last item when list size is short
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
     * In debug/test mode, Google's Official Test ID is always enforced regardless of overrides.
     */
    fun resolveNativeAdUnitId(
        placement: AdPlacement,
        hasContent: Boolean = true,
        isLoading: Boolean = false,
        isError: Boolean = false
    ): String? {
        if (!isPlacementAllowed(placement, hasContent, isLoading, isError)) return null
        val cfg = currentConfig
        if (cfg.useTestMode) {
            return AdMobConfiguration.TEST_NATIVE_AD_UNIT_ID
        }
        val override = cfg.perPlacementUnitOverrides[placement]
        if (!override.isNullOrBlank()) {
            return override
        }
        return AdMobConfiguration.resolveAdUnitId(
            placement = placement,
            format = AdFormat.NATIVE_ADVANCED,
            environment = AdEnvironment.PRODUCTION
        )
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
        if (placement == AdPlacement.AD_CENTER) {
            AdCenterManager.releaseAll()
        }
    }

    fun releaseAll() {
        NativeAdCache.destroyAll()
        AdCenterManager.releaseAll()
    }

    internal fun resetForTest(config: AdConfig = AdConfig()) {
        currentConfig = config
        NativeAdCache.destroyAll()
        AdCenterManager.resetForTest()
    }
}
