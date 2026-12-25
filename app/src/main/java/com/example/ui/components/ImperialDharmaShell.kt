package com.example.ui.components

import com.example.data.*

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.DashboardProfile
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily

enum class ImperialNavTab {
    HOME,
    SANGAM,
    SAMITI,
    SAMVAD,
    MENU
}

// Royal Maroon / Saffron / Metallic Gold Palette for Imperial Dharma Chrome
private val ImperialMaroonEdge = Color(0xFF400D05)
private val ImperialMaroonMid = Color(0xFF8C2A08)
private val ImperialFooterTop = Color(0xFF65160F)
private val ImperialFooterBottom = Color(0xFF310906)
private val ImperialGoldBright = Color(0xFFFFF4C2)
private val ImperialGoldWarm = Color(0xFFF4C430)
private val ImperialGoldRich = Color(0xFFD4AF37)
private val ImperialGoldDeep = Color(0xFFA67814)
private val ImperialIvoryInk = Color(0xFFFFF9EB)
private val ImperialPillBg = Color(0xFF340905)
private val ImperialGlowTint = Color(0x40FFD25A)

private val HeaderBgBrush = Brush.horizontalGradient(
    colors = listOf(ImperialMaroonEdge, ImperialMaroonMid, ImperialMaroonEdge)
)

private val FooterBgBrush = Brush.verticalGradient(
    colors = listOf(ImperialFooterTop, ImperialFooterBottom)
)

private val GoldMetallicBrush = Brush.linearGradient(
    colors = listOf(ImperialGoldBright, ImperialGoldWarm, ImperialGoldRich, ImperialGoldDeep)
)

private val GoldHorizontalBorderBrush = Brush.horizontalGradient(
    colors = listOf(ImperialGoldDeep, ImperialGoldRich, ImperialGoldBright, ImperialGoldRich, ImperialGoldDeep)
)

private val GoldVerticalBorderBrush = Brush.verticalGradient(
    colors = listOf(ImperialGoldDeep, ImperialGoldRich, ImperialGoldBright, ImperialGoldRich, ImperialGoldDeep)
)

private val SamitiMedallionBgBrush = Brush.radialGradient(
    colors = listOf(Color(0xFFE04812), Color(0xFF9E1F09), Color(0xFF4F0E06))
)

internal fun resolveImperialMemberCaption(profile: DashboardProfile, isHindi: Boolean): String {
    return when {
        profile.isSamitiUser -> if (isHindi) "समिति सदस्य" else "SAMITI MEMBER"
        profile.membershipStatus.equals("active", ignoreCase = true) ||
            profile.isVerified ||
            profile.currentPlanCode.isNotBlank() -> if (isHindi) "विशिष्ट सदस्य" else "ROYAL MEMBER"
        profile.membershipLabel.isNotBlank() -> profile.effectiveMembershipLabel
        else -> if (isHindi) "सनातन सदस्य" else "SANATAN MEMBER"
    }
}

private data class ExtraMenuItem(
    val titleHi: String,
    val titleEn: String,
    val subtitleHi: String,
    val subtitleEn: String,
    val url: String,
    val icon: ImageVector,
    val tag: String
)

private val ImperialExtraMenuItems = listOf(
    ExtraMenuItem(
        titleHi = "मार्ट",
        titleEn = "Mart",
        subtitleHi = "पूजा सामग्री व सनातन स्टोर",
        subtitleEn = "Sacred Essentials & Store",
        url = PortalUrls.MART,
        icon = ImperialDharmaIcons.MartBasket,
        tag = "imperial_more_mart"
    ),
    ExtraMenuItem(
        titleHi = "ग्रंथालय",
        titleEn = "Books / Granthalay",
        subtitleHi = "वेद, पुराण व आध्यात्मिक ग्रंथ",
        subtitleEn = "Scriptures & Spiritual Library",
        url = PortalUrls.GRANTHALAY_DASHBOARD,
        icon = ImperialDharmaIcons.GranthBook,
        tag = "imperial_more_granthalay"
    ),
    ExtraMenuItem(
        titleHi = "वैदिक एस्ट्रोलॉजी एंड गाइडेंस",
        titleEn = "Vedic Astrology & Guidance",
        subtitleHi = "सनातनम् ज्योतिष • पंचांग, कुंडली व मार्गदर्शन",
        subtitleEn = "Sanatanam Astrology • Panchang, Kundali & Guidance",
        url = PortalUrls.ASTROLOGY,
        icon = ImperialDharmaIcons.JyotishStar,
        tag = "imperial_more_astrology"
    ),
    ExtraMenuItem(
        titleHi = "वास्तु",
        titleEn = "Vastu",
        subtitleHi = "वैदिक वास्तु शास्त्र मार्गदर्शन",
        subtitleEn = "Vedic Vastu Architecture Guide",
        url = PortalUrls.VASTU,
        icon = ImperialDharmaIcons.VastuGrid,
        tag = "imperial_more_vastu"
    )
)

