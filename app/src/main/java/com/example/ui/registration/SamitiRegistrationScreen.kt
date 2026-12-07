package com.example.ui.registration

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.PortalUrls
import com.example.data.RegistrationReceiptData
import com.example.data.RegistrationRepository
import com.example.data.SanatanamNetworkClient
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.PoppinsFontFamily

private enum class ActiveLocationPicker {
    DISTRICT, TEHSIL, COUNTRY
}

@Composable
fun SamitiRegistrationScreen(
    initialLanguage: AppLanguage,
    onBackToHub: () -> Unit,
    onRegistrationSuccess: (RegistrationReceiptData) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SamitiRegistrationViewModel = viewModel()
) {
    LaunchedEffect(initialLanguage) {
        viewModel.setInitialLanguage(initialLanguage)
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isHi = state.language == AppLanguage.HI
    val context = LocalContext.current
    var activePicker by remember { mutableStateOf<ActiveLocationPicker?>(null) }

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
                    subtitle = if (isHi) "समिति सदस्य पंजीकरण" else "Samiti Member Registration",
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
                        1 -> SamitiStep1Language(
                            selected = state.language,
                            onSelect = { viewModel.selectLanguage(it) }
                        )

                        2 -> SamitiStep2Referral(
                            state = state,
                            isHi = isHi,
                            onCodeChange = { viewModel.onReferralCodeChange(it) },
                            onVerify = { viewModel.verifyReferral() }
                        )

                        3 -> SamitiStep3Sangathan(
                            state = state,
                            isHi = isHi,
                            onSelect = { viewModel.selectSangathan(it) }
                        )

                        4 -> SamitiStep4Personal(
                            state = state,
                            isHi = isHi,
                            onFullNameChange = { viewModel.onFullNameChange(it) },
                            onUsernameChange = { viewModel.onUsernameChange(it) },
                            onGenderSelect = { viewModel.onGenderSelect(it) },
                            onDobSelected = { viewModel.onDobSelected(it) },
                            onPasswordChange = { viewModel.onPasswordChange(it) }
                        )

                        5 -> SamitiStep5EmailMobile(
                            state = state,
                            isHi = isHi,
                            onEmailChange = { viewModel.onEmailChange(it) },
                            onSendOtp = { viewModel.sendEmailOtp() },
                            onOtpChange = { viewModel.onOtpChange(it) },
                            onVerifyOtp = { viewModel.verifyEmailOtp() },
                            onCountryCodeChange = { viewModel.onCountryCodeChange(it) },
                            onMobileChange = { viewModel.onMobileChange(it) },
                            onWhatsappSameToggle = { viewModel.onWhatsappSameToggle(it) },
                            onWhatsappChange = { viewModel.onWhatsappChange(it) }
                        )

                        6 -> SamitiStep6AddressAadhaar(
                            state = state,
                            isHi = isHi,
                            onOpenDistrictPicker = {
                                activePicker = ActiveLocationPicker.DISTRICT
                                viewModel.searchCities(state.districtName)
                            },
                            onOpenTehsilPicker = {
                                activePicker = ActiveLocationPicker.TEHSIL
                                viewModel.searchTehsils(state.tehsilName)
                            },
                            onOpenCountryPicker = {
                                activePicker = ActiveLocationPicker.COUNTRY
                                viewModel.searchCountries("")
                            },
                            onDistrictManualChange = { viewModel.onDistrictManualChange(it) },
                            onTehsilManualChange = { viewModel.onTehsilManualChange(it) },
                            onAddressChange = { viewModel.onAddressChange(it) },
                            onAadhaarChange = { viewModel.onAadhaarNumberChange(it) },
                            onAadhaarFront = { viewModel.onAadhaarFrontCropped(it) },
                            onAadhaarBack = { viewModel.onAadhaarBackCropped(it) }
                        )

                        7 -> SamitiStep7ProfilePhoto(
                            state = state,
                            isHi = isHi,
                            onCropped = { viewModel.onProfilePhotoCropped(it) }
                        )

                        8 -> SamitiStep8CoverAndBio(
                            state = state,
                            isHi = isHi,
                            onCoverCropped = { viewModel.onCoverPhotoCropped(it) },
                            onBioChange = { viewModel.onBioChange(it) }
                        )

                        9 -> SamitiStep9PlanAndPayment(
                            state = state,
                            isHi = isHi,
                            onSelectPlan = { viewModel.selectPlan(it) },
                            onCopyBankName = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Banking Name", state.bankingName))
                                Toast.makeText(
                                    context,
                                    if (isHi) "बैंकिंग नाम कॉपी हो गया!" else "Banking name copied!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onUtrChange = { viewModel.onUtrChange(it) }
                        )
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
                            if (isHi) "बिना रेफरल कोड के आगे बढ़ें (Skip)" else "Continue without Referral Code (Skip)"
                        } else null,
                        onSkipClick = if (state.currentStep == 2) {
                            { viewModel.skipReferralAndAdvance() }
                        } else null
                    )
                }
            }
        }
    }

    activePicker?.let { picker ->
        val title = when (picker) {
            ActiveLocationPicker.DISTRICT -> if (isHi) "शहर / जिला चुनें" else "Select City / District"
            ActiveLocationPicker.TEHSIL -> if (isHi) "तहसील चुनें" else "Select Tehsil"
            ActiveLocationPicker.COUNTRY -> if (isHi) "देश चुनें" else "Select Country"
        }
        LocationSearchDialog(
            title = title,
            query = state.locationQuery,
            items = state.locationResults,
            isLoading = state.isSearchingLocation,
            isHindi = isHi,
            onQueryChange = { q ->
                when (picker) {
                    ActiveLocationPicker.DISTRICT -> viewModel.searchCities(q)
                    ActiveLocationPicker.TEHSIL -> viewModel.searchTehsils(q)
                    ActiveLocationPicker.COUNTRY -> viewModel.searchCountries(q)
                }
            },
            onSelect = { opt ->
                when (picker) {
                    ActiveLocationPicker.DISTRICT -> viewModel.selectDistrict(opt)
                    ActiveLocationPicker.TEHSIL -> viewModel.selectTehsil(opt)
                    ActiveLocationPicker.COUNTRY -> viewModel.selectCountry(opt)
                }
                activePicker = null
            },
            onDismiss = { activePicker = null }
        )
    }
}

