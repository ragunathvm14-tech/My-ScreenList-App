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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.tmdb.MediaItem
import kotlin.math.abs
import kotlin.random.Random

/**
 * District-style diagonal jagged lightning rift tear entry animation.
 *
 * When a user selects a movie or series:
 * 1) A jagged lightning crack strikes diagonally across the screen.
 * 2) The crack tears open into a glowing dimensional portal showing the movie's real artwork.
 * 3) Neon dual-layer lightning edges & branching arcs crackle outward as the portal rips open
 *    to reveal the interactive DetailScreen seamlessly underneath.
 *
 * Every movie gets a unique crack shape (seeded by tmdbId) and movie-matched neon energy color
 * (e.g., venom green for Doom/Avengers Doomsday/Loki/Hulk/Matrix, gold-violet for Magic, etc.).
 * Tap anywhere to skip immediately; completely unmounts once finished so scrolling is untouched.
 */
@Composable
fun MovieRiftEntryAnimation(
    item: MediaItem,
    onFinished: () -> Unit
) {
    val atmosphere = remember(item.title, item.genreIds) {
        MovieAtmosphere.detect(item.title, emptyList(), item.genreIds)
    }

    // Movie-specific neon lightning palette (vivid green for Doomsday-like titles!)
    val (primaryGlow, secondaryGlow) = remember(item.title, atmosphere) {
        val t = item.title.lowercase()
        when {
            t.contains("doomsday") || t.contains("doom") || t.contains("loki") ||
                t.contains("hulk") || t.contains("matrix") || t.contains("green lantern") ||
                t.contains("alien") || t.contains("venom") || t.contains("avengers") -> {
                Color(0xFF39FF14) to Color(0xFFB6FF4D)
            }
            else -> atmosphere.accentColor to atmosphere.secondaryColor
        }
    }

    // Deterministic jagged crack offsets & branching forks per movie
    val riftData = remember(item.tmdbId) {
        val rng = Random(item.tmdbId.toLong() * 2654435761L)
        val segments = 18
        // Normalized spine points from top-right-ish to bottom-left-ish (matching District screenshot)
        val spineJitter = FloatArray(segments + 1) { i ->
            if (i == 0 || i == segments) 0f else (rng.nextFloat() - 0.5f) * 0.14f
        }
        val widthBias = FloatArray(segments + 1) { i ->
            0.78f + rng.nextFloat() * 0.52f + if (i in 6..12) 0.18f else 0f
        }
        // Small branching lightning bolts along left and right edges
        data class ForkSeed(val segIndex: Int, val side: Float, val length: Float, val angleY: Float, val midJitter: Float)
        val forks = List(10) { idx ->
            ForkSeed(
                segIndex = 2 + rng.nextInt(segments - 4),
                side = if (idx % 2 == 0) -1f else 1f,
                length = 0.09f + rng.nextFloat() * 0.15f,
                angleY = (rng.nextFloat() - 0.55f) * 0.11f,
                midJitter = (rng.nextFloat() - 0.5f) * 0.05f
            )
        }
        // Crackling energy sparks
        data class SparkSeed(val segIndex: Int, val side: Float, val dist: Float, val radius: Float, val driftY: Float)
        val sparks = List(22) {
            SparkSeed(
                segIndex = 1 + rng.nextInt(segments - 1),
                side = if (rng.nextBoolean()) -1f else 1f,
                dist = 0.02f + rng.nextFloat() * 0.12f,
                radius = 2f + rng.nextFloat() * 3.5f,
                driftY = (rng.nextFloat() - 0.5f) * 0.05f
            )
        }
        Triple(spineJitter, widthBias, Pair(forks, sparks))
    }

    val openProgress = remember(item.key) { Animatable(0f) }
    val overlayAlpha = remember(item.key) { Animatable(1f) }
    val artScale = remember(item.key) { Animatable(1.18f) }

    LaunchedEffect(item.key) {
        // Fast dramatic lightning strike -> hold glimpse of artwork inside crack -> rip wide open!
        openProgress.animateTo(
            targetValue = 0.42f,
            animationSpec = tween(durationMillis = 280, easing = CubicBezierEasing(0.18f, 0.9f, 0.3f, 1f))
        )
        // Brief cinematic beat showing the movie character/poster glowing inside the jagged rift
        artScale.animateTo(
            targetValue = 1.06f,
            animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
        )
        // Tear open past screen bounds
        openProgress.animateTo(
            targetValue = 1.0f,
            animationSpec = tween(durationMillis = 360, easing = CubicBezierEasing(0.45f, 0f, 0.85f, 0.45f))
        )
        overlayAlpha.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
        )
        onFinished()
    }

    val t = openProgress.value
    val fade = overlayAlpha.value
    val artUrl = item.posterUrl ?: item.backdropUrl

    // Helper to build the exact jagged portal polygon + left/right lightning edge paths
    fun buildRiftPaths(w: Float, h: Float, progress: Float): Triple<Path, Path, Path> {
        val spine = riftData.first
        val widthBias = riftData.second
        val segments = spine.size - 1

        // Tear starts narrow (lightning bolt), widens dramatically past screen edges by t=1.0
        val halfWidthBase = when {
            progress < 0.45f -> {
                val p = progress / 0.45f
                w * (0.008f + p * 0.24f)
            }
            else -> {
                val p = (progress - 0.45f) / 0.55f
                w * (0.248f + p * p * 0.85f)
            }
        }

        val leftPts = ArrayList<Offset>(segments + 1)
        val rightPts = ArrayList<Offset>(segments + 1)

        // Diagonal spine: top-right-center (0.64w) slashing down to bottom-left-center (0.26w)
        val startX = w * 0.64f
        val endX = w * 0.26f
        for (i in 0..segments) {
            val frac = i.toFloat() / segments.toFloat()
            val cx = startX + (endX - startX) * frac + spine[i] * w
            val cy = -h * 0.03f + h * 1.06f * frac
            val hw = halfWidthBase * widthBias[i]
            val jaggedL = if (i == 0 || i == segments) 0f else spine[(i * 3) % spine.size] * w * 0.55f
            val jaggedR = if (i == 0 || i == segments) 0f else spine[(i * 5 + 2) % spine.size] * w * 0.55f
            leftPts.add(Offset(cx - hw + jaggedL, cy))
            rightPts.add(Offset(cx + hw + jaggedR, cy))
        }

        val portalPath = Path().apply {
            moveTo(leftPts[0].x, leftPts[0].y)
            for (i in 1..segments) lineTo(leftPts[i].x, leftPts[i].y)
            for (i in segments downTo 0) lineTo(rightPts[i].x, rightPts[i].y)
            close()
        }
        val leftEdge = Path().apply {
            moveTo(leftPts[0].x, leftPts[0].y)
            for (i in 1..segments) lineTo(leftPts[i].x, leftPts[i].y)
        }
        val rightEdge = Path().apply {
            moveTo(rightPts[0].x, rightPts[0].y)
            for (i in 1..segments) lineTo(rightPts[i].x, rightPts[i].y)
        }
        return Triple(portalPath, leftEdge, rightEdge)
    }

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
        // Dark cinematic backdrop curtain with subtle vignette
        val curtainAlpha = (1f - ((t - 0.55f) / 0.45f).coerceIn(0f, 1f)) * 0.88f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF040508).copy(alpha = curtainAlpha))
        )

        // Real movie poster / artwork clipped sharply INSIDE the expanding jagged rift!
        if (!artUrl.isNullOrBlank()) {
            val portalAlpha = (1f - ((t - 0.72f) / 0.28f).coerceIn(0f, 1f))
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = portalAlpha
                        clip = true
                        shape = androidx.compose.foundation.shape.GenericShape { size, _ ->
                            val (portal, _, _) = buildRiftPaths(size.width, size.height, t)
                            addPath(portal)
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
                // Subtle colored energy wash inside the rift edges
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    Color.Transparent,
                                    primaryGlow.copy(alpha = 0.24f),
                                    Color.Black.copy(alpha = 0.55f)
                                )
                            )
                        )
                )
            }
        }

        // Blazing multi-layer neon lightning tear edges, branching forks & sparks
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {}
        ) {
            val w = size.width
            val h = size.height
            val (_, leftEdge, rightEdge) = buildRiftPaths(w, h, t)
            val edgeAlpha = (1f - ((t - 0.75f) / 0.25f).coerceIn(0f, 1f))

            fun DrawScope.drawNeonEdge(path: Path) {
                // Wide outer glow aura
                drawPath(
                    path = path,
                    color = primaryGlow.copy(alpha = 0.30f * edgeAlpha),
                    style = Stroke(width = 34f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Mid intense neon rim
                drawPath(
                    path = path,
                    color = primaryGlow.copy(alpha = 0.92f * edgeAlpha),
                    style = Stroke(width = 11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Hot inner secondary rim
                drawPath(
                    path = path,
                    color = secondaryGlow.copy(alpha = 0.95f * edgeAlpha),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                // Crisp electric white core
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.95f * edgeAlpha),
                    style = Stroke(width = 1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            drawNeonEdge(leftEdge)
            drawNeonEdge(rightEdge)

            // Branching mini-lightning forks shooting outward from crack vertices
            val spine = riftData.first
            val widthBias = riftData.second
            val segments = spine.size - 1
            val startX = w * 0.64f
            val endX = w * 0.26f
            val halfWidthBase = if (t < 0.45f) {
                w * (0.008f + (t / 0.45f) * 0.24f)
            } else {
                val p = (t - 0.45f) / 0.55f
                w * (0.248f + p * p * 0.85f)
            }

            val forks = riftData.third.first
            val sparks = riftData.third.second

            forks.forEach { fork ->
                val frac = fork.segIndex.toFloat() / segments.toFloat()
                val cx = startX + (endX - startX) * frac + spine[fork.segIndex] * w
                val cy = -h * 0.03f + h * 1.06f * frac
                val hw = halfWidthBase * widthBias[fork.segIndex]
                val edgeX = cx + fork.side * hw
                val midX = edgeX + fork.side * (fork.length * 0.52f * w)
                val midY = cy + (fork.angleY * 0.5f + fork.midJitter) * h
                val tipX = edgeX + fork.side * (fork.length * w)
                val tipY = cy + fork.angleY * h

                val forkPath = Path().apply {
                    moveTo(edgeX, cy)
                    lineTo(midX, midY)
                    lineTo(tipX, tipY)
                }
                drawPath(
                    path = forkPath,
                    color = primaryGlow.copy(alpha = 0.45f * edgeAlpha),
                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    path = forkPath,
                    color = secondaryGlow.copy(alpha = 0.95f * edgeAlpha),
                    style = Stroke(width = 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // Crackling sparks bursting outward
            sparks.forEach { s ->
                val frac = s.segIndex.toFloat() / segments.toFloat()
                val cx = startX + (endX - startX) * frac + spine[s.segIndex] * w
                val cy = -h * 0.03f + h * 1.06f * frac
                val hw = halfWidthBase * widthBias[s.segIndex]
                val spread = s.dist * (0.6f + t * 1.3f) * w
                val px = cx + s.side * (hw + spread)
                val py = cy + s.driftY * h * (0.5f + t)
                drawCircle(
                    color = (if (abs(s.segIndex) % 2 == 0) primaryGlow else secondaryGlow).copy(alpha = 0.85f * edgeAlpha),
                    radius = s.radius,
                    center = Offset(px, py)
                )
            }
        }

        // Subtle title flash tucked cleanly at bottom edge during peak rift moment
        val titleAlpha = ((t - 0.14f) / 0.25f).coerceIn(0f, 1f) *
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
