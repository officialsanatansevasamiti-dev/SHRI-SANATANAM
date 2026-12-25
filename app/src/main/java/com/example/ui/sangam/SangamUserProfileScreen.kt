package com.example.ui.sangam

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ads.AdPlacement
import com.example.ads.NativeAdStyle
import com.example.ads.SanatanamAdRules
import com.example.ads.SanatanamNativeAd
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamSuggestion
import com.example.data.SangamUserPostTile
import com.example.data.SangamUserProfileData
import com.example.data.SangamUserProfileTab
import com.example.data.SangamUserSuggestionItem
import com.example.data.isRealProfilePhotoUrl
import com.example.data.formatSangamCount
import com.example.data.formatSssId
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper
import kotlinx.coroutines.delay

// =====================================================================
// EXACT DESIGN REFRESH TOKENS from /sangam/profile/user.php
// =====================================================================
private val UserSindoor = Color(0xFFD83A1B)
private val UserSindoorDeep = Color(0xFF9E1F12)
private val UserSaffron = Color(0xFFF57C16)
private val UserSaffronSoft = Color(0xFFFFF0E2)
private val UserGold = Color(0xFFE3AD2E)
private val UserCream = Color(0xFFFFFCF7)
private val UserSurface = Color(0xFFFFFFFF)
private val UserInk = Color(0xFF361B15)
private val UserMuted = Color(0xFF8D6150)
private val UserLine = Color(0xFFF1E1C8)
private val UserHandleTint = Color(0xFFA2562C)
private val UserDanger = Color(0xFFC92218)

