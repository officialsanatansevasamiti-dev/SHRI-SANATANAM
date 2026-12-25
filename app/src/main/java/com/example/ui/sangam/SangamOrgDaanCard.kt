package com.example.ui.sangam

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamDaanPageData
import com.example.data.SangamDaanRepository
import com.example.data.SangamDaanSubmitResult
import com.example.data.SangamDaanType
import com.example.data.SangamOrgProfileData
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlinx.coroutines.launch
import java.util.Locale

// Exact palette matching /sangam/profile/daan/{org_username}[/{event_id}]
private val DaanCreamBg = Color(0xFFF7EBD2)
private val DaanCardBg = Color(0xFFFFFDF9)
private val DaanBorder = Color(0xFFE6CDA1)
private val DaanMaroon = Color(0xFF6B0F1A)
private val DaanSubtext = Color(0xFFA83800)
private val DaanInactiveTab = Color(0xFFFFF9E8)
private val DaanInactiveTabText = Color(0xFF6B2D0B)
private val DaanOkGreen = Color(0xFF15803D)
private val DaanOkBg = Color(0xFFF0FDF4)
private val DaanOkBorder = Color(0xFFBBF7D0)
private val DaanPendingAmber = Color(0xFFB45309)
private val DaanPendingBg = Color(0xFFFFFBEB)
private val DaanPendingBorder = Color(0xFFFDE68A)
private val DaanErrorRed = Color(0xFFB91C1C)
private val DaanErrorBg = Color(0xFFFEF2F2)
private val DaanErrorBorder = Color(0xFFFECACA)
private val DaanInk = Color(0xFF4A2C0A)
private val DaanGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFF59E0B), Color(0xFFEA580C), Color(0xFFC2410C))
)

