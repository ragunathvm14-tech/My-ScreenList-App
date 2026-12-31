package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.MovieStickerAttachment
import com.example.data.NoteCodec
import com.example.data.StickerStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class PosterThemePalette(
    val bgStart: Color,
    val bgEnd: Color,
    val accent: Color,
    val ink: Color,
    val border: Color
)

private data class TitleTypographyStyle(
    val fontFamily: FontFamily,
    val fontWeight: FontWeight,
    val fontStyle: FontStyle,
    val letterSpacing: TextUnit,
    val uppercase: Boolean
)

private val posterThemeCache = ConcurrentHashMap<String, PosterThemePalette>()

private val FallbackPalettes: List<PosterThemePalette> = listOf(
    PosterThemePalette(Color(0xFF141824), Color(0xFF0A2E5C), Color(0xFF42A5F5), Color.White, Color(0xFF90CAF9)),
    PosterThemePalette(Color(0xFF2B0D12), Color(0xFF6B141E), Color(0xFFFF5252), Color.White, Color(0xFFFFCDD2)),
    PosterThemePalette(Color(0xFF1C160C), Color(0xFF5A4010), Color(0xFFFFC107), Color(0xFFFFF8E1), Color(0xFFFFE082)),
    PosterThemePalette(Color(0xFF0D2329), Color(0xFF005A66), Color(0xFF26C6DA), Color.White, Color(0xFFB2EBF2)),
    PosterThemePalette(Color(0xFF221330), Color(0xFF51247A), Color(0xFFD5A6FF), Color.White, Color(0xFFE1BEE7)),
    PosterThemePalette(Color(0xFF10241A), Color(0xFF1A5E3E), Color(0xFF4ADE80), Color.White, Color(0xFFBBF7D0))
)

private fun fallbackPaletteFor(key: String): PosterThemePalette =
    FallbackPalettes[abs(key.hashCode()) % FallbackPalettes.size]

/**
 * Matches the movie title's typography feel to the movie poster theme
 * (e.g., Horror serif/sharp caps, Fantasy classic serif, Sci-Fi wide tracking, Hero bold block).
 */
private fun typographyForTitle(title: String): TitleTypographyStyle {
    val t = title.lowercase()
    return when {
        // Horror / dark thriller
        listOf("aval", "conjuring", "horror", "ghost", "annabelle", "insidious", "scream", "saw", "demon", "evil", "nun", "hope", "obsession").any { t.contains(it) } ->
            TitleTypographyStyle(FontFamily.Serif, FontWeight.Black, FontStyle.Normal, 1.8.sp, true)
        // Magic / Fantasy / Period epics
        listOf("harry potter", "lord of the rings", "hobbit", "odyssey", "wizard", "magic", "prince", "king", "crown", "chronicles", "potter", "narnia").any { t.contains(it) } ->
            TitleTypographyStyle(FontFamily.Serif, FontWeight.Bold, FontStyle.Normal, 0.9.sp, true)
        // Sci-Fi / Space
        listOf("dune", "star wars", "avatar", "matrix", "interstellar", "alien", "space", "tron", "blade runner", "gravity", "sci").any { t.contains(it) } ->
            TitleTypographyStyle(FontFamily.Monospace, FontWeight.ExtraBold, FontStyle.Normal, 2.2.sp, true)
        // Romance / Classic Drama
        listOf("love", "romance", "me before you", "time", "heart", "raagam", "kalyanam", "titanic", "la la").any { t.contains(it) } ->
            TitleTypographyStyle(FontFamily.Serif, FontWeight.SemiBold, FontStyle.Italic, 0.5.sp, false)
        // Superhero / Action (DC, Batman, Avengers, Spider-Man, Vikram, Leo, etc.)
        else ->
            TitleTypographyStyle(FontFamily.SansSerif, FontWeight.Black, FontStyle.Normal, 0.8.sp, true)
    }
}

/**
 * Extracts real dominant + vibrant accent colors from the movie's actual poster artwork via Coil.
 * Zero extra dependencies — reuses Coil's disk/memory cache and caches extracted palettes.
 */
private suspend fun extractPosterPalette(
    context: android.content.Context,
    posterUrl: String?,
    cacheKey: String
): PosterThemePalette {
    if (posterUrl.isNullOrBlank()) return fallbackPaletteFor(cacheKey)
    posterThemeCache[posterUrl]?.let { return it }

    return withContext(Dispatchers.IO) {
        runCatching {
            val loader = ImageLoader(context)
            val request = ImageRequest.Builder(context)
                .data(posterUrl)
                .size(48, 48)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            val bitmap = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                ?: return@runCatching fallbackPaletteFor(cacheKey)
            val extracted = computePaletteFromBitmap(bitmap, cacheKey)
            posterThemeCache[posterUrl] = extracted
            extracted
        }.getOrDefault(fallbackPaletteFor(cacheKey))
    }
}

