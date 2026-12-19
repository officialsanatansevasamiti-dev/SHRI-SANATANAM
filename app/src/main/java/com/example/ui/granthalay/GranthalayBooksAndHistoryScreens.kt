package com.example.ui.granthalay

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ads.AdController
import com.example.ads.AdMobBanner
import com.example.ads.AdPlacement
import com.example.ads.NativeAdStyle
import com.example.ads.SanatanamNativeAd
import com.example.data.GranthalayBook
import com.example.data.GranthalayBookGridResult
import com.example.data.GranthalayCategoryPageData
import com.example.data.GranthalayCollectionKind
import com.example.data.GranthalayHistoryEntry
import com.example.data.GranthalayPurchasedBooksData
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily

@Composable
fun GranthalayCollectionScreen(
    kind: GranthalayCollectionKind,
    fallbackTitle: String,
    result: GranthalayBookGridResult?,
    isLoading: Boolean,
    isLoadingMore: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpenHistory: () -> Unit,
    onSwitchCategory: (String) -> Unit,
    onApplyCategoryFilter: (catCode: String, query: String, format: String, sort: String) -> Unit,
    onBookDetailClick: (GranthalayBook) -> Unit,
    onBookReadClick: (GranthalayBook) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GlCreamBg)
            .testTag("granthalay_collection_screen")
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                isLoading && result == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GlMaroonDeep)
                    }
                }
                errorMessage != null && result == null -> {
                    GlCommonErrorRetryBox(message = errorMessage, onRetry = onRefresh)
                }
                result?.purchasedData != null -> {
                    MyBooksScreenContent(
                        data = result.purchasedData,
                        onRefresh = onRefresh,
                        onOpenHistory = onOpenHistory,
                        onReadBook = onBookReadClick,
                        onDetailBook = onBookDetailClick
                    )
                }
                result?.categoryData != null -> {
                    CategoryViewScreenContent(
                        data = result.categoryData,
                        isLoading = isLoading,
                        onSwitchCategory = onSwitchCategory,
                        onApplyFilter = onApplyCategoryFilter,
                        onBookClick = onBookDetailClick
                    )
                }
                result?.isAllBooksMode == true || kind == GranthalayCollectionKind.ALL_BOOKS -> {
                    AllBooksScreenContent(
                        books = result?.books.orEmpty(),
                        onRefresh = onRefresh,
                        onBookClick = { book ->
                            if (book.isUnlocked && book.targetUrl.contains("/read", ignoreCase = true)) {
                                onBookReadClick(book)
                            } else {
                                onBookDetailClick(book)
                            }
                        }
                    )
                }
                result == null || result.books.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(20.dp)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.MenuBook,
                                contentDescription = null,
                                tint = GlGoldDeep,
                                modifier = Modifier.size(48.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${result?.title ?: fallbackTitle} में अभी कोई पुस्तक उपलब्ध नहीं है।",
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = GlInkMuted),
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
                    ResponsiveFallbackBookGrid(
                        title = result.title.ifBlank { fallbackTitle },
                        books = result.books,
                        hasMore = result.nextPageUrl.isNotBlank(),
                        isLoadingMore = isLoadingMore,
                        onLoadMore = onLoadMore,
                        onBookClick = onBookDetailClick
                    )
                }
            }
        }
        if (!(isLoading && result == null) && !(errorMessage != null && result == null)) {
            AdMobBanner(
                backgroundColor = GlCreamBg,
                dividerColor = GlGold.copy(alpha = 0.35f),
                testTag = "granthalay_collection_ad_banner"
            )
        }
    }
}