private val UserOuterBg = Color(0xFFFBF1E1)
private val UserShellBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFDF8), Color(0xFFFFFAF1))
)
private val UserCoverFallbackBrush = Brush.linearGradient(
    colors = listOf(UserSaffron, UserSindoor)
)
private val UserCoverStripeBrush = Brush.horizontalGradient(
    colors = listOf(UserSindoor, UserSaffron, UserGold, UserSaffron, UserSindoor)
)
private val UserAartiRingBrush = Brush.sweepGradient(
    colors = listOf(
        Color(0xFFFFE28A),
        Color(0xFFF0A21B),
        Color(0xFFFF7A18),
        UserSindoor,
        Color(0xFFF0A21B),
        Color(0xFFFFE28A)
    )
)
private val UserNameGradientBrush = Brush.horizontalGradient(
    colors = listOf(Color(0xFF8F1C10), UserSindoor, Color(0xFFE8891A))
)
private val UserVerifiedBrush = Brush.linearGradient(
    colors = listOf(UserSaffron, Color(0xFFE03131))
)
private val UserMembershipPillBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFF8EC), Color(0xFFFFECCD))
)
private val UserPadPillBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFE03131), UserSaffron)
)
private val UserStatCardBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFF8EC))
)
private val UserPrimaryBtnBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFF8A1F), Color(0xFFE8501A), Color(0xFFC9301A))
)
private val UserFollowingBtnBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFF1DF))
)
private val UserOrgCardBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFF6E6))
)
private val UserSuggestCardBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFF7EA))
)
private val UserSuggestFollowBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFF8A1F), Color(0xFFE8501A))
)
private val UserActiveTabBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFF8A1F), UserSindoor)
)
private val UserEmptyCardBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFFFFF), Color(0xFFFFF8EC))
)
private val UserOmBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFF0A21B), UserSindoor)
)
private val UserToastBrush = Brush.linearGradient(
    colors = listOf(UserSindoorDeep, UserSindoor)
)

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun SangamUserProfileScreen(
    username: String,
    profile: SangamUserProfileData?,
    isLoading: Boolean,
    errorMessage: String?,
    isFollowBusy: Boolean,
    isHi: Boolean = true,
    onBackClick: () -> Unit,
    onRetry: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenPost: (String) -> Unit,
    followBusyUsernames: Set<String> = emptySet(),
    feedSuggestions: List<SangamSuggestion> = emptyList(),
    onLoadMoreSuggestions: () -> Unit = {},
    onFollowSuggestion: ((String) -> Unit)? = null,
    onRequireLogin: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember(username) { mutableStateOf(SangamUserProfileTab.POSTS) }
    var fullImageUrl by remember { mutableStateOf<String?>(null) }
    var fullImageTitle by remember { mutableStateOf("") }
    var activeConnectionsMode by remember(username) { mutableStateOf<com.example.data.SangamConnectionsMode?>(null) }
    var menuExpanded by remember { mutableStateOf(false) }
    var localToast by remember { mutableStateOf<String?>(null) }
    val suggestionFollowState = remember(username) { mutableStateMapOf<String, Boolean>() }

    LaunchedEffect(localToast) {
        if (localToast != null) {
            delay(2600L)
            localToast = null
        }
    }

    BackHandler {
        if (fullImageUrl != null) {
            fullImageUrl = null
        } else {
            onBackClick()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(UserOuterBg)
            .testTag("sangam_user_profile_screen")
    ) {
        // Radial warm saffron glow at top matching body CSS
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD9A8), Color.Transparent),
                    center = androidx.compose.ui.geometry.Offset(size.width / 2f, -size.height * 0.06f),
                    radius = size.width * 1.15f
                ),
                center = androidx.compose.ui.geometry.Offset(size.width / 2f, -size.height * 0.06f),
                radius = size.width * 1.15f
            )
        }

        when {
            profile?.isUnavailable == true -> {
                SangamProfileUnavailableCard(
                    username = username,
                    onOpenSearch = onOpenSearch,
                    onBackHome = onBackClick,
                    modifier = Modifier.fillMaxSize()
                )
            }

            profile == null && isLoading -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = UserSindoor)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isHi) "प्रोफ़ाइल लोड हो रही है..." else "Loading profile...",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = UserSindoorDeep
                        )
                    )
                }
            }

            profile == null && errorMessage != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = UserSurface,
                        border = BorderStroke(1.dp, UserLine),
                        shadowElevation = 4.dp,
                        modifier = Modifier.widthIn(max = 420.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "🕉️", fontSize = 38.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = errorMessage,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 13.5.sp,
                                    color = UserInk
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onRetry,
                                    colors = ButtonDefaults.buttonColors(containerColor = UserSindoor),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isHi) "पुनः प्रयास" else "Retry", fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold)
                                }
                                Surface(
                                    onClick = onBackClick,
                                    shape = RoundedCornerShape(50),
                                    color = UserSaffronSoft,
                                    border = BorderStroke(1.dp, UserLine),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 18.dp)
                                    ) {
                                        Text(
                                            text = if (isHi) "वापस" else "Back",
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = UserSindoorDeep
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            profile != null -> {
                val displayName = profile.displayNameForLang(isHi)
                val coverUrl = profile.coverPhotoUrl.ifBlank { profile.profilePhotoUrl }
                val cleanSss = formatSssId(profile.sssId)
                val hasSss = profile.sssId.isNotBlank() && cleanSss != "SSS — — —"
                val mergedUserSuggestions = remember(profile.username, profile.suggestions, feedSuggestions) {
                    val selfKey = profile.username.trim().lowercase()
                    val seen = linkedMapOf<String, SangamUserSuggestionItem>()
                    profile.suggestions.forEach { item ->
                        val k = item.username.trim().lowercase()
                        if (k.isNotBlank() && k != selfKey) {
                            seen[k] = item
                        }
                    }
                    feedSuggestions.forEach { item ->
                        val k = item.username.trim().lowercase()
                        if (k.isNotBlank() && k != selfKey) {
                            val existing = seen[k]
                            if (existing == null) {
                                seen[k] = SangamUserSuggestionItem(
                                    name = item.name,
                                    username = item.username,
                                    photoUrl = item.photo
                                )
                            } else if (!isRealProfilePhotoUrl(existing.photoUrl) && isRealProfilePhotoUrl(item.photo)) {
                                seen[k] = existing.copy(
                                    name = existing.name.ifBlank { item.name },
                                    photoUrl = item.photo
                                )
                            }
                        }
                    }
                    seen.values.toList()
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(UserShellBrush)
                        .widthIn(max = 760.dp)
                        .align(Alignment.TopCenter)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Optional top linear sync bar while live data refreshes
                        if (isLoading) {
                            item(key = "profile_sync_bar") {
                                LinearProgressIndicator(
                                    color = UserSaffron,
                                    trackColor = UserSaffronSoft,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                )
                            }
                        }

                        // 1) COVER (230.dp, bottom radius 34.dp, 4.dp rainbow bar) + OVERLAPPING LEFT-ALIGNED IDENTITY ROW
                        item(key = "profile_cover_and_identity") {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                // Cover Banner
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(230.dp)
                                        .testTag("profile_cover_image")
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp))
                                            .background(UserCoverFallbackBrush)
                                            .clickable {
                                                fullImageUrl = coverUrl
                                                fullImageTitle = displayName
                                            }
                                    ) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(coverUrl)
                                                .crossfade(true)
                                                .build(),
                                            imageLoader = SanatanamNetworkClient.imageLoader(context),
                                            error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                            contentDescription = "$displayName cover",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        // Exact .cover-shade overlay
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        0f to Color(0x473C0804),
                                                        0.35f to Color.Transparent,
                                                        1f to Color(0x61781C0A)
                                                    )
                                                )
                                        )
                                    }

                                    // Exact 4.dp bottom sindoor-saffron-gold stripe (.cover-wrap::after)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp)
                                            .offset(y = 1.dp)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(UserCoverStripeBrush)
                                    )

                                    // Top-left circular frosted back button (48.dp touch target)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .statusBarsPadding()
                                            .padding(8.dp)
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable(onClick = onBackClick)
                                            .testTag("profile_back_btn"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .shadow(6.dp, CircleShape, ambientColor = Color(0xFF781C0A).copy(alpha = 0.2f))
                                                .clip(CircleShape)
                                                .background(Color(0xE0FFFAF0))
                                                .border(1.dp, Color.White.copy(alpha = 0.88f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = if (isHi) "वापस जाएं" else "Go back",
                                                tint = UserSindoorDeep,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    // Top-right circular frosted more-btn matching user.php (.more-btn)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .statusBarsPadding()
                                            .padding(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(CircleShape)
                                                .clickable { menuExpanded = true }
                                                .testTag("profile_more_btn"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(42.dp)
                                                    .shadow(6.dp, CircleShape, ambientColor = Color(0xFF781C0A).copy(alpha = 0.2f))
                                                    .clip(CircleShape)
                                                    .background(Color(0xE0FFFAF0))
                                                    .border(1.dp, Color.White.copy(alpha = 0.88f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.MoreVert,
                                                    contentDescription = if (isHi) "अधिक विकल्प" else "More options",
                                                    tint = UserSindoorDeep,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                            modifier = Modifier.background(UserSurface)
                                        ) {
                                            DropdownMenuItem(
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.IosShare,
                                                        contentDescription = null,
                                                        tint = UserInk,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                },
                                                text = {
                                                    Text(
                                                        text = "प्रोफ़ाइल शेयर करें",
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.SemiBold,
                                                        fontSize = 13.5.sp,
                                                        color = UserInk
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    SangamProfileCardUtils.sharePlainText(
                                                        context = context,
                                                        title = displayName,
                                                        text = "$displayName (@${profile.username})\n${profile.profileUrl}"
                                                    )
                                                }
                                            )
                                            if (!profile.isOwnProfile) {
                                                HorizontalDivider(color = UserLine)
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Block,
                                                            contentDescription = null,
                                                            tint = UserDanger,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    },
                                                    text = {
                                                        Text(
                                                            text = "ब्लॉक करें",
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 13.5.sp,
                                                            color = UserDanger
                                                        )
                                                    },
                                                    onClick = {
                                                        menuExpanded = false
                                                        localToast = "ब्लॉक विकल्प जल्द उपलब्ध होगा"
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Flag,
                                                            contentDescription = null,
                                                            tint = UserInk,
                                                            modifier = Modifier.size(17.dp)
                                                        )
                                                    },
                                                    text = {
                                                        Text(
                                                            text = "रिपोर्ट करें",
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 13.5.sp,
                                                            color = UserInk
                                                        )
                                                    },
                                                    onClick = {
                                                        menuExpanded = false
                                                        localToast = "रिपोर्ट विकल्प जल्द उपलब्ध होगा"
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Exact .identity HORIZONTAL LEFT-ALIGNED ROW overlapping cover by 48.dp (top = 182.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 180.dp, start = 15.dp, end = 15.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                                ) {
                                    // 104.dp Avatar with outer white halo + golden conic aarti ring
                                    Box(
                                        modifier = Modifier
                                            .size(116.dp)
                                            .clickable {
                                                fullImageUrl = profile.profilePhotoUrl
                                                fullImageTitle = displayName
                                            }
                                            .testTag("profile_avatar_box"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(112.dp)
                                                .shadow(
                                                    elevation = 10.dp,
                                                    shape = CircleShape,
                                                    ambientColor = Color(0xFFD85A14).copy(alpha = 0.35f),
                                                    spotColor = Color(0xFFD85A14).copy(alpha = 0.35f)
                                                )
                                                .clip(CircleShape)
                                                .background(Color(0xF2FFFCF7))
                                                .padding(4.dp)
                                                .clip(CircleShape)
                                                .background(UserAartiRingBrush)
                                                .padding(4.5.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFFFFFAF0))
                                                .padding(2.5.dp)
                                                .clip(CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(profile.profilePhotoUrl)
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
                                            if (profile.profileFrameUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(profile.profileFrameUrl)
                                                        .crossfade(true)
                                                        .build(),
                                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }

                                        if (profile.frameRibbon.isNotBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.BottomCenter)
                                                    .offset(y = 2.dp)
                                                    .shadow(4.dp, RoundedCornerShape(50))
                                                    .clip(RoundedCornerShape(50))
                                                    .background(UserVerifiedBrush)
                                                    .border(2.dp, Color.White, RoundedCornerShape(50))
                                                    .padding(horizontal = 9.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = profile.frameRibbon,
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 9.5.sp,
                                                        color = Color.White
                                                    ),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }

                                    // Name & @username right beside avatar (padding-bottom: 6.dp)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(bottom = 8.dp),
                                        horizontalAlignment = Alignment.Start
                                    ) {
                                        Text(
                                            text = displayName,
                                            style = TextStyle(
                                                fontFamily = TiroDevanagariFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 23.sp,
                                                lineHeight = 27.sp,
                                                brush = UserNameGradientBrush
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.testTag("profile_display_name")
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                                        ) {
                                            Text(
                                                text = "@${profile.username}",
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 13.sp,
                                                    color = UserHandleTint
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (profile.badgeIconUrl.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(21.dp)
                                                        .shadow(3.dp, CircleShape)
                                                        .clip(CircleShape)
                                                        .background(UserVerifiedBrush)
                                                ) {
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context)
                                                            .data(profile.badgeIconUrl)
                                                            .crossfade(true)
                                                            .build(),
                                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                                        contentDescription = "Verified",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2) MAIN BODY: Pills -> Bio Card -> Location Pill -> Stats Boxes -> Actions -> Org Card
                        item(key = "profile_main_details") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 15.dp)
                            ) {
                                // Details Pills (left-aligned wrapping FlowRow)
                                if (profile.membershipLabel.isNotBlank() || profile.padTitle.isNotBlank() || hasSss) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        verticalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        if (profile.membershipLabel.isNotBlank()) {
                                            Row(
                                                modifier = Modifier
                                                    .shadow(2.dp, RoundedCornerShape(50), ambientColor = Color(0xFFBE6414).copy(alpha = 0.14f))
                                                    .clip(RoundedCornerShape(50))
                                                    .background(UserMembershipPillBrush)
                                                    .border(1.dp, Color(0xFFF0CF9A), RoundedCornerShape(50))
                                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.StarOutline,
                                                    contentDescription = null,
                                                    tint = Color(0xFF944E29),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "सदस्यता: ${profile.membershipLabel}",
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = Color(0xFF944E29)
                                                    )
                                                )
                                            }
                                        }

                                        if (profile.padTitle.isNotBlank()) {
                                            Row(
                                                modifier = Modifier
                                                    .shadow(4.dp, RoundedCornerShape(50), ambientColor = Color(0xFFE03131).copy(alpha = 0.25f))
                                                    .clip(RoundedCornerShape(50))
                                                    .background(UserPadPillBrush)
                                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WorkspacePremium,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = "पद: ${profile.padTitle}",
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = Color.White
                                                    )
                                                )
                                            }
                                        }

                                        if (hasSss) {
                                            Box(
                                                modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White)
                                            ) {
                                                Canvas(modifier = Modifier.matchParentSize()) {
                                                    drawRoundRect(
                                                        color = Color(0xFFEAD6B9),
                                                        cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                                                        style = Stroke(
                                                            width = 1.2.dp.toPx(),
                                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                                        )
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Badge,
                                                        contentDescription = null,
                                                        tint = Color(0xFF785244),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = cleanSss,
                                                        style = TextStyle(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp,
                                                            color = Color(0xFF785244)
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Bio Card with 4.dp solid #f57c16 left accent border
                                if (profile.bio.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFFFFDF8))
                                            .border(1.dp, Color(0xFFF3E2C3), RoundedCornerShape(14.dp))
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            Box(
                                                modifier = Modifier
                                                    .width(4.dp)
                                                    .defaultMinSize(minHeight = 44.dp)
                                                    .background(UserSaffron)
                                            )
                                            Text(
                                                text = profile.bio,
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontSize = 14.sp,
                                                    lineHeight = 22.sp,
                                                    color = Color(0xFF5A382C)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(horizontal = 13.dp, vertical = 12.dp)
                                            )
                                        }
                                    }
                                }

                                // Location Pill (left-aligned rounded-full)
                                if (profile.locationText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(13.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, Color(0xFFF0D3A2)),
                                        shadowElevation = 2.dp
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                tint = UserSindoorDeep,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = profile.locationText,
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp,
                                                    color = UserSindoorDeep
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // 3-col HORIZONTAL Stats Boxes with 3.dp TOP colored bars matching user.php
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    UserRefreshStatBox(
                                        value = formatSangamCount(profile.postsCount),
                                        label = "पोस्ट",
                                        icon = Icons.Rounded.GridView,
                                        topBarBrush = Brush.horizontalGradient(listOf(UserSaffron, UserSindoor)),
                                        iconBgBrush = Brush.linearGradient(listOf(Color(0xFFFFF1DF), Color(0xFFFFE3C4))),
                                        iconBorder = Color(0xFFF5D5AB),
                                        iconTint = UserSindoor,
                                        modifier = Modifier.weight(1f)
                                    )
                                    UserRefreshStatBox(
                                        value = formatSangamCount(profile.followersCount),
                                        label = "फॉलोअर्स",
                                        icon = Icons.Rounded.Group,
                                        topBarBrush = Brush.horizontalGradient(listOf(UserSindoor, Color(0xFFB8230F))),
                                        iconBgBrush = Brush.linearGradient(listOf(Color(0xFFFFECE6), Color(0xFFFFD6C8))),
                                        iconBorder = Color(0xFFFFC2B0),
                                        iconTint = Color(0xFFC92814),
                                        onClick = { activeConnectionsMode = com.example.data.SangamConnectionsMode.FOLLOWERS },
                                        testTag = "profile_followers_stat_btn",
                                        modifier = Modifier.weight(1f)
                                    )
                                    UserRefreshStatBox(
                                        value = formatSangamCount(profile.followingCount),
                                        label = "फॉलोइंग",
                                        icon = Icons.Rounded.PersonAddAlt1,
                                        topBarBrush = Brush.horizontalGradient(listOf(UserGold, UserSaffron)),
                                        iconBgBrush = Brush.linearGradient(listOf(Color(0xFFFFF6DC), Color(0xFFFFE7A3))),
                                        iconBorder = Color(0xFFF6D479),
                                        iconTint = Color(0xFFB56B00),
                                        onClick = { activeConnectionsMode = com.example.data.SangamConnectionsMode.FOLLOWINGS },
                                        testTag = "profile_following_stat_btn",
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Action Row: exact pill buttons (Own: white डैशबोर्ड + gradient शेयर करें; Other: gradient Follow/Following + white शेयर करें)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (profile.isOwnProfile) {
                                        // Left: Secondary white डैशबोर्ड
                                        Surface(
                                            onClick = onOpenDashboard,
                                            shape = RoundedCornerShape(50),
                                            color = Color.White,
                                            border = BorderStroke(1.5.dp, Color(0xFFE9B968)),
                                            shadowElevation = 2.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("profile_dashboard_btn")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = null,
                                                    tint = Color(0xFF8F1C10),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(7.dp))
                                                Text(
                                                    text = "डैशबोर्ड",
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = Color(0xFF8F1C10)
                                                    )
                                                )
                                            }
                                        }

                                        // Right: Primary gradient शेयर करें
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .shadow(6.dp, RoundedCornerShape(50), ambientColor = Color(0xFFD84614).copy(alpha = 0.35f))
                                                .clip(RoundedCornerShape(50))
                                                .background(UserPrimaryBtnBrush)
                                                .clickable { activeTab = SangamUserProfileTab.SHARE }
                                                .testTag("profile_share_btn"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.IosShare,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "शेयर करें",
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = Color.White
                                                    )
                                                )
                                            }
                                        }
                                    } else {
                                        // Left: Primary gradient Follow / Following pill
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .shadow(
                                                    elevation = if (profile.isFollowing) 2.dp else 6.dp,
                                                    shape = RoundedCornerShape(50),
                                                    ambientColor = Color(0xFFD84614).copy(alpha = 0.32f)
                                                )
                                                .clip(RoundedCornerShape(50))
                                                .then(
                                                    if (profile.isFollowing) {
                                                        Modifier
                                                            .background(UserFollowingBtnBrush)
                                                            .border(1.5.dp, Color(0xFFE5A858), RoundedCornerShape(50))
                                                    } else {
                                                        Modifier.background(UserPrimaryBtnBrush)
                                                    }
                                                )
                                                .clickable(enabled = !isFollowBusy, onClick = onToggleFollow)
                                                .testTag("profile_follow_btn"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (!isFollowBusy) {
                                                    Icon(
                                                        imageVector = if (profile.isFollowing) Icons.Rounded.Check else Icons.Rounded.Add,
                                                        contentDescription = null,
                                                        tint = if (profile.isFollowing) Color(0xFFA83814) else Color.White,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                }
                                                Text(
                                                    text = when {
                                                        isFollowBusy -> "..."
                                                        profile.isFollowing -> "Following"
                                                        else -> "Follow"
                                                    },
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = if (profile.isFollowing) Color(0xFFA83814) else Color.White
                                                    )
                                                )
                                            }
                                        }

                                        // Right: Secondary white शेयर करें
                                        Surface(
                                            onClick = { activeTab = SangamUserProfileTab.SHARE },
                                            shape = RoundedCornerShape(50),
                                            color = Color.White,
                                            border = BorderStroke(1.5.dp, Color(0xFFE9B968)),
                                            shadowElevation = 2.dp,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("profile_share_btn")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.IosShare,
                                                    contentDescription = null,
                                                    tint = Color(0xFF8F1C10),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(7.dp))
                                                Text(
                                                    text = "शेयर करें",
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = Color(0xFF8F1C10)
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }

                                // ORG CARD (.org-card): Circular 54.dp logo + 3 lines + circular gradient ↗ icon
                                if (profile.orgName.isNotBlank()) {
                                    val targetOrgUrl = profile.orgLink.ifBlank { "https://shrisanatanam.com/sangam/shri_sanatanam" }
                                    Spacer(modifier = Modifier.height(18.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .shadow(5.dp, RoundedCornerShape(20.dp), ambientColor = Color(0xFFBE6414).copy(alpha = 0.14f))
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(UserOrgCardBrush)
                                            .border(1.dp, Color(0xFFF0D9B4), RoundedCornerShape(20.dp))
                                            .clickable { QrAndCardHelper.openExternalUrl(context, targetOrgUrl) }
                                            .padding(13.dp)
                                            .testTag("profile_org_card")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFFFF3D6))
                                                    .padding(3.dp)
                                                    .clip(CircleShape)
                                                    .border(2.5.dp, UserGold, CircleShape)
                                            ) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context)
                                                        .data(profile.orgPhotoUrl)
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
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = profile.orgName,
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        fontSize = 14.5.sp,
                                                        color = UserInk
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (profile.orgTagline.isNotBlank()) {
                                                    Text(
                                                        text = profile.orgTagline,
                                                        style = TextStyle(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 12.sp,
                                                            color = Color(0xFFB36B3C)
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = targetOrgUrl,
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontSize = 11.5.sp,
                                                        color = Color(0xFF876B5C)
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(UserCoverFallbackBrush),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.NorthEast,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 3) SUGGESTIONS ("आपके लिए सुझाव" + fading line + unlimited real-photo cards)
                        if (mergedUserSuggestions.isNotEmpty()) {
                            item(key = "profile_suggestions_section") {
                                val sugRailState = rememberLazyListState()
                                val shouldLoadMore by remember(mergedUserSuggestions.size) {
                                    derivedStateOf {
                                        val total = sugRailState.layoutInfo.totalItemsCount
                                        val lastVisible = sugRailState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                        total > 0 && lastVisible >= total - 3
                                    }
                                }
                                LaunchedEffect(shouldLoadMore, mergedUserSuggestions.size) {
                                    if (shouldLoadMore) {
                                        onLoadMoreSuggestions()
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 20.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 15.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Group,
                                            contentDescription = null,
                                            tint = UserSindoorDeep,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "आपके लिए सुझाव",
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                color = UserSindoorDeep
                                            )
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(1.dp)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(Color(0xFFF0D3A2), Color.Transparent)
                                                    )
                                                )
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LazyRow(
                                        state = sugRailState,
                                        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(
                                            items = mergedUserSuggestions,
                                            key = { it.username }
                                        ) { item ->
                                            val isSugFollowing = suggestionFollowState[item.username.lowercase()] == true
                                            val isSugBusy = followBusyUsernames.contains(item.username.lowercase())
                                            UserRefreshSuggestionCard(
                                                item = item,
                                                isFollowing = isSugFollowing,
                                                isBusy = isSugBusy,
                                                onCardClick = { onOpenUser(item.username) },
                                                onFollowClick = {
                                                    if (onFollowSuggestion != null) {
                                                        suggestionFollowState[item.username.lowercase()] = !isSugFollowing
                                                        onFollowSuggestion(item.username)
                                                    } else {
                                                        onOpenUser(item.username)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4) STICKY PILL SEGMENTED CONTROL (5 tabs: पोस्ट, दृश्यम, अचीवमेंट, आईडी कार्ड, शेयर)
                        stickyHeader(key = "profile_sticky_tabs") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFF5FAF1).copy(alpha = 0f))
                                    .padding(horizontal = 15.dp, vertical = 10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = Color(0xFFBE6414).copy(alpha = 0.16f))
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color(0xF5FFFBF2))
                                        .border(1.dp, Color(0xFFF0DCBA), RoundedCornerShape(20.dp))
                                        .padding(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        UserRefreshTabButton(
                                            label = "पोस्ट",
                                            icon = Icons.Rounded.GridView,
                                            selected = activeTab == SangamUserProfileTab.POSTS,
                                            testTag = "profile_tab_posts",
                                            onClick = { activeTab = SangamUserProfileTab.POSTS },
                                            modifier = Modifier.weight(1f)
                                        )
                                        UserRefreshTabButton(
                                            label = "दृश्यम",
                                            icon = Icons.Rounded.PlayArrow,
                                            selected = activeTab == SangamUserProfileTab.REELS,
                                            testTag = "profile_tab_reels",
                                            onClick = { activeTab = SangamUserProfileTab.REELS },
                                            modifier = Modifier.weight(1f)
                                        )
                                        UserRefreshTabButton(
                                            label = "अचीवमेंट",
                                            icon = Icons.Rounded.EmojiEvents,
                                            selected = activeTab == SangamUserProfileTab.ACHIEVEMENTS,
                                            testTag = "profile_tab_achievements",
                                            onClick = { activeTab = SangamUserProfileTab.ACHIEVEMENTS },
                                            modifier = Modifier.weight(1f)
                                        )
                                        UserRefreshTabButton(
                                            label = "आईडी कार्ड",
                                            icon = Icons.Rounded.Badge,
                                            selected = activeTab == SangamUserProfileTab.ID_CARD,
                                            testTag = "profile_tab_idcard",
                                            onClick = { activeTab = SangamUserProfileTab.ID_CARD },
                                            modifier = Modifier.weight(1f)
                                        )
                                        UserRefreshTabButton(
                                            label = "शेयर",
                                            icon = Icons.Rounded.Share,
                                            selected = activeTab == SangamUserProfileTab.SHARE,
                                            testTag = "profile_tab_share",
                                            onClick = { activeTab = SangamUserProfileTab.SHARE },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // 5) Active Tab Content
                        item(key = "profile_tab_body_${activeTab.key}") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 15.dp, vertical = 6.dp)
                            ) {
                                when (activeTab) {
                                    SangamUserProfileTab.POSTS -> {
                                        if (profile.recentPosts.isEmpty()) {
                                            UserDashedEmptyCard(
                                                message = "अभी कोई पोस्ट उपलब्ध नहीं है।",
                                                testTag = "profile_posts_empty"
                                            )
                                        } else {
                                            UserRefreshMediaGrid(
                                                items = profile.recentPosts,
                                                aspectRatio = 4f / 5f,
                                                isReelMode = false,
                                                onTileClick = { tile ->
                                                    if (tile.permalink.isNotBlank()) onOpenPost(tile.permalink)
                                                }
                                            )
                                        }
                                    }

                                    SangamUserProfileTab.REELS -> {
                                        if (profile.drishyaPosts.isEmpty()) {
                                            UserDashedEmptyCard(
                                                message = "अभी कोई दृश्यम उपलब्ध नहीं है।",
                                                testTag = "profile_reels_empty"
                                            )
                                        } else {
                                            UserRefreshMediaGrid(
                                                items = profile.drishyaPosts,
                                                aspectRatio = 9f / 16f,
                                                isReelMode = true,
                                                onTileClick = { tile ->
                                                    if (tile.permalink.isNotBlank()) onOpenPost(tile.permalink)
                                                }
                                            )
                                        }
                                    }

                                    // Explicitly EMPTY per user instruction — exact required Hindi text!
                                    SangamUserProfileTab.ACHIEVEMENTS -> {
                                        UserDashedEmptyCard(
                                            message = "अभी कोई उपलब्धता प्राप्त नहीं की है",
                                            testTag = "profile_achievements_empty"
                                        )
                                    }

                                    SangamUserProfileTab.ID_CARD -> {
                                        SangamRoyalIdCardView(
                                            data = profile.effectiveIdCard,
                                            onToast = { msg -> localToast = msg },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }

                                    SangamUserProfileTab.SHARE -> {
                                        SangamShareQrCardView(
                                            profile = profile,
                                            isHi = isHi,
                                            onToast = { msg -> localToast = msg },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }

                        // 6) Exact Footer Signature with gradient ॐ above text
                        item(key = "profile_footer_text") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 26.dp, bottom = 14.dp, start = 16.dp, end = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "ॐ",
                                    style = TextStyle(
                                        fontSize = 26.sp,
                                        lineHeight = 28.sp,
                                        fontWeight = FontWeight.Bold,
                                        brush = UserOmBrush
                                    )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "SANATANAM • सत्यम् सनातनम् • अनन्तम् सनातनम्",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.3.sp,
                                        color = UserHandleTint
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (profile.username.isNotBlank()) {
                            item(key = "profile_bottom_ad_slot_0") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HorizontalDivider(
                                        thickness = 0.8.dp,
                                        color = Color(0xFFE8C98F).copy(alpha = 0.7f)
                                    )
                                    SanatanamNativeAd(
                                        placement = AdPlacement.USER_PROFILE,
                                        slotKey = SanatanamAdRules.slotKey(
                                            placement = AdPlacement.USER_PROFILE,
                                            index = 0,
                                            scopeId = profile.username
                                        ),
                                        style = NativeAdStyle.FEED_MEDIUM,
                                        hasContent = profile.username.isNotBlank(),
                                        testTag = "profile_bottom_native_ad_0"
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating toast pill (linear-gradient #9e1f12 -> #d83a1b)
        AnimatedVisibility(
            visible = !localToast.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 22.dp, start = 20.dp, end = 20.dp)
                .zIndex(30f)
        ) {
            Box(
                modifier = Modifier
                    .shadow(8.dp, RoundedCornerShape(50))
                    .clip(RoundedCornerShape(50))
                    .background(UserToastBrush)
                    .padding(horizontal = 18.dp, vertical = 11.dp)
            ) {
                Text(
                    text = localToast.orEmpty(),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    // Native Followers / Followings Dialog (/sangam/followers|followings/{username})
    val connMode = activeConnectionsMode
    if (connMode != null && profile != null && profile.username.isNotBlank()) {
        SangamFollowersDialog(
            username = profile.username,
            displayName = profile.displayNameForLang(isHi),
            followersCount = if (connMode == com.example.data.SangamConnectionsMode.FOLLOWINGS) profile.followingCount else profile.followersCount,
            isHi = isHi,
            mode = connMode,
            onDismiss = { activeConnectionsMode = null },
            onOpenUser = onOpenUser,
            onRequireLogin = onRequireLogin
        )
    }

    // Fullscreen Image Viewer Dialog matching .viewer
    val viewingUrl = fullImageUrl
    if (viewingUrl != null) {
        Dialog(
            onDismissRequest = { fullImageUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xEB2A0D05))
                    .clickable { fullImageUrl = null }
                    .testTag("profile_fullscreen_image_dialog")
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(viewingUrl)
                        .crossfade(true)
                        .build(),
                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                    contentDescription = fullImageTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                        .clickable { fullImageUrl = null },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = if (isHi) "बंद करें" else "Close",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UserRefreshStatBox(
    value: String,
    label: String,
    icon: ImageVector,
    topBarBrush: Brush,
    iconBgBrush: Brush,
    iconBorder: Color,
    iconTint: Color,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(3.dp, RoundedCornerShape(16.dp), ambientColor = Color(0xFFAF4E12).copy(alpha = 0.1f))
            .clip(RoundedCornerShape(16.dp))
            .background(UserStatCardBrush)
            .border(1.dp, Color(0xFFF0DBB8), RoundedCornerShape(16.dp))
            .then(
                if (onClick != null) {
                    Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Exact 3.dp top colored accent bar (.stat-box::before)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(topBarBrush)
            )
            // Horizontal Icon + Meta row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconBgBrush)
                        .border(1.dp, iconBorder, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = value,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            lineHeight = 18.sp,
                            color = Color(0xFF7B1D10)
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = label,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp,
                            color = UserMuted
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun UserRefreshSuggestionCard(
    item: SangamUserSuggestionItem,
    isFollowing: Boolean,
    isBusy: Boolean,
    onCardClick: () -> Unit,
    onFollowClick: () -> Unit
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .width(134.dp)
            .shadow(3.dp, RoundedCornerShape(20.dp), ambientColor = Color(0xFFAF4E12).copy(alpha = 0.08f))
            .clip(RoundedCornerShape(20.dp))
            .background(UserSuggestCardBrush)
            .border(1.dp, UserLine, RoundedCornerShape(20.dp))
            .clickable(onClick = onCardClick)
            .padding(horizontal = 9.dp, vertical = 12.dp)
            .testTag("profile_suggestion_${item.username}")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFF3D6))
                    .padding(3.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, UserGold, CircleShape)
            ) {
                SangamRealAvatar(
                    photoUrl = item.photoUrl,
                    displayName = item.name.ifBlank { item.username },
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    fontSizeSp = 20f
                )
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = item.name.ifBlank { item.username },
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = UserInk
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = "@${item.username}",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 10.5.sp,
                    color = UserMuted
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(50))
                    .then(
                        if (isFollowing) {
                            Modifier
                                .background(Color.White)
                                .border(1.dp, Color(0xFFE5A858), RoundedCornerShape(50))
                        } else {
                            Modifier.background(UserSuggestFollowBrush)
                        }
                    )
                    .clickable(enabled = !isBusy, onClick = onFollowClick),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = when {
                        isBusy -> "..."
                        isFollowing -> "Following"
                        else -> "+ Follow"
                    },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = if (isFollowing) Color(0xFFA83814) else Color.White
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun UserRefreshTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .then(
                if (selected) {
                    Modifier.shadow(5.dp, RoundedCornerShape(15.dp), ambientColor = Color(0xFFD83A1B).copy(alpha = 0.3f))
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(15.dp))
            .then(
                if (selected) Modifier.background(UserActiveTabBrush)
                else Modifier.background(Color.Transparent)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else Color(0xFF8C6A58),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (selected) Color.White else Color(0xFF8C6A58)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun UserRefreshMediaGrid(
    items: List<SangamUserPostTile>,
    aspectRatio: Float,
    isReelMode: Boolean,
    onTileClick: (SangamUserPostTile) -> Unit
) {
    val context = LocalContext.current
    val rows = remember(items) { items.chunked(3) }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowItems.forEach { tile ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(aspectRatio)
                            .shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = Color(0xFFA05010).copy(alpha = 0.14f))
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFFFF0DF))
                            .border(1.dp, Color(0xFFF1DCB8), RoundedCornerShape(16.dp))
                            .clickable { onTileClick(tile) }
                            .testTag(if (isReelMode) "profile_reel_${tile.id}" else "profile_post_${tile.id}")
                    ) {
                        if (tile.coverUrl.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(tile.coverUrl)
                                    .crossfade(true)
                                    .build(),
                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                contentDescription = tile.caption,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFFFFF3E2), Color(0xFFFFE1BF))
                                        )
                                    )
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tile.caption.ifBlank { if (isReelMode) "दृश्यम" else "पोस्ट" },
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        lineHeight = 18.sp,
                                        color = UserSindoorDeep
                                    ),
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Bottom dark gradient caption overlay (.post-overlay)
                        if (tile.coverUrl.isNotBlank() && tile.caption.isNotBlank() && !isReelMode) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color.Transparent, Color(0xC2411005))
                                        )
                                    )
                                    .padding(start = 7.dp, end = 7.dp, top = 18.dp, bottom = 7.dp)
                            ) {
                                Text(
                                    text = tile.caption,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 10.5.sp,
                                        color = Color.White
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Reel gradient circular play-mark + views
                        if (isReelMode || tile.isVideo) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .size(26.dp)
                                    .shadow(3.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(UserActiveTabBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        if (isReelMode && tile.viewsCount > 0) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = formatSangamCount(tile.viewsCount),
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun UserDashedEmptyCard(
    message: String,
    testTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(UserEmptyCardBrush)
            .testTag(testTag)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = Color(0xFFE8C98F),
                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 38.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = Color(0xFF8A6551)
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Exact soft-unavailable card from /sangam/profile.php
 */
@Composable
private fun SangamProfileUnavailableCard(
    username: String,
    onOpenSearch: () -> Unit,
    onBackHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .padding(20.dp)
            .testTag("profile_unavailable_card"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = UserSurface,
            border = BorderStroke(1.dp, UserLine),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .background(UserCoverFallbackBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "🔍", fontSize = 28.sp)
                    }
                }
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "यह प्रोफ़ाइल उपलब्ध नहीं है",
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = UserSindoorDeep
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "This profile could not be found or is unavailable right now.",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 12.5.sp,
                            color = UserMuted
                        ),
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = UserSaffronSoft,
                        border = BorderStroke(1.dp, UserSaffron.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "@${username.trim().trimStart('@')}",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = UserSindoorDeep
                            ),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(UserPrimaryBtnBrush)
                            .clickable(onClick = onOpenSearch)
                            .testTag("profile_unavailable_search_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "संगम पर सर्च करें",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                        )
                    }
                    Surface(
                        onClick = onBackHome,
                        shape = RoundedCornerShape(50),
                        color = UserCream,
                        border = BorderStroke(1.dp, UserLine),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("profile_unavailable_home_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "← संगम होम",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = UserSindoorDeep
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
