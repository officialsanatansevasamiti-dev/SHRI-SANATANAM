package com.example.ui.granthalay

import android.annotation.SuppressLint
import android.content.Intent
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ads.AdPlacement
import com.example.ads.SanatanamBannerAd
import com.example.data.GranthalayBook
import com.example.data.GranthalayRepository
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamProfileData
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily

@Composable
fun GranthalaySangamProfileScreen(
    profile: SangamProfileData?,
    fallbackUrl: String,
    fallbackName: String,
    fallbackRole: String,
    fallbackPhoto: String,
    isLoading: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onBackClick: () -> Unit,
    onOpenBook: (GranthalayBook) -> Unit,
    onOpenUrlInGranthalay: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resolvedUrl = remember(profile?.profileUrl, fallbackUrl) {
        GranthalayRepository.resolveGranthalayPageUrl(profile?.profileUrl.orEmpty().ifBlank { fallbackUrl })
            .ifBlank { PortalUrls.SANGAM }
    }
    var showWebMode by remember(resolvedUrl) { mutableStateOf(false) }

    val displayName = profile?.name?.takeIf { it.isNotBlank() }
        ?: fallbackName.ifBlank { "संगम एवं संस्था प्रोफ़ाइल" }
    val displayRole = profile?.roleOrBadge?.takeIf { it.isNotBlank() }
        ?: fallbackRole.ifBlank { "संगम प्रोफ़ाइल" }
    val displayPhoto = profile?.photoUrl?.takeIf { it.isNotBlank() }
        ?: fallbackPhoto.ifBlank { PortalUrls.FALLBACK_LOGO }

    val shareProfile: () -> Unit = {
        val shareText = "🙏 श्री सनातनम् संगम 🙏\n$displayName ($displayRole)\n🔗 $resolvedUrl"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, displayName)
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "प्रोफ़ाइल साझा करें")) }
    }

    if (showWebMode) {
        BackHandler { showWebMode = false }
        SangamLiveWebDialog(
            url = resolvedUrl,
            title = displayName,
            onDismiss = { showWebMode = false },
            onGranthalayLinkClicked = { linkUrl ->
                showWebMode = false
                onOpenUrlInGranthalay(linkUrl)
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GlCreamBg)
            .testTag("sangam_profile_screen")
    ) {
        // Native Header Action Strip
        Surface(
            color = GlCardWhite,
            border = BorderStroke(0.8.dp, GlGold.copy(alpha = 0.55f)),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("sangam_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "वापस",
                            tint = GlMaroonDeep
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = GlMaroonDeep
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayRole,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 11.sp,
                                color = GlInkMuted
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { showWebMode = true },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GlMaroonDeep),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Language,
                            contentDescription = null,
                            tint = GlMaroonDeep,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "वेब पृष्ठ",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = GlMaroonDeep
                            )
                        )
                    }

                    IconButton(
                        onClick = shareProfile,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "साझा करें",
                            tint = GlMaroonDeep
                        )
                    }
                }
            }
        }

        if (isLoading && profile == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = GlMaroonDeep)
                    Text(
                        text = "$displayName प्रोफ़ाइल लोड हो रही है...",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, color = GlInkMuted)
                    )
                }
            }
        } else if (errorMessage != null && profile == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = errorMessage,
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = GlInkDark),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onRefresh,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, GlMaroonDeep),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, tint = GlMaroonDeep)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("पुनः प्रयास", color = GlMaroonDeep)
                    }
                    Button(
                        onClick = { showWebMode = true },
                        colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = GlGoldLight)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("लाइव पेज खोलें", color = GlGoldLight)
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Profile Banner
                item(key = "sangam_hero") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = GlCardWhite,
                        border = BorderStroke(1.2.dp, GlGoldBrush),
                        shadowElevation = 4.dp
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(126.dp)
                                    .background(GlHeaderBrush)
                            ) {
                                val cover = profile?.coverUrl.orEmpty()
                                if (cover.isNotBlank()) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context).data(cover).crossfade(true).build(),
                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                        contentDescription = displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, GlMaroonDark.copy(alpha = 0.55f))
                                                )
                                            )
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context).data(displayPhoto).crossfade(true).build(),
                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                        contentDescription = displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(68.dp)
                                            .shadow(6.dp, CircleShape)
                                            .clip(CircleShape)
                                            .border(2.dp, GlGoldBrush, CircleShape)
                                            .background(GlCardWarmTint)
                                    )

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = displayName,
                                                style = TextStyle(
                                                    fontFamily = TiroDevanagariFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 19.sp,
                                                    lineHeight = 25.sp,
                                                    color = GlInkDark
                                                ),
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (profile?.isVerified == true) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Verified,
                                                    contentDescription = "सत्यापित",
                                                    tint = Color(0xFF1E88E5),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        if (!profile?.username.isNullOrBlank()) {
                                            Text(
                                                text = "@${profile?.username}",
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 12.sp,
                                                    color = GlInkMuted
                                                )
                                            )
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = GlCardWarmTint,
                                            border = BorderStroke(0.9.dp, GlGold)
                                        ) {
                                            Text(
                                                text = displayRole,
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 11.sp,
                                                    color = GlMaroonDeep
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }

                                if (!profile?.locationText.isNullOrBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = GlMaroonWarm,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = profile?.locationText.orEmpty(),
                                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.sp, color = GlInkMuted)
                                        )
                                    }
                                }

                                val bioText = profile?.bio.orEmpty()
                                if (bioText.isNotBlank()) {
                                    HorizontalDivider(color = GlGold.copy(alpha = 0.35f))
                                    Text(
                                        text = bioText,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontSize = 13.sp,
                                            lineHeight = 20.sp,
                                            color = GlInkDark
                                        )
                                    )
                                }

                                val stats = profile?.stats.orEmpty()
                                if (stats.isNotEmpty()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        stats.take(3).forEach { st ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = GlCreamBg,
                                                border = BorderStroke(0.8.dp, GlGold.copy(alpha = 0.6f)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text(
                                                        text = st.value,
                                                        style = TextStyle(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 14.sp,
                                                            color = GlMaroonDeep
                                                        ),
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = st.label,
                                                        style = TextStyle(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontSize = 10.5.sp,
                                                            color = GlInkMuted
                                                        ),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = { showWebMode = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("sangam_open_live_web_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Language,
                                        contentDescription = null,
                                        tint = GlGoldLight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "पूरा संगम / संस्था प्रोफ़ाइल देखें →",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = GlGoldLight
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                // Info Rows if any
                val infoRows = profile?.infoRows.orEmpty()
                if (infoRows.isNotEmpty()) {
                    item(key = "sangam_info_rows") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = GlCardWhite,
                            border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "🏛️ विवरण एवं जानकारी",
                                    style = TextStyle(
                                        fontFamily = TiroDevanagariFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = GlMaroonDeep
                                    )
                                )
                                infoRows.forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = row.label,
                                            fontSize = 12.sp,
                                            color = GlInkMuted,
                                            modifier = Modifier.weight(0.45f)
                                        )
                                        Text(
                                            text = row.value,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GlInkDark,
                                            textAlign = TextAlign.End,
                                            modifier = Modifier.weight(0.55f)
                                        )
                                    }
                                    HorizontalDivider(color = GlGold.copy(alpha = 0.25f))
                                }
                            }
                        }
                    }
                }

                // Published / Related Books
                val books = profile?.books.orEmpty()
                if (books.isNotEmpty()) {
                    item(key = "sangam_books_header") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = GlMaroonDeep,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "📚 संबंधित पुस्तकें (${books.size})",
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = GlMaroonDeep
                                )
                            )
                        }
                    }

                    item(key = "sangam_books_grid") {
                        GlCompact4BookGrid(
                            books = books,
                            onBookClick = onOpenBook
                        )
                    }
                }
            }
            SanatanamBannerAd(
                placement = AdPlacement.USER_PROFILE,
                backgroundColor = GlCreamBg,
                dividerColor = GlGold.copy(alpha = 0.35f),
                testTag = "sangam_profile_ad_banner"
            )
        }
    }
}

