package com.example.ui.granthalay

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ads.AdController
import com.example.ads.AdPlacement
import com.example.ads.NativeAdStyle
import com.example.ads.SanatanamNativeAd
import com.example.data.GranthalayBook
import com.example.data.GranthalayBookDetail
import com.example.data.GranthalayCategoryBlock
import com.example.data.GranthalayCategoryItem
import com.example.data.GranthalayIntroBlock
import com.example.data.GranthalayParsers
import com.example.data.GranthalayPreviewTarget
import com.example.data.GranthalayPurchaseResult
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

@Composable
fun GranthalayBookDetailScreen(
    detail: GranthalayBookDetail?,
    fallbackTitle: String,
    isLoading: Boolean,
    errorMessage: String?,
    purchaseStep: PurchaseModalStep,
    purchaseResult: GranthalayPurchaseResult?,
    extraEndlessRows: List<GranthalayCategoryBlock> = emptyList(),
    extraRecommendedBooks: List<GranthalayBook> = emptyList(),
    onRefresh: () -> Unit,
    onOpenReader: (readUrl: String, detailUrl: String, title: String, cover: String) -> Unit,
    onOpenCategory: (GranthalayCategoryItem) -> Unit,
    onProfilePreview: (GranthalayPreviewTarget) -> Unit,
    onOpenRelatedBook: (GranthalayBook) -> Unit,
    onOpenPdfOrExternal: (String) -> Unit,
    onOpenBuyModal: () -> Unit,
    onDismissBuyModal: () -> Unit,
    onConfirmBuyBook: () -> Unit,
    onOpenInrWallet: () -> Unit,
    onRequireLogin: () -> Unit = {},
    onOpenHomePinsManager: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeMediaIndex by remember(detail?.bookUrl) { mutableIntStateOf(0) }
    var activeTabIndex by remember(detail?.bookUrl) { mutableIntStateOf(0) }
    var lightboxImageUrl by remember { mutableStateOf<String?>(null) }
    var showHomePinDialog by remember(detail?.bookUrl) { mutableStateOf(false) }

    val shareBook: () -> Unit = {
        if (detail != null) {
            scope.launch {
                val shareBody = detail.shareText.ifBlank {
                    "🙏 श्री सनातनम् ग्रंथालय 🙏\n📖 ${detail.title}\n🔗 ${detail.shareUrl.ifBlank { detail.bookUrl }}"
                }
                val imgUrl = detail.bannerUrl.ifBlank { detail.coverUrl }
                val uri = if (imgUrl.isNotBlank()) {
                    withContext(Dispatchers.IO) {
                        runCatching {
                            val client = SanatanamNetworkClient.okHttpClient(context)
                            client.newCall(Request.Builder().url(imgUrl).get().build()).execute().use { resp ->
                                if (!resp.isSuccessful) return@runCatching null
                                val bytes = resp.body?.bytes() ?: return@runCatching null
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.recycle()
                                val dir = File(context.cacheDir, "shared_books").apply { mkdirs() }
                                val file = File(dir, "book_share.jpg")
                                FileOutputStream(file).use { it.write(bytes) }
                                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                            }
                        }.getOrNull()
                    }
                } else null

                val intent = if (uri != null) {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "image/*"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, detail.title)
                        putExtra(Intent.EXTRA_TEXT, shareBody)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                } else {
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, detail.title)
                        putExtra(Intent.EXTRA_TEXT, shareBody)
                    }
                }
                runCatching { context.startActivity(Intent.createChooser(intent, "ग्रंथ साझा करें")) }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GlCreamBg)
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
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = GlInkDark)
                        )
                    }
                }
            }
            errorMessage != null && detail == null -> {
                GlCommonErrorRetryBox(message = errorMessage, onRetry = onRefresh)
            }
            detail != null -> {
                val readUrlResolved = detail.readActionUrl.ifBlank {
                    detail.bookUrl.trimEnd('/') + "/read/"
                }
                val walletClean = remember(detail.viewerWalletFormatted) {
                    GranthalayParsers.stripRupeePrefix(detail.viewerWalletFormatted).ifBlank { "0.00" }
                }
                val priceDisplay = remember(detail.priceLabel, detail.priceNum, detail.isFree) {
                    detail.priceLabel.ifBlank {
                        if (detail.isFree) "निःशुल्क" else "₹${GranthalayParsers.formatCleanAmount(detail.priceNum)}"
                    }
                }
                val allEndlessRows = remember(detail.endlessCategoryRows, extraEndlessRows) {
                    (detail.endlessCategoryRows + extraEndlessRows)
                        .distinctBy { it.categoryCode.ifBlank { it.title } + "|" + it.categoryUrl }
                        .filter { it.books.isNotEmpty() }
                }
                val continuousBooks = remember(detail.relatedBooks, extraRecommendedBooks) {
                    (detail.relatedBooks + extraRecommendedBooks)
                        .distinctBy { it.bookUrl.ifBlank { it.slug.ifBlank { it.title } } }
                }
                val tabs = remember(detail.otherKhands) {
                    buildList {
                        add("📜 विस्तृत ग्रंथ परिचय")
                        add("✍️ लेखक एवं योगदानकर्ता")
                        add("🏛️ प्रकाशक एवं संस्था")
                        if (detail.otherKhands.isNotEmpty()) add("📚 अन्य खंड (${detail.otherKhands.size})")
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Sacred Ribbon
                        item(key = "sacred_ribbon") {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = GlMaroonDeep,
                                border = BorderStroke(1.dp, GlGoldBrush)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "📖 केवल ई-बुक डिजिटल पाठ",
                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, color = GlGoldLight)
                                    )
                                    if (detail.bookCode.isNotBlank()) {
                                        Surface(shape = RoundedCornerShape(50), color = GlMaroonDark, border = BorderStroke(0.8.dp, GlGold)) {
                                            Text(
                                                text = "कोड: ${detail.bookCode}",
                                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.sp, color = GlGoldLight),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Multi-Media Showcase Carousel (Cover, Back, Banner, Video)
                        item(key = "media_stage") {
                            val mediaList = detail.mediaItems
                            val activeItem = mediaList.getOrNull(activeMediaIndex)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(250.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(GlMaroonDark)
                                        .border(1.5.dp, GlGoldBrush, RoundedCornerShape(18.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (activeItem?.type == "video" && activeItem.src.isNotBlank()) {
                                        AndroidView(
                                            factory = { ctx ->
                                                VideoView(ctx).apply {
                                                    val mc = MediaController(ctx)
                                                    mc.setAnchorView(this)
                                                    setMediaController(mc)
                                                    setVideoURI(Uri.parse(activeItem.src))
                                                    start()
                                                }
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        val imgSrc = activeItem?.src?.ifBlank { detail.coverUrl } ?: detail.coverUrl
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .clickable { if (imgSrc.isNotBlank()) lightboxImageUrl = imgSrc },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AsyncImage(
                                                model = ImageRequest.Builder(context)
                                                    .data(imgSrc.ifBlank { PortalUrls.FALLBACK_LOGO })
                                                    .crossfade(true)
                                                    .build(),
                                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                                contentDescription = detail.title,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize().padding(6.dp)
                                            )
                                            Surface(
                                                shape = CircleShape,
                                                color = GlMaroonDark.copy(alpha = 0.7f),
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.ZoomIn,
                                                    contentDescription = "ज़ूम करें",
                                                    tint = GlGoldLight,
                                                    modifier = Modifier.padding(6.dp).size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (mediaList.size > 1) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        mediaList.forEachIndexed { idx, item ->
                                            val selected = idx == activeMediaIndex
                                            Surface(
                                                onClick = { activeMediaIndex = idx },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) GlMaroonDeep else GlCardWhite,
                                                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) GlGoldBright else GlGold)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    if (item.type == "video") {
                                                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = if (selected) GlGoldLight else GlMaroonDeep, modifier = Modifier.size(16.dp))
                                                    }
                                                    Text(
                                                        text = item.label.ifBlank { "मीडिया ${idx + 1}" },
                                                        style = TextStyle(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 11.5.sp,
                                                            color = if (selected) GlGoldLight else GlInkDark
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Title, Book Type, Tagline & Category Chips
                        item(key = "title_meta") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (detail.bookTypeLabel.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(50), color = GlCardWarmTint, border = BorderStroke(1.dp, GlGold)) {
                                        Text(
                                            text = detail.bookTypeLabel,
                                            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = GlMaroonDeep),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = detail.title,
                                    style = TextStyle(
                                        fontFamily = TiroDevanagariFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        lineHeight = 28.sp,
                                        color = GlInkDark
                                    )
                                )
                                if (detail.tagline.isNotBlank()) {
                                    Text(
                                        text = detail.tagline,
                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, color = GlInkMuted, lineHeight = 19.sp)
                                    )
                                }
                                val heroContributor = detail.contributors.firstOrNull()
                                val heroAuthorName = detail.authorName.ifBlank { heroContributor?.name.orEmpty() }
                                if (heroAuthorName.isNotBlank()) {
                                    Surface(
                                        onClick = {
                                            onProfilePreview(
                                                GranthalayPreviewTarget(
                                                    name = heroContributor?.name?.ifBlank { heroAuthorName } ?: heroAuthorName,
                                                    roleOrType = heroContributor?.role?.ifBlank { "लेखक एवं योगदानकर्ता" } ?: "लेखक",
                                                    photoUrl = heroContributor?.photoUrl.orEmpty(),
                                                    profileUrl = heroContributor?.profileUrl?.ifBlank { detail.authorProfileUrl }
                                                        ?: detail.authorProfileUrl
                                                )
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = GlCardWarmTint,
                                        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.85f)),
                                        modifier = Modifier.testTag("gl_book_hero_author")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "✍️ लेखक: $heroAuthorName",
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 12.sp,
                                                    color = GlMaroonDeep
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Text(
                                                text = "प्रोफ़ाइल →",
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.sp,
                                                    color = GlMaroonWarm
                                                )
                                            )
                                        }
                                    }
                                }
                                if (detail.categoryChips.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        detail.categoryChips.forEach { cat ->
                                            Surface(
                                                onClick = { onOpenCategory(cat) },
                                                shape = RoundedCornerShape(50),
                                                color = GlCardWhite,
                                                border = BorderStroke(1.dp, GlGold)
                                            ) {
                                                Text(
                                                    text = cat.nameHi,
                                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, color = GlMaroonDeep),
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Quick Stats Row (भाषा, कुल पृष्ठ / शब्द, मूल्य)
                        item(key = "quick_stats") {
                            val pagesAndWords = remember(detail.pageCountText, detail.wordCountText) {
                                listOf(detail.pageCountText, detail.wordCountText)
                                    .filter { it.isNotBlank() }
                                    .distinct()
                                    .joinToString(" • ")
                                    .ifBlank { "डिजिटल" }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DetailStatCard("भाषा", detail.languageLabel.ifBlank { "हिन्दी" }, Modifier.weight(1f))
                                DetailStatCard("कुल पृष्ठ", pagesAndWords, Modifier.weight(1f))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = GlCardWhite,
                                    border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f)),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("मूल्य", style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.sp, lineHeight = 14.sp, color = GlInkMuted))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = priceDisplay,
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    lineHeight = 18.sp,
                                                    color = if (detail.isFree) GlFreeGreen else GlMaroonDeep
                                                )
                                            )
                                            if (detail.originalPriceText.isNotBlank()) {
                                                Text(
                                                    text = detail.originalPriceText,
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontSize = 10.sp,
                                                        lineHeight = 14.sp,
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

                        // Main CTA + Live Wallet Balance Card
                        item(key = "main_cta") {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = GlCardWhite,
                                border = BorderStroke(1.2.dp, GlGold),
                                shadowElevation = 3.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (detail.canReadBook) {
                                        Button(
                                            onClick = { onOpenReader(readUrlResolved, detail.bookUrl, detail.title, detail.coverUrl) },
                                            colors = ButtonDefaults.buttonColors(containerColor = GlFreeGreen),
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp)
                                        ) {
                                            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = Color.White)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("📖 अभी पढ़ें (Read Now)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 22.sp)
                                        }
                                    } else {
                                        Button(
                                            onClick = onOpenBuyModal,
                                            colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                                            shape = RoundedCornerShape(14.dp),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 50.dp)
                                                .testTag("gl_buy_book_btn")
                                        ) {
                                            Icon(Icons.Rounded.ShoppingCart, contentDescription = null, tint = GlGoldLight)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "🛒 पुस्तक खरीदें — $priceDisplay",
                                                color = GlGoldLight,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                lineHeight = 21.sp
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = GlMaroonDeep, modifier = Modifier.size(16.dp))
                                                Text(
                                                    text = "आपका वॉलेट शेष: ₹$walletClean",
                                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 17.sp, color = GlInkDark)
                                                )
                                            }
                                            Text(
                                                text = "+ पैसे जोड़ें",
                                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 17.sp, color = GlMaroonDeep),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable(onClick = onOpenInrWallet)
                                                    .padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = shareBook,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, GlGold),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                            modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(Icons.Rounded.Share, contentDescription = null, tint = GlMaroonDeep, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("शेयर करें", color = GlMaroonDeep, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, lineHeight = 18.sp)
                                        }
                                        if (detail.pdfUrl.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = { onOpenPdfOrExternal(detail.pdfUrl) },
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, GlMaroonDeep),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                            ) {
                                                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, tint = GlMaroonDeep, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("PDF खोलें", color = GlMaroonDeep, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, lineHeight = 18.sp)
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { showHomePinDialog = true },
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.2.dp, GlGold),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("gl_add_to_home_btn")
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, contentDescription = null, tint = GlMaroonDeep, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "📱 होम स्क्रीन पर जोड़ें (Shortcut / Widget)",
                                            color = GlMaroonDeep,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                            }
                        }

                        // Related Deities Section
                        if (detail.deities.isNotEmpty()) {
                            item(key = "related_deities") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "🙏 संबंधित देवी-देवता",
                                        style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = GlMaroonDeep)
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(detail.deities, key = { it.name + it.profileUrl }) { deity ->
                                            Surface(
                                                onClick = {
                                                    onProfilePreview(
                                                        GranthalayPreviewTarget(
                                                            name = deity.name,
                                                            roleOrType = "संबंधित देवी-देवता",
                                                            photoUrl = deity.photoUrl,
                                                            profileUrl = deity.profileUrl
                                                        )
                                                    )
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                color = GlCardWhite,
                                                border = BorderStroke(1.dp, GlGold)
                                            ) {
                                                Column(
                                                    modifier = Modifier.width(96.dp).padding(8.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context).data(deity.photoUrl.ifBlank { PortalUrls.FALLBACK_LOGO }).crossfade(true).build(),
                                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                                        contentDescription = deity.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(54.dp).clip(CircleShape).border(1.5.dp, GlGoldBrush, CircleShape)
                                                    )
                                                    Text(
                                                        text = deity.name,
                                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = GlInkDark),
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 4 Tabs Header
                        item(key = "tabs_bar") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                tabs.forEachIndexed { idx, label ->
                                    val selected = idx == activeTabIndex
                                    Surface(
                                        onClick = { activeTabIndex = idx },
                                        shape = RoundedCornerShape(50),
                                        color = if (selected) GlMaroonDeep else GlCardWhite,
                                        border = BorderStroke(1.dp, GlGold)
                                    ) {
                                        Text(
                                            text = label,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = if (selected) GlGoldLight else GlMaroonDeep
                                            ),
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Tab Content
                        item(key = "tab_content_$activeTabIndex") {
                            when (activeTabIndex) {
                                0 -> {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = GlCardWhite,
                                        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.55f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp)
                                                .testTag("gl_book_intro_preview"),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            RichIntroBlocksView(
                                                blocks = detail.introBlocks,
                                                fallbackText = detail.description
                                            )
                                            if (detail.chapters.isNotEmpty()) {
                                                HorizontalDivider(color = GlGold.copy(alpha = 0.4f))
                                                Text(
                                                    text = "📑 अध्याय सूची (${detail.chapters.size})",
                                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = GlMaroonDeep)
                                                )
                                                detail.chapters.forEach { ch ->
                                                    Surface(
                                                        onClick = { onOpenReader(ch.url, detail.bookUrl, ch.title, detail.coverUrl) },
                                                        shape = RoundedCornerShape(10.dp),
                                                        color = GlCardWarmTint,
                                                        border = BorderStroke(0.8.dp, GlGold)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(ch.title, fontSize = 13.sp, color = GlInkDark, modifier = Modifier.weight(1f))
                                                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = GlMaroonDeep, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                1 -> {
                                    if (detail.contributors.isEmpty() && detail.authorName.isBlank()) {
                                        Surface(shape = RoundedCornerShape(14.dp), color = GlCardWhite) {
                                            Text("लेखक जानकारी उपलब्ध नहीं है।", modifier = Modifier.fillMaxWidth().padding(16.dp), color = GlInkMuted)
                                        }
                                    } else {
                                        Column(
                                            modifier = Modifier.testTag("gl_book_authors_panel"),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            val list = detail.contributors.ifEmpty {
                                                listOf(com.example.data.GranthalayContributor(name = detail.authorName, role = "लेखक", profileUrl = detail.authorProfileUrl))
                                            }
                                            list.forEach { c ->
                                                Surface(
                                                    onClick = {
                                                        onProfilePreview(
                                                            GranthalayPreviewTarget(
                                                                name = c.name,
                                                                roleOrType = c.role.ifBlank { "लेखक एवं योगदानकर्ता" },
                                                                photoUrl = c.photoUrl,
                                                                profileUrl = c.profileUrl
                                                            )
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = GlCardWhite,
                                                    border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .defaultMinSize(minHeight = 64.dp)
                                                            .padding(12.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        AsyncImage(
                                                            model = ImageRequest.Builder(context).data(c.photoUrl.ifBlank { PortalUrls.FALLBACK_LOGO }).crossfade(true).build(),
                                                            imageLoader = SanatanamNetworkClient.imageLoader(context),
                                                            error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                                            contentDescription = c.name,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.size(54.dp).clip(CircleShape).border(1.2.dp, GlGoldBrush, CircleShape)
                                                        )
                                                        Spacer(modifier = Modifier.width(12.dp))
                                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                            if (c.role.isNotBlank()) {
                                                                Text(c.role, fontSize = 11.sp, color = GlMaroonWarm, fontWeight = FontWeight.SemiBold)
                                                            }
                                                            Text(c.name, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = GlInkDark)
                                                            if (c.bio.isNotBlank()) {
                                                                Text(c.bio, fontSize = 12.sp, color = GlInkMuted, lineHeight = 17.sp)
                                                            }
                                                            Text(
                                                                text = "संगम प्रोफ़ाइल देखें →",
                                                                style = TextStyle(
                                                                    fontFamily = PoppinsFontFamily,
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    fontSize = 11.sp,
                                                                    color = GlMaroonDeep
                                                                )
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                2 -> {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = GlCardWhite,
                                        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(14.dp)
                                                .testTag("gl_book_publisher_panel"),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (detail.publisherBannerUrl.isNotBlank()) {
                                                AsyncImage(
                                                    model = ImageRequest.Builder(context).data(detail.publisherBannerUrl).crossfade(true).build(),
                                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                                    contentDescription = detail.publisherName.ifBlank { "प्रकाशक संस्था" },
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(110.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .border(1.dp, GlGold, RoundedCornerShape(12.dp))
                                                )
                                            }
                                            if (detail.publisherName.isNotBlank() || detail.publisherProfileUrl.isNotBlank()) {
                                                val effectivePubName = detail.publisherName.ifBlank { "श्री सनातनम् प्रकाशन" }
                                                val effectivePubRole = detail.publisherRole.ifBlank { "प्रकाशक संस्था" }
                                                val openSansthaProfile: () -> Unit = {
                                                    onProfilePreview(
                                                        GranthalayPreviewTarget(
                                                            name = effectivePubName,
                                                            roleOrType = effectivePubRole,
                                                            photoUrl = detail.publisherPhotoUrl.ifBlank { detail.publisherBannerUrl },
                                                            profileUrl = detail.publisherProfileUrl.ifBlank { PortalUrls.SAMITI_PROFILE }
                                                        )
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(onClick = openSansthaProfile),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context)
                                                            .data(detail.publisherPhotoUrl.ifBlank { detail.publisherBannerUrl }.ifBlank { PortalUrls.FALLBACK_LOGO })
                                                            .crossfade(true)
                                                            .build(),
                                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                                        contentDescription = effectivePubName,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(48.dp).clip(CircleShape).border(1.2.dp, GlGoldBrush, CircleShape)
                                                    )
                                                    Spacer(modifier = Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(effectivePubRole, fontSize = 11.sp, color = GlInkMuted)
                                                        Text(effectivePubName, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = GlMaroonDeep)
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = openSansthaProfile,
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, GlMaroonDeep),
                                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .testTag("gl_publisher_profile_btn")
                                                ) {
                                                    Text(
                                                        text = "संस्था प्रोफ़ाइल देखें →",
                                                        style = TextStyle(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            color = GlMaroonDeep
                                                        )
                                                    )
                                                }
                                            }
                                            if (detail.metadataRows.isNotEmpty()) {
                                                HorizontalDivider(color = GlGold.copy(alpha = 0.4f))
                                                detail.metadataRows.forEach { row ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(row.label, fontSize = 12.sp, color = GlInkMuted, modifier = Modifier.weight(0.45f))
                                                        Text(row.value, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = GlInkDark, textAlign = TextAlign.End, modifier = Modifier.weight(0.55f))
                                                    }
                                                }
                                            } else if (detail.publisherName.isBlank() && detail.publisherProfileUrl.isBlank()) {
                                                Text("श्री सनातनम् प्रकाशन द्वारा डिजिटल संस्करण।", fontSize = 13.sp, color = GlInkMuted)
                                            }
                                        }
                                    }
                                }
                                3 -> {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        detail.otherKhands.forEach { kh ->
                                            Surface(
                                                onClick = { onOpenRelatedBook(kh) },
                                                shape = RoundedCornerShape(14.dp),
                                                color = GlCardWhite,
                                                border = BorderStroke(1.dp, GlGold)
                                            ) {
                                                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context).data(kh.coverUrl.ifBlank { PortalUrls.FALLBACK_LOGO }).crossfade(true).build(),
                                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                                        contentDescription = kh.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(width = 48.dp, height = 66.dp).clip(RoundedCornerShape(8.dp))
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        if (kh.tagline.isNotBlank()) Text(kh.tagline, fontSize = 10.5.sp, color = GlMaroonWarm, fontWeight = FontWeight.Bold)
                                                        Text(kh.title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = GlInkDark)
                                                        if (kh.priceText.isNotBlank()) Text(kh.priceText, fontSize = 11.sp, color = if (kh.isFree) GlFreeGreen else GlMaroonDeep)
                                                    }
                                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = GlMaroonDeep)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (AdController.isPlacementAllowed(
                                placement = AdPlacement.GRANTHALAY_BOOK_DETAIL,
                                hasContent = detail.title.isNotBlank()
                            )
                        ) {
                            item(key = "book_detail_native_ad") {
                                SanatanamNativeAd(
                                    placement = AdPlacement.GRANTHALAY_BOOK_DETAIL,
                                    slotKey = AdController.slotKey(
                                        placement = AdPlacement.GRANTHALAY_BOOK_DETAIL,
                                        itemIndexZeroBased = 0,
                                        scopeId = detail.slug.ifBlank { detail.title }
                                    ),
                                    style = NativeAdStyle.LISTING_COMPACT,
                                    hasContent = detail.title.isNotBlank(),
                                    testTag = "granthalay_detail_native_ad",
                                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                )
                            }
                        }

                        // Endless Category Carousels + Continuous Recommendations (never ends abruptly)
                        if (allEndlessRows.isNotEmpty()) {
                            items(allEndlessRows, key = { "end_" + it.title + "_" + it.categoryUrl }) { catBlock ->
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = catBlock.title,
                                            style = TextStyle(
                                                fontFamily = TiroDevanagariFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                lineHeight = 22.sp,
                                                color = GlMaroonDeep
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (catBlock.categoryUrl.isNotBlank()) {
                                            Text(
                                                text = "सभी देखें →",
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.5.sp,
                                                    lineHeight = 16.sp,
                                                    color = GlMaroonWarm
                                                ),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        onOpenCategory(
                                                            GranthalayCategoryItem(
                                                                code = catBlock.categoryCode,
                                                                nameHi = catBlock.title,
                                                                url = catBlock.categoryUrl
                                                            )
                                                        )
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(catBlock.books, key = { it.bookUrl + "_" + it.id }) { b ->
                                            Surface(
                                                onClick = { onOpenRelatedBook(b) },
                                                shape = RoundedCornerShape(12.dp),
                                                color = GlCardWhite,
                                                border = BorderStroke(0.8.dp, GlGold)
                                            ) {
                                                Column(modifier = Modifier.width(108.dp)) {
                                                    AsyncImage(
                                                        model = ImageRequest.Builder(context).data(b.coverUrl.ifBlank { PortalUrls.FALLBACK_LOGO }).crossfade(true).build(),
                                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                                        contentDescription = b.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxWidth().aspectRatio(0.75f).background(GlCardWarmTint)
                                                    )
                                                    Text(
                                                        text = b.title,
                                                        fontSize = 11.sp,
                                                        lineHeight = 15.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = GlInkDark,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (continuousBooks.isNotEmpty()) {
                            item(key = "continuous_recs_header") {
                                Text(
                                    text = "📚 ग्रंथालय से आगे पढ़ने योग्य पुस्तकें",
                                    style = TextStyle(
                                        fontFamily = TiroDevanagariFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        lineHeight = 22.sp,
                                        color = GlMaroonDeep
                                    )
                                )
                            }
                            item(key = "continuous_recs_grid") {
                                GlCompact4BookGrid(
                                    books = continuousBooks.take(12),
                                    onBookClick = onOpenRelatedBook
                                )
                            }
                        }
                    }

                    // Bottom Sticky Action Bar
                    Surface(
                        color = GlMaroonDark,
                        border = BorderStroke(1.dp, GlGoldBrush),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (detail.canReadBook) {
                                Button(
                                    onClick = { onOpenReader(readUrlResolved, detail.bookUrl, detail.title, detail.coverUrl) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GlFreeGreen),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("📖 अभी पढ़ें", color = Color.White, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
                                }
                            } else {
                                Button(
                                    onClick = onOpenBuyModal,
                                    colors = ButtonDefaults.buttonColors(containerColor = GlGoldBright),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(
                                        text = "🛒 खरीदें — $priceDisplay",
                                        color = GlMaroonDark,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = shareBook,
                                border = BorderStroke(1.dp, GlGold),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = GlGoldLight, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("शेयर", color = GlGoldLight, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)
                            }
                        }
                    }
                }

                // 4-Step Purchase Confirmation Modal matching book.php
                if (purchaseStep != PurchaseModalStep.NONE) {
                    val liveWallet = GranthalayParsers.stripRupeePrefix(purchaseResult?.walletFormatted.orEmpty())
                        .ifBlank { walletClean }
                    PurchaseConfirmDialog(
                        step = purchaseStep,
                        bookTitle = detail.title,
                        bookPriceLabel = priceDisplay,
                        bookPriceNum = detail.priceNum,
                        walletBalanceNum = detail.viewerWalletBalance,
                        walletFormatted = liveWallet,
                        result = purchaseResult,
                        onDismiss = onDismissBuyModal,
                        onConfirmBuy = onConfirmBuyBook,
                        onOpenAddMoney = {
                            onDismissBuyModal()
                            onOpenInrWallet()
                        },
                        onRequireLogin = {
                            onDismissBuyModal()
                            onRequireLogin()
                        },
                        onStartReading = {
                            onDismissBuyModal()
                            val targetRead = purchaseResult?.readUrl?.ifBlank { readUrlResolved } ?: readUrlResolved
                            onOpenReader(targetRead, detail.bookUrl, detail.title, detail.coverUrl)
                        }
                    )
                }

                if (showHomePinDialog) {
                    BookHomePinOptionsDialog(
                        detail = detail,
                        onDismiss = { showHomePinDialog = false },
                        onOpenAllPinsManager = {
                            showHomePinDialog = false
                            onOpenHomePinsManager()
                        }
                    )
                }

                // Image Lightbox Zoom Dialog
                if (lightboxImageUrl != null) {
                    Dialog(
                        onDismissRequest = { lightboxImageUrl = null },
                        properties = DialogProperties(usePlatformDefaultWidth = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.92f))
                                .clickable { lightboxImageUrl = null },
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context).data(lightboxImageUrl).build(),
                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                contentDescription = detail.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(18.dp)
                            )
                            IconButton(
                                onClick = { lightboxImageUrl = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(16.dp)
                                    .background(GlMaroonDeep, CircleShape)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "बंद करें", tint = GlGoldLight)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = GlCardWhite,
        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.sp, lineHeight = 14.sp, color = GlInkMuted))
            Text(
                text = value,
                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 16.sp, color = GlInkDark),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RichIntroBlocksView(
    blocks: List<GranthalayIntroBlock>,
    fallbackText: String
) {
    if (blocks.isEmpty()) {
        Text(
            text = fallbackText.ifBlank { "इस दिव्य ग्रंथ का डिजिटल संस्करण अब पठन के लिए उपलब्ध है।" },
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontSize = 13.5.sp,
                lineHeight = 22.sp,
                color = GlInkDark
            )
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        blocks.forEach { block ->
            when (block.type) {
                "heading" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(18.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(GlMaroonDeep)
                            )
                            Text(
                                text = block.text.ifBlank { block.title },
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.5.sp,
                                    lineHeight = 23.sp,
                                    color = GlMaroonDeep
                                )
                            )
                        }
                        HorizontalDivider(color = GlGold.copy(alpha = 0.45f), thickness = 1.dp)
                    }
                }

                "subheading" -> {
                    Text(
                        text = block.text.ifBlank { block.title },
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = GlMaroonWarm
                        )
                    )
                }

                "highlight" -> {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GlCardWarmTint,
                        border = BorderStroke(1.dp, GlGold)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (block.title.isNotBlank()) {
                                Text(
                                    text = "✨ ${block.title}",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        color = GlMaroonDeep
                                    )
                                )
                            }
                            if (block.text.isNotBlank()) {
                                Text(
                                    text = block.text,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 13.5.sp,
                                        lineHeight = 21.sp,
                                        color = GlInkDark
                                    )
                                )
                            }
                        }
                    }
                }

                "quote" -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFFF8EC),
                        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.5.dp)
                                    .defaultMinSize(minHeight = 28.dp)
                                    .background(GlMaroonDeep, RoundedCornerShape(4.dp))
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (block.title.isNotBlank()) {
                                    Text(
                                        text = block.title,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = GlMaroonWarm
                                        )
                                    )
                                }
                                Text(
                                    text = block.text,
                                    style = TextStyle(
                                        fontFamily = TiroDevanagariFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.5.sp,
                                        lineHeight = 23.sp,
                                        color = GlMaroonDark
                                    )
                                )
                            }
                        }
                    }
                }

                "list" -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GlCreamBg.copy(alpha = 0.6f),
                        border = BorderStroke(0.8.dp, GlGold.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (block.title.isNotBlank()) {
                                Text(
                                    text = block.title,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = GlMaroonDeep
                                    )
                                )
                            }
                            block.items.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = GlMaroonDeep,
                                        modifier = Modifier.padding(top = 3.dp).size(18.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "${idx + 1}",
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp,
                                                    color = GlGoldLight
                                                )
                                            )
                                        }
                                    }
                                    Text(
                                        text = item,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontSize = 13.sp,
                                            lineHeight = 20.sp,
                                            color = GlInkDark
                                        ),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                "key_value" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = block.title,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = GlInkMuted
                                ),
                                modifier = Modifier.weight(0.42f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = block.text,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = GlInkDark
                                ),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(0.58f)
                            )
                        }
                        HorizontalDivider(color = GlGold.copy(alpha = 0.25f))
                    }
                }

                else -> {
                    if (block.text.isNotBlank()) {
                        Text(
                            text = block.text,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 22.sp,
                                color = GlInkDark
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PurchaseConfirmDialog(
    step: PurchaseModalStep,
    bookTitle: String,
    bookPriceLabel: String,
    bookPriceNum: Double,
    walletBalanceNum: Double,
    walletFormatted: String,
    result: GranthalayPurchaseResult?,
    onDismiss: () -> Unit,
    onConfirmBuy: () -> Unit,
    onOpenAddMoney: () -> Unit,
    onRequireLogin: () -> Unit,
    onStartReading: () -> Unit
) {
    val cleanWallet = remember(walletFormatted) {
        GranthalayParsers.stripRupeePrefix(walletFormatted).ifBlank { "0.00" }
    }
    val isLikelyLowBalance = !GranthalayParsers.hasSufficientBalance(walletBalanceNum, bookPriceNum)
    Dialog(onDismissRequest = { if (step != PurchaseModalStep.LOADING) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = GlCreamBg,
            border = BorderStroke(1.5.dp, GlGoldBrush),
            modifier = Modifier
                .fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(24.dp))
                .testTag("gl_purchase_modal")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    PurchaseModalStep.CONFIRM -> {
                        Text(
                            text = "🛒 ग्रंथ खरीदी की पुष्टि",
                            style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 25.sp, color = GlMaroonDeep)
                        )
                        Text(
                            text = bookTitle,
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, lineHeight = 19.sp, color = GlInkDark),
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = GlCardWhite,
                            border = BorderStroke(1.dp, GlGold)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("पुस्तक मूल्य", fontSize = 12.5.sp, color = GlInkMuted)
                                    Text(bookPriceLabel, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = GlMaroonDeep)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("आपका वॉलेट शेष", fontSize = 12.5.sp, color = GlInkMuted)
                                    Text(
                                        text = "₹$cleanWallet",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isLikelyLowBalance) Color(0xFFB3261E) else GlFreeGreen
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (isLikelyLowBalance) {
                                "वॉलेट शेष कम दिख रहा है — आप '+ पैसे जोड़ें' दबाकर राशि जोड़ सकते हैं या 'फिर भी खरीदें' से लाइव जाँच कर सकते हैं।"
                            } else {
                                "खरीदी के बाद राशि आपके मुख्य INR वॉलेट से कट जाएगी और पुस्तक तुरंत अनलॉक हो जाएगी।"
                            },
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 11.5.sp,
                                lineHeight = 17.sp,
                                color = if (isLikelyLowBalance) Color(0xFFB3261E) else GlInkMuted
                            ),
                            textAlign = TextAlign.Center
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("रद्द करें", color = GlMaroonDeep, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp)
                            }
                            Button(
                                onClick = onConfirmBuy,
                                colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text(
                                    text = if (isLikelyLowBalance) "फिर भी खरीदें" else "हाँ, खरीदें",
                                    color = GlGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                        if (isLikelyLowBalance) {
                            OutlinedButton(
                                onClick = onOpenAddMoney,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, GlFreeGreen),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("+ पैसे जोड़ें (INR Wallet)", color = GlFreeGreen, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
                            }
                        }
                    }

                    PurchaseModalStep.LOADING -> {
                        CircularProgressIndicator(color = GlMaroonDeep, modifier = Modifier.size(46.dp))
                        Text(
                            text = "लेन-देन प्रक्रिया में है...",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 22.sp, color = GlInkDark)
                        )
                        Text(
                            text = "कृपया प्रतीक्षा करें, आपका मुख्य वॉलेट सत्यापित हो रहा है।",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.sp, lineHeight = 17.sp, color = GlInkMuted),
                            textAlign = TextAlign.Center
                        )
                    }

                    PurchaseModalStep.FAILED -> {
                        val needsLogin = result?.notLoggedIn == true
                        val lowBal = result?.insufficientBalance == true
                        Surface(shape = CircleShape, color = Color(0xFFFFEAEA), modifier = Modifier.size(58.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = Color(0xFFB3261E), modifier = Modifier.size(34.dp))
                            }
                        }
                        Text(
                            text = when {
                                needsLogin -> "लॉगिन आवश्यक है"
                                lowBal -> "वॉलेट में अपर्याप्त शेष"
                                else -> "खरीदी असफल रही"
                            },
                            style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 25.sp, color = Color(0xFFB3261E))
                        )
                        Text(
                            text = result?.message?.ifBlank {
                                when {
                                    needsLogin -> "खरीदी जारी रखने के लिए कृपया पुनः लॉगिन करें।"
                                    lowBal -> "आपके वॉलेट में पर्याप्त राशि नहीं है।"
                                    else -> "खरीदी पूरी नहीं हो सकी। कृपया पुनः प्रयास करें।"
                                }
                            } ?: "असफल",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, lineHeight = 19.sp, color = GlInkDark),
                            textAlign = TextAlign.Center
                        )
                        if (!needsLogin && lowBal) {
                            Text(
                                text = "वर्तमान शेष: ₹$cleanWallet",
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp, color = Color(0xFFB3261E))
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onDismiss,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                            ) {
                                Text("बंद करें", color = GlInkDark, lineHeight = 18.sp)
                            }
                            if (needsLogin) {
                                Button(
                                    onClick = onRequireLogin,
                                    colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("लॉगिन करें", color = GlGoldLight, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
                                }
                            } else if (lowBal) {
                                Button(
                                    onClick = onOpenAddMoney,
                                    colors = ButtonDefaults.buttonColors(containerColor = GlFreeGreen),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text("+ पैसे जोड़ें", color = Color.White, fontWeight = FontWeight.Bold, lineHeight = 18.sp)
                                }
                            }
                        }
                    }

                    PurchaseModalStep.SUCCESS -> {
                        val paidAmount = result?.amountFormatted?.let { GranthalayParsers.stripRupeePrefix(it) }.orEmpty()
                        val txId = result?.txId.orEmpty()
                        val badgeScale = remember { Animatable(0.35f) }
                        LaunchedEffect(txId, paidAmount) {
                            badgeScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                )
                            )
                            delay(1450L)
                            onStartReading()
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFE6F6ED),
                            modifier = Modifier
                                .size(66.dp)
                                .graphicsLayer {
                                    scaleX = badgeScale.value
                                    scaleY = badgeScale.value
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = GlFreeGreen, modifier = Modifier.size(40.dp))
                            }
                        }
                        Text(
                            text = "पुस्तक सफलतापूर्वक खरीदी गई!",
                            style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 25.sp, color = GlFreeGreen),
                            textAlign = TextAlign.Center
                        )
                        if (paidAmount.isNotBlank()) {
                            Text(
                                text = "भुगतान: ₹$paidAmount • नया शेष: ₹$cleanWallet",
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp, color = GlInkDark),
                                textAlign = TextAlign.Center
                            )
                        }
                        if (txId.isNotBlank()) {
                            Text(
                                text = "Transaction ID: $txId",
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.5.sp, color = GlInkMuted)
                            )
                        }
                        Button(
                            onClick = onStartReading,
                            colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                        ) {
                            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = GlGoldLight)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("📖 अभी पढ़ना शुरू करें...", color = GlGoldLight, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
                        }
                    }

                    PurchaseModalStep.NONE -> Unit
                }
            }
        }
    }
}
