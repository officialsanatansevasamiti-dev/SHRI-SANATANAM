package com.example.ui.astrology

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.data.AstroHistoryCategory
import com.example.data.AstroHistoryEntry
import com.example.data.SanatanamNetworkClient
import com.example.data.SavedKundaliEntry
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SamvadMode(
    val key: String,
    val icon: ImageVector,
    val labelHi: String,
    val labelEn: String,
    val descHi: String,
    val descEn: String
) {
    CALL("bookCall", Icons.Rounded.Call, "कॉल परामर्श", "Phone Call", "सीधे फ़ोन पर बात करें", "Speak directly on phone"),
    VIDEO("bookMeeting", Icons.Rounded.Videocam, "वीडियो मीटिंग", "Video Meeting", "आमने-सामने परामर्श", "Face-to-face consultation"),
    CONTACT("contactAstro", Icons.Rounded.ChatBubbleOutline, "सीधा संपर्क", "Direct Message", "अपनी समस्या लिख भेजें", "Send your message directly"),
    PRASHN("prashnVishleshan", Icons.AutoMirrored.Rounded.HelpOutline, "प्रश्न विश्लेषण", "Prashn Analysis", "विशेष प्रश्न का उत्तर", "Answer to a specific query")
}

@Composable
internal fun AstroSamvadPage(
    isHi: Boolean,
    defaultName: String,
    initialModeKey: String?,
    onSubmitRequest: (modeLabelHi: String, modeLabelEn: String, topic: String, detailSummary: String) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSearch: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val initialMode = remember(initialModeKey) {
        SamvadMode.entries.firstOrNull { it.key == initialModeKey } ?: SamvadMode.CALL
    }
    var selectedMode by remember(initialModeKey) { mutableStateOf(initialMode) }
    var name by remember(defaultName) { mutableStateOf(defaultName) }
    var contactNumber by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    val topicsHi = remember { listOf("करियर", "विवाह", "धन व व्यापार", "संतान", "स्वास्थ्य", "दोष निवारण", "वास्तु", "अन्य") }
    val topicsEn = remember { listOf("Career", "Marriage", "Wealth & Trade", "Child", "Health", "Dosh Remedy", "Vastu", "Other") }
    var selectedTopicIdx by remember { mutableStateOf(0) }

    val slotsHi = remember { listOf("प्रातः (8-12)", "दोपहर (12-5)", "संध्या (5-9)") }
    val slotsEn = remember { listOf("Morning (8-12)", "Afternoon (12-5)", "Evening (5-9)") }
    var selectedSlotIdx by remember { mutableStateOf(0) }

    var submittedSuccess by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("astro_samvad_page")
    ) {
        // Hero Banner
        item(key = "samvad_hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(28.dp), ambientColor = AstroSindoor.copy(alpha = 0.4f))
                    .clip(RoundedCornerShape(28.dp))
                    .background(AstroBrandGrad)
            ) {
                Text(
                    text = "ॐ",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontSize = 132.sp,
                        color = Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 14.dp, y = (-24).dp)
                )
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Forum, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isHi) "सीधा संवाद व बुकिंग" else "DIRECT CONSULT & BOOKING",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                letterSpacing = 2.sp,
                                color = Color.White.copy(alpha = 0.94f)
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isHi) "ज्योतिषीय संवाद" else "Astrological Samvad",
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontSize = 32.sp,
                            lineHeight = 36.sp,
                            color = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isHi) {
                            "योग्य वैदिक ज्योतिषी से कॉल, वीडियो मीटिंग या प्रश्न विश्लेषण द्वारा सीधे संपर्क और बुकिंग करें।"
                        } else {
                            "Connect directly with experienced Vedic astrologers via phone call, video meeting or query analysis."
                        },
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = Color.White.copy(alpha = 0.95f)
                        )
                    )
                }
            }
        }

        // 2x2 Mode Selector
        item(key = "samvad_modes") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AstroSectionHeading(
                    eyebrow = if (isHi) "परामर्श का माध्यम" else "Choose Consultation Mode",
                    titleStart = if (isHi) "कैसे " else "How to ",
                    titleGradient = if (isHi) "संपर्क करें?" else "connect?"
                )
                SamvadMode.entries.chunked(2).forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowModes.forEach { mode ->
                            val isSelected = selectedMode == mode
                            Surface(
                                onClick = {
                                    selectedMode = mode
                                    submittedSuccess = false
                                },
                                shape = RoundedCornerShape(22.dp),
                                color = if (isSelected) AstroInk else Color.White,
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) AstroGold2 else AstroGold.copy(alpha = 0.38f)
                                ),
                                shadowElevation = if (isSelected) 8.dp else 3.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 104.dp)
                                    .testTag("astro_samvad_mode_${mode.key}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(if (isSelected) AstroBrandGrad else AstroGoldTileGrad),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(mode.icon, null, tint = Color.White, modifier = Modifier.size(21.dp))
                                    }
                                    Column {
                                        Text(
                                            text = if (isHi) mode.labelHi else mode.labelEn,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = if (isSelected) Color.White else AstroInk
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isHi) mode.descHi else mode.descEn,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 10.5.sp,
                                                color = if (isSelected) Color.White.copy(alpha = 0.78f) else AstroMute
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Success Banner after submitting
        if (submittedSuccess) {
            item(key = "samvad_success") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFFF2FFF5),
                    border = BorderStroke(1.5.dp, Color(0xFF2E7D32).copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = Color(0xFF2E7D32), modifier = Modifier.size(22.dp))
                            Text(
                                text = if (isHi) "आपका परामर्श अनुरोध दर्ज हो गया!" else "Your consultation request is recorded!",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = Color(0xFF1B5E20)
                                )
                            )
                        }
                        Text(
                            text = if (isHi) {
                                "यह अनुरोध आपके 'पूरा इतिहास' में सुरक्षित सहेज लिया गया है।"
                            } else {
                                "This request has been saved securely in your History tab."
                            },
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 12.sp,
                                color = Color(0xFF2E5C32)
                            )
                        )
                        Surface(
                            onClick = onOpenHistory,
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF2E7D32),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.History, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isHi) "पूरा इतिहास देखें" else "View History",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        // Booking / Contact Request Form
        item(key = "samvad_form") {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                border = BorderStroke(1.2.dp, AstroGold.copy(alpha = 0.45f)),
                shadowElevation = 5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = if (isHi) {
                            "${selectedMode.labelHi} — विवरण भरें"
                        } else {
                            "${selectedMode.labelEn} — Booking Details"
                        },
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontSize = 23.sp,
                            color = AstroInk
                        )
                    )

                    AstroTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = if (isHi) "आपका नाम *" else "Your Name *",
                        placeholder = if (isHi) "पूरा नाम लिखें" else "Enter full name",
                        testTag = "astro_samvad_name_input"
                    )

                    AstroTextField(
                        value = contactNumber,
                        onValueChange = { contactNumber = it },
                        label = if (isHi) "मोबाइल / व्हाट्सएप नंबर *" else "Mobile / WhatsApp Number *",
                        placeholder = if (isHi) "10 अंकों का नंबर" else "10-digit number",
                        testTag = "astro_samvad_phone_input"
                    )

                    // Topic chips
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isHi) "विषय चुनें" else "Select Topic",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = AstroDeep
                            )
                        )
                        val activeTopics = if (isHi) topicsHi else topicsEn
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeTopics.forEachIndexed { idx, label ->
                                AstroSelectableChip(
                                    label = label,
                                    selected = selectedTopicIdx == idx,
                                    onClick = { selectedTopicIdx = idx }
                                )
                            }
                        }
                    }

                    // Preferred time slot
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isHi) "पसंदीदा समय" else "Preferred Time Slot",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = AstroDeep
                            )
                        )
                        val activeSlots = if (isHi) slotsHi else slotsEn
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeSlots.forEachIndexed { idx, slot ->
                                AstroSelectableChip(
                                    label = slot,
                                    selected = selectedSlotIdx == idx,
                                    onClick = { selectedSlotIdx = idx }
                                )
                            }
                        }
                    }

                    AstroTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = if (isHi) "आपका प्रश्न / संदेश *" else "Your Question / Message *",
                        placeholder = if (isHi) {
                            "अपनी जन्म तिथि, समय या जो पूछना चाहते हैं वह लिखें..."
                        } else {
                            "Share your birth details or question..."
                        },
                        minLines = 3,
                        testTag = "astro_samvad_message_input"
                    )

                    Surface(
                        onClick = {
                            val cleanName = name.trim()
                            val cleanPhone = contactNumber.trim()
                            val cleanMsg = message.trim()
                            if (cleanName.isBlank() || cleanPhone.length < 7 || cleanMsg.isBlank()) {
                                onShowToast(
                                    if (isHi) "कृपया नाम, संपर्क नंबर और अपना प्रश्न भरें"
                                    else "Please enter name, phone number and message"
                                )
                            } else {
                                val topicHi = topicsHi[selectedTopicIdx]
                                val topicEn = topicsEn[selectedTopicIdx]
                                val slotHi = slotsHi[selectedSlotIdx]
                                val slotEn = slotsEn[selectedSlotIdx]
                                val summary = "$cleanName • $cleanPhone • ${if (isHi) slotHi else slotEn}\n$cleanMsg"
                                onSubmitRequest(
                                    "${selectedMode.labelHi} — $topicHi",
                                    "${selectedMode.labelEn} — $topicEn",
                                    if (isHi) "$topicHi • $slotHi" else "$topicEn • $slotEn",
                                    summary
                                )
                                submittedSuccess = true
                                message = ""
                                onShowToast(if (isHi) "अनुरोध सफलतापूर्वक सहेजा गया" else "Request saved successfully")
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("astro_samvad_submit_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AstroBrandGrad)
                                .padding(vertical = 14.dp, horizontal = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isHi) "परामर्श बुकिंग दर्ज करें" else "Submit Consultation Request",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                )
                                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    // Secondary helper link to search existing Kundali
                    Surface(
                        onClick = onOpenSearch,
                        shape = RoundedCornerShape(16.dp),
                        color = AstroCream,
                        border = BorderStroke(1.dp, AstroGold.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Rounded.Search, null, tint = AstroDeep, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isHi) "पोर्टल पर जन्म कुंडली खोजें" else "Search Janm Kundali on Portal",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = AstroDeep
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AstroHistoryPage(
    isHi: Boolean,
    historyItems: List<AstroHistoryEntry>,
    onDeleteItem: (String) -> Unit,
    onClearAll: () -> Unit,
    onGoSamvad: () -> Unit,
    onGoKundali: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf<AstroHistoryCategory?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filtered = remember(historyItems, activeFilter) {
        if (activeFilter == null) historyItems else historyItems.filter { it.category == activeFilter }
    }
    val samvadCount = remember(historyItems) { historyItems.count { it.category == AstroHistoryCategory.SAMVAD } }
    val kundaliCount = remember(historyItems) { historyItems.count { it.category == AstroHistoryCategory.KUNDALI } }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = AstroBg,
            title = {
                Text(
                    text = if (isHi) "पूरा इतिहास साफ़ करें?" else "Clear Full History?",
                    style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontSize = 22.sp, color = AstroInk)
                )
            },
            text = {
                Text(
                    text = if (isHi) {
                        "सभी सहेजे गए परामर्श अनुरोध और सेवा रिकॉर्ड हटा दिए जाएँगे।"
                    } else {
                        "All recorded consultation requests and service logs will be removed."
                    },
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, color = AstroMute)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearDialog = false
                    onClearAll()
                }) {
                    Text(
                        text = if (isHi) "साफ़ करें" else "Clear",
                        color = AstroSindoor,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(text = if (isHi) "रद्द करें" else "Cancel", color = AstroInk)
                }
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("astro_history_page")
    ) {
        // Heading + Clear action
        item(key = "hist_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    AstroSectionHeading(
                        eyebrow = if (isHi) "आपकी गतिविधियाँ" else "Your Records",
                        titleStart = if (isHi) "पूरा " else "Full ",
                        titleGradient = if (isHi) "इतिहास" else "History"
                    )
                }
                if (historyItems.isNotEmpty()) {
                    Surface(
                        onClick = { showClearDialog = true },
                        shape = RoundedCornerShape(50),
                        color = AstroCream,
                        border = BorderStroke(1.dp, AstroSindoor.copy(alpha = 0.35f)),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, null, tint = AstroSindoor, modifier = Modifier.size(16.dp))
                            Text(
                                text = if (isHi) "साफ़ करें" else "Clear",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = AstroSindoor
                                )
                            )
                        }
                    }
                }
            }
        }

        // Summary Strip
        item(key = "hist_stats") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AstroStatMiniCard(
                    label = if (isHi) "कुल रिकॉर्ड" else "Total",
                    value = historyItems.size.toString(),
                    modifier = Modifier.weight(1f)
                )
                AstroStatMiniCard(
                    label = if (isHi) "संवाद" else "Samvad",
                    value = samvadCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                AstroStatMiniCard(
                    label = if (isHi) "कुंडली" else "Kundali",
                    value = kundaliCount.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Filter Chips
        item(key = "hist_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AstroSelectableChip(
                    label = if (isHi) "सभी" else "All",
                    selected = activeFilter == null,
                    onClick = { activeFilter = null }
                )
                AstroSelectableChip(
                    label = if (isHi) "ज्योतिषीय संवाद" else "Samvad",
                    selected = activeFilter == AstroHistoryCategory.SAMVAD,
                    onClick = { activeFilter = AstroHistoryCategory.SAMVAD }
                )
                AstroSelectableChip(
                    label = if (isHi) "कुंडली" else "Kundali",
                    selected = activeFilter == AstroHistoryCategory.KUNDALI,
                    onClick = { activeFilter = AstroHistoryCategory.KUNDALI }
                )
                AstroSelectableChip(
                    label = if (isHi) "सेवाएँ व पंचांग" else "Services",
                    selected = activeFilter == AstroHistoryCategory.SERVICE,
                    onClick = { activeFilter = AstroHistoryCategory.SERVICE }
                )
            }
        }

        if (filtered.isEmpty()) {
            item(key = "hist_empty") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    border = BorderStroke(1.2.dp, AstroGold.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(AstroCream)
                                .border(1.5.dp, AstroGold.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.History, null, tint = AstroOrange, modifier = Modifier.size(30.dp))
                        }
                        Text(
                            text = if (isHi) "अभी कोई इतिहास नहीं है" else "No history recorded yet",
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontSize = 23.sp,
                                color = AstroInk
                            ),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isHi) {
                                "जब आप ज्योतिषी से संवाद बुक करेंगे, कुंडली विवरण सहेजेंगे या कोई सेवा खोलेंगे, तो वह सब यहाँ दिखाई देगा।"
                            } else {
                                "Your consultation bookings, saved Kundali profiles, and opened services will appear here automatically."
                            },
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                                color = AstroMute
                            ),
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                onClick = onGoSamvad,
                                shape = RoundedCornerShape(50),
                                color = Color.Transparent,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(AstroBrandGrad)
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isHi) "ज्योतिषीय संवाद" else "Astro Samvad",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = Color.White
                                        )
                                    )
                                }
                            }
                            Surface(
                                onClick = onGoKundali,
                                shape = RoundedCornerShape(50),
                                color = AstroCream,
                                border = BorderStroke(1.dp, AstroGold),
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isHi) "आपकी कुंडली" else "Your Kundali",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = AstroDeep
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                AstroHistoryEntryCard(
                    entry = entry,
                    isHi = isHi,
                    onDelete = { onDeleteItem(entry.id) }
                )
            }
        }
    }
}

