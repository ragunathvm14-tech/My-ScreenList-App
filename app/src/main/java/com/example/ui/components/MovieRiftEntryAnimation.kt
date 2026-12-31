package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.tmdb.MediaItem
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/**
 * 5-second portrait video preview when tapping any movie or series.
 * Video plays in portrait for a full 5 seconds with audio (tap anywhere or click Skip to enter immediately).
 */
@Composable
fun MovieRiftEntryAnimation(
    item: MediaItem,
    initialTrailerUrl: String? = null,
    onResolveTrailerUrl: (suspend () -> String?)? = null,
    onFinished: () -> Unit
) {
    var resolvedTrailerUrl by remember(item.key, initialTrailerUrl) {
        mutableStateOf(initialTrailerUrl?.takeIf { it.isNotBlank() })
    }
    var isResolving by remember(item.key) {
        mutableStateOf(resolvedTrailerUrl.isNullOrBlank() && onResolveTrailerUrl != null)
    }
    var videoRendered by remember(item.key) { mutableStateOf(false) }
    var videoFailed by remember(item.key) { mutableStateOf(false) }

    LaunchedEffect(item.key, initialTrailerUrl) {
        if (resolvedTrailerUrl.isNullOrBlank() && onResolveTrailerUrl != null) {
            isResolving = true
            val found = withTimeoutOrNull(6500L) {
                runCatching { onResolveTrailerUrl() }.getOrNull()
            }
            if (!found.isNullOrBlank()) {
                resolvedTrailerUrl = found
            }
            isResolving = false
        }
    }

    val progress = remember(item.key) { Animatable(0f) }
    val totalMs = 5000

    // Full 5-second video clip plays as soon as first video frame renders!
    LaunchedEffect(videoRendered, isResolving, videoFailed, resolvedTrailerUrl) {
        if (videoRendered) {
            // Video rendered: play video clip for full 5 seconds!
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = totalMs, easing = LinearEasing)
            )
            onFinished()
        } else if (!isResolving && (videoFailed || resolvedTrailerUrl.isNullOrBlank())) {
            // No video found, proceed gracefully after short fade
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1800, easing = LinearEasing)
            )
            onFinished()
        }
    }

    // Safety timeout ensures overlay never hangs
    LaunchedEffect(item.key) {
        delay(10000L)
        onFinished()
    }

    val t = progress.value
    val exitAlpha = if (t > 0.92f) ((1f - t) / 0.08f).coerceIn(0f, 1f) else 1f

    val portraitImageUrl = item.posterUrl?.takeIf { it.isNotBlank() }
        ?: item.backdropUrl?.takeIf { it.isNotBlank() }

    val videoAlpha by animateFloatAsState(
        targetValue = if (videoRendered && !videoFailed) 1f else 0f,
        animationSpec = tween(220),
        label = "pure_portrait_video_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .graphicsLayer { alpha = exitAlpha }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
            .testTag("entry_portrait_video_overlay")
    ) {
        // Clean portrait visual underneath while video decodes
        if (!portraitImageUrl.isNullOrBlank()) {
            AsyncImage(
                model = portraitImageUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Pure full-bleed portrait video clip with sound
        val activeVideo = resolvedTrailerUrl?.takeIf { !videoFailed }
        if (!activeVideo.isNullOrBlank()) {
            DirectTextureVideoPlayer(
                videoUrl = activeVideo,
                skipBlackIntroMs = 800,
                muted = false,
                fitInside = false,
                onFirstFrameRendered = { videoRendered = true },
                onError = { videoFailed = true },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = videoAlpha }
            )
        }

        // Minimal Skip pill in bottom-right corner (48.dp touch target)
        val remSec = (((1f - t) * totalMs) / 1000f).coerceAtLeast(0f)
        Surface(
            onClick = onFinished,
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.62f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 20.dp)
                .heightIn(min = 48.dp)
                .testTag("entry_skip_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Skip preview",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "  0:${"%02d".format(remSec.toInt() + 1)}  •  SKIP",
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}
