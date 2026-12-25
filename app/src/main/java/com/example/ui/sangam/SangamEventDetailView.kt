package com.example.ui.sangam

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.SangamEventDetail
import com.example.data.SangamEventDonor
import com.example.data.SangamEventHighlight
import com.example.data.SangamEventPerson
import com.example.data.SangamEventPost
import com.example.data.SangamEventWalletInfo
import com.example.data.SangamEventsRepository
import com.example.data.SangamOrgProfileData
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
internal fun SangamEventDetailDialog(
    eventId: Long,
    fallbackOrg: SangamOrgProfileData,
    isHi: Boolean,
    initialDetail: SangamEventDetail? = null,
    onDismiss: () -> Unit,
    onOpenUser: (String) -> Unit,
    onRequireLogin: () -> Unit,
    onToast: (String) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        SangamEventDetailContent(
            eventId = eventId,
            fallbackOrg = fallbackOrg,
            isHi = isHi,
            initialDetail = initialDetail,
            onBackClick = onDismiss,
            onOpenUser = onOpenUser,
            onRequireLogin = onRequireLogin,
            onToast = onToast
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SangamEventDetailContent(
    eventId: Long,
    fallbackOrg: SangamOrgProfileData,
    isHi: Boolean,
    initialDetail: SangamEventDetail? = null,
    onBackClick: () -> Unit,
    onOpenUser: (String) -> Unit = {},
    onRequireLogin: () -> Unit = {},
    onToast: (String) -> Unit = {}
) {
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var reloadToken by remember(eventId) { mutableIntStateOf(0) }
    var isLoading by remember(eventId) { mutableStateOf(initialDetail == null) }
    var errorMsg by remember(eventId) { mutableStateOf<String?>(null) }
    var detail by remember(eventId) { mutableStateOf(initialDetail) }

    var showDonationInline by remember(eventId) { mutableStateOf(false) }
    var localToast by remember { mutableStateOf<String?>(null) }
    var savedPostIds by remember(eventId) {
        mutableStateOf(SangamEventsRepository.getSavedPostIds(context))
    }
    var fullImageUrl by remember { mutableStateOf<String?>(null) }

    // Pass Booking State
    var isBookingBusy by remember { mutableStateOf(false) }
    var walletModalInfo by remember { mutableStateOf<SangamEventWalletInfo?>(null) }
    var holderNameInput by remember { mutableStateOf("") }
    var bookingError by remember { mutableStateOf<String?>(null) }
    var successPassUrl by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(eventId, reloadToken) {
        if (initialDetail != null && reloadToken == 0) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        errorMsg = null
        SangamEventsRepository.fetchEventDetail(context, eventId)
            .onSuccess {
                detail = it
                isLoading = false
            }
            .onFailure {
                errorMsg = it.message ?: "कार्यक्रम विवरण लोड नहीं हो सका।"
                isLoading = false
            }
    }

    LaunchedEffect(localToast) {
        if (localToast != null) {
            kotlinx.coroutines.delay(3500)
            localToast = null
        }
    }

    fun showMessage(msg: String) {
        localToast = msg
        onToast(msg)
    }

    fun shareText(url: String, title: String) {
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, "$title\n$url")
            }
            context.startActivity(Intent.createChooser(send, "Share"))
        }.onFailure {
            showMessage("Link: $url")
        }
    }

    fun openBookingOrFreePass(ev: SangamEventDetail) {
        if (isBookingBusy) return
        if (ev.hasEntryPass) {
            isBookingBusy = true
            bookingError = null
            scope.launch {
                SangamEventsRepository.fetchWalletInfo(context, ev.eventId)
                    .onSuccess { info ->
                        walletModalInfo = info
                        holderNameInput = info.holderName
                    }
                    .onFailure { err ->
                        showMessage(err.message ?: "वॉलेट जानकारी लोड नहीं हो सकी।")
                    }
                isBookingBusy = false
            }
        } else {
            // Free Pass direct booking
            isBookingBusy = true
            scope.launch {
                SangamEventsRepository.bookEventPass(context, ev.eventId, "")
                    .onSuccess { res ->
                        if (res.ok && res.passUrl.isNotBlank()) {
                            successPassUrl = res.passUrl
                        } else {
                            showMessage(res.message.ifBlank { "Booking failed" })
                        }
                    }
                    .onFailure { err ->
                        showMessage(err.message ?: "Booking failed")
                    }
                isBookingBusy = false
            }
        }
    }

    fun handlePostReact(postId: Long, type: String) {
        scope.launch {
            SangamEventsRepository.reactToPost(context, postId, type)
                .onSuccess { counts ->
                    detail = detail?.copy(
                        posts = detail?.posts.orEmpty().map { p ->
                            if (p.id == postId) {
                                p.copy(
                                    likesCount = counts.likesCount,
                                    namaskarCount = counts.namaskarCount,
                                    sharesCount = counts.sharesCount
                                )
                            } else p
                        }
                    )
                }
                .onFailure { err ->
                    showMessage(err.message ?: "प्रतिक्रिया अपडेट नहीं हो सकी")
                }
        }
    }

    val donationOrg = remember(detail, fallbackOrg) {
        val uname = detail?.donationOrgUsername.orEmpty().ifBlank { fallbackOrg.username }
        if (uname.equals(fallbackOrg.username, ignoreCase = true)) fallbackOrg
        else fallbackOrg.copy(username = uname)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFE3C2), EvIvory, Color.White)
                )
            )
            .testTag("event_detail_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Royal App Bar (exact .appbar)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EvAppbarBrush)
                    .statusBarsPadding()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                                .testTag("event_detail_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "वापस",
                                tint = Color.White
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "श्री सनातनम् संगम",
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = detail?.title?.ifBlank { "कार्यक्रम एवं उत्सव" } ?: "कार्यक्रम एवं उत्सव",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 11.sp,
                                    color = Color(0xFFFEF3C7)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "ॐ",
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontSize = 26.sp,
                                color = Color(0xFFFDE68A)
                            ),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(EvGold)
                    )
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    color = EvKesar,
                    trackColor = EvCardBorder,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (errorMsg != null && detail == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, EvCardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(text = "🪔", fontSize = 36.sp)
                            Text(
                                text = errorMsg.orEmpty(),
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 14.sp,
                                    color = EvInk
                                ),
                                textAlign = TextAlign.Center
                            )
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(EvKesarBtnBrush)
                                    .clickable { reloadToken++ }
                                    .padding(horizontal = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text("पुनः प्रयास", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                val ev = detail
                if (ev != null) {
                    // Quick index computation for smooth scroll tabs
                    val donationIdx = 2
                    val highlightsIdx = if (showDonationInline) 3 else 2
                    val postsIdx = highlightsIdx + 1
                    val donorsIdx = postsIdx + 1 + ev.posts.size

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // 0) Hero Card (#sec-info)
                        item(key = "sec_info") {
                            EventHeroInfoCard(
                                ev = ev,
                                onBannerClick = {
                                    if (ev.bannerIsVideo && ev.bannerUrl.isNotBlank()) {
                                        QrAndCardHelper.openExternalUrl(context, ev.bannerUrl)
                                    } else if (ev.bannerUrl.isNotBlank()) {
                                        fullImageUrl = ev.bannerUrl
                                    }
                                },
                                onOpenUser = onOpenUser,
                                onOpenExternal = { QrAndCardHelper.openExternalUrl(context, it) }
                            )
                        }

                        // 1) Quick Section Tabs
                        item(key = "sec_nav_chips") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                EventNavChip("📜 विवरण") { scope.launch { listState.animateScrollToItem(0) } }
                                EventNavChip("✨ Highlights") { scope.launch { listState.animateScrollToItem(highlightsIdx) } }
                                EventNavChip("📰 पोस्ट्स") { scope.launch { listState.animateScrollToItem(postsIdx) } }
                                EventNavChip("🙏 दान सूची") { scope.launch { listState.animateScrollToItem(donorsIdx) } }
                            }
                        }

                        // 2) Inline Native Donation Card (replaces #donationIframe)
                        if (showDonationInline) {
                            item(key = "sec_inline_daan") {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, EvCardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("event_inline_daan_box")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            EventRoyalTitle("कार्यक्रम दान")
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = Color.White,
                                                border = BorderStroke(1.5.dp, Color(0xFFF3C796)),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .clickable { showDonationInline = false }
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 14.dp)
                                                ) {
                                                    Text(
                                                        text = "✕ बंद करें",
                                                        style = TextStyle(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp,
                                                            color = EvKesarDeep
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                        SangamOrgDaanCard(
                                            org = donationOrg,
                                            isHi = isHi,
                                            eventId = ev.eventId,
                                            onRequireLogin = onRequireLogin,
                                            onToast = { showMessage(it) }
                                        )
                                    }
                                }
                            }
                        }

                        // 3) Highlights (#sec-highlights)
                        item(key = "sec_highlights") {
                            EventHighlightsCard(
                                highlights = ev.highlights,
                                onImageClick = { fullImageUrl = it }
                            )
                        }

                        // 4) Posts Heading (#sec-posts)
                        item(key = "sec_posts_title") {
                            EventRoyalTitle("कार्यक्रम पोस्ट्स")
                        }

                        items(
                            items = ev.posts,
                            key = { "ev_post_${it.id}" }
                        ) { post ->
                            EventPostFeedCard(
                                post = post,
                                isSaved = savedPostIds.contains(post.id),
                                onOpenUser = onOpenUser,
                                onImageClick = { fullImageUrl = it },
                                onLike = { handlePostReact(post.id, "like") },
                                onNamaskar = { handlePostReact(post.id, "namaskar") },
                                onShare = {
                                    handlePostReact(post.id, "share")
                                    shareText(
                                        "${SangamEventsRepository.buildEventDetailUrl(ev.eventId)}#post-${post.id}",
                                        ev.title
                                    )
                                },
                                onSave = {
                                    val added = SangamEventsRepository.toggleSavePostId(context, post.id)
                                    savedPostIds = SangamEventsRepository.getSavedPostIds(context)
                                    showMessage(if (added) "Post saved!" else "Saved se hata diya gaya")
                                }
                            )
                        }

                        // 5) Donors Section (#sec-donors)
                        item(key = "sec_donors") {
                            EventDonorsCard(
                                donors = ev.donors,
                                onOpenUser = onOpenUser
                            )
                        }
                    }

                    // Sticky Mobile Bottom Action Bar (exact events.php bottom bar)
                    Surface(
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 10.dp,
                        border = BorderStroke(1.dp, Color(0xFFFED7AA)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1.6f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(EvRoyalBtnBrush)
                                    .border(1.dp, EvGold, RoundedCornerShape(50))
                                    .clickable(enabled = !isBookingBusy) { openBookingOrFreePass(ev) }
                                    .testTag("event_join_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (ev.hasEntryPass) {
                                        "सम्मिलित हों (₹${String.format(Locale.US, "%.2f", ev.entryFeeInr)})"
                                    } else "सम्मिलित हों",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFFFFE9BD)
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(EvKesarBtnBrush)
                                    .clickable {
                                        showDonationInline = true
                                        scope.launch { listState.animateScrollToItem(donationIdx) }
                                    }
                                    .testTag("event_donate_btn"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "दान करें",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                border = BorderStroke(1.5.dp, Color(0xFFF3C796)),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clickable {
                                        shareText(ev.shareUrl, ev.title)
                                    }
                                    .testTag("event_share_btn")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "↗",
                                        style = TextStyle(
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = EvKesarDeep
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Local Floating Toast
        AnimatedVisibility(
            visible = localToast != null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 86.dp, start = 20.dp, end = 20.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EvMaroon,
                border = BorderStroke(1.dp, EvGold),
                shadowElevation = 6.dp
            ) {
                Text(
                    text = localToast.orEmpty(),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFFFFE9BD)
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }
    }

    // Paid Entry Pass Booking Modal
    walletModalInfo?.let { info ->
        EventPassBookingDialog(
            walletInfo = info,
            holderName = holderNameInput,
            isBookingBusy = isBookingBusy,
            errorMessage = bookingError,
            onHolderNameChange = { holderNameInput = it },
            onCancel = {
                walletModalInfo = null
                bookingError = null
            },
            onConfirm = {
                if (isBookingBusy) return@EventPassBookingDialog
                isBookingBusy = true
                bookingError = null
                scope.launch {
                    SangamEventsRepository.bookEventPass(context, eventId, holderNameInput)
                        .onSuccess { res ->
                            if (res.ok && res.passUrl.isNotBlank()) {
                                walletModalInfo = null
                                successPassUrl = res.passUrl
                            } else {
                                bookingError = res.message.ifBlank { "Booking failed" }
                            }
                        }
                        .onFailure { err ->
                            bookingError = err.message ?: "Booking failed"
                        }
                    isBookingBusy = false
                }
            }
        )
    }

    // Success Animated Tick Modal
    successPassUrl?.let { passUrl ->
        EventPassSuccessDialog(
            passUrl = passUrl,
            onOpenPassUrl = { QrAndCardHelper.openExternalUrl(context, it) },
            onDismiss = { successPassUrl = null }
        )
    }

    // Fullscreen Image Viewer
    fullImageUrl?.let { img ->
        Dialog(
            onDismissRequest = { fullImageUrl = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { fullImageUrl = null }
            ) {
                AsyncImage(
                    model = img,
                    contentDescription = "छवि",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = { fullImageUrl = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(12.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "बंद करें", tint = Color.White)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventHeroInfoCard(
    ev: SangamEventDetail,
    onBannerClick: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenExternal: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, EvCardBorder),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (ev.bannerUrl.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .background(if (ev.bannerIsVideo) Color.Black else EvIvory)
                        .clickable(onClick = onBannerClick)
                ) {
                    AsyncImage(
                        model = ev.bannerUrl,
                        contentDescription = ev.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (ev.bannerIsVideo) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "वीडियो चलाएं", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = ev.title,
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp,
                            lineHeight = 31.sp,
                            color = EvMaroon
                        ),
                        modifier = Modifier.testTag("event_detail_title")
                    )
                    if (ev.shortDescription.isNotBlank()) {
                        Text(
                            text = ev.shortDescription,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = Color(0xFF57534E)
                            )
                        )
                    }
                    if (ev.dateLine.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFFF7ED),
                            border = BorderStroke(1.dp, Color(0xFFFED7AA))
                        ) {
                            Text(
                                text = ev.dateLine,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFF7C2D12)
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Live Links
                if (ev.liveLinks.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ev.liveLinks.forEach { link ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFFF1F2),
                                border = BorderStroke(1.dp, Color(0xFFFECDD3)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable { onOpenExternal(link.url) }
                            ) {
                                Text(
                                    text = "🔴 ${link.label}",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = Color(0xFF9F1239)
                                    ),
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                                )
                            }
                        }
                    }
                }

                // Long Description JSON
                if (ev.longDescription.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EvIvory,
                        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            EventRoyalTitle("विस्तृत जानकारी")
                            ev.longDescription.forEach { (k, v) ->
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EvInk)) { append("$k: ") }
                                        append(v)
                                    },
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 13.sp,
                                        lineHeight = 20.sp,
                                        color = Color(0xFF44403C)
                                    )
                                )
                            }
                        }
                    }
                }

                // Timetable
                if (ev.timetable.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EventRoyalTitle("कार्यक्रम समय-सारणी (Time Table)")
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color(0xFFFED7AA)),
                            color = Color.White,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(EvAppbarBrush)
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Text("दिन", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(0.9f))
                                    Text("समय", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                    Text("विवरण", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1.6f))
                                }
                                ev.timetable.forEachIndexed { idx, row ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (idx % 2 == 1) Color(0xFFFFF7ED) else Color.White)
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        Text(row.day, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = EvInk, modifier = Modifier.weight(0.9f))
                                        Text(row.time, fontSize = 12.sp, color = Color(0xFF9A3412), modifier = Modifier.weight(1f))
                                        Text(row.title, fontSize = 12.sp, color = EvInk, modifier = Modifier.weight(1.6f))
                                    }
                                    if (idx < ev.timetable.lastIndex) {
                                        HorizontalDivider(color = Color(0xFFFFEDD5))
                                    }
                                }
                            }
                        }
                    }
                }

                // Organisers, Guests & Mentions
                if (ev.organisers.isNotEmpty() || ev.guests.isNotEmpty() || ev.mentions.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EventRoyalTitle("आयोजक एवं अतिथि मंडल")
                        (ev.organisers + ev.guests).forEach { person ->
                            EventPersonRowCard(
                                person = person,
                                onClick = {
                                    if (person.username.isNotBlank()) onOpenUser(person.username)
                                    else if (person.profileUrl.isNotBlank()) onOpenExternal(person.profileUrl)
                                }
                            )
                        }
                        ev.mentions.forEach { m ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFFFFBEB),
                                border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EvInk)) { append("Mention: ") }
                                        append(m.label)
                                        if (m.note.isNotBlank()) append(" — ${m.note}")
                                    },
                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.sp, color = EvInk),
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }

                // Address & Contacts
                if (ev.fullAddressText.isNotBlank() || ev.contacts.isNotEmpty()) {
                    HorizontalDivider(color = Color(0xFFFFEDD5))
                    if (ev.fullAddressText.isNotBlank()) {
                        Text(
                            text = buildAnnotatedString {
                                append("📍 ")
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EvInk)) { append("पूरा पता: ") }
                                append(ev.fullAddressText)
                            },
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, color = EvInk)
                        )
                    }
                    if (ev.contacts.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ev.contacts.forEach { c ->
                                val (bg, fg, border) = when (c.type) {
                                    "whatsapp" -> Triple(Color(0xFF059669), Color.White, Color(0xFF059669))
                                    "map" -> Triple(EvKesar, Color.White, EvKesar)
                                    "email" -> Triple(EvMaroon, Color(0xFFFFE9BD), EvGold)
                                    else -> Triple(Color.White, EvKesarDeep, Color(0xFFF3C796))
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = bg,
                                    border = BorderStroke(1.dp, border),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clickable { onOpenExternal(c.url) }
                                ) {
                                    Text(
                                        text = c.label,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = fg
                                        ),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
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

@Composable
private fun EventPersonRowCard(
    person: SangamEventPerson,
    onClick: () -> Unit
) {
    val borderCol = if (person.isGuest) Color(0xFFFDE68A) else Color(0xFFFED7AA)
    val bgCol = if (person.isGuest) Color.White else Color(0xFFFFF7ED)
    val roleCol = if (person.isGuest) Color(0xFF92400E) else Color(0xFFC2410C)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgCol,
        border = BorderStroke(1.dp, borderCol),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SangamRealAvatar(
                photoUrl = person.photoUrl,
                displayName = person.name,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .border(2.dp, if (person.isGuest) Color(0xFFFBBF24) else Color(0xFFFB923C), CircleShape)
            )
            Column(modifier = Modifier.weight(1f)) {
                if (person.roleTitle.isNotBlank()) {
                    Text(
                        text = person.roleTitle,
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = roleCol)
                    )
                }
                Text(
                    text = person.name,
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EvInk)
                )
                if (person.username.isNotBlank()) {
                    Text(
                        text = "@${person.username}",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = EvMuted)
                    )
                }
                if (person.roleDesc.isNotBlank()) {
                    Text(
                        text = person.roleDesc,
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = Color(0xFF57534E))
                    )
                }
            }
        }
    }
}

