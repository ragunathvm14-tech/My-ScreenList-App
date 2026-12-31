package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.tmdb.MediaItem
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * 8 genuinely distinct cinematic movie entry transitions!
 * Every movie picks a portal style matched to its title/genre AND varies geometry via tmdbId seed:
 * - RIFT_LIGHTNING : District-style diagonal jagged lightning crack (Doomsday/Avengers/Loki/Hulk/Matrix/Venom)
 * - MAGIC_PORTAL   : Spinning golden mystic sling-ring & wand sparks (Harry Potter/Fantasy/Magic)
 * - SLASH_EXPLOSION: Cross-cutting fiery blade slashes & diamond shockwave (Action/War)
 * - HORROR_EYE     : Eerie horizontal eye-slit tear + VHS glitch scanlines + crimson mist (Horror)
 * - SCIFI_HEX_WARP : Rotating cybernetic hexagon iris + radial hyperspace streaks (Sci-Fi)
 * - NOIR_SPOTLIGHT : Sweeping detective searchlight iris + angled rain + radar pulse (Thriller/Crime)
 * - CURTAIN_BLOOM  : Grand theater curtains parting with glowing bokeh orbs (Romance/Drama/Feel-Good)
 * - SHUTTER_PRISM  : 8-blade cinema iris shutter spinning open with prism rays (Animation/Adventure/Music/Cinema)
 */
private enum class EntryStyle {
    RIFT_LIGHTNING,
    MAGIC_PORTAL,
    SLASH_EXPLOSION,
    HORROR_EYE,
    SCIFI_HEX_WARP,
    NOIR_SPOTLIGHT,
    CURTAIN_BLOOM,
    SHUTTER_PRISM
}

private fun pickEntryStyle(item: MediaItem, atmosphere: MovieAtmosphere): EntryStyle {
    val t = item.title.lowercase()
    if (t.contains("doomsday") || t.contains("doom") || t.contains("loki") ||
        t.contains("hulk") || t.contains("matrix") || t.contains("venom") ||
        t.contains("avengers") || t.contains("thor") || t.contains("black adam") ||
        t.contains("lightning") || t.contains("shazam") || t.contains("flash")
    ) return EntryStyle.RIFT_LIGHTNING

    return when (atmosphere) {
        MovieAtmosphere.MAGIC -> EntryStyle.MAGIC_PORTAL
        MovieAtmosphere.ACTION, MovieAtmosphere.HISTORY_WAR -> EntryStyle.SLASH_EXPLOSION
        MovieAtmosphere.HORROR -> EntryStyle.HORROR_EYE
        MovieAtmosphere.SCIFI -> EntryStyle.SCIFI_HEX_WARP
        MovieAtmosphere.THRILLER -> EntryStyle.NOIR_SPOTLIGHT
        MovieAtmosphere.ROMANCE, MovieAtmosphere.FEEL_GOOD, MovieAtmosphere.DRAMA -> EntryStyle.CURTAIN_BLOOM
        MovieAtmosphere.ANIMATION, MovieAtmosphere.ADVENTURE, MovieAtmosphere.MUSIC, MovieAtmosphere.CINEMA -> {
            EntryStyle.SHUTTER_PRISM
        }
    }
}

