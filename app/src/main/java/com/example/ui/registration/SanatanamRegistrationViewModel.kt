package com.example.ui.registration

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GenderOption
import com.example.data.PortalUrls
import com.example.data.ReferralValidationResult
import com.example.data.RegistrationDefaults
import com.example.data.RegistrationReceiptData
import com.example.data.RegistrationRepository
import com.example.data.WebpUploadAsset
import com.example.ui.onboarding.AppLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.example.data.RegistrationDraftStore
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SanatanamRegistrationUiState(
    val currentStep: Int = 1,
    val totalSteps: Int = 6,
    val language: AppLanguage = AppLanguage.HI,
    // Step 2: Referral (SNMP-000001 default pre-loaded identically to sanatanam_user.php)
    val referralCode: String = "SNMP-000001",
    val isCheckingReferral: Boolean = false,
    val referrer: ReferralValidationResult? = null,
    val skippedReferral: Boolean = false,
    // Step 3: Personal Details (Name, Gender, DOB)
    val fullName: String = "",
    val selectedGender: GenderOption? = null,
    val dob: String = "",
    // Step 4: Email + 6-digit OTP
    val email: String = "",
    val otpSent: Boolean = false,
    val otpDigits: List<String> = List(6) { "" },
    val otpResendSeconds: Int = 0,
    val emailVerified: Boolean = false,
    val isSendingOtp: Boolean = false,
    val isVerifyingOtp: Boolean = false,
    val otpBannerMessage: String? = null,
    val otpBannerError: Boolean = false,
    // Step 5 & 6: Photos (WebP < 20KB) & Bio
    val profilePhoto: WebpUploadAsset? = null,
    val coverPhoto: WebpUploadAsset? = null,
    val bio: String = "",
    // General
    val isSubmitting: Boolean = false,
    val errorBanner: String? = null
)

class SanatanamRegistrationViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext
    private val repository = RegistrationRepository(appCtx)
    private val _uiState = MutableStateFlow(
        RegistrationDraftStore.loadSanatanamDraft(appCtx) ?: SanatanamRegistrationUiState()
    )
    val uiState: StateFlow<SanatanamRegistrationUiState> = _uiState.asStateFlow()

    private var referralJob: Job? = null
    private var otpTimerJob: Job? = null

    init {
        val code = _uiState.value.referralCode.trim().ifBlank { "SNMP-000001" }
        lookupReferral(code, silent = true)
        viewModelScope.launch {
            @Suppress("OPT_IN_USAGE")
            _uiState.drop(1).debounce(250).collect { st ->
                RegistrationDraftStore.saveSanatanamDraft(appCtx, st)
            }
        }
    }

    fun setInitialLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language) }
    }

    fun selectLanguageAndAdvance(language: AppLanguage) {
        _uiState.update { it.copy(language = language, currentStep = 2, errorBanner = null) }
    }

    fun toggleLanguage() {
        _uiState.update {
            it.copy(language = if (it.language == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI)
        }
    }

    fun onReferralCodeChange(raw: String) {
        val clean = raw.uppercase().trimStart()
        _uiState.update {
            it.copy(
                referralCode = clean,
                skippedReferral = false,
                errorBanner = null,
                referrer = if (clean.length < 6) null else it.referrer
            )
        }
        if (clean.trim().length >= 6) {
            referralJob?.cancel()
            referralJob = viewModelScope.launch {
                delay(320)
                lookupReferral(clean.trim(), silent = true)
            }
        }
    }

    fun lookupReferral(codeOverride: String? = null, silent: Boolean = false) {
        val code = (codeOverride ?: _uiState.value.referralCode).trim().uppercase().ifBlank { "SNMP-000001" }
        _uiState.update { it.copy(referralCode = code, isCheckingReferral = true, errorBanner = null) }
        viewModelScope.launch {
            val res = repository.verifyReferral(PortalUrls.SANATANAM_REGISTER, code)
            _uiState.update { st ->
                st.copy(
                    isCheckingReferral = false,
                    referrer = if (res.valid) res else null,
                    skippedReferral = false,
                    errorBanner = if (!res.valid && !silent) {
                        if (st.language == AppLanguage.HI) "कोड नहीं मिला (Code not found)" else "Code not found"
                    } else null
                )
            }
        }
    }

    fun skipReferralAndAdvance() {
        _uiState.update {
            it.copy(
                skippedReferral = true,
                referrer = null,
                referralCode = "SNMP-000001",
                errorBanner = null,
                currentStep = 3
            )
        }
    }

    fun onFullNameChange(name: String) {
        _uiState.update { it.copy(fullName = name, errorBanner = null) }
    }

    fun onGenderSelect(gender: GenderOption) {
        _uiState.update { it.copy(selectedGender = gender, errorBanner = null) }
    }

    fun onDobSelected(dob: String) {
        _uiState.update { it.copy(dob = dob, errorBanner = null) }
    }

    fun onEmailChange(email: String) {
        _uiState.update {
            it.copy(
                email = email,
                otpSent = false,
                emailVerified = false,
                otpDigits = List(6) { "" },
                otpBannerMessage = null,
                errorBanner = null
            )
        }
    }

    fun onOtpDigitChange(index: Int, rawValue: String) {
        val digitsOnly = rawValue.filter { it.isDigit() }
        _uiState.update { st ->
            val updated = st.otpDigits.toMutableList()
            if (digitsOnly.length > 1) {
                val clipped = digitsOnly.take(6)
                for (i in 0 until 6) {
                    updated[i] = clipped.getOrNull(i)?.toString().orEmpty()
                }
            } else {
                updated[index] = digitsOnly.take(1)
            }
            st.copy(otpDigits = updated, errorBanner = null)
        }
    }

    fun sendEmailOtp() {
        val st = _uiState.value
        val isHi = st.language == AppLanguage.HI
        if (!Patterns.EMAIL_ADDRESS.matcher(st.email.trim()).matches()) {
            _uiState.update {
                it.copy(errorBanner = if (isHi) "कृपया सही ईमेल पता दर्ज करें।" else "Please enter a valid email address.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingOtp = true, otpBannerMessage = null, errorBanner = null) }
            val res = repository.sendEmailOtp(PortalUrls.SANATANAM_REGISTER, st.email, st.fullName)
            _uiState.update {
                it.copy(
                    isSendingOtp = false,
                    otpSent = res.ok || it.otpSent,
                    emailVerified = false,
                    otpDigits = if (res.ok) List(6) { "" } else it.otpDigits,
                    otpBannerMessage = if (res.ok) {
                        if (isHi) "OTP भेज दिया गया" else "OTP sent"
                    } else res.message,
                    otpBannerError = !res.ok
                )
            }
            if (res.ok) {
                startOtpCountdown(60)
            }
        }
    }

    private fun startOtpCountdown(seconds: Int) {
        otpTimerJob?.cancel()
        otpTimerJob = viewModelScope.launch {
            for (sec in seconds downTo 0) {
                _uiState.update { it.copy(otpResendSeconds = sec) }
                if (sec > 0) delay(1000)
            }
        }
    }

    fun verifyEmailOtp() {
        val st = _uiState.value
        val isHi = st.language == AppLanguage.HI
        val otp = st.otpDigits.joinToString("")
        if (otp.length != 6) {
            _uiState.update {
                it.copy(errorBanner = if (isHi) "पूरा 6 अंक का OTP डालें।" else "Enter the complete 6-digit OTP.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingOtp = true, errorBanner = null) }
            val res = repository.verifyEmailOtp(PortalUrls.SANATANAM_REGISTER, st.email, otp)
            _uiState.update {
                it.copy(
                    isVerifyingOtp = false,
                    emailVerified = res.ok,
                    otpBannerMessage = if (res.ok) {
                        if (isHi) "ईमेल सफलतापूर्वक सत्यापित हो गया है!" else "Email verified successfully!"
                    } else res.message,
                    otpBannerError = !res.ok
                )
            }
        }
    }

    fun onProfilePhotoCropped(asset: WebpUploadAsset) {
        _uiState.update { it.copy(profilePhoto = asset, errorBanner = null) }
    }

    fun onCoverPhotoCropped(asset: WebpUploadAsset) {
        _uiState.update { it.copy(coverPhoto = asset, errorBanner = null) }
    }

    fun onBioChange(bio: String) {
        _uiState.update { it.copy(bio = bio.take(160), errorBanner = null) }
    }

    fun applyBioSuggestion(index: Int) {
        val pair = RegistrationDefaults.sanatanamBioSuggestions.getOrNull(index) ?: return
        val text = if (_uiState.value.language == AppLanguage.HI) pair.first else pair.second
        _uiState.update { it.copy(bio = text.take(160), errorBanner = null) }
    }

    fun previousStep(): Boolean {
        val st = _uiState.value
        return if (st.currentStep > 1) {
            _uiState.update { it.copy(currentStep = st.currentStep - 1, errorBanner = null) }
            true
        } else {
            false
        }
    }

    fun nextOrSubmit(onRegistrationSuccess: (RegistrationReceiptData) -> Unit) {
        val st = _uiState.value
        val isHi = st.language == AppLanguage.HI

        when (st.currentStep) {
            1 -> _uiState.update { it.copy(currentStep = 2, errorBanner = null) }
            2 -> {
                if (st.referrer == null && !st.skippedReferral) {
                    val code = st.referralCode.trim().uppercase()
                    if (code.isNotEmpty()) {
                        viewModelScope.launch {
                            _uiState.update { it.copy(isCheckingReferral = true, errorBanner = null) }
                            val res = repository.verifyReferral(PortalUrls.SANATANAM_REGISTER, code)
                            if (res.valid) {
                                _uiState.update {
                                    it.copy(
                                        isCheckingReferral = false,
                                        referrer = res,
                                        currentStep = 3
                                    )
                                }
                            } else {
                                _uiState.update {
                                    it.copy(
                                        isCheckingReferral = false,
                                        referrer = null,
                                        errorBanner = if (isHi) "कोड नहीं मिला (Code not found)" else "Code not found"
                                    )
                                }
                            }
                        }
                    } else {
                        skipReferralAndAdvance()
                    }
                } else {
                    _uiState.update { it.copy(currentStep = 3, errorBanner = null) }
                }
            }
            3 -> {
                val err = validatePersonalStep(st, isHi)
                if (err != null) {
                    _uiState.update { it.copy(errorBanner = err) }
                    return
                }
                _uiState.update { it.copy(currentStep = 4, errorBanner = null) }
            }
            4 -> {
                if (!st.emailVerified) {
                    _uiState.update {
                        it.copy(
                            errorBanner = if (isHi) {
                                "कृपया पहले अपना ईमेल OTP से सत्यापित करें।"
                            } else {
                                "Please verify your email via OTP first."
                            }
                        )
                    }
                    return
                }
                _uiState.update { it.copy(currentStep = 5, errorBanner = null) }
            }
            5 -> {
                if (st.profilePhoto == null) {
                    _uiState.update {
                        it.copy(
                            errorBanner = if (isHi) {
                                "कृपया अपनी 1:1 प्रोफ़ाइल फ़ोटो अपलोड करें।"
                            } else {
                                "Please upload your 1:1 profile photo."
                            }
                        )
                    }
                    return
                }
                _uiState.update { it.copy(currentStep = 6, errorBanner = null) }
            }
            6 -> {
                if (st.coverPhoto == null) {
                    _uiState.update {
                        it.copy(
                            errorBanner = if (isHi) {
                                "कृपया 16:9 कवर फ़ोटो अपलोड करें।"
                            } else {
                                "Please upload a 16:9 cover photo."
                            }
                        )
                    }
                    return
                }
                if (st.bio.trim().length < 5) {
                    _uiState.update {
                        it.copy(
                            errorBanner = if (isHi) {
                                "कृपया अपना बायो लिखें या सुझाव चुनें।"
                            } else {
                                "Please write or pick a bio."
                            }
                        )
                    }
                    return
                }
                submitFinalRegistration(onRegistrationSuccess)
            }
        }
    }

    private fun validatePersonalStep(st: SanatanamRegistrationUiState, isHi: Boolean): String? {
        if (st.fullName.trim().length < 2) {
            return if (isHi) "कृपया अपना पूरा नाम दर्ज करें।" else "Please enter your full name."
        }
        if (st.selectedGender == null) {
            return if (isHi) "कृपया अपना लिंग चुनें।" else "Please select your gender."
        }
        if (st.dob.isBlank()) {
            return if (isHi) "कृपया अपनी जन्म तिथि चुनें।" else "Please select your date of birth."
        }
        return null
    }

    private fun submitFinalRegistration(onRegistrationSuccess: (RegistrationReceiptData) -> Unit) {
        val st = _uiState.value
        val effectiveReferral = if (st.skippedReferral || st.referralCode.isBlank()) {
            "SNMP-000001"
        } else {
            st.referralCode.trim().uppercase()
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorBanner = null) }
            val result = repository.submitSanatanamRegistration(
                languageCode = if (st.language == AppLanguage.HI) "hi" else "en",
                referralCode = effectiveReferral,
                fullName = st.fullName,
                gender = st.selectedGender?.apiValue ?: "male",
                dob = st.dob,
                email = st.email,
                profilePhoto = st.profilePhoto,
                coverPhoto = st.coverPhoto,
                bio = st.bio,
                referrerName = st.referrer?.referrerName?.takeIf { it.isNotBlank() } ?: effectiveReferral
            )
            _uiState.update { it.copy(isSubmitting = false) }
            if (result.ok && result.receipt != null) {
                RegistrationDraftStore.clearSanatanamDraft(appCtx)
                onRegistrationSuccess(result.receipt)
            } else {
                _uiState.update { it.copy(errorBanner = result.message) }
            }
        }
    }

    override fun onCleared() {
        otpTimerJob?.cancel()
        referralJob?.cancel()
        super.onCleared()
    }
}
