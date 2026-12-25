package com.example.ui.sangam

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.SangamConnectionsMode
import com.example.data.SangamFollowerPerson
import com.example.data.SangamFollowersPageData
import com.example.data.SangamFollowersRepository
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Exact Bhagwa + White theme tokens from /sangam/followers.php
private val FlSindoor = Color(0xFFC9460C)
private val FlSindoorDeep = Color(0xFF8A2B06)
private val FlInk = Color(0xFF2B1A10)
private val FlMuted = Color(0xFF85695A)
private val FlLine = Color(0xFFEEE3D6)
private val FlCream = Color(0xFFF6F1EA)
private val FlBackBg = Color(0xFFFFF8F0)
private val FlAvatarBorder = Color(0xFFF0DCC0)
private val FlOutlineBorder = Color(0xFFE3CFB2)
private val FlBhagwaBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFF58A14), Color(0xFFD9500B))
)

@Composable
internal fun SangamFollowersDialog(
    username: String,
    displayName: String,
    followersCount: Int,
    isHi: Boolean,
    mode: SangamConnectionsMode = SangamConnectionsMode.FOLLOWERS,
    initialData: SangamFollowersPageData? = null,
    onDismiss: () -> Unit,
    onOpenUser: (String) -> Unit,
    onRequireLogin: () -> Unit = {}
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SangamFollowersScreenContent(
            username = username,
            fallbackDisplayName = displayName,
            fallbackCount = followersCount,
            isHi = isHi,
            mode = mode,
            initialData = initialData,
            onBackClick = onDismiss,
            onOpenUser = { target ->
                onDismiss()
                onOpenUser(target)
            },
            onRequireLogin = onRequireLogin
        )
    }
}

