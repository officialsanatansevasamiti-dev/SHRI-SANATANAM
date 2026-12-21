package com.example.ui.registration

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.ads.AdController
import com.example.ads.AdPlacement
import com.example.ads.NativeAdStyle
import com.example.ads.SanatanamNativeAd
import com.example.data.RegistrationReceiptData
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.RegistrationReceiptHelper
import kotlinx.coroutines.launch
import java.io.File

private val ReceiptMaroonDark = Color(0xFF3F0C16)
private val ReceiptMaroonLight = Color(0xFF791D2A)
private val ReceiptGold = Color(0xFFC7A04B)
private val ReceiptGoldLight = Color(0xFFFDE6A8)
private val ReceiptCreamCard = Color(0xFFFFFAF0)

@Composable
fun RegistrationReceiptScreen(
    receipt: RegistrationReceiptData,
    onGoToPortal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isSaving by remember { mutableStateOf(false) }

    BackHandler(onBack = onGoToPortal)

    RegistrationBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Dark Maroon-Gold Header Card matching user-registration-receipt.php
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = ReceiptCreamCard,
                    shadowElevation = 10.dp,
                    border = BorderStroke(2.dp, ReceiptGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(ReceiptMaroonDark, Color(0xFF621622), ReceiptMaroonLight)
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(ReceiptGold)
                                        .padding(2.5.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                ) {
                                    Image(
                                        painter = painterResource(R.drawable.shri_sanatanam_logo),
                                        contentDescription = "Shri Sanatanam",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Text(
                                    text = "SHRI SANATANAM",
                                    style = TextStyle(
                                        fontFamily = CinzelDecorativeFontFamily,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 20.sp,
                                        letterSpacing = 1.6.sp,
                                        color = ReceiptGoldLight
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "A DIVINE COMMUNITY",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp,
                                        letterSpacing = 2.2.sp,
                                        color = Color(0xFFF5DFB0)
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(top = 4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFF4A101B))
                                        .border(1.3.dp, ReceiptGold, RoundedCornerShape(50))
                                        .padding(horizontal = 16.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "USER REGISTRATION RECEIPT",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.5.sp,
                                            letterSpacing = 0.8.sp,
                                            color = ReceiptGoldLight
                                        )
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(ReceiptGold)
                        )

                        // Member Avatar + Name + Registered Badge
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val localFile = remember(receipt.profilePhotoPathOrUrl) {
                                File(receipt.profilePhotoPathOrUrl).takeIf { it.exists() }
                            }
                            val localBmp = remember(localFile) {
                                localFile?.let { runCatching { BitmapFactory.decodeFile(it.absolutePath) }.getOrNull() }
                            }

                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .shadow(6.dp, CircleShape)
                                    .clip(CircleShape)
                                    .background(ReceiptGold)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                            ) {
                                if (localBmp != null) {
                                    Image(
                                        bitmap = localBmp.asImageBitmap(),
                                        contentDescription = receipt.fullName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(receipt.profilePhotoPathOrUrl)
                                            .crossfade(false)
                                            .build(),
                                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                                        contentDescription = receipt.fullName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            Text(
                                text = receipt.fullName,
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontSize = 22.sp,
                                    color = ReceiptMaroonDark
                                ),
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFFDCFCE7))
                                    .border(1.dp, RegSuccessGreen.copy(alpha = 0.4f), RoundedCornerShape(50))
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = RegSuccessGreen,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "REGISTERED MEMBER",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.6.sp,
                                        color = RegSuccessGreen
                                    )
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            // Structured Detail Rows
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.2.dp, ReceiptGold.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    if (receipt.applicationCode.isNotBlank()) {
                                        ReceiptDetailRow(
                                            label = "APPLICATION CODE",
                                            value = receipt.applicationCode,
                                            valueColor = RegVermilion
                                        )
                                        ReceiptRowDivider()
                                    }
                                    if (receipt.identity.isNotBlank()) {
                                        ReceiptDetailRow(
                                            label = "IDENTITY",
                                            value = receipt.identity,
                                            valueColor = RegVermilion
                                        )
                                        ReceiptRowDivider()
                                    }
                                    ReceiptDetailRow(label = "NAME", value = receipt.fullName)
                                    ReceiptRowDivider()
                                    ReceiptDetailRow(
                                        label = "USERNAME",
                                        value = "@${receipt.username.trimStart('@')}",
                                        valueColor = RegVermilion
                                    )
                                    ReceiptRowDivider()
                                    ReceiptDetailRow(label = "EMAIL", value = receipt.email)
                                    ReceiptRowDivider()
                                    ReceiptDetailRow(
                                        label = "PASSWORD",
                                        value = receipt.password.ifBlank { "Check Email / Portal" }
                                    )
                                    if (receipt.mobile.isNotBlank()) {
                                        ReceiptRowDivider()
                                        ReceiptDetailRow(label = "MOBILE", value = receipt.mobile)
                                    }
                                    ReceiptRowDivider()
                                    ReceiptDetailRow(label = "REGISTERED BY", value = receipt.registeredBy)
                                    ReceiptRowDivider()
                                    ReceiptDetailRow(label = "DATE", value = receipt.dateText)
                                }
                            }

                            Spacer(Modifier.height(14.dp))

                            // Warning Box
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFFF3E6),
                                border = BorderStroke(1.2.dp, RegVermilion.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = null,
                                        tint = RegVermilion,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "⚠ पासवर्ड सुरक्षित रखें। यह रसीद केवल एक बार दिखाई जाती है।",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            lineHeight = 17.sp,
                                            color = Color(0xFF9A270A)
                                        )
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Text(
                                text = "WELCOME TO SHRI SANATANAM  •  धर्मो रक्षति रक्षितः",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = RegBrownInk
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Action Buttons
                Button(
                    onClick = {
                        if (isSaving) return@Button
                        isSaving = true
                        scope.launch {
                            val ok = RegistrationReceiptHelper.downloadReceiptPng(context, receipt)
                            isSaving = false
                            Toast.makeText(
                                context,
                                if (ok) "रसीद गैलरी में सहेजी गई! (Saved to Gallery)" else "Unable to save receipt image.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(ReceiptMaroonDark, ReceiptMaroonLight)))
                        .testTag("receipt_download_btn")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = ReceiptGoldLight,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = ReceiptGoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = "↓ DOWNLOAD RECEIPT IMAGE",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = ReceiptGoldLight
                        )
                    )
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            RegistrationReceiptHelper.shareReceiptPng(context, receipt)
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.4.dp, RegVermilion),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("receipt_share_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = RegVermilion,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "↗ SHARE RECEIPT IMAGE",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = RegVermilion
                        )
                    )
                }

                Button(
                    onClick = onGoToPortal,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RegOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("receipt_portal_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "🏠 GO TO PORTAL",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    )
                }

                // Max 1 well-separated Native Ad strictly AFTER successful registration actions
                if (AdController.isPlacementAllowed(
                        placement = AdPlacement.REGISTRATION_SUCCESS,
                        hasContent = receipt.username.isNotBlank() || receipt.fullName.isNotBlank()
                    )
                ) {
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(
                        thickness = 0.8.dp,
                        color = ReceiptGold.copy(alpha = 0.4f)
                    )
                    SanatanamNativeAd(
                        placement = AdPlacement.REGISTRATION_SUCCESS,
                        slotKey = AdController.slotKey(
                            placement = AdPlacement.REGISTRATION_SUCCESS,
                            itemIndexZeroBased = 0,
                            scopeId = receipt.username.ifBlank { "receipt" }
                        ),
                        style = NativeAdStyle.LISTING_COMPACT,
                        hasContent = receipt.username.isNotBlank() || receipt.fullName.isNotBlank(),
                        testTag = "registration_success_native_ad",
                        modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ReceiptDetailRow(
    label: String,
    value: String,
    valueColor: Color = RegBrownInk
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                color = RegMutedInk
            )
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = valueColor
            ),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun ReceiptRowDivider() {
    HorizontalDivider(color = ReceiptGold.copy(alpha = 0.35f), thickness = 1.dp)
}
