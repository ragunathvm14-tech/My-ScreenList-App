package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.roundToInt

private enum class DragTarget {
    NONE, MOVE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
}

/**
 * Interactive manual movie-name cutout dialog:
 * Loads the movie's actual poster image and lets the user drag & resize a crop frame
 * directly over the title text on the poster, then cuts & saves that exact title image
 * as a die-cut sticker!
 */
@Composable
fun PosterNameCutoutDialog(
    movieTitle: String,
    posterUrl: String?,
    onDismiss: () -> Unit,
    onSaveCroppedBitmap: (Bitmap) -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme

    var sourceBitmap by remember(posterUrl) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(posterUrl) { mutableStateOf(true) }
    var loadError by remember(posterUrl) { mutableStateOf<String?>(null) }

    // Normalized crop box [0f..1f] relative to the poster bitmap
    var cropLeft by remember(posterUrl) { mutableFloatStateOf(0.08f) }
    var cropTop by remember(posterUrl) { mutableFloatStateOf(0.66f) }
    var cropRight by remember(posterUrl) { mutableFloatStateOf(0.92f) }
    var cropBottom by remember(posterUrl) { mutableFloatStateOf(0.88f) }

    LaunchedEffect(posterUrl) {
        if (posterUrl.isNullOrBlank()) {
            isLoading = false
            loadError = "No poster image available to cut."
            return@LaunchedEffect
        }
        isLoading = true
        loadError = null
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val loader = ImageLoader(context)
                val req = ImageRequest.Builder(context)
                    .data(posterUrl)
                    .allowHardware(false)
                    .size(720, 1080)
                    .build()
                val res = loader.execute(req)
                ((res as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
            }.getOrNull()
        }
        if (loaded != null && loaded.width > 8 && loaded.height > 8) {
            sourceBitmap = loaded
        } else {
            loadError = "Could not load poster image."
        }
        isLoading = false
    }

    val previewBitmap by remember(sourceBitmap, cropLeft, cropTop, cropRight, cropBottom) {
        derivedStateOf {
            val bmp = sourceBitmap ?: return@derivedStateOf null
            val x = (cropLeft * bmp.width).roundToInt().coerceIn(0, bmp.width - 2)
            val y = (cropTop * bmp.height).roundToInt().coerceIn(0, bmp.height - 2)
            val r = (cropRight * bmp.width).roundToInt().coerceIn(x + 2, bmp.width)
            val b = (cropBottom * bmp.height).roundToInt().coerceIn(y + 2, bmp.height)
            runCatching { Bitmap.createBitmap(bmp, x, y, r - x, b - y) }.getOrNull()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCut,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Cut Name from Poster",
                                color = colors.onSurface,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = movieTitle,
                                color = colors.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = colors.onSurfaceVariant)
                    }
                }

                // Quick snap presets for common poster title spots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                ) {
                    FilterChip(
                        selected = cropTop < 0.2f && cropBottom < 0.35f,
                        onClick = {
                            cropLeft = 0.08f; cropRight = 0.92f
                            cropTop = 0.05f; cropBottom = 0.26f
                        },
                        label = { Text("Top", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = cropTop in 0.32f..0.46f,
                        onClick = {
                            cropLeft = 0.08f; cropRight = 0.92f
                            cropTop = 0.38f; cropBottom = 0.60f
                        },
                        label = { Text("Center", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = cropTop > 0.55f,
                        onClick = {
                            cropLeft = 0.08f; cropRight = 0.92f
                            cropTop = 0.66f; cropBottom = 0.88f
                        },
                        label = { Text("Bottom", fontSize = 12.sp) }
                    )
                }

                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = colors.primary)
                        }
                    }
                    loadError != null || sourceBitmap == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = loadError ?: "Poster unavailable",
                                color = colors.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    else -> {
                        val bmp = sourceBitmap!!
                        val ratio = (bmp.width.toFloat() / bmp.height.toFloat()).coerceIn(0.55f, 1.0f)

                        Text(
                            text = "Drag box or corners over the movie title",
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )

                        BoxWithConstraints(
                            modifier = Modifier
                                .heightIn(max = 310.dp)
                                .aspectRatio(ratio)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black)
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = movieTitle,
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )

                            val accent = colors.primary
                            var activeTarget by remember { mutableStateOf(DragTarget.NONE) }

                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                val lx = cropLeft * w
                                                val ty = cropTop * h
                                                val rx = cropRight * w
                                                val by = cropBottom * h
                                                val handleR = 46f
                                                activeTarget = when {
                                                    hypot(start.x - lx, start.y - ty) <= handleR -> DragTarget.TOP_LEFT
                                                    hypot(start.x - rx, start.y - ty) <= handleR -> DragTarget.TOP_RIGHT
                                                    hypot(start.x - lx, start.y - by) <= handleR -> DragTarget.BOTTOM_LEFT
                                                    hypot(start.x - rx, start.y - by) <= handleR -> DragTarget.BOTTOM_RIGHT
                                                    start.x in lx..rx && start.y in ty..by -> DragTarget.MOVE
                                                    else -> DragTarget.MOVE
                                                }
                                            },
                                            onDragEnd = { activeTarget = DragTarget.NONE },
                                            onDragCancel = { activeTarget = DragTarget.NONE },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                val w = size.width.toFloat().coerceAtLeast(1f)
                                                val h = size.height.toFloat().coerceAtLeast(1f)
                                                val dx = dragAmount.x / w
                                                val dy = dragAmount.y / h
                                                val minW = 0.14f
                                                val minH = 0.08f
                                                when (activeTarget) {
                                                    DragTarget.MOVE -> {
                                                        val boxW = cropRight - cropLeft
                                                        val boxH = cropBottom - cropTop
                                                        val newL = (cropLeft + dx).coerceIn(0f, 1f - boxW)
                                                        val newT = (cropTop + dy).coerceIn(0f, 1f - boxH)
                                                        cropLeft = newL
                                                        cropRight = newL + boxW
                                                        cropTop = newT
                                                        cropBottom = newT + boxH
                                                    }
                                                    DragTarget.TOP_LEFT -> {
                                                        cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minW)
                                                        cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minH)
                                                    }
                                                    DragTarget.TOP_RIGHT -> {
                                                        cropRight = (cropRight + dx).coerceIn(cropLeft + minW, 1f)
                                                        cropTop = (cropTop + dy).coerceIn(0f, cropBottom - minH)
                                                    }
                                                    DragTarget.BOTTOM_LEFT -> {
                                                        cropLeft = (cropLeft + dx).coerceIn(0f, cropRight - minW)
                                                        cropBottom = (cropBottom + dy).coerceIn(cropTop + minH, 1f)
                                                    }
                                                    DragTarget.BOTTOM_RIGHT -> {
                                                        cropRight = (cropRight + dx).coerceIn(cropLeft + minW, 1f)
                                                        cropBottom = (cropBottom + dy).coerceIn(cropTop + minH, 1f)
                                                    }
                                                    DragTarget.NONE -> Unit
                                                }
                                            }
                                        )
                                    }
                            ) {
                                val lx = cropLeft * size.width
                                val ty = cropTop * size.height
                                val rx = cropRight * size.width
                                val by = cropBottom * size.height
                                val scrim = Color.Black.copy(alpha = 0.56f)

                                // Dim outside cutout rectangle
                                drawRect(scrim, Offset(0f, 0f), Size(size.width, ty))
                                drawRect(scrim, Offset(0f, by), Size(size.width, size.height - by))
                                drawRect(scrim, Offset(0f, ty), Size(lx, by - ty))
                                drawRect(scrim, Offset(rx, ty), Size(size.width - rx, by - ty))

                                // Glowing cutout frame
                                drawRect(
                                    color = Color.White,
                                    topLeft = Offset(lx, ty),
                                    size = Size(rx - lx, by - ty),
                                    style = Stroke(width = 3.5f)
                                )
                                drawRect(
                                    color = accent,
                                    topLeft = Offset(lx - 2f, ty - 2f),
                                    size = Size((rx - lx) + 4f, (by - ty) + 4f),
                                    style = Stroke(width = 2f)
                                )

                                // Corner handles
                                val handleR = 11f
                                listOf(
                                    Offset(lx, ty),
                                    Offset(rx, ty),
                                    Offset(lx, by),
                                    Offset(rx, by)
                                ).forEach { corner ->
                                    drawCircle(color = accent, radius = handleR, center = corner)
                                    drawCircle(color = Color.White, radius = handleR - 3f, center = corner)
                                }
                            }
                        }

                        // Live die-cut sticker preview
                        previewBitmap?.let { cut ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Sticker Preview",
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall
                                )
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White,
                                    shadowElevation = 4.dp
                                ) {
                                    Image(
                                        bitmap = cut.asImageBitmap(),
                                        contentDescription = "Cutout preview",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .padding(3.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .heightIn(min = 34.dp, max = 58.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            previewBitmap?.let { onSaveCroppedBitmap(it) }
                        },
                        enabled = previewBitmap != null,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("save_poster_cutout_button")
                    ) {
                        Icon(Icons.Filled.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Cut & Save")
                    }
                }
            }
        }
    }
}
