package com.example.ads

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.util.NetworkBandwidthHelper
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.VideoOptions
import com.google.android.gms.ads.nativead.AdChoicesView
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView

private val nativeMainHandler = Handler(Looper.getMainLooper())

/**
 * Lightweight in-memory pool for Native Advanced ads so scrolled lists keep smooth cards
 * without leaking memory. Ad Center uses forceFresh=true on manual refresh for always-new ads.
 */
object SanatanamNativePool {
    private const val MAX_CACHED_SLOTS = 8
    private val cache = object : LinkedHashMap<String, NativeAd>(8, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, NativeAd>?): Boolean {
            if (size > MAX_CACHED_SLOTS) {
                try {
                    eldest?.value?.destroy()
                } catch (_: Throwable) {
                }
                return true
            }
            return false
        }
    }

    @Synchronized
    fun get(slotKey: String): NativeAd? = cache[slotKey]

    @Synchronized
    fun put(slotKey: String, ad: NativeAd) {
        val previous = cache.put(slotKey, ad)
        if (previous != null && previous !== ad) {
            try {
                previous.destroy()
            } catch (_: Throwable) {
            }
        }
    }

    @Synchronized
    fun evictByPrefix(prefix: String) {
        val iterator = cache.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (entry.key.startsWith(prefix)) {
                try {
                    entry.value.destroy()
                } catch (_: Throwable) {
                }
                iterator.remove()
            }
        }
    }

    @Synchronized
    fun releaseAll() {
        cache.values.forEach { ad ->
            try {
                ad.destroy()
            } catch (_: Throwable) {
            }
        }
        cache.clear()
    }
}

