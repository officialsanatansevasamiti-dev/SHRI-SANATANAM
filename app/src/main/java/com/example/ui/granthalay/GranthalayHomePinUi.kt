package com.example.ui.granthalay

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.GranthalayBook
import com.example.data.GranthalayBookDetail
import com.example.data.GranthalayPinStore
import com.example.data.PinnedBookEntry
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.widget.GranthalayBookWidgetProvider
import com.example.widget.GranthalayShortcutHelper
import kotlinx.coroutines.launch

@Composable
fun BookHomePinOptionsDialog(
    detail: GranthalayBookDetail,
    onDismiss: () -> Unit,
    onOpenAllPinsManager: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var openReaderDirectly by remember(detail.bookUrl) { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var refreshTick by remember { mutableIntStateOf(0) }

    val baseEntry = remember(detail, openReaderDirectly) {
        GranthalayPinStore.entryFromDetail(detail, openReaderDirectly = openReaderDirectly)
    }

    val isShortcutPinned = remember(baseEntry.stableId, refreshTick) {
        GranthalayPinStore.isShortcutPinned(context, baseEntry.stableId)
    }
    val widgetCountForBook = remember(baseEntry.stableId, refreshTick) {
        GranthalayPinStore.getWidgetIdsForBook(context, baseEntry.stableId).size
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .testTag("gl_home_pin_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = GlCreamBg,
            border = BorderStroke(1.5.dp, GlGoldBrush),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GlHeaderBrush)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.AddToHomeScreen,
                            contentDescription = null,
                            tint = GlGoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "📱 होम स्क्रीन पर जोड़ें",
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = GlGoldLight
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "बंद करें",
                            tint = GlGoldLight
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Live Preview of Book Cover + SANATANAM small Logo Badge
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlCardWhite,
                        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 68.dp, height = 88.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(GlMaroonDeep)
                                    .border(1.5.dp, GlGoldBright, RoundedCornerShape(12.dp))
                                    .padding(4.dp)
                            ) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(baseEntry.coverUrl)
                                        .crossfade(true)
                                        .build(),
                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                    contentDescription = baseEntry.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Image(
                                    painter = painterResource(id = R.drawable.shri_sanatanam_logo),
                                    contentDescription = "SANATANAM Logo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(GlMaroonDark)
                                        .border(1.2.dp, GlGoldLight, CircleShape)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = baseEntry.title,
                                    style = TextStyle(
                                        fontFamily = TiroDevanagariFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        lineHeight = 21.sp,
                                        color = GlInkDark
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (baseEntry.authorName.isNotBlank()) {
                                    Text(
                                        text = baseEntry.authorName,
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontSize = 11.5.sp,
                                            color = GlInkMuted
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    if (isShortcutPinned) {
                                        GlPinStatusPill("✓ शॉर्टकट जुड़ा", GlFreeGreen)
                                    }
                                    if (widgetCountForBook > 0) {
                                        GlPinStatusPill("📌 विजेट ($widgetCountForBook)", GlMaroonWarm)
                                    }
                                    if (!isShortcutPinned && widgetCountForBook == 0) {
                                        GlPinStatusPill("नया शॉर्टकट / विजेट", GlMaroonDeep)
                                    }
                                }
                            }
                        }
                    }

                    // Tap destination option
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GlCardWarmTint,
                        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "आइकन दबाने पर सीधे रीडर खोलें",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.5.sp,
                                        color = GlInkDark
                                    )
                                )
                                Text(
                                    text = if (openReaderDirectly) {
                                        "पढ़ने का पृष्ठ खुलेगा (शुल्क/लॉगिन सुरक्षा के साथ)"
                                    } else {
                                        "पुस्तक विवरण पेज खुलेगा (अनुशंसित)"
                                    },
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 11.sp,
                                        color = GlInkMuted
                                    )
                                )
                            }
                            Switch(
                                checked = openReaderDirectly,
                                onCheckedChange = { openReaderDirectly = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = GlGoldLight,
                                    checkedTrackColor = GlMaroonDeep
                                )
                            )
                        }
                    }

                    if (statusMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = GlCardWhite,
                            border = BorderStroke(1.dp, GlGold)
                        ) {
                            Text(
                                text = statusMessage.orEmpty(),
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = GlInkDark
                                ),
                                modifier = Modifier.padding(11.dp)
                            )
                        }
                    }

                    // Action 1: Native Home Screen Pinned Shortcut
                    Button(
                        enabled = !isWorking,
                        onClick = {
                            isWorking = true
                            scope.launch {
                                val res = GranthalayShortcutHelper.pinOrUpdateBookShortcut(context, baseEntry)
                                statusMessage = res.message
                                refreshTick++
                                isWorking = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("gl_pin_shortcut_action_btn")
                    ) {
                        if (isWorking) {
                            CircularProgressIndicator(
                                color = GlGoldLight,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (isShortcutPinned) Icons.Rounded.Refresh else Icons.AutoMirrored.Rounded.AddToHomeScreen,
                                contentDescription = null,
                                tint = GlGoldLight
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isShortcutPinned) {
                                "🔄 होम स्क्रीन शॉर्टकट अपडेट करें"
                            } else {
                                "📱 होम स्क्रीन पर आइकन (Shortcut) जोड़ें"
                            },
                            color = GlGoldLight,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }

                    if (isShortcutPinned) {
                        OutlinedButton(
                            enabled = !isWorking,
                            onClick = {
                                GranthalayShortcutHelper.removeBookShortcut(context, baseEntry.stableId)
                                statusMessage = "शॉर्टकट सूची से हटा दिया गया है। आप इसे कभी भी दोबारा जोड़ सकते हैं।"
                                refreshTick++
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GlMaroonWarm.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = GlMaroonWarm,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "शॉर्टकट हटाएं (दोबारा जोड़ा जा सकता है)",
                                color = GlMaroonWarm,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.5.sp
                            )
                        }
                    }

                    // Action 2: Native Android Home Screen Widget
                    Button(
                        enabled = !isWorking,
                        onClick = {
                            val res = GranthalayBookWidgetProvider.requestPinBookWidget(context, baseEntry)
                            statusMessage = res.message
                            refreshTick++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GlGoldBright),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("gl_pin_widget_action_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = GlMaroonDark
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "🖼️ होम स्क्रीन पर पुस्तक विजेट जोड़ें",
                            color = GlMaroonDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                    }

                    // Website / Browser PWA Compatibility Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GlCardWhite,
                        border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = GlMaroonDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "वेबसाइट / PWA होम स्क्रीन विकल्प",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = GlMaroonDeep
                                    )
                                )
                            }
                            Text(
                                text = "मोबाइल ब्राउज़र (Chrome) में 'Add to Home screen' से वेब लिंक जोड़ा जा सकता है। वास्तविक आकार बदलने वाले होम स्क्रीन विजेट इस Android ऐप द्वारा जुड़ते हैं।",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    color = GlInkMuted
                                )
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("Book Link", baseEntry.canonicalWebUrl))
                                        Toast.makeText(context, "पुस्तक लिंक कॉपी हुआ", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, GlGold),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = GlMaroonDeep, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("लिंक कॉपी", color = GlMaroonDeep, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(baseEntry.canonicalWebUrl))
                                            )
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, GlMaroonDeep),
                                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp)
                                ) {
                                    Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, tint = GlMaroonDeep, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("ब्राउज़र में खोलें", color = GlMaroonDeep, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = GlGold.copy(alpha = 0.4f))

                    OutlinedButton(
                        onClick = {
                            onDismiss()
                            onOpenAllPinsManager()
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, GlGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(
                            text = "📚 सभी पुस्तकें चुनें व शॉर्टकट/विजेट प्रबंधित करें",
                            color = GlMaroonDeep,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }
    }
}

private enum class PinManagerFilter(val label: String) {
    ALL("सभी पुस्तकें"),
    SHORTCUTS("शॉर्टकट जुड़े"),
    WIDGETS("विजेट लगे")
}

@Composable
fun GranthalayHomePinManagerScreen(
    books: List<GranthalayBook>,
    isLoadingCatalog: Boolean,
    isWidgetPickerMode: Boolean = false,
    preselectedStableId: String = "",
    onRefreshCatalog: () -> Unit = {},
    onOpenBookDetail: (GranthalayBook) -> Unit = {},
    onBookSelectedForWidget: ((PinnedBookEntry) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(PinManagerFilter.ALL) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var actionBanner by remember { mutableStateOf<String?>(null) }
    var workingBookId by remember { mutableStateOf<String?>(null) }

    val pinnedRecords = remember(refreshTick) {
        GranthalayPinStore.getPinnedShortcutRecords(context)
    }
    val livePinnedIds = remember(refreshTick) {
        GranthalayPinStore.getLiveLauncherPinnedShortcutIds(context)
    }
    val widgetBindings = remember(refreshTick) {
        GranthalayPinStore.getAllWidgetBindings(context)
    }

    val filteredBooks = remember(books, searchQuery, activeFilter, refreshTick) {
        filterBooksForPinManager(
            books = books,
            query = searchQuery,
            onlyShortcuts = activeFilter == PinManagerFilter.SHORTCUTS,
            onlyWidgets = activeFilter == PinManagerFilter.WIDGETS,
            isShortcutActive = { entry ->
                if (livePinnedIds != null) livePinnedIds.contains(entry.shortcutId)
                else pinnedRecords.any { it.stableId == entry.stableId }
            },
            hasWidgets = { entry ->
                widgetBindings.values.any { it.stableId == entry.stableId }
            }
        )
    }

    LaunchedEffect(Unit) {
        if (books.isEmpty()) {
            onRefreshCatalog()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(GlCreamBg)
            .testTag("gl_home_pin_manager_screen")
    ) {
        // Header Banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(GlHeaderBrush)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (isWidgetPickerMode) {
                    "🖼️ विजेट के लिए पुस्तक चुनें"
                } else {
                    "📱 होम स्क्रीन शॉर्टकट और विजेट"
                },
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = GlGoldLight
                )
            )
            Text(
                text = if (isWidgetPickerMode) {
                    "नीचे से कोई भी ग्रंथ चुनें — उसका कवर, सनातनम् लोगो और नाम होम स्क्रीन विजेट पर दिखेगा।"
                } else {
                    "बिना किसी सीमा के मनचाही पुस्तकों के शॉर्टकट और अलग-अलग विजेट होम स्क्रीन पर जोड़ें।"
                },
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 11.5.sp,
                    lineHeight = 17.sp,
                    color = GlGoldLight.copy(alpha = 0.9f)
                )
            )
        }

        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Search box
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GlCardWhite,
                border = BorderStroke(1.2.dp, GlGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = GlMaroonDeep,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "पुस्तक, लेखक या विषय खोजें...",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 13.sp,
                                    color = GlInkMuted
                                )
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            cursorBrush = SolidColor(GlMaroonDeep),
                            textStyle = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = GlInkDark
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("gl_pin_manager_search_input")
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "साफ़ करें", tint = GlInkMuted)
                        }
                    }
                }
            }

            if (!isWidgetPickerMode) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    PinManagerFilter.entries.forEach { filter ->
                        val selected = activeFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { activeFilter = filter },
                            label = {
                                Text(
                                    text = filter.label,
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GlMaroonDeep,
                                selectedLabelColor = GlGoldLight,
                                containerColor = GlCardWhite,
                                labelColor = GlInkDark
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = GlGold
                            )
                        )
                    }
                }
            }

            if (actionBanner != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GlCardWarmTint,
                    border = BorderStroke(1.dp, GlGold)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = actionBanner.orEmpty(),
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = GlInkDark
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { actionBanner = null },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "बंद करें", tint = GlInkMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        if (isLoadingCatalog && filteredBooks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = GlMaroonDeep)
                    Text(
                        text = "ग्रंथालय पुस्तक सूची लोड हो रही है...",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, color = GlInkMuted)
                    )
                }
            }
        } else if (filteredBooks.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "कोई पुस्तक नहीं मिली",
                        style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = GlMaroonDeep)
                    )
                    Button(
                        onClick = {
                            searchQuery = ""
                            activeFilter = PinManagerFilter.ALL
                            onRefreshCatalog()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep)
                    ) {
                        Text("सूची पुनः लोड करें", color = GlGoldLight)
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(
                    items = filteredBooks,
                    key = { GranthalayPinStore.entryFromBook(it).stableId }
                ) { book ->
                    val entry = remember(book) { GranthalayPinStore.entryFromBook(book) }
                    val isPinned = remember(entry.stableId, livePinnedIds, pinnedRecords) {
                        if (livePinnedIds != null) livePinnedIds.contains(entry.shortcutId)
                        else pinnedRecords.any { it.stableId == entry.stableId }
                    }
                    val widgetCount = remember(entry.stableId, widgetBindings) {
                        widgetBindings.values.count { it.stableId == entry.stableId }
                    }
                    val isCurrentSelection = preselectedStableId.isNotBlank() && preselectedStableId == entry.stableId

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = GlCardWhite,
                        border = BorderStroke(
                            width = if (isCurrentSelection) 2.dp else 1.dp,
                            color = if (isCurrentSelection) GlMaroonDeep else GlGold.copy(alpha = 0.7f)
                        ),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isWidgetPickerMode && onBookSelectedForWidget != null) {
                                    Modifier.clickable { onBookSelectedForWidget(entry) }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 58.dp, height = 78.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(GlMaroonDeep)
                                        .border(1.2.dp, GlGold, RoundedCornerShape(10.dp))
                                        .padding(2.dp)
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(entry.coverUrl)
                                            .crossfade(true)
                                            .build(),
                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                        contentDescription = entry.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Image(
                                        painter = painterResource(id = R.drawable.shri_sanatanam_logo),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(GlMaroonDark)
                                            .border(1.dp, GlGoldLight, CircleShape)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = book.title,
                                        style = TextStyle(
                                            fontFamily = TiroDevanagariFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp,
                                            lineHeight = 20.sp,
                                            color = GlInkDark
                                        ),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (book.authorName.isNotBlank()) {
                                        Text(
                                            text = book.authorName,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 11.5.sp,
                                                color = GlInkMuted
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    ) {
                                        if (book.isFree || book.priceText.isNotBlank()) {
                                            GlPinStatusPill(
                                                text = if (book.isFree) "निःशुल्क" else book.priceText,
                                                color = if (book.isFree) GlFreeGreen else GlMaroonDeep
                                            )
                                        }
                                        if (isPinned) {
                                            GlPinStatusPill("✓ शॉर्टकट", GlFreeGreen)
                                        }
                                        if (widgetCount > 0) {
                                            GlPinStatusPill("📌 विजेट ($widgetCount)", GlMaroonWarm)
                                        }
                                    }
                                }
                            }

                            if (isWidgetPickerMode && onBookSelectedForWidget != null) {
                                Button(
                                    onClick = { onBookSelectedForWidget(entry) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GlMaroonDeep),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = GlGoldLight, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isCurrentSelection) "यह पुस्तक चुनी हुई है — पुनः सेट करें" else "इस विजेट में यही पुस्तक लगाएं",
                                        color = GlGoldLight,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                }
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    val isItemWorking = workingBookId == entry.stableId
                                    Button(
                                        enabled = !isItemWorking,
                                        onClick = {
                                            workingBookId = entry.stableId
                                            scope.launch {
                                                val res = GranthalayShortcutHelper.pinOrUpdateBookShortcut(context, entry)
                                                actionBanner = res.message
                                                workingBookId = null
                                                refreshTick++
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isPinned) GlFreeGreen else GlMaroonDeep
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Text(
                                            text = if (isItemWorking) "जोड़ रहे हैं..." else if (isPinned) "🔄 अपडेट" else "📱 शॉर्टकट",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            maxLines = 1
                                        )
                                    }

                                    Button(
                                        onClick = {
                                            val res = GranthalayBookWidgetProvider.requestPinBookWidget(context, entry)
                                            actionBanner = res.message
                                            refreshTick++
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = GlGoldBright),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Text(
                                            text = "🖼️ विजेट",
                                            color = GlMaroonDark,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            maxLines = 1
                                        )
                                    }

                                    if (isPinned) {
                                        IconButton(
                                            onClick = {
                                                GranthalayShortcutHelper.removeBookShortcut(context, entry.stableId)
                                                actionBanner = "\"${book.title}\" का शॉर्टकट सूची से हटा दिया गया।"
                                                refreshTick++
                                            },
                                            modifier = Modifier
                                                .size(44.dp)
                                                .border(1.dp, GlMaroonWarm.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "शॉर्टकट हटाएं",
                                                tint = GlMaroonWarm
                                            )
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { onOpenBookDetail(book) },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, GlGold),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                            modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                        ) {
                                            Text(
                                                text = "खोलें",
                                                color = GlMaroonDeep,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 11.5.sp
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
    }
}

@Composable
private fun GlPinStatusPill(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                color = color
            ),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

fun filterBooksForPinManager(
    books: List<GranthalayBook>,
    query: String,
    onlyShortcuts: Boolean,
    onlyWidgets: Boolean,
    isShortcutActive: (PinnedBookEntry) -> Boolean,
    hasWidgets: (PinnedBookEntry) -> Boolean
): List<GranthalayBook> {
    val cleanQuery = query.trim().lowercase()
    return books
        .distinctBy { GranthalayPinStore.entryFromBook(it).stableId }
        .filter { book ->
            val entry = GranthalayPinStore.entryFromBook(book)
            val matchesQuery = cleanQuery.isEmpty() ||
                book.title.lowercase().contains(cleanQuery) ||
                book.titleEn.lowercase().contains(cleanQuery) ||
                book.titleSa.lowercase().contains(cleanQuery) ||
                book.authorName.lowercase().contains(cleanQuery) ||
                book.categoryName.lowercase().contains(cleanQuery) ||
                book.searchHay.lowercase().contains(cleanQuery)
            if (!matchesQuery) return@filter false
            when {
                onlyShortcuts -> isShortcutActive(entry)
                onlyWidgets -> hasWidgets(entry)
                else -> true
            }
        }
}
