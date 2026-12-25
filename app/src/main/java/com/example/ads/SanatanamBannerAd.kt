package com.example.ads

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.util.NetworkBandwidthHelper
import com.example.ui.theme.PoppinsFontFamily
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

private const val BANNER_TAG = "SanatanamBannerAd"
private val bannerMainHandler = Handler(Looper.getMainLooper())
private val BannerGoldLight = Color(0xFFD4AF37)
private val BannerMaroon = Color(0xFF7A1C12)
private val BannerCreamCard = Color(0xFFFFFBF2)
private val BannerDarkCard = Color(0xFF241612)
private val BannerDarkBorder = Color(0xFF6D4B28)

@Composable
fun SanatanamBannerAd(
    adUnitId: String = SanatanamAdConfig.BANNER_HOME_AD_UNIT_ID,
    placement: AdPlacement = AdPlacement.HOME_MAIN,
    style: BannerContainerStyle = BannerContainerStyle.COMPACT_BAR,
    sizeMode: BannerSizeMode = BannerSizeMode.COMPACT_BANNER,
    backgroundColor: Color = Color(0xFFFFF8EC),
    dividerColor: Color = BannerGoldLight.copy(alpha = 0.4f),
    isDarkTheme: Boolean = false,
    refreshKey: Int = 0,
    keepSpaceWhileLoading: Boolean = false,
    testTag: String = "sanatanam_banner_ad",
    onLoadStateChanged: ((AdLoadState) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var loadState by remember(adUnitId, sizeMode, refreshKey) { mutableStateOf(AdLoadState.LOADING) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .testTag(testTag)
    ) {
        val adWidthDp = maxWidth.value.toInt().coerceAtLeast(320)
        val adSize = remember(context, adWidthDp, sizeMode) {
            resolveBannerSize(context, adWidthDp, sizeMode)
        }

        val adView = remember(context, adUnitId, adSize, refreshKey) {
            AdView(context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setAdSize(adSize)
                this.adUnitId = adUnitId
                contentDescription = context.getString(R.string.ad_banner_cd)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        Log.d(BANNER_TAG, "Banner loaded (${placement.name}, $sizeMode): $adUnitId")
                        loadState = AdLoadState.LOADED
                        onLoadStateChanged?.invoke(AdLoadState.LOADED)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        if (SanatanamAdFormatCache.isFormatMismatchMessage(error.message)) {
                            SanatanamAdFormatCache.markNonBanner(adUnitId)
                        }
                        Log.w(
                            BANNER_TAG,
                            "Banner failed (${placement.name}, $adUnitId): code=${error.code}, domain=${error.domain}, message=${error.message}"
                        )
                        loadState = AdLoadState.FAILED
                        onLoadStateChanged?.invoke(AdLoadState.FAILED)
                    }
                }
            }
        }

        DisposableEffect(adView, adUnitId, refreshKey) {
            if (adUnitId.isBlank() || !NetworkBandwidthHelper.isOnline(context)) {
                loadState = AdLoadState.FAILED
                onLoadStateChanged?.invoke(AdLoadState.FAILED)
                return@DisposableEffect onDispose {}
            }
            var disposed = false
            onLoadStateChanged?.invoke(AdLoadState.LOADING)
            SanatanamAdSdk.initializeOnce(context) {
                bannerMainHandler.post {
                    if (disposed) return@post
                    try {
                        adView.loadAd(SanatanamAdSdk.buildAdRequest())
                    } catch (t: Throwable) {
                        Log.e(BANNER_TAG, "Banner load exception: ${t.message}", t)
                        loadState = AdLoadState.FAILED
                        onLoadStateChanged?.invoke(AdLoadState.FAILED)
                    }
                }
            }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> adView.resume()
                    Lifecycle.Event.ON_PAUSE -> adView.pause()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)

            onDispose {
                disposed = true
                lifecycleOwner.lifecycle.removeObserver(observer)
                try {
                    adView.destroy()
                } catch (_: Throwable) {
                }
            }
        }

        val shouldShowContainer = loadState == AdLoadState.LOADED ||
            (keepSpaceWhileLoading && loadState == AdLoadState.LOADING)

        AnimatedVisibility(
            visible = shouldShowContainer,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val cardBg = if (isDarkTheme) BannerDarkCard else BannerCreamCard
            val borderClr = if (isDarkTheme) BannerDarkBorder else BannerGoldLight.copy(alpha = 0.65f)
            val badgeBg = if (isDarkTheme) Color(0xFF3A2417) else Color(0xFFFFF1D6)
            val badgeText = if (isDarkTheme) Color(0xFFFFD87A) else BannerMaroon

            if (style == BannerContainerStyle.PREMIUM_FRAME) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = cardBg,
                    border = BorderStroke(0.9.dp, borderClr),
                    shadowElevation = if (isDarkTheme) 0.dp else 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = badgeBg,
                                border = BorderStroke(0.5.dp, BannerGoldLight.copy(alpha = 0.8f))
                            ) {
                                Text(
                                    text = "${stringResource(R.string.ad_banner_label)} • ${stringResource(R.string.ad_banner_label_en)}",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 8.5.sp,
                                        color = badgeText
                                    ),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                            if (placement == AdPlacement.AD_CENTER) {
                                Text(
                                    text = "Live",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.sp,
                                        color = Color(0xFF2E7D32)
                                    )
                                )
                            }
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            AndroidView(
                                factory = { adView },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 0.5.dp, color = dividerColor)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(backgroundColor)
                            .padding(vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${stringResource(R.string.ad_banner_label)} • ${stringResource(R.string.ad_banner_label_en)}",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 8.sp,
                                lineHeight = 10.sp,
                                color = badgeText.copy(alpha = 0.68f)
                            ),
                            modifier = Modifier.padding(bottom = 1.dp)
                        )
                        AndroidView(
                            factory = { adView },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

private fun resolveBannerSize(
    context: Context,
    widthDp: Int,
    sizeMode: BannerSizeMode
): AdSize {
    return when (sizeMode) {
        BannerSizeMode.COMPACT_BANNER -> AdSize.BANNER
        BannerSizeMode.LARGE_BANNER -> AdSize.LARGE_BANNER
        BannerSizeMode.ADAPTIVE_BANNER -> try {
            val adaptive = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
            if (adaptive.width > 0 && adaptive.height > 0) adaptive else AdSize.BANNER
        } catch (_: Throwable) {
            AdSize.BANNER
        }
    }
}
