package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 13 distinct movie/series visual themes — each changes BOTH the screen's color mood
 * AND the live Canvas animation scene. Combined with [seedKey] (TMDB ID), every single
 * movie gets a unique motion signature & particle pattern!
 */
enum class MovieAtmosphere(
    val label: String,
    val accentColor: Color,
    val secondaryColor: Color,
    val pageTintDark: Color,
    val surfaceTintDark: Color
) {
    MAGIC("Magic Spell", Color(0xFFFFD54F), Color(0xFFB86BFF), Color(0xFF130B2C), Color(0xFF211447)),
    ACTION("Action Surge", Color(0xFFFF5722), Color(0xFFFFC107), Color(0xFF1E0907), Color(0xFF33110C)),
    HORROR("Haunted Mist", Color(0xFFFF1744), Color(0xFF78909C), Color(0xFF180308), Color(0xFF2B0810)),
    THRILLER("Noir Pulse", Color(0xFF40C4FF), Color(0xFF90A4AE), Color(0xFF07111C), Color(0xFF102236)),
    SCIFI("Warp Drive", Color(0xFF00E5FF), Color(0xFF7C4DFF), Color(0xFF031420), Color(0xFF08253A)),
    ROMANCE("Rose Bokeh", Color(0xFFFF4D8D), Color(0xFFFFB2C8), Color(0xFF210715), Color(0xFF360E24)),
    FEEL_GOOD("Sunny Vibes", Color(0xFFFFCA28), Color(0xFF00E676), Color(0xFF1A1405), Color(0xFF2D220A)),
    ANIMATION("Sakura Prism", Color(0xFFEA80FC), Color(0xFF40C4FF), Color(0xFF190924), Color(0xFF2B103D)),
    ADVENTURE("Gold Compass", Color(0xFF00E5A3), Color(0xFFFFC847), Color(0xFF061914), Color(0xFF0E2C23)),
    DRAMA("Stage Glow", Color(0xFFFFAB40), Color(0xFFFFD54F), Color(0xFF1A1109), Color(0xFF2B1C0E)),
    HISTORY_WAR("Ember Field", Color(0xFFFF7043), Color(0xFFBCAAA4), Color(0xFF190E0A), Color(0xFF2A1811)),
    MUSIC("Sound Wave", Color(0xFF00E5FF), Color(0xFFE040FB), Color(0xFF140824), Color(0xFF240F3F)),
    CINEMA("Prism Beam", Color(0xFFB86BFF), Color(0xFFFFC847), Color(0xFF0E0921), Color(0xFF191238));

    companion object {
        fun detect(title: String, genreNames: List<String>, genreIds: List<Int>): MovieAtmosphere {
            val t = title.lowercase()
            val g = genreNames.map { it.lowercase() }

            if (t.contains("harry potter") || t.contains("fantastic beasts") || t.contains("wizard") ||
                t.contains("magic") || t.contains("witch") || t.contains("spell") || t.contains("sorcerer") ||
                t.contains("doctor strange") || t.contains("narnia") || t.contains("hobbit") ||
                t.contains("lord of the rings") || g.any { it.contains("fantasy") } || 14 in genreIds
            ) return MAGIC

            if (g.any { it.contains("horror") } || 27 in genreIds || t.contains("conjuring") ||
                t.contains("annabelle") || t.contains("exorcist") || t.contains("ghost") || t.contains("insidious")
            ) return HORROR

            if (g.any { it.contains("music") } || 10402 in genreIds) return MUSIC

            if (g.any { it.contains("science fiction") || it.contains("sci-fi") } || 878 in genreIds || 10765 in genreIds) {
                return SCIFI
            }
            if (g.any { it.contains("war") || it.contains("history") } || 10752 in genreIds || 36 in genreIds) {
                return HISTORY_WAR
            }
            if (g.any { it.contains("action") } || 28 in genreIds || 10759 in genreIds) {
                return ACTION
            }
            if (g.any { it.contains("thriller") || it.contains("mystery") || it.contains("crime") } ||
                53 in genreIds || 9648 in genreIds || 80 in genreIds
            ) return THRILLER

            if (g.any { it.contains("romance") } || 10749 in genreIds) return ROMANCE
            if (g.any { it.contains("animation") } || 16 in genreIds) return ANIMATION
            if (g.any { it.contains("adventure") } || 12 in genreIds) return ADVENTURE
            if (g.any { it.contains("comedy") || it.contains("family") } || 35 in genreIds || 10751 in genreIds) {
                return FEEL_GOOD
            }
            if (g.any { it.contains("drama") } || 18 in genreIds) return DRAMA
            return CINEMA
        }
    }
}