@Composable
private fun SamitiStep1Language(
    selected: AppLanguage,
    onSelect: (AppLanguage) -> Unit
) {
    val isHi = selected == AppLanguage.HI
    RegStepTitle(
        title = if (isHi) "भाषा चुनें / Choose Language" else "Choose Language / भाषा चुनें",
        subtitle = if (isHi) {
            "कृपया अपनी पसंदीदा पंजीकरण भाषा चुनें"
        } else {
            "Select your preferred registration language"
        }
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        LanguageChoiceCard(
            title = "हिंदी (Hindi)",
            subtitle = "समिति सदस्यता पंजीकरण हिंदी में पूरा करें",
            selected = selected == AppLanguage.HI,
            onClick = { onSelect(AppLanguage.HI) },
            testTag = "samiti_lang_hi"
        )
        LanguageChoiceCard(
            title = "English",
            subtitle = "Complete Samiti member registration in English",
            selected = selected == AppLanguage.EN,
            onClick = { onSelect(AppLanguage.EN) },
            testTag = "samiti_lang_en"
        )
    }
}

@Composable
internal fun LanguageChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) Color(0xFFFFF4E0) else Color.White,
        border = BorderStroke(if (selected) 2.dp else 1.2.dp, if (selected) RegVermilion else RegBorderGold),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(selectedColor = RegVermilion)
            )
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = RegBrownInk
                    )
                )
                Text(
                    text = subtitle,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 12.sp,
                        color = RegMutedInk
                    )
                )
            }
        }
    }
}

