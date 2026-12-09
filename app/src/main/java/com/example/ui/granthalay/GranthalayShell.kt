package com.example.ui.granthalay

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.LibraryBooks
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TempleHindu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.GranthalayCollectionKind
import com.example.data.GranthalayNavTab
import com.example.data.GranthalayPreviewTarget
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlinx.coroutines.launch

// Granthalay Royal Maroon & Metallic Gold Palette matching granthalay.php & index.php
internal val GlMaroonDark = Color(0xFF310906)
internal val GlMaroonDeep = Color(0xFF4E100D)
internal val GlMaroonMid = Color(0xFF65160F)
internal val GlMaroonWarm = Color(0xFF8C2A08)
internal val GlGoldLight = Color(0xFFFFF4C2)
internal val GlGold = Color(0xFFDDB66D)
internal val GlGoldBright = Color(0xFFF4C430)
internal val GlGoldDeep = Color(0xFFA67814)
internal val GlCreamBg = Color(0xFFFAF4E8)
internal val GlCardWhite = Color(0xFFFFFFFF)
internal val GlCardWarmTint = Color(0xFFFFF8EC)
internal val GlInkDark = Color(0xFF2B1206)
internal val GlInkMuted = Color(0xFF6E4B3A)
internal val GlFreeGreen = Color(0xFF1F7A4C)

internal val GlHeaderBrush = Brush.horizontalGradient(
    colors = listOf(GlMaroonDeep, GlMaroonWarm, GlMaroonDeep)
)

internal val GlFooterBrush = Brush.verticalGradient(
    colors = listOf(GlMaroonMid, GlMaroonDark)
)

internal val GlGoldBrush = Brush.linearGradient(
    colors = listOf(GlGoldLight, GlGold, GlGoldBright, GlGoldDeep)
)

internal val GlGoldLineBrush = Brush.horizontalGradient(
    colors = listOf(GlGoldDeep, GlGold, GlGoldLight, GlGold, GlGoldDeep)
)

internal val GlGoldVerticalBrush = Brush.verticalGradient(
    colors = listOf(GlGoldDeep, GlGold, GlGoldLight, GlGold, GlGoldDeep)
)