/**
 * Authenticated application shell wrapping Dashboard & INR Wallet screens with:
 * - Sticky Imperial Dharma Top Header (deep maroon-saffron gradient, golden medallion logo, Cinzel title, Notification Bell, Profile Pill)
 * - Responsive Navigation: Bottom Fixed Navigation (Mobile) OR Left Vertical Fixed Sidebar 94.dp (Tablet/Desktop)
 * - Elevated Menu (More) popup above footer/content
 */
@Composable
fun ImperialDharmaShell(
    profile: DashboardProfile,
    language: AppLanguage,
    activeTab: ImperialNavTab,
    onHomeClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenGranthalay: () -> Unit = {},
    onOpenSangam: () -> Unit = {},
    onOpenAstrology: () -> Unit = {},
    onOpenSamiti: () -> Unit = {},
    content: @Composable () -> Unit
) {
    val isHi = language == AppLanguage.HI
    var isMenuOpen by remember { mutableStateOf(false) }
    var comingSoonFeature by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = isMenuOpen) {
        isMenuOpen = false
    }

    val openPortalLink: (String) -> Unit = { url ->
        isMenuOpen = false
        if (url == PortalUrls.GRANTHALAY_DASHBOARD ||
            url == PortalUrls.GRANTHALAY ||
            url == PortalUrls.GRANTHALAY_INDEX
        ) {
            onOpenGranthalay()
        } else if (url == PortalUrls.SANGAM) {
            onOpenSangam()
        } else if (url == PortalUrls.ASTROLOGY || url == PortalUrls.ASTROLOGY_INDEX) {
            onOpenAstrology()
        } else if (url == PortalUrls.SAMITI_HOME) {
            onOpenSamiti()
        } else {
            val featureLabel = when (url) {
                PortalUrls.SAMVAD -> if (isHi) "संवाद (Samvad)" else "Samvad"
                PortalUrls.MART -> if (isHi) "मार्ट (Mart)" else "Mart"
                PortalUrls.ASTROLOGY -> if (isHi) "वैदिक एस्ट्रोलॉजी एंड गाइडेंस" else "Vedic Astrology & Guidance"
                PortalUrls.VASTU -> if (isHi) "वास्तु (Vastu)" else "Vastu"
                PortalUrls.NOTIFICATIONS -> if (isHi) "सूचनाएं (Notifications)" else "Notifications"
                else -> if (isHi) "यह सेवा" else "This Service"
            }
            comingSoonFeature = featureLabel
        }
    }

    comingSoonFeature?.let { featureTitle ->
        SanatanamComingSoonDialog(
            featureTitle = featureTitle,
            isHindi = isHi,
            onDismiss = { comingSoonFeature = null }
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("imperial_dharma_shell")
    ) {
        val isWideLayout = maxWidth >= 720.dp

        if (isWideLayout) {
            Row(modifier = Modifier.fillMaxSize()) {
                ImperialVerticalSidebar(
                    language = language,
                    activeTab = if (isMenuOpen) ImperialNavTab.MENU else activeTab,
                    onHomeClick = {
                        isMenuOpen = false
                        onHomeClick()
                    },
                    onSangamClick = { openPortalLink(PortalUrls.SANGAM) },
                    onSamitiClick = { openPortalLink(PortalUrls.SAMITI_HOME) },
                    onSamvadClick = { openPortalLink(PortalUrls.SAMVAD) },
                    onMoreClick = { isMenuOpen = !isMenuOpen }
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    ImperialDharmaHeader(
                        profile = profile,
                        language = language,
                        onNotificationClick = { openPortalLink(PortalUrls.NOTIFICATIONS) },
                        onProfileClick = {
                            isMenuOpen = false
                            onProfileClick()
                        }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .consumeWindowInsets(WindowInsets.systemBars)
                    ) {
                        content()
                    }
                }
            }

            // Sidebar More Menu Popup
            ImperialMorePopupOverlay(
                visible = isMenuOpen,
                isHi = isHi,
                isWideLayout = true,
                onDismiss = { isMenuOpen = false },
                onOpenUrl = openPortalLink
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    ImperialDharmaHeader(
                        profile = profile,
                        language = language,
                        onNotificationClick = { openPortalLink(PortalUrls.NOTIFICATIONS) },
                        onProfileClick = {
                            isMenuOpen = false
                            onProfileClick()
                        }
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .consumeWindowInsets(WindowInsets.systemBars)
                    ) {
                        content()
                    }

                    // Exact reserved clearance for fixed bottom bar so content is never covered
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .height(74.dp)
                    )
                }

                // Popup / More Menu above footer & content
                ImperialMorePopupOverlay(
                    visible = isMenuOpen,
                    isHi = isHi,
                    isWideLayout = false,
                    onDismiss = { isMenuOpen = false },
                    onOpenUrl = openPortalLink
                )

                // Mobile Bottom Navigation pinned cleanly at bottom without clipping raised Samiti medallion
                ImperialBottomNavigationBar(
                    language = language,
                    activeTab = if (isMenuOpen) ImperialNavTab.MENU else activeTab,
                    onHomeClick = {
                        isMenuOpen = false
                        onHomeClick()
                    },
                    onSangamClick = { openPortalLink(PortalUrls.SANGAM) },
                    onSamitiClick = { openPortalLink(PortalUrls.SAMITI_HOME) },
                    onSamvadClick = { openPortalLink(PortalUrls.SAMVAD) },
                    onMoreClick = { isMenuOpen = !isMenuOpen },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .zIndex(20f)
                )
            }
        }
    }
}

