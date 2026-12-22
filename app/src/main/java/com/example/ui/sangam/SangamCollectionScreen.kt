package com.example.ui.sangam

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ads.AdPlacement
import com.example.ads.NativeAdStyle
import com.example.ads.SanatanamAdRules
import com.example.ads.SanatanamBannerAd
import com.example.ads.SanatanamNativeAd
import com.example.data.SangamCollectionKind
import com.example.data.SangamMediaItem
import com.example.data.SangamPost
import com.example.data.SangamPostOwner
import com.example.ui.theme.PoppinsFontFamily

@Composable
fun SangamCollectionScreen(
    kind: SangamCollectionKind,
    collectionState: SangamCollectionState,
    followBusyUsernames: Set<String>,
    sharedPostIds: Set<Long> = emptySet(),
    onBackToFeed: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onProfileRestrictedClick: () -> Unit = {},
    onProfileClick: ((username: String, seedOwner: SangamPostOwner?) -> Unit)? = null,
    onFollowClick: (username: String, accountId: Long) -> Unit,
    onMessageClick: () -> Unit,
    onLikeClick: (Long) -> Unit,
    onNamaskarClick: (Long) -> Unit,
    onShareClick: (SangamPost) -> Unit,
    onSaveClick: (Long) -> Unit,
    onMediaClick: (SangamPost, SangamMediaItem, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    val shouldAutoLoadMore by remember(
        collectionState.posts.size,
        collectionState.hasMore,
        collectionState.isLoadingMore
    ) {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 3 && collectionState.hasMore && !collectionState.isLoadingMore
        }
    }

    LaunchedEffect(shouldAutoLoadMore) {
        if (shouldAutoLoadMore) {
            onLoadMore()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SangamCreamBg)
            .testTag("sangam_collection_${kind.name.lowercase()}")
    ) {
        // Collection Subheader Card matching liked.php / namaskar.php / saved.php
        Surface(
            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
            color = SangamCreamCard,
            border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.55f)),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onBackToFeed,
                    shape = RoundedCornerShape(12.dp),
                    color = SangamGoldChampagne.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.65f)),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "फ़ीड पर वापस जाएं",
                            tint = SangamMaroonDarkInk
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = kind.titleHi,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = SangamMaroonDarkInk
                        )
                    )
                    Text(
                        text = kind.subtitleHi,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.sp,
                            color = SangamMaroonPrimary.copy(alpha = 0.78f)
                        )
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFFFF7ED),
                    border = BorderStroke(1.dp, SangamGold)
                ) {
                    Text(
                        text = collectionState.totalCount.toString(),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp,
                            color = SangamBhagwaOrange
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                collectionState.isLoading && collectionState.posts.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = SangamBhagwaOrange)
                    }
                }

                collectionState.error != null && collectionState.posts.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = collectionState.error,
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, color = SangamMaroonDarkInk),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onRetry,
                            colors = ButtonDefaults.buttonColors(containerColor = SangamMaroonPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("पुनः लोड करें", fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                collectionState.posts.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = SangamCreamCard,
                            border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.65f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(26.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(text = kind.emoji, fontSize = 44.sp)
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = kind.emptyTitleHi,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = SangamMaroonDarkInk
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = kind.emptySubtitleHi,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 12.5.sp,
                                        color = SangamMaroonPrimary.copy(alpha = 0.8f)
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = onBackToFeed,
                                    colors = ButtonDefaults.buttonColors(containerColor = SangamMaroonPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("संगम फ़ीड देखें", fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold)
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
                        itemsIndexed(
                            items = collectionState.posts,
                            key = { _, p -> "${kind.name}_${p.id}" }
                        ) { index, post ->
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                SangamPostCard(
                                    post = post,
                                    isFollowBusy = followBusyUsernames.contains(post.owner.username.lowercase()),
                                    isShared = sharedPostIds.contains(post.id),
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

                                if (SanatanamAdRules.shouldShowNativeAfter(
                                        placement = AdPlacement.SANGAM_COLLECTION,
                                        itemIndexZeroBased = index,
                                        totalItems = collectionState.posts.size,
                                        isLoading = collectionState.isLoading,
                                        isError = collectionState.error != null
                                    )
                                ) {
                                    SanatanamNativeAd(
                                        placement = AdPlacement.SANGAM_COLLECTION,
                                        slotKey = SanatanamAdRules.slotKey(
                                            placement = AdPlacement.SANGAM_COLLECTION,
                                            index = index,
                                            scopeId = kind.name
                                        ),
                                        style = NativeAdStyle.FEED_MEDIUM,
                                        hasContent = collectionState.posts.isNotEmpty(),
                                        isLoadingContent = collectionState.isLoading,
                                        isErrorContent = collectionState.error != null,
                                        testTag = "sangam_collection_${kind.name.lowercase()}_native_ad_$index",
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        item(key = "${kind.name}_footer") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (collectionState.isLoadingMore) {
                                    CircularProgressIndicator(
                                        color = SangamBhagwaOrange,
                                        modifier = Modifier.size(30.dp),
                                        strokeWidth = 3.dp
                                    )
                                } else if (collectionState.hasMore) {
                                    Button(
                                        onClick = onLoadMore,
                                        colors = ButtonDefaults.buttonColors(containerColor = SangamMaroonPrimary),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Text("और देखें", fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                SanatanamBannerAd(
                                    placement = AdPlacement.SANGAM_COLLECTION,
                                    backgroundColor = SangamCreamBg,
                                    testTag = "sangam_collection_ad_banner"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
