package com.example.ui.granthalay

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.GranthalayBook
import com.example.data.GranthalayBookDetail
import com.example.data.GranthalayBookGridResult
import com.example.data.GranthalayCollectionKind
import com.example.data.GranthalayHistoryEntry
import com.example.data.GranthalayPreviewTarget
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper

@Composable
fun GranthalayPortalScreen(
    onOpenSanatanamPortal: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GranthalayViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    BackHandler {
        val popped = viewModel.navigateBack()
        if (!popped) {
            onOpenSanatanamPortal()
        }
    }

    val openExternal: (String) -> Unit = { url ->
        QrAndCardHelper.openExternalUrl(context, url)
    }

    GranthalayShell(
        activeTab = uiState.activeNavTab,
        searchQuery = uiState.searchQuery,
        canNavigateBackInsideGranthalay = uiState.backStack.size > 1,
        previewTarget = uiState.previewTarget,
        onSearchQueryChange = { viewModel.updateSearchQuery(it) },
        onSearchSubmit = { query -> viewModel.executeSearch(query) },
        onSearchBarClick = {
            if (uiState.currentDestination !is GranthalayDestination.Search) {
                viewModel.openSearch(uiState.searchQuery)
            }
        },
        onTabSelected = { tab -> viewModel.switchFooterTab(tab) },
        onBackInsideGranthalay = {
            if (!viewModel.navigateBack()) onOpenSanatanamPortal()
        },
        onOpenSanatanamPortal = onOpenSanatanamPortal,
        onOpenCollection = { kind, title, url ->
            viewModel.openCollection(kind, title, url)
        },
        onOpenAbout = { viewModel.navigateTo(GranthalayDestination.About) },
        onOpenDeities = { viewModel.openDeitiesFromMenu() },
        onOpenExternalPortal = openExternal,
        onDismissPreview = { viewModel.dismissProfilePreview() },
        modifier = modifier
    ) {
        AnimatedContent(
            targetState = uiState.currentDestination,
            transitionSpec = {
                fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(120))
            },
            label = "granthalay_sub_screen",
            modifier = Modifier.fillMaxSize()
        ) { destination ->
            when (destination) {
                is GranthalayDestination.Home -> {
                    GranthalayHomeScreen(
                        homeData = uiState.homeData,
                        isLoading = uiState.isHomeLoading,
                        errorMessage = uiState.homeError,
                        scrollToDeitiesTick = uiState.scrollToDeitiesTick,
                        onRefresh = { viewModel.loadHome(forceRefresh = true) },
                        onOpenEBooks = {
                            viewModel.openCollection(
                                kind = GranthalayCollectionKind.EBOOKS,
                                title = GranthalayCollectionKind.EBOOKS.titleHi,
                                url = PortalUrls.GRANTHALAY_EBOOKS
                            )
                        },
                        onOpenAudioBooks = { openExternal(PortalUrls.SHRUTI_ABOOKS) },
                        onOpenVideoBooks = { openExternal(PortalUrls.DRISHYAM_VBOOKS) },
                        onOpenAllBooks = { seeAllUrl ->
                            viewModel.openCollection(
                                kind = GranthalayCollectionKind.ALL_BOOKS,
                                title = GranthalayCollectionKind.ALL_BOOKS.titleHi,
                                url = seeAllUrl.ifBlank { PortalUrls.GRANTHALAY_BOOKS }
                            )
                        },
                        onOpenMyBooks = { myBooksUrl ->
                            viewModel.openCollection(
                                kind = GranthalayCollectionKind.MY_BOOKS,
                                title = GranthalayCollectionKind.MY_BOOKS.titleHi,
                                url = myBooksUrl.ifBlank { PortalUrls.GRANTHALAY_MY_BOOKS }
                            )
                        },
                        onOpenCategory = { cat ->
                            viewModel.openCollection(
                                kind = GranthalayCollectionKind.CATEGORY,
                                title = cat.title,
                                url = cat.categoryUrl.ifBlank { PortalUrls.GRANTHALAY_BOOKS }
                            )
                        },
                        onOpenBook = { book ->
                            viewModel.openBookDetail(book.bookUrl, book.title, book.coverUrl)
                        },
                        onOpenLink = { url, title, cover ->
                            viewModel.handleGranthalayLink(
                                url = url,
                                fallbackTitle = title,
                                fallbackCover = cover,
                                onExternalPortalUrl = openExternal
                            )
                        },
                        onOpenProfilePreview = { target ->
                            viewModel.showProfilePreview(target)
                        }
                    )
                }

                is GranthalayDestination.Search -> {
                    GranthalaySearchScreen(
                        query = uiState.searchQuery,
                        result = uiState.searchResult,
                        isLoading = uiState.isSearchLoading,
                        errorMessage = uiState.searchError,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onSubmitSearch = { viewModel.executeSearch(it) },
                        onBookClick = { book ->
                            viewModel.openBookDetail(book.bookUrl, book.title, book.coverUrl)
                        }
                    )
                }

                is GranthalayDestination.Collection -> {
                    GranthalayCollectionScreen(
                        fallbackTitle = destination.title,
                        result = uiState.collectionResult,
                        isLoading = uiState.isCollectionLoading,
                        isLoadingMore = uiState.isLoadingMoreCollection,
                        errorMessage = uiState.collectionError,
                        onRefresh = { viewModel.refreshCurrent() },
                        onLoadMore = { viewModel.loadMoreCollection() },
                        onBookClick = { book ->
                            viewModel.openBookDetail(book.bookUrl, book.title, book.coverUrl)
                        }
                    )
                }

                is GranthalayDestination.History -> {
                    GranthalayHistoryScreen(
                        entries = uiState.historyEntries,
                        isLoading = uiState.isHistoryLoading,
                        errorMessage = uiState.historyError,
                        onRefresh = { viewModel.refreshCurrent() },
                        onEntryClick = { entry ->
                            viewModel.openBookDetail(entry.bookUrl, entry.title, entry.coverUrl)
                        }
                    )
                }

                is GranthalayDestination.BookDetail -> {
                    GranthalayBookDetailScreen(
                        detail = uiState.bookDetail,
                        fallbackTitle = destination.fallbackTitle,
                        isLoading = uiState.isBookDetailLoading,
                        errorMessage = uiState.bookDetailError,
                        onRefresh = { viewModel.refreshCurrent() },
                        onChapterOrReadClick = { targetUrl, title ->
                            viewModel.openBookDetail(targetUrl, title, uiState.bookDetail?.coverUrl.orEmpty())
                        },
                        onAuthorPreview = { name, profileUrl ->
                            viewModel.showProfilePreview(
                                GranthalayPreviewTarget(
                                    name = name,
                                    roleOrType = "लेखक संगम प्रोफ़ाइल",
                                    profileUrl = profileUrl
                                )
                            )
                        },
                        onOpenRelatedBook = { book ->
                            viewModel.openBookDetail(book.bookUrl, book.title, book.coverUrl)
                        },
                        onOpenPdfOrExternal = openExternal
                    )
                }

                is GranthalayDestination.About -> {
                    GranthalayAboutScreen(
                        aboutText = uiState.aboutText,
                        isLoading = uiState.isAboutLoading
                    )
                }
            }
        }
    }
}

