package com.example.data

enum class SangamUserProfileTab(val key: String) {
    POSTS("posts"),
    REELS("reels"),
    ACHIEVEMENTS("achievements"),
    ID_CARD("idcard"),
    SHARE("share")
}

data class SangamUserSuggestionItem(
    val name: String,
    val username: String,
    val photoUrl: String = PortalUrls.OFFICIAL_LOGO
)

data class SangamUserPostTile(
    val id: Long = 0L,
    val coverUrl: String = "",
    val isVideo: Boolean = false,
    val caption: String = "",
    val viewsCount: Int = 0,
    val permalink: String = PortalUrls.SANGAM
)

data class SangamRoyalIdCardData(
    val username: String,
    val sangathanName: String = "Sanatan Seva Samiti",
    val isMainSamiti: Boolean = true,
    val leftLogoUrl: String = "https://shrisanatanam.com/sanatansevasamiti/sanatansevasamiti.png",
    val rightLogoUrl: String = "",
    val profilePhotoUrl: String = "",
    val fullName: String = "",
    val designation: String = "सदस्य",
    val sssId: String = "SSS — — —",
    val location: String = "India",
    val expiryDisplay: String = "LIFETIME",
    val isLifetime: Boolean = true,
    val isCardLocked: Boolean = false,
    val lockReason: String = "none", // none | not_member | expired
    val qrTargetUrl: String = "https://shrisanatanam.com/sangam/profile/$username"
)

data class SangamUserProfileData(
    val username: String,
    val sangamId: Long = 0L,
    val nameHi: String = "",
    val nameEn: String = "",
    val profilePhotoUrl: String = PortalUrls.OFFICIAL_LOGO,
    val coverPhotoUrl: String = PortalUrls.OFFICIAL_LOGO,
    val profileFrameUrl: String = "",
    val frameRibbon: String = "",
    val badgeIconUrl: String = "",
    val membershipLabel: String = "",
    val padTitle: String = "",
    val sssId: String = "",
    val bio: String = "",
    val locationText: String = "",
    val postsCount: Int = 0,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val isOwnProfile: Boolean = false,
    val isFollowing: Boolean = false,
    val orgName: String = "Shri Sanatanam",
    val orgTagline: String = "सनातन का शाश्वत मार्ग",
    val orgPhotoUrl: String = PortalUrls.OFFICIAL_LOGO,
    val orgLink: String = "https://shrisanatanam.com/sangam/shri_sanatanam",
    val suggestions: List<SangamUserSuggestionItem> = emptyList(),
    val recentPosts: List<SangamUserPostTile> = emptyList(),
    val drishyaPosts: List<SangamUserPostTile> = emptyList(),
    val idCardData: SangamRoyalIdCardData? = null,
    val profileUrl: String = "https://shrisanatanam.com/sangam/$username",
    val profileType: String = "user",
    val isOrganisation: Boolean = false,
    val orgProfile: SangamOrgProfileData? = null,
    val isUnavailable: Boolean = false,
    val isFromServer: Boolean = false
) {
    val displayName: String
        get() = nameHi.ifBlank { nameEn }.ifBlank { username }

    fun displayNameForLang(isHi: Boolean): String =
        if (isHi) nameHi.ifBlank { nameEn }.ifBlank { username }
        else nameEn.ifBlank { nameHi }.ifBlank { username }

    val effectiveIdCard: SangamRoyalIdCardData
        get() = idCardData ?: SangamRoyalIdCardData(
            username = username,
            sangathanName = orgName.ifBlank { "Sanatan Seva Samiti" },
            isMainSamiti = orgName.contains("Sanatan Seva Samiti", ignoreCase = true) ||
                orgName.contains("सनातन सेवा समिति") || orgName == "Shri Sanatanam",
            leftLogoUrl = orgPhotoUrl.ifBlank { "https://shrisanatanam.com/sanatansevasamiti/sanatansevasamiti.png" },
            rightLogoUrl = "",
            profilePhotoUrl = profilePhotoUrl,
            fullName = displayName,
            designation = padTitle.ifBlank { membershipLabel }.ifBlank { "सदस्य" },
            sssId = formatSssId(sssId),
            location = locationText.ifBlank { "India" },
            expiryDisplay = "LIFETIME",
            isLifetime = true,
            isCardLocked = false,
            lockReason = "none",
            qrTargetUrl = "https://shrisanatanam.com/sangam/profile/$username"
        )
}

fun formatSssId(raw: String): String {
    val clean = raw.trim()
    if (clean.isBlank()) return "SSS — — —"
    val m = Regex("^SSS-?(\\d+)$", RegexOption.IGNORE_CASE).find(clean)
    return if (m != null) {
        val num = m.groupValues[1].padStart(7, '0')
        "SSS ${num.substring(0, 2)} ${num.substring(2, 4)} ${num.substring(4)}"
    } else {
        clean
    }
}

fun formatSangamCount(n: Int): String = when {
    n >= 1_000_000 -> {
        val v = Math.round((n / 1_000_000.0) * 10.0) / 10.0
        if (v % 1.0 == 0.0) "${v.toInt()}M" else "${v}M"
    }
    n >= 1_000 -> {
        val v = Math.round((n / 1_000.0) * 10.0) / 10.0
        if (v % 1.0 == 0.0) "${v.toInt()}K" else "${v}K"
    }
    else -> n.coerceAtLeast(0).toString()
}
