package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.tmdb.MediaItem
import com.example.data.tmdb.TmdbGenres
import com.example.data.tmdb.TmdbLanguages
import com.example.ui.AppUiState
import com.example.ui.HomeTypeFilter
import com.example.ui.SearchFilterState
import com.example.ui.components.TmdbPosterCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: AppUiState,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onTypeChange: (HomeTypeFilter) -> Unit,
    onApplyFilters: (SearchFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onItemClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterSheet by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0C12))
            .padding(top = 12.dp)
    ) {
        // Single clean search bar + Search button + Hidden Filter icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text("Movies, shows & more...", color = Color(0xFF94A3B8)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Color.White) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = Color.White)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFF171B26),
                    unfocusedContainerColor = Color(0xFF171B26),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color(0xFF283044)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("tmdb_search_input")
            )

            Surface(
                onClick = onSearch,
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(50.dp)
                    .testTag("tmdb_search_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }

            Surface(
                onClick = { showFilterSheet = true },
                shape = RoundedCornerShape(14.dp),
                color = if (state.searchFilters.activeCount > 0) MaterialTheme.colorScheme.primaryContainer else Color(0xFF171B26),
                border = BorderStroke(1.dp, if (state.searchFilters.activeCount > 0) MaterialTheme.colorScheme.primary else Color(0xFF283044)),
                modifier = Modifier
                    .size(50.dp)
                    .testTag("tmdb_filter_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    BadgedBox(
                        badge = {
                            if (state.searchFilters.activeCount > 0) {
                                Badge { Text("${state.searchFilters.activeCount}") }
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = "Filters", tint = Color.White)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Movies / TV Series / All selector pills
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HomeTypeFilter.entries.forEach { mode ->
                FilterChip(
                    selected = state.searchTypeFilter == mode,
                    onClick = { onTypeChange(mode) },
                    label = { Text(mode.label) }
                )
            }
        }

        if (state.searchError != null) {
            Text(
                text = state.searchError,
                color = Color(0xFFFB7185),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        when {
            state.isSearching -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.searchResults.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = Color(0xFF475569), modifier = Modifier.size(48.dp))
                        Text(
                            text = "Search any movie or series worldwide via TMDB",
                            color = Color(0xFF94A3B8),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Tap the Filter icon for language, genre, OTT & rating",
                            color = Color(0xFF64748B),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.searchResults, key = { it.key }) { item ->
                        TmdbPosterCard(
                            item = item,
                            watchEntry = state.watchEntriesMap[item.key],
                            width = 120.dp,
                            onClick = { onItemClick(item) }
                        )
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draft by remember(state.searchFilters) { mutableStateOf(state.searchFilters) }

        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = sheetState,
            containerColor = Color(0xFF141824)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp)
            ) {
                Text("Filters", color = Color.White, style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Original language, Genre, OTT platform & Rating",
                    color = Color(0xFF94A3B8),
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Original Language", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbLanguages.filterOptions.forEach { (label, iso) ->
                            FilterChip(
                                selected = draft.languageIso == iso,
                                onClick = { draft = draft.copy(languageIso = iso) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("Rating", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbGenres.ageRatingOptions.forEach { tier ->
                            FilterChip(
                                selected = draft.ageRating == tier,
                                onClick = { draft = draft.copy(ageRating = tier) },
                                label = { Text(tier) }
                            )
                        }
                    }

                    Text("OTT Platform", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbGenres.ottFilterOptions.forEach { (label, id) ->
                            FilterChip(
                                selected = draft.ottProviderId == id,
                                onClick = { draft = draft.copy(ottProviderId = id) },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("Genre", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbGenres.movieFilterOptions.forEach { (label, id) ->
                            FilterChip(
                                selected = draft.genreId == id,
                                onClick = { draft = draft.copy(genreId = id) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            onClearFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) { Text("Clear") }
                    Button(
                        onClick = {
                            onApplyFilters(draft)
                            showFilterSheet = false
                        },
                        modifier = Modifier.weight(1.3f).height(48.dp)
                    ) { Text("Apply") }
                }
            }
        }
    }
}
