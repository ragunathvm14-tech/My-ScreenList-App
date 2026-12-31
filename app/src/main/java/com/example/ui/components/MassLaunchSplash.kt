package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Mass cinematic entrance animation on launch:
 * The custom prism-reel icon flies into the center with radial shockwave rings,
 * rotating light beams, floating sparkles, and spring-scale reveal.
 * Tap anywhere to skip straight in.
 */
@Composable
fun MassLaunchSplash(
    onFinished: () -> Unit
) {
    val iconScale = remember { Animatable(0.18f) }
    val iconRotation = remember { Animatable(-48f) }
    val iconOffsetY = remember { Animatable(240f) }
    val titleAlpha = remember { Animatable(0f) }
    val shockwave = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    val exitScale = remember { Animatable(1f) }

    val inf = rememberInfiniteTransition(label = "splash_inf")
    val spin by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "ring_spin"
    )
    val glowPulse by inf.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glow_pulse"
    )

    LaunchedEffect(Unit) {
        launch {
            iconOffsetY.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow))
        }
        launch {
            iconScale.animateTo(1.0f, spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessLow))
        }
        launch {
            iconRotation.animateTo(0f, tween(820, easing = FastOutSlowInEasing))
        }
        delay(260)
        launch {
            shockwave.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        }
        delay(280)
        launch {
            titleAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
        }
        delay(1050)
        launch {
            exitScale.animateTo(1.16f, tween(340, easing = FastOutSlowInEasing))
        }
        exitAlpha.animateTo(0f, tween(340, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = exitAlpha.value
                scaleX = exitScale.value
                scaleY = exitScale.value
            }
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0A3327), Color(0xFF041A14), Color(0xFF020907)),
                    radius = 1200f
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished
            ),
        contentAlignment = Alignment.Center
    ) {
        // Rotating emerald & golden timeline energy rays & shockwave rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.46f
            val maxR = size.minDimension * 0.72f

            // Ambient golden-emerald halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFC847).copy(alpha = 0.34f * glowPulse.coerceAtMost(1.1f)),
                        Color(0xFF00C875).copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = maxR * 0.65f * glowPulse
                ),
                radius = maxR * 0.65f * glowPulse,
                center = Offset(cx, cy)
            )

            // Sweeping golden & emerald rays
            for (i in 0 until 12) {
                val angle = (spin + i * 30f) * PI.toFloat() / 180f
                val rInner = maxR * 0.24f
                val rOuter = maxR * (if (i % 2 == 0) 0.85f else 0.6f)
                val col = when (i % 3) {
                    0 -> Color(0xFFFFC847)
                    1 -> Color(0xFF10B981)
                    else -> Color(0xFFFFE082)
                }
                drawLine(
                    color = col.copy(alpha = 0.24f),
                    start = Offset(cx + cos(angle) * rInner, cy + sin(angle) * rInner),
                    end = Offset(cx + cos(angle) * rOuter, cy + sin(angle) * rOuter),
                    strokeWidth = if (i % 2 == 0) 4f else 2f,
                    cap = StrokeCap.Round
                )
            }

            // Expanding dual shockwave rings
            val wave1 = shockwave.value
            if (wave1 > 0f && wave1 < 1f) {
                drawCircle(
                    color = Color(0xFFFFC847).copy(alpha = (1f - wave1) * 0.85f),
                    radius = wave1 * maxR * 0.95f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 6f * (1f - wave1) + 1f)
                )
                drawCircle(
                    color = Color(0xFF10B981).copy(alpha = (1f - wave1) * 0.72f),
                    radius = (wave1 * 0.72f) * maxR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 4f * (1f - wave1) + 1f)
                )
            }

            // Floating gold & emerald sparks
            for (i in 0 until 20) {
                val a = (i * 18f + spin * 0.65f) * PI.toFloat() / 180f
                val r = maxR * (0.28f + (i % 5) * 0.11f) * (0.85f + shockwave.value * 0.28f)
                val px = cx + cos(a) * r
                val py = cy + sin(a) * r
                val dotColor = if (i % 2 == 0) Color(0xFFFFC847) else Color(0xFF34D399)
                drawCircle(
                    color = dotColor.copy(alpha = 0.75f * titleAlpha.value.coerceAtLeast(0.35f)),
                    radius = 2.8f + (i % 3) * 1.4f,
                    center = Offset(px, py)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        translationY = iconOffsetY.value
                        scaleX = iconScale.value
                        scaleY = iconScale.value
                        rotationZ = iconRotation.value
                    }
                    .size(134.dp)
                    .clip(RoundedCornerShape(32.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.loki_tree_app_icon_1798713772535),
                    contentDescription = "My Screenlist",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "MY SCREENLIST",
                color = Color(0xFFFFFBF0),
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 3.2.sp,
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .scale(0.92f + titleAlpha.value * 0.08f)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "CINEMA • OTT • COLLECTIONS",
                color = Color(0xFFFFC847),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.6.sp,
                modifier = Modifier.alpha(titleAlpha.value * 0.9f)
            )
        }
    }
}
