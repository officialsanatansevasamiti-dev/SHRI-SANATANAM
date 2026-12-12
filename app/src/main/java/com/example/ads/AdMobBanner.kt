package com.example.ads

import android.view.ViewGroup
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * Reusable Anchored Adaptive Banner Ad Composable.
 *
 * - Occupies 0.dp height until an ad is successfully loaded (no blank gap when offline or failed).
 * - Automatically cleans up its AdView on lifecycle pause/resume/dispose.
 * - Guards against devices missing Play Services / WebView so the app never crashes.
 */
@Composable
fun AdMobBanner(
    modifier: Modifier = Modifier,
    adUnitId: String = AdMobManager.resolveBannerAdUnitId(),
    showTopDivider: Boolean = true,
    dividerColor: Color = Color(0x26D4AF37),
    backgroundColor: Color = Color.Transparent,
    testTag: String = "admob_banner_container"
) {
    val isInspection = LocalInspectionMode.current
    if (isInspection) return

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        val widthDp = remember(maxWidth) {
            maxWidth.value.toInt().coerceAtLeast(320)
        }
        val adSize = remember(context, widthDp) {
            runCatching {
                AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
            }.getOrElse { AdSize.BANNER }
        }
        val bannerHeightDp = remember(adSize) {
            adSize.height.coerceAtLeast(50).dp
        }

        var isAdLoaded by remember(adUnitId, widthDp) { mutableStateOf(false) }

        val adView = remember(context, adUnitId, widthDp) {
            AdMobManager.initializeOnce(context)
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
                            isAdLoaded = true
                        }

                        override fun onAdFailedToLoad(adError: LoadAdError) {
                            isAdLoaded = false
                        }
                    }
                    loadAd(AdRequest.Builder().build())
                }
            }.getOrNull()
        }

        DisposableEffect(lifecycleOwner, adView) {
            val view = adView
            if (view == null) {
                onDispose { }
            } else {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> runCatching { view.resume() }
                        Lifecycle.Event.ON_PAUSE -> runCatching { view.pause() }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                    runCatching { view.destroy() }
                }
            }
        }

        if (adView != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isAdLoaded) backgroundColor else Color.Transparent)
                    .animateContentSize()
            ) {
                if (isAdLoaded && showTopDivider) {
                    HorizontalDivider(thickness = 0.8.dp, color = dividerColor)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isAdLoaded) bannerHeightDp else 0.dp)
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
