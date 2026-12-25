package com.example.ui.sangam

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamDestination
import com.example.ui.components.ImperialDharmaIcons
import com.example.ui.components.SanatanamComingSoonDialog
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SangamShell(
    uiState: SangamUiState,
    isLoggedIn: Boolean,
    onSelectDestination: (SangamDestination) -> Unit,
    onOpenSanatanamHome: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenOwnProfile: () -> Unit = {},
    onShowComingSoon: (String) -> Unit,
    onDismissComingSoon: () -> Unit,
    onClearToast: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.toastMessage) {
        if (uiState.toastMessage != null) {
            delay(2600L)
            onClearToast()
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    uiState.comingSoonFeatureTitle?.let { featureTitle ->
        SanatanamComingSoonDialog(
            featureTitle = featureTitle,
            isHindi = true,
            onDismiss = onDismissComingSoon
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SangamDrawerSheet(
                currentDestination = uiState.currentDestination,
                isLoggedIn = isLoggedIn,
                onClose = { scope.launch { drawerState.close() } },
                onSelectDestination = { dest ->
                    scope.launch { drawerState.close() }
                    onSelectDestination(dest)
                },
                onOpenShruti = {
                    scope.launch { drawerState.close() }
                    onSelectDestination(SangamDestination.SHRUTI)
                },
                onOpenSamvad = {
                    scope.launch { drawerState.close() }
                    onShowComingSoon("संवाद (Samvad)")
                },
                onOpenDashboard = {
                    scope.launch { drawerState.close() }
                    onOpenDashboard()
                },
                onOpenOwnProfile = {
                    scope.launch { drawerState.close() }
                    onOpenOwnProfile()
                },
                onOpenLogin = {
                    scope.launch { drawerState.close() }
                    onOpenLogin()
                }
            )
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("sangam_shell_root")
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 720.dp

            if (isWide) {
                Row(modifier = Modifier.fillMaxSize()) {
                    SangamVerticalSidebar(
                        currentDestination = uiState.currentDestination,
                        onSelectDestination = onSelectDestination,
                        onOpenSanatanamHome = onOpenSanatanamHome
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .background(SangamCreamBg)
                    ) {
                        SangamTopHeader(
                            onOpenMenu = { scope.launch { drawerState.open() } },
                            onTitleClick = { onSelectDestination(SangamDestination.FEED) },
                            onSearchClick = { onSelectDestination(SangamDestination.SEARCH) }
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
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(SangamCreamBg)
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        SangamTopHeader(
                            onOpenMenu = { scope.launch { drawerState.open() } },
                            onTitleClick = { onSelectDestination(SangamDestination.FEED) },
                            onSearchClick = { onSelectDestination(SangamDestination.SEARCH) }
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .consumeWindowInsets(WindowInsets.systemBars)
                        ) {
                            content()
                        }
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .height(74.dp)
                        )
                    }

                    SangamBottomFooterBar(
                        currentDestination = uiState.currentDestination,
                        onSelectDestination = onSelectDestination,
                        onOpenSanatanamHome = onOpenSanatanamHome,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .zIndex(20f)
                    )
                }
            }

            // Royal Toast Pill
            AnimatedVisibility(
                visible = !uiState.toastMessage.isNullOrBlank(),
                enter = fadeIn() + slideInVertically { it / 2 },
                exit = fadeOut() + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (isWide) 24.dp else 88.dp, start = 16.dp, end = 16.dp)
                    .zIndex(50f)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SangamMaroonDeep,
                    border = BorderStroke(1.2.dp, SangamGold),
                    shadowElevation = 10.dp,
                    modifier = Modifier.testTag("sangam_toast")
                ) {
                    Text(
                        text = uiState.toastMessage.orEmpty(),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = SangamGoldChampagne
                        ),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SangamTopHeader(
    onOpenMenu: () -> Unit,
    onTitleClick: () -> Unit,
    onSearchClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SangamHeaderBrush)
            .statusBarsPadding()
            .zIndex(15f)
            .testTag("sangam_top_header")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Hamburger Menu Button (>= 48.dp touch target)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onOpenMenu)
                    .testTag("sangam_menu_btn"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, SangamGold.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = "मेनू खोलें",
                        tint = SangamGoldChampagne,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Center VIP Cinzel Title "Shri Sanatanam"
            Text(
                text = "Shri Sanatanam",
                style = TextStyle(
                    fontFamily = CinzelDecorativeFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 0.7.sp,
                    brush = SangamGoldTextBrush
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onTitleClick)
                    .padding(horizontal = 6.dp)
                    .testTag("sangam_header_title"),
                textAlign = TextAlign.Center
            )

            // Search Bar / Pill Button -> Always opens Sangam Search screen
            Surface(
                onClick = onSearchClick,
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .padding(vertical = 4.dp)
                    .testTag("sangam_header_search_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "खोजें",
                        tint = SangamGoldChampagne,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "सर्च",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = SangamGoldChampagne
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(SangamGoldBorderBrush)
        )
    }
}

@Composable
private fun SangamBottomFooterBar(
    currentDestination: SangamDestination,
    onSelectDestination: (SangamDestination) -> Unit,
    onOpenSanatanamHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sangam_bottom_footer")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(SangamFooterBrush)
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(SangamGoldBorderBrush)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                // 1) Trishool + संगम -> Sangam Home page
                SangamFooterItem(
                    label = "संगम",
                    icon = ImperialDharmaIcons.Trishool,
                    selected = currentDestination == SangamDestination.HOME,
                    onClick = { onSelectDestination(SangamDestination.HOME) },
                    testTag = "sangam_footer_home",
                    modifier = Modifier.weight(1f)
                )

                // 2) Search icon + सर्च -> Sangam Search page
                SangamFooterItem(
                    label = "सर्च",
                    icon = Icons.Rounded.Search,
                    selected = currentDestination == SangamDestination.SEARCH,
                    onClick = { onSelectDestination(SangamDestination.SEARCH) },
                    testTag = "sangam_footer_search",
                    modifier = Modifier.weight(1f)
                )

                // 3) Center slot for Shri Sanatanam official logo -> main App Home page
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenSanatanamHome
                        )
                        .testTag("sangam_footer_logo_slot"),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = "होम",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = SangamGoldChampagne
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }

                // 4) Feed icon + फ़ीड -> Sangam Feed page
                SangamFooterItem(
                    label = "फ़ीड",
                    icon = Icons.Rounded.DynamicFeed,
                    selected = currentDestination == SangamDestination.FEED ||
                        currentDestination == SangamDestination.LIKED ||
                        currentDestination == SangamDestination.NAMASKAR ||
                        currentDestination == SangamDestination.SAVED,
                    onClick = { onSelectDestination(SangamDestination.FEED) },
                    testTag = "sangam_footer_feed",
                    modifier = Modifier.weight(1f)
                )

                // 5) Drishyam Video icon + दृश्यम -> Drishyam page
                SangamFooterItem(
                    label = "दृश्यम",
                    icon = Icons.Rounded.OndemandVideo,
                    selected = currentDestination == SangamDestination.DRISHYAM,
                    onClick = { onSelectDestination(SangamDestination.DRISHYAM) },
                    testTag = "sangam_footer_drishyam",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Raised Center Official Shri Sanatanam Logo Medallion -> returns to Main App Home Page
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .navigationBarsPadding()
                .offset(y = (-16).dp)
                .size(56.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = SangamGold,
                    spotColor = SangamGold
                )
                .clip(CircleShape)
                .background(SangamGoldBorderBrush)
                .padding(2.dp)
                .clip(CircleShape)
                .background(SangamMaroonDeep)
                .clickable(onClick = onOpenSanatanamHome)
                .testTag("sangam_footer_sanatanam_logo"),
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
                contentDescription = "श्री सनातनम् होम पृष्ठ पर जाएं",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun SangamFooterItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) SangamGoldBright else Color(0xFFDDC59E)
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
        Box(
            modifier = Modifier
                .width(if (selected) 26.dp else 0.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(50))
                .background(SangamGoldBorderBrush)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) Color(0x40FFD25A) else Color.Transparent),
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
private fun SangamVerticalSidebar(
    currentDestination: SangamDestination,
    onSelectDestination: (SangamDestination) -> Unit,
    onOpenSanatanamHome: () -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .width(92.dp)
            .fillMaxHeight()
            .background(SangamFooterBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Official Logo -> App Home
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(SangamGoldBorderBrush)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSanatanamHome)
                    .testTag("sangam_rail_sanatanam_logo")
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(PortalUrls.OFFICIAL_LOGO)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .build(),
                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                    contentDescription = "श्री सनातनम् होम",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "मुख्य होम",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = SangamGoldChampagne
                ),
                maxLines = 1
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SangamSidebarItem(
                label = "संगम",
                icon = ImperialDharmaIcons.Trishool,
                selected = currentDestination == SangamDestination.HOME,
                onClick = { onSelectDestination(SangamDestination.HOME) }
            )
            SangamSidebarItem(
                label = "सर्च",
                icon = Icons.Rounded.Search,
                selected = currentDestination == SangamDestination.SEARCH,
                onClick = { onSelectDestination(SangamDestination.SEARCH) }
            )
            SangamSidebarItem(
                label = "फ़ीड",
                icon = Icons.Rounded.DynamicFeed,
                selected = currentDestination == SangamDestination.FEED,
                onClick = { onSelectDestination(SangamDestination.FEED) }
            )
            SangamSidebarItem(
                label = "दृश्यम",
                icon = Icons.Rounded.OndemandVideo,
                selected = currentDestination == SangamDestination.DRISHYAM,
                onClick = { onSelectDestination(SangamDestination.DRISHYAM) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun SangamSidebarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) SangamGoldBright else Color(0xFFDDC59E)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0x40FFD25A) else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, SangamGold, RoundedCornerShape(14.dp)) else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 10.sp,
                color = tint
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun SangamDrawerSheet(
    currentDestination: SangamDestination,
    isLoggedIn: Boolean,
    onClose: () -> Unit,
    onSelectDestination: (SangamDestination) -> Unit,
    onOpenShruti: () -> Unit,
    onOpenSamvad: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenOwnProfile: () -> Unit,
    onOpenLogin: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = SangamMaroonPrimary,
        modifier = Modifier
            .width(300.dp)
            .testTag("sangam_navigation_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(SangamDrawerBgBrush)
                .navigationBarsPadding()
        ) {
            // Drawer Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SangamMaroonDeep.copy(alpha = 0.58f))
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Shri Sanatanam",
                        style = TextStyle(
                            fontFamily = CinzelDecorativeFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            brush = SangamGoldTextBrush
                        )
                    )
                    Text(
                        text = "शाही सनातन सांस्कृतिक मंच",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.sp,
                            color = SangamGoldChampagne.copy(alpha = 0.85f)
                        )
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClose)
                        .testTag("sangam_drawer_close_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(1.dp, SangamGold.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "बंद करें",
                            tint = SangamGoldChampagne,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = SangamGold.copy(alpha = 0.35f))

            // Exact Drawer Items matching feed.php <aside id="sanatanDrawer">
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SangamDrawerEntry(
                    emoji = "🕉️",
                    label = "संगम फीड",
                    selected = currentDestination == SangamDestination.FEED,
                    testTag = "drawer_item_feed",
                    onClick = { onSelectDestination(SangamDestination.FEED) }
                )
                SangamDrawerEntry(
                    emoji = "🎬",
                    label = "दृश्यम",
                    selected = currentDestination == SangamDestination.DRISHYAM,
                    testTag = "drawer_item_drishyam",
                    onClick = { onSelectDestination(SangamDestination.DRISHYAM) }
                )
                SangamDrawerEntry(
                    emoji = "🎧",
                    label = "श्रुति",
                    selected = currentDestination == SangamDestination.SHRUTI,
                    testTag = "drawer_item_shruti",
                    onClick = onOpenShruti
                )
                SangamDrawerEntry(
                    emoji = "💬",
                    label = "संवाद",
                    selected = false,
                    testTag = "drawer_item_samvad",
                    onClick = onOpenSamvad
                )
                SangamDrawerEntry(
                    emoji = "🔍",
                    label = "सर्च",
                    selected = currentDestination == SangamDestination.SEARCH,
                    testTag = "drawer_item_search",
                    onClick = { onSelectDestination(SangamDestination.SEARCH) }
                )

                HorizontalDivider(
                    color = SangamGold.copy(alpha = 0.3f),
                    modifier = Modifier.padding(vertical = 6.dp)
                )

                SangamDrawerEntry(
                    emoji = "🔖",
                    label = "Saved आइटम्स",
                    selected = currentDestination == SangamDestination.SAVED,
                    testTag = "drawer_item_saved",
                    onClick = { onSelectDestination(SangamDestination.SAVED) }
                )
                SangamDrawerEntry(
                    emoji = "👍",
                    label = "लाइक्ड आइटम्स",
                    selected = currentDestination == SangamDestination.LIKED,
                    testTag = "drawer_item_liked",
                    onClick = { onSelectDestination(SangamDestination.LIKED) }
                )
                SangamDrawerEntry(
                    emoji = "🙏",
                    label = "नमस्कृत items",
                    selected = currentDestination == SangamDestination.NAMASKAR,
                    testTag = "drawer_item_namaskar",
                    onClick = { onSelectDestination(SangamDestination.NAMASKAR) }
                )

                if (isLoggedIn) {
                    SangamDrawerEntry(
                        emoji = "🪪",
                        label = "मेरी प्रोफ़ाइल",
                        selected = currentDestination == SangamDestination.USER_PROFILE,
                        testTag = "drawer_item_my_profile",
                        onClick = onOpenOwnProfile
                    )
                    SangamDrawerEntry(
                        emoji = "👤",
                        label = "मेरा डैशबोर्ड",
                        selected = false,
                        testTag = "drawer_item_dashboard",
                        onClick = onOpenDashboard
                    )
                } else {
                    SangamDrawerEntry(
                        emoji = "🔑",
                        label = "लॉगिन",
                        selected = false,
                        testTag = "drawer_item_login",
                        onClick = onOpenLogin
                    )
                }
            }

            HorizontalDivider(color = SangamGold.copy(alpha = 0.3f))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SangamMaroonDeep.copy(alpha = 0.45f))
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "धर्मो रक्षति रक्षितः • Shri Sanatanam",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 11.5.sp,
                        color = SangamGoldChampagne.copy(alpha = 0.85f)
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SangamDrawerEntry(
    emoji: String,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) SangamBhagwaOrange.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.06f),
        border = if (selected) BorderStroke(1.dp, SangamGold.copy(alpha = 0.6f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = emoji, fontSize = 18.sp)
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp,
                    color = if (selected) SangamGoldChampagne else SangamCreamCard
                )
            )
        }
    }
}
