package com.example.ui.samiti

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.MuktaFontFamily
import com.example.ui.theme.YatraOneFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SkyParticle(
    val xFrac: Float,
    val yOffset: Float,
    val radiusDp: Float,
    val speedFrac: Float
)

/**
 * Ambient rising saffron particles matching the HTML #sky canvas.
 */
@Composable
fun SamitiFloatingSky(modifier: Modifier = Modifier) {
    val particles = remember {
        val rng = Random(108)
        List(34) {
            SkyParticle(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                radiusDp = rng.nextFloat() * 2f + 1.2f,
                speedFrac = rng.nextFloat() * 0.032f + 0.012f
            )
        }
    }
    var elapsedSec by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                elapsedSec = (now - startNanos) / 16_000_000L
            }
        }
    }
    val timeSec = elapsedSec * 0.016f

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val dotColor = SamitiSaffron.copy(alpha = 0.35f)
        particles.forEach { p ->
            val rawY = (p.yOffset - timeSec * p.speedFrac) % 1f
            val yFrac = if (rawY < 0f) rawY + 1f else rawY
            drawCircle(
                color = dotColor,
                radius = p.radiusDp * density,
                center = Offset(x = p.xFrac * w, y = yFrac * h)
            )
        }
    }
}

/**
 * Circular logo with "ॐ" fallback matching .logo in the HTML.
 */
@Composable
fun SamitiLogoCircle(
    imageUrl: String,
    contentDescription: String,
    size: Dp,
    fallbackFontSize: TextUnit,
    borderWidth: Dp = 3.dp,
    borderColor: Color = SamitiGold,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, borderColor, CircleShape)
                else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "ॐ",
            style = TextStyle(
                fontFamily = YatraOneFontFamily,
                fontSize = fallbackFontSize,
                color = SamitiSaffron
            )
        )
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageUrl)
                .memoryCacheKey(imageUrl)
                .diskCacheKey(imageUrl)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .crossfade(true)
                .build(),
            imageLoader = SanatanamNetworkClient.imageLoader(context),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
            loading = { },
            error = { }
        )
    }
}

/**
 * Curved hero banner reproducing clip-path: ellipse(135% 100% at 50% 0),
 * rotating 24-petal mandala, 16:9 cover image, rotating conic ring logo, title & CTAs.
 */
