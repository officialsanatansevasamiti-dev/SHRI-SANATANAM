package com.example.ui.sangam

import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamPost
import com.example.data.SangamStoryUser
import com.example.ui.theme.PoppinsFontFamily
import com.example.util.QrAndCardHelper
import kotlinx.coroutines.delay
import java.net.URLEncoder

internal enum class StorySlideTimingMode {
    FIXED_IMAGE_TIMER,
    FULL_NATURAL_VIDEO_DURATION
}

internal fun resolveStorySlideTimingMode(isVideo: Boolean): StorySlideTimingMode {
    return if (isVideo) {
        StorySlideTimingMode.FULL_NATURAL_VIDEO_DURATION
    } else {
        StorySlideTimingMode.FIXED_IMAGE_TIMER
    }
}

internal fun computeStoryVideoProgressFraction(positionMs: Long, durationMs: Long): Float {
    if (durationMs <= 0L || durationMs == C.TIME_UNSET) return 0f
    return (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

@OptIn(UnstableApi::class)
@Composable
fun SangamExoVideoPlayer(
    videoUrl: String,
    modifier: Modifier = Modifier,
    useController: Boolean = true,
    isMuted: Boolean = false,
    isPaused: Boolean = false,
    loopPlayback: Boolean = false,
    resizeToFit: Boolean = true,
    onProgressUpdate: ((positionMs: Long, durationMs: Long) -> Unit)? = null,
    onVideoEnded: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var retryKey by remember(videoUrl) { mutableIntStateOf(0) }
    var isBuffering by remember(videoUrl, retryKey) { mutableStateOf(true) }
    var hasError by remember(videoUrl, retryKey) { mutableStateOf(false) }

    val player = remember(videoUrl, loopPlayback, retryKey) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUrl))
            repeatMode = if (loopPlayback) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            prepare()
            playWhenReady = !isPaused
        }
    }

    LaunchedEffect(isMuted) {
        player.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(isPaused, player) {
        player.playWhenReady = !isPaused
        if (isPaused) {
            player.pause()
        } else {
            player.play()
        }
    }

    DisposableEffect(player, onVideoEnded) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    hasError = false
                }
                if (playbackState == Player.STATE_ENDED) {
                    onVideoEnded?.invoke()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                hasError = true
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(player, onProgressUpdate) {
        if (onProgressUpdate == null) return@LaunchedEffect
        while (true) {
            onProgressUpdate(player.currentPosition, player.duration)
            delay(65L)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    this.useController = useController
                    this.resizeMode = if (resizeToFit) {
                        AspectRatioFrameLayout.RESIZE_MODE_FIT
                    } else {
                        AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    }
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                if (view.player !== player) {
                    view.player = player
                }
                view.useController = useController
            },
            modifier = Modifier.fillMaxSize()
        )
        if (isBuffering && !hasError) {
            CircularProgressIndicator(
                color = SangamGoldChampagne,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(36.dp)
            )
        }
        if (hasError) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.6f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = SangamGoldChampagne,
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = "वीडियो लोड नहीं हो सका",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                    )
                    Surface(
                        onClick = {
                            hasError = false
                            isBuffering = true
                            retryKey++
                        },
                        shape = RoundedCornerShape(50),
                        color = SangamBhagwaOrange,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "पुनः प्रयास करें",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SangamStoryViewerModal(
    stories: List<SangamStoryUser>,
    initialUserIndex: Int,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var userIndex by remember(initialUserIndex) {
        mutableIntStateOf(initialUserIndex.coerceIn(0, (stories.size - 1).coerceAtLeast(0)))
    }
    var slideIndex by remember { mutableIntStateOf(0) }
    var slideProgress by remember { mutableFloatStateOf(0f) }
    var isPaused by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }

    val activeUser = stories.getOrNull(userIndex)
    val activeSlide = activeUser?.slides?.getOrNull(slideIndex)

    fun goNext() {
        val slidesCount = activeUser?.slides?.size ?: 0
        if (slideIndex < slidesCount - 1) {
            slideIndex++
            slideProgress = 0f
            isPaused = false
        } else if (userIndex < stories.size - 1) {
            userIndex++
            slideIndex = 0
            slideProgress = 0f
            isPaused = false
        } else {
            onClose()
        }
    }

    fun goPrev() {
        if (slideIndex > 0) {
            slideIndex--
            slideProgress = 0f
            isPaused = false
        } else if (userIndex > 0) {
            userIndex--
            val prevSlides = stories[userIndex].slides
            slideIndex = (prevSlides.size - 1).coerceAtLeast(0)
            slideProgress = 0f
            isPaused = false
        } else {
            slideProgress = 0f
        }
    }

    // ONLY run fixed 4.5s progress timer for IMAGE slides.
    // Video slides NEVER get trimmed on a timer; they play full duration until STATE_ENDED.
    LaunchedEffect(userIndex, slideIndex, activeSlide?.id, activeSlide?.isVideo, isPaused) {
        val slide = activeSlide ?: return@LaunchedEffect
        val mode = resolveStorySlideTimingMode(slide.isVideo)
        if (mode == StorySlideTimingMode.FIXED_IMAGE_TIMER) {
            val totalMs = 4500L
            val stepMs = 50L
            while (slideProgress < 1f) {
                delay(stepMs)
                if (!isPaused) {
                    slideProgress = (slideProgress + stepMs.toFloat() / totalMs.toFloat()).coerceAtMost(1f)
                }
            }
            goNext()
        }
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(onBack = onClose)

        if (activeUser == null || activeSlide == null) {
            onClose()
            return@Dialog
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .testTag("sangam_story_viewer_modal")
        ) {
            // Media Surface (Full natural video OR image)
            if (activeSlide.isVideo) {
                SangamExoVideoPlayer(
                    videoUrl = activeSlide.resolvedSrc,
                    useController = false,
                    isMuted = isMuted,
                    isPaused = isPaused,
                    loopPlayback = false,
                    resizeToFit = true,
                    onProgressUpdate = { posMs, durMs ->
                        slideProgress = computeStoryVideoProgressFraction(posMs, durMs)
                    },
                    onVideoEnded = { goNext() },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("story_full_video_player")
                )
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(activeSlide.resolvedSrc)
                        .crossfade(true)
                        .build(),
                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                    contentDescription = activeSlide.caption.ifBlank { activeUser.name },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("story_image_view")
                )
            }

            // Left 1/3 Prev & Right 2/3 Next tap overlay
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(userIndex, slideIndex) {
                        detectTapGestures(
                            onTap = { offset ->
                                if (offset.x < size.width / 3f) {
                                    goPrev()
                                } else {
                                    goNext()
                                }
                            }
                        )
                    }
            ) {
                Spacer(modifier = Modifier.weight(1f).fillMaxHeight())
            }

            // Top Scrim + Progress Bars + Author Header
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    activeUser.slides.forEachIndexed { idx, _ ->
                        val frac = when {
                            idx < slideIndex -> 1f
                            idx == slideIndex -> slideProgress
                            else -> 0f
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(frac.coerceIn(0f, 1f))
                                    .background(SangamGold)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(activeUser.photo)
                                .crossfade(false)
                                .build(),
                            imageLoader = SanatanamNetworkClient.imageLoader(context),
                            error = painterResource(id = R.drawable.shri_sanatanam_logo),
                            contentDescription = activeUser.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, SangamGold, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activeUser.name,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${slideIndex + 1} / ${activeUser.slides.size}" +
                                    if (activeSlide.time.isNotBlank()) " · ${activeSlide.time}" else "",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 11.sp,
                                    color = SangamGoldChampagne
                                ),
                                maxLines = 1
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (activeSlide.isVideo) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { isMuted = !isMuted },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = if (isMuted) "आवाज़ चालू करें" else "म्यूट करें",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { isPaused = !isPaused },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                contentDescription = if (isPaused) "चलाएं" else "रोकें",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onClose)
                                .testTag("story_close_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "स्टोरी बंद करें",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Caption Overlay
            if (activeSlide.caption.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                            )
                        )
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 20.dp)
                ) {
                    Text(
                        text = activeSlide.caption,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = Color.White
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

internal fun formatMediaCounter(currentIndexZeroBased: Int, totalCount: Int): String {
    if (totalCount <= 0) return "0/0"
    val safeIndex = currentIndexZeroBased.coerceIn(0, totalCount - 1)
    return "${safeIndex + 1}/$totalCount"
}

internal fun clampZoomScale(scale: Float, minScale: Float = 1f, maxScale: Float = 4f): Float {
    return scale.coerceIn(minScale, maxScale)
}

internal fun clampPanOffset(offset: Float, containerSizePx: Float, scale: Float): Float {
    if (scale <= 1f || containerSizePx <= 0f) return 0f
    val maxPan = (containerSizePx * (scale - 1f)) / 2f
    return offset.coerceIn(-maxPan, maxPan)
}

@Composable
fun SangamMediaLightboxModal(
    target: SangamLightboxTarget,
    isShared: Boolean = false,
    onClose: () -> Unit,
    onLike: (Long) -> Unit,
    onNamaskar: (Long) -> Unit,
    onShare: (SangamPost) -> Unit,
    onSave: (Long) -> Unit
) {
    val post = target.post
    val mediaList = remember(post.id, post.media, target.media) {
        post.media.ifEmpty { listOf(target.media) }
    }
    val initialPage = remember(target.slideIndex, mediaList.size) {
        target.slideIndex.coerceIn(0, (mediaList.size - 1).coerceAtLeast(0))
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { mediaList.size }
    )
    var currentScale by remember { mutableFloatStateOf(1f) }
    var resetSignal by remember { mutableIntStateOf(0) }
    val activeItem = mediaList.getOrNull(pagerState.currentPage)
    val isCurrentImageZoomed = activeItem?.isVideo != true && currentScale > 1.05f

    LaunchedEffect(pagerState.currentPage) {
        currentScale = 1f
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(onBack = onClose)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.98f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("sangam_media_lightbox")
        ) {
            // Top bar: Title + always-visible Media Counter + Zoom Reset + Close Button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = post.title.ifBlank { post.owner.name }.ifBlank { "दिव्य दर्शन" },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = SangamGoldChampagne
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = SangamMaroonDeep.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.75f)),
                    modifier = Modifier.testTag("lightbox_media_counter")
                ) {
                    Text(
                        text = formatMediaCounter(pagerState.currentPage, mediaList.size),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = SangamGoldChampagne
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                if (isCurrentImageZoomed) {
                    Surface(
                        onClick = {
                            resetSignal++
                            currentScale = 1f
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("lightbox_reset_zoom_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(10.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomOutMap,
                                contentDescription = "ज़ूम रीसेट करें",
                                tint = SangamGoldChampagne,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClose)
                        .testTag("lightbox_close_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "बंद करें",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Full-Screen Swipeable Media Pager (Photos with Pinch/Double-Tap Zoom + Videos with Controls)
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = !isCurrentImageZoomed,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("lightbox_media_pager")
            ) { pageIndex ->
                val item = mediaList[pageIndex]
                val isCurrentPage = pagerState.currentPage == pageIndex
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.isVideo) {
                        // Video pages never receive photo-zoom gestures; swipe left/right works seamlessly
                        SangamExoVideoPlayer(
                            videoUrl = item.resolvedMediaUrl,
                            useController = true,
                            isMuted = false,
                            isPaused = !isCurrentPage,
                            loopPlayback = false,
                            resizeToFit = true,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("lightbox_video_page_$pageIndex")
                        )
                    } else {
                        ZoomableLightboxImage(
                            imageUrl = item.resolvedMediaUrl,
                            contentDescription = "${post.title.ifBlank { post.owner.name }} · ${formatMediaCounter(pageIndex, mediaList.size)}",
                            isCurrentPage = isCurrentPage,
                            resetSignal = resetSignal,
                            onScaleChanged = { newScale ->
                                if (isCurrentPage) {
                                    currentScale = newScale
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("lightbox_image_page_$pageIndex")
                        )
                    }
                }
            }

            // Subtle dot indicator when post has multiple media items
            if (mediaList.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val visibleCount = mediaList.size.coerceAtMost(12)
                    repeat(visibleCount) { dotIdx ->
                        val active = dotIdx == pagerState.currentPage.coerceAtMost(visibleCount - 1)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .size(if (active) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) SangamGoldChampagne
                                    else Color.White.copy(alpha = 0.35f)
                                )
                        )
                    }
                }
            }

            // Bottom 4 actions bar matching feed.php lightbox
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SangamMaroonDeep.copy(alpha = 0.85f))
                    .border(BorderStroke(1.dp, SangamGold.copy(alpha = 0.4f)))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LightboxActionBtn(
                    outlineIconRes = R.drawable.ic_sangam_namaskar_outline,
                    filledIconRes = R.drawable.ic_sangam_namaskar_filled,
                    label = "नमस्कार",
                    active = post.viewerNamaskar,
                    onClick = { onNamaskar(post.id) }
                )
                LightboxActionBtn(
                    outlineIconRes = R.drawable.ic_sangam_like_outline,
                    filledIconRes = R.drawable.ic_sangam_like_filled,
                    label = "लाइक",
                    active = post.viewerLiked,
                    onClick = { onLike(post.id) }
                )
                LightboxActionBtn(
                    outlineIconRes = R.drawable.ic_sangam_share_outline,
                    filledIconRes = R.drawable.ic_sangam_share_filled,
                    label = "शेयर",
                    active = isShared,
                    onClick = { onShare(post) }
                )
                LightboxActionBtn(
                    outlineIconRes = R.drawable.ic_sangam_save_outline,
                    filledIconRes = R.drawable.ic_sangam_save_filled,
                    label = if (post.viewerSaved) "सेव्ड" else "सेव",
                    active = post.viewerSaved,
                    onClick = { onSave(post.id) }
                )
            }
        }
    }
}

