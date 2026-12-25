package com.example.data

import java.net.URLEncoder

object PortalUrls {
    const val BASE_URL = "https://shrisanatanam.com"
    const val LOGIN_AJAX = "$BASE_URL/login.php?ajax=login"
    const val FORGET_USERNAME_AJAX = "$BASE_URL/login.php?ajax=forget_username"
    const val FORGET_PASSWORD_AJAX = "$BASE_URL/login.php?ajax=forget_password"
    const val REGISTER_HUB = "$BASE_URL/register/"
    const val SAMITI_REGISTER = "$BASE_URL/register/samiti_user.php"
    const val SANATANAM_REGISTER = "$BASE_URL/register/sanatanam_user.php"
    const val REGISTER = SANATANAM_REGISTER
    const val REGISTER_REFERRAL = "$REGISTER?ref="
    const val SAMITI_PROFILE = "$BASE_URL/sangam/profile/sanatan_seva_samiti"
    const val SANATANAM_PROFILE = "$BASE_URL/sangam/profile/shri_sanatanam"
    const val SAMITI_UPI_QR = "$BASE_URL/admin/assets/qr.png"
    const val RECEIPT_PAGE = "$BASE_URL/portal/user-registration-receipt.php"
    const val PORTAL_HOME = "$BASE_URL/portal"
    const val APP_DOWNLOAD = "$BASE_URL/app"
    const val APP_VERSION_JSON = "$BASE_URL/app/version.json"
    const val APP_SHARE_IMAGE = "$BASE_URL/app/add.png"

    const val DASHBOARD = "$BASE_URL/portal/dashboard.php"
    const val EDIT_PROFILE = "$BASE_URL/portal/edit.php"
    const val UPGRADE_SAMITI = "$BASE_URL/portal/upgrade_samiti.php"
    const val LEADERBOARD = "$BASE_URL/leaderboard/dashboard.php"
    const val INR_WALLET = "$BASE_URL/portal/inr-wallet.php"
    const val PTS_WALLET = "$BASE_URL/portal/pts-wallet"
    const val UPI_QR_IMAGE = "$BASE_URL/admin/assets/upi.png"
    const val GRANTHALAY = "$BASE_URL/library.php"
    const val GRANTHALAY_DASHBOARD = "$BASE_URL/granthalay/dashboard.php"
    const val GRANTHALAY_INDEX = "$BASE_URL/granthalay/"
    const val GRANTHALAY_SEARCH = "$BASE_URL/granthalay/search.php"
    const val GRANTHALAY_SCAN_SEARCH = "$BASE_URL/granthalay/scan-search.php"
    const val GRANTHALAY_BOOKS = "$BASE_URL/granthalay/books.php"
    const val GRANTHALAY_HISTORY = "$BASE_URL/granthalay/history.php"
    const val GRANTHALAY_MY_BOOKS = "$BASE_URL/granthalay/my-books"
    const val GRANTHALAY_EBOOKS = "$BASE_URL/granthalay/ebooks"
    const val GRANTHALAY_ABOUT = "$BASE_URL/granthalay/about"
    const val SHRUTI_ABOOKS = "$BASE_URL/shruti/abooks"
    const val DRISHYAM_VBOOKS = "$BASE_URL/drishyam/vbooks"
    const val SANGAM = "$BASE_URL/sangam/"
    const val SANGAM_FEED = "$BASE_URL/sangam/feed.php"
    const val SANGAM_LIKED = "$BASE_URL/sangam/liked.php"
    const val SANGAM_NAMASKAR = "$BASE_URL/sangam/namaskar.php"
    const val SANGAM_SAVED = "$BASE_URL/sangam/saved.php"
    const val SANGAM_SEARCH = "$BASE_URL/sangam/search"
    const val SHRUTI = "$BASE_URL/shruti/"
    const val SAMITI_HOME = "https://sanatansevasamiti.shrisanatanam.com/home.php"
    const val SAMVAD = "$BASE_URL/samvad/"
    const val MART = "https://mart.shrisanatanam.com"
    const val ASTROLOGY = "$BASE_URL/vedic-astrology-&-guidance/"
    const val ASTROLOGY_INDEX = "$BASE_URL/vedic-astrology-&-guidance/index.php"
    const val ASTROLOGY_PANCHANG = "$BASE_URL/astrology/panchang"
    const val ASTROLOGY_SEARCH = "$BASE_URL/astrology/search.php"
    const val ASTROLOGY_PARAMPARA = "$BASE_URL/vedic-astrology-&-guidance/kul-parampara"
    const val ASTROLOGY_HERO_IMAGE = "$BASE_URL/media/astro.php"
    const val VASTU = "$BASE_URL/vastu"
    const val NOTIFICATIONS = "$BASE_URL/portal/notifications.php"
    const val DRISHYAM = "$BASE_URL/drishyam/"
    const val DAAN_HISTORY = "$BASE_URL/portal/daan-history.php"
    const val DELETE_ACCOUNT = "$BASE_URL/delete.php"
    const val LOGOUT = "$BASE_URL/logout/"

