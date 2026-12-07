package com.example.data

enum class RegistrationType {
    SAMITI,
    SANATANAM
}

enum class UsernameAvailability {
    IDLE,
    TOO_SHORT,
    INVALID_CHARS,
    CHECKING,
    AVAILABLE,
    TAKEN,
    ERROR
}

enum class GenderOption(val apiValue: String, val labelHi: String, val labelEn: String) {
    MALE("male", "पुरुष", "Male"),
    FEMALE("female", "महिला", "Female"),
    OTHER("other", "अन्य", "Other")
}

data class ReferralValidationResult(
    val valid: Boolean,
    val code: String,
    val identity: String = code,
    val username: String = "",
    val referrerName: String = "",
    val role: String = "",
    val photoUrl: String = "",
    val isDefaultFallback: Boolean = false,
    val message: String = ""
)

data class SangathanOption(
    val id: String,
    val nameHi: String,
    val nameEn: String,
    val logoUrl: String = "",
    val description: String = "",
    val code: String = ""
)

data class LocationOption(
    val id: String,
    val name: String,
    val subLabel: String = "",
    val stateName: String = "",
    val stateId: String = "",
    val countryId: String = "",
    val countryName: String = "",
    val phoneCode: String = "",
    val nameHi: String = ""
)

data class MembershipPlan(
    val code: String,
    val titleHi: String,
    val titleEn: String,
    val subtitleHi: String,
    val subtitleEn: String,
    val amountInr: Int,
    val isStudentPlan: Boolean = false,
    val badgeHi: String = "",
    val badgeEn: String = "",
    val id: Int = 0,
    val membershipType: String = "",
    val validityType: String = "",
    val ageLimitMax: Int? = null,
    val badgeIcon: String = ""
)

data class WebpUploadAsset(
    val filePath: String,
    val sizeBytes: Int,
    val label: String = "",
    val sourceUri: String = ""
) {
    val sizeKbText: String
        get() = String.format(java.util.Locale.US, "%.1f KB", sizeBytes / 1024.0)
}

data class RegistrationReceiptData(
    val fullName: String,
    val username: String,
    val email: String,
    val password: String,
    val mobile: String = "",
    val registeredBy: String = "SHRI SANATANAM",
    val dateText: String = "",
    val profilePhotoPathOrUrl: String = PortalUrls.FALLBACK_LOGO,
    val registrationType: RegistrationType = RegistrationType.SANATANAM,
    val receiptUrl: String = PortalUrls.RECEIPT_PAGE,
    val serverMessage: String = "",
    val applicationCode: String = "",
    val identity: String = ""
)

data class RegistrationSubmitResult(
    val ok: Boolean,
    val message: String,
    val receipt: RegistrationReceiptData? = null
)

object RegistrationDefaults {
    val sanatanamBioSuggestions: List<Pair<String, String>> = listOf(
        "🚩 धर्म, संस्कृति और संस्कार के शाश्वत पथ का पथिक। जय श्री सनातनम्!" to
            "🚩 Walking the eternal path of Dharma, Culture & Sanskar. Jai Shri Sanatanam!",
        "🙏 सनातन धर्म की सेवा, गौ-रक्षा एवं मानव कल्याण के लिए समर्पित।" to
            "🙏 Dedicated to the service of Sanatan Dharma and universal well-being.",
        "✨ सत्य, प्रेम, करुणा और आध्यात्मिक जागृति की पावन यात्रा पर।" to
            "✨ On a sacred journey of truth, devotion, and spiritual awakening.",
        "🕉️ वसुधैव कुटुम्बकम् — संपूर्ण विश्व एक परिवार है।" to
            "🕉️ Vasudhaiva Kutumbakam — The whole world is one family.",
        "🪔 पूज्य गुरुदेव के आशीर्वाद से सनातन संस्कृति के प्रचार-प्रसार में संलग्न।" to
            "🪔 Spreading the timeless wisdom of Sanatan culture with Guru's grace.",
        "🌸 धर्मो रक्षति रक्षितः — जो धर्म की रक्षा करता है, धर्म उसकी रक्षा करता है।" to
            "🌸 Dharmo Rakshati Rakshitah — Dharma protects those who protect it."
    )

    val bioTemplatesHi = sanatanamBioSuggestions.map { it.first }

    val bioTemplatesEn = sanatanamBioSuggestions.map { it.second }