@Composable
private fun SamitiStep2Referral(
    state: SamitiRegistrationUiState,
    isHi: Boolean,
    onCodeChange: (String) -> Unit,
    onVerify: () -> Unit
) {
    RegStepTitle(
        title = if (isHi) "रेफरल कोड (Referral Code)" else "Referral Code",
        subtitle = if (isHi) {
            "डिफ़ॉल्ट समिति रेफरल कोड पहले से भरा है या आप अपना कोड सत्यापित कर सकते हैं।"
        } else {
            "Default referral code is pre-filled, or enter your referrer's code."
        }
    )

    RegTextField(
        value = state.referralCode,
        onValueChange = onCodeChange,
        label = if (isHi) "रेफरल कोड" else "Referral Code",
        placeholder = "SNMP-000001",
        testTag = "samiti_referral_input"
    )

    Button(
        onClick = onVerify,
        enabled = !state.isCheckingReferral,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RegOrange),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("samiti_verify_referral_btn")
    ) {
        if (state.isCheckingReferral) {
            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = if (isHi) "रेफरल सत्यापित करें" else "Verify Referral Code",
            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color.White)
        )
    }

    if (state.referralVerified) {
        val displayMsg = buildString {
            append(if (isHi) "रेफरल कोड मान्य है" else "Referral code verified")
            if (state.referrerName.isNotBlank()) {
                append(" • ${state.referrerName}")
            }
        }
        RegAlertBanner(message = displayMsg, isError = false)
    }
}

