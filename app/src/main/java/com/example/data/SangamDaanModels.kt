package com.example.data

enum class SangamDaanType(val key: String) {
    DHAN("dhan"),
    ANN("ann"),
    SEVA("seva")
}

data class SangamDaanPageData(
    val orgUsername: String,
    val eventId: Long = 0L,
    val orgNameHi: String = "",
    val orgNameEn: String = "",
    val orgPhotoUrl: String = "",
    val eventTitle: String = "",
    val eventInfoText: String = "",
    val donationInfoText: String = "",
    val isLoggedIn: Boolean = false,
    val walletBalanceInr: Double? = null,
    val isFromServer: Boolean = false
)

data class SangamDaanSubmitResult(
    val ok: Boolean,
    val msg: String,
    val requestCode: String = "",
    val newBalance: Double? = null,
    val requiresLogin: Boolean = false
)