    fun plansForAge(ageYears: Int): List<MembershipPlan> {
        val isStudent = ageYears in 5..24
        return if (isStudent) {
            listOf(
                MembershipPlan(
                    code = "student_annual",
                    titleHi = "विद्यार्थी सनातन सदस्यता",
                    titleEn = "Student Sanatan Membership",
                    subtitleHi = "आयु 24 वर्ष या कम विद्यार्थियों के लिए विशेष वार्षिक योजना",
                    subtitleEn = "Special annual plan for students aged 24 or below",
                    amountInr = 101,
                    isStudentPlan = true,
                    badgeHi = "विद्यार्थी विशेष",
                    badgeEn = "Student Special"
                ),
                MembershipPlan(
                    code = "samiti_yuvak",
                    titleHi = "युवा सक्रिय कार्यकर्ता योजना",
                    titleEn = "Youth Active Member Plan",
                    subtitleHi = "समिति की सामाजिक व सांस्कृतिक गतिविधियों में सक्रिय सहभागिता",
                    subtitleEn = "Active participation in Samiti social & cultural drives",
                    amountInr = 251,
                    isStudentPlan = true
                ),
                MembershipPlan(
                    code = "samiti_aajeevan",
                    titleHi = "आजीवन सनातन संरक्षक",
                    titleEn = "Lifetime Sanatan Patron",
                    subtitleHi = "आजीवन समिति सदस्यता एवं विशेष प्रमाणपत्र",
                    subtitleEn = "Lifetime Samiti membership & official recognition",
                    amountInr = 1100,
                    isStudentPlan = false,
                    badgeHi = "सर्वश्रेष्ठ",
                    badgeEn = "Recommended"
                )
            )
        } else {
            listOf(
                MembershipPlan(
                    code = "adult_annual",
                    titleHi = "सामान्य समिति सदस्यता (वार्षिक)",
                    titleEn = "Regular Samiti Membership (Annual)",
                    subtitleHi = "वयस्क नागरिकों हेतु वार्षिक समिति सदस्यता योजना",
                    subtitleEn = "Annual Samiti membership plan for adults",
                    amountInr = 251,
                    isStudentPlan = false,
                    badgeHi = "लोकप्रिय",
                    badgeEn = "Popular"
                ),
                MembershipPlan(
                    code = "samiti_seva",
                    titleHi = "विशिष्ट सेवा सदस्यता",
                    titleEn = "Distinguished Seva Membership",
                    subtitleHi = "गौशाला, ग्रंथालय एवं जनकल्याण प्रकल्पों में विशेष सहयोग",
                    subtitleEn = "Direct support for Gaushala, Granthalay & welfare drives",
                    amountInr = 501,
                    isStudentPlan = false
                ),
                MembershipPlan(
                    code = "samiti_aajeevan",
                    titleHi = "आजीवन सनातन संरक्षक",
                    titleEn = "Lifetime Sanatan Patron",
                    subtitleHi = "आजीवन समिति सदस्यता एवं विशेष डिजिटल पहचान पत्र",
                    subtitleEn = "Lifetime Samiti membership & official digital ID",
                    amountInr = 1100,
                    isStudentPlan = false,
                    badgeHi = "सर्वश्रेष्ठ",
                    badgeEn = "Best Value"
                )
            )
        }
    }

    val fallbackSangathans = listOf(
        SangathanOption(
            id = "sanatan_seva_samiti",
            nameHi = "सनातन सेवा समिति",
            nameEn = "Sanatan Seva Samiti",
            description = "धर्म • संस्कृति • संस्कार • समाजसेवा"
        ),
        SangathanOption(
            id = "gau_raksha_prakoshth",
            nameHi = "गौ रक्षा एवं सेवा प्रकोष्ठ",
            nameEn = "Gau Raksha & Seva Wing",
            description = "गौ संरक्षण एवं स्वावलंबन"
        ),
        SangathanOption(
            id = "yuva_sanatan_vahini",
            nameHi = "युवा सनातन वाहिनी",
            nameEn = "Yuva Sanatan Vahini",
            description = "युवा जागरण एवं राष्ट्र निर्माण"
        ),
        SangathanOption(
            id = "matri_shakti_mandal",
            nameHi = "मातृ शक्ति सेवा मंडल",
            nameEn = "Matri Shakti Seva Mandal",
            description = "संस्कार एवं महिला सशक्तिकरण"
        )
    )

    val fallbackCountries = listOf(
        LocationOption(id = "IN", name = "India (भारत)"),
        LocationOption(id = "NP", name = "Nepal (नेपाल)"),
        LocationOption(id = "US", name = "United States"),
        LocationOption(id = "GB", name = "United Kingdom"),
        LocationOption(id = "AE", name = "United Arab Emirates"),
        LocationOption(id = "CA", name = "Canada"),
        LocationOption(id = "AU", name = "Australia")
    )
}
