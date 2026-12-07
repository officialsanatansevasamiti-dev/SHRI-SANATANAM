package com.example.ui.registration

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.RegistrationReceiptData
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.PoppinsFontFamily

@Composable
fun SanatanamRegistrationScreen(
    initialLanguage: AppLanguage,
    onBackToHub: () -> Unit,
    onRegistrationSuccess: (RegistrationReceiptData) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SanatanamRegistrationViewModel = viewModel()
) {
    LaunchedEffect(initialLanguage) {
        viewModel.setInitialLanguage(initialLanguage)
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
                    .widthIn(max = 560.dp),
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
                    subtitle = if (isHi) "श्री सनातनम् यूज़र पंजीकरण" else "Shri Sanatanam User Registration",
                    stepText = if (isHi) {
                        "चरण ${state.currentStep} / ${state.totalSteps}"
                    } else {
                        "Step ${state.currentStep} of ${state.totalSteps}"
                    }
                )

                if (!state.errorBanner.isNullOrBlank()) {
                    RegAlertBanner(message = state.errorBanner!!, isError = true)
                }

                RegFormCard {
                    when (state.currentStep) {
                        1 -> {
                            RegStepTitle(
                                title = if (isHi) "भाषा चुनें / Choose Language" else "Choose Language / भाषा चुनें",
                                subtitle = if (isHi) {
                                    "कृपया श्री सनातनम् पंजीकरण के लिए भाषा चुनें"
                                } else {
                                    "Select your preferred language for Shri Sanatanam registration"
                                }
                            )
                            LanguageChoiceCard(
                                title = "हिंदी (Hindi)",
                                subtitle = "श्री सनातनम् डिजिटल खाता हिंदी में बनाएं",
                                selected = state.language == AppLanguage.HI,
                                onClick = { viewModel.selectLanguage(AppLanguage.HI) },
                                testTag = "sanatanam_lang_hi"
                            )
                            LanguageChoiceCard(
                                title = "English",
                                subtitle = "Create your Shri Sanatanam digital account in English",
                                selected = state.language == AppLanguage.EN,
                                onClick = { viewModel.selectLanguage(AppLanguage.EN) },
                                testTag = "sanatanam_lang_en"
                            )
                        }

                        2 -> {
                            RegStepTitle(
                                title = if (isHi) "रेफरल कोड (वैकल्पिक)" else "Referral Code (Optional)",
                                subtitle = if (isHi) {
                                    "यदि आपके पास किसी सदस्य का रेफरल कोड है तो दर्ज करें, अन्यथा Skip करें।"
                                } else {
                                    "Enter a member referral code if you have one, or skip to continue."
                                }
                            )
                            RegTextField(
                                value = state.referralCode,
                                onValueChange = { viewModel.onReferralCodeChange(it) },
                                label = if (isHi) "रेफरल कोड" else "Referral Code",
                                placeholder = "SNMP-XXXXXX",
                                testTag = "sanatanam_referral_input"
                            )
                            Button(
                                onClick = { viewModel.verifyReferral() },
                                enabled = !state.isCheckingReferral,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RegOrange),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("sanatanam_verify_referral_btn")
                            ) {
                                if (state.isCheckingReferral) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(
                                    text = if (isHi) "रेफरल सत्यापित करें" else "Verify Referral Code",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = Color.White
                                    )
                                )
                            }
                            if (state.referralVerified) {
                                val msg = buildString {
                                    append(if (isHi) "रेफरल कोड मान्य है" else "Referral code verified")
                                    if (state.referrerName.isNotBlank()) append(" • ${state.referrerName}")
                                }
                                RegAlertBanner(message = msg, isError = false)
                            }
                        }

                        3 -> {
                            RegStepTitle(
                                title = if (isHi) "व्यक्तिगत विवरण और यूज़रनेम" else "Personal Details & Username",
                                subtitle = if (isHi) {
                                    "अपना पूरा नाम, अनिवार्य कस्टम यूज़रनेम (Username), लिंग, जन्मतिथि व पासवर्ड भरें।"
                                } else {
                                    "Enter Full Name, mandatory custom Username, Gender, DOB & Password."
                                }
                            )
                            RegTextField(
                                value = state.fullName,
                                onValueChange = { viewModel.onFullNameChange(it) },
                                label = if (isHi) "पूरा नाम (Full Name) *" else "Full Name *",
                                placeholder = if (isHi) "जैसे: अर्जुन वर्मा" else "e.g. Arjun Verma",
                                testTag = "sanatanam_fullname_input"
                            )
                            // Mandatory Custom Username for Shri Sanatanam User Registration
                            UsernameCheckerField(
                                username = state.username,
                                availability = state.usernameAvailability,
                                isHindi = isHi,
                                onUsernameChange = { viewModel.onUsernameChange(it) },
                                testTag = "sanatanam_username_input"
                            )
                            GenderSelectorRow(
                                selected = state.selectedGender,
                                isHindi = isHi,
                                onSelect = { viewModel.onGenderSelect(it) }
                            )
                            DobPickerField(
                                dob = state.dob,
                                isHindi = isHi,
                                onDobSelected = { viewModel.onDobSelected(it) }
                            )
                            RegTextField(
                                value = state.password,
                                onValueChange = { viewModel.onPasswordChange(it) },
                                label = if (isHi) "पासवर्ड (Password) *" else "Password *",
                                placeholder = if (isHi) "कम से कम 6 अक्षर" else "Min 6 characters",
                                isPassword = true,
                                testTag = "sanatanam_password_input"
                            )
                        }

                        4 -> {
                            RegStepTitle(
                                title = if (isHi) "ईमेल सत्यापन व मोबाइल" else "Email Verification & Mobile",
                                subtitle = if (isHi) {
                                    "ईमेल OTP सत्यापन अनिवार्य है। मोबाइल नंबर वैकल्पिक है।"
                                } else {
                                    "Email OTP verification is mandatory. Mobile number is optional."
                                }
                            )
                            RegTextField(
                                value = state.email,
                                onValueChange = { viewModel.onEmailChange(it) },
                                label = if (isHi) "ईमेल पता (Email) *" else "Email Address *",
                                placeholder = "name@example.com",
                                keyboardType = KeyboardType.Email,
                                enabled = !state.emailVerified,
                                testTag = "sanatanam_email_input"
                            )

                            if (!state.emailVerified) {
                                Button(
                                    onClick = { viewModel.sendEmailOtp() },
                                    enabled = !state.isSendingOtp,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RegOrange),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("sanatanam_send_otp_btn")
                                ) {
                                    if (state.isSendingOtp) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.MarkEmailRead,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = if (state.otpSent) {
                                            if (isHi) "OTP पुनः भेजें" else "Resend OTP"
                                        } else {
                                            if (isHi) "ईमेल OTP भेजें" else "Send Email OTP"
                                        },
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = Color.White
                                        )
                                    )
                                }

                                if (state.otpSent) {
                                    RegTextField(
                                        value = state.otpCode,
                                        onValueChange = { viewModel.onOtpChange(it) },
                                        label = if (isHi) "OTP कोड *" else "OTP Code *",
                                        placeholder = "6-digit OTP",
                                        keyboardType = KeyboardType.Number,
                                        testTag = "sanatanam_otp_input"
                                    )
                                    Button(
                                        onClick = { viewModel.verifyEmailOtp() },
                                        enabled = !state.isVerifyingOtp,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = RegSuccessGreen),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("sanatanam_verify_otp_btn")
                                    ) {
                                        if (state.isVerifyingOtp) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = if (isHi) "OTP सत्यापित करें" else "Verify OTP",
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.5.sp,
                                                color = Color.White
                                            )
                                        )
                                    }
                                }
                            }

                            if (!state.otpBannerMessage.isNullOrBlank()) {
                                RegAlertBanner(message = state.otpBannerMessage!!, isError = state.otpBannerError)
                            }

                            RegTextField(
                                value = state.mobile,
                                onValueChange = { viewModel.onMobileChange(it) },
                                label = if (isHi) "मोबाइल नंबर (वैकल्पिक)" else "Mobile Number (Optional)",
                                placeholder = "10 digits",
                                keyboardType = KeyboardType.Phone,
                                testTag = "sanatanam_mobile_input"
                            )
                        }

                        5 -> {
                            RegStepTitle(
                                title = if (isHi) "प्रोफ़ाइल फ़ोटो चुनें" else "Choose Profile Photo",
                                subtitle = if (isHi) {
                                    "1:1 चौकोर प्रोफ़ाइल फ़ोटो क्रॉप करें (स्वचालित WebP ≤20 KB)"
                                } else {
                                    "Crop a 1:1 square profile photo (auto WebP ≤20 KB)"
                                }
                            )
                            WebpPhotoUploadCard(
                                title = if (isHi) "प्रोफ़ाइल फ़ोटो (1:1) *" else "Profile Photo (1:1) *",
                                subtitle = if (isHi) "512x512 • स्वचालित WebP (≤20 KB)" else "512x512 • Auto WebP (≤20 KB)",
                                asset = state.profilePhoto,
                                previewAspect = 1f,
                                outputWidth = 512,
                                outputHeight = 512,
                                filePrefix = "sanatanam_profile",
                                isHindi = isHi,
                                onCropped = { viewModel.onProfilePhotoCropped(it) },
                                testTagPrefix = "sanatanam_profile_photo"
                            )
                        }

                        6 -> {
                            RegStepTitle(
                                title = if (isHi) "कवर फ़ोटो और परिचय (Bio)" else "Cover Photo & Bio",
                                subtitle = if (isHi) {
                                    "16:9 कवर फ़ोटो और अपना संक्षिप्त परिचय जोड़कर पंजीकरण पूरा करें।"
                                } else {
                                    "Add a 16:9 cover photo & short bio to complete registration."
                                }
                            )
                            WebpPhotoUploadCard(
                                title = if (isHi) "कवर फ़ोटो (16:9) *" else "Cover Photo (16:9) *",
                                subtitle = if (isHi) "960x540 • स्वचालित WebP (≤20 KB)" else "960x540 • Auto WebP (≤20 KB)",
                                asset = state.coverPhoto,
                                previewAspect = 16f / 9f,
                                outputWidth = 960,
                                outputHeight = 540,
                                filePrefix = "sanatanam_cover",
                                isHindi = isHi,
                                onCropped = { viewModel.onCoverPhotoCropped(it) },
                                testTagPrefix = "sanatanam_cover_photo"
                            )
                            BioEditorWithTemplates(
                                bio = state.bio,
                                isHindi = isHi,
                                onBioChange = { viewModel.onBioChange(it) }
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    RegStepFooterButtons(
                        isFirstStep = state.currentStep == 1,
                        isLastStep = state.currentStep == state.totalSteps,
                        isSubmitting = state.isSubmitting || state.isCheckingReferral,
                        isHindi = isHi,
                        onPrevClick = {
                            if (!viewModel.previousStep()) onBackToHub()
                        },
                        onNextOrSubmitClick = {
                            viewModel.nextOrSubmit(onRegistrationSuccess)
                        },
                        skipLabel = if (state.currentStep == 2) {
                            if (isHi) "बिना रेफरल कोड के आगे बढ़ें (Skip)" else "Skip Referral Code & Continue"
                        } else null,
                        onSkipClick = if (state.currentStep == 2) {
                            { viewModel.skipReferralAndAdvance() }
                        } else null
                    )
                }
            }
        }
    }
}