@Composable
internal fun AstroMyKundaliPage(
    isHi: Boolean,
    isLoggedIn: Boolean,
    userDisplayName: String,
    userHandle: String,
    userPhotoUrl: String,
    kundalis: List<SavedKundaliEntry>,
    onSaveKundali: (SavedKundaliEntry) -> Unit,
    onDeleteKundali: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenPanchang: () -> Unit,
    onOpenSamvad: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showFormDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<SavedKundaliEntry?>(null) }

    if (showFormDialog) {
        AstroKundaliEditorDialog(
            isHi = isHi,
            existing = editingEntry,
            defaultName = if (editingEntry == null && isLoggedIn && userDisplayName.isNotBlank()) userDisplayName else "",
            onDismiss = {
                showFormDialog = false
                editingEntry = null
            },
            onSave = { entry ->
                onSaveKundali(entry)
                showFormDialog = false
                editingEntry = null
                onShowToast(if (isHi) "कुंडली विवरण सहेजा गया" else "Kundali details saved")
            },
            onInvalid = {
                onShowToast(if (isHi) "कृपया नाम, जन्म तिथि व जन्म स्थान भरें" else "Please enter name, birth date and place")
            }
        )
    }

    LazyColumn(
        contentPadding = PaddingValues(top = 14.dp, bottom = 120.dp, start = 18.dp, end = 18.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("astro_kundali_page")
    ) {
        // Heading + Add Kundali Button
        item(key = "kundali_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    AstroSectionHeading(
                        eyebrow = if (isHi) "वैदिक जन्म पत्रिका" else "Vedic Birth Chart",
                        titleStart = if (isHi) "आपकी " else "Your ",
                        titleGradient = if (isHi) "कुंडली" else "Kundali"
                    )
                }
                Surface(
                    onClick = {
                        editingEntry = null
                        showFormDialog = true
                    },
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    shadowElevation = 5.dp,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("astro_add_kundali_btn")
                ) {
                    Row(
                        modifier = Modifier
                            .background(AstroBrandGrad)
                            .padding(horizontal = 15.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isHi) "जोड़ें" else "Add",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.5.sp,
                                color = Color.White
                            )
                        )
                    }
                }
            }
        }

        // Logged-in User Profile Card (photo + name)
        if (isLoggedIn && userDisplayName.isNotBlank()) {
            item(key = "kundali_user_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = AstroInk,
                    border = BorderStroke(1.2.dp, AstroGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.dp, AstroGold2, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (userPhotoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(userPhotoUrl)
                                        .memoryCachePolicy(CachePolicy.ENABLED)
                                        .diskCachePolicy(CachePolicy.ENABLED)
                                        .crossfade(true)
                                        .build(),
                                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                    contentDescription = userDisplayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Icon(Icons.Rounded.Person, null, tint = AstroOrange, modifier = Modifier.size(26.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userDisplayName,
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontSize = 21.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (userHandle.isNotBlank()) {
                                Text(
                                    text = if (userHandle.startsWith("@")) userHandle else "@$userHandle",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 11.5.sp,
                                        color = AstroGold2
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AstroBrandGrad)
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isHi) "साधक" else "Member",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        // Primary Saved Kundali with Sacred North-Indian Diamond Chart Visual
        if (kundalis.isNotEmpty()) {
            val primary = kundalis.first()
            item(key = "primary_kundali_${primary.id}") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, AstroGold),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isHi) "प्रमुख कुंडली" else "PRIMARY KUNDALI",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                        letterSpacing = 1.8.sp,
                                        color = AstroSindoor
                                    )
                                )
                                Text(
                                    text = primary.name,
                                    style = TextStyle(
                                        fontFamily = TiroDevanagariFontFamily,
                                        fontSize = 26.sp,
                                        color = AstroInk
                                    )
                                )
                            }
                            Row {
                                IconButton(onClick = {
                                    editingEntry = primary
                                    showFormDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, if (isHi) "संपादित करें" else "Edit", tint = AstroOrange)
                                }
                                IconButton(onClick = { onDeleteKundali(primary.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, if (isHi) "हटाएँ" else "Delete", tint = AstroSindoor)
                                }
                            }
                        }

                        // Sacred North-Indian Kundali Diamond Diagram
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            NorthIndianKundaliMotif(
                                modifier = Modifier
                                    .size(112.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFFFFF8EC))
                                    .border(1.5.dp, AstroGold, RoundedCornerShape(14.dp))
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                KundaliMetaLine(Icons.Rounded.CalendarMonth, primary.birthDate.ifBlank { "—" })
                                KundaliMetaLine(Icons.Rounded.Schedule, primary.birthTime.ifBlank { "—" })
                                KundaliMetaLine(Icons.Rounded.LocationOn, primary.birthPlace.ifBlank { "—" })
                                if (primary.rashi.isNotBlank()) {
                                    KundaliMetaLine(Icons.Rounded.AutoAwesome, "${if (isHi) "राशि" else "Rashi"}: ${primary.rashi}")
                                }
                            }
                        }
                    }
                }
            }

            if (kundalis.size > 1) {
                item(key = "all_kundalis_heading") {
                    AstroSectionHeading(
                        eyebrow = if (isHi) "परिवार व अन्य" else "Family & Saved",
                        titleStart = if (isHi) "सभी " else "All ",
                        titleGradient = if (isHi) "कुंडलियाँ" else "Kundalis"
                    )
                }
                items(kundalis.drop(1), key = { it.id }) { k ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AstroGold.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(AstroBrandGrad),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.GridView, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = k.name,
                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AstroInk)
                                )
                                Text(
                                    text = listOf(k.birthDate, k.birthTime, k.birthPlace).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.5.sp, color = AstroMute),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = {
                                editingEntry = k
                                showFormDialog = true
                            }) {
                                Icon(Icons.Rounded.Edit, if (isHi) "संपादित करें" else "Edit", tint = AstroOrange, modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { onDeleteKundali(k.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, if (isHi) "हटाएँ" else "Delete", tint = AstroSindoor, modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "kundali_empty") {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = Color.White,
                    border = BorderStroke(1.2.dp, AstroGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        NorthIndianKundaliMotif(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFFFF8EC))
                                .border(1.5.dp, AstroGold, RoundedCornerShape(16.dp))
                        )
                        Text(
                            text = if (isHi) "अपना जन्म विवरण सहेजें" else "Save Your Birth Details",
                            style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontSize = 24.sp, color = AstroInk),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isHi) {
                                "अपनी व परिवार की जन्म तिथि, समय और स्थान सुरक्षित रखें ताकि परामर्श व विश्लेषण तुरंत उपलब्ध रहे।"
                            } else {
                                "Save your and your family's birth date, time and place for instant access during consultation."
                            },
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.5.sp, lineHeight = 19.sp, color = AstroMute),
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            onClick = {
                                editingEntry = null
                                showFormDialog = true
                            },
                            shape = RoundedCornerShape(50),
                            color = Color.Transparent,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(AstroBrandGrad)
                                    .padding(horizontal = 22.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isHi) "नई कुंडली जोड़ें" else "Add New Kundali",
                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color.White)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item(key = "kundali_quick_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AstroConsultRowCard(
                    def = AstroServiceDef(
                        "searchKundaliQuick", Icons.Rounded.Search,
                        "Search Janm Kundali", "जन्म कुंडली खोजें",
                        "Find Kundali on Sanatanam portal", "सनातनम् पोर्टल पर कुंडली खोजें"
                    ),
                    isHi = isHi,
                    onClick = onOpenSearch
                )
                AstroConsultRowCard(
                    def = AstroServiceDef(
                        "panchangQuick", Icons.Rounded.CalendarMonth,
                        "Today's Sanatan Panchang", "आज का सनातन पंचांग",
                        "Tithi, Nakshatra, Muhurat & Yoga", "तिथि, नक्षत्र, मुहूर्त व योग"
                    ),
                    isHi = isHi,
                    onClick = onOpenPanchang
                )
                AstroConsultRowCard(
                    def = AstroServiceDef(
                        "samvadQuick", Icons.Rounded.Forum,
                        "Talk to an Astrologer", "ज्योतिषी से संवाद करें",
                        "Book a call, meeting or query", "कॉल, मीटिंग या प्रश्न बुक करें"
                    ),
                    isHi = isHi,
                    onClick = onOpenSamvad
                )
            }
        }
    }
}

