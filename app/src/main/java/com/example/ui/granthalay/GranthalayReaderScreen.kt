package com.example.ui.granthalay

import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ads.AdMobBanner
import com.example.data.GranthalayBook
import com.example.data.GranthalayReaderBlock
import com.example.data.GranthalayReaderData
import com.example.data.GranthalayTocNode
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GranthalayReaderScreen(
    reader: GranthalayReaderData?,
    fallbackTitle: String,
    isLoading: Boolean,
    errorMessage: String?,
    recommendedBooks: List<GranthalayBook> = emptyList(),
    onBackClick: () -> Unit,
    onOpenDetailClick: (detailUrl: String, title: String, cover: String) -> Unit,
    onOpenRecommendedBook: (GranthalayBook) -> Unit = {},
    onRefresh: () -> Unit,
    onProgressChanged: (blockIndex: Int, totalBlocks: Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    BackHandler {
        if (drawerState.isOpen) {
            scope.launch { drawerState.close() }
        } else {
            onBackClick()
        }
    }

    var darkTheme by remember { mutableStateOf(false) }
    var horizontalMode by remember { mutableStateOf(false) }
    var fontSizeSp by remember { mutableIntStateOf(17) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var isSpeaking by remember { mutableStateOf(false) }
    var activeBlockIndex by remember(reader?.readUrl) { mutableIntStateOf(0) }

    val blocks = reader?.blocks.orEmpty()
    val pageChunks = remember(blocks) {
        if (blocks.isEmpty()) emptyList() else blocks.chunked(4)
    }

    val listState = rememberLazyListState()
    val pagerState = rememberPagerState(pageCount = { pageChunks.size.coerceAtLeast(1) })
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    // TextToSpeech engine lifecycle
    var ttsReady by remember { mutableStateOf(false) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }

    val speakBlockAt: (Int) -> Unit = remember(blocks, speechRate, reader?.langCode) {
        { idx ->
            val engine = ttsEngine
            if (engine == null || !ttsReady) {
                Toast.makeText(context, "वॉइस रीडर तैयार हो रहा है...", Toast.LENGTH_SHORT).show()
            } else if (idx in blocks.indices) {
                activeBlockIndex = idx
                isSpeaking = true
                val locale = if (reader?.langCode?.startsWith("en", ignoreCase = true) == true) {
                    Locale("en", "IN")
                } else {
                    Locale("hi", "IN")
                }
                engine.language = locale
                engine.setSpeechRate(speechRate)
                engine.speak(blocks[idx].text, TextToSpeech.QUEUE_FLUSH, null, "blk_$idx")
            }
        }
    }

    DisposableEffect(blocks, reader?.langCode) {
        var engineRef: TextToSpeech? = null
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) {
                val idx = utteranceId?.removePrefix("blk_")?.toIntOrNull() ?: return
                mainHandler.post {
                    if (!isSpeaking) return@post
                    val next = idx + 1
                    if (next in blocks.indices) {
                        activeBlockIndex = next
                        onProgressChanged(next, blocks.size)
                        val locale = if (reader?.langCode?.startsWith("en", ignoreCase = true) == true) {
                            Locale("en", "IN")
                        } else {
                            Locale("hi", "IN")
                        }
                        engineRef?.language = locale
                        engineRef?.setSpeechRate(speechRate)
                        engineRef?.speak(blocks[next].text, TextToSpeech.QUEUE_FLUSH, null, "blk_$next")
                    } else {
                        isSpeaking = false
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                mainHandler.post { isSpeaking = false }
            }
        })
        engineRef = tts
        ttsEngine = tts
        onDispose {
            isSpeaking = false
            tts.stop()
            tts.shutdown()
            ttsEngine = null
        }
    }

    val stopSpeaking: () -> Unit = {
        isSpeaking = false
        ttsEngine?.stop()
    }

    val jumpToBlock: (Int) -> Unit = { idx ->
        if (blocks.isNotEmpty()) {
            val safeIdx = idx.coerceIn(0, blocks.lastIndex)
            activeBlockIndex = safeIdx
            onProgressChanged(safeIdx, blocks.size)
            scope.launch {
                if (horizontalMode && pageChunks.isNotEmpty()) {
                    val targetPage = (safeIdx / 4).coerceIn(0, pageChunks.lastIndex)
                    pagerState.animateScrollToPage(targetPage)
                } else {
                    listState.animateScrollToItem(safeIdx)
                }
            }
        }
    }

    // Track scroll visibility progress in vertical or horizontal mode
    val visibleVerticalIdx by remember {
        derivedStateOf { listState.firstVisibleItemIndex }
    }
    LaunchedEffect(visibleVerticalIdx, horizontalMode, pagerState.currentPage, blocks.size) {
        if (blocks.isNotEmpty()) {
            val currentIdx = if (horizontalMode) {
                (pagerState.currentPage * 4).coerceIn(0, blocks.lastIndex)
            } else {
                visibleVerticalIdx.coerceIn(0, blocks.lastIndex)
            }
            if (!isSpeaking) {
                activeBlockIndex = currentIdx
            }
            onProgressChanged(currentIdx, blocks.size)
        }
    }

    // Auto-scroll active block into view when TTS advances
    LaunchedEffect(activeBlockIndex, isSpeaking) {
        if (isSpeaking && blocks.isNotEmpty()) {
            if (horizontalMode && pageChunks.isNotEmpty()) {
                val p = (activeBlockIndex / 4).coerceIn(0, pageChunks.lastIndex)
                if (p != pagerState.currentPage) pagerState.animateScrollToPage(p)
            } else {
                listState.animateScrollToItem(activeBlockIndex)
            }
        }
    }

    val bgColor = if (darkTheme) Color(0xFF1A110C) else GlCreamBg
    val surfaceColor = if (darkTheme) Color(0xFF281A13) else GlCardWhite
    val textColor = if (darkTheme) Color(0xFFF7E9CC) else GlInkDark
    val mutedColor = if (darkTheme) Color(0xFFCBB492) else GlInkMuted

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = reader?.canRead == true && (reader.tocTree.isNotEmpty()),
        drawerContent = {
            ReaderTocDrawerSheet(
                title = reader?.title ?: fallbackTitle,
                tocNodes = reader?.tocTree.orEmpty(),
                onSelectBlock = { blockIdx ->
                    scope.launch { drawerState.close() }
                    jumpToBlock(blockIdx)
                },
                onClose = { scope.launch { drawerState.close() } }
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .testTag("granthalay_reader_screen")
    ) {
        Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
            when {
                isLoading && reader == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = GlGoldBright)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = fallbackTitle.ifBlank { "ग्रंथ पाठ लोड हो रहा है..." },
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 14.sp, color = textColor)
                            )
                        }
                    }
                }
                errorMessage != null && reader == null -> {
                    GlCommonErrorRetryBox(message = errorMessage, onRetry = onRefresh)
                }
                reader != null && !reader.canRead -> {
                    // Clean Lock Gate matching read.php lock-wrap
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(GlCreamBg)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = GlCardWhite,
                            border = BorderStroke(1.5.dp, GlGoldBrush),
                            shadowElevation = 6.dp
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(shape = CircleShape, color = Color(0xFFFFF4D6), modifier = Modifier.size(68.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = GlMaroonDeep, modifier = Modifier.size(34.dp))
                                    }
                                }
                                Text(
                                    text = "🔒 यह ग्रंथ लॉक है",
                                    style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = GlMaroonDeep)
                                )
                                Text(
                                    text = reader.lockedMessage,
                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = GlInkDark, lineHeight = 20.sp),
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = {
                                        if (reader.detailUrl.isNotBlank()) {
                                            onOpenDetailClick(reader.detailUrl, reader.title, reader.coverUrl)
                                        } else {
                                            onBackClick()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(
                                        text = if (reader.displayPrice.isNotBlank()) "पुस्तक विवरण पर जाएँ एवं खरीदें (${reader.displayPrice})" else "पुस्तक विवरण पर जाएँ एवं खरीदें",
                                        color = GlGoldLight,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                OutlinedButton(
                                    onClick = onBackClick,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text("← वापस जाएं", color = GlMaroonDeep)
                                }
                            }
                        }
                    }
                }
                reader != null -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Imperial Reader Header
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(GlHeaderBrush)
                                .statusBarsPadding()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(onClick = onBackClick, modifier = Modifier.size(42.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "वापस", tint = GlGoldLight)
                                }
                                AsyncImage(
                                    model = ImageRequest.Builder(context).data(reader.coverUrl.ifBlank { PortalUrls.FALLBACK_LOGO }).crossfade(true).build(),
                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                    contentDescription = reader.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(width = 34.dp, height = 44.dp).clip(RoundedCornerShape(6.dp)).border(1.dp, GlGold, RoundedCornerShape(6.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reader.title,
                                        style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = GlGoldLight),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val progressPct = if (blocks.isNotEmpty()) (((activeBlockIndex + 1).toFloat() / blocks.size) * 100).toInt().coerceIn(1, 100) else 100
                                    Text(
                                        text = buildString {
                                            if (reader.bookCode.isNotBlank()) append("कोड: ${reader.bookCode} • ")
                                            append("पाठ $progressPct%")
                                        },
                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.5.sp, color = GlGold),
                                        maxLines = 1
                                    )
                                }
                                if (reader.tocTree.isNotEmpty()) {
                                    Surface(
                                        onClick = { scope.launch { drawerState.open() } },
                                        shape = RoundedCornerShape(10.dp),
                                        color = GlMaroonDark,
                                        border = BorderStroke(1.dp, GlGold),
                                        modifier = Modifier.testTag("gl_reader_toc_btn")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.Menu, contentDescription = "अध्याय सूची", tint = GlGoldLight, modifier = Modifier.size(16.dp))
                                            Text("TOC", color = GlGoldLight, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            // Sub-bar: Scroll Mode Toggle, Theme Toggle, Speech Rate & Detail Link
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(GlMaroonDark.copy(alpha = 0.72f))
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ReaderSubChip(
                                    label = if (horizontalMode) "↔️ Left-Right Scroll" else "↕️ Up-Down Scroll",
                                    onClick = { horizontalMode = !horizontalMode }
                                )
                                ReaderSubChip(
                                    label = if (darkTheme) "☀️ Light" else "🌙 Dark",
                                    onClick = { darkTheme = !darkTheme }
                                )
                                ReaderSubChip(
                                    label = "🗣️ ${speechRate}x",
                                    onClick = {
                                        val rates = listOf(0.75f, 1.0f, 1.25f, 1.5f, 1.8f)
                                        val next = rates[(rates.indexOfFirst { it == speechRate }.let { if (it < 0) 1 else (it + 1) % rates.size })]
                                        speechRate = next
                                        if (isSpeaking) speakBlockAt(activeBlockIndex)
                                    }
                                )
                                if (reader.detailUrl.isNotBlank()) {
                                    ReaderSubChip(
                                        label = "← Detail",
                                        onClick = { onOpenDetailClick(reader.detailUrl, reader.title, reader.coverUrl) }
                                    )
                                }
                            }
                        }

                        // Content Body
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            if (blocks.isEmpty()) {
                                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "इस ग्रंथ की पाठ सामग्री अभी उपलब्ध नहीं है।",
                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 14.sp, color = mutedColor),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else if (horizontalMode) {
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize()
                                ) { pageIdx ->
                                    val chunk = pageChunks.getOrElse(pageIdx) { emptyList() }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(rememberScrollState())
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "पृष्ठ ${pageIdx + 1} / ${pageChunks.size}",
                                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = mutedColor),
                                            modifier = Modifier.align(Alignment.End)
                                        )
                                            chunk.forEach { blk ->
                                                ReaderBlockView(
                                                    block = blk,
                                                    fontSizeSp = fontSizeSp,
                                                    isHighlighted = isSpeaking && activeBlockIndex == blk.index,
                                                    darkTheme = darkTheme,
                                                    textColor = textColor,
                                                    surfaceColor = surfaceColor,
                                                    onClick = { speakBlockAt(blk.index) }
                                                )
                                            }
                                            if (pageIdx == pageChunks.lastIndex && recommendedBooks.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(6.dp))
                                                ReaderEndRecommendationsCard(
                                                    recommendedBooks = recommendedBooks,
                                                    darkTheme = darkTheme,
                                                    surfaceColor = surfaceColor,
                                                    textColor = textColor,
                                                    mutedColor = mutedColor,
                                                    onOpenRecommendedBook = onOpenRecommendedBook
                                                )
                                            }
                                        }
                                    }
                                } else {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(blocks, key = { it.id + "_" + it.index }) { blk ->
                                        ReaderBlockView(
                                            block = blk,
                                            fontSizeSp = fontSizeSp,
                                            isHighlighted = isSpeaking && activeBlockIndex == blk.index,
                                            darkTheme = darkTheme,
                                            textColor = textColor,
                                            surfaceColor = surfaceColor,
                                            onClick = { speakBlockAt(blk.index) }
                                        )
                                    }
                                    if (recommendedBooks.isNotEmpty()) {
                                        item(key = "reader_end_recs") {
                                            ReaderEndRecommendationsCard(
                                                recommendedBooks = recommendedBooks,
                                                darkTheme = darkTheme,
                                                surfaceColor = surfaceColor,
                                                textColor = textColor,
                                                mutedColor = mutedColor,
                                                onOpenRecommendedBook = onOpenRecommendedBook
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Bottom Control Bar matching `< | A+ | 🔊 | A- | >` + non-intrusive bottom Banner
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            Surface(
                                color = GlHeaderBrush.let { GlMaroonDark },
                                border = BorderStroke(1.dp, GlGoldBrush),
                                shadowElevation = 10.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    ReaderBottomControlBtn(
                                        label = "‹",
                                        onClick = {
                                            val prev = (activeBlockIndex - 1).coerceAtLeast(0)
                                            jumpToBlock(prev)
                                            if (isSpeaking) speakBlockAt(prev)
                                        }
                                    )
                                    ReaderBottomControlBtn(
                                        label = "A+",
                                        onClick = { if (fontSizeSp < 28) fontSizeSp += 2 }
                                    )
                                    // Center TTS Play/Stop button
                                    Surface(
                                        onClick = {
                                            if (isSpeaking) stopSpeaking() else speakBlockAt(activeBlockIndex)
                                        },
                                        shape = CircleShape,
                                        color = if (isSpeaking) GlGoldBright else GlMaroonWarm,
                                        border = BorderStroke(1.5.dp, GlGoldLight),
                                        modifier = Modifier.size(48.dp).testTag("gl_reader_tts_btn")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = if (isSpeaking) "बोलना बंद करें" else "बोलकर सुनाएं",
                                                tint = if (isSpeaking) GlMaroonDark else GlGoldLight
                                            )
                                        }
                                    }
                                    ReaderBottomControlBtn(
                                        label = "A-",
                                        onClick = { if (fontSizeSp > 12) fontSizeSp -= 2 }
                                    )
                                    ReaderBottomControlBtn(
                                        label = "›",
                                        onClick = {
                                            val next = (activeBlockIndex + 1).coerceAtMost((blocks.lastIndex).coerceAtLeast(0))
                                            jumpToBlock(next)
                                            if (isSpeaking) speakBlockAt(next)
                                        }
                                    )
                                }
                            }

                            AdMobBanner(
                                backgroundColor = bgColor,
                                dividerColor = GlGold.copy(alpha = 0.35f),
                                testTag = "granthalay_reader_ad_banner"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderSubChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = GlMaroonDeep,
        border = BorderStroke(0.9.dp, GlGold.copy(alpha = 0.7f))
    ) {
        Text(
            text = label,
            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = GlGoldLight),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ReaderBottomControlBtn(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = GlMaroonDeep,
        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f)),
        modifier = Modifier.defaultMinSize(minWidth = 50.dp, minHeight = 48.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GlGoldLight)
            )
        }
    }
}

