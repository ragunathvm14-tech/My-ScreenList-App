package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private enum class MiniScene(val title: String) {
    FLYING_KITE("Kite Breeze"),
    BIKE_RIDE("Bike Ride"),
    BMW_DRIFT("BMW M3 Drift"),
    SUPRA_MK4("Supra MK4 Boost"),
    SKATE_OLLIE("Skate Flip"),
    SURF_WAVE("Ocean Surf"),
    HOT_AIR_BALLOON("Sky Balloon"),
    ROCKET_LAUNCH("Rocket Launch"),
    HELICOPTER("Chopper Flight"),
    BULLET_TRAIN("Bullet Train"),
    SOCCER_KICK("Goal Kick"),
    BASKETBALL_SWISH("Slam Swish"),
    CAMPFIRE_NIGHT("Campfire Night"),
    SUNSET_SAILBOAT("Sunset Sail"),
    PAPER_PLANE("Paper Jet"),
    COFFEE_CAFE("Cinema Coffee"),
    RAINY_UMBRELLA("Rain Walk"),
    DJ_TURNTABLE("Vinyl Mix"),
    ROBOT_WAVE("Bot Wave"),
    FORMULA_RACER("F1 Speed"),
    MOUNTAIN_HIKE("Summit Flag"),
    MOTO_WHEELIE("Superbike"),
    CINEMA_PROJECTOR("Film Reel"),
    FIREWORKS_SHOW("Fireworks"),
    KITE_FESTIVAL("Twin Kites"),
    SNOW_BUDDIES("Snow Toss")
}

/**
 * Rich animated strip in Collection featuring 26 distinct mini-animations
 * (Kite Flying, Bike Ride, BMW M3, Supra MK4, Rocket, Train, Sports, etc.)
 * automatically cycling every 10 seconds (or tap to jump to the next scene).
 */
@Composable
fun SnowBuddiesIdleStrip(
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val scenes = remember { MiniScene.entries }
    var sceneIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(sceneIdx) {
        delay(10_000L)
        sceneIdx = (sceneIdx + 1) % scenes.size
    }

    val inf = rememberInfiniteTransition(label = "collection_mini_scenes")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
        label = "scene_phase"
    )
    val pulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(720, easing = LinearEasing), RepeatMode.Reverse),
        label = "scene_pulse"
    )

    val currentScene = scenes[sceneIdx]
    val stripBg = if (isDark) Color(0xFF101320) else Color(0xFFEAF0FC)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        stripBg,
                        accentColor.copy(alpha = if (isDark) 0.14f else 0.12f),
                        stripBg
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                sceneIdx = (sceneIdx + 1) % scenes.size
            }
    ) {
        AnimatedContent(
            targetState = currentScene,
            transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(320)) },
            label = "scene_switch",
            modifier = Modifier.fillMaxSize()
        ) { scene ->
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {}
            ) {
                drawMiniScene(
                    scene = scene,
                    phase = phase,
                    pulse = pulse,
                    accentColor = accentColor,
                    isDark = isDark
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = if (isDark) 0.45f else 0.35f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 4.dp, end = 6.dp)
        ) {
            Text(
                text = currentScene.title,
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
            )
        }
    }
}