@Composable
fun ImperialDharmaHeader(
    profile: DashboardProfile,
    language: AppLanguage,
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isHi = language == AppLanguage.HI

    val displayName = remember(profile, isHi) {
        if (isHi) {
            profile.naamHindi.ifBlank { profile.nameEnglish }.ifBlank { profile.username }
        } else {
            profile.nameEnglish.ifBlank { profile.naamHindi }.ifBlank { profile.username }
        }
    }
    val memberCaption = remember(profile, isHi) {
        resolveImperialMemberCaption(profile, isHi)
    }
    val avatarUrl = remember(profile.profilePhoto1x1) {
        PortalUrls.resolveAssetUrl(profile.profilePhoto1x1, PortalUrls.FALLBACK_LOGO)
    }
    val frameUrl = remember(profile.profileFrame) {
        if (profile.profileFrame.isBlank()) "" else PortalUrls.resolveAssetUrl(profile.profileFrame, "")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(HeaderBgBrush)
            .statusBarsPadding()
            .zIndex(15f)
            .testTag("imperial_header")
    ) {
        // Subtle metallic gold top sheen hairline
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(GoldHorizontalBorderBrush)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left Side: Official Shri Sanatanam Medallion Logo + Title + Subtitle
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .shadow(6.dp, CircleShape)
                        .clip(CircleShape)
                        .background(GoldMetallicBrush)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(ImperialMaroonEdge),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(PortalUrls.OFFICIAL_LOGO)
                            .memoryCacheKey(PortalUrls.OFFICIAL_LOGO)
                            .diskCacheKey(PortalUrls.OFFICIAL_LOGO)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(false)
                            .build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = "Shri Sanatanam",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }

                Spacer(modifier = Modifier.width(9.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SHRI SANATANAM",
                        style = TextStyle(
                            fontFamily = CinzelDecorativeFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            letterSpacing = 0.6.sp,
                            brush = GoldMetallicBrush
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isHi) {
                            "सनातन का शाश्वत मार्ग"
                        } else {
                            "THE ETERNAL SANATAN WAY"
                        },
                        style = TextStyle(
                            fontFamily = if (isHi) TiroDevanagariFontFamily else PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (isHi) 11.sp else 9.5.sp,
                            lineHeight = if (isHi) 15.sp else 14.sp,
                            color = ImperialGoldBright.copy(alpha = 0.9f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Right Side: Notification Bell + Profile Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Notification Bell (>= 48.dp touch target)
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onNotificationClick)
                        .testTag("imperial_notification_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ImperialPillBg)
                            .border(1.2.dp, GoldMetallicBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ImperialDharmaIcons.ImperialBell,
                            contentDescription = if (isHi) "सूचनाएं" else "Notifications",
                            tint = ImperialGoldBright,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    // Gold notification accent dot
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 7.dp, end = 7.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ImperialGoldWarm)
                            .border(1.dp, ImperialMaroonEdge, CircleShape)
                    )
                }

                // Profile Pill
                Surface(
                    onClick = onProfileClick,
                    shape = RoundedCornerShape(50),
                    color = ImperialPillBg,
                    border = BorderStroke(1.2.dp, GoldMetallicBrush),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .widthIn(max = 152.dp)
                        .testTag("imperial_profile_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(GoldMetallicBrush)
                                    .padding(1.5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(avatarUrl)
                                        .memoryCacheKey(avatarUrl)
                                        .diskCacheKey(avatarUrl)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .crossfade(false)
                                        .build(),
                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                    contentDescription = displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                            if (frameUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(frameUrl)
                                        .crossfade(true)
                                        .build(),
                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        Column {
                            Text(
                                text = displayName,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp,
                                    color = ImperialIvoryInk
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = memberCaption,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 9.sp,
                                    lineHeight = 13.sp,
                                    color = ImperialGoldWarm
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Bottom metallic gold hairline border
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(GoldHorizontalBorderBrush)
        )
    }
}

@Composable
private fun ImperialBottomNavigationBar(
    language: AppLanguage,
    activeTab: ImperialNavTab,
    onHomeClick: () -> Unit,
    onSangamClick: () -> Unit,
    onSamitiClick: () -> Unit,
    onSamvadClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isHi = language == AppLanguage.HI

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("imperial_bottom_nav")
    ) {
        // Maroon/Dark-Red Bar Base with Gold Border Top
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(FooterBgBrush)
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(GoldHorizontalBorderBrush)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ImperialMobileNavItem(
                    label = if (isHi) "होम" else "Home",
                    icon = ImperialDharmaIcons.TempleHome,
                    selected = activeTab == ImperialNavTab.HOME,
                    onClick = onHomeClick,
                    testTag = "imperial_nav_home",
                    modifier = Modifier.weight(1f)
                )

                ImperialMobileNavItem(
                    label = if (isHi) "संगम" else "Sangam",
                    icon = ImperialDharmaIcons.Trishool,
                    selected = activeTab == ImperialNavTab.SANGAM,
                    onClick = onSangamClick,
                    testTag = "imperial_nav_sangam",
                    modifier = Modifier.weight(1f)
                )

                // Center slot reserved for raised Samiti Medallion + label aligned cleanly at bottom
                Box(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onSamitiClick
                        )
                        .testTag("imperial_nav_samiti_slot"),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = if (isHi) "सेवा समिति" else "Samiti",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = ImperialGoldBright
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                ImperialMobileNavItem(
                    label = if (isHi) "संवाद" else "Samvad",
                    icon = ImperialDharmaIcons.SamvadBubbles,
                    selected = activeTab == ImperialNavTab.SAMVAD,
                    onClick = onSamvadClick,
                    testTag = "imperial_nav_samvad",
                    modifier = Modifier.weight(1f)
                )

                ImperialMobileNavItem(
                    label = if (isHi) "मेनू" else "Menu",
                    icon = ImperialDharmaIcons.MandalaMenu,
                    selected = activeTab == ImperialNavTab.MENU,
                    onClick = onMoreClick,
                    testTag = "imperial_nav_menu",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Raised Center Medallion (Sanatan Seva Samiti) protruding gracefully above footer bar
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .navigationBarsPadding()
                .offset(y = (-16).dp)
                .size(58.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = ImperialGoldWarm,
                    spotColor = ImperialGoldWarm
                )
                .clip(CircleShape)
                .background(SamitiMedallionBgBrush)
                .border(2.5.dp, GoldMetallicBrush, CircleShape)
                .clickable(onClick = onSamitiClick)
                .testTag("imperial_nav_samiti"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .border(0.8.dp, ImperialGoldBright.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = ImperialDharmaIcons.ShikharTemple,
                    contentDescription = if (isHi) "सनातन सेवा समिति" else "Sanatan Seva Samiti",
                    tint = ImperialGoldBright,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@Composable
private fun ImperialMobileNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val indicatorWidth by animateDpAsState(
        targetValue = if (selected) 28.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_indicator_w"
    )
    val tint = if (selected) ImperialGoldBright else Color(0xFFDDC59E)

    Column(
        modifier = modifier
            .fillMaxHeight()
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Active gold glow top accent indicator
        Box(
            modifier = Modifier
                .width(indicatorWidth)
                .height(2.5.dp)
                .clip(RoundedCornerShape(50))
                .background(GoldHorizontalBorderBrush)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (selected) ImperialGlowTint else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 10.sp,
                color = tint
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ImperialVerticalSidebar(
    language: AppLanguage,
    activeTab: ImperialNavTab,
    onHomeClick: () -> Unit,
    onSangamClick: () -> Unit,
    onSamitiClick: () -> Unit,
    onSamvadClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isHi = language == AppLanguage.HI

    Row(
        modifier = modifier
            .width(94.dp)
            .fillMaxHeight()
            .background(FooterBgBrush)
            .zIndex(20f)
            .testTag("imperial_sidebar")
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand Medallion
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(GoldMetallicBrush)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(ImperialMaroonEdge)
                        .clickable(onClick = onHomeClick),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(PortalUrls.HEADER_LOGO)
                            .crossfade(true)
                            .build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = "Shri Sanatanam",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Text(
                    text = "SANATANAM",
                    style = TextStyle(
                        fontFamily = CinzelDecorativeFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        letterSpacing = 0.6.sp,
                        brush = GoldMetallicBrush
                    ),
                    maxLines = 1
                )
            }

            // Middle Navigation Items
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ImperialSidebarNavItem(
                    label = if (isHi) "होम" else "Home",
                    icon = ImperialDharmaIcons.TempleHome,
                    selected = activeTab == ImperialNavTab.HOME,
                    onClick = onHomeClick,
                    testTag = "imperial_rail_home"
                )
                ImperialSidebarNavItem(
                    label = if (isHi) "संगम" else "Sangam",
                    icon = ImperialDharmaIcons.Trishool,
                    selected = activeTab == ImperialNavTab.SANGAM,
                    onClick = onSangamClick,
                    testTag = "imperial_rail_sangam"
                )

                // Raised Medallion Style for Sanatan Seva Samiti in rail
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onSamitiClick)
                        .padding(vertical = 4.dp, horizontal = 6.dp)
                        .testTag("imperial_rail_samiti")
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .shadow(10.dp, CircleShape, ambientColor = ImperialGoldWarm)
                            .clip(CircleShape)
                            .background(SamitiMedallionBgBrush)
                            .border(2.dp, GoldMetallicBrush, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = ImperialDharmaIcons.ShikharTemple,
                            contentDescription = if (isHi) "सेवा समिति" else "Samiti",
                            tint = ImperialGoldBright,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (isHi) "समिति" else "Samiti",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = ImperialGoldBright
                        ),
                        maxLines = 1
                    )
                }

                ImperialSidebarNavItem(
                    label = if (isHi) "संवाद" else "Samvad",
                    icon = ImperialDharmaIcons.SamvadBubbles,
                    selected = activeTab == ImperialNavTab.SAMVAD,
                    onClick = onSamvadClick,
                    testTag = "imperial_rail_samvad"
                )
            }

            // Bottom More Button
            ImperialSidebarNavItem(
                label = if (isHi) "मेनू" else "More",
                icon = ImperialDharmaIcons.MandalaMenu,
                selected = activeTab == ImperialNavTab.MENU,
                onClick = onMoreClick,
                testTag = "imperial_rail_menu"
            )
        }

        // Right Gold Border
        Box(
            modifier = Modifier
                .width(1.5.dp)
                .fillMaxHeight()
                .background(GoldVerticalBorderBrush)
        )
    }
}

@Composable
private fun ImperialSidebarNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tint = if (selected) ImperialGoldBright else Color(0xFFDDC59E)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) ImperialGlowTint else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, GoldMetallicBrush, RoundedCornerShape(14.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 10.sp,
                color = tint
            ),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ImperialMorePopupOverlay(
    visible: Boolean,
    isHi: Boolean,
    isWideLayout: Boolean,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = Modifier
            .fillMaxSize()
            .zIndex(30f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        ) {
            val panelAlignment = if (isWideLayout) Alignment.BottomStart else Alignment.BottomCenter
            val panelPadding = if (isWideLayout) {
                Modifier
                    .padding(start = 106.dp, bottom = 20.dp, end = 16.dp)
                    .navigationBarsPadding()
            } else {
                Modifier
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 84.dp)
            }

            AnimatedVisibility(
                visible = visible,
                enter = if (isWideLayout) {
                    slideInHorizontally { -it / 2 } + fadeIn()
                } else {
                    slideInVertically { it / 2 } + scaleIn(initialScale = 0.94f) + fadeIn()
                },
                exit = if (isWideLayout) {
                    slideOutHorizontally { -it / 2 } + fadeOut()
                } else {
                    slideOutVertically { it / 2 } + scaleOut(targetScale = 0.94f) + fadeOut()
                },
                modifier = Modifier
                    .align(panelAlignment)
                    .then(panelPadding)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    shadowElevation = 18.dp,
                    border = BorderStroke(1.5.dp, GoldMetallicBrush),
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                        .testTag("imperial_more_popup")
                ) {
                    Column(
                        modifier = Modifier
                            .background(FooterBgBrush)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Header row inside More Menu popup
                        val popupContext = LocalContext.current
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(GoldMetallicBrush)
                                        .padding(1.5.dp)
                                        .clip(CircleShape)
                                        .background(ImperialMaroonEdge)
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(popupContext)
                                            .data(PortalUrls.OFFICIAL_LOGO)
                                            .crossfade(false)
                                            .build(),
                                        imageLoader = SanatanamNetworkClient.imageLoader(popupContext),
                                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                        contentDescription = "Shri Sanatanam",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Column {
                                    Text(
                                        text = if (isHi) "श्री सनातनम् सेवाएं" else "SHRI SANATANAM SERVICES",
                                        style = TextStyle(
                                            fontFamily = CinzelDecorativeFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            brush = GoldMetallicBrush
                                        )
                                    )
                                    Text(
                                        text = if (isHi) "अतिरिक्त आध्यात्मिक एवं सेवा पोर्टल" else "Spiritual & Community Portals",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontSize = 11.sp,
                                            color = ImperialGoldBright.copy(alpha = 0.78f)
                                        )
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onDismiss),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(ImperialPillBg)
                                        .border(1.dp, ImperialGoldRich.copy(alpha = 0.7f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = if (isHi) "बंद करें" else "Close",
                                        tint = ImperialGoldBright,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = ImperialGoldRich.copy(alpha = 0.32f))

                        // 2x2 grid or clean vertical list of the 4 Extra items
                        ImperialExtraMenuItems.forEach { item ->
                            Surface(
                                onClick = { onOpenUrl(item.url) },
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFF470E07),
                                border = BorderStroke(1.dp, ImperialGoldRich.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 56.dp)
                                    .testTag(item.tag)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(ImperialGlowTint)
                                            .border(1.dp, GoldMetallicBrush, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            tint = ImperialGoldBright,
                                            modifier = Modifier.size(21.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isHi) item.titleHi else item.titleEn,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = ImperialIvoryInk
                                            )
                                        )
                                        Text(
                                            text = if (isHi) item.subtitleHi else item.subtitleEn,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 11.sp,
                                                color = ImperialGoldBright.copy(alpha = 0.8f)
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = null,
                                        tint = ImperialGoldWarm,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
