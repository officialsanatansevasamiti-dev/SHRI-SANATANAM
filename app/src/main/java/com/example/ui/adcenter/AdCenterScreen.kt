package com.example.ui.adcenter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.AdCenterManager
import com.example.ads.AdCenterNativeTemplate
import com.example.ads.AdController
import com.example.ads.AdMobBanner
import com.example.ads.AdMobConfiguration
import com.example.ads.AdPlacement
import com.example.ads.AdFormat
import com.example.ads.BannerContainerStyle
import com.example.ads.NativeAdSlotState
import com.example.ads.NativeAdStyle
import com.example.ads.applyNativeAdTheme
import com.example.ads.bindNativeAdView
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.google.android.gms.ads.nativead.NativeAdView
import kotlinx.coroutines.launch

/**
 * Dedicated full-screen Advertisement Center ("Ad Center | विज्ञापन केंद्र").
 *
 * Strictly dedicated to genuinely available Google AdMob ads — NO feed posts,
 * books, religious articles, rewards, incentives, or forced clicks.
 * Supports Light & Dark themes, honest empty/offline state, 5 distinct Native
 * Advanced templates (each bound to its own unique NativeAd instance), an
 * anchored adaptive Banner ad, and an honest informational note on Interstitial
 * frequency policy.
 */