private fun DrawScope.drawMiniScene(
    scene: MiniScene,
    phase: Float,
    pulse: Float,
    accentColor: Color,
    isDark: Boolean
) {
    val w = size.width
    val h = size.height
    val groundY = h - 9f
    val ink = if (isDark) Color(0xFFF3F6FF) else Color(0xFF1A2238)
    val roadCol = if (isDark) Color(0xFF282F47) else Color(0xFF9FB0D1)

    fun drawWheel(cx: Float, cy: Float, r: Float, rimCol: Color = Color(0xFFCFD8DC)) {
        drawCircle(Color(0xFF141720), radius = r, center = Offset(cx, cy))
        drawCircle(rimCol, radius = r * 0.56f, center = Offset(cx, cy), style = Stroke(1.6f))
        val spin = phase * 360f * 2f
        for (k in 0 until 4) {
            val ang = (spin + k * 45f) * PI.toFloat() / 180f
            drawLine(
                rimCol,
                Offset(cx - cos(ang) * r * 0.5f, cy - sin(ang) * r * 0.5f),
                Offset(cx + cos(ang) * r * 0.5f, cy + sin(ang) * r * 0.5f),
                strokeWidth = 1.2f
            )
        }
    }

    fun drawRoad(dashed: Boolean = true) {
        drawLine(roadCol, Offset(8f, groundY), Offset(w - 8f, groundY), strokeWidth = 2.5f, cap = StrokeCap.Round)
        if (dashed) {
            val offset = (phase * 48f) % 24f
            var x = 16f - offset
            while (x < w - 16f) {
                if (x > 8f) {
                    drawLine(accentColor.copy(alpha = 0.45f), Offset(x, groundY + 3f), Offset(x + 10f, groundY + 3f), strokeWidth = 1.5f)
                }
                x += 24f
            }
        }
    }

    when (scene) {
        MiniScene.FLYING_KITE -> {
            drawRoad(false)
            val holderX = w * 0.18f
            val kiteX = w * (0.58f + sin(phase * 2f * PI.toFloat()) * 0.08f)
            val kiteY = h * (0.34f + cos(phase * 2f * PI.toFloat()) * 0.08f)
            // Person holding spool
            drawCircle(accentColor, 4.2f, Offset(holderX, groundY - 17f))
            drawLine(ink, Offset(holderX, groundY - 12f), Offset(holderX, groundY), strokeWidth = 2.4f, cap = StrokeCap.Round)
            drawLine(ink.copy(alpha = 0.45f), Offset(holderX + 2f, groundY - 10f), Offset(kiteX, kiteY), strokeWidth = 1.2f)
            // Flowing kite ribbon tail
            val tailPath = Path().apply {
                moveTo(kiteX, kiteY + 10f)
                cubicTo(
                    kiteX - 18f, kiteY + 18f + pulse * 6f,
                    kiteX - 30f, kiteY + 6f - pulse * 6f,
                    kiteX - 44f, kiteY + 16f
                )
            }
            drawPath(tailPath, Color(0xFFFF4D79), style = Stroke(2f, cap = StrokeCap.Round))
            // Diamond kite
            val kPath = Path().apply {
                moveTo(kiteX, kiteY - 11f)
                lineTo(kiteX + 10f, kiteY)
                lineTo(kiteX, kiteY + 11f)
                lineTo(kiteX - 10f, kiteY)
                close()
            }
            drawPath(kPath, Brush.linearGradient(listOf(Color(0xFFFFB300), Color(0xFFFF4D79))))
            drawLine(Color.White.copy(alpha = 0.8f), Offset(kiteX, kiteY - 10f), Offset(kiteX, kiteY + 10f), 1.2f)
            drawLine(Color.White.copy(alpha = 0.8f), Offset(kiteX - 9f, kiteY), Offset(kiteX + 9f, kiteY), 1.2f)
        }

        MiniScene.KITE_FESTIVAL -> {
            drawRoad(false)
            val k1x = w * (0.34f + sin(phase * 2f * PI.toFloat()) * 0.06f)
            val k1y = h * (0.36f + cos(phase * 2f * PI.toFloat()) * 0.08f)
            val k2x = w * (0.68f - sin(phase * 2f * PI.toFloat()) * 0.06f)
            val k2y = h * (0.30f - cos(phase * 2f * PI.toFloat()) * 0.07f)
            listOf(Triple(k1x, k1y, Color(0xFF00E5FF)), Triple(k2x, k2y, Color(0xFFFF5252))).forEach { (kx, ky, col) ->
                drawLine(ink.copy(alpha = 0.35f), Offset(kx, ky), Offset(kx - 45f, groundY), 1f)
                val p = Path().apply {
                    moveTo(kx, ky - 9f); lineTo(kx + 8f, ky); lineTo(kx, ky + 9f); lineTo(kx - 8f, ky); close()
                }
                drawPath(p, col)
                drawLine(Color(0xFFFFD54F), Offset(kx, ky + 9f), Offset(kx - 16f, ky + 16f + pulse * 5f), 2f, cap = StrokeCap.Round)
            }
        }

        MiniScene.BIKE_RIDE -> {
            drawRoad(true)
            val bx = w * 0.14f + phase * (w * 0.72f)
            val wy = groundY - 8f
            drawWheel(bx - 16f, wy, 7.5f, accentColor)
            drawWheel(bx + 16f, wy, 7.5f, accentColor)
            // Frame & handlebars
            drawLine(Color(0xFF00E5FF), Offset(bx - 16f, wy), Offset(bx - 2f, wy - 12f), 2.3f, cap = StrokeCap.Round)
            drawLine(Color(0xFF00E5FF), Offset(bx - 2f, wy - 12f), Offset(bx + 11f, wy - 12f), 2.3f, cap = StrokeCap.Round)
            drawLine(Color(0xFF00E5FF), Offset(bx + 11f, wy - 12f), Offset(bx + 16f, wy), 2.3f, cap = StrokeCap.Round)
            drawLine(Color(0xFF00E5FF), Offset(bx - 16f, wy), Offset(bx + 1f, wy), 2f)
            drawLine(Color(0xFF00E5FF), Offset(bx + 1f, wy), Offset(bx + 11f, wy - 12f), 2f)
            // Rider head + torso
            drawCircle(Color(0xFFFFB300), 3.8f, Offset(bx + 1f, wy - 25f))
            drawLine(ink, Offset(bx - 3f, wy - 13f), Offset(bx + 1f, wy - 21f), 2.8f, cap = StrokeCap.Round)
            drawLine(ink, Offset(bx + 1f, wy - 20f), Offset(bx + 10f, wy - 14f), 2f, cap = StrokeCap.Round)
        }

        MiniScene.BMW_DRIFT -> {
            drawRoad(true)
            val cx = w * 0.12f + phase * (w * 0.76f)
            val by = groundY - 7f
            // Drift tire smoke puffs
            for (s in 1..4) {
                val r = 3f + s * 1.6f + pulse * 1.5f
                drawCircle(Color.White.copy(alpha = 0.25f / s), r, Offset(cx - 24f - s * 9f, groundY - 4f - s * 2f))
            }
            // BMW Coupe body
            val body = Path().apply {
                moveTo(cx - 32f, by)
                lineTo(cx - 30f, by - 12f)
                lineTo(cx - 14f, by - 21f)
                lineTo(cx + 8f, by - 21f)
                lineTo(cx + 22f, by - 12f)
                lineTo(cx + 34f, by - 9f)
                lineTo(cx + 34f, by)
                close()
            }
            drawPath(body, Color(0xFF1E88E5))
            // Cabin glass
            val win = Path().apply {
                moveTo(cx - 13f, by - 12f); lineTo(cx - 8f, by - 19f); lineTo(cx + 6f, by - 19f); lineTo(cx + 15f, by - 12f); close()
            }
            drawPath(win, Color(0xFF90CAF9).copy(alpha = 0.85f))
            // Signature BMW M tricolor stripes on flank
            drawLine(Color(0xFF29B6F6), Offset(cx - 22f, by - 7f), Offset(cx - 15f, by - 11f), 2.2f)
            drawLine(Color(0xFF1565C0), Offset(cx - 18f, by - 7f), Offset(cx - 11f, by - 11f), 2.2f)
            drawLine(Color(0xFFE53935), Offset(cx - 14f, by - 7f), Offset(cx - 7f, by - 11f), 2.2f)
            // Angel-eye headlight beam
            drawCircle(Color(0xFFE0F7FA), 2.6f, Offset(cx + 33f, by - 6f))
            drawLine(Color(0xFF80DEEA).copy(alpha = 0.35f), Offset(cx + 34f, by - 6f), Offset(cx + 62f, by - 1f), 5f)
            drawWheel(cx - 18f, by + 1f, 6.2f, Color(0xFFE0E0E0))
            drawWheel(cx + 18f, by + 1f, 6.2f, Color(0xFFE0E0E0))
        }

        MiniScene.SUPRA_MK4 -> {
            drawRoad(true)
            val cx = w * 0.14f + phase * (w * 0.72f)
            val by = groundY - 7f
            // Twin turbo exhaust backfire flame
            val flameLen = 14f + pulse * 14f
            drawLine(Color(0xFF2979FF), Offset(cx - 33f, by - 3f), Offset(cx - 33f - flameLen, by - 3f), 5f, cap = StrokeCap.Round)
            drawLine(Color(0xFFFF6D00), Offset(cx - 33f, by - 3f), Offset(cx - 33f - flameLen * 0.65f, by - 3f), 2.6f, cap = StrokeCap.Round)
            // Iconic Supra MK4 wing + curved fastback silhouette
            drawLine(Color(0xFFFF3D00), Offset(cx - 31f, by - 11f), Offset(cx - 34f, by - 21f), 2.6f, cap = StrokeCap.Round)
            drawLine(Color(0xFFFF3D00), Offset(cx - 37f, by - 21f), Offset(cx - 26f, by - 21f), 3f, cap = StrokeCap.Round)
            val body = Path().apply {
                moveTo(cx - 33f, by)
                lineTo(cx - 31f, by - 12f)
                lineTo(cx - 11f, by - 21f)
                lineTo(cx + 6f, by - 20f)
                lineTo(cx + 22f, by - 12f)
                lineTo(cx + 35f, by - 7f)
                lineTo(cx + 34f, by)
                close()
            }
            drawPath(body, Color(0xFFFF5722))
            // Sleek wrap windshield + side scoop
            val glass = Path().apply {
                moveTo(cx - 12f, by - 12f); lineTo(cx - 6f, by - 18.5f); lineTo(cx + 5f, by - 18f); lineTo(cx + 15f, by - 12f); close()
            }
            drawPath(glass, Color(0xFF1A233A))
            drawCircle(Color(0xFFFFF59D), 2.5f, Offset(cx + 33f, by - 5f))
            drawWheel(cx - 19f, by + 1f, 6.2f, Color(0xFFFFD54F))
            drawWheel(cx + 18f, by + 1f, 6.2f, Color(0xFFFFD54F))
        }

        MiniScene.SKATE_OLLIE -> {
            drawRoad(true)
            val sx = w * 0.14f + phase * (w * 0.72f)
            val air = sin(phase * PI.toFloat()) * 16f
            val sy = groundY - 7f - air
            rotate(degrees = sin(phase * 2f * PI.toFloat()) * 22f, pivot = Offset(sx, sy)) {
                drawLine(Color(0xFFFF4081), Offset(sx - 13f, sy), Offset(sx + 13f, sy), 3f, cap = StrokeCap.Round)
                drawCircle(Color(0xFFFFD54F), 2.2f, Offset(sx - 8f, sy + 3f))
                drawCircle(Color(0xFFFFD54F), 2.2f, Offset(sx + 8f, sy + 3f))
            }
            drawCircle(Color(0xFF00E5FF), 3.6f, Offset(sx, sy - 16f))
            drawLine(ink, Offset(sx, sy - 12f), Offset(sx, sy - 3f), 2.4f)
        }

        MiniScene.SURF_WAVE -> {
            val crestX = w * 0.2f + phase * (w * 0.62f)
            val wavePath = Path().apply {
                moveTo(0f, groundY + 4f)
                for (i in 0..16) {
                    val wx = i * (w / 16f)
                    val wy = groundY - 6f - sin((wx / w) * 4f * PI.toFloat() + phase * 6f) * 5f
                    lineTo(wx, wy)
                }
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(wavePath, Color(0xFF00B8D4).copy(alpha = 0.65f))
            drawLine(Color(0xFFFFD54F), Offset(crestX - 11f, groundY - 12f), Offset(crestX + 12f, groundY - 15f), 3f, cap = StrokeCap.Round)
            drawCircle(ink, 3.3f, Offset(crestX, groundY - 24f))
            drawLine(accentColor, Offset(crestX, groundY - 20f), Offset(crestX, groundY - 14f), 2.5f)
        }

        MiniScene.HOT_AIR_BALLOON -> {
            val bx = w * 0.16f + phase * (w * 0.68f)
            val by = h * 0.38f + sin(phase * 2f * PI.toFloat()) * 4f
            drawCircle(Color(0xFFFF4D79), 13f, Offset(bx, by))
            drawArc(Color(0xFFFFD54F), -60f, 120f, useCenter = true, topLeft = Offset(bx - 13f, by - 13f), size = Size(26f, 26f))
            drawLine(ink, Offset(bx - 4f, by + 13f), Offset(bx - 3f, by + 19f), 1.2f)
            drawLine(ink, Offset(bx + 4f, by + 13f), Offset(bx + 3f, by + 19f), 1.2f)
            drawRoundRect(Color(0xFF8D6E63), Offset(bx - 4f, by + 19f), Size(8f, 6f), CornerRadius(1.5f, 1.5f))
        }

        MiniScene.ROCKET_LAUNCH -> {
            val rx = w * (0.2f + phase * 0.62f)
            val ry = h * (0.72f - phase * 0.44f)
            for (s in 0 until 8) {
                drawCircle(Color.White.copy(alpha = 0.55f), 1.4f, Offset((s * 0.13f) * w + 18f, (s % 3) * 12f + 8f))
            }
            rotate(degrees = 48f, pivot = Offset(rx, ry)) {
                drawLine(Color(0xFFFF6D00), Offset(rx, ry + 10f), Offset(rx, ry + 20f + pulse * 6f), 4.5f, cap = StrokeCap.Round)
                drawRoundRect(Color.White, Offset(rx - 4.5f, ry - 10f), Size(9f, 20f), CornerRadius(4f, 4f))
                drawCircle(Color(0xFF29B6F6), 2f, Offset(rx, ry - 2f))
                drawLine(Color(0xFFE53935), Offset(rx - 4.5f, ry + 4f), Offset(rx - 8f, ry + 11f), 2.5f)
                drawLine(Color(0xFFE53935), Offset(rx + 4.5f, ry + 4f), Offset(rx + 8f, ry + 11f), 2.5f)
            }
        }

        MiniScene.HELICOPTER -> {
            drawRoad(false)
            val hx = w * 0.18f + phase * (w * 0.64f)
            val hy = h * 0.42f + pulse * 3f
            val rotorW = 14f + abs(sin(phase * 18f)) * 12f
            drawLine(Color(0xFF80D8FF), Offset(hx - rotorW, hy - 9f), Offset(hx + rotorW, hy - 9f), 2.2f, cap = StrokeCap.Round)
            drawLine(ink, Offset(hx, hy - 9f), Offset(hx, hy - 5f), 2f)
            drawLine(Color(0xFF26A69A), Offset(hx - 20f, hy - 1f), Offset(hx - 6f, hy - 1f), 2.8f)
            drawRoundRect(Color(0xFF00BFA5), Offset(hx - 8f, hy - 6f), Size(18f, 11f), CornerRadius(5f, 5f))
            drawCircle(Color(0xFF80D8FF), 3.2f, Offset(hx + 5f, hy - 1f))
            drawLine(ink, Offset(hx - 6f, hy + 8f), Offset(hx + 10f, hy + 8f), 1.6f)
        }

        MiniScene.BULLET_TRAIN -> {
            drawRoad(false)
            val tx = w * 0.08f + phase * (w * 0.72f)
            val ty = groundY - 12f
            drawRoundRect(Color.White, Offset(tx - 46f, ty), Size(44f, 11f), CornerRadius(4f, 4f))
            val nose = Path().apply {
                moveTo(tx - 2f, ty)
                lineTo(tx + 24f, ty + 11f)
                lineTo(tx - 2f, ty + 11f)
                close()
            }
            drawPath(nose, Color(0xFF2979FF))
            drawLine(Color(0xFF00E5FF), Offset(tx - 44f, ty + 6f), Offset(tx + 14f, ty + 6f), 2f)
        }

        MiniScene.SOCCER_KICK -> {
            drawRoad(false)
            val gx = w * 0.80f
            drawLine(ink, Offset(gx, groundY - 22f), Offset(gx + 16f, groundY - 22f), 2.4f)
            drawLine(ink, Offset(gx + 16f, groundY - 22f), Offset(gx + 16f, groundY), 2.4f)
            val bx = w * 0.20f + phase * (gx - w * 0.20f)
            val by = groundY - 5f - sin(phase * PI.toFloat()) * 22f
            drawCircle(Color.White, 5f, Offset(bx, by))
            drawCircle(Color(0xFF1A1A1A), 2f, Offset(bx, by))
        }

        MiniScene.BASKETBALL_SWISH -> {
            drawRoad(false)
            val hx = w * 0.76f
            drawLine(ink, Offset(hx + 10f, h * 0.2f), Offset(hx + 10f, h * 0.56f), 2.6f)
            drawLine(Color(0xFFFF5252), Offset(hx - 2f, h * 0.44f), Offset(hx + 10f, h * 0.44f), 2.6f)
            val bx = w * 0.24f + phase * (hx - w * 0.24f)
            val by = groundY - 12f - sin(phase * PI.toFloat()) * 28f
            drawCircle(Color(0xFFFF6D00), 5.5f, Offset(bx, by))
        }

        MiniScene.CAMPFIRE_NIGHT -> {
            drawRoad(false)
            val fx = w * 0.5f
            drawCircle(Color(0xFFFFF59D), 6f, Offset(w * 0.82f, 14f))
            // Tent
            val tent = Path().apply {
                moveTo(w * 0.24f, groundY); lineTo(w * 0.31f, groundY - 18f); lineTo(w * 0.38f, groundY); close()
            }
            drawPath(tent, Color(0xFF26A69A))
            // Flame
            drawCircle(Color(0xFFFF5722), 7f + pulse * 2f, Offset(fx, groundY - 7f))
            drawCircle(Color(0xFFFFD54F), 4f + pulse * 1.5f, Offset(fx, groundY - 5f))
            drawLine(Color(0xFF8D6E63), Offset(fx - 8f, groundY), Offset(fx + 8f, groundY - 2f), 2.6f)
        }

        MiniScene.SUNSET_SAILBOAT -> {
            drawCircle(Color(0xFFFF8F00), 10f, Offset(w * 0.78f, h * 0.34f))
            drawRect(Color(0xFF0288D1).copy(alpha = 0.55f), Offset(8f, groundY - 4f), Size(w - 16f, 10f))
            val sx = w * 0.18f + phase * (w * 0.62f)
            val hull = Path().apply {
                moveTo(sx - 16f, groundY - 4f); lineTo(sx + 16f, groundY - 4f); lineTo(sx + 11f, groundY + 2f); lineTo(sx - 11f, groundY + 2f); close()
            }
            drawPath(hull, Color(0xFF8D6E63))
            val sail = Path().apply {
                moveTo(sx, groundY - 28f); lineTo(sx + 14f, groundY - 6f); lineTo(sx, groundY - 6f); close()
            }
            drawPath(sail, Color.White)
        }

        MiniScene.PAPER_PLANE -> {
            val px = w * 0.12f + phase * (w * 0.76f)
            val py = h * 0.45f + sin(phase * 3f * PI.toFloat()) * 9f
            val jet = Path().apply {
                moveTo(px + 14f, py); lineTo(px - 10f, py - 7f); lineTo(px - 5f, py); lineTo(px - 10f, py + 7f); close()
            }
            drawPath(jet, Color.White)
            drawLine(accentColor.copy(alpha = 0.5f), Offset(px - 12f, py), Offset(px - 36f, py + 4f), 1.6f)
        }

        MiniScene.COFFEE_CAFE -> {
            drawRoad(false)
            val cx = w * 0.5f
            drawRoundRect(ink, Offset(cx - 12f, groundY - 18f), Size(24f, 18f), CornerRadius(4f, 4f))
            drawCircle(ink, 5f, Offset(cx + 13f, groundY - 10f), style = Stroke(2.4f))
            for (s in -1..1) {
                val shift = ((phase + abs(s) * 0.3f) % 1f) * 14f
                drawCircle(accentColor.copy(alpha = 1f - shift / 15f), 2.5f, Offset(cx + s * 6f + sin(phase * 8f) * 2f, groundY - 21f - shift))
            }
        }

        MiniScene.RAINY_UMBRELLA -> {
            drawRoad(false)
            for (r in 0 until 14) {
                val rx = (r * 0.072f) * w + 10f
                val ry = ((phase * 1.4f + r * 0.23f) % 1f) * (groundY - 4f)
                drawLine(Color(0xFF40C4FF).copy(alpha = 0.65f), Offset(rx, ry), Offset(rx - 2f, ry + 6f), 1.4f)
            }
            val ux = w * 0.22f + phase * (w * 0.56f)
            drawArc(Color(0xFFFF4081), 180f, 180f, true, Offset(ux - 14f, groundY - 28f), Size(28f, 22f))
            drawLine(ink, Offset(ux, groundY - 17f), Offset(ux, groundY), 2f)
        }

        MiniScene.DJ_TURNTABLE -> {
            val dx = w * 0.3f
            drawCircle(Color(0xFF1A1D2B), 16f, Offset(dx, h * 0.5f))
            drawCircle(accentColor, 5f, Offset(dx, h * 0.5f))
            rotate(degrees = phase * 360f, pivot = Offset(dx, h * 0.5f)) {
                drawLine(Color.White.copy(alpha = 0.7f), Offset(dx + 7f, h * 0.5f), Offset(dx + 13f, h * 0.5f), 1.6f)
            }
            for (b in 0 until 8) {
                val bh = 8f + abs(sin(phase * 6f + b * 0.7f)) * 24f
                drawRoundRect(
                    color = if (b % 2 == 0) accentColor else Color(0xFF00E5FF),
                    topLeft = Offset(w * 0.52f + b * 14f, groundY - bh),
                    size = Size(8f, bh),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }

        MiniScene.ROBOT_WAVE -> {
            drawRoad(false)
            val rx = w * 0.5f + sin(phase * 2f * PI.toFloat()) * 14f
            drawRoundRect(Color(0xFF78909C), Offset(rx - 9f, groundY - 20f), Size(18f, 16f), CornerRadius(3f, 3f))
            drawRoundRect(Color(0xFF90A4AE), Offset(rx - 7f, groundY - 32f), Size(14f, 11f), CornerRadius(3f, 3f))
            drawCircle(Color(0xFF00E5FF), 1.8f, Offset(rx - 3f, groundY - 27f))
            drawCircle(Color(0xFF00E5FF), 1.8f, Offset(rx + 3f, groundY - 27f))
            drawLine(accentColor, Offset(rx + 9f, groundY - 16f), Offset(rx + 17f, groundY - 25f + pulse * 6f), 2.5f, cap = StrokeCap.Round)
        }

        MiniScene.FORMULA_RACER -> {
            drawRoad(true)
            val fx = w * 0.10f + phase * (w * 0.78f)
            val by = groundY - 6f
            drawLine(Color(0xFFFF1744), Offset(fx - 26f, by - 5f), Offset(fx + 26f, by - 3f), 7f, cap = StrokeCap.Round)
            drawRoundRect(Color(0xFFFF1744), Offset(fx - 24f, by - 14f), Size(5f, 10f), CornerRadius(1f, 1f))
            drawCircle(Color.White, 3.2f, Offset(fx - 2f, by - 10f))
            drawWheel(fx - 14f, by + 1f, 5.8f, Color(0xFFFFD54F))
            drawWheel(fx + 14f, by + 1f, 5.5f, Color(0xFFFFD54F))
        }

        MiniScene.MOUNTAIN_HIKE -> {
            val peakX = w * 0.52f
            val mtn = Path().apply {
                moveTo(w * 0.24f, groundY); lineTo(peakX, h * 0.22f); lineTo(w * 0.80f, groundY); close()
            }
            drawPath(mtn, Color(0xFF3949AB).copy(alpha = 0.7f))
            drawLine(ink, Offset(peakX, h * 0.22f), Offset(peakX, h * 0.08f), 2f)
            drawLine(Color(0xFFFF4D79), Offset(peakX, h * 0.10f), Offset(peakX + 12f, h * 0.10f + pulse * 3f), 4f)
        }

        MiniScene.MOTO_WHEELIE -> {
            drawRoad(true)
            val mx = w * 0.15f + phase * (w * 0.70f)
            val by = groundY - 6f
            drawWheel(mx - 12f, by, 6f, accentColor)
            drawWheel(mx + 14f, by - 7f, 6f, accentColor)
            drawLine(Color(0xFFFFAB00), Offset(mx - 12f, by), Offset(mx + 14f, by - 7f), 4f, cap = StrokeCap.Round)
            drawCircle(ink, 3.6f, Offset(mx + 2f, by - 19f))
        }

        MiniScene.CINEMA_PROJECTOR -> {
            val px = w * 0.26f
            val py = h * 0.54f
            // Projector beam
            val beam = Path().apply {
                moveTo(px + 12f, py - 2f); lineTo(w * 0.88f, 6f); lineTo(w * 0.88f, h - 6f); lineTo(px + 12f, py + 4f); close()
            }
            drawPath(beam, Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.42f), Color.Transparent)))
            drawRoundRect(ink, Offset(px - 10f, py - 5f), Size(22f, 12f), CornerRadius(3f, 3f))
            listOf(-6f, 6f).forEach { dx ->
                drawCircle(accentColor, 6.5f, Offset(px + dx, py - 11f), style = Stroke(2f))
                rotate(degrees = phase * 360f, pivot = Offset(px + dx, py - 11f)) {
                    drawLine(ink, Offset(px + dx - 5f, py - 11f), Offset(px + dx + 5f, py - 11f), 1.4f)
                }
            }
        }

        MiniScene.FIREWORKS_SHOW -> {
            val bursts = listOf(Triple(w * 0.28f, h * 0.36f, Color(0xFFFF4081)), Triple(w * 0.54f, h * 0.30f, Color(0xFFFFD54F)), Triple(w * 0.78f, h * 0.40f, Color(0xFF00E5FF)))
            bursts.forEachIndexed { idx, (bx, by, col) ->
                val p = (phase + idx * 0.33f) % 1f
                val rad = 4f + p * 18f
                val alpha = (1f - p).coerceIn(0f, 1f)
                for (ray in 0 until 8) {
                    val ang = (ray * 45f) * PI.toFloat() / 180f
                    drawCircle(col.copy(alpha = alpha), 2.1f, Offset(bx + cos(ang) * rad, by + sin(ang) * rad))
                }
            }
        }

        MiniScene.SNOW_BUDDIES -> {
            val snowCol = if (isDark) Color(0xFFF3F6FF) else Color.White
            drawRoad(false)
            val lx = w * 0.24f
            val rx = w * 0.76f
            listOf(Triple(lx, Color(0xFFFF4D79), abs(sin(pulse * PI.toFloat())) * 4f), Triple(rx, Color(0xFF2DE2E6), abs(sin((pulse + 0.5f) * PI.toFloat())) * 4f)).forEach { (cx, sc, hop) ->
                val by = groundY - hop
                drawCircle(snowCol, 8f, Offset(cx, by - 8f))
                drawCircle(snowCol, 6f, Offset(cx, by - 20f))
                drawLine(sc, Offset(cx - 5f, by - 14f), Offset(cx + 5f, by - 14f), 2.8f, cap = StrokeCap.Round)
            }
            val t = if (phase < 0.5f) phase * 2f else (1f - phase) * 2f
            drawCircle(snowCol, 3.4f, Offset(lx + 14f + (rx - lx - 28f) * t, groundY - 18f - sin(t * PI.toFloat()) * 18f))
        }
    }
}

@Composable
fun MiniReelSparkle(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "mini_reel")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "mini_spin"
    )
    Canvas(modifier = modifier.height(34.dp).fillMaxWidth().graphicsLayer {}) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        drawCircle(accentColor.copy(alpha = 0.18f), radius = 16f, center = Offset(cx, cy))
        for (i in 0 until 6) {
            val a = (spin + i * 60f) * PI.toFloat() / 180f
            drawCircle(
                color = accentColor.copy(alpha = 0.9f),
                radius = 2.6f,
                center = Offset(cx + cos(a) * 9f, cy + sin(a) * 9f)
            )
        }
        drawCircle(Color(0xFFFFC847), radius = 3f, center = Offset(cx, cy))
    }
}
