package com.example.ui.sangam

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.SanatanamDeepLinkTarget
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamCollectionKind
import com.example.data.SangamDestination

@Composable
fun SangamPortalScreen(
    onOpenSanatanamHome: () -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenLogin: () -> Unit,
    initialDestination: SangamDestination? = null,
    initialPostTarget: SanatanamDeepLinkTarget.SangamPostOrUser? = null,
    onDeepLinkConsumed: () -> Unit = {},
    modifier: Modifier = Modifier,
    sangamViewModel: SangamViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by sangamViewModel.uiState.collectAsStateWithLifecycle()
    val isLoggedIn = SanatanamNetworkClient.isLoggedIn(context)

    LaunchedEffect(initialDestination, initialPostTarget) {
        if (initialPostTarget != null) {
            sangamViewModel.openDeepLinkPostOrUser(
                postId = initialPostTarget.postId,
                username = initialPostTarget.username,
                originalUrl = initialPostTarget.originalUrl
            )
            onDeepLinkConsumed()
        } else if (initialDestination != null) {
            sangamViewModel.navigateTo(initialDestination)
            onDeepLinkConsumed()
        }
    }

    BackHandler {
        if (!sangamViewModel.navigateBack()) {
            onOpenSanatanamHome()
        }
    }

    SangamShell(
        uiState = uiState,
        isLoggedIn = isLoggedIn,
        onSelectDestination = { dest ->
            if (dest == SangamDestination.FEED && uiState.currentDestination == SangamDestination.FEED) {
                sangamViewModel.loadInitialFeed(isRefresh = true)
            } else {
                sangamViewModel.navigateTo(dest)
            }
        },
        onOpenSanatanamHome = onOpenSanatanamHome,
        onOpenDashboard = onOpenDashboard,
        onOpenLogin = onOpenLogin,
        onShowComingSoon = { title -> sangamViewModel.showComingSoonDialog(title) },
        onDismissComingSoon = { sangamViewModel.dismissComingSoonDialog() },
        onClearToast = { sangamViewModel.clearToast() },
        modifier = modifier
    ) {
        AnimatedContent(
            targetState = uiState.currentDestination,
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 160)) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 120))
            },
            label = "sangam_destination_transition",
            modifier = Modifier.fillMaxSize()
        ) { destination ->
            when (destination) {
                SangamDestination.FEED -> {
                    SangamFeedScreen(
                        uiState = uiState,
                        onRefresh = { sangamViewModel.loadInitialFeed(isRefresh = true) },
                        onLoadMore = { sangamViewModel.loadMoreFeed(manualRetry = false) },
                        onRetryLoadMore = { sangamViewModel.loadMoreFeed(manualRetry = true) },
                        onStoryClick = { userIdx -> sangamViewModel.openStoryViewer(userIdx) },
                        onFollowClick = { username, id ->
                            sangamViewModel.toggleFollow(username, id, onRequireLogin = onOpenLogin)
                        },
                        onProfileRestrictedClick = { sangamViewModel.showProfileComingSoon() },
                        onMessageClick = { sangamViewModel.showComingSoonDialog("संवाद (Samvad)") },
                        onLikeClick = { postId -> sangamViewModel.toggleLike(postId) },
                        onNamaskarClick = { postId -> sangamViewModel.toggleNamaskar(postId) },
                        onShareClick = { post -> sangamViewModel.openShareSheet(post) },
                        onSaveClick = { postId -> sangamViewModel.toggleSave(postId) },
                        onMediaClick = { post, media, slideIdx, total ->
                            sangamViewModel.openLightbox(post, media, slideIdx, total)
                        },
                        onOpenDrishyamPlaceholder = {
                            sangamViewModel.navigateTo(SangamDestination.DRISHYAM)
                        },
                        onClearDeepLinkFilter = {
                            sangamViewModel.clearDeepLinkPostOrUserFilter()
                        }
                    )
                }

                SangamDestination.HOME -> {
                    SangamHomePlaceholderScreen(
                        onOpenFeed = { sangamViewModel.navigateTo(SangamDestination.FEED) }
                    )
                }

                SangamDestination.SEARCH -> {
                    SangamSearchPlaceholderScreen(
                        onOpenFeed = { sangamViewModel.navigateTo(SangamDestination.FEED) }
                    )
                }

                SangamDestination.DRISHYAM -> {
                    SangamDrishyamPlaceholderScreen(
                        onOpenFeed = { sangamViewModel.navigateTo(SangamDestination.FEED) }
                    )
                }

                SangamDestination.SHRUTI -> {
                    SangamShrutiPlaceholderScreen(
                        onOpenFeed = { sangamViewModel.navigateTo(SangamDestination.FEED) }
                    )
                }

                SangamDestination.LIKED,
                SangamDestination.NAMASKAR,
                SangamDestination.SAVED -> {
                    val kind = when (destination) {
                        SangamDestination.LIKED -> SangamCollectionKind.LIKED
                        SangamDestination.NAMASKAR -> SangamCollectionKind.NAMASKAR
                        SangamDestination.SAVED -> SangamCollectionKind.SAVED
                        else -> SangamCollectionKind.SAVED
                    }
                    val colState = uiState.collections[kind] ?: SangamCollectionState()
                    SangamCollectionScreen(
                        kind = kind,
                        collectionState = colState,
                        followBusyUsernames = uiState.followBusyUsernames,
                        sharedPostIds = uiState.sharedPostIds,
                        onBackToFeed = { sangamViewModel.navigateTo(SangamDestination.FEED) },
                        onRetry = { sangamViewModel.loadCollection(kind, forceRefresh = true) },
                        onLoadMore = { sangamViewModel.loadMoreCollection(kind) },
                        onProfileRestrictedClick = { sangamViewModel.showProfileComingSoon() },
                        onFollowClick = { username, id ->
                            sangamViewModel.toggleFollow(username, id, onRequireLogin = onOpenLogin)
                        },
                        onMessageClick = { sangamViewModel.showComingSoonDialog("संवाद (Samvad)") },
                        onLikeClick = { postId -> sangamViewModel.toggleLike(postId) },
                        onNamaskarClick = { postId -> sangamViewModel.toggleNamaskar(postId) },
                        onShareClick = { post -> sangamViewModel.openShareSheet(post) },
                        onSaveClick = { postId -> sangamViewModel.toggleSave(postId) },
                        onMediaClick = { post, media, slideIdx, total ->
                            sangamViewModel.openLightbox(post, media, slideIdx, total)
                        }
                    )
                }
            }
        }
    }

    // Full-Screen Story Viewer (plays full natural video without trimming!)
    val storyIdx = uiState.activeStoryUserIndex
    if (storyIdx != null && storyIdx in uiState.stories.indices) {
        SangamStoryViewerModal(
            stories = uiState.stories,
            initialUserIndex = storyIdx,
            onClose = { sangamViewModel.closeStoryViewer() }
        )
    }

    // Full-Screen Media Lightbox
    val lightbox = uiState.lightboxTarget
    if (lightbox != null) {
        SangamMediaLightboxModal(
            target = lightbox,
            isShared = uiState.sharedPostIds.contains(lightbox.post.id),
            onClose = { sangamViewModel.closeLightbox() },
            onLike = { postId -> sangamViewModel.toggleLike(postId) },
            onNamaskar = { postId -> sangamViewModel.toggleNamaskar(postId) },
            onShare = { post -> sangamViewModel.openShareSheet(post) },
            onSave = { postId -> sangamViewModel.toggleSave(postId) }
        )
    }

    // Bottom Share Sheet
    val sharePost = uiState.sharePost
    if (sharePost != null) {
        SangamShareBottomSheet(
            post = sharePost,
            onDismiss = { sangamViewModel.closeShareSheet() },
            onSamvadShareClick = { sangamViewModel.showComingSoonDialog("संवाद (Samvad)") },
            onSaveCoverImage = { imgUrl, title ->
                sangamViewModel.saveCoverImageToGallery(imgUrl, title)
            }
        )
    }
}