@Composable
fun AdCenterScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    initialDarkTheme: Boolean = isSystemInDarkTheme(),
    autoLoad: Boolean = true
) {
    // Strictly NO interstitial on back press when leaving Ad Center
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var darkTheme by rememberSaveable { mutableStateOf(initialDarkTheme) }

    val slotStates by AdCenterManager.slotStates.collectAsStateWithLifecycle()
    val isRefreshing by AdCenterManager.isRefreshing.collectAsStateWithLifecycle()

    val cooldownMessage = stringResource(R.string.ad_center_cooldown_msg)

    LaunchedEffect(autoLoad) {
        if (autoLoad && !isInspection) {
            AdCenterManager.loadAvailableAds(context, forceManualRefresh = false)
        }
    }

    val loadedTemplates = remember(slotStates) {
        AdCenterNativeTemplate.entries.filter { template ->
            slotStates[template] is NativeAdSlotState.Loaded
        }
    }

    val placementAllowed = AdController.isPlacementAllowed(AdPlacement.AD_CENTER)
    val bannerUnitId = remember(AdController.isTestModeEnabled()) {
        AdMobConfiguration.resolveAdUnitId(
            placement = AdPlacement.AD_CENTER,
            format = AdFormat.BANNER
        )
    }

    // Palette matching Shri Sanatanam's warm Saffron/Gold/Cream (Light) & Deep Maroon/Gold (Dark)
    val bgColor = if (darkTheme) Color(0xFF1A0D0B) else Color(0xFFFFF8EC)
    val cardColor = if (darkTheme) Color(0xFF281512) else Color(0xFFFFFDF8)
    val borderColor = if (darkTheme) Color(0x55D4AF37) else Color(0x66D9A84E)
    val titleColor = if (darkTheme) Color(0xFFFFF3DC) else Color(0xFF3A0C06)
    val bodyColor = if (darkTheme) Color(0xFFE5CFAF) else Color(0xFF6B3E26)
    val accentGold = if (darkTheme) Color(0xFFF4C430) else Color(0xFFD97706)
    val headerBrush = Brush.linearGradient(
        colors = if (darkTheme) {
            listOf(Color(0xFF3B0E09), Color(0xFF631C0F), Color(0xFF8A3214))
        } else {
            listOf(Color(0xFF7A140E), Color(0xFFB33814), Color(0xFFE07A1C))
        }
    )

    val triggerManualRefresh = {
        val started = AdCenterManager.loadAvailableAds(context, forceManualRefresh = true)
        if (!started && !isRefreshing && placementAllowed) {
            scope.launch {
                snackbarHostState.showSnackbar(cooldownMessage)
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("ad_center_screen_root"),
        containerColor = bgColor,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBrush)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("ad_center_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = Color.White
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = Color(0xFFFFF0C2),
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ad_center_title),
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                lineHeight = 26.sp,
                                color = Color.White
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.ad_center_subtitle),
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                color = Color(0xFFFFEFC7)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { darkTheme = !darkTheme },
                        modifier = Modifier.testTag("ad_center_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = stringResource(R.string.ad_center_theme_cd),
                            tint = Color.White
                        )
                    }

                    IconButton(
                        onClick = { triggerManualRefresh() },
                        enabled = !isRefreshing && placementAllowed,
                        modifier = Modifier.testTag("ad_center_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.ad_center_refresh_cd),
                            tint = if (!isRefreshing && placementAllowed) Color.White else Color.White.copy(alpha = 0.45f)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .testTag("ad_center_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1) Calm, transparent voluntary notice card
                item(key = "policy_notice") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = cardColor,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ad_center_policy_notice")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(accentGold.copy(alpha = if (darkTheme) 0.2f else 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = accentGold,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = stringResource(R.string.ad_center_notice),
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 12.5.sp,
                                    lineHeight = 19.sp,
                                    color = bodyColor
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // 2) Loading indicator when fetching initial ads
                if (placementAllowed && isRefreshing && loadedTemplates.isEmpty()) {
                    item(key = "loading_indicator") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cardColor,
                            border = BorderStroke(1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ad_center_loading_card")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = accentGold,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = stringResource(R.string.ad_center_loading),
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = bodyColor
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // 3) Render ONLY genuinely loaded unique NativeAds mapped 1-to-1 to their template
                items(
                    items = loadedTemplates,
                    key = { it.slotKey }
                ) { template ->
                    val loadedState = slotStates[template] as? NativeAdSlotState.Loaded
                    if (loadedState != null && placementAllowed) {
                        AdCenterNativeSlotCard(
                            template = template,
                            loadedState = loadedState,
                            darkTheme = darkTheme,
                            labelColor = accentGold
                        )
                    }
                }

                // 4) Honest empty/offline state when no native ads are currently available
                if ((!placementAllowed || (!isRefreshing && loadedTemplates.isEmpty()))) {
                    item(key = "empty_offline_state") {
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = cardColor,
                                border = BorderStroke(1.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ad_center_empty_state")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(accentGold.copy(alpha = if (darkTheme) 0.18f else 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CloudOff,
                                            contentDescription = null,
                                            tint = accentGold,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                    Text(
                                        text = stringResource(R.string.ad_center_empty_title),
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.5.sp,
                                            color = titleColor
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = stringResource(R.string.ad_center_empty_body),
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontSize = 12.5.sp,
                                            lineHeight = 19.sp,
                                            color = bodyColor
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                    if (placementAllowed) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Button(
                                            onClick = { triggerManualRefresh() },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (darkTheme) Color(0xFFCC6214) else Color(0xFFB33814),
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.testTag("ad_center_retry_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.ad_center_retry),
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.5.sp
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5) Cleanly separated Anchored Adaptive Banner Ad section
                if (placementAllowed) {
                    item(key = "banner_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.ad_center_banner_section),
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = accentGold
                                ),
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            AdMobBanner(
                                adUnitId = bannerUnitId,
                                placement = AdPlacement.AD_CENTER,
                                style = BannerContainerStyle.PREMIUM_FRAME,
                                darkTheme = darkTheme,
                                backgroundColor = bgColor,
                                testTag = "ad_center_banner_ad",
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // 6) Honest informational note about Interstitial frequency policy (never forced here)
                item(key = "interstitial_note") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (darkTheme) Color(0xFF231210) else Color(0xFFFFF3DC),
                        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("ad_center_interstitial_note")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = null,
                                tint = accentGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.ad_center_interstitial_note),
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 11.5.sp,
                                    lineHeight = 17.sp,
                                    color = bodyColor
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdCenterNativeSlotCard(
    template: AdCenterNativeTemplate,
    loadedState: NativeAdSlotState.Loaded,
    darkTheme: Boolean,
    labelColor: Color
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ad_center_slot_${template.slotKey}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "${template.labelHi} • ${template.labelEn}",
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                color = labelColor
            ),
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ad_center_native_view_${template.slotKey}"),
            factory = { ctx ->
                @SuppressLint("InflateParams")
                val adView = LayoutInflater.from(ctx)
                    .inflate(template.layoutRes, null, false) as NativeAdView
                applyNativeAdTheme(adView, darkTheme)
                bindNativeAdView(
                    adView = adView,
                    nativeAd = loadedState.ad,
                    style = if (template.showMediaView) NativeAdStyle.FEED_MEDIUM else NativeAdStyle.LISTING_COMPACT,
                    showMediaView = template.showMediaView
                )
                adView
            },
            update = { adView ->
                applyNativeAdTheme(adView, darkTheme)
                if (adView.tag !== loadedState.ad) {
                    bindNativeAdView(
                        adView = adView,
                        nativeAd = loadedState.ad,
                        style = if (template.showMediaView) NativeAdStyle.FEED_MEDIUM else NativeAdStyle.LISTING_COMPACT,
                        showMediaView = template.showMediaView
                    )
                }
            },
            onRelease = { adView ->
                runCatching {
                    // Detach reference only; AdCenterManager owns NativeAd.destroy()
                    adView.tag = null
                }
            }
        )
    }
}