@Composable
private fun EventHighlightsCard(
    highlights: List<SangamEventHighlight>,
    onImageClick: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, EvCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            EventRoyalTitle("Highlights")
            if (highlights.isEmpty()) {
                Text(
                    text = "अभी कोई highlight नहीं है।",
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, color = EvMuted)
                )
            } else {
                highlights.forEach { h ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(EvIvory)
                            .border(1.dp, Color(0xFFFDE68A), RoundedCornerShape(16.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(if (h.mediaUrl.isNotBlank()) 120.dp else 64.dp)
                                .background(EvKesar)
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(h.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EvInk)
                            if (h.description.isNotBlank()) {
                                Text(h.description, fontSize = 12.sp, color = Color(0xFF57534E))
                            }
                            if (h.mediaUrl.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                AsyncImage(
                                    model = h.mediaUrl,
                                    contentDescription = h.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onImageClick(h.mediaUrl) }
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
private fun EventPostFeedCard(
    post: SangamEventPost,
    isSaved: Boolean,
    onOpenUser: (String) -> Unit,
    onImageClick: (String) -> Unit,
    onLike: () -> Unit,
    onNamaskar: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, EvCardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("event_post_card_${post.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { if (post.authorUsername.isNotBlank()) onOpenUser(post.authorUsername) }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SangamRealAvatar(
                    photoUrl = post.authorPhotoUrl,
                    displayName = post.authorName,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .border(2.dp, Color(0xFFFB923C), CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = post.authorName,
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = EvInk)
                    )
                    Text(
                        text = buildString {
                            if (post.authorUsername.isNotBlank()) append("@${post.authorUsername}")
                            if (post.createdAt.isNotBlank()) {
                                if (isNotEmpty()) append(" • ")
                                append(post.createdAt)
                            }
                        },
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = EvMuted)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (post.postTitle.isNotBlank()) {
                    Text(
                        text = post.postTitle,
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = EvInk)
                    )
                }
                if (post.caption.isNotBlank()) {
                    Text(
                        text = post.caption,
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, lineHeight = 20.sp, color = Color(0xFF44403C))
                    )
                }
            }

            if (post.coverUrl.isNotBlank()) {
                AsyncImage(
                    model = post.coverUrl,
                    contentDescription = post.postTitle.ifBlank { "पोस्ट छवि" },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clickable { onImageClick(post.coverUrl) }
                )
            }

            HorizontalDivider(color = Color(0xFFFFEDD5))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                EventReactButton("👍", "Like (${post.likesCount})", onClick = onLike, modifier = Modifier.weight(1f).testTag("event_post_like_${post.id}"))
                EventReactButton("🙏", "नमस्कार (${post.namaskarCount})", onClick = onNamaskar, modifier = Modifier.weight(1.1f).testTag("event_post_namaskar_${post.id}"))
                EventReactButton("↗️", "Share (${post.sharesCount})", onClick = onShare, modifier = Modifier.weight(1f).testTag("event_post_share_${post.id}"))
                EventReactButton(
                    emoji = if (isSaved) "📌" else "🔖",
                    label = if (isSaved) "Saved" else "Save",
                    onClick = onSave,
                    modifier = Modifier.weight(0.9f).testTag("event_post_save_${post.id}")
                )
            }
        }
    }
}

