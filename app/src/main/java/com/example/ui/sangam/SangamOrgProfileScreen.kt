package com.example.ui.sangam

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PersonOff
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.SangamOrgProfileData
import com.example.data.SangamOrgProfileTab
import com.example.data.SangamSuggestion
import com.example.data.formatSangamCount
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun SangamOrgProfileScreen(
    org: SangamOrgProfileData,
    isLoading: Boolean,
    isFollowBusy: Boolean,
    isHi: Boolean = true,
    feedSuggestions: List<SangamSuggestion> = emptyList(),
    followBusyUsernames: Set<String> = emptySet(),
    onBackClick: () -> Unit,
    onToggleFollow: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenSearch: () -> Unit = {},
    onFollowSuggestion: ((String, Long) -> Unit)? = null,
    onLoadMoreSuggestions: () -> Unit = {},
    onRequireLogin: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var activeTab by remember(org.username) { mutableStateOf(SangamOrgProfileTab.POSTS) }
    var menuExpanded by remember { mutableStateOf(false) }
    var fullImageUrl by remember { mutableStateOf<String?>(null) }
    var fullImageTitle by remember { mutableStateOf("") }
    var activeConnectionsMode by remember(org.username) { mutableStateOf<com.example.data.SangamConnectionsMode?>(null) }
    var localToast by remember { mutableStateOf<String?>(null) }
    val localFollowOverrides = remember(org.username) { mutableStateMapOf<String, Boolean>() }

    // Merge HTML suggestions (if present) + live feed suggestions, excluding self
    val mergedSuggestions = remember(org.username, org.suggestions, feedSuggestions) {
        val selfKey = org.username.trim().lowercase()
        val seen = linkedMapOf<String, SangamSuggestion>()
        feedSuggestions.forEach { item ->
            val k = item.username.trim().lowercase()
            if (k.isNotBlank() && k != selfKey) {
                seen[k] = item
            }
        }
        org.suggestions.forEach { item ->
            val k = item.username.trim().lowercase()
            if (k.isNotBlank() && k != selfKey) {
                val existing = seen[k]
                if (existing == null) {
                    seen[k] = SangamSuggestion(
                        name = item.name,
                        username = item.username,
                        photo = item.photoUrl
                    )
                } else if (!com.example.data.isRealProfilePhotoUrl(existing.photo) &&
                    com.example.data.isRealProfilePhotoUrl(item.photoUrl)
                ) {
                    seen[k] = existing.copy(
                        name = existing.name.ifBlank { item.name },
                        photo = item.photoUrl
                    )
                }
            }
        }
        seen.values.toList()
    }

    LaunchedEffect(localToast) {
        if (localToast != null) {
            delay(2600L)
            localToast = null
        }
    }

    BackHandler {
        if (fullImageUrl != null) fullImageUrl = null else onBackClick()
    }

    // Exact soft unavailable view matching /sangam/profile.php
    if (org.isUnavailable) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(OrgCreamBg)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(20.dp)
                .testTag("org_profile_unavailable"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                border = BorderStroke(1.dp, OrgLine),
                shadowElevation = 6.dp,
                modifier = Modifier.widthIn(max = 420.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFF3E0)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PersonOff,
                            contentDescription = null,
                            tint = OrgBhagwa,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = if (isHi) "प्रोफ़ाइल उपलब्ध नहीं है" else "Profile Unavailable",
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 21.sp,
                            color = OrgBhagwaDeep
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isHi) {
                            "आप जिस प्रोफ़ाइल (@${org.username}) को देखना चाहते हैं वह हमारे संगम में उपलब्ध नहीं है।"
                        } else {
                            "The profile @${org.username} is currently unavailable on Sangam."
                        },
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = OrgMuted
                        ),
                        textAlign = TextAlign.Center
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        Surface(
                            onClick = onBackClick,
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                            border = BorderStroke(1.2.dp, OrgLine),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = if (isHi) "वापस जाएँ" else "Go Back",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = OrgBhagwaDeep
                                    )
                                )
                            }
                        }
                        Surface(
                            onClick = onOpenSearch,
                            shape = RoundedCornerShape(50),
                            color = OrgBhagwa,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("org_unavailable_search_btn")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isHi) "संगम खोजें" else "Search Sangam",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val detailedInfoItemIndex = remember(mergedSuggestions.isNotEmpty()) {
        if (mergedSuggestions.isNotEmpty()) 4 else 3
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OrgCreamBg)
            .testTag("sangam_org_profile_screen")
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 32.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
        ) {
            // 1) Hero Cover + Frosted Back/More + Overlapping 140dp Gold DP + Identity + Stats + Actions + Contacts + Jump Btn
            item(key = "org_hero") {
                Column(modifier = Modifier.fillMaxWidth().background(Color.White)) {
                    if (isLoading) {
                        LinearProgressIndicator(
                            color = OrgGold,
                            trackColor = Color(0xFFFFF3E0),
                            modifier = Modifier.fillMaxWidth().height(2.5.dp)
                        )
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val coverHeight = (maxWidth * (9f / 16f)).coerceIn(200.dp, 290.dp)

                        // Exact sangthan.php .cover-wrap with saffron + white + gold bottom border
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(coverHeight)
                                .background(Brush.linearGradient(listOf(OrgBhagwaDeep, OrgBhagwa, OrgSaffron)))
                                .clickable {
                                    if (org.coverPhotoUrl.isNotBlank()) {
                                        fullImageUrl = org.coverPhotoUrl
                                        fullImageTitle = org.displayNameForLang(isHi)
                                    }
                                }
                        ) {
                            if (org.coverPhotoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(org.coverPhotoUrl).crossfade(true).build(),
                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                    contentDescription = "Cover",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            // Subtle top gradient so frosted buttons stay legible
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(90.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0x66000000), Color.Transparent)
                                        )
                                    )
                            )
                            // Bottom 4dp saffron + white + gold accent
                            Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                                Box(Modifier.fillMaxWidth().height(4.dp).background(OrgSaffron))
                                Box(Modifier.fillMaxWidth().height(2.dp).background(Color.White))
                                Box(Modifier.fillMaxWidth().height(2.dp).background(OrgGold))
                            }

                            // Top-left circular frosted back button (48dp touch target)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .statusBarsPadding()
                                    .padding(8.dp)
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onBackClick)
                                    .testTag("org_profile_back_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .shadow(6.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(Color(0xEBFFFAF0))
                                        .border(1.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = if (isHi) "वापस जाएँ" else "Back",
                                        tint = OrgBhagwaDeep,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Top-right circular frosted more button (48dp touch target)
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
                                        .testTag("org_more_menu_btn"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .shadow(6.dp, CircleShape)
                                            .clip(CircleShape)
                                            .background(Color(0xEBFFFAF0))
                                            .border(1.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MoreVert,
                                            contentDescription = if (isHi) "अधिक विकल्प" else "More",
                                            tint = OrgBhagwaDeep,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                                    DropdownMenuItem(
                                        text = { Text(if (isHi) "वेबसाइट खोलें" else "Website", fontFamily = PoppinsFontFamily) },
                                        leadingIcon = { Icon(Icons.Rounded.Language, null, tint = OrgBhagwa) },
                                        onClick = {
                                            menuExpanded = false
                                            QrAndCardHelper.openExternalUrl(context, org.effectiveWebsiteUrl)
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isHi) "शेयर करें" else "Share", fontFamily = PoppinsFontFamily) },
                                        leadingIcon = { Icon(Icons.Rounded.Share, null, tint = OrgBhagwa) },
                                        onClick = {
                                            menuExpanded = false
                                            activeTab = SangamOrgProfileTab.SHARE
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isHi) "ब्लॉक करें" else "Block", fontFamily = PoppinsFontFamily) },
                                        leadingIcon = { Icon(Icons.Rounded.Block, null, tint = Color(0xFFB71C1C)) },
                                        onClick = {
                                            menuExpanded = false
                                            localToast = if (isHi) "ब्लॉक करने के लिए मुख्य प्रोफ़ाइल खोलें" else "Open main profile to block"
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (isHi) "रिपोर्ट करें" else "Report", fontFamily = PoppinsFontFamily) },
                                        leadingIcon = { Icon(Icons.Rounded.Flag, null, tint = Color(0xFFB71C1C)) },
                                        onClick = {
                                            menuExpanded = false
                                            QrAndCardHelper.openExternalUrl(context, org.profileUrl)
                                        }
                                    )
                                }
                            }
                        }

                        // Centered 140dp circular gold-ringed DP overlapping cover cleanly
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = (coverHeight - 70.dp).coerceAtLeast(0.dp), bottom = 18.dp, start = 16.dp, end = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(140.dp)
                                    .shadow(12.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(Brush.sweepGradient(listOf(OrgGold, Color(0xFFF6DF96), OrgSaffron, OrgGold)))
                                    .padding(4.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .padding(2.dp)
                                    .clickable {
                                        fullImageUrl = org.profilePhotoUrl
                                        fullImageTitle = org.displayNameForLang(isHi)
                                    }
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(org.profilePhotoUrl).crossfade(true).build(),
                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                    contentDescription = org.displayNameForLang(isHi),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFFFFF4E4))
                                    .border(1.dp, OrgGold, RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (isHi) "⚜️ संगठन प्रोफ़ाइल ⚜️" else "⚜️ ORGANISATION ⚜️",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.5.sp,
                                        color = OrgBhagwaDeep
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = org.displayNameForLang(isHi),
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 24.sp,
                                    lineHeight = 30.sp,
                                    color = OrgBhagwaDeep
                                ),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.testTag("org_display_name")
                            )

                            Text(
                                text = "@${org.username}",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = OrgBhagwa
                                )
                            )

                            if (org.bio.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = org.bio,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 13.5.sp,
                                        lineHeight = 20.sp,
                                        color = OrgInk.copy(alpha = 0.85f)
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }

                            if (org.locationText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFFFF8EE),
                                    border = BorderStroke(1.dp, OrgLine)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.LocationOn, null, tint = OrgBhagwa, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = org.locationText,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = OrgBhagwaDeep
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Single clean 3-column stats strip separated by hairline vertical borders
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFFFFBF6))
                                    .border(1.dp, OrgLine, RoundedCornerShape(14.dp))
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OrgStatColumn(
                                    value = formatSangamCount(org.postsCount),
                                    label = if (isHi) "पोस्ट" else "Posts",
                                    modifier = Modifier.weight(1f)
                                )
                                Box(Modifier.width(1.dp).height(34.dp).background(OrgLine))
                                OrgStatColumn(
                                    value = formatSangamCount(org.followersCount),
                                    label = if (isHi) "फॉलोअर्स" else "Followers",
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { activeConnectionsMode = com.example.data.SangamConnectionsMode.FOLLOWERS }
                                        .testTag("org_followers_stat_btn")
                                )
                                Box(Modifier.width(1.dp).height(34.dp).background(OrgLine))
                                OrgStatColumn(
                                    value = formatSangamCount(org.followingCount),
                                    label = if (isHi) "फॉलोइंग" else "Following",
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { activeConnectionsMode = com.example.data.SangamConnectionsMode.FOLLOWINGS }
                                        .testTag("org_following_stat_btn")
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Action Buttons Row: Follow/Following | Share | Website
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    onClick = onToggleFollow,
                                    shape = RoundedCornerShape(50),
                                    color = Color.Transparent,
                                    border = if (org.isFollowing) BorderStroke(1.5.dp, OrgGold) else null,
                                    shadowElevation = if (org.isFollowing) 1.dp else 4.dp,
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("org_follow_btn")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .background(
                                                if (org.isFollowing) Brush.verticalGradient(listOf(Color.White, Color(0xFFFFF5E6)))
                                                else Brush.linearGradient(listOf(OrgSaffron, OrgBhagwa, OrgBhagwaDeep))
                                            )
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (isFollowBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = if (org.isFollowing) OrgBhagwaDeep else Color.White
                                            )
                                        } else {
                                            Icon(
                                                imageVector = if (org.isFollowing) Icons.Rounded.Check else Icons.Rounded.PersonAdd,
                                                contentDescription = null,
                                                tint = if (org.isFollowing) OrgBhagwaDeep else Color.White,
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (org.isFollowing) (if (isHi) "फॉलोइंग" else "Following") else (if (isHi) "फॉलो करें" else "Follow"),
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = if (org.isFollowing) OrgBhagwaDeep else Color.White
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { activeTab = SangamOrgProfileTab.SHARE },
                                    shape = RoundedCornerShape(50),
                                    color = Color.White,
                                    border = BorderStroke(1.3.dp, OrgGold),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("org_share_action_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.Share, null, tint = OrgBhagwaDeep, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = if (isHi) "शेयर" else "Share",
                                            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = OrgBhagwaDeep),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { QrAndCardHelper.openExternalUrl(context, org.effectiveWebsiteUrl) },
                                    shape = RoundedCornerShape(50),
                                    color = Color.White,
                                    border = BorderStroke(1.3.dp, OrgLine),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("org_website_action_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                        Icon(Icons.Rounded.Language, contentDescription = "Website", tint = OrgBhagwa)
                                    }
                                }
                            }

                            // Contact Chips: Website | Phone | Email
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OrgContactChip(
                                    icon = Icons.Rounded.Language,
                                    label = if (isHi) "वेबसाइट" else "Website",
                                    onClick = { QrAndCardHelper.openExternalUrl(context, org.effectiveWebsiteUrl) }
                                )
                                if (org.phone.isNotBlank()) {
                                    OrgContactChip(
                                        icon = Icons.Rounded.Phone,
                                        label = org.phone,
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:${org.phone}"))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        }
                                    )
                                }
                                if (org.email.isNotBlank()) {
                                    OrgContactChip(
                                        icon = Icons.Rounded.Email,
                                        label = org.email,
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${org.email}"))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                )
                                            }
                                        }
                                    )
                                }
                            }

                            // Detailed Info jump button matching sangthan.php
                            if (org.hasDetailedInfo) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    onClick = {
                                        scope.launch {
                                            listState.animateScrollToItem(index = detailedInfoItemIndex)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFFFF4E6),
                                    border = BorderStroke(1.dp, OrgGold.copy(alpha = 0.8f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("org_jump_detailed_info_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = if (isHi) "समिति के बारे में विस्तृत जानकारी" else "Detailed Information",
                                            style = TextStyle(
                                                fontFamily = TiroDevanagariFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                color = OrgBhagwaDeep
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.Rounded.ArrowDownward, null, tint = OrgBhagwa, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2) Suggestions Cards ("आपके लिए सुझाव") matching SangamUserProfileScreen
            if (mergedSuggestions.isNotEmpty()) {
                item(key = "org_suggestions_section") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 10.dp)
                            .testTag("org_suggestions_section")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Group,
                                contentDescription = null,
                                tint = OrgBhagwaDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isHi) "आपके लिए सुझाव" else "Suggested for you",
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.5.sp,
                                    color = OrgBhagwaDeep
                                )
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(OrgGold.copy(alpha = 0.65f), Color.Transparent)
                                        )
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        val sugRailState = rememberLazyListState()
                        val shouldLoadMoreSuggestions by remember(mergedSuggestions.size) {
                            derivedStateOf {
                                val total = sugRailState.layoutInfo.totalItemsCount
                                val lastVisible = sugRailState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                                total > 0 && lastVisible >= total - 3
                            }
                        }
                        LaunchedEffect(shouldLoadMoreSuggestions, mergedSuggestions.size) {
                            if (shouldLoadMoreSuggestions) {
                                onLoadMoreSuggestions()
                            }
                        }
                        LazyRow(
                            state = sugRailState,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(
                                items = mergedSuggestions,
                                key = { it.username }
                            ) { suggestion ->
                                val key = suggestion.username.trim().lowercase()
                                val isSugFollowing = localFollowOverrides[key] ?: suggestion.isFollowed
                                val isSugBusy = followBusyUsernames.contains(key)
                                OrgSuggestionCard(
                                    item = suggestion,
                                    isFollowing = isSugFollowing,
                                    isBusy = isSugBusy,
                                    isHi = isHi,
                                    onCardClick = { onOpenUser(suggestion.username) },
                                    onFollowClick = {
                                        if (onFollowSuggestion != null) {
                                            localFollowOverrides[key] = !isSugFollowing
                                            onFollowSuggestion(suggestion.username, suggestion.accountId)
                                        } else {
                                            onOpenUser(suggestion.username)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 3) Sticky 5-Tab Bar: पोस्ट | इवेंट | दान | पदाधिकारी | शेयर
            stickyHeader(key = "org_sticky_tabs") {
                Surface(
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(0.5.dp, OrgLine),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OrgTabChip(
                            label = if (isHi) "पोस्ट" else "Posts",
                            icon = Icons.Rounded.GridView,
                            selected = activeTab == SangamOrgProfileTab.POSTS,
                            onClick = { activeTab = SangamOrgProfileTab.POSTS },
                            testTag = "org_tab_posts"
                        )
                        OrgTabChip(
                            label = if (isHi) "इवेंट" else "Events",
                            icon = Icons.Rounded.Event,
                            selected = activeTab == SangamOrgProfileTab.EVENTS,
                            onClick = { activeTab = SangamOrgProfileTab.EVENTS },
                            testTag = "org_tab_events"
                        )
                        OrgTabChip(
                            label = if (isHi) "दान" else "Donate",
                            icon = Icons.Rounded.Favorite,
                            selected = activeTab == SangamOrgProfileTab.DONATE,
                            onClick = { activeTab = SangamOrgProfileTab.DONATE },
                            testTag = "org_tab_donate"
                        )
                        OrgTabChip(
                            label = if (isHi) "पदाधिकारी" else "Team",
                            icon = Icons.Rounded.Groups,
                            selected = activeTab == SangamOrgProfileTab.TEAM,
                            onClick = { activeTab = SangamOrgProfileTab.TEAM },
                            testTag = "org_tab_team"
                        )
                        OrgTabChip(
                            label = if (isHi) "शेयर" else "Share",
                            icon = Icons.Rounded.Share,
                            selected = activeTab == SangamOrgProfileTab.SHARE,
                            onClick = { activeTab = SangamOrgProfileTab.SHARE },
                            testTag = "org_tab_share"
                        )
                    }
                }
            }

            // 4) Active Tab Body (100% Native — Zero WebViews)
            item(key = "org_tab_body") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    when (activeTab) {
                        SangamOrgProfileTab.POSTS -> SangamOrgPostsTabContent(
                            org = org,
                            isHi = isHi,
                            onOpenPost = onOpenPost
                        )
                        SangamOrgProfileTab.EVENTS -> SangamOrgEventsTabContent(
                            org = org,
                            isHi = isHi,
                            onOpenUser = onOpenUser,
                            onRequireLogin = onRequireLogin,
                            onToast = { localToast = it }
                        )
                        SangamOrgProfileTab.DONATE -> SangamOrgDonateTabContent(
                            org = org,
                            isHi = isHi,
                            onOpenUser = onOpenUser,
                            onRequireLogin = onRequireLogin,
                            onToast = { localToast = it }
                        )
                        SangamOrgProfileTab.TEAM -> SangamOrgTeamTabContent(
                            org = org,
                            isHi = isHi,
                            onOpenUser = onOpenUser
                        )
                        SangamOrgProfileTab.SHARE -> SangamShareQrCardView(
                            profile = org.toShareableUserProfileData(),
                            isHi = isHi,
                            onToast = { localToast = it }
                        )
                    }
                }
            }

            // 5) Detailed Info Section (#detailed-info)
            if (org.hasDetailedInfo) {
                item(key = "org_detailed_info") {
                    SangamOrgDetailedInfoSection(
                        org = org,
                        isHiDefault = isHi,
                        onImageClick = { imgUrl, title ->
                            fullImageUrl = imgUrl
                            fullImageTitle = title
                        },
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Fullscreen image viewer
        if (fullImageUrl != null) {
            Dialog(
                onDismissRequest = { fullImageUrl = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xEE140702))
                        .clickable { fullImageUrl = null }
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(fullImageUrl).build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        contentDescription = fullImageTitle.ifBlank { "Preview" },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().padding(16.dp)
                    )
                    IconButton(
                        onClick = { fullImageUrl = null },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(CircleShape)
                            .background(Color(0x88FFFFFF))
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = OrgInk)
                    }
                }
            }
        }

        // Native Followers / Followings Dialog (/sangam/followers|followings/{username})
        val connMode = activeConnectionsMode
        if (connMode != null && org.username.isNotBlank()) {
            SangamFollowersDialog(
                username = org.username,
                displayName = org.displayNameForLang(isHi),
                followersCount = if (connMode == com.example.data.SangamConnectionsMode.FOLLOWINGS) org.followingCount else org.followersCount,
                isHi = isHi,
                mode = connMode,
                onDismiss = { activeConnectionsMode = null },
                onOpenUser = onOpenUser,
                onRequireLogin = onRequireLogin
            )
        }

        // Toast Pill
        AnimatedVisibility(
            visible = localToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 22.dp, start = 20.dp, end = 20.dp)
                .zIndex(20f)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = OrgBhagwaDeep,
                shadowElevation = 8.dp
            ) {
                Text(
                    text = localToast.orEmpty(),
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color.White),
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun OrgSuggestionCard(
    item: SangamSuggestion,
    isFollowing: Boolean,
    isBusy: Boolean,
    isHi: Boolean,
    onCardClick: () -> Unit,
    onFollowClick: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        onClick = onCardClick,
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, OrgLine),
        shadowElevation = 2.dp,
        modifier = Modifier
            .width(138.dp)
            .testTag("org_suggestion_${item.username}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color(0xFFFFFCF6), Color.White)))
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFF3D6))
                    .padding(3.dp)
                    .clip(CircleShape)
                    .border(2.dp, OrgGold, CircleShape)
            ) {
                SangamRealAvatar(
                    photoUrl = item.photo,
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
                    color = OrgInk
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
                    color = OrgMuted
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                onClick = onFollowClick,
                enabled = !isBusy,
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                border = if (isFollowing) BorderStroke(1.dp, OrgGold) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("org_suggestion_follow_${item.username}")
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            if (isFollowing) Brush.verticalGradient(listOf(Color.White, Color(0xFFFFF5E6)))
                            else Brush.linearGradient(listOf(OrgSaffron, OrgBhagwa))
                        )
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = when {
                            isBusy -> "..."
                            isFollowing -> if (isHi) "फॉलोइंग" else "Following"
                            else -> if (isHi) "+ फॉलो" else "+ Follow"
                        },
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = if (isFollowing) OrgBhagwaDeep else Color.White
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun OrgStatColumn(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = OrgBhagwaDeep)
        )
        Text(
            text = label,
            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.5.sp, color = OrgMuted)
        )
    }
}

@Composable
private fun OrgContactChip(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.White,
        border = BorderStroke(1.dp, OrgLine),
        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = OrgBhagwa, modifier = Modifier.size(15.dp))
            Text(
                text = label,
                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, color = OrgInk),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OrgTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) OrgBhagwa else Color(0xFFFFF8F0),
        border = BorderStroke(1.dp, if (selected) OrgBhagwaDeep else OrgLine),
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else OrgBhagwaDeep,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = if (selected) Color.White else OrgBhagwaDeep
                ),
                maxLines = 1
            )
        }
    }
}
