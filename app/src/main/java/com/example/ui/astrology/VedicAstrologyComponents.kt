package com.example.ui.astrology

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.data.AstroSlideshow
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Ambient glowing drifting sparkles matching #spark canvas in /astrology/index.php
 */
@Composable
internal fun AstroAmbientSparkles(modifier: Modifier = Modifier) {
    val particles = remember {
        val rng = Random(108)
        List(30) {
            Triple(
                Offset(rng.nextFloat(), rng.nextFloat()),
                0.8f + rng.nextFloat() * 2.2f,
                rng.nextFloat() * 6.283f
            )
        }
    }
    val inf = rememberInfiniteTransition(label = "astro_spark")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "spark_phase"
    )
    Canvas(modifier = modifier) {
        particles.forEachIndexed { idx, (pos, r, offset) ->
            val speed = 1f + (idx % 3) * 0.4f
            val a = 0.10f + 0.38f * abs(sin(phase * speed + offset))
            val cx = pos.x * size.width
            val cy = pos.y * size.height
            val rad = r * 11f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AstroOrange.copy(alpha = a), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rad
                ),
                radius = rad,
                center = Offset(cx, cy)
            )
        }
    }
}

/**
 * Section Heading (.sh) with small tracked uppercase eyebrow + serif display title with gradient highlight.
 */
@Composable
internal fun AstroSectionHeading(
    eyebrow: String,
    titleStart: String,
    titleGradient: String,
    centered: Boolean = false
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    ) {
        Text(
            text = eyebrow.uppercase(),
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                letterSpacing = 2.4.sp,
                color = AstroSindoor
            ),
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )
        Spacer(modifier = Modifier.height(2.dp))
        val titleText = buildAnnotatedString {
            withStyle(SpanStyle(color = AstroInk)) {
                append(titleStart)
            }
            withStyle(SpanStyle(brush = AstroBrandGrad, fontStyle = FontStyle.Italic)) {
                append(titleGradient)
            }
        }
        Text(
            text = titleText,
            style = TextStyle(
                fontFamily = TiroDevanagariFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 27.sp,
                lineHeight = 32.sp
            ),
            textAlign = if (centered) TextAlign.Center else TextAlign.Start
        )
    }
}

/**
 * Exact server-rendered top slideshow banner ([slideshow id="2"] from render_slideshow.php).
 * Auto-plays, supports swipe, ‹/› nav arrows, gold border, and clickable slide links.
 */
