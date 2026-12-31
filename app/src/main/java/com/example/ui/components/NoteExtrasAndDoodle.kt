package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

enum class NotePaperStyle(val id: String, val label: String) {
    PLAIN("plain", "Plain"),
    LINED("lined", "Lined"),
    GRID("grid", "Grid"),
    DOTS("dots", "Dots");

    companion object {
        fun fromId(id: String?): NotePaperStyle =
            entries.firstOrNull { it.id == id } ?: PLAIN
    }
}

data class NoteExtras(
    val paperStyle: String = NotePaperStyle.PLAIN.id,
    val textAlign: String = "start", // start | center | end
    val fontSizeSp: Float = 16f,
    val isBold: Boolean = false,
    val isItalic: Boolean = false,
    val isUnderline: Boolean = false,
    val isStrike: Boolean = false,
    val imagePaths: List<String> = emptyList()
)

object NoteExtrasStore {
    private const val PREFS_NAME = "screenlist_note_extras"
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(NoteExtras::class.java)

    fun load(context: Context, noteId: String): NoteExtras {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(noteId, null) ?: return NoteExtras()
        return runCatching { adapter.fromJson(raw) ?: NoteExtras() }.getOrDefault(NoteExtras())
    }

    fun save(context: Context, noteId: String, extras: NoteExtras) {
        val json = runCatching { adapter.toJson(extras) }.getOrNull() ?: return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(noteId, json).apply()
    }

    fun saveBitmapAttachment(context: Context, bitmap: Bitmap): String? {
        return runCatching {
            val dir = File(context.filesDir, "note_media").apply { mkdirs() }
            val file = File(dir, "doodle_${UUID.randomUUID().toString().take(8)}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            file.absolutePath
        }.getOrNull()
    }

    fun copyImageUri(context: Context, uri: Uri): String? {
        return runCatching {
            val dir = File(context.filesDir, "note_media").apply { mkdirs() }
            val file = File(dir, "img_${UUID.randomUUID().toString().take(8)}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output -> input.copyTo(output) }
            } ?: return null
            file.absolutePath
        }.getOrNull()
    }
}

/**
 * Draws subtle notebook lines, grid, or bullet-journal dots (Samsung / MIUI / Vivo Notes style).
 */
@Composable
fun NotePaperBackdrop(
    paperStyle: NotePaperStyle,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    if (paperStyle == NotePaperStyle.PLAIN) return
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (paperStyle) {
            NotePaperStyle.LINED -> {
                val step = 28.dp.toPx()
                var y = step * 2.5f
                while (y < h) {
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    y += step
                }
            }
            NotePaperStyle.GRID -> {
                val step = 24.dp.toPx()
                var x = step
                while (x < w) {
                    drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = 0.8f)
                    x += step
                }
                var y = step
                while (y < h) {
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = 0.8f)
                    y += step
                }
            }
            NotePaperStyle.DOTS -> {
                val step = 22.dp.toPx()
                var y = step
                while (y < h) {
                    var x = step
                    while (x < w) {
                        drawCircle(lineColor.copy(alpha = lineColor.alpha * 1.6f), radius = 1.6.dp.toPx(), center = Offset(x, y))
                        x += step
                    }
                    y += step
                }
            }
            NotePaperStyle.PLAIN -> Unit
        }
    }
}

private data class DoodleStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float,
    val isHighlighter: Boolean = false
)

/**
 * Interactive Sketch & Doodle Pad inspired by Samsung Notes / MIUI Notes / Vivo iQOO Notes.
 * Supports multi-color pen, translucent highlighter, eraser, brush width slider, undo, clear, and PNG save.
 */
