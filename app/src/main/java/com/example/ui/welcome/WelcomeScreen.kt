package com.example.ui.welcome

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.LightRoyalBackground
import com.example.ui.components.RemoteCircleImage
import com.example.ui.components.RoyalDiamondDivider
import com.example.ui.components.SindooriRoyalHeading
import com.example.ui.components.VipCircleImageFrame
import com.example.ui.onboarding.AppLanguage
import com.example.ui.onboarding.OnboardingAssets
import com.example.ui.onboarding.OnboardingCopy
import com.example.ui.theme.BhagwaDeep
import com.example.ui.theme.CardGoldBorder
import com.example.ui.theme.CardPearlSurface
import com.example.ui.theme.CardSelectedSurface
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.InactiveDotTint
import com.example.ui.theme.PillSaffronTint
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.PureIvory
import com.example.ui.theme.QuoteSaffronTint
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.SacredBodyInk
import com.example.ui.theme.SacredCrimson
import com.example.ui.theme.SacredInkDark
import com.example.ui.theme.SaffronBronzeInk
import com.example.ui.theme.SindoorVermilion
import com.example.ui.theme.SindooriTitleInk
import com.example.ui.theme.SunGold
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.ui.theme.TopControlSurface

@Composable
fun WelcomeScreen(
    onProceedToLogin: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    var currentStep by rememberSaveable { mutableIntStateOf(1) }
    var selectedLanguage by rememberSaveable { mutableStateOf(AppLanguage.HI) }

    BackHandler(enabled = currentStep > 1) {
        currentStep = (currentStep - 1).coerceAtLeast(1)
    }

    LightRoyalBackground(
        modifier = modifier.testTag("welcome_screen_root"),
        raysCenterYFraction = 0.24f,
        raysRotationDurationMs = 38_000
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            WelcomeTopBar(
                currentStep = currentStep,
                language = selectedLanguage,
                onBackClick = {
                    if (currentStep > 1) {
                        currentStep -= 1
                    }
                },
                onToggleLanguage = {
                    selectedLanguage = if (selectedLanguage == AppLanguage.HI) {
                        AppLanguage.EN
                    } else {
                        AppLanguage.HI
                    }
                },
                modifier = Modifier.widthIn(max = 520.dp)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        (fadeIn(tween(420, easing = FastOutSlowInEasing)) + slideInVertically(
                            animationSpec = tween(480, easing = FastOutSlowInEasing),
                            initialOffsetY = { 28 }
                        )) togetherWith fadeOut(tween(220))
                    },
                    label = "welcome_step_transition"
                ) { step ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 500.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            when (step) {
                                1 -> Step1LanguageSelection(
                                    selectedLanguage = selectedLanguage,
                                    onSelectLanguage = { lang ->
                                        selectedLanguage = lang
                                        currentStep = 2
                                    }
                                )

                                2 -> Step2ShriSanatanamAndMaiya(language = selectedLanguage)

                                3 -> Step3Sadgurudev(language = selectedLanguage)

                                4 -> Step4SanatanSevaSamiti(language = selectedLanguage)
                            }
                        }
                    }
                }
            }

            if (currentStep in 2..4) {
                Spacer(modifier = Modifier.height(10.dp))
                RoyalSindooriActionButton(
                    text = if (currentStep == 4) {
                        OnboardingCopy.btnFinish.get(selectedLanguage)
                    } else {
                        OnboardingCopy.btnNext.get(selectedLanguage)
                    },
                    isFinalStep = currentStep == 4,
                    onClick = {
                        if (currentStep < 4) {
                            currentStep += 1
                        } else {
                            onProceedToLogin(selectedLanguage)
                        }
                    },
                    modifier = Modifier
                        .widthIn(max = 500.dp)
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("welcome_primary_button")
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun WelcomeTopBar(
    currentStep: Int,
    language: AppLanguage,
    onBackClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (currentStep > 1) {
            Surface(
                onClick = onBackClick,
                shape = CircleShape,
                color = TopControlSurface,
                border = BorderStroke(1.2.dp, CardGoldBorder),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("welcome_back_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = SindooriTitleInk,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }

        // Center 4-step indicator dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.testTag("welcome_step_dots")
        ) {
            for (stepIndex in 1..4) {
                val isActive = stepIndex == currentStep
                val isCompleted = stepIndex < currentStep
                val dotWidth by animateDpAsState(
                    targetValue = if (isActive) 26.dp else 8.dp,
                    animationSpec = tween(340, easing = FastOutSlowInEasing),
                    label = "step_dot_$stepIndex"
                )
                Box(
                    modifier = Modifier
                        .height(8.dp)
                        .width(dotWidth)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                isActive -> Brush.horizontalGradient(
                                    listOf(SindoorVermilion, BhagwaDeep, SunGold)
                                )
                                isCompleted -> Brush.horizontalGradient(
                                    listOf(RoyalGold, BhagwaDeep)
                                )
                                else -> Brush.horizontalGradient(
                                    listOf(InactiveDotTint, InactiveDotTint)
                                )
                            }
                        )
                )
            }
        }

        if (currentStep > 1) {
            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(22.dp),
                color = TopControlSurface,
                border = BorderStroke(1.2.dp, CardGoldBorder),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .defaultMinSize(minWidth = 58.dp, minHeight = 48.dp)
                    .testTag("language_toggle_badge")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = OnboardingCopy.langBadge.get(language),
                        style = TextStyle(
                            fontFamily = if (language == AppLanguage.HI) {
                                TiroDevanagariFontFamily
                            } else {
                                PoppinsFontFamily
                            },
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = SindooriTitleInk
                        )
                    )
                }
            }
        } else {
            Spacer(modifier = Modifier.size(58.dp, 48.dp))
        }
    }
}