@Composable
fun SangamOrgDaanCard(
    org: SangamOrgProfileData,
    isHi: Boolean,
    eventId: Long = 0L,
    initialData: SangamDaanPageData? = null,
    onRequireLogin: () -> Unit = {},
    onToast: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var reloadToken by remember(org.username, eventId) { mutableIntStateOf(0) }
    var isLoading by remember(org.username, eventId) { mutableStateOf(initialData == null) }
    var loadError by remember(org.username, eventId) { mutableStateOf<String?>(null) }
    var pageData by remember(org.username, eventId) {
        mutableStateOf(
            initialData ?: SangamDaanPageData(
                orgUsername = org.username,
                eventId = eventId,
                orgNameHi = org.displayNameForLang(true),
                orgNameEn = org.nameEn,
                orgPhotoUrl = org.profilePhotoUrl,
                isLoggedIn = SanatanamNetworkClient.isLoggedIn(context),
                walletBalanceInr = SanatanamNetworkClient.loadCachedWallet(context)?.balanceAmount,
                isFromServer = false
            )
        )
    }

    var selectedType by remember(org.username, eventId) { mutableStateOf(SangamDaanType.DHAN) }
    var isSubmitting by remember { mutableStateOf(false) }
    var lastResult by remember(org.username, eventId) { mutableStateOf<SangamDaanSubmitResult?>(null) }

    // Dhan form state
    var dhanAmount by remember { mutableStateOf("") }
    var dhanNote by remember { mutableStateOf("") }

    // Ann form state
    var annItemName by remember { mutableStateOf("") }
    var annQty by remember { mutableStateOf("") }
    var annUnit by remember { mutableStateOf("kg") }
    var annNote by remember { mutableStateOf("") }

    // Seva form state
    var sevaName by remember { mutableStateOf("") }
    var sevaQty by remember { mutableStateOf("1") }
    var sevaNote by remember { mutableStateOf("") }

    LaunchedEffect(org.username, eventId, reloadToken) {
        if (initialData != null && reloadToken == 0) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        loadError = null
        SangamDaanRepository.fetchDaanPage(
            context = context,
            orgUsername = org.username,
            eventId = eventId,
            fallbackOrgNameHi = org.displayNameForLang(true),
            fallbackOrgNameEn = org.nameEn,
            fallbackOrgPhotoUrl = org.profilePhotoUrl
        ).onSuccess { fetched ->
            pageData = fetched
            isLoading = false
        }.onFailure { err ->
            loadError = err.message ?: if (isHi) "दान विवरण लोड नहीं हो सका।" else "Could not load donation page."
            isLoading = false
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = DaanCreamBg,
        border = BorderStroke(1.dp, DaanBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("org_daan_page_native")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1) Main Daan Card (Banner + Wallet Chip + Tabs + Form / Login Prompt)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = DaanCardBg,
                border = BorderStroke(1.5.dp, DaanBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (isLoading) {
                        LinearProgressIndicator(
                            color = Color(0xFFEA580C),
                            trackColor = DaanInactiveTab,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                        )
                    }

                    // Exact .org-banner
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFFFFF4DE), DaanCardBg)
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(DaanGradient)
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                        ) {
                            SangamRealAvatar(
                                photoUrl = pageData.orgPhotoUrl.ifBlank { org.profilePhotoUrl },
                                displayName = pageData.orgNameHi.ifBlank { org.displayNameForLang(isHi) },
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(CircleShape),
                                fontSizeSp = 22f
                            )
                        }

                        Text(
                            text = pageData.orgNameHi.ifBlank { org.displayNameForLang(isHi) },
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = DaanMaroon
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("daan_org_title")
                        )

                        Text(
                            text = if (isHi) "दान · सेवा · समर्पण" else "Donate · Seva · Dedication",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = DaanSubtext
                            )
                        )

                        if (pageData.eventTitle.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFFFEDD5),
                                border = BorderStroke(1.dp, Color(0xFFFDBA74))
                            ) {
                                Text(
                                    text = (if (isHi) "कार्यक्रम: " else "Event: ") + pageData.eventTitle,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF9A3412)
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }

                        // Live INR wallet balance chip when logged in
                        if (pageData.isLoggedIn && pageData.walletBalanceInr != null) {
                            val balanceStr = String.format(Locale.US, "%.2f", pageData.walletBalanceInr)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = DaanOkBg,
                                border = BorderStroke(1.dp, DaanOkBorder),
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .testTag("daan_wallet_balance_chip")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = DaanOkGreen,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = if (isHi) "उपलब्ध वॉलेट: ₹$balanceStr" else "Wallet Balance: ₹$balanceStr",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            color = DaanOkGreen
                                        )
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = DaanBorder, thickness = 1.dp)

                    // Body
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (loadError != null && !pageData.isFromServer) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(DaanPendingBg)
                                    .border(1.dp, DaanPendingBorder, RoundedCornerShape(12.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = loadError.orEmpty(),
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 12.sp,
                                        color = DaanPendingAmber
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    onClick = { reloadToken++ },
                                    shape = RoundedCornerShape(50),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, DaanPendingBorder),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            tint = DaanPendingAmber,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = if (isHi) "रीफ़्रेश" else "Retry",
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                color = DaanPendingAmber
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        // 3-tab selector matching daan.php
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            DaanTypeTabButton(
                                label = if (isHi) "💰 धन दान" else "💰 Dhan",
                                selected = selectedType == SangamDaanType.DHAN,
                                onClick = {
                                    selectedType = SangamDaanType.DHAN
                                    lastResult = null
                                },
                                testTag = "daan_tab_dhan",
                                modifier = Modifier.weight(1f)
                            )
                            DaanTypeTabButton(
                                label = if (isHi) "🌾 अन्न दान" else "🌾 Ann",
                                selected = selectedType == SangamDaanType.ANN,
                                onClick = {
                                    selectedType = SangamDaanType.ANN
                                    lastResult = null
                                },
                                testTag = "daan_tab_ann",
                                modifier = Modifier.weight(1f)
                            )
                            DaanTypeTabButton(
                                label = if (isHi) "🤲 सेवा दान" else "🤲 Seva",
                                selected = selectedType == SangamDaanType.SEVA,
                                onClick = {
                                    selectedType = SangamDaanType.SEVA
                                    lastResult = null
                                },
                                testTag = "daan_tab_seva",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Success / Error Receipt Banner
                        AnimatedVisibility(visible = lastResult != null) {
                            val res = lastResult ?: return@AnimatedVisibility
                            val isOk = res.ok
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isOk) DaanOkBg else DaanErrorBg,
                                border = BorderStroke(1.2.dp, if (isOk) DaanOkBorder else DaanErrorBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag(if (isOk) "daan_receipt_banner" else "daan_error_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isOk) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (isOk) DaanOkGreen else DaanErrorRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = res.msg,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                lineHeight = 18.sp,
                                                color = if (isOk) DaanOkGreen else DaanErrorRed
                                            ),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (res.requestCode.isNotBlank()) {
                                        Surface(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("Daan Code", res.requestCode))
                                                onToast(if (isHi) "अनुरोध कोड कॉपी हो गया" else "Request code copied")
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, if (isOk) DaanOkBorder else DaanErrorBorder),
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = (if (isHi) "कोड: " else "Code: ") + res.requestCode,
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 12.5.sp,
                                                        color = DaanInk
                                                    )
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.ContentCopy,
                                                    contentDescription = "Copy code",
                                                    tint = DaanSubtext,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (res.requiresLogin) {
                                        Surface(
                                            onClick = onRequireLogin,
                                            shape = RoundedCornerShape(50),
                                            color = Color.Transparent,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .background(DaanGradient)
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (isHi) "लॉगिन करें →" else "Login →",
                                                    style = TextStyle(
                                                        fontFamily = PoppinsFontFamily,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.5.sp,
                                                        color = Color.White
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!pageData.isLoggedIn) {
                            // Exact .login-prompt card matching daan.php
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = DaanInactiveTab,
                                border = BorderStroke(1.dp, DaanBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("daan_login_prompt")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFFFFEDD5)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = DaanSubtext,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isHi) "दान करने के लिए कृपया लॉगिन करें" else "Please login to donate",
                                        style = TextStyle(
                                            fontFamily = TiroDevanagariFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = DaanMaroon
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (isHi) {
                                            "धन दान सीधे आपके इन-ऐप वॉलेट से सुरक्षित रूप से भेजा जाता है, और अन्न/सेवा दान अनुरोध संगठन को प्राप्त होते हैं।"
                                        } else {
                                            "Dhan donations transfer directly from your in-app wallet, and Ann/Seva requests are sent directly to the organisation."
                                        },
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontSize = 12.5.sp,
                                            lineHeight = 18.sp,
                                            color = DaanInk
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                    Surface(
                                        onClick = onRequireLogin,
                                        shape = RoundedCornerShape(50),
                                        color = Color.Transparent,
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("daan_login_btn")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(DaanGradient)
                                                .padding(horizontal = 20.dp, vertical = 12.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (isHi) "लॉगिन करें →" else "Login →",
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
                        } else {
                            // Active Form matching exact daan.php fields
                            when (selectedType) {
                                SangamDaanType.DHAN -> {
                                    DaanTextField(
                                        value = dhanAmount,
                                        onValueChange = { raw ->
                                            if (raw.isEmpty() || raw.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                                dhanAmount = raw
                                            }
                                        },
                                        label = if (isHi) "धनराशि (₹, न्यूनतम ₹1)" else "Amount (₹, min ₹1)",
                                        placeholder = "उदा. 101, 501, 1100",
                                        keyboardType = KeyboardType.Decimal,
                                        testTag = "daan_amount_input"
                                    )
                                    // Quick amount chips for convenience
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("51", "101", "501", "1100").forEach { preset ->
                                            val active = dhanAmount == preset
                                            Surface(
                                                onClick = { dhanAmount = preset },
                                                shape = RoundedCornerShape(50),
                                                color = if (active) Color(0xFFFFEDD5) else DaanInactiveTab,
                                                border = BorderStroke(1.dp, if (active) Color(0xFFEA580C) else DaanBorder),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .defaultMinSize(minHeight = 48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = "₹$preset",
                                                        style = TextStyle(
                                                            fontFamily = PoppinsFontFamily,
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 12.sp,
                                                            color = if (active) Color(0xFF9A3412) else DaanInactiveTabText
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    DaanTextField(
                                        value = dhanNote,
                                        onValueChange = { dhanNote = it },
                                        label = if (isHi) "संदेश / संकल्प (वैकल्पिक)" else "Note / Sankalp (optional)",
                                        placeholder = if (isHi) "कोई विशेष भावना या विवरण..." else "Optional dedication note...",
                                        singleLine = false,
                                        testTag = "daan_note_input"
                                    )
                                    DaanSubmitButton(
                                        label = if (isHi) "✦ धन दान (वॉलेट से ट्रांसफर)" else "✦ Donate Dhan (Wallet Transfer)",
                                        isSubmitting = isSubmitting,
                                        onClick = {
                                            val amt = dhanAmount.trim().toDoubleOrNull()
                                            if (amt == null || amt < 1.0) {
                                                lastResult = SangamDaanSubmitResult(
                                                    ok = false,
                                                    msg = if (isHi) "कृपया कम से कम ₹1 की सही धनराशि दर्ज करें।" else "Please enter at least ₹1."
                                                )
                                                return@DaanSubmitButton
                                            }
                                            isSubmitting = true
                                            lastResult = null
                                            scope.launch {
                                                SangamDaanRepository.submitDaan(
                                                    context = context,
                                                    orgUsername = org.username,
                                                    eventId = eventId,
                                                    type = SangamDaanType.DHAN,
                                                    amount = dhanAmount,
                                                    note = dhanNote
                                                ).onSuccess { res ->
                                                    lastResult = res
                                                    if (res.ok) {
                                                        dhanAmount = ""
                                                        dhanNote = ""
                                                        if (res.newBalance != null) {
                                                            pageData = pageData.copy(walletBalanceInr = res.newBalance)
                                                        }
                                                        onToast(if (isHi) "धन दान सफल!" else "Dhan donation successful!")
                                                    } else if (res.requiresLogin) {
                                                        pageData = pageData.copy(isLoggedIn = false)
                                                    }
                                                }.onFailure { err ->
                                                    lastResult = SangamDaanSubmitResult(
                                                        ok = false,
                                                        msg = err.message ?: if (isHi) "धन दान पूरा नहीं हो सका।" else "Donation failed."
                                                    )
                                                }
                                                isSubmitting = false
                                            }
                                        }
                                    )
                                    DaanHintBox(
                                        text = if (isHi) {
                                            "धन दान तुरंत आपके वॉलेट से कटकर संगठन के दान वॉलेट में सुरक्षित ट्रांसफर हो जाता है।"
                                        } else {
                                            "Dhan donations are instantly debited from your wallet and credited to the organisation."
                                        },
                                        isInstant = true
                                    )
                                }

                                SangamDaanType.ANN -> {
                                    DaanTextField(
                                        value = annItemName,
                                        onValueChange = { annItemName = it },
                                        label = if (isHi) "अन्न / सामग्री का नाम" else "Food / Item Name",
                                        placeholder = if (isHi) "उदा. गेहूं, चावल, दाल, घी" else "e.g. Wheat, Rice, Dal",
                                        testTag = "daan_item_name_input"
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        DaanTextField(
                                            value = annQty,
                                            onValueChange = { raw ->
                                                if (raw.isEmpty() || raw.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                                                    annQty = raw
                                                }
                                            },
                                            label = if (isHi) "मात्रा" else "Quantity",
                                            placeholder = "उदा. 10",
                                            keyboardType = KeyboardType.Decimal,
                                            testTag = "daan_quantity_input",
                                            modifier = Modifier.weight(1.4f)
                                        )
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(bottom = 2.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            listOf("kg", "g").forEach { u ->
                                                val active = annUnit == u
                                                Surface(
                                                    onClick = { annUnit = u },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (active) Color(0xFFEA580C) else DaanInactiveTab,
                                                    border = BorderStroke(1.dp, if (active) Color(0xFFC2410C) else DaanBorder),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .defaultMinSize(minHeight = 52.dp)
                                                        .testTag("daan_unit_$u")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = u,
                                                            style = TextStyle(
                                                                fontFamily = PoppinsFontFamily,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 13.sp,
                                                                color = if (active) Color.White else DaanInactiveTabText
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    DaanTextField(
                                        value = annNote,
                                        onValueChange = { annNote = it },
                                        label = if (isHi) "संदेश / विवरण (वैकल्पिक)" else "Note (optional)",
                                        placeholder = if (isHi) "डिलीवरी या समय संबंधी जानकारी..." else "Delivery or timing details...",
                                        singleLine = false,
                                        testTag = "daan_note_input"
                                    )
                                    DaanSubmitButton(
                                        label = if (isHi) "🌾 अन्न दान अनुरोध भेजें" else "🌾 Submit Ann Donation Request",
                                        isSubmitting = isSubmitting,
                                        onClick = {
                                            isSubmitting = true
                                            lastResult = null
                                            scope.launch {
                                                SangamDaanRepository.submitDaan(
                                                    context = context,
                                                    orgUsername = org.username,
                                                    eventId = eventId,
                                                    type = SangamDaanType.ANN,
                                                    itemName = annItemName,
                                                    quantity = annQty,
                                                    unit = annUnit,
                                                    note = annNote
                                                ).onSuccess { res ->
                                                    lastResult = res
                                                    if (res.ok) {
                                                        annItemName = ""
                                                        annQty = ""
                                                        annNote = ""
                                                        onToast(if (isHi) "अन्न दान अनुरोध भेजा गया!" else "Ann donation request sent!")
                                                    } else if (res.requiresLogin) {
                                                        pageData = pageData.copy(isLoggedIn = false)
                                                    }
                                                }.onFailure { err ->
                                                    lastResult = SangamDaanSubmitResult(
                                                        ok = false,
                                                        msg = err.message ?: if (isHi) "अन्न दान अनुरोध असफल रहा।" else "Request failed."
                                                    )
                                                }
                                                isSubmitting = false
                                            }
                                        }
                                    )
                                    DaanHintBox(
                                        text = if (isHi) {
                                            "अन्न दान अनुरोध संगठन के स्वीकृति के लिए लंबित (Pending) रूप में भेजा जाता है।"
                                        } else {
                                            "Ann donation requests are submitted as pending for organisation confirmation."
                                        },
                                        isInstant = false
                                    )
                                }

                                SangamDaanType.SEVA -> {
                                    DaanTextField(
                                        value = sevaName,
                                        onValueChange = { sevaName = it },
                                        label = if (isHi) "सेवा का नाम" else "Seva Name",
                                        placeholder = if (isHi) "उदा. गौ सेवा, जल सेवा, सफाई सेवा" else "e.g. Gau Seva, Water Seva",
                                        testTag = "daan_seva_name_input"
                                    )
                                    DaanTextField(
                                        value = sevaQty,
                                        onValueChange = { raw ->
                                            if (raw.isEmpty() || raw.matches(Regex("""^\d{1,5}$"""))) {
                                                sevaQty = raw
                                            }
                                        },
                                        label = if (isHi) "संख्या / सेवक (न्यूनतम 1)" else "Count / Volunteers (min 1)",
                                        placeholder = "1",
                                        keyboardType = KeyboardType.Number,
                                        testTag = "daan_quantity_input"
                                    )
                                    DaanTextField(
                                        value = sevaNote,
                                        onValueChange = { sevaNote = it },
                                        label = if (isHi) "संदेश / समय (वैकल्पिक)" else "Note / Availability (optional)",
                                        placeholder = if (isHi) "उपलब्धता या विशेष जानकारी..." else "Availability or note...",
                                        singleLine = false,
                                        testTag = "daan_note_input"
                                    )
                                    DaanSubmitButton(
                                        label = if (isHi) "🤲 सेवा दान अनुरोध भेजें" else "🤲 Submit Seva Donation Request",
                                        isSubmitting = isSubmitting,
                                        onClick = {
                                            isSubmitting = true
                                            lastResult = null
                                            scope.launch {
                                                SangamDaanRepository.submitDaan(
                                                    context = context,
                                                    orgUsername = org.username,
                                                    eventId = eventId,
                                                    type = SangamDaanType.SEVA,
                                                    quantity = sevaQty.ifBlank { "1" },
                                                    sevaName = sevaName,
                                                    note = sevaNote
                                                ).onSuccess { res ->
                                                    lastResult = res
                                                    if (res.ok) {
                                                        sevaName = ""
                                                        sevaQty = "1"
                                                        sevaNote = ""
                                                        onToast(if (isHi) "सेवा दान अनुरोध भेजा गया!" else "Seva request sent!")
                                                    } else if (res.requiresLogin) {
                                                        pageData = pageData.copy(isLoggedIn = false)
                                                    }
                                                }.onFailure { err ->
                                                    lastResult = SangamDaanSubmitResult(
                                                        ok = false,
                                                        msg = err.message ?: if (isHi) "सेवा दान अनुरोध असफल रहा।" else "Request failed."
                                                    )
                                                }
                                                isSubmitting = false
                                            }
                                        }
                                    )
                                    DaanHintBox(
                                        text = if (isHi) {
                                            "सेवा दान अनुरोध संगठन के स्वीकृति के लिए लंबित (Pending) रूप में भेजा जाता है।"
                                        } else {
                                            "Seva requests are submitted as pending for organisation approval."
                                        },
                                        isInstant = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2) Exact .info-block Card (Event Info + Donation Info)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DaanCardBg,
                border = BorderStroke(1.2.dp, DaanBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daan_info_block")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = DaanSubtext,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isHi) "दान एवं सेवा जानकारी" else "Donation Information",
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = DaanMaroon
                            )
                        )
                    }
                    if (pageData.eventTitle.isNotBlank() && pageData.eventInfoText.isNotBlank()) {
                        Text(
                            text = pageData.eventTitle,
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = DaanSubtext
                            )
                        )
                        Text(
                            text = pageData.eventInfoText,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 19.sp,
                                color = DaanInk
                            )
                        )
                        HorizontalDivider(color = DaanBorder, thickness = 1.dp)
                    }
                    Text(
                        text = pageData.donationInfoText.ifBlank {
                            if (isHi) {
                                "इस संगठन द्वारा अभी अतिरिक्त दान निर्देश जोड़े नहीं गए हैं। आप ऊपर से सीधे धन, अन्न या सेवा दान कर सकते हैं।"
                            } else {
                                "No additional donation guidelines listed yet. You can donate Dhan, Ann, or Seva directly above."
                            }
                        },
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                            color = DaanInk.copy(alpha = if (pageData.donationInfoText.isBlank()) 0.72f else 1f)
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = buildString {
                            append("SHRI SANATANAM")
                            val footerOrg = pageData.orgNameEn.ifBlank { org.nameEn }
                            if (footerOrg.isNotBlank()) append(" · ").append(footerOrg)
                        },
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.5.sp,
                            color = DaanSubtext.copy(alpha = 0.7f)
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun DaanTypeTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, if (selected) Color(0xFFC2410C) else DaanBorder),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .background(
                    if (selected) DaanGradient else Brush.verticalGradient(listOf(DaanInactiveTab, DaanInactiveTab))
                )
                .padding(horizontal = 6.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (selected) Color.White else DaanInactiveTabText
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DaanTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    testTag: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(
                text = label,
                fontFamily = PoppinsFontFamily,
                fontSize = 12.sp
            )
        },
        placeholder = {
            Text(
                text = placeholder,
                fontFamily = PoppinsFontFamily,
                fontSize = 12.5.sp,
                color = DaanInk.copy(alpha = 0.45f)
            )
        },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 2,
        maxLines = if (singleLine) 1 else 4,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = Color(0xFFEA580C),
            unfocusedBorderColor = DaanBorder,
            focusedLabelColor = DaanSubtext,
            unfocusedLabelColor = DaanInk.copy(alpha = 0.7f),
            focusedTextColor = DaanInk,
            unfocusedTextColor = DaanInk
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun DaanSubmitButton(
    label: String,
    isSubmitting: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = !isSubmitting,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 50.dp)
            .testTag("daan_submit_btn")
    ) {
        Box(
            modifier = Modifier
                .background(DaanGradient)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isSubmitting) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "भेजा जा रहा है...",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = Color.White
                        )
                    )
                }
            } else {
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = Color.White
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DaanHintBox(
    text: String,
    isInstant: Boolean
) {
    val bg = if (isInstant) DaanOkBg else DaanPendingBg
    val border = if (isInstant) DaanOkBorder else DaanPendingBorder
    val fg = if (isInstant) DaanOkGreen else DaanPendingAmber
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                color = fg
            ),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
