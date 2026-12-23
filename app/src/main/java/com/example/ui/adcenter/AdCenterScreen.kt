package com.example.ui.adcenter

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.AdLoadState
import com.example.ads.AdPlacement
import com.example.ads.BannerContainerStyle
import com.example.ads.BannerSizeMode
import com.example.ads.NativeAdStyle
import com.example.ads.SanatanamAdConfig
import com.example.ads.SanatanamAdRules
import com.example.ads.SanatanamAppOpenManager
import com.example.ads.SanatanamBannerAd
import com.example.ads.SanatanamInterstitialManager
import com.example.ads.SanatanamNativeAd
import com.example.ads.SanatanamNativePool
import com.example.ads.findHostActivity
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlinx.coroutines.launch

/**
 * Dedicated full-screen Ad Center ("Ad Center | विज्ञापन केंद्र").
 *
 * Preserves Shri Sanatanam's warm Saffron/Gold/Cream (Light) & Deep Maroon/Gold (Dark)
 * aesthetic while running fresh live Banner, Native Advanced, and voluntary instant
 * Interstitial ads (no 5-minute lock inside Ad Center).
 */
@Composable
fun AdCenterScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    initialDarkTheme: Boolean = isSystemInDarkTheme(),
    autoLoad: Boolean = true
) {
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    val hostActivity = remember(context) { context.findHostActivity() }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var darkTheme by rememberSaveable { mutableStateOf(initialDarkTheme) }
    var refreshKey by rememberSaveable { mutableIntStateOf(0) }
    var nativeSlotCount by rememberSaveable { mutableIntStateOf(4) }
    var bannerState by remember(refreshKey) { mutableStateOf(AdLoadState.LOADING) }
    var largeBannerState by remember(refreshKey) { mutableStateOf(AdLoadState.LOADING) }
    val nativeStates = remember(refreshKey) { mutableStateMapOf<Int, AdLoadState>() }

    val interstitialStatus by SanatanamInterstitialManager.status.collectAsStateWithLifecycle()
    val appOpenStatus by SanatanamAppOpenManager.status.collectAsStateWithLifecycle()

    LaunchedEffect(autoLoad, refreshKey) {
        if (autoLoad) {
            SanatanamAppOpenManager.preload(context, forceReload = refreshKey > 0)
            SanatanamInterstitialManager.preload(context, forceReload = refreshKey > 0)
        }
    }

    val bgColor = if (darkTheme) Color(0xFF1A0D0B) else Color(0xFFFFF8EC)
    val cardColor = if (darkTheme) Color(0xFF281512) else Color(0xFFFFFDF8)
    val borderColor = if (darkTheme) Color(0x55D4AF37) else Color(0x66D9A84E)
    val titleColor = if (darkTheme) Color(0xFFFFF3DC) else Color(0xFF3A0C06)
    val bodyColor = if (darkTheme) Color(0xFFE5CFAF) else Color(0xFF6B3E26)
    val accentGold = if (darkTheme) Color(0xFFF4C430) else Color(0xFFD97706)
    val primaryBtnColor = if (darkTheme) Color(0xFFCC6214) else Color(0xFFB33814)
    val headerBrush = Brush.linearGradient(
        colors = if (darkTheme) {
            listOf(Color(0xFF3B0E09), Color(0xFF631C0F), Color(0xFF8A3214))
        } else {
            listOf(Color(0xFF7A140E), Color(0xFFB33814), Color(0xFFE07A1C))
        }
    )

    val triggerManualRefresh: () -> Unit = {
        SanatanamNativePool.evictByPrefix("ad_center_")
        refreshKey++
        nativeSlotCount = 4
        bannerState = AdLoadState.LOADING
        largeBannerState = AdLoadState.LOADING
        SanatanamAppOpenManager.preload(context, forceReload = true)
        SanatanamInterstitialManager.preload(context, forceReload = true)
        scope.launch {
            snackbarHostState.showSnackbar("ताज़ा विज्ञापन लोड हो रहे हैं…")
        }
    }

    val loadedNativeCount = nativeStates.values.count { it == AdLoadState.LOADED }
    val failedNativeCount = nativeStates.values.count { it == AdLoadState.FAILED }
    val allNativeFailed = autoLoad && failedNativeCount >= nativeSlotCount && loadedNativeCount == 0
    val anyLoading = autoLoad && (
        bannerState == AdLoadState.LOADING ||
            largeBannerState == AdLoadState.LOADING ||
            nativeStates.values.any { it == AdLoadState.LOADING } ||
            nativeStates.size < nativeSlotCount
        )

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
                        onClick = triggerManualRefresh,
                        modifier = Modifier.testTag("ad_center_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = stringResource(R.string.ad_center_refresh_cd),
                            tint = Color.White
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

                // 2) Live Interstitial Ad Card (Instant voluntary trigger, NO 5-minute lock!)
                item(key = "interstitial_control_card") {
                    val statusText = when {
                        interstitialStatus.isReady -> stringResource(R.string.ad_center_status_ready)
                        interstitialStatus.isLoading -> stringResource(R.string.ad_center_status_loading)
                        else -> stringResource(R.string.ad_center_status_retrying)
                    }
                    val statusColor = when {
                        interstitialStatus.isReady -> Color(0xFF2E7D32)
                        interstitialStatus.isLoading -> accentGold
                        else -> Color(0xFFB3261E)
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cardColor,
                        border = BorderStroke(1.1.dp, borderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ad_center_interstitial_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(accentGold.copy(alpha = if (darkTheme) 0.2f else 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Fullscreen,
                                            contentDescription = null,
                                            tint = accentGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = stringResource(R.string.ad_center_interstitial_section),
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = titleColor
                                            )
                                        )
                                        if (interstitialStatus.voluntaryShownCount > 0) {
                                            Text(
                                                text = "देखे गए विज्ञापन: ${interstitialStatus.voluntaryShownCount}",
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontSize = 11.sp,
                                                    color = bodyColor
                                                )
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = statusColor.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, statusColor.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = statusText,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            color = statusColor
                                        ),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    SanatanamInterstitialManager.showVoluntaryInAdCenter(
                                        activity = hostActivity,
                                        onUnavailable = {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("नया विज्ञापन तैयार हो रहा है, कृपया कुछ क्षण बाद टैप करें।")
                                            }
                                        },
                                        onFinished = {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("अगला विज्ञापन स्वतः तैयार किया जा रहा है।")
                                            }
                                        }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryBtnColor,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("ad_center_watch_interstitial_button")
                            ) {
                                if (interstitialStatus.isLoading && !interstitialStatus.isReady) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.ad_center_watch_interstitial),
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                )
                            }
                        }
                    }
                }

                // 2b) Official App Open Ad Card
                item(key = "app_open_card") {
                    val aoColor = when {
                        appOpenStatus.isReady -> Color(0xFF2E7D32)
                        appOpenStatus.isLoading -> accentGold
                        else -> Color(0xFFAD5B17)
                    }
                    val aoText = when {
                        appOpenStatus.isReady -> stringResource(R.string.ad_center_status_ready)
                        appOpenStatus.isLoading -> stringResource(R.string.ad_center_status_loading)
                        else -> stringResource(R.string.ad_center_status_retrying)
                    }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cardColor,
                        border = BorderStroke(1.2.dp, borderColor),
                        shadowElevation = if (darkTheme) 0.dp else 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ad_center_app_open_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ऐप ओपन विज्ञापन • App Open Ad",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = titleColor
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = aoColor.copy(alpha = 0.14f),
                                    border = BorderStroke(0.8.dp, aoColor.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = aoText,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            color = aoColor
                                        ),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    SanatanamAppOpenManager.showAdIfAvailable(
                                        activity = hostActivity,
                                        respectCooldown = false,
                                        onUnavailable = {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("App Open विज्ञापन तैयार हो रहा है, कृपया कुछ क्षण बाद टैप करें।")
                                            }
                                        }
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primaryBtnColor,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("ad_center_watch_app_open_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "App Open विज्ञापन देखें",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                )
                            }
                        }
                    }
                }

                // 3) Live Banner Ads Variety (Compact 320x50 + Large 320x100)
                if (autoLoad) {
                    item(key = "banner_section_header") {
                        SectionTitleRow(
                            title = stringResource(R.string.ad_center_banner_section),
                            titleColor = titleColor,
                            accentColor = accentGold
                        )
                    }

                    item(key = "banner_live_$refreshKey") {
                        SanatanamBannerAd(
                            adUnitId = SanatanamAdConfig.BANNER_HOME_AD_UNIT_ID,
                            placement = AdPlacement.AD_CENTER,
                            style = BannerContainerStyle.PREMIUM_FRAME,
                            sizeMode = BannerSizeMode.COMPACT_BANNER,
                            backgroundColor = Color.Transparent,
                            isDarkTheme = darkTheme,
                            refreshKey = refreshKey,
                            keepSpaceWhileLoading = false,
                            testTag = "ad_center_live_banner",
                            onLoadStateChanged = { state -> bannerState = state }
                        )
                    }

                    item(key = "banner_large_header") {
                        SectionTitleRow(
                            title = stringResource(R.string.ad_center_large_banner_section),
                            titleColor = titleColor,
                            accentColor = accentGold
                        )
                    }

                    item(key = "banner_large_live_$refreshKey") {
                        SanatanamBannerAd(
                            adUnitId = SanatanamAdConfig.BANNER_HOME_AD_UNIT_ID,
                            placement = AdPlacement.AD_CENTER,
                            style = BannerContainerStyle.PREMIUM_FRAME,
                            sizeMode = BannerSizeMode.LARGE_BANNER,
                            backgroundColor = Color.Transparent,
                            isDarkTheme = darkTheme,
                            refreshKey = refreshKey,
                            keepSpaceWhileLoading = false,
                            testTag = "ad_center_large_banner",
                            onLoadStateChanged = { state -> largeBannerState = state }
                        )
                    }
                }

                // 4) Live Native Feed Ads Showcase (shown when Native unit ID is configured)
                if (autoLoad && SanatanamAdConfig.NATIVE_FEED_AD_UNIT_ID.isNotBlank()) {
                    item(key = "native_section_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionTitleRow(
                                title = stringResource(R.string.ad_center_native_section),
                                titleColor = titleColor,
                                accentColor = accentGold,
                                modifier = Modifier.weight(1f)
                            )
                            if (loadedNativeCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = accentGold.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "$loadedNativeCount लाइव",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            color = accentGold
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (anyLoading && loadedNativeCount == 0 && bannerState != AdLoadState.LOADED) {
                        item(key = "ad_center_loading_row") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    color = accentGold,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = stringResource(R.string.ad_center_loading),
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 12.5.sp,
                                        color = bodyColor
                                    )
                                )
                            }
                        }
                    }

                    items(
                        count = nativeSlotCount,
                        key = { index -> "ad_center_native_${refreshKey}_$index" }
                    ) { index ->
                        val style = when (index % 4) {
                            0 -> NativeAdStyle.CENTER_FEATURED
                            1 -> NativeAdStyle.FEED_MEDIUM
                            2 -> NativeAdStyle.VIDEO_CARD
                            else -> NativeAdStyle.LISTING_COMPACT
                        }
                        val unitRing = listOf(
                            SanatanamAdConfig.NATIVE_FEED_AD_UNIT_ID,
                            SanatanamAdConfig.SECONDARY_AD_UNIT_ID,
                            SanatanamAdConfig.TERTIARY_AD_UNIT_ID
                        ).filter { it.isNotBlank() }.distinct()
                        val primaryUnit = unitRing.getOrElse(index % unitRing.size) { SanatanamAdConfig.NATIVE_FEED_AD_UNIT_ID }
                        val secondaryUnit = unitRing.getOrElse((index + 1) % unitRing.size) { SanatanamAdConfig.SECONDARY_AD_UNIT_ID }
                        val tertiaryUnit = unitRing.getOrElse((index + 2) % unitRing.size) { SanatanamAdConfig.TERTIARY_AD_UNIT_ID }
                        SanatanamNativeAd(
                            placement = AdPlacement.AD_CENTER,
                            slotKey = SanatanamAdRules.slotKey(
                                placement = AdPlacement.AD_CENTER,
                                index = index,
                                scopeId = "center"
                            ),
                            style = style,
                            adUnitId = primaryUnit,
                            secondaryAdUnitId = secondaryUnit,
                            tertiaryAdUnitId = tertiaryUnit,
                            allowSlimBannerFallback = true,
                            isDarkTheme = darkTheme,
                            hasContent = true,
                            refreshKey = refreshKey,
                            forceFresh = refreshKey > 0,
                            testTag = "ad_center_native_ad_$index",
                            onLoadStateChanged = { st -> nativeStates[index] = st }
                        )
                    }

                    // Load More button so user can always pull more fresh Native Feed ads
                    if (nativeSlotCount < AdPlacement.AD_CENTER.maxNativeAds && !allNativeFailed) {
                        item(key = "load_more_ads_btn") {
                            OutlinedButton(
                                onClick = {
                                    nativeSlotCount = (nativeSlotCount + 3)
                                        .coerceAtMost(AdPlacement.AD_CENTER.maxNativeAds)
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.2.dp, accentGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("ad_center_load_more_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddCircleOutline,
                                    contentDescription = null,
                                    tint = accentGold,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.ad_center_load_more),
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = titleColor
                                    )
                                )
                            }
                        }
                    }
                }

                // 5) Graceful empty/offline state ONLY when no ad could load
                item(key = "empty_offline_state") {
                    val nativeDisabled = SanatanamAdConfig.NATIVE_FEED_AD_UNIT_ID.isBlank() &&
                        SanatanamAdConfig.SECONDARY_AD_UNIT_ID.isBlank()
                    AnimatedVisibility(
                        visible = !autoLoad || (
                            (allNativeFailed || nativeDisabled) &&
                                bannerState == AdLoadState.FAILED &&
                                largeBannerState == AdLoadState.FAILED &&
                                !interstitialStatus.isReady &&
                                !appOpenStatus.isReady
                            ),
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
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = triggerManualRefresh,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = primaryBtnColor,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("ad_center_retry_button")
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

                // 6) Informational note card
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
private fun SectionTitleRow(
    title: String,
    titleColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 4.dp, height = 16.dp)
                .clip(RoundedCornerShape(50))
                .background(accentColor)
        )
        Text(
            text = title,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = titleColor
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