@Composable
private fun EventReactButton(
    emoji: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(text = emoji, fontSize = 16.sp)
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                color = Color(0xFF44403C)
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EventDonorsCard(
    donors: List<SangamEventDonor>,
    onOpenUser: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, EvCardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            EventRoyalTitle("दान सूची (Donors)")
            if (donors.isEmpty()) {
                Text(
                    text = "अभी कोई स्वीकृत दान दर्ज नहीं है।",
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, color = EvMuted)
                )
            } else {
                donors.forEachIndexed { idx, d ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable(enabled = d.username.isNotBlank()) { onOpenUser(d.username) }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFFEDD5)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("🪔", fontSize = 16.sp)
                        }
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = EvInk)) { append(d.displayName) }
                                if (d.username.isNotBlank()) {
                                    withStyle(SpanStyle(color = EvMuted, fontSize = 12.sp)) { append(" (@${d.username})") }
                                }
                            },
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = d.amountText,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp,
                                color = EvEmerald
                            )
                        )
                    }
                    if (idx < donors.lastIndex) {
                        HorizontalDivider(color = Color(0xFFFFEDD5))
                    }
                }
            }
        }
    }
}

@Composable
private fun EventRoyalTitle(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(5.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Brush.verticalGradient(listOf(EvGold, EvKesar)))
        )
        Text(
            text = text,
            style = TextStyle(
                fontFamily = TiroDevanagariFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = EvMaroon
            )
        )
    }
}

@Composable
private fun EventNavChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White,
        border = BorderStroke(1.dp, EvFieldBorder),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = EvMaroon
                )
            )
        }
    }
}
