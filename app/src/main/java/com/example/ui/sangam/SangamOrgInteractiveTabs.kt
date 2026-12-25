package com.example.ui.sangam

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import coil.request.ImageRequest
import com.example.R
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamOrgDonateSubTab
import com.example.data.SangamOrgProfileData
import com.example.data.SangamOrgRepository
import com.example.data.SangamPadadhikariLocation
import com.example.data.SangamPadadhikariMember
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pure native Events tab — zero WebView.
 * Ready to bind directly to the live native Events backend once provided.
 */
@Composable
internal fun SangamOrgEventsTabContent(
    org: SangamOrgProfileData,
    isHi: Boolean,
    modifier: Modifier = Modifier
) {
    OrgNativePendingSectionCard(
        icon = Icons.Rounded.Event,
        title = if (isHi) "इवेंट एवं कार्यक्रम" else "Events & Programmes",
        subtitle = if (isHi) {
            "${org.displayNameForLang(true)} के कार्यक्रम, उत्सव और आयोजनों की लाइव जानकारी यहाँ शीघ्र ही सीधे ऐप में उपलब्ध होगी।"
        } else {
            "Live events, gatherings and announcements from ${org.displayNameForLang(false)} will appear natively here."
        },
        badgeText = if (isHi) "नेटिव मॉड्यूल तैयार" else "Native Section",
        testTag = "org_events_tab_content",
        modifier = modifier
    )
}

/**
 * Pure native Donate tab — zero WebView.
 * Preserves exact sangthan.php दान पेज / दान सूची sub-toggle UI ready for real APIs.
 */
@Composable
internal fun SangamOrgDonateTabContent(
    org: SangamOrgProfileData,
    isHi: Boolean,
    eventId: Long = 0L,
    onRequireLogin: () -> Unit = {},
    onToast: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var subTab by remember(org.username) { mutableStateOf(SangamOrgDonateSubTab.PAGE) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("org_donate_tab_content"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(Color(0xFFF3E8DA))
                .border(1.dp, OrgLine, RoundedCornerShape(50))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OrgSubTogglePill(
                label = if (isHi) "दान पेज" else "Donate",
                icon = Icons.Rounded.Favorite,
                selected = subTab == SangamOrgDonateSubTab.PAGE,
                onClick = { subTab = SangamOrgDonateSubTab.PAGE },
                testTag = "org_subtab_daan_page",
                modifier = Modifier.weight(1f)
            )
            OrgSubTogglePill(
                label = if (isHi) "दान सूची" else "Donors List",
                icon = Icons.AutoMirrored.Rounded.ListAlt,
                selected = subTab == SangamOrgDonateSubTab.LIST,
                onClick = { subTab = SangamOrgDonateSubTab.LIST },
                testTag = "org_subtab_daan_list",
                modifier = Modifier.weight(1f)
            )
        }

        if (subTab == SangamOrgDonateSubTab.PAGE) {
            SangamOrgDaanCard(
                org = org,
                isHi = isHi,
                eventId = eventId,
                onRequireLogin = onRequireLogin,
                onToast = onToast
            )
        } else {
            OrgNativePendingSectionCard(
                icon = Icons.AutoMirrored.Rounded.ListAlt,
                title = if (isHi) "दान सूची एवं पारदर्शिता" else "Donors List",
                subtitle = if (isHi) {
                    "पंजीकृत दानदाताओं की लाइव सूची एवं रसीद विवरण यहाँ नेटिव कार्ड के रूप में दिखेंगे।"
                } else {
                    "Live donor records and receipts will appear natively here."
                },
                badgeText = if (isHi) "दान सूची" else "Donors List",
                testTag = "org_daan_list_native"
            )
        }
    }
}

@Composable
private fun OrgNativePendingSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeText: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, OrgLine),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFFBF4), Color.White)
                    )
                )
                .padding(horizontal = 20.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(OrgSaffron, OrgBhagwa))
                    )
                    .border(2.dp, Color(0xFFFFE0B2), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFFFF3E0))
                    .border(1.dp, OrgGold.copy(alpha = 0.7f), RoundedCornerShape(50))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = badgeText,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        color = OrgBhagwaDeep
                    )
                )
            }

            Text(
                text = title,
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = OrgBhagwaDeep
                ),
                textAlign = TextAlign.Center
            )

            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = OrgMuted
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Pure native Padadhikari tab — zero WebView.
 * Uses real AJAX endpoint padadhikari.php?org={slug}&ajax=1&action=...
 */
