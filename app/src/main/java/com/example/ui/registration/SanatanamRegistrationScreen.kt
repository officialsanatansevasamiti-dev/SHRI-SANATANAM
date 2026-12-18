package com.example.ui.registration

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.GenderOption
import com.example.data.PortalUrls
import com.example.data.ReferralValidationResult
import com.example.data.RegistrationDefaults
import com.example.data.RegistrationReceiptData
import com.example.data.RegistrationRepository
import com.example.data.SanatanamNetworkClient
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.PoppinsFontFamily

@Composable
fun SanatanamRegistrationScreen(
    initialLanguage: AppLanguage,
    onBackToHub: () -> Unit,
    onRegistrationSuccess: (RegistrationReceiptData) -> Unit,
    initialReferralCode: String = "",
    modifier: Modifier = Modifier,
    viewModel: SanatanamRegistrationViewModel = viewModel()
) {
    LaunchedEffect(initialLanguage) {
        viewModel.setInitialLanguage(initialLanguage)
    }
    LaunchedEffect(initialReferralCode) {
        val code = initialReferralCode.trim()
        if (code.isNotBlank()) {
            viewModel.onReferralCodeChange(code)
        }
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isHi = state.language == AppLanguage.HI

    BackHandler {
        if (!viewModel.previousStep()) {
            onBackToHub()
        }
    }

    RegistrationBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RegistrationTopBar(
                    totalSteps = state.totalSteps,
                    currentStep = state.currentStep,
                    language = state.language,
                    onBackClick = {
                        if (!viewModel.previousStep()) onBackToHub()
                    },
                    onToggleLanguage = { viewModel.toggleLanguage() }
                )

                RegistrationHeaderBrand(
                    subtitle = if (isHi) "पंजीकरण पोर्टल • श्री सनातनम्" else "Registration Portal • Shri Sanatanam",
                    stepText = if (state.currentStep > 1) "STEP ${state.currentStep} / ${state.totalSteps}" else null
                )

                if (!state.errorBanner.isNullOrBlank()) {
                    RegAlertBanner(message = state.errorBanner!!, isError = true)
                }

                when (state.currentStep) {
                    1 -> {
                        // Exact Step 1 Template: Instant Language Selection cards
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (isHi) "अपनी पसंदीदा भाषा चुनें" else "Choose your preferred language",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = RegBrownInk
                                ),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (isHi) "Choose your preferred language" else "अपनी पसंदीदा भाषा चुनें",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 12.5.sp,
                                    color = RegMutedInk
                                ),
                                textAlign = TextAlign.Center
                            )

                            Spacer(Modifier.height(4.dp))

                            SanatanamLangActionCard(
                                glyph = "अ",
                                title = "हिंदी (Hindi)",
                                subtitle = "सनातन का शाश्वत मार्ग",
                                onClick = { viewModel.selectLanguageAndAdvance(AppLanguage.HI) },
                                testTag = "sanatanam_lang_hi"
                            )

                            SanatanamLangActionCard(
                                glyph = "A",
                                title = "English",
                                subtitle = "The Eternal Path of Sanatan",
                                onClick = { viewModel.selectLanguageAndAdvance(AppLanguage.EN) },
                                testTag = "sanatanam_lang_en"
                            )

                            Spacer(Modifier.height(8.dp))

                            Text(
                                text = "धर्म • संस्कृति • संस्कार • समाजसेवा",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = RegMutedInk
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    else -> {
                        RegFormCard {
                            when (state.currentStep) {
                                2 -> SanatanamStep2Referral(
                                    state = state,
                                    isHi = isHi,
                                    onCodeChange = { viewModel.onReferralCodeChange(it) },
                                    onCheckClick = { viewModel.lookupReferral() },
                                    onDefaultChipClick = { viewModel.lookupReferral("SNMP-000001") },
                                    onSkipClick = { viewModel.skipReferralAndAdvance() }
                                )

                                3 -> SanatanamStep3Personal(
                                    state = state,
                                    isHi = isHi,
                                    onFullNameChange = { viewModel.onFullNameChange(it) },
                                    onGenderSelect = { viewModel.onGenderSelect(it) },
                                    onDobSelected = { viewModel.onDobSelected(it) }
                                )

                                4 -> SanatanamStep4EmailOtp(
                                    state = state,
                                    isHi = isHi,
                                    onEmailChange = { viewModel.onEmailChange(it) },
                                    onSendOtp = { viewModel.sendEmailOtp() },
                                    onOtpDigitChange = { idx, v -> viewModel.onOtpDigitChange(idx, v) },
                                    onVerifyOtp = { viewModel.verifyEmailOtp() }
                                )

                                5 -> {
                                    RegStepTitle(
                                        title = if (isHi) "प्रोफ़ाइल फ़ोटो (1:1)" else "Profile Photo (1:1)",
                                        subtitle = if (isHi) {
                                            "स्पष्ट 1:1 वर्गाकार फ़ोटो चुनें • स्वतः WebP (< 20 KB)"
                                        } else {
                                            "Upload a clear 1:1 square photo • Auto-saved as WebP (< 20 KB)"
                                        }
                                    )
                                    WebpPhotoUploadCard(
                                        title = if (isHi) "प्रोफ़ाइल फ़ोटो (1:1) *" else "Profile Photo (1:1) *",
                                        subtitle = if (isHi) "400x400 • स्वचालित WebP (< 20 KB)" else "400x400 • Auto WebP (< 20 KB)",
                                        asset = state.profilePhoto,
                                        previewAspect = 1f,
                                        outputWidth = 400,
                                        outputHeight = 400,
                                        filePrefix = "sanatanam_profile",
                                        isHindi = isHi,
                                        onCropped = { viewModel.onProfilePhotoCropped(it) },
                                        testTagPrefix = "sanatanam_profile_photo"
                                    )
                                }

                                6 -> SanatanamStep6CoverAndBio(
                                    state = state,
                                    isHi = isHi,
                                    onCoverCropped = { viewModel.onCoverPhotoCropped(it) },
                                    onBioChange = { viewModel.onBioChange(it) },
                                    onSuggestionTap = { viewModel.applyBioSuggestion(it) }
                                )
                            }

                            Spacer(Modifier.height(4.dp))

                            SanatanamFooterButton(
                                isLastStep = state.currentStep == 6,
                                isSubmitting = state.isSubmitting || state.isCheckingReferral,
                                isHindi = isHi,
                                onPrevClick = {
                                    if (!viewModel.previousStep()) onBackToHub()
                                },
                                onNextOrSubmitClick = {
                                    viewModel.nextOrSubmit(onRegistrationSuccess)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SanatanamLangActionCard(
    glyph: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = RegCardCream,
        shadowElevation = 5.dp,
        border = BorderStroke(1.5.dp, RegBorderGold),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 72.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFFFFAA00), RegVermilion))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = glyph,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                    )
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = title,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = RegBrownInk
                        )
                    )
                    Text(
                        text = subtitle,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = RegMutedInk
                        )
                    )
                }
            }
            Text(
                text = "→",
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = RegVermilion
                )
            )
        }
    }
}

