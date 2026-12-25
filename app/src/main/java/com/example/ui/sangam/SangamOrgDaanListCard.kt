package com.example.ui.sangam

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SangamDaanListItem
import com.example.data.SangamDaanListPageData
import com.example.data.SangamDaanListRepository
import com.example.data.SangamOrgProfileData
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper

// Exact visual tokens matching /sangam/profile/daan-list.php
private val ListCreamBg = Color(0xFFF7EBD2)
private val ListCardBg = Color(0xFFFFFDF8)
private val ListRowBg = Color(0xFFFFFDF9)
private val ListBorder = Color(0xFFE6CDA1)
private val ListMaroon = Color(0xFF6B0F1A)
private val ListDonorInk = Color(0xFF4A0E12)
private val ListSubtext = Color(0xFFA83800)
private val ListHandle = Color(0xFF9E4713)
private val ListMuted = Color(0xFFA38A6E)
private val ListCountBg = Color(0xFFFBE9C2)
private val ListCountInk = Color(0xFF8A5A2B)
private val ListReceiptBg = Color(0xFFFFF7E3)
private val ListReceiptBorder = Color(0xFFF1D9A8)
private val ListVivranInk = Color(0xFF5C2307)
private val ListAmountAmber = Color(0xFFB45309)
private val ListArrowOrange = Color(0xFFC2410C)
private val ListPagerGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFF59E0B), Color(0xFFEA580C))
)

