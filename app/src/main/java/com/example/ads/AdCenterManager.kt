package com.example.ads

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.LayoutRes
import com.example.R
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors

/**
 * Five distinct, policy-compliant Google AdMob Native Advanced layout templates
 * displayed inside the dedicated Shri Sanatanam Ad Center.
 *
 * CRITICAL POLICY INVARIANT:
 * Each template maps 1-to-1 to its own unique [slotKey] and its own genuine [NativeAd]
 * instance returned by Google Mobile Ads SDK. A single [NativeAd] is NEVER duplicated
 * across multiple cards or templates.
 */
enum class AdCenterNativeTemplate(
    val slotKey: String,
    @LayoutRes val layoutRes: Int,
    val labelHi: String,
    val labelEn: String,
    val prefersVideo: Boolean,
    val showMediaView: Boolean
) {
    LARGE_IMAGE(
        slotKey = "ad_center_large_image",
        layoutRes = R.layout.layout_native_ad_center_large,
        labelHi = "बड़ा चित्र विज्ञापन",
        labelEn = "Large Image Ad",
        prefersVideo = false,
        showMediaView = true
    ),
    VIDEO_ORIENTED(
        slotKey = "ad_center_video_oriented",
        layoutRes = R.layout.layout_native_ad_center_video,
        labelHi = "वीडियो विज्ञापन",
        labelEn = "Video Ad",
        prefersVideo = true,
        showMediaView = true
    ),
    COMPACT_CARD(
        slotKey = "ad_center_compact_card",
        layoutRes = R.layout.layout_native_ad_center_compact,
        labelHi = "कॉम्पैक्ट कार्ड विज्ञापन",
        labelEn = "Compact Card Ad",
        prefersVideo = false,
        showMediaView = false
    ),
    WIDE_HORIZONTAL(
        slotKey = "ad_center_wide_horizontal",
        layoutRes = R.layout.layout_native_ad_center_wide,
        labelHi = "वाइड हॉरिजॉन्टल विज्ञापन",
        labelEn = "Wide Horizontal Ad",
        prefersVideo = false,
        showMediaView = true
    ),
    PREMIUM_FEATURED(
        slotKey = "ad_center_premium_featured",
        layoutRes = R.layout.layout_native_ad_center_featured,
        labelHi = "प्रीमियम फ़ीचर्ड विज्ञापन",
        labelEn = "Premium Featured Ad",
        prefersVideo = false,
        showMediaView = true
    )
}

/**
 * Centralized lifecycle, caching, cooldown, deduplication, and error manager for
 * the dedicated Shri Sanatanam Ad Center (`AdPlacement.AD_CENTER`).
 *
 * Guarantees:
 * - No incentives, points, forced clicks, or deceptive styling.
 * - At most 1 genuine `NativeAd` per template slot (5 unique slots total).
 * - Deduplicates concurrent load requests across recompositions.
 * - Enforces a strict 60-second cooldown between manual refresh batches.
 * - Uses `applicationContext` exclusively (no Activity memory leaks).
 * - Destroys late-arriving ads if cleared, disabled, or consent revoked while loading.
 * - Exposes clean state for honest empty/offline UI without blank or broken cards.
 */
object AdCenterManager {

    const val MANUAL_REFRESH_COOLDOWN_MILLIS: Long = 60_000L

    private val lock = Any()

    private val slotMap = LinkedHashMap<AdCenterNativeTemplate, NativeAdSlotState>(5)

    private val _slotStates = MutableStateFlow<Map<AdCenterNativeTemplate, NativeAdSlotState>>(emptyMap())
    val slotStates: StateFlow<Map<AdCenterNativeTemplate, NativeAdSlotState>> = _slotStates.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    @Volatile
    private var generation: Long = 0L

    @Volatile
    private var lastBatchLoadAtMillis: Long = 0L

    fun stateFor(template: AdCenterNativeTemplate): NativeAdSlotState = synchronized(lock) {
        slotMap[template] ?: NativeAdSlotState.Idle
    }

    fun loadedCount(): Int = synchronized(lock) {
        slotMap.values.count { it is NativeAdSlotState.Loaded }
    }

    fun anyLoading(): Boolean = synchronized(lock) {
        slotMap.values.any { it is NativeAdSlotState.Loading }
    }

    fun remainingRefreshCooldownMillis(nowMillis: Long = SystemClock.elapsedRealtime()): Long {
        val last = lastBatchLoadAtMillis
        if (last <= 0L) return 0L
        val elapsed = nowMillis - last
        return (MANUAL_REFRESH_COOLDOWN_MILLIS - elapsed).coerceAtLeast(0L)
    }