@Composable
private fun AstroKundaliEditorDialog(
    isHi: Boolean,
    existing: SavedKundaliEntry?,
    defaultName: String,
    onDismiss: () -> Unit,
    onSave: (SavedKundaliEntry) -> Unit,
    onInvalid: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: defaultName) }
    var birthDate by remember { mutableStateOf(existing?.birthDate.orEmpty()) }
    var birthTime by remember { mutableStateOf(existing?.birthTime.orEmpty()) }
    var birthPlace by remember { mutableStateOf(existing?.birthPlace.orEmpty()) }
    var rashi by remember { mutableStateOf(existing?.rashi.orEmpty()) }
    var gotra by remember { mutableStateOf(existing?.gotra.orEmpty()) }
    val genders = if (isHi) listOf("पुरुष", "महिला", "अन्य") else listOf("Male", "Female", "Other")
    var gender by remember { mutableStateOf(existing?.gender ?: genders.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AstroBg,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = if (existing != null) {
                    if (isHi) "कुंडली संपादित करें" else "Edit Kundali"
                } else {
                    if (isHi) "नई कुंडली विवरण" else "New Kundali Details"
                },
                style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontSize = 24.sp, color = AstroInk)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AstroTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = if (isHi) "नाम *" else "Name *",
                    placeholder = if (isHi) "पूरा नाम" else "Full Name",
                    testTag = "astro_kundali_name_input"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    genders.forEach { g ->
                        AstroSelectableChip(label = g, selected = gender == g, onClick = { gender = g })
                    }
                }
                AstroTextField(
                    value = birthDate,
                    onValueChange = { birthDate = it },
                    label = if (isHi) "जन्म तिथि *" else "Birth Date *",
                    placeholder = if (isHi) "उदा. 15/08/1995" else "e.g. 15/08/1995",
                    testTag = "astro_kundali_dob_input"
                )
                AstroTextField(
                    value = birthTime,
                    onValueChange = { birthTime = it },
                    label = if (isHi) "जन्म समय" else "Birth Time",
                    placeholder = if (isHi) "उदा. 06:30 AM" else "e.g. 06:30 AM",
                    testTag = "astro_kundali_tob_input"
                )
                AstroTextField(
                    value = birthPlace,
                    onValueChange = { birthPlace = it },
                    label = if (isHi) "जन्म स्थान *" else "Birth Place *",
                    placeholder = if (isHi) "शहर, राज्य" else "City, State",
                    testTag = "astro_kundali_place_input"
                )
                AstroTextField(
                    value = rashi,
                    onValueChange = { rashi = it },
                    label = if (isHi) "राशि (वैकल्पिक)" else "Rashi (Optional)",
                    placeholder = if (isHi) "उदा. मेष, वृषभ..." else "e.g. Aries, Taurus...",
                    testTag = "astro_kundali_rashi_input"
                )
                AstroTextField(
                    value = gotra,
                    onValueChange = { gotra = it },
                    label = if (isHi) "गोत्र (वैकल्पिक)" else "Gotra (Optional)",
                    placeholder = if (isHi) "यदि ज्ञात हो" else "If known",
                    testTag = "astro_kundali_gotra_input"
                )
            }
        },
        confirmButton = {
            Surface(
                onClick = {
                    if (name.trim().isBlank() || birthDate.trim().isBlank() || birthPlace.trim().isBlank()) {
                        onInvalid()
                    } else {
                        onSave(
                            SavedKundaliEntry(
                                id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                                name = name.trim(),
                                gender = gender,
                                birthDate = birthDate.trim(),
                                birthTime = birthTime.trim(),
                                birthPlace = birthPlace.trim(),
                                rashi = rashi.trim(),
                                gotra = gotra.trim(),
                                createdAtMs = existing?.createdAtMs ?: System.currentTimeMillis()
                            )
                        )
                    }
                },
                shape = RoundedCornerShape(50),
                color = AstroOrange,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = if (isHi) "सहेजें" else "Save",
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = if (isHi) "रद्द करें" else "Cancel", color = AstroInk)
            }
        }
    )
}

