package com.example.data

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * 8 Sacred Isht Devta Logo Choices hosted on shrisanatanam.com.
 */
enum class IshtDevtaOption(
    val code: String,
    val hindiName: String,
    val englishName: String,
    val titleBadge: String,
    val taglineHi: String,
    val logoUrl: String
) {
    KRISHNA(
        code = "KRISHNA",
        hindiName = "श्री कृष्ण",
        englishName = "Shri Krishna",
        titleBadge = "SANATANAM + श्री कृष्ण",
        taglineHi = "योगेश्वर श्री कृष्ण कृपा",
        logoUrl = "https://shrisanatanam.com/app/logos/krishna.png"
    ),
    RADHA(
        code = "RADHA",
        hindiName = "श्री राधा",
        englishName = "Shri Radha",
        titleBadge = "SANATANAM + श्री राधा",
        taglineHi = "वृन्दावन राधा रानी कृपा",
        logoUrl = "https://shrisanatanam.com/app/logos/radha.png"
    ),
    RAM(
        code = "RAM",
        hindiName = "श्री राम",
        englishName = "Shri Ram",
        titleBadge = "SANATANAM + श्री राम",
        taglineHi = "मर्यादा पुरुषोत्तम श्री राम",
        logoUrl = "https://shrisanatanam.com/app/logos/ram.png"
    ),
    SHIV(
        code = "SHIV",
        hindiName = "भगवान शिव",
        englishName = "Bhagwan Shiv",
        titleBadge = "SANATANAM + भगवान शिव",
        taglineHi = "महादेव आशुतोष कृपा",
        logoUrl = "https://shrisanatanam.com/app/logos/shiv.png"
    ),
    DURGA(
        code = "DURGA",
        hindiName = "माँ दुर्गा",
        englishName = "Maa Durga",
        titleBadge = "SANATANAM + माँ दुर्गा",
        taglineHi = "आदिशक्ति माँ दुर्गा रक्षा",
        logoUrl = "https://shrisanatanam.com/app/logos/durga.png"
    ),
    KALI(
        code = "KALI",
        hindiName = "माँ काली",
        englishName = "Maa Kali",
        titleBadge = "SANATANAM + माँ काली",
        taglineHi = "माँ काली शक्ति व अभय",
        logoUrl = "https://shrisanatanam.com/app/logos/kali.png"
    ),
    GANESH(
        code = "GANESH",
        hindiName = "श्री गणेश",
        englishName = "Shri Ganesh",
        titleBadge = "SANATANAM + श्री गणेश",
        taglineHi = "विघ्नहर्ता श्री गणेश मंगल",
        logoUrl = "https://shrisanatanam.com/app/logos/ganesh.png"
    ),
    HANUMAN(
        code = "HANUMAN",
        hindiName = "श्री हनुमान",
        englishName = "Shri Hanuman",
        titleBadge = "SANATANAM + श्री हनुमान",
        taglineHi = "संकटमोचन श्री हनुमान बल",
        logoUrl = "https://shrisanatanam.com/app/logos/hanuman.png"
    );

    companion object {
        fun fromCodeOrUrl(codeOrUrl: String?): IshtDevtaOption? {
            val clean = codeOrUrl?.trim().orEmpty()
            if (clean.isEmpty() || clean.equals("DEFAULT", ignoreCase = true) || clean.equals("NONE", ignoreCase = true)) {
                return null
            }
            val normalizedUrl = normalizeBrandDomainUrl(clean).lowercase(Locale.ROOT)
            val upper = clean.uppercase(Locale.ROOT)
            return entries.firstOrNull { option ->
                option.code == upper ||
                    option.hindiName == clean ||
                    option.englishName.equals(clean, ignoreCase = true) ||
                    normalizedUrl == option.logoUrl.lowercase(Locale.ROOT) ||
                    normalizedUrl.endsWith("/${option.code.lowercase(Locale.ROOT)}.png")
            }
        }

        fun normalizeBrandDomainUrl(rawUrl: String): String {
            return rawUrl.trim()
                .replace("shrisanatananam.com", "shrisanatanam.com", ignoreCase = true)
        }
    }
}

/**
 * Exact 7 Verified Membership Plans eligible for Isht Devta Personalized Logo System.
 */
