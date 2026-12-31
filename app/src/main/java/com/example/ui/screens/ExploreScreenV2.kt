package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.example.data.tmdb.FranchiseCollectionResult
import com.example.data.tmdb.HomeCategorySpec
import com.example.data.tmdb.MediaItem
import com.example.data.tmdb.OttCatalog
import com.example.data.tmdb.OttPlatformSpec
import com.example.data.tmdb.TmdbGenres
import com.example.data.tmdb.TmdbLanguages
import com.example.model.WatchStatus
import com.example.ui.AppUiState
import com.example.ui.ExploreMode
import com.example.ui.HomeShelfState
import com.example.ui.SearchFilterState
import com.example.ui.components.OttBrandIcon
import com.example.ui.theme.GoldRating
import com.example.ui.theme.LocalScreenlistDarkTheme

/**
 * Premium Explore screen:
 * - Preserves scroll position across Detail, CategoryGrid & OTT Hub navigation via hoisted [listState]
 * - Playful animated Snow Buddies appear when search box is empty (concise copy, zero clutter)
 * - OTT Platforms Hub (Netflix, JioHotstar, Prime Video, Apple TV+, SonyLIV, ZEE5, Sun NXT, aha)
 * - Smooth right-to-left horizontal LazyRow carousels with "More →" opening the full 3-column grid
 * - Movies / TV series / Franchises selector strictly governs both browsing and search
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreenV2(
    state: AppUiState,
    listState: LazyListState = rememberLazyListState(),
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onApplyFilters: (SearchFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onExploreModeChange: (ExploreMode) -> Unit,
    onCategoryClick: (HomeCategorySpec) -> Unit,
    onFranchiseClick: (FranchiseCollectionResult) -> Unit,
    onOttClick: (OttPlatformSpec) -> Unit = {},
    onAddAllFranchise: (FranchiseCollectionResult, WatchStatus, String?, String?) -> Unit = { _, _, _, _ -> },
    onItemClick: (MediaItem) -> Unit,
    onRetry: () -> Unit,
    onLoadMoreSearch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isDark = LocalScreenlistDarkTheme.current
    val mode = state.exploreMode

    var showFilterSheet by remember { mutableStateOf(false) }
    var addAllTargetFranchise by remember { mutableStateOf<FranchiseCollectionResult?>(null) }

    val isSearchMode = state.searchQuery.isNotBlank() || state.searchFilters.activeCount > 0

    val searchPlaceholder = when (mode) {
        ExploreMode.MOVIES -> "Search movies"
        ExploreMode.TV -> "Search TV series"
        ExploreMode.ANIME_CARTOONS -> "Search anime & cartoons"
        ExploreMode.FRANCHISES -> "Search franchises"
    }

    val density = LocalDensity.current
    var isSearchHeaderVisible by remember { mutableStateOf(true) }
    var searchHeaderHeightPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(listState) {
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collect { (idx, off) ->
                if (idx == 0 && off <= 28) {
                    isSearchHeaderVisible = true
                } else {
                    val movedDown = idx > prevIndex || (idx == prevIndex && off - prevOffset > 10)
                    val movedUp = idx < prevIndex || (idx == prevIndex && prevOffset - off > 10)
                    if (movedDown && (idx > 0 || off > 90)) {
                        isSearchHeaderVisible = false
                    } else if (movedUp) {
                        isSearchHeaderVisible = true
                    }
                }
                prevIndex = idx
                prevOffset = off
            }
    }

    val headerTopDp = if (searchHeaderHeightPx > 0) {
        with(density) { searchHeaderHeightPx.toDp() }
    } else {
        132.dp
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            colors.primary.copy(alpha = if (isDark) 0.34f else 0.1f),
                            colors.secondary.copy(alpha = if (isDark) 0.12f else 0.04f),
                            colors.background
                        ),
                        radius = 760f
                    )
                )
        )

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = headerTopDp + 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Punchy Hero Header
            item(key = "explore_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = colors.onBackground)) { append("Find your next ") }
                            withStyle(SpanStyle(color = colors.primary)) { append("great watch.") }
                        },
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.6).sp
                    )
                }
            }

            // OTT Platforms Hub (replaces old "Explore / Movie discovery" heading!)
            if (!isSearchMode) {
                item(key = "ott_hub_strip") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "OTT Platforms",
                                color = colors.onBackground,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            IconButton(onClick = onRetry) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Refresh", tint = colors.primary, modifier = Modifier.size(20.dp))
                            }
                        }

                        val ottRowState = rememberLazyListState()
                        LazyRow(
                            state = ottRowState,
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(OttCatalog.PLATFORMS, key = { "ott_${it.id}" }) { platform ->
                                OttBrandIcon(
                                    platform = platform,
                                    logoUrl = state.ottProviderLogos[platform.id],
                                    size = 58.dp,
                                    onClick = { onOttClick(platform) }
                                )
                            }
                        }
                    }
                }
            }

            // Connection notice only if an actual online fetch error occurred
            if (state.homeError != null) {
                item(key = "catalog_error_notice") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = state.homeError,
                                color = colors.onSurface,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Button(onClick = onRetry) { Text("Retry") }
                        }
                    }
                }
            }

            when {
                // FRANCHISES
                mode == ExploreMode.FRANCHISES -> {
                    val loading = if (isSearchMode) state.isSearching else state.isFranchisesLoading
                    val list = if (isSearchMode) state.franchiseSearchResults else state.curatedFranchises

                    if (loading) {
                        item(key = "franchise_loading") {
                            Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = colors.primary)
                            }
                        }
                    } else if (list.isEmpty()) {
                        item(key = "franchise_empty") {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("No matching franchises", color = colors.onBackground, style = MaterialTheme.typography.titleMedium)
                                    if (isSearchMode) {
                                        TextButton(onClick = onClearSearch) { Text("Show all", color = colors.primary) }
                                    }
                                }
                            }
                        }
                    } else {
                        items(list, key = { "franchise_${it.id}" }) { franchise ->
                            FranchiseCarouselShelf(
                                franchise = franchise,
                                onOpenFranchise = { onFranchiseClick(franchise) },
                                onAddAll = { addAllTargetFranchise = franchise },
                                onItemClick = onItemClick
                            )
                        }
                    }
                }

                // SEARCH RESULTS
                isSearchMode -> {
                    if (state.isSearching) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = colors.primary)
                            }
                        }
                    } else if (state.searchResults.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("No results", color = colors.onBackground, style = MaterialTheme.typography.titleMedium)
                                    TextButton(onClick = { onClearSearch(); onClearFilters() }) {
                                        Text("Reset", color = colors.primary)
                                    }
                                }
                            }
                        }
                    } else {
                        item(key = "search_result_count") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${state.searchResults.size}${if (state.hasMoreSearchResults) "+" else ""} results found",
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (state.searchFilters.activeCount > 0) {
                                    TextButton(onClick = onClearFilters, contentPadding = PaddingValues(horizontal = 6.dp)) {
                                        Text("Clear filters", color = colors.primary, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                        val rows = state.searchResults.chunked(3)
                        items(rows) { trio ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                trio.forEach { item ->
                                    Column(modifier = Modifier.weight(1f)) {
                                        PosterThumb(item = item, isAdult = false, onClick = { onItemClick(item) })
                                        Spacer(modifier = Modifier.height(5.dp))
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
                                repeat(3 - trio.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }
                        if (state.hasMoreSearchResults || state.isLoadingMoreSearch) {
                            item(key = "search_load_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (state.isLoadingMoreSearch) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                strokeWidth = 2.dp,
                                                color = colors.primary
                                            )
                                            Text("Loading more titles…", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = onLoadMoreSearch,
                                            border = BorderStroke(1.dp, colors.primary),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("search_load_more_button")
                                        ) {
                                            Text("Load More Results", color = colors.primary, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // NORMAL BROWSE: Smooth horizontal right-to-left carousels + "More →" button
                else -> {
                    items(state.homeShelves, key = { "${mode.name}_${it.spec.id}" }) { shelf ->
                        ExploreCarouselRow(
                            shelf = shelf,
                            onCategoryClick = { onCategoryClick(shelf.spec) },
                            onItemClick = onItemClick
                        )
                    }
                }
            }
        }

        // Quick-return floating Search Bar + Mode Selector Pills (hides on scroll down, immediately returns on ANY scroll up!)
        AnimatedVisibility(
            visible = isSearchHeaderVisible,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Surface(
                color = colors.background.copy(alpha = 0.96f),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        if (coords.size.height > 0) {
                            searchHeaderHeightPx = coords.size.height
                        }
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        var searchText by remember(state.searchQuery) { mutableStateOf(state.searchQuery) }
                        OutlinedTextField(
                            value = searchText,
                            onValueChange = { newVal ->
                                searchText = newVal
                                onQueryChange(newVal)
                            },
                            placeholder = {
                                Text(
                                    searchPlaceholder,
                                    color = colors.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            trailingIcon = {
                                if (state.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = onClearSearch) {
                                        Icon(Icons.Filled.Close, contentDescription = "Clear", tint = colors.onSurfaceVariant)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surface,
                                unfocusedContainerColor = colors.surface,
                                focusedTextColor = colors.onSurface,
                                unfocusedTextColor = colors.onSurface,
                                focusedBorderColor = colors.primary,
                                unfocusedBorderColor = colors.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("explore_search_input")
                        )

                        Button(
                            onClick = onSubmitSearch,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("explore_search_button")
                        ) {
                            Text("Go", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }

                        if (mode != ExploreMode.FRANCHISES) {
                            Surface(
                                onClick = { showFilterSheet = true },
                                shape = RoundedCornerShape(14.dp),
                                color = if (state.searchFilters.activeCount > 0) colors.primaryContainer else colors.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (state.searchFilters.activeCount > 0) colors.primary else colors.outlineVariant
                                ),
                                modifier = Modifier
                                    .size(54.dp)
                                    .testTag("explore_filter_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BadgedBox(
                                        badge = {
                                            if (state.searchFilters.activeCount > 0) {
                                                Badge(containerColor = colors.primary) {
                                                    Text("${state.searchFilters.activeCount}", color = colors.onPrimary)
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.GridView, contentDescription = "Filters", tint = colors.onSurface)
                                    }
                                }
                            }
                        }
                    }

                    // Mode Selector Pills: Movies | TV series | Anime & Cartoons | Franchises
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExploreMode.entries.forEach { pill ->
                            val selected = mode == pill
                            Surface(
                                onClick = { onExploreModeChange(pill) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.primary else colors.surface,
                                border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("pill_${pill.name.lowercase()}")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                ) {
                                    Text(
                                        text = pill.label,
                                        color = if (selected) colors.onPrimary else colors.onSurface,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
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
            containerColor = colors.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp)
            ) {
                Text("Filter ${mode.label}", color = colors.onSurface, style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Content Type", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbGenres.contentTypeOptions.forEach { typeLabel ->
                            FilterChip(
                                selected = draft.contentType == typeLabel,
                                onClick = { draft = draft.copy(contentType = typeLabel) },
                                label = { Text(typeLabel) }
                            )
                        }
                    }
                    Text("Special Category", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbGenres.specialStatusOptions.forEach { special ->
                            FilterChip(
                                selected = draft.specialStatus == special,
                                onClick = { draft = draft.copy(specialStatus = special) },
                                label = { Text(special) }
                            )
                        }
                    }
                    Text("Sort By", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbGenres.sortOptions.forEach { (label, key) ->
                            FilterChip(
                                selected = draft.sortBy == key,
                                onClick = { draft = draft.copy(sortBy = key) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text("Release Era", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbGenres.releaseEraOptions.forEach { era ->
                            FilterChip(
                                selected = draft.releaseEra == era,
                                onClick = { draft = draft.copy(releaseEra = era) },
                                label = { Text(era) }
                            )
                        }
                    }
                    Text("Original Language", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbLanguages.filterOptions.forEach { (label, iso) ->
                            FilterChip(selected = draft.languageIso == iso, onClick = { draft = draft.copy(languageIso = iso) }, label = { Text(label) })
                        }
                    }
                    Text("Dubbed / Available Language", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbLanguages.filterOptions.forEach { (label, iso) ->
                            FilterChip(selected = draft.dubbedLanguageIso == iso, onClick = { draft = draft.copy(dubbedLanguageIso = iso) }, label = { Text(label) })
                        }
                    }
                    Text("Rating", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbGenres.ageRatingOptions.forEach { tier ->
                            FilterChip(selected = draft.ageRating == tier, onClick = { draft = draft.copy(ageRating = tier) }, label = { Text(tier) })
                        }
                    }
                    Text("OTT Platform", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbGenres.ottFilterOptions.forEach { (label, id) ->
                            FilterChip(selected = draft.ottProviderId == id, onClick = { draft = draft.copy(ottProviderId = id) }, label = { Text(label) })
                        }
                    }
                    Text("Genre", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TmdbGenres.movieFilterOptions.forEach { (label, id) ->
                            FilterChip(selected = draft.genreId == id, onClick = { draft = draft.copy(genreId = id) }, label = { Text(label) })
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = { onClearFilters(); showFilterSheet = false }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Clear") }
                    Button(
                        onClick = { onApplyFilters(draft); showFilterSheet = false },
                        modifier = Modifier.weight(1.3f).height(48.dp)
                    ) { Text("Apply") }
                }
            }
        }
    }

    addAllTargetFranchise?.let { franchise ->
        AddAllToCollectionDialog(
            collectionTitle = franchise.name,
            count = franchise.parts.size,
            customCollections = state.customCollections,
            onDismiss = { addAllTargetFranchise = null },
            onConfirm = { status, existingId, newName ->
                onAddAllFranchise(franchise, status, existingId, newName)
                addAllTargetFranchise = null
            }
        )
    }
}

@Composable
private fun PosterThumb(
    item: MediaItem,
    isAdult: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(2f / 3f)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceVariant)
            .clickable(onClick = onClick)
    ) {
        if (!item.posterUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = item.posterUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    PosterFallbackCard(item = item)
                },
                error = {
                    PosterFallbackCard(item = item)
                }
            )
        } else {
            PosterFallbackCard(item = item)
        }
        if (item.rating > 0) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = GoldRating, modifier = Modifier.size(10.dp))
                    Text("%.1f".format(item.rating), color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PosterFallbackCard(item: MediaItem) {
    val seed = kotlin.math.abs(item.title.hashCode())
    val palette = listOf(
        Color(0xFF1A233A) to Color(0xFF0E1424),
        Color(0xFF2B192E) to Color(0xFF140D18),
        Color(0xFF162C2B) to Color(0xFF0B181A),
        Color(0xFF2F2316) to Color(0xFF17110B),
        Color(0xFF1C2733) to Color(0xFF0D141C)
    )[seed % 5]
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.first, palette.second)))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Movie,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.35f),
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = item.title,
                color = Color.White.copy(alpha = 0.90f),
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            if (item.year.isNotBlank()) {
                Text(
                    text = item.year,
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 9.5.sp
                )
            }
        }
    }
}

@Composable
private fun FranchiseCarouselShelf(
    franchise: FranchiseCollectionResult,
    onOpenFranchise: () -> Unit,
    onAddAll: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val rowState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).clickable(onClick = onOpenFranchise)) {
                Text(
                    text = franchise.name,
                    color = colors.onBackground,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${franchise.parts.size} parts",
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onAddAll) {
                    Icon(Icons.Filled.LibraryAdd, contentDescription = "Add all movies in ${franchise.name}", tint = colors.primary)
                }
                TextButton(onClick = onOpenFranchise, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("More", color = colors.primary, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "View all", tint = colors.primary, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (franchise.parts.isNotEmpty()) {
            LazyRow(
                state = rowState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(franchise.parts, key = { "fp_${franchise.id}_${it.key}" }) { part ->
                    Column(modifier = Modifier.width(114.dp)) {
                        PosterThumb(item = part, isAdult = false, onClick = { onItemClick(part) })
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = part.title,
                            color = colors.onBackground,
                            fontSize = 11.5.sp,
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
private fun ExploreCarouselRow(
    shelf: HomeShelfState,
    onCategoryClick: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    if (!shelf.isLoading && shelf.items.isEmpty()) return
    val colors = MaterialTheme.colorScheme
    val rowState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCategoryClick)
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = shelf.spec.title,
                color = colors.onBackground,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCategoryClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text("More", color = colors.primary, fontWeight = FontWeight.SemiBold)
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "See more", tint = colors.primary, modifier = Modifier.size(18.dp))
            }
        }

        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (shelf.isLoading && shelf.items.isEmpty()) {
                items(4) {
                    Box(
                        modifier = Modifier
                            .width(114.dp)
                            .height(171.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceVariant)
                    )
                }
            } else {
                items(shelf.items, key = { "${shelf.spec.id}_${it.key}" }) { item ->
                    Column(modifier = Modifier.width(114.dp)) {
                        PosterThumb(
                            item = item,
                            isAdult = shelf.spec.isAdultCategory,
                            onClick = { onItemClick(item) }
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Text(
                            text = item.title,
                            color = colors.onBackground,
                            fontSize = 11.5.sp,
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