private data class ParticleSeed(
    val x: Float,
    val y: Float,
    val speed: Float,
    val radius: Float,
    val phase: Float,
    val alt: Boolean
)

/**
 * Unique GPU-light ambient Canvas animation keyed by [atmosphere] + [seedKey] (TMDB ID).
 */
@Composable
fun GenreAtmosphereOverlay(
    atmosphere: MovieAtmosphere,
    seedKey: Int = 0,
    modifier: Modifier = Modifier
) {
    val speedVariant = remember(seedKey) { 5200 + (abs(seedKey) % 2400) }
    val direction = remember(seedKey) { if (seedKey % 2 == 0) 1f else -1f }

    val transition = rememberInfiniteTransition(label = "movie_atmosphere_$seedKey")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = speedVariant, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "atmosphere_phase"
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600 + (abs(seedKey) % 1100), easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "atmosphere_pulse"
    )

    val seeds = remember(atmosphere, seedKey) {
        val offset = ((abs(seedKey) % 97) * 0.013f)
        List(30) { idx ->
            val f = (idx + 1) * 0.6180339f + offset
            ParticleSeed(
                x = (f * 3.17f) % 1f,
                y = (f * 5.41f) % 1f,
                speed = 0.35f + ((idx * 17 + abs(seedKey)) % 10) / 12f,
                radius = 2f + ((idx + abs(seedKey)) % 5) * 1.45f,
                phase = ((idx * 0.43f + offset * 7f) % (2f * PI.toFloat())),
                alt = (idx + abs(seedKey)) % 2 == 0
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize().graphicsLayer {}) {
        when (atmosphere) {
            MovieAtmosphere.MAGIC -> drawMagicWandEffect(progress, pulse, direction, seeds, atmosphere)
            MovieAtmosphere.ACTION -> drawActionSurgeEffect(progress, pulse, direction, seeds, atmosphere)
            MovieAtmosphere.HORROR -> drawHorrorMistEffect(progress, pulse, seeds, atmosphere)
            MovieAtmosphere.THRILLER -> drawThrillerNoirEffect(progress, pulse, direction, seeds, atmosphere)
            MovieAtmosphere.SCIFI -> drawSciFiWarpEffect(progress, pulse, seeds, atmosphere)
            MovieAtmosphere.ROMANCE -> drawRomanceBokehEffect(progress, pulse, seeds, atmosphere)
            MovieAtmosphere.FEEL_GOOD -> drawFeelGoodConfettiEffect(progress, pulse, seeds, atmosphere)
            MovieAtmosphere.ANIMATION -> drawAnimationSakuraEffect(progress, pulse, direction, seeds, atmosphere)
            MovieAtmosphere.ADVENTURE -> drawAdventureCompassEffect(progress, pulse, direction, seeds, atmosphere)
            MovieAtmosphere.DRAMA -> drawDramaStageEffect(progress, pulse, seeds, atmosphere)
            MovieAtmosphere.HISTORY_WAR -> drawHistoryEmbersEffect(progress, pulse, seeds, atmosphere)
            MovieAtmosphere.MUSIC -> drawMusicEqualizerEffect(progress, pulse, atmosphere)
            MovieAtmosphere.CINEMA -> drawCinemaBeamEffect(progress, pulse, seeds, atmosphere)
        }
    }
}

private fun DrawScope.drawMagicWandEffect(
    progress: Float, pulse: Float, dir: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    val t = progress * 2f * PI.toFloat() * dir
    val wandX = w * (0.5f + 0.36f * sin(t))
    val wandY = h * (0.46f + 0.23f * sin(2f * t))
    val trailPath = Path()
    for (i in 0..24) {
        val bt = t - i * 0.085f * dir
        val px = w * (0.5f + 0.36f * sin(bt))
        val py = h * (0.46f + 0.23f * sin(2f * bt))
        if (i == 0) trailPath.moveTo(px, py) else trailPath.lineTo(px, py)
    }
    drawPath(
        trailPath,
        brush = Brush.linearGradient(listOf(a.accentColor, a.secondaryColor.copy(alpha = 0.55f), Color.Transparent)),
        style = Stroke(width = 5.5f, cap = StrokeCap.Round)
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White, a.accentColor.copy(alpha = 0.85f), a.secondaryColor.copy(alpha = 0.35f), Color.Transparent),
            center = Offset(wandX, wandY), radius = 56f + pulse * 20f
        ),
        radius = 56f + pulse * 20f, center = Offset(wandX, wandY)
    )
    seeds.forEach { s ->
        val px = ((s.x + progress * 0.09f * if (s.alt) dir else -dir) + 2f) % 1f * w
        val py = ((s.y - progress * s.speed * 0.5f) + 2f) % 1f * h
        val tw = 0.3f + 0.7f * ((sin(t * 2f + s.phase) + 1f) * 0.5f)
        val col = if (s.alt) a.accentColor else a.secondaryColor
        drawCircle(col.copy(alpha = tw * 0.92f), radius = s.radius * (0.65f + tw * 0.55f), center = Offset(px, py))
        if (s.radius > 4.6f) {
            val len = s.radius * 2.5f * tw
            drawLine(col.copy(alpha = tw * 0.85f), Offset(px - len, py), Offset(px + len, py), strokeWidth = 1.6f)
            drawLine(col.copy(alpha = tw * 0.85f), Offset(px, py - len), Offset(px, py + len), strokeWidth = 1.6f)
        }
    }
}

