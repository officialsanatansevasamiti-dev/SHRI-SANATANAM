package com.example.data

data class SangamEventFilterOption(
    val username: String,
    val label: String
)

data class SangamEventSummary(
    val id: Long,
    val title: String,
    val shortDescription: String = "",
    val startDate: String = "",
    val bannerUrl: String = "",
    val bannerIsVideo: Boolean = false,
    val hasEntryPass: Boolean = false,
    val entryFeeInr: Double = 0.0,
    val detailUrl: String = ""
) {
    val feeBadgeText: String
        get() = if (hasEntryPass) "₹${formatEventInr(entryFeeInr)}" else "निःशुल्क"
}

data class SangamEventListPageData(
    val filterUsername: String = "",
    val headerTitle: String = "",
    val events: List<SangamEventSummary> = emptyList(),
    val orgSuggestions: List<SangamEventFilterOption> = emptyList()
)

data class SangamEventLiveLink(
    val label: String,
    val url: String
)

data class SangamEventTimetableRow(
    val day: String,
    val time: String,
    val title: String
)

data class SangamEventPerson(
    val name: String,
    val username: String,
    val roleTitle: String = "",
    val roleDesc: String = "",
    val photoUrl: String = "",
    val profileUrl: String = "",
    val isGuest: Boolean = false
)

data class SangamEventMentionOrg(
    val label: String,
    val note: String = ""
)

data class SangamEventContactAction(
    val label: String,
    val url: String,
    val type: String // "call", "whatsapp", "map", "email"
)

data class SangamEventHighlight(
    val title: String,
    val description: String = "",
    val mediaUrl: String = ""
)

data class SangamEventPost(
    val id: Long,
    val authorName: String,
    val authorUsername: String,
    val authorPhotoUrl: String = "",
    val authorProfileUrl: String = "",
    val createdAt: String = "",
    val postTitle: String = "",
    val caption: String = "",
    val coverUrl: String = "",
    val likesCount: Int = 0,
    val namaskarCount: Int = 0,
    val sharesCount: Int = 0
)

data class SangamEventDonor(
    val displayName: String,
    val username: String = "",
    val amountText: String = ""
)

data class SangamEventDetail(
    val eventId: Long,
    val title: String,
    val shortDescription: String = "",
    val dateLine: String = "",
    val bannerUrl: String = "",
    val bannerIsVideo: Boolean = false,
    val hasEntryPass: Boolean = false,
    val entryFeeInr: Double = 0.0,
    val donationOrgUsername: String = "",
    val shareCoverUrl: String = "",
    val shareUrl: String = "",
    val liveLinks: List<SangamEventLiveLink> = emptyList(),
    val longDescription: List<Pair<String, String>> = emptyList(),
    val timetable: List<SangamEventTimetableRow> = emptyList(),
    val organisers: List<SangamEventPerson> = emptyList(),
    val guests: List<SangamEventPerson> = emptyList(),
    val mentions: List<SangamEventMentionOrg> = emptyList(),
    val fullAddressText: String = "",
    val contacts: List<SangamEventContactAction> = emptyList(),
    val highlights: List<SangamEventHighlight> = emptyList(),
    val posts: List<SangamEventPost> = emptyList(),
    val donors: List<SangamEventDonor> = emptyList()
)

data class SangamEventReactCounts(
    val likesCount: Int,
    val namaskarCount: Int,
    val sharesCount: Int
)

data class SangamEventWalletInfo(
    val ok: Boolean,
    val accountNumber: String = "",
    val inrBalance: Double = 0.0,
    val entryFeeInr: Double = 0.0,
    val holderName: String = "",
    val username: String = ""
)

data class SangamEventBookResult(
    val ok: Boolean,
    val passId: String = "",
    val passUrl: String = "",
    val message: String = ""
)

internal fun formatEventInr(value: Double): String {
    return String.format(java.util.Locale.US, "%.2f", value)
}