@Composable
fun SanatanamNativeAd(
    placement: AdPlacement,
    slotKey: String,
    style: NativeAdStyle = NativeAdStyle.FEED_MEDIUM,
    adUnitId: String = SanatanamAdConfig.effectiveNativeAdUnitId(
        preferVideoTestAd = (style == NativeAdStyle.VIDEO_CARD)
    ),
    secondaryAdUnitId: String = SanatanamAdConfig.SECONDARY_AD_UNIT_ID,
    tertiaryAdUnitId: String = SanatanamAdConfig.TERTIARY_AD_UNIT_ID,
    allowSlimBannerFallback: Boolean = (placement != AdPlacement.AD_CENTER),
    isDarkTheme: Boolean = false,
    hasContent: Boolean = true,
    isLoadingContent: Boolean = false,
    isErrorContent: Boolean = false,
    refreshKey: Int = 0,
    forceFresh: Boolean = false,
    testTag: String = "sanatanam_native_ad",
    onLoadStateChanged: ((AdLoadState) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effectiveKey = if (refreshKey > 0) "${slotKey}_r$refreshKey" else slotKey
    val allowVideoOnNetwork = remember(context) {
        NetworkBandwidthHelper.shouldAllowHeavyVideoAds(context)
    }
    val maxWaterfall = remember(context, forceFresh) {
        if (forceFresh) 2 else NetworkBandwidthHelper.maxNativeWaterfallAttempts(context)
    }
    val isConstrainedNet = remember(context) {
        NetworkBandwidthHelper.isConstrainedNetwork(context)
    }

    val candidateUnits = remember(adUnitId, secondaryAdUnitId, tertiaryAdUnitId, style, allowVideoOnNetwork, maxWaterfall) {
        val raw = if (com.example.BuildConfig.DEBUG) {
            listOf(
                SanatanamAdConfig.effectiveNativeAdUnitId(
                    preferVideoTestAd = (style == NativeAdStyle.VIDEO_CARD) && allowVideoOnNetwork
                )
            )
        } else {
            listOf(adUnitId, secondaryAdUnitId, tertiaryAdUnitId)
                .filter { it.isNotBlank() }
                .distinct()
        }
        if (maxWaterfall <= 0) emptyList() else raw.take(maxWaterfall)
    }

    var nativeAd by remember(effectiveKey, forceFresh) {
        mutableStateOf(if (forceFresh) null else SanatanamNativePool.get(effectiveKey))
    }
    var useSlimBannerFallback by remember(effectiveKey, forceFresh) { mutableStateOf(false) }
    var loadState by remember(effectiveKey, forceFresh) {
        mutableStateOf(
            if (nativeAd != null) AdLoadState.LOADED else AdLoadState.LOADING
        )
    }

    val eligible = hasContent && !isLoadingContent && !isErrorContent && candidateUnits.isNotEmpty()
    val effectiveBannerFallback = allowSlimBannerFallback && !isConstrainedNet

    DisposableEffect(context, effectiveKey, candidateUnits, eligible, forceFresh, effectiveBannerFallback) {
        var cancelled = false
        if (!eligible) {
            if (candidateUnits.isEmpty()) {
                loadState = AdLoadState.FAILED
                onLoadStateChanged?.invoke(AdLoadState.FAILED)
            }
            return@DisposableEffect onDispose { cancelled = true }
        }

        val existing = if (forceFresh) null else SanatanamNativePool.get(effectiveKey)
        if (existing != null) {
            nativeAd = existing
            useSlimBannerFallback = false
            loadState = AdLoadState.LOADED
            onLoadStateChanged?.invoke(AdLoadState.LOADED)
            return@DisposableEffect onDispose { cancelled = true }
        }

        val activeCandidates = candidateUnits.filterNot { SanatanamAdFormatCache.isMarkedNonNative(it) }
        if (activeCandidates.isEmpty()) {
            val bannerFallbackId = SanatanamAdConfig.effectiveBannerAdUnitId()
            if (effectiveBannerFallback && bannerFallbackId.isNotBlank()) {
                useSlimBannerFallback = true
                loadState = AdLoadState.LOADING
            } else {
                loadState = AdLoadState.FAILED
                onLoadStateChanged?.invoke(AdLoadState.FAILED)
            }
            return@DisposableEffect onDispose { cancelled = true }
        }

        loadState = AdLoadState.LOADING
        onLoadStateChanged?.invoke(AdLoadState.LOADING)

        SanatanamAdSdk.initializeOnce(context) {
            if (cancelled) return@initializeOnce
            loadNativeWithFallback(
                context = context,
                candidates = activeCandidates,
                attemptIndex = 0,
                onLoaded = { loadedAd ->
                    if (cancelled) {
                        try {
                            loadedAd.destroy()
                        } catch (_: Throwable) {
                        }
                        return@loadNativeWithFallback
                    }
                    SanatanamNativePool.put(effectiveKey, loadedAd)
                    nativeAd = loadedAd
                    useSlimBannerFallback = false
                    loadState = AdLoadState.LOADED
                    onLoadStateChanged?.invoke(AdLoadState.LOADED)
                },
                onAllFailed = { shouldTryBannerFallback ->
                    if (cancelled) return@loadNativeWithFallback
                    val bannerFallbackId = SanatanamAdConfig.effectiveBannerAdUnitId()
                    if (shouldTryBannerFallback && effectiveBannerFallback && bannerFallbackId.isNotBlank()) {
                        useSlimBannerFallback = true
                    } else {
                        loadState = AdLoadState.FAILED
                        onLoadStateChanged?.invoke(AdLoadState.FAILED)
                    }
                }
            )
        }

        onDispose {
            cancelled = true
        }
    }

    val currentAd = nativeAd
    if (eligible && useSlimBannerFallback) {
        SanatanamBannerAd(
            adUnitId = SanatanamAdConfig.effectiveBannerAdUnitId(),
            placement = placement,
            style = BannerContainerStyle.COMPACT_BAR,
            sizeMode = BannerSizeMode.COMPACT_BANNER,
            backgroundColor = Color.Transparent,
            isDarkTheme = isDarkTheme,
            refreshKey = refreshKey,
            testTag = "${testTag}_slim_fallback",
            onLoadStateChanged = { st ->
                loadState = st
                onLoadStateChanged?.invoke(st)
            },
            modifier = modifier
        )
    } else {
        AnimatedVisibility(
            visible = eligible && currentAd != null && loadState == AdLoadState.LOADED,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (currentAd != null) {
                AndroidView(
                    modifier = modifier
                        .fillMaxWidth()
                        .testTag(testTag),
                    factory = { ctx ->
                        val layoutRes = when (style) {
                            NativeAdStyle.FEED_MEDIUM -> R.layout.layout_native_ad_sanatanam
                            NativeAdStyle.LISTING_COMPACT -> R.layout.layout_native_ad_sanatanam_compact
                            NativeAdStyle.VIDEO_CARD -> R.layout.layout_native_ad_video_card
                            NativeAdStyle.CENTER_FEATURED -> R.layout.layout_native_ad_center_featured
                        }
                        val adView = LayoutInflater.from(ctx).inflate(layoutRes, null) as NativeAdView
                        bindNativeAdView(adView, currentAd, style, isDarkTheme)
                        adView
                    },
                    update = { adView ->
                        bindNativeAdView(adView, currentAd, style, isDarkTheme)
                    }
                )
            }
        }
    }
}

private fun loadNativeWithFallback(
    context: Context,
    candidates: List<String>,
    attemptIndex: Int,
    sawRecoverableFailure: Boolean = false,
    onLoaded: (NativeAd) -> Unit,
    onAllFailed: (shouldTryBannerFallback: Boolean) -> Unit
) {
    if (attemptIndex >= candidates.size) {
        onAllFailed(sawRecoverableFailure)
        return
    }
    val adUnitId = candidates[attemptIndex]
    nativeMainHandler.post {
        try {
            // Respect SDK video rules: start muted, expose SDK playback controls, never force-autoplay with sound
            val videoOptions = VideoOptions.Builder()
                .setStartMuted(true)
                .setCustomControlsRequested(false)
                .build()

            val options = NativeAdOptions.Builder()
                .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                .setVideoOptions(videoOptions)
                .build()

            val loader = AdLoader.Builder(context.applicationContext, adUnitId)
                .forNativeAd { ad ->
                    Log.d("SanatanamNativeAd", "Native loaded: $adUnitId (hasVideo=${ad.mediaContent?.hasVideoContent() == true})")
                    onLoaded(ad)
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        val isMismatch = SanatanamAdFormatCache.isFormatMismatchMessage(error.message) ||
                            error.code == 1 // ERROR_CODE_INVALID_REQUEST (often returned on wrong ad unit type)
                        val isNetworkError = error.code == 2 // ERROR_CODE_NETWORK_ERROR
                        if (isMismatch) {
                            SanatanamAdFormatCache.markNonNative(adUnitId)
                        }
                        Log.w(
                            "SanatanamNativeAd",
                            "Native failed ($adUnitId): code=${error.code}, mismatch=$isMismatch, network=$isNetworkError, message=${error.message}"
                        )
                        val canFailover = !isNetworkError
                        if (canFailover && attemptIndex + 1 < candidates.size) {
                            loadNativeWithFallback(
                                context = context,
                                candidates = candidates,
                                attemptIndex = attemptIndex + 1,
                                sawRecoverableFailure = true,
                                onLoaded = onLoaded,
                                onAllFailed = onAllFailed
                            )
                        } else {
                            onAllFailed(sawRecoverableFailure || canFailover)
                        }
                    }
                })
                .withNativeAdOptions(options)
                .build()

            loader.loadAd(SanatanamAdSdk.buildAdRequest())
        } catch (t: Throwable) {
            Log.e("SanatanamNativeAd", "Native load exception ($adUnitId): ${t.message}", t)
            onAllFailed(true)
        }
    }
}