@Composable
private fun Step1LanguageSelection(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VipCircleImageFrame(
            imageUrl = OnboardingAssets.CIRCULAR_LOGO_URL,
            contentDescription = stringResource(R.string.cd_sanatanam_logo),
            size = 118.dp
        )

        Spacer(modifier = Modifier.height(10.dp))

        SindooriRoyalHeading(
            text = OnboardingCopy.BRAND_TITLE,
            style = TextStyle(
                fontFamily = CinzelDecorativeFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 25.sp,
                letterSpacing = 1.6.sp
            )
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "${OnboardingCopy.STEP1_SUBTITLE_HI}\n${OnboardingCopy.STEP1_SUBTITLE_EN}",
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                color = SacredBodyInk
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        LanguageChoiceCard(
            badgeText = "अ",
            title = OnboardingCopy.HINDI_CARD_TITLE,
            desc = OnboardingCopy.HINDI_CARD_DESC,
            isSelected = selectedLanguage == AppLanguage.HI,
            onClick = { onSelectLanguage(AppLanguage.HI) },
            modifier = Modifier.testTag("lang_card_hi")
        )

        Spacer(modifier = Modifier.height(14.dp))

        LanguageChoiceCard(
            badgeText = "A",
            title = OnboardingCopy.ENGLISH_CARD_TITLE,
            desc = OnboardingCopy.ENGLISH_CARD_DESC,
            isSelected = selectedLanguage == AppLanguage.EN,
            onClick = { onSelectLanguage(AppLanguage.EN) },
            modifier = Modifier.testTag("lang_card_en")
        )
    }
}