@Composable
private fun SamitiStep3Sangathan(
    state: SamitiRegistrationUiState,
    isHi: Boolean,
    onSelect: (String) -> Unit
) {
    RegStepTitle(
        title = if (isHi) "संगठन / समिति चुनें" else "Choose Organization",
        subtitle = if (isHi) {
            "उस संगठन प्रकोष्ठ का चयन करें जिससे आप जुड़ना चाहते हैं"
        } else {
            "Select the Samiti / Sangathan wing you wish to join"
        }
    )

    if (state.isLoadingSangathans) {
        Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = RegOrange)
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.sangathans.forEach { sangathan ->
                val isSelected = state.selectedSangathanId == sangathan.id
                Surface(
                    onClick = { onSelect(sangathan.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) Color(0xFFFFF4E0) else Color.White,
                    border = BorderStroke(
                        if (isSelected) 2.dp else 1.2.dp,
                        if (isSelected) RegVermilion else RegBorderGold
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 64.dp)
                        .testTag("sangathan_${sangathan.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelect(sangathan.id) },
                            colors = RadioButtonDefaults.colors(selectedColor = RegVermilion)
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHi) sangathan.nameHi else sangathan.nameEn,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = RegBrownInk
                                )
                            )
                            if (sangathan.description.isNotBlank()) {
                                Text(
                                    text = sangathan.description,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 11.5.sp,
                                        color = RegMutedInk
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SamitiStep4Personal(
    state: SamitiRegistrationUiState,
    isHi: Boolean,
    onFullNameChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onGenderSelect: (com.example.data.GenderOption) -> Unit,
    onDobSelected: (String) -> Unit,
    onPasswordChange: (String) -> Unit
) {
    RegStepTitle(
        title = if (isHi) "व्यक्तिगत विवरण" else "Personal Details",
        subtitle = if (isHi) "अपना नाम, VIP यूज़रनेम और लॉगिन पासवर्ड सेट करें" else "Set your name, VIP username, and login password"
    )

    RegTextField(
        value = state.fullName,
        onValueChange = onFullNameChange,
        label = if (isHi) "पूरा नाम (Full Name) *" else "Full Name *",
        placeholder = if (isHi) "जैसे: राम कुमार शर्मा" else "e.g. Ram Kumar Sharma",
        testTag = "samiti_fullname_input"
    )

    UsernameCheckerField(
        username = state.username,
        availability = state.usernameAvailability,
        isHindi = isHi,
        onUsernameChange = onUsernameChange,
        testTag = "samiti_username_input"
    )

    GenderSelectorRow(
        selected = state.selectedGender,
        isHindi = isHi,
        onSelect = onGenderSelect
    )

    DobPickerField(
        dob = state.dob,
        isHindi = isHi,
        onDobSelected = onDobSelected
    )

    RegTextField(
        value = state.password,
        onValueChange = onPasswordChange,
        label = if (isHi) "पासवर्ड (Password) *" else "Password *",
        placeholder = if (isHi) "कम से कम 6 अक्षर" else "Min 6 characters",
        isPassword = true,
        testTag = "samiti_password_input"
    )
}

@Composable
private fun SamitiStep5EmailMobile(
    state: SamitiRegistrationUiState,
    isHi: Boolean,
    onEmailChange: (String) -> Unit,
    onSendOtp: () -> Unit,
    onOtpChange: (String) -> Unit,
    onVerifyOtp: () -> Unit,
    onCountryCodeChange: (String) -> Unit,
    onMobileChange: (String) -> Unit,
    onWhatsappSameToggle: (Boolean) -> Unit,
    onWhatsappChange: (String) -> Unit
) {
    RegStepTitle(
        title = if (isHi) "ईमेल OTP और मोबाइल" else "Email OTP & Mobile",
        subtitle = if (isHi) "ईमेल पर OTP भेजकर सत्यापित करें व मोबाइल नंबर दर्ज करें" else "Verify your email via OTP and enter mobile number"
    )

    RegTextField(
        value = state.email,
        onValueChange = onEmailChange,
        label = if (isHi) "ईमेल पता (Email) *" else "Email Address *",
        placeholder = "name@example.com",
        keyboardType = KeyboardType.Email,
        enabled = !state.emailVerified,
        testTag = "samiti_email_input"
    )

    if (!state.emailVerified) {
        Button(
            onClick = onSendOtp,
            enabled = !state.isSendingOtp,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RegOrange),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("samiti_send_otp_btn")
        ) {
            if (state.isSendingOtp) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            } else {
                Icon(imageVector = Icons.Rounded.MarkEmailRead, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = if (state.otpSent) {
                    if (isHi) "OTP पुनः भेजें" else "Resend OTP"
                } else {
                    if (isHi) "ईमेल OTP भेजें" else "Send Email OTP"
                },
                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color.White)
            )
        }

        if (state.otpSent) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    RegTextField(
                        value = state.otpCode,
                        onValueChange = onOtpChange,
                        label = if (isHi) "OTP कोड *" else "OTP Code *",
                        placeholder = "6-digit OTP",
                        keyboardType = KeyboardType.Number,
                        testTag = "samiti_otp_input"
                    )
                }
                Button(
                    onClick = onVerifyOtp,
                    enabled = !state.isVerifyingOtp,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RegSuccessGreen),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 54.dp)
                        .testTag("samiti_verify_otp_btn")
                ) {
                    if (state.isVerifyingOtp) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text(
                            text = if (isHi) "सत्यापित करें" else "Verify",
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                        )
                    }
                }
            }
        }
    }

    if (!state.otpBannerMessage.isNullOrBlank()) {
        RegAlertBanner(message = state.otpBannerMessage, isError = state.otpBannerError)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.width(88.dp)) {
            RegTextField(
                value = state.countryCode,
                onValueChange = onCountryCodeChange,
                label = if (isHi) "कोड" else "Code",
                keyboardType = KeyboardType.Phone,
                testTag = "samiti_country_code_input"
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            RegTextField(
                value = state.mobile,
                onValueChange = onMobileChange,
                label = if (isHi) "मोबाइल नंबर *" else "Mobile Number *",
                placeholder = "10 digits",
                keyboardType = KeyboardType.Phone,
                testTag = "samiti_mobile_input"
            )
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onWhatsappSameToggle(!state.whatsappSameAsMobile) }
    ) {
        Checkbox(
            checked = state.whatsappSameAsMobile,
            onCheckedChange = onWhatsappSameToggle,
            colors = CheckboxDefaults.colors(checkedColor = RegVermilion)
        )
        Text(
            text = if (isHi) "WhatsApp नंबर मोबाइल नंबर जैसा ही है" else "WhatsApp number is same as Mobile",
            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.5.sp, color = RegBrownInk)
        )
    }

    if (!state.whatsappSameAsMobile) {
        RegTextField(
            value = state.whatsapp,
            onValueChange = onWhatsappChange,
            label = if (isHi) "WhatsApp नंबर" else "WhatsApp Number",
            placeholder = "10 digits",
            keyboardType = KeyboardType.Phone,
            testTag = "samiti_whatsapp_input"
        )
    }
}

