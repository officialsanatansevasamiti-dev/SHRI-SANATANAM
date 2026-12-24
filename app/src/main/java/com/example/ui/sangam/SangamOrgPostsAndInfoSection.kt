package com.example.ui.sangam

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartDisplay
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamOrgInfoBlock
import com.example.data.SangamOrgPostsSubTab
import com.example.data.SangamOrgProfileData
import com.example.data.SangamUserPostTile
import com.example.data.formatSangamCount
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily

// Shared premium saffron-white-gold palette matching sangthan.php
internal val OrgBhagwa = Color(0xFFC9460C)
internal val OrgBhagwaDeep = Color(0xFF8A2B06)
internal val OrgSaffron = Color(0xFFF2790F)
internal val OrgGold = Color(0xFFC99A3B)
internal val OrgCreamBg = Color(0xFFF6F1EA)
internal val OrgTextTileBg = Color(0xFFFFF6EC)
internal val OrgInk = Color(0xFF2D160A)
internal val OrgMuted = Color(0xFF7B5744)
internal val OrgLine = Color(0xFFEADBC8)

@Composable
internal fun SangamOrgPostsTabContent(
    org: SangamOrgProfileData,
    isHi: Boolean,
    onOpenPost: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember(org.username) { mutableStateOf(SangamOrgPostsSubTab.POSTS) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("org_posts_tab_content"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sub-toggle: Posts | Drishyam (Strictly NO Live tab!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFF3E8DA))
                .border(1.dp, OrgLine, RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OrgSubTogglePill(
                label = if (isHi) "पोस्ट (${org.recentPosts.size})" else "Posts (${org.recentPosts.size})",
                icon = Icons.Rounded.GridView,
                selected = subTab == SangamOrgPostsSubTab.POSTS,
                onClick = { subTab = SangamOrgPostsSubTab.POSTS },
                testTag = "org_subtab_posts",
                modifier = Modifier.weight(1f)
            )
            OrgSubTogglePill(
                label = if (isHi) "दृश्यम (${org.drishyaPosts.size})" else "Drishyam (${org.drishyaPosts.size})",
                icon = Icons.Rounded.SmartDisplay,
                selected = subTab == SangamOrgPostsSubTab.DRISHYAM,
                onClick = { subTab = SangamOrgPostsSubTab.DRISHYAM },
                testTag = "org_subtab_drishyam",
                modifier = Modifier.weight(1f)
            )
        }

        val items = if (subTab == SangamOrgPostsSubTab.POSTS) org.recentPosts else org.drishyaPosts
        val isReel = subTab == SangamOrgPostsSubTab.DRISHYAM

        if (items.isEmpty()) {
            OrgEmptyStateCard(
                emoji = if (isReel) "🎬" else "🕉️",
                title = if (isReel) {
                    if (isHi) "अभी कोई दृश्यम उपलब्ध नहीं है" else "No Drishyam yet"
                } else {
                    if (isHi) "अभी कोई पोस्ट प्रकाशित नहीं है" else "No posts yet"
                },
                subtitle = if (isHi) {
                    "इस संगठन द्वारा नई गतिविधियाँ शीघ्र ही साझा की जाएँगी।"
                } else {
                    "New updates from this organisation will appear here."
                },
                testTag = if (isReel) "org_reels_empty" else "org_posts_empty"
            )
        } else {
            val rows = remember(items) { items.chunked(3) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rowItems.forEach { tile ->
                            OrgPostGridTile(
                                tile = tile,
                                aspectRatio = if (isReel) 9f / 16f else 4f / 5f,
                                showViews = isReel && tile.viewsCount > 0,
                                onClick = { onOpenPost(tile.permalink) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OrgSubTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) OrgBhagwa else Color.Transparent,
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) Color.White else OrgBhagwaDeep,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = if (selected) Color.White else OrgBhagwaDeep
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OrgPostGridTile(
    tile: SangamUserPostTile,
    aspectRatio: Float,
    showViews: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(8.dp))
            .background(OrgTextTileBg)
            .border(0.6.dp, OrgLine, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("org_post_tile_${tile.id}")
    ) {
        if (tile.coverUrl.isNotBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(tile.coverUrl)
                    .crossfade(true)
                    .build(),
                imageLoader = SanatanamNetworkClient.imageLoader(context),
                contentDescription = tile.caption.ifBlank { "Organisation Post" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (tile.isVideo || showViews) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Transparent, Color(0xAA1F0B04))
                            )
                        )
                )
            }
        } else {
            // Exact #fff6ec text-only tile styled with Tiro Devanagari Hindi
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFFFFFBF4), OrgTextTileBg))
                    )
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tile.caption.ifBlank { "ॐ" },
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = OrgBhagwaDeep
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 5,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (tile.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(22.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x992D160A)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Video",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        if (showViews) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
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

@Composable
internal fun SangamOrgDetailedInfoSection(
    org: SangamOrgProfileData,
    isHiDefault: Boolean,
    onImageClick: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!org.hasDetailedInfo) return

    var showHindi by remember(org.username, isHiDefault) {
        mutableStateOf(if (org.infoBlocksHi.isNotEmpty() && isHiDefault) true else org.infoBlocksHi.isNotEmpty())
    }
    val blocks = if (showHindi && org.infoBlocksHi.isNotEmpty()) {
        org.infoBlocksHi
    } else if (!showHindi && org.infoBlocksEn.isNotEmpty()) {
        org.infoBlocksEn
    } else {
        org.infoBlocksHi.ifEmpty { org.infoBlocksEn }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("org_detailed_info_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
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
                        .size(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.linearGradient(listOf(OrgSaffron, OrgBhagwa))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = if (showHindi) "संगठन की विस्तृत जानकारी" else "Detailed Information",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = OrgBhagwaDeep
                    )
                )
            }

            if (org.infoBlocksHi.isNotEmpty() && org.infoBlocksEn.isNotEmpty()) {
                Surface(
                    onClick = { showHindi = !showHindi },
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(1.dp, OrgGold),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (showHindi) "English" else "हिंदी",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = OrgBhagwaDeep
                            )
                        )
                    }
                }
            }
        }

        blocks.forEachIndexed { idx, block ->
            OrgDetailedInfoBlockCard(
                block = block,
                index = idx,
                onImageClick = onImageClick
            )
        }
    }
}

@Composable
private fun OrgDetailedInfoBlockCard(
    block: SangamOrgInfoBlock,
    index: Int,
    onImageClick: (String, String) -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, OrgLine),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("org_info_block_$index")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (block.title.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(OrgSaffron)
                    )
                    Text(
                        text = block.title,
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = OrgBhagwaDeep
                        )
                    )
                }
            }
            if (block.body.isNotBlank()) {
                Text(
                    text = block.body,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 21.sp,
                        color = OrgInk.copy(alpha = 0.9f)
                    )
                )
            }
            if (block.imageUrls.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    block.imageUrls.chunked(2).forEach { rowImgs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowImgs.forEach { imgUrl ->
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(imgUrl)
                                        .crossfade(true)
                                        .build(),
                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                    contentDescription = block.title.ifBlank { "Organisation Info Image" },
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(16f / 10f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, OrgLine, RoundedCornerShape(10.dp))
                                        .clickable { onImageClick(imgUrl, block.title) }
                                )
                            }
                            if (rowImgs.size == 1 && block.imageUrls.size > 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OrgEmptyStateCard(
    emoji: String,
    title: String,
    subtitle: String,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, OrgLine),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(text = emoji, fontSize = 32.sp)
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = OrgBhagwaDeep
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 12.5.sp,
                    color = OrgMuted
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}
