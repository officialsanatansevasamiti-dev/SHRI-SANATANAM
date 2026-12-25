package com.example.ui.dashboard

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.DashboardProfile
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.ui.components.RemoteCircleImage
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper
import kotlinx.coroutines.delay

// Exact Dashboard Light Bhagwa-Sindoori-Cream Palette
val DashBgCream = Color(0xFFFFF9F4)
val DashSurfaceCream = Color(0xFFFFF8F2)
val DashBhagwa = Color(0xFFFF6B00)
val DashDarkBhagwa = Color(0xFFD9480F)
val DashSindoori = Color(0xFFE03131)
val DashGold = Color(0xFFF59E00)
val DashBorderGold = Color(0xFFF1D7B0)
val DashInkDark = Color(0xFF3A0C06)
val DashInkMuted = Color(0xFF7A4424)
val DashTintBhagwa = Color(0x18FF6B00)
val DashTintGold = Color(0x20F59E00)

@Composable
fun WalletSection(
    profile: DashboardProfile,
    onViewInrWallet: () -> Unit,
    onViewPtsWallet: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "वॉलेट विवरण",
            style = TextStyle(
                fontFamily = TiroDevanagariFontFamily,
                fontSize = 19.sp,
                color = DashInkDark
            )
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WalletCard(
                title = "INR वॉलेट",
                value = "₹ ${profile.inrWallet}",
                icon = Icons.Rounded.AccountBalanceWallet,
                accentColor = DashDarkBhagwa,
                onViewClick = onViewInrWallet,
                modifier = Modifier
                    .weight(1f)
                    .testTag("inr_wallet_card")
            )
            WalletCard(
                title = "प्रतिष्ठा पॉइंट वॉलेट",
                value = "${profile.ptsWallet} Pts",
                icon = Icons.Rounded.Stars,
                accentColor = DashGold,
                onViewClick = onViewPtsWallet,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pts_wallet_card")
            )
        }
    }
}

@Composable
private fun WalletCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color,
    onViewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, DashBorderGold),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = DashInkMuted
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = DashInkDark
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = onViewClick,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, accentColor),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.defaultMinSize(minHeight = 40.dp)
            ) {
                Text(
                    text = "View",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = accentColor
                    )
                )
            }
        }
    }
}

@Composable
fun ReferralSection(
    profile: DashboardProfile,
    onCopyCode: () -> Unit,
    onCopyLink: () -> Unit,
    onDownloadCard: () -> Unit,
    onShareCard: () -> Unit,
    onShareReferralText: () -> Unit
) {
    val context = LocalContext.current
    var copiedCode by remember { mutableStateOf(false) }
    var copiedLink by remember { mutableStateOf(false) }

    LaunchedEffect(copiedCode) {
        if (copiedCode) {
            delay(2000)
            copiedCode = false
        }
    }
    LaunchedEffect(copiedLink) {
        if (copiedLink) {
            delay(2000)
            copiedLink = false
        }
    }

    val qrBitmap: Bitmap = remember(profile.referralLink) {
        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.shri_sanatanam_logo)
        QrAndCardHelper.generateQrBitmap(
            content = profile.referralLink,
            sizePx = 480,
            centerLogo = logo
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "रेफ़रल कोड, लिंक व कार्ड",
            style = TextStyle(
                fontFamily = TiroDevanagariFontFamily,
                fontSize = 19.sp,
                color = DashInkDark
            )
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Referral Code & Link Box
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color.White,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, DashBorderGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Code Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DashSurfaceCream)
                        .border(1.dp, DashBorderGold, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "रेफ़रल कोड",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 11.sp,
                                color = DashInkMuted
                            )
                        )
                        Text(
                            text = profile.referralCodeUpper,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = DashDarkBhagwa
                            )
                        )
                    }
                    Button(
                        onClick = {
                            copiedCode = true
                            onCopyCode()
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (copiedCode) Color(0xFF2E7D32) else DashBhagwa,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("copy_code_button")
                    ) {
                        Icon(
                            imageVector = if (copiedCode) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copiedCode) "Copied!" else "Copy Code",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                        )
                    }
                }

                // Link Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(DashSurfaceCream)
                        .border(1.dp, DashBorderGold, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "रेफ़रल लिंक",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 11.sp,
                                color = DashInkMuted
                            )
                        )
                        Text(
                            text = profile.referralLink,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = DashInkDark
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            copiedLink = true
                            onCopyLink()
                        },
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, if (copiedLink) Color(0xFF2E7D32) else DashDarkBhagwa),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("copy_link_button")
                    ) {
                        Icon(
                            imageVector = if (copiedLink) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            tint = if (copiedLink) Color(0xFF2E7D32) else DashDarkBhagwa,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copiedLink) "Copied!" else "Copy Link",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = if (copiedLink) Color(0xFF2E7D32) else DashDarkBhagwa
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // VIP Referral QR Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            border = BorderStroke(1.5.dp, DashGold),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("referral_qr_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Top Red-Bhagwa-Gold Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(DashSindoori, DashBhagwa, DashGold)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.dp, Color.White, CircleShape)
                        ) {
                            RemoteCircleImage(
                                url = profile.profilePhoto1x1,
                                contentDescription = stringResource(R.string.cd_profile_photo),
                                fallbackRes = R.drawable.shri_sanatanam_logo,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.5.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append("@${profile.username}")
                                    if (profile.identity.isNotBlank() && !profile.identity.equals(profile.username, ignoreCase = true)) {
                                        append(" • ${profile.identity}")
                                    }
                                },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.9f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "REFERRAL: ${profile.referralCodeUpper}",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }
                }

                // Middle QR Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "MY REFERRAL QR CARD",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 1.4.sp,
                            color = DashDarkBhagwa
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .size(196.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .border(2.dp, DashGold, RoundedCornerShape(16.dp))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = stringResource(R.string.cd_referral_qr),
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "रेफ़रल से जुड़ने के लिए यह रंगीन QR स्कैन करें",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = DashInkMuted
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "श्री सनातनम् — संस्कार • संस्कृति • सेवा",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = DashInkDark
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(listOf(DashSindoori, DashBhagwa))
                            )
                            .padding(horizontal = 16.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "SCAN & JOIN",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                letterSpacing = 1.sp,
                                color = Color.White
                            )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Action Buttons: Download Card & Share Card
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDownloadCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, DashDarkBhagwa),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("download_card_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = DashDarkBhagwa,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Download Card",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = DashDarkBhagwa
                    )
                )
            }

            OutlinedButton(
                onClick = onShareCard,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, DashSindoori),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("share_card_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    tint = DashSindoori,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Share Card",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                        color = DashSindoori
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Full width Share Referral Link Button
        Button(
            onClick = onShareReferralText,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color.Transparent,
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .shadow(8.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(listOf(DashSindoori, DashBhagwa, DashGold))
                )
                .testTag("share_referral_link_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "रेफ़रल लिंक साझा करें",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = Color.White
                    )
                )
            }
        }
    }
}