@Composable
fun NoteDoodleDialog(
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSaveBitmap: (Bitmap) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val canvasBg = if (isDark) Color(0xFF141418) else Color(0xFFFFFDF8)
    val palette = remember(isDark) {
        listOf(
            if (isDark) Color.White else Color(0xFF1A1A1A),
            Color(0xFFF5B400),
            Color(0xFFEF4444),
            Color(0xFF38BDF8),
            Color(0xFF10B981),
            Color(0xFFA855F7),
            Color(0xFFFB7185)
        )
    }

    var selectedColor by remember { mutableStateOf(palette.first()) }
    var brushSize by remember { mutableFloatStateOf(7f) }
    var isHighlighter by remember { mutableStateOf(false) }
    var isEraser by remember { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize(900, 700)) }

    val strokes = remember { mutableStateListOf<DoodleStroke>() }
    val currentPoints = remember { mutableStateListOf<Offset>() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = colors.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Brush, contentDescription = null, tint = colors.primary)
                        Text("Sketch & Doodle", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Row {
                        IconButton(
                            enabled = strokes.isNotEmpty(),
                            onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo stroke")
                        }
                        IconButton(
                            enabled = strokes.isNotEmpty(),
                            onClick = { strokes.clear() }
                        ) {
                            Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear sketch")
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close sketch pad")
                        }
                    }
                }

                // Drawing Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(canvasBg)
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(selectedColor, brushSize, isHighlighter, isEraser) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentPoints.clear()
                                    currentPoints.add(offset)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentPoints.add(change.position)
                                },
                                onDragEnd = {
                                    if (currentPoints.size >= 2) {
                                        val drawCol = if (isEraser) canvasBg else selectedColor
                                        val strokeW = if (isHighlighter) brushSize * 2.4f else if (isEraser) brushSize * 2.8f else brushSize
                                        strokes.add(
                                            DoodleStroke(
                                                points = currentPoints.toList(),
                                                color = drawCol,
                                                widthPx = strokeW,
                                                isHighlighter = isHighlighter && !isEraser
                                            )
                                        )
                                    }
                                    currentPoints.clear()
                                }
                            )
                        }
                        .testTag("note_doodle_canvas")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        fun drawOne(s: DoodleStroke) {
                            if (s.points.size < 2) return
                            val path = Path().apply {
                                moveTo(s.points.first().x, s.points.first().y)
                                for (i in 1 until s.points.size) {
                                    lineTo(s.points[i].x, s.points[i].y)
                                }
                            }
                            drawPath(
                                path = path,
                                color = if (s.isHighlighter) s.color.copy(alpha = 0.35f) else s.color,
                                style = Stroke(width = s.widthPx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                            )
                        }
                        strokes.forEach(::drawOne)
                        if (currentPoints.size >= 2) {
                            val activeCol = if (isEraser) canvasBg else selectedColor
                            val activeW = if (isHighlighter) brushSize * 2.4f else if (isEraser) brushSize * 2.8f else brushSize
                            drawOne(DoodleStroke(currentPoints, activeCol, activeW, isHighlighter && !isEraser))
                        }
                    }
                    if (strokes.isEmpty() && currentPoints.isEmpty()) {
                        Text(
                            text = "Draw here with your finger…",
                            color = colors.onSurfaceVariant.copy(alpha = 0.45f),
                            fontSize = 14.sp,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                // Tool Mode Chips: Pen | Highlighter | Eraser
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !isHighlighter && !isEraser,
                        onClick = { isHighlighter = false; isEraser = false },
                        label = { Text("Pen") }
                    )
                    FilterChip(
                        selected = isHighlighter,
                        onClick = { isHighlighter = true; isEraser = false },
                        label = { Text("Highlighter") }
                    )
                    FilterChip(
                        selected = isEraser,
                        onClick = { isEraser = true; isHighlighter = false },
                        label = { Text("Eraser") }
                    )
                }

                // Color Swatches
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    palette.forEach { col ->
                        val active = col == selectedColor && !isEraser
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(col)
                                .border(if (active) 3.dp else 1.dp, if (active) colors.primary else colors.outlineVariant, CircleShape)
                                .clickable { selectedColor = col; isEraser = false },
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = if (col == Color.White) Color.Black else Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }

                // Brush Size Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Size", color = colors.onSurfaceVariant, fontSize = 12.sp)
                    Slider(
                        value = brushSize,
                        onValueChange = { brushSize = it },
                        valueRange = 3f..18f,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    enabled = strokes.isNotEmpty(),
                    onClick = {
                        val w = canvasSize.width.coerceAtLeast(320)
                        val h = canvasSize.height.coerceAtLeast(240)
                        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                        val canvas = android.graphics.Canvas(bmp)
                        canvas.drawColor(canvasBg.toArgb())
                        strokes.forEach { s ->
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                                color = if (s.isHighlighter) {
                                    android.graphics.Color.argb(95, (s.color.red * 255).toInt(), (s.color.green * 255).toInt(), (s.color.blue * 255).toInt())
                                } else {
                                    s.color.toArgb()
                                }
                                style = Paint.Style.STROKE
                                strokeWidth = s.widthPx
                                strokeCap = Paint.Cap.ROUND
                                strokeJoin = Paint.Join.ROUND
                            }
                            val p = android.graphics.Path().apply {
                                moveTo(s.points.first().x, s.points.first().y)
                                for (i in 1 until s.points.size) {
                                    lineTo(s.points[i].x, s.points[i].y)
                                }
                            }
                            canvas.drawPath(p, paint)
                        }
                        onSaveBitmap(bmp)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("save_doodle_button")
                ) {
                    Text("Insert Sketch into Note")
                }
            }
        }
    }
}