@Composable
fun MovieRiftEntryAnimation(
    item: MediaItem,
    onFinished: () -> Unit
) {
    val atmosphere = remember(item.title, item.genreIds) {
        MovieAtmosphere.detect(item.title, emptyList(), item.genreIds)
    }
    val style = remember(item.title, atmosphere) {
        pickEntryStyle(item, atmosphere)
    }

    val (primaryGlow, secondaryGlow) = remember(item.title, style, atmosphere) {
        val t = item.title.lowercase()
        when {
            style == EntryStyle.RIFT_LIGHTNING && (t.contains("doom") || t.contains("loki") || t.contains("hulk") || t.contains("matrix") || t.contains("avengers")) -> {
                Color(0xFF39FF14) to Color(0xFFB6FF4D)
            }
            style == EntryStyle.RIFT_LIGHTNING && (t.contains("thor") || t.contains("flash")) -> {
                Color(0xFF00E5FF) to Color(0xFFFFEA00)
            }
            style == EntryStyle.MAGIC_PORTAL -> Color(0xFFFFB300) to Color(0xFFFFE57F)
            style == EntryStyle.HORROR_EYE -> Color(0xFFFF1744) to Color(0xFFFF6E7F)
            style == EntryStyle.SCIFI_HEX_WARP -> Color(0xFF00E5FF) to Color(0xFF7C4DFF)
            style == EntryStyle.SLASH_EXPLOSION -> Color(0xFFFF5722) to Color(0xFFFFD54F)
            style == EntryStyle.NOIR_SPOTLIGHT -> Color(0xFF40C4FF) to Color(0xFFB0BEC5)
            style == EntryStyle.CURTAIN_BLOOM -> atmosphere.accentColor to atmosphere.secondaryColor
            else -> atmosphere.accentColor to atmosphere.secondaryColor
        }
    }

    // Deterministic per-movie variation seed so even same-genre movies open differently
    val seed = remember(item.tmdbId) {
        val rng = Random(item.tmdbId.toLong() * 2654435761L)
        val segments = 16
        val spine = FloatArray(segments + 1) { i ->
            if (i == 0 || i == segments) 0f else (rng.nextFloat() - 0.5f) * 0.14f
        }
        val bias = FloatArray(segments + 1) { 0.78f + rng.nextFloat() * 0.48f }
        val flip = if (rng.nextBoolean()) 1f else -1f
        val angleOffset = rng.nextFloat() * 360f
        val sparks = List(26) {
            Triple(
                rng.nextFloat(),
                rng.nextFloat() * 2f * PI.toFloat(),
                2f + rng.nextFloat() * 4f
            )
        }
        SeedData(spine, bias, flip, angleOffset, sparks)
    }

    val openProgress = remember(item.key) { Animatable(0f) }
    val overlayAlpha = remember(item.key) { Animatable(1f) }
    val artScale = remember(item.key) { Animatable(1.20f) }

    LaunchedEffect(item.key) {
        // Distinct pacing per animation style!
        when (style) {
            EntryStyle.RIFT_LIGHTNING, EntryStyle.SLASH_EXPLOSION -> {
                openProgress.animateTo(0.42f, tween(260, easing = CubicBezierEasing(0.18f, 0.9f, 0.3f, 1f)))
                artScale.animateTo(1.06f, tween(240, easing = FastOutSlowInEasing))
                openProgress.animateTo(1.0f, tween(360, easing = CubicBezierEasing(0.45f, 0f, 0.85f, 0.45f)))
            }
            EntryStyle.HORROR_EYE -> {
                openProgress.animateTo(0.32f, tween(320, easing = FastOutSlowInEasing))
                artScale.animateTo(1.04f, tween(260, easing = FastOutSlowInEasing))
                openProgress.animateTo(1.0f, tween(380, easing = CubicBezierEasing(0.5f, 0f, 0.9f, 0.4f)))
            }
            EntryStyle.MAGIC_PORTAL, EntryStyle.SCIFI_HEX_WARP, EntryStyle.SHUTTER_PRISM -> {
                openProgress.animateTo(0.48f, tween(340, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)))
                artScale.animateTo(1.05f, tween(200, easing = FastOutSlowInEasing))
                openProgress.animateTo(1.0f, tween(380, easing = FastOutSlowInEasing))
            }
            EntryStyle.NOIR_SPOTLIGHT, EntryStyle.CURTAIN_BLOOM -> {
                openProgress.animateTo(0.46f, tween(300, easing = FastOutSlowInEasing))
                artScale.animateTo(1.03f, tween(200, easing = FastOutSlowInEasing))
                openProgress.animateTo(1.0f, tween(380, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
            }
        }
        overlayAlpha.animateTo(0f, tween(160, easing = FastOutSlowInEasing))
        onFinished()
    }

    val t = openProgress.value
    val fade = overlayAlpha.value
    val artUrl = item.posterUrl ?: item.backdropUrl

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = fade }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            )
    ) {
        // Dark cinema curtain fading out as portal overtakes screen
        val curtainAlpha = (1f - ((t - 0.56f) / 0.44f).coerceIn(0f, 1f)) * 0.90f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF04040A).copy(alpha = curtainAlpha))
        )

        // Real movie artwork clipped INSIDE the movie's unique portal geometry!
        if (!artUrl.isNullOrBlank()) {
            val portalAlpha = (1f - ((t - 0.72f) / 0.28f).coerceIn(0f, 1f))
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = portalAlpha
                        clip = true
                        shape = GenericShape { sz, _ ->
                            addPath(buildPortalPath(style, sz.width, sz.height, t, seed))
                        }
                    }
            ) {
                AsyncImage(
                    model = artUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = artScale.value
                            scaleY = artScale.value
                        }
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color.Transparent,
                                    primaryGlow.copy(alpha = 0.20f),
                                    Color.Black.copy(alpha = 0.50f)
                                )
                            )
                        )
                )
            }
        }

        // Dedicated signature Canvas effects for each of the 8 styles
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {}
        ) {
            val edgeAlpha = (1f - ((t - 0.75f) / 0.25f).coerceIn(0f, 1f))
            when (style) {
                EntryStyle.RIFT_LIGHTNING -> drawRiftLightningFx(t, edgeAlpha, seed, primaryGlow, secondaryGlow)
                EntryStyle.MAGIC_PORTAL -> drawMagicPortalFx(t, edgeAlpha, seed, primaryGlow, secondaryGlow)
                EntryStyle.SLASH_EXPLOSION -> drawSlashExplosionFx(t, edgeAlpha, seed, primaryGlow, secondaryGlow)
                EntryStyle.HORROR_EYE -> drawHorrorEyeFx(t, edgeAlpha, seed, primaryGlow, secondaryGlow)
                EntryStyle.SCIFI_HEX_WARP -> drawSciFiHexFx(t, edgeAlpha, seed, primaryGlow, secondaryGlow)
                EntryStyle.NOIR_SPOTLIGHT -> drawNoirSpotlightFx(t, edgeAlpha, seed, primaryGlow, secondaryGlow)
                EntryStyle.CURTAIN_BLOOM -> drawCurtainBloomFx(t, edgeAlpha, seed, primaryGlow, secondaryGlow)
                EntryStyle.SHUTTER_PRISM -> drawShutterPrismFx(t, edgeAlpha, seed, primaryGlow, secondaryGlow)
            }
        }

        // Subtle style + title hint tucked near bottom during peak reveal
        val titleAlpha = ((t - 0.14f) / 0.24f).coerceIn(0f, 1f) *
            (1f - ((t - 0.65f) / 0.25f).coerceIn(0f, 1f))
        if (titleAlpha > 0.02f) {
            Text(
                text = item.title.uppercase(),
                color = Color.White.copy(alpha = titleAlpha * 0.92f),
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.4.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .statusBarsPadding()
                    .padding(bottom = 44.dp, start = 20.dp, end = 20.dp)
            )
        }
    }
}