    /**
     * Loads up to 5 distinct genuine `NativeAd` instances mapped 1-to-1 to the 5 templates.
     *
     * @param forceManualRefresh true when triggered by user tapping Refresh/Retry.
     * @return true if at least one request was started; false if blocked by policy,
     *         already loading, fresh cache already present, or 60-second cooldown active.
     */
    fun loadAvailableAds(
        context: Context,
        forceManualRefresh: Boolean = false,
        nowMillis: Long = SystemClock.elapsedRealtime(),
        dispatchLoader: Boolean = true
    ): Boolean {
        val adUnitId = AdController.resolveNativeAdUnitId(AdPlacement.AD_CENTER)
        if (adUnitId == null) {
            releaseAll()
            return false
        }

        val cfg = AdController.config
        val requestGeneration: Long
        val templatesToLoad = mutableListOf<AdCenterNativeTemplate>()
        val adsToDestroy = mutableListOf<NativeAd>()

        synchronized(lock) {
            if (slotMap.values.any { it is NativeAdSlotState.Loading }) {
                return false
            }

            if (forceManualRefresh) {
                val hasLoadedOrRecentAttempt = lastBatchLoadAtMillis > 0L
                val elapsed = nowMillis - lastBatchLoadAtMillis
                if (hasLoadedOrRecentAttempt && elapsed in 0 until MANUAL_REFRESH_COOLDOWN_MILLIS) {
                    return false
                }
            }

            requestGeneration = generation
            AdCenterNativeTemplate.entries.forEach { template ->
                val existing = slotMap[template]
                val shouldLoadSlot = when (existing) {
                    is NativeAdSlotState.Loading -> false
                    is NativeAdSlotState.Loaded -> {
                        val age = nowMillis - existing.loadedAtMillis
                        if (!forceManualRefresh && age < cfg.adExpirationMillis) {
                            false
                        } else {
                            adsToDestroy += existing.ad
                            true
                        }
                    }
                    is NativeAdSlotState.Failed -> {
                        if (forceManualRefresh) {
                            true
                        } else {
                            val elapsed = nowMillis - existing.failedAtMillis
                            elapsed >= cfg.failureRetryCooldownMillis
                        }
                    }
                    null, NativeAdSlotState.Idle -> true
                }

                if (shouldLoadSlot) {
                    slotMap[template] = NativeAdSlotState.Loading
                    templatesToLoad += template
                }
            }

            if (templatesToLoad.isNotEmpty()) {
                lastBatchLoadAtMillis = nowMillis
            }
        }

        adsToDestroy.forEach { runCatching { it.destroy() } }

        if (templatesToLoad.isEmpty()) {
            return false
        }

        publishSnapshot()

        if (!dispatchLoader) {
            return true
        }

        val appContext = context.applicationContext ?: context
        AdMobManager.runWhenInitialized(appContext) {
            templatesToLoad.forEach { template ->
                startTemplateAdLoader(
                    appContext = appContext,
                    template = template,
                    adUnitId = adUnitId,
                    requestGeneration = requestGeneration
                )
            }
        }
        return true
    }

    private fun startTemplateAdLoader(
        appContext: Context,
        template: AdCenterNativeTemplate,
        adUnitId: String,
        requestGeneration: Long
    ) {
        val stillValid = synchronized(lock) {
            generation == requestGeneration &&
                AdController.isPlacementAllowed(AdPlacement.AD_CENTER) &&
                slotMap[template] is NativeAdSlotState.Loading
        }
        if (!stillValid) return

        val placementLabel = "ad_center:${template.slotKey}"
        AdMobDiagnostics.logAdRequestStarted(
            format = "NATIVE_ADVANCED",
            placement = placementLabel,
            adUnitId = adUnitId,
            networkAvailable = AdMobDiagnostics.isNetworkAvailable(appContext)
        )

        runCatching {
            val videoOptions = VideoOptions.Builder()
                .setStartMuted(true)
                .build()

            val adOptions = NativeAdOptions.Builder()
                .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                .setReturnUrlsForImageAssets(false)
                .setRequestMultipleImages(false)
                .setVideoOptions(videoOptions)
                .build()

            val adLoader = AdLoader.Builder(appContext, adUnitId)
                .forNativeAd { nativeAd ->
                    AdMobDiagnostics.logAdLoadSuccess(
                        format = "NATIVE_ADVANCED",
                        placement = placementLabel,
                        adUnitId = adUnitId,
                        responseInfo = nativeAd.responseInfo
                    )
                    handleTemplateAdLoaded(
                        template = template,
                        nativeAd = nativeAd,
                        requestGeneration = requestGeneration
                    )
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        AdMobDiagnostics.logAdLoadFailed(
                            format = "NATIVE_ADVANCED",
                            placement = placementLabel,
                            adUnitId = adUnitId,
                            loadAdError = adError
                        )
                        handleTemplateAdFailed(
                            template = template,
                            errorCode = adError.code,
                            requestGeneration = requestGeneration
                        )
                    }

                    override fun onAdImpression() {
                        AdMobDiagnostics.logAdImpression(
                            format = "NATIVE_ADVANCED",
                            placement = placementLabel,
                            adUnitId = adUnitId
                        )
                    }

                    override fun onAdClicked() {
                        AdMobDiagnostics.logAdClicked(
                            format = "NATIVE_ADVANCED",
                            placement = placementLabel,
                            adUnitId = adUnitId
                        )
                    }

                    override fun onAdOpened() {
                        AdMobDiagnostics.logAdOpened(
                            format = "NATIVE_ADVANCED",
                            placement = placementLabel,
                            adUnitId = adUnitId
                        )
                    }

                    override fun onAdClosed() {
                        AdMobDiagnostics.logAdClosed(
                            format = "NATIVE_ADVANCED",
                            placement = placementLabel,
                            adUnitId = adUnitId
                        )
                    }
                })
                .withNativeAdOptions(adOptions)
                .build()

