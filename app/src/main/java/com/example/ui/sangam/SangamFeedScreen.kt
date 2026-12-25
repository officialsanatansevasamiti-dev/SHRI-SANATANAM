package com.example.ui.sangam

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ads.AdPlacement
import com.example.ads.NativeAdStyle
import com.example.ads.SanatanamAdRules
import com.example.ads.SanatanamBannerAd
import com.example.ads.SanatanamNativeAd
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamMediaItem
import com.example.data.SangamPost
import com.example.data.SangamPostOwner
import com.example.data.SangamStoryUser
import com.example.data.SangamSuggestion
import com.example.ui.theme.PoppinsFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SangamFeedScreen(
    uiState: SangamUiState,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onStoryClick: (Int) -> Unit,
    onFollowClick: (username: String, accountId: Long) -> Unit,
    onProfileRestrictedClick: () -> Unit = {},
    onProfileClick: ((username: String, seedOwner: SangamPostOwner?) -> Unit)? = null,
    onMessageClick: () -> Unit,
    onLikeClick: (Long) -> Unit,
    onNamaskarClick: (Long) -> Unit,
    onShareClick: (SangamPost) -> Unit,
    onSaveClick: (Long) -> Unit,
    onMediaClick: (SangamPost, SangamMediaItem, Int, Int) -> Unit,
    onOpenDrishyamPlaceholder: () -> Unit,
    onClearDeepLinkFilter: () -> Unit = {},
    onRetryLoadMore: () -> Unit = onLoadMore,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val pullRefreshState = rememberPullToRefreshState()

    val shouldAutoLoadMore by remember(
        uiState.feedPosts.size,
        uiState.feedHasMore,
        uiState.isFeedLoadingMore,
        uiState.feedLoadMoreError
    ) {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 &&
                lastVisible >= total - 3 &&
                uiState.feedHasMore &&
                !uiState.isFeedLoadingMore &&
                uiState.feedLoadMoreError == null
        }
    }

    LaunchedEffect(shouldAutoLoadMore) {
        if (shouldAutoLoadMore) {
            onLoadMore()
        }
    }

    LaunchedEffect(uiState.feedScrollToTopNonce) {
        if (uiState.feedScrollToTopNonce > 0) {
            listState.animateScrollToItem(0)
        }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isFeedRefreshing,
        onRefresh = onRefresh,
        state = pullRefreshState,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullRefreshState,
                isRefreshing = uiState.isFeedRefreshing,
                containerColor = SangamCreamCard,
                color = SangamBhagwaOrange,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        },
        modifier = modifier
            .fillMaxSize()
            .background(SangamCreamBg)
            .testTag("sangam_feed_screen")
    ) {
        when {
            uiState.isFeedLoading && uiState.feedPosts.isEmpty() -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = SangamBhagwaOrange)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "दिव्य संगम फ़ीड लोड हो रहा है...",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = SangamMaroonDarkInk
                        )
                    )
                }
            }

            uiState.feedError != null && uiState.feedPosts.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = SangamCreamCard,
                        border = BorderStroke(1.dp, SangamGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = "🕉️", fontSize = 40.sp)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "फ़ीड लोड नहीं हो सका",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = SangamMaroonDarkInk
                                )
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = uiState.feedError,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 12.5.sp,
                                    color = SangamMaroonPrimary.copy(alpha = 0.8f)
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = onRefresh,
                                colors = ButtonDefaults.buttonColors(containerColor = SangamMaroonPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("पुनः प्रयास करें", fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // 0) Top Feed Refresh & Status Strip (always accessible inside Feed)
                    item(key = "feed_refresh_strip") {
                        SangamFeedRefreshStrip(
                            isRefreshing = uiState.isFeedRefreshing,
                            postCount = uiState.feedPosts.size,
                            onRefresh = onRefresh
                        )
                    }

                    // 0b) Deep-linked Post / Person Resolving or Focused Post Card
                    if (uiState.isDeepLinkPostResolving) {
                        item(key = "deep_link_resolving") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SangamCreamCard,
                                border = BorderStroke(1.2.dp, SangamBhagwaOrange.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sangam_deep_link_resolving")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = SangamBhagwaOrange,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (uiState.deepLinkedRequestedUser.isNotBlank()) {
                                            "@${uiState.deepLinkedRequestedUser} की पोस्ट लिंक से लोड हो रही है..."
                                        } else {
                                            "लिंक से पोस्ट खोली जा रही है..."
                                        },
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = SangamMaroonDarkInk
                                        )
                                    )
                                }
                            }
                        }
                    }

                    uiState.deepLinkNotice?.let { notice ->
                        item(key = "deep_link_notice") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SangamGoldChampagne.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, SangamGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sangam_deep_link_notice")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = notice,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 12.5.sp,
                                            color = SangamMaroonDarkInk
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "हटाएं",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = SangamMaroonPrimary
                                        ),
                                        modifier = Modifier
                                            .clickable(onClick = onClearDeepLinkFilter)
                                            .padding(horizontal = 6.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    val focusedPost = uiState.deepLinkedFocusedPost
                    if (focusedPost != null) {
                        item(key = "deep_linked_focused_post_${focusedPost.id}") {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.testTag("sangam_deep_linked_post_card")
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SangamMaroonPrimary,
                                    border = BorderStroke(1.dp, SangamGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "🔗 लिंक से खोली गई पोस्ट",
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.5.sp,
                                                color = SangamGoldChampagne
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            onClick = onClearDeepLinkFilter,
                                            shape = RoundedCornerShape(50),
                                            color = SangamGoldChampagne,
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("sangam_clear_deep_link_btn")
                                        ) {
                                            Text(
                                                text = "पूरी फ़ीड देखें",
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp,
                                                    color = SangamMaroonDarkInk
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                SangamPostCard(
                                    post = focusedPost,
                                    isFollowBusy = uiState.followBusyUsernames.contains(focusedPost.owner.username.lowercase()),
                                    isShared = uiState.sharedPostIds.contains(focusedPost.id),
                                    onProfileRestrictedClick = onProfileRestrictedClick,
                                    onProfileClick = onProfileClick,
                                    onFollowClick = onFollowClick,
                                    onMessageClick = onMessageClick,
                                    onLikeClick = onLikeClick,
                                    onNamaskarClick = onNamaskarClick,
                                    onShareClick = onShareClick,
                                    onSaveClick = onSaveClick,
                                    onMediaClick = onMediaClick
                                )
                            }
                        }
                    } else if (uiState.feedUserFilter.isNotBlank()) {
                        item(key = "deep_linked_user_filter") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SangamMaroonPrimary,
                                border = BorderStroke(1.dp, SangamGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sangam_user_filter_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "@${uiState.feedUserFilter} की संगम पोस्ट्स",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = SangamGoldChampagne
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = onClearDeepLinkFilter,
                                        shape = RoundedCornerShape(50),
                                        color = SangamGoldChampagne,
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("sangam_clear_deep_link_btn")
                                    ) {
                                        Text(
                                            text = "सभी फ़ीड देखें",
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                color = SangamMaroonDarkInk
                                            ),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 1) Stories & Suggestions VIP Rail
                    if (uiState.stories.isNotEmpty() || uiState.suggestions.isNotEmpty()) {
                        item(key = "stories_and_suggestions_rail") {
                            SangamStoriesAndSuggestionsSection(
                                stories = uiState.stories,
                                suggestions = uiState.suggestions,
                                followBusyUsernames = uiState.followBusyUsernames,
                                onStoryClick = onStoryClick,
                                onFollowSuggestion = onFollowClick,
                                onProfileRestrictedClick = onProfileRestrictedClick,
                                onProfileClick = onProfileClick,
                                onLoadMoreSuggestions = onLoadMore
                            )
                        }
                    }

                    // 2) Feed Posts (first 2 posts, then optional Reels Rail matching feed.php, then rest)
                    val posts = uiState.feedPosts.let { all ->
                        val f = focusedPost
                        if (f != null) all.filterNot { it.id == f.id } else all
                    }
                    itemsIndexed(
                        items = posts,
                        key = { _, p -> "feed_post_${p.id}" }
                    ) { index, post ->
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            SangamPostCard(
                                post = post,
                                isFollowBusy = uiState.followBusyUsernames.contains(post.owner.username.lowercase()),
                                isShared = uiState.sharedPostIds.contains(post.id),
                                onProfileRestrictedClick = onProfileRestrictedClick,
                                onProfileClick = onProfileClick,
                                onFollowClick = onFollowClick,
                                onMessageClick = onMessageClick,
                                onLikeClick = onLikeClick,
                                onNamaskarClick = onNamaskarClick,
                                onShareClick = onShareClick,
                                onSaveClick = onSaveClick,
                                onMediaClick = onMediaClick
                            )

                            // Divya Reels / Drishyam Horizontal Rail after 2nd post (matching feed.php)
                            if (index == 1 && uiState.reelsPosts.isNotEmpty()) {
                                SangamReelsRailSection(
                                    reels = uiState.reelsPosts,
                                    onReelClick = { reel ->
                                        val firstVid = reel.media.firstOrNull()
                                        if (firstVid != null) {
                                            onMediaClick(reel, firstVid, 0, reel.media.size)
                                        } else {
                                            onOpenDrishyamPlaceholder()
                                        }
                                    },
                                    onViewAllClick = onOpenDrishyamPlaceholder
                                )
                            }

                            if (SanatanamAdRules.shouldShowNativeAfter(
                                    placement = AdPlacement.SANGAM_FEED,
                                    itemIndexZeroBased = index,
                                    totalItems = posts.size,
                                    isLoading = uiState.isFeedLoading,
                                    isError = uiState.feedError != null && posts.isEmpty()
                                )
                            ) {
                                val slotNumber = ((index - AdPlacement.SANGAM_FEED.allowFirstAfterIndex) / AdPlacement.SANGAM_FEED.frequency).coerceAtLeast(0)
                                val rotatedStyle = when (slotNumber % 3) {
                                    0 -> NativeAdStyle.FEED_MEDIUM      // Layout A: Image Banner Card
                                    1 -> NativeAdStyle.VIDEO_CARD       // Layout C: Video Advertisement Card
                                    else -> NativeAdStyle.LISTING_COMPACT // Layout B: Compact Content Card
                                }
                                SanatanamNativeAd(
                                    placement = AdPlacement.SANGAM_FEED,
                                    slotKey = SanatanamAdRules.slotKey(
                                        placement = AdPlacement.SANGAM_FEED,
                                        index = index,
                                        scopeId = uiState.feedUserFilter.ifBlank { "global" }
                                    ),
                                    style = rotatedStyle,
                                    hasContent = posts.isNotEmpty(),
                                    isLoadingContent = uiState.isFeedLoading,
                                    isErrorContent = uiState.feedError != null && posts.isEmpty(),
                                    testTag = "sangam_feed_native_ad_$index",
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (posts.isEmpty()) {
                        item(key = "empty_feed_state") {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = SangamCreamCard,
                                border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(text = "🕉️", fontSize = 42.sp)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "अभी कोई दिव्य पोस्ट उपलब्ध नहीं है",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = SangamMaroonDarkInk
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Button(
                                        onClick = onRefresh,
                                        enabled = !uiState.isFeedRefreshing,
                                        colors = ButtonDefaults.buttonColors(containerColor = SangamMaroonPrimary),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("sangam_feed_empty_refresh_btn")
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (uiState.isFeedRefreshing) "रिफ़्रेश हो रहा है..." else "फ़ीड रिफ़्रेश करें",
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3) Pagination Footer / Sentinel
                    item(key = "feed_pagination_footer") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            when {
                                uiState.isFeedLoadingMore -> {
                                    CircularProgressIndicator(
                                        color = SangamBhagwaOrange,
                                        modifier = Modifier.size(30.dp),
                                        strokeWidth = 3.dp
                                    )
                                }
                                uiState.feedHasMore -> {
                                    if (!uiState.feedLoadMoreError.isNullOrBlank()) {
                                        Text(
                                            text = uiState.feedLoadMoreError,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 12.sp,
                                                color = SangamMaroonPrimary
                                            ),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                                .testTag("sangam_load_more_error")
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                    Button(
                                        onClick = onRetryLoadMore,
                                        colors = ButtonDefaults.buttonColors(containerColor = SangamMaroonPrimary),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("sangam_load_more_btn")
                                    ) {
                                        if (!uiState.feedLoadMoreError.isNullOrBlank()) {
                                            Icon(
                                                Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = if (!uiState.feedLoadMoreError.isNullOrBlank()) {
                                                "पुनः प्रयास करें • और पोस्ट देखें"
                                            } else {
                                                "और पोस्ट देखें"
                                            },
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        )
                                    }
                                }
                                posts.isNotEmpty() -> {
                                    Text(
                                        text = "— अभी के लिए इतनी ही दिव्य पोस्ट्स —",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontSize = 12.sp,
                                            color = SangamMaroonPrimary.copy(alpha = 0.72f)
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            SanatanamBannerAd(
                                placement = AdPlacement.SANGAM_FEED,
                                backgroundColor = SangamCreamBg,
                                testTag = "sangam_feed_ad_banner"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SangamStoriesAndSuggestionsSection(
    stories: List<SangamStoryUser>,
    suggestions: List<SangamSuggestion>,
    followBusyUsernames: Set<String>,
    onStoryClick: (Int) -> Unit,
    onFollowSuggestion: (username: String, accountId: Long) -> Unit,
    onProfileRestrictedClick: () -> Unit,
    onProfileClick: ((username: String, seedOwner: SangamPostOwner?) -> Unit)? = null,
    onLoadMoreSuggestions: () -> Unit = {}
) {
    val railState = androidx.compose.foundation.lazy.rememberLazyListState()
    val shouldLoadMore by remember(stories.size, suggestions.size) {
        derivedStateOf {
            val total = stories.size + suggestions.size
            val lastVisible = railState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMoreSuggestions()
        }
    }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SangamCreamCard,
        border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.52f)),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sangam_stories_section")
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(SangamBhagwaOrange)
                    )
                    Text(
                        text = "दिव्य स्टोरीज़ व दर्शन",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = SangamMaroonPrimary
                        )
                    )
                }
                Text(
                    text = "स्क्रॉल →",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        color = SangamBhagwaOrange
                    )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                state = railState,
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(
                    items = stories,
                    key = { idx, s -> "story_${s.accountId}_$idx" }
                ) { index, storyUser ->
                    SangamStoryCard(
                        storyUser = storyUser,
                        onClick = { onStoryClick(index) },
                        testTag = "story_card_$index"
                    )
                }

                items(
                    items = suggestions,
                    key = { s -> "suggestion_${s.username}" }
                ) { suggestion ->
                    SangamSuggestionCard(
                        suggestion = suggestion,
                        isBusy = followBusyUsernames.contains(suggestion.username.lowercase()),
                        onFollowClick = {
                            onFollowSuggestion(suggestion.username, suggestion.accountId)
                        },
                        onAvatarClick = {
                            if (onProfileClick != null && suggestion.username.isNotBlank()) {
                                onProfileClick(
                                    suggestion.username,
                                    SangamPostOwner(
                                        id = suggestion.accountId,
                                        username = suggestion.username,
                                        name = suggestion.name,
                                        photo = suggestion.photo
                                    )
                                )
                            } else {
                                onProfileRestrictedClick()
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SangamStoryCard(
    storyUser: SangamStoryUser,
    onClick: () -> Unit,
    testTag: String
) {
    val context = LocalContext.current
    val firstSlide = storyUser.slides.firstOrNull()
    val previewImg = firstSlide?.resolvedCoverOrThumb.orEmpty()
        .ifBlank { storyUser.photo }

    Box(
        modifier = Modifier
            .width(126.dp)
            .height(200.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(SangamStoryVipBorderBrush)
            .padding(2.5.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF6B1B0E), Color(0xFF2D0A04))
                )
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        if (previewImg.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(previewImg)
                    .crossfade(true)
                    .build(),
                imageLoader = SanatanamNetworkClient.imageLoader(context),
                contentDescription = storyUser.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SangamMaroonDarkInk.copy(alpha = 0.25f),
                            Color.Transparent,
                            SangamMaroonDarkInk.copy(alpha = 0.88f)
                        )
                    )
                )
        )

        if (firstSlide?.isVideo == true) {
            Icon(
                imageVector = Icons.Rounded.PlayCircleFilled,
                contentDescription = "वीडियो स्टोरी",
                tint = SangamGoldChampagne.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(34.dp)
            )
        }

        // User Avatar Top-Left (real photo or initial avatar — never repeating logo!)
        SangamRealAvatar(
            photoUrl = storyUser.photo,
            displayName = storyUser.name.ifBlank { storyUser.username },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .size(34.dp)
                .clip(CircleShape)
                .border(1.8.dp, SangamGold, CircleShape)
        )

        // Slide count pill Top-Right
        Surface(
            shape = RoundedCornerShape(50),
            color = SangamSindooriRed.copy(alpha = 0.9f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
        ) {
            Text(
                text = storyUser.slides.size.toString(),
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = Color.White
                ),
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
        ) {
            Text(
                text = storyUser.name,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = Color.White
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!firstSlide?.caption.isNullOrBlank()) {
                Text(
                    text = firstSlide?.caption.orEmpty(),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 10.sp,
                        color = SangamGoldChampagne
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SangamSuggestionCard(
    suggestion: SangamSuggestion,
    isBusy: Boolean,
    onFollowClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SangamCreamCard,
        border = BorderStroke(1.6.dp, SangamGold.copy(alpha = 0.78f)),
        modifier = Modifier
            .width(140.dp)
            .height(200.dp)
            .testTag("suggestion_card_${suggestion.username}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(SangamCreamCard, SangamGoldChampagne.copy(alpha = 0.45f))
                    )
                )
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = SangamGoldChampagne
            ) {
                Text(
                    text = "सुझाव",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = SangamMaroonPrimary
                    ),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                )
            }

            SangamRealAvatar(
                photoUrl = suggestion.photo,
                displayName = suggestion.name.ifBlank { suggestion.username },
                fontSizeSp = 22f,
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .border(2.dp, SangamBhagwaOrange, CircleShape)
                    .clickable(onClick = onAvatarClick)
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = suggestion.name,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        color = SangamMaroonDarkInk
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "@${suggestion.username}",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 10.sp,
                        color = SangamMaroonPrimary.copy(alpha = 0.8f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            Surface(
                onClick = onFollowClick,
                enabled = !isBusy,
                shape = RoundedCornerShape(10.dp),
                color = if (suggestion.isFollowed) SangamGoldChampagne else SangamMaroonPrimary,
                border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 36.dp)
                    .testTag("suggestion_follow_btn_${suggestion.username}")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) {
                    Text(
                        text = if (isBusy) "..." else if (suggestion.isFollowed) "फ़ॉलोइंग ✓" else "फॉलो करें",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (suggestion.isFollowed) SangamMaroonDarkInk else Color.White
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SangamReelsRailSection(
    reels: List<SangamPost>,
    onReelClick: (SangamPost) -> Unit,
    onViewAllClick: () -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SangamCreamCard,
        border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.55f)),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "🎬 दिव्य रील्स / दृश्यम",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = SangamMaroonPrimary
                    )
                )
                Text(
                    text = "सभी देखें →",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = SangamBhagwaOrange
                    ),
                    modifier = Modifier.clickable(onClick = onViewAllClick)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = reels, key = { "reel_${it.id}" }) { reel ->
                    Box(
                        modifier = Modifier
                            .width(118.dp)
                            .height(190.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.2.dp, SangamGold, RoundedCornerShape(16.dp))
                            .background(SangamMaroonDarkInk)
                            .clickable { onReelClick(reel) }
                    ) {
                        if (reel.primaryCoverOrThumb.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(reel.primaryCoverOrThumb)
                                    .crossfade(true)
                                    .build(),
                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                contentDescription = reel.title.ifBlank { reel.owner.name },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, SangamMaroonDarkInk.copy(alpha = 0.85f))
                                    )
                                )
                        )
                        Icon(
                            imageVector = Icons.Rounded.PlayCircleFilled,
                            contentDescription = "चलाएं",
                            tint = SangamGoldChampagne,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(36.dp)
                        )
                        Text(
                            text = reel.title.ifBlank { reel.owner.name },
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color.White
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SangamFeedRefreshStrip(
    isRefreshing: Boolean,
    postCount: Int,
    onRefresh: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SangamCreamCard,
        border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.5f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sangam_feed_refresh_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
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
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isRefreshing) SangamBhagwaOrange else SangamMaroonPrimary)
                )
                Text(
                    text = if (isRefreshing) {
                        "ताज़ा संगम फ़ीड लोड हो रहा है..."
                    } else if (postCount > 0) {
                        "संगम फ़ीड • ताज़ा पोस्ट्स"
                    } else {
                        "संगम फ़ीड"
                    },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = SangamMaroonDarkInk
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                onClick = onRefresh,
                enabled = !isRefreshing,
                shape = RoundedCornerShape(50),
                color = if (isRefreshing) SangamBhagwaOrange.copy(alpha = 0.14f) else SangamGoldChampagne.copy(alpha = 0.72f),
                border = BorderStroke(
                    1.dp,
                    if (isRefreshing) SangamBhagwaOrange.copy(alpha = 0.65f) else SangamGold.copy(alpha = 0.85f)
                ),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("sangam_feed_refresh_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            color = SangamBhagwaOrange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "फ़ीड रिफ़्रेश करें",
                            tint = SangamMaroonPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = if (isRefreshing) "रिफ़्रेश..." else "रिफ़्रेश",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (isRefreshing) SangamBhagwaOrange else SangamMaroonDarkInk
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Displays a user's REAL profile photo when present.
 * Only when no real photo exists or loading fails does it render a clean saffron-gold
 * initial letter avatar — never repeating a placeholder logo across suggestion cards.
 */
@Composable
internal fun SangamRealAvatar(
    photoUrl: String,
    displayName: String,
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 15f
) {
    val context = LocalContext.current
    val hasRealUrl = com.example.data.isRealProfilePhotoUrl(photoUrl)
    val initial = remember(displayName) {
        displayName.trim().trimStart('@').firstOrNull()?.uppercase() ?: "ॐ"
    }
    var loadFailed by remember(photoUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                listOf(Color(0xFFE65100), Color(0xFFB71C1C))
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        if (!hasRealUrl || loadFailed) {
            Text(
                text = initial,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSizeSp.sp,
                    color = Color(0xFFFFF3E0)
                )
            )
        } else {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(photoUrl)
                    .crossfade(true)
                    .build(),
                imageLoader = SanatanamNetworkClient.imageLoader(context),
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                onError = { loadFailed = true },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