@Composable
fun GranthalayShell(
    activeTab: GranthalayNavTab,
    searchQuery: String,
    canNavigateBackInsideGranthalay: Boolean,
    previewTarget: GranthalayPreviewTarget?,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onSearchBarClick: () -> Unit,
    onTabSelected: (GranthalayNavTab) -> Unit,
    onBackInsideGranthalay: () -> Unit,
    onOpenSanatanamPortal: () -> Unit,
    onOpenCollection: (GranthalayCollectionKind, String, String) -> Unit,
    onOpenAbout: () -> Unit,
    onOpenDeities: () -> Unit,
    onOpenQrScanner: () -> Unit = {},
    onOpenExternalPortal: (String) -> Unit,
    onDismissPreview: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val shareGranthalay: () -> Unit = {
        val shareText = "🙏 श्री सनातनम् ग्रंथालय 🙏\n" +
            "वेद, पुराण, उपनिषद व आध्यात्मिक पुस्तकों का दिव्य डिजिटल पुस्तकालय:\n" +
            PortalUrls.GRANTHALAY_INDEX
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "श्री सनातनम् ग्रंथालय")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "ग्रंथालय शेयर करें"))
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            GranthalayDrawerSheet(
                onHomePortal = {
                    scope.launch { drawerState.close() }
                    onOpenSanatanamPortal()
                },
                onGranthalayHome = {
                    scope.launch { drawerState.close() }
                    onTabSelected(GranthalayNavTab.HOME)
                },
                onSearchBooks = {
                    scope.launch { drawerState.close() }
                    onTabSelected(GranthalayNavTab.SEARCH)
                },
                onAllBooks = {
                    scope.launch { drawerState.close() }
                    onOpenCollection(
                        GranthalayCollectionKind.ALL_BOOKS,
                        GranthalayCollectionKind.ALL_BOOKS.titleHi,
                        PortalUrls.GRANTHALAY_BOOKS
                    )
                },
                onReadingHistory = {
                    scope.launch { drawerState.close() }
                    onTabSelected(GranthalayNavTab.HISTORY)
                },
                onPurchasedBooks = {
                    scope.launch { drawerState.close() }
                    onOpenCollection(
                        GranthalayCollectionKind.MY_BOOKS,
                        GranthalayCollectionKind.MY_BOOKS.titleHi,
                        PortalUrls.GRANTHALAY_MY_BOOKS
                    )
                },
                onAboutGranthalay = {
                    scope.launch { drawerState.close() }
                    onOpenAbout()
                },
                onShareGranthalay = {
                    scope.launch { drawerState.close() }
                    shareGranthalay()
                },
                onEBooks = {
                    scope.launch { drawerState.close() }
                    onOpenCollection(
                        GranthalayCollectionKind.EBOOKS,
                        GranthalayCollectionKind.EBOOKS.titleHi,
                        PortalUrls.GRANTHALAY_EBOOKS
                    )
                },
                onAudioBooks = {
                    scope.launch { drawerState.close() }
                    onOpenExternalPortal(PortalUrls.SHRUTI_ABOOKS)
                },
                onVideoBooks = {
                    scope.launch { drawerState.close() }
                    onOpenExternalPortal(PortalUrls.DRISHYAM_VBOOKS)
                },
                onDeitiesSangam = {
                    scope.launch { drawerState.close() }
                    onOpenDeities()
                },
                onQrScanner = {
                    scope.launch { drawerState.close() }
                    onOpenQrScanner()
                }
            )
        },
        modifier = modifier
            .fillMaxSize()
            .testTag("granthalay_shell")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(GlCreamBg)
        ) {
            val isWideLayout = maxWidth >= 720.dp

            if (isWideLayout) {
                Row(modifier = Modifier.fillMaxSize()) {
                    GranthalayDesktopSidebar(
                        activeTab = activeTab,
                        onTabSelected = { tab ->
                            if (tab == GranthalayNavTab.SANATANAM) onOpenSanatanamPortal()
                            else onTabSelected(tab)
                        }
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        GranthalayStickyTopBar(
                            searchQuery = searchQuery,
                            showBackButton = canNavigateBackInsideGranthalay,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onBackClick = onBackInsideGranthalay,
                            onSearchQueryChange = onSearchQueryChange,
                            onSearchSubmit = onSearchSubmit,
                            onSearchBarClick = onSearchBarClick,
                            onOpenQrScanner = onOpenQrScanner,
                            onPortalBackClick = onOpenSanatanamPortal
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
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        GranthalayStickyTopBar(
                            searchQuery = searchQuery,
                            showBackButton = canNavigateBackInsideGranthalay,
                            onMenuClick = { scope.launch { drawerState.open() } },
                            onBackClick = onBackInsideGranthalay,
                            onSearchQueryChange = onSearchQueryChange,
                            onSearchSubmit = onSearchSubmit,
                            onSearchBarClick = onSearchBarClick,
                            onOpenQrScanner = onOpenQrScanner,
                            onPortalBackClick = onOpenSanatanamPortal
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .consumeWindowInsets(WindowInsets.systemBars)
                        ) {
                            content()
                        }

                        // Reserved exact bottom clearance for sticky footer bar
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .height(68.dp)
                        )
                    }

                    GranthalayMobileBottomBar(
                        activeTab = activeTab,
                        onTabSelected = { tab ->
                            if (tab == GranthalayNavTab.SANATANAM) onOpenSanatanamPortal()
                            else onTabSelected(tab)
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .zIndex(20f)
                    )
                }
            }
        }
    }

    if (previewTarget != null) {
        GranthalayProfilePreviewDialog(
            target = previewTarget,
            onDismiss = onDismissPreview
        )
    }
}

