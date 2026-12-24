package com.example.ui.samiti

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MuktaFontFamily
import com.example.util.QrAndCardHelper

/**
 * Full native Compose recreation of the सनातन सेवा समिति (Sanatan Seva Samiti) page.
 */
@Composable
fun SamitiScreen(
    onBackClick: () -> Unit,
    onOpenOrgProfile: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackClick)

    val context = LocalContext.current
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var expandedUsernames by remember {
        mutableStateOf(setOf(SamitiOrganizations.first().username))
    }

    val sevaItems = remember {
        SamitiOrganizations.drop(1).filter { it.type != SamitiOrgType.SENA }
    }
    val senaItems = remember {
        SamitiOrganizations.filter { it.type == SamitiOrgType.SENA }
    }
    val filteredAccordions = remember(searchQuery) {
        SamitiOrganizations.filter { it.matchesSearch(searchQuery) }
    }

    val openUrl: (String) -> Unit = { url ->
        val profilePrefix = "https://shrisanatanam.com/sangam/"
        if (onOpenOrgProfile != null && url.startsWith(profilePrefix, ignoreCase = true)) {
            val slug = url.substringAfter(profilePrefix).substringBefore('?').substringBefore('/').trim()
            if (slug.isNotBlank()) {
                onOpenOrgProfile(slug)
            } else {
                QrAndCardHelper.openExternalUrl(context, url)
            }
        } else {
            QrAndCardHelper.openExternalUrl(context, url)
        }
    }

    val dialPhone: () -> Unit = {
        runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse(SamitiConstants.PHONE_TEL)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    val sendEmail: () -> Unit = {
        runCatching {
            val intent = Intent(
                Intent.ACTION_SENDTO,
                Uri.parse("mailto:${SamitiConstants.EMAIL_ADDRESS}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SamitiWarmCream)
            .testTag("samiti_screen_root"),
        contentAlignment = Alignment.TopCenter
    ) {
        // Ambient drifting saffron particles behind page content
        SamitiFloatingSky(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
        ) {
            // 1) Curved Hero Banner with Mandala, Cover, Rotating Ring Logo & CTAs
            SamitiHeroSection(
                onProfileClick = { openUrl(SamitiConstants.profileUrl("sanatan_seva_samiti")) },
                onWebsiteClick = { openUrl(SamitiConstants.OFFICIAL_WEBSITE) }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                // 2) समिति की सेवाएं (2-column Temple Arch Grid)
                SamitiSectionHeader(title = "समिति की सेवाएं")
                SamitiTwoColumnGrid(
                    items = sevaItems,
                    isSena = false,
                    onItemClick = { openUrl(it.sangamProfileUrl) }
                )

                // 3) समिति की सेनाएं (2-column Crimson Shield Grid)
                SamitiSectionHeader(title = "समिति की सेनाएं")
                SamitiTwoColumnGrid(
                    items = senaItems,
                    isSena = true,
                    onItemClick = { openUrl(it.sangamProfileUrl) }
                )

                // 4) महाराज श्री कार्ड
                Spacer(modifier = Modifier.height(28.dp))
                SamitiGuruCard()

                // 5) समिति के बारे में
                SamitiSectionHeader(title = "समिति के बारे में")
                SamitiAboutBoxes()

                // 6) सभी 15 लक्ष्य विस्तार से (Searchable Accordions)
                SamitiSectionHeader(title = "सभी 15 लक्ष्य विस्तार से")
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "सेवा या सेना खोजें",
                            fontFamily = MuktaFontFamily,
                            fontSize = 14.5.sp
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedBorderColor = SamitiDeepOrange,
                        unfocusedBorderColor = SamitiGold,
                        focusedTextColor = SamitiInk,
                        unfocusedTextColor = SamitiInk,
                        cursorColor = SamitiSaffron
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("samiti_search_input")
                )

                if (filteredAccordions.isEmpty()) {
                    Text(
                        text = "इस खोज से मेल खाने वाली कोई सेवा या सेना नहीं मिली।",
                        style = TextStyle(
                            fontFamily = MuktaFontFamily,
                            fontSize = 14.sp,
                            color = SamitiInk.copy(alpha = 0.7f)
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp)
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredAccordions.forEach { org ->
                            val isExpanded = org.username in expandedUsernames
                            SamitiOrgAccordion(
                                org = org,
                                expanded = isExpanded,
                                onToggle = {
                                    expandedUsernames = if (isExpanded) {
                                        expandedUsernames - org.username
                                    } else {
                                        expandedUsernames + org.username
                                    }
                                },
                                onOpenUrl = openUrl
                            )
                        }
                    }
                }

                // 7) समिति से जुड़ें (WhatsApp Form)
                SamitiSectionHeader(title = "समिति से जुड़ें")
                SamitiJoinFormCard(onSendWhatsApp = openUrl)

                // 8) संपर्क
                Spacer(modifier = Modifier.height(22.dp))
                SamitiContactCard(
                    onDialPhone = dialPhone,
                    onOpenWhatsApp = { openUrl("https://wa.me/${SamitiConstants.WHATSAPP_NUMBER}") },
                    onSendEmail = sendEmail
                )
            }
        }
    }
}

@Composable
private fun SamitiTwoColumnGrid(
    items: List<SamitiOrgItem>,
    isSena: Boolean,
    onItemClick: (SamitiOrgItem) -> Unit
) {
    val rows = remember(items) { items.chunked(2) }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                rowItems.forEach { item ->
                    SamitiOrgTile(
                        org = item,
                        isSena = isSena,
                        onClick = { onItemClick(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