@Composable
private fun SanatanamStep2Referral(
    state: SanatanamRegistrationUiState,
    isHi: Boolean,
    onCodeChange: (String) -> Unit,
    onCheckClick: () -> Unit,
    onDefaultChipClick: () -> Unit,
    onSkipClick: () -> Unit
) {
    RegStepTitle(
        title = if (isHi) "रेफ़रल कोड दर्ज करें" else "Enter Referral Code",
        subtitle = if (isHi) {
            "यदि आपको किसी सदस्य ने आमंत्रित किया है तो कोड डालें"
        } else {
            "Enter the invite code shared by your Sanatan member"
        }
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f)) {
            RegTextField(
                value = state.referralCode,
                onValueChange = onCodeChange,
                label = if (isHi) "रेफ़रल कोड" else "Referral Code",
                placeholder = if (isHi) "उदा. SNMP-000001" else "e.g. SNMP-000001",
                testTag = "sanatanam_referral_input"
            )
        }
        Button(
            onClick = onCheckClick,
            enabled = !state.isCheckingReferral,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFDF2D0)),
            border = BorderStroke(1.2.dp, RegBorderGold),
            modifier = Modifier
                .defaultMinSize(minHeight = 54.dp)
                .testTag("sanatanam_verify_referral_btn")
        ) {
            if (state.isCheckingReferral) {
                CircularProgressIndicator(color = RegVermilion, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
            } else {
                Text(
                    text = if (isHi) "जाँचें" else "Check",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = RegBrownInk
                    )
                )
            }
        }
    }

    // Default quick chip: SNMP-000001
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = if (isHi) "डिफ़ॉल्ट:" else "Default:",
            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.5.sp, color = RegMutedInk)
        )
        Surface(
            onClick = onDefaultChipClick,
            shape = RoundedCornerShape(8.dp),
            color = Color(0xFFFBF0D1),
            border = BorderStroke(1.dp, RegBorderGold),
            modifier = Modifier.testTag("sanatanam_default_ref_chip")
        ) {
            Text(
                text = "SNMP-000001",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = RegBrownInk
                ),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }

    // Referrer Verified Card (same layout as sanatanam_user.php)
    val ref = state.referrer
    if (ref != null) {
        ReferrerVerifiedPreviewCard(referrer = ref, isHi = isHi)
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFFFFDF8),
            border = BorderStroke(1.dp, RegBorderGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (isHi) {
                    "रेफ़रल कोड दर्ज करते ही सदस्य की फ़ोटो और यूज़रनेम यहाँ दिखेगा।"
                } else {
                    "Referrer photo & username will appear here."
                },
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 12.sp,
                    color = RegMutedInk
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(14.dp)
            )
        }
    }

    TextButton(
        onClick = onSkipClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reg_skip_btn")
    ) {
        Text(
            text = if (isHi) {
                "मेरे पास रेफ़रल कोड नहीं है (आगे बढ़ें)"
            } else {
                "I don't have a referral code (Skip)"
            },
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = RegMutedInk,
                textDecoration = TextDecoration.Underline
            )
        )
    }
}