private fun computePaletteFromBitmap(bitmap: Bitmap, fallbackKey: String): PosterThemePalette {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return fallbackPaletteFor(fallbackKey)

    var rSum = 0L
    var gSum = 0L
    var bSum = 0L
    var count = 0L

    var bestVibrantColor = 0
    var bestVibrantScore = -1f
    val hsv = FloatArray(3)

    val stepX = (w / 12).coerceAtLeast(1)
    val stepY = (h / 12).coerceAtLeast(1)
    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            val px = bitmap.getPixel(x, y)
            val a = (px ushr 24) and 0xFF
            if (a > 128) {
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                rSum += r
                gSum += g
                bSum += b
                count++

                android.graphics.Color.colorToHSV(px, hsv)
                val sat = hsv[1]
                val valB = hsv[2]
                // Prefer vivid mid-to-bright poster accent colors (like gold, red, cyan, hero blue)
                val score = sat * 1.4f + (if (valB in 0.35f..0.95f) 0.8f else 0.1f)
                if (score > bestVibrantScore) {
                    bestVibrantScore = score
                    bestVibrantColor = px
                }
            }
            x += stepX
        }
        y += stepY
    }

    if (count == 0L) return fallbackPaletteFor(fallbackKey)
    val avgR = (rSum / count).toInt()
    val avgG = (gSum / count).toInt()
    val avgB = (bSum / count).toInt()
    val dominant = Color(avgR, avgG, avgB)
    val vibrant = if (bestVibrantScore > 0.3f) Color(bestVibrantColor) else dominant

    // Ensure rich dramatic contrast: darken base slightly if dominant is super bright so the white/bright name pops like a real poster!
    val domLum = dominant.luminance()
    val bgStart = if (domLum > 0.55f) {
        Color(dominant.red * 0.28f, dominant.green * 0.28f, dominant.blue * 0.30f, 1f)
    } else {
        Color(dominant.red * 0.65f, dominant.green * 0.65f, dominant.blue * 0.65f, 1f)
    }
    val bgEnd = Color(
        red = (vibrant.red * 0.55f).coerceIn(0.05f, 0.9f),
        green = (vibrant.green * 0.55f).coerceIn(0.05f, 0.9f),
        blue = (vibrant.blue * 0.55f).coerceIn(0.05f, 0.9f),
        alpha = 1f
    )
    val accent = Color(
        red = (vibrant.red * 1.15f).coerceIn(0.25f, 1f),
        green = (vibrant.green * 1.15f).coerceIn(0.25f, 1f),
        blue = (vibrant.blue * 1.15f).coerceIn(0.25f, 1f),
        alpha = 1f
    )
    val ink = if (accent.luminance() > 0.45f) Color(0xFFFFFDF7) else Color.White
    val border = if (accent.luminance() > 0.35f) accent else Color.White.copy(alpha = 0.9f)

    return PosterThemePalette(
        bgStart = bgStart,
        bgEnd = bgEnd,
        accent = accent,
        ink = ink,
        border = border
    )
}