@Composable
private fun SamitiStep6AddressAadhaar(
    state: SamitiRegistrationUiState,
    isHi: Boolean,
    onOpenDistrictPicker: () -> Unit,
    onOpenTehsilPicker: () -> Unit,
    onOpenCountryPicker: () -> Unit,
    onDistrictManualChange: (String) -> Unit,
    onTehsilManualChange: (String) -> Unit,
    onAddressChange: (String) -> Unit,
    onAadhaarChange: (String) -> Unit,
    onAadhaarFront: (com.example.data.WebpUploadAsset) -> Unit,
    onAadhaarBack: (com.example.data.WebpUploadAsset) -> Unit
) {
    RegStepTitle(
        title = if (isHi) "पता एवं आधार सत्यापन" else "Address & Aadhaar KYC",
        subtitle = if (isHi) {
            "शहर, तहसील, पता तथा 12 अंकों का आधार कार्ड अपलोड करें (WebP ≤20 KB)"
        } else {
            "Select City, Tehsil, Address and upload 12-digit Aadhaar Front & Back (WebP ≤20 KB)"
        }
    )

    // District / City selector + manual input support
    LocationFieldTrigger(
        label = if (isHi) "शहर / जिला (City / District) *" else "City / District *",
        value = state.districtName,
        placeholder = if (isHi) "खोजने के लिए टैप करें" else "Tap to search city/district",
        onClick = onOpenDistrictPicker,
        testTag = "samiti_district_picker"
    )
    RegTextField(
        value = state.districtName,
        onValueChange = onDistrictManualChange,
        label = if (isHi) "या शहर/जिला सीधे लिखें" else "Or type City/District manually",
        testTag = "samiti_district_manual"
    )

    LocationFieldTrigger(
        label = if (isHi) "तहसील (Tehsil)" else "Tehsil",
        value = state.tehsilName,
        placeholder = if (isHi) "खोजने के लिए टैप करें" else "Tap to search tehsil",
        onClick = onOpenTehsilPicker,
        testTag = "samiti_tehsil_picker"
    )
    RegTextField(
        value = state.tehsilName,
        onValueChange = onTehsilManualChange,
        label = if (isHi) "या तहसील लिखें (वैकल्पिक)" else "Or type Tehsil (optional)",
        testTag = "samiti_tehsil_manual"
    )

    LocationFieldTrigger(
        label = if (isHi) "देश (Country) *" else "Country *",
        value = state.countryName,
        placeholder = "India (भारत)",
        onClick = onOpenCountryPicker,
        testTag = "samiti_country_picker"
    )

    RegTextField(
        value = state.address,
        onValueChange = onAddressChange,
        label = if (isHi) "पूरा पता (Full Address) *" else "Full Address *",
        placeholder = if (isHi) "मकान नं., मोहल्ला, ग्राम/नगर, पिनकोड" else "House No, Street, Village/Town, PIN",
        singleLine = false,
        maxLines = 3,
        testTag = "samiti_address_input"
    )

    RegTextField(
        value = state.aadhaarNumber,
        onValueChange = onAadhaarChange,
        label = if (isHi) "आधार नंबर (12 अंक) *" else "Aadhaar Number (12 digits) *",
        placeholder = "123456789012",
        keyboardType = KeyboardType.Number,
        testTag = "samiti_aadhaar_input"
    )

    WebpPhotoUploadCard(
        title = if (isHi) "आधार कार्ड - आगे का भाग *" else "Aadhaar Front *",
        subtitle = if (isHi) "अनुपात 85.6:54 • स्वचालित WebP (≤20 KB)" else "Ratio 85.6:54 • Auto WebP (≤20 KB)",
        asset = state.aadhaarFront,
        previewAspect = 85.6f / 54f,
        outputWidth = 856,
        outputHeight = 540,
        filePrefix = "aadhaar_front",
        isHindi = isHi,
        onCropped = onAadhaarFront,
        testTagPrefix = "samiti_aadhaar_front"
    )

    WebpPhotoUploadCard(
        title = if (isHi) "आधार कार्ड - पीछे का भाग *" else "Aadhaar Back *",
        subtitle = if (isHi) "अनुपात 85.6:54 • स्वचालित WebP (≤20 KB)" else "Ratio 85.6:54 • Auto WebP (≤20 KB)",
        asset = state.aadhaarBack,
        previewAspect = 85.6f / 54f,
        outputWidth = 856,
        outputHeight = 540,
        filePrefix = "aadhaar_back",
        isHindi = isHi,
        onCropped = onAadhaarBack,
        testTagPrefix = "samiti_aadhaar_back"
    )
}