enum class EligibleMembershipPlan(
    val officialTitle: String,
    val categorySubtitleHi: String,
    val codeAliases: Set<String>,
    val titleTokens: List<String>
) {
    SILVER_MONTHLY_VERIFIED(
        officialTitle = "SANATANAM SILVER MONTHLY VERIFIED",
        categorySubtitleHi = "साधारण सदस्य – ₹30.00",
        codeAliases = setOf(
            "SANATANAM_SILVER_MONTHLY_VERIFIED",
            "SANATANAM SILVER MONTHLY VERIFIED",
            "SILVER_MONTHLY_VERIFIED",
            "SILVER_MONTHLY",
            "SILVER_VERIFIED_MONTHLY"
        ),
        titleTokens = listOf("SILVER", "MONTHLY", "VERIFIED")
    ),
    SILVER_YEARLY_VERIFIED(
        officialTitle = "SANATANAM SILVER YEARLY VERIFIED",
        categorySubtitleHi = "साधारण सदस्य – ₹300.00",
        codeAliases = setOf(
            "SANATANAM_SILVER_YEARLY_VERIFIED",
            "SANATANAM SILVER YEARLY VERIFIED",
            "SILVER_YEARLY_VERIFIED",
            "SILVER_YEARLY",
            "SILVER_ANNUAL_VERIFIED",
            "SILVER_VERIFIED_YEARLY"
        ),
        titleTokens = listOf("SILVER", "YEARLY", "VERIFIED")
    ),
    GOLD_LIFETIME_VERIFIED(
        officialTitle = "SANATANAM GOLD LIFETIME VERIFIED",
        categorySubtitleHi = "आजीवन सदस्य – ₹2100.00",
        codeAliases = setOf(
            "SANATANAM_GOLD_LIFETIME_VERIFIED",
            "SANATANAM GOLD LIFETIME VERIFIED",
            "GOLD_LIFETIME_VERIFIED",
            "GOLD_LIFETIME",
            "GOLD_VERIFIED"
        ),
        titleTokens = listOf("GOLD", "LIFETIME", "VERIFIED")
    ),
    BHAGWA_VERIFIED(
        officialTitle = "SANATANAM BHAGWA VERIFIED",
        categorySubtitleHi = "संरक्षण सदस्य – ₹3100.00",
        codeAliases = setOf(
            "SANATANAM_BHAGWA_VERIFIED",
            "SANATANAM BHAGWA VERIFIED",
            "BHAGWA_VERIFIED",
            "BHAGWA",
            "SANRAKSHAN_BHAGWA_VERIFIED"
        ),
        titleTokens = listOf("BHAGWA", "VERIFIED")
    ),
    CHILD_MONTHLY_VERIFIED(
        officialTitle = "SANATANAM CHILD MONTHLY VERIFIED",
        categorySubtitleHi = "विद्यार्थी सदस्य – ₹30.00",
        codeAliases = setOf(
            "SANATANAM_CHILD_MONTHLY_VERIFIED",
            "SANATANAM CHILD MONTHLY VERIFIED",
            "CHILD_MONTHLY_VERIFIED",
            "CHILD_MONTHLY",
            "STUDENT_MONTHLY_VERIFIED"
        ),
        titleTokens = listOf("CHILD", "MONTHLY", "VERIFIED")
    ),
    CHILD_YEARLY_VERIFIED(
        officialTitle = "SANATANAM CHILD YEARLY VERIFIED",
        categorySubtitleHi = "विद्यार्थी सदस्य – ₹300.00",
        codeAliases = setOf(
            "SANATANAM_CHILD_YEARLY_VERIFIED",
            "SANATANAM CHILD YEARLY VERIFIED",
            "CHILD_YEARLY_VERIFIED",
            "CHILD_YEARLY",
            "STUDENT_YEARLY_VERIFIED"
        ),
        titleTokens = listOf("CHILD", "YEARLY", "VERIFIED")
    ),
    CHILD_LIFETIME_VERIFIED(
        officialTitle = "SANATANAM CHILD LIFETIME VERIFIED",
        categorySubtitleHi = "विद्यार्थी सदस्य – ₹2100.00",
        codeAliases = setOf(
            "SANATANAM_CHILD_LIFETIME_VERIFIED",
            "SANATANAM CHILD LIFETIME VERIFIED",
            "CHILD_LIFETIME_VERIFIED",
            "CHILD_LIFETIME",
            "STUDENT_LIFETIME_VERIFIED"
        ),
        titleTokens = listOf("CHILD", "LIFETIME", "VERIFIED")
    );

    companion object {
        fun match(planCode: String, membershipLabel: String, sadasyata: String): EligibleMembershipPlan? {
            val normalizedCode = normalizePlanSlug(planCode)
            val normalizedLabel = normalizePlanSlug(membershipLabel)
            val normalizedSadasyata = normalizePlanSlug(sadasyata)

            val candidates = listOf(normalizedCode, normalizedLabel, normalizedSadasyata)
                .filter { it.isNotBlank() }

            for (plan in entries) {
                if (candidates.any { c -> c in plan.codeAliases }) {
                    return plan
                }
            }

            for (plan in entries) {
                if (candidates.any { c -> plan.titleTokens.all { tok -> c.contains(tok) } }) {
                    return plan
                }
            }
            return null
        }

        internal fun normalizePlanSlug(raw: String): String {
            return raw.trim()
                .uppercase(Locale.ROOT)
                .replace(Regex("[^A-Z0-9]+"), "_")
                .trim('_')
        }
    }
}