private data class SeedData(
    val spine: FloatArray,
    val bias: FloatArray,
    val flip: Float,
    val angleOffset: Float,
    val sparks: List<Triple<Float, Float, Float>> // (dist, angle, radius)
)

private fun buildPortalPath(style: EntryStyle, w: Float, h: Float, t: Float, seed: SeedData): Path {
    val cx = w * 0.5f
    val cy = h * 0.5f
    val maxR = hypot(w, h) * 0.65f

    return when (style) {
        EntryStyle.RIFT_LIGHTNING -> buildRiftPolygon(w, h, t, seed)

        EntryStyle.MAGIC_PORTAL -> {
            val r = maxR * (0.04f + t * t * 1.15f)
            Path().apply { addOval(Rect(cx - r, cy - r, cx + r, cy + r)) }
        }

        EntryStyle.SLASH_EXPLOSION -> {
            // Sharp tilted diamond shattering outward!
            val rx = w * (0.06f + t * 1.25f)
            val ry = h * (0.08f + t * 1.18f)
            val skew = w * 0.14f * seed.flip
            Path().apply {
                moveTo(cx + skew, cy - ry)
                lineTo(cx + rx, cy)
                lineTo(cx - skew, cy + ry)
                lineTo(cx - rx, cy)
                close()
            }
        }

        EntryStyle.HORROR_EYE -> {
            // Sinister horizontal eye slit snapping open top & bottom!
            val openH = when {
                t < 0.35f -> h * (0.02f + (t / 0.35f) * 0.22f)
                else -> h * (0.24f + ((t - 0.35f) / 0.65f).let { it * it } * 0.90f)
            }
            Path().apply {
                moveTo(-w * 0.05f, cy)
                quadraticTo(cx, cy - openH * 1.15f, w * 1.05f, cy)
                quadraticTo(cx, cy + openH * 1.15f, -w * 0.05f, cy)
                close()
            }
        }

        EntryStyle.SCIFI_HEX_WARP -> {
            val r = maxR * (0.05f + t * t * 1.20f)
            val rot = (seed.angleOffset + t * 90f) * PI.toFloat() / 180f
            Path().apply {
                for (i in 0 until 6) {
                    val a = rot + i * (PI.toFloat() / 3f)
                    val px = cx + cos(a) * r
                    val py = cy + sin(a) * r
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
        }

        EntryStyle.NOIR_SPOTLIGHT -> {
            val r = maxR * (0.06f + t * 1.08f)
            val sweepX = cx + sin(t * PI.toFloat()) * w * 0.10f * seed.flip
            Path().apply { addOval(Rect(sweepX - r, cy - r, sweepX + r, cy + r)) }
        }

        EntryStyle.CURTAIN_BLOOM -> {
            // Grand theater curtains parting symmetrically from center!
            val halfW = w * (0.04f + t * 0.62f)
            Path().apply {
                moveTo(cx - halfW, 0f)
                quadraticTo(cx - halfW * 1.18f, cy, cx - halfW, h)
                lineTo(cx + halfW, h)
                quadraticTo(cx + halfW * 1.18f, cy, cx + halfW, 0f)
                close()
            }
        }

        EntryStyle.SHUTTER_PRISM -> {
            // 8-sided spinning iris aperture
            val r = maxR * (0.04f + t * t * 1.18f)
            val rot = (t * 120f * seed.flip) * PI.toFloat() / 180f
            Path().apply {
                for (i in 0 until 8) {
                    val a = rot + i * (PI.toFloat() / 4f)
                    val px = cx + cos(a) * r
                    val py = cy + sin(a) * r
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
        }
    }
}

private fun buildRiftPolygon(w: Float, h: Float, t: Float, seed: SeedData): Path {
    val (leftPts, rightPts) = computeRiftPoints(w, h, t, seed)
    return Path().apply {
        moveTo(leftPts[0].x, leftPts[0].y)
        for (i in 1 until leftPts.size) lineTo(leftPts[i].x, leftPts[i].y)
        for (i in rightPts.size - 1 downTo 0) lineTo(rightPts[i].x, rightPts[i].y)
        close()
    }
}

private fun computeRiftPoints(w: Float, h: Float, t: Float, seed: SeedData): Pair<List<Offset>, List<Offset>> {
    val segments = seed.spine.size - 1
    val hwBase = if (t < 0.45f) {
        w * (0.008f + (t / 0.45f) * 0.24f)
    } else {
        val p = (t - 0.45f) / 0.55f
        w * (0.248f + p * p * 0.85f)
    }
    val startX = if (seed.flip > 0) w * 0.64f else w * 0.36f
    val endX = if (seed.flip > 0) w * 0.26f else w * 0.74f
    val leftPts = ArrayList<Offset>(segments + 1)
    val rightPts = ArrayList<Offset>(segments + 1)
    for (i in 0..segments) {
        val frac = i.toFloat() / segments.toFloat()
        val cx = startX + (endX - startX) * frac + seed.spine[i] * w
        val cy = -h * 0.03f + h * 1.06f * frac
        val hw = hwBase * seed.bias[i]
        val jL = if (i == 0 || i == segments) 0f else seed.spine[(i * 3) % seed.spine.size] * w * 0.55f
        val jR = if (i == 0 || i == segments) 0f else seed.spine[(i * 5 + 2) % seed.spine.size] * w * 0.55f
        leftPts.add(Offset(cx - hw + jL, cy))
        rightPts.add(Offset(cx + hw + jR, cy))
    }
    return leftPts to rightPts
}

// 1. District-style diagonal jagged lightning rift tear
private fun DrawScope.drawRiftLightningFx(t: Float, a: Float, seed: SeedData, c1: Color, c2: Color) {
    val (leftPts, rightPts) = computeRiftPoints(size.width, size.height, t, seed)
    val leftPath = Path().apply {
        moveTo(leftPts[0].x, leftPts[0].y)
        for (i in 1 until leftPts.size) lineTo(leftPts[i].x, leftPts[i].y)
    }
    val rightPath = Path().apply {
        moveTo(rightPts[0].x, rightPts[0].y)
        for (i in 1 until rightPts.size) lineTo(rightPts[i].x, rightPts[i].y)
    }
    listOf(leftPath, rightPath).forEach { p ->
        drawPath(p, c1.copy(alpha = 0.30f * a), style = Stroke(32f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(p, c1.copy(alpha = 0.92f * a), style = Stroke(11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(p, c2.copy(alpha = 0.95f * a), style = Stroke(4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(p, Color.White.copy(alpha = 0.95f * a), style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    // Branching mini-arcs
    for (idx in 2 until leftPts.size - 2 step 3) {
        val lp = leftPts[idx]
        val rp = rightPts[idx]
        val forkL = Path().apply {
            moveTo(lp.x, lp.y)
            lineTo(lp.x - size.width * 0.06f, lp.y + (idx % 2 - 0.5f) * 60f)
            lineTo(lp.x - size.width * 0.12f, lp.y - 25f)
        }
        val forkR = Path().apply {
            moveTo(rp.x, rp.y)
            lineTo(rp.x + size.width * 0.06f, rp.y - (idx % 2 - 0.5f) * 55f)
            lineTo(rp.x + size.width * 0.12f, rp.y + 30f)
        }
        drawPath(forkL, c2.copy(alpha = 0.85f * a), style = Stroke(2.4f, cap = StrokeCap.Round))
        drawPath(forkR, c2.copy(alpha = 0.85f * a), style = Stroke(2.4f, cap = StrokeCap.Round))
    }
}

// 2. Spinning golden sling-ring mystic magic portal
private fun DrawScope.drawMagicPortalFx(t: Float, a: Float, seed: SeedData, c1: Color, c2: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val maxR = hypot(size.width, size.height) * 0.65f
    val r = maxR * (0.04f + t * t * 1.15f)
    // Fiery concentric spell rings
    drawCircle(c1.copy(alpha = 0.34f * a), r, Offset(cx, cy), style = Stroke(28f))
    drawCircle(c1.copy(alpha = 0.90f * a), r, Offset(cx, cy), style = Stroke(8f))
    drawCircle(c2.copy(alpha = 0.95f * a), r * 0.96f, Offset(cx, cy), style = Stroke(3f))
    // Rotating mystic rune arcs & trailing sparks!
    val spin = t * 5f * seed.flip
    for (i in 0 until 24) {
        val ang = spin + i * (2f * PI.toFloat() / 24f)
        val px = cx + cos(ang) * r
        val py = cy + sin(ang) * r
        val tx = cx + cos(ang - 0.16f * seed.flip) * (r + 18f)
        val ty = cy + sin(ang - 0.16f * seed.flip) * (r + 18f)
        drawLine(
            (if (i % 2 == 0) c2 else Color(0xFFB86BFF)).copy(alpha = 0.85f * a),
            Offset(px, py),
            Offset(tx, ty),
            strokeWidth = 3.2f,
            cap = StrokeCap.Round
        )
        drawCircle(Color.White.copy(alpha = 0.85f * a), 2.8f, Offset(px, py))
    }
}

// 3. Cross-cutting fiery action slashes & diamond burst
private fun DrawScope.drawSlashExplosionFx(t: Float, a: Float, seed: SeedData, c1: Color, c2: Color) {
    val w = size.width; val h = size.height
    val cx = w * 0.5f; val cy = h * 0.5f
    val path = buildPortalPath(EntryStyle.SLASH_EXPLOSION, w, h, t, seed)
    drawPath(path, c1.copy(alpha = 0.34f * a), style = Stroke(26f))
    drawPath(path, c1.copy(alpha = 0.92f * a), style = Stroke(8f))
    drawPath(path, Color.White.copy(alpha = 0.9f * a), style = Stroke(2.2f))
    // Shockwave ring
    drawCircle(c2.copy(alpha = (1f - t) * 0.75f * a), t * hypot(w, h) * 0.58f, Offset(cx, cy), style = Stroke(5f))
    // 3 diagonal fiery blade streaks
    for (i in -1..1) {
        val len = t * w * 1.15f
        val dy = i * h * 0.18f
        drawLine(
            c2.copy(alpha = (1f - t * 0.7f) * 0.85f * a),
            Offset(cx - len * 0.5f, cy + dy + len * 0.25f * seed.flip),
            Offset(cx + len * 0.5f, cy + dy - len * 0.25f * seed.flip),
            strokeWidth = 5f,
            cap = StrokeCap.Round
        )
    }
}

// 4. Eerie horizontal horror eye-slit + VHS crimson scanline glitches
private fun DrawScope.drawHorrorEyeFx(t: Float, a: Float, seed: SeedData, c1: Color, c2: Color) {
    val w = size.width; val h = size.height
    val path = buildPortalPath(EntryStyle.HORROR_EYE, w, h, t, seed)
    drawPath(path, c1.copy(alpha = 0.38f * a), style = Stroke(30f))
    drawPath(path, c1.copy(alpha = 0.92f * a), style = Stroke(7f))
    drawPath(path, c2.copy(alpha = 0.8f * a), style = Stroke(2f))
    // Erratic horizontal crimson VHS glitch bars
    seed.sparks.take(10).forEachIndexed { idx, (_, ang, rad) ->
        val gy = ((idx * 0.10f + t * 0.35f) % 1f) * h
        val gw = w * (0.18f + (sin(ang + t * 18f) * 0.5f + 0.5f) * 0.45f)
        val gx = if (idx % 2 == 0) 0f else w - gw
        drawRect(
            color = c1.copy(alpha = 0.28f * (1f - t * 0.6f) * a),
            topLeft = Offset(gx, gy),
            size = Size(gw, rad * 2.2f)
        )
    }
}

// 5. Rotating cybernetic hexagon iris + radial hyperspace warp lines
private fun DrawScope.drawSciFiHexFx(t: Float, a: Float, seed: SeedData, c1: Color, c2: Color) {
    val w = size.width; val h = size.height
    val cx = w * 0.5f; val cy = h * 0.5f
    val path = buildPortalPath(EntryStyle.SCIFI_HEX_WARP, w, h, t, seed)
    drawPath(path, c1.copy(alpha = 0.30f * a), style = Stroke(24f))
    drawPath(path, c1.copy(alpha = 0.95f * a), style = Stroke(6f))
    drawPath(path, c2.copy(alpha = 0.85f * a), style = Stroke(2.5f))
    // Hyperspace radial warp streaks
    val maxR = hypot(w, h) * 0.65f
    seed.sparks.forEach { (d, ang, _) ->
        val r0 = (d * 0.2f + t * 0.8f) * maxR
        val r1 = r0 + maxR * 0.14f
        drawLine(
            (if (abs(ang) > 3f) c2 else c1).copy(alpha = 0.72f * a),
            Offset(cx + cos(ang) * r0, cy + sin(ang) * r0),
            Offset(cx + cos(ang) * r1, cy + sin(ang) * r1),
            strokeWidth = 2.6f,
            cap = StrokeCap.Round
        )
    }
}

// 6. Sweeping noir detective spotlight iris + angled rain + radar echo
private fun DrawScope.drawNoirSpotlightFx(t: Float, a: Float, seed: SeedData, c1: Color, c2: Color) {
    val w = size.width; val h = size.height
    val cx = w * 0.5f + sin(t * PI.toFloat()) * w * 0.10f * seed.flip
    val cy = h * 0.5f
    val r = hypot(w, h) * 0.65f * (0.06f + t * 1.08f)
    drawCircle(c1.copy(alpha = 0.28f * a), r, Offset(cx, cy), style = Stroke(18f))
    drawCircle(c1.copy(alpha = 0.85f * a), r, Offset(cx, cy), style = Stroke(4f))
    drawCircle(c2.copy(alpha = (1f - t) * 0.6f * a), r * 0.72f, Offset(cx, cy), style = Stroke(2f))
    // Slanted noir rain streaks
    seed.sparks.take(18).forEachIndexed { idx, (d, _, _) ->
        val rx = ((idx * 0.065f - t * 0.25f * seed.flip) + 2f) % 1f * w
        val ry = ((d + t * 1.1f) % 1f) * h
        drawLine(
            c1.copy(alpha = 0.42f * a),
            Offset(rx, ry),
            Offset(rx - 14f * seed.flip, ry + 42f),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
    }
}

// 7. Grand theater curtains parting with glowing bokeh orbs
private fun DrawScope.drawCurtainBloomFx(t: Float, a: Float, seed: SeedData, c1: Color, c2: Color) {
    val w = size.width; val h = size.height
    val path = buildPortalPath(EntryStyle.CURTAIN_BLOOM, w, h, t, seed)
    drawPath(path, c1.copy(alpha = 0.28f * a), style = Stroke(26f))
    drawPath(path, c1.copy(alpha = 0.85f * a), style = Stroke(5f))
    drawPath(path, c2.copy(alpha = 0.75f * a), style = Stroke(2f))
    // Floating warm bokeh bubbles drifting outward
    seed.sparks.take(18).forEachIndexed { idx, (d, ang, rad) ->
        val r = (0.15f + t * 0.7f + d * 0.25f) * w * 0.6f
        val px = w * 0.5f + cos(ang) * r
        val py = h * 0.5f + sin(ang) * r
        drawCircle(
            color = (if (idx % 2 == 0) c1 else c2).copy(alpha = 0.38f * a),
            radius = rad * 4.5f,
            center = Offset(px, py)
        )
    }
}

// 8. Spinning 8-blade cinema camera iris shutter + prism light rays
private fun DrawScope.drawShutterPrismFx(t: Float, a: Float, seed: SeedData, c1: Color, c2: Color) {
    val w = size.width; val h = size.height
    val cx = w * 0.5f; val cy = h * 0.5f
    val path = buildPortalPath(EntryStyle.SHUTTER_PRISM, w, h, t, seed)
    drawPath(path, c1.copy(alpha = 0.32f * a), style = Stroke(22f))
    drawPath(path, c2.copy(alpha = 0.90f * a), style = Stroke(5f))
    drawPath(path, Color.White.copy(alpha = 0.85f * a), style = Stroke(1.8f))
    // Spinning prism light rays bursting from shutter corners
    val rot = (t * 120f * seed.flip) * PI.toFloat() / 180f
    val rInner = hypot(w, h) * 0.65f * (0.04f + t * t * 1.18f)
    for (i in 0 until 8) {
        val ang = rot + i * (PI.toFloat() / 4f)
        val col = when (i % 3) {
            0 -> c1
            1 -> c2
            else -> Color(0xFFFFC847)
        }
        drawLine(
            col.copy(alpha = 0.70f * a),
            Offset(cx + cos(ang) * rInner, cy + sin(ang) * rInner),
            Offset(cx + cos(ang) * (rInner + 110f), cy + sin(ang) * (rInner + 110f)),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round
        )
    }
}
