package com.example.ui.sangam

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamRoyalIdCardData
import com.example.data.SangamUserProfileData
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Exact Royal ID Card tokens from id-card/index.php
private val IdMaroonDeep = Color(0xFF3B0710)
private val IdMaroonMid = Color(0xFF4A0E17)
private val IdMaroonLight = Color(0xFF791D2A)
private val IdGoldPrimary = Color(0xFFD4AF37)
private val IdGoldLight = Color(0xFFF3E5AB)
private val IdGoldDark = Color(0xFFAA771C)
private val IdCreamIvory = Color(0xFFFAF7F2)
private val IdCardBgBrush = Brush.radialGradient(
    colors = listOf(IdMaroonLight, IdMaroonMid, IdMaroonDeep)
)
private val IdGoldFoilBrush = Brush.linearGradient(
    colors = listOf(IdGoldLight, IdGoldPrimary, IdGoldDark, IdGoldLight)
)
private val IdConicGoldBrush = Brush.sweepGradient(
    colors = listOf(IdGoldDark, IdGoldLight, IdGoldPrimary, IdGoldDark, IdGoldLight, IdGoldPrimary, IdGoldDark)
)

@Composable
fun SangamRoyalIdCardView(
    data: SangamRoyalIdCardData,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density

    var isFlipped by remember { mutableStateOf(false) }
    var isBusy by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "id_card_flip"
    )

    var frontQrBitmap by remember(data.qrTargetUrl) { mutableStateOf<Bitmap?>(null) }
    var appQrBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(data.qrTargetUrl) {
        frontQrBitmap = withContext(Dispatchers.Default) {
            runCatching { SangamProfileCardUtils.generateIdCardQrBitmap(data.qrTargetUrl, 220) }.getOrNull()
        }
        appQrBitmap = withContext(Dispatchers.Default) {
            runCatching { SangamProfileCardUtils.generateIdCardQrBitmap("https://shrisanatanam.com/app/", 300) }.getOrNull()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_id_card_section"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 3D Flippable Card Stage (exact 450:746 ratio)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 370.dp)
                .aspectRatio(450f / 746f)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 14f * density
                }
        ) {
            if (rotation <= 90f) {
                RoyalIdCardFront(
                    data = data,
                    frontQrBitmap = frontQrBitmap,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                RoyalIdCardBack(
                    data = data,
                    appQrBitmap = appQrBitmap,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                )
            }
        }

        // Exact 3 Controls below card: Flip Card | Download | Print
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 370.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = { isFlipped = !isFlipped },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, IdGoldPrimary),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .weight(1.1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("id_card_flip_btn")
            ) {
                Row(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(IdMaroonMid, IdMaroonLight)))
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Autorenew, null, tint = IdGoldLight, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isFlipped) "Front" else "Flip Card",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = IdGoldLight),
                        maxLines = 1
                    )
                }
            }

            Surface(
                onClick = {
                    if (isBusy) return@Surface
                    isBusy = true
                    onToast("कार्ड तैयार हो रहा है...")
                    scope.launch {
                        val bmp = runCatching { SangamProfileCardUtils.renderIdCardFrontBitmap(context, data) }.getOrNull()
                        if (bmp != null) {
                            val ok = SangamProfileCardUtils.saveBitmapToGallery(context, bmp, "ID-Card-${data.username}.png")
                            onToast(if (ok) "आईडी कार्ड गैलरी में सेव हो गया ✓" else "सेव नहीं हो सका")
                        } else {
                            onToast("कार्ड बनाने में त्रुटि आई")
                        }
                        isBusy = false
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, IdGoldLight),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("id_card_download_btn")
            ) {
                Row(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(IdGoldPrimary, IdGoldDark)))
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = IdMaroonDeep)
                    } else {
                        Icon(Icons.Rounded.Download, null, tint = IdMaroonDeep, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Download",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = IdMaroonDeep),
                        maxLines = 1
                    )
                }
            }

            Surface(
                onClick = {
                    if (isBusy) return@Surface
                    isBusy = true
                    scope.launch {
                        val bmp = runCatching { SangamProfileCardUtils.renderIdCardFrontBitmap(context, data) }.getOrNull()
                        if (bmp != null) {
                            SangamProfileCardUtils.printBitmap(context, bmp, "Shri_Sanatanam_ID_${data.username}")
                        } else {
                            onToast("प्रिंट शुरू नहीं हो सका")
                        }
                        isBusy = false
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, IdGoldLight),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .weight(0.9f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("id_card_print_btn")
            ) {
                Row(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(IdGoldPrimary, IdGoldDark)))
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Print, null, tint = IdMaroonDeep, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Print",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = IdMaroonDeep),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun RoyalIdCardFront(
    data: SangamRoyalIdCardData,
    frontQrBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(IdCardBgBrush)
            .border(3.dp, IdGoldPrimary, RoundedCornerShape(22.dp))
    ) {
        // Inner decorative gold borders
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .border(1.3.dp, IdGoldPrimary.copy(alpha = 0.88f), RoundedCornerShape(16.dp))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp)
                .border(1.dp, IdGoldLight.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header Logos & Org Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(IdGoldFoilBrush)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(IdMaroonDeep)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(data.leftLogoUrl)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = "Sangathan",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = data.sangathanName,
                        style = TextStyle(
                            fontFamily = CinzelDecorativeFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            lineHeight = 15.sp,
                            color = IdGoldLight
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (data.isMainSamiti) "OFFICIAL MEMBERSHIP CARD" else "UNDER SANATAN SEVA SAMITI",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 7.2.sp,
                            letterSpacing = 0.8.sp,
                            color = IdGoldPrimary
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
                if (!data.isMainSamiti && data.rightLogoUrl.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(IdGoldFoilBrush)
                            .padding(2.dp)
                            .clip(CircleShape)
                            .background(IdMaroonDeep)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context).data(data.rightLogoUrl).build(),
                            imageLoader = SanatanamNetworkClient.imageLoader(context),
                            error = painterResource(id = R.drawable.shri_sanatanam_logo),
                            contentDescription = "Sanatanam",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(CircleShape)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(54.dp))
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            RoyalDiamondDivider()
            if (!data.isMainSamiti) {
                Text(
                    text = "Sanatan Seva Samiti",
                    style = TextStyle(fontFamily = CinzelDecorativeFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = IdCreamIvory),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Circular Portrait with Conic Gold Ring + SANATANAM pill
            Box(contentAlignment = Alignment.BottomCenter) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 10.dp)
                        .size(152.dp)
                        .shadow(14.dp, CircleShape)
                        .clip(CircleShape)
                        .background(IdConicGoldBrush)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(IdMaroonDeep)
                        .padding(2.5.dp)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(data.profilePhotoUrl)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = data.fullName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(IdMaroonDeep)
                        .border(1.3.dp, IdGoldPrimary, RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Star, null, tint = IdGoldLight, modifier = Modifier.size(9.dp))
                    Text(
                        text = "SANATANAM",
                        style = TextStyle(
                            fontFamily = CinzelDecorativeFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.5.sp,
                            letterSpacing = 1.4.sp,
                            color = IdGoldLight
                        )
                    )
                    Icon(Icons.Rounded.Star, null, tint = IdGoldLight, modifier = Modifier.size(9.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Gold Foil Name
            Text(
                text = data.fullName,
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    lineHeight = 24.sp,
                    brush = IdGoldFoilBrush
                ),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Designation Plaque
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.width(20.dp).height(1.dp).background(IdGoldPrimary))
                Column(
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Brush.linearGradient(listOf(IdMaroonDeep, Color(0xFF5C131F), IdMaroonDeep)))
                        .border(1.dp, IdGoldLight.copy(alpha = 0.85f), RoundedCornerShape(50))
                        .padding(horizontal = 20.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("पद", style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 7.5.sp, color = IdGoldPrimary))
                    Text(
                        text = data.designation,
                        style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = IdGoldLight),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(modifier = Modifier.width(20.dp).height(1.dp).background(IdGoldPrimary))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Engraved SSS ID Plaque
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brush.linearGradient(listOf(IdMaroonDeep, Color(0xFF5C131F), IdMaroonDeep)))
                    .border(1.3.dp, IdGoldPrimary, RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(IdGoldPrimary))
                Text(
                    text = data.sssId,
                    style = TextStyle(fontFamily = CinzelDecorativeFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.4.sp, color = IdGoldLight)
                )
                Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(IdGoldPrimary))
            }

            Spacer(modifier = Modifier.height(7.dp))

            // Location + Expiry
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(modifier = Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.LocationOn, null, tint = IdGoldPrimary, modifier = Modifier.size(13.dp))
                }
                Text(
                    text = data.location,
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = IdCreamIvory),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (data.isLifetime) "आजीवन सदस्यता" else "वैधता: ${data.expiryDisplay}",
                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 9.sp, letterSpacing = 1.sp, color = IdGoldPrimary)
            )

            Spacer(modifier = Modifier.weight(1f))

            // Verified Member Divider
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(modifier = Modifier.weight(1f).height(1.dp).background(IdGoldPrimary.copy(alpha = 0.7f)))
                Box(modifier = Modifier.size(5.dp).rotate(45f).background(IdGoldLight).border(0.6.dp, IdGoldPrimary))
                Text(
                    text = "VERIFIED MEMBER",
                    style = TextStyle(fontFamily = CinzelDecorativeFontFamily, fontSize = 7.sp, letterSpacing = 1.2.sp, color = IdGoldLight)
                )
                Box(modifier = Modifier.size(5.dp).rotate(45f).background(IdGoldLight).border(0.6.dp, IdGoldPrimary))
                Box(modifier = Modifier.weight(1f).height(1.dp).background(IdGoldPrimary.copy(alpha = 0.7f)))
            }

            // Verification Footer (Brand + QR)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(IdCreamIvory)
                            .border(1.dp, IdGoldPrimary, RoundedCornerShape(8.dp))
                            .padding(2.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.shri_sanatanam_logo),
                            contentDescription = "Shri Sanatanam",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp))
                        )
                    }
                    Column {
                        Text(
                            text = "SHRI SANATANAM",
                            style = TextStyle(fontFamily = CinzelDecorativeFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, color = IdGoldLight)
                        )
                        Text(
                            text = "SANATAN • SEVA • SAMITI",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 6.8.sp, letterSpacing = 0.8.sp, color = IdCreamIvory.copy(alpha = 0.8f))
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(IdCreamIvory)
                            .border(1.4.dp, IdGoldPrimary, RoundedCornerShape(8.dp))
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (frontQrBitmap != null) {
                            Image(bitmap = frontQrBitmap.asImageBitmap(), contentDescription = "Member QR", modifier = Modifier.fillMaxSize())
                        } else {
                            Icon(Icons.Rounded.QrCode2, null, tint = IdMaroonDeep, modifier = Modifier.size(32.dp))
                        }
                    }
                    Text(
                        text = "SCAN FOR PROFILE",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 6.5.sp, letterSpacing = 0.7.sp, color = IdCreamIvory.copy(alpha = 0.75f))
                    )
                }
            }
        }

        // Lock Overlay if locked
        if (data.isCardLocked) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xC7140608)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(IdMaroonDeep, IdMaroonLight)))
                            .border(2.dp, IdGoldPrimary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = IdGoldLight, modifier = Modifier.size(28.dp))
                    }
                    Text(
                        text = if (data.lockReason == "expired") "सदस्यता समाप्त" else "कार्ड लॉक है",
                        style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontSize = 22.sp, color = IdGoldLight)
                    )
                    Text(
                        text = if (data.lockReason == "expired") {
                            "आपकी सदस्यता की अवधि समाप्त हो चुकी है। नवीनीकरण करके फिर से सक्रिय करें।"
                        } else {
                            "यह कार्ड आपके लिए उपलब्ध नहीं है। पहले समिति में सदस्यता सक्रिय करें।"
                        },
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.sp, lineHeight = 18.sp, color = IdCreamIvory.copy(alpha = 0.9f)),
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        onClick = { QrAndCardHelper.openExternalUrl(context, "https://shrisanatanam.com/portal/upgrade-membership.php") },
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, IdGoldLight),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Brush.linearGradient(listOf(IdGoldPrimary, IdGoldDark)))
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = if (data.lockReason == "expired") "सदस्यता नवीनीकरण करें" else "सदस्यता सक्रिय करें",
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = IdMaroonDeep)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoyalIdCardBack(
    data: SangamRoyalIdCardData,
    appQrBitmap: Bitmap?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .shadow(16.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(IdCardBgBrush)
            .border(3.dp, IdGoldPrimary, RoundedCornerShape(22.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
                .border(1.3.dp, IdGoldPrimary.copy(alpha = 0.88f), RoundedCornerShape(16.dp))
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(13.dp)
                .border(1.dp, IdGoldLight.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .shadow(12.dp, CircleShape)
                        .clip(CircleShape)
                        .background(IdConicGoldBrush)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(IdMaroonDeep)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = "Shri Sanatanam",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "SHRI SANATANAM",
                    style = TextStyle(fontFamily = CinzelDecorativeFontFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp, letterSpacing = 1.5.sp, brush = IdGoldFoilBrush)
                )
                Text(
                    text = "सनातन का शाश्वत मार्ग",
                    style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontSize = 12.sp, color = IdCreamIvory)
                )
                Spacer(modifier = Modifier.height(8.dp))
                RoyalDiamondDivider()
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "OFFICIAL MOBILE APPLICATION",
                    style = TextStyle(fontFamily = CinzelDecorativeFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.sp, letterSpacing = 1.8.sp, color = IdGoldPrimary)
                )
                Text(
                    text = "श्री सनातनम मोबाइल ऐप",
                    style = TextStyle(fontFamily = TiroDevanagariFontFamily, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = IdGoldLight)
                )
                Text(
                    text = "सनातन का डिजिटल संसार — अब आपके मोबाइल पर",
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 9.5.sp, color = IdCreamIvory.copy(alpha = 0.85f)),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(IdCreamIvory)
                        .border(2.dp, IdGoldPrimary, RoundedCornerShape(16.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data("https://shrisanatanam.com/app/qr.code.png")
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        contentDescription = "App Download QR",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (appQrBitmap != null) {
                        Image(
                            bitmap = appQrBitmap.asImageBitmap(),
                            contentDescription = "App Download QR Fallback",
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(IdMaroonDeep)
                        .border(1.dp, IdGoldPrimary, RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "SCAN TO DOWNLOAD APP",
                        style = TextStyle(fontFamily = CinzelDecorativeFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, letterSpacing = 1.2.sp, color = IdGoldLight)
                    )
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = "अपने मोबाइल से QR Code स्कैन करें और श्री सनातनम ऐप प्राप्त करें",
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 9.5.sp, color = IdCreamIvory),
                    textAlign = TextAlign.Center
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(IdMaroonDeep.copy(alpha = 0.72f))
                        .border(1.dp, IdGoldPrimary.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                        .padding(vertical = 8.dp, horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Language, null, tint = IdGoldPrimary, modifier = Modifier.size(12.dp))
                        Text("shrisanatanam.com", style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = IdGoldLight))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Email, null, tint = IdGoldPrimary, modifier = Modifier.size(12.dp))
                        Text("sanatansevasamiti@shrisanatanam.com", style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 8.5.sp, color = IdCreamIvory))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Phone, null, tint = IdGoldPrimary, modifier = Modifier.size(12.dp))
                        Text("+91 9425739360", style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 9.sp, color = IdCreamIvory))
                    }
                }
                Text(
                    text = "ज्ञान • सेवा • संस्कार • संस्कृति",
                    style = TextStyle(fontFamily = CinzelDecorativeFontFamily, fontSize = 7.5.sp, letterSpacing = 1.4.sp, color = IdGoldLight.copy(alpha = 0.78f))
                )
            }
        }
    }
}