@Composable
private fun LocationFieldTrigger(
    label: String,
    value: String,
    placeholder: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.2.dp, RegBorderGold),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 54.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = RegMutedInk)
                )
                Text(
                    text = value.ifBlank { placeholder },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = if (value.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
                        fontSize = 13.5.sp,
                        color = if (value.isNotBlank()) RegBrownInk else RegMutedInk.copy(alpha = 0.6f)
                    )
                )
            }
            Icon(imageVector = Icons.Rounded.Search, contentDescription = null, tint = RegVermilion)
        }
    }
}

@Composable
private fun SamitiStep7ProfilePhoto(
    state: SamitiRegistrationUiState,
    isHi: Boolean,
    onCropped: (com.example.data.WebpUploadAsset) -> Unit
) {
    RegStepTitle(
        title = if (isHi) "प्रोफ़ाइल फ़ोटो अपलोड करें" else "Upload Profile Photo",
        subtitle = if (isHi) "चौकोर (1:1) अनुपात में क्रॉप करें। फ़ोटो अपने आप WebP (≤20 KB) बनेगी।" else "Crop in 1:1 square ratio. Automatically compressed to WebP (≤20 KB)."
    )

    WebpPhotoUploadCard(
        title = if (isHi) "प्रोफ़ाइल फ़ोटो (1:1) *" else "Profile Photo (1:1) *",
        subtitle = if (isHi) "स्पष्ट चेहरा दिखना चाहिए • 512x512 WebP" else "Clear face portrait • 512x512 WebP",
        asset = state.profilePhoto,
        previewAspect = 1f,
        outputWidth = 512,
        outputHeight = 512,
        filePrefix = "samiti_profile",
        isHindi = isHi,
        onCropped = onCropped,
        testTagPrefix = "samiti_profile_photo"
    )
}

@Composable
private fun SamitiStep8CoverAndBio(
    state: SamitiRegistrationUiState,
    isHi: Boolean,
    onCoverCropped: (com.example.data.WebpUploadAsset) -> Unit,
    onBioChange: (String) -> Unit
) {
    RegStepTitle(
        title = if (isHi) "कवर फ़ोटो और परिचय (Bio)" else "Cover Photo & Bio",
        subtitle = if (isHi) "16:9 कवर फ़ोटो और 160 अक्षरों में अपना परिचय दें।" else "Upload a 16:9 cover photo and add a short bio (max 160 chars)."
    )

    WebpPhotoUploadCard(
        title = if (isHi) "कवर फ़ोटो (16:9) *" else "Cover Photo (16:9) *",
        subtitle = if (isHi) "960x540 • स्वचालित WebP (≤20 KB)" else "960x540 • Auto WebP (≤20 KB)",
        asset = state.coverPhoto,
        previewAspect = 16f / 9f,
        outputWidth = 960,
        outputHeight = 540,
        filePrefix = "samiti_cover",
        isHindi = isHi,
        onCropped = onCoverCropped,
        testTagPrefix = "samiti_cover_photo"
    )

    BioEditorWithTemplates(
        bio = state.bio,
        isHindi = isHi,
        onBioChange = onBioChange
    )
}

