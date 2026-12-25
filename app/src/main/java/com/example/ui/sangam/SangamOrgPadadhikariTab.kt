package com.example.ui.sangam

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.SanatanamNetworkClient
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
 * Pure native Padadhikari tab — ZERO WebView.
 * Exact 1:1 implementation of /sangam/padadhikari.php:
 * - Org logo + name + tagline header
 * - Live global search (?action=search&q=..., 220ms debounce, returns items[])
 * - 5 exact level_code accordions: rashtriya, pradesh, jila, tehsil, gram
 * - Full cascading chip selectors: State -> District -> Tehsil -> Village -> Members
 * - Real avatar_url + profile frame overlay + verified badge icon + full_designation_hi
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SangamOrgTeamTabContent(
    org: SangamOrgProfileData,
    isHi: Boolean,
    onOpenUser: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember(org.username) { mutableStateOf("") }
    var searchResults by remember(org.username) { mutableStateOf<List<SangamPadadhikariMember>>(emptyList()) }
    var isSearching by remember(org.username) { mutableStateOf(false) }
    var searchFailed by remember(org.username) { mutableStateOf(false) }

    // Exact 5 level_codes matching padadhikari.php
    val levels = remember(isHi) {
        listOf(
            "rashtriya" to (if (isHi) "राष्ट्रीय कार्यकारिणी" else "National Committee"),
            "pradesh" to (if (isHi) "प्रदेश कार्यकारिणी" else "State Committee"),
            "jila" to (if (isHi) "जिला कार्यकारिणी" else "District Committee"),
            "tehsil" to (if (isHi) "तहसील कार्यकारिणी" else "Tehsil Committee"),
            "gram" to (if (isHi) "ग्राम कार्यकारिणी" else "Village Committee")
        )
    }

    var expandedLevel by remember(org.username) { mutableStateOf<String?>("rashtriya") }

    // Live search (exact 220ms debounce matching padadhikari.php)
    LaunchedEffect(searchQuery, org.username) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            searchResults = emptyList()
            isSearching = false
            searchFailed = false
            return@LaunchedEffect
        }
        isSearching = true
        searchFailed = false
        delay(220L)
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("org_team_tab_content"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Minimal Org Header matching padadhikari.php
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFFFBF4),
            border = BorderStroke(1.dp, OrgLine),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SangamRealAvatar(
                    photoUrl = org.profilePhotoUrl,
                    displayName = org.displayNameForLang(isHi),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .border(2.dp, OrgGold, CircleShape),
                    fontSizeSp = 17f
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = org.displayNameForLang(isHi),
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = OrgBhagwaDeep
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isHi) "पदाधिकारी कार्यकारिणी · धर्मो रक्षति रक्षितः" else "Committee Team · Dharmo Rakshati Rakshatah",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.5.sp,
                            color = OrgMuted
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Global Live Search Input
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = OrgBhagwa) },
            placeholder = {
                Text(
                    text = if (isHi) "नाम, यूजरनेम, प्रदेश, जिला, तहसील या ग्राम खोजें..." else "Search name, username, state, district, tehsil or village...",
                    fontFamily = PoppinsFontFamily,
                    fontSize = 12.5.sp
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

        if (searchQuery.trim().isNotEmpty()) {
            when {
                isSearching -> Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = OrgBhagwa, modifier = Modifier.size(26.dp))
                }
                searchFailed || searchResults.isEmpty() -> OrgEmptyStateCard(
                    emoji = "🔎",
                    title = if (isHi) "कोई परिणाम नहीं मिला" else "No results found",
                    subtitle = if (isHi) "कृपया दूसरा नाम, पद, जिला या ग्राम खोजें।" else "Try another name, role, district or village.",
                    testTag = "org_team_search_empty"
                )
                else -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    searchResults.forEach { member ->
                        PadadhikariMemberCard(member = member, onOpenUser = onOpenUser)
                    }
                }
            }
        } else {
            // Exact 5 cascading accordions
            levels.forEach { (levelCode, title) ->
                val isOpen = expandedLevel == levelCode
                PadadhikariLevelAccordion(
                    orgSlug = org.username,
                    levelCode = levelCode,
                    title = title,
                    isOpen = isOpen,
                    isHi = isHi,
                    onToggle = { expandedLevel = if (isOpen) null else levelCode },
                    onOpenUser = onOpenUser
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PadadhikariLevelAccordion(
    orgSlug: String,
    levelCode: String,
    title: String,
    isOpen: Boolean,
    isHi: Boolean,
    onToggle: () -> Unit,
    onOpenUser: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var retryToken by remember(orgSlug, levelCode) { mutableIntStateOf(0) }
    var isLoadingTop by remember(orgSlug, levelCode) { mutableStateOf(false) }
    var topError by remember(orgSlug, levelCode) { mutableStateOf(false) }
    var loadedTop by remember(orgSlug, levelCode) { mutableStateOf(false) }

    // For rashtriya
    var rashtriyaMembers by remember(orgSlug, levelCode) { mutableStateOf<List<SangamPadadhikariMember>>(emptyList()) }

    // Exact cascading selections for pradesh / jila / tehsil / gram
    var states by remember(orgSlug, levelCode) { mutableStateOf<List<SangamPadadhikariLocation>>(emptyList()) }
    var selectedState by remember(orgSlug, levelCode) { mutableStateOf<SangamPadadhikariLocation?>(null) }

    var districts by remember(orgSlug, levelCode) { mutableStateOf<List<SangamPadadhikariLocation>>(emptyList()) }
    var selectedDistrict by remember(orgSlug, levelCode) { mutableStateOf<SangamPadadhikariLocation?>(null) }

    var tehsils by remember(orgSlug, levelCode) { mutableStateOf<List<SangamPadadhikariLocation>>(emptyList()) }
    var selectedTehsil by remember(orgSlug, levelCode) { mutableStateOf<SangamPadadhikariLocation?>(null) }

    var villages by remember(orgSlug, levelCode) { mutableStateOf<List<SangamPadadhikariLocation>>(emptyList()) }
    var selectedVillage by remember(orgSlug, levelCode) { mutableStateOf<SangamPadadhikariLocation?>(null) }

    var isLoadingCascade by remember(orgSlug, levelCode) { mutableStateOf(false) }
    var cascadeMembers by remember(orgSlug, levelCode) { mutableStateOf<List<SangamPadadhikariMember>?>(null) }

    LaunchedEffect(isOpen, orgSlug, levelCode, retryToken) {
        if (!isOpen || (loadedTop && retryToken == 0)) return@LaunchedEffect
        isLoadingTop = true
        topError = false
        if (levelCode == "rashtriya") {
            SangamOrgRepository.fetchPadadhikariList(
                context = context,
                orgSlug = orgSlug,
                action = "rashtriya"
            ).onSuccess { json ->
                rashtriyaMembers = SangamOrgRepository.parseMembersFromJson(json)
                loadedTop = true
                isLoadingTop = false
            }.onFailure {
                topError = true
                isLoadingTop = false
            }
        } else {
            SangamOrgRepository.fetchPadadhikariList(
                context = context,
                orgSlug = orgSlug,
                action = "states",
                extraParams = mapOf("level" to levelCode)
            ).onSuccess { json ->
                states = SangamOrgRepository.parseLocationsFromJson(json)
                loadedTop = true
                isLoadingTop = false
            }.onFailure {
                topError = true
                isLoadingTop = false
            }
        }
    }

    fun locationIdParams(idKey: String, nameKey: String, loc: SangamPadadhikariLocation): Map<String, String> = buildMap {
        if (loc.id > 0) put(idKey, loc.id.toString())
        put(nameKey, loc.name)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, if (isOpen) OrgSaffron else OrgLine),
        shadowElevation = if (isOpen) 3.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("org_team_accordion_$levelCode")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .clickable(onClick = onToggle)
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isLoadingTop) {
                        Box(Modifier.fillMaxWidth().padding(14.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = OrgBhagwa, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                        }
                    } else if (topError) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isHi) "डेटा लोड नहीं हो सका।" else "Could not load committee data.",
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.5.sp, color = OrgMuted),
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { retryToken++ },
                                shape = RoundedCornerShape(50),
                                color = OrgBhagwa,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("org_team_retry_$levelCode")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = if (isHi) "पुनः प्रयास" else "Retry",
                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
                                    )
                                }
                            }
                        }
                    } else if (levelCode == "rashtriya") {
                        if (rashtriyaMembers.isEmpty()) {
                            Text(
                                text = if (isHi) "कोई पदाधिकारी दर्ज नहीं है।" else "No members listed yet.",
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.5.sp, color = OrgMuted)
                            )
                        } else {
                            rashtriyaMembers.forEach { m -> PadadhikariMemberCard(m, onOpenUser) }
                        }
                    } else {
                        if (states.isEmpty()) {
                            Text(
                                text = if (isHi) "इस स्तर पर अभी कोई सक्रिय प्रदेश नहीं है।" else "No active states at this level yet.",
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.5.sp, color = OrgMuted)
                            )
                        } else {
                            // 1) States chips
                            CascadeLabel(if (isHi) "प्रदेश चुनें" else "Select State")
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                states.forEach { st ->
                                    CascadeChip(
                                        label = if (st.count > 0) "${st.name} (${st.count})" else st.name,
                                        selected = selectedState?.name == st.name,
                                        onClick = {
                                            selectedState = st
                                            selectedDistrict = null
                                            selectedTehsil = null
                                            selectedVillage = null
                                            districts = emptyList()
                                            tehsils = emptyList()
                                            villages = emptyList()
                                            cascadeMembers = null
                                            isLoadingCascade = true
                                            scope.launch {
                                                if (levelCode == "pradesh") {
                                                    val params = mapOf("level" to "pradesh") +
                                                        locationIdParams("state_id", "state_name", st)
                                                    SangamOrgRepository.fetchPadadhikariList(
                                                        context, orgSlug, "members", params
                                                    ).onSuccess { json ->
                                                        cascadeMembers = SangamOrgRepository.parseMembersFromJson(json)
                                                    }.onFailure { cascadeMembers = emptyList() }
                                                } else {
                                                    val params = mapOf("level" to levelCode) +
                                                        locationIdParams("state_id", "state_name", st)
                                                    SangamOrgRepository.fetchPadadhikariList(
                                                        context, orgSlug, "districts", params
                                                    ).onSuccess { json ->
                                                        districts = SangamOrgRepository.parseLocationsFromJson(json)
                                                    }.onFailure { districts = emptyList() }
                                                }
                                                isLoadingCascade = false
                                            }
                                        }
                                    )
                                }
                            }

                            // 2) Districts chips (jila, tehsil, gram)
                            if (levelCode != "pradesh" && selectedState != null && districts.isNotEmpty()) {
                                CascadeLabel(if (isHi) "सक्रिय जिले" else "Active Districts")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    districts.forEach { dist ->
                                        CascadeChip(
                                            label = if (dist.count > 0) "${dist.name} (${dist.count})" else dist.name,
                                            selected = selectedDistrict?.name == dist.name,
                                            onClick = {
                                                selectedDistrict = dist
                                                selectedTehsil = null
                                                selectedVillage = null
                                                tehsils = emptyList()
                                                villages = emptyList()
                                                cascadeMembers = null
                                                isLoadingCascade = true
                                                scope.launch {
                                                    if (levelCode == "jila") {
                                                        val params = mapOf("level" to "jila") +
                                                            locationIdParams("district_id", "district_name", dist)
                                                        SangamOrgRepository.fetchPadadhikariList(
                                                            context, orgSlug, "members", params
                                                        ).onSuccess { json ->
                                                            cascadeMembers = SangamOrgRepository.parseMembersFromJson(json)
                                                        }.onFailure { cascadeMembers = emptyList() }
                                                    } else {
                                                        val params = mapOf("level" to levelCode) +
                                                            locationIdParams("district_id", "district_name", dist)
                                                        SangamOrgRepository.fetchPadadhikariList(
                                                            context, orgSlug, "tehsils", params
                                                        ).onSuccess { json ->
                                                            tehsils = SangamOrgRepository.parseLocationsFromJson(json)
                                                        }.onFailure { tehsils = emptyList() }
                                                    }
                                                    isLoadingCascade = false
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // 3) Tehsils chips (tehsil, gram)
                            if ((levelCode == "tehsil" || levelCode == "gram") && selectedDistrict != null && tehsils.isNotEmpty()) {
                                CascadeLabel(if (isHi) "सक्रिय तहसीलें" else "Active Tehsils")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    tehsils.forEach { teh ->
                                        CascadeChip(
                                            label = if (teh.count > 0) "${teh.name} (${teh.count})" else teh.name,
                                            selected = selectedTehsil?.name == teh.name,
                                            onClick = {
                                                selectedTehsil = teh
                                                selectedVillage = null
                                                villages = emptyList()
                                                cascadeMembers = null
                                                isLoadingCascade = true
                                                scope.launch {
                                                    if (levelCode == "tehsil") {
                                                        val params = mapOf("level" to "tehsil") +
                                                            locationIdParams("tehsil_id", "tehsil_name", teh)
                                                        SangamOrgRepository.fetchPadadhikariList(
                                                            context, orgSlug, "members", params
                                                        ).onSuccess { json ->
                                                            cascadeMembers = SangamOrgRepository.parseMembersFromJson(json)
                                                        }.onFailure { cascadeMembers = emptyList() }
                                                    } else {
                                                        val params = locationIdParams("tehsil_id", "tehsil_name", teh)
                                                        SangamOrgRepository.fetchPadadhikariList(
                                                            context, orgSlug, "villages", params
                                                        ).onSuccess { json ->
                                                            villages = SangamOrgRepository.parseLocationsFromJson(json)
                                                        }.onFailure { villages = emptyList() }
                                                    }
                                                    isLoadingCascade = false
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            // 4) Villages chips (gram)
                            if (levelCode == "gram" && selectedTehsil != null && villages.isNotEmpty()) {
                                CascadeLabel(if (isHi) "सक्रिय ग्राम" else "Active Villages")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    villages.forEach { vil ->
                                        CascadeChip(
                                            label = if (vil.count > 0) "${vil.name} (${vil.count})" else vil.name,
                                            selected = selectedVillage?.name == vil.name,
                                            onClick = {
                                                selectedVillage = vil
                                                cascadeMembers = null
                                                isLoadingCascade = true
                                                scope.launch {
                                                    SangamOrgRepository.fetchPadadhikariList(
                                                        context = context,
                                                        orgSlug = orgSlug,
                                                        action = "members",
                                                        extraParams = mapOf(
                                                            "level" to "gram",
                                                            "village_name" to vil.name
                                                        )
                                                    ).onSuccess { json ->
                                                        cascadeMembers = SangamOrgRepository.parseMembersFromJson(json)
                                                    }.onFailure { cascadeMembers = emptyList() }
                                                    isLoadingCascade = false
                                                }
                                            }
                                        )
                                    }
                                }
                            }

                            if (isLoadingCascade) {
                                Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = OrgBhagwa, modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                }
                            }

                            val members = cascadeMembers
                            if (members != null && !isLoadingCascade) {
                                if (members.isEmpty()) {
                                    Text(
                                        text = if (isHi) "कोई पदाधिकारी दर्ज नहीं है।" else "No members listed.",
                                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.5.sp, color = OrgMuted)
                                    )
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        members.forEach { m -> PadadhikariMemberCard(m, onOpenUser) }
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
private fun CascadeLabel(text: String) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = PoppinsFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = OrgMuted
        )
    )
}

@Composable
private fun CascadeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) OrgBhagwa else Color.White,
        border = BorderStroke(1.dp, if (selected) OrgBhagwa else OrgLine),
        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = if (selected) Color.White else OrgInk
                ),
                maxLines = 1
            )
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
            .defaultMinSize(minHeight = 60.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            // Avatar + optional profile_frame overlay matching padadhikari.php .avatar-wrap
            Box(
                modifier = Modifier.size(54.dp),
                contentAlignment = Alignment.Center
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
                if (member.frameUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context).data(member.frameUrl).crossfade(true).build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = member.name,
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = OrgInk
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (member.badgeUrl.isNotBlank()) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(member.badgeUrl).crossfade(true).build(),
                            imageLoader = SanatanamNetworkClient.imageLoader(context),
                            contentDescription = "Verified",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (member.designation.isNotBlank()) {
                    Text(
                        text = member.designation,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = OrgBhagwa
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (member.username.isNotBlank()) {
                        Text(
                            text = "@${member.username}",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = OrgMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (member.location.isNotBlank()) {
                        Text(
                            text = "· ${member.location}",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 10.5.sp, color = OrgMuted),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }
        }
    }
}