@Composable
private fun ZoomableLightboxImage(
    imageUrl: String,
    contentDescription: String,
    isCurrentPage: Boolean,
    resetSignal: Int,
    onScaleChanged: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var retryKey by remember(imageUrl) { mutableIntStateOf(0) }

    val resetZoom: () -> Unit = {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
        onScaleChanged(1f)
    }

    LaunchedEffect(isCurrentPage) {
        if (!isCurrentPage && scale > 1f) {
            resetZoom()
        }
    }

    LaunchedEffect(resetSignal) {
        if (resetSignal > 0 && scale > 1f) {
            resetZoom()
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { containerSize = it }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = {
                        if (scale > 1.15f) {
                            resetZoom()
                        } else {
                            scale = 2.5f
                            offsetX = 0f
                            offsetY = 0f
                            onScaleChanged(2.5f)
                        }
                    }
                )
            }
            .pointerInput(containerSize) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount >= 2 || scale > 1.01f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            if (pressedCount >= 2 || zoomChange != 1f) {
                                val nextScale = clampZoomScale(scale * zoomChange)
                                scale = nextScale
                                offsetX = clampPanOffset(offsetX + panChange.x, containerSize.width.toFloat(), nextScale)
                                offsetY = clampPanOffset(offsetY + panChange.y, containerSize.height.toFloat(), nextScale)
                                onScaleChanged(nextScale)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (scale > 1.01f) {
                                offsetX = clampPanOffset(offsetX + panChange.x, containerSize.width.toFloat(), scale)
                                offsetY = clampPanOffset(offsetY + panChange.y, containerSize.height.toFloat(), scale)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageUrl)
                .setParameter("retry_key", retryKey, memoryCacheKey = null)
                .crossfade(true)
                .build(),
            imageLoader = SanatanamNetworkClient.imageLoader(context),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            loading = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        color = SangamGoldChampagne,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(34.dp)
                    )
                }
            },
            error = {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, SangamGold.copy(alpha = 0.6f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = SangamGoldChampagne,
                                modifier = Modifier.size(30.dp)
                            )
                            Text(
                                text = "फ़ोटो लोड नहीं हो सकी",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            )
                            Surface(
                                onClick = { retryKey++ },
                                shape = RoundedCornerShape(50),
                                color = SangamBhagwaOrange,
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "पुनः प्रयास करें",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp,
                                            color = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offsetX
                    translationY = offsetY
                }
        )
    }
}

