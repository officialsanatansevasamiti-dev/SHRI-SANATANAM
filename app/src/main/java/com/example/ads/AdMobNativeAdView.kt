package com.example.ads

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.graphics.Color as AndroidColor
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.theme.PoppinsFontFamily
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView

/**
 * Layout density variants for Shri Sanatanam Native Advanced Ads.
 */
enum class NativeAdStyle {
    /** Full feed card with optional media view (Sangam Feed & collections). */
    FEED_MEDIUM,
    /** Compact horizontal sponsored card (Granthalay book listings, home, search, history). */
    LISTING_COMPACT
}

/**
 * Reusable, policy-compliant Google AdMob Native Advanced Ad Composable.
 *
 * Guarantees:
 * - Strictly gated by [AdController.isPlacementAllowed] (reading/empty/error screens never render).
 * - Deduplicates requests via [NativeAdCache] so scrolling never fires duplicate AdMob calls.
 * - Uses official [NativeAdView] + Google AdChoices overlay (`ADCHOICES_TOP_RIGHT`).
 * - Matches Shri Sanatanam's saffron & gold cream palette in both light and dark modes.
 * - Visually distinct from organic book cards and Sangam user posts (clear `Sponsored • Ad` badge,
 *   advertiser attribution, no Like/Namaskar/Share/Save buttons, generous spacing).
 * - Collapses cleanly to 0.dp on load failure with no blank gap or error message.
 * - Never blocks the UI thread and safely clears `NativeAdView` bindings on release.
 */
@Composable
fun SanatanamNativeAd(
    placement: AdPlacement,
    slotKey: String,
    modifier: Modifier = Modifier,
    style: NativeAdStyle = NativeAdStyle.LISTING_COMPACT,
    darkTheme: Boolean = isSystemInDarkTheme(),
    hasContent: Boolean = true,
    isLoadingContent: Boolean = false,
    isErrorContent: Boolean = false,
    testTag: String = "native_ad_${placement.id}"
) {
    val isInspection = LocalInspectionMode.current
    if (isInspection) return

    val allowed = AdController.isPlacementAllowed(
        placement = placement,
        hasContent = hasContent,
        isLoading = isLoadingContent,
        isError = isErrorContent
    )
    if (!allowed) return

    val context = LocalContext.current
    val slotMap by NativeAdCache.slotStates.collectAsStateWithLifecycle()
    val slotState = slotMap[slotKey] ?: NativeAdSlotState.Idle

    LaunchedEffect(placement, slotKey) {
        AdController.loadNativeAdIfNeeded(
            context = context,
            placement = placement,
            slotKey = slotKey
        )
    }

    val isVisible = slotState is NativeAdSlotState.Loaded || slotState is NativeAdSlotState.Loading

    AnimatedVisibility(
        visible = isVisible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        when (slotState) {
            is NativeAdSlotState.Loaded -> {
                val layoutRes = when (style) {
                    NativeAdStyle.FEED_MEDIUM -> R.layout.layout_native_ad_sanatanam
                    NativeAdStyle.LISTING_COMPACT -> R.layout.layout_native_ad_sanatanam_compact
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    key(layoutRes) {
                        AndroidView(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${testTag}_native_view"),
                            factory = { ctx ->
                                @SuppressLint("InflateParams")
                                val adView = LayoutInflater.from(ctx)
                                    .inflate(layoutRes, null, false) as NativeAdView
                                applyNativeAdTheme(adView, darkTheme)
                                bindNativeAdView(adView, slotState.ad, style)
                                adView
                            },
                            update = { adView ->
                                applyNativeAdTheme(adView, darkTheme)
                                if (adView.tag !== slotState.ad) {
                                    bindNativeAdView(adView, slotState.ad, style)
                                }
                            },
                            onRelease = { adView ->
                                runCatching {
                                    // Detach view references cleanly without destroying the cached NativeAd
                                    // (NativeAdCache owns NativeAd.destroy() lifecycle).
                                    adView.tag = null
                                }
                            }
                        )
                    }
                }
            }

            is NativeAdSlotState.Loading -> {
                NativeAdReservedPlaceholder(
                    style = style,
                    darkTheme = darkTheme,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            else -> Unit
        }
    }
}

@Composable
private fun NativeAdReservedPlaceholder(
    style: NativeAdStyle,
    darkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val bgColor = if (darkTheme) Color(0xFF261311) else Color(0xFFFFF8EC)
    val borderColor = if (darkTheme) Color(0x66C49A3E) else Color(0x66D9A84E)
    val shimmerColor = if (darkTheme) Color(0xFF3A1E1A) else Color(0xFFF3E4C8)
    val labelColor = if (darkTheme) Color(0xFFF4C430) else Color(0xFF9A3412)
    val reservedHeight = if (style == NativeAdStyle.FEED_MEDIUM) 164.dp else 112.dp

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .height(reservedHeight)
            .testTag("native_ad_loading_placeholder")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (darkTheme) Color(0xFF472115) else Color(0xFFFFF0D4),
                    border = BorderStroke(0.8.dp, if (darkTheme) Color(0xFFF4C430) else Color(0xFFEA580C))
                ) {
                    Text(
                        text = stringResource(R.string.native_ad_sponsored_label),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = labelColor
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.native_ad_loading_label),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 10.5.sp,
                        color = if (darkTheme) Color(0xFFD9C3A3) else Color(0xFF7A4B2A)
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(shimmerColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.7f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmerColor)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(shimmerColor)
                    )
                }
            }

            if (style == NativeAdStyle.FEED_MEDIUM) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(shimmerColor)
                )
            }
        }
    }
}