private fun bindNativeAdView(
    adView: NativeAdView,
    nativeAd: NativeAd,
    style: NativeAdStyle,
    isDarkTheme: Boolean
) {
    adView.setBackgroundResource(
        if (isDarkTheme) R.drawable.native_ad_card_bg_dark else R.drawable.native_ad_card_bg_light
    )

    val headlineColor = if (isDarkTheme) 0xFFFFF5E1.toInt() else 0xFF2B1B17.toInt()
    val bodyColor = if (isDarkTheme) 0xFFD9C7B2.toInt() else 0xFF523E34.toInt()
    val mutedColor = if (isDarkTheme) 0xFFB8A38C.toInt() else 0xFF6B5344.toInt()
    val badgeColor = if (isDarkTheme) 0xFFFFD87A.toInt() else 0xFF7A1C12.toInt()

    adView.findViewById<TextView?>(R.id.ad_badge)?.apply {
        setBackgroundResource(
            if (isDarkTheme) R.drawable.native_ad_badge_bg_dark else R.drawable.native_ad_badge_bg_light
        )
        setTextColor(badgeColor)
        if (style == NativeAdStyle.VIDEO_CARD) {
            val hasVideo = nativeAd.mediaContent?.hasVideoContent() == true
            text = adView.context.getString(
                if (hasVideo) R.string.native_ad_video_label else R.string.native_ad_sponsored_label
            )
        }
    }

    adView.adChoicesView = adView.findViewById<AdChoicesView?>(R.id.ad_choices)

    val headlineView = adView.findViewById<TextView?>(R.id.ad_headline)
    headlineView?.apply {
        text = nativeAd.headline.orEmpty()
        setTextColor(headlineColor)
    }
    adView.headlineView = headlineView

    val bodyView = adView.findViewById<TextView?>(R.id.ad_body)
    bodyView?.apply {
        val body = nativeAd.body
        if (body.isNullOrBlank()) {
            visibility = View.GONE
        } else {
            text = body
            setTextColor(bodyColor)
            visibility = View.VISIBLE
        }
    }
    adView.bodyView = bodyView

    val advertiserView = adView.findViewById<TextView?>(R.id.ad_advertiser)
    advertiserView?.apply {
        val advertiser = nativeAd.advertiser
        if (advertiser.isNullOrBlank()) {
            visibility = View.INVISIBLE
        } else {
            text = advertiser
            setTextColor(mutedColor)
            visibility = View.VISIBLE
        }
    }
    adView.advertiserView = advertiserView

    val iconView = adView.findViewById<ImageView?>(R.id.ad_app_icon)
    iconView?.apply {
        val icon = nativeAd.icon
        if (icon == null) {
            visibility = View.GONE
        } else {
            setImageDrawable(icon.drawable)
            visibility = View.VISIBLE
        }
    }
    adView.iconView = iconView

    val mediaView = adView.findViewById<MediaView?>(R.id.ad_media)
    mediaView?.apply {
        val mediaContent = nativeAd.mediaContent
        if (mediaContent != null) {
            setImageScaleType(ImageView.ScaleType.CENTER_CROP)
            setMediaContent(mediaContent)
            visibility = View.VISIBLE
        } else {
            visibility = View.GONE
        }
    }
    adView.mediaView = mediaView

    val starsView = adView.findViewById<RatingBar?>(R.id.ad_stars)
    starsView?.apply {
        val rating = nativeAd.starRating
        if (rating == null || rating <= 0.0) {
            visibility = View.GONE
        } else {
            this.rating = rating.toFloat()
            visibility = View.VISIBLE
        }
    }
    adView.starRatingView = starsView

    val storePriceView = adView.findViewById<TextView?>(R.id.ad_store_price)
    storePriceView?.apply {
        val info = listOfNotNull(nativeAd.store, nativeAd.price)
            .filter { it.isNotBlank() }
            .joinToString(" • ")
        text = info
        setTextColor(mutedColor)
        visibility = if (info.isBlank()) View.GONE else View.VISIBLE
    }
    adView.storeView = storePriceView

    val ctaView = adView.findViewById<Button?>(R.id.ad_call_to_action)
    ctaView?.apply {
        val cta = nativeAd.callToAction
        if (cta.isNullOrBlank()) {
            visibility = View.GONE
        } else {
            text = cta
            visibility = View.VISIBLE
        }
    }
    adView.callToActionView = ctaView

    adView.setNativeAd(nativeAd)
}