@Composable
private fun ReferrerVerifiedPreviewCard(
    referrer: ReferralValidationResult,
    isHi: Boolean
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFFF8E1),
        border = BorderStroke(1.3.dp, Color(0xFFE2B866)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("sanatanam_referrer_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(56.dp)) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(referrer.photoUrl.ifBlank { PortalUrls.FALLBACK_LOGO })
                        .crossfade(false)
                        .build(),
                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                    contentDescription = referrer.referrerName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .border(2.dp, RegOrange, CircleShape)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(RegSuccessGreen)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text("✓", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isHi) "सत्यापित मार्गदर्शक (Verified Referrer)" else "VERIFIED REFERRER",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        color = RegSuccessGreen
                    )
                )
                Text(
                    text = referrer.referrerName.ifBlank { referrer.code },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = RegBrownInk
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (referrer.username.isNotBlank()) {
                    Text(
                        text = referrer.username,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = RegVermilion
                        )
                    )
                }
                if (referrer.role.isNotBlank()) {
                    Text(
                        text = referrer.role,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.sp,
                            color = RegMutedInk
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SanatanamStep3Personal(
    state: SanatanamRegistrationUiState,
    isHi: Boolean,
    onFullNameChange: (String) -> Unit,
    onGenderSelect: (GenderOption) -> Unit,
    onDobSelected: (String) -> Unit
) {
    RegStepTitle(
        title = if (isHi) "व्यक्तिगत विवरण" else "Personal Details",
        subtitle = if (isHi) "अपना नाम, लिंग और जन्म तिथि भरें" else "Enter your full name, gender, and date of birth"
    )

    RegTextField(
        value = state.fullName,
        onValueChange = onFullNameChange,
        label = if (isHi) "पूरा नाम (Full Name) *" else "Full Name *",
        placeholder = if (isHi) "अपना शुभ नाम लिखें" else "Enter your full name",
        testTag = "sanatanam_fullname_input"
    )

    // Gender selector with exact icons from sanatanam_user.php
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (isHi) "लिंग (Gender) *" else "Gender *",
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.5.sp,
                color = RegBrownInk
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val options = listOf(
                Triple(GenderOption.MALE, "👨", if (isHi) "पुरुष" else "Male"),
                Triple(GenderOption.FEMALE, "👩", if (isHi) "महिला" else "Female"),
                Triple(GenderOption.OTHER, "🙏", if (isHi) "अन्य" else "Other")
            )
            options.forEach { (option, iconEmoji, label) ->
                val isSelected = state.selectedGender == option
                Surface(
                    onClick = { onGenderSelect(option) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) RegVermilion else Color.White,
                    border = BorderStroke(1.3.dp, if (isSelected) RegVermilion else RegBorderGold),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 62.dp)
                        .testTag("gender_${option.apiValue}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        Text(text = iconEmoji, fontSize = 18.sp)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                color = if (isSelected) Color.White else RegBrownInk
                            )
                        )
                    }
                }
            }
        }
    }

    // DOB with Live Age Pill
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isHi) "जन्म तिथि *" else "Date of Birth *",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp,
                    color = RegBrownInk
                )
            )
            if (state.dob.isNotBlank()) {
                val age = RegistrationRepository.calculateAgeFromDob(state.dob)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFFBF0D1))
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (isHi) "आयु: $age वर्ष" else "Age: $age yrs",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = RegVermilion
                        )
                    )
                }
            }
        }
        DobPickerField(
            dob = state.dob,
            isHindi = isHi,
            onDobSelected = onDobSelected
        )
    }
}

