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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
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
    val player = remember(videoUrl, loopPlayback) {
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

    LaunchedEffect(isPaused) {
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
                if (playbackState == Player.STATE_ENDED) {
                    onVideoEnded?.invoke()
                }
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
        modifier = modifier
    )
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
    val context = LocalContext.current
    val post = target.post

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
                .background(Color.Black.copy(alpha = 0.96f))
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("sangam_media_lightbox")
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = (post.title.ifBlank { post.owner.name }.ifBlank { "दिव्य दर्शन" }) +
                        if (target.totalSlides > 1) " · ${target.slideIndex + 1}/${target.totalSlides}" else "",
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

            // Center media
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (target.media.isVideo) {
                    SangamExoVideoPlayer(
                        videoUrl = target.media.resolvedMediaUrl,
                        useController = true,
                        isMuted = false,
                        isPaused = false,
                        loopPlayback = false,
                        resizeToFit = true,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(target.media.resolvedMediaUrl)
                            .crossfade(true)
                            .build(),
                        imageLoader = SanatanamNetworkClient.imageLoader(context),
                        error = painterResource(id = R.drawable.shri_sanatanam_logo),
                        contentDescription = post.title.ifBlank { post.owner.name },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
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