private fun DrawScope.drawActionSurgeEffect(
    progress: Float, pulse: Float, dir: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    val waveR = ((progress * 1.4f) % 1f) * w * 0.75f
    val waveA = (1f - (waveR / (w * 0.75f))).coerceIn(0f, 1f) * 0.65f
    drawCircle(a.accentColor.copy(alpha = waveA), radius = waveR, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(4.5f))
    drawCircle(a.secondaryColor.copy(alpha = waveA * 0.7f), radius = waveR * 0.68f, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(2.5f))
    for (i in 0 until 9) {
        val off = ((progress * 1.9f + i * 0.13f) % 1f)
        val sx = if (dir > 0) off * w * 1.45f - w * 0.25f else w * 1.25f - off * w * 1.45f
        val sy = ((i * 0.12f) % 1f) * h
        val len = 95f + (i % 3) * 45f
        drawLine(
            (if (i % 2 == 0) a.accentColor else a.secondaryColor).copy(alpha = 0.6f),
            Offset(sx, sy + len * 0.26f), Offset(sx + len * dir, sy - len * 0.26f),
            strokeWidth = 3.2f, cap = StrokeCap.Round
        )
    }
    seeds.forEach { s ->
        val px = ((s.x + sin(progress * 6f + s.phase) * 0.04f) + 2f) % 1f * w
        val py = ((s.y - progress * s.speed * 1.2f) + 2f) % 1f * h
        drawCircle((if (s.alt) a.accentColor else a.secondaryColor).copy(alpha = 0.72f + pulse * 0.2f), radius = s.radius * 0.9f, center = Offset(px, py))
    }
}

private fun DrawScope.drawHorrorMistEffect(
    progress: Float, pulse: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    val flicker = if ((progress * 30f).toInt() % 19 == 0) 0.22f else 0f
    drawRect(
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = flicker), a.accentColor.copy(alpha = 0.18f + pulse * 0.22f)),
            center = Offset(w * 0.5f, h * 0.5f), radius = w * 0.68f
        )
    )
    for (i in 0 until 4) {
        val fx = ((progress * (0.28f + i * 0.11f) + i * 0.3f) % 1.4f - 0.2f) * w
        val fy = h * (0.48f + i * 0.14f)
        drawCircle(
            Brush.radialGradient(listOf(a.secondaryColor.copy(alpha = 0.22f), Color.Transparent), Offset(fx, fy), w * 0.36f),
            radius = w * 0.36f, center = Offset(fx, fy)
        )
    }
    seeds.forEach { s ->
        val px = s.x * w
        val py = ((s.y + progress * s.speed * 0.36f) % 1f) * h
        drawCircle((if (s.alt) a.accentColor else a.secondaryColor).copy(alpha = 0.42f + pulse * 0.25f), s.radius * 0.8f, Offset(px, py))
    }
}