@Composable
internal fun AstroTopSlideshowBanner(
    slideshow: AstroSlideshow,
    onSlideClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val slides = slideshow.slides
    if (slides.isEmpty()) return

    val pagerState = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()

    LaunchedEffect(slides.size, slideshow.autoplayMs) {
        if (slides.size > 1) {
            while (true) {
                delay(slideshow.autoplayMs)
                if (!pagerState.isScrollInProgress) {
                    val next = (pagerState.currentPage + 1) % slides.size
                    pagerState.animateScrollToPage(next)
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(14.dp, RoundedCornerShape(28.dp), ambientColor = AstroSindoor.copy(alpha = 0.35f))
            .clip(RoundedCornerShape(28.dp))
            .border(1.5.dp, AstroGold, RoundedCornerShape(28.dp))
            .background(AstroCream)
            .testTag("astro_top_slideshow")
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(slideshow.aspectRatio)
        ) { page ->
            val slide = slides[page]
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(slide.imageUrl)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(true)
                    .build(),
                imageLoader = SanatanamNetworkClient.imageLoader(context),
                contentDescription = slide.caption.ifBlank { "Sanatanam Astrology Banner" },
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(enabled = slide.linkUrl.isNotBlank()) { onSlideClick(slide.linkUrl) }
            )
        }

        if (slides.size > 1) {
            // Left arrow (.ss-prev)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 4.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        scope.launch {
                            val prev = (pagerState.currentPage - 1 + slides.size) % slides.size
                            pagerState.animateScrollToPage(prev)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(AstroBrandGrad)
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("‹", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Right arrow (.ss-next)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 4.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        scope.launch {
                            val next = (pagerState.currentPage + 1) % slides.size
                            pagerState.animateScrollToPage(next)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(AstroBrandGrad)
                        .border(2.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("›", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
            }

            // Bottom pill dots (.ss-dots)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x73231410))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                slides.forEachIndexed { idx, _ ->
                    val active = pagerState.currentPage == idx
                    val dotW by animateDpAsState(if (active) 20.dp else 8.dp, label = "ss_dot")
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(dotW)
                            .clip(RoundedCornerShape(50))
                            .background(if (active) Color(0xFFFFB02E) else Color.White.copy(alpha = 0.55f))
                    )
                }
            }
        }
    }
}

/**
 * Exact Spinning Vedic Zodiac Wheel with 12 Hindi Rashi names (मेष..मीन) and glowing sun ॐ center.
 */
@Composable
internal fun AstroZodiacWheel(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "zodiac_wheel")
    val outerAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(70000, easing = LinearEasing)),
        label = "wheel_rot"
    )
    val innerAngle by inf.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(40000, easing = LinearEasing)),
        label = "wheel_rot2"
    )
    val rashiPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AstroDeep.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f
            val rDash = maxR * 0.97f
            val rOuter = maxR * 0.80f
            val rInner = maxR * 0.52f
            val rText = maxR * 0.645f
            val rSun = maxR * 0.23f

            rashiPaint.textSize = maxR * 0.088f

            // Outer rotating ring + 12 Hindi rashis
            rotate(degrees = outerAngle, pivot = c) {
                drawCircle(
                    color = AstroOrange.copy(alpha = 0.72f),
                    radius = rDash,
                    center = c,
                    style = Stroke(
                        width = 1.6f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 12f))
                    )
                )
                drawCircle(color = Color(0x14FFB02E), radius = rOuter, center = c)
                drawCircle(
                    brush = Brush.linearGradient(listOf(Color(0xFFFFB02E), AstroSindoor)),
                    radius = rOuter,
                    center = c,
                    style = Stroke(width = 2.4f)
                )
                drawCircle(
                    color = AstroGold,
                    radius = rInner,
                    center = c,
                    style = Stroke(width = 1.8f)
                )

                VedicAstrologyContent.HINDI_RASHIS.forEachIndexed { idx, rashiName ->
                    val divDeg = idx * 30f - 15f
                    rotate(degrees = divDeg, pivot = c) {
                        drawLine(
                            color = AstroGold,
                            start = Offset(c.x, c.y - rInner),
                            end = Offset(c.x, c.y - rOuter),
                            strokeWidth = 1.4f
                        )
                    }
                    rotate(degrees = idx * 30f, pivot = c) {
                        drawContext.canvas.nativeCanvas.drawText(
                            rashiName,
                            c.x,
                            c.y - rText + (rashiPaint.textSize * 0.34f),
                            rashiPaint
                        )
                    }
                }
            }

            // Counter-rotating inner star-diamond (.rot2)
            rotate(degrees = innerAngle, pivot = c) {
                val tip = maxR * 0.46f
                val mid = maxR * 0.095f
                val star = Path().apply {
                    moveTo(c.x, c.y - tip); lineTo(c.x + mid, c.y); lineTo(c.x, c.y + tip); lineTo(c.x - mid, c.y); close()
                    moveTo(c.x - tip, c.y); lineTo(c.x, c.y + mid); lineTo(c.x + tip, c.y); lineTo(c.x, c.y - mid); close()
                }
                drawPath(star, color = AstroSindoor.copy(alpha = 0.6f), style = Stroke(width = 1.5f))
            }

            // Central golden sun disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF1B8), Color(0xFFFFB02E), AstroOrange),
                    center = c,
                    radius = rSun
                ),
                radius = rSun,
                center = c
            )
        }
        Text(
            text = "ॐ",
            style = TextStyle(
                fontFamily = TiroDevanagariFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                color = Color.White
            )
        )
    }
}

/**
 * Exact Today's Sanatan Panchang card (.pc) with spinning dashed ring and calendar watermark.
 */