@Composable
private fun SamitiStep9PlanAndPayment(
    state: SamitiRegistrationUiState,
    isHi: Boolean,
    onSelectPlan: (String) -> Unit,
    onCopyBankName: () -> Unit,
    onUtrChange: (String) -> Unit
) {
    val context = LocalContext.current
    val age = remember(state.dob) { RegistrationRepository.calculateAgeFromDob(state.dob) }

    RegStepTitle(
        title = if (isHi) "सदस्यता योजना एवं शुल्क भुगतान" else "Membership Plan & Payment",
        subtitle = if (isHi) {
            "आयु ($age वर्ष) के अनुसार योजना चुनें, QR स्कैन करें व UTR दर्ज करें।"
        } else {
            "Age ($age yrs) plans shown below. Scan QR to pay & enter UTR."
        }
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        state.availablePlans.forEach { plan ->
            val selected = state.selectedPlanCode == plan.code
            Surface(
                onClick = { onSelectPlan(plan.code) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) Color(0xFFFFF4E0) else Color.White,
                border = BorderStroke(if (selected) 2.dp else 1.2.dp, if (selected) RegVermilion else RegBorderGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_${plan.code}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = selected,
                        onClick = { onSelectPlan(plan.code) },
                        colors = RadioButtonDefaults.colors(selectedColor = RegVermilion)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        val badge = if (isHi) plan.badgeHi else plan.badgeEn
                        if (badge.isNotBlank()) {
                            Text(
                                text = badge,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    color = RegVermilion
                                )
                            )
                        }
                        Text(
                            text = if (isHi) plan.titleHi else plan.titleEn,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = RegBrownInk
                            )
                        )
                        Text(
                            text = if (isHi) plan.subtitleHi else plan.subtitleEn,
                            style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = RegMutedInk)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "₹${plan.amountInr}",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 17.sp,
                            color = RegVermilion
                        )
                    )
                }
            }
        }
    }

    // Banking Name + Copy
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFFFF7E2),
        border = BorderStroke(1.2.dp, RegBorderGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isHi) "आधिकारिक बैंकिंग नाम:" else "Official Banking Name:",
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 11.sp, color = RegMutedInk)
                )
                Text(
                    text = state.bankingName,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = RegBrownInk
                    )
                )
            }
            OutlinedButton(
                onClick = onCopyBankName,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, RegOrange),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(imageVector = Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = RegVermilion, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (isHi) "कॉपी" else "Copy",
                    style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = RegVermilion)
                )
            }
        }
    }

    // UPI QR Code
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.2.dp, RegBorderGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (isHi) "किसी भी UPI ऐप से भुगतान हेतु स्कैन करें" else "Scan with any UPI App to Pay",
                style = TextStyle(fontFamily = PoppinsFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, color = RegBrownInk),
                textAlign = TextAlign.Center
            )
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(PortalUrls.SAMITI_UPI_QR)
                    .crossfade(false)
                    .build(),
                imageLoader = SanatanamNetworkClient.imageLoader(context),
                contentDescription = "Samiti UPI QR",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(210.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, RegBorderGold, RoundedCornerShape(12.dp))
            )
        }
    }

    RegTextField(
        value = state.utr,
        onValueChange = onUtrChange,
        label = if (isHi) "भुगतान UTR / Transaction ID *" else "Payment UTR / Transaction ID *",
        placeholder = if (isHi) "12 अंकों की UTR / रेफरेंस संख्या" else "Enter 12-digit UTR / Reference ID",
        testTag = "samiti_utr_input"
    )
}