@Composable
private fun LanguageChoiceCard(
    badgeText: String,
    title: String,
    desc: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (isSelected) CardSelectedSurface else CardPearlSurface,
        shadowElevation = if (isSelected) 10.dp else 6.dp,
        border = BorderStroke(
            width = if (isSelected) 1.8.dp else 1.2.dp,
            brush = Brush.linearGradient(
                colors = if (isSelected) {
                    listOf(SindoorVermilion, BhagwaDeep, RoyalGold)
                } else {
                    listOf(RoyalGold, BhagwaDeep.copy(alpha = 0.55f))
                }
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 78.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(SindoorVermilion, BhagwaDeep, SunGold)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = PureIvory
                        )
                    )
                }

                Spacer(modifier = Modifier.width(15.dp))

                Column {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = SacredInkDark
                        )
                    )
                    Text(
                        text = desc,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.5.sp,
                            color = SaffronBronzeInk
                        )
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = SindoorVermilion,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun Step2ShriSanatanamAndMaiya(language: AppLanguage) {
    val isHindi = language == AppLanguage.HI

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BrandHeaderPill()

        Spacer(modifier = Modifier.height(10.dp))

        VipCircleImageFrame(
            imageUrl = OnboardingAssets.MAIYA_IMAGE_URL,
            contentDescription = stringResource(R.string.cd_maiya_image),
            size = 136.dp
        )

        Spacer(modifier = Modifier.height(12.dp))

        LightRoyalCard {
            Text(
                text = OnboardingCopy.step2Title.get(language),
                style = TextStyle(
                    fontFamily = if (isHindi) TiroDevanagariFontFamily else CinzelDecorativeFontFamily,
                    fontWeight = if (isHindi) FontWeight.Normal else FontWeight.Bold,
                    fontSize = if (isHindi) 20.sp else 18.sp,
                    lineHeight = 27.sp,
                    color = SindooriTitleInk
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = OnboardingCopy.step2Sub.get(language),
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    letterSpacing = 0.8.sp,
                    color = SaffronBronzeInk
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))
            RoyalDiamondDivider(width = 144.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = OnboardingCopy.step2Body.get(language),
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    lineHeight = 21.sp,
                    color = SacredBodyInk
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            RoyalQuoteBlock(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = SindooriTitleInk)) {
                        append(OnboardingCopy.step2QuoteTitle.get(language))
                    }
                    append(OnboardingCopy.step2QuoteBody.get(language))
                }
            )
        }
    }
}

@Composable
private fun Step3Sadgurudev(language: AppLanguage) {
    val isHindi = language == AppLanguage.HI

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VipCircleImageFrame(
            imageUrl = OnboardingAssets.GURU_IMAGE_URL,
            contentDescription = stringResource(R.string.cd_guru_image),
            size = 132.dp
        )

        Spacer(modifier = Modifier.height(12.dp))

        LightRoyalCard {
            Text(
                text = OnboardingCopy.step3Name.get(language),
                style = TextStyle(
                    fontFamily = if (isHindi) TiroDevanagariFontFamily else PoppinsFontFamily,
                    fontWeight = if (isHindi) FontWeight.Normal else FontWeight.Bold,
                    fontSize = if (isHindi) 17.5.sp else 15.5.sp,
                    lineHeight = 24.sp,
                    color = SindooriTitleInk
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(QuoteSaffronTint)
                    .border(1.dp, CardGoldBorder, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = OnboardingCopy.step3Role.get(language).uppercase(),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        letterSpacing = 0.6.sp,
                        color = SaffronBronzeInk
                    ),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            RoyalDiamondDivider(width = 144.dp)
            Spacer(modifier = Modifier.height(12.dp))

            RoyalQuoteBlock(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = SindooriTitleInk)) {
                        append(OnboardingCopy.step3MsgTitle.get(language))
                    }
                    append("\n")
                    append(OnboardingCopy.step3MsgBody.get(language))
                }
            )
        }
    }
}

