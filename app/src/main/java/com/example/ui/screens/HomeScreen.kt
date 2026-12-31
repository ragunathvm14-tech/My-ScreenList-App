package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.tmdb.HomeCategorySpec
import com.example.data.tmdb.MediaItem
import com.example.ui.AppUiState
import com.example.ui.HomeShelfState
import com.example.ui.HomeTypeFilter
import com.example.ui.components.TmdbPosterCard
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

/**
 * Dense JioHotstar-inspired Home feed matching the 5 attached screenshots:
 * - Zero "Banned in India" at the top
 * - Tight 3-up peeking horizontal poster carousels with native language tags & badges
 * - Tap any category header to open full paginated movie list
 * - Floating frosted [ TV | Movies | All | ^ ] pill bar + quick search button
 */
@Composable
fun HomeScreen(
    state: AppUiState,
    onTypeFilterChange: (HomeTypeFilter) -> Unit,
    onCategoryClick: (HomeCategorySpec) -> Unit,
    onItemClick: (MediaItem) -> Unit,
    onQuickSearchClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0C12))
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(top = 10.dp, bottom = 140.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Minimal brand header matching Screenshot 5 star vibe
            item(key = "home_brand") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "My Screenlist",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        )
                    }
                    IconButton(onClick = onRetry, modifier = Modifier.testTag("home_refresh_button")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh TMDB feeds", tint = Color.White.copy(alpha = 0.8f))
                    }
                }
            }

            // Friendly setup card if TMDB_API_KEY isn't configured in AI Studio Secrets
            if (!state.isApiKeyConfigured || state.homeError != null) {
                item(key = "tmdb_notice") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1A1E2E),
                        border = BorderStroke(1.dp, Color(0xFF3B4363)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (!state.isApiKeyConfigured) "Connect TMDB API Key" else "TMDB Connection Issue",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = state.homeError
                                    ?: "Add TMDB_API_KEY in the AI Studio Secrets panel to stream real posters, trailers, OTT availability, and collections.",
                                color = Color(0xFFCBD5E1),
                                style = MaterialTheme.typography.bodySmall
                            )
                            Button(onClick = onRetry) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }

            if (state.isHomeLoading && state.homeShelves.all { it.items.isEmpty() }) {
                item(key = "home_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 80.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // All category carousels (left-to-right peeking 3-column rows!)
            items(state.homeShelves, key = { it.spec.id }) { shelf ->
                HomeCarouselRow(
                    shelf = shelf,
                    state = state,
                    onCategoryClick = { onCategoryClick(shelf.spec) },
                    onItemClick = onItemClick
                )
            }
        }

        // Floating frosted pill switcher hovering above Bottom Navigation (exact match to Screenshots 1-3!)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xCC24293D),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                shadowElevation = 10.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    HomeTypeFilter.entries.forEachIndexed { idx, filter ->
                        val selected = state.homeTypeFilter == filter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onTypeFilterChange(filter) }
                                .background(if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("home_pill_${filter.name.lowercase()}")
                        ) {
                            Text(
                                text = filter.label,
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.68f),
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                        if (idx < HomeTypeFilter.entries.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(14.dp)
                                    .background(Color.White.copy(alpha = 0.18f))
                            )
                        }
                    }
                    IconButton(
                        onClick = { scope.launch { listState.animateScrollToItem(0) } },
                        modifier = Modifier.testTag("scroll_top_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowUp,
                            contentDescription = "Scroll to top",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Glowing circular quick-search button matching Screenshot 1/2/3 right orb
            Surface(
                onClick = onQuickSearchClick,
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.65f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("floating_quick_search_button")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1D4ED8), Color(0xFF7C3AED))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Quick search",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeCarouselRow(
    shelf: HomeShelfState,
    state: AppUiState,
    onCategoryClick: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    if (!shelf.isLoading && shelf.items.isEmpty()) return
    val rowState = rememberLazyListState()
    val snap = rememberSnapFlingBehavior(rowState)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onCategoryClick)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = shelf.spec.title,
                color = Color.White,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "See all ${shelf.spec.title}",
                tint = Color.White.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        LazyRow(
            state = rowState,
            flingBehavior = snap,
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            if (shelf.isLoading && shelf.items.isEmpty()) {
                items(4) {
                    Box(
                        modifier = Modifier
                            .width(114.dp)
                            .height(171.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF181C28))
                    )
                }
            } else {
                items(shelf.items, key = { "${shelf.spec.id}_${it.key}" }) { item ->
                    TmdbPosterCard(
                        item = item,
                        watchEntry = state.watchEntriesMap[item.key],
                        width = 114.dp,
                        onClick = { onItemClick(item) }
                    )
                }
            }
        }
    }
}
