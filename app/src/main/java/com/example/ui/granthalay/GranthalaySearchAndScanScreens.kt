package com.example.ui.granthalay

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.speech.RecognizerIntent
import android.util.Size
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ads.AdPlacement
import com.example.ads.NativeAdStyle
import com.example.ads.SanatanamAdRules
import com.example.ads.SanatanamBannerAd
import com.example.ads.SanatanamNativeAd
import com.example.data.GranthalayBook
import com.example.data.GranthalayCategoryItem
import com.example.data.GranthalayPreviewTarget
import com.example.data.GranthalayProfileItem
import com.example.data.GranthalayRepository
import com.example.data.GranthalaySearchPageData
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors

@Composable
fun GranthalaySearchScreen(
    query: String,
    pageData: GranthalaySearchPageData?,
    fallbackBooks: List<GranthalayBook> = emptyList(),
    isLoading: Boolean,
    errorMessage: String?,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onOpenQrScanner: () -> Unit,
    onCategoryClick: (GranthalayCategoryItem) -> Unit,
    onBookClick: (GranthalayBook) -> Unit,
    onProfileClick: (GranthalayPreviewTarget) -> Unit
) {
    val context = LocalContext.current

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotBlank()) {
                onQueryChange(spoken)
                onSubmitSearch(spoken)
            }
        }
    }

    val startVoiceSearch: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "पुस्तक, कोड या लेखक का नाम बोलें...")
        }
        runCatching {
            voiceLauncher.launch(intent)
        }.onFailure {
            Toast.makeText(context, "वॉइस सर्च उपलब्ध नहीं है", Toast.LENGTH_SHORT).show()
        }
    }

    val trimmed = query.trim()
    val catalogPool = remember(pageData, fallbackBooks) {
        ((pageData?.allBooksCatalog.orEmpty()) + fallbackBooks)
            .distinctBy { it.bookUrl.ifBlank { it.slug.ifBlank { it.title } } }
    }
    val liveSuggestedBooks = remember(trimmed, pageData, catalogPool) {
        if (trimmed.isBlank()) {
            catalogPool.take(8)
        } else {
            val qLow = trimmed.lowercase()
            val local = catalogPool.filter {
                it.title.lowercase().contains(qLow) ||
                    it.titleEn.lowercase().contains(qLow) ||
                    it.titleSa.lowercase().contains(qLow) ||
                    it.bookCode.lowercase().contains(qLow) ||
                    it.authorName.lowercase().contains(qLow) ||
                    it.searchHay.lowercase().contains(qLow)
            }
            if (local.isNotEmpty()) local.take(30) else pageData?.serverMatchedBooks.orEmpty()
        }
    }
    val liveMatchedProfiles = remember(trimmed, pageData) {
        if (pageData == null || trimmed.isBlank()) emptyList()
        else {
            val qLow = trimmed.lowercase()
            val local = pageData.allProfilesCatalog.filter {
                it.name.lowercase().contains(qLow) ||
                    it.roleOrTitle.lowercase().contains(qLow) ||
                    it.searchText.lowercase().contains(qLow) ||
                    it.type.lowercase().contains(qLow)
            }
            if (local.isNotEmpty()) local.take(12) else pageData.serverMatchedProfiles
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GlCreamBg)
            .testTag("granthalay_search_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
        // Sticky-style Search Input Row with Clear, Voice Mic & QR Scanner buttons matching search.php
        item(key = "search_bar_row") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = {
                            Text(
                                text = "पुस्तक, बुक कोड, लेखक या विषय खोजें...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.5.sp
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = GlMaroonDeep)
                        },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onQueryChange("") },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "साफ़ करें", tint = GlInkMuted, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(
                                    onClick = startVoiceSearch,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("gl_voice_search_btn")
                                ) {
                                    Icon(Icons.Rounded.Mic, contentDescription = "वॉइस सर्च", tint = GlMaroonDeep, modifier = Modifier.size(20.dp))
                                }
                                IconButton(
                                    onClick = onOpenQrScanner,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("gl_scan_search_btn")
                                ) {
                                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = "QR स्कैन", tint = GlMaroonDeep, modifier = Modifier.size(20.dp))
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
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitSearch(query) }),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { onSubmitSearch(query) },
                        colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 52.dp)
                    ) {
                        Text(
                            text = "खोजें",
                            color = GlGoldLight,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 20.sp
                        )
                    }
                }

                // Quick chips matching search.php: श्री, हनुमान, देवी, गीता, शिव
                val quickChips = listOf("श्री", "हनुमान", "देवी", "गीता", "शिव")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickChips.forEach { chip ->
                        val active = trimmed.equals(chip, ignoreCase = true)
                        Surface(
                            onClick = {
                                onQueryChange(chip)
                                onSubmitSearch(chip)
                            },
                            shape = RoundedCornerShape(50),
                            color = if (active) GlMaroonDeep else GlCardWarmTint,
                            border = BorderStroke(1.dp, GlGold)
                        ) {
                            Text(
                                text = chip,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = if (active) GlGoldLight else GlMaroonDeep
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        if (isLoading && pageData == null) {
            item(key = "loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GlMaroonDeep)
                }
            }
        } else if (errorMessage != null && pageData == null) {
            item(key = "error") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GlCardWhite,
                    border = BorderStroke(1.dp, GlGold)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(errorMessage, color = GlInkDark, textAlign = TextAlign.Center)
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onSubmitSearch(query) },
                            colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text("पुनः प्रयास करें", color = GlGoldLight)
                        }
                    }
                }
            }
        } else {
            // Instant Suggestions & Matched Results when query is active
            if (trimmed.isNotEmpty()) {
                item(key = "matched_books_header") {
                    GlSectionHeaderWithBadge(
                        title = "📚 मिली हुई पुस्तकें",
                        count = liveSuggestedBooks.size
                    )
                }

                if (liveSuggestedBooks.isEmpty()) {
                    item(key = "no_books_found") {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GlCardWhite,
                            border = BorderStroke(1.dp, GlGold.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "\"$trimmed\" से संबंधित कोई पुस्तक नहीं मिली।",
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, color = GlInkMuted),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = liveSuggestedBooks,
                        key = { _, b -> "sr_" + b.bookUrl + "_" + b.id }
                    ) { index, book ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SearchBookResultRow(book = book, onClick = { onBookClick(book) })
                            if (SanatanamAdRules.shouldShowNativeAfter(
                                    placement = AdPlacement.GRANTHALAY_SEARCH,
                                    itemIndexZeroBased = index,
                                    totalItems = liveSuggestedBooks.size,
                                    isLoading = isLoading,
                                    isError = errorMessage != null && pageData == null
                                )
                            ) {
                                SanatanamNativeAd(
                                    placement = AdPlacement.GRANTHALAY_SEARCH,
                                    slotKey = SanatanamAdRules.slotKey(
                                        placement = AdPlacement.GRANTHALAY_SEARCH,
                                        index = index,
                                        scopeId = "query"
                                    ),
                                    style = NativeAdStyle.LISTING_COMPACT,
                                    hasContent = liveSuggestedBooks.isNotEmpty(),
                                    isLoadingContent = isLoading,
                                    isErrorContent = errorMessage != null && pageData == null,
                                    testTag = "granthalay_search_results_native_ad_$index"
                                )
                            }
                        }
                    }
                }

                if (liveMatchedProfiles.isNotEmpty()) {
                    item(key = "matched_profiles_header") {
                        Spacer(modifier = Modifier.height(4.dp))
                        GlSectionHeaderWithBadge(
                            title = "🙏 लेखक, पब्लिशर व देवी-देवता",
                            count = liveMatchedProfiles.size
                        )
                    }
                    items(liveMatchedProfiles.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { prof ->
                                SearchProfileCard2x2(
                                    profile = prof,
                                    onClick = {
                                        onProfileClick(
                                            GranthalayPreviewTarget(
                                                name = prof.name,
                                                roleOrType = prof.roleOrTitle.ifBlank { prof.type },
                                                photoUrl = prof.photoUrl,
                                                profileUrl = prof.profileUrl
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // Browsing Directory Sections when input empty (Strict 2x2 grids matching search.php)
                val categories = pageData?.categories.orEmpty()
                if (categories.isNotEmpty()) {
                    item(key = "dir_categories_head") {
                        GlSectionHeaderWithBadge(title = "📂 श्रेणियाँ (Categories)", count = categories.size)
                    }
                    items(categories.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { cat ->
                                SearchCategoryCard2x2(
                                    category = cat,
                                    onClick = { onCategoryClick(cat) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                val deities = pageData?.deities.orEmpty()
                if (deities.isNotEmpty()) {
                    item(key = "dir_deities_head") {
                        Spacer(modifier = Modifier.height(4.dp))
                        GlSectionHeaderWithBadge(title = "🙏 देवी-देवता (Deities)", count = deities.size)
                    }
                    items(deities.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { prof ->
                                SearchProfileCard2x2(
                                    profile = prof,
                                    onClick = {
                                        onProfileClick(
                                            GranthalayPreviewTarget(
                                                name = prof.name,
                                                roleOrType = prof.roleOrTitle.ifBlank { "देवी-देवता" },
                                                photoUrl = prof.photoUrl,
                                                profileUrl = prof.profileUrl
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                val followed = pageData?.followedAuthors.orEmpty()
                if (followed.isNotEmpty()) {
                    item(key = "dir_followed_head") {
                        Spacer(modifier = Modifier.height(4.dp))
                        GlSectionHeaderWithBadge(
                            title = "✍️ जिन लेखकों को आपने फ़ॉलो किया है",
                            count = followed.size
                        )
                    }
                    items(followed.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { prof ->
                                SearchProfileCard2x2(
                                    profile = prof,
                                    onClick = {
                                        onProfileClick(
                                            GranthalayPreviewTarget(
                                                name = prof.name,
                                                roleOrType = prof.roleOrTitle.ifBlank { "लेखक" },
                                                photoUrl = prof.photoUrl,
                                                profileUrl = prof.profileUrl
                                            )
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Quick popular catalog sample below directory
                if (liveSuggestedBooks.isNotEmpty()) {
                    item(key = "popular_books_head") {
                        Spacer(modifier = Modifier.height(4.dp))
                        GlSectionHeaderWithBadge(
                            title = "📖 प्रमुख पुस्तकें",
                            count = catalogPool.size.coerceAtLeast(liveSuggestedBooks.size)
                        )
                    }
                    itemsIndexed(
                        items = liveSuggestedBooks,
                        key = { _, b -> "pop_" + b.bookUrl + "_" + b.id }
                    ) { index, book ->
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SearchBookResultRow(book = book, onClick = { onBookClick(book) })
                            if (SanatanamAdRules.shouldShowNativeAfter(
                                    placement = AdPlacement.GRANTHALAY_SEARCH,
                                    itemIndexZeroBased = index,
                                    totalItems = liveSuggestedBooks.size,
                                    isLoading = isLoading,
                                    isError = errorMessage != null && pageData == null
                                )
                            ) {
                                SanatanamNativeAd(
                                    placement = AdPlacement.GRANTHALAY_SEARCH,
                                    slotKey = SanatanamAdRules.slotKey(
                                        placement = AdPlacement.GRANTHALAY_SEARCH,
                                        index = index,
                                        scopeId = "popular"
                                    ),
                                    style = NativeAdStyle.LISTING_COMPACT,
                                    hasContent = liveSuggestedBooks.isNotEmpty(),
                                    isLoadingContent = isLoading,
                                    isErrorContent = errorMessage != null && pageData == null,
                                    testTag = "granthalay_search_popular_native_ad_$index"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
        if (!(isLoading && pageData == null) && !(errorMessage != null && pageData == null)) {
            SanatanamBannerAd(
                placement = AdPlacement.GRANTHALAY_SEARCH,
                backgroundColor = GlCreamBg,
                dividerColor = GlGold.copy(alpha = 0.35f),
                testTag = "granthalay_search_ad_banner"
            )
        }
    }
}

@Composable
private fun GlSectionHeaderWithBadge(title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = TiroDevanagariFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                color = GlMaroonDeep
            ),
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = GlMaroonDeep
        ) {
            Text(
                text = count.toString(),
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = GlGoldLight
                ),
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun SearchBookResultRow(book: GranthalayBook, onClick: () -> Unit) {
    val context = LocalContext.current
    Surface(
        onClick = onClick,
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
                    .data(book.coverUrl.ifBlank { PortalUrls.FALLBACK_LOGO })
                    .crossfade(true)
                    .build(),
                imageLoader = SanatanamNetworkClient.imageLoader(context),
                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                contentDescription = book.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(width = 52.dp, height = 72.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(GlCardWarmTint)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = book.title,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = GlInkDark
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = listOf(book.titleEn, book.titleSa)
                    .filter { it.isNotBlank() && it != book.title }
                    .distinct()
                    .joinToString(" • ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = GlInkMuted
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (book.bookCode.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = GlCardWarmTint,
                        border = BorderStroke(0.8.dp, GlGold)
                    ) {
                        Text(
                            text = "कोड: ${book.bookCode}",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                color = GlMaroonDeep
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(50),
                color = GlMaroonDeep,
                border = BorderStroke(1.dp, GlGold),
                modifier = Modifier.defaultMinSize(minHeight = 36.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "देखें",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = GlGoldLight
                        )
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "देखें",
                        tint = GlGoldLight,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchCategoryCard2x2(
    category: GranthalayCategoryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = GlCardWhite,
        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
        modifier = modifier.defaultMinSize(minHeight = 62.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = category.icon.ifBlank { "📂" }, fontSize = 20.sp)
            Text(
                text = category.nameHi,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = GlInkDark
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SearchProfileCard2x2(
    profile: GranthalayProfileItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = GlCardWhite,
        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(profile.photoUrl.ifBlank { PortalUrls.FALLBACK_LOGO })
                    .crossfade(true)
                    .build(),
                imageLoader = SanatanamNetworkClient.imageLoader(context),
                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                contentDescription = profile.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, GlGoldBrush, CircleShape)
                    .background(GlCardWarmTint)
            )
            Text(
                text = profile.name,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = GlInkDark
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            if (profile.roleOrTitle.isNotBlank() || profile.subtitle.isNotBlank()) {
                Text(
                    text = profile.roleOrTitle.ifBlank { profile.subtitle },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 10.5.sp,
                        color = GlInkMuted
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun GranthalayQrScannerScreen(
    onBackClick: () -> Unit,
    onGranthalayUrlDetected: (String) -> Unit,
    onExternalUrlDetected: (String) -> Unit,
    onBookCodeDetected: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    BackHandler { onBackClick() }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var statusText by remember { mutableStateOf("QR कोड को सुनहरे फ़्रेम के भीतर रखें...") }
    var detectedNonGranthalayText by remember { mutableStateOf<String?>(null) }
    var lastScannedValue by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            statusText = "कैमरा अनुमति आवश्यक है। आप नीचे गैलरी से भी QR फोटो चुन सकते हैं।"
        }
    }

    val handleDecodedText: (String) -> Unit = remember {
        { rawText ->
            val text = rawText.trim()
            if (text.isNotEmpty() && text != lastScannedValue) {
                lastScannedValue = text
                val lower = text.lowercase()
                when {
                    lower.contains("shrisanatanam.com/granthalay") -> {
                        statusText = "पुस्तक / पृष्ठ मिल गया! खुल रहा है..."
                        onGranthalayUrlDetected(text)
                    }
                    lower.startsWith("http://") || lower.startsWith("https://") -> {
                        statusText = "बाहरी लिंक पहचाना गया।"
                        detectedNonGranthalayText = text
                    }
                    else -> {
                        statusText = "कोड स्कैन हुआ: $text"
                        detectedNonGranthalayText = text
                    }
                }
            }
        }
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val decoded = decodeQrFromUri(context, uri)
            if (decoded.isNullOrBlank()) {
                statusText = "इस फ़ोटो में कोई मान्य QR कोड नहीं मिला।"
                Toast.makeText(context, "फ़ोटो में QR कोड नहीं मिला", Toast.LENGTH_SHORT).show()
            } else {
                lastScannedValue = ""
                handleDecodedText(decoded)
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "qr_laser")
    val laserProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { analysisExecutor.shutdown() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF140503))
            .testTag("granthalay_qr_scanner_screen")
    ) {
        // CameraX Preview
        if (hasCameraPermission) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        runCatching {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().apply {
                                surfaceProvider = previewView.surfaceProvider
                            }
                            val resolutionSelector = ResolutionSelector.Builder()
                                .setResolutionStrategy(
                                    ResolutionStrategy(
                                        Size(960, 720),
                                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                    )
                                )
                                .build()
                            val imageAnalysis = ImageAnalysis.Builder()
                                .setResolutionSelector(resolutionSelector)
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                            val reader = createZxingQrReader()
                            imageAnalysis.setAnalyzer(analysisExecutor) { proxy ->
                                val decoded = decodeQrFromImageProxy(reader, proxy)
                                proxy.close()
                                if (!decoded.isNullOrBlank()) {
                                    previewView.post { handleDecodedText(decoded) }
                                }
                            }
                            cameraProvider.unbindAll()
                            boundCamera = cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageAnalysis
                            )
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GlMaroonDark),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCodeScanner,
                        contentDescription = null,
                        tint = GlGoldBright,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "पुस्तक QR स्कैन करने के लिए कैमरा अनुमति दें या नीचे गैलरी से QR फ़ोटो चुनें।",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 14.sp, color = GlGoldLight),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = GlGoldBright),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text("कैमरा अनुमति दें", color = GlMaroonDark, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Top Imperial Maroon & Gold Header
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(GlMaroonDark.copy(alpha = 0.85f))
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = onBackClick,
                shape = CircleShape,
                color = GlMaroonDeep,
                border = BorderStroke(1.dp, GlGold),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "वापस जाएं",
                        tint = GlGoldLight
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "॥ श्री सनातनम् ॥",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = GlGoldBright
                    )
                )
                Text(
                    text = "SANATANAM QR SCANNER",
                    style = TextStyle(
                        fontFamily = CinzelDecorativeFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = GlGoldLight
                    )
                )
            }
        }

        // Gold Royal Corner Brackets + Animated Scan Laser Frame
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(250.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val corner = 34.dp.toPx()
                val stroke = 4.dp.toPx()
                val gold = Color(0xFFF4C430)

                // Top-left
                drawLine(gold, Offset(0f, 0f), Offset(corner, 0f), stroke, StrokeCap.Round)
                drawLine(gold, Offset(0f, 0f), Offset(0f, corner), stroke, StrokeCap.Round)
                // Top-right
                drawLine(gold, Offset(size.width, 0f), Offset(size.width - corner, 0f), stroke, StrokeCap.Round)
                drawLine(gold, Offset(size.width, 0f), Offset(size.width, corner), stroke, StrokeCap.Round)
                // Bottom-left
                drawLine(gold, Offset(0f, size.height), Offset(corner, size.height), stroke, StrokeCap.Round)
                drawLine(gold, Offset(0f, size.height), Offset(0f, size.height - corner), stroke, StrokeCap.Round)
                // Bottom-right
                drawLine(gold, Offset(size.width, size.height), Offset(size.width - corner, size.height), stroke, StrokeCap.Round)
                drawLine(gold, Offset(size.width, size.height), Offset(size.width, size.height - corner), stroke, StrokeCap.Round)

                // Animated laser line
                val y = 14f + (size.height - 28f) * laserProgress
                drawLine(
                    color = Color(0xFFFFE066),
                    start = Offset(12f, y),
                    end = Offset(size.width - 12f, y),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Bottom Status Pill & Action Bar (Gallery Picker + Flashlight)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(GlMaroonDark.copy(alpha = 0.88f))
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = GlMaroonDeep,
                border = BorderStroke(1.dp, GlGold.copy(alpha = 0.65f))
            ) {
                Text(
                    text = statusText,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 12.sp,
                        color = GlGoldLight
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlMaroonWarm),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = GlGoldLight)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("गैलरी से QR चुनें", color = GlGoldLight, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                }

                OutlinedButton(
                    onClick = {
                        val cam = boundCamera
                        if (cam != null && cam.cameraInfo.hasFlashUnit()) {
                            torchEnabled = !torchEnabled
                            cam.cameraControl.enableTorch(torchEnabled)
                        } else {
                            Toast.makeText(context, "फ़्लैशलाइट उपलब्ध नहीं है", Toast.LENGTH_SHORT).show()
                        }
                    },
                    border = BorderStroke(1.2.dp, GlGold),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        contentDescription = null,
                        tint = GlGoldLight
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (torchEnabled) "टॉर्च बंद" else "टॉर्च चालू",
                        color = GlGoldLight,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }
    }

    // Dialog for decoded external URL or plain book code text
    val modalText = detectedNonGranthalayText
    if (modalText != null) {
        val isHttp = modalText.startsWith("http://", ignoreCase = true) ||
            modalText.startsWith("https://", ignoreCase = true)
        AlertDialog(
            onDismissRequest = {
                detectedNonGranthalayText = null
                lastScannedValue = ""
            },
            containerColor = GlCreamBg,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = if (isHttp) "🔗 स्कैन किया गया लिंक" else "📖 स्कैन किया गया कोड",
                    style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = GlMaroonDeep)
                )
            },
            text = {
                Text(
                    text = modalText,
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = GlInkDark)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        detectedNonGranthalayText = null
                        if (isHttp) onExternalUrlDetected(modalText)
                        else onBookCodeDetected(modalText)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(if (isHttp) "लिंक खोलें" else "ग्रंथालय में खोजें", color = GlGoldLight)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = {
                        detectedNonGranthalayText = null
                        lastScannedValue = ""
                    },
                    shape = RoundedCornerShape(50)
                ) {
                    Text("पुनः स्कैन", color = GlMaroonDeep)
                }
            }
        )
    }
}

private fun createZxingQrReader(): MultiFormatReader {
    return MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.CHARACTER_SET to "UTF-8"
            )
        )
    }
}

private fun decodeQrFromImageProxy(reader: MultiFormatReader, image: ImageProxy): String? {
    return runCatching {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val data = ByteArray(buffer.remaining())
        buffer.get(data)
        val source = PlanarYUVLuminanceSource(
            data,
            image.width,
            image.height,
            0,
            0,
            image.width,
            image.height,
            false
        )
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        reader.decodeWithState(bitmap).text
    }.getOrNull()
}

private fun decodeQrFromUri(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        val rawBitmap: Bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val scaled = if (rawBitmap.width > 960 || rawBitmap.height > 960) {
            val ratio = minOf(960f / rawBitmap.width, 960f / rawBitmap.height)
            Bitmap.createScaledBitmap(
                rawBitmap,
                (rawBitmap.width * ratio).toInt().coerceAtLeast(1),
                (rawBitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else rawBitmap
        val intArray = IntArray(scaled.width * scaled.height)
        scaled.getPixels(intArray, 0, scaled.width, 0, 0, scaled.width, scaled.height)
        val source = RGBLuminanceSource(scaled.width, scaled.height, intArray)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        createZxingQrReader().decodeWithState(binaryBitmap).text
    }.getOrNull()
}
