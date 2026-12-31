package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import android.view.ViewGroup
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

import androidx.compose.animation.core.animateFloatAsState

/**
 * Inline looping, muted real movie/series trailer title-card player for Notes.
 * Plays official direct studio .m4v/.mp4 streams via native MediaPlayer + TextureView,
 * with a live YouTube trailer keyframe reel and/or poster artwork underneath so NO card
 * ever renders as a black rectangle (even during buffering or codec contention).
 */
@Composable
fun OfficialVideoTitleCard(
    title: String,
    trailerDirectUrl: String?,
    trailerYoutubeKey: String?,
    logoUrl: String?,
    posterUrl: String? = null,
    accentColor: Color,
    onPlayClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var directFailed by remember(trailerDirectUrl) { mutableStateOf(false) }
    var directFrameRendered by remember(trailerDirectUrl) { mutableStateOf(false) }
    val useDirect = !trailerDirectUrl.isNullOrBlank() && !directFailed
    val useTrailerReel = !trailerYoutubeKey.isNullOrBlank()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF070910),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.72f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .width(196.dp)
            .height(92.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Base layer: always render animated artwork/YouTube trailer stills so the card is NEVER black
            when {
                useTrailerReel -> {
                    YoutubeTrailerReelPlayer(
                        youtubeKey = trailerYoutubeKey!!,
                        title = title,
                        fallbackPosterUrl = posterUrl,
                        accentColor = accentColor,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                !posterUrl.isNullOrBlank() -> {
                    PosterMotionBackdrop(
                        posterUrl = posterUrl,
                        title = title,
                        accentColor = accentColor,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                else -> {
                    AmbientCinemaMotionBackdrop(
                        accentColor = accentColor,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Video layer: stays invisible until first decoded frame actually renders on surface
            if (useDirect) {
                val videoAlpha by animateFloatAsState(
                    targetValue = if (directFrameRendered) 1f else 0f,
                    animationSpec = tween(durationMillis = 260),
                    label = "card_video_alpha"
                )
                DirectTextureVideoPlayer(
                    videoUrl = trailerDirectUrl!!,
                    skipBlackIntroMs = 900,
                    firstFrameTimeoutMs = 9500L,
                    muted = true,
                    onFirstFrameRendered = { directFrameRendered = true },
                    onError = {
                        directFailed = true
                        directFrameRendered = false
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = videoAlpha }
                )
            }

            // Subtle dark bottom gradient so the official title logo / title stays crystal-clear
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.14f),
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )

            // Official English/textless studio title logo (PNG) or clean title label near bottom-left
            if (!logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = "$title official title card",
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.BottomStart,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 6.dp, end = 36.dp)
                        .height(26.dp)
                )
            } else {
                Text(
                    text = title.uppercase(),
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 8.dp, bottom = 6.dp, end = 34.dp)
                )
            }

            // Top-right play trailer indicator (opens full trailer player with sound when clicked)
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.72f),
                onClick = { onPlayClick?.invoke() },
                enabled = onPlayClick != null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircle,
                        contentDescription = "Play full trailer",
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterMotionBackdrop(
    posterUrl: String,
    title: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "poster_backdrop")
    val pan by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "poster_pan"
    )
    Box(modifier = modifier) {
        AmbientCinemaMotionBackdrop(accentColor = accentColor, modifier = Modifier.fillMaxSize())
        AsyncImage(
            model = posterUrl,
            contentDescription = "$title artwork",
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 1.06f
                    scaleY = 1.06f
                    translationY = pan
                }
        )
    }
}

@Composable
private fun YoutubeTrailerReelPlayer(
    youtubeKey: String,
    title: String,
    fallbackPosterUrl: String? = null,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    // Official real YouTube trailer storyboard/keyframe stills (zero bot-check or login errors)
    val frameUrls = remember(youtubeKey, fallbackPosterUrl) {
        buildList {
            add("https://i.ytimg.com/vi/$youtubeKey/hq720.jpg")
            add("https://i.ytimg.com/vi/$youtubeKey/1.jpg")
            add("https://i.ytimg.com/vi/$youtubeKey/2.jpg")
            add("https://i.ytimg.com/vi/$youtubeKey/3.jpg")
            add("https://i.ytimg.com/vi/$youtubeKey/hqdefault.jpg")
            if (!fallbackPosterUrl.isNullOrBlank()) add(fallbackPosterUrl)
        }
    }
    var frameIndex by remember(youtubeKey) { mutableIntStateOf(0) }
    var allFramesFailed by remember(youtubeKey) { mutableStateOf(false) }

    LaunchedEffect(youtubeKey) {
        while (true) {
            delay(1350L)
            frameIndex = (frameIndex + 1) % frameUrls.size
        }
    }

    val infinite = rememberInfiniteTransition(label = "trailer_reel_$youtubeKey")
    val zoom by infinite.animateFloat(
        initialValue = 1.03f,
        targetValue = 1.13f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reel_zoom"
    )
    val panX by infinite.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "reel_pan"
    )

    Box(modifier = modifier) {
        if (!fallbackPosterUrl.isNullOrBlank()) {
            PosterMotionBackdrop(
                posterUrl = fallbackPosterUrl,
                title = title,
                accentColor = accentColor,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AmbientCinemaMotionBackdrop(
                accentColor = accentColor,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (!allFramesFailed) {
            Crossfade(
                targetState = frameUrls[frameIndex],
                animationSpec = tween(durationMillis = 420),
                label = "frame_crossfade",
                modifier = Modifier.fillMaxSize()
            ) { url ->
                AsyncImage(
                    model = url,
                    contentDescription = "$title trailer preview",
                    contentScale = ContentScale.Crop,
                    onError = {
                        if (frameIndex == frameUrls.lastIndex) {
                            allFramesFailed = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                            translationX = panX
                        }
                )
            }
        }
    }
}

@Composable
private fun AmbientCinemaMotionBackdrop(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "ambient_card")
    val sweep by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_sweep"
    )
    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF0A0D18),
                    sweep to accentColor.copy(alpha = 0.42f),
                    1.0f to Color(0xFF070910)
                )
            )
        )
    )
}