data class MembershipEligibilityResult(
    val isEligible: Boolean,
    val isLoggedIn: Boolean,
    val isActive: Boolean,
    val isVerified: Boolean,
    val isExpired: Boolean,
    val matchedPlan: EligibleMembershipPlan?,
    val expiryEpochMs: Long?,
    val reasonHi: String,
    val reasonEn: String
)

data class EffectiveBrandingState(
    val isPersonalizedActive: Boolean,
    val selectedOption: IshtDevtaOption?,
    val brandTitleHi: String,
    val brandTitleEn: String,
    val logoUrl: String,
    val eligibility: MembershipEligibilityResult
)

/**
 * Pure-Kotlin enforcement policy for Membership-Based Isht Devta Logo Personalization.
 * Strictly requires: Logged In + Active (not cancelled/expired) + Verified + Non-Expired + One of 7 Plans.
 */
object MembershipPersonalizationPolicy {
    private val INACTIVE_OR_CANCELLED_STATUSES = setOf(
        "expired", "expire", "cancelled", "canceled", "inactive", "suspended",
        "blocked", "none", "free", "pending", "failed", "rejected"
    )

    private val ACTIVE_STATUSES = setOf("active", "verified", "approved", "live", "valid", "1", "true")

    private val DATE_PATTERNS = listOf(
        "yyyy-MM-dd HH:mm:ss",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd",
        "dd-MM-yyyy HH:mm:ss",
        "dd-MM-yyyy",
        "dd/MM/yyyy"
    )

