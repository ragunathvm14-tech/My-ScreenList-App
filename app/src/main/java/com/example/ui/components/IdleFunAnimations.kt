package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Playful animated snow people tossing a glowing snowball while the search box is empty.
 * Replaces wordy helper text with living delight!
 */
@Composable
fun SnowBuddiesIdleStrip(
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val inf = rememberInfiniteTransition(label = "snow_buddies")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "snow_phase"
    )
    val hop by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse),
        label = "snow_hop"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {}
    ) {
        val w = size.width
        val h = size.height
        val groundY = h - 7f
        val snowCol = if (isDark) Color(0xFFF3F6FF) else Color(0xFFFFFFFF)
        val snowOutline = if (isDark) Color(0xFFB7C4E6) else Color(0xFF9EB0D8)
        val scarfCol = Color(0xFFFF4D79)
        val scarfAlt = Color(0xFF2DE2E6)

        // Soft glowing snow mound floor
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(
                    (if (isDark) Color(0xFF2A2348) else Color(0xFFDDE7FF)).copy(alpha = 0.7f),
                    accentColor.copy(alpha = 0.16f)
                )
            ),
            topLeft = Offset(8f, groundY - 4f),
            size = Size(w - 16f, 10f),
            cornerRadius = CornerRadius(12f, 12f)
        )

        // Falling tiny snowflakes across the strip
        for (i in 0 until 16) {
            val sx = ((i * 0.068f + sin(phase * 2f * PI.toFloat() + i) * 0.02f) % 1f) * w
            val sy = ((phase * (0.7f + (i % 3) * 0.25f) + i * 0.17f) % 1f) * (h - 6f)
            drawCircle(
                color = (if (i % 4 == 0) accentColor else snowCol).copy(alpha = 0.7f),
                radius = 1.6f + (i % 2) * 1.1f,
                center = Offset(sx, sy)
            )
        }

        // Helper to draw a tiny cute waving snowman
        fun drawSnowman(cx: Float, bounceOffset: Float, scarf: Color, waveSign: Float) {
            val baseY = groundY - 4f - bounceOffset
            // Body
            drawCircle(snowCol, radius = 9.5f, center = Offset(cx, baseY - 9f))
            drawCircle(snowOutline.copy(alpha = 0.5f), radius = 9.5f, center = Offset(cx, baseY - 9f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f))
            // Head
            val headY = baseY - 22f
            drawCircle(snowCol, radius = 7.2f, center = Offset(cx, headY))
            // Scarf
            drawLine(scarf, Offset(cx - 6.5f, headY + 6f), Offset(cx + 6.5f, headY + 6f), strokeWidth = 3.2f, cap = StrokeCap.Round)
            drawLine(scarf, Offset(cx + 3f * waveSign, headY + 6f), Offset(cx + 6f * waveSign, headY + 12f), strokeWidth = 2.6f, cap = StrokeCap.Round)
            // Eyes
            drawCircle(Color(0xFF141024), radius = 1.2f, center = Offset(cx - 2.4f, headY - 1.5f))
            drawCircle(Color(0xFF141024), radius = 1.2f, center = Offset(cx + 2.4f, headY - 1.5f))
            // Carrot nose
            drawLine(Color(0xFFFF8C00), Offset(cx, headY + 0.5f), Offset(cx + 4.2f * waveSign, headY + 1.5f), strokeWidth = 1.8f, cap = StrokeCap.Round)
            // Cozy waving arms
            val armSwing = sin(phase * 4f * PI.toFloat()) * 4f
            drawLine(
                Color(0xFF8D6E63),
                Offset(cx + 8f * waveSign, baseY - 12f),
                Offset(cx + 15f * waveSign, baseY - 18f + armSwing),
                strokeWidth = 2f,
                cap = StrokeCap.Round
            )
            // Cute tiny hat
            drawLine(Color(0xFF1A1432), Offset(cx - 7f, headY - 6.5f), Offset(cx + 7f, headY - 6.5f), strokeWidth = 2.2f, cap = StrokeCap.Round)
            drawRoundRect(
                color = scarf,
                topLeft = Offset(cx - 4.5f, headY - 12.5f),
                size = Size(9f, 6f),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }

        val leftX = w * 0.24f
        val rightX = w * 0.76f
        val bounceL = abs(sin(hop * PI.toFloat())) * 5f
        val bounceR = abs(cosPhase(hop)) * 5f

        drawSnowman(leftX, bounceL, scarfCol, 1f)
        drawSnowman(rightX, bounceR, scarfAlt, -1f)

        // Glowing snowball tossed in a joyful arc between the two snow buddies!
        val t = if (phase < 0.5f) phase * 2f else (1f - phase) * 2f
        val ballX = leftX + 16f + (rightX - leftX - 32f) * t
        val ballY = groundY - 22f - sin(t * PI.toFloat()) * 20f
        drawCircle(accentColor.copy(alpha = 0.35f), radius = 6.5f, center = Offset(ballX, ballY))
        drawCircle(snowCol, radius = 3.6f, center = Offset(ballX, ballY))
    }
}

private fun cosPhase(p: Float): Float = sin((p + 0.5f) * PI.toFloat())

/**
 * Tiny animated cinema reel / popcorn sparkle strip for empty states (replaces wordy descriptions).
 */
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
                center = Offset(cx + kotlin.math.cos(a) * 9f, cy + sin(a) * 9f)
            )
        }
        drawCircle(Color(0xFFFFC847), radius = 3f, center = Offset(cx, cy))
    }
}