@Composable
private fun Step4SanatanSevaSamiti(language: AppLanguage) {
    val isHindi = language == AppLanguage.HI

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        VipCircleImageFrame(
            imageUrl = OnboardingAssets.SAMITI_IMAGE_URL,
            contentDescription = stringResource(R.string.cd_samiti_image),
            size = 146.dp
        )

        Spacer(modifier = Modifier.height(14.dp))

        LightRoyalCard {
            Text(
                text = OnboardingCopy.step4Title.get(language),
                style = TextStyle(
                    fontFamily = if (isHindi) TiroDevanagariFontFamily else CinzelDecorativeFontFamily,
                    fontWeight = if (isHindi) FontWeight.Normal else FontWeight.Bold,
                    fontSize = if (isHindi) 21.sp else 18.sp,
                    lineHeight = 27.sp,
                    color = SindooriTitleInk
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(QuoteSaffronTint)
                    .border(1.dp, CardGoldBorder, RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Text(
                    text = OnboardingCopy.step4Sub.get(language),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        letterSpacing = 0.6.sp,
                        color = SaffronBronzeInk
                    ),
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            RoyalDiamondDivider(width = 144.dp)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = OnboardingCopy.step4Body.get(language),
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.5.sp,
                    lineHeight = 21.5.sp,
                    color = SacredBodyInk
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BrandHeaderPill() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(30.dp))
            .background(PillSaffronTint)
            .border(1.dp, CardGoldBorder, RoundedCornerShape(30.dp))
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(PureIvory)
                .border(1.dp, RoyalGold, CircleShape)
        ) {
            RemoteCircleImage(
                url = OnboardingAssets.CIRCULAR_LOGO_URL,
                contentDescription = stringResource(R.string.cd_sanatanam_logo),
                fallbackRes = R.drawable.shri_sanatanam_logo,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = OnboardingCopy.BRAND_TITLE,
            style = TextStyle(
                fontFamily = CinzelDecorativeFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 1.sp,
                color = SindooriTitleInk
            )
        )
    }
}

@Composable
private fun LightRoyalCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = CardPearlSurface,
        shadowElevation = 10.dp,
        border = BorderStroke(
            width = 1.3.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    RoyalGold,
                    BhagwaDeep.copy(alpha = 0.65f),
                    SindoorVermilion.copy(alpha = 0.55f),
                    RoyalGold
                )
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            content()
        }
    }
}

@Composable
private fun RoyalQuoteBlock(text: AnnotatedString) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(topEnd = 14.dp, bottomEnd = 14.dp))
            .background(QuoteSaffronTint)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(SindoorVermilion, BhagwaDeep, RoyalGold)
                    )
                )
        )
        Text(
            text = text,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.5.sp,
                lineHeight = 19.5.sp,
                color = SacredInkDark
            ),
            textAlign = TextAlign.Start,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp)
        )
    }
}

@Composable
private fun RoyalSindooriActionButton(
    text: String,
    isFinalStep: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "royal_btn_shimmer")
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -280f,
        targetValue = 940f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "btn_shimmer_x"
    )

    Button(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = PureIvory
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .defaultMinSize(minHeight = 54.dp)
            .shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(50),
                ambientColor = SindoorVermilion,
                spotColor = BhagwaDeep
            )
            .clip(RoundedCornerShape(50))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        SacredCrimson,
                        SindoorVermilion,
                        BhagwaDeep,
                        SunGold,
                        BhagwaDeep,
                        SindoorVermilion
                    ),
                    start = Offset(shimmerOffset - 260f, 0f),
                    end = Offset(shimmerOffset + 260f, 60f)
                )
            )
            .border(
                width = 1.dp,
                color = SunGold.copy(alpha = 0.75f),
                shape = RoundedCornerShape(50)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 15.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.5.sp,
                    letterSpacing = 0.8.sp,
                    color = PureIvory
                )
            )
            Spacer(modifier = Modifier.width(10.dp))
            Icon(
                imageVector = if (isFinalStep) {
                    Icons.AutoMirrored.Rounded.Login
                } else {
                    Icons.AutoMirrored.Rounded.ArrowForward
                },
                contentDescription = null,
                tint = PureIvory,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
