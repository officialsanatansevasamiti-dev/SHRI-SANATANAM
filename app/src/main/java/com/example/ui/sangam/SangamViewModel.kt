package com.example.ui.sangam

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamCollectionKind
import com.example.data.SangamDestination
import com.example.data.SangamMediaItem
import com.example.data.SangamPost
import com.example.data.SangamPostOwner
import com.example.data.SangamRepository
import com.example.data.SangamStoryUser
import com.example.data.SangamSuggestion
import com.example.data.SangamUserProfileData
import com.example.data.SangamUserProfileRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SangamCollectionState(
    val posts: List<SangamPost> = emptyList(),
    val totalCount: Int = 0,
    val nextOffset: Int = 0,
    val hasMore: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasLoadedOnce: Boolean = false,
    val error: String? = null
)

data class SangamLightboxTarget(
    val post: SangamPost,
    val media: SangamMediaItem,
    val slideIndex: Int,
    val totalSlides: Int
)

data class SangamUiState(
    val backStack: List<SangamDestination> = listOf(SangamDestination.FEED),
    val isFeedLoading: Boolean = false,
    val isFeedRefreshing: Boolean = false,
    val isFeedLoadingMore: Boolean = false,
    val feedLoadMoreError: String? = null,
    val feedError: String? = null,
    val stories: List<SangamStoryUser> = emptyList(),
    val suggestions: List<SangamSuggestion> = emptyList(),
    val feedPosts: List<SangamPost> = emptyList(),
    val feedNextOffset: Int = 0,
    val feedHasMore: Boolean = false,
    val feedUserFilter: String = "",
    val feedLoadedOnce: Boolean = false,
    val feedScrollToTopNonce: Int = 0,
    val deepLinkedFocusedPost: SangamPost? = null,
    val deepLinkedRequestedUser: String = "",
    val isDeepLinkPostResolving: Boolean = false,
    val deepLinkNotice: String? = null,
    val collections: Map<SangamCollectionKind, SangamCollectionState> = SangamCollectionKind.entries.associateWith {
        SangamCollectionState()
    },
    val followBusyUsernames: Set<String> = emptySet(),
    val sharedPostIds: Set<Long> = emptySet(),
    val comingSoonFeatureTitle: String? = null,
    val toastMessage: String? = null,
    val lightboxTarget: SangamLightboxTarget? = null,
    val sharePost: SangamPost? = null,
    val activeStoryUserIndex: Int? = null,
    val activeProfileUsername: String = "",
    val userProfileData: SangamUserProfileData? = null,
    val isProfileLoading: Boolean = false,
    val profileError: String? = null
) {
    val currentDestination: SangamDestination
        get() = backStack.lastOrNull() ?: SangamDestination.FEED

    val reelsPosts: List<SangamPost>
        get() = feedPosts.filter { it.isReelOrDrishyam }
}

class SangamViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(SangamUiState())
    val uiState: StateFlow<SangamUiState> = _uiState.asStateFlow()
    private var profileLoadJob: Job? = null

    init {
        loadInitialFeed()
    }

    fun navigateTo(destination: SangamDestination) {
        _uiState.update { state ->
            if (state.currentDestination == destination) {
                state
            } else if (destination == SangamDestination.FEED) {
                state.copy(backStack = listOf(SangamDestination.FEED))
            } else {
                val cleanBase = state.backStack.filterNot { it == destination }
                state.copy(backStack = cleanBase + destination)
            }
        }
        when (destination) {
            SangamDestination.FEED -> if (!_uiState.value.feedLoadedOnce) loadInitialFeed()
            SangamDestination.LIKED -> loadCollection(SangamCollectionKind.LIKED, forceRefresh = true)
            SangamDestination.NAMASKAR -> loadCollection(SangamCollectionKind.NAMASKAR, forceRefresh = true)
            SangamDestination.SAVED -> loadCollection(SangamCollectionKind.SAVED, forceRefresh = true)
            else -> Unit
        }
    }

    fun openDeepLinkPostOrUser(
        postId: Long,
        username: String,
        originalUrl: String
    ) {
        val cleanUser = username.trim().trimStart('@')
        _uiState.update { state ->
            val inMemoryMatch = if (postId > 0L) {
                state.feedPosts.firstOrNull { it.id == postId }
                    ?: state.collections.values.asSequence().flatMap { it.posts.asSequence() }.firstOrNull { it.id == postId }
            } else null

            state.copy(
                backStack = listOf(SangamDestination.FEED),
                deepLinkedFocusedPost = inMemoryMatch,
                deepLinkedRequestedUser = cleanUser,
                isDeepLinkPostResolving = inMemoryMatch == null && (postId > 0L || cleanUser.isNotBlank()),
                deepLinkNotice = null,
                feedScrollToTopNonce = state.feedScrollToTopNonce + 1
            )
        }

        val currentMatch = _uiState.value.deepLinkedFocusedPost
        if (currentMatch != null && (cleanUser.isBlank() || postId > 0L)) {
            return
        }

        viewModelScope.launch {
            val res = SangamRepository.resolveDeepLinkedPostOrUser(
                context = getApplication(),
                postId = postId,
                username = cleanUser,
                originalUrl = originalUrl
            )
            res.onSuccess { resolved ->
                _uiState.update { state ->
                    val userFeed = resolved.userFeed
                    val nextPosts = if (userFeed != null && userFeed.posts.isNotEmpty() && resolved.resolvedUsername.isNotBlank()) {
                        userFeed.posts
                    } else {
                        state.feedPosts
                    }
                    state.copy(
                        isDeepLinkPostResolving = false,
                        isFeedLoading = false,
                        feedLoadedOnce = state.feedLoadedOnce || (userFeed != null),
                        deepLinkedFocusedPost = resolved.focusedPost ?: state.deepLinkedFocusedPost,
                        deepLinkedRequestedUser = resolved.resolvedUsername.ifBlank { cleanUser },
                        feedUserFilter = if (resolved.focusedPost == null && userFeed != null) {
                            resolved.resolvedUsername.ifBlank { cleanUser }
                        } else {
                            state.feedUserFilter
                        },
                        feedPosts = nextPosts,
                        feedNextOffset = userFeed?.nextOffset ?: state.feedNextOffset,
                        feedHasMore = userFeed?.hasMore ?: state.feedHasMore,
                        deepLinkNotice = resolved.notFoundMessage,
                        feedScrollToTopNonce = state.feedScrollToTopNonce + 1
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isDeepLinkPostResolving = false,
                        deepLinkNotice = err.message ?: "लिंक से पोस्ट लोड नहीं हो सकी ⚠️"
                    )
                }
            }
        }
    }

    fun clearDeepLinkPostOrUserFilter() {
        val hadUserFilter = _uiState.value.feedUserFilter.isNotBlank()
        _uiState.update {
            it.copy(
                deepLinkedFocusedPost = null,
                deepLinkedRequestedUser = "",
                deepLinkNotice = null,
                isDeepLinkPostResolving = false,
                feedUserFilter = ""
            )
        }
        if (hadUserFilter) {
            loadInitialFeed(isRefresh = true)
        }
    }

    fun navigateBack(): Boolean {
        val state = _uiState.value
        return if (state.backStack.size > 1) {
            _uiState.update { it.copy(backStack = it.backStack.dropLast(1)) }
            true
        } else if (state.currentDestination != SangamDestination.FEED) {
            _uiState.update { it.copy(backStack = listOf(SangamDestination.FEED)) }
            true
        } else {
            false
        }
    }

    fun loadInitialFeed(isRefresh: Boolean = false) {
        val current = _uiState.value
        if (current.isFeedRefreshing) return
        if (current.isFeedLoading && !isRefresh) return
        _uiState.update {
            it.copy(
                isFeedLoading = !it.feedLoadedOnce && it.feedPosts.isEmpty(),
                isFeedRefreshing = isRefresh,
                feedError = if (it.feedPosts.isEmpty()) null else it.feedError
            )
        }
        viewModelScope.launch {
            val result = SangamRepository.fetchInitialFeed(
                context = getApplication(),
                forceRefresh = isRefresh
            )
            result.onSuccess { page ->
                _uiState.update { state ->
                    val mergedSuggestions = com.example.data.SangamParsers.mergeUnlimitedSuggestions(
                        existing = if (isRefresh) emptyList() else state.suggestions,
                        incoming = page.suggestions,
                        posts = page.posts,
                        stories = page.stories,
                        excludeUsername = com.example.data.SanatanamNetworkClient.loadCachedProfile(getApplication())?.username.orEmpty()
                    )
                    state.copy(
                        isFeedLoading = false,
                        isFeedRefreshing = false,
                        feedLoadMoreError = null,
                        feedLoadedOnce = true,
                        feedError = null,
                        stories = page.stories,
                        suggestions = mergedSuggestions,
                        feedPosts = page.posts,
                        feedNextOffset = page.nextOffset,
                        feedHasMore = page.hasMore,
                        feedUserFilter = page.userFilter,
                        feedScrollToTopNonce = if (isRefresh) state.feedScrollToTopNonce + 1 else state.feedScrollToTopNonce,
                        toastMessage = if (isRefresh) "फ़ीड रिफ़्रेश हो गया ✨" else state.toastMessage
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    val hasExistingPosts = it.feedPosts.isNotEmpty()
                    it.copy(
                        isFeedLoading = false,
                        isFeedRefreshing = false,
                        feedError = if (hasExistingPosts) null else (err.message ?: "फ़ीड लोड नहीं हो सका"),
                        toastMessage = if (isRefresh || hasExistingPosts) {
                            "फ़ीड रिफ़्रेश नहीं हो सका ⚠️"
                        } else {
                            it.toastMessage
                        }
                    )
                }
            }
        }
    }

    fun loadMoreFeed(manualRetry: Boolean = false) {
        val current = _uiState.value
        if (current.isFeedLoadingMore || !current.feedHasMore) return
        if (!manualRetry && current.feedLoadMoreError != null) return
        _uiState.update { it.copy(isFeedLoadingMore = true, feedLoadMoreError = null) }
        viewModelScope.launch {
            val result = SangamRepository.fetchMoreFeedPosts(
                context = getApplication(),
                offset = current.feedNextOffset,
                limit = 15,
                user = current.feedUserFilter
            )
            result.onSuccess { res ->
                if (!res.ok) {
                    val errMsg = res.message.ifBlank { "और पोस्ट लोड नहीं हो पाईं ⚠️" }
                    _uiState.update {
                        it.copy(
                            isFeedLoadingMore = false,
                            feedLoadMoreError = errMsg,
                            toastMessage = errMsg
                        )
                    }
                    return@onSuccess
                }
                _uiState.update { state ->
                    val merged = (state.feedPosts + res.posts).distinctBy { it.id }
                    val mergedSuggestions = com.example.data.SangamParsers.mergeUnlimitedSuggestions(
                        existing = state.suggestions,
                        incoming = emptyList(),
                        posts = res.posts,
                        stories = state.stories,
                        excludeUsername = com.example.data.SanatanamNetworkClient.loadCachedProfile(getApplication())?.username.orEmpty()
                    )
                    state.copy(
                        isFeedLoadingMore = false,
                        feedLoadMoreError = null,
                        feedPosts = merged,
                        suggestions = mergedSuggestions,
                        feedNextOffset = res.nextOffset,
                        feedHasMore = res.hasMore
                    )
                }
            }.onFailure {
                val errMsg = "नेटवर्क त्रुटि ⚠️ कृपया पुनः प्रयास करें।"
                _uiState.update {
                    it.copy(
                        isFeedLoadingMore = false,
                        feedLoadMoreError = errMsg,
                        toastMessage = errMsg
                    )
                }
            }
        }
    }

    /** Seamlessly loads more real Sangam creators whenever a user scrolls toward the end of any Suggestions tray. */
    fun ensureMoreSuggestions() {
        val current = _uiState.value
        if (!current.feedLoadedOnce && !current.isFeedLoading) {
            loadInitialFeed(isRefresh = false)
        } else if (current.feedHasMore && !current.isFeedLoadingMore) {
            loadMoreFeed(manualRetry = false)
        }
    }

    fun loadCollection(kind: SangamCollectionKind, forceRefresh: Boolean = false) {
        val existing = _uiState.value.collections[kind] ?: SangamCollectionState()
        if (existing.isLoading || (existing.hasLoadedOnce && !forceRefresh)) return

        _uiState.update { state ->
            val updated = state.collections.toMutableMap()
            updated[kind] = existing.copy(isLoading = true, error = null)
            state.copy(collections = updated)
        }
        viewModelScope.launch {
            val res = SangamRepository.fetchInitialCollection(getApplication(), kind)
            res.onSuccess { page ->
                _uiState.update { state ->
                    val updated = state.collections.toMutableMap()
                    updated[kind] = SangamCollectionState(
                        posts = page.posts,
                        totalCount = page.totalCount,
                        nextOffset = page.nextOffset,
                        hasMore = page.hasMore,
                        isLoading = false,
                        isLoadingMore = false,
                        hasLoadedOnce = true,
                        error = null
                    )
                    state.copy(collections = updated)
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    val updated = state.collections.toMutableMap()
                    updated[kind] = existing.copy(
                        isLoading = false,
                        error = err.message ?: "डेटा लोड नहीं हो सका"
                    )
                    state.copy(collections = updated)
                }
            }
        }
    }

    fun loadMoreCollection(kind: SangamCollectionKind) {
        val existing = _uiState.value.collections[kind] ?: return
        if (existing.isLoadingMore || !existing.hasMore) return

        _uiState.update { state ->
            val updated = state.collections.toMutableMap()
            updated[kind] = existing.copy(isLoadingMore = true)
            state.copy(collections = updated)
        }
        viewModelScope.launch {
            val result = SangamRepository.fetchMoreCollectionPosts(
                context = getApplication(),
                kind = kind,
                offset = existing.nextOffset,
                limit = 12
            )
            result.onSuccess { res ->
                _uiState.update { state ->
                    val cur = state.collections[kind] ?: SangamCollectionState()
                    val updated = state.collections.toMutableMap()
                    if (res.ok) {
                        val merged = (cur.posts + res.posts).distinctBy { it.id }
                        updated[kind] = cur.copy(
                            posts = merged,
                            totalCount = maxOf(cur.totalCount, merged.size),
                            nextOffset = res.nextOffset,
                            hasMore = res.hasMore,
                            isLoadingMore = false
                        )
                    } else {
                        updated[kind] = cur.copy(isLoadingMore = false)
                    }
                    state.copy(collections = updated)
                }
            }.onFailure {
                _uiState.update { state ->
                    val cur = state.collections[kind] ?: SangamCollectionState()
                    val updated = state.collections.toMutableMap()
                    updated[kind] = cur.copy(isLoadingMore = false)
                    state.copy(collections = updated, toastMessage = "नेटवर्क त्रुटि ⚠️")
                }
            }
        }
    }

    fun toggleLike(postId: Long) {
        viewModelScope.launch {
            val res = SangamRepository.performPostAction(getApplication(), "like", postId)
            res.onSuccess { data ->
                if (!data.ok) {
                    showToast(data.message.ifBlank { "लाइक अपडेट नहीं हुआ ⚠️" })
                    return@onSuccess
                }
                applyPostUpdate(postId) { p ->
                    p.copy(viewerLiked = data.activeState, likes = data.count)
                }
                if (!data.activeState) {
                    removePostFromCollectionIfInactive(SangamCollectionKind.LIKED, postId)
                }
                showToast(if (data.activeState) "लाइक किया 👍" else "लाइक हटाया 👍🏻")
            }.onFailure {
                showToast("नेटवर्क त्रुटि ⚠️")
            }
        }
    }

    fun toggleNamaskar(postId: Long) {
        viewModelScope.launch {
            val res = SangamRepository.performPostAction(getApplication(), "namaskar", postId)
            res.onSuccess { data ->
                if (!data.ok) {
                    showToast(data.message.ifBlank { "नमस्कार अपडेट नहीं हुआ ⚠️" })
                    return@onSuccess
                }
                applyPostUpdate(postId) { p ->
                    p.copy(viewerNamaskar = data.activeState, namaskars = data.count)
                }
                if (!data.activeState) {
                    removePostFromCollectionIfInactive(SangamCollectionKind.NAMASKAR, postId)
                }
                showToast(if (data.activeState) "नमस्कार अर्पित 🙏" else "नमस्कार हटाया 🙏🏻")
            }.onFailure {
                showToast("नेटवर्क त्रुटि ⚠️")
            }
        }
    }

    fun toggleSave(postId: Long) {
        viewModelScope.launch {
            val res = SangamRepository.performPostAction(getApplication(), "save", postId)
            res.onSuccess { data ->
                if (!data.ok) {
                    showToast(data.message.ifBlank { "सेव अपडेट नहीं हुआ ⚠️" })
                    return@onSuccess
                }
                applyPostUpdate(postId) { p ->
                    p.copy(viewerSaved = data.activeState)
                }
                if (!data.activeState) {
                    removePostFromCollectionIfInactive(SangamCollectionKind.SAVED, postId)
                }
                showToast(if (data.activeState) "Saved 🔖" else "Saved से हटाया 🔖")
            }.onFailure {
                showToast("नेटवर्क त्रुटि ⚠️")
            }
        }
    }

    fun openShareSheet(post: SangamPost) {
        _uiState.update {
            it.copy(
                sharePost = post,
                sharedPostIds = it.sharedPostIds + post.id
            )
        }
        viewModelScope.launch {
            val res = SangamRepository.performPostAction(getApplication(), "share_bump", post.id)
            res.onSuccess { data ->
                if (data.ok) {
                    applyPostUpdate(post.id) { p -> p.copy(shares = data.count) }
                }
            }
        }
    }

    fun closeShareSheet() {
        _uiState.update { it.copy(sharePost = null) }
    }

    fun toggleFollow(username: String, accountId: Long, onRequireLogin: () -> Unit = {}) {
        val key = username.trim().lowercase()
        if (key.isBlank() || _uiState.value.followBusyUsernames.contains(key)) return

        _uiState.update { it.copy(followBusyUsernames = it.followBusyUsernames + key) }
        viewModelScope.launch {
            val result = SangamRepository.toggleFollow(getApplication(), username, accountId)
            result.onSuccess { res ->
                _uiState.update { state ->
                    val busy = state.followBusyUsernames - key
                    if (!res.ok) {
                        state.copy(
                            followBusyUsernames = busy,
                            toastMessage = res.message.ifBlank { "फ़ॉलो अपडेट नहीं हो पाया" }
                        )
                    } else {
                        val updatedFeed = state.feedPosts.map { p ->
                            if (p.owner.username.equals(username, ignoreCase = true)) {
                                p.copy(
                                    isFollowed = res.isFollowing,
                                    owner = p.owner.copy(
                                        id = if (p.owner.id > 0L) p.owner.id else res.resolvedAccountId,
                                        followers = if (res.followersCount > 0) res.followersCount else p.owner.followers
                                    )
                                )
                            } else p
                        }
                        val updatedSuggestions = state.suggestions.map { s ->
                            if (s.username.equals(username, ignoreCase = true)) {
                                s.copy(
                                    isFollowed = res.isFollowing,
                                    accountId = if (s.accountId > 0L) s.accountId else res.resolvedAccountId
                                )
                            } else s
                        }
                        val updatedFocused = state.deepLinkedFocusedPost?.let { fp ->
                            if (fp.owner.username.equals(username, ignoreCase = true)) {
                                fp.copy(
                                    isFollowed = res.isFollowing,
                                    owner = fp.owner.copy(
                                        id = if (fp.owner.id > 0L) fp.owner.id else res.resolvedAccountId,
                                        followers = if (res.followersCount > 0) res.followersCount else fp.owner.followers
                                    )
                                )
                            } else fp
                        }
                        val updatedActiveProfile = state.userProfileData?.let { prof ->
                            if (prof.username.equals(username, ignoreCase = true)) {
                                val nextFollowers = if (res.followersCount > 0) {
                                    res.followersCount
                                } else {
                                    val delta = if (res.isFollowing && !prof.isFollowing) 1
                                    else if (!res.isFollowing && prof.isFollowing) -1 else 0
                                    (prof.followersCount + delta).coerceAtLeast(0)
                                }
                                prof.copy(
                                    isFollowing = res.isFollowing,
                                    followersCount = nextFollowers,
                                    sangamId = if (prof.sangamId > 0L) prof.sangamId else res.resolvedAccountId,
                                    orgProfile = prof.orgProfile?.copy(
                                        isFollowing = res.isFollowing,
                                        followersCount = nextFollowers,
                                        sangamId = if (prof.orgProfile.sangamId > 0L) prof.orgProfile.sangamId else res.resolvedAccountId
                                    )
                                )
                            } else prof
                        }
                        state.copy(
                            followBusyUsernames = busy,
                            feedPosts = updatedFeed,
                            suggestions = updatedSuggestions,
                            deepLinkedFocusedPost = updatedFocused,
                            userProfileData = updatedActiveProfile,
                            toastMessage = if (res.isFollowing) "अब आप फ़ॉलो कर रहे हैं ✓" else "अनफ़ॉलो किया गया"
                        )
                    }
                }
                if (res.requiresLogin) {
                    onRequireLogin()
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        followBusyUsernames = it.followBusyUsernames - key,
                        toastMessage = "नेटवर्क त्रुटि ⚠️"
                    )
                }
            }
        }
    }

    fun openStoryViewer(userIndex: Int) {
        if (userIndex in _uiState.value.stories.indices) {
            _uiState.update { it.copy(activeStoryUserIndex = userIndex) }
        }
    }

    fun closeStoryViewer() {
        _uiState.update { it.copy(activeStoryUserIndex = null) }
    }

    fun openLightbox(post: SangamPost, media: SangamMediaItem, slideIndex: Int, totalSlides: Int) {
        _uiState.update {
            it.copy(
                lightboxTarget = SangamLightboxTarget(
                    post = post,
                    media = media,
                    slideIndex = slideIndex,
                    totalSlides = totalSlides
                )
            )
        }
    }

    fun closeLightbox() {
        _uiState.update { it.copy(lightboxTarget = null) }
    }

    fun openUserProfile(
        username: String,
        seedOwner: SangamPostOwner? = null,
        seedProfile: SangamUserProfileData? = null
    ) {
        val cleanUser = username.trim().trimStart('@')
        if (cleanUser.isBlank()) {
            showToast("प्रोफ़ाइल उपलब्ध नहीं है")
            return
        }

        val cachedOwn = SanatanamNetworkClient.loadCachedProfile(getApplication())
        val isLikelyOwn = cachedOwn != null && cachedOwn.username.equals(cleanUser, ignoreCase = true)

        val resolvedSeed = seedProfile ?: seedOwner?.let { owner ->
            val knownPosts = _uiState.value.feedPosts.filter {
                it.owner.username.equals(cleanUser, ignoreCase = true)
            }
            SangamUserProfileData(
                username = cleanUser,
                sangamId = owner.id,
                nameHi = owner.name,
                nameEn = owner.name,
                profilePhotoUrl = owner.photo,
                profileFrameUrl = owner.frame,
                badgeIconUrl = owner.badge,
                membershipLabel = owner.badgeLabel,
                followersCount = owner.followers,
                isOwnProfile = isLikelyOwn,
                isFollowing = knownPosts.firstOrNull()?.isFollowed ?: false,
                profileUrl = "https://shrisanatanam.com/sangam/$cleanUser",
                profileType = owner.type.ifBlank { "user" },
                isOrganisation = owner.type.equals("organisation", ignoreCase = true)
            )
        } ?: if (isLikelyOwn) {
            val locParts = listOf(cachedOwn.tahsil, cachedOwn.district, cachedOwn.state, cachedOwn.country)
                .filter { it.isNotBlank() }
                .distinct()
            SangamUserProfileData(
                username = cleanUser,
                nameHi = cachedOwn.naamHindi,
                nameEn = cachedOwn.nameEnglish,
                profilePhotoUrl = cachedOwn.profilePhoto1x1,
                coverPhotoUrl = cachedOwn.coverPhoto16x9,
                profileFrameUrl = cachedOwn.profileFrame,
                badgeIconUrl = cachedOwn.badgeIcon,
                membershipLabel = cachedOwn.membershipLabel,
                padTitle = cachedOwn.padTitle.ifBlank { cachedOwn.pad },
                bio = cachedOwn.bio,
                locationText = locParts.joinToString(", "),
                isOwnProfile = true,
                orgName = cachedOwn.orgName,
                orgTagline = cachedOwn.orgTagline,
                orgPhotoUrl = cachedOwn.orgPhoto,
                orgLink = cachedOwn.orgLink,
                profileUrl = "https://shrisanatanam.com/sangam/$cleanUser"
            )
        } else {
            null
        }

        _uiState.update { state ->
            val nextStack = if (state.currentDestination == SangamDestination.USER_PROFILE) {
                state.backStack
            } else {
                state.backStack.filterNot { it == SangamDestination.USER_PROFILE } + SangamDestination.USER_PROFILE
            }
            state.copy(
                backStack = nextStack,
                activeProfileUsername = cleanUser,
                userProfileData = resolvedSeed,
                isProfileLoading = true,
                profileError = null
            )
        }

        profileLoadJob?.cancel()
        profileLoadJob = viewModelScope.launch {
            val result = SangamUserProfileRepository.fetchUserProfile(
                context = getApplication(),
                username = cleanUser,
                seed = resolvedSeed
            )
            result.onSuccess { fetched ->
                _uiState.update { state ->
                    val upgradedSuggestions = if (com.example.data.isRealProfilePhotoUrl(fetched.profilePhotoUrl)) {
                        state.suggestions.map { s ->
                            if (s.username.equals(fetched.username, ignoreCase = true)) {
                                s.copy(
                                    name = fetched.displayName.ifBlank { s.name },
                                    photo = fetched.profilePhotoUrl,
                                    accountId = if (s.accountId > 0L) s.accountId else fetched.sangamId
                                )
                            } else s
                        }
                    } else state.suggestions

                    if (!state.activeProfileUsername.equals(cleanUser, ignoreCase = true)) {
                        state.copy(suggestions = upgradedSuggestions)
                    } else {
                        state.copy(
                            userProfileData = fetched,
                            suggestions = upgradedSuggestions,
                            isProfileLoading = false,
                            profileError = null
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    if (!state.activeProfileUsername.equals(cleanUser, ignoreCase = true)) {
                        state
                    } else {
                        state.copy(
                            isProfileLoading = false,
                            profileError = if (state.userProfileData == null) {
                                err.message ?: "प्रोफ़ाइल लोड नहीं हो सकी"
                            } else {
                                null
                            },
                            toastMessage = if (state.userProfileData != null) {
                                "ताज़ा प्रोफ़ाइल जानकारी लोड नहीं हो सकी ⚠️"
                            } else {
                                state.toastMessage
                            }
                        )
                    }
                }
            }
        }
    }

    fun retryActiveProfile() {
        val state = _uiState.value
        val uname = state.activeProfileUsername
        if (uname.isNotBlank()) {
            openUserProfile(username = uname, seedProfile = state.userProfileData)
        }
    }

    fun openOwnProfile(onRequireLogin: () -> Unit) {
        val cached = SanatanamNetworkClient.loadCachedProfile(getApplication())
        val uname = cached?.username.orEmpty().trim().trimStart('@')
        if (uname.isBlank() || uname == "sanatan_member") {
            onRequireLogin()
            return
        }
        openUserProfile(username = uname)
    }

    fun toggleActiveProfileFollow(onRequireLogin: () -> Unit = {}) {
        val prof = _uiState.value.userProfileData ?: return
        if (prof.isOrganisation && prof.sangamId > 0L) {
            val key = prof.username.trim().lowercase()
            if (key.isBlank() || _uiState.value.followBusyUsernames.contains(key)) return
            _uiState.update { it.copy(followBusyUsernames = it.followBusyUsernames + key) }
            viewModelScope.launch {
                val result = com.example.data.SangamOrgRepository.toggleOrgFollowDirect(
                    context = getApplication(),
                    username = prof.username,
                    sangamId = prof.sangamId
                )
                result.onSuccess { res ->
                    _uiState.update { state ->
                        val busy = state.followBusyUsernames - key
                        if (!res.ok) {
                            state.copy(
                                followBusyUsernames = busy,
                                toastMessage = res.msg.ifBlank { "फ़ॉलो अपडेट नहीं हो पाया" }
                            )
                        } else {
                            val updatedProfile = state.userProfileData?.let { cur ->
                                if (cur.username.equals(prof.username, ignoreCase = true)) {
                                    val nextFollowers = if (res.followersCount >= 0) res.followersCount else {
                                        val delta = if (res.isFollowing && !cur.isFollowing) 1
                                        else if (!res.isFollowing && cur.isFollowing) -1 else 0
                                        (cur.followersCount + delta).coerceAtLeast(0)
                                    }
                                    cur.copy(
                                        isFollowing = res.isFollowing,
                                        followersCount = nextFollowers,
                                        orgProfile = cur.orgProfile?.copy(
                                            isFollowing = res.isFollowing,
                                            followersCount = nextFollowers
                                        )
                                    )
                                } else cur
                            }
                            state.copy(
                                followBusyUsernames = busy,
                                userProfileData = updatedProfile,
                                toastMessage = if (res.isFollowing) "अब आप फ़ॉलो कर रहे हैं ✓" else "अनफ़ॉलो किया गया"
                            )
                        }
                    }
                    if (res.requiresLogin) {
                        onRequireLogin()
                    }
                }.onFailure {
                    _uiState.update {
                        it.copy(
                            followBusyUsernames = it.followBusyUsernames - key,
                            toastMessage = "नेटवर्क त्रुटि ⚠️"
                        )
                    }
                }
            }
        } else {
            toggleFollow(prof.username, prof.sangamId, onRequireLogin = onRequireLogin)
        }
    }

    fun showProfileComingSoon() {
        showToast("प्रोफ़ाइल पेज अगले अपडेट में जोड़ा जाएगा 🕉️")
    }

    fun showComingSoonDialog(featureTitle: String) {
        _uiState.update { it.copy(comingSoonFeatureTitle = featureTitle) }
    }

    fun dismissComingSoonDialog() {
        _uiState.update { it.copy(comingSoonFeatureTitle = null) }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun saveCoverImageToGallery(imageUrl: String, title: String) {
        viewModelScope.launch {
            SangamRepository.saveImageToGallery(getApplication(), imageUrl, title)
                .onSuccess { msg -> showToast(msg) }
                .onFailure { err -> showToast(err.message ?: "सेव करने में त्रुटि ⚠️") }
        }
    }

    private fun applyPostUpdate(postId: Long, transform: (SangamPost) -> SangamPost) {
        _uiState.update { state ->
            val updatedFeed = state.feedPosts.map { if (it.id == postId) transform(it) else it }
            val updatedCollections = state.collections.mapValues { (_, colState) ->
                colState.copy(posts = colState.posts.map { if (it.id == postId) transform(it) else it })
            }
            val updatedLightbox = state.lightboxTarget?.let { lb ->
                if (lb.post.id == postId) lb.copy(post = transform(lb.post)) else lb
            }
            val updatedShare = state.sharePost?.let { sp ->
                if (sp.id == postId) transform(sp) else sp
            }
            val updatedFocused = state.deepLinkedFocusedPost?.let { fp ->
                if (fp.id == postId) transform(fp) else fp
            }
            state.copy(
                feedPosts = updatedFeed,
                collections = updatedCollections,
                lightboxTarget = updatedLightbox,
                sharePost = updatedShare,
                deepLinkedFocusedPost = updatedFocused
            )
        }
    }

    private fun removePostFromCollectionIfInactive(kind: SangamCollectionKind, postId: Long) {
        _uiState.update { state ->
            val cur = state.collections[kind] ?: return@update state
            if (cur.posts.none { it.id == postId }) return@update state
            val updated = state.collections.toMutableMap()
            val remaining = cur.posts.filterNot { it.id == postId }
            updated[kind] = cur.copy(
                posts = remaining,
                totalCount = (cur.totalCount - 1).coerceAtLeast(remaining.size)
            )
            state.copy(collections = updated)
        }
    }
}