@Composable
fun SamitiHeroSection(
    onProfileClick: () -> Unit,
    onWebsiteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val infiniteTransition = rememberInfiniteTransition(label = "samiti_hero_motion")
    val mandalaAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 60_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mandala_spin"
    )
    val ringAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_spin"
    )

    val heroCurveShape = remember {
        GenericShape { size, _ ->
            val w = size.width
            val h = size.height
            val shoulderY = h * 0.86f
            moveTo(0f, 0f)
            lineTo(w, 0f)
            lineTo(w, shoulderY)
            quadraticTo(w * 0.5f, h * 1.12f, 0f, shoulderY)
            close()
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(heroCurveShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(SamitiHeroStart, SamitiHeroMid, SamitiHeroEnd)
                )
            )
            .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = 56.dp)
            .testTag("samiti_hero_section")
    ) {
        // Rotating 24-petal Mandala SVG equivalent
        Canvas(
            modifier = Modifier
                .size(410.dp)
                .align(Alignment.TopCenter)
                .offset(y = (-95).dp)
                .alpha(0.22f)
                .rotate(mandalaAngle)
        ) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val scale = size.minDimension / 200f
            val stroke = Stroke(width = 0.9f * scale)
            drawCircle(color = Color.White, radius = 96f * scale, center = c, style = stroke)
            drawCircle(color = Color.White, radius = 70f * scale, center = c, style = stroke)
            drawCircle(color = Color.White, radius = 45f * scale, center = c, style = stroke)
            val petalPath = Path().apply {
                moveTo(c.x, c.y - 45f * scale)
                quadraticTo(c.x + 14f * scale, c.y - 70f * scale, c.x, c.y - 96f * scale)
                quadraticTo(c.x - 14f * scale, c.y - 70f * scale, c.x, c.y - 45f * scale)
                close()
            }
            for (i in 0 until 24) {
                rotate(degrees = i * 15f, pivot = c) {
                    drawPath(path = petalPath, color = Color.White, style = stroke)
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 16:9 Cover Photo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
                    .border(2.dp, Color.White, RoundedCornerShape(18.dp))
                    .background(SamitiHeroEnd.copy(alpha = 0.35f))
            ) {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(SamitiConstants.COVER_IMAGE_URL)
                        .memoryCacheKey(SamitiConstants.COVER_IMAGE_URL)
                        .diskCacheKey(SamitiConstants.COVER_IMAGE_URL)
                        .memoryCachePolicy(CachePolicy.ENABLED)
                        .diskCachePolicy(CachePolicy.ENABLED)
                        .crossfade(true)
                        .build(),
                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                    contentDescription = "सनातन सेवा समिति कवर",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    loading = { },
                    error = { }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 154dp Conic Rotating Ring + Main Logo
            Box(
                modifier = Modifier.size(154.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .rotate(ringAngle)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                colors = listOf(
                                    Color.White,
                                    SamitiGold,
                                    Color.Transparent,
                                    Color.White,
                                    Color.Transparent,
                                    Color.White
                                )
                            )
                        )
                )
                SamitiLogoCircle(
                    imageUrl = SamitiConstants.MAIN_LOGO_URL,
                    contentDescription = "सनातन सेवा समिति",
                    size = 142.dp,
                    fallbackFontSize = 62.sp,
                    borderWidth = 0.dp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "सनातन सेवा समिति",
                style = TextStyle(
                    fontFamily = YatraOneFontFamily,
                    fontSize = 33.sp,
                    lineHeight = 42.sp,
                    color = Color.White
                ),
                textAlign = TextAlign.Center
            )
            Text(
                text = "Sanatan Seva Samiti",
                style = TextStyle(
                    fontFamily = MuktaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = Color.White.copy(alpha = 0.95f)
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "⚜️ धर्मो रक्षति रक्षितः ⚜️",
                style = TextStyle(
                    fontFamily = MuktaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = SamitiSenaSubGold
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onProfileClick,
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = SamitiDeepOrange
                    ),
                    border = BorderStroke(1.5.dp, Color.White),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("samiti_hero_profile_btn")
                ) {
                    Text(
                        text = "प्रोफाइल देखें",
                        style = TextStyle(
                            fontFamily = MuktaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = SamitiDeepOrange
                        )
                    )
                }

                OutlinedButton(
                    onClick = onWebsiteClick,
                    shape = RoundedCornerShape(30.dp),
                    border = BorderStroke(1.5.dp, Color.White),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("samiti_hero_website_btn")
                ) {
                    Text(
                        text = "वेबसाइट खोलें",
                        style = TextStyle(
                            fontFamily = MuktaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = Color.White
                        )
                    )
                }
            }
        }
    }
}

/**
 * Centered section heading + sacred Om pulse divider line.
 */
