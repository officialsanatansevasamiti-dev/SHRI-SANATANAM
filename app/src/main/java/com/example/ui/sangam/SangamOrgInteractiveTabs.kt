package com.example.ui.sangam

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ListAlt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SangamOrgDonateSubTab
import com.example.data.SangamOrgProfileData

/**
 * Pure native Donate tab — zero WebView.
 * Connects BOTH live native pages:
 *   - दान पेज  -> SangamOrgDaanCard (/sangam/profile/daan/{org}[/{event}])
 *   - दान सूची -> SangamOrgDaanListCard (/sangam/profile/daan-list/{org})
 */
@Composable
internal fun SangamOrgDonateTabContent(
    org: SangamOrgProfileData,
    isHi: Boolean,
    eventId: Long = 0L,
    onOpenUser: (String) -> Unit = {},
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
            SangamOrgDaanListCard(
                org = org,
                isHi = isHi,
                onOpenUser = onOpenUser
            )
        }
    }
}
