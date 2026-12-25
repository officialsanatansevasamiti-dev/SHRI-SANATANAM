package com.example.ui.dashboard

import com.example.data.*
import com.example.ui.theme.TiroDevanagariFontFamily

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.DashboardProfile
import com.example.data.GranthalayPreviewTarget
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.components.AccountSwitcherDialog
import com.example.ui.components.RemoteCircleImage
import com.example.ui.components.SanatanamComingSoonDialog
import com.example.ui.granthalay.SangamProfileModalDialog
import com.example.ui.theme.PoppinsFontFamily
import com.example.util.QrAndCardHelper
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    seedProfile: DashboardProfile?,
    onLoggedOut: () -> Unit,
    onOpenInrWallet: () -> Unit = {},
    onOpenGranthalay: () -> Unit = {},
    onOpenGranthalayUrl: (String) -> Unit = { onOpenGranthalay() },
    onOpenSangam: () -> Unit = {},
    onOpenAdCenter: () -> Unit = {},
    onOpenDeleteAccount: () -> Unit = {},
    onOpenEditProfile: () -> Unit = {},
    onAccountSwitched: (DashboardProfile) -> Unit = {},
    onSwitchAccountRequest: ((SavedAccountSession) -> Unit)? = null,
    onAddAccountLogin: () -> Unit = {},
    onAddAccountRegister: () -> Unit = {},
    onProfileSynced: (DashboardProfile) -> Unit = {},
    modifier: Modifier = Modifier,
    dashboardViewModel: DashboardViewModel = viewModel()
) {
    val uiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()
    val profile = uiState.profile
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scrollState = rememberScrollState()

    var fullScreenImageUrl by remember { mutableStateOf<String?>(null) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showIdCardDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showAccountSwitcher by remember { mutableStateOf(false) }
    var savedAccounts by remember { mutableStateOf(AccountVault.getSavedAccounts(context)) }
    var activeAccountKey by remember { mutableStateOf(AccountVault.getActiveAccountKey(context)) }
    var comingSoonFeature by remember { mutableStateOf<String?>(null) }
    var activeSangamTarget by remember { mutableStateOf<GranthalayPreviewTarget?>(null) }

    fun reloadVaultState() {
        savedAccounts = AccountVault.getSavedAccounts(context)
        activeAccountKey = AccountVault.getActiveAccountKey(context)
    }

    LaunchedEffect(seedProfile?.username, seedProfile?.identity, activeAccountKey) {
        dashboardViewModel.seedAndRefresh(seedProfile)
        reloadVaultState()
    }

    LaunchedEffect(profile, uiState.boundAccountKey) {
        val currentActiveKey = AccountVault.getActiveAccountKey(context)
        val matchesBound = currentActiveKey.isBlank() || uiState.boundAccountKey.equals(currentActiveKey, ignoreCase = true)
        val matchesProfile = currentActiveKey.isBlank() || AccountVault.isMatchingActiveAccount(context, profile)
        if (matchesBound && matchesProfile && profile != seedProfile) {
            onProfileSynced(profile)
        }
        reloadVaultState()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ShriSanatanamDrawerSheet(
                profile = profile,
                onHomeClick = {
                    scope.launch { drawerState.close() }
                    dashboardViewModel.refreshDashboard()
                },
                onWalletClick = {
                    scope.launch { drawerState.close() }
                    onOpenInrWallet()
                },
                onGranthalayClick = {
                    scope.launch { drawerState.close() }
                    onOpenGranthalay()
                },
                onSangamClick = {
                    scope.launch { drawerState.close() }
                    onOpenSangam()
                },
                onDrishyamClick = {
                    scope.launch { drawerState.close() }
                    comingSoonFeature = "दृश्यम (Drishyam)"
                },
                onViewProfileClick = {
                    scope.launch {
                        drawerState.close()
                        scrollState.animateScrollTo(0)
                    }
                },
                onShareProfileClick = {
                    scope.launch {
                        drawerState.close()
                        QrAndCardHelper.shareReferralWithPromoImage(context, profile)
                    }
                },
                onIdCardClick = {
                    scope.launch { drawerState.close() }
                    showIdCardDialog = true
                },
                onDaanHistoryClick = {
                    scope.launch { drawerState.close() }
                    comingSoonFeature = "दान इतिहास (Daan History)"
                },
                onLogoutClick = {
                    scope.launch { drawerState.close() }
                    dashboardViewModel.logout { nextProfile ->
                        reloadVaultState()
                        if (nextProfile != null) {
                            Toast.makeText(
                                context,
                                "खाता बंद हो गया • अब @${nextProfile.username.ifBlank { nextProfile.displayName }} सक्रिय है",
                                Toast.LENGTH_SHORT
                            ).show()
                            onAccountSwitched(nextProfile)
                            dashboardViewModel.resetAndSwitchToAccount(
                                nextProfile,
                                AccountVault.getActiveAccountKey(context)
                            )
                        } else {
                            Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
                            onLoggedOut()
                        }
                    }
                },
                onAdCenterClick = {
                    scope.launch { drawerState.close() }
                    onOpenAdCenter()
                },
                savedAccountsCount = savedAccounts.size.coerceAtLeast(1),
                onSwitchAccountClick = {
                    scope.launch { drawerState.close() }
                    reloadVaultState()
                    showAccountSwitcher = true
                },
                onDeleteAccountClick = {
                    scope.launch { drawerState.close() }
                    onOpenDeleteAccount()
                }
            )
        },
        modifier = modifier.testTag("dashboard_screen_root")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DashBgCream)
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                // 1) Cover Section with Top Controls (Menu, Search, Edit Profile)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(profile.coverPhoto16x9)
                            .memoryCacheKey(profile.coverPhoto16x9)
                            .diskCacheKey(profile.coverPhoto16x9)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .crossfade(false)
                            .build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = stringResource(R.string.cd_cover_photo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { fullScreenImageUrl = profile.coverPhoto16x9 }
                            .testTag("dashboard_cover_photo")
                    )

                    // Subtle gradient scrims for crisp top control contrast & bottom transition
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.42f),
                                        Color.Transparent,
                                        DashSindoori.copy(alpha = 0.25f)
                                    )
                                )
                            )
                    )

                    // Bottom golden accent strip
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(
                                Brush.horizontalGradient(listOf(DashSindoori, DashBhagwa, DashGold))
                            )
                    )

                    // Overlaid Top Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OverlayCircleIconButton(
                            onClick = { scope.launch { drawerState.open() } },
                            contentDescription = stringResource(R.string.cd_menu),
                            modifier = Modifier.testTag("dashboard_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = stringResource(R.string.cd_menu),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OverlayCircleIconButton(
                                onClick = { dashboardViewModel.refreshDashboard() },
                                contentDescription = "Refresh dashboard"
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            OverlayCircleIconButton(
                                onClick = { showSearchDialog = true },
                                contentDescription = stringResource(R.string.cd_search),
                                modifier = Modifier.testTag("dashboard_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.cd_search),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            OverlayCircleIconButton(
                                onClick = onOpenEditProfile,
                                contentDescription = stringResource(R.string.cd_edit_profile),
                                modifier = Modifier.testTag("dashboard_top_edit_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = stringResource(R.string.cd_edit_profile),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Box {
                                OverlayCircleIconButton(
                                    onClick = {
                                        reloadVaultState()
                                        showMoreMenu = true
                                    },
                                    contentDescription = "More options",
                                    modifier = Modifier.testTag("dashboard_more_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "More options",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false },
                                    modifier = Modifier.background(Color.White)
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "खाता बदलें / जोड़ें (${savedAccounts.size.coerceAtLeast(1)}/10)",
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 13.5.sp,
                                                    color = DashInkDark
                                                )
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.SwitchAccount,
                                                contentDescription = null,
                                                tint = DashDarkBhagwa
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            reloadVaultState()
                                            showAccountSwitcher = true
                                        },
                                        modifier = Modifier.testTag("dashboard_menu_switch_account")
                                    )
                                    HorizontalDivider(color = DashBorderGold)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(R.string.delete_account_menu_label),
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Normal,
                                                    fontSize = 12.5.sp,
                                                    color = DashInkMuted
                                                )
                                            )
                                        },
                                        onClick = {
                                            showMoreMenu = false
                                            onOpenDeleteAccount()
                                        },
                                        modifier = Modifier.testTag("dashboard_menu_delete_account")
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.isLoading) {
                    LinearProgressIndicator(
                        color = DashBhagwa,
                        trackColor = DashBorderGold,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Centered responsive container
                Column(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Spacer(modifier = Modifier.height(10.dp))

                    // 2) Identity Section
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left Avatar + optional Profile Frame + Membership Ribbon
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.offset(y = (-34).dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clickable { fullScreenImageUrl = profile.profilePhoto1x1 },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(88.dp)
                                        .shadow(8.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(DashSindoori, DashBhagwa, DashGold))
                                        )
                                        .padding(3.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(profile.profilePhoto1x1.ifBlank { PortalUrls.FALLBACK_LOGO })
                                            .memoryCacheKey(profile.profilePhoto1x1)
                                            .diskCacheKey(profile.profilePhoto1x1)
                                            .memoryCachePolicy(CachePolicy.ENABLED)
                                            .diskCachePolicy(CachePolicy.ENABLED)
                                            .crossfade(false)
                                            .build(),
                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                        contentDescription = stringResource(R.string.cd_profile_photo),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }

                                if (profile.profileFrame.isNotBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(profile.profileFrame)
                                            .crossfade(true)
                                            .build(),
                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Membership Ribbon Badge
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(listOf(DashSindoori, DashBhagwa))
                                    )
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = profile.effectiveMembershipLabel,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp,
                                        color = Color.White
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // Right Name + @username + Verified Badge
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = profile.displayName,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 19.sp,
                                        color = DashInkDark
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                if (profile.badgeIcon.isNotBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(profile.badgeIcon)
                                            .crossfade(true)
                                            .build(),
                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                        contentDescription = stringResource(R.string.cd_verified_badge),
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else if (profile.isVerified) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = stringResource(R.string.cd_verified_badge),
                                        tint = DashGold,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Text(
                                text = buildString {
                                    append("@${profile.username}")
                                    if (profile.identity.isNotBlank() && !profile.identity.equals(profile.username, ignoreCase = true)) {
                                        append(" • ${profile.identity}")
                                    }
                                },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = DashDarkBhagwa
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Tags: सदस्यता & पद
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-14).dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MetaTagChip(label = "सदस्यता: ${profile.effectiveSadasyata}")
                        MetaTagChip(label = "पद: ${profile.effectivePadTitle}")
                    }

                    if (profile.bio.isNotBlank()) {
                        Text(
                            text = profile.bio,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = DashInkDark
                            ),
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }

                    if (profile.formattedLocation.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = DashSurfaceCream,
                            border = BorderStroke(1.dp, DashBorderGold),
                            modifier = Modifier.padding(bottom = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = DashSindoori,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = profile.formattedLocation,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = DashInkMuted
                                    )
                                )
                            }
                        }
                    }

                    // Two Action Buttons: Edit Profile & Leaderboard
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenEditProfile,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DashBhagwa,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Edit Profile",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                            )
                        }

                        OutlinedButton(
                            onClick = { comingSoonFeature = "लीडरबोर्ड (Leaderboard)" },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, DashGold),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("leaderboard_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = DashDarkBhagwa,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Leaderboard",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = DashDarkBhagwa
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Organization Card
                    Surface(
                        onClick = {
                            activeSangamTarget = GranthalayPreviewTarget(
                                name = profile.orgName.ifBlank { "सनातन सेवा समिति" },
                                roleOrType = profile.orgTagline.ifBlank { "संस्था प्रोफ़ाइल" },
                                photoUrl = profile.orgPhoto,
                                profileUrl = profile.orgLink.ifBlank { PortalUrls.SAMITI_PROFILE }
                            )
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        shadowElevation = 3.dp,
                        border = BorderStroke(1.dp, DashBorderGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("organization_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .border(1.5.dp, DashGold, CircleShape)
                                    .background(Color.White)
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(profile.orgPhoto.ifBlank { PortalUrls.SAMITI_LOGO })
                                        .memoryCacheKey(profile.orgPhoto)
                                        .diskCacheKey(profile.orgPhoto)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .crossfade(false)
                                        .build(),
                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                    contentDescription = profile.orgName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.orgName,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = DashInkDark
                                    )
                                )
                                Text(
                                    text = profile.orgTagline,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 12.sp,
                                        color = DashDarkBhagwa
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = profile.orgLink,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 11.sp,
                                        color = DashInkMuted
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = DashDarkBhagwa,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // 3) Wallet Details Section
                    WalletSection(
                        profile = profile,
                        onViewInrWallet = onOpenInrWallet,
                        onViewPtsWallet = {
                            comingSoonFeature = "प्रतिष्ठा पॉइंट वॉलेट (PTS Wallet)"
                        }
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // 4) Referral Code, Link & QR Card Section
                    ReferralSection(
                        profile = profile,
                        onCopyCode = {
                            QrAndCardHelper.copyToClipboard(
                                context = context,
                                label = "Referral Code",
                                text = profile.referralCodeUpper,
                                toastMessage = "रेफ़रल कोड कॉपी हो गया: ${profile.referralCodeUpper}"
                            )
                        },
                        onCopyLink = {
                            QrAndCardHelper.copyToClipboard(
                                context = context,
                                label = "Referral Link",
                                text = profile.referralLink,
                                toastMessage = "रेफ़रल लिंक कॉपी हो गया!"
                            )
                        },
                        onDownloadCard = {
                            scope.launch {
                                val bmp = QrAndCardHelper.buildReferralCardBitmap(context, profile)
                                val saved = QrAndCardHelper.saveCardToGallery(
                                    context,
                                    bmp,
                                    "sanatanam_referral_${profile.referralCodeUpper}"
                                )
                                Toast.makeText(
                                    context,
                                    if (saved) "रेफ़रल कार्ड गैलरी में सेव हो गया!" else "कार्ड सेव करने में समस्या आई।",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        onShareCard = {
                            scope.launch {
                                val bmp = QrAndCardHelper.buildReferralCardBitmap(context, profile)
                                QrAndCardHelper.shareCardImage(context, bmp, profile)
                            }
                        },
                        onShareReferralText = {
                            scope.launch {
                                QrAndCardHelper.shareReferralWithPromoImage(context, profile)
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(28.dp))
                }
            }
            }
        }
    }

    fullScreenImageUrl?.let { url ->
        FullScreenImageDialog(
            imageUrl = url,
            contentDescription = stringResource(R.string.cd_cover_photo),
            onDismiss = { fullScreenImageUrl = null }
        )
    }

    if (showSearchDialog) {
        PortalSearchDialog(
            onDismiss = { showSearchDialog = false },
            onOpenUrl = { url ->
                if (url == PortalUrls.GRANTHALAY ||
                    url == PortalUrls.GRANTHALAY_DASHBOARD ||
                    url == PortalUrls.GRANTHALAY_INDEX
                ) {
                    onOpenGranthalay()
                } else if (url.contains("granthalay", ignoreCase = true)) {
                    onOpenGranthalayUrl(url)
                } else if (url.contains("sangam", ignoreCase = true)) {
                    activeSangamTarget = GranthalayPreviewTarget(
                        name = "संगम प्रोफ़ाइल",
                        roleOrType = "श्री सनातनम् संगम",
                        profileUrl = url
                    )
                } else {
                    comingSoonFeature = when {
                        url.contains("drishyam", ignoreCase = true) -> "दृश्यम (Drishyam)"
                        else -> "पोर्टल खोज"
                    }
                }
            }
        )
    }

    if (showIdCardDialog) {
        MemberIdCardDialog(
            profile = profile,
            onDismiss = { showIdCardDialog = false },
            onDownloadCard = {
                scope.launch {
                    val bmp = QrAndCardHelper.buildReferralCardBitmap(context, profile)
                    val saved = QrAndCardHelper.saveCardToGallery(
                        context,
                        bmp,
                        "sanatanam_id_${profile.referralCodeUpper}"
                    )
                    Toast.makeText(
                        context,
                        if (saved) "कार्ड गैलरी में सेव हो गया!" else "कार्ड सेव करने में समस्या आई।",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    activeSangamTarget?.let { target ->
        SangamProfileModalDialog(
            profileUrl = target.profileUrl.ifBlank { PortalUrls.SANGAM },
            fallbackName = target.name,
            fallbackRole = target.roleOrType,
            fallbackPhoto = target.photoUrl,
            onDismiss = { activeSangamTarget = null },
            onOpenGranthalayUrl = { bookOrGlUrl ->
                activeSangamTarget = null
                onOpenGranthalayUrl(bookOrGlUrl)
            }
        )
    }

    if (showAccountSwitcher) {
        AccountSwitcherDialog(
            accounts = savedAccounts,
            activeAccountKey = activeAccountKey,
            isHindi = true,
            onDismiss = { showAccountSwitcher = false },
            onSelectAccount = { target ->
                showAccountSwitcher = false
                if (!target.accountKey.equals(activeAccountKey, ignoreCase = true)) {
                    if (onSwitchAccountRequest != null) {
                        onSwitchAccountRequest(target)
                    } else {
                        val switched = AccountVault.switchToAccount(context, target.accountKey)
                        reloadVaultState()
                        if (switched != null) {
                            Toast.makeText(
                                context,
                                "अब @${switched.username.ifBlank { switched.displayName }} सक्रिय है",
                                Toast.LENGTH_SHORT
                            ).show()
                            onAccountSwitched(switched)
                            dashboardViewModel.resetAndSwitchToAccount(switched, target.accountKey)
                        }
                    }
                }
            },
            onLogoutAccount = { target ->
                val (wasActive, nextProfile) = AccountVault.removeAccountByKey(context, target.accountKey)
                reloadVaultState()
                if (wasActive) {
                    showAccountSwitcher = false
                    if (nextProfile != null) {
                        Toast.makeText(
                            context,
                            "खाता बंद हो गया • अब @${nextProfile.username.ifBlank { nextProfile.displayName }} सक्रिय है",
                            Toast.LENGTH_SHORT
                        ).show()
                        onAccountSwitched(nextProfile)
                        dashboardViewModel.resetAndSwitchToAccount(
                            nextProfile,
                            AccountVault.getActiveAccountKey(context)
                        )
                    } else {
                        Toast.makeText(context, "Logged out successfully", Toast.LENGTH_SHORT).show()
                        onLoggedOut()
                    }
                } else {
                    Toast.makeText(
                        context,
                        "@${target.username.ifBlank { target.displayName }} लॉगआउट हो गया",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            onAddAccountLogin = {
                showAccountSwitcher = false
                AccountVault.snapshotActiveSession(context)
                onAddAccountLogin()
            },
            onAddAccountRegister = {
                showAccountSwitcher = false
                AccountVault.snapshotActiveSession(context)
                onAddAccountRegister()
            }
        )
    }

    comingSoonFeature?.let { featureTitle ->
        SanatanamComingSoonDialog(
            featureTitle = featureTitle,
            isHindi = true,
            onDismiss = { comingSoonFeature = null }
        )
    }
}

@Composable
private fun OverlayCircleIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    iconContent: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Black.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            iconContent()
        }
    }
}

@Composable
private fun MetaTagChip(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(DashTintBhagwa)
            .border(1.dp, DashBorderGold, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                color = DashDarkBhagwa
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
