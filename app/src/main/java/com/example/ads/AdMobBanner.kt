package com.example.ads

import android.view.ViewGroup
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.ui.theme.PoppinsFontFamily
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Presentation variants for the surrounding advertisement container.
 *
 * Google's actual AdView creative is NEVER modified, cropped, stretched, overlaid, or redesigned.
 */
enum class BannerContainerStyle {
    /**
     * Refined, saffron-and-gold framed card for primary Home placement with reserved loading space,
     * traditional subtle diamond separators, and crisp "विज्ञापन • Ad" attribution header.
     */
    PREMIUM_FRAME,

    /**
     * Streamlined docked banner container with subtle golden top separator and clean attribution
     * strip matching Shri Sanatanam's cream/ivory or dark maroon palette.
     */
    COMPACT_DOCK
}

/**
 * Reusable Anchored Adaptive Banner Ad Composable.
 *
 * Guarantees:
 * - Never modifies, crops, stretches, overlays, or obscures Google's actual creative.
 * - Uses official anchored adaptive banner sizing calculated from available container width.
 * - Respects [AdController] exclusion rules when [placement] is supplied.
 * - Handles Idle, Loading, Loaded, Refreshed, and Failed states cleanly.
 * - Reserves space while loading in [BannerContainerStyle.PREMIUM_FRAME] to prevent layout shift.
 * - Collapses cleanly to 0.dp on load failure (no broken or empty boxes left on screen).
 * - Lifecycle-aware pause/resume/destroy cleanup to prevent memory leaks.
 * - Guards against devices missing Google Play Services or WebView.
 */
