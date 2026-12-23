package com.example.ui.sangam

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamMediaItem
import com.example.data.SangamPost
import com.example.data.SangamPostOwner
import com.example.ui.theme.PoppinsFontFamily
import com.example.util.QrAndCardHelper

@Composable
fun SangamPostCard(
    post: SangamPost,
    isFollowBusy: Boolean,
    isShared: Boolean = false,
    onProfileRestrictedClick: () -> Unit = {},
    onProfileClick: ((username: String, seedOwner: SangamPostOwner?) -> Unit)? = null,
    onFollowClick: (username: String, accountId: Long) -> Unit,
    onMessageClick: () -> Unit,
    onLikeClick: (Long) -> Unit,
    onNamaskarClick: (Long) -> Unit,
    onShareClick: (SangamPost) -> Unit,
    onSaveClick: (Long) -> Unit,
    onMediaClick: (post: SangamPost, media: SangamMediaItem, slideIndex: Int, totalSlides: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }
    var captionExpanded by remember(post.id) { mutableStateOf(false) }
    var hasCaptionOverflow by remember(post.id) { mutableStateOf(post.caption.length > 140) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = SangamCreamCard,
        border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.52f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("sangam_post_card_${post.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1) Post Header (Avatar + Frame + Badge + Place/Time + Follow + Message + 3-dot menu)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Clickable author identity -> opens Sangam User Profile (user.php template)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (onProfileClick != null && post.owner.username.isNotBlank()) {
                                onProfileClick(post.owner.username, post.owner)
                            } else {
                                onProfileRestrictedClick()
                            }
                        }
                        .testTag("post_author_header_${post.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(post.owner.photo)
                                .crossfade(false)
                                .build(),
                            imageLoader = SanatanamNetworkClient.imageLoader(context),
                            error = painterResource(id = R.drawable.shri_sanatanam_logo),
                            contentDescription = post.owner.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(1.8.dp, SangamGold, CircleShape)
                        )
                        if (post.owner.frame.isNotBlank()) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(post.owner.frame)
                                    .crossfade(true)
                                    .build(),
                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = post.owner.name,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = SangamMaroonDarkInk
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (post.owner.badgeLabel.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(SangamSindooriBtnBrush)
                                        .border(0.7.dp, SangamGoldChampagne, RoundedCornerShape(50))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = post.owner.badgeLabel,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.5.sp,
                                            color = Color.White
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        val metaLine = buildString {
                            if (post.owner.username.isNotBlank()) append("@${post.owner.username}")
                            if (post.place.isNotBlank()) append(" · ${post.place}")
                            if (post.timeAgo.isNotBlank()) append(" · ${post.timeAgo}")
                        }
                        if (metaLine.isNotBlank()) {
                            Text(
                                text = metaLine,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 11.sp,
                                    color = SangamMaroonPrimary.copy(alpha = 0.78f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Follow button
                Surface(
                    onClick = { onFollowClick(post.owner.username, post.owner.id) },
                    enabled = !isFollowBusy && post.owner.username.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    color = if (post.isFollowed) SangamGoldChampagne.copy(alpha = 0.7f) else SangamMaroonPrimary,
                    border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("post_follow_btn_${post.id}")
                ) {
                    Text(
                        text = if (isFollowBusy) "..." else if (post.isFollowed) "फ़ॉलोइंग ✓" else "फॉलो",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = if (post.isFollowed) SangamMaroonDarkInk else Color.White
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
                    )
                }

                // Message button -> Samvad coming soon
                Surface(
                    onClick = onMessageClick,
                    shape = RoundedCornerShape(10.dp),
                    color = SangamGoldChampagne.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .testTag("post_message_btn_${post.id}")
                ) {
                    Text(
                        text = "संदेश",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = SangamMaroonDarkInk
                        ),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp)
                    )
                }

                // 3-dot Menu
                Box {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { menuExpanded = true }
                            .testTag("post_more_menu_btn_${post.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SangamCreamBg)
                                .border(1.dp, SangamGold.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "पोस्ट विकल्प",
                                tint = SangamMaroonPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(SangamCreamCard)
                    ) {
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(
                                        id = if (post.viewerLiked) R.drawable.ic_sangam_like_filled else R.drawable.ic_sangam_like_outline
                                    ),
                                    contentDescription = null,
                                    tint = if (post.viewerLiked) SangamBhagwaOrange else SangamMaroonDarkInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = { Text("लाइक", fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = SangamMaroonDarkInk) },
                            onClick = { menuExpanded = false; onLikeClick(post.id) }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(
                                        id = if (post.viewerNamaskar) R.drawable.ic_sangam_namaskar_filled else R.drawable.ic_sangam_namaskar_outline
                                    ),
                                    contentDescription = null,
                                    tint = if (post.viewerNamaskar) SangamBhagwaOrange else SangamMaroonDarkInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = { Text("नमस्कार", fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = SangamMaroonDarkInk) },
                            onClick = { menuExpanded = false; onNamaskarClick(post.id) }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.PersonOutline,
                                    contentDescription = null,
                                    tint = SangamMaroonDarkInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = { Text("प्रोफ़ाइल", fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = SangamMaroonDarkInk) },
                            onClick = {
                                menuExpanded = false
                                if (onProfileClick != null && post.owner.username.isNotBlank()) {
                                    onProfileClick(post.owner.username, post.owner)
                                } else {
                                    onProfileRestrictedClick()
                                }
                            }
                        )
                        DropdownMenuItem(
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(
                                        id = if (isShared) R.drawable.ic_sangam_share_filled else R.drawable.ic_sangam_share_outline
                                    ),
                                    contentDescription = null,
                                    tint = if (isShared) SangamBhagwaOrange else SangamMaroonDarkInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            text = { Text("शेयर", fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = SangamMaroonDarkInk) },
                            onClick = { menuExpanded = false; onShareClick(post) }
                        )
                    }
                }
            }

            HorizontalDivider(color = SangamGold.copy(alpha = 0.3f))

            // 2) Title & Expandable Caption
            if (post.title.isNotBlank() || post.caption.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    if (post.title.isNotBlank()) {
                        Text(
                            text = post.title,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                lineHeight = 22.sp,
                                color = SangamMaroonDarkInk
                            )
                        )
                        if (post.caption.isNotBlank()) {
                            Spacer(modifier = Modifier.height(5.dp))
                        }
                    }
                    if (post.caption.isNotBlank()) {
                        Text(
                            text = post.caption,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = SangamInkBody.copy(alpha = 0.88f)
                            ),
                            maxLines = if (captionExpanded) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { result ->
                                if (!captionExpanded && result.hasVisualOverflow) {
                                    hasCaptionOverflow = true
                                }
                            }
                        )
                        if (hasCaptionOverflow) {
                            Text(
                                text = if (captionExpanded) "कम देखें" else "और देखें",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = SangamBhagwaOrange,
                                    textDecoration = TextDecoration.Underline
                                ),
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .clickable { captionExpanded = !captionExpanded }
                            )
                        }
                    }
                }
            }

            // 3) Single or Multi-media Carousel
            if (post.media.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    if (post.media.size == 1) {
                        val m0 = post.media.first()
                        PostMediaTile(
                            media = m0,
                            coverFallback = post.primaryCoverOrThumb,
                            contentDescription = post.title.ifBlank { post.owner.name },
                            onClick = { onMediaClick(post, m0, 0, 1) }
                        )
                    } else {
                        val pagerState = rememberPagerState(pageCount = { post.media.size })
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.dp, SangamGold.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("post_media_pager_${post.id}")
                            ) { idx ->
                                val item = post.media[idx]
                                PostMediaTile(
                                    media = item,
                                    coverFallback = post.primaryCoverOrThumb,
                                    contentDescription = "${post.title} · ${idx + 1}",
                                    onClick = { onMediaClick(post, item, idx, post.media.size) },
                                    fixedHeight = 320.dp
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = SangamMaroonDeep.copy(alpha = 0.86f),
                                border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .testTag("post_media_counter_${post.id}")
                            ) {
                                Text(
                                    text = "${pagerState.currentPage + 1} / ${post.media.size}",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = SangamGoldChampagne
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            // Instagram-style dot indicator row
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 10.dp)
                                    .background(Color.Black.copy(alpha = 0.36f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val visibleCount = post.media.size.coerceAtMost(10)
                                repeat(visibleCount) { dotIdx ->
                                    val isActive = dotIdx == pagerState.currentPage.coerceAtMost(visibleCount - 1)
                                    Box(
                                        modifier = Modifier
                                            .size(if (isActive) 7.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isActive) SangamGoldChampagne
                                                else Color.White.copy(alpha = 0.55f)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4) Link Preview Card if present
            if (post.linkUrl.isNotBlank()) {
                Surface(
                    onClick = { QrAndCardHelper.openExternalUrl(context, post.linkUrl) },
                    shape = RoundedCornerShape(14.dp),
                    color = SangamCreamBg,
                    border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SangamGoldChampagne.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = SangamMaroonPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = post.ogTitle.ifBlank { post.linkUrl },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = SangamMaroonDarkInk
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = post.ogDesc.ifBlank { post.linkUrl },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 11.sp,
                                    color = SangamMaroonPrimary.copy(alpha = 0.78f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = SangamGold.copy(alpha = 0.35f))

            // 5) 4-column Bottom Actions Bar (लाइक · नमस्कार · शेयर · सेव) with custom SVG outline/orange-filled icons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SangamCreamBg)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PostFooterReactionBtn(
                    outlineIconRes = R.drawable.ic_sangam_like_outline,
                    filledIconRes = R.drawable.ic_sangam_like_filled,
                    label = "लाइक",
                    count = if (post.hideLike) null else post.likes,
                    active = post.viewerLiked,
                    onClick = { onLikeClick(post.id) },
                    testTag = "post_like_btn_${post.id}",
                    modifier = Modifier.weight(1f)
                )
                PostFooterReactionBtn(
                    outlineIconRes = R.drawable.ic_sangam_namaskar_outline,
                    filledIconRes = R.drawable.ic_sangam_namaskar_filled,
                    label = "नमस्कार",
                    count = if (post.hideNamaskar) null else post.namaskars,
                    active = post.viewerNamaskar,
                    onClick = { onNamaskarClick(post.id) },
                    testTag = "post_namaskar_btn_${post.id}",
                    modifier = Modifier.weight(1.1f)
                )
                PostFooterReactionBtn(
                    outlineIconRes = R.drawable.ic_sangam_share_outline,
                    filledIconRes = R.drawable.ic_sangam_share_filled,
                    label = "शेयर",
                    count = post.shares,
                    active = isShared,
                    onClick = { onShareClick(post) },
                    testTag = "post_share_btn_${post.id}",
                    modifier = Modifier.weight(0.95f)
                )
                PostFooterReactionBtn(
                    outlineIconRes = R.drawable.ic_sangam_save_outline,
                    filledIconRes = R.drawable.ic_sangam_save_filled,
                    label = if (post.viewerSaved) "सेव्ड" else "सेव",
                    count = null,
                    active = post.viewerSaved,
                    onClick = { onSaveClick(post.id) },
                    testTag = "post_save_btn_${post.id}",
                    modifier = Modifier.weight(0.85f)
                )
            }
        }
    }
}

@Composable
private fun PostMediaTile(
    media: SangamMediaItem,
    coverFallback: String,
    contentDescription: String,
    onClick: () -> Unit,
    fixedHeight: androidx.compose.ui.unit.Dp? = null
) {
    val context = LocalContext.current
    val previewUrl = if (media.isVideo) {
        media.resolvedThumbUrl.ifBlank { coverFallback }
    } else {
        media.resolvedMediaUrl.ifBlank { coverFallback }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (fixedHeight != null) Modifier.height(fixedHeight)
                else Modifier.heightIn(min = 210.dp, max = 380.dp)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(SangamMaroonPrimary.copy(alpha = 0.14f))
            .border(1.dp, SangamGold.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (previewUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(previewUrl)
                    .crossfade(true)
                    .build(),
                imageLoader = SanatanamNetworkClient.imageLoader(context),
                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (media.isVideo) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f))
                        )
                    )
            )
            Surface(
                shape = CircleShape,
                color = SangamMaroonDeep.copy(alpha = 0.85f),
                border = BorderStroke(1.5.dp, SangamGold),
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircleFilled,
                        contentDescription = "वीडियो चलाएं",
                        tint = SangamGoldChampagne,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PostFooterReactionBtn(
    @DrawableRes outlineIconRes: Int,
    @DrawableRes filledIconRes: Int,
    label: String,
    count: Int?,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val activeContentColor = SangamBhagwaOrange
    val inactiveContentColor = SangamMaroonDarkInk
    val contentTint = if (active) activeContentColor else inactiveContentColor

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (active) SangamBhagwaOrange.copy(alpha = 0.13f) else Color.Transparent,
        border = if (active) BorderStroke(1.dp, SangamBhagwaOrange.copy(alpha = 0.55f)) else null,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                painter = painterResource(id = if (active) filledIconRes else outlineIconRes),
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = contentTint
                ),
                maxLines = 1
            )
            if (count != null) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = count.toString(),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        color = if (active) activeContentColor else SangamMaroonPrimary.copy(alpha = 0.8f)
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