@Composable
private fun RoyalDiamondDivider() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.weight(1f).height(1.2.dp).background(IdGoldPrimary.copy(alpha = 0.75f)))
        Box(modifier = Modifier.size(6.dp).rotate(45f).background(IdGoldLight).border(0.8.dp, IdGoldPrimary))
        Box(modifier = Modifier.weight(1f).height(1.2.dp).background(IdGoldPrimary.copy(alpha = 0.75f)))
    }
}

/**
 * Exact Share Profile QR Card matching /sangam/profile/share/index.php
 */
@Composable
fun SangamShareQrCardView(
    profile: SangamUserProfileData,
    isHi: Boolean,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val canonicalProfileUrl = remember(profile.profileUrl, profile.username) {
        SangamProfileCardUtils.canonicalSangamProfileUrl(profile.profileUrl, profile.username)
    }
    var styledQrBitmap by remember(canonicalProfileUrl) { mutableStateOf<Bitmap?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    LaunchedEffect(canonicalProfileUrl) {
        styledQrBitmap = withContext(Dispatchers.Default) {
            runCatching {
                val logo = SangamProfileCardUtils.loadDefaultLogoBitmap(context)
                SangamProfileCardUtils.generateStyledShareQrBitmap(canonicalProfileUrl, 600, logo)
            }.getOrNull()
        }
    }

    val displayName = profile.displayNameForLang(isHi)
    val displayBio = profile.bio.ifBlank {
        if (profile.isOrganisation || profile.profileType.equals("organisation", ignoreCase = true)) {
            if (isHi) "सनातन सेवा समिति संगठन" else "Sanatan Seva Samiti Organisation"
        } else {
            if (isHi) "सनातन सेवा समिति सदस्य" else "Sanatan Seva Samiti Member"
        }
    }
    val typeBadgeLabel = remember(profile.isOrganisation, profile.profileType, isHi) {
        when {
            profile.isOrganisation || profile.profileType.equals("organisation", ignoreCase = true) ->
                if (isHi) "संगठन प्रोफ़ाइल" else "Organisation"
            profile.profileType.equals("deity", ignoreCase = true) ->
                if (isHi) "देवालय प्रोफ़ाइल" else "Deity Profile"
            profile.profileType.contains("professional", ignoreCase = true) ->
                if (isHi) "विभूति प्रोफ़ाइल" else "Vibhuti Profile"
            else -> ""
        }
    }
    val shareMessage = remember(displayName, canonicalProfileUrl, isHi) {
        if (isHi) {
            "🙏 नमस्कार!\n\nमैंने अपनी डिजिटल प्रोफ़ाइल श्री सनातनम् | संगम पर साझा की है।\n\n$displayName\n\nइस प्रोफ़ाइल पर परिचय, गतिविधियाँ एवं योगदान देखें।\n\n⚜️ श्री सनातनम् — संस्कार, संस्कृति और सेवा का संगम। ⚜️\n\n🔗 मेरी प्रोफ़ाइल: $canonicalProfileUrl"
        } else {
            "🙏 Namaste!\n\nI have shared my digital profile on Shri Sanatanam | Sangam.\n\n$displayName\n\nView introduction, activities and contributions on this profile.\n\n⚜️ Shri Sanatanam — Sanskar, Culture & Service. ⚜️\n\n🔗 My profile: $canonicalProfileUrl"
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_share_card_section"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // #capture-card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 390.dp)
                .shadow(14.dp, RoundedCornerShape(22.dp), ambientColor = Color(0xFFD84315).copy(alpha = 0.3f))
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFFDF9), Color(0xFFFFF3E0), Color(0xFFFFE0B2))
                    )
                )
                .border(2.5.dp, Color(0xFFE65100), RoundedCornerShape(22.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Divine Top Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFB71C1C), Color(0xFFFF6F00), Color(0xFFFFD54F), Color(0xFFFF6F00), Color(0xFFB71C1C))
                            )
                        )
                )

                // Red-Orange User Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFFB71C1C), Color(0xFFD84315), Color(0xFFF4511E))
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(profile.profilePhotoUrl)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, Color(0xFFFFD54F), CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFFFFFDE7)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayBio,
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = Color(0xFFFFE0B2)),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (typeBadgeLabel.isNotBlank()) {
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0x33FFD54F))
                                    .border(0.8.dp, Color(0xFFFFD54F).copy(alpha = 0.7f), RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = typeBadgeLabel,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 9.5.sp,
                                        color = Color(0xFFFFF8E1)
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Text("⚜", color = Color(0xFFFFD54F).copy(alpha = 0.85f), fontSize = 17.sp)
                }
                Box(modifier = Modifier.fillMaxWidth().height(2.dp).background(Color(0xFFFFB300)))

                // QR Main Section
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // MY PROFILE QR Badge
                    Row(
                        modifier = Modifier
                            .shadow(4.dp, RoundedCornerShape(50))
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(Color(0xFFD84315), Color(0xFFFF6D00))))
                            .border(1.dp, Color(0xFFFFD54F), RoundedCornerShape(50))
                            .padding(horizontal = 16.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.QrCode2, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(
                            text = "MY PROFILE QR",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, letterSpacing = 0.8.sp, color = Color.White)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Corner-bracketed white QR Frame with Lemon-Yellow Styled QR
                    Box(
                        modifier = Modifier
                            .size(244.dp)
                            .shadow(8.dp, RoundedCornerShape(18.dp), ambientColor = Color(0xFFE65100).copy(alpha = 0.25f))
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .border(2.dp, Color(0xFFFF6F00), RoundedCornerShape(18.dp))
                            .testTag("share_card_qr_frame"),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val bLen = 18.dp.toPx()
                            val sw = 3.dp.toPx()
                            val red = Color(0xFFB71C1C)
                            // Top-left bracket
                            drawLine(red, Offset(0f, 0f), Offset(bLen, 0f), sw)
                            drawLine(red, Offset(0f, 0f), Offset(0f, bLen), sw)
                            // Bottom-right bracket
                            drawLine(red, Offset(size.width, size.height), Offset(size.width - bLen, size.height), sw)
                            drawLine(red, Offset(size.width, size.height), Offset(size.width, size.height - bLen), sw)
                        }
                        if (styledQrBitmap != null) {
                            Image(
                                bitmap = styledQrBitmap!!.asImageBitmap(),
                                contentDescription = "Profile QR Code for $canonicalProfileUrl",
                                modifier = Modifier
                                    .size(220.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .testTag("share_card_qr_image")
                            )
                        } else {
                            CircularProgressIndicator(color = Color(0xFFD84315))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (isHi) "प्रोफ़ाइल देखने के लिए QR स्कैन करें" else "Scan QR to view profile on Sangam",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp, color = Color(0xFFBF360C))
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        onClick = {
                            QrAndCardHelper.copyToClipboard(
                                context,
                                "Profile Link",
                                canonicalProfileUrl,
                                if (isHi) "प्रोफ़ाइल लिंक कॉपी हो गया ✓" else "Profile link copied ✓"
                            )
                            onToast(if (isHi) "प्रोफ़ाइल लिंक कॉपी हो गया ✓" else "Profile link copied ✓")
                        },
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFF8E1),
                        border = BorderStroke(1.dp, Color(0xFFFFB74D)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("share_card_link_chip")
                    ) {
                        Text(
                            text = canonicalProfileUrl.removePrefix("https://").removePrefix("http://"),
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp,
                                color = Color(0xFF6D4C41)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Dashed App Footer Strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawRoundRect(
                            color = Color(0xFFE65100),
                            cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                            style = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFFFFF3E0), Color(0xFFFFE0B2))))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data("https://shrisanatanam.com/app/qr.code.png")
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .build(),
                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                contentDescription = "Download App QR",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White)
                                    .border(1.5.dp, Color(0xFFD84315), RoundedCornerShape(8.dp))
                                    .padding(2.dp)
                            )
                            Column {
                                Text(
                                    text = "SCAN & DOWNLOAD",
                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 8.5.sp, color = Color(0xFFD84315))
                                )
                                Text(
                                    text = "ऐप डाउनलोड करें",
                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, color = Color(0xFF4E342E))
                                )
                            }
                        }

                        Box(modifier = Modifier.width(1.5.dp).height(38.dp).background(Color(0x40D84315)))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "श्री सनातनम् ऐप",
                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 11.5.sp, color = Color(0xFFB71C1C))
                                )
                                Text(
                                    text = "संस्कार • संस्कृति • सेवा",
                                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 8.5.sp, color = Color(0xFFE65100))
                                )
                            }
                            Image(
                                painter = painterResource(id = R.drawable.shri_sanatanam_logo),
                                contentDescription = "Shri Sanatanam Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color.White)
                                    .border(1.5.dp, Color(0xFFFF8F00), RoundedCornerShape(9.dp))
                            )
                        }
                    }
                }
            }
        }

        // Exact Action Panel: Download Card | Share Card + Full-width Share Profile
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 390.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = {
                    if (isBusy) return@Surface
                    isBusy = true
                    onToast(if (isHi) "कार्ड तैयार हो रहा है..." else "Preparing card...")
                    scope.launch {
                        val bmp = runCatching { SangamProfileCardUtils.renderShareCardBitmap(context, profile, isHi) }.getOrNull()
                        if (bmp != null) {
                            val ok = SangamProfileCardUtils.saveBitmapToGallery(
                                context,
                                bmp,
                                "Shri_Sanatanam_QR_${profile.username}.png"
                            )
                            onToast(if (ok) "कार्ड डाउनलोड हो गया!" else "डाउनलोड विफल")
                        } else {
                            onToast("कार्ड बनाने में त्रुटि आई")
                        }
                        isBusy = false
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = Color.White,
                border = BorderStroke(2.dp, Color(0xFFD84315)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("share_card_download_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.Download, null, tint = Color(0xFFD84315), modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Download Card",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color(0xFFD84315)),
                        maxLines = 1
                    )
                }
            }

            Surface(
                onClick = {
                    if (isBusy) return@Surface
                    isBusy = true
                    onToast(if (isHi) "शेयर करने के लिए कार्ड बन रहा है..." else "Preparing share card...")
                    scope.launch {
                        val bmp = runCatching { SangamProfileCardUtils.renderShareCardBitmap(context, profile, isHi) }.getOrNull()
                        if (bmp != null) {
                            runCatching {
                                SangamProfileCardUtils.shareBitmapWithText(
                                    context = context,
                                    bitmap = bmp,
                                    fileName = "Shri_Sanatanam_Profile_Card_${profile.username}.png",
                                    shareTitle = "$displayName - श्री सनातनम् कार्ड",
                                    shareText = shareMessage
                                )
                            }.onFailure {
                                onToast("कार्ड शेयर करने में समस्या आई।")
                            }
                        }
                        isBusy = false
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                shadowElevation = 5.dp,
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("share_card_image_btn")
            ) {
                Row(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(Color(0xFFFF6F00), Color(0xFFE65100))))
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, null, tint = Color.White, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Share Card",
                        style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color.White),
                        maxLines = 1
                    )
                }
            }
        }

        Surface(
            onClick = {
                SangamProfileCardUtils.sharePlainText(
                    context = context,
                    title = "$displayName - श्री सनातनम् | संगम",
                    text = shareMessage
                )
            },
            shape = RoundedCornerShape(12.dp),
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, Color(0xFFFFD54F)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 390.dp)
                .defaultMinSize(minHeight = 52.dp)
                .testTag("share_profile_text_btn")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.linearGradient(listOf(Color(0xFFB71C1C), Color(0xFFD84315), Color(0xFFFF5722))))
                    .padding(horizontal = 18.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Rounded.Share, null, tint = Color(0xFFFFFDE7), modifier = Modifier.size(19.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isHi) "प्रोफ़ाइल शेयर करें" else "Share Profile",
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = Color(0xFFFFFDE7))
                )
            }
        }
    }
}