@Composable
internal fun SangamFollowersScreenContent(
    username: String,
    fallbackDisplayName: String = "",
    fallbackCount: Int = 0,
    isHi: Boolean = true,
    mode: SangamConnectionsMode = SangamConnectionsMode.FOLLOWERS,
    initialData: SangamFollowersPageData? = null,
    onBackClick: () -> Unit,
    onOpenUser: (String) -> Unit = {},
    onRequireLogin: () -> Unit = {}
) {
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isFollowings = mode == SangamConnectionsMode.FOLLOWINGS
    val countLabel = if (isFollowings) {
        if (isHi) "फॉलोइंग" else "Following"
    } else {
        if (isHi) "फॉलोअर्स" else "Followers"
    }

    var reloadToken by remember(username, mode) { mutableIntStateOf(0) }
    var isLoading by remember(username, mode) { mutableStateOf(initialData == null) }
    var errorMsg by remember(username, mode) { mutableStateOf<String?>(null) }
    var pageData by remember(username, mode) {
        mutableStateOf(
            initialData ?: SangamFollowersPageData(
                targetUsername = username,
                targetDisplayName = fallbackDisplayName.ifBlank { username },
                followersCountText = if (fallbackCount > 0) "$fallbackCount $countLabel" else ""
            )
        )
    }
    var busyIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var localToast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(username, mode, reloadToken) {
        if (initialData != null && reloadToken == 0) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        errorMsg = null
        SangamFollowersRepository.fetchConnectionsPage(
            context = context,
            username = username,
            mode = mode,
            fallbackDisplayName = fallbackDisplayName,
            fallbackCount = fallbackCount
        ).onSuccess {
            pageData = it
            isLoading = false
        }.onFailure { err ->
            errorMsg = err.message ?: if (isFollowings) {
                if (isHi) "फ़ॉलोइंग सूची लोड नहीं हो सकी।" else "Could not load following list."
            } else {
                if (isHi) "फ़ॉलोअर्स लोड नहीं हो सके।" else "Could not load followers."
            }
            isLoading = false
        }
    }

    LaunchedEffect(localToast) {
        if (localToast != null) {
            delay(2500)
            localToast = null
        }
    }

    fun handleFollowClick(person: SangamFollowerPerson) {
        if (person.sangamId <= 0L || busyIds.contains(person.sangamId)) return
        busyIds = busyIds + person.sangamId

        // Optimistic UI update
        val updateRow: (List<SangamFollowerPerson>, Boolean) -> List<SangamFollowerPerson> = { list, following ->
            list.map { if (it.sangamId == person.sangamId) it.copy(isFollowing = following) else it }
        }
        pageData = pageData.copy(
            followers = updateRow(pageData.followers, true),
            suggestions = updateRow(pageData.suggestions, true)
        )

        scope.launch {
            SangamFollowersRepository.toggleFollow(
                context = context,
                pageUsername = username,
                targetSangamId = person.sangamId,
                mode = mode
            ).onSuccess { res ->
                if (!res.ok) {
                    pageData = pageData.copy(
                        followers = updateRow(pageData.followers, false),
                        suggestions = updateRow(pageData.suggestions, false)
                    )
                    localToast = res.msg.ifBlank { if (isHi) "सेव नहीं हो पाया" else "Could not save" }
                    if (res.requiresLogin) {
                        onRequireLogin()
                    }
                } else {
                    pageData = pageData.copy(
                        followers = updateRow(pageData.followers, res.isFollowing),
                        suggestions = updateRow(pageData.suggestions, res.isFollowing)
                    )
                    localToast = if (res.isFollowing) {
                        if (isHi) "अब आप फ़ॉलो कर रहे हैं" else "You are now following"
                    } else {
                        if (isHi) "अनफ़ॉलो किया गया" else "Unfollowed"
                    }
                }
            }.onFailure {
                pageData = pageData.copy(
                    followers = updateRow(pageData.followers, false),
                    suggestions = updateRow(pageData.suggestions, false)
                )
                localToast = if (isHi) "सेव नहीं हो पाया, फिर से कोशिश करें" else "Could not save. Try again."
            }
            busyIds = busyIds - person.sangamId
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FlCream)
            .testTag("followers_screen_root")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
                .statusBarsPadding()
        ) {
            // Sticky White Top Bar (exact .topbar)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onBackClick,
                    shape = CircleShape,
                    color = FlBackBg,
                    border = BorderStroke(1.dp, FlAvatarBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("followers_back_btn")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isHi) "वापस" else "Back",
                            tint = FlSindoorDeep,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pageData.targetDisplayName.ifBlank { username },
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontSize = 18.sp,
                            color = FlInk
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("followers_topbar_title")
                    )
                    val subtitle = pageData.followersCountText.ifBlank {
                        "${pageData.followers.size} $countLabel"
                    }
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = FlMuted
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            HorizontalDivider(color = FlLine)

            if (isLoading) {
                LinearProgressIndicator(
                    color = FlSindoor,
                    trackColor = FlLine,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (errorMsg != null && pageData.followers.isEmpty() && pageData.suggestions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 14.sp, color = FlMuted),
                            textAlign = TextAlign.Center
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(FlBhagwaBrush)
                                .clickable { reloadToken++ }
                                .padding(horizontal = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isHi) "पुनः प्रयास" else "Retry",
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
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    if (!isLoading && pageData.followers.isEmpty()) {
                        item(key = "followers_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp, horizontal = 20.dp)
                                    .testTag("followers_empty_state"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isFollowings) {
                                        if (isHi) "अभी किसी को फॉलो नहीं कर रहे।" else "Not following anyone yet."
                                    } else {
                                        if (isHi) "अभी कोई फॉलोअर नहीं है।" else "No followers yet."
                                    },
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = FlMuted
                                    ),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        items(
                            items = pageData.followers,
                            key = { "fl_${it.sangamId}_${it.username}" }
                        ) { person ->
                            FollowerPersonRow(
                                person = person,
                                isHi = isHi,
                                isBusy = busyIds.contains(person.sangamId),
                                onProfileClick = { onOpenUser(person.username) },
                                onFollowClick = { handleFollowClick(person) },
                                onMessageClick = { QrAndCardHelper.openExternalUrl(context, person.messageUrl) }
                            )
                        }
                    }

                    // Bottom Suggestions Section (exact "Suggested for you")
                    if (pageData.suggestions.isNotEmpty()) {
                        item(key = "suggestions_header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .testTag("followers_suggestions_header")
                            ) {
                                HorizontalDivider(color = FlLine)
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = if (isHi) "आपके लिए सुझाव" else "Suggested for you",
                                    style = TextStyle(
                                        fontFamily = TiroDevanagariFontFamily,
                                        fontSize = 20.sp,
                                        color = FlInk
                                    ),
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                Text(
                                    text = if (isHi) "जिन लोगों को आप जानते होंगे" else "People you may know",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = FlMuted
                                    ),
                                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                                )
                            }
                        }

                        items(
                            items = pageData.suggestions,
                            key = { "sg_${it.sangamId}_${it.username}" }
                        ) { person ->
                            FollowerPersonRow(
                                person = person,
                                isHi = isHi,
                                isBusy = busyIds.contains(person.sangamId),
                                onProfileClick = { onOpenUser(person.username) },
                                onFollowClick = { handleFollowClick(person) },
                                onMessageClick = { QrAndCardHelper.openExternalUrl(context, person.messageUrl) }
                            )
                        }
                    }
                }
            }
        }

        // Exact toast pill (.toast)
        AnimatedVisibility(
            visible = localToast != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 24.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = FlInk,
                shadowElevation = 8.dp
            ) {
                Text(
                    text = localToast.orEmpty(),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    ),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun FollowerPersonRow(
    person: SangamFollowerPerson,
    isHi: Boolean,
    isBusy: Boolean,
    onProfileClick: () -> Unit,
    onFollowClick: () -> Unit,
    onMessageClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .testTag("follower_row_${person.username}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onProfileClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SangamRealAvatar(
                photoUrl = person.photoUrl,
                displayName = person.displayName,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .border(2.dp, FlAvatarBorder, CircleShape)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "@${person.username}",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = FlSindoor
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = person.displayName,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.5.sp,
                        color = FlInk
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (person.badgeUrl.isNotBlank() || person.accountType.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        if (person.badgeUrl.isNotBlank()) {
                            AsyncImage(
                                model = person.badgeUrl,
                                contentDescription = "Verified Badge",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (person.accountType.isNotBlank()) {
                            Text(
                                text = person.accountType,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = FlMuted
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (!person.isSelf) {
                if (person.isFollowing) {
                    Surface(
                        onClick = onMessageClick,
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.5.dp, FlOutlineBorder),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                            .testTag("follower_msg_btn_${person.username}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ChatBubbleOutline,
                                contentDescription = null,
                                tint = FlSindoorDeep,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (isHi) "मैसेज" else "Message",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = FlSindoorDeep
                                ),
                                maxLines = 1
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 88.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FlBhagwaBrush)
                            .clickable(enabled = !isBusy, onClick = onFollowClick)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("follower_follow_btn_${person.username}"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Text(
                                text = if (isHi) "फॉलो" else "Follow",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = FlLine)
    }
}