/**
 * Reusable Modal Dialog wrapper for viewing any Sangam / Sanstha / Organization profile
 * from outside Granthalay (such as Dashboard's Organization card or Sangam drawer item).
 */
@Composable
fun SangamProfileModalDialog(
    profileUrl: String,
    fallbackName: String,
    fallbackRole: String,
    fallbackPhoto: String = "",
    onDismiss: () -> Unit,
    onOpenGranthalayUrl: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var profile by remember(profileUrl) { mutableStateOf<SangamProfileData?>(null) }
    var isLoading by remember(profileUrl) { mutableStateOf(true) }
    var errorMsg by remember(profileUrl) { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableStateOf(0) }

    LaunchedEffect(profileUrl, refreshTick) {
        isLoading = true
        errorMsg = null
        val repo = GranthalayRepository(context)
        repo.fetchSangamProfile(
            profileUrl = profileUrl,
            fallbackName = fallbackName,
            fallbackRole = fallbackRole,
            fallbackPhoto = fallbackPhoto
        ).onSuccess { data ->
            profile = data
            isLoading = false
        }.onFailure { err ->
            isLoading = false
            errorMsg = err.message ?: "प्रोफ़ाइल लोड नहीं हो सकी।"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(GlCreamBg)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            GranthalaySangamProfileScreen(
                profile = profile,
                fallbackUrl = profileUrl,
                fallbackName = fallbackName,
                fallbackRole = fallbackRole,
                fallbackPhoto = fallbackPhoto,
                isLoading = isLoading,
                errorMessage = errorMsg,
                onRefresh = { refreshTick++ },
                onBackClick = onDismiss,
                onOpenBook = { book ->
                    onDismiss()
                    onOpenGranthalayUrl(book.detailUrl.ifBlank { book.bookUrl })
                },
                onOpenUrlInGranthalay = { url ->
                    onDismiss()
                    onOpenGranthalayUrl(url)
                }
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun SangamLiveWebDialog(
    url: String,
    title: String,
    onDismiss: () -> Unit,
    onGranthalayLinkClicked: (String) -> Unit
) {
    val context = LocalContext.current
    var pageLoading by remember { mutableStateOf(true) }

    LaunchedEffect(url) {
        SanatanamNetworkClient.syncCookiesToWebView(context)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(GlCreamBg)
                .statusBarsPadding()
                .testTag("sangam_webview_dialog")
        ) {
            Surface(
                color = GlMaroonDeep,
                border = BorderStroke(0.8.dp, GlGoldBrush)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(44.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "वापस",
                            tint = GlGoldLight
                        )
                    }
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.5.sp,
                            color = GlGoldLight
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (pageLoading) {
                LinearProgressIndicator(
                    color = GlMaroonDeep,
                    trackColor = GlGold.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            AndroidView(
                factory = { ctx ->
                    SanatanamNetworkClient.syncCookiesToWebView(ctx)
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val nextUrl = request?.url?.toString().orEmpty()
                                val lower = nextUrl.lowercase()
                                if (lower.contains("/granthalay/") &&
                                    !lower.contains("/sangam/")
                                ) {
                                    onGranthalayLinkClicked(nextUrl)
                                    return true
                                }
                                return false
                            }

                            override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                pageLoading = true
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                pageLoading = false
                            }
                        }
                        loadUrl(url)
                    }
                },
                onRelease = { view ->
                    runCatching {
                        view.stopLoading()
                        view.destroy()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