@Composable
private fun AstroHistoryEntryCard(
    entry: AstroHistoryEntry,
    isHi: Boolean,
    onDelete: () -> Unit
) {
    val icon = when (entry.category) {
        AstroHistoryCategory.SAMVAD -> Icons.Rounded.Forum
        AstroHistoryCategory.KUNDALI -> Icons.Rounded.GridView
        AstroHistoryCategory.SERVICE -> Icons.Rounded.AutoAwesome
    }
    val dateStr = remember(entry.timestampMs, isHi) {
        val locale = if (isHi) Locale.forLanguageTag("hi-IN") else Locale.forLanguageTag("en-IN")
        SimpleDateFormat("d MMM yyyy • hh:mm a", locale).format(Date(entry.timestampMs))
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AstroGold.copy(alpha = 0.36f)),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (entry.category == AstroHistoryCategory.SAMVAD) AstroBrandGrad else AstroGoldTileGrad),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(21.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (isHi) entry.titleHi else entry.titleEn,
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = AstroInk)
                )
                val sub = if (isHi) entry.subtitleHi else entry.subtitleEn
                if (sub.isNotBlank()) {
                    Text(
                        text = sub,
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.sp, color = AstroMute)
                    )
                }
                if (entry.detail.isNotBlank()) {
                    Text(
                        text = entry.detail,
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.5.sp, lineHeight = 16.sp, color = AstroInk.copy(alpha = 0.8f)),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = dateStr,
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.5.sp, color = AstroMute)
                    )
                    val status = if (isHi) entry.statusHi else entry.statusEn
                    if (status.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(AstroCream)
                                .border(0.8.dp, AstroGold.copy(alpha = 0.5f), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = status,
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 9.5.sp, color = AstroDeep)
                            )
                        }
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, if (isHi) "हटाएँ" else "Delete", tint = AstroMute, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun NorthIndianKundaliMotif(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.padding(8.dp)) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.2f)
        // Outer square
        drawRect(color = AstroSindoor.copy(alpha = 0.72f), style = stroke)
        // Diagonals
        drawLine(AstroGold, Offset(0f, 0f), Offset(w, h), strokeWidth = 2f)
        drawLine(AstroGold, Offset(w, 0f), Offset(0f, h), strokeWidth = 2f)
        // Inner diamond
        val diamond = Path().apply {
            moveTo(w / 2f, 0f)
            lineTo(w, h / 2f)
            lineTo(w / 2f, h)
            lineTo(0f, h / 2f)
            close()
        }
        drawPath(diamond, color = AstroOrange, style = stroke)
        drawCircle(color = AstroSindoor, radius = 4f, center = Offset(w / 2f, h / 2f))
    }
}