@Composable
private fun SanatanamStep4EmailOtp(
    state: SanatanamRegistrationUiState,
    isHi: Boolean,
    onEmailChange: (String) -> Unit,
    onSendOtp: () -> Unit,
    onOtpDigitChange: (Int, String) -> Unit,
    onVerifyOtp: () -> Unit
) {
    RegStepTitle(
        title = if (isHi) "ईमेल सत्यापन" else "Email Verification",
        subtitle = if (isHi) {
            "सुरक्षा हेतु अपना ईमेल ओटीपी द्वारा सत्यापित करें"
        } else {
            "Verify your email address with a 6-digit OTP"
        }
    )

    RegTextField(
        value = state.email,
        onValueChange = onEmailChange,
        label = if (isHi) "ईमेल पता *" else "Email Address *",
        placeholder = "example@gmail.com",
        keyboardType = KeyboardType.Email,
        enabled = !state.emailVerified,
        testTag = "sanatanam_email_input"
    )

    if (!state.emailVerified) {
        Button(
            onClick = onSendOtp,
            enabled = !state.isSendingOtp,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RegOrange),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("sanatanam_send_otp_btn")
        ) {
            if (state.isSendingOtp) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            } else {
                Icon(imageVector = Icons.Rounded.MarkEmailRead, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = if (isHi) "OTP भेजें" else "Send OTP",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = Color.White
                )
            )
        }

        if (state.otpSent) {
            val focusRequesters = remember { List(6) { FocusRequester() } }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFFFFF9E8),
                border = BorderStroke(1.2.dp, RegBorderGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isHi) {
                            "6-अंकों का OTP भेजा गया है:\n${state.email}"
                        } else {
                            "6-digit OTP sent to:\n${state.email}"
                        },
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = RegBrownInk
                        ),
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        for (idx in 0 until 6) {
                            OutlinedTextField(
                                value = state.otpDigits[idx],
                                onValueChange = { newVal ->
                                    onOtpDigitChange(idx, newVal)
                                    val digits = newVal.filter { it.isDigit() }
                                    if (digits.length > 1) {
                                        val lastIdx = (digits.length - 1).coerceIn(0, 5)
                                        focusRequesters[lastIdx].requestFocus()
                                    } else if (digits.isNotEmpty() && idx < 5) {
                                        focusRequesters[idx + 1].requestFocus()
                                    }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = RegBrownInk,
                                    textAlign = TextAlign.Center
                                ),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = RegVermilion,
                                    unfocusedBorderColor = Color(0xFFE2BA6B),
                                    focusedContainerColor = Color.White,
                                    unfocusedContainerColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .focusRequester(focusRequesters[idx])
                                    .onKeyEvent { keyEvent ->
                                        if (keyEvent.key == Key.Backspace && state.otpDigits[idx].isEmpty() && idx > 0) {
                                            focusRequesters[idx - 1].requestFocus()
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    .testTag("sanatanam_otp_box_$idx")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(
                            onClick = { if (state.otpResendSeconds <= 0 && !state.isSendingOtp) onSendOtp() },
                            enabled = state.otpResendSeconds <= 0 && !state.isSendingOtp
                        ) {
                            Text(
                                text = if (state.otpResendSeconds > 0) {
                                    if (isHi) "पुनः भेजें ${state.otpResendSeconds}s" else "Resend in ${state.otpResendSeconds}s"
                                } else {
                                    if (isHi) "OTP पुनः भेजें" else "Resend OTP"
                                },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    color = if (state.otpResendSeconds > 0) RegMutedInk else RegVermilion
                                )
                            )
                        }

                        Button(
                            onClick = onVerifyOtp,
                            enabled = !state.isVerifyingOtp,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = RegSuccessGreen),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 46.dp)
                                .testTag("sanatanam_verify_otp_btn")
                        ) {
                            if (state.isVerifyingOtp) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Text(
                                    text = if (isHi) "OTP सत्यापित करें" else "Verify OTP",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFECFDF5),
            border = BorderStroke(1.2.dp, RegSuccessGreen.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = RegSuccessGreen,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (isHi) "ईमेल सफलतापूर्वक सत्यापित हो गया है!" else "Email verified successfully!",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = RegSuccessGreen
                    )
                )
            }
        }
    }

    if (!state.otpBannerMessage.isNullOrBlank() && state.otpBannerError) {
        RegAlertBanner(message = state.otpBannerMessage!!, isError = true)
    }
}

