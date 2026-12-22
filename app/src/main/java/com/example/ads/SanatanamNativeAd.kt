package com.example.ads

import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.AdChoicesView
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * Lightweight in-memory pool for Native Advanced ads so scrolled lists keep smooth cards
 * without leaking memory. Ad Center uses forceFresh=true on manual refresh for always-new ads.
 */
object SanatanamNativePool {
    private const val MAX_CACHED_SLOTS = 32
    private val cache = object : LinkedHashMap<String, NativeAd>(16, 0.75f, true) {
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
    adUnitId: String = SanatanamAdConfig.NATIVE_FEED_AD_UNIT_ID,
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

    var nativeAd by remember(effectiveKey, forceFresh) {
        mutableStateOf(if (forceFresh) null else SanatanamNativePool.get(effectiveKey))
    }
    var loadState by remember(effectiveKey, forceFresh) {
        mutableStateOf(
            if (nativeAd != null) AdLoadState.LOADED else AdLoadState.LOADING
        )
    }

    val eligible = hasContent && !isLoadingContent && !isErrorContent

    DisposableEffect(context, effectiveKey, adUnitId, eligible, forceFresh) {
        var cancelled = false
        if (!eligible) {
            return@DisposableEffect onDispose { cancelled = true }
        }

        val existing = if (forceFresh) null else SanatanamNativePool.get(effectiveKey)
        if (existing != null) {
            nativeAd = existing
            loadState = AdLoadState.LOADED
            onLoadStateChanged?.invoke(AdLoadState.LOADED)
            return@DisposableEffect onDispose { cancelled = true }
        }

        loadState = AdLoadState.LOADING
        onLoadStateChanged?.invoke(AdLoadState.LOADING)

        SanatanamAdSdk.initializeOnce(context) {
            if (cancelled) return@initializeOnce
            loadNativeAd(
                context = context,
                adUnitId = adUnitId,
                onLoaded = { loadedAd ->
                    if (cancelled) {
                        try {
                            loadedAd.destroy()
                        } catch (_: Throwable) {
                        }
                        return@loadNativeAd
                    }
                    SanatanamNativePool.put(effectiveKey, loadedAd)
                    nativeAd = loadedAd
                    loadState = AdLoadState.LOADED
                    onLoadStateChanged?.invoke(AdLoadState.LOADED)
                },
                onFailed = {
                    if (!cancelled) {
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
                        NativeAdStyle.CENTER_FEATURED -> R.layout.layout_native_ad_center_featured
                    }
                    val adView = LayoutInflater.from(ctx).inflate(layoutRes, null) as NativeAdView
                    bindNativeAdView(adView, currentAd, isDarkTheme)
                    adView
                },
                update = { adView ->
                    bindNativeAdView(adView, currentAd, isDarkTheme)
                }
            )
        }
    }
}

private fun loadNativeAd(
    context: Context,
    adUnitId: String,
    onLoaded: (NativeAd) -> Unit,
    onFailed: () -> Unit
) {
    try {
        val options = NativeAdOptions.Builder()
            .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
            .build()

        val loader = AdLoader.Builder(context.applicationContext, adUnitId)
            .forNativeAd { ad -> onLoaded(ad) }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    onFailed()
                }
            })
            .withNativeAdOptions(options)
            .build()

        loader.loadAd(SanatanamAdSdk.buildAdRequest())
    } catch (_: Throwable) {
        onFailed()
    }
}

private fun bindNativeAdView(
    adView: NativeAdView,
    nativeAd: NativeAd,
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
