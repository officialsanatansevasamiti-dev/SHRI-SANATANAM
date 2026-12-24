package com.example.ui.samiti

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.MuktaFontFamily
import com.example.ui.theme.YatraOneFontFamily

/**
 * Accent-left-bordered info box matching .box in the HTML.
 */
@Composable
fun SamitiAccentBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val boxShape = RoundedCornerShape(topStart = 6.dp, topEnd = 18.dp, bottomStart = 6.dp, bottomEnd = 18.dp)
    Surface(
        shape = boxShape,
        color = SamitiCardBg,
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(boxShape)
            .drawBehind {
                drawRect(
                    color = SamitiSaffron,
                    size = Size(width = 5.dp.toPx(), height = size.height)
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 19.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            content()
        }
    }
}

@Composable
fun SamitiAboutBoxes(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SamitiAccentBox {
            Text(
                text = "सनातन सेवा समिति सेवा, संस्कार और धर्म रक्षा के भाव से जुड़े लोगों का संगठन है। इसका मूल विचार है कि मानव, जीव और प्रकृति की सेवा ही सनातन धर्म का व्यावहारिक रूप है।",
                style = TextStyle(
                    fontFamily = MuktaFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    color = SamitiInk
                )
            )
        }
        SamitiAccentBox {
            Text(
                text = "हमारा मुख्य लक्ष्य",
                style = TextStyle(
                    fontFamily = YatraOneFontFamily,
                    fontSize = 19.sp,
                    color = SamitiDeepOrange
                )
            )
            Text(
                text = "सनातन संस्कृति का संरक्षण, वैदिक शिक्षा का प्रसार, ज़रूरतमंदों की सेवा, गौ व जीव रक्षा, पर्यावरण संरक्षण और समाज में एकता व सद्भाव बढ़ाना।",
                style = TextStyle(
                    fontFamily = MuktaFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    color = SamitiInk
                )
            )
        }
        SamitiAccentBox {
            Text(
                text = "मानव जी",
                style = TextStyle(
                    fontFamily = YatraOneFontFamily,
                    fontSize = 19.sp,
                    color = SamitiDeepOrange
                )
            )
            Text(
                text = "नेशनल प्रेसिडेंट एंड फाउंडर, सनातन सेवा समिति",
                style = TextStyle(
                    fontFamily = MuktaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = SamitiInk
                )
            )
        }
    }
}

/**
 * Expandable accordion card for each of the 15 organizations.
 */