    fun parseExpiryEpochMs(raw: String): Long? {
        val clean = raw.trim()
        if (clean.isEmpty() ||
            clean.equals("null", ignoreCase = true) ||
            clean.equals("lifetime", ignoreCase = true) ||
            clean.equals("never", ignoreCase = true) ||
            clean.equals("unlimited", ignoreCase = true) ||
            clean.startsWith("0000-00-00")
        ) {
            return null
        }

        // Epoch timestamp (10-digit seconds or 13-digit millis)
        if (clean.all { it.isDigit() }) {
            val numeric = clean.toLongOrNull() ?: return null
            if (numeric <= 0L) return null
            return if (clean.length <= 10) numeric * 1000L else numeric
        }

        // Normalize ISO offset or fractional seconds like "2026-12-31T23:59:59+05:30" or ".000Z"
        val stripped = clean.replace(Regex("""\.[0-9]+"""), "")
            .replace(Regex("""[+-][0-9]{2}:?[0-9]{2}$"""), "")
            .trim()

        for (pattern in DATE_PATTERNS) {
            val parsed = runCatching {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    timeZone = TimeZone.getTimeZone("Asia/Kolkata")
                }
                sdf.parse(stripped)?.time
            }.getOrNull()
            if (parsed != null) {
                return if (pattern == "yyyy-MM-dd" || pattern == "dd-MM-yyyy" || pattern == "dd/MM/yyyy") {
                    // Treat pure date as valid until end of that calendar day (23:59:59)
                    parsed + 86_399_000L
                } else {
                    parsed
                }
            }
        }
        return null
    }

    fun evaluateEligibility(
        profile: DashboardProfile,
        isLoggedIn: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): MembershipEligibilityResult {
        if (!isLoggedIn) {
            return MembershipEligibilityResult(
                isEligible = false,
                isLoggedIn = false,
                isActive = false,
                isVerified = false,
                isExpired = false,
                matchedPlan = null,
                expiryEpochMs = null,
                reasonHi = "इष्ट देव पर्सनलाइज्ड लोगो के लिए कृपया पहले लॉगिन करें।",
                reasonEn = "Please log in to access personalized Isht Devta branding."
            )
        }

        val statusNorm = profile.membershipStatus.trim().lowercase(Locale.ROOT)
        val matchedPlan = EligibleMembershipPlan.match(
            planCode = profile.currentPlanCode,
            membershipLabel = profile.membershipLabel,
            sadasyata = profile.sadasyata
        )
        val verified = profile.isVerified || profile.badgeIcon.isNotBlank()
        val expiryEpoch = parseExpiryEpochMs(profile.membershipExpiresAt)
        val isExpiredByDate = expiryEpoch != null && expiryEpoch <= nowMs
        val isExpiredByStatus = statusNorm == "expired" || statusNorm == "expire"
        val isExpired = isExpiredByDate || isExpiredByStatus

        val isCancelledOrInactive = statusNorm in INACTIVE_OR_CANCELLED_STATUSES
        val isActive = !isCancelledOrInactive && !isExpired && (
            statusNorm in ACTIVE_STATUSES ||
                (statusNorm.isEmpty() && verified && matchedPlan != null)
            )

        if (matchedPlan == null) {
            return MembershipEligibilityResult(
                isEligible = false,
                isLoggedIn = true,
                isActive = isActive,
                isVerified = verified,
                isExpired = isExpired,
                matchedPlan = null,
                expiryEpochMs = expiryEpoch,
                reasonHi = "यह विशेष सुविधा केवल 7 निर्धारित Verified Membership Plans के लिए उपलब्ध है।",
                reasonEn = "This feature is available only for the 7 Verified Membership plans."
            )
        }

        if (!verified) {
            return MembershipEligibilityResult(
                isEligible = false,
                isLoggedIn = true,
                isActive = isActive,
                isVerified = false,
                isExpired = isExpired,
                matchedPlan = matchedPlan,
                expiryEpochMs = expiryEpoch,
                reasonHi = "आपकी सदस्यता का Verified बैज सक्रिय नहीं है।",
                reasonEn = "Your membership verification badge is not active yet."
            )
        }

        if (isExpired) {
            return MembershipEligibilityResult(
                isEligible = false,
                isLoggedIn = true,
                isActive = false,
                isVerified = verified,
                isExpired = true,
                matchedPlan = matchedPlan,
                expiryEpochMs = expiryEpoch,
                reasonHi = "आपकी Membership अवधि समाप्त हो चुकी है — डिफ़ॉल्ट SANATANAM लोगो लागू किया गया है।",
                reasonEn = "Your membership has expired — reverted to the default SANATANAM logo."
            )
        }

        if (!isActive) {
            return MembershipEligibilityResult(
                isEligible = false,
                isLoggedIn = true,
                isActive = false,
                isVerified = verified,
                isExpired = false,
                matchedPlan = matchedPlan,
                expiryEpochMs = expiryEpoch,
                reasonHi = "आपकी Membership अभी सक्रिय नहीं है (Status: ${profile.membershipStatus.ifBlank { "Inactive" }})।",
                reasonEn = "Your membership is not currently active."
            )
        }

        return MembershipEligibilityResult(
            isEligible = true,
            isLoggedIn = true,
            isActive = true,
            isVerified = true,
            isExpired = false,
            matchedPlan = matchedPlan,
            expiryEpochMs = expiryEpoch,
            reasonHi = "सक्रिय Verified प्लान: ${matchedPlan.categorySubtitleHi} (${matchedPlan.officialTitle})",
            reasonEn = "Active Verified Plan: ${matchedPlan.officialTitle}"
        )
    }

    fun resolveEffectiveBranding(
        profile: DashboardProfile,
        savedDeityCodeOrUrl: String?,
        isLoggedIn: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): EffectiveBrandingState {
        val eligibility = evaluateEligibility(profile, isLoggedIn = isLoggedIn, nowMs = nowMs)
        val rawCandidate = savedDeityCodeOrUrl?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: profile.selectedDeityCode.trim().takeIf { it.isNotBlank() }
            ?: profile.selectedDeityLogoUrl.trim().takeIf { it.isNotBlank() }

        val option = if (eligibility.isEligible) {
            IshtDevtaOption.fromCodeOrUrl(rawCandidate)
        } else {
            null
        }

        return if (option != null) {
            EffectiveBrandingState(
                isPersonalizedActive = true,
                selectedOption = option,
                brandTitleHi = option.titleBadge,
                brandTitleEn = "SANATANAM + ${option.englishName}",
                logoUrl = option.logoUrl,
                eligibility = eligibility
            )
        } else {
            EffectiveBrandingState(
                isPersonalizedActive = false,
                selectedOption = null,
                brandTitleHi = "श्री सनातनम्",
                brandTitleEn = "SHRI SANATANAM",
                logoUrl = PortalUrls.HEADER_LOGO,
                eligibility = eligibility
            )
        }
    }
}