@Composable
fun ShriSanatanamDrawerSheet(
    profile: DashboardProfile,
    onHomeClick: () -> Unit,
    onWalletClick: () -> Unit,
    onGranthalayClick: () -> Unit,
    onSangamClick: () -> Unit,
    onDrishyamClick: () -> Unit,
    onViewProfileClick: () -> Unit,
    onShareProfileClick: () -> Unit,
    onIdCardClick: () -> Unit,
    onDaanHistoryClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onAdCenterClick: () -> Unit = {},
    savedAccountsCount: Int = 1,
    onSwitchAccountClick: () -> Unit = {},
    onDeleteAccountClick: () -> Unit = {}
) {
    ModalDrawerSheet(
        drawerContainerColor = DashBgCream,
        modifier = Modifier.width(304.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Drawer Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(DashSindoori, DashDarkBhagwa, DashBhagwa, DashGold)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 20.dp)
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(1.5.dp, Color(0xFFFFF3C4), CircleShape)
                        ) {
                            RemoteCircleImage(
                                url = PortalUrls.OFFICIAL_LOGO,
                                contentDescription = stringResource(R.string.cd_sanatanam_logo),
                                fallbackRes = R.drawable.shri_sanatanam_logo,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Text(
                            text = "श्री सनातनम्",
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontSize = 20.sp,
                                color = Color.White
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.dp, Color.White, CircleShape)
                        ) {
                            RemoteCircleImage(
                                url = profile.profilePhoto1x1,
                                contentDescription = stringResource(R.string.cd_profile_photo),
                                fallbackRes = R.drawable.shri_sanatanam_logo,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "@${profile.username}",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.9f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = profile.effectiveMembershipLabel,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp,
                                    color = Color(0xFFFFF3C4)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 10.dp)
            ) {
                DrawerSectionLabel("मुख्य मेनू")
                DrawerNavItem("Home", Icons.Rounded.Home, true, onHomeClick)
                DrawerNavItem("Wallet", Icons.Rounded.AccountBalanceWallet, false, onWalletClick)
                DrawerNavItem("ग्रंथालय", Icons.Rounded.AutoStories, false, onGranthalayClick)
                DrawerNavItem("संगम", Icons.Rounded.Groups, false, onSangamClick)
                DrawerNavItem("दृश्यम", Icons.Rounded.PlayCircle, false, onDrishyamClick)
                DrawerNavItem(
                    label = stringResource(R.string.ad_center_menu_label),
                    icon = Icons.Rounded.Campaign,
                    selected = false,
                    onClick = onAdCenterClick,
                    testTag = "drawer_item_ad_center"
                )

                HorizontalDivider(
                    color = DashBorderGold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )

                DrawerSectionLabel("प्रोफ़ाइल")
                DrawerNavItem("View Profile", Icons.Rounded.Person, false, onViewProfileClick)
                DrawerNavItem("Share Profile", Icons.Rounded.Share, false, onShareProfileClick)
                DrawerNavItem("Apna ID Card dekhe", Icons.Rounded.Badge, false, onIdCardClick)
                DrawerNavItem("Apni Daan History", Icons.Rounded.History, false, onDaanHistoryClick)
            }

            HorizontalDivider(color = DashBorderGold)
            NavigationDrawerItem(
                label = {
                    Text(
                        text = "खाता बदलें / जोड़ें (${savedAccountsCount}/10)",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = DashDarkBhagwa
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.SwitchAccount,
                        contentDescription = null,
                        tint = DashDarkBhagwa
                    )
                },
                selected = false,
                onClick = onSwitchAccountClick,
                colors = NavigationDrawerItemDefaults.colors(
                    unselectedContainerColor = DashTintBhagwa
                ),
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .testTag("drawer_item_switch_account")
            )
            NavigationDrawerItem(
                label = {
                    Text(
                        text = "Logout",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = DashSindoori
                        )
                    )
                },
                icon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        tint = DashSindoori
                    )
                },
                selected = false,
                onClick = onLogoutClick,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("drawer_logout_button")
            )
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = PoppinsFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.5.sp,
            color = DashInkMuted
        ),
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
    )
}