/**
 * Clean vertical sticker row for Notes Editor (exact user request):
 * [  DC sticker (poster-theme name cutout!)  ]       31 Dec 2026
 * [  Aval sticker (poster-theme name cutout!)]       31 Dec 2026
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MovieStickerListRow(
    sticker: MovieStickerAttachment,
    onClick: (() -> Unit)? = null,
    onPlayTrailer: (() -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val dateText = NoteCodec.formatShortDate(sticker.addedDateMillis)
    val verb = if (sticker.isWatched) "Watched" else "Added"
    var palette by remember(sticker.posterUrl, sticker.mediaKey) {
        mutableStateOf(
            sticker.posterUrl?.let { posterThemeCache[it] } ?: fallbackPaletteFor(sticker.mediaKey)
        )
    }
    LaunchedEffect(sticker.posterUrl, sticker.mediaKey) {
        palette = extractPosterPalette(context, sticker.posterUrl, sticker.mediaKey)
    }
    val customCropBitmap by remember(sticker.customCropPath) {
        mutableStateOf(
            sticker.customCropPath?.takeIf { it.isNotBlank() }?.let { path ->
                val f = File(path)
                if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull() else null
            }
        )
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = { onClick?.invoke() },
                onLongClick = if (onLongPress != null) {
                    {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPress()
                    }
                } else null
            )
            .padding(horizontal = 2.dp, vertical = 5.dp)
            .testTag("sticker_row_${sticker.tmdbId}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (customCropBitmap == null && (!sticker.trailerDirectUrl.isNullOrBlank() || !sticker.trailerYoutubeKey.isNullOrBlank())) {
            // REAL official studio movie trailer / title-card video playing inline!
            OfficialVideoTitleCard(
                title = sticker.title,
                trailerDirectUrl = sticker.trailerDirectUrl,
                trailerYoutubeKey = sticker.trailerYoutubeKey,
                logoUrl = sticker.logoUrl,
                posterUrl = sticker.posterUrl,
                accentColor = palette.accent,
                onPlayClick = onPlayTrailer ?: onClick,
                modifier = Modifier.weight(1f, fill = false)
            )
        } else if (customCropBitmap == null && !sticker.logoUrl.isNullOrBlank()) {
            // REAL official transparent PNG studio title card logo straight from TMDB!
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = 38.dp, max = 56.dp)
                    .widthIn(min = 96.dp, max = 210.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                palette.bgStart.copy(alpha = 0.86f),
                                palette.bgEnd.copy(alpha = 0.72f)
                            )
                        )
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                AsyncImage(
                    model = sticker.logoUrl,
                    contentDescription = "${sticker.title} official title card",
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    modifier = Modifier
                        .heightIn(min = 28.dp, max = 46.dp)
                        .widthIn(max = 188.dp)
                )
            }
        } else {
            MovieTitleCardVideo(
                movieTitle = sticker.title,
                mediaKey = sticker.mediaKey,
                posterBgStart = palette.bgStart,
                posterBgEnd = palette.bgEnd,
                accentColor = palette.accent,
                customCropBitmap = customCropBitmap,
                modifier = Modifier.weight(1f, fill = false)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        AnimatedMovieDateBadge(
            movieTitle = sticker.title,
            mediaKey = sticker.mediaKey,
            dateText = dateText,
            verb = verb,
            accentColor = palette.accent
        )
    }
}

/**
 * Die-Cut Name-Only Movie Sticker themed directly from the real movie poster's
 * extracted color palette & matched typography feel (NO full poster photo!).
 */
