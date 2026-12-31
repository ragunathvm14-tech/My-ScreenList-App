package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CustomCollectionEntity
import com.example.data.WatchEntryEntity
import com.example.data.tmdb.MediaItem
import com.example.ui.AppUiState
import com.example.ui.components.SnowBuddiesIdleStrip
import com.example.ui.components.TmdbPosterCard
import com.example.ui.theme.CrimsonBanned
import com.example.ui.theme.EmeraldWatched
import com.example.ui.theme.LocalScreenlistDarkTheme

/**
 * Clean My Collection screen:
 * - No offline storage summary line under the header
 * - Only permanent default shelves: Watched, Watchlist, Movies, TV Series (no Edit/Delete icons)
 * - Created categories display their category name overlaid on the cover poster
 * - Single Edit button per custom collection opens Rename + Save + Delete inside the Edit dialog
 * - Category/genre-matched recommendations below
 */
@Composable
fun CollectionScreenV2(
    state: AppUiState,
    listState: LazyListState = rememberLazyListState(),
    onCreateCollection: (String, String) -> Unit,
    onRenameCollection: (CustomCollectionEntity, String) -> Unit,
    onDeleteCollection: (String) -> Unit,
    onRefreshRecommendations: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isDark = LocalScreenlistDarkTheme.current

    var titleFilter by remember { mutableStateOf("") }
    var showCreateColDialog by remember { mutableStateOf(false) }
    var editColTarget by remember { mutableStateOf<CustomCollectionEntity?>(null) }

    val matchesQuery: (MediaItem) -> Boolean = { item ->
        titleFilter.isBlank() || item.title.contains(titleFilter.trim(), ignoreCase = true)
    }

    val watchedItems = remember(state.watchedList, titleFilter) {
        state.watchedList.map { it.first }.filter(matchesQuery)
    }
    val watchlistItems = remember(state.watchlist, titleFilter) {
        state.watchlist.map { it.first }.filter(matchesQuery)
    }
    val savedMoviesFiltered = remember(state.savedMovies, titleFilter) {
        state.savedMovies.filter(matchesQuery)
    }
    val savedSeriesFiltered = remember(state.savedSeries, titleFilter) {
        state.savedSeries.filter(matchesQuery)
    }
    val categoryRecsFiltered = remember(state.categoryRecommendations, titleFilter) {
        state.categoryRecommendations.mapNotNull { shelf ->
            val items = shelf.items.filter(matchesQuery)
            if (items.isEmpty()) null else shelf.copy(items = items)
        }
    }
    val fallbackRecs = remember(state.recommendedItems, titleFilter) {
        state.recommendedItems.filter(matchesQuery)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            colors.primary.copy(alpha = if (isDark) 0.24f else 0.08f),
                            colors.background
                        ),
                        radius = 680f
                    )
                )
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 14.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Clean Header (no offline size line!) + Filter input
            item(key = "col_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column {
                        Text(
                            text = "MY LIBRARY",
                            color = colors.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "My Collection",
                            color = colors.onBackground,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    OutlinedTextField(
                        value = titleFilter,
                        onValueChange = { titleFilter = it },
                        placeholder = { Text("Filter by title", color = colors.onSurfaceVariant) },
                        trailingIcon = {
                            if (titleFilter.isNotEmpty()) {
                                IconButton(onClick = { titleFilter = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear", tint = colors.onSurfaceVariant)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedTextColor = colors.onSurface,
                            unfocusedTextColor = colors.onSurface,
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("collection_filter_input")
                    )

                    AnimatedVisibility(visible = titleFilter.isEmpty()) {
                        SnowBuddiesIdleStrip(
                            accentColor = colors.primary,
                            isDark = isDark
                        )
                    }
                }
            }

            // 1. Permanent Default Shelf: Watched
            item(key = "shelf_watched") {
                CleanPosterShelf(
                    title = "Watched",
                    count = watchedItems.size,
                    icon = Icons.Filled.CheckCircle,
                    iconTint = EmeraldWatched,
                    items = watchedItems,
                    watchEntries = state.watchEntriesMap,
                    emptyText = "Mark any movie or series as Watched and it appears here automatically.",
                    onItemClick = onItemClick
                )
            }

            // 2. Permanent Default Shelf: Watchlist
            item(key = "shelf_watchlist") {
                CleanPosterShelf(
                    title = "Watchlist",
                    count = watchlistItems.size,
                    icon = Icons.Filled.Bookmark,
                    iconTint = colors.primary,
                    items = watchlistItems,
                    watchEntries = state.watchEntriesMap,
                    emptyText = "Add movies or shows you want to watch — switching status to Watched moves them automatically.",
                    onItemClick = onItemClick
                )
            }

            // 3. Permanent Default Shelf: Movies
            item(key = "shelf_default_movies") {
                CleanPosterShelf(
                    title = "Movies",
                    count = savedMoviesFiltered.size,
                    icon = Icons.Filled.Movie,
                    iconTint = colors.primary,
                    items = savedMoviesFiltered,
                    watchEntries = state.watchEntriesMap,
                    emptyText = "Saved movies from your lists appear here automatically.",
                    onItemClick = onItemClick
                )
            }

            // 4. Permanent Default Shelf: TV Series
            item(key = "shelf_default_series") {
                CleanPosterShelf(
                    title = "TV Series",
                    count = savedSeriesFiltered.size,
                    icon = Icons.Filled.LiveTv,
                    iconTint = colors.primary,
                    items = savedSeriesFiltered,
                    watchEntries = state.watchEntriesMap,
                    emptyText = "Saved TV series from your lists appear here automatically.",
                    onItemClick = onItemClick
                )
            }

            // 5. Custom Collections (category name overlaid on cover poster + single Edit button)
            item(key = "custom_cols_heading") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Custom Collections (${state.customCollections.size})",
                        color = colors.onBackground,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { showCreateColDialog = true },
                        modifier = Modifier.testTag("add_custom_collection_icon")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Create custom collection",
                            tint = colors.primary
                        )
                    }
                }
            }

            if (state.customCollections.isEmpty()) {
                item(key = "no_custom_cols") {
                    EmptyShelfCard("Tap + above (or inside any movie's \"Add to My Collection\" sheet) to create your own named collection like \"Tamil Classics\" or \"Weekend Horror\".")
                }
            } else {
                // Poster-card preview strip with category name directly overlaid on each cover poster
                item(key = "custom_cols_cover_strip") {
                    val rowState = rememberLazyListState()
                    LazyRow(
                        state = rowState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.customCollections, key = { "cover_${it.id}" }) { collection ->
                            val items = remember(state.collectionItems, state.savedTitlesMap, collection.id) {
                                state.titlesForCollection(collection.id)
                            }
                            CustomCollectionCoverCard(
                                collection = collection,
                                coverUrl = items.firstOrNull()?.posterUrl,
                                count = items.size,
                                onEdit = { editColTarget = collection }
                            )
                        }
                    }
                }

                // Detailed shelf rows for each custom collection (single Edit button — no separate trash icon!)
                items(state.customCollections, key = { it.id }) { collection ->
                    val items = remember(state.collectionItems, state.savedTitlesMap, collection.id, titleFilter) {
                        state.titlesForCollection(collection.id).filter(matchesQuery)
                    }
                    CustomCollectionShelf(
                        collection = collection,
                        items = items,
                        watchEntries = state.watchEntriesMap,
                        onEdit = { editColTarget = collection },
                        onItemClick = onItemClick
                    )
                }
            }

            // 6. Same-Category Recommendations
            item(key = "recs_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Recommended by Category",
                                color = colors.onBackground,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Matched to the exact genres in your saved lists",
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    IconButton(onClick = onRefreshRecommendations) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh recommendations", tint = colors.primary)
                    }
                }
            }

            when {
                state.isRecsLoading -> {
                    item(key = "recs_loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = colors.primary, strokeWidth = 2.5.dp)
                        }
                    }
                }
                categoryRecsFiltered.isNotEmpty() -> {
                    items(categoryRecsFiltered, key = { it.id }) { catShelf ->
                        CleanPosterShelf(
                            title = catShelf.title,
                            count = catShelf.items.size,
                            icon = Icons.Filled.AutoAwesome,
                            iconTint = colors.primary,
                            items = catShelf.items,
                            watchEntries = state.watchEntriesMap,
                            emptyText = "",
                            onItemClick = onItemClick
                        )
                    }
                }
                fallbackRecs.isNotEmpty() -> {
                    item(key = "recs_fallback") {
                        CleanPosterShelf(
                            title = "More Like What You Saved",
                            count = fallbackRecs.size,
                            icon = Icons.Filled.AutoAwesome,
                            iconTint = colors.primary,
                            items = fallbackRecs,
                            watchEntries = state.watchEntriesMap,
                            emptyText = "",
                            onItemClick = onItemClick
                        )
                    }
                }
                else -> {
                    item(key = "recs_empty") {
                        EmptyShelfCard(
                            if (state.savedMovies.isEmpty() && state.savedSeries.isEmpty()) {
                                "Add a few movies or series (for example Feel-Good, Horror, or Fantasy) to get matching category recommendations."
                            } else {
                                "No recommendations loaded right now. Check internet & TMDB_API_KEY, then tap Refresh."
                            }
                        )
                    }
                }
            }
        }
    }

    if (showCreateColDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateColDialog = false },
            containerColor = colors.surface,
            title = { Text("Create Collection", color = colors.onSurface) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Collection Name (e.g. Feel-Good Picks)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCollection(name.trim(), desc.trim())
                        showCreateColDialog = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateColDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Combined Edit dialog: Rename + Save + Delete Collection inside Edit!
    editColTarget?.let { target ->
        var name by remember(target.id) { mutableStateOf(target.name) }
        var confirmDelete by remember(target.id) { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { editColTarget = null },
            containerColor = colors.surface,
            title = { Text("Edit Collection", color = colors.onSurface, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Collection Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider(color = colors.outlineVariant)
                    if (!confirmDelete) {
                        OutlinedButton(
                            onClick = { confirmDelete = true },
                            border = BorderStroke(1.dp, CrimsonBanned.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("edit_dialog_delete_collection_button")
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = CrimsonBanned, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete Collection", color = CrimsonBanned, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Delete \"${target.name}\"? Your saved Watched/Watchlist items stay intact.",
                                color = CrimsonBanned,
                                style = MaterialTheme.typography.bodySmall
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { confirmDelete = false },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Keep") }
                                Button(
                                    onClick = {
                                        onDeleteCollection(target.id)
                                        editColTarget = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonBanned, contentColor = Color.White),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) { Text("Delete") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameCollection(target, name.trim())
                        editColTarget = null
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editColTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CustomCollectionCoverCard(
    collection: CustomCollectionEntity,
    coverUrl: String?,
    count: Int,
    onEdit: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .width(128.dp)
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceVariant)
            .clickable(onClick = onEdit)
    ) {
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = collection.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(colors.primaryContainer, colors.surfaceVariant)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.CollectionsBookmark,
                    contentDescription = null,
                    tint = colors.primary.copy(alpha = 0.7f),
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        // Dark gradient scrim for legible category name overlaid directly on poster
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to Color.Transparent,
                            0.45f to Color.Black.copy(alpha = 0.15f),
                            1.0f to Color.Black.copy(alpha = 0.88f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = collection.name,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
            Text(
                text = "$count title${if (count == 1) "" else "s"} • Tap to edit",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 10.5.sp
            )
        }
    }
}

@Composable
private fun CleanPosterShelf(
    title: String,
    count: Int,
    icon: ImageVector,
    iconTint: Color,
    items: List<MediaItem>,
    watchEntries: Map<String, WatchEntryEntity>,
    emptyText: String,
    onItemClick: (MediaItem) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
            Text(
                text = title,
                color = colors.onBackground,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "($count)",
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.labelLarge
            )
        }

        if (items.isEmpty()) {
            if (emptyText.isNotBlank()) EmptyShelfCard(emptyText)
        } else {
            val rowState = rememberLazyListState()
            LazyRow(
                state = rowState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { "${title}_${it.key}" }) { item ->
                    Column(modifier = Modifier.width(114.dp)) {
                        TmdbPosterCard(
                            item = item,
                            watchEntry = watchEntries[item.key],
                            width = 114.dp,
                            onClick = { onItemClick(item) }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.title,
                            color = colors.onBackground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomCollectionShelf(
    collection: CustomCollectionEntity,
    items: List<MediaItem>,
    watchEntries: Map<String, WatchEntryEntity>,
    onEdit: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.CollectionsBookmark, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = collection.name,
                    color = colors.onBackground,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text("(${items.size})", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit ${collection.name}", tint = colors.primary, modifier = Modifier.size(20.dp))
            }
        }

        if (items.isEmpty()) {
            EmptyShelfCard("Open any title and tap \"Add to My Collection\" to add it to ${collection.name}.")
        } else {
            val rowState = rememberLazyListState()
            LazyRow(
                state = rowState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { "${collection.id}_${it.key}" }) { item ->
                    Column(modifier = Modifier.width(114.dp)) {
                        TmdbPosterCard(
                            item = item,
                            watchEntry = watchEntries[item.key],
                            width = 114.dp,
                            onClick = { onItemClick(item) }
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.title,
                            color = colors.onBackground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyShelfCard(text: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = text,
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(14.dp)
        )
    }
}
