package com.example.data

import android.net.Uri

object PortalUrls {
    const val BASE_URL = "https://shrisanatanam.com"
    const val LOGIN_AJAX = "$BASE_URL/login.php?ajax=login"
    const val FORGET_USERNAME_AJAX = "$BASE_URL/login.php?ajax=forget_username"
    const val FORGET_PASSWORD_AJAX = "$BASE_URL/login.php?ajax=forget_password"
    const val REGISTER = "$BASE_URL/register/sanatanam_user.php"
    const val REGISTER_REFERRAL = "$REGISTER?ref="
    const val APP_DOWNLOAD = "$BASE_URL/app"
    const val APP_SHARE_IMAGE = "$BASE_URL/app/add.png"

    const val DASHBOARD = "$BASE_URL/portal/dashboard.php"
    const val EDIT_PROFILE = "$BASE_URL/portal/edit.php"
    const val LEADERBOARD = "$BASE_URL/leaderboard/dashboard.php"
    const val INR_WALLET = "$BASE_URL/portal/inr-wallet.php"
    const val PTS_WALLET = "$BASE_URL/portal/pts-wallet"
    const val GRANTHALAY = "$BASE_URL/library.php"
    const val SANGAM = "$BASE_URL/sangam/"
    const val DRISHYAM = "$BASE_URL/drishyam/"
    const val DAAN_HISTORY = "$BASE_URL/portal/daan-history.php"
    const val LOGOUT = "$BASE_URL/logout/"

    const val FALLBACK_LOGO = "$BASE_URL/shri-sanatanam-logo.png"
    const val SAMITI_LOGO = "$BASE_URL/sanatansevasamiti/sanatansevasamiti.png"

    fun buildReferralLink(code: String): String {
        val cleanCode = code.trim().uppercase().ifBlank { "SNMP-000000" }
        return "$REGISTER_REFERRAL${Uri.encode(cleanCode)}"
    }
}

data class ApiActionResult(
    val ok: Boolean,
    val message: String,
    val seedProfile: DashboardProfile? = null
)

data class DashboardProfile(
    val identity: String = "",
    val email: String = "",
    val naamHindi: String = "सनातन सदस्य",
    val nameEnglish: String = "Sanatan Member",
    val username: String = "sanatan_member",
    val profilePhoto1x1: String = PortalUrls.FALLBACK_LOGO,
    val coverPhoto16x9: String = PortalUrls.FALLBACK_LOGO,
    val profileFrame: String = "",
    val isSamitiUser: Boolean = false,
    val membershipStatus: String = "",
    val currentPlanCode: String = "",
    val membershipLabel: String = "सनातन सदस्य",
    val sadasyata: String = "सनातन सदस्य",
    val padTitle: String = "",
    val pad: String = "सदस्य",
    val bio: String = "",
    val tahsil: String = "",
    val district: String = "",
    val state: String = "",
    val country: String = "India",
    val isVerified: Boolean = false,
    val badgeIcon: String = "",
    val orgName: String = "Sanatan Seva Samiti",
    val orgTagline: String = "धर्म • संस्कृति • संस्कार • समाजसेवा",
    val orgPhoto: String = PortalUrls.SAMITI_LOGO,
    val orgLink: String = PortalUrls.SANGAM,
    val inrWallet: String = "0.00",
    val ptsWallet: String = "0",
    val referralCodeUpper: String = "SNMP-000000",
    val referralLink: String = "${PortalUrls.REGISTER_REFERRAL}SNMP-000000",
    val isServerSynced: Boolean = false
) {
    val orgLogo: String
        get() = orgPhoto

    val displayName: String
        get() = naamHindi.ifBlank { nameEnglish }.ifBlank { username }

    val effectiveMembershipLabel: String
        get() = membershipLabel.trim()
            .ifBlank { sadasyata.trim() }
            .ifBlank {
                if (isSamitiUser || membershipStatus.equals("active", ignoreCase = true)) {
                    "सनातन सदस्य"
                } else {
                    "सनातन सदस्य"
                }
            }

    val effectiveSadasyata: String
        get() = sadasyata.trim()
            .ifBlank { membershipLabel.trim() }
            .ifBlank { effectiveMembershipLabel }

    val effectivePadTitle: String
        get() = padTitle.trim()
            .ifBlank { pad.trim() }
            .ifBlank { "सदस्य" }

    val formattedLocation: String
        get() = listOf(tahsil, district, state, country)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString(", ")
}
