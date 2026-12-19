package com.example.ui.sangam

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamUserPostTile
import com.example.data.SangamUserProfileData
import com.example.data.SangamUserProfileTab
import com.example.data.SangamUserSuggestionItem
import com.example.data.formatSangamCount
import com.example.data.formatSssId
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper
import kotlinx.coroutines.delay

// Exact CSS tokens from /sangam/profile/user.php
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
private val UserHandleTint = Color(0xFF9E552E)
private val UserDanger = Color(0xFFB71C1C)

private val UserPageBgBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFFFFF4E4), Color(0xFFFAEFE1), Color(0xFFF6E7D4))
)
private val UserCoverFallbackBrush = Brush.linearGradient(
    colors = listOf(UserSaffron, UserSindoor)
)
private val UserAvatarRingBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFFF3AB), Color(0xFFE79D18), Color(0xFFFFF2AD), UserSaffron)
)
private val UserPadPillBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFFF0C8), Color(0xFFFFDEA0))
)
private val UserPrimaryBtnBrush = Brush.linearGradient(
    colors = listOf(UserSaffron, UserSindoor)
)

@OptIn(ExperimentalFoundationApi::class)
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember(username) { mutableStateOf(SangamUserProfileTab.POSTS) }
    var fullImageUrl by remember { mutableStateOf<String?>(null) }
    var fullImageTitle by remember { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var localToast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(localToast) {
        if (localToast != null) {
            delay(2400L)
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
            .background(UserPageBgBrush)
            .testTag("sangam_user_profile_screen")
    ) {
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
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isHi) "पुनः प्रयास" else "Retry", fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold)
                                }
                                Surface(
                                    onClick = onBackClick,
                                    shape = RoundedCornerShape(14.dp),
                                    color = UserSaffronSoft,
                                    border = BorderStroke(1.dp, UserLine),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 16.dp)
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

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Subtle live sync indicator when refreshing with cached/seed data
                    if (isLoading) {
                        item(key = "profile_sync_bar") {
                            LinearProgressIndicator(
                                color = UserSaffron,
                                trackColor = UserSaffronSoft,
                                modifier = Modifier.fillMaxWidth().height(3.dp)
                            )
                        }
                    }

                    // 1) Profile Shell Card (Cover + Avatar + Identity + Pills + Bio + Location + Stats + Actions)
                    item(key = "profile_hero_card") {
                        Surface(
                            shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp),
                            color = UserCream,
                            border = BorderStroke(1.dp, UserLine),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Cover Banner (230.dp) with Back button and More menu
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(230.dp)
                                        .background(UserCoverFallbackBrush)
                                        .clickable {
                                            fullImageUrl = coverUrl
                                            fullImageTitle = displayName
                                        }
                                        .testTag("profile_cover_image")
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
                                    // Subtle vignette shade matching user.php .cover-wrap::after
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Black.copy(alpha = 0.24f),
                                                        Color.Transparent,
                                                        Color.Black.copy(alpha = 0.34f)
                                                    )
                                                )
                                            )
                                    )

                                    // Top-left Back Button (48.dp touch target)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .statusBarsPadding()
                                            .padding(10.dp)
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(onClick = onBackClick)
                                            .testTag("profile_back_btn"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.White.copy(alpha = 0.92f))
                                                .border(1.dp, UserLine, RoundedCornerShape(12.dp)),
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

                                    // Top-right white rounded more-btn (48.dp touch target)
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .statusBarsPadding()
                                            .padding(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .clickable { menuExpanded = true }
                                                .testTag("profile_more_btn"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color.White.copy(alpha = 0.94f))
                                                    .border(1.dp, UserLine, RoundedCornerShape(12.dp)),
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
                                                        imageVector = Icons.Rounded.Share,
                                                        contentDescription = null,
                                                        tint = UserSindoorDeep,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                },
                                                text = {
                                                    Text(
                                                        text = if (isHi) "प्रोफ़ाइल शेयर करें" else "Share Profile",
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Medium,
                                                        color = UserInk
                                                    )
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    SangamProfileCardUtils.sharePlainText(
                                                        context = context,
                                                        title = displayName,
                                                        text = "${displayName} (@${profile.username})\n${profile.profileUrl}"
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
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    text = {
                                                        Text(
                                                            text = if (isHi) "ब्लॉक करें" else "Block",
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.Medium,
                                                            color = UserDanger
                                                        )
                                                    },
                                                    onClick = {
                                                        menuExpanded = false
                                                        localToast = if (isHi) "ब्लॉक विकल्प जल्द उपलब्ध होगा" else "Block option coming soon"
                                                    }
                                                )
                                                DropdownMenuItem(
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Flag,
                                                            contentDescription = null,
                                                            tint = UserDanger,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    },
                                                    text = {
                                                        Text(
                                                            text = if (isHi) "रिपोर्ट करें" else "Report",
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.Medium,
                                                            color = UserDanger
                                                        )
                                                    },
                                                    onClick = {
                                                        menuExpanded = false
                                                        localToast = if (isHi) "रिपोर्ट विकल्प जल्द उपलब्ध होगा" else "Report option coming soon"
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Overlapping 108.dp Circular Avatar with gold-orange ring + frame + ribbon
                                Box(
                                    modifier = Modifier
                                        .offset(y = (-54).dp)
                                        .size(120.dp)
                                        .clickable {
                                            fullImageUrl = profile.profilePhotoUrl
                                            fullImageTitle = displayName
                                        }
                                        .testTag("profile_avatar_box"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(108.dp)
                                            .shadow(8.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(UserAvatarRingBrush)
                                            .padding(3.5.dp)
                                            .clip(CircleShape)
                                            .background(UserCream)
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
                                    }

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

                                    if (profile.frameRibbon.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = UserSindoor,
                                            border = BorderStroke(1.dp, UserGold),
                                            shadowElevation = 3.dp,
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .offset(y = 4.dp)
                                        ) {
                                            Text(
                                                text = profile.frameRibbon,
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 9.5.sp,
                                                    color = Color.White
                                                ),
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }

                                // Name, @username, Verified Badge & Pills (pulled up after overlapping avatar)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .offset(y = (-42).dp)
                                        .padding(horizontal = 18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = displayName,
                                            style = TextStyle(
                                                fontFamily = TiroDevanagariFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 23.sp,
                                                color = UserSindoorDeep
                                            ),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.testTag("profile_display_name")
                                        )
                                        if (profile.badgeIconUrl.isNotBlank()) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(profile.badgeIconUrl)
                                                    .crossfade(true)
                                                    .build(),
                                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                                contentDescription = if (isHi) "सत्यापित बैज" else "Verified badge",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(CircleShape)
                                                    .border(1.dp, UserGold, CircleShape)
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "@${profile.username}",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            color = UserHandleTint
                                        )
                                    )

                                    // Pills Row: Membership, Gradient Pad, SSS ID
                                    if (profile.membershipLabel.isNotBlank() || profile.padTitle.isNotBlank() || hasSss) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (profile.membershipLabel.isNotBlank()) {
                                                ProfileInfoPill(
                                                    text = profile.membershipLabel,
                                                    icon = Icons.Rounded.WorkspacePremium,
                                                    bgColor = UserSaffronSoft,
                                                    borderColor = UserSaffron.copy(alpha = 0.45f),
                                                    textColor = UserSindoorDeep
                                                )
                                            }
                                            if (profile.padTitle.isNotBlank()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(50))
                                                        .background(UserPadPillBrush)
                                                        .border(1.dp, UserGold.copy(alpha = 0.75f), RoundedCornerShape(50))
                                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AutoAwesome,
                                                            contentDescription = null,
                                                            tint = UserSindoorDeep,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Text(
                                                            text = profile.padTitle,
                                                            style = TextStyle(
                                                                fontFamily = PoppinsFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 11.sp,
                                                                color = UserSindoorDeep
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                            if (hasSss) {
                                                ProfileInfoPill(
                                                    text = cleanSss,
                                                    icon = Icons.Rounded.VerifiedUser,
                                                    bgColor = Color(0xFFFFF8EC),
                                                    borderColor = UserLine,
                                                    textColor = UserInk
                                                )
                                            }
                                        }
                                    }

                                    // Bio
                                    if (profile.bio.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = profile.bio,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 13.sp,
                                                lineHeight = 19.sp,
                                                color = UserInk
                                            ),
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    // Location pill
                                    if (profile.locationText.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(9.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = UserSurface,
                                            border = BorderStroke(1.dp, UserLine)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.LocationOn,
                                                    contentDescription = null,
                                                    tint = UserSindoor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = profile.locationText,
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Medium,
                                                        fontSize = 11.5.sp,
                                                        color = UserMuted
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(16.dp))

                                    // 3-col Stats Boxes (पोस्ट, फॉलोअर्स, फॉलोइंग)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        ProfileStatBox(
                                            value = formatSangamCount(profile.postsCount),
                                            label = if (isHi) "पोस्ट" else "Posts",
                                            icon = Icons.Rounded.GridView,
                                            iconBg = Color(0xFFFFEDE0),
                                            iconTint = UserSaffron,
                                            modifier = Modifier.weight(1f)
                                        )
                                        ProfileStatBox(
                                            value = formatSangamCount(profile.followersCount),
                                            label = if (isHi) "फॉलोअर्स" else "Followers",
                                            icon = Icons.Rounded.Group,
                                            iconBg = Color(0xFFFFE6E2),
                                            iconTint = UserSindoor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        ProfileStatBox(
                                            value = formatSangamCount(profile.followingCount),
                                            label = if (isHi) "फॉलोइंग" else "Following",
                                            icon = Icons.Rounded.PersonAdd,
                                            iconBg = Color(0xFFFFF5D8),
                                            iconTint = Color(0xFFC2870E),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Action Row: Own (डैशबोर्ड + शेयर करें) / Other (Follow/Following + शेयर करें)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (profile.isOwnProfile) {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(UserPrimaryBtnBrush)
                                                    .clickable(onClick = onOpenDashboard)
                                                    .testTag("profile_dashboard_btn"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Dashboard,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = if (isHi) "डैशबोर्ड" else "Dashboard",
                                                        style = TextStyle(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.5.sp,
                                                            color = Color.White
                                                        )
                                                    )
                                                }
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .then(
                                                        if (profile.isFollowing) {
                                                            Modifier
                                                                .background(UserSaffronSoft)
                                                                .border(1.2.dp, UserSaffron.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                                        } else {
                                                            Modifier.background(UserPrimaryBtnBrush)
                                                        }
                                                    )
                                                    .clickable(enabled = !isFollowBusy, onClick = onToggleFollow)
                                                    .testTag("profile_follow_btn"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = when {
                                                        isFollowBusy -> "..."
                                                        profile.isFollowing -> if (isHi) "फ़ॉलोइंग ✓" else "Following ✓"
                                                        else -> if (isHi) "फॉलो करें" else "Follow"
                                                    },
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.5.sp,
                                                        color = if (profile.isFollowing) UserSindoorDeep else Color.White
                                                    )
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = { activeTab = SangamUserProfileTab.SHARE },
                                            shape = RoundedCornerShape(14.dp),
                                            color = UserSurface,
                                            border = BorderStroke(1.2.dp, UserLine),
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("profile_share_btn")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.Center,
                                                modifier = Modifier.padding(horizontal = 12.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Share,
                                                    contentDescription = null,
                                                    tint = UserSindoorDeep,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = if (isHi) "शेयर करें" else "Share",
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

                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                            }
                        }
                    }

                    // 2) .org-card
                    if (profile.orgName.isNotBlank()) {
                        item(key = "profile_org_card") {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                onClick = {
                                    val target = profile.orgLink.ifBlank { "https://shrisanatanam.com/sangam/shri_sanatanam" }
                                    QrAndCardHelper.openExternalUrl(context, target)
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = UserSurface,
                                border = BorderStroke(1.dp, UserLine),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp)
                                    .padding(horizontal = 14.dp)
                                    .defaultMinSize(minHeight = 68.dp)
                                    .testTag("profile_org_card")
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, UserLine, RoundedCornerShape(12.dp))
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = profile.orgName,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = UserSindoorDeep
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (profile.orgTagline.isNotBlank()) {
                                            Text(
                                                text = profile.orgTagline,
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontSize = 11.5.sp,
                                                    color = UserMuted
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(UserSaffronSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = UserSindoor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3) आपके लिए सुझाव Horizontal Carousel (134.dp cards)
                    if (profile.suggestions.isNotEmpty()) {
                        item(key = "profile_suggestions_section") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 600.dp)
                                    .padding(top = 16.dp)
                            ) {
                                Text(
                                    text = if (isHi) "आपके लिए सुझाव" else "Suggested for you",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = UserSindoorDeep
                                    ),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(
                                        items = profile.suggestions,
                                        key = { it.username }
                                    ) { item ->
                                        UserProfileSuggestionCard(
                                            item = item,
                                            isHi = isHi,
                                            onClick = { onOpenUser(item.username) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4) Sticky 5-tab section-nav (पोस्ट, दृश्यम, अचीवमेंट, आईडी कार्ड, शेयर)
                    stickyHeader(key = "profile_sticky_tabs") {
                        Surface(
                            color = UserCream,
                            shadowElevation = 3.dp,
                            border = BorderStroke(1.dp, UserLine),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .padding(top = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ProfileTabButton(
                                    label = if (isHi) "पोस्ट" else "Posts",
                                    icon = Icons.Rounded.GridView,
                                    selected = activeTab == SangamUserProfileTab.POSTS,
                                    testTag = "profile_tab_posts",
                                    onClick = { activeTab = SangamUserProfileTab.POSTS },
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileTabButton(
                                    label = if (isHi) "दृश्यम" else "Drishyam",
                                    icon = Icons.Rounded.SmartDisplay,
                                    selected = activeTab == SangamUserProfileTab.REELS,
                                    testTag = "profile_tab_reels",
                                    onClick = { activeTab = SangamUserProfileTab.REELS },
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileTabButton(
                                    label = if (isHi) "अचीवमेंट" else "Achieve",
                                    icon = Icons.Rounded.EmojiEvents,
                                    selected = activeTab == SangamUserProfileTab.ACHIEVEMENTS,
                                    testTag = "profile_tab_achievements",
                                    onClick = { activeTab = SangamUserProfileTab.ACHIEVEMENTS },
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileTabButton(
                                    label = if (isHi) "आईडी कार्ड" else "ID Card",
                                    icon = Icons.Rounded.Badge,
                                    selected = activeTab == SangamUserProfileTab.ID_CARD,
                                    testTag = "profile_tab_idcard",
                                    onClick = { activeTab = SangamUserProfileTab.ID_CARD },
                                    modifier = Modifier.weight(1f)
                                )
                                ProfileTabButton(
                                    label = if (isHi) "शेयर" else "Share",
                                    icon = Icons.Rounded.QrCode2,
                                    selected = activeTab == SangamUserProfileTab.SHARE,
                                    testTag = "profile_tab_share",
                                    onClick = { activeTab = SangamUserProfileTab.SHARE },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // 5) Active Tab Content
                    item(key = "profile_tab_body_${activeTab.key}") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                                .padding(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            when (activeTab) {
                                SangamUserProfileTab.POSTS -> {
                                    if (profile.recentPosts.isEmpty()) {
                                        ProfileEmptyCard(
                                            emoji = "🖼️",
                                            message = "अभी कोई पोस्ट उपलब्ध नहीं है।",
                                            testTag = "profile_posts_empty"
                                        )
                                    } else {
                                        ProfileMediaGrid(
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
                                        ProfileEmptyCard(
                                            emoji = "🎬",
                                            message = "अभी कोई दृश्यम उपलब्ध नहीं है।",
                                            testTag = "profile_reels_empty"
                                        )
                                    } else {
                                        ProfileMediaGrid(
                                            items = profile.drishyaPosts,
                                            aspectRatio = 9f / 16f,
                                            isReelMode = true,
                                            onTileClick = { tile ->
                                                if (tile.permalink.isNotBlank()) onOpenPost(tile.permalink)
                                            }
                                        )
                                    }
                                }

                                // Explicitly EMPTY per user instruction — exact text required!
                                SangamUserProfileTab.ACHIEVEMENTS -> {
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = UserSurface,
                                        border = BorderStroke(1.dp, UserLine),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("profile_achievements_empty")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 24.dp, vertical = 42.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(CircleShape)
                                                    .background(UserSaffronSoft)
                                                    .border(1.dp, UserGold.copy(alpha = 0.5f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.EmojiEvents,
                                                    contentDescription = null,
                                                    tint = UserGold,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                            Text(
                                                text = "अभी कोई उपलब्धता प्राप्त नहीं की है",
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 14.5.sp,
                                                    color = UserMuted
                                                ),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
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

                    // 6) Exact Footer Signature from user.php
                    item(key = "profile_footer_text") {
                        Text(
                            text = "SANATANAM • सत्यम् सनातनम् • अनन्तम् सनातनम्",
                            style = TextStyle(
                                fontFamily = CinzelDecorativeFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.5.sp,
                                color = UserMuted.copy(alpha = 0.85f)
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 18.dp, start = 16.dp, end = 16.dp)
                        )
                    }
                }
            }
        }

        // Floating #9e1f12 toast pill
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
            Surface(
                shape = RoundedCornerShape(50),
                color = UserSindoorDeep,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, UserGold.copy(alpha = 0.7f))
            ) {
                Text(
                    text = localToast.orEmpty(),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = Color.White
                    ),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }

    // Fullscreen dark image viewer dialog
    val viewingUrl = fullImageUrl
    if (viewingUrl != null) {
        Dialog(
            onDismissRequest = { fullImageUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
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
                        .padding(16.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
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
private fun ProfileInfoPill(
    text: String,
    icon: ImageVector,
    bgColor: Color,
    borderColor: Color,
    textColor: Color
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = textColor
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileStatBox(
    value: String,
    label: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = UserSurface,
        border = BorderStroke(1.dp, UserLine),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = UserSindoorDeep
                ),
                maxLines = 1
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = UserMuted
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun UserProfileSuggestionCard(
    item: SangamUserSuggestionItem,
    isHi: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = UserSurface,
        border = BorderStroke(1.dp, UserLine),
        shadowElevation = 2.dp,
        modifier = Modifier
            .width(134.dp)
            .testTag("profile_suggestion_${item.username}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(UserAvatarRingBrush)
                    .padding(2.dp)
                    .clip(CircleShape)
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(item.photoUrl)
                        .crossfade(false)
                        .build(),
                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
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
            Surface(
                shape = RoundedCornerShape(50),
                color = UserSaffronSoft,
                border = BorderStroke(1.dp, UserSaffron.copy(alpha = 0.4f))
            ) {
                Text(
                    text = if (isHi) "देखें" else "View",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        color = UserSindoorDeep
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun ProfileTabButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) UserSaffronSoft else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, UserSaffron.copy(alpha = 0.5f)) else null,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) UserSindoor else UserMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 10.sp,
                    color = if (selected) UserSindoorDeep else UserMuted
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileMediaGrid(
    items: List<SangamUserPostTile>,
    aspectRatio: Float,
    isReelMode: Boolean,
    onTileClick: (SangamUserPostTile) -> Unit
) {
    val context = LocalContext.current
    val rows = remember(items) { items.chunked(3) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { tile ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(aspectRatio)
                            .clip(RoundedCornerShape(14.dp))
                            .background(UserSaffronSoft)
                            .border(1.dp, UserLine, RoundedCornerShape(14.dp))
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
                                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                contentDescription = tile.caption,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(UserCoverFallbackBrush)
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tile.caption.ifBlank { "🕉️" },
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        color = Color.White
                                    ),
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Bottom dark gradient overlay
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                                    )
                                )
                        )

                        // Reel top-right white play-mark + bottom-left views
                        if (isReelMode || tile.isVideo) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.45f)),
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

                        if (isReelMode) {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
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
                                        fontSize = 10.sp,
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
private fun ProfileEmptyCard(
    emoji: String,
    message: String,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = UserSurface,
        border = BorderStroke(1.dp, UserLine),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 38.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = emoji, fontSize = 36.sp)
            Text(
                text = message,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = UserMuted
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
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Orange-red gradient banner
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
                            .clip(RoundedCornerShape(14.dp))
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
                        shape = RoundedCornerShape(14.dp),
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
