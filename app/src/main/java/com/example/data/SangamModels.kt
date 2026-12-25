package com.example.data

enum class SangamDestination {
    FEED,
    HOME,
    SEARCH,
    DRISHYAM,
    SHRUTI,
    LIKED,
    NAMASKAR,
    SAVED,
    USER_PROFILE
}

data class SangamDeepLinkResolutionResult(
    val focusedPost: SangamPost? = null,
    val userFeed: SangamFeedPageResult? = null,
    val resolvedUsername: String = "",
    val notFoundMessage: String? = null
)

enum class SangamCollectionKind(
    val url: String,
    val ajaxAction: String,
    val jsVarName: String,
    val loadMoreElementId: String,
    val countBadgeId: String,
    val titleHi: String,
    val subtitleHi: String,
    val badgeTitleHi: String,
    val emptyTitleHi: String,
    val emptySubtitleHi: String,
    val emoji: String
) {
    LIKED(
        url = PortalUrls.SANGAM_LIKED,
        ajaxAction = "load_liked",
        jsVarName = "LIKED_POSTS",
        loadMoreElementId = "likedLoadMore",
        countBadgeId = "likedCountBadge",
        titleHi = "👍 लाइक की हुई पोस्ट्स",
        subtitleHi = "आपने जिन दिव्य पोस्ट्स को पसंद किया",
        badgeTitleHi = "लाइक कलेक्शन",
        emptyTitleHi = "अभी कोई लाइक की हुई पोस्ट नहीं",
        emptySubtitleHi = "फ़ीड पर जिन पोस्ट्स को आप 👍 लाइक करेंगे वे यहाँ दिखेंगी।",
        emoji = "👍"
    ),
    NAMASKAR(
        url = PortalUrls.SANGAM_NAMASKAR,
        ajaxAction = "load_namaskar",
        jsVarName = "NAMASKAR_POSTS",
        loadMoreElementId = "namaskarLoadMore",
        countBadgeId = "namaskarCountBadge",
        titleHi = "🙏 नमस्कारित पोस्ट्स",
        subtitleHi = "जिन दिव्य पोस्ट्स को आपने सादर नमस्कार अर्पित किया",
        badgeTitleHi = "नमस्कार कलेक्शन",
        emptyTitleHi = "अभी कोई नमस्कारित पोस्ट नहीं",
        emptySubtitleHi = "फ़ीड पर जिन पोस्ट्स को आप 🙏 नमस्कार करेंगे वे यहाँ दिखेंगी।",
        emoji = "🙏"
    ),
    SAVED(
        url = PortalUrls.SANGAM_SAVED,
        ajaxAction = "load_saved",
        jsVarName = "SAVED_POSTS",
        loadMoreElementId = "savedLoadMore",
        countBadgeId = "savedCountBadge",
        titleHi = "🔖 सेव्ड पोस्ट्स",
        subtitleHi = "आपके द्वारा सुरक्षित की गई दिव्य पोस्ट्स",
        badgeTitleHi = "सेव्ड कलेक्शन",
        emptyTitleHi = "अभी कोई सेव्ड पोस्ट नहीं",
        emptySubtitleHi = "फ़ीड पर जिन पोस्ट्स को आप 🔖 सेव करेंगे वे यहाँ दिखेंगी।",
        emoji = "🔖"
    )
}

data class SangamMediaItem(
    val type: String = "image",
    val src: String = "",
    val url: String = "",
    val thumb: String = ""
) {
    val resolvedMediaUrl: String
        get() = PortalUrls.resolveAssetUrl(url.ifBlank { src }, "")

    val resolvedThumbUrl: String
        get() = PortalUrls.resolveAssetUrl(thumb, "")

    val isVideo: Boolean
        get() = type.equals("video", ignoreCase = true) ||
            resolvedMediaUrl.lowercase().substringBefore('?').let {
                it.endsWith(".mp4") || it.endsWith(".webm") || it.endsWith(".mov") || it.endsWith(".m3u8")
            }
}

data class SangamPostOwner(
    val id: Long = 0L,
    val username: String = "",
    val name: String = "",
    val photo: String = PortalUrls.OFFICIAL_LOGO,
    val type: String = "user",
    val code: String = "",
    val badge: String = "",
    val frame: String = "",
    val badgeLabel: String = "",
    val followers: Int = 0
)

