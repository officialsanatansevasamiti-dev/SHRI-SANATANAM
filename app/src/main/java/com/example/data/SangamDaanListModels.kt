package com.example.data

data class SangamDaanListItem(
    val donorName: String,
    val donorUsername: String = "",
    val donorPhotoUrl: String = "",
    val donorProfileUrl: String = "",
    val timestampText: String = "",
    val typeEmoji: String = "",
    val description: String = "",
    val amountLabel: String = "",
    val receiptUrl: String = ""
) {
    val hasReceipt: Boolean
        get() = receiptUrl.isNotBlank()
}

data class SangamDaanListWeekGroup(
    val weekTitle: String,
    val weekRange: String,
    val countLabel: String,
    val items: List<SangamDaanListItem> = emptyList()
)

data class SangamDaanListPageData(
    val orgUsername: String,
    val orgNameHi: String = "",
    val orgTagline: String = "",
    val orgPhotoUrl: String = "",
    val currentPage: Int = 1,
    val totalPages: Int = 1,
    val weeks: List<SangamDaanListWeekGroup> = emptyList(),
    val isFromServer: Boolean = false
) {
    val hasPrev: Boolean
        get() = currentPage > 1

    val hasNext: Boolean
        get() = currentPage < totalPages

    val isEmpty: Boolean
        get() = weeks.all { it.items.isEmpty() }
}
