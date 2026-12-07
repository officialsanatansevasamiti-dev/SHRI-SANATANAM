package com.example.ui.registration

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GenderOption
import com.example.data.PortalUrls
import com.example.data.RegistrationReceiptData
import com.example.data.RegistrationRepository
import com.example.data.UsernameAvailability
import com.example.data.WebpUploadAsset
import com.example.ui.onboarding.AppLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SanatanamRegistrationUiState(
    val currentStep: Int = 1,
    val totalSteps: Int = 6,
    val language: AppLanguage = AppLanguage.HI,
    // Step 2: Referral
    val referralCode: String = "",
    val isCheckingReferral: Boolean = false,
    val referralVerified: Boolean = false,
    val referralSkipped: Boolean = false,
    val referrerName: String = "",
    val referralStatusMessage: String = "",
    // Step 3: Personal Details (Mandatory Custom Username)
    val fullName: String = "",
    val username: String = "",
    val usernameAvailability: UsernameAvailability = UsernameAvailability.IDLE,
    val selectedGender: GenderOption? = null,
    val dob: String = "",
    val password: String = "",
    // Step 4: Email + OTP & Optional Mobile
    val email: String = "",
    val otpCode: String = "",
    val otpSent: Boolean = false,
    val emailVerified: Boolean = false,
    val isSendingOtp: Boolean = false,
    val isVerifyingOtp: Boolean = false,
    val otpBannerMessage: String? = null,
    val otpBannerError: Boolean = false,
    val mobile: String = "",
    // Step 5 & 6: Photos & Bio
    val profilePhoto: WebpUploadAsset? = null,
    val coverPhoto: WebpUploadAsset? = null,
    val bio: String = "",
    // General
    val isSubmitting: Boolean = false,
    val errorBanner: String? = null
)

class SanatanamRegistrationViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = RegistrationRepository(application.applicationContext)
    private val _uiState = MutableStateFlow(SanatanamRegistrationUiState())
    val uiState: StateFlow<SanatanamRegistrationUiState> = _uiState.asStateFlow()

    private var usernameCheckJob: Job? = null

    fun setInitialLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language) }
    }

    fun selectLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language, errorBanner = null) }
    }

    fun toggleLanguage() {
        _uiState.update {
            it.copy(language = if (it.language == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI)
        }
    }

    fun onReferralCodeChange(code: String) {
        _uiState.update {
            it.copy(
                referralCode = code.uppercase(),
                referralVerified = false,
                referralSkipped = false,
                referrerName = "",
                referralStatusMessage = "",
                errorBanner = null
            )
        }
    }

    fun verifyReferral() {
        val code = _uiState.value.referralCode.trim()
        val isHi = _uiState.value.language == AppLanguage.HI
        if (code.isBlank()) {
            _uiState.update {
                it.copy(errorBanner = if (isHi) "कृपया रेफरल कोड दर्ज करें या Skip करें।" else "Please enter a referral code or tap Skip.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingReferral = true, errorBanner = null) }
            val res = repository.verifyReferral(PortalUrls.SANATANAM_REGISTER, code)
            _uiState.update {
                it.copy(
                    isCheckingReferral = false,
                    referralVerified = res.valid,
                    referralSkipped = false,
                    referrerName = res.referrerName,
                    referralStatusMessage = res.message,
                    errorBanner = if (res.valid) null else res.message
                )
            }
        }
    }

    fun skipReferralAndAdvance() {
        _uiState.update {
            it.copy(
                referralSkipped = true,
                referralVerified = false,
                referralStatusMessage = "",
                errorBanner = null,
                currentStep = 3
            )
        }
    }

    fun onFullNameChange(name: String) {
        _uiState.update { it.copy(fullName = name, errorBanner = null) }
    }

    fun onUsernameChange(raw: String) {
        val filtered = raw.lowercase().replace(Regex("[^a-z0-9_]"), "")
        _uiState.update { it.copy(username = filtered, errorBanner = null) }
        usernameCheckJob?.cancel()
        if (filtered.isEmpty()) {
            _uiState.update { it.copy(usernameAvailability = UsernameAvailability.IDLE) }
            return
        }
        if (filtered.length < 3) {
            _uiState.update { it.copy(usernameAvailability = UsernameAvailability.TOO_SHORT) }
            return
        }
        if (!RegistrationRepository.isValidUsernameFormat(filtered)) {
            _uiState.update { it.copy(usernameAvailability = UsernameAvailability.INVALID_CHARS) }
            return
        }
        _uiState.update { it.copy(usernameAvailability = UsernameAvailability.CHECKING) }
        usernameCheckJob = viewModelScope.launch {
            delay(420)
            val (status, _) = repository.checkUsername(PortalUrls.SANATANAM_REGISTER, filtered)
            if (_uiState.value.username == filtered) {
                _uiState.update { it.copy(usernameAvailability = status) }
            }
        }
    }

    fun onGenderSelect(gender: GenderOption) {
        _uiState.update { it.copy(selectedGender = gender, errorBanner = null) }
    }

    fun onDobSelected(dob: String) {
        _uiState.update { it.copy(dob = dob, errorBanner = null) }
    }

    fun onPasswordChange(pw: String) {
        _uiState.update { it.copy(password = pw, errorBanner = null) }
    }

    fun onEmailChange(email: String) {
        _uiState.update {
            it.copy(
                email = email,
                otpSent = false,
                emailVerified = false,
                otpCode = "",
                otpBannerMessage = null,
                errorBanner = null
            )
        }
    }

    fun onOtpChange(otp: String) {
        _uiState.update { it.copy(otpCode = otp.filter { ch -> ch.isDigit() }.take(8), errorBanner = null) }
    }

    fun sendEmailOtp() {
        val st = _uiState.value
        val isHi = st.language == AppLanguage.HI
        if (!Patterns.EMAIL_ADDRESS.matcher(st.email.trim()).matches()) {
            _uiState.update {
                it.copy(errorBanner = if (isHi) "कृपया मान्य ईमेल पता दर्ज करें।" else "Please enter a valid email address.")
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
                    otpBannerMessage = res.message,
                    otpBannerError = !res.ok
                )
            }
        }
    }

    fun verifyEmailOtp() {
        val st = _uiState.value
        val isHi = st.language == AppLanguage.HI
        if (st.otpCode.trim().length < 4) {
            _uiState.update {
                it.copy(errorBanner = if (isHi) "कृपया ईमेल पर प्राप्त OTP दर्ज करें।" else "Please enter the OTP received on email.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingOtp = true, errorBanner = null) }
            val res = repository.verifyEmailOtp(PortalUrls.SANATANAM_REGISTER, st.email, st.otpCode)
            _uiState.update {
                it.copy(
                    isVerifyingOtp = false,
                    emailVerified = res.ok,
                    otpBannerMessage = res.message,
                    otpBannerError = !res.ok
                )
            }
        }
    }

    fun onMobileChange(mobile: String) {
        val digits = mobile.filter { it.isDigit() || it == '+' }.take(15)
        _uiState.update { it.copy(mobile = digits, errorBanner = null) }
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
                if (st.referralCode.isNotBlank() && !st.referralVerified && !st.referralSkipped) {
                    viewModelScope.launch {
                        _uiState.update { it.copy(isCheckingReferral = true, errorBanner = null) }
                        val res = repository.verifyReferral(PortalUrls.SANATANAM_REGISTER, st.referralCode)
                        if (res.valid) {
                            _uiState.update {
                                it.copy(
                                    isCheckingReferral = false,
                                    referralVerified = true,
                                    referrerName = res.referrerName,
                                    referralStatusMessage = res.message,
                                    currentStep = 3
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(isCheckingReferral = false, errorBanner = res.message)
                            }
                        }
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
                if (!Patterns.EMAIL_ADDRESS.matcher(st.email.trim()).matches()) {
                    _uiState.update {
                        it.copy(errorBanner = if (isHi) "कृपया मान्य ईमेल पता दर्ज करें।" else "Please enter a valid email address.")
                    }
                    return
                }
                if (!st.emailVerified) {
                    _uiState.update {
                        it.copy(errorBanner = if (isHi) "कृपया ईमेल OTP सत्यापित करें।" else "Please verify your email OTP.")
                    }
                    return
                }
                _uiState.update { it.copy(currentStep = 5, errorBanner = null) }
            }
            5 -> {
                if (st.profilePhoto == null) {
                    _uiState.update {
                        it.copy(errorBanner = if (isHi) "कृपया प्रोफ़ाइल फ़ोटो अपलोड व क्रॉप करें।" else "Please upload & crop your profile photo.")
                    }
                    return
                }
                _uiState.update { it.copy(currentStep = 6, errorBanner = null) }
            }
            6 -> {
                if (st.coverPhoto == null) {
                    _uiState.update {
                        it.copy(errorBanner = if (isHi) "कृपया कवर फ़ोटो अपलोड व क्रॉप करें।" else "Please upload & crop your cover photo.")
                    }
                    return
                }
                if (st.bio.trim().length < 5) {
                    _uiState.update {
                        it.copy(errorBanner = if (isHi) "कृपया कम से कम 5 अक्षरों का परिचय (Bio) लिखें।" else "Please enter your bio (min 5 characters).")
                    }
                    return
                }
                submitFinalRegistration(onRegistrationSuccess)
            }
        }
    }

    private fun validatePersonalStep(st: SanatanamRegistrationUiState, isHi: Boolean): String? {
        if (st.fullName.trim().length < 2) {
            return if (isHi) "कृपया पूरा नाम दर्ज करें।" else "Please enter your full name."
        }
        // Custom Username is STRICTLY MANDATORY on Shri Sanatanam registration
        if (st.username.trim().isEmpty()) {
            return if (isHi) "कृपया अपना कस्टम यूज़रनेम (Username) अवश्य जोड़ें।" else "Custom username is mandatory."
        }
        if (!RegistrationRepository.isValidUsernameFormat(st.username)) {
            return if (isHi) "मान्य यूज़रनेम लिखें (कम से कम 3 अक्षर: a-z, 0-9, _)।" else "Enter a valid username (min 3 chars: a-z, 0-9, _)."
        }
        if (st.usernameAvailability == UsernameAvailability.TAKEN) {
            return if (isHi) "यह यूज़रनेम पहले से उपयोग में है। कृपया नया यूज़रनेम चुनें।" else "Username already taken. Please choose another."
        }
        if (st.selectedGender == null) {
            return if (isHi) "कृपया लिंग (Gender) चुनें।" else "Please select your gender."
        }
        if (st.dob.isBlank()) {
            return if (isHi) "कृपया जन्म तिथि चुनें।" else "Please select your date of birth."
        }
        if (st.password.length < 6) {
            return if (isHi) "पासवर्ड कम से कम 6 अक्षरों का होना चाहिए।" else "Password must be at least 6 characters."
        }
        return null
    }

    private fun submitFinalRegistration(onRegistrationSuccess: (RegistrationReceiptData) -> Unit) {
        val st = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorBanner = null) }
            val result = repository.submitSanatanamRegistration(
                languageCode = if (st.language == AppLanguage.HI) "hi" else "en",
                referralCode = if (st.referralSkipped) "" else st.referralCode,
                fullName = st.fullName,
                username = st.username,
                gender = st.selectedGender?.apiValue ?: "male",
                dob = st.dob,
                password = st.password,
                email = st.email,
                mobile = st.mobile,
                profilePhoto = st.profilePhoto,
                coverPhoto = st.coverPhoto,
                bio = st.bio,
                referrerName = st.referrerName
            )
            _uiState.update { it.copy(isSubmitting = false) }
            if (result.ok && result.receipt != null) {
                onRegistrationSuccess(result.receipt)
            } else {
                _uiState.update { it.copy(errorBanner = result.message) }
            }
        }
    }
}