    const val OFFICIAL_LOGO = "$BASE_URL/shri-sanatanam-logo.png"
    const val HEADER_LOGO = OFFICIAL_LOGO
    const val FALLBACK_LOGO = OFFICIAL_LOGO
    const val SAMITI_LOGO = "$BASE_URL/sanatansevasamiti/sanatansevasamiti.png"
    const val GRANTHALAY_APP_ICON = "$BASE_URL/granthalay/granthalay.png"

    fun resolveAssetUrl(raw: String, fallback: String = FALLBACK_LOGO): String {
        val clean = raw.trim().replace("\\/", "/")
        if (clean.isEmpty() || clean.equals("null", ignoreCase = true)) return fallback
        return when {
            clean.startsWith("http://", ignoreCase = true) ||
                clean.startsWith("https://", ignoreCase = true) -> clean
            clean.startsWith("//") -> "https:$clean"
            clean.startsWith("/") -> "$BASE_URL$clean"
            else -> "$BASE_URL/$clean"
        }
    }

    fun buildReferralLink(code: String): String {
        val cleanCode = code.trim().uppercase().ifBlank { "SNMP-000000" }
        val encoded = URLEncoder.encode(cleanCode, "UTF-8").replace("+", "%20")
        return "$REGISTER_REFERRAL$encoded"
    }

    fun txReceiptUrl(txId: String): String {
        val cleanId = txId.trim()
        return if (cleanId.isNotEmpty()) {
            val encoded = URLEncoder.encode(cleanId, "UTF-8").replace("+", "%20")
            "$BASE_URL/portal/tx/$encoded"
        } else {
            INR_WALLET
        }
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
    val preferredLanguage: String = "",
    val isServerSynced: Boolean = false,
    val membershipExpiresAt: String = "",
    val granthalayShortcutEnabled: Boolean = false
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

enum class WalletTxStatus {
    PENDING,
    APPROVED,
    REJECTED,
    FAILED;

    companion object {
        fun fromRaw(raw: String): WalletTxStatus {
            val clean = raw.trim().lowercase()
            return when {
                clean.contains("approv") || clean.contains("success") || clean.contains("complete") ||
                    clean.contains("credit") && !clean.contains("pend") || clean.contains("स्वीकृत") -> APPROVED
                clean.contains("reject") || clean.contains("declin") || clean.contains("cancel") ||
                    clean.contains("अस्वीकृत") -> REJECTED
                clean.contains("fail") || clean.contains("error") || clean.contains("असफल") -> FAILED
                else -> PENDING
            }
        }
    }
}

enum class WalletTxKind {
    ADD_MONEY,
    WITHDRAW_UPI,
    OTHER
}

data class WalletTransaction(
    val txId: String,
    val isCredit: Boolean,
    val amountFormatted: String,
    val kind: WalletTxKind,
    val customLabel: String = "",
    val timestamp: String = "",
    val status: WalletTxStatus = WalletTxStatus.PENDING,
    val receiptUrl: String = PortalUrls.txReceiptUrl(txId)
)

data class InrWalletData(
    val balanceAmount: Double = 0.0,
    val balanceFormatted: String = "0.00",
    val isLive: Boolean = true,
    val transactions: List<WalletTransaction> = emptyList()
)