@Composable
fun MoviePosterSticker(
    sticker: MovieStickerAttachment,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val style = StickerStyle.fromId(sticker.style)
    val dateShort = NoteCodec.formatShortDate(sticker.addedDateMillis)
    val typo = remember(sticker.title) { typographyForTitle(sticker.title) }

    var palette by remember(sticker.posterUrl, sticker.mediaKey) {
        mutableStateOf(
            sticker.posterUrl?.let { posterThemeCache[it] } ?: fallbackPaletteFor(sticker.mediaKey)
        )
    }

    val croppedBitmap by remember(sticker.customCropPath) {
        mutableStateOf(
            sticker.customCropPath?.takeIf { it.isNotBlank() }?.let { path ->
                val f = File(path)
                if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() else null
            }
        )
    }

    LaunchedEffect(sticker.posterUrl, sticker.mediaKey) {
        palette = extractPosterPalette(context, sticker.posterUrl, sticker.mediaKey)
    }

    // Pop-in spring entrance animation
    val enterScale = remember(sticker.mediaKey) { Animatable(0.72f) }
    LaunchedEffect(sticker.mediaKey) {
        enterScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    // Interactive press bounce
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "sticker_press"
    )

    // Gentle living sheen sweep on poster-themed vinyl cutout
    val infinite = rememberInfiniteTransition(label = "st_sheen_${sticker.tmdbId}")
    val sheen by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_pos"
    )
    val floatY by infinite.animateFloat(
        initialValue = -1.2f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )

    val nameDisplay = if (typo.uppercase) sticker.title.trim().uppercase() else sticker.title.trim()
    val textStyle = TextStyle(
        fontFamily = typo.fontFamily,
        fontWeight = typo.fontWeight,
        fontStyle = typo.fontStyle,
        letterSpacing = typo.letterSpacing,
        fontSize = if (compact) 10.sp else 14.sp,
        lineHeight = if (compact) 12.sp else 17.sp,
        color = palette.ink,
        shadow = Shadow(
            color = palette.accent.copy(alpha = 0.65f),
            offset = Offset(0f, 1.5f),
            blurRadius = if (compact) 2f else 5f
        )
    )

    val tilt = if (compact) 0f else sticker.tiltDeg * 0.45f
    val animMod = Modifier.graphicsLayer {
        val s = enterScale.value * pressScale
        scaleX = s
        scaleY = s
        translationY = if (compact) 0f else floatY
        rotationZ = tilt
    }

    Box(modifier = modifier) {
        Box(modifier = animMod) {
            val crop = croppedBitmap
            if (crop != null) {
                // Real manually cut movie title directly from the poster artwork!
                Box(
                    modifier = Modifier
                        .widthIn(min = if (compact) 56.dp else 96.dp, max = if (compact) 118.dp else 210.dp)
                        .shadow(elevation = if (compact) 3.dp else 6.dp, shape = RoundedCornerShape(10.dp), clip = false)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White)
                        .padding(if (compact) 2.5.dp else 3.5.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .then(
                            if (onClick != null) Modifier.clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = onClick
                            ) else Modifier
                        )
                        .semantics { contentDescription = "${sticker.title} cutout, $dateShort" }
                        .testTag("sticker_custom_crop_${sticker.tmdbId}")
                ) {
                    Image(
                        bitmap = crop.asImageBitmap(),
                        contentDescription = sticker.title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .heightIn(min = if (compact) 24.dp else 34.dp, max = if (compact) 38.dp else 56.dp)
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (compact) 0.14f else 0.24f),
                                        Color.Transparent
                                    ),
                                    start = Offset(sheen * 200f - 50f, 0f),
                                    end = Offset(sheen * 200f + 50f, 100f)
                                )
                            )
                    )
                }
            } else when (style) {
                StickerStyle.POLAROID -> {
                    // Retro poster-themed stamp cutout
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.bgStart,
                        shadowElevation = 5.dp,
                        border = BorderStroke(2.dp, palette.accent),
                        modifier = Modifier
                            .widthIn(max = if (compact) 110.dp else 205.dp)
                            .then(
                                if (onClick != null) Modifier.clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = onClick
                                ) else Modifier
                            )
                            .semantics { contentDescription = "${sticker.title}, $dateShort" }
                            .testTag("sticker_stamp_${sticker.tmdbId}")
                    ) {
                        Column(
                            modifier = Modifier.padding(
                                horizontal = if (compact) 8.dp else 13.dp,
                                vertical = if (compact) 4.dp else 7.dp
                            ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = nameDisplay,
                                style = textStyle,
                                textAlign = TextAlign.Center,
                                maxLines = if (compact) 1 else 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                StickerStyle.BADGE -> {
                    // Glossy capsule cutout matching the movie poster palette
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = palette.bgStart,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.8.dp, Color.White),
                        modifier = Modifier
                            .widthIn(max = if (compact) 110.dp else 205.dp)
                            .then(
                                if (onClick != null) Modifier.clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = onClick
                                ) else Modifier
                            )
                            .semantics { contentDescription = "${sticker.title}, $dateShort" }
                            .testTag("sticker_badge_${sticker.tmdbId}")
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Brush.horizontalGradient(listOf(palette.bgStart, palette.bgEnd)))
                                .padding(
                                    horizontal = if (compact) 9.dp else 14.dp,
                                    vertical = if (compact) 4.dp else 7.dp
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = nameDisplay,
                                style = textStyle,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                else -> {
                    // CUTOUT & TAPE: Iconic thick-white-bordered poster-themed die-cut name sticker!
                    Box(
                        modifier = Modifier
                            .widthIn(min = if (compact) 48.dp else 82.dp, max = if (compact) 116.dp else 210.dp)
                            .shadow(elevation = if (compact) 3.dp else 6.dp, shape = RoundedCornerShape(12.dp), clip = false)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White)
                            .padding(if (compact) 2.5.dp else 3.5.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Brush.linearGradient(listOf(palette.bgStart, palette.bgEnd)))
                            .then(
                                if (onClick != null) Modifier.clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = onClick
                                ) else Modifier
                            )
                            .semantics { contentDescription = "${sticker.title}, $dateShort" }
                            .testTag("sticker_cutout_${sticker.tmdbId}")
                    ) {
                        // Subtle animated metallic poster sheen
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            palette.accent.copy(alpha = if (compact) 0.14f else 0.25f),
                                            Color.Transparent
                                        ),
                                        start = Offset(sheen * 200f - 50f, 0f),
                                        end = Offset(sheen * 200f + 50f, 100f)
                                    )
                                )
                        )
                        Text(
                            text = nameDisplay,
                            style = textStyle,
                            textAlign = TextAlign.Center,
                            maxLines = if (compact) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(
                                horizontal = if (compact) 7.dp else 13.dp,
                                vertical = if (compact) 4.dp else 7.dp
                            )
                        )
                    }
                }
            }

            if (style == StickerStyle.TAPE) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-6).dp)
                        .graphicsLayer { rotationZ = -6f }
                        .width(if (compact) 24.dp else 40.dp)
                        .height(if (compact) 7.dp else 10.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xDCFFE4A3))
                )
            }
        }

        if (onRemove != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 8.dp, y = (-8).dp)
                    .minimumInteractiveComponentSize()
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE53935))
                    .clickable(onClick = onRemove)
                    .semantics { contentDescription = "Remove sticker" },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
            }
        }
    }
}