@Composable
fun SangamOrgDaanListCard(
    org: SangamOrgProfileData,
    isHi: Boolean,
    initialData: SangamDaanListPageData? = null,
    onOpenUser: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var currentPage by remember(org.username) { mutableIntStateOf(initialData?.currentPage ?: 1) }
    var reloadToken by remember(org.username) { mutableIntStateOf(0) }
    var isLoading by remember(org.username) { mutableStateOf(initialData == null) }
    var loadError by remember(org.username) { mutableStateOf<String?>(null) }
    var pageData by remember(org.username) {
        mutableStateOf(
            initialData ?: SangamDaanListPageData(
                orgUsername = org.username,
                orgNameHi = org.displayNameForLang(true),
                orgTagline = if (isHi) "दान · सेवा · समर्पण" else "Donate · Seva · Dedication",
                orgPhotoUrl = org.profilePhotoUrl,
                isFromServer = false
            )
        )
    }

    LaunchedEffect(org.username, currentPage, reloadToken) {
        if (initialData != null && currentPage == initialData.currentPage && reloadToken == 0) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        loadError = null
        SangamDaanListRepository.fetchDaanList(
            context = context,
            orgUsername = org.username,
            page = currentPage,
            fallbackOrgNameHi = org.displayNameForLang(true),
            fallbackOrgPhotoUrl = org.profilePhotoUrl
        ).onSuccess { fetched ->
            pageData = fetched
            isLoading = false
        }.onFailure { err ->
            loadError = err.message ?: if (isHi) "दान सूची लोड नहीं हो सकी।" else "Could not load donation list."
            isLoading = false
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = ListCreamBg,
        border = BorderStroke(1.dp, ListBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("org_daan_list_native")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (isLoading) {
                LinearProgressIndicator(
                    color = Color(0xFFEA580C),
                    trackColor = ListCountBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(50))
                )
            }

            // Exact .org-banner
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ListCardBg,
                border = BorderStroke(1.5.dp, ListBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF59E0B))
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    ) {
                        SangamRealAvatar(
                            photoUrl = pageData.orgPhotoUrl.ifBlank { org.profilePhotoUrl },
                            displayName = pageData.orgNameHi.ifBlank { org.displayNameForLang(isHi) },
                            modifier = Modifier
                                .matchParentSize()
                                .clip(CircleShape),
                            fontSizeSp = 18f
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pageData.orgNameHi.ifBlank { org.displayNameForLang(isHi) },
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.5.sp,
                                color = ListMaroon
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = pageData.orgTagline.ifBlank {
                                if (isHi) "दान · सेवा · समर्पण" else "Donate · Seva · Dedication"
                            },
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = ListSubtext
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (loadError != null && !pageData.isFromServer) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ListCardBg,
                    border = BorderStroke(1.dp, ListBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = loadError.orEmpty(),
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, color = ListSubtext),
                            textAlign = TextAlign.Center
                        )
                        Surface(
                            onClick = { reloadToken++ },
                            shape = RoundedCornerShape(50),
                            color = Color.Transparent,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(ListPagerGradient)
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(
                                    text = if (isHi) "पुनः प्रयास करें" else "Retry",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            } else if (!isLoading && pageData.isEmpty) {
                // Exact empty state matching daan-list.php
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ListCardBg,
                    border = BorderStroke(1.dp, ListBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("daan_list_empty")
                ) {
                    Text(
                        text = if (isHi) {
                            "इस संगठन के अभी कोई स्वीकृत दान नहीं हैं।"
                        } else {
                            "No approved donations recorded for this organisation yet."
                        },
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 14.sp,
                            color = Color(0xFF9A7B5A)
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 34.dp)
                    )
                }
            } else {
                // Weekly sections matching daan-list.php
                pageData.weeks.forEach { week ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daan_list_week_group"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // .week-head
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = week.weekTitle,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.5.sp,
                                    color = ListMaroon
                                )
                            )
                            if (week.weekRange.isNotBlank()) {
                                Text(
                                    text = week.weekRange,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        color = ListSubtext
                                    ),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = ListCountBg
                            ) {
                                Text(
                                    text = week.countLabel,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = ListCountInk
                                    ),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp)
                                )
                            }
                        }

                        week.items.forEach { item ->
                            DaanListDonorRow(
                                item = item,
                                onOpenUser = {
                                    if (item.donorUsername.isNotBlank()) {
                                        onOpenUser(item.donorUsername)
                                    } else if (item.donorProfileUrl.isNotBlank()) {
                                        QrAndCardHelper.openExternalUrl(context, item.donorProfileUrl)
                                    }
                                },
                                onOpenReceipt = {
                                    if (item.hasReceipt) {
                                        QrAndCardHelper.openExternalUrl(context, item.receiptUrl)
                                    }
                                }
                            )
                        }
                    }
                }

                // Exact .pager when totalPages > 1
                if (pageData.totalPages > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .testTag("daan_list_pager"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        PagerPillButton(
                            label = if (isHi) "‹ पिछला" else "‹ Prev",
                            enabled = pageData.hasPrev && !isLoading,
                            onClick = { if (pageData.hasPrev) currentPage-- },
                            testTag = "daan_list_prev_btn"
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFFFF9E8),
                            border = BorderStroke(1.dp, ListBorder)
                        ) {
                            Text(
                                text = "${pageData.currentPage} / ${pageData.totalPages}",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF6B2D0B)
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        PagerPillButton(
                            label = if (isHi) "अगला ›" else "Next ›",
                            enabled = pageData.hasNext && !isLoading,
                            onClick = { if (pageData.hasNext) currentPage++ },
                            testTag = "daan_list_next_btn"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DaanListDonorRow(
    item: SangamDaanListItem,
    onOpenUser: () -> Unit,
    onOpenReceipt: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ListRowBg,
        border = BorderStroke(1.dp, ListBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daan_list_row_${item.donorUsername.ifBlank { item.donorName }}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Donor header row (tap avatar or name -> native user profile)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable(
                        enabled = item.donorUsername.isNotBlank() || item.donorProfileUrl.isNotBlank(),
                        onClick = onOpenUser
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF59E0B))
                        .padding(1.8.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    SangamRealAvatar(
                        photoUrl = item.donorPhotoUrl,
                        displayName = item.donorName.ifBlank { item.donorUsername },
                        modifier = Modifier
                            .matchParentSize()
                            .clip(CircleShape),
                        fontSizeSp = 14f
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.donorName,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = ListDonorInk
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (item.donorUsername.isNotBlank()) {
                            Text(
                                text = "@${item.donorUsername}",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 11.sp,
                                    color = ListHandle
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (item.timestampText.isNotBlank()) {
                        Text(
                            text = item.timestampText,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 10.5.sp,
                                color = ListMuted
                            ),
                            maxLines = 1
                        )
                    }
                }
            }

            // Receipt strip (.receipt) — clickable only if real transaction receipt URL exists
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = ListReceiptBg,
                border = BorderStroke(1.dp, ListReceiptBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (item.hasReceipt) {
                            Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable(onClick = onOpenReceipt)
                                .testTag("daan_receipt_link")
                        } else {
                            Modifier.testTag("daan_receipt_static")
                        }
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.typeEmoji.isNotBlank()) {
                        Text(text = item.typeEmoji, fontSize = 13.sp)
                    }
                    Text(
                        text = item.description.ifBlank { "दान" },
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 12.5.sp,
                            color = ListVivranInk
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.amountLabel.isNotBlank()) {
                        Text(
                            text = item.amountLabel,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                color = ListAmountAmber
                            ),
                            maxLines = 1
                        )
                    }
                    if (item.hasReceipt) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "रसीद देखें",
                            tint = ListArrowOrange,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PagerPillButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = if (!enabled) BorderStroke(1.dp, Color(0xFFEADCC0)) else null,
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .background(
                    if (enabled) ListPagerGradient
                    else Brush.verticalGradient(listOf(Color(0xFFFAF3E3), Color(0xFFFAF3E3)))
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (enabled) Color.White else Color(0xFFC9B28C)
                )
            )
        }
    }
}