@Composable
private fun AllBooksScreenContent(
    books: List<GranthalayBook>,
    onRefresh: () -> Unit,
    onBookClick: (GranthalayBook) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var newestFirst by remember { mutableStateOf(true) }
    var accessFilter by remember { mutableStateOf("all") } // all, unlocked, locked

    val filtered = remember(books, search, newestFirst, accessFilter) {
        val qLow = search.trim().lowercase()
        val base = books.filter { b ->
            val matchQuery = qLow.isEmpty() ||
                b.title.lowercase().contains(qLow) ||
                b.titleEn.lowercase().contains(qLow) ||
                b.titleSa.lowercase().contains(qLow) ||
                b.bookCode.lowercase().contains(qLow) ||
                b.authorName.lowercase().contains(qLow) ||
                b.searchHay.lowercase().contains(qLow)
            val matchAccess = when (accessFilter) {
                "unlocked" -> b.isUnlocked || b.isFree || b.isPurchased
                "locked" -> !b.isUnlocked && !b.isFree && !b.isPurchased
                else -> true
            }
            matchQuery && matchAccess
        }
        if (newestFirst) {
            base.sortedByDescending { it.createdTimestamp }
        } else {
            base.sortedBy { it.createdTimestamp }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("granthalay_all_books_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "all_books_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📖 सभी पुस्तकें (All Books)",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = GlMaroonDeep
                    )
                )
                Surface(shape = RoundedCornerShape(50), color = GlMaroonDeep) {
                    Text(
                        text = "${filtered.size}",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = GlGoldLight),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }

        item(key = "all_books_search") {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("पुस्तक का नाम, बुक कोड या लेखक खोजें...", fontSize = 12.5.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = GlMaroonDeep) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "साफ़ करें", tint = GlInkMuted)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GlCardWhite,
                    unfocusedContainerColor = GlCardWhite,
                    focusedBorderColor = GlMaroonDeep,
                    unfocusedBorderColor = GlGold
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "all_books_controls") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlFilterChip("नई पहले (New First)", newestFirst) { newestFirst = true }
                    GlFilterChip("लास्ट वाली पहले (Last First)", !newestFirst) { newestFirst = false }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlFilterChip("सभी पुस्तकें", accessFilter == "all") { accessFilter = "all" }
                    GlFilterChip("✓ फ़्री / अनलॉक", accessFilter == "unlocked") { accessFilter = "unlocked" }
                    GlFilterChip("⭐ फ़ीचर्ड प्रीमियम बुक्स", accessFilter == "locked") { accessFilter = "locked" }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "all_books_empty") {
                GlEmptyCard("कोई पुस्तक नहीं मिली।", onRefresh = onRefresh)
            }
        } else {
            itemsIndexed(
                items = filtered,
                key = { _, b -> "ab_" + b.id + "_" + b.bookUrl }
            ) { index, book ->
                val unlocked = book.isUnlocked || book.isFree || book.isPurchased
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = { onBookClick(book) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (unlocked) GlCardWhite else Color(0xFFFFFBF0),
                        border = BorderStroke(
                            width = if (unlocked) 1.dp else 1.4.dp,
                            color = if (unlocked) GlGold.copy(alpha = 0.55f) else GlGoldBright
                        ),
                        shadowElevation = if (unlocked) 2.dp else 4.dp
                    ) {
                        Column {
                            if (!unlocked) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(GlHeaderBrush)
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "⭐ फ़ीचर्ड प्रीमियम बुक्स",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.5.sp,
                                            color = GlGoldLight
                                        )
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 62.dp, height = 84.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(GlCardWarmTint),
                                    contentAlignment = Alignment.Center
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
                                }

                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = book.title,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = GlInkDark
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (book.authorName.isNotBlank()) {
                                        Text(
                                            text = "✍️ ${book.authorName}",
                                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.5.sp, color = GlInkMuted),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (book.bookCode.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = GlCardWarmTint,
                                                border = BorderStroke(0.8.dp, GlGold)
                                            ) {
                                                Text(
                                                    text = "कोड: ${book.bookCode}",
                                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.sp, color = GlMaroonDeep),
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (unlocked) GlFreeGreen else GlMaroonDeep
                                        ) {
                                            Text(
                                                text = if (unlocked) {
                                                    if (book.isPurchased && !book.isFree) "✓ खरीदी गई" else "✓ निःशुल्क"
                                                } else {
                                                    "⭐ प्रीमियम • ${book.priceText.ifBlank { "खरीदें" }}"
                                                },
                                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.White),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "खोलें",
                                    tint = GlMaroonDeep
                                )
                            }
                        }
                    }

                    if (AdController.shouldShowNativeAdAfterItem(
                            placement = AdPlacement.GRANTHALAY_ALL_BOOKS,
                            itemIndexZeroBased = index,
                            totalItems = filtered.size
                        )
                    ) {
                        SanatanamNativeAd(
                            placement = AdPlacement.GRANTHALAY_ALL_BOOKS,
                            slotKey = AdController.slotKey(
                                placement = AdPlacement.GRANTHALAY_ALL_BOOKS,
                                itemIndexZeroBased = index,
                                scopeId = accessFilter
                            ),
                            style = NativeAdStyle.LISTING_COMPACT,
                            hasContent = filtered.isNotEmpty(),
                            testTag = "granthalay_all_books_native_ad_$index"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MyBooksScreenContent(
    data: GranthalayPurchasedBooksData,
    onRefresh: () -> Unit,
    onOpenHistory: () -> Unit,
    onReadBook: (GranthalayBook) -> Unit,
    onDetailBook: (GranthalayBook) -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var recentOnly by remember { mutableStateOf(false) }

    val filtered = remember(data.books, search, recentOnly) {
        val qLow = search.trim().lowercase()
        val thirtyDaysAgoSec = (System.currentTimeMillis() / 1000L) - (30L * 86400L)
        data.books.filter { b ->
            val matchQ = qLow.isEmpty() ||
                b.title.lowercase().contains(qLow) ||
                b.titleEn.lowercase().contains(qLow) ||
                b.titleSa.lowercase().contains(qLow) ||
                b.bookCode.lowercase().contains(qLow) ||
                b.searchHay.lowercase().contains(qLow)
            val matchDate = !recentOnly || b.purchasedTimestamp == 0L || b.purchasedTimestamp >= thirtyDaysAgoSec
            matchQ && matchDate
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("granthalay_my_books_screen"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "my_books_head") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "📚 मेरी खरीदी गई पुस्तकें",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = GlMaroonDeep
                    ),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onOpenHistory,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, GlGold),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("🕘 इतिहास", color = GlMaroonDeep, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Summary 2-card strip
        item(key = "my_books_summary") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GlCardWhite,
                    border = BorderStroke(1.dp, GlGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "कुल खरीदी (${data.viewerName})",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = GlInkMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${data.totalPurchasedCount}",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = GlMaroonDeep)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = GlCardWhite,
                    border = BorderStroke(1.dp, GlGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "कुल स्वीकृत भुगतान",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = GlInkMuted),
                            maxLines = 1
                        )
                        Text(
                            text = "₹${data.totalSpentFormatted}",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = GlFreeGreen)
                        )
                    }
                }
            }
        }

        item(key = "my_books_search") {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("खरीदी गई पुस्तक या बुक कोड खोजें...", fontSize = 12.5.sp) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = GlMaroonDeep) },
                trailingIcon = {
                    if (search.isNotEmpty()) {
                        IconButton(onClick = { search = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "साफ़ करें")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = GlCardWhite,
                    unfocusedContainerColor = GlCardWhite,
                    focusedBorderColor = GlMaroonDeep,
                    unfocusedBorderColor = GlGold
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "my_books_filters") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlFilterChip("सभी पुस्तकें", !recentOnly) { recentOnly = false }
                GlFilterChip("हाल ही में खरीदी (30 दिन)", recentOnly) { recentOnly = true }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "my_books_empty") {
                GlEmptyCard("कोई खरीदी गई पुस्तक नहीं मिली।", onRefresh = onRefresh)
            }
        } else {
            itemsIndexed(
                items = filtered,
                key = { _, b -> "mb_" + b.id + "_" + b.bookUrl }
            ) { index, book ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlCardWhite,
                        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.65f)),
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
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
                                        .size(width = 60.dp, height = 82.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(GlCardWarmTint)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = book.title,
                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = GlInkDark),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        if (book.bookCode.isNotBlank()) {
                                            Surface(shape = RoundedCornerShape(50), color = GlCardWarmTint, border = BorderStroke(0.8.dp, GlGold)) {
                                                Text(
                                                    text = "कोड: ${book.bookCode}",
                                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.sp, color = GlMaroonDeep),
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Surface(shape = RoundedCornerShape(50), color = GlFreeGreen) {
                                            Text(
                                                text = book.priceText.ifBlank { "✓ अनलॉक" },
                                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.White),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (book.purchasedAt.isNotBlank()) {
                                        Text(
                                            text = "खरीदी तिथि: ${book.purchasedAt}",
                                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = GlInkMuted)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onReadBook(book) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = GlGoldLight, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("पढ़ना शुरू करें", color = GlGoldLight, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, lineHeight = 18.sp)
                                }
                                OutlinedButton(
                                    onClick = { onDetailBook(book) },
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, GlMaroonDeep),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("विवरण", color = GlMaroonDeep, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, lineHeight = 18.sp)
                                }
                            }
                        }
                    }

                    if (AdController.shouldShowNativeAdAfterItem(
                            placement = AdPlacement.GRANTHALAY_MY_BOOKS,
                            itemIndexZeroBased = index,
                            totalItems = filtered.size
                        )
                    ) {
                        SanatanamNativeAd(
                            placement = AdPlacement.GRANTHALAY_MY_BOOKS,
                            slotKey = AdController.slotKey(
                                placement = AdPlacement.GRANTHALAY_MY_BOOKS,
                                itemIndexZeroBased = index,
                                scopeId = if (recentOnly) "recent" else "all"
                            ),
                            style = NativeAdStyle.LISTING_COMPACT,
                            hasContent = filtered.isNotEmpty(),
                            testTag = "granthalay_my_books_native_ad_$index"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryViewScreenContent(
    data: GranthalayCategoryPageData,
    isLoading: Boolean,
    onSwitchCategory: (String) -> Unit,
    onApplyFilter: (catCode: String, query: String, format: String, sort: String) -> Unit,
    onBookClick: (GranthalayBook) -> Unit
) {
    val context = LocalContext.current
    var qInput by remember(data.categoryCode, data.query) { mutableStateOf(data.query) }
    var format by remember(data.formatFilter) { mutableStateOf(data.formatFilter.ifBlank { "all" }) }
    var sort by remember(data.sortOption) { mutableStateOf(data.sortOption.ifBlank { "latest" }) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().testTag("granthalay_category_screen")) {
        val columns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Category Hero Banner
            item(span = { GridItemSpan(columns) }) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.3.dp, GlGoldBrush),
                    shadowElevation = 4.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(GlHeaderBrush)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = data.titleHi,
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    color = GlGoldLight
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            if (data.categoryCode.isNotBlank()) {
                                Surface(shape = RoundedCornerShape(50), color = GlMaroonDark, border = BorderStroke(0.8.dp, GlGold)) {
                                    Text(
                                        text = "cat=${data.categoryCode}",
                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.sp, color = GlGoldLight),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (data.titleEn.isNotBlank()) {
                            Text(
                                text = data.titleEn,
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.5.sp, color = GlGold),
                                maxLines = 1
                            )
                        }
                        if (data.descHi.isNotBlank()) {
                            Text(
                                text = data.descHi,
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.5.sp, color = Color(0xFFF5E6C8)),
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            // Horizontal Category Switcher Chips
            if (data.categories.isNotEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        data.categories.forEach { cat ->
                            val selected = cat.code.equals(data.categoryCode, ignoreCase = true)
                            Surface(
                                onClick = { if (cat.url.isNotBlank()) onSwitchCategory(cat.url) },
                                shape = RoundedCornerShape(50),
                                color = if (selected) GlMaroonDeep else GlCardWhite,
                                border = BorderStroke(1.dp, GlGold)
                            ) {
                                Text(
                                    text = cat.nameHi,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = if (selected) GlGoldLight else GlMaroonDeep
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Filter & Sort Toolbar
            item(span = { GridItemSpan(columns) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = qInput,
                            onValueChange = { qInput = it },
                            placeholder = { Text("इस श्रेणी में खोजें...", fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = GlCardWhite,
                                unfocusedContainerColor = GlCardWhite,
                                focusedBorderColor = GlMaroonDeep,
                                unfocusedBorderColor = GlGold
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onApplyFilter(data.categoryCode, qInput, format, sort) },
                            colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.defaultMinSize(minHeight = 50.dp)
                        ) {
                            Text("लागू", color = GlGoldLight, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("all" to "सभी फ़ॉर्मेट", "ebook" to "📘 E-Book", "audio" to "🎧 Audio", "video" to "🎬 Video")
                            .forEach { (key, label) ->
                                GlFilterChip(label, format == key) {
                                    format = key
                                    onApplyFilter(data.categoryCode, qInput, key, sort)
                                }
                            }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "latest" to "नवीनतम",
                            "featured" to "⭐ Featured",
                            "price_asc" to "मूल्य ↑",
                            "price_desc" to "मूल्य ↓",
                            "title_asc" to "शीर्षक A-Z"
                        ).forEach { (key, label) ->
                            GlFilterChip(label, sort == key) {
                                sort = key
                                onApplyFilter(data.categoryCode, qInput, format, key)
                            }
                        }
                        if (qInput.isNotBlank() || format != "all" || sort != "latest") {
                            Surface(
                                onClick = {
                                    qInput = ""
                                    format = "all"
                                    sort = "latest"
                                    onApplyFilter(data.categoryCode, "", "all", "latest")
                                },
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFFEFEF),
                                border = BorderStroke(1.dp, Color(0xFFB3261E))
                            ) {
                                Text(
                                    text = "✕ रीसेट",
                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = Color(0xFFB3261E), fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "कुल पुस्तकें: ${data.books.size}",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = GlInkMuted)
                    )
                }
            }

            if (isLoading) {
                item(span = { GridItemSpan(columns) }) {
                    Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GlMaroonDeep)
                    }
                }
            } else if (data.books.isEmpty()) {
                item(span = { GridItemSpan(columns) }) {
                    GlEmptyCard("इस श्रेणी / फ़िल्टर में कोई पुस्तक नहीं मिली।", onRefresh = {
                        onApplyFilter(data.categoryCode, "", "all", "latest")
                    })
                }
            } else {
                val catAdFreq = AdController.frequencyFor(AdPlacement.GRANTHALAY_CATEGORY).coerceAtLeast(1)
                val catChunks = data.books.chunked(catAdFreq)
                catChunks.forEachIndexed { chunkIndex, chunkBooks ->
                    items(chunkBooks, key = { "cat_" + it.bookUrl }) { book ->
                        Surface(
                            onClick = { onBookClick(book) },
                            shape = RoundedCornerShape(14.dp),
                            color = GlCardWhite,
                            border = BorderStroke(1.dp, if (book.isFeatured) GlGoldBright else GlGold.copy(alpha = 0.5f)),
                            shadowElevation = 3.dp
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.75f)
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
                                    if (book.isFeatured) {
                                        Surface(
                                            shape = RoundedCornerShape(bottomEnd = 10.dp),
                                            color = GlMaroonDeep,
                                            modifier = Modifier.align(Alignment.TopStart)
                                        ) {
                                            Text(
                                                text = "⭐ Featured",
                                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = GlGoldBright),
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                Column(
                                    modifier = Modifier.padding(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = book.title,
                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = GlInkDark),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        minLines = 2
                                    )
                                    if (book.tagline.isNotBlank()) {
                                        Text(
                                            text = book.tagline,
                                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.5.sp, color = GlInkMuted),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (book.priceText.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = if (book.isFree) GlFreeGreen else GlMaroonDeep
                                            ) {
                                                Text(
                                                    text = book.priceText,
                                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.White),
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (book.originalPriceText.isNotBlank()) {
                                            Text(
                                                text = book.originalPriceText,
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontSize = 10.sp,
                                                    color = GlInkMuted,
                                                    textDecoration = TextDecoration.LineThrough
                                                )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val lastIndexInChunk = ((chunkIndex + 1) * catAdFreq) - 1
                    if (AdController.shouldShowNativeAdAfterItem(
                            placement = AdPlacement.GRANTHALAY_CATEGORY,
                            itemIndexZeroBased = lastIndexInChunk,
                            totalItems = data.books.size,
                            isLoading = isLoading
                        )
                    ) {
                        item(
                            key = "cat_native_ad_${data.categoryCode}_$chunkIndex",
                            span = { GridItemSpan(columns) }
                        ) {
                            SanatanamNativeAd(
                                placement = AdPlacement.GRANTHALAY_CATEGORY,
                                slotKey = AdController.slotKey(
                                    placement = AdPlacement.GRANTHALAY_CATEGORY,
                                    itemIndexZeroBased = lastIndexInChunk,
                                    scopeId = data.categoryCode.ifBlank { "cat" }
                                ),
                                style = NativeAdStyle.LISTING_COMPACT,
                                hasContent = data.books.isNotEmpty(),
                                isLoadingContent = isLoading,
                                testTag = "granthalay_category_native_ad_$chunkIndex",
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GranthalayHistoryScreen(
    entries: List<GranthalayHistoryEntry>,
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onEntryClick: (GranthalayHistoryEntry) -> Unit,
    onRemoveEntry: (GranthalayHistoryEntry) -> Unit,
    onClearAll: () -> Unit
) {
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("all") } // all, today, 7days, in_progress, completed
    var showClearConfirm by remember { mutableStateOf(false) }

    val nowMs = remember(entries) { System.currentTimeMillis() }
    val todayStartMs = nowMs - 86_400_000L
    val weekStartMs = nowMs - (7L * 86_400_000L)

    val todayCount = remember(entries, todayStartMs) {
        entries.count { it.timestampMs >= todayStartMs || it.lastReadAt.contains("आज", ignoreCase = true) }
    }
    val completedCount = remember(entries) {
        entries.count { it.completed || it.progress >= 95 }
    }

    val filtered = remember(entries, search, filterMode, todayStartMs, weekStartMs) {
        val qLow = search.trim().lowercase()
        entries.filter { e ->
            val matchQ = qLow.isEmpty() ||
                e.title.lowercase().contains(qLow) ||
                e.bookCode.lowercase().contains(qLow) ||
                e.lastReadAt.lowercase().contains(qLow)
            val matchMode = when (filterMode) {
                "today" -> e.timestampMs >= todayStartMs || e.lastReadAt.contains("आज", ignoreCase = true)
                "7days" -> e.timestampMs == 0L || e.timestampMs >= weekStartMs
                "in_progress" -> !e.completed && e.progress < 95
                "completed" -> e.completed || e.progress >= 95
                else -> true
            }
            matchQ && matchMode
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GlCreamBg)
            .testTag("granthalay_history_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "hist_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🕘 पठन इतिहास (Reading History)",
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = GlMaroonDeep
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    if (entries.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0xFFB3261E)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = Color(0xFFB3261E), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("साफ़ करें", color = Color(0xFFB3261E), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // 3-Stat Summary Strip
            item(key = "hist_stats") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlStatBox("कुल पढ़ी गई", "${entries.size}", GlMaroonDeep, Modifier.weight(1f))
                    GlStatBox("आज पढ़ी गई", "$todayCount", GlMaroonWarm, Modifier.weight(1f))
                    GlStatBox("पूर्ण (100%)", "$completedCount", GlFreeGreen, Modifier.weight(1f))
                }
            }

            item(key = "hist_search") {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("पढ़ी गई किताब, बुक कोड या तारीख खोजें...", fontSize = 12.5.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = GlMaroonDeep) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "साफ़ करें")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = GlCardWhite,
                        unfocusedContainerColor = GlCardWhite,
                        focusedBorderColor = GlMaroonDeep,
                        unfocusedBorderColor = GlGold
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item(key = "hist_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    GlFilterChip("सभी (All)", filterMode == "all") { filterMode = "all" }
                    GlFilterChip("आज (Today)", filterMode == "today") { filterMode = "today" }
                    GlFilterChip("7 दिन (7 Days)", filterMode == "7days") { filterMode = "7days" }
                    GlFilterChip("जारी (In Progress)", filterMode == "in_progress") { filterMode = "in_progress" }
                    GlFilterChip("पूर्ण (Completed)", filterMode == "completed") { filterMode = "completed" }
                }
            }

            if (isLoading && entries.isEmpty()) {
                item(key = "hist_loading") {
                    Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = GlMaroonDeep)
                    }
                }
            } else if (errorMessage != null && entries.isEmpty()) {
                item(key = "hist_error") {
                    GlCommonErrorRetryBox(message = errorMessage, onRetry = onRefresh)
                }
            } else if (filtered.isEmpty()) {
                item(key = "hist_empty") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.History, contentDescription = null, tint = GlGoldDeep, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "इस फ़िल्टर में कोई पठन इतिहास उपलब्ध नहीं है।",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = GlInkMuted),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                itemsIndexed(
                    items = filtered,
                    key = { _, e -> "hist_" + e.id + "_" + e.bookUrl }
                ) { index, entry ->
                    val isCompleted = entry.completed || entry.progress >= 95
                    val pct = entry.progress.coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Surface(
                            onClick = { onEntryClick(entry) },
                            shape = RoundedCornerShape(14.dp),
                            color = GlCardWhite,
                            border = BorderStroke(1.dp, GlGold.copy(alpha = 0.55f)),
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
                                        .size(width = 56.dp, height = 78.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(GlCardWarmTint)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = entry.title,
                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GlInkDark),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (entry.bookCode.isNotBlank()) {
                                            Surface(shape = RoundedCornerShape(50), color = GlCardWarmTint, border = BorderStroke(0.8.dp, GlGold)) {
                                                Text(
                                                    text = entry.bookCode,
                                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 9.5.sp, color = GlMaroonDeep),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isCompleted) GlFreeGreen else GlMaroonWarm
                                        ) {
                                            Text(
                                                text = if (isCompleted) "✓ पूर्ण (100%)" else "पढ़ना जारी ($pct%)",
                                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, color = Color.White),
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { (pct / 100f).coerceIn(0.03f, 1f) },
                                        color = if (isCompleted) GlFreeGreen else GlMaroonDeep,
                                        trackColor = GlGold.copy(alpha = 0.25f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                    if (entry.lastReadAt.isNotBlank()) {
                                        Text(
                                            text = "🕒 ${entry.lastReadAt}",
                                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = GlInkMuted)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onRemoveEntry(entry) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "हटाएं", tint = GlInkMuted, modifier = Modifier.size(18.dp))
                                }
                            }
                        }

                        if (AdController.shouldShowNativeAdAfterItem(
                                placement = AdPlacement.GRANTHALAY_HISTORY,
                                itemIndexZeroBased = index,
                                totalItems = filtered.size,
                                isLoading = isLoading,
                                isError = errorMessage != null && entries.isEmpty()
                            )
                        ) {
                            SanatanamNativeAd(
                                placement = AdPlacement.GRANTHALAY_HISTORY,
                                slotKey = AdController.slotKey(
                                    placement = AdPlacement.GRANTHALAY_HISTORY,
                                    itemIndexZeroBased = index,
                                    scopeId = filterMode
                                ),
                                style = NativeAdStyle.LISTING_COMPACT,
                                hasContent = filtered.isNotEmpty(),
                                isLoadingContent = isLoading,
                                isErrorContent = errorMessage != null && entries.isEmpty(),
                                testTag = "granthalay_history_native_ad_$index"
                            )
                        }
                    }
                }
            }
        }
        if (!(isLoading && entries.isEmpty()) && !(errorMessage != null && entries.isEmpty())) {
            AdMobBanner(
                backgroundColor = GlCreamBg,
                dividerColor = GlGold.copy(alpha = 0.35f),
                testTag = "granthalay_history_ad_banner"
            )
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = GlCreamBg,
            title = { Text("पठन इतिहास साफ़ करें?", fontWeight = FontWeight.Bold, color = GlMaroonDeep) },
            text = { Text("क्या आप वाकई अपना संपूर्ण पठन इतिहास हटाना चाहते हैं?") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E))
                ) { Text("हाँ, साफ़ करें", color = Color.White) }
            },
            dismissButton = {
                OutlinedButton(onClick = { showClearConfirm = false }) { Text("रद्द करें", color = GlMaroonDeep) }
            }
        )
    }
}

@Composable
private fun ResponsiveFallbackBookGrid(
    title: String,
    books: List<GranthalayBook>,
    hasMore: Boolean,
    isLoadingMore: Boolean,
    onLoadMore: () -> Unit,
    onBookClick: (GranthalayBook) -> Unit
) {
    val context = LocalContext.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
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
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.5.sp, color = GlInkDark)
                )
            }
            val gridAdFreq = AdController.frequencyFor(AdPlacement.GRANTHALAY_FALLBACK_GRID).coerceAtLeast(1)
            val bookChunks = books.chunked(gridAdFreq)
            bookChunks.forEachIndexed { chunkIndex, chunkBooks ->
                items(chunkBooks, key = { it.bookUrl }) { book ->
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
                            }
                            Text(
                                text = book.title,
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, color = GlInkDark),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                minLines = 2,
                                modifier = Modifier.padding(7.dp)
                            )
                        }
                    }
                }

                val lastIdx = ((chunkIndex + 1) * gridAdFreq) - 1
                if (AdController.shouldShowNativeAdAfterItem(
                        placement = AdPlacement.GRANTHALAY_FALLBACK_GRID,
                        itemIndexZeroBased = lastIdx,
                        totalItems = books.size
                    )
                ) {
                    item(
                        key = "fallback_grid_native_ad_${title.hashCode()}_$chunkIndex",
                        span = { GridItemSpan(columns) }
                    ) {
                        SanatanamNativeAd(
                            placement = AdPlacement.GRANTHALAY_FALLBACK_GRID,
                            slotKey = AdController.slotKey(
                                placement = AdPlacement.GRANTHALAY_FALLBACK_GRID,
                                itemIndexZeroBased = lastIdx,
                                scopeId = title.take(24)
                            ),
                            style = NativeAdStyle.LISTING_COMPACT,
                            hasContent = books.isNotEmpty(),
                            testTag = "granthalay_fallback_native_ad_$chunkIndex",
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                }
            }
            if (hasMore) {
                item(span = { GridItemSpan(columns) }) {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
                        Button(
                            onClick = onLoadMore,
                            enabled = !isLoadingMore,
                            colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                            shape = RoundedCornerShape(50)
                        ) {
                            if (isLoadingMore) CircularProgressIndicator(color = GlGoldLight, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            else Text("और पुस्तकें लोड करें", color = GlGoldLight)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GlFilterChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) GlMaroonDeep else GlCardWhite,
        border = BorderStroke(1.dp, if (selected) GlMaroonDeep else GlGold)
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                color = if (selected) GlGoldLight else GlMaroonDeep
            ),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun GlStatBox(label: String, value: String, valueColor: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = GlCardWhite,
        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = valueColor))
            Text(text = label, style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.sp, color = GlInkMuted), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun GlEmptyCard(message: String, onRefresh: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GlCardWhite,
        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(message, color = GlInkMuted, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(50)) {
                Text("रीफ़्रेश करें", color = GlMaroonDeep)
            }
        }
    }
}

@Composable
internal fun GlCommonErrorRetryBox(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Text(text = message, style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = GlInkDark), textAlign = TextAlign.Center)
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