@Composable
private fun ReaderBlockView(
    block: GranthalayReaderBlock,
    fontSizeSp: Int,
    isHighlighted: Boolean,
    darkTheme: Boolean,
    textColor: Color,
    surfaceColor: Color,
    onClick: () -> Unit
) {
    val highlightBg = if (isHighlighted) {
        if (darkTheme) Color(0xFF472C19) else Color(0xFFFFF2C6)
    } else Color.Transparent

    val modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
        .background(highlightBg)
        .then(if (isHighlighted) Modifier.border(1.dp, GlGoldBright, RoundedCornerShape(10.dp)) else Modifier)
        .clickable(onClick = onClick)
        .padding(horizontal = 8.dp, vertical = 6.dp)

    when (block.tag.lowercase()) {
        "h1" -> {
            Column(modifier = modifier) {
                Text(
                    text = block.text,
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (fontSizeSp + 6).sp,
                        lineHeight = (fontSizeSp * 1.6f + 6).sp,
                        color = if (darkTheme) GlGoldBright else GlMaroonDeep
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(color = GlGoldBrush.let { GlGold }, thickness = 1.5.dp)
            }
        }
        "h2" -> {
            Text(
                text = block.text,
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (fontSizeSp + 4).sp,
                    lineHeight = (fontSizeSp * 1.5f + 4).sp,
                    color = if (darkTheme) GlGoldLight else GlMaroonWarm
                ),
                modifier = modifier
            )
        }
        "h3", "h4" -> {
            Text(
                text = block.text,
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (fontSizeSp + 2).sp,
                    lineHeight = (fontSizeSp * 1.5f + 2).sp,
                    color = if (darkTheme) GlGold else GlMaroonDeep
                ),
                modifier = modifier
            )
        }
        "quote" -> {
            Surface(
                onClick = onClick,
                shape = RoundedCornerShape(12.dp),
                color = if (isHighlighted) highlightBg else surfaceColor,
                border = BorderStroke(1.dp, GlGold.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(modifier = Modifier.width(4.dp).height(42.dp).background(GlGoldBright, RoundedCornerShape(2.dp)))
                    Text(
                        text = block.text,
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontStyle = FontStyle.Italic,
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.6f).sp,
                            color = textColor
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        else -> {
            Text(
                text = block.text,
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.65f).sp,
                    color = textColor
                ),
                modifier = modifier
            )
        }
    }
}