@Composable
private fun LightboxActionBtn(
    @DrawableRes outlineIconRes: Int,
    @DrawableRes filledIconRes: Int,
    label: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val contentTint = if (active) SangamBhagwaOrange else SangamGoldChampagne
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (active) SangamBhagwaOrange.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.1f),
        border = if (active) BorderStroke(1.dp, SangamBhagwaOrange.copy(alpha = 0.75f)) else null,
        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                painter = painterResource(id = if (active) filledIconRes else outlineIconRes),
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = contentTint
                )
            )
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SangamShareBottomSheet(
    post: SangamPost,
    onDismiss: () -> Unit,
    onSamvadShareClick: () -> Unit,
    onSaveCoverImage: (imageUrl: String, title: String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val shareText = remember(post) {
        val headline = post.title.ifBlank { post.caption }.ifBlank { post.owner.name }.take(140)
        "$headline\n\n${post.permalink}\n\n🚩 ॥ जय सनातनम् ॥"
    }
    val coverImg = post.primaryCoverOrThumb

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SangamCreamCard,
        modifier = Modifier.testTag("sangam_share_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .padding(bottom = 18.dp)
        ) {
            Text(
                text = "शेयर करें",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = SangamMaroonDarkInk
                ),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Text(
                text = "ऊपर — संवाद · नीचे — सोशल / गैलरी",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 11.5.sp,
                    color = SangamMaroonPrimary.copy(alpha = 0.8f)
                ),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Top: Share to Samvad
            Surface(
                onClick = {
                    onDismiss()
                    onSamvadShareClick()
                },
                shape = RoundedCornerShape(16.dp),
                color = SangamMaroonPrimary,
                border = BorderStroke(1.dp, SangamGold),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "💬", fontSize = 24.sp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "शेयर टू संवाद",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                        )
                        Text(
                            text = "अपने संवाद संपर्कों को भेजें",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 11.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = SangamGoldBright
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4 Social & Copy options
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ShareGridItem(emoji = "📱", label = "WhatsApp") {
                    val encoded = URLEncoder.encode(shareText, "UTF-8")
                    val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=$encoded"))
                    runCatching { context.startActivity(waIntent) }
                    onDismiss()
                }
                ShareGridItem(emoji = "📘", label = "Facebook") {
                    val url = URLEncoder.encode(post.permalink, "UTF-8")
                    QrAndCardHelper.openExternalUrl(context, "https://www.facebook.com/sharer/sharer.php?u=$url")
                    onDismiss()
                }
                ShareGridItem(emoji = "𝕏", label = "X") {
                    val txt = URLEncoder.encode(shareText, "UTF-8")
                    val url = URLEncoder.encode(post.permalink, "UTF-8")
                    QrAndCardHelper.openExternalUrl(context, "https://twitter.com/intent/tweet?text=$txt&url=$url")
                    onDismiss()
                }
                ShareGridItem(emoji = "🔗", label = "लिंक कॉपी") {
                    QrAndCardHelper.copyToClipboard(context, "Sangam Link", post.permalink, "लिंक कॉपी हो गया 🔗")
                    onDismiss()
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Save Image + System Share
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = {
                        onSaveCoverImage(coverImg, post.title.ifBlank { post.owner.name })
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = SangamCreamBg,
                    border = BorderStroke(1.dp, SangamGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = SangamMaroonDarkInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "गैलरी में सेव",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = SangamMaroonDarkInk
                            )
                        )
                    }
                }
                Surface(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, post.title.ifBlank { "Shri Sanatanam" })
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "पोस्ट साझा करें"))
                        }
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = SangamGoldChampagne.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, SangamGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            tint = SangamMaroonDarkInk,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "अन्य शेयर",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = SangamMaroonDarkInk
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareGridItem(
    emoji: String,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(SangamGoldChampagne.copy(alpha = 0.45f))
                .border(1.dp, SangamGold.copy(alpha = 0.65f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(text = emoji, fontSize = 20.sp)
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = SangamMaroonDarkInk
            )
        )
    }
}
