package com.example.ui.screens

import android.app.Activity
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatAlignLeft
import androidx.compose.material.icons.automirrored.filled.FormatAlignRight
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.FormatAlignCenter
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.data.MovieNoteEntity
import com.example.data.MovieStickerAttachment
import com.example.data.NoteChecklistItem
import com.example.data.NoteCodec
import com.example.data.NoteColorTheme
import com.example.data.NotePresets
import com.example.data.StickerStyle
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.ui.window.DialogProperties
import com.example.data.tmdb.MediaItem
import com.example.data.tmdb.TmdbMediaType
import com.example.ui.AppUiState
import com.example.ui.components.DirectTextureVideoPlayer
import com.example.ui.components.MovieStickerListRow
import com.example.ui.components.NoteDoodleDialog
import com.example.ui.components.NoteExtras
import com.example.ui.components.NoteExtrasStore
import com.example.ui.components.NotePaperBackdrop
import com.example.ui.components.NotePaperStyle
import com.example.ui.components.PosterNameCutoutDialog
import com.example.ui.theme.LocalScreenlistDarkTheme
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private data class NoteSnapshot(
    val title: String,
    val content: String
)

/**
 * Minimalist MIUI-style Note Editor:
 * - Clean top bar: Back | Undo | Redo | Pin | Color | More (Vault Hide, Archive, Share, Delete)
 * - Borderless large "Title" & single subtle line "31 December  8:17 PM  |  N characters"
 * - Seamless "Start writing" canvas with borderless inline movie stickers + animated dates
 * - Slim non-clipped bottom bar: Checklist | + Sticker | A+ | A- | B | I | U | Save ✓
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    initialNote: MovieNoteEntity,
    state: AppUiState,
    noteMovieSearchResults: List<MediaItem> = emptyList(),
    isSearchingNoteMovies: Boolean = false,
    noteMovieSearchError: String? = null,
    onSearchMoviesForNote: (String) -> Unit = {},
    onClearNoteMovieSearch: () -> Unit = {},
    onSave: (MovieNoteEntity) -> Unit,
    onClose: () -> Unit,
    onDelete: (String) -> Unit,
    onDuplicate: (MovieNoteEntity) -> Unit,
    onOpenMovieDetail: (MediaItem) -> Unit,
    onSaveStickerCrop: (mediaKey: String, bitmap: Bitmap, onSaved: (String) -> Unit) -> Unit = { _, _, _ -> },
    onResolveStickerMedia: suspend (MovieStickerAttachment) -> MovieStickerAttachment = { it },
    onRequireVaultSetup: (onReady: () -> Unit) -> Unit = { it() },
    onNotify: (String) -> Unit,
    openStickerPickerOnStart: Boolean = false
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val isDark = LocalScreenlistDarkTheme.current

    var title by remember(initialNote.id) { mutableStateOf(initialNote.title) }
    var content by remember(initialNote.id) { mutableStateOf(initialNote.content) }
    var colorKey by remember(initialNote.id) { mutableStateOf(initialNote.colorKey) }
    var tag by remember(initialNote.id) { mutableStateOf(initialNote.tag) }
    var isPinned by remember(initialNote.id) { mutableStateOf(initialNote.isPinned) }
    var isArchived by remember(initialNote.id) { mutableStateOf(initialNote.isArchived) }
    var isHidden by remember(initialNote.id) { mutableStateOf(initialNote.isHidden) }
    var checklist by remember(initialNote.id) { mutableStateOf(NoteCodec.parseChecklist(initialNote.checklistJson)) }
    var stickers by remember(initialNote.id) { mutableStateOf(NoteCodec.parseStickers(initialNote.stickersJson)) }

    // Undo / Redo stacks
    val undoStack = remember(initialNote.id) { mutableStateListOf<NoteSnapshot>() }
    val redoStack = remember(initialNote.id) { mutableStateListOf<NoteSnapshot>() }

    // Persistent Samsung/MIUI/Vivo extras: paper style, alignment, font size, styles, image/doodle attachments
    val savedExtras = remember(initialNote.id) { NoteExtrasStore.load(context, initialNote.id) }
    var paperStyleId by remember(initialNote.id) { mutableStateOf(savedExtras.paperStyle) }
    var textAlignId by remember(initialNote.id) { mutableStateOf(savedExtras.textAlign) }
    var bodyFontSize by remember(initialNote.id) { mutableFloatStateOf(savedExtras.fontSizeSp) }
    var isBold by remember(initialNote.id) { mutableStateOf(savedExtras.isBold) }
    var isItalic by remember(initialNote.id) { mutableStateOf(savedExtras.isItalic) }
    var isUnderline by remember(initialNote.id) { mutableStateOf(savedExtras.isUnderline) }
    var isStrike by remember(initialNote.id) { mutableStateOf(savedExtras.isStrike) }
    var imagePaths by remember(initialNote.id) { mutableStateOf(savedExtras.imagePaths) }

    var showStickerPicker by remember { mutableStateOf(openStickerPickerOnStart) }
    var showDoodleDialog by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var isReadOnly by remember { mutableStateOf(false) }
    var showTemplatesDialog by remember { mutableStateOf(false) }
    var previewImagePath by remember { mutableStateOf<String?>(null) }
    var actionTargetSticker by remember { mutableStateOf<MovieStickerAttachment?>(null) }
    var activeTrailerSticker by remember { mutableStateOf<MovieStickerAttachment?>(null) }
    var cutoutTargetSticker by remember { mutableStateOf<MovieStickerAttachment?>(null) }
    val openStickerDetail: (MovieStickerAttachment) -> Unit = { st ->
        val saved = state.savedTitlesMap[st.mediaKey]?.toMediaItem()
        val itemToOpen = saved ?: if (st.tmdbId > 0) {
            MediaItem(
                tmdbId = st.tmdbId,
                mediaType = if (st.mediaType == "tv") TmdbMediaType.TV else TmdbMediaType.MOVIE,
                title = st.title,
                posterPath = st.posterUrl
            )
        } else null
        if (itemToOpen != null) {
            onOpenMovieDetail(itemToOpen)
        } else {
            onNotify("Open Explore to search full details for ${st.title}")
        }
    }
    var showColorsRow by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var newCheckText by remember { mutableStateOf("") }
    var showAddCheckRow by remember { mutableStateOf(checklist.isNotEmpty()) }

    val colorTheme = NoteColorTheme.fromId(colorKey)
    val sheetBg = if (colorKey == NoteColorTheme.DEFAULT.id) {
        if (isDark) Color(0xFF000000) else Color(0xFFFFFFFF)
    } else {
        if (isDark) colorTheme.darkBg else colorTheme.lightBg
    }

    val charCount = content.length
    val wordCount = remember(content) {
        content.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val readMinutes = remember(wordCount) {
        if (wordCount == 0) 0 else ((wordCount + 179) / 180).coerceAtLeast(1)
    }
    val findMatchCount = remember(content, findQuery) {
        val q = findQuery.trim()
        if (q.isEmpty()) 0
        else Regex(Regex.escape(q), RegexOption.IGNORE_CASE).findAll(content).count()
    }
    var noteDateMillis by remember(initialNote.id) { mutableLongStateOf(initialNote.updatedAtMillis) }
    var userEditedDate by remember(initialNote.id) { mutableStateOf(false) }
    val formattedTimestamp = remember(noteDateMillis) {
        SimpleDateFormat("d MMMM yyyy  h:mm a", Locale.getDefault()).format(Date(noteDateMillis))
    }
    val openEditNoteDatePicker: () -> Unit = {
        val cal = Calendar.getInstance().apply { timeInMillis = noteDateMillis }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    timeInMillis = noteDateMillis
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                }
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        picked.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        picked.set(Calendar.MINUTE, minute)
                        noteDateMillis = picked.timeInMillis
                        userEditedDate = true
                        onNotify("Saved date updated")
                    },
                    picked.get(Calendar.HOUR_OF_DAY),
                    picked.get(Calendar.MINUTE),
                    false
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val pushUndo: () -> Unit = {
        val snap = NoteSnapshot(title, content)
        if (undoStack.lastOrNull() != snap) {
            undoStack.add(snap)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
    }

    val appendSnippet: (String) -> Unit = { snippet ->
        pushUndo()
        content = if (content.isBlank() || content.endsWith("\n")) content + snippet else "$content\n$snippet"
    }

    // Zero-permission Photo Picker (Samsung / OPPO / Vivo / Realme Notes)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = NoteExtrasStore.copyImageUri(context, uri)
            if (savedPath != null) {
                imagePaths = imagePaths + savedPath
                onNotify("Photo attached")
            } else {
                onNotify("Could not attach photo")
            }
        }
    }

    // Built-in Android Voice-to-Text Dictation (Samsung / MIUI / iQOO Notes)
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                pushUndo()
                content = if (content.isBlank()) spoken else "$content $spoken"
                onNotify("Voice note added")
            }
        }
    }

    val launchVoice: () -> Unit = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your note…")
        }
        runCatching { voiceLauncher.launch(intent) }
            .onFailure { onNotify("Voice dictation unavailable on this device") }
    }

    val buildEntity: () -> MovieNoteEntity = {
        initialNote.copy(
            title = title.trim(),
            content = content,
            colorKey = colorKey,
            tag = tag.trim().ifBlank { "Personal" },
            isPinned = isPinned,
            isArchived = isArchived,
            isHidden = isHidden,
            checklistJson = NoteCodec.encodeChecklist(checklist),
            stickersJson = NoteCodec.encodeStickers(stickers),
            createdAtMillis = if (userEditedDate) noteDateMillis else initialNote.createdAtMillis,
            updatedAtMillis = if (userEditedDate) noteDateMillis else System.currentTimeMillis()
        )
    }

    val persistExtras: () -> Unit = {
        NoteExtrasStore.save(
            context,
            initialNote.id,
            NoteExtras(
                paperStyle = paperStyleId,
                textAlign = textAlignId,
                fontSizeSp = bodyFontSize,
                isBold = isBold,
                isItalic = isItalic,
                isUnderline = isUnderline,
                isStrike = isStrike,
                imagePaths = imagePaths
            )
        )
    }

    val attemptedHydrationKeys = remember(initialNote.id) { mutableSetOf<String>() }
    val stickerKeysToCheck = stickers.map {
        "${it.mediaKey}:${!it.trailerDirectUrl.isNullOrBlank()}:${!it.trailerYoutubeKey.isNullOrBlank()}:${!it.logoUrl.isNullOrBlank()}"
    }
    LaunchedEffect(initialNote.id, stickerKeysToCheck) {
        val pending = stickers.filter { s ->
            s.mediaKey !in attemptedHydrationKeys
        }
        if (pending.isEmpty()) return@LaunchedEffect
        pending.forEach { attemptedHydrationKeys.add(it.mediaKey) }
        val resolvedByKey = mutableMapOf<String, MovieStickerAttachment>()
        for (item in pending) {
            val resolved = runCatching { onResolveStickerMedia(item) }.getOrDefault(item)
            if (resolved != item) {
                resolvedByKey[item.mediaKey] = resolved
            }
        }
        if (resolvedByKey.isNotEmpty()) {
            val updatedList = stickers.map { resolvedByKey[it.mediaKey] ?: it }
            stickers = updatedList
            onSave(
                initialNote.copy(
                    title = title.trim(),
                    content = content,
                    colorKey = colorKey,
                    tag = tag.trim().ifBlank { "Personal" },
                    isPinned = isPinned,
                    isArchived = isArchived,
                    isHidden = isHidden,
                    checklistJson = NoteCodec.encodeChecklist(checklist),
                    stickersJson = NoteCodec.encodeStickers(updatedList),
                    createdAtMillis = if (userEditedDate) noteDateMillis else initialNote.createdAtMillis,
                    updatedAtMillis = if (userEditedDate) noteDateMillis else initialNote.updatedAtMillis
                )
            )
        }
    }

    val saveAndClose: () -> Unit = {
        val hasAnything = title.isNotBlank() || content.isNotBlank() || checklist.isNotEmpty() || stickers.isNotEmpty() || imagePaths.isNotEmpty()
        if (hasAnything) {
            persistExtras()
            onSave(buildEntity())
        }
        onClose()
    }

    BackHandler(onBack = saveAndClose)

    val shareNote: () -> Unit = {
        val shareText = buildString {
            if (title.isNotBlank()) appendLine(title.trim())
            if (stickers.isNotEmpty()) {
                appendLine()
                stickers.forEach { s ->
                    val verb = if (s.isWatched) "Watched" else "Added"
                    appendLine("• ${s.title} — $verb ${NoteCodec.formatShortDate(s.addedDateMillis)}")
                }
            }
            if (content.isNotBlank()) {
                appendLine()
                appendLine(content.trim())
            }
            if (checklist.isNotEmpty()) {
                appendLine()
                checklist.forEach { item ->
                    appendLine("${if (item.checked) "[x]" else "[ ]"} ${item.text}")
                }
            }
        }.trim()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share Note")) }
            .onFailure { onNotify("Could not open share menu") }
    }

    val watchedCandidates = remember(state.watchedList) {
        state.watchedList.map { (item, entry) ->
            MovieStickerAttachment(
                mediaKey = item.key,
                tmdbId = item.tmdbId,
                mediaType = item.mediaType.wireValue,
                title = item.title,
                posterUrl = item.posterUrl,
                addedDateMillis = entry.watchDateMillis ?: entry.updatedAtMillis,
                style = StickerStyle.CUTOUT.id,
                tiltDeg = NoteCodec.deterministicTilt(item.key),
                isWatched = true
            )
        }
    }
    val allSavedCandidates = remember(state.watchedList, state.watchlist, state.savedMovies, state.savedSeries, state.collectionItems) {
        val byKey = linkedMapOf<String, MovieStickerAttachment>()
        watchedCandidates.forEach { byKey[it.mediaKey] = it }
        state.watchlist.forEach { (item, entry) ->
            byKey.putIfAbsent(
                item.key,
                MovieStickerAttachment(
                    mediaKey = item.key,
                    tmdbId = item.tmdbId,
                    mediaType = item.mediaType.wireValue,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    addedDateMillis = entry.updatedAtMillis,
                    style = StickerStyle.CUTOUT.id,
                    tiltDeg = NoteCodec.deterministicTilt(item.key),
                    isWatched = false
                )
            )
        }
        val colDates = state.collectionItems.associate { it.titleId to it.addedAtMillis }
        (state.savedMovies + state.savedSeries).forEach { item ->
            byKey.putIfAbsent(
                item.key,
                MovieStickerAttachment(
                    mediaKey = item.key,
                    tmdbId = item.tmdbId,
                    mediaType = item.mediaType.wireValue,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    addedDateMillis = colDates[item.key] ?: System.currentTimeMillis(),
                    style = StickerStyle.CUTOUT.id,
                    tiltDeg = NoteCodec.deterministicTilt(item.key),
                    isWatched = false
                )
            )
        }
        byKey.values.toList()
    }

    val fgColor = if (isDark) Color(0xFFEDEDED) else Color(0xFF1A1A1A)
    val mutedColor = if (isDark) Color(0xFF8A8A8A) else Color(0xFF707070)

    Surface(
        color = sheetBg,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Minimalist Top Bar: Back | Undo | Redo | Pin | Color | More
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = saveAndClose,
                    modifier = Modifier.testTag("note_editor_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Save and go back", tint = fgColor)
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(
                    enabled = undoStack.isNotEmpty(),
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(NoteSnapshot(title, content))
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            title = prev.title
                            content = prev.content
                        }
                    },
                    modifier = Modifier.testTag("note_undo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Undo",
                        tint = if (undoStack.isNotEmpty()) fgColor else mutedColor.copy(alpha = 0.4f)
                    )
                }
                IconButton(
                    enabled = redoStack.isNotEmpty(),
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(NoteSnapshot(title, content))
                            val next = redoStack.removeAt(redoStack.lastIndex)
                            title = next.title
                            content = next.content
                        }
                    },
                    modifier = Modifier.testTag("note_redo_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Redo",
                        tint = if (redoStack.isNotEmpty()) fgColor else mutedColor.copy(alpha = 0.4f)
                    )
                }
                IconButton(
                    onClick = { isPinned = !isPinned },
                    modifier = Modifier.testTag("note_pin_button")
                ) {
                    Icon(
                        imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isPinned) "Unpin note" else "Pin note",
                        tint = if (isPinned) colors.primary else mutedColor
                    )
                }
                IconButton(
                    onClick = { showColorsRow = !showColorsRow },
                    modifier = Modifier.testTag("note_color_toggle")
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (colorKey == NoteColorTheme.DEFAULT.id) mutedColor.copy(alpha = 0.45f) else colorTheme.swatch)
                            .border(1.5.dp, fgColor.copy(alpha = 0.4f), CircleShape)
                    )
                }
                Box {
                    IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.testTag("note_more_menu")) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = mutedColor)
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isReadOnly) "Switch to Edit Mode" else "Reading Mode (Lock Edit)") },
                            leadingIcon = { Icon(if (isReadOnly) Icons.Filled.Edit else Icons.Filled.MenuBook, contentDescription = null) },
                            onClick = { showMoreMenu = false; isReadOnly = !isReadOnly }
                        )
                        DropdownMenuItem(
                            text = { Text("Find in Note") },
                            leadingIcon = { Icon(Icons.Filled.FindInPage, contentDescription = null) },
                            onClick = { showMoreMenu = false; showFindBar = !showFindBar }
                        )
                        DropdownMenuItem(
                            text = { Text("Templates") },
                            leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                            onClick = { showMoreMenu = false; showTemplatesDialog = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Edit Saved Date") },
                            leadingIcon = { Icon(Icons.Filled.CalendarToday, contentDescription = null) },
                            onClick = { showMoreMenu = false; openEditNoteDatePicker() }
                        )
                        DropdownMenuItem(
                            text = { Text("Share Note") },
                            leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null) },
                            onClick = { showMoreMenu = false; shareNote() }
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate Note") },
                            leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                            onClick = { showMoreMenu = false; persistExtras(); onDuplicate(buildEntity()) }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isArchived) "Unarchive" else "Archive Note") },
                            leadingIcon = { Icon(if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                isArchived = !isArchived
                                onNotify(if (isArchived) "Moved to Archive" else "Restored from Archive")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isHidden) "Unhide Note" else "Hide Note (Password)") },
                            leadingIcon = { Icon(if (isHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                if (!isHidden) {
                                    onRequireVaultSetup {
                                        isHidden = true
                                        onNotify("Note hidden in Vault")
                                    }
                                } else {
                                    isHidden = false
                                    onNotify("Note unhidden")
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add All Watched Stickers") },
                            leadingIcon = { Icon(Icons.Filled.Movie, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                if (watchedCandidates.isEmpty()) {
                                    onNotify("Mark some movies as Watched first")
                                } else {
                                    val existing = stickers.map { it.mediaKey }.toSet()
                                    val fresh = watchedCandidates.filter { it.mediaKey !in existing }
                                    stickers = stickers + fresh
                                    onNotify("Added ${fresh.size} watched stickers")
                                }
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Note", color = colors.error) },
                            leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = colors.error) },
                            onClick = {
                                showMoreMenu = false
                                onDelete(initialNote.id)
                                onClose()
                            }
                        )
                    }
                }
            }

            // Expandable Note Color, Paper Style & Folder Panel (Samsung / OPPO / MIUI Notes)
            AnimatedVisibility(visible = showColorsRow) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NoteColorTheme.entries.forEach { preset ->
                            val selected = preset.id == colorKey
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(preset.swatch)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) fgColor else mutedColor.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    )
                                    .clickable { colorKey = preset.id }
                                    .semantics { contentDescription = "Note color ${preset.label}" },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NotePaperStyle.entries.forEach { ps ->
                            FilterChip(
                                selected = paperStyleId == ps.id,
                                onClick = { paperStyleId = ps.id },
                                label = { Text(ps.label, fontSize = 12.sp) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NotePresets.TAGS.forEach { folder ->
                            FilterChip(
                                selected = tag.equals(folder, ignoreCase = true),
                                onClick = { tag = folder },
                                label = { Text(folder, fontSize = 12.sp) }
                            )
                        }
                    }
                }
            }

            // Find-in-Note bar (Samsung / OPPO / iQOO Notes)
            AnimatedVisibility(visible = showFindBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = findQuery,
                        onValueChange = { findQuery = it },
                        placeholder = { Text("Find in note…") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (findQuery.isNotEmpty()) {
                                Text(
                                    text = "$findMatchCount",
                                    color = if (findMatchCount > 0) colors.primary else colors.error,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showFindBar = false; findQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close find bar", tint = fgColor)
                    }
                }
            }

            // Seamless Minimalist Canvas with optional Lined / Grid / Dotted paper backdrop
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                NotePaperBackdrop(
                    paperStyle = NotePaperStyle.fromId(paperStyleId),
                    lineColor = mutedColor.copy(alpha = if (isDark) 0.14f else 0.18f),
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Large Borderless Title
                    BasicTextField(
                        value = title,
                        readOnly = isReadOnly,
                        onValueChange = {
                            pushUndo()
                            title = it
                        },
                        textStyle = TextStyle(
                            color = fgColor,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        cursorBrush = SolidColor(Color(0xFFFFB300)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("note_title_input"),
                        decorationBox = { inner ->
                            Box {
                                if (title.isEmpty()) {
                                    Text(
                                        text = "Title",
                                        color = mutedColor.copy(alpha = 0.65f),
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                inner()
                            }
                        }
                    )

                    // Editable Saved Date/Time + Words + Characters + Reading Time
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { openEditNoteDatePicker() }
                            .padding(vertical = 4.dp, horizontal = 2.dp)
                            .testTag("note_edit_date_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = "Edit saved date",
                            tint = mutedColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = buildString {
                                append(formattedTimestamp)
                                append("  |  ")
                                append("$wordCount words • $charCount chars")
                                if (readMinutes > 0) append(" • ${readMinutes}m read")
                                if (isReadOnly) append(" • Read-Only")
                            },
                            color = mutedColor,
                            fontSize = 12.sp
                        )
                    }

                    // Attached Photos & Sketches strip (Samsung / OPPO / Vivo Notes)
                    if (imagePaths.isNotEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(imagePaths, key = { it }) { path ->
                                Box(
                                    modifier = Modifier
                                        .size(width = 112.dp, height = 84.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, mutedColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                                        .clickable { previewImagePath = path }
                                ) {
                                    AsyncImage(
                                        model = File(path),
                                        contentDescription = "Note attachment",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (!isReadOnly) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.65f))
                                                .clickable { imagePaths = imagePaths.filterNot { it == path } },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove image", tint = Color.White, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                // Borderless Inline Movie Stickers with Animated Movie-Matched Dates
                // (No heavy card box, no Cutout/Stamp/Tape/Badge chips — long press to Edit/Cut/Remove!)
                if (stickers.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        stickers.forEach { st ->
                            MovieStickerListRow(
                                sticker = st,
                                onClick = { activeTrailerSticker = st },
                                onPlayTrailer = { activeTrailerSticker = st },
                                onLongPress = { actionTargetSticker = st }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // Inline Checklist (only shown when user toggles Checklist or items exist)
                AnimatedVisibility(visible = showAddCheckRow || checklist.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        checklist.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.checked,
                                    onCheckedChange = { checked ->
                                        checklist = checklist.map { if (it.id == item.id) it.copy(checked = checked) else it }
                                    }
                                )
                                Text(
                                    text = item.text,
                                    color = if (item.checked) mutedColor else fgColor,
                                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                    fontSize = bodyFontSize.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { checklist = checklist.filterNot { it.id == item.id } }
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove task", tint = mutedColor, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BasicTextField(
                                value = newCheckText,
                                onValueChange = { newCheckText = it },
                                textStyle = TextStyle(color = fgColor, fontSize = 15.sp),
                                cursorBrush = SolidColor(Color(0xFFFFB300)),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 8.dp)
                                    .testTag("checklist_item_input"),
                                decorationBox = { inner ->
                                    Box {
                                        if (newCheckText.isEmpty()) {
                                            Text("New task…", color = mutedColor.copy(alpha = 0.6f), fontSize = 15.sp)
                                        }
                                        inner()
                                    }
                                }
                            )
                            TextButton(
                                onClick = {
                                    if (newCheckText.isNotBlank()) {
                                        checklist = checklist + NoteChecklistItem(text = newCheckText.trim())
                                        newCheckText = ""
                                    }
                                },
                                modifier = Modifier.testTag("add_checklist_item_button")
                            ) {
                                Text("Add", color = colors.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Seamless "Start writing" Body Input with Alignment + Strikethrough + Read-Only
                val activeDecoration = when {
                    isUnderline && isStrike -> TextDecoration.combine(listOf(TextDecoration.Underline, TextDecoration.LineThrough))
                    isUnderline -> TextDecoration.Underline
                    isStrike -> TextDecoration.LineThrough
                    else -> TextDecoration.None
                }
                val activeAlign = when (textAlignId) {
                    "center" -> TextAlign.Center
                    "end" -> TextAlign.End
                    else -> TextAlign.Start
                }
                BasicTextField(
                    value = content,
                    readOnly = isReadOnly,
                    onValueChange = {
                        pushUndo()
                        content = it
                    },
                    textStyle = TextStyle(
                        color = fgColor,
                        fontSize = bodyFontSize.sp,
                        lineHeight = (bodyFontSize * 1.48f).sp,
                        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
                        textDecoration = activeDecoration,
                        textAlign = activeAlign
                    ),
                    cursorBrush = SolidColor(Color(0xFFFFB300)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 280.dp)
                        .testTag("note_content_input"),
                    decorationBox = { inner ->
                        Box {
                            if (content.isEmpty()) {
                                Text(
                                    text = if (isReadOnly) "Empty note" else "Start writing",
                                    color = mutedColor.copy(alpha = 0.6f),
                                    fontSize = bodyFontSize.sp
                                )
                            }
                            inner()
                        }
                    }
                )
            }
            }

            // Full-featured Horizontally Scrollable Toolbar (MIUI + Samsung + Realme + Vivo + OPPO + iQOO)
            // with Save ✓ always pinned cleanly on the right edge!
            HorizontalDivider(color = mutedColor.copy(alpha = 0.18f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(sheetBg)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showAddCheckRow = !showAddCheckRow },
                        modifier = Modifier.testTag("toolbar_checklist_button")
                    ) {
                        Icon(
                            imageVector = if (checklist.isEmpty() && !showAddCheckRow) Icons.Filled.CheckBoxOutlineBlank else Icons.Filled.CheckBox,
                            contentDescription = "Checklist",
                            tint = if (showAddCheckRow || checklist.isNotEmpty()) colors.primary else fgColor
                        )
                    }
                    IconButton(
                        onClick = { showStickerPicker = true },
                        modifier = Modifier.testTag("open_sticker_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = "Search & add movie to note",
                            tint = if (stickers.isNotEmpty()) colors.primary else fgColor
                        )
                    }
                    IconButton(
                        onClick = { showDoodleDialog = true },
                        modifier = Modifier.testTag("toolbar_doodle_button")
                    ) {
                        Icon(Icons.Filled.Brush, contentDescription = "Sketch / Doodle", tint = fgColor)
                    }
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("toolbar_photo_button")
                    ) {
                        Icon(Icons.Filled.AddPhotoAlternate, contentDescription = "Attach photo", tint = fgColor)
                    }
                    IconButton(
                        onClick = launchVoice,
                        modifier = Modifier.testTag("toolbar_voice_button")
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = "Voice to text", tint = fgColor)
                    }
                    IconButton(onClick = { appendSnippet("• ") }) {
                        Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = "Bullet list", tint = fgColor)
                    }
                    IconButton(onClick = { appendSnippet("1. ") }) {
                        Icon(Icons.Filled.FormatListNumbered, contentDescription = "Numbered list", tint = fgColor)
                    }
                    IconButton(onClick = { appendSnippet("“ ”") }) {
                        Icon(Icons.Filled.FormatQuote, contentDescription = "Quote", tint = fgColor)
                    }
                    IconButton(onClick = { appendSnippet("────────────") }) {
                        Icon(Icons.Filled.HorizontalRule, contentDescription = "Divider", tint = fgColor)
                    }
                    IconButton(
                        onClick = {
                            val d = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
                            appendSnippet(d)
                        }
                    ) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = "Insert date", tint = fgColor)
                    }
                    IconButton(
                        onClick = { bodyFontSize = (bodyFontSize + 2f).coerceAtMost(26f) },
                        modifier = Modifier.testTag("toolbar_font_inc")
                    ) {
                        Text("A+", color = fgColor, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(
                        onClick = { bodyFontSize = (bodyFontSize - 2f).coerceAtLeast(12f) },
                        modifier = Modifier.testTag("toolbar_font_dec")
                    ) {
                        Text("A-", color = if (bodyFontSize > 12f) fgColor else mutedColor.copy(alpha = 0.4f), fontSize = 15.sp)
                    }
                    IconButton(
                        onClick = { isBold = !isBold },
                        modifier = Modifier.testTag("toolbar_bold")
                    ) {
                        Text("B", color = if (isBold) colors.primary else fgColor, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(
                        onClick = { isItalic = !isItalic },
                        modifier = Modifier.testTag("toolbar_italic")
                    ) {
                        Text("I", color = if (isItalic) colors.primary else fgColor, fontSize = 16.sp, fontStyle = FontStyle.Italic, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(
                        onClick = { isUnderline = !isUnderline },
                        modifier = Modifier.testTag("toolbar_underline")
                    ) {
                        Text("U", color = if (isUnderline) colors.primary else fgColor, fontSize = 16.sp, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.SemiBold)
                    }
                    IconButton(
                        onClick = { isStrike = !isStrike },
                        modifier = Modifier.testTag("toolbar_strike")
                    ) {
                        Icon(Icons.Filled.FormatStrikethrough, contentDescription = "Strikethrough", tint = if (isStrike) colors.primary else fgColor)
                    }
                    IconButton(
                        onClick = {
                            textAlignId = when (textAlignId) {
                                "start" -> "center"
                                "center" -> "end"
                                else -> "start"
                            }
                        },
                        modifier = Modifier.testTag("toolbar_align")
                    ) {
                        Icon(
                            imageVector = when (textAlignId) {
                                "center" -> Icons.Filled.FormatAlignCenter
                                "end" -> Icons.AutoMirrored.Filled.FormatAlignRight
                                else -> Icons.AutoMirrored.Filled.FormatAlignLeft
                            },
                            contentDescription = "Text alignment",
                            tint = if (textAlignId != "start") colors.primary else fgColor
                        )
                    }
                }
                IconButton(
                    onClick = saveAndClose,
                    modifier = Modifier.testTag("note_save_done_button")
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Save note", tint = colors.primary)
                }
            }
        }
    }

    // Direct Movie Search & Sticker Picker Bottom Sheet (lives strictly inside Notes!)
    if (showStickerPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var pickerQuery by remember { mutableStateOf("") }
        // 0 = Search Any Movie (no collection save!), 1 = Watched, 2 = All Saved
        var pickerTab by remember { mutableIntStateOf(0) }
        var selectedDateMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

        LaunchedEffect(pickerQuery, pickerTab) {
            if (pickerTab == 0) {
                onSearchMoviesForNote(pickerQuery)
            }
        }

        val openDatePicker: () -> Unit = {
            val cal = Calendar.getInstance().apply { timeInMillis = selectedDateMillis }
            DatePickerDialog(
                context,
                { _, year, month, day ->
                    val chosen = Calendar.getInstance().apply {
                        set(Calendar.YEAR, year)
                        set(Calendar.MONTH, month)
                        set(Calendar.DAY_OF_MONTH, day)
                    }
                    selectedDateMillis = chosen.timeInMillis
                },
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        val savedDisplayed = remember(allSavedCandidates, watchedCandidates, pickerQuery, pickerTab) {
            val base = if (pickerTab == 1) watchedCandidates else allSavedCandidates
            if (pickerQuery.isBlank()) base
            else base.filter { it.title.contains(pickerQuery.trim(), ignoreCase = true) }
        }

        val onlineCandidates = remember(noteMovieSearchResults, selectedDateMillis) {
            noteMovieSearchResults.map { item ->
                MovieStickerAttachment(
                    mediaKey = item.key,
                    tmdbId = item.tmdbId,
                    mediaType = item.mediaType.wireValue,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    addedDateMillis = selectedDateMillis,
                    style = StickerStyle.CUTOUT.id,
                    tiltDeg = NoteCodec.deterministicTilt(item.key),
                    isWatched = true
                )
            }
        }

        val trimmedQuery = pickerQuery.trim()
        val customMovieSticker = remember(trimmedQuery, selectedDateMillis) {
            if (trimmedQuery.isBlank()) null
            else {
                val slug = trimmedQuery.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "custom" }
                val key = "custom_note_movie_$slug"
                MovieStickerAttachment(
                    mediaKey = key,
                    tmdbId = -abs(trimmedQuery.lowercase().hashCode()).coerceAtLeast(1),
                    mediaType = "movie",
                    title = trimmedQuery,
                    posterUrl = null,
                    addedDateMillis = selectedDateMillis,
                    style = StickerStyle.CUTOUT.id,
                    tiltDeg = NoteCodec.deterministicTilt(key),
                    isWatched = true
                )
            }
        }
        val selectedKeys = stickers.map { it.mediaKey }.toSet()

        ModalBottomSheet(
            onDismissRequest = {
                showStickerPicker = false
                onClearNoteMovieSearch()
            },
            sheetState = sheetState,
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add Movie to Note",
                            color = colors.onSurface,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Adds directly to this note — not saved to collection",
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.primaryContainer,
                        modifier = Modifier
                            .clickable(onClick = openDatePicker)
                            .testTag("note_sticker_date_picker")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = "Pick date", tint = colors.onPrimaryContainer, modifier = Modifier.size(13.dp))
                            Text(
                                text = NoteCodec.formatShortDate(selectedDateMillis),
                                color = colors.onPrimaryContainer,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    placeholder = {
                        Text(
                            if (pickerTab == 0) "Search or type any movie name…"
                            else "Filter saved movies…"
                        )
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (pickerQuery.isNotEmpty()) {
                            IconButton(onClick = { pickerQuery = "" }) {
                                Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_direct_movie_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = pickerTab == 0,
                        onClick = { pickerTab = 0 },
                        label = { Text("Search Any") },
                        modifier = Modifier.testTag("note_picker_tab_search")
                    )
                    FilterChip(
                        selected = pickerTab == 1,
                        onClick = { pickerTab = 1 },
                        label = { Text("Watched (${watchedCandidates.size})") },
                        modifier = Modifier.testTag("note_picker_tab_watched")
                    )
                    FilterChip(
                        selected = pickerTab == 2,
                        onClick = { pickerTab = 2 },
                        label = { Text("Saved (${allSavedCandidates.size})") },
                        modifier = Modifier.testTag("note_picker_tab_saved")
                    )
                    if (pickerTab == 1 && watchedCandidates.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                val existing = stickers.map { it.mediaKey }.toSet()
                                val fresh = watchedCandidates.filter { it.mediaKey !in existing }
                                stickers = stickers + fresh
                                showStickerPicker = false
                                onClearNoteMovieSearch()
                                onNotify("Added ${fresh.size} watched stickers")
                            }
                        ) {
                            Text("Add All")
                        }
                    }
                }

                if (pickerTab == 0) {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                    ) {
                        // Always allow 1-tap direct insertion of whatever movie name the user typed
                        if (customMovieSticker != null && onlineCandidates.none { it.title.equals(trimmedQuery, ignoreCase = true) }) {
                            item(key = "custom_add_${customMovieSticker.mediaKey}") {
                                val isAdded = customMovieSticker.mediaKey in selectedKeys
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isAdded) colors.primaryContainer.copy(alpha = 0.6f) else colors.secondaryContainer.copy(alpha = 0.55f),
                                    border = BorderStroke(1.dp, if (isAdded) colors.primary else colors.secondary.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            stickers = if (isAdded) {
                                                stickers.filterNot { it.mediaKey == customMovieSticker.mediaKey }
                                            } else {
                                                stickers + customMovieSticker
                                            }
                                            if (!isAdded) onNotify("Added \"${customMovieSticker.title}\" to note")
                                        }
                                        .testTag("note_add_custom_movie_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.primary.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.Movie, contentDescription = null, tint = colors.primary)
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isAdded) "Added \"$trimmedQuery\"" else "Add \"$trimmedQuery\" directly",
                                                color = colors.onSurface,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Sticker date: ${NoteCodec.formatShortDate(selectedDateMillis)}",
                                                color = colors.onSurfaceVariant,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        Icon(
                                            imageVector = if (isAdded) Icons.Filled.Check else Icons.Filled.Add,
                                            contentDescription = if (isAdded) "Added" else "Add movie name",
                                            tint = if (isAdded) colors.primary else colors.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (isSearchingNoteMovies) {
                            item(key = "note_search_loading") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 18.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Searching movies, series & anime…", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        } else if (trimmedQuery.isBlank()) {
                            item(key = "note_search_hint") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Filled.Search, contentDescription = null, tint = colors.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(32.dp))
                                    Text(
                                        text = "Type any movie name above",
                                        color = colors.onSurface,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "It goes straight into this note with its animated date — without touching your collection.",
                                        color = colors.onSurfaceVariant,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        } else if (noteMovieSearchError != null && onlineCandidates.isEmpty()) {
                            item(key = "note_search_error") {
                                Text(
                                    text = noteMovieSearchError,
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(vertical = 12.dp)
                                )
                            }
                        } else if (onlineCandidates.isEmpty()) {
                            item(key = "note_search_none") {
                                Text(
                                    text = "No online matches — tap \"Add \\\"$trimmedQuery\\\" directly\" above.",
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            }
                        }

                        items(onlineCandidates, key = { "online_${it.mediaKey}" }) { candidate ->
                            val isAdded = candidate.mediaKey in selectedKeys
                            val rawItem = noteMovieSearchResults.firstOrNull { it.key == candidate.mediaKey }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isAdded) colors.primaryContainer.copy(alpha = 0.55f) else colors.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, if (isAdded) colors.primary else colors.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        stickers = if (isAdded) {
                                            stickers.filterNot { it.mediaKey == candidate.mediaKey }
                                        } else {
                                            stickers + candidate
                                        }
                                        if (!isAdded) onNotify("Added ${candidate.title} to note")
                                    }
                                    .testTag("note_online_movie_${candidate.tmdbId}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 44.dp, height = 62.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF201D2E)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!candidate.posterUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = candidate.posterUrl,
                                                contentDescription = candidate.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Filled.Movie, contentDescription = null, tint = Color.White.copy(alpha = 0.6f))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = candidate.title,
                                            color = colors.onSurface,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val meta = listOfNotNull(
                                            rawItem?.mediaType?.label,
                                            rawItem?.year?.takeIf { it.isNotBlank() }
                                        ).joinToString(" • ")
                                        Text(
                                            text = if (meta.isNotBlank()) meta else "Date ${NoteCodec.formatShortDate(selectedDateMillis)}",
                                            color = colors.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isAdded) Icons.Filled.Check else Icons.Filled.Add,
                                        contentDescription = if (isAdded) "Added" else "Add movie to note",
                                        tint = if (isAdded) colors.primary else colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                } else if (savedDisplayed.isEmpty()) {
                    Text(
                        text = if (pickerTab == 1) "No watched movies yet — try Search Any" else "No saved movies yet — try Search Any",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                    ) {
                        items(savedDisplayed, key = { "pick_${it.mediaKey}" }) { candidate ->
                            val isAdded = candidate.mediaKey in selectedKeys
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isAdded) colors.primaryContainer.copy(alpha = 0.55f) else colors.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, if (isAdded) colors.primary else colors.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        stickers = if (isAdded) {
                                            stickers.filterNot { it.mediaKey == candidate.mediaKey }
                                        } else {
                                            stickers + candidate
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 44.dp, height = 62.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF201D2E)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!candidate.posterUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = candidate.posterUrl,
                                                contentDescription = candidate.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Filled.Movie, contentDescription = null, tint = Color.White.copy(alpha = 0.6f))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = candidate.title,
                                            color = colors.onSurface,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${if (candidate.isWatched) "Watched" else "Added"} ${NoteCodec.formatShortDate(candidate.addedDateMillis)}",
                                            color = colors.onSurfaceVariant,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                    Icon(
                                        imageVector = if (isAdded) Icons.Filled.Check else Icons.Filled.Add,
                                        contentDescription = if (isAdded) "Added" else "Add sticker",
                                        tint = if (isAdded) colors.primary else colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        showStickerPicker = false
                        onClearNoteMovieSearch()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Done (${stickers.size} in note)")
                }
            }
        }
    }

    // Long-press sticker action dialog: Edit / Cut Name, Reset Theme, Remove
    actionTargetSticker?.let { target ->
        AlertDialog(
            onDismissRequest = { actionTargetSticker = null },
            containerColor = colors.surface,
            title = {
                Text(
                    text = target.title,
                    color = colors.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = target.addedDateMillis }
                            actionTargetSticker = null
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    val chosen = Calendar.getInstance().apply {
                                        set(Calendar.YEAR, year)
                                        set(Calendar.MONTH, month)
                                        set(Calendar.DAY_OF_MONTH, day)
                                    }.timeInMillis
                                    stickers = stickers.map {
                                        if (it.mediaKey == target.mediaKey) it.copy(addedDateMillis = chosen) else it
                                    }
                                    onNotify("Updated date for ${target.title}")
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sticker_longpress_date")
                    ) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Edit Date (${NoteCodec.formatShortDate(target.addedDateMillis)})", color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            val url = if (!target.trailerYoutubeKey.isNullOrBlank()) {
                                "https://www.youtube.com/watch?v=${target.trailerYoutubeKey}"
                            } else {
                                val q = Uri.encode("${target.title} official title card intro")
                                "https://www.youtube.com/results?search_query=$q"
                            }
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            actionTargetSticker = null
                            try {
                                context.startActivity(intent)
                            } catch (_: Exception) {
                                onNotify("No browser or YouTube app available")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sticker_longpress_titlecard_youtube")
                    ) {
                        Icon(Icons.Filled.Movie, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Watch Official Title Card", color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = {
                            actionTargetSticker = null
                            cutoutTargetSticker = target
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sticker_longpress_edit")
                    ) {
                        Icon(Icons.Filled.ContentCut, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Edit / Cut Name", color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                    }
                    if (!target.customCropPath.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                stickers = stickers.map {
                                    if (it.mediaKey == target.mediaKey) it.copy(customCropPath = null) else it
                                }
                                actionTargetSticker = null
                                onNotify("Restored poster theme sticker")
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reset to Auto Theme", color = colors.onSurface)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            stickers = stickers.filterNot { it.mediaKey == target.mediaKey }
                            actionTargetSticker = null
                            onNotify("Removed ${target.title}")
                        },
                        border = BorderStroke(1.dp, colors.error.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sticker_longpress_remove")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = colors.error, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Remove", color = colors.error, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { actionTargetSticker = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    cutoutTargetSticker?.let { target ->
        PosterNameCutoutDialog(
            movieTitle = target.title,
            posterUrl = target.posterUrl,
            onDismiss = { cutoutTargetSticker = null },
            onSaveCroppedBitmap = { bitmap ->
                onSaveStickerCrop(target.mediaKey, bitmap) { savedPath ->
                    stickers = stickers.map {
                        if (it.mediaKey == target.mediaKey) it.copy(customCropPath = savedPath) else it
                    }
                    onNotify("Cut & saved ${target.title} title sticker!")
                }
                cutoutTargetSticker = null
            }
        )
    }

    if (showDoodleDialog) {
        NoteDoodleDialog(
            isDark = isDark,
            onDismiss = { showDoodleDialog = false },
            onSaveBitmap = { bmp ->
                val savedPath = NoteExtrasStore.saveBitmapAttachment(context, bmp)
                if (savedPath != null) {
                    imagePaths = imagePaths + savedPath
                    onNotify("Sketch inserted into note")
                } else {
                    onNotify("Could not save sketch")
                }
                showDoodleDialog = false
            }
        )
    }

    if (showTemplatesDialog) {
        val templates = remember {
            listOf(
                Triple("Movie Review", "Review", "Rating: ★ / 10\nDirector: \nBest Scene: \nFavourite Quote: \nThoughts: "),
                Triple("Watch Diary", "Watched Log", "Watched with: \nMood: \nWould rewatch? \nNotes: "),
                Triple("Quote Book", "Quotes", "“ ”\n— Character / Movie\n\n“ ”\n— "),
                Triple("Weekend Watchlist", "Watchlist", "• Movie 1\n• Movie 2\n• Series 1")
            )
        }
        AlertDialog(
            onDismissRequest = { showTemplatesDialog = false },
            title = { Text("Note Templates") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    templates.forEach { (tplTitle, tplTag, tplBody) ->
                        OutlinedButton(
                            onClick = {
                                pushUndo()
                                if (title.isBlank()) title = tplTitle
                                tag = tplTag
                                content = if (content.isBlank()) tplBody else "$content\n\n$tplBody"
                                showTemplatesDialog = false
                                onNotify("Applied $tplTitle template")
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(tplTitle, color = colors.onSurface, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showTemplatesDialog = false }) { Text("Close") }
            }
        )
    }

    previewImagePath?.let { path ->
        Dialog(onDismissRequest = { previewImagePath = null }) {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.Black) {
                Box(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = "Preview attachment",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp)
                    )
                    IconButton(
                        onClick = { previewImagePath = null },
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close preview", tint = Color.White)
                    }
                }
            }
        }
    }

    activeTrailerSticker?.let { trailerTarget ->
        var resolvedDirectUrl by remember(trailerTarget.mediaKey) {
            mutableStateOf(trailerTarget.trailerDirectUrl?.takeIf { it.isNotBlank() })
        }
        var resolvedYtKey by remember(trailerTarget.mediaKey) {
            mutableStateOf(trailerTarget.trailerYoutubeKey?.takeIf { it.isNotBlank() })
        }
        var isResolvingTrailer by remember(trailerTarget.mediaKey) {
            mutableStateOf(resolvedDirectUrl.isNullOrBlank() && resolvedYtKey.isNullOrBlank())
        }
        var trailerVideoFailed by remember(trailerTarget.mediaKey) { mutableStateOf(false) }
        var trailerFrameReady by remember(trailerTarget.mediaKey) { mutableStateOf(false) }

        LaunchedEffect(trailerTarget.mediaKey) {
            if (resolvedDirectUrl.isNullOrBlank() && resolvedYtKey.isNullOrBlank()) {
                isResolvingTrailer = true
                val updated = runCatching { onResolveStickerMedia(trailerTarget) }.getOrNull()
                if (updated != null) {
                    resolvedDirectUrl = updated.trailerDirectUrl
                    resolvedYtKey = updated.trailerYoutubeKey
                    if (!updated.trailerDirectUrl.isNullOrBlank() || !updated.trailerYoutubeKey.isNullOrBlank()) {
                        stickers = stickers.map { if (it.mediaKey == trailerTarget.mediaKey) updated else it }
                        onSave(buildEntity().copy(stickersJson = NoteCodec.encodeStickers(stickers)))
                    }
                }
                isResolvingTrailer = false
            }
        }

        val directUrl = resolvedDirectUrl?.takeIf { !trailerVideoFailed }
        Dialog(
            onDismissRequest = { activeTrailerSticker = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                color = Color(0xFF06070B),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = trailerTarget.title,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (directUrl != null) "Playing Full Trailer" else if (isResolvingTrailer) "Resolving Official Trailer…" else "Official Trailer Preview",
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = { activeTrailerSticker = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close trailer", tint = Color.White)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        val backdrop = resolvedYtKey?.let {
                            "https://i.ytimg.com/vi/$it/hq720.jpg"
                        } ?: trailerTarget.posterUrl
                        if (!backdrop.isNullOrBlank()) {
                            AsyncImage(
                                model = backdrop,
                                contentDescription = trailerTarget.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        if (directUrl != null) {
                            DirectTextureVideoPlayer(
                                videoUrl = directUrl,
                                skipBlackIntroMs = 0,
                                firstFrameTimeoutMs = 15000L,
                                fitInside = true,
                                muted = false,
                                onFirstFrameRendered = { trailerFrameReady = true },
                                onError = { trailerVideoFailed = true },
                                modifier = Modifier.fillMaxSize()
                            )
                            if (!trailerFrameReady) {
                                CircularProgressIndicator(color = colors.primary, modifier = Modifier.size(34.dp))
                            }
                        } else if (isResolvingTrailer) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(color = colors.primary, modifier = Modifier.size(34.dp))
                                Text("Loading full movie trailer…", color = Color.White, fontSize = 12.sp)
                            }
                        } else if (!resolvedYtKey.isNullOrBlank()) {
                            Surface(
                                onClick = {
                                    val ytIntent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://www.youtube.com/watch?v=$resolvedYtKey")
                                    )
                                    runCatching { context.startActivity(ytIntent) }
                                        .onFailure { onNotify("No YouTube or browser app available") }
                                },
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFE50914),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
                                    Text("Play on YouTube", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (!trailerTarget.trailerYoutubeKey.isNullOrBlank() && directUrl != null) {
                            OutlinedButton(
                                onClick = {
                                    val ytIntent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://www.youtube.com/watch?v=${trailerTarget.trailerYoutubeKey}")
                                    )
                                    runCatching { context.startActivity(ytIntent) }
                                },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("YouTube", color = Color.White, maxLines = 1)
                            }
                        }
                        Button(
                            onClick = {
                                val target = trailerTarget
                                activeTrailerSticker = null
                                openStickerDetail(target)
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Movie Page", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