@Composable
fun SamitiOrgAccordion(
    org: SamitiOrgItem,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val plusAngle by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "accordion_plus_angle"
    )
    val cardShape = RoundedCornerShape(16.dp)

    Surface(
        shape = cardShape,
        color = SamitiCardBg,
        border = BorderStroke(1.dp, SamitiTileBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("samiti_accordion_${org.username}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 64.dp)
                    .clickable(onClick = onToggle)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SamitiLogoCircle(
                    imageUrl = org.logoUrl,
                    contentDescription = org.name,
                    size = 46.dp,
                    fallbackFontSize = 22.sp,
                    borderWidth = 2.dp,
                    borderColor = SamitiGold
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = org.name,
                    style = TextStyle(
                        fontFamily = MuktaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.5.sp,
                        lineHeight = 21.sp,
                        color = SamitiInk
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "+",
                    style = TextStyle(
                        fontFamily = MuktaFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 26.sp,
                        color = SamitiSaffron
                    ),
                    modifier = Modifier
                        .rotate(plusAngle)
                        .padding(horizontal = 4.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = org.summary,
                        style = TextStyle(
                            fontFamily = MuktaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp,
                            lineHeight = 22.sp,
                            color = SamitiInk
                        )
                    )
                    Text(
                        text = org.about,
                        style = TextStyle(
                            fontFamily = MuktaFontFamily,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = SamitiInk.copy(alpha = 0.9f)
                        )
                    )

                    Text(
                        text = "लक्ष्य",
                        style = TextStyle(
                            fontFamily = MuktaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = SamitiDeepOrange
                        )
                    )
                    org.goals.forEach { goal ->
                        Text(
                            text = "•  $goal",
                            style = TextStyle(
                                fontFamily = MuktaFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = SamitiInk
                            ),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    Text(
                        text = "प्रमुख कार्य (प्रस्तावित)",
                        style = TextStyle(
                            fontFamily = MuktaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = SamitiDeepOrange
                        ),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    org.works.forEach { work ->
                        Text(
                            text = "•  $work",
                            style = TextStyle(
                                fontFamily = MuktaFontFamily,
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = SamitiInk
                            ),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }

                    Text(
                        text = "आप कैसे जुड़ें",
                        style = TextStyle(
                            fontFamily = MuktaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = SamitiDeepOrange
                        ),
                        modifier = Modifier.padding(top = 2.dp)
                    )
                    Text(
                        text = org.howToJoin,
                        style = TextStyle(
                            fontFamily = MuktaFontFamily,
                            fontSize = 14.sp,
                            lineHeight = 21.sp,
                            color = SamitiInk
                        )
                    )

                    Button(
                        onClick = {
                            val waMsg = "जय श्री राम, मैं ${org.name} से जुड़ना चाहता/चाहती हूँ।"
                            onOpenUrl(SamitiConstants.whatsappUrl(waMsg))
                        },
                        shape = RoundedCornerShape(30.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SamitiJoinBtnBg,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 11.dp, horizontal = 16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("samiti_wa_btn_${org.username}")
                    ) {
                        Text(
                            text = "व्हाट्सऐप से जुड़ें",
                            style = TextStyle(
                                fontFamily = MuktaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        )
                    }

                    // Sangam Profile link card
                    SamitiLinkPill(
                        label = "संगम प्रोफाइल",
                        urlText = org.sangamProfileUrl,
                        onClick = { onOpenUrl(org.sangamProfileUrl) }
                    )

                    // Official website link only for main organization
                    if (org.type == SamitiOrgType.MAIN) {
                        SamitiLinkPill(
                            label = "आधिकारिक वेबसाइट",
                            urlText = SamitiConstants.OFFICIAL_WEBSITE_LABEL,
                            onClick = { onOpenUrl(SamitiConstants.OFFICIAL_WEBSITE) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SamitiLinkPill(
    label: String,
    urlText: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = SamitiLinkBg,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = MuktaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = SamitiInk
                )
            )
            Text(
                text = urlText,
                style = TextStyle(
                    fontFamily = MuktaFontFamily,
                    fontSize = 12.5.sp,
                    color = SamitiDeepOrange
                )
            )
        }
    }
}

/**
 * Interactive "समिति से जुड़ें" form opening WhatsApp with pre-filled details.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SamitiJoinFormCard(
    onSendWhatsApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var selectedOrg by remember { mutableStateOf(SamitiOrganizations.first().name) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Color.White,
        unfocusedContainerColor = Color.White,
        focusedBorderColor = SamitiDeepOrange,
        unfocusedBorderColor = SamitiGold,
        focusedTextColor = SamitiInk,
        unfocusedTextColor = SamitiInk,
        cursorColor = SamitiSaffron,
        focusedPlaceholderColor = SamitiInk.copy(alpha = 0.5f),
        unfocusedPlaceholderColor = SamitiInk.copy(alpha = 0.5f)
    )

    SamitiAccentBox(modifier = modifier.testTag("samiti_join_form_card")) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = {
                Text("आपका नाम", fontFamily = MuktaFontFamily, fontSize = 14.5.sp)
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("samiti_join_name_input")
        )
        Spacer(modifier = Modifier.height(6.dp))
        OutlinedTextField(
            value = city,
            onValueChange = { city = it },
            placeholder = {
                Text("गाँव / शहर", fontFamily = MuktaFontFamily, fontSize = 14.5.sp)
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("samiti_join_city_input")
        )
        Spacer(modifier = Modifier.height(6.dp))
        ExposedDropdownMenuBox(
            expanded = dropdownExpanded,
            onExpandedChange = { dropdownExpanded = !dropdownExpanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = selectedOrg,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                shape = RoundedCornerShape(12.dp),
                colors = fieldColors,
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag("samiti_join_org_dropdown")
            )
            ExposedDropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false },
                modifier = Modifier.background(Color.White)
            ) {
                SamitiOrganizations.forEach { item ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = item.name,
                                fontFamily = MuktaFontFamily,
                                color = SamitiInk,
                                fontSize = 14.5.sp
                            )
                        },
                        onClick = {
                            selectedOrg = item.name
                            dropdownExpanded = false
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                val safeName = name.trim().ifBlank { "नहीं दिया" }
                val safeCity = city.trim().ifBlank { "नहीं दिया" }
                val message = "जय श्री राम\nनाम: $safeName\nस्थान: $safeCity\nजुड़ना चाहते हैं: $selectedOrg"
                onSendWhatsApp(SamitiConstants.whatsappUrl(message))
            },
            shape = RoundedCornerShape(30.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SamitiJoinBtnBg,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("samiti_join_send_btn")
        ) {
            Text(
                text = "व्हाट्सऐप पर भेजें",
                style = TextStyle(
                    fontFamily = MuktaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                    color = Color.White
                )
            )
        }
    }
}

/**
 * Contact card matching exact phone, WhatsApp, email, and address lines.
 */
@Composable
fun SamitiContactCard(
    onDialPhone: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onSendEmail: () -> Unit,
    modifier: Modifier = Modifier
) {
    SamitiAccentBox(modifier = modifier.testTag("samiti_contact_card")) {
        Text(
            text = "संपर्क",
            style = TextStyle(
                fontFamily = YatraOneFontFamily,
                fontSize = 20.sp,
                color = SamitiDeepOrange
            )
        )
        Text(
            text = "📞 ${SamitiConstants.PHONE_DISPLAY}",
            style = TextStyle(
                fontFamily = MuktaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = SamitiInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(onClick = onDialPhone)
                .padding(vertical = 6.dp)
                .testTag("samiti_contact_phone")
        )
        Text(
            text = "💬 व्हाट्सऐप करें",
            style = TextStyle(
                fontFamily = MuktaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = SamitiDeepOrange
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(onClick = onOpenWhatsApp)
                .padding(vertical = 6.dp)
                .testTag("samiti_contact_whatsapp")
        )
        Text(
            text = "✉️ ${SamitiConstants.EMAIL_ADDRESS}",
            style = TextStyle(
                fontFamily = MuktaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.5.sp,
                color = SamitiInk
            ),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable(onClick = onSendEmail)
                .padding(vertical = 6.dp)
                .testTag("samiti_contact_email")
        )
        Text(
            text = "📍 ${SamitiConstants.ADDRESS_TEXT}",
            style = TextStyle(
                fontFamily = MuktaFontFamily,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = SamitiInk.copy(alpha = 0.9f)
            ),
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