@Composable
private fun GranthalayStickyTopBar(
    searchQuery: String,
    showBackButton: Boolean,
    onMenuClick: () -> Unit,
    onBackClick: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onSearchBarClick: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onPortalBackClick: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(GlHeaderBrush)
            .statusBarsPadding()
            .zIndex(15f)
            .testTag("granthalay_top_bar")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(GlGoldLineBrush)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Left button: Back arrow inside subpage OR 3-line Menu button
            if (showBackButton) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("granthalay_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "वापस जाएं",
                        tint = GlGoldLight
                    )
                }
            }

            IconButton(
                onClick = onMenuClick,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("granthalay_menu_btn")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = "ग्रंथालय मेनू",
                    tint = GlGoldLight,
                    modifier = Modifier.size(26.dp)
                )
            }

            // Sticky Search Bar matching index.php ("🔍 ग्रंथालय में पुस्तक, लेखक या विषय खोजें...")
            Surface(
                shape = RoundedCornerShape(50),
                color = GlCreamBg,
                border = BorderStroke(1.3.dp, GlGoldBrush),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clickable(onClick = onSearchBarClick)
                    .testTag("granthalay_sticky_search")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "खोजें",
                        tint = GlMaroonDeep,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "ग्रंथालय में पुस्तक, लेखक या विषय खोजें...",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 12.5.sp,
                                    color = GlInkMuted
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            cursorBrush = SolidColor(GlMaroonDeep),
                            textStyle = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = GlInkDark
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    focusManager.clearFocus()
                                    onSearchSubmit(searchQuery)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { focusState ->
                                    if (focusState.isFocused) {
                                        onSearchBarClick()
                                    }
                                }
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "साफ़ करें",
                                tint = GlInkMuted,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenQrScanner,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("granthalay_top_qr_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = "QR स्कैन खोज",
                            tint = GlMaroonDeep,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Quick return button to Shri Sanatanam Portal
            Surface(
                onClick = onPortalBackClick,
                shape = CircleShape,
                color = GlMaroonDark,
                border = BorderStroke(1.2.dp, GlGoldBrush),
                modifier = Modifier
                    .size(44.dp)
                    .testTag("granthalay_top_portal_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = "श्री सनातनम् पोर्टल",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp)
                            .clip(CircleShape)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(GlGoldLineBrush)
        )
    }
}

@Composable
private fun GranthalayMobileBottomBar(
    activeTab: GranthalayNavTab,
    onTabSelected: (GranthalayNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("granthalay_bottom_nav")
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(GlFooterBrush)
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(GlGoldLineBrush)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                GlBottomNavItem(
                    label = "होमपेज",
                    icon = Icons.Rounded.Home,
                    selected = activeTab == GranthalayNavTab.HOME,
                    onClick = { onTabSelected(GranthalayNavTab.HOME) },
                    testTag = "gl_nav_home",
                    modifier = Modifier.weight(1f)
                )

                GlBottomNavItem(
                    label = "खोज",
                    icon = Icons.Rounded.Search,
                    selected = activeTab == GranthalayNavTab.SEARCH,
                    onClick = { onTabSelected(GranthalayNavTab.SEARCH) },
                    testTag = "gl_nav_search",
                    modifier = Modifier.weight(1f)
                )

                // Center slot reserved for raised Sanatanam Logo Medallion
                Box(
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabSelected(GranthalayNavTab.SANATANAM) }
                        )
                        .testTag("gl_nav_sanatanam_slot"),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = "सनातनम",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            color = GlGoldLight
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                GlBottomNavItem(
                    label = "हिस्ट्री",
                    icon = Icons.Rounded.History,
                    selected = activeTab == GranthalayNavTab.HISTORY,
                    onClick = { onTabSelected(GranthalayNavTab.HISTORY) },
                    testTag = "gl_nav_history",
                    modifier = Modifier.weight(1f)
                )

                GlBottomNavItem(
                    label = "ऑल बुक्स",
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    selected = activeTab == GranthalayNavTab.ALL_BOOKS,
                    onClick = { onTabSelected(GranthalayNavTab.ALL_BOOKS) },
                    testTag = "gl_nav_all_books",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Elevated Center Circular Medallion with Shri Sanatanam logo -> returns to Main Portal
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .navigationBarsPadding()
                .offset(y = (-16).dp)
                .size(58.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = GlGoldBright,
                    spotColor = GlGoldBright
                )
                .clip(CircleShape)
                .background(GlMaroonDeep)
                .border(2.5.dp, GlGoldBrush, CircleShape)
                .clickable { onTabSelected(GranthalayNavTab.SANATANAM) }
                .testTag("gl_nav_sanatanam"),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.shri_sanatanam_logo),
                contentDescription = "श्री सनातनम् मुख्य पोर्टल",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun GlBottomNavItem(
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
        label = "gl_nav_ind"
    )
    val tint = if (selected) GlGoldLight else Color(0xFFDDC59E)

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
                .width(indicatorWidth)
                .height(2.5.dp)
                .clip(RoundedCornerShape(50))
                .background(GlGoldLineBrush)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp))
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
private fun GranthalayDesktopSidebar(
    activeTab: GranthalayNavTab,
    onTabSelected: (GranthalayNavTab) -> Unit
) {
    Row(
        modifier = Modifier
            .width(94.dp)
            .fillMaxHeight()
            .background(GlFooterBrush)
            .zIndex(20f)
            .testTag("granthalay_desktop_sidebar")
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
            // Top Granthalay Emblem
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(GlGoldBrush)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(GlMaroonDeep)
                        .clickable { onTabSelected(GranthalayNavTab.SANATANAM) },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = "सनातनम",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Text(
                    text = "ग्रंथालय",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        brush = GlGoldBrush
                    ),
                    maxLines = 1
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlSidebarItem(
                    label = "होमपेज",
                    icon = Icons.Rounded.Home,
                    selected = activeTab == GranthalayNavTab.HOME,
                    onClick = { onTabSelected(GranthalayNavTab.HOME) }
                )
                GlSidebarItem(
                    label = "खोज",
                    icon = Icons.Rounded.Search,
                    selected = activeTab == GranthalayNavTab.SEARCH,
                    onClick = { onTabSelected(GranthalayNavTab.SEARCH) }
                )
                GlSidebarItem(
                    label = "हिस्ट्री",
                    icon = Icons.Rounded.History,
                    selected = activeTab == GranthalayNavTab.HISTORY,
                    onClick = { onTabSelected(GranthalayNavTab.HISTORY) }
                )
                GlSidebarItem(
                    label = "ऑल बुक्स",
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    selected = activeTab == GranthalayNavTab.ALL_BOOKS,
                    onClick = { onTabSelected(GranthalayNavTab.ALL_BOOKS) }
                )
            }

            // Bottom Sanatanam Portal Return Button
            GlSidebarItem(
                label = "सनातनम",
                icon = Icons.Rounded.TempleHindu,
                selected = false,
                onClick = { onTabSelected(GranthalayNavTab.SANATANAM) }
            )
        }

        Box(
            modifier = Modifier
                .width(1.5.dp)
                .fillMaxHeight()
                .background(GlGoldVerticalBrush)
        )
    }
}