@Composable
internal fun AstroPanchangBannerCard(
    isHi: Boolean,
    todayFormatted: String,
    onClick: () -> Unit
) {
    val inf = rememberInfiniteTransition(label = "panchang_ring")
    val ringRot by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(40000, easing = LinearEasing)),
        label = "pc_ring"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(30.dp), ambientColor = AstroSindoor.copy(alpha = 0.45f))
            .clip(RoundedCornerShape(30.dp))
            .background(AstroBrandGrad)
            .clickable(onClick = onClick)
            .testTag("astro_panchang_card")
    ) {
        // Spinning dashed white circle ornament top-right
        Canvas(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-60).dp)
                .size(210.dp)
                .rotate(ringRot)
        ) {
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = size.minDimension / 2f - 4f,
                style = Stroke(
                    width = 2.4f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                )
            )
            drawCircle(
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)),
                radius = size.minDimension * 0.34f
            )
        }

        // Calendar watermark bottom-right
        Icon(
            imageVector = Icons.Rounded.CalendarMonth,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.25f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 14.dp)
                .size(64.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp)
        ) {
            Text(
                text = if (isHi) "आज का" else "TODAY’S",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    letterSpacing = 2.4.sp,
                    color = Color.White.copy(alpha = 0.95f)
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isHi) "सनातन पंचांग" else "Sanatan Panchang",
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontSize = 32.sp,
                    lineHeight = 36.sp,
                    color = Color.White
                )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = todayFormatted,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.95f)
                )
            )
            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isHi) "पंचांग देखें" else "Open Panchang",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = AstroDeep
                        )
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = AstroDeep,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Exact 2 featured big action cards (.feat): dark ink "Create your Kundali" & gold-bordered white "Kundali Milan".
 */
@Composable
internal fun AstroFeaturedKundaliRow(
    isHi: Boolean,
    onCreateClick: () -> Unit,
    onMilanClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Dark Card (.fc.a)
        Surface(
            onClick = onCreateClick,
            shape = RoundedCornerShape(28.dp),
            color = AstroInk,
            shadowElevation = 6.dp,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 152.dp)
                .testTag("astro_featured_create")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = Icons.Rounded.GridView,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.11f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 20.dp, y = 20.dp)
                        .size(104.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(AstroBrandGrad),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = if (isHi) "कुंडली बनवाएँ" else "Create your Kundali",
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontSize = 22.sp,
                            lineHeight = 25.sp,
                            color = Color.White
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isHi) "सटीक वैदिक चार्ट" else "Accurate Vedic chart",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.8f)
                        )
                    )
                }
            }
        }

        // White Gold-Bordered Card (.fc.b)
        Surface(
            onClick = onMilanClick,
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            border = BorderStroke(1.5.dp, AstroGold),
            shadowElevation = 4.dp,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 152.dp)
                .testTag("astro_featured_milan")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = AstroOrange.copy(alpha = 0.12f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 20.dp, y = 20.dp)
                        .size(104.dp)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(AstroBrandGrad),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.FavoriteBorder, null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = if (isHi) "कुंडली मिलान" else "Kundali Milan",
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontSize = 22.sp,
                            lineHeight = 25.sp,
                            color = AstroInk
                        )
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (isHi) "विवाह हेतु मिलान" else "Match for marriage",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.5.sp,
                            color = AstroMute
                        )
                    )
                }
            }
        }
    }
}

/**
 * Exact 3-column service tile (.tile / .tile.alt) with outer dashed ring halo around gradient icon badge.
 */
