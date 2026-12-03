package com.example.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.LightRoyalBackground
import com.example.ui.components.RoyalDiamondDivider
import com.example.ui.components.SindooriGoldShimmerTitle
import com.example.ui.components.TriColorPulseDots
import com.example.ui.components.VipSplashEmblem
import com.example.ui.onboarding.OnboardingAssets
import com.example.ui.onboarding.OnboardingCopy
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.SacredBodyInk
import com.example.ui.theme.SaffronBronzeInk
import com.example.ui.theme.SindooriTitleInk
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onSplashFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showLogo by remember { mutableStateOf(false) }
    var showTitle by remember { mutableStateOf(false) }
    var showSamiti by remember { mutableStateOf(false) }
    var showMotto by remember { mutableStateOf(false) }
    var showDots by remember { mutableStateOf(false) }

    val logoScale by animateFloatAsState(
        targetValue = if (showLogo) 1f else 0.35f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "splash_logo_scale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (showLogo) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "splash_logo_alpha"
    )

    LaunchedEffect(Unit) {
        delay(140L)
        showLogo = true
        delay(420L)
        showTitle = true
        delay(200L)
        showSamiti = true
        delay(180L)
        showMotto = true
        delay(240L)
        showDots = true
        delay(2020L) // ~3.2s total VIP entrance duration
        onSplashFinished()
    }

    LightRoyalBackground(
        modifier = modifier.testTag("splash_screen_root"),
        raysCenterYFraction = 0.42f,
        raysRotationDurationMs = 30_000
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 520.dp)
                    .padding(bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                VipSplashEmblem(
                    imageUrl = OnboardingAssets.CIRCULAR_LOGO_URL,
                    contentDescription = stringResource(R.string.cd_sanatanam_logo),
                    modifier = Modifier.graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                        alpha = logoAlpha
                    }
                )

                Spacer(modifier = Modifier.height(26.dp))

                AnimatedVisibility(
                    visible = showTitle,
                    enter = fadeIn(tween(750)) + slideInVertically(
                        animationSpec = tween(750, easing = FastOutSlowInEasing),
                        initialOffsetY = { 24 }
                    )
                ) {
                    SindooriGoldShimmerTitle(
                        text = OnboardingCopy.BRAND_TITLE,
                        style = TextStyle(
                            fontFamily = CinzelDecorativeFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 27.sp,
                            letterSpacing = 2.2.sp,
                            lineHeight = 34.sp
                        ),
                        modifier = Modifier.testTag("splash_title")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                AnimatedVisibility(
                    visible = showSamiti,
                    enter = fadeIn(tween(700)) + slideInVertically(
                        animationSpec = tween(700, easing = FastOutSlowInEasing),
                        initialOffsetY = { 16 }
                    )
                ) {
                    Text(
                        text = OnboardingCopy.ORG_NAME.uppercase(),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            letterSpacing = 3.sp,
                            color = SaffronBronzeInk
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                AnimatedVisibility(
                    visible = showMotto,
                    enter = fadeIn(tween(750)) + slideInVertically(
                        animationSpec = tween(750, easing = FastOutSlowInEasing),
                        initialOffsetY = { 14 }
                    )
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        RoyalDiamondDivider(width = 216.dp)

                        Spacer(modifier = Modifier.height(18.dp))

                        Text(
                            text = OnboardingCopy.MOTTO_EN,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                                letterSpacing = 1.4.sp,
                                color = SacredBodyInk
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = OnboardingCopy.MOTTO_HI,
                            style = TextStyle(
                                fontFamily = TiroDevanagariFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 19.sp,
                                letterSpacing = 0.8.sp,
                                color = SindooriTitleInk
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showDots,
                enter = fadeIn(tween(650)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 34.dp)
            ) {
                TriColorPulseDots(modifier = Modifier.testTag("splash_dots"))
            }
        }
    }
}
