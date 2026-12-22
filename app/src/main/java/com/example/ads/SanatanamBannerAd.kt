package com.example.ads

import android.content.Context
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
import com.example.ui.theme.PoppinsFontFamily
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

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
    var loadState by remember(adUnitId, refreshKey) { mutableStateOf(AdLoadState.LOADING) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .testTag(testTag)
    ) {
        val adWidthDp = maxWidth.value.toInt().coerceAtLeast(320)
        val adSize = remember(context, adWidthDp) {
            resolveAnchoredBannerSize(context, adWidthDp)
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
                        loadState = AdLoadState.LOADED
                        onLoadStateChanged?.invoke(AdLoadState.LOADED)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loadState = AdLoadState.FAILED
                        onLoadStateChanged?.invoke(AdLoadState.FAILED)
                    }
                }
            }
        }

        DisposableEffect(adView, refreshKey) {
            onLoadStateChanged?.invoke(AdLoadState.LOADING)
            SanatanamAdSdk.initializeOnce(context) {
                adView.post {
                    try {
                        adView.loadAd(SanatanamAdSdk.buildAdRequest())
                    } catch (_: Throwable) {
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
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, borderClr),
                    shadowElevation = if (isDarkTheme) 0.dp else 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = badgeBg,
                                border = BorderStroke(0.6.dp, BannerGoldLight.copy(alpha = 0.8f))
                            ) {
                                Text(
                                    text = "${stringResource(R.string.ad_banner_label)} • ${stringResource(R.string.ad_banner_label_en)}",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        color = badgeText
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            if (placement == AdPlacement.AD_CENTER) {
                                Text(
                                    text = "Live",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 9.5.sp,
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
                    HorizontalDivider(thickness = 0.8.dp, color = dividerColor)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(backgroundColor)
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${stringResource(R.string.ad_banner_label)} • ${stringResource(R.string.ad_banner_label_en)}",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 9.sp,
                                color = badgeText.copy(alpha = 0.78f)
                            ),
                            modifier = Modifier.padding(bottom = 2.dp)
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

private fun resolveAnchoredBannerSize(context: Context, widthDp: Int): AdSize {
    return try {
        val adaptive = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
        if (adaptive.width > 0 && adaptive.height > 0) adaptive else AdSize.BANNER
    } catch (_: Throwable) {
        AdSize.BANNER
    }
}