@Composable
private fun GranthalaySearchScreen(
    query: String,
    result: GranthalayBookGridResult?,
    isLoading: Boolean,
    errorMessage: String?,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onBookClick: (GranthalayBook) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GlCreamBg)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("granthalay_search_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text("पुस्तक, ग्रंथ, लेखक या विषय लिखें...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = GlMaroonDeep) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { onSubmitSearch(query) },
                colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.height(52.dp)
            ) {
                Text("खोजें", color = GlGoldLight, fontWeight = FontWeight.Bold)
            }
        }

        // Quick search suggestion chips
        val suggestions = listOf("गीता", "रामायण", "वेद", "पुराण", "स्तोत्र", "उपनिषद")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            suggestions.take(4).forEach { chip ->
                Surface(
                    onClick = { onSubmitSearch(chip) },
                    shape = RoundedCornerShape(50),
                    color = GlCardWarmTint,
                    border = BorderStroke(1.dp, GlGold)
                ) {
                    Text(
                        text = chip,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = GlMaroonDeep
                        ),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GlMaroonDeep)
                    }
                }
                errorMessage != null -> {
                    GlErrorRetryBox(
                        message = errorMessage,
                        onRetry = { onSubmitSearch(query) }
                    )
                }
                result == null || result.books.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = GlGoldDeep,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (query.isBlank()) {
                                    "कोई भी ग्रंथ या लेखक खोजने के लिए ऊपर नाम लिखें।"
                                } else {
                                    "\"$query\" से संबंधित कोई पुस्तक नहीं मिली।"
                                },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 13.5.sp,
                                    color = GlInkMuted
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                else -> {
                    ResponsiveBookGrid(
                        title = result.title,
                        books = result.books,
                        hasMore = false,
                        isLoadingMore = false,
                        onLoadMore = {},
                        onBookClick = onBookClick
                    )
                }
            }
        }
    }
}