@Composable
fun SamitiSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = title,
            style = TextStyle(
                fontFamily = YatraOneFontFamily,
                fontSize = 26.sp,
                lineHeight = 34.sp,
                color = SamitiDeepOrange
            ),
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .size(width = 150.dp, height = 14.dp)
        ) {
            val sx = size.width / 150f
            val sy = size.height / 14f
            val path = Path().apply {
                moveTo(0f, 7f * sy)
                lineTo(55f * sx, 7f * sy)
                lineTo(65f * sx, 1f * sy)
                lineTo(75f * sx, 13f * sy)
                lineTo(85f * sx, 1f * sy)
                lineTo(95f * sx, 7f * sy)
                lineTo(150f * sx, 7f * sy)
            }
            drawPath(
                path = path,
                color = SamitiSaffron,
                style = Stroke(width = 1.6f * density, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

/**
 * Temple-arch tile (Seva) OR dark-crimson gold-trimmed shield tile (Sena) with tactile press feedback.
 */
@Composable
fun SamitiOrgTile(
    org: SamitiOrgItem,
    isSena: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.7f),
        label = "samiti_tile_scale"
    )
    val tiltX by animateFloatAsState(
        targetValue = if (isPressed) 4f else 0f,
        animationSpec = spring(stiffness = 500f, dampingRatio = 0.7f),
        label = "samiti_tile_tilt"
    )

    val tileShape = if (isSena) {
        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 64.dp, bottomEnd = 64.dp)
    } else {
        RoundedCornerShape(topStart = 84.dp, topEnd = 84.dp, bottomStart = 18.dp, bottomEnd = 18.dp)
    }
    val bgBrush = if (isSena) {
        Brush.linearGradient(colors = listOf(SamitiSenaStart, SamitiSenaEnd))
    } else {
        Brush.verticalGradient(colors = listOf(SamitiTileCreamTop, SamitiTileCreamBottom))
    }
    val borderColor = if (isSena) SamitiGold else SamitiTileBorder

    Surface(
        shape = tileShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationX = tiltX
                cameraDistance = 12f * density
            }
            .shadow(
                elevation = 8.dp,
                shape = tileShape,
                ambientColor = SamitiDeepOrange.copy(alpha = 0.45f),
                spotColor = SamitiDeepOrange.copy(alpha = 0.45f)
            )
            .clip(tileShape)
            .background(bgBrush)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = if (isSena) SamitiGold else SamitiSaffron),
                onClick = onClick
            )
            .testTag("samiti_tile_${org.username}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            SamitiLogoCircle(
                imageUrl = org.logoUrl,
                contentDescription = org.name,
                size = 82.dp,
                fallbackFontSize = 30.sp,
                borderWidth = 3.dp,
                borderColor = SamitiGold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 46.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = org.name,
                    style = TextStyle(
                        fontFamily = YatraOneFontFamily,
                        fontSize = 15.5.sp,
                        lineHeight = 21.sp,
                        color = if (isSena) Color.White else SamitiInk
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "संगम प्रोफाइल देखें",
                style = TextStyle(
                    fontFamily = MuktaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (isSena) SamitiSenaSubGold else SamitiDeepOrange
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Guruji reverence arch card.
 */
@Composable
fun SamitiGuruCard(modifier: Modifier = Modifier) {
    val cardShape = RoundedCornerShape(topStart = 180.dp, topEnd = 180.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    val portraitShape = RoundedCornerShape(topStart = 110.dp, topEnd = 110.dp, bottomStart = 14.dp, bottomEnd = 14.dp)

    Surface(
        shape = cardShape,
        color = Color.White,
        border = BorderStroke(2.dp, SamitiGold),
        shadowElevation = 10.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("samiti_guru_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(width = 210.dp, height = 240.dp)
                    .clip(portraitShape)
                    .background(Brush.verticalGradient(colors = listOf(SamitiGuruGradTop, SamitiGuruGradBottom)))
                    .border(4.dp, SamitiSaffron, portraitShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🙏",
                    fontSize = 72.sp
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "अनंत श्री पूज्य जगद्गुरु सच्चिदानंदाचार्य आनंद पीठाधीश्वर परम पूज्य सद्गुरुदेव स्वामी सच्चिदानंद जी महाराज",
                style = TextStyle(
                    fontFamily = YatraOneFontFamily,
                    fontSize = 19.sp,
                    lineHeight = 27.sp,
                    color = SamitiDeepOrange
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "महाराज श्री का वास्तविक फोटो उपलब्ध होने पर यहाँ सीधे उसका लिंक जोड़ा जा सकता है।",
                style = TextStyle(
                    fontFamily = MuktaFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = SamitiInk.copy(alpha = 0.8f)
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}