data class SangamPost(
    val id: Long,
    val code: String = "",
    val type: String = "post",
    val aspect: String = "4:5",
    val orientation: String = "portrait",
    val title: String = "",
    val caption: String = "",
    val cover: String = "",
    val media: List<SangamMediaItem> = emptyList(),
    val linkUrl: String = "",
    val ogImage: String = "",
    val ogTitle: String = "",
    val ogDesc: String = "",
    val place: String = "",
    val likes: Int = 0,
    val comments: Int = 0,
    val shares: Int = 0,
    val views: Int = 0,
    val namaskars: Int = 0,
    val viewerLiked: Boolean = false,
    val viewerNamaskar: Boolean = false,
    val viewerSaved: Boolean = false,
    val hideLike: Boolean = false,
    val hideNamaskar: Boolean = false,
    val allowComments: Boolean = true,
    val publishedAt: String = "",
    val timeAgo: String = "",
    val drishyamMode: String = "single",
    val drishyamSeriesId: Long = 0L,
    val isBoosted: Boolean = false,
    val isFollowed: Boolean = false,
    val owner: SangamPostOwner = SangamPostOwner(),
    val permalink: String = PortalUrls.SANGAM,
    val shareSamvad: String = ""
) {
    val isReelOrDrishyam: Boolean
        get() = type.equals("drishyam", ignoreCase = true) ||
            aspect == "9:16" ||
            media.any { it.isVideo }

    val primaryCoverOrThumb: String
        get() = PortalUrls.resolveAssetUrl(
            cover.ifBlank { ogImage }
                .ifBlank { media.firstOrNull()?.resolvedThumbUrl.orEmpty() }
                .ifBlank { media.firstOrNull()?.resolvedMediaUrl.orEmpty() },
            ""
        )
}

data class SangamStorySlide(
    val id: Long = 0L,
    val type: String = "image",
    val src: String = "",
    val thumb: String = "",
    val caption: String = "",
    val link: String = "",
    val time: String = ""
) {
    val resolvedSrc: String
        get() = PortalUrls.resolveAssetUrl(src, "")

    val resolvedThumb: String
        get() = PortalUrls.resolveAssetUrl(thumb, "")

    /** Always prefers real cover/thumb image, or real image/video URL (decoded via VideoFrameFetcher). */
    val resolvedCoverOrThumb: String
        get() = resolvedThumb.ifBlank { resolvedSrc }

    val isVideo: Boolean
        get() = type.equals("video", ignoreCase = true) ||
            resolvedSrc.lowercase().substringBefore('?').substringBefore('#').let {
                it.endsWith(".mp4") || it.endsWith(".webm") || it.endsWith(".mov") || it.endsWith(".m3u8") || it.endsWith(".m4v")
            }
}

data class SangamStoryUser(
    val accountId: Long = 0L,
    val username: String = "",
    val name: String = "",
    val photo: String = "",
    val type: String = "user",
    val slides: List<SangamStorySlide> = emptyList()
)

data class SangamSuggestion(
    val name: String,
    val username: String,
    val photo: String = "",
    val accountId: Long = 0L,
    val isFollowed: Boolean = false
)

fun isRealProfilePhotoUrl(raw: String?): Boolean {
    val clean = raw.orEmpty().trim()
    if (clean.isBlank() || clean.equals("null", ignoreCase = true)) return false
    val lower = clean.lowercase()
    return !lower.endsWith("/shri-sanatanam-logo.png") &&
        !lower.endsWith("shri_sanatanam_logo.png") &&
        !lower.contains("default-avatar") &&
        !lower.contains("placeholder")
}

data class SangamFeedPageResult(
    val stories: List<SangamStoryUser> = emptyList(),
    val suggestions: List<SangamSuggestion> = emptyList(),
    val posts: List<SangamPost> = emptyList(),
    val nextOffset: Int = 0,
    val hasMore: Boolean = false,
    val userFilter: String = ""
)

data class SangamLoadMoreResult(
    val ok: Boolean,
    val posts: List<SangamPost> = emptyList(),
    val nextOffset: Int = 0,
    val hasMore: Boolean = false,
    val message: String = "",
    val isUnknownAction: Boolean = false
)

data class SangamCollectionPageResult(
    val kind: SangamCollectionKind,
    val posts: List<SangamPost> = emptyList(),
    val totalCount: Int = 0,
    val nextOffset: Int = 0,
    val hasMore: Boolean = false
)

data class SangamPostActionResult(
    val ok: Boolean,
    val activeState: Boolean = false,
    val count: Int = 0,
    val icon: String = "",
    val message: String = ""
)

data class SangamFollowResult(
    val ok: Boolean,
    val isFollowing: Boolean = false,
    val followersCount: Int = 0,
    val resolvedAccountId: Long = 0L,
    val requiresLogin: Boolean = false,
    val message: String = ""
)
