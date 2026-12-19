package com.example.ui.granthalay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.ads.AdController
import com.example.ads.AdMobBanner
import com.example.ads.AdPlacement
import com.example.ads.NativeAdStyle
import com.example.ads.SanatanamNativeAd
import com.example.data.GranthalayAuthorBlock
import com.example.data.GranthalayBook
import com.example.data.GranthalayCategoryBlock
import com.example.data.GranthalayDeity
import com.example.data.GranthalayHomeData
import com.example.data.GranthalayPreviewTarget
import com.example.data.GranthalaySlideshow
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GranthalayHomeScreen(
    homeData: GranthalayHomeData,
    isLoading: Boolean,
    errorMessage: String?,
    scrollToDeitiesTick: Int,
    onRefresh: () -> Unit,
    onOpenEBooks: () -> Unit,
    onOpenAudioBooks: () -> Unit,
    onOpenVideoBooks: () -> Unit,
    onOpenAllBooks: (String) -> Unit,
    onOpenMyBooks: (String) -> Unit,
    onOpenCategory: (GranthalayCategoryBlock) -> Unit,
    onOpenBook: (GranthalayBook) -> Unit,
    onOpenLink: (url: String, title: String, cover: String) -> Unit,
    onOpenProfilePreview: (GranthalayPreviewTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val deitiesScrollIndex = if (homeData.slideshow.slides.isNotEmpty()) 3 else 2

    LaunchedEffect(scrollToDeitiesTick) {
        if (scrollToDeitiesTick > 0 && (homeData.maleDeities.isNotEmpty() || homeData.femaleDeities.isNotEmpty())) {
            listState.animateScrollToItem(deitiesScrollIndex.coerceAtMost(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GlCreamBg)
            .testTag("granthalay_home_screen")
    ) {
        if (isLoading && !homeData.hasAnyContent()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(color = GlMaroonDeep)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "श्री सनातनम् ग्रंथालय लोड हो रहा है...",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontSize = 16.sp,
                        color = GlInkDark
                    )
                )
            }
        } else if (!homeData.hasAnyContent() && errorMessage != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(28.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = GlMaroonDeep,
                    modifier = Modifier.size(52.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = errorMessage,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = GlInkDark
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onRefresh,
                    colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                    shape = RoundedCornerShape(50)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("पुनः प्रयास करें", color = GlGoldLight)
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                // Optional refresh progress strip
                if (isLoading) {
                    item(key = "loading_strip") {
                        LinearProgressIndicator(
                            color = GlMaroonDeep,
                            trackColor = GlGold.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )
                    }
                }

                // 1) Auto-playing Slideshow matching render_slideshow.php
                if (homeData.slideshow.slides.isNotEmpty()) {
                    item(key = "slideshow_banner") {
                        GranthalaySlideshowBanner(
                            slideshow = homeData.slideshow,
                            onSlideClick = { slide ->
                                if (slide.linkUrl.isNotBlank()) {
                                    onOpenLink(slide.linkUrl, slide.caption, slide.imageUrl)
                                }
                            },
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }

                // 2) 3 Format Buttons: E-Books | Audio Books | Video Books
                item(key = "format_buttons") {
                    GranthalayFormatButtonsRow(
                        onOpenEBooks = onOpenEBooks,
                        onOpenAudioBooks = onOpenAudioBooks,
                        onOpenVideoBooks = onOpenVideoBooks,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                }

                // 3) Featured Books (Horizontal Scroll + सभी देखें →)
                if (homeData.featuredBooks.isNotEmpty()) {
                    item(key = "featured_books") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlSectionHeader(
                                title = "⭐ Featured Books",
                                actionLabel = "सभी देखें →",
                                onActionClick = { onOpenAllBooks(homeData.featuredSeeAllUrl) }
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(homeData.featuredBooks, key = { it.bookUrl }) { book ->
                                    GlFeaturedBookCard(
                                        book = book,
                                        onClick = { onOpenBook(book) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 4) Male Deities (Horizontal Scroll + All Deities →)
                if (homeData.maleDeities.isNotEmpty()) {
                    item(key = "male_deities") {
                        DeityHorizontalSection(
                            title = "🔱 Male Deities",
                            actionLabel = "All Deities →",
                            deities = homeData.maleDeities,
                            onSeeAll = {
                                onOpenProfilePreview(
                                    GranthalayPreviewTarget(
                                        name = "प्रमुख देव (Male Deities)",
                                        roleOrType = "देव संगम सूची",
                                        photoUrl = homeData.maleDeities.firstOrNull()?.photoUrl.orEmpty(),
                                        profileUrl = homeData.maleDeitiesSeeAllUrl.ifBlank { PortalUrls.SANGAM }
                                    )
                                )
                            },
                            onDeityClick = { deity ->
                                onOpenProfilePreview(
                                    GranthalayPreviewTarget(
                                        name = deity.name,
                                        roleOrType = "देव संगम प्रोफ़ाइल",
                                        photoUrl = deity.photoUrl,
                                        profileUrl = deity.profileUrl
                                    )
                                )
                            }
                        )
                    }
                }

                // 5) Female Deities (Horizontal Scroll + All Deities →)
                if (homeData.femaleDeities.isNotEmpty()) {
                    item(key = "female_deities") {
                        DeityHorizontalSection(
                            title = "🪷 Female Deities",
                            actionLabel = "All Deities →",
                            deities = homeData.femaleDeities,
                            onSeeAll = {
                                onOpenProfilePreview(
                                    GranthalayPreviewTarget(
                                        name = "प्रमुख देवी (Female Deities)",
                                        roleOrType = "देवी संगम सूची",
                                        photoUrl = homeData.femaleDeities.firstOrNull()?.photoUrl.orEmpty(),
                                        profileUrl = homeData.femaleDeitiesSeeAllUrl.ifBlank { PortalUrls.SANGAM }
                                    )
                                )
                            },
                            onDeityClick = { deity ->
                                onOpenProfilePreview(
                                    GranthalayPreviewTarget(
                                        name = deity.name,
                                        roleOrType = "देवी संगम प्रोफ़ाइल",
                                        photoUrl = deity.photoUrl,
                                        profileUrl = deity.profileUrl
                                    )
                                )
                            }
                        )
                    }
                }

                // 6) Following Authors' Books (4-column compact grid)
                if (homeData.followingBooks.isNotEmpty()) {
                    item(key = "following_books") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlSectionHeader(
                                title = "📌 जिन लेखकों को आप फ़ॉलो करते हैं उनकी पुस्तकें",
                                actionLabel = null,
                                onActionClick = {}
                            )
                            GlCompact4BookGrid(
                                books = homeData.followingBooks,
                                onBookClick = onOpenBook,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }

                // 7) Your Books (खरीदी गई पुस्तकें — 4-column compact grid)
                if (homeData.yourBooks.isNotEmpty()) {
                    item(key = "your_books") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlSectionHeader(
                                title = "🛒 Your Books (खरीदी गई पुस्तकें)",
                                actionLabel = "सभी देखें →",
                                onActionClick = { onOpenMyBooks(homeData.yourBooksSeeAllUrl) }
                            )
                            GlCompact4BookGrid(
                                books = homeData.yourBooks,
                                onBookClick = onOpenBook,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }

                // Single restrained Native Advanced Ad between Granthalay home content sections (max 1)
                if (homeData.featuredBooks.isNotEmpty() &&
                    (homeData.authorBlocks.isNotEmpty() || homeData.categoryBlocks.isNotEmpty()) &&
                    AdController.isPlacementAllowed(
                        placement = AdPlacement.GRANTHALAY_HOME,
                        hasContent = homeData.hasAnyContent(),
                        isLoading = isLoading,
                        isError = errorMessage != null && !homeData.hasAnyContent()
                    )
                ) {
                    item(key = "granthalay_home_native_ad") {
                        SanatanamNativeAd(
                            placement = AdPlacement.GRANTHALAY_HOME,
                            slotKey = AdController.slotKey(
                                placement = AdPlacement.GRANTHALAY_HOME,
                                itemIndexZeroBased = 0,
                                scopeId = "main"
                            ),
                            style = NativeAdStyle.LISTING_COMPACT,
                            hasContent = homeData.hasAnyContent(),
                            isLoadingContent = isLoading,
                            isErrorContent = errorMessage != null && !homeData.hasAnyContent(),
                            testTag = "granthalay_home_native_ad",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 2.dp)
                        )
                    }
                }

                // 8) Authors & Their Suggested Books
                if (homeData.authorBlocks.isNotEmpty()) {
                    item(key = "authors_header") {
                        GlSectionHeader(
                            title = "✍️ लेखक एवं उनकी पुस्तकें",
                            actionLabel = null,
                            onActionClick = {}
                        )
                    }
                    items(homeData.authorBlocks, key = { it.name + "_" + it.profileUrl }) { author ->
                        AuthorSuggestedBooksCard(
                            author = author,
                            onViewProfileClick = {
                                onOpenProfilePreview(
                                    GranthalayPreviewTarget(
                                        name = author.name,
                                        roleOrType = author.role.ifBlank { "लेखक संगम प्रोफ़ाइल" },
                                        photoUrl = author.photoUrl,
                                        profileUrl = author.profileUrl.ifBlank { PortalUrls.SANGAM }
                                    )
                                )
                            },
                            onBookClick = onOpenBook,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }

                // 9) Category Horizontal Carousels (📂 Category + सभी →)
                items(homeData.categoryBlocks, key = { it.title + "_" + it.categoryUrl }) { cat ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlSectionHeader(
                            title = "📂 ${cat.title}",
                            actionLabel = if (cat.categoryUrl.isNotBlank()) "सभी →" else null,
                            onActionClick = { onOpenCategory(cat) }
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(cat.books, key = { cat.title + "_" + it.bookUrl }) { book ->
                                GlFeaturedBookCard(
                                    book = book,
                                    onClick = { onOpenBook(book) }
                                )
                            }
                        }
                    }
                }

                // Refresh footer pill
                item(key = "refresh_footer") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedButton(
                            onClick = onRefresh,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, GlGold)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = GlMaroonDeep,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "ग्रंथालय रीफ़्रेश करें",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = GlMaroonDeep
                                )
                            )
                        }
                    }
                }
            }
                AdMobBanner(
                    backgroundColor = GlCreamBg,
                    dividerColor = GlGold.copy(alpha = 0.35f),
                    testTag = "granthalay_home_ad_banner"
                )
            }
        }
    }
}

@Composable
private fun GranthalaySlideshowBanner(
    slideshow: GranthalaySlideshow,
    onSlideClick: (com.example.data.GranthalaySlide) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val slides = slideshow.slides
    if (slides.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(slides.size, slideshow.autoplayMs) {
        if (slides.size > 1) {
            while (true) {
                delay(slideshow.autoplayMs)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % slides.size
                    pagerState.animateScrollToPage(next)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, GlGoldBrush, RoundedCornerShape(18.dp))
            .background(GlMaroonDark)
            .testTag("granthalay_slideshow")
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(slideshow.aspectRatio)
        ) { page ->
            val slide = slides[page]
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = slide.linkUrl.isNotBlank()) { onSlideClick(slide) }
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(slide.imageUrl)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(true)
                        .build(),
                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                    contentDescription = slide.caption.ifBlank { "ग्रंथालय बैनर" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (slide.caption.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f))
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = slide.caption,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp,
                                color = GlGoldLight
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Pagination dots
        if (slides.size > 1) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(slides.size) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .size(width = if (selected) 16.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(if (selected) GlGoldBright else Color.White.copy(alpha = 0.55f))
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun GranthalayFormatButtonsRow(
    onOpenEBooks: () -> Unit,
    onOpenAudioBooks: () -> Unit,
    onOpenVideoBooks: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("granthalay_format_buttons"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FormatQuickButton(
            label = "E-Books",
            icon = Icons.AutoMirrored.Rounded.MenuBook,
            colors = listOf(Color(0xFF7B160E), Color(0xFFB33A09)),
            onClick = onOpenEBooks,
            testTag = "gl_format_ebooks",
            modifier = Modifier.weight(1f)
        )
        FormatQuickButton(
            label = "Audio Books",
            icon = Icons.Rounded.Headphones,
            colors = listOf(Color(0xFF5A164E), Color(0xFF8C246C)),
            onClick = onOpenAudioBooks,
            testTag = "gl_format_abooks",
            modifier = Modifier.weight(1f)
        )
        FormatQuickButton(
            label = "Video Books",
            icon = Icons.Rounded.Movie,
            colors = listOf(Color(0xFF1E3F66), Color(0xFF2E6B8A)),
            onClick = onOpenVideoBooks,
            testTag = "gl_format_vbooks",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun FormatQuickButton(
    label: String,
    icon: ImageVector,
    colors: List<Color>,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, GlGoldBrush),
        shadowElevation = 5.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(colors))
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = GlGoldLight,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = Color.White
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun GlSectionHeader(
    title: String,
    actionLabel: String?,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = GlInkDark
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!actionLabel.isNullOrBlank()) {
            Surface(
                onClick = onActionClick,
                shape = RoundedCornerShape(50),
                color = GlCardWarmTint,
                border = BorderStroke(1.dp, GlGold),
                modifier = Modifier.defaultMinSize(minHeight = 36.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = actionLabel,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = GlMaroonDeep
                        )
                    )
                }
            }
        }
    }
}

@Composable
internal fun GlFeaturedBookCard(
    book: GranthalayBook,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = GlCardWhite,
        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.55f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .width(136.dp)
            .testTag("gl_featured_book_${book.title.take(16)}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(178.dp)
                    .background(GlCardWarmTint)
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(book.coverUrl.ifBlank { PortalUrls.FALLBACK_LOGO })
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(true)
                        .build(),
                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                    contentDescription = book.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (book.priceText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (book.isFree) GlFreeGreen else GlMaroonDeep,
                        border = BorderStroke(0.8.dp, GlGoldLight),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                    ) {
                        Text(
                            text = book.priceText,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = Color.White
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 8.dp)
            ) {
                Text(
                    text = book.title,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        lineHeight = 16.sp,
                        color = GlInkDark
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 2
                )
            }
        }
    }
}

@Composable
private fun DeityHorizontalSection(
    title: String,
    actionLabel: String,
    deities: List<GranthalayDeity>,
    onSeeAll: () -> Unit,
    onDeityClick: (GranthalayDeity) -> Unit
) {
    val context = LocalContext.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        GlSectionHeader(
            title = title,
            actionLabel = actionLabel,
            onActionClick = onSeeAll
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(deities, key = { it.name + "_" + it.profileUrl }) { deity ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(82.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onDeityClick(deity) }
                        .padding(vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .shadow(5.dp, CircleShape)
                            .clip(CircleShape)
                            .background(GlGoldBrush)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(GlCardWarmTint)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(deity.photoUrl.ifBlank { PortalUrls.FALLBACK_LOGO })
                                .crossfade(true)
                                .build(),
                            imageLoader = SanatanamNetworkClient.imageLoader(context),
                            error = painterResource(id = R.drawable.shri_sanatanam_logo),
                            contentDescription = deity.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = deity.name,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = GlInkDark
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun GlCompact4BookGrid(
    books: List<GranthalayBook>,
    onBookClick: (GranthalayBook) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rows = books.chunked(4)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { rowBooks ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowBooks.forEach { book ->
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(GlCardWhite)
                            .border(0.8.dp, GlGold.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .clickable { onBookClick(book) }
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(book.coverUrl.ifBlank { PortalUrls.FALLBACK_LOGO })
                                .crossfade(true)
                                .build(),
                            imageLoader = SanatanamNetworkClient.imageLoader(context),
                            error = painterResource(id = R.drawable.shri_sanatanam_logo),
                            contentDescription = book.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                                .background(GlCardWarmTint)
                        )
                        Text(
                            text = book.title,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp,
                                lineHeight = 13.5.sp,
                                color = GlInkDark
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp)
                        )
                    }
                }
                repeat(4 - rowBooks.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AuthorSuggestedBooksCard(
    author: GranthalayAuthorBlock,
    onViewProfileClick: () -> Unit,
    onBookClick: (GranthalayBook) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlCardWhite,
        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.55f)),
        shadowElevation = 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(author.photoUrl.ifBlank { PortalUrls.FALLBACK_LOGO })
                            .crossfade(true)
                            .build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = author.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, GlGoldBrush, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = author.name,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = GlInkDark
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (author.role.isNotBlank()) {
                            Text(
                                text = author.role,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 11.5.sp,
                                    color = GlInkMuted
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onViewProfileClick,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, GlMaroonDeep),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                ) {
                    Text(
                        text = "View",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = GlMaroonDeep
                        )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = GlMaroonDeep,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            if (author.books.isNotEmpty()) {
                GlCompact4BookGrid(
                    books = author.books,
                    onBookClick = onBookClick
                )
            }
        }
    }
}
