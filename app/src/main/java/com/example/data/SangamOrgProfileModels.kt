package com.example.data

enum class SangamOrgProfileTab(val key: String) {
    POSTS("posts"),
    EVENTS("events"),
    DONATE("donate"),
    TEAM("team"),
    SHARE("share")
}

enum class SangamOrgPostsSubTab {
    POSTS,
    DRISHYAM
}

enum class SangamOrgDonateSubTab {
    PAGE,
    LIST
}

data class SangamOrgInfoBlock(
    val title: String = "",
    val body: String = "",
    val imageUrls: List<String> = emptyList()
)

data class SangamPadadhikariMember(
    val name: String,
    val designation: String = "",
    val username: String = "",
    val photoUrl: String = "",
    val badgeUrl: String = "",
    val frameUrl: String = "",
    val levelHi: String = "",
    val location: String = "",
    val profileUrl: String = ""
)

data class SangamPadadhikariLocation(
    val id: Int = 0,
    val name: String,
    val count: Int = 0
)

/**
 * Result of same-page POST sa_action=toggle_follow&target_id={SANGAM_ID}
 * on https://shrisanatanam.com/sangam/{uEnc}
 */
data class SangamOrgFollowResult(
    val ok: Boolean,
    val isFollowing: Boolean = false,
    val followersCount: Int = -1,
    val viewerFollowing: Int = -1,
    val msg: String = "",
    val requiresLogin: Boolean = false
)

data class SangamOrgProfileData(
    val username: String,
    val sangamId: Long = 0L,
    val nameHi: String = "",
    val nameEn: String = "",
    val profilePhotoUrl: String = PortalUrls.OFFICIAL_LOGO,
    val coverPhotoUrl: String = "",
    val bio: String = "",
    val locationText: String = "",
    val postsCount: Int = 0,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val isFollowing: Boolean = false,
    val isOwnProfile: Boolean = false,
    val isLoggedInServer: Boolean = false,
    val loginUrl: String = "",
    val websiteUrl: String = "",
    val phone: String = "",
    val email: String = "",
    val recentPosts: List<SangamUserPostTile> = emptyList(),
    val drishyaPosts: List<SangamUserPostTile> = emptyList(),
    val infoBlocksHi: List<SangamOrgInfoBlock> = emptyList(),
    val infoBlocksEn: List<SangamOrgInfoBlock> = emptyList(),
    val suggestions: List<SangamUserSuggestionItem> = emptyList(),
    val profileUrl: String = "https://shrisanatanam.com/sangam/$username",
    val postsListUrl: String = "https://shrisanatanam.com/sangam/profile/posts/$username",
    val followersUrl: String = "https://shrisanatanam.com/sangam/followers/$username",
    val followingUrl: String = "https://shrisanatanam.com/sangam/followings/$username",
    val eventsUrl: String = "https://shrisanatanam.com/sangam/events/$username",
    val daanUrl: String = "https://shrisanatanam.com/sangam/profile/daan/$username",
    val daanListUrl: String = "https://shrisanatanam.com/sangam/profile/daan-list/$username",
    val padadhikariUrl: String = "https://shrisanatanam.com/sangam/padadhikari/$username",
    val shareUrl: String = "https://shrisanatanam.com/sangam/profile/share/$username",
    val isUnavailable: Boolean = false,
    val isFromServer: Boolean = false
) {
    val displayName: String
        get() = nameHi.ifBlank { nameEn }.ifBlank { username }

    fun displayNameForLang(isHi: Boolean): String =
        if (isHi) nameHi.ifBlank { nameEn }.ifBlank { username }
        else nameEn.ifBlank { nameHi }.ifBlank { username }

    val effectiveWebsiteUrl: String
        get() = websiteUrl.ifBlank { "https://sanatansevasamiti.shrisanatanam.com/$username" }

    val hasDetailedInfo: Boolean
        get() = infoBlocksHi.isNotEmpty() || infoBlocksEn.isNotEmpty()

    fun toShareableUserProfileData(): SangamUserProfileData = SangamUserProfileData(
        username = username,
        sangamId = sangamId,
        nameHi = nameHi,
        nameEn = nameEn,
        profilePhotoUrl = profilePhotoUrl,
        coverPhotoUrl = coverPhotoUrl.ifBlank { profilePhotoUrl },
        bio = bio,
        locationText = locationText,
        postsCount = postsCount,
        followersCount = followersCount,
        followingCount = followingCount,
        isOwnProfile = isOwnProfile,
        isFollowing = isFollowing,
        suggestions = suggestions,
        profileUrl = profileUrl,
        isOrganisation = true,
        profileType = "organisation",
        orgProfile = this,
        isUnavailable = isUnavailable,
        isFromServer = isFromServer
    )
}
