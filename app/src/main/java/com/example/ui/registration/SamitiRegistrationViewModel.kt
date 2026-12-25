package com.example.ui.registration

import android.app.Application
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GenderOption
import com.example.data.LocationOption
import com.example.data.MembershipPlan
import com.example.data.PortalUrls
import com.example.data.ReferralValidationResult
import com.example.data.RegistrationDefaults
import com.example.data.RegistrationReceiptData
import com.example.data.RegistrationRepository
import com.example.data.SangathanOption
import com.example.data.UsernameAvailability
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

data class SamitiRegistrationUiState(
    val currentStep: Int = 1,
    val totalSteps: Int = 9,
    val language: AppLanguage = AppLanguage.HI,
    // Step 2: Referral
    val referralCode: String = "SNMP-000001",
    val isCheckingReferral: Boolean = false,
    val referralVerified: Boolean = false,
    val referralSkipped: Boolean = false,
    val referrer: ReferralValidationResult? = null,
    val referrerName: String = "",
    val referralStatusMessage: String = "",
    // Step 3: Sangathan
    val sangathans: List<SangathanOption> = RegistrationDefaults.fallbackSangathans,
    val isLoadingSangathans: Boolean = false,
    val selectedSangathanId: String = RegistrationDefaults.fallbackSangathans.first().id,
    val selectedSangathanCode: String = RegistrationDefaults.fallbackSangathans.first().code,
    // Step 4: Personal Details (server generates password for Samiti registration)
    val fullName: String = "",
    val username: String = "",
    val usernameAvailability: UsernameAvailability = UsernameAvailability.IDLE,
    val selectedGender: GenderOption? = null,
    val dob: String = "",
    // Step 5: Email OTP & Mobile
    val email: String = "",
    val otpCode: String = "",
    val otpSent: Boolean = false,
    val emailVerified: Boolean = false,
    val isSendingOtp: Boolean = false,
    val isVerifyingOtp: Boolean = false,
    val otpBannerMessage: String? = null,
    val otpBannerError: Boolean = false,
    val countryCode: String = "+91",
    val mobile: String = "",
    val whatsappSameAsMobile: Boolean = true,
    val whatsapp: String = "",
    // Step 6: Search-Only Location & Aadhaar KYC
    val selectedCountryId: String = "101",
    val countryName: String = "India",
    val selectedStateId: String = "",
    val stateName: String = "",
    val selectedDistrictId: String = "",
    val districtName: String = "",
    val selectedTehsilId: String = "",
    val tehsilName: String = "",
    val districtTehsilsAvailable: Boolean = true,
    val address: String = "",
    val aadhaarNumber: String = "",
    val aadhaarFront: WebpUploadAsset? = null,
    val aadhaarBack: WebpUploadAsset? = null,
    // Location search modal state
    val locationQuery: String = "",
    val locationResults: List<LocationOption> = emptyList(),
    val isSearchingLocation: Boolean = false,
    // Step 7 & 8: Photos & Bio
    val profilePhoto: WebpUploadAsset? = null,
    val coverPhoto: WebpUploadAsset? = null,
    val bio: String = "",
    // Step 9: Real DB Subscription Plans & Payment
    val allLoadedPlans: List<MembershipPlan> = emptyList(),
    val isLoadingPlans: Boolean = false,
    val availablePlans: List<MembershipPlan> = RegistrationDefaults.plansForAge(25),
    val selectedPlanCode: String = RegistrationDefaults.plansForAge(25).first().code,
    val bankingName: String = "SHRI SANATANAM SEVA SAMITI",
    val utr: String = "",
    // General
    val isSubmitting: Boolean = false,
    val errorBanner: String? = null
)

class SamitiRegistrationViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext
    private val repository = RegistrationRepository(appCtx)
    private val _uiState = MutableStateFlow(
        RegistrationDraftStore.loadSamitiDraft(appCtx) ?: SamitiRegistrationUiState()
    )
    val uiState: StateFlow<SamitiRegistrationUiState> = _uiState.asStateFlow()

    private var usernameCheckJob: Job? = null
    private var locationSearchJob: Job? = null

    init {
        loadPlans()
        loadSangathans()
        loadDefaultCountry()
        verifyReferralSilent(_uiState.value.referralCode.trim().ifBlank { "SNMP-000001" })
        viewModelScope.launch {
            @Suppress("OPT_IN_USAGE")
            _uiState.drop(1).debounce(250).collect { st ->
                RegistrationDraftStore.saveSamitiDraft(appCtx, st)
            }
        }
    }

    fun setInitialLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language) }
    }

    fun selectLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language, errorBanner = null) }
    }

    fun selectLanguageAndAdvance(language: AppLanguage) {
        _uiState.update { it.copy(language = language, currentStep = 2, errorBanner = null) }
    }

    fun toggleLanguage() {
        _uiState.update {
            it.copy(language = if (it.language == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI)
        }
    }

    private fun loadPlans() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingPlans = true) }
            val realPlans = repository.fetchSamitiPlans(PortalUrls.SAMITI_REGISTER)
            _uiState.update { state ->
                if (realPlans.isEmpty()) {
                    state.copy(isLoadingPlans = false)
                } else {
                    val age = if (state.dob.isNotBlank()) {
                        RegistrationRepository.calculateAgeFromDob(state.dob)
                    } else 25
                    val filtered = RegistrationRepository.filterSamitiPlansByAge(realPlans, age)
                    val stillValid = filtered.any { it.code == state.selectedPlanCode }
                    state.copy(
                        allLoadedPlans = realPlans,
                        isLoadingPlans = false,
                        availablePlans = filtered,
                        selectedPlanCode = if (stillValid) state.selectedPlanCode else filtered.first().code
                    )
                }
            }
        }
    }

    private fun loadSangathans() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingSangathans = true) }
            val list = repository.fetchSangathans(PortalUrls.SAMITI_REGISTER)
            _uiState.update { state ->
                val current = list.firstOrNull { it.id == state.selectedSangathanId } ?: list.firstOrNull()
                state.copy(
                    sangathans = list,
                    isLoadingSangathans = false,
                    selectedSangathanId = current?.id.orEmpty(),
                    selectedSangathanCode = current?.code.orEmpty()
                )
            }
        }
    }

    private fun loadDefaultCountry() {
        viewModelScope.launch {
            val countries = repository.searchCountries("India")
            val india = countries.firstOrNull {
                it.name.contains("India", ignoreCase = true) ||
                    it.phoneCode.trimStart('+') == "91"
            } ?: countries.firstOrNull()
            if (india != null) {
                _uiState.update { state ->
                    if (state.districtName.isBlank()) {
                        val dial = india.phoneCode.trim().let {
                            if (it.isBlank()) state.countryCode else "+${it.trimStart('+')}"
                        }
                        state.copy(
                            selectedCountryId = india.id,
                            countryName = india.name,
                            countryCode = dial
                        )
                    } else state
                }
            }
        }
    }

    private fun verifyReferralSilent(code: String) {
        viewModelScope.launch {
            val res = repository.verifyReferral(PortalUrls.SAMITI_REGISTER, code)
            if (res.valid) {
                _uiState.update { st ->
                    if (st.referralCode.equals(code, ignoreCase = true)) {
                        st.copy(
                            referralVerified = true,
                            referrer = res,
                            referrerName = res.referrerName,
                            referralStatusMessage = res.message
                        )
                    } else st
                }
            }
        }
    }

    fun onReferralCodeChange(code: String) {
        _uiState.update {
            it.copy(
                referralCode = code.uppercase(),
                referralVerified = false,
                referralSkipped = false,
                referrer = null,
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
                it.copy(errorBanner = if (isHi) "कृपया रेफरल कोड दर्ज करें या Skip चुनें।" else "Please enter referral code or click Skip.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingReferral = true, errorBanner = null) }
            val res = repository.verifyReferral(PortalUrls.SAMITI_REGISTER, code)
            _uiState.update {
                it.copy(
                    isCheckingReferral = false,
                    referralVerified = res.valid,
                    referralSkipped = false,
                    referrer = if (res.valid) res else null,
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
                referrer = null,
                referralStatusMessage = "",
                errorBanner = null,
                currentStep = 3
            )
        }
    }

    fun selectSangathan(id: String) {
        _uiState.update { st ->
            val picked = st.sangathans.firstOrNull { it.id == id }
            st.copy(
                selectedSangathanId = id,
                selectedSangathanCode = picked?.code.orEmpty(),
                errorBanner = null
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
            delay(380)
            val (status, _) = repository.checkUsername(PortalUrls.SAMITI_REGISTER, filtered)
            if (_uiState.value.username == filtered) {
                _uiState.update { it.copy(usernameAvailability = status) }
            }
        }
    }

    fun onGenderSelect(gender: GenderOption) {
        _uiState.update { it.copy(selectedGender = gender, errorBanner = null) }
    }

    fun onDobSelected(dob: String) {
        val age = RegistrationRepository.calculateAgeFromDob(dob)
        _uiState.update { state ->
            val plans = if (state.allLoadedPlans.isNotEmpty()) {
                RegistrationRepository.filterSamitiPlansByAge(state.allLoadedPlans, age)
            } else {
                RegistrationDefaults.plansForAge(age)
            }
            val stillValid = plans.any { it.code == state.selectedPlanCode }
            state.copy(
                dob = dob,
                availablePlans = plans,
                selectedPlanCode = if (stillValid) state.selectedPlanCode else plans.first().code,
                errorBanner = null
            )
        }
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
        _uiState.update { it.copy(otpCode = otp.filter { ch -> ch.isDigit() }.take(6), errorBanner = null) }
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
            val res = repository.sendEmailOtp(PortalUrls.SAMITI_REGISTER, st.email, st.fullName)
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
                it.copy(errorBanner = if (isHi) "कृपया ईमेल पर प्राप्त 6 अंकों का OTP दर्ज करें।" else "Please enter the 6-digit OTP received on email.")
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isVerifyingOtp = true, errorBanner = null) }
            val res = repository.verifyEmailOtp(PortalUrls.SAMITI_REGISTER, st.email, st.otpCode)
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

    fun onCountryCodeChange(code: String) {
        _uiState.update { it.copy(countryCode = code, errorBanner = null) }
    }

    fun onMobileChange(mobile: String) {
        val digits = mobile.filter { it.isDigit() }.take(15)
        _uiState.update {
            it.copy(
                mobile = digits,
                whatsapp = if (it.whatsappSameAsMobile) digits else it.whatsapp,
                errorBanner = null
            )
        }
    }

    fun onWhatsappSameToggle(same: Boolean) {
        _uiState.update {
            it.copy(
                whatsappSameAsMobile = same,
                whatsapp = if (same) it.mobile else it.whatsapp,
                errorBanner = null
            )
        }
    }

    fun onWhatsappChange(whatsapp: String) {
        val digits = whatsapp.filter { it.isDigit() }.take(15)
        _uiState.update { it.copy(whatsapp = digits, errorBanner = null) }
    }

    fun searchCities(query: String) {
        val trimmed = query.trim()
        locationSearchJob?.cancel()
        if (trimmed.length < 2) {
            _uiState.update { it.copy(locationQuery = query, locationResults = emptyList(), isSearchingLocation = false) }
            return
        }
        _uiState.update { it.copy(locationQuery = query, isSearchingLocation = true) }
        locationSearchJob = viewModelScope.launch {
            delay(220)
            val res = repository.searchCities(trimmed)
            _uiState.update { it.copy(locationResults = res, isSearchingLocation = false) }
        }
    }

    fun searchTehsils(query: String) {
        val districtId = _uiState.value.selectedDistrictId
        locationSearchJob?.cancel()
        if (districtId.isBlank()) {
            _uiState.update { it.copy(locationQuery = query, locationResults = emptyList(), isSearchingLocation = false) }
            return
        }
        _uiState.update { it.copy(locationQuery = query, isSearchingLocation = true) }
        locationSearchJob = viewModelScope.launch {
            delay(180)
            val res = repository.searchTehsils(districtId, query)
            _uiState.update { st ->
                st.copy(
                    locationResults = res,
                    isSearchingLocation = false,
                    districtTehsilsAvailable = if (query.isBlank()) res.isNotEmpty() else st.districtTehsilsAvailable
                )
            }
        }
    }

    fun searchCountries(query: String) {
        _uiState.update { it.copy(locationQuery = query, isSearchingLocation = true) }
        locationSearchJob?.cancel()
        locationSearchJob = viewModelScope.launch {
            delay(180)
            val res = repository.searchCountries(query)
            _uiState.update { it.copy(locationResults = res, isSearchingLocation = false) }
        }
    }

    fun selectDistrict(option: LocationOption) {
        _uiState.update { st ->
            st.copy(
                selectedDistrictId = option.id,
                districtName = option.name,
                selectedStateId = option.stateId,
                stateName = option.stateName,
                selectedCountryId = option.countryId.ifBlank { st.selectedCountryId },
                countryName = option.countryName.ifBlank { st.countryName },
                selectedTehsilId = "",
                tehsilName = "",
                districtTehsilsAvailable = true,
                locationQuery = "",
                errorBanner = null
            )
        }
        // Automatically load real tehsils from DB for this district
        searchTehsils("")
    }

    fun selectTehsil(option: LocationOption) {
        _uiState.update {
            it.copy(
                selectedTehsilId = option.id,
                tehsilName = option.name,
                districtTehsilsAvailable = true,
                errorBanner = null
            )
        }
    }

    fun selectCountry(option: LocationOption) {
        _uiState.update { st ->
            val dial = option.phoneCode.trim().let {
                if (it.isBlank()) st.countryCode else "+${it.trimStart('+')}"
            }
            st.copy(
                selectedCountryId = option.id,
                countryName = option.name,
                countryCode = dial,
                errorBanner = null
            )
        }
    }

    fun onAddressChange(addr: String) {
        _uiState.update { it.copy(address = addr, errorBanner = null) }
    }

    fun onAadhaarNumberChange(num: String) {
        val clean = num.filter { it.isDigit() }.take(12)
        _uiState.update { it.copy(aadhaarNumber = clean, errorBanner = null) }
    }

    fun onAadhaarFrontCropped(asset: WebpUploadAsset) {
        _uiState.update { it.copy(aadhaarFront = asset, errorBanner = null) }
    }

    fun onAadhaarBackCropped(asset: WebpUploadAsset) {
        _uiState.update { it.copy(aadhaarBack = asset, errorBanner = null) }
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

    fun selectPlan(code: String) {
        _uiState.update { it.copy(selectedPlanCode = code, errorBanner = null) }
    }

    fun onUtrChange(utr: String) {
        _uiState.update { it.copy(utr = utr.trim(), errorBanner = null) }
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
                        val res = repository.verifyReferral(PortalUrls.SAMITI_REGISTER, st.referralCode)
                        if (res.valid) {
                            _uiState.update {
                                it.copy(
                                    isCheckingReferral = false,
                                    referralVerified = true,
                                    referrer = res,
                                    referrerName = res.referrerName,
                                    referralStatusMessage = res.message,
                                    currentStep = 3
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    isCheckingReferral = false,
                                    referrer = null,
                                    errorBanner = res.message
                                )
                            }
                        }
                    }
                } else {
                    _uiState.update { it.copy(currentStep = 3, errorBanner = null) }
                }
            }
            3 -> {
                if (st.selectedSangathanId.isBlank()) {
                    _uiState.update {
                        it.copy(errorBanner = if (isHi) "कृपया एक संगठन/समिति चुनें।" else "Please select an organization.")
                    }
                    return
                }
                _uiState.update { it.copy(currentStep = 4, errorBanner = null) }
            }
            4 -> {
                val err = validatePersonalStep(st, isHi)
                if (err != null) {
                    _uiState.update { it.copy(errorBanner = err) }
                    return
                }
                _uiState.update { it.copy(currentStep = 5, errorBanner = null) }
            }
            5 -> {
                val err = validateEmailMobileStep(st, isHi)
                if (err != null) {
                    _uiState.update { it.copy(errorBanner = err) }
                    return
                }
                _uiState.update { it.copy(currentStep = 6, errorBanner = null) }
            }
            6 -> {
                val err = validateAddressAadhaarStep(st, isHi)
                if (err != null) {
                    _uiState.update { it.copy(errorBanner = err) }
                    return
                }
                _uiState.update { it.copy(currentStep = 7, errorBanner = null) }
            }
            7 -> {
                if (st.profilePhoto == null) {
                    _uiState.update {
                        it.copy(errorBanner = if (isHi) "कृपया प्रोफ़ाइल फ़ोटो अपलोड व क्रॉप करें।" else "Please upload & crop your profile photo.")
                    }
                    return
                }
                _uiState.update { it.copy(currentStep = 8, errorBanner = null) }
            }
            8 -> {
                if (st.coverPhoto == null) {
                    _uiState.update {
                        it.copy(errorBanner = if (isHi) "कृपया कवर फ़ोटो अपलोड व क्रॉप करें।" else "Please upload & crop your cover photo.")
                    }
                    return
                }
                if (st.bio.trim().length < 5) {
                    _uiState.update {
                        it.copy(errorBanner = if (isHi) "कृपया कम से कम 5 अक्षरों का परिचय (Bio) लिखें।" else "Please enter a bio (at least 5 characters).")
                    }
                    return
                }
                _uiState.update { it.copy(currentStep = 9, errorBanner = null) }
            }
            9 -> submitFinalRegistration(onRegistrationSuccess)
        }
    }

    private fun validatePersonalStep(st: SamitiRegistrationUiState, isHi: Boolean): String? {
        if (st.fullName.trim().length < 2) {
            return if (isHi) "कृपया पूरा नाम दर्ज करें।" else "Please enter your full name."
        }
        if (!RegistrationRepository.isValidUsernameFormat(st.username)) {
            return if (isHi) "मान्य यूज़रनेम दर्ज करें (कम से कम 3 अक्षर: a-z, 0-9, _)।" else "Enter a valid username (min 3 chars: a-z, 0-9, _)."
        }
        if (st.usernameAvailability == UsernameAvailability.CHECKING) {
            return if (isHi) "यूज़रनेम उपलब्धता जाँची जा रही है, कृपया 1 सेकंड प्रतीक्षा करें।" else "Checking username availability, please wait."
        }
        if (st.usernameAvailability == UsernameAvailability.TAKEN) {
            return if (isHi) "यह यूज़रनेम पहले से उपयोग में है। कृपया दूसरा चुनें।" else "This username is already taken. Please choose another."
        }
        if (st.selectedGender == null) {
            return if (isHi) "कृपया लिंग (Gender) चुनें।" else "Please select your gender."
        }
        if (st.dob.isBlank()) {
            return if (isHi) "कृपया जन्म तिथि चुनें।" else "Please select your date of birth."
        }
        return null
    }

    private fun validateEmailMobileStep(st: SamitiRegistrationUiState, isHi: Boolean): String? {
        if (!Patterns.EMAIL_ADDRESS.matcher(st.email.trim()).matches()) {
            return if (isHi) "कृपया मान्य ईमेल पता दर्ज करें।" else "Please enter a valid email address."
        }
        if (!st.emailVerified) {
            return if (isHi) "कृपया आगे बढ़ने से पहले ईमेल OTP सत्यापित करें।" else "Please verify your email OTP before proceeding."
        }
        if (st.mobile.filter { it.isDigit() }.length < 10) {
            return if (isHi) "कृपया मान्य 10 अंकों का मोबाइल नंबर दर्ज करें।" else "Please enter a valid 10-digit mobile number."
        }
        return null
    }

    private fun validateAddressAadhaarStep(st: SamitiRegistrationUiState, isHi: Boolean): String? {
        if (st.selectedDistrictId.isBlank() || st.districtName.isBlank()) {
            return if (isHi) {
                "कृपया डेटाबेस खोज (Search) से अपना शहर / ज़िला चुनें।"
            } else {
                "Please select your City / District from database search."
            }
        }
        if (st.districtTehsilsAvailable && st.selectedTehsilId.isBlank()) {
            return if (isHi) {
                "कृपया डेटाबेस खोज (Search) से अपनी तहसील चुनें।"
            } else {
                "Please select your Tehsil from database search."
            }
        }
        if (st.selectedCountryId.isBlank() || st.countryName.isBlank()) {
            return if (isHi) {
                "कृपया डेटाबेस खोज (Search) से अपना देश चुनें।"
            } else {
                "Please select your Country from database search."
            }
        }
        if (st.address.trim().length < 4) {
            return if (isHi) "कृपया पूरा पता दर्ज करें।" else "Please enter your full address."
        }
        val aadhaarTrim = st.aadhaarNumber.trim()
        if (aadhaarTrim.isNotEmpty() && aadhaarTrim.length != 12) {
            return if (isHi) "कृपया 12 अंकों का वैध आधार नंबर दर्ज करें।" else "Please enter a valid 12-digit Aadhaar number."
        }
        return null
    }

    private fun submitFinalRegistration(onRegistrationSuccess: (RegistrationReceiptData) -> Unit) {
        val st = _uiState.value
        val isHi = st.language == AppLanguage.HI
        val plan = st.availablePlans.firstOrNull { it.code == st.selectedPlanCode }
            ?: st.availablePlans.firstOrNull()
        if (plan == null) {
            _uiState.update {
                it.copy(errorBanner = if (isHi) "कृपया सदस्यता योजना चुनें।" else "Please select a membership plan.")
            }
            return
        }
        if (st.utr.trim().length < 6) {
            _uiState.update {
                it.copy(errorBanner = if (isHi) "कृपया भुगतान का मान्य UTR / Transaction ID दर्ज करें।" else "Please enter a valid payment UTR / Transaction ID.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, errorBanner = null) }
            val result = repository.submitSamitiRegistration(
                languageCode = if (st.language == AppLanguage.HI) "hi" else "en",
                referralCode = if (st.referralSkipped) "" else st.referralCode,
                sangathanId = st.selectedSangathanId,
                sangathanCode = st.selectedSangathanCode,
                fullName = st.fullName,
                username = st.username,
                gender = st.selectedGender?.apiValue ?: "male",
                dob = st.dob,
                email = st.email,
                countryCode = st.countryCode,
                mobile = st.mobile,
                whatsapp = if (st.whatsappSameAsMobile) st.mobile else st.whatsapp,
                countryId = st.selectedCountryId,
                stateId = st.selectedStateId,
                districtId = st.selectedDistrictId,
                tehsilId = st.selectedTehsilId,
                countryName = st.countryName,
                stateName = st.stateName,
                districtName = st.districtName,
                tehsilName = st.tehsilName,
                address = st.address,
                aadhaarNumber = st.aadhaarNumber,
                aadhaarFront = st.aadhaarFront,
                aadhaarBack = st.aadhaarBack,
                profilePhoto = st.profilePhoto,
                coverPhoto = st.coverPhoto,
                bio = st.bio,
                planId = plan.id,
                planCode = plan.code,
                utr = st.utr,
                referrerName = st.referrerName
            )
            _uiState.update { it.copy(isSubmitting = false) }
            if (result.ok && result.receipt != null) {
                RegistrationDraftStore.clearSamitiDraft(appCtx)
                onRegistrationSuccess(result.receipt)
            } else {
                _uiState.update { it.copy(errorBanner = result.message) }
            }
        }
    }
}
