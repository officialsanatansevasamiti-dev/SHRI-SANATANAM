package com.example.ui.astrology

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.PoppinsFontFamily

enum class AstroTab {
    DASHBOARD,
    SAMVAD,
    HISTORY,
    MY_KUNDALI
}

private val AstroFooterBgBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF6B140C), Color(0xFF420A06), Color(0xFF2B0604))
)

private val AstroFooterGoldBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFFE69A), Color(0xFFC8962E), Color(0xFFFFB02E))
)

@Composable
internal fun VedicAstrologyFooterBar(
    isHi: Boolean,
    selectedTab: AstroTab,
    onSelectTab: (AstroTab) -> Unit,
    onOpenAppHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("astro_footer_bar"),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Main royal maroon & gold footer bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                .background(AstroFooterBgBrush)
        ) {
            // Top shimmering gold rim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(AstroFooterGoldBrush)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp)
                    .defaultMinSize(minHeight = 62.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AstroFooterTabItem(
                    label = if (isHi) "होम" else "Home",
                    icon = if (selectedTab == AstroTab.DASHBOARD) Icons.Rounded.Home else Icons.Outlined.Home,
                    selected = selectedTab == AstroTab.DASHBOARD,
                    onClick = { onSelectTab(AstroTab.DASHBOARD) },
                    testTag = "astro_footer_home",
                    modifier = Modifier.weight(1f)
                )

                AstroFooterTabItem(
                    label = if (isHi) "ज्योतिषीय\nसंवाद" else "Astro\nSamvad",
                    icon = if (selectedTab == AstroTab.SAMVAD) Icons.Rounded.Forum else Icons.Outlined.Forum,
                    selected = selectedTab == AstroTab.SAMVAD,
                    onClick = { onSelectTab(AstroTab.SAMVAD) },
                    testTag = "astro_footer_samvad",
                    modifier = Modifier.weight(1f)
                )

                // Spacer reserving room for the raised center Shri Sanatanam logo
                Box(
                    modifier = Modifier
                        .width(74.dp)
                        .height(54.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = if (isHi) "ऐप होम" else "App Home",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            color = Color(0xFFFFE69A)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                AstroFooterTabItem(
                    label = if (isHi) "इतिहास" else "History",
                    icon = if (selectedTab == AstroTab.HISTORY) Icons.Rounded.History else Icons.Outlined.History,
                    selected = selectedTab == AstroTab.HISTORY,
                    onClick = { onSelectTab(AstroTab.HISTORY) },
                    testTag = "astro_footer_history",
                    modifier = Modifier.weight(1f)
                )

                AstroFooterTabItem(
                    label = if (isHi) "आपकी\nकुंडली" else "Your\nKundali",
                    icon = if (selectedTab == AstroTab.MY_KUNDALI) Icons.Rounded.GridView else Icons.Outlined.GridView,
                    selected = selectedTab == AstroTab.MY_KUNDALI,
                    onClick = { onSelectTab(AstroTab.MY_KUNDALI) },
                    testTag = "astro_footer_kundali",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Raised Center Shri Sanatanam Official Logo -> Main App Home Page
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .navigationBarsPadding()
                .offset(y = (-24).dp)
                .size(66.dp)
                .shadow(14.dp, CircleShape, ambientColor = Color(0xFFFFB02E), spotColor = Color(0xFFFF7A12))
                .clip(CircleShape)
                .background(AstroFooterGoldBrush)
                .padding(3.dp)
                .clip(CircleShape)
                .background(Color(0xFF4B0B06))
                .border(1.5.dp, Color(0xFFFFE8A6).copy(alpha = 0.7f), CircleShape)
                .clickable(onClick = onOpenAppHome)
                .testTag("astro_footer_sanatanam_logo"),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(PortalUrls.OFFICIAL_LOGO)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(false)
                    .build(),
                imageLoader = SanatanamNetworkClient.imageLoader(context),
                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                contentDescription = if (isHi) "श्री सनातनम् ऐप होम पेज" else "Shri Sanatanam App Home",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
private fun AstroFooterTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val tint by animateColorAsState(
        targetValue = if (selected) Color(0xFFFFDE7D) else Color(0xFFFFF1DC).copy(alpha = 0.72f),
        animationSpec = tween(180),
        label = "footer_tint"
    )

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(if (selected) 26.dp else 0.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(50))
                .background(AstroFooterGoldBrush)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) Color(0x3DFFB02E) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.replace("\n", " "),
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                fontSize = 8.8.sp,
                lineHeight = 10.5.sp,
                color = tint
            ),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