@Composable
private fun KundaliMetaLine(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, null, tint = AstroOrange, modifier = Modifier.size(15.dp))
        Text(
            text = text,
            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = AstroInk),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AstroStatMiniCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AstroGold.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontSize = 24.sp, color = AstroDeep)
            )
            Text(
                text = label,
                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 10.5.sp, color = AstroMute),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AstroSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) AstroInk else AstroCream,
        border = BorderStroke(1.dp, if (selected) AstroGold2 else AstroGold.copy(alpha = 0.4f)),
        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = if (selected) Color.White else AstroDeep
                )
            )
        }
    }
}

@Composable
private fun AstroTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    minLines: Int = 1,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontFamily = PoppinsFontFamily, fontSize = 12.sp) },
        placeholder = { Text(placeholder, fontFamily = PoppinsFontFamily, fontSize = 12.5.sp, color = AstroMute.copy(alpha = 0.6f)) },
        minLines = minLines,
        maxLines = if (minLines > 1) 5 else 1,
        singleLine = minLines == 1,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AstroOrange,
            unfocusedBorderColor = AstroGold.copy(alpha = 0.45f),
            focusedLabelColor = AstroDeep,
            cursorColor = AstroOrange,
            focusedContainerColor = Color(0xFFFFFDF9),
            unfocusedContainerColor = Color(0xFFFFFDF9)
        ),
        textStyle = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.5.sp, color = AstroInk),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}
