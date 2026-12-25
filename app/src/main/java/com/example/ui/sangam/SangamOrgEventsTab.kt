package com.example.ui.sangam

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.SangamEventListPageData
import com.example.data.SangamEventSummary
import com.example.data.SangamEventsRepository
import com.example.data.SangamOrgProfileData
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily

// Exact design tokens from /sangam/events.php
internal val EvKesar = Color(0xFFF26B0F)
internal val EvKesarDeep = Color(0xFFB8430A)
internal val EvMaroon = Color(0xFF6B1D0C)
internal val EvGold = Color(0xFFD9A441)
internal val EvIvory = Color(0xFFFFFAF3)
internal val EvCardBorder = Color(0xFFF4DCC0)
internal val EvFieldBorder = Color(0xFFF3D3AC)
internal val EvFieldBg = Color(0xFFFFFDF9)
internal val EvInk = Color(0xFF292524)
internal val EvMuted = Color(0xFF78716C)
internal val EvEmerald = Color(0xFF047857)
internal val EvAppbarBrush = Brush.linearGradient(
    colors = listOf(EvMaroon, EvKesarDeep, EvKesar)
)
internal val EvKesarBtnBrush = Brush.linearGradient(
    colors = listOf(Color(0xFFFF8A1F), EvKesarDeep)
)
internal val EvRoyalBtnBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF8A2A12), EvMaroon)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SangamOrgEventsTabContent(
    org: SangamOrgProfileData,
    isHi: Boolean,
    initialData: SangamEventListPageData? = null,
    onOpenUser: (String) -> Unit = {},
    onRequireLogin: () -> Unit = {},
    onToast: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var activeFilter by remember(org.username) {
        mutableStateOf(initialData?.filterUsername ?: org.username)
    }
    var filterInput by remember(org.username) {
        mutableStateOf(initialData?.filterUsername ?: org.username)
    }
    var reloadToken by remember(org.username) { mutableIntStateOf(0) }
    var isLoading by remember(org.username) { mutableStateOf(initialData == null) }
    var errorMsg by remember(org.username) { mutableStateOf<String?>(null) }
    var pageData by remember(org.username) {
        mutableStateOf(
            initialData ?: SangamEventListPageData(
                filterUsername = org.username,
                headerTitle = "कार्यक्रम: @${org.username}"
            )
        )
    }
    var selectedEventId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(activeFilter, reloadToken) {
        if (initialData != null && reloadToken == 0 && activeFilter == initialData.filterUsername) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        errorMsg = null
        SangamEventsRepository.fetchEventsList(context, activeFilter)
            .onSuccess { data ->
                pageData = data
                isLoading = false
            }
            .onFailure { err ->
                errorMsg = err.message ?: if (isHi) "कार्यक्रम लोड नहीं हो सके।" else "Could not load events."
                isLoading = false
            }
    }

    val matchingSuggestions = remember(filterInput, pageData.orgSuggestions) {
        val q = filterInput.trim().lowercase()
        if (q.isBlank() || q == activeFilter.lowercase()) emptyList()
        else pageData.orgSuggestions.filter {
            it.username.lowercase().contains(q) || it.label.lowercase().contains(q)
        }.take(5)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("org_events_tab_content"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section Header (exact events.php header)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = pageData.headerTitle.ifBlank {
                    if (activeFilter.isNotBlank()) "कार्यक्रम: @$activeFilter"
                    else if (isHi) "सभी कार्यक्रम (Events)" else "All Events"
                },
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = EvMaroon
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (activeFilter.isNotBlank()) {
                Text(
                    text = if (isHi) "सभी देखें" else "View All",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = EvKesarDeep
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable {
                            filterInput = ""
                            activeFilter = ""
                            reloadToken++
                        }
                        .padding(horizontal = 8.dp, vertical = 14.dp)
                        .testTag("events_view_all_btn")
                )
            }
        }

        // Organisation / Username Filter Bar (exact events.php filter card)
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            border = BorderStroke(1.dp, EvCardBorder),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = filterInput,
                    onValueChange = { filterInput = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Organisation / Username filter (e.g. sanatan_seva_samiti)",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 12.sp,
                                color = EvMuted
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EvKesar,
                        unfocusedBorderColor = EvFieldBorder,
                        focusedContainerColor = EvFieldBg,
                        unfocusedContainerColor = EvFieldBg,
                        focusedTextColor = EvInk,
                        unfocusedTextColor = EvInk
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("events_filter_input")
                )

                if (matchingSuggestions.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchingSuggestions.forEach { opt ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = EvIvory,
                                border = BorderStroke(1.dp, EvFieldBorder),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clickable {
                                        filterInput = opt.username
                                        activeFilter = opt.username
                                        reloadToken++
                                    }
                            ) {
                                Text(
                                    text = "${opt.label} (@${opt.username})",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EvMaroon
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(EvKesarBtnBrush)
                            .clickable {
                                activeFilter = SangamEventsRepository.sanitizeFilterUsername(filterInput)
                                reloadToken++
                            }
                            .testTag("events_filter_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Filter",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            )
                        }
                    }

                    if (activeFilter.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                            border = BorderStroke(1.5.dp, Color(0xFFF3C796)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable {
                                    filterInput = ""
                                    activeFilter = ""
                                    reloadToken++
                                }
                                .testTag("events_reset_btn")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            ) {
                                Text(
                                    text = "Reset",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = EvKesarDeep
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                color = EvKesar,
                trackColor = EvCardBorder,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
            )
        }

        if (errorMsg != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFFEF2F2),
                border = BorderStroke(1.dp, Color(0xFFFECACA)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 12.sp,
                            color = Color(0xFFB91C1C)
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFFECACA)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { reloadToken++ }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = if (isHi) "पुनः प्रयास" else "Retry",
                                tint = Color(0xFFB91C1C),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isHi) "पुनः प्रयास" else "Retry",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = Color(0xFFB91C1C)
                                )
                            )
                        }
                    }
                }
            }
        }

        // Empty State (exact events.php wording)
        if (!isLoading && errorMsg == null && pageData.events.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, EvCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("events_empty_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(text = "🪔", fontSize = 36.sp)
                    Text(
                        text = "अभी कोई कार्यक्रम उपलब्ध नहीं है।",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = EvMuted
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Event Cards
        pageData.events.forEach { ev ->
            SangamEventSummaryCard(
                event = ev,
                onViewClick = { selectedEventId = ev.id }
            )
        }
    }

    // Full-screen pure native Event Detail overlay
    selectedEventId?.let { eid ->
        SangamEventDetailDialog(
            eventId = eid,
            fallbackOrg = org,
            isHi = isHi,
            onDismiss = { selectedEventId = null },
            onOpenUser = { username ->
                selectedEventId = null
                onOpenUser(username)
            },
            onRequireLogin = onRequireLogin,
            onToast = onToast
        )
    }
}

@Composable
internal fun SangamEventSummaryCard(
    event: SangamEventSummary,
    onViewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        border = BorderStroke(1.dp, EvCardBorder),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onViewClick)
            .testTag("event_card_${event.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Banner image / video preview / royal ॐ fallback
            when {
                event.bannerUrl.isNotBlank() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(196.dp)
                            .background(if (event.bannerIsVideo) Color.Black else EvIvory)
                    ) {
                        AsyncImage(
                            model = event.bannerUrl,
                            contentDescription = event.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (event.bannerIsVideo) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .align(Alignment.Center)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "वीडियो",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .background(EvAppbarBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ॐ",
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontSize = 46.sp,
                                color = Color(0xFFFDE68A)
                            )
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (event.startDate.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFFFF7ED),
                            border = BorderStroke(1.dp, Color(0xFFFED7AA))
                        ) {
                            Text(
                                text = "📅 ${event.startDate}",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color(0xFF9A3412)
                                ),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFFBEB),
                        border = BorderStroke(1.dp, Color(0xFFFCD34D))
                    ) {
                        Text(
                            text = "🎟️ ${event.feeBadgeText}",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color(0xFF78350F)
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = event.title,
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        lineHeight = 26.sp,
                        color = EvMaroon
                    )
                )

                if (event.shortDescription.isNotBlank()) {
                    Text(
                        text = event.shortDescription,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFF57534E)
                        ),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(EvKesarBtnBrush)
                        .clickable(onClick = onViewClick)
                        .testTag("event_view_btn_${event.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "View →",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    )
                }
            }
        }
    }
}