@Composable
internal fun AstroDashedServiceGrid(
    items: List<AstroServiceDef>,
    isHi: Boolean,
    onItemClick: (AstroServiceDef) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        items.chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                rowItems.forEach { def ->
                    Surface(
                        onClick = { onItemClick(def) },
                        shape = RoundedCornerShape(24.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, AstroGold.copy(alpha = 0.34f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 112.dp)
                            .testTag("astro_tile_${def.key}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.size(62.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawRoundRect(
                                        color = AstroSindoor.copy(alpha = 0.35f),
                                        cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                                        style = Stroke(
                                            width = 1.6f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                                        )
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .shadow(6.dp, RoundedCornerShape(17.dp), ambientColor = AstroSindoor.copy(alpha = 0.45f))
                                        .clip(RoundedCornerShape(17.dp))
                                        .background(if (def.isAltGold) AstroGoldTileGrad else AstroBrandGrad),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = def.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(25.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isHi) def.titleHi else def.titleEn,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.2.sp,
                                    lineHeight = 14.5.sp,
                                    color = AstroInk
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Exact Consult row card (.cr).
 */
@Composable
internal fun AstroConsultRowCard(
    def: AstroServiceDef,
    isHi: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AstroGold.copy(alpha = 0.35f)),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("astro_consult_${def.key}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .shadow(6.dp, RoundedCornerShape(18.dp), ambientColor = AstroSindoor.copy(alpha = 0.45f))
                    .clip(RoundedCornerShape(18.dp))
                    .background(AstroBrandGrad),
                contentAlignment = Alignment.Center
            ) {
                Icon(def.icon, null, tint = Color.White, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isHi) def.titleHi else def.titleEn,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        lineHeight = 18.sp,
                        color = AstroInk
                    )
                )
                Text(
                    text = if (isHi) def.subtitleHi else def.subtitleEn,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 12.sp,
                        color = AstroMute
                    )
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = AstroOrange,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/**
 * Exact Our Jyotish Parampara card (.pp) with inner dashed border and giant faded ॐ watermark.
 */
@Composable
internal fun AstroParamparaCard(
    isHi: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(34.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, AstroGold),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("astro_parampara_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Inner dashed border
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .padding(8.dp)
            ) {
                drawRoundRect(
                    color = AstroSindoor.copy(alpha = 0.35f),
                    cornerRadius = CornerRadius(26.dp.toPx(), 26.dp.toPx()),
                    style = Stroke(
                        width = 1.6f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                    )
                )
            }
            // Giant faded ॐ watermark
            Text(
                text = "ॐ",
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontSize = 160.sp,
                    color = AstroSaffron.copy(alpha = 0.12f)
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 12.dp, y = (-26).dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.HistoryEdu, null, tint = AstroSindoor, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isHi) "हमारी परंपरा" else "OUR LINEAGE",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            letterSpacing = 2.sp,
                            color = AstroSindoor
                        )
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                val heading = buildAnnotatedString {
                    withStyle(SpanStyle(color = AstroInk)) {
                        append(if (isHi) "हमारी " else "Our ")
                    }
                    withStyle(SpanStyle(brush = AstroBrandGrad, fontStyle = FontStyle.Italic)) {
                        append(if (isHi) "ज्योतिषीय परंपरा" else "Jyotish parampara")
                    }
                }
                Text(
                    text = heading,
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontSize = 31.sp,
                        lineHeight = 35.sp
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isHi) {
                        "कुल-परंपरा से जुड़ी वैदिक ज्योतिष और मार्गदर्शन की हमारी विरासत के बारे में जानिए — SANATANAM Astrology की जड़ें।"
                    } else {
                        "Discover our kul-parampara of Vedic astrology and guidance — the roots behind SANATANAM Astrology."
                    },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp,
                        color = AstroMute
                    )
                )
                Spacer(modifier = Modifier.height(18.dp))
                Surface(
                    onClick = onClick,
                    shape = RoundedCornerShape(17.dp),
                    color = Color.Transparent,
                    shadowElevation = 6.dp,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .background(AstroBrandGrad)
                            .padding(horizontal = 20.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (isHi) "परंपरा देखें" else "Explore our parampara",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp,
                                color = Color.White
                            )
                        )
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "SANATANAM ASTROLOGY",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.5.sp,
                        letterSpacing = 2.8.sp,
                        color = AstroGold
                    )
                )
            }
        }
    }
}

/**
 * Exact Big Astro Image Frame (.af) with blurred ambient glow, spinning outer ring,
 * rotating conic-gradient gold/orange border, 4 corner ornaments with sindoor dots,
 * shimmer sweep, and live image loading from https://shrisanatanam.com/media/astro.php.
 */
