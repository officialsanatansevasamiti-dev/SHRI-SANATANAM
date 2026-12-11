package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import com.example.data.SanatanamNetworkClient
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.BhagwaBright
import com.example.ui.theme.BhagwaDeep
import com.example.ui.theme.GoldSheen
import com.example.ui.theme.PureIvory
import com.example.ui.theme.RoyalCanvasCenter
import com.example.ui.theme.RoyalCanvasEdge
import com.example.ui.theme.RoyalCanvasMid
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SacredCrimson
import com.example.ui.theme.SindoorAccentBorder
import com.example.ui.theme.SindoorDeep
import com.example.ui.theme.SindoorVermilion
import com.example.ui.theme.SubtleGoldFrame
import com.example.ui.theme.SunGold
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Luminous Light Royal Sindoori-Bhagwa-Gold canvas with rotating divine rays,
 * subtle sacred lotus mandala geometry, and an ornate double-border temple frame.
 */
@Composable
fun LightRoyalBackground(
    modifier: Modifier = Modifier,
    raysCenterYFraction: Float = 0.40f,
    raysRotationDurationMs: Int = 34_000,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "light_royal_bg")
    val raysRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = raysRotationDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rays_rotation"
    )
    val mandalaRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 56_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mandala_rotation"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RoyalCanvasCenter)
            .drawBehind {
                val center = Offset(size.width / 2f, size.height * raysCenterYFraction)
                val maxRadius = hypot(size.width.toDouble(), size.height.toDouble()).toFloat()

                // Luminous Warm Ivory -> Golden Cream -> Saffron Mist Radial Gradient
                drawRect(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to RoyalCanvasCenter,
                            0.52f to RoyalCanvasMid,
                            1.0f to RoyalCanvasEdge
                        ),
                        center = center,
                        radius = maxRadius * 0.78f
                    )
                )

                // Soft auspicious top Sindoori-Bhagwa ambient glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BhagwaBright.copy(alpha = 0.14f),
                            SindoorVermilion.copy(alpha = 0.05f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.width * 0.85f
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = size.width * 0.85f
                )

                // Rotating golden-saffron divine sunburst rays
                val rayCount = 18
                val stepAngle = 360f / rayCount
                val rayOuterRadius = 340.dp.toPx()
                rotate(degrees = raysRotation, pivot = center) {
                    for (i in 0 until rayCount) {
                        val startDeg = i * stepAngle
                        val endDeg = startDeg + 9.5f
                        val startRad = Math.toRadians(startDeg.toDouble())
                        val endRad = Math.toRadians(endDeg.toDouble())

                        val rayPath = Path().apply {
                            moveTo(center.x, center.y)
                            lineTo(
                                center.x + (rayOuterRadius * cos(startRad)).toFloat(),
                                center.y + (rayOuterRadius * sin(startRad)).toFloat()
                            )
                            lineTo(
                                center.x + (rayOuterRadius * cos(endRad)).toFloat(),
                                center.y + (rayOuterRadius * sin(endRad)).toFloat()
                            )
                            close()
                        }

                        drawPath(
                            path = rayPath,
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0.0f to SunGold.copy(alpha = 0.16f),
                                    0.25f to BhagwaBright.copy(alpha = 0.10f),
                                    0.72f to Color.Transparent,
                                    1.0f to Color.Transparent
                                ),
                                center = center,
                                radius = rayOuterRadius
                            )
                        )
                    }
                }

                // Counter-rotating sacred 12-petal temple mandala halo
                val mandalaRadius = 152.dp.toPx()
                rotate(degrees = mandalaRotation, pivot = center) {
                    drawCircle(
                        color = RoyalGold.copy(alpha = 0.16f),
                        radius = mandalaRadius,
                        center = center,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = SindoorVermilion.copy(alpha = 0.10f),
                        radius = mandalaRadius * 0.82f,
                        center = center,
                        style = Stroke(
                            width = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(6.dp.toPx(), 6.dp.toPx()),
                                0f
                            )
                        )
                    )
                    val petalCount = 12
                    val petalStep = 360f / petalCount
                    for (p in 0 until petalCount) {
                        val angleRad = Math.toRadians((p * petalStep).toDouble())
                        val tip = Offset(
                            center.x + (mandalaRadius * 1.10f * cos(angleRad)).toFloat(),
                            center.y + (mandalaRadius * 1.10f * sin(angleRad)).toFloat()
                        )
                        val base = Offset(
                            center.x + (mandalaRadius * 0.82f * cos(angleRad)).toFloat(),
                            center.y + (mandalaRadius * 0.82f * sin(angleRad)).toFloat()
                        )
                        drawLine(
                            color = BhagwaDeep.copy(alpha = 0.14f),
                            start = base,
                            end = tip,
                            strokeWidth = 1.2.dp.toPx()
                        )
                        drawCircle(
                            color = RoyalGold.copy(alpha = 0.22f),
                            radius = 2.6.dp.toPx(),
                            center = tip
                        )
                    }
                }
            }
    ) {
        content()

        // Ornate double temple border frame (Sindoori-Bhagwa-Gold)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            val outerCorner = 24.dp.toPx()
            val innerInset = 5.dp.toPx()
            val innerCorner = 20.dp.toPx()

            val frameBrush = Brush.linearGradient(
                colors = listOf(
                    RoyalGold.copy(alpha = 0.72f),
                    BhagwaDeep.copy(alpha = 0.55f),
                    SindoorVermilion.copy(alpha = 0.55f),
                    RoyalGold.copy(alpha = 0.72f)
                )
            )

            drawRoundRect(
                brush = frameBrush,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(outerCorner, outerCorner),
                style = Stroke(width = 1.5.dp.toPx())
            )

            drawRoundRect(
                color = SubtleGoldFrame,
                topLeft = Offset(innerInset, innerInset),
                size = Size(
                    width = (size.width - innerInset * 2f).coerceAtLeast(0f),
                    height = (size.height - innerInset * 2f).coerceAtLeast(0f)
                ),
                cornerRadius = CornerRadius(innerCorner, innerCorner),
                style = Stroke(width = 0.9.dp.toPx())
            )

            // Corner auspicious dots
            val cornerOffset = 14.dp.toPx()
            val corners = listOf(
                Offset(cornerOffset, cornerOffset),
                Offset(size.width - cornerOffset, cornerOffset),
                Offset(cornerOffset, size.height - cornerOffset),
                Offset(size.width - cornerOffset, size.height - cornerOffset)
            )
            corners.forEach { pt ->
                drawCircle(
                    color = SindoorVermilion.copy(alpha = 0.45f),
                    radius = 2.5.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}

/**
 * Splash VIP Circular Emblem on Light Royal theme:
 * Rotating Sindoori-Gold dashed chakra ring, pulsing warm saffron halo,
 * 144dp Gold-Bhagwa-Sindoor medallion rim, pure ivory backdrop with remote logo & gloss sweep.
 */
@Composable
fun VipSplashEmblem(
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "splash_vip_emblem")

    val orbitRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_rotation"
    )

    val haloScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_scale"
    )

    val haloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo_alpha"
    )

    val shineProgress by infiniteTransition.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, delayMillis = 500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "gloss_sweep"
    )

    Box(
        modifier = modifier.size(186.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension / 2f

            // Rotating dashed Sindoori-Gold chakra ring
            rotate(degrees = orbitRotation, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            SindoorVermilion.copy(alpha = 0.72f),
                            RoyalGold.copy(alpha = 0.85f),
                            BhagwaDeep.copy(alpha = 0.72f),
                            RoyalGold.copy(alpha = 0.85f),
                            SindoorVermilion.copy(alpha = 0.72f)
                        ),
                        center = center
                    ),
                    radius = outerRadius - 2.dp.toPx(),
                    style = Stroke(
                        width = 1.8.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(
                            intervals = floatArrayOf(11.dp.toPx(), 6.dp.toPx()),
                            phase = 0f
                        )
                    )
                )
            }

            // Pulsing auspicious inner saffron-gold halo
            val haloRadius = (outerRadius - 11.dp.toPx()) * haloScale
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to SunGold.copy(alpha = 0.34f * haloAlpha),
                        0.72f to BhagwaBright.copy(alpha = 0.14f * haloAlpha),
                        1.0f to Color.Transparent
                    ),
                    center = center,
                    radius = haloRadius
                ),
                center = center,
                radius = haloRadius
            )
            drawCircle(
                color = BhagwaDeep.copy(alpha = 0.42f * haloAlpha),
                radius = haloRadius,
                style = Stroke(width = 1.1.dp.toPx())
            )
        }

        // Circular metallic Gold-Bhagwa-Sindoor medallion
        Box(
            modifier = Modifier
                .size(144.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = CircleShape,
                    ambientColor = BhagwaDeep,
                    spotColor = SindoorVermilion
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to GoldSheen,
                            0.35f to RoyalGold,
                            0.72f to BhagwaDeep,
                            1.0f to SindoorVermilion
                        )
                    )
                )
                .padding(4.5.dp)
                .clip(CircleShape)
                .background(PureIvory)
                .drawWithContent {
                    drawContent()
                    val w = size.width
                    val h = size.height
                    val leftX = w * shineProgress
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.58f),
                                GoldSheen.copy(alpha = 0.35f),
                                Color.Transparent
                            ),
                            start = Offset(leftX, 0f),
                            end = Offset(leftX + w * 0.65f, h)
                        ),
                        blendMode = BlendMode.SrcAtop
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            RemoteCircleImage(
                url = imageUrl,
                contentDescription = contentDescription,
                fallbackRes = com.example.R.drawable.shri_sanatanam_logo,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

/**
 * Ornate circular frame for Welcome Steps 1..4 (logo, Maiya, Guru, Samiti).
 */
@Composable
fun VipCircleImageFrame(
    imageUrl: String,
    contentDescription: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(size + 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = this.size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SunGold.copy(alpha = 0.32f),
                        BhagwaBright.copy(alpha = 0.12f),
                        Color.Transparent
                    )
                ),
                radius = radius
            )
            drawCircle(
                color = SindoorAccentBorder,
                radius = radius - 2.dp.toPx(),
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(5.dp.toPx(), 5.dp.toPx()),
                        0f
                    )
                )
            )
        }

        Box(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    ambientColor = BhagwaDeep,
                    spotColor = SindoorVermilion
                )
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to GoldSheen,
                            0.35f to RoyalGold,
                            0.72f to BhagwaDeep,
                            1.0f to SindoorVermilion
                        )
                    )
                )
                .padding(4.dp)
                .clip(CircleShape)
                .background(PureIvory),
            contentAlignment = Alignment.Center
        ) {
            RemoteCircleImage(
                url = imageUrl,
                contentDescription = contentDescription,
                fallbackRes = if (imageUrl.contains("shri-sanatanam-logo")) com.example.R.drawable.shri_sanatanam_logo else null,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun RemoteCircleImage(
    url: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackRes: Int? = null
) {
    val context = LocalContext.current
    if (url.isBlank() && fallbackRes != null) {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier
        )
        return
    }
    SubcomposeAsyncImage(
        model = ImageRequest.Builder(context)
            .data(url)
            .memoryCacheKey(url)
            .diskCacheKey(url)
            .memoryCachePolicy(coil.request.CachePolicy.ENABLED)
            .diskCachePolicy(coil.request.CachePolicy.ENABLED)
            .crossfade(false)
            .build(),
        imageLoader = SanatanamNetworkClient.imageLoader(context),
        contentDescription = contentDescription,
        contentScale = ContentScale.Crop,
        modifier = modifier,
        loading = {
            if (fallbackRes != null) {
                Image(
                    painter = painterResource(id = fallbackRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PureIvory)
                )
            }
        },
        error = {
            if (fallbackRes != null) {
                Image(
                    painter = painterResource(id = fallbackRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PureIvory)
                )
            }
        }
    )
}

/**
 * Radiant Sindoori-Bhagwa-Gold animated shimmer title for light royal backgrounds.
 */
@Composable
fun SindooriGoldShimmerTitle(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sindoori_shimmer")
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -320f,
        targetValue = 980f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val shimmerBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.15f to SacredCrimson,
            0.38f to SindoorVermilion,
            0.50f to BhagwaDeep,
            0.58f to SunGold,
            0.70f to SindoorVermilion,
            0.90f to SacredCrimson
        ),
        start = Offset(shimmerOffset - 220f, 0f),
        end = Offset(shimmerOffset + 220f, 120f)
    )

    Text(
        text = text,
        style = style.copy(brush = shimmerBrush),
        textAlign = textAlign,
        modifier = modifier
    )
}