@Composable
internal fun SangamOrgTeamTabContent(
    org: SangamOrgProfileData,
    isHi: Boolean,
    onOpenUser: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchQuery by remember(org.username) { mutableStateOf("") }
    var searchResults by remember(org.username) { mutableStateOf<List<SangamPadadhikariMember>>(emptyList()) }
    var isSearching by remember(org.username) { mutableStateOf(false) }
    var searchFailed by remember(org.username) { mutableStateOf(false) }

    // 5 cascading levels matching padadhikari.php
    val levels = remember(isHi) {
        listOf(
            "rashtriya" to (if (isHi) "राष्ट्रीय कार्यकारिणी" else "National Committee"),
            "states" to (if (isHi) "प्रदेश कार्यकारिणी" else "State Committee"),
            "districts" to (if (isHi) "जिला कार्यकारिणी" else "District Committee"),
            "tehsils" to (if (isHi) "तहसील कार्यकारिणी" else "Tehsil Committee"),
            "villages" to (if (isHi) "ग्राम कार्यकारिणी" else "Village Committee")
        )
    }

    var expandedKey by remember(org.username) { mutableStateOf<String?>("rashtriya") }
    var retryToken by remember(org.username) { mutableIntStateOf(0) }
    var rashtriyaMembers by remember(org.username) { mutableStateOf<List<SangamPadadhikariMember>>(emptyList()) }
    var levelLocations by remember(org.username) { mutableStateOf<Map<String, List<SangamPadadhikariLocation>>>(emptyMap()) }
    var selectedLocationMembers by remember(org.username) { mutableStateOf<Map<String, List<SangamPadadhikariMember>>>(emptyMap()) }
    var loadingKey by remember(org.username) { mutableStateOf<String?>(null) }
    var errorKey by remember(org.username) { mutableStateOf<String?>(null) }

    // Debounced live search
    LaunchedEffect(searchQuery, org.username) {
        val q = searchQuery.trim()
        if (q.length < 2) {
            searchResults = emptyList()
            isSearching = false
            searchFailed = false
            return@LaunchedEffect
        }
        isSearching = true
        searchFailed = false
        delay(350L)
        SangamOrgRepository.fetchPadadhikariList(
            context = context,
            orgSlug = org.username,
            action = "search",
            extraParams = mapOf("q" to q)
        ).onSuccess { json ->
            searchResults = SangamOrgRepository.parseMembersFromJson(json)
            isSearching = false
        }.onFailure {
            searchFailed = true
            isSearching = false
        }
    }

    // Load active committee level
    LaunchedEffect(expandedKey, org.username, retryToken) {
        val key = expandedKey ?: return@LaunchedEffect
        if (retryToken == 0) {
            if (key == "rashtriya" && rashtriyaMembers.isNotEmpty()) return@LaunchedEffect
            if (key != "rashtriya" && levelLocations[key]?.isNotEmpty() == true) return@LaunchedEffect
        }
        loadingKey = key
        errorKey = null
        SangamOrgRepository.fetchPadadhikariList(
            context = context,
            orgSlug = org.username,
            action = key
        ).onSuccess { json ->
            if (key == "rashtriya") {
                val parsed = SangamOrgRepository.parseMembersFromJson(json)
                rashtriyaMembers = parsed
                if (parsed.isEmpty()) errorKey = key
            } else {
                val locs = SangamOrgRepository.parseLocationsFromJson(json)
                levelLocations = levelLocations + (key to locs)
                if (locs.isEmpty()) {
                    val direct = SangamOrgRepository.parseMembersFromJson(json)
                    if (direct.isNotEmpty()) {
                        selectedLocationMembers = selectedLocationMembers + ("$key::all" to direct)
                    } else {
                        errorKey = key
                    }
                }
            }
            loadingKey = null
        }.onFailure {
            errorKey = key
            loadingKey = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("org_team_tab_content"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = if (isHi) "पदाधिकारी कार्यकारिणी" else "Organisation Team",
            style = TextStyle(
                fontFamily = TiroDevanagariFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = OrgBhagwaDeep
            )
        )

        // Live search input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = OrgBhagwa) },
            placeholder = {
                Text(
                    text = if (isHi) "नाम, पद या जिला खोजें..." else "Search name, role or district...",
                    fontFamily = PoppinsFontFamily,
                    fontSize = 13.sp
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = OrgBhagwa,
                unfocusedBorderColor = OrgLine,
                focusedTextColor = OrgInk,
                unfocusedTextColor = OrgInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("org_team_search_input")
        )

        if (searchQuery.trim().length >= 2) {
            when {
                isSearching -> Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OrgBhagwa, modifier = Modifier.size(26.dp))
                }
                searchFailed || searchResults.isEmpty() -> OrgEmptyStateCard(
                    emoji = "🔎",
                    title = if (isHi) "कोई पदाधिकारी नहीं मिला" else "No results found",
                    subtitle = if (isHi) "कृपया दूसरा नाम, पद या जिला खोजें।" else "Try searching another name, role or district.",
                    testTag = "org_team_search_empty"
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    searchResults.forEach { member ->
                        PadadhikariMemberCard(member = member, onOpenUser = onOpenUser)
                    }
                }
            }
        } else {
            // 5 Cascading Accordions
            levels.forEach { (key, title) ->
                val isOpen = expandedKey == key
                val isLoading = loadingKey == key
                val hasError = errorKey == key
                val locs = levelLocations[key].orEmpty()
                val directMembers = if (key == "rashtriya") rashtriyaMembers else selectedLocationMembers["$key::all"].orEmpty()

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, if (isOpen) OrgSaffron else OrgLine),
                    shadowElevation = if (isOpen) 3.dp else 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("org_team_accordion_$key")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable {
                                    expandedKey = if (isOpen) null else key
                                    retryToken = 0
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (isOpen) OrgBhagwa else Color(0xFFFFF1DF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalance,
                                        contentDescription = null,
                                        tint = if (isOpen) Color.White else OrgBhagwa,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = title,
                                    style = TextStyle(
                                        fontFamily = TiroDevanagariFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = OrgBhagwaDeep
                                    )
                                )
                            }
                            Icon(
                                imageVector = if (isOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = OrgBhagwa
                            )
                        }

                        AnimatedVisibility(visible = isOpen) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFFFFFBF6))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isLoading) {
                                    Box(Modifier.fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = OrgBhagwa, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                    }
                                } else if (directMembers.isNotEmpty()) {
                                    directMembers.forEach { member ->
                                        PadadhikariMemberCard(member = member, onOpenUser = onOpenUser)
                                    }
                                } else if (locs.isNotEmpty()) {
                                    locs.forEach { loc ->
                                        val cacheKey = "$key::${loc.name}"
                                        val members = selectedLocationMembers[cacheKey]
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color.White,
                                            border = BorderStroke(0.8.dp, OrgLine),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .defaultMinSize(minHeight = 48.dp)
                                                        .clickable {
                                                            if (members != null) {
                                                                selectedLocationMembers = selectedLocationMembers - cacheKey
                                                            } else {
                                                                scope.launch {
                                                                    val paramKey = when (key) {
                                                                        "states" -> "state"
                                                                        "districts" -> "district"
                                                                        "tehsils" -> "tehsil"
                                                                        else -> "village"
                                                                    }
                                                                    SangamOrgRepository.fetchPadadhikariList(
                                                                        context = context,
                                                                        orgSlug = org.username,
                                                                        action = "members",
                                                                        extraParams = mapOf(paramKey to loc.name, "level" to key)
                                                                    ).onSuccess { json ->
                                                                        selectedLocationMembers = selectedLocationMembers +
                                                                            (cacheKey to SangamOrgRepository.parseMembersFromJson(json))
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = loc.name,
                                                        style = TextStyle(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.SemiBold,
                                                            fontSize = 13.sp,
                                                            color = OrgInk
                                                        ),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (loc.count > 0) {
                                                        Text(
                                                            text = "${loc.count}",
                                                            style = TextStyle(
                                                                fontFamily = PoppinsFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 11.5.sp,
                                                                color = OrgBhagwa
                                                            ),
                                                            modifier = Modifier.padding(end = 6.dp)
                                                        )
                                                    }
                                                    Icon(
                                                        imageVector = if (members != null) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                        contentDescription = null,
                                                        tint = OrgMuted,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                if (members != null) {
                                                    Column(
                                                        modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        if (members.isEmpty()) {
                                                            Text(
                                                                text = if (isHi) "कोई सदस्य उपलब्ध नहीं" else "No members listed",
                                                                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.sp, color = OrgMuted)
                                                            )
                                                        } else {
                                                            members.forEach { m -> PadadhikariMemberCard(m, onOpenUser) }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else if (hasError) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (isHi) "इस स्तर के पदाधिकारी अभी उपलब्ध नहीं हैं।" else "No committee records available yet.",
                                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.5.sp, color = OrgMuted),
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 10.dp)
                                        )
                                        Surface(
                                            onClick = { retryToken++ },
                                            shape = RoundedCornerShape(50),
                                            color = OrgBhagwa,
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("org_team_retry_$key")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = if (isHi) "पुनः प्रयास" else "Retry",
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.sp,
                                                        color = Color.White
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
        }
    }
}

@Composable
private fun PadadhikariMemberCard(
    member: SangamPadadhikariMember,
    onOpenUser: (String) -> Unit
) {
    val context = LocalContext.current
    Surface(
        onClick = {
            if (member.username.isNotBlank()) onOpenUser(member.username)
            else if (member.profileUrl.isNotBlank()) QrAndCardHelper.openExternalUrl(context, member.profileUrl)
        },
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(0.8.dp, OrgLine),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SangamRealAvatar(
                photoUrl = member.photoUrl,
                displayName = member.name.ifBlank { member.username },
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, OrgGold, CircleShape),
                fontSizeSp = 15f
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = member.name,
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = OrgInk
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (member.designation.isNotBlank()) {
                    Text(
                        text = member.designation,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = OrgBhagwa
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (member.location.isNotBlank()) {
                    Text(
                        text = member.location,
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.5.sp, color = OrgMuted),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