            adLoader.loadAd(AdRequest.Builder().build())
        }.onFailure { error ->
            AdMobDiagnostics.logAdLoadFailedException(
                format = "NATIVE_ADVANCED",
                placement = placementLabel,
                adUnitId = adUnitId,
                throwable = error
            )
            handleTemplateAdFailed(
                template = template,
                errorCode = -1,
                requestGeneration = requestGeneration
            )
        }
    }

    private fun handleTemplateAdLoaded(
        template: AdCenterNativeTemplate,
        nativeAd: NativeAd,
        requestGeneration: Long
    ) {
        val now = SystemClock.elapsedRealtime()
        var adToDestroy: NativeAd? = null
        var previousAd: NativeAd? = null

        synchronized(lock) {
            if (generation != requestGeneration || !AdController.isPlacementAllowed(AdPlacement.AD_CENTER)) {
                adToDestroy = nativeAd
            } else {
                val prev = slotMap[template]
                if (prev is NativeAdSlotState.Loaded && prev.ad !== nativeAd) {
                    previousAd = prev.ad
                }
                slotMap[template] = NativeAdSlotState.Loaded(nativeAd, now)
            }
        }

        adToDestroy?.let { runCatching { it.destroy() } }
        previousAd?.let { runCatching { it.destroy() } }
        if (adToDestroy == null) {
            publishSnapshot()
        }
    }

    private fun handleTemplateAdFailed(
        template: AdCenterNativeTemplate,
        errorCode: Int,
        requestGeneration: Long
    ) {
        val now = SystemClock.elapsedRealtime()
        val updated = synchronized(lock) {
            if (generation != requestGeneration) return@synchronized false
            slotMap[template] = NativeAdSlotState.Failed(now, errorCode)
            true
        }
        if (updated) {
            publishSnapshot()
        }
    }

    /**
     * Releases every loaded `NativeAd` cleanly and invalidates any in-flight requests.
     */
    fun releaseAll() {
        val adsToDestroy = mutableListOf<NativeAd>()
        synchronized(lock) {
            generation++
            slotMap.values.forEach { st ->
                if (st is NativeAdSlotState.Loaded) {
                    adsToDestroy += st.ad
                }
            }
            slotMap.clear()
            lastBatchLoadAtMillis = 0L
        }
        adsToDestroy.forEach { runCatching { it.destroy() } }
        publishSnapshot()
    }

    private fun publishSnapshot() {
        val snapshot: Map<AdCenterNativeTemplate, NativeAdSlotState>
        val loading: Boolean
        synchronized(lock) {
            snapshot = LinkedHashMap(slotMap)
            loading = slotMap.values.any { it is NativeAdSlotState.Loading }
        }
        _slotStates.value = snapshot
        _isRefreshing.value = loading
    }

    internal fun resetForTest() {
        releaseAll()
    }

    internal fun seedStateForTest(
        states: Map<AdCenterNativeTemplate, NativeAdSlotState>,
        lastBatchLoadMillis: Long = 0L
    ) {
        synchronized(lock) {
            slotMap.clear()
            slotMap.putAll(states)
            lastBatchLoadAtMillis = lastBatchLoadMillis
        }
        publishSnapshot()
    }
}