@Composable
private fun DrawerNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String? = null
) {
    NavigationDrawerItem(
        label = {
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp
                )
            )
        },
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null
            )
        },
        selected = selected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = DashTintBhagwa,
            selectedIconColor = DashDarkBhagwa,
            selectedTextColor = DashDarkBhagwa,
            unselectedIconColor = DashInkMuted,
            unselectedTextColor = DashInkDark
        ),
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .let { base -> if (testTag != null) base.testTag(testTag) else base }
    )
}

@Composable
fun FullScreenImageDialog(
    imageUrl: String,
    contentDescription: String,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.94f))
                .clickable(onClick = onDismiss)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            val dialogContext = LocalContext.current
            AsyncImage(
                model = ImageRequest.Builder(dialogContext)
                    .data(imageUrl)
                    .crossfade(true)
                    .build(),
                imageLoader = SanatanamNetworkClient.imageLoader(dialogContext),
                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(14.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.cd_close),
                    tint = Color.White
                )
            }
        }
    }
}

@Composable
fun MemberIdCardDialog(
    profile: DashboardProfile,
    onDismiss: () -> Unit,
    onDownloadCard: () -> Unit
) {
    val context = LocalContext.current
    val qrBitmap = remember(profile.referralLink) {
        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.shri_sanatanam_logo)
        QrAndCardHelper.generateQrBitmap(profile.referralLink, 280, logo)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            border = BorderStroke(2.dp, DashGold),
            shadowElevation = 12.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(listOf(DashSindoori, DashBhagwa, DashGold))
                        )
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.QrCode2,
                                contentDescription = null,
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "श्री सनातनम् सदस्य पहचान पत्र",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = Color.White
                                )
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close),
                                tint = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .clip(CircleShape)
                        .border(2.5.dp, DashBhagwa, CircleShape)
                        .padding(3.dp)
                        .clip(CircleShape)
                ) {
                    RemoteCircleImage(
                        url = profile.profilePhoto1x1,
                        contentDescription = stringResource(R.string.cd_profile_photo),
                        fallbackRes = R.drawable.shri_sanatanam_logo,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = profile.displayName,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = DashInkDark
                    ),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "@${profile.username} • ${profile.effectiveMembershipLabel}",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.5.sp,
                        color = DashDarkBhagwa
                    ),
                    textAlign = TextAlign.Center
                )
                if (profile.formattedLocation.isNotBlank()) {
                    Text(
                        text = profile.formattedLocation,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.5.sp,
                            color = DashInkMuted
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Image(
                    bitmap = qrBitmap.asImageBitmap(),
                    contentDescription = stringResource(R.string.cd_referral_qr),
                    modifier = Modifier
                        .size(140.dp)
                        .border(1.5.dp, DashGold, RoundedCornerShape(12.dp))
                        .padding(6.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onDownloadCard,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DashBhagwa)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Download Card",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun PortalSearchDialog(
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DashBgCream,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = "श्री सनातनम् पोर्टल खोज",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = DashInkDark
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("संगम, ग्रंथालय या सदस्य खोजें...") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Search, contentDescription = null, tint = DashDarkBhagwa)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "त्वरित लिंक:",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = DashInkMuted
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickChip("संगम") { onOpenUrl(PortalUrls.SANGAM); onDismiss() }
                    QuickChip("ग्रंथालय") { onOpenUrl(PortalUrls.GRANTHALAY); onDismiss() }
                    QuickChip("दृश्यम") { onOpenUrl(PortalUrls.DRISHYAM); onDismiss() }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val encoded = android.net.Uri.encode(query.trim())
                    val target = if (encoded.isNotBlank()) {
                        "${PortalUrls.SANGAM}?q=$encoded"
                    } else {
                        PortalUrls.SANGAM
                    }
                    onOpenUrl(target)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = DashBhagwa)
            ) {
                Text("खोजें")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("बंद करें", color = DashInkMuted)
            }
        }
    )
}

@Composable
private fun QuickChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = DashTintGold,
        border = BorderStroke(1.dp, DashGold)
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = DashInkDark
            ),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