@Composable
internal fun AstroBigImageFrame(isHi: Boolean) {
    val context = LocalContext.current
    var hasError by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "astro_frame")
    val borderRot by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "conic_rot"
    )
    val ringRot by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(90000, easing = LinearEasing)),
        label = "outer_ring_rot"
    )
    val breathScale by inf.animateFloat(
        initialValue = 1f,
        targetValue = 1.012f,
        animationSpec = infiniteRepeatable(tween(3000), RepeatMode.Reverse),
        label = "breath"
    )
    val sweepX by inf.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing)),
        label = "shimmer_sweep"
    )

    Column(modifier = Modifier.fillMaxWidth()) {
        AstroSectionHeading(
            eyebrow = if (isHi) "सनातनम् ज्योतिष" else "Sanatanam Astrology",
            titleStart = if (isHi) "आपका भाग्य, " else "Your destiny, ",
            titleGradient = if (isHi) "प्रकाशित" else "illuminated",
            centered = true
        )
        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            // Ambient glow orbs & outer dashed circle ring
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .scale(1.18f)
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x66FFB02E), Color.Transparent),
                        center = Offset(size.width * 0.1f, size.height * 0.25f),
                        radius = size.minDimension * 0.55f
                    ),
                    radius = size.minDimension * 0.55f,
                    center = Offset(size.width * 0.1f, size.height * 0.25f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0x4AD62E1B), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.8f),
                        radius = size.minDimension * 0.55f
                    ),
                    radius = size.minDimension * 0.55f,
                    center = Offset(size.width * 0.9f, size.height * 0.8f)
                )
                rotate(degrees = ringRot) {
                    drawCircle(
                        color = AstroGold.copy(alpha = 0.65f),
                        radius = size.minDimension * 0.48f,
                        style = Stroke(width = 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 12f)))
                    )
                }
            }

            // Rotating conic-gradient border frame
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(breathScale)
                    .shadow(20.dp, RoundedCornerShape(36.dp), ambientColor = AstroSindoor.copy(alpha = 0.45f))
                    .clip(RoundedCornerShape(36.dp))
                    .padding(0.dp)
            ) {
                // Rotating sweep gradient background creating moving gold/orange border
                Canvas(modifier = Modifier.matchParentSize()) {
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    rotate(degrees = borderRot, pivot = Offset(cx, cy)) {
                        drawCircle(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFFFFB02E), AstroSindoor, AstroGold2,
                                    Color(0xFFFF7A12), AstroGold, Color(0xFFFFB02E)
                                ),
                                center = Offset(cx, cy)
                            ),
                            radius = maxOf(size.width, size.height) * 1.15f,
                            center = Offset(cx, cy)
                        )
                    }
                }

                // Inner warm cream mat (.af .in)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.5.dp)
                        .clip(RoundedCornerShape(33.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFFFFBF2), Color(0xFFFFE8C6)))
                        )
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    // 4 Corner Gold Ornaments (.cn c1..c4)
                    AstroCornerOrnament(Modifier.align(Alignment.TopStart), flipX = false, flipY = false)
                    AstroCornerOrnament(Modifier.align(Alignment.TopEnd), flipX = true, flipY = false)
                    AstroCornerOrnament(Modifier.align(Alignment.BottomStart), flipX = false, flipY = true)
                    AstroCornerOrnament(Modifier.align(Alignment.BottomEnd), flipX = true, flipY = true)

                    // Inner Image Box (.af .pic)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 200.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White)
                            .border(1.5.dp, AstroGold.copy(alpha = 0.6f), RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasError) {
                            Text(
                                text = "ॐ",
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontSize = 86.sp,
                                    color = AstroOrange
                                )
                            )
                        } else {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(VedicAstrologyContent.LINK_ASTRO_IMAGE)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .crossfade(true)
                                    .build(),
                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                onError = { hasError = true },
                                contentDescription = if (isHi) "सनातनम् ज्योतिष" else "Sanatanam Astrology",
                                contentScale = ContentScale.FillWidth,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 200.dp)
                            )
                        }

                        // Subtle diagonal shimmer sweep (.sw)
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val startX = size.width * sweepX
                            val bandW = size.width * 0.34f
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.32f), Color.Transparent),
                                    start = Offset(startX, 0f),
                                    end = Offset(startX + bandW, size.height * 0.3f)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AstroCornerOrnament(modifier: Modifier, flipX: Boolean, flipY: Boolean) {
    Canvas(modifier = modifier.size(34.dp).alpha(0.95f)) {
        val sx = if (flipX) -1f else 1f
        val sy = if (flipY) -1f else 1f
        val ox = if (flipX) size.width else 0f
        val oy = if (flipY) size.height else 0f
        fun pt(x: Float, y: Float) = Offset(ox + sx * (x / 40f) * size.width, oy + sy * (y / 40f) * size.height)

        val p = Path().apply {
            moveTo(pt(2f, 38f).x, pt(2f, 38f).y)
            lineTo(pt(2f, 14f).x, pt(2f, 14f).y)
            quadraticTo(pt(2f, 2f).x, pt(2f, 2f).y, pt(14f, 2f).x, pt(14f, 2f).y)
            lineTo(pt(38f, 2f).x, pt(38f, 2f).y)
        }
        drawPath(p, color = AstroGold, style = Stroke(width = 3.2f, cap = StrokeCap.Round))
        drawCircle(color = AstroOrange, radius = 4.2f, center = pt(14f, 14f))
    }
}

