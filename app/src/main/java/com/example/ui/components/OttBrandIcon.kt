package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.tmdb.OttPlatformSpec
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure OTT app icon tile (icon ONLY — zero visible text labels around it).
 * Displays the official TMDB watch-provider logo via AsyncImage when available,
 * backed by a crisp bespoke brand emblem so it always looks like a real app icon.
 */
@Composable
fun OttBrandIcon(
    platform: OttPlatformSpec,
    logoUrl: String? = null,
    size: Dp = 58.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape((size.value * 0.27f).dp)
    val accent = Color(platform.accentHex)
    val clickableMod = if (onClick != null) {
        modifier
            .size(size)
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
            .size(size)
            .clip(shape)
    }

    Surface(
        shape = shape,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f)),
        color = Color(0xFF0E0E14),
        modifier = clickableMod
            .semantics { contentDescription = platform.name }
            .testTag("ott_card_${platform.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            // Bespoke vector/monogram app icon rendered instantly (and offline fallback)
            OttFallbackEmblem(platform = platform, size = size)

            // Official real TMDB watch provider app icon layered cleanly on top when loaded
            if (!logoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = platform.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun OttFallbackEmblem(platform: OttPlatformSpec, size: Dp) {
    when (platform.id) {
        "netflix" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF09090B)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val left = w * 0.30f
                    val right = w * 0.70f
                    val top = h * 0.20f
                    val bottom = h * 0.80f
                    val sw = w * 0.115f
                    drawRect(Color(0xFFB1060F), Offset(left, top), Size(sw, bottom - top))
                    drawRect(Color(0xFFB1060F), Offset(right - sw, top), Size(sw, bottom - top))
                    val diag = Path().apply {
                        moveTo(left, top)
                        lineTo(left + sw, top)
                        lineTo(right, bottom)
                        lineTo(right - sw, bottom)
                        close()
                    }
                    drawPath(diag, Color(0xFFE50914))
                }
            }
        }
        "jiohotstar" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF0A1D6E), Color(0xFF0072FF), Color(0xFFDE1D6E)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = this.size.width * 0.5f
                    val cy = this.size.height * 0.5f
                    val r = this.size.minDimension * 0.31f
                    val star = Path()
                    for (i in 0 until 12) {
                        val a = (i * 30f - 90f) * PI.toFloat() / 180f
                        val rad = if (i % 2 == 0) r else r * 0.30f
                        val px = cx + cos(a) * rad
                        val py = cy + sin(a) * rad
                        if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                    }
                    star.close()
                    drawPath(star, Color.White)
                }
            }
        }
        "prime" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF00A8E1), Color(0xFF0064A6)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    // Iconic smiling arrow arc
                    val smile = Path().apply {
                        moveTo(w * 0.24f, h * 0.62f)
                        quadraticTo(w * 0.50f, h * 0.80f, w * 0.76f, h * 0.60f)
                    }
                    drawPath(smile, Color.White, style = Stroke(width = w * 0.08f, cap = StrokeCap.Round))
                    drawCircle(Color.White, radius = w * 0.05f, center = Offset(w * 0.76f, h * 0.60f))
                }
                Text(
                    text = "prime",
                    color = Color.White,
                    fontSize = (size.value * 0.22f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp
                )
            }
        }
        "apple" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF2B2B30), Color(0xFF0D0D10)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "tv+",
                    color = Color.White,
                    fontSize = (size.value * 0.30f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.8).sp
                )
            }
        }
        "sunnxt" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(listOf(Color(0xFFFFD54F), Color(0xFFFF6D00), Color(0xFFD50000)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = this.size.width * 0.5f
                    val cy = this.size.height * 0.5f
                    val r = this.size.minDimension * 0.20f
                    drawCircle(Color.White, radius = r, center = Offset(cx, cy))
                    for (i in 0 until 8) {
                        val a = (i * 45f) * PI.toFloat() / 180f
                        drawLine(
                            Color.White,
                            Offset(cx + cos(a) * r * 1.35f, cy + sin(a) * r * 1.35f),
                            Offset(cx + cos(a) * r * 1.95f, cy + sin(a) * r * 1.95f),
                            strokeWidth = this.size.width * 0.055f,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }
        }
        "zee5" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF1D0433), Color(0xFF6A1B9A), Color(0xFF2DE2E6)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.85f),
                        radius = this.size.minDimension * 0.36f,
                        style = Stroke(width = this.size.width * 0.055f)
                    )
                }
                Text(
                    text = "Z5",
                    color = Color.White,
                    fontSize = (size.value * 0.30f).sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        "sonyliv" -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF120C29), Color(0xFF5B21B6), Color(0xFFFFB300)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "LIV",
                    color = Color.White,
                    fontSize = (size.value * 0.28f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp
                )
            }
        }
        else -> {
            // aha & any future OTT
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(listOf(Color(platform.accentHex), Color(platform.secondaryHex)))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = platform.shortName,
                    color = Color.White,
                    fontSize = (size.value * 0.28f).sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