@Composable
internal fun DirectTextureVideoPlayer(
    videoUrl: String,
    onError: () -> Unit,
    onPrepared: () -> Unit = {},
    onFirstFrameRendered: () -> Unit = {},
    skipBlackIntroMs: Int = 0,
    firstFrameTimeoutMs: Long = 0L,
    fitInside: Boolean = false,
    muted: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activePlayer by remember(videoUrl) { mutableStateOf<MediaPlayer?>(null) }
    var activeSurface by remember(videoUrl) { mutableStateOf<Surface?>(null) }
    var renderedFirstFrame by remember(videoUrl) { mutableStateOf(false) }

    LaunchedEffect(activePlayer, muted) {
        runCatching {
            val vol = if (muted) 0f else 1f
            activePlayer?.setVolume(vol, vol)
        }
    }

    if (firstFrameTimeoutMs > 0L) {
        LaunchedEffect(videoUrl, renderedFirstFrame) {
            if (!renderedFirstFrame) {
                delay(firstFrameTimeoutMs)
                if (!renderedFirstFrame) {
                    onError()
                }
            }
        }
    }

    DisposableEffect(videoUrl) {
        onDispose {
            runCatching { activePlayer?.stop() }
            runCatching { activePlayer?.release() }
            runCatching { activeSurface?.release() }
            activePlayer = null
            activeSurface = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                        val surface = Surface(st)
                        activeSurface = surface
                        val player = MediaPlayer()
                        activePlayer = player
                        runCatching {
                            player.setDataSource(context, Uri.parse(videoUrl))
                            player.setSurface(surface)
                            player.isLooping = true
                            val vol = if (muted) 0f else 1f
                            player.setVolume(vol, vol)
                            player.setOnVideoSizeChangedListener { _, vw, vh ->
                                if (vw > 0 && vh > 0 && w > 0 && h > 0) {
                                    val viewRatio = w.toFloat() / h.toFloat()
                                    val videoRatio = vw.toFloat() / vh.toFloat()
                                    val sx: Float
                                    val sy: Float
                                    if (fitInside) {
                                        // Full uncropped video frame (zero zoom/crop!)
                                        if (videoRatio > viewRatio) {
                                            sx = 1f
                                            sy = viewRatio / videoRatio
                                        } else {
                                            sx = videoRatio / viewRatio
                                            sy = 1f
                                        }
                                    } else {
                                        // Center-crop to fill portrait/card slot cleanly
                                        if (videoRatio > viewRatio) {
                                            sx = videoRatio / viewRatio
                                            sy = 1f
                                        } else {
                                            sx = 1f
                                            sy = viewRatio / videoRatio
                                        }
                                    }
                                    val m = Matrix()
                                    m.setScale(sx, sy, w / 2f, h / 2f)
                                    setTransform(m)
                                }
                            }
                            player.setOnInfoListener { _, what, _ ->
                                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                                    renderedFirstFrame = true
                                    onFirstFrameRendered()
                                }
                                false
                            }
                            player.setOnPreparedListener { mp ->
                                if (skipBlackIntroMs > 0) {
                                    runCatching {
                                        if (mp.duration > skipBlackIntroMs + 3000) {
                                            mp.seekTo(skipBlackIntroMs)
                                        }
                                    }
                                }
                                runCatching { mp.start() }
                                onPrepared()
                            }
                            player.setOnErrorListener { _, _, _ ->
                                onError()
                                true
                            }
                            player.prepareAsync()
                        }.onFailure {
                            onError()
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        runCatching { activePlayer?.stop() }
                        runCatching { activePlayer?.release() }
                        runCatching { activeSurface?.release() }
                        activePlayer = null
                        activeSurface = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) {
                        if (!renderedFirstFrame) {
                            renderedFirstFrame = true
                            onFirstFrameRendered()
                        }
                    }
                }
            }
        }
    )
}