@Composable
private fun GranthalayCollectionScreen(
    fallbackTitle: String,
    result: GranthalayBookGridResult?,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onBookClick: (GranthalayBook) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GlCreamBg)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("granthalay_collection_screen")
    ) {
        when {
            isLoading && result == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GlMaroonDeep)
                }
            }
            errorMessage != null && result == null -> {
                GlErrorRetryBox(message = errorMessage, onRetry = onRefresh)
            }
            result == null || result.books.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                            contentDescription = null,
                            tint = GlGoldDeep,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${result?.title ?: fallbackTitle} में अभी कोई पुस्तक उपलब्ध नहीं है।",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 13.5.sp,
                                color = GlInkMuted
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(50)) {
                            Text("रीफ़्रेश करें", color = GlMaroonDeep)
                        }
                    }
                }
            }
            else -> {
                ResponsiveBookGrid(
                    title = result.title.ifBlank { fallbackTitle },
                    books = result.books,
                    hasMore = result.nextPageUrl.isNotBlank(),
                    isLoadingMore = isLoadingMore,
                    onLoadMore = onLoadMore,
                    onBookClick = onBookClick
                )
            }
        }
    }
}

@Composable
private fun ResponsiveBookGrid(
    title: String,
    books: List<GranthalayBook>,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    onBookClick: (GranthalayBook) -> Unit
) {
    val context = LocalContext.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 900.dp -> 5
            maxWidth >= 600.dp -> 4
            else -> 3
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(span = { GridItemSpan(columns) }) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.5.sp,
                        color = GlInkDark
                    ),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }

            items(books, key = { it.bookUrl }) { book ->
                Surface(
                    onClick = { onBookClick(book) },
                    shape = RoundedCornerShape(12.dp),
                    color = GlCardWhite,
                    border = BorderStroke(0.9.dp, GlGold.copy(alpha = 0.55f)),
                    shadowElevation = 3.dp
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.72f)
                                .background(GlCardWarmTint)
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
                                modifier = Modifier.fillMaxSize()
                            )
                            if (book.priceText.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (book.isFree) GlFreeGreen else GlMaroonDeep,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                ) {
                                    Text(
                                        text = book.priceText,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 9.sp,
                                            color = Color.White
                                        ),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = book.title,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                lineHeight = 14.5.sp,
                                color = GlInkDark
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            minLines = 2,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (hasMore) {
                item(span = { GridItemSpan(columns) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = onLoadMore,
                            enabled = !isLoadingMore,
                            colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                            shape = RoundedCornerShape(50)
                        ) {
                            if (isLoadingMore) {
                                CircularProgressIndicator(
                                    color = GlGoldLight,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text("और पुस्तकें लोड करें", color = GlGoldLight)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GranthalayHistoryScreen(
    entries: List<GranthalayHistoryEntry>,
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onEntryClick: (GranthalayHistoryEntry) -> Unit
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GlCreamBg)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("granthalay_history_screen")
    ) {
        when {
            isLoading && entries.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GlMaroonDeep)
                }
            }
            errorMessage != null && entries.isEmpty() -> {
                GlErrorRetryBox(message = errorMessage, onRetry = onRefresh)
            }
            entries.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = GlGoldDeep,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "आपने अभी तक ग्रंथालय में कोई पुस्तक नहीं पढ़ी है।",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 13.5.sp,
                                color = GlInkMuted
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Text(
                            text = "🕘 पठन इतिहास (Reading History)",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.5.sp,
                                color = GlInkDark
                            )
                        )
                    }
                    items(entries, key = { it.bookUrl }) { entry ->
                        Surface(
                            onClick = { onEntryClick(entry) },
                            shape = RoundedCornerShape(14.dp),
                            color = GlCardWhite,
                            border = BorderStroke(1.dp, GlGold.copy(alpha = 0.5f)),
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(entry.coverUrl.ifBlank { PortalUrls.FALLBACK_LOGO })
                                        .crossfade(true)
                                        .build(),
                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                    contentDescription = entry.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(width = 56.dp, height = 76.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(GlCardWarmTint)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = GlInkDark
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (entry.subtitle.isNotBlank()) {
                                        Text(
                                            text = entry.subtitle,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 12.sp,
                                                color = GlInkMuted
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (entry.lastReadAt.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = entry.lastReadAt,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 11.sp,
                                                color = GlMaroonDeep
                                            )
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "पढ़ें",
                                    tint = GlMaroonDeep
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GranthalayBookDetailScreen(
    detail: GranthalayBookDetail?,
    fallbackTitle: String,
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onChapterOrReadClick: (url: String, title: String) -> Unit,
    onAuthorPreview: (name: String, profileUrl: String) -> Unit,
    onOpenRelatedBook: (GranthalayBook) -> Unit,
    onOpenPdfOrExternal: (String) -> Unit
) {
    val context = LocalContext.current
    var readerFontSizeSp by remember { mutableIntStateOf(16) }
    var darkReaderMode by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (darkReaderMode && detail?.readerParagraphs?.isNotEmpty() == true) Color(0xFF1F1410) else GlCreamBg)
            .testTag("granthalay_book_detail_screen")
    ) {
        when {
            isLoading && detail == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = GlMaroonDeep)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = fallbackTitle.ifBlank { "पुस्तक लोड हो रही है..." },
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 13.5.sp,
                                color = GlInkDark
                            )
                        )
                    }
                }
            }
            errorMessage != null && detail == null -> {
                GlErrorRetryBox(message = errorMessage, onRetry = onRefresh)
            }
            detail != null -> {
                val textColor = if (darkReaderMode && detail.readerParagraphs.isNotEmpty()) GlGoldLight else GlInkDark
                val mutedColor = if (darkReaderMode && detail.readerParagraphs.isNotEmpty()) Color(0xFFD5BE98) else GlInkMuted

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Book Header Info
                    item(key = "header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(detail.coverUrl.ifBlank { PortalUrls.FALLBACK_LOGO })
                                    .crossfade(true)
                                    .build(),
                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                contentDescription = detail.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(width = 112.dp, height = 154.dp)
                                    .shadow(6.dp, RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.5.dp, GlGoldBrush, RoundedCornerShape(12.dp))
                                    .background(GlCardWarmTint)
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = detail.title,
                                    style = TextStyle(
                                        fontFamily = TiroDevanagariFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 19.sp,
                                        lineHeight = 25.sp,
                                        color = textColor
                                    )
                                )
                                if (detail.authorName.isNotBlank()) {
                                    Surface(
                                        onClick = { onAuthorPreview(detail.authorName, detail.authorProfileUrl) },
                                        shape = RoundedCornerShape(50),
                                        color = GlCardWarmTint,
                                        border = BorderStroke(1.dp, GlGold)
                                    ) {
                                        Text(
                                            text = "✍️ ${detail.authorName}",
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.5.sp,
                                                color = GlMaroonDeep
                                            ),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (detail.priceLabel.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (detail.isFree) GlFreeGreen else GlMaroonDeep
                                    ) {
                                        Text(
                                            text = detail.priceLabel,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                color = Color.White
                                            ),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Primary Read / PDF Actions
                    if (detail.readActionUrl.isNotBlank() || detail.pdfUrl.isNotBlank()) {
                        item(key = "actions") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (detail.readActionUrl.isNotBlank()) {
                                    Button(
                                        onClick = { onChapterOrReadClick(detail.readActionUrl, detail.title) },
                                        colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = GlGoldLight)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("पढ़ना शुरू करें", color = GlGoldLight, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (detail.pdfUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { onOpenPdfOrExternal(detail.pdfUrl) },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.2.dp, GlMaroonDeep),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = GlMaroonDeep)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("PDF खोलें", color = GlMaroonDeep, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // Description
                    if (detail.description.isNotBlank()) {
                        item(key = "description") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (darkReaderMode && detail.readerParagraphs.isNotEmpty()) Color(0xFF2D1D17) else GlCardWhite,
                                border = BorderStroke(1.dp, GlGold.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = detail.description,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 13.5.sp,
                                        lineHeight = 21.sp,
                                        color = textColor
                                    ),
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        }
                    }

                    // Inline Native Reader Paragraphs (with font size & theme controls)
                    if (detail.readerParagraphs.isNotEmpty()) {
                        item(key = "reader_controls") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "📖 पाठ (Reader)",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = textColor
                                    )
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedButton(
                                        onClick = { if (readerFontSizeSp > 12) readerFontSizeSp -= 2 },
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("A-", color = textColor)
                                    }
                                    OutlinedButton(
                                        onClick = { if (readerFontSizeSp < 26) readerFontSizeSp += 2 },
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("A+", color = textColor)
                                    }
                                    OutlinedButton(
                                        onClick = { darkReaderMode = !darkReaderMode },
                                        shape = RoundedCornerShape(50),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (darkReaderMode) "☀️ दिन" else "🌙 रात्रि", color = textColor)
                                    }
                                }
                            }
                        }

                        items(detail.readerParagraphs) { para ->
                            Text(
                                text = para,
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontSize = readerFontSizeSp.sp,
                                    lineHeight = (readerFontSizeSp * 1.55f).sp,
                                    color = textColor
                                )
                            )
                        }
                    }

                    // Chapters Table of Contents
                    if (detail.chapters.isNotEmpty()) {
                        item(key = "chapters_header") {
                            Text(
                                text = "📑 अध्याय सूची (${detail.chapters.size})",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = textColor
                                )
                            )
                        }
                        items(detail.chapters, key = { it.url }) { ch ->
                            Surface(
                                onClick = { onChapterOrReadClick(ch.url, ch.title) },
                                shape = RoundedCornerShape(12.dp),
                                color = GlCardWhite,
                                border = BorderStroke(0.9.dp, GlGold.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = ch.title,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.5.sp,
                                            color = GlInkDark
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = GlMaroonDeep,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Fallback if no inline text & no chapters & not free/external
                    if (detail.readerParagraphs.isEmpty() &&
                        detail.chapters.isEmpty() &&
                        detail.readActionUrl.isBlank() &&
                        detail.pdfUrl.isBlank()
                    ) {
                        item(key = "open_portal_fallback") {
                            OutlinedButton(
                                onClick = { onOpenPdfOrExternal(detail.bookUrl) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, GlMaroonDeep),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = GlMaroonDeep)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("पूर्ण ग्रंथ / सदस्यता पेज खोलें", color = GlMaroonDeep, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // Related Books
                    if (detail.relatedBooks.isNotEmpty()) {
                        item(key = "related_header") {
                            HorizontalDivider(color = GlGold.copy(alpha = 0.4f))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "📚 संबंधित पुस्तकें",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = textColor
                                )
                            )
                        }
                        item(key = "related_grid") {
                            GlCompact4BookGrid(
                                books = detail.relatedBooks.take(8),
                                onBookClick = onOpenRelatedBook
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GranthalayAboutScreen(
    aboutText: String,
    isLoading: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GlCreamBg)
            .verticalScroll(rememberScrollState())
            .padding(18.dp)
            .testTag("granthalay_about_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "📖 श्री सनातनम् ग्रंथालय के बारे में",
            style = TextStyle(
                fontFamily = TiroDevanagariFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = GlMaroonDeep
            )
        )
        if (isLoading) {
            CircularProgressIndicator(color = GlMaroonDeep)
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = GlCardWhite,
                border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f))
            ) {
                Text(
                    text = aboutText,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = GlInkDark
                    ),
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

@Composable
private fun GlErrorRetryBox(
    message: String,
    onRetry: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = message,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 13.5.sp,
                    color = GlInkDark
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                shape = RoundedCornerShape(50)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("पुनः प्रयास करें", color = GlGoldLight)
            }
        }
    }
}