/**
 * Rich static Sindoori-Crimson-Gold gradient heading.
 */
@Composable
fun SindooriRoyalHeading(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center
) {
    val brush = Brush.horizontalGradient(
        colors = listOf(SacredCrimson, SindoorDeep, BhagwaDeep, SindoorDeep, SacredCrimson)
    )
    Text(
        text = text,
        style = style.copy(brush = brush),
        textAlign = textAlign,
        modifier = modifier
    )
}

/**
 * Ornate Sindoori & Gold diamond divider.
 */
@Composable
fun RoyalDiamondDivider(
    modifier: Modifier = Modifier,
    width: Dp = 210.dp
) {
    Row(
        modifier = modifier.width(width),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.4.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, RoyalGold, SindoorVermilion)
                    )
                )
        )
        Canvas(
            modifier = Modifier
                .padding(horizontal = 10.dp)
                .size(11.dp)
        ) {
            val halfW = size.width / 2f
            val halfH = size.height / 2f
            val diamond = Path().apply {
                moveTo(halfW, 0f)
                lineTo(size.width, halfH)
                lineTo(halfW, size.height)
                lineTo(0f, halfH)
                close()
            }
            drawPath(
                path = diamond,
                brush = Brush.linearGradient(
                    colors = listOf(SindoorVermilion, BhagwaDeep, SunGold)
                )
            )
            drawPath(
                path = diamond,
                color = AntiqueGold,
                style = Stroke(width = 0.8.dp.toPx())
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.4.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(SindoorVermilion, RoyalGold, Color.Transparent)
                    )
                )
        )
    }
}

/**
 * Bottom 3 pulsing auspicious dots: Sindoor Vermilion, Bhagwa Saffron, Royal Gold.
 */
@Composable
fun TriColorPulseDots(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "tricolor_dots")

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val dotColors = listOf(SindoorVermilion, BhagwaDeep, RoyalGold)
        dotColors.forEachIndexed { index, color ->
            val progress by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 720,
                        delayMillis = index * 160,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "tricolor_dot_$index"
            )
            val scale = 0.6f + progress * 0.65f
            val alpha = 0.45f + progress * 0.55f
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}
