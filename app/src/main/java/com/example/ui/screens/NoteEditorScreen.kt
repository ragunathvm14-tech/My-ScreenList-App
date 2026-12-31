package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.MovieNoteEntity
import com.example.data.MovieStickerAttachment
import com.example.data.NoteChecklistItem
import com.example.data.NoteCodec
import com.example.data.NoteColorTheme
import com.example.data.NotePresets
import com.example.data.StickerStyle
import com.example.data.tmdb.MediaItem
import com.example.ui.AppUiState
import com.example.ui.components.MovieStickerListRow
import com.example.ui.components.PosterNameCutoutDialog
import com.example.ui.theme.LocalScreenlistDarkTheme
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    initialNote: MovieNoteEntity,
    state: AppUiState,
    onSave: (MovieNoteEntity) -> Unit,
    onClose: () -> Unit,
    onDelete: (String) -> Unit,
    onDuplicate: (MovieNoteEntity) -> Unit,
    onOpenMovieDetail: (MediaItem) -> Unit,
    onSaveStickerCrop: (mediaKey: String, bitmap: Bitmap, onSaved: (String) -> Unit) -> Unit = { _, _, _ -> },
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
    var activeStickerStyle by remember(initialNote.id) {
        mutableStateOf(
            stickers.firstOrNull()?.let { StickerStyle.fromId(it.style) } ?: StickerStyle.CUTOUT
        )
    }

    var showStickerPicker by remember { mutableStateOf(openStickerPickerOnStart) }
    var actionTargetSticker by remember { mutableStateOf<MovieStickerAttachment?>(null) }
    var cutoutTargetSticker by remember { mutableStateOf<MovieStickerAttachment?>(null) }
    var showColorsRow by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var newCheckText by remember { mutableStateOf("") }
    var showAddCheckRow by remember { mutableStateOf(checklist.isNotEmpty()) }
    var customTagDraft by remember { mutableStateOf("") }
    var showCustomTagField by remember { mutableStateOf(false) }

    val colorTheme = NoteColorTheme.fromId(colorKey)
    val sheetBg = if (isDark) colorTheme.darkBg else colorTheme.lightBg
    val wordCount = remember(content, title) {
        "$title $content".trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val charCount = content.length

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
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    val saveAndClose: () -> Unit = {
        val hasAnything = title.isNotBlank() || content.isNotBlank() || checklist.isNotEmpty() || stickers.isNotEmpty()
        if (hasAnything) {
            onSave(buildEntity())
        }
        onClose()
    }

    BackHandler(onBack = saveAndClose)

    val shareNote: () -> Unit = {
        val shareText = buildString {
            if (title.isNotBlank()) appendLine(title.trim())
            if (tag.isNotBlank()) appendLine("[$tag]")
            appendLine()
            if (stickers.isNotEmpty()) {
                appendLine("Movies:")
                stickers.forEach { s ->
                    val verb = if (s.isWatched) "Watched" else "Added"
                    appendLine("• ${s.title} ($verb ${NoteCodec.formatShortDate(s.addedDateMillis)})")
                }
                appendLine()
            }
            if (content.isNotBlank()) {
                appendLine(content.trim())
                appendLine()
            }
            if (checklist.isNotEmpty()) {
                checklist.forEach { item ->
                    appendLine("${if (item.checked) "[x]" else "[ ]"} ${item.text}")
                }
            }
            append("\n— My Screenlist Notes")
        }.trim()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share Note")) }
            .onFailure { onNotify("Could not open share menu") }
    }

    // Build sticker candidates from Watched first, then Watchlist & other saved titles (with exact added dates!)
    val watchedCandidates = remember(state.watchedList) {
        state.watchedList.map { (item, entry) ->
            MovieStickerAttachment(
                mediaKey = item.key,
                tmdbId = item.tmdbId,
                mediaType = item.mediaType.wireValue,
                title = item.title,
                posterUrl = item.posterUrl,
                addedDateMillis = entry.watchDateMillis ?: entry.updatedAtMillis,
                style = activeStickerStyle.id,
                tiltDeg = NoteCodec.deterministicTilt(item.key),
                isWatched = true
            )
        }
    }
    val allSavedCandidates = remember(state.watchedList, state.watchlist, state.savedMovies, state.savedSeries, state.collectionItems, activeStickerStyle) {
        val byKey = linkedMapOf<String, MovieStickerAttachment>()
        watchedCandidates.forEach { byKey[it.mediaKey] = it.copy(style = activeStickerStyle.id) }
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
                    style = activeStickerStyle.id,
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
                    style = activeStickerStyle.id,
                    tiltDeg = NoteCodec.deterministicTilt(item.key),
                    isWatched = false
                )
            )
        }
        byKey.values.toList()
    }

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
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = saveAndClose,
                    modifier = Modifier.testTag("note_editor_back")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Save and go back", tint = colors.onSurface)
                }
                Text(
                    text = "Note Editor",
                    color = colors.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { isPinned = !isPinned },
                    modifier = Modifier.testTag("note_pin_button")
                ) {
                    Icon(
                        imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = if (isPinned) "Unpin note" else "Pin note",
                        tint = if (isPinned) colors.primary else colors.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { showColorsRow = !showColorsRow },
                    modifier = Modifier.testTag("note_color_toggle")
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(colorTheme.swatch)
                            .border(2.dp, colors.onSurface.copy(alpha = 0.55f), CircleShape)
                    )
                }
                IconButton(onClick = shareNote, modifier = Modifier.testTag("note_share_button")) {
                    Icon(Icons.Filled.Share, contentDescription = "Share note", tint = colors.onSurfaceVariant)
                }
                Box {
                    IconButton(onClick = { showMoreMenu = true }, modifier = Modifier.testTag("note_more_menu")) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More note options", tint = colors.onSurfaceVariant)
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Duplicate Note") },
                            leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                onDuplicate(buildEntity())
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isArchived) "Unarchive" else "Archive Note") },
                            leadingIcon = {
                                Icon(
                                    if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                showMoreMenu = false
                                isArchived = !isArchived
                                onNotify(if (isArchived) "Will save to Archive" else "Restored from Archive")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(if (isHidden) "Unhide Note" else "Hide Note (Password)") },
                            leadingIcon = {
                                Icon(
                                    if (isHidden) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                    contentDescription = null
                                )
                            },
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
                            leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null) },
                            onClick = {
                                showMoreMenu = false
                                if (watchedCandidates.isEmpty()) {
                                    onNotify("Mark some movies as Watched first")
                                } else {
                                    val existing = stickers.map { it.mediaKey }.toSet()
                                    val fresh = watchedCandidates
                                        .filter { it.mediaKey !in existing }
                                        .map { it.copy(style = activeStickerStyle.id) }
                                    stickers = stickers + fresh
                                    onNotify("Added ${fresh.size} watched movie stickers")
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

            // Expandable Note Color Swatches
            AnimatedVisibility(visible = showColorsRow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NoteColorTheme.entries.forEach { preset ->
                        val selected = preset.id == colorKey
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(preset.swatch)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) colors.onSurface else colors.outlineVariant,
                                    shape = CircleShape
                                )
                                .clickable { colorKey = preset.id }
                                .semantics { contentDescription = "Note color ${preset.label}" },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))

            // Main scrollable note content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Metadata & Tags
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Edited ${NoteCodec.formatCompactDateTime(initialNote.updatedAtMillis)}",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                    Text(
                        text = "$wordCount words • $charCount chars",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val allTags = (NotePresets.TAGS + listOfNotNull(tag.takeIf { it.isNotBlank() && it !in NotePresets.TAGS }))
                    allTags.forEach { t ->
                        FilterChip(
                            selected = tag == t,
                            onClick = { tag = t },
                            label = { Text(t, fontSize = 12.sp) }
                        )
                    }
                    FilterChip(
                        selected = showCustomTagField,
                        onClick = { showCustomTagField = !showCustomTagField },
                        label = { Text("+ Tag", fontSize = 12.sp) }
                    )
                }
                AnimatedVisibility(visible = showCustomTagField) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customTagDraft,
                            onValueChange = { customTagDraft = it },
                            placeholder = { Text("Custom tag name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (customTagDraft.isNotBlank()) {
                                    tag = customTagDraft.trim()
                                    customTagDraft = ""
                                    showCustomTagField = false
                                }
                            },
                            modifier = Modifier.height(48.dp)
                        ) { Text("Set") }
                    }
                }

                // TITLE
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    textStyle = TextStyle(
                        color = colors.onSurface,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input"),
                    decorationBox = { inner ->
                        Box {
                            if (title.isEmpty()) {
                                Text(
                                    text = "Note title…",
                                    color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            inner()
                        }
                    }
                )

                // Die-Cut Movie Poster Stickers Section
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surface.copy(alpha = if (isDark) 0.55f else 0.7f),
                    border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Stickers (${stickers.size})",
                                color = colors.onSurface,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = { showStickerPicker = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_sticker_picker_button")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add")
                            }
                        }

                        // Live Sticker Style Switcher
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Style,
                                contentDescription = "Sticker style",
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            StickerStyle.entries.forEach { st ->
                                val label = when (st) {
                                    StickerStyle.POLAROID -> "Stamp"
                                    else -> st.label
                                }
                                FilterChip(
                                    selected = activeStickerStyle == st,
                                    onClick = {
                                        activeStickerStyle = st
                                        stickers = stickers.map { it.copy(style = st.id) }
                                    },
                                    label = { Text(label, fontSize = 12.sp) }
                                )
                            }
                        }

                        if (stickers.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.primary.copy(alpha = 0.1f))
                                    .clickable { showStickerPicker = true }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Add movie stickers",
                                    color = colors.onSurface,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                stickers.forEachIndexed { idx, st ->
                                    MovieStickerListRow(
                                        sticker = st,
                                        onClick = {
                                            val matched = state.savedTitlesMap[st.mediaKey]?.toMediaItem()
                                            if (matched != null) onOpenMovieDetail(matched)
                                        },
                                        onLongPress = {
                                            actionTargetSticker = st
                                        }
                                    )
                                    if (idx < stickers.lastIndex) {
                                        HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.35f))
                                    }
                                }
                            }
                        }
                    }
                }

                // Interactive Checklist Section
                AnimatedVisibility(visible = showAddCheckRow || checklist.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Checklist (${checklist.count { it.checked }}/${checklist.size})",
                            color = colors.primary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        checklist.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.surface.copy(alpha = 0.45f))
                                    .padding(horizontal = 4.dp, vertical = 2.dp),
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
                                    color = if (item.checked) colors.onSurfaceVariant else colors.onSurface,
                                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { checklist = checklist.filterNot { it.id == item.id } }
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove checklist item", tint = colors.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newCheckText,
                                onValueChange = { newCheckText = it },
                                placeholder = { Text("Add checklist item…") },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("checklist_item_input")
                            )
                            Button(
                                onClick = {
                                    if (newCheckText.isNotBlank()) {
                                        checklist = checklist + NoteChecklistItem(text = newCheckText.trim())
                                        newCheckText = ""
                                    }
                                },
                                modifier = Modifier.height(48.dp).testTag("add_checklist_item_button")
                            ) { Text("Add") }
                        }
                    }
                }

                // Body text
                BasicTextField(
                    value = content,
                    onValueChange = { content = it },
                    textStyle = TextStyle(
                        color = colors.onSurface,
                        fontSize = 15.5.sp,
                        lineHeight = 23.sp
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .testTag("note_content_input"),
                    decorationBox = { inner ->
                        Box {
                            if (content.isEmpty()) {
                                Text(
                                    text = "Write a note…",
                                    color = colors.onSurfaceVariant.copy(alpha = 0.6f),
                                    fontSize = 15.5.sp,
                                    lineHeight = 23.sp
                                )
                            }
                            inner()
                        }
                    }
                )
            }

            // Bottom Rich Formatting & Sticker Toolbar
            HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface.copy(alpha = 0.85f))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(onClick = { showStickerPicker = true }) {
                    Icon(Icons.Filled.Movie, contentDescription = "Add movie sticker", tint = colors.primary)
                }
                IconButton(onClick = { showAddCheckRow = true }) {
                    Icon(
                        if (checklist.isEmpty()) Icons.Filled.CheckBoxOutlineBlank else Icons.Filled.CheckBox,
                        contentDescription = "Checklist",
                        tint = colors.onSurface
                    )
                }
                IconButton(onClick = {
                    val prefix = if (content.isBlank() || content.endsWith("\n")) "• " else "\n• "
                    content += prefix
                }) {
                    Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = "Insert bullet", tint = colors.onSurface)
                }
                IconButton(onClick = {
                    val prefix = if (content.isBlank() || content.endsWith("\n")) "" else "\n"
                    content += "$prefix[${NoteCodec.formatShortDate(System.currentTimeMillis())}] "
                }) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = "Insert date", tint = colors.onSurface)
                }
                IconButton(onClick = {
                    val prefix = if (content.isBlank() || content.endsWith("\n")) "" else "\n"
                    content += "${prefix}★★★★★ "
                }) {
                    Icon(Icons.Filled.Star, contentDescription = "Insert rating", tint = Color(0xFFFFB300))
                }
                IconButton(onClick = {
                    val prefix = if (content.isBlank() || content.endsWith("\n")) "" else "\n"
                    content += "$prefix\"\""
                }) {
                    Icon(Icons.Filled.FormatQuote, contentDescription = "Insert quote", tint = colors.onSurface)
                }
                IconButton(onClick = {
                    content += "\n────────────\n"
                }) {
                    Icon(Icons.Filled.HorizontalRule, contentDescription = "Insert divider", tint = colors.onSurface)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = saveAndClose,
                    modifier = Modifier.height(48.dp).testTag("note_save_done_button")
                ) {
                    Text("Save")
                }
            }
        }
    }

    // Movie Poster Sticker Picker Bottom Sheet
    if (showStickerPicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var pickerQuery by remember { mutableStateOf("") }
        var showOnlyWatched by remember { mutableStateOf(watchedCandidates.isNotEmpty()) }

        val displayed = remember(allSavedCandidates, watchedCandidates, pickerQuery, showOnlyWatched) {
            val base = if (showOnlyWatched) watchedCandidates else allSavedCandidates
            if (pickerQuery.isBlank()) base
            else base.filter { it.title.contains(pickerQuery.trim(), ignoreCase = true) }
        }
        val selectedKeys = stickers.map { it.mediaKey }.toSet()

        ModalBottomSheet(
            onDismissRequest = { showStickerPicker = false },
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
                    Text("Pick Movie Stickers", color = colors.onSurface, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    if (watchedCandidates.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                val existing = stickers.map { it.mediaKey }.toSet()
                                val fresh = watchedCandidates
                                    .filter { it.mediaKey !in existing }
                                    .map { it.copy(style = activeStickerStyle.id) }
                                stickers = stickers + fresh
                                showStickerPicker = false
                                onNotify("Added ${fresh.size} watched stickers")
                            }
                        ) {
                            Text("Add All Watched")
                        }
                    }
                }

                OutlinedTextField(
                    value = pickerQuery,
                    onValueChange = { pickerQuery = it },
                    placeholder = { Text("Search saved movies…") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = showOnlyWatched,
                        onClick = { showOnlyWatched = true },
                        label = { Text("Watched (${watchedCandidates.size})") }
                    )
                    FilterChip(
                        selected = !showOnlyWatched,
                        onClick = { showOnlyWatched = false },
                        label = { Text("All Saved (${allSavedCandidates.size})") }
                    )
                }

                if (displayed.isEmpty()) {
                    Text(
                        text = "No saved movies yet",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 20.dp)
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                    ) {
                        items(displayed, key = { "pick_${it.mediaKey}" }) { candidate ->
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
                                            stickers + candidate.copy(style = activeStickerStyle.id)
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
                    onClick = { showStickerPicker = false },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Done (${stickers.size} selected)")
                }
            }
        }
    }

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
                            actionTargetSticker = null
                            cutoutTargetSticker = target
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sticker_longpress_edit")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCut,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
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
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(18.dp)
                        )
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
}
