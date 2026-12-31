package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CustomCollectionEntity
import com.example.data.WatchEntryEntity
import com.example.data.tmdb.HomeCategorySpec
import com.example.data.tmdb.MediaItem
import com.example.model.WatchStatus
import com.example.ui.components.TmdbPosterCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryGridScreen(
    spec: HomeCategorySpec?,
    titleOverride: String? = null,
    items: List<MediaItem>,
    watchEntries: Map<String, WatchEntryEntity>,
    isLoading: Boolean,
    showLoadMore: Boolean = true,
    customCollections: List<CustomCollectionEntity> = emptyList(),
    onAddAllToCollection: ((WatchStatus, String?, String?) -> Unit)? = null,
    onBack: () -> Unit,
    onLoadMore: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val colors = MaterialTheme.colorScheme
    val displayTitle = titleOverride ?: spec?.title.orEmpty()
    var showAddAllDialog by remember { mutableStateOf(false) }

    val gridState = rememberLazyGridState()
    val shouldLoadMore by remember(showLoadMore, isLoading, items.size) {
        derivedStateOf {
            if (!showLoadMore || isLoading || items.isEmpty()) {
                false
            } else {
                val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= items.size - 6
            }
        }
    }
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.onBackground
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    color = colors.onBackground,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (items.isNotEmpty()) {
                    Text(
                        text = if (showLoadMore) "${items.size} loaded • scroll for more" else "${items.size} titles",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
            if (!showLoadMore && onAddAllToCollection != null && items.isNotEmpty()) {
                Button(
                    onClick = { showAddAllDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .padding(end = 4.dp)
                        .testTag("franchise_add_all_button")
                ) {
                    Icon(Icons.Filled.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add All")
                }
            }
        }

        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(items, key = { it.key }) { item ->
                TmdbPosterCard(
                    item = item,
                    watchEntry = watchEntries[item.key],
                    width = 120.dp,
                    onClick = { onItemClick(item) }
                )
            }

            if (showLoadMore) {
                item(span = { GridItemSpan(3) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator()
                        } else {
                            Button(onClick = onLoadMore) {
                                Text("Load More")
                            }
                        }
                    }
                }
            }
            item(span = { GridItemSpan(3) }) { Spacer(modifier = Modifier.height(60.dp)) }
        }
    }

    if (showAddAllDialog && onAddAllToCollection != null) {
        AddAllToCollectionDialog(
            collectionTitle = displayTitle,
            count = items.size,
            customCollections = customCollections,
            onDismiss = { showAddAllDialog = false },
            onConfirm = { status, existingId, newName ->
                onAddAllToCollection(status, existingId, newName)
                showAddAllDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddAllToCollectionDialog(
    collectionTitle: String,
    count: Int,
    customCollections: List<CustomCollectionEntity>,
    onDismiss: () -> Unit,
    onConfirm: (WatchStatus, String?, String?) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var selectedStatus by remember { mutableStateOf(WatchStatus.PLAN_TO_WATCH) }
    var createNamedCollection by remember { mutableStateOf(true) }
    var newName by remember(collectionTitle) { mutableStateOf(collectionTitle) }
    var selectedExistingId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = {
            Text("Add All ($count movies)", color = colors.onSurface, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Watch Status", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        WatchStatus.WATCHED to "Watched",
                        WatchStatus.PLAN_TO_WATCH to "Watchlist",
                        WatchStatus.NONE to "None"
                    ).forEach { (status, label) ->
                        FilterChip(
                            selected = selectedStatus == status,
                            onClick = { selectedStatus = status },
                            label = { Text(label) }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            createNamedCollection = !createNamedCollection
                            if (createNamedCollection) selectedExistingId = null
                        }
                ) {
                    Checkbox(
                        checked = createNamedCollection,
                        onCheckedChange = {
                            createNamedCollection = it
                            if (it) selectedExistingId = null
                        }
                    )
                    Text("Save as a new collection", color = colors.onSurface, style = MaterialTheme.typography.bodyMedium)
                }

                if (createNamedCollection) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Collection name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else if (customCollections.isNotEmpty()) {
                    Text("Or pick an existing collection:", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        customCollections.forEach { col ->
                            FilterChip(
                                selected = selectedExistingId == col.id,
                                onClick = { selectedExistingId = if (selectedExistingId == col.id) null else col.id },
                                label = { Text(col.name) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val newCol = if (createNamedCollection) newName.trim().ifBlank { null } else null
                    val existing = if (!createNamedCollection) selectedExistingId else null
                    onConfirm(selectedStatus, existing, newCol)
                },
                enabled = selectedStatus != WatchStatus.NONE || (createNamedCollection && newName.isNotBlank()) || selectedExistingId != null
            ) {
                Text("Add All")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