internal fun applyNativeAdTheme(adView: NativeAdView, darkTheme: Boolean) {
    adView.setBackgroundResource(
        if (darkTheme) R.drawable.native_ad_card_bg_dark else R.drawable.native_ad_card_bg_light
    )

    val headlineColor = AndroidColor.parseColor(if (darkTheme) "#FFF4E0" else "#3A0C06")
    val bodyColor = AndroidColor.parseColor(if (darkTheme) "#E7D2B8" else "#562315")
    val advertiserColor = AndroidColor.parseColor(if (darkTheme) "#F4C430" else "#7A4B2A")
    val badgeTextColor = AndroidColor.parseColor(if (darkTheme) "#FFF4C2" else "#9A3412")
    val priceColor = AndroidColor.parseColor(if (darkTheme) "#86EFAC" else "#166534")

    adView.findViewById<TextView>(R.id.native_ad_badge)?.apply {
        setBackgroundResource(
            if (darkTheme) R.drawable.native_ad_badge_bg_dark else R.drawable.native_ad_badge_bg_light
        )
        setTextColor(badgeTextColor)
    }
    adView.findViewById<TextView>(R.id.native_ad_headline)?.setTextColor(headlineColor)
    adView.findViewById<TextView>(R.id.native_ad_body)?.setTextColor(bodyColor)
    adView.findViewById<TextView>(R.id.native_ad_advertiser)?.setTextColor(advertiserColor)
    adView.findViewById<TextView>(R.id.native_ad_store)?.setTextColor(advertiserColor)
    adView.findViewById<TextView>(R.id.native_ad_price)?.setTextColor(priceColor)
    adView.findViewById<RatingBar>(R.id.native_ad_stars)?.progressTintList =
        ColorStateList.valueOf(AndroidColor.parseColor(if (darkTheme) "#F4C430" else "#D97706"))
}

internal fun bindNativeAdView(
    adView: NativeAdView,
    nativeAd: NativeAd,
    style: NativeAdStyle,
    showMediaView: Boolean = style == NativeAdStyle.FEED_MEDIUM
) {
    val headlineView = adView.findViewById<TextView>(R.id.native_ad_headline)
    val bodyView = adView.findViewById<TextView>(R.id.native_ad_body)
    val ctaView = adView.findViewById<Button>(R.id.native_ad_cta)
    val iconView = adView.findViewById<ImageView>(R.id.native_ad_icon)
    val advertiserView = adView.findViewById<TextView>(R.id.native_ad_advertiser)
    val starRatingView = adView.findViewById<RatingBar>(R.id.native_ad_stars)
    val storeView = adView.findViewById<TextView>(R.id.native_ad_store)
    val priceView = adView.findViewById<TextView>(R.id.native_ad_price)
    val mediaView = adView.findViewById<MediaView>(R.id.native_ad_media)

    adView.headlineView = headlineView
    adView.bodyView = bodyView
    adView.callToActionView = ctaView
    adView.iconView = iconView
    adView.advertiserView = advertiserView
    adView.starRatingView = starRatingView
    adView.storeView = storeView
    adView.priceView = priceView
    if (mediaView != null) {
        adView.mediaView = mediaView
    }

    headlineView?.text = nativeAd.headline.orEmpty()

    val bodyText = nativeAd.body
    if (!bodyText.isNullOrBlank()) {
        bodyView?.visibility = View.VISIBLE
        bodyView?.text = bodyText
    } else {
        bodyView?.visibility = View.GONE
    }

    val ctaText = nativeAd.callToAction
    if (!ctaText.isNullOrBlank()) {
        ctaView?.visibility = View.VISIBLE
        ctaView?.text = ctaText
    } else {
        ctaView?.visibility = View.GONE
    }

    val icon = nativeAd.icon
    if (icon?.drawable != null) {
        iconView?.setImageDrawable(icon.drawable)
        iconView?.visibility = View.VISIBLE
    } else {
        iconView?.visibility = View.GONE
    }

    val advertiser = nativeAd.advertiser
    if (!advertiser.isNullOrBlank()) {
        advertiserView?.text = advertiser
        advertiserView?.visibility = View.VISIBLE
    } else {
        advertiserView?.visibility = View.GONE
    }

    val rating = nativeAd.starRating
    if (rating != null && rating > 0.0) {
        starRatingView?.rating = rating.toFloat()
        starRatingView?.visibility = View.VISIBLE
    } else {
        starRatingView?.visibility = View.GONE
    }

    val store = nativeAd.store
    if (!store.isNullOrBlank()) {
        storeView?.text = store
        storeView?.visibility = View.VISIBLE
    } else {
        storeView?.visibility = View.GONE
    }

    val price = nativeAd.price
    if (!price.isNullOrBlank()) {
        priceView?.text = price
        priceView?.visibility = View.VISIBLE
    } else {
        priceView?.visibility = View.GONE
    }

    if (mediaView != null && showMediaView) {
        val mediaContent = nativeAd.mediaContent
        if (mediaContent != null && (mediaContent.hasVideoContent() || mediaContent.mainImage != null)) {
            mediaView.mediaContent = mediaContent
            mediaView.setImageScaleType(ImageView.ScaleType.CENTER_CROP)
            mediaView.visibility = View.VISIBLE
        } else {
            mediaView.visibility = View.GONE
        }
    } else if (mediaView != null) {
        mediaView.visibility = View.GONE
    }

    // Required final registration step per Google Mobile Ads SDK specification
    adView.setNativeAd(nativeAd)
    adView.tag = nativeAd
}
