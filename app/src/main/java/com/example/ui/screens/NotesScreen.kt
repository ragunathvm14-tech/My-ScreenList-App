package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MovieNoteEntity
import com.example.data.NoteCodec
import com.example.data.NoteColorTheme
import com.example.data.NotePresets
import com.example.ui.AppUiState
import com.example.ui.components.MoviePosterSticker
import com.example.ui.theme.LocalScreenlistDarkTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NoteSortOrder(val label: String) {
    UPDATED("Latest"),
    CREATED("Created"),
    TITLE("Title A–Z"),
    STICKERS("Most Stickers")
}

private val MiuiFabGold = Color(0xFFF5B400)
private val MiuiPinGold = Color(0xFFF5B400)

/**
 * Clean single-column Notes layout inspired by MIUI/Xiaomi Notes:
 * - Minimal folder & sort icon row
 * - Large bold "Notes" heading
 * - Horizontal rounded folder pill tabs (All, MOVIES, Watched Log, Review, Watchlist, Personal)
 * - Crisp rounded full-width cards with bold title, 1-line preview, date + gold pin,
 *   and right-side poster-themed die-cut sticker preview thumbnail!
 * - Circular warm golden-yellow '+' FAB floating at bottom-right.
 */
@Composable
fun NotesScreen(
    state: AppUiState,
    listState: LazyListState = rememberLazyListState(),
    onOpenNote: (MovieNoteEntity) -> Unit,
    onCreateNote: (withWatchedStickers: Boolean) -> Unit,
    onTogglePin: (MovieNoteEntity) -> Unit,
    onToggleArchive: (MovieNoteEntity) -> Unit,
    onToggleHide: (MovieNoteEntity) -> Unit = {},
    onRequestUnlockVault: (onUnlocked: () -> Unit) -> Unit = {},
    onLockVault: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isDark = LocalScreenlistDarkTheme.current

    val pageBg = if (isDark) colors.background else Color(0xFFF5F5F7)
    val cardBgDefault = if (isDark) colors.surface else Color.White

    var query by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }
    var selectedFolder by remember { mutableStateOf("All") }
    var showArchived by remember { mutableStateOf(false) }
    var showHidden by remember { mutableStateOf(false) }
    var sortOrder by remember { mutableStateOf(NoteSortOrder.UPDATED) }
    var showSortMenu by remember { mutableStateOf(false) }

    // If vault gets locked elsewhere, automatically drop out of hidden view
    val effectiveShowHidden = showHidden && state.isVaultUnlocked

    val hiddenCount = remember(state.notes) { state.notes.count { it.isHidden } }

    val folders = remember(state.notes, effectiveShowHidden) {
        val visibleSource = state.notes.filter { it.isHidden == effectiveShowHidden }
        val customTags = visibleSource.map { it.tag.trim() }.filter { it.isNotBlank() }.distinct()
        (listOf("All", "MOVIES") + NotePresets.TAGS + customTags).distinct()
    }

    val filteredNotes = remember(state.notes, query, selectedFolder, showArchived, effectiveShowHidden, sortOrder) {
        val q = query.trim().lowercase()
        val base = state.notes.filter {
            if (effectiveShowHidden) it.isHidden else (!it.isHidden && it.isArchived == showArchived)
        }.filter { note ->
            val stickers = NoteCodec.parseStickers(note.stickersJson)
            val matchFolder = when (selectedFolder) {
                "All" -> true
                "MOVIES" -> stickers.isNotEmpty() || note.tag.equals("Watched Log", true) || note.tag.equals("Watchlist", true)
                else -> note.tag.equals(selectedFolder, ignoreCase = true)
            }
            val matchQ = q.isBlank() ||
                note.title.lowercase().contains(q) ||
                note.content.lowercase().contains(q) ||
                note.tag.lowercase().contains(q) ||
                stickers.any { it.title.lowercase().contains(q) }
            matchFolder && matchQ
        }
        val sorted = when (sortOrder) {
            NoteSortOrder.UPDATED -> base.sortedByDescending { it.updatedAtMillis }
            NoteSortOrder.CREATED -> base.sortedByDescending { it.createdAtMillis }
            NoteSortOrder.TITLE -> base.sortedBy { it.title.ifBlank { "Untitled" }.lowercase() }
            NoteSortOrder.STICKERS -> base.sortedByDescending { NoteCodec.parseStickers(it.stickersJson).size }
        }
        sorted.sortedByDescending { it.isPinned }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Minimal top icon bar + big bold "Notes" title + folder pill tabs
            item(key = "notes_miui_header") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showSearch = !showSearch },
                            modifier = Modifier.testTag("notes_search_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = "Search notes",
                                tint = colors.onBackground
                            )
                        }
                        IconButton(
                            onClick = {
                                if (effectiveShowHidden) {
                                    showHidden = false
                                    onLockVault()
                                } else {
                                    onRequestUnlockVault {
                                        showArchived = false
                                        showHidden = true
                                    }
                                }
                            },
                            modifier = Modifier.testTag("notes_toggle_hidden")
                        ) {
                            Icon(
                                imageVector = if (effectiveShowHidden) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                contentDescription = if (effectiveShowHidden) "Lock hidden notes" else "Open hidden notes",
                                tint = if (effectiveShowHidden) MiuiFabGold else colors.onBackground
                            )
                        }
                        IconButton(
                            onClick = {
                                showHidden = false
                                showArchived = !showArchived
                            },
                            modifier = Modifier.testTag("notes_toggle_archive")
                        ) {
                            Icon(
                                imageVector = if (showArchived && !effectiveShowHidden) Icons.Filled.Archive else Icons.Filled.FolderOpen,
                                contentDescription = "Toggle archive folder",
                                tint = if (showArchived && !effectiveShowHidden) MiuiFabGold else colors.onBackground
                            )
                        }
                        Box {
                            IconButton(
                                onClick = { showSortMenu = true },
                                modifier = Modifier.testTag("notes_sort_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sort notes",
                                    tint = colors.onBackground
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                NoteSortOrder.entries.forEach { order ->
                                    DropdownMenuItem(
                                        text = { Text(order.label) },
                                        onClick = {
                                            sortOrder = order
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                effectiveShowHidden -> "Hidden"
                                showArchived -> "Archive"
                                else -> "Notes"
                            },
                            color = colors.onBackground,
                            fontSize = 33.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.5).sp
                        )
                        if (effectiveShowHidden) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.primaryContainer,
                                modifier = Modifier.clickable {
                                    showHidden = false
                                    onLockVault()
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.onPrimaryContainer, modifier = Modifier.size(14.dp))
                                    Text("Lock", color = colors.onPrimaryContainer, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else if (hiddenCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.clickable {
                                    onRequestUnlockVault {
                                        showArchived = false
                                        showHidden = true
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.VisibilityOff, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(13.dp))
                                    Text("$hiddenCount hidden", color = colors.onSurfaceVariant, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showSearch) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search notes…") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = cardBgDefault,
                                unfocusedContainerColor = cardBgDefault,
                                focusedBorderColor = MiuiFabGold,
                                unfocusedBorderColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("notes_search_input")
                        )
                    }

                    // Clean horizontal folder tabs matching reference screenshot
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        folders.forEach { folder ->
                            val selected = selectedFolder == folder
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    if (isDark) colors.surfaceVariant else Color.White
                                } else {
                                    Color.Transparent
                                },
                                shadowElevation = if (selected && !isDark) 1.dp else 0.dp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedFolder = folder }
                                    .testTag("notes_folder_${folder.lowercase().replace(" ", "_")}")
                            ) {
                                Text(
                                    text = folder,
                                    color = if (selected) colors.onBackground else colors.onSurfaceVariant,
                                    fontSize = 15.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (filteredNotes.isEmpty()) {
                item(key = "notes_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when {
                                effectiveShowHidden -> "No hidden notes"
                                showArchived -> "No archived notes"
                                else -> "No notes"
                            },
                            color = colors.onSurfaceVariant,
                            fontSize = 15.sp
                        )
                    }
                }
            } else {
                items(filteredNotes, key = { "note_${it.id}" }) { note ->
                    MiuiNoteRowCard(
                        note = note,
                        defaultCardBg = cardBgDefault,
                        isDark = isDark,
                        onClick = { onOpenNote(note) },
                        onTogglePin = { onTogglePin(note) },
                        onToggleHide = { onToggleHide(note) },
                        showUnhideIcon = effectiveShowHidden,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }

        // Circular warm golden '+' FAB matching reference screenshot
        FloatingActionButton(
            onClick = { onCreateNote(false) },
            shape = CircleShape,
            containerColor = MiuiFabGold,
            contentColor = Color.White,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 22.dp, bottom = 22.dp)
                .size(58.dp)
                .testTag("create_note_fab")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = "New note",
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
private fun MiuiNoteRowCard(
    note: MovieNoteEntity,
    defaultCardBg: Color,
    isDark: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHide: () -> Unit = {},
    showUnhideIcon: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val noteTheme = NoteColorTheme.fromId(note.colorKey)
    val cardBg = if (note.colorKey == NoteColorTheme.DEFAULT.id) defaultCardBg else {
        if (isDark) noteTheme.darkBg else noteTheme.lightBg
    }
    val stickers = remember(note.stickersJson) { NoteCodec.parseStickers(note.stickersJson) }
    val checklist = remember(note.checklistJson) { NoteCodec.parseChecklist(note.checklistJson) }

    val displayTitle = note.title.ifBlank {
        stickers.firstOrNull()?.title ?: "Untitled"
    }
    val previewLine = remember(note.content, stickers, checklist) {
        when {
            note.content.isNotBlank() -> note.content.replace("\n", " ").trim()
            stickers.isNotEmpty() -> stickers.joinToString("  •  ") { it.title }
            checklist.isNotEmpty() -> checklist.first().text
            else -> "No text"
        }
    }
    val dateLine = remember(note.updatedAtMillis) {
        val fmt = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault())
        fmt.format(Date(note.updatedAtMillis))
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = if (isDark) BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.5f)) else null,
        shadowElevation = if (isDark) 0.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("note_card_${note.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = displayTitle,
                    color = colors.onSurface,
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = previewLine,
                    color = colors.onSurfaceVariant,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = dateLine,
                        color = colors.onSurfaceVariant.copy(alpha = 0.8f),
                        fontSize = 12.sp
                    )
                    if (note.isPinned) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = "Pinned",
                            tint = MiuiPinGold,
                            modifier = Modifier
                                .size(14.dp)
                                .clickable(onClick = onTogglePin)
                        )
                    }
                    if (showUnhideIcon) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = "Unhide note",
                            tint = colors.primary,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable(onClick = onToggleHide)
                        )
                    }
                }
            }

            // Right-side mini poster-themed name sticker preview (like TIME TABLE thumbnail in screenshot!)
            if (stickers.isNotEmpty()) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MoviePosterSticker(
                        sticker = stickers.first(),
                        compact = true
                    )
                    if (stickers.size > 1) {
                        Text(
                            text = "+${stickers.size - 1}",
                            color = colors.onSurfaceVariant,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
