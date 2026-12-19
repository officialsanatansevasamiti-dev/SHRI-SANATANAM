package com.example.ui.astrology

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Exact 18-slide Question Analysis carousel from /astrology/index.php:
 * - Full-bleed s0..s6 linear gradients
 * - Giant faded tilted background icon
 * - Frosted pill tag
 * - Bobbing floating white icon box
 * - Glassmorphic italic question quote box
 * - White pill CTA button ("Ask your question ->")
 * - Auto-advances every 4200ms (pauses during scroll/drag)
 * - Wrapping animated dots + auto-scrolling chips strip
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AstroQuestionSlideshowSection(
    isHi: Boolean,
    onAskQuestion: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slides = VedicAstrologyContent.questionSlides
    val pagerState = rememberPagerState(pageCount = { slides.size })
    val chipsListState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val infiniteTransition = rememberInfiniteTransition(label = "slide_icon_bob")
    val bobY by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob_y"
    )
    val bobRot by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob_rot"
    )

    // Auto-advance every 4200ms like auto() in PHP JS
    LaunchedEffect(slides.size) {
        while (true) {
            delay(4200L)
            if (!pagerState.isScrollInProgress) {
                val next = (pagerState.currentPage + 1) % slides.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    // Auto-scroll active chip into view like $("#chips").scrollTo(...)
    LaunchedEffect(pagerState.currentPage) {
        val target = (pagerState.currentPage - 1).coerceAtLeast(0)
        chipsListState.animateScrollToItem(target)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        AstroSectionHeading(
            eyebrow = if (isHi) "प्रश्न विश्लेषण" else "Question Analysis",
            titleStart = if (isHi) "आपका प्रश्न, " else "Your question, ",
            titleGradient = if (isHi) "हमारा मार्गदर्शन" else "our guidance"
        )

        Spacer(modifier = Modifier.height(14.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(16.dp, RoundedCornerShape(32.dp), ambientColor = AstroSindoor.copy(alpha = 0.28f))
                .clip(RoundedCornerShape(32.dp))
                .testTag("astro_question_pager")
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val item = slides[page]
                val cardBrush = Brush.linearGradient(colors = item.gradientColors)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 368.dp)
                        .background(cardBrush)
                        .padding(horizontal = 24.dp, vertical = 26.dp)
                ) {
                    // Giant faded tilted background icon (.slide .big)
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.18f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 34.dp, y = (-12).dp)
                            .size(182.dp)
                            .rotate(-8f)
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Frosted tag pill (.tg)
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = if (isHi) "प्रश्न · ${item.tagHi}" else "QUESTION · ${item.tagEn.uppercase()}",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.5.sp,
                                    letterSpacing = if (isHi) 0.6.sp else 1.8.sp,
                                    color = Color.White
                                ),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Bobbing white rounded icon box (.slide .ic)
                        Box(
                            modifier = Modifier
                                .offset(y = bobY.dp)
                                .rotate(bobRot)
                                .size(64.dp)
                                .shadow(14.dp, RoundedCornerShape(22.dp), ambientColor = Color.Black.copy(alpha = 0.35f))
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = item.iconAccent,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Headline (h4)
                        Text(
                            text = if (isHi) item.titleHi else item.titleEn,
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 30.sp,
                                lineHeight = 35.sp,
                                color = Color.White
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Glassmorphic italic question quote box (.q)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.2f))
                                .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                        ) {
                            Text(
                                text = if (isHi) item.questionHi else item.questionEn,
                                style = TextStyle(
                                    fontFamily = TiroDevanagariFontFamily,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 18.sp,
                                    lineHeight = 24.sp,
                                    color = Color.White
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = if (isHi) item.descHi else item.descEn,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                color = Color.White.copy(alpha = 0.95f)
                            )
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        // White pill CTA button (.slide .btn)
                        Surface(
                            onClick = onAskQuestion,
                            shape = RoundedCornerShape(17.dp),
                            color = Color.White,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("astro_slide_ask_btn_$page")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isHi) "अपना प्रश्न पूछें" else "Ask your question",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.5.sp,
                                        color = AstroDeep
                                    )
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = AstroDeep,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Wrapping pagination dots (.dots)
        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            slides.forEachIndexed { i, _ ->
                val isSelected = pagerState.currentPage == i
                val dotW by animateDpAsState(
                    targetValue = if (isSelected) 22.dp else 7.dp,
                    label = "q_dot_w"
                )
                Box(
                    modifier = Modifier
                        .height(7.dp)
                        .width(dotW)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isSelected) AstroBrandGrad
                            else Brush.linearGradient(
                                listOf(AstroGold.copy(alpha = 0.4f), AstroGold.copy(alpha = 0.4f))
                            )
                        )
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(i) }
                        }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Scrollable chips strip (.chips)
        LazyRow(
            state = chipsListState,
            contentPadding = PaddingValues(horizontal = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(slides) { idx, slide ->
                val selected = pagerState.currentPage == idx
                Surface(
                    onClick = { scope.launch { pagerState.animateScrollToPage(idx) } },
                    shape = RoundedCornerShape(50),
                    color = if (selected) AstroInk else Color.White,
                    border = BorderStroke(
                        1.dp,
                        if (selected) AstroInk else AstroGold.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("astro_q_chip_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 16.dp, top = 9.dp, bottom = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = slide.icon,
                            contentDescription = null,
                            tint = if (selected) AstroGold2 else AstroOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isHi) slide.tagHi else slide.tagEn,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = if (selected) Color.White else AstroInk
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