private fun DrawScope.drawThrillerNoirEffect(
    progress: Float, pulse: Float, dir: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    val sweepX = (sin(progress * 2f * PI.toFloat() * dir) * 0.44f + 0.5f) * w
    drawCircle(
        Brush.radialGradient(listOf(a.accentColor.copy(alpha = 0.28f + pulse * 0.1f), Color.Transparent), Offset(sweepX, h * 0.32f), w * 0.46f),
        radius = w * 0.46f, center = Offset(sweepX, h * 0.32f)
    )
    val radarR = (progress * w * 0.55f)
    drawCircle(a.accentColor.copy(alpha = (1f - progress) * 0.45f), radius = radarR, center = Offset(sweepX, h * 0.5f), style = Stroke(2f))
    seeds.forEach { s ->
        val px = ((s.x - progress * 0.22f * dir) + 2f) % 1f * w
        val py = ((s.y + progress * s.speed * 1.55f) % 1f) * h
        drawLine(a.accentColor.copy(alpha = 0.42f), Offset(px, py), Offset(px - 9f * dir, py + 26f), strokeWidth = 1.6f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawSciFiWarpEffect(
    progress: Float, pulse: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    val cx = w * 0.5f; val cy = h * 0.5f
    drawCircle(a.accentColor.copy(alpha = 0.35f + pulse * 0.2f), minOf(w, h) * 0.32f, Offset(cx, cy), style = Stroke(2.8f))
    drawCircle(a.secondaryColor.copy(alpha = 0.3f + pulse * 0.18f), minOf(w, h) * 0.46f, Offset(cx, cy), style = Stroke(1.8f))
    seeds.forEach { s ->
        val angle = s.phase
        val dist = ((progress * s.speed + s.x) % 1f)
        val r0 = dist * w * 0.56f; val r1 = (dist + 0.1f) * w * 0.56f
        drawLine(
            (if (s.alt) a.accentColor else Color.White).copy(alpha = dist.coerceIn(0.18f, 0.95f)),
            Offset(cx + cos(angle) * r0, cy + sin(angle) * r0),
            Offset(cx + cos(angle) * r1, cy + sin(angle) * r1),
            strokeWidth = 2.6f, cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawRomanceBokehEffect(
    progress: Float, pulse: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    seeds.take(20).forEach { s ->
        val px = ((s.x + sin(progress * 2f * PI.toFloat() + s.phase) * 0.05f) + 2f) % 1f * w
        val py = ((s.y - progress * s.speed * 0.42f) + 2f) % 1f * h
        val r = s.radius * 4.8f
        val col = if (s.alt) a.accentColor else a.secondaryColor
        drawCircle(
            Brush.radialGradient(listOf(col.copy(alpha = 0.42f + pulse * 0.16f), Color.Transparent), Offset(px, py), r),
            radius = r, center = Offset(px, py)
        )
    }
}

private fun DrawScope.drawFeelGoodConfettiEffect(
    progress: Float, pulse: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    val palette = listOf(a.accentColor, a.secondaryColor, Color(0xFF40C4FF), Color(0xFFFF80AB))
    drawCircle(
        Brush.radialGradient(listOf(a.accentColor.copy(alpha = 0.3f + pulse * 0.15f), Color.Transparent), Offset(w * 0.82f, h * 0.14f), w * 0.6f),
        radius = w * 0.6f, center = Offset(w * 0.82f, h * 0.14f)
    )
    seeds.forEachIndexed { i, s ->
        val px = ((s.x + sin(progress * 4f + s.phase) * 0.04f) + 2f) % 1f * w
        val py = ((s.y + progress * s.speed * 0.6f) % 1f) * h
        drawRoundRect(
            color = palette[i % palette.size].copy(alpha = 0.8f),
            topLeft = Offset(px, py),
            size = Size(s.radius * 1.9f, s.radius * 1.1f),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }
}

private fun DrawScope.drawAnimationSakuraEffect(
    progress: Float, pulse: Float, dir: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    val palette = listOf(a.accentColor, a.secondaryColor, Color(0xFFFF80AB), Color(0xFFFFEA00))
    seeds.forEachIndexed { i, s ->
        val px = ((s.x + progress * 0.25f * dir + sin(progress * 5f + s.phase) * 0.05f) + 2f) % 1f * w
        val py = ((s.y + progress * s.speed * 0.58f) % 1f) * h
        drawCircle(palette[i % palette.size].copy(alpha = 0.72f + pulse * 0.2f), s.radius * 1.25f, Offset(px, py))
    }
}

private fun DrawScope.drawAdventureCompassEffect(
    progress: Float, pulse: Float, dir: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    val cx = w * 0.5f; val cy = h * 0.5f
    val r = minOf(w, h) * 0.36f
    drawCircle(a.secondaryColor.copy(alpha = 0.28f), r, Offset(cx, cy), style = Stroke(2.2f))
    val angle = progress * 2f * PI.toFloat() * dir
    for (i in 0 until 4) {
        val ang = angle + i * (PI.toFloat() / 2f)
        drawLine(
            (if (i == 0) a.accentColor else a.secondaryColor).copy(alpha = 0.55f),
            Offset(cx + cos(ang) * (r - 12f), cy + sin(ang) * (r - 12f)),
            Offset(cx + cos(ang) * (r + 12f), cy + sin(ang) * (r + 12f)),
            strokeWidth = 3f, cap = StrokeCap.Round
        )
    }
    seeds.forEach { s ->
        val px = ((s.x + sin(progress * 3f + s.phase) * 0.04f) + 2f) % 1f * w
        val py = ((s.y - progress * s.speed * 0.38f) + 2f) % 1f * h
        drawCircle((if (s.alt) a.accentColor else a.secondaryColor).copy(alpha = 0.55f + pulse * 0.3f), s.radius * 0.85f, Offset(px, py))
    }
}

private fun DrawScope.drawDramaStageEffect(
    progress: Float, pulse: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    val x1 = w * (0.28f + 0.14f * sin(progress * 2f * PI.toFloat()))
    val x2 = w * (0.72f - 0.14f * sin(progress * 2f * PI.toFloat()))
    drawCircle(Brush.radialGradient(listOf(a.accentColor.copy(alpha = 0.25f + pulse * 0.12f), Color.Transparent), Offset(x1, h * 0.15f), w * 0.45f), w * 0.45f, Offset(x1, h * 0.15f))
    drawCircle(Brush.radialGradient(listOf(a.secondaryColor.copy(alpha = 0.2f), Color.Transparent), Offset(x2, h * 0.15f), w * 0.4f), w * 0.4f, Offset(x2, h * 0.15f))
    seeds.take(20).forEach { s ->
        val px = s.x * w
        val py = ((s.y - progress * s.speed * 0.25f) + 2f) % 1f * h
        drawCircle(a.secondaryColor.copy(alpha = 0.45f), s.radius * 0.7f, Offset(px, py))
    }
}

private fun DrawScope.drawHistoryEmbersEffect(
    progress: Float, pulse: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    drawRect(
        Brush.verticalGradient(listOf(Color.Transparent, a.accentColor.copy(alpha = 0.18f + pulse * 0.12f)))
    )
    seeds.forEach { s ->
        val px = ((s.x + sin(progress * 4f + s.phase) * 0.05f) + 2f) % 1f * w
        val py = ((s.y - progress * s.speed * 0.72f) + 2f) % 1f * h
        drawCircle((if (s.alt) a.accentColor else a.secondaryColor).copy(alpha = 0.65f), s.radius * 0.8f, Offset(px, py))
    }
}

private fun DrawScope.drawMusicEqualizerEffect(
    progress: Float, pulse: Float, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    val bars = 18
    val barW = w / (bars * 1.6f)
    val gap = (w - bars * barW) / (bars + 1)
    for (i in 0 until bars) {
        val wave = abs(sin(progress * 2f * PI.toFloat() * 2f + i * 0.55f))
        val barH = h * (0.12f + wave * 0.32f + pulse * 0.06f)
        val x = gap + i * (barW + gap)
        val col = if (i % 2 == 0) a.accentColor else a.secondaryColor
        drawRoundRect(
            color = col.copy(alpha = 0.55f),
            topLeft = Offset(x, h - barH),
            size = Size(barW, barH),
            cornerRadius = CornerRadius(6f, 6f)
        )
    }
}

private fun DrawScope.drawCinemaBeamEffect(
    progress: Float, pulse: Float, seeds: List<ParticleSeed>, a: MovieAtmosphere
) {
    val w = size.width; val h = size.height
    val bx = (sin(progress * 2f * PI.toFloat()) * 0.38f + 0.5f) * w
    drawCircle(
        Brush.radialGradient(listOf(a.accentColor.copy(alpha = 0.28f + pulse * 0.12f), Color.Transparent), Offset(bx, h * 0.26f), w * 0.52f),
        radius = w * 0.52f, center = Offset(bx, h * 0.26f)
    )
    seeds.forEach { s ->
        val px = ((s.x + sin(progress * 3f + s.phase) * 0.03f) + 2f) % 1f * w
        val py = ((s.y - progress * s.speed * 0.32f) + 2f) % 1f * h
        drawCircle((if (s.alt) a.secondaryColor else Color.White).copy(alpha = 0.52f), s.radius * 0.75f, Offset(px, py))
    }
}