/**
 * Exact Full Drawer Menu (.dr) from /astrology/index.php
 */
@Composable
internal fun AstroFullDrawerSheet(
    isHi: Boolean,
    isLoggedIn: Boolean,
    userDisplayName: String,
    userHandle: String,
    userSubtitle: String,
    userPhotoUrl: String,
    onClose: () -> Unit,
    onItemClick: (AstroServiceDef) -> Unit,
    onBackToPortal: () -> Unit
) {
    val context = LocalContext.current
    var photoLoadFailed by remember(userPhotoUrl) { mutableStateOf(false) }

    ModalDrawerSheet(
        drawerContainerColor = AstroBg,
        drawerShape = RoundedCornerShape(topEnd = 34.dp, bottomEnd = 34.dp),
        modifier = Modifier.width(308.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Gradient Drawer Header (.dh) — shows logged-in user's real photo & name, NO Login/Register button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AstroBrandGrad)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Text(
                    text = "ॐ",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontSize = 148.sp,
                        color = Color.White.copy(alpha = 0.18f)
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 18.dp, y = (-42).dp)
                )

                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Icon(Icons.Rounded.Close, if (isHi) "बंद करें" else "Close", tint = Color.White)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 44.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .shadow(8.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(3.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                            .testTag("astro_drawer_avatar"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoggedIn && userPhotoUrl.isNotBlank() && !photoLoadFailed) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(userPhotoUrl)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .crossfade(true)
                                    .build(),
                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                error = painterResource(id = R.drawable.shri_sanatanam_logo),
                                onError = { photoLoadFailed = true },
                                contentDescription = userDisplayName.ifBlank { if (isHi) "उपयोगकर्ता फ़ोटो" else "User Photo" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = if (isHi) "साधक" else "Seeker",
                                tint = AstroOrange,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isLoggedIn && userDisplayName.isNotBlank()) {
                            userDisplayName
                        } else {
                            if (isHi) "नमस्ते, साधक" else "Namaste, Seeker"
                        },
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontSize = 25.sp,
                            lineHeight = 29.sp,
                            color = Color.White
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("astro_drawer_user_name")
                    )
                    if (isLoggedIn && userHandle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (userHandle.startsWith("@")) userHandle else "@$userHandle",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = Color(0xFFFFF1D0)
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isLoggedIn && userSubtitle.isNotBlank()) {
                            userSubtitle
                        } else {
                            if (isHi) "वैदिक एस्ट्रोलॉजी एंड गाइडेंस" else "Vedic Astrology & Guidance"
                        },
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.92f)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Scrollable exact 6 groups (.dl)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                VedicAstrologyContent.drawerGroups.forEach { group ->
                    Text(
                        text = (if (isHi) group.titleHi else group.titleEn).uppercase(),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp,
                            letterSpacing = 2.sp,
                            color = AstroSindoor
                        ),
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 14.dp, bottom = 6.dp)
                    )
                    group.items.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onItemClick(item) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(if (group.hot) AstroBrandGrad else Brush.linearGradient(listOf(AstroCream, AstroCream))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = if (group.hot) Color.White else AstroOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = if (isHi) item.titleHi else item.titleEn,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = AstroInk
                                ),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color(0xFFC9AE95),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
                    color = AstroGold.copy(alpha = 0.35f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onBackToPortal)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = AstroDeep, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (isHi) "श्री सनातनम् पर वापस" else "Back to Shri Sanatanam",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = AstroDeep
                        )
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