@Composable
private fun GlSidebarItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) GlGoldLight else Color(0xFFDDC59E)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) Color(0x40FFD25A) else Color.Transparent)
            .then(
                if (selected) Modifier.border(1.dp, GlGoldBrush, RoundedCornerShape(14.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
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
private fun GranthalayDrawerSheet(
    onHomePortal: () -> Unit,
    onGranthalayHome: () -> Unit,
    onSearchBooks: () -> Unit,
    onAllBooks: () -> Unit,
    onReadingHistory: () -> Unit,
    onPurchasedBooks: () -> Unit,
    onAboutGranthalay: () -> Unit,
    onShareGranthalay: () -> Unit,
    onEBooks: () -> Unit,
    onAudioBooks: () -> Unit,
    onVideoBooks: () -> Unit,
    onDeitiesSangam: () -> Unit,
    onQrScanner: () -> Unit
) {
    ModalDrawerSheet(
        drawerContainerColor = GlCreamBg,
        modifier = Modifier
            .widthIn(max = 310.dp)
            .testTag("granthalay_drawer_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // Drawer Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GlHeaderBrush)
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = "श्री सनातनम् ग्रंथालय",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(2.dp, GlGoldBrush, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "GRANTHALAY",
                            style = TextStyle(
                                fontFamily = CinzelDecorativeFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                brush = GlGoldBrush
                            )
                        )
                        Text(
                            text = "श्री सनातनम् डिजिटल पुस्तकालय",
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontSize = 12.5.sp,
                                color = GlGoldLight
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            GlDrawerItem("🏠 होम (Portal)", Icons.Rounded.Home, onHomePortal)
            GlDrawerItem("📚 ग्रंथालय डैशबोर्ड", Icons.AutoMirrored.Rounded.LibraryBooks, onGranthalayHome)
            GlDrawerItem("🔍 बुक खोजें", Icons.Rounded.Search, onSearchBooks)
            GlDrawerItem("📷 QR स्कैन खोज", Icons.Rounded.QrCodeScanner, onQrScanner)
            GlDrawerItem("📚 सभी पुस्तकें", Icons.AutoMirrored.Rounded.MenuBook, onAllBooks)
            GlDrawerItem("🕘 Reading History", Icons.Rounded.History, onReadingHistory)
            GlDrawerItem("🛒 Purchased Books", Icons.Rounded.ShoppingBag, onPurchasedBooks)

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = GlGold.copy(alpha = 0.4f)
            )

            GlDrawerItem("📘 E-Books", Icons.AutoMirrored.Rounded.MenuBook, onEBooks)
            GlDrawerItem("🎧 Audio Books", Icons.Rounded.Headphones, onAudioBooks)
            GlDrawerItem("🎬 Video Books", Icons.Rounded.Movie, onVideoBooks)
            GlDrawerItem("🙏 देवी-देवता / संगम", Icons.Rounded.TempleHindu, onDeitiesSangam)

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                color = GlGold.copy(alpha = 0.4f)
            )

            GlDrawerItem("📖 ग्रंथालय के बारे में", Icons.Rounded.Info, onAboutGranthalay)
            GlDrawerItem("📤 ग्रंथालय शेयर करें", Icons.Rounded.Share, onShareGranthalay)

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun GlDrawerItem(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
            )
        },
        icon = { Icon(imageVector = icon, contentDescription = null) },
        selected = false,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            unselectedIconColor = GlMaroonDeep,
            unselectedTextColor = GlInkDark
        ),
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
    )
}

@Composable
private fun GranthalayProfilePreviewDialog(
    target: GranthalayPreviewTarget,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlCreamBg,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(2.dp, GlGoldBrush, CircleShape)
                        .background(GlCardWarmTint),
                    contentAlignment = Alignment.Center
                ) {
                    if (target.photoUrl.isNotBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(target.photoUrl)
                                .crossfade(true)
                                .build(),
                            imageLoader = SanatanamNetworkClient.imageLoader(context),
                            error = painterResource(id = R.drawable.shri_sanatanam_logo),
                            contentDescription = target.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.TempleHindu,
                            contentDescription = target.name,
                            tint = GlMaroonDeep
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = target.name,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = GlInkDark
                        )
                    )
                    Text(
                        text = target.roleOrType,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 12.sp,
                            color = GlInkMuted
                        )
                    )
                }
            }
        },
        text = {
            Text(
                text = "संगम प्रोफ़ाइल पृष्ठ अगले अपडेट में जोड़ा जाएगा। अभी आप ग्रंथालय में सभी पुस्तकें, श्रेणियाँ और पठन सामग्री देख व पढ़ सकते हैं।",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = GlInkDark
                )
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "ठीक है",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = GlGoldLight
                    )
                )
            }
        }
    )
}