@Composable
private fun ReaderTocDrawerSheet(
    title: String,
    tocNodes: List<GranthalayTocNode>,
    onSelectBlock: (Int) -> Unit,
    onClose: () -> Unit
) {
    val expandedMap = remember(tocNodes) { mutableStateMapOf<String, Boolean>() }

    ModalDrawerSheet(
        drawerContainerColor = GlCreamBg,
        modifier = Modifier.widthIn(max = 310.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GlHeaderBrush)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("📑 विषय-सूची (TOC)", color = GlGoldBright, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(title, color = GlGoldLight, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = onClose, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "बंद करें", tint = GlGoldLight)
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxHeight().weight(1f),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(tocNodes, key = { it.id }) { node ->
                    TocNodeBranch(
                        node = node,
                        depth = 0,
                        expandedMap = expandedMap,
                        onSelectBlock = onSelectBlock
                    )
                }
            }
        }
    }
}

@Composable
private fun TocNodeBranch(
    node: GranthalayTocNode,
    depth: Int,
    expandedMap: MutableMap<String, Boolean>,
    onSelectBlock: (Int) -> Unit
) {
    val hasChildren = node.children.isNotEmpty()
    val expanded = expandedMap[node.id] ?: true

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable { onSelectBlock(node.blockIndex) }
                .padding(start = (depth * 14).dp, top = 7.dp, bottom = 7.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasChildren) {
                IconButton(
                    onClick = { expandedMap[node.id] = !expanded },
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.KeyboardArrowDown else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = GlMaroonDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = node.title,
                style = TextStyle(
                    fontFamily = if (depth == 0) TiroDevanagariFontFamily else PoppinsFontFamily,
                    fontWeight = if (depth <= 1) FontWeight.Bold else FontWeight.Medium,
                    fontSize = (14 - depth).coerceAtLeast(11).sp,
                    color = if (depth == 0) GlMaroonDeep else GlInkDark
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
        if (hasChildren && expanded) {
            node.children.forEach { child ->
                TocNodeBranch(
                    node = child,
                    depth = (depth + 1).coerceAtMost(3),
                    expandedMap = expandedMap,
                    onSelectBlock = onSelectBlock
                )
            }
        }
    }
}

@Composable
private fun ReaderEndRecommendationsCard(
    recommendedBooks: List<GranthalayBook>,
    darkTheme: Boolean,
    surfaceColor: Color,
    textColor: Color,
    mutedColor: Color,
    onOpenRecommendedBook: (GranthalayBook) -> Unit
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = surfaceColor,
        border = BorderStroke(1.2.dp, GlGoldBrush),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 12.dp)
            .testTag("gl_reader_end_recommendations")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "📖 यह पुस्तक पूरी हुई! आगे ये पुस्तकें पढ़ें",
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    lineHeight = 23.sp,
                    color = if (darkTheme) GlGoldLight else GlMaroonDeep
                )
            )
            Text(
                text = "आपकी पठन रुचि के अनुसार ग्रंथालय की अगली श्रेष्ठ पुस्तकें:",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = mutedColor
                )
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(recommendedBooks, key = { "rend_" + it.bookUrl + "_" + it.id }) { book ->
                    Surface(
                        onClick = { onOpenRecommendedBook(book) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (darkTheme) Color(0xFF332219) else GlCreamBg,
                        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.75f))
                    ) {
                        Column(
                            modifier = Modifier
                                .width(126.dp)
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    .aspectRatio(0.75f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GlCardWarmTint)
                            )
                            Text(
                                text = book.title,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                    color = textColor
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                minLines = 2
                            )
                            if (book.bookCode.isNotBlank()) {
                                Text(
                                    text = "कोड: ${book.bookCode}",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 10.sp,
                                        color = if (darkTheme) GlGold else GlMaroonWarm
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = GlMaroonDeep,
                                border = BorderStroke(0.8.dp, GlGold)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "पढ़ें →",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            color = GlGoldLight
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