@Composable
private fun SanatanamStep6CoverAndBio(
    state: SanatanamRegistrationUiState,
    isHi: Boolean,
    onCoverCropped: (com.example.data.WebpUploadAsset) -> Unit,
    onBioChange: (String) -> Unit,
    onSuggestionTap: (Int) -> Unit
) {
    RegStepTitle(
        title = if (isHi) "कवर फ़ोटो (16:9) और बायो" else "Cover Photo (16:9) & Bio",
        subtitle = if (isHi) {
            "16:9 कवर बैनर अपलोड करें और अपना परिचय लिखें"
        } else {
            "Set a 16:9 widescreen cover & write your bio"
        }
    )

    WebpPhotoUploadCard(
        title = if (isHi) "कवर फ़ोटो (16:9) *" else "Cover Photo (16:9) *",
        subtitle = if (isHi) "640x360 • स्वचालित WebP (< 20 KB)" else "640x360 • Auto WebP (< 20 KB)",
        asset = state.coverPhoto,
        previewAspect = 16f / 9f,
        outputWidth = 640,
        outputHeight = 360,
        filePrefix = "sanatanam_cover",
        isHindi = isHi,
        onCropped = onCoverCropped,
        testTagPrefix = "sanatanam_cover_photo"
    )

    RegTextField(
        value = state.bio,
        onValueChange = { if (it.length <= 160) onBioChange(it) },
        label = if (isHi) "आपका परिचय (Bio) *" else "Your Bio *",
        placeholder = if (isHi) "अपने बारे में या अपने आध्यात्मिक विचार लिखें..." else "Write a short spiritual introduction...",
        singleLine = false,
        maxLines = 3,
        testTag = "reg_bio_input"
    )

    Text(
        text = "${state.bio.length}/160",
        style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = RegMutedInk),
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.End
    )

    Text(
        text = if (isHi) "सुझाए गए बायो (टैप करके चुनें):" else "Suggested Bios (Tap to use):",
        style = TextStyle(
            fontFamily = PoppinsFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = RegBrownInk
        )
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        RegistrationDefaults.sanatanamBioSuggestions.forEachIndexed { idx, pair ->
            val label = if (isHi) pair.first else pair.second
            Surface(
                onClick = { onSuggestionTap(idx) },
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFFDF5DC),
                border = BorderStroke(1.dp, RegBorderGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bio_suggestion_$idx")
            ) {
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 12.sp,
                        color = RegBrownInk
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
private fun SanatanamFooterButton(
    isLastStep: Boolean,
    isSubmitting: Boolean,
    isHindi: Boolean,
    onPrevClick: () -> Unit,
    onNextOrSubmitClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onPrevClick,
            enabled = !isSubmitting,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
            border = BorderStroke(1.2.dp, RegBorderGold),
            modifier = Modifier
                .weight(0.85f)
                .defaultMinSize(minHeight = 52.dp)
                .testTag("reg_prev_btn")
        ) {
            Text(
                text = if (isHindi) "पीछे" else "Back",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = RegBrownInk
                )
            )
        }

        Button(
            onClick = onNextOrSubmitClick,
            enabled = !isSubmitting,
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .weight(1.6f)
                .defaultMinSize(minHeight = 52.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFFB8330A), Color(0xFFF59E0B), Color(0xFFEA580C), Color(0xFFDC3809))
                    )
                )
                .testTag("reg_next_submit_btn")
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            val label = when {
                isSubmitting -> if (isHindi) "पंजीकरण हो रहा है..." else "Registering..."
                isLastStep -> if (isHindi) "🚩 रजिस्ट्रेशन पूर्ण करें" else "🚩 Complete Registration"
                else -> if (isHindi) "आगे बढ़ें →" else "Continue →"
            }
            Text(
                text = label,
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