@Composable
fun AdMobBanner(
    modifier: Modifier = Modifier,
    adUnitId: String = AdMobManager.resolveBannerAdUnitId(),
    placement: AdPlacement? = null,
    style: BannerContainerStyle = BannerContainerStyle.COMPACT_DOCK,
    darkTheme: Boolean = isSystemInDarkTheme(),
    showTopDivider: Boolean = true,
    dividerColor: Color = Color(0x40D4AF37),
    backgroundColor: Color = Color.Transparent,
    hasContent: Boolean = true,
    isLoadingContent: Boolean = false,
    isErrorContent: Boolean = false,
    onStateChanged: ((BannerAdState) -> Unit)? = null,
    testTag: String = "admob_banner_container"
) {
    val isInspection = LocalInspectionMode.current
    if (isInspection) return

    if (!AdController.config.adsEnabled || !AdController.config.consentAllowed) {
        return
    }
    if (placement != null && !AdController.isPlacementAllowed(
            placement = placement,
            hasContent = hasContent,
            isLoading = isLoadingContent,
            isError = isErrorContent
        )
    ) {
        return
    }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val adDescription = stringResource(R.string.ad_banner_cd)

    val containerBg = when {
        backgroundColor != Color.Transparent -> backgroundColor
        darkTheme -> Color(0xFF24120F)
        else -> Color(0xFFFFFBF2)
    }
    val innerSurfaceColor = if (darkTheme) Color(0xFF2E1713) else Color(0xFFFFFDF8)
    val goldAccent = if (darkTheme) Color(0xFFF4C430) else Color(0xFFD4AF37)
    val saffronAccent = if (darkTheme) Color(0xFFEA8C3A) else Color(0xFFD97706)
    val badgeBg = if (darkTheme) Color(0xFF422017) else Color(0xFFFFF1D6)
    val badgeText = if (darkTheme) Color(0xFFFDE68A) else Color(0xFF9A3412)
    val mutedText = if (darkTheme) Color(0xFFD6BFA3) else Color(0xFF7A4B2A)
    val shimmerColor = if (darkTheme) Color(0xFF3E211C) else Color(0xFFF5E6C8)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = adDescription }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        val horizontalFramePaddingDp = if (style == BannerContainerStyle.PREMIUM_FRAME) 14 else 0
        val widthDp = remember(maxWidth, horizontalFramePaddingDp) {
            val rawWidth = if (maxWidth.value.isFinite()) maxWidth.value.toInt() else 360
            (rawWidth - (horizontalFramePaddingDp * 2)).coerceAtLeast(320)
        }
        val adSize = remember(context, widthDp) {
            runCatching {
                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
            }.getOrElse { AdSize.BANNER }
        }
        val bannerHeightDp = remember(adSize) {
            adSize.height.coerceAtLeast(50).dp
        }
        val placementLabel = placement?.id ?: testTag

        var bannerState by remember(adUnitId, widthDp) { mutableStateOf<BannerAdState>(BannerAdState.Loading) }
        var hasLoadedOnce by remember(adUnitId, widthDp) { mutableStateOf(false) }
        var refreshCount by remember(adUnitId, widthDp) { mutableIntStateOf(0) }

        LaunchedEffect(bannerState) {
            onStateChanged?.invoke(bannerState)
        }

        val isDisposed = remember(context, adUnitId, widthDp) { AtomicBoolean(false) }
        val adView = remember(context, adUnitId, widthDp) {
            runCatching {
                AdView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                    this.adUnitId = adUnitId
                    setAdSize(adSize)
                    adListener = object : AdListener() {
                        override fun onAdLoaded() {
                            AdMobDiagnostics.logAdLoadSuccess(
                                format = "BANNER",
                                placement = placementLabel,
                                adUnitId = adUnitId,
                                responseInfo = responseInfo
                            )
                            if (!hasLoadedOnce) {
                                hasLoadedOnce = true
                                bannerState = BannerAdState.Loaded
                            } else {
                                refreshCount += 1
                                bannerState = BannerAdState.Refreshed(refreshCount)
                            }
                        }

                        override fun onAdFailedToLoad(adError: LoadAdError) {
                            AdMobDiagnostics.logAdLoadFailed(
                                format = "BANNER",
                                placement = placementLabel,
                                adUnitId = adUnitId,
                                loadAdError = adError
                            )
                            // Keep previously loaded creative visible on transient refresh failures;
                            // collapse completely if the initial load fails.
                            if (!hasLoadedOnce) {
                                bannerState = BannerAdState.Failed(
                                    errorCode = adError.code,
                                    message = adError.message
                                )
                            }
                        }

                        override fun onAdImpression() {
                            AdMobDiagnostics.logAdImpression(
                                format = "BANNER",
                                placement = placementLabel,
                                adUnitId = adUnitId
                            )
                        }

                        override fun onAdClicked() {
                            AdMobDiagnostics.logAdClicked(
                                format = "BANNER",
                                placement = placementLabel,
                                adUnitId = adUnitId
                            )
                        }

                        override fun onAdOpened() {
                            AdMobDiagnostics.logAdOpened(
                                format = "BANNER",
                                placement = placementLabel,
                                adUnitId = adUnitId
                            )
                        }

                        override fun onAdClosed() {
                            AdMobDiagnostics.logAdClosed(
                                format = "BANNER",
                                placement = placementLabel,
                                adUnitId = adUnitId
                            )
                        }
                    }
                }
            }.getOrElse { error ->
                AdMobDiagnostics.logAdLoadFailedException(
                    format = "BANNER",
                    placement = placementLabel,
                    adUnitId = adUnitId,
                    throwable = error
                )
                null
            }
        }

        DisposableEffect(lifecycleOwner, adView, isDisposed) {
            val view = adView
            if (view == null) {
                bannerState = BannerAdState.Failed(-1, "AdView unavailable")
                onDispose { }
            } else {
                AdMobManager.runWhenInitialized(context) {
                    if (!isDisposed.get()) {
                        AdMobDiagnostics.logAdRequestStarted(
                            format = "BANNER",
                            placement = placementLabel,
                            adUnitId = adUnitId,
                            networkAvailable = AdMobDiagnostics.isNetworkAvailable(context)
                        )
                        runCatching {
                            view.loadAd(AdRequest.Builder().build())
                        }.onFailure { error ->
                            AdMobDiagnostics.logAdLoadFailedException(
                                format = "BANNER",
                                placement = placementLabel,
                                adUnitId = adUnitId,
                                throwable = error
                            )
                            if (!hasLoadedOnce) {
                                bannerState = BannerAdState.Failed(-1, error.message ?: "loadAd failed")
                            }
                        }
                    }
                }

                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> runCatching { view.resume() }
                        Lifecycle.Event.ON_PAUSE -> runCatching { view.pause() }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    isDisposed.set(true)
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    runCatching { view.destroy() }
                }
            }
        }

        val isLoaded = bannerState is BannerAdState.Loaded || bannerState is BannerAdState.Refreshed
        val isLoading = bannerState is BannerAdState.Loading
        val shouldShowContainer = adView != null && (
            isLoaded || (style == BannerContainerStyle.PREMIUM_FRAME && isLoading)
            )

        if (style == BannerContainerStyle.PREMIUM_FRAME) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(durationMillis = 220))
            ) {
                if (shouldShowContainer) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = innerSurfaceColor,
                            border = BorderStroke(
                                width = 1.dp,
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        goldAccent.copy(alpha = 0.28f),
                                        saffronAccent.copy(alpha = 0.45f),
                                        goldAccent.copy(alpha = 0.28f)
                                    )
                                )
                            ),
                            shadowElevation = if (darkTheme) 2.dp else 1.5.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("${testTag}_premium_frame")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Subtle top saffron-gold hairline accent
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    goldAccent.copy(alpha = 0.72f),
                                                    saffronAccent.copy(alpha = 0.85f),
                                                    goldAccent.copy(alpha = 0.72f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )

                                // Attribution header strictly above (never overlapping) the ad creative
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    OrnamentalDividerLine(
                                        color = goldAccent.copy(alpha = 0.45f),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TraditionalDiamondDot(color = saffronAccent.copy(alpha = 0.8f))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = badgeBg,
                                        border = BorderStroke(0.6.dp, goldAccent.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = stringResource(R.string.ad_banner_label),
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 9.5.sp,
                                                letterSpacing = 0.3.sp,
                                                color = badgeText
                                            ),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.5.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    TraditionalDiamondDot(color = saffronAccent.copy(alpha = 0.8f))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OrnamentalDividerLine(
                                        color = goldAccent.copy(alpha = 0.45f),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Reserved adaptive banner slot preserving exact Google AdSize aspect ratio
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp)
                                        .padding(bottom = 8.dp)
                                        .height(bannerHeightDp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isLoaded) Color.Transparent else shimmerColor.copy(alpha = 0.5f))
                                        .clipToBounds(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLoading) {
                                        Text(
                                            text = stringResource(R.string.ad_banner_loading),
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Normal,
                                                fontSize = 11.sp,
                                                color = mutedText
                                            ),
                                            modifier = Modifier.testTag("${testTag}_loading")
                                        )
                                    }
                                    val currentAdView = adView
                                    if (currentAdView != null) {
                                        AndroidView(
                                            factory = { currentAdView },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("${testTag}_adview")
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else if (adView != null && isLoading.not() && isLoaded.not()) {
                    // Initial load failed: remain collapsed at 0.dp height (no broken empty frame)
                    Spacer(modifier = Modifier.height(0.dp))
                }
            }
        } else if (adView != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isLoaded) containerBg else Color.Transparent)
                    .animateContentSize(animationSpec = tween(durationMillis = 200))
            ) {
                if (isLoaded && showTopDivider) {
                    HorizontalDivider(thickness = 0.8.dp, color = dividerColor)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.ad_banner_label),
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 9.sp,
                                color = mutedText.copy(alpha = 0.85f)
                            )
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isLoaded) bannerHeightDp else 0.dp)
                        .clipToBounds(),
                    contentAlignment = Alignment.Center
                ) {
                    AndroidView(
                        factory = { adView },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun OrnamentalDividerLine(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.height(1.dp)
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = size.height
        )
    }
}

@Composable
private fun TraditionalDiamondDot(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.size(5.dp)
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val path = Path().apply {
            moveTo(cx, 0f)
            lineTo(size.width, cy)
            lineTo(cx, size.height)
            lineTo(0f, cy)
            close()
        }
        drawPath(path = path, color = color)
    }
}
