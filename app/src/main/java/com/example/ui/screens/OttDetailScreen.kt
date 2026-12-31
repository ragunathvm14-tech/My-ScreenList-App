package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.tmdb.MediaItem
import com.example.data.tmdb.OttHubData
import com.example.data.tmdb.OttPlatformSpec
import com.example.ui.components.MiniReelSparkle
import com.example.ui.components.OttBrandIcon
import com.example.ui.theme.GoldRating

/**
 * Branded OTT Hub Screen (Netflix, JioHotstar, Prime Video, Apple TV+, SonyLIV, ZEE5, Sun NXT, aha)
 * Displays Top 10 ranked titles + Popular Movies + TV Series + Tamil Picks + Horror & Thrillers
 * strictly filtered to that OTT platform.
 */
@Composable
fun OttDetailScreen(
    platform: OttPlatformSpec,
    hubData: OttHubData?,
    logoUrl: String? = null,
    isLoading: Boolean,
    errorText: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    BackHandler(onBack = onBack)
    val colors = MaterialTheme.colorScheme
    val brandAccent = Color(platform.accentHex)
    val brandSecondary = Color(platform.secondaryHex)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Brand-colored top halo
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            brandAccent.copy(alpha = 0.42f),
                            brandSecondary.copy(alpha = 0.16f),
                            colors.background
                        )
                    )
                )
        )

        LazyColumn(
            contentPadding = PaddingValues(bottom = 44.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Header
            item(key = "ott_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    OttBrandIcon(
                        platform = platform,
                        logoUrl = logoUrl,
                        size = 44.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = platform.name,
                            color = colors.onBackground,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Streaming hub • Top 10 & catalogs",
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            when {
                isLoading -> {
                    item(key = "ott_loading") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = brandAccent)
                            MiniReelSparkle(accentColor = brandAccent)
                        }
                    }
                }
                !errorText.isNullOrBlank() || hubData == null -> {
                    item(key = "ott_error") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(errorText ?: "Could not load ${platform.name}", color = colors.onSurfaceVariant)
                            Button(onClick = onRetry) { Text("Retry") }
                        }
                    }
                }
                else -> {
                    if (hubData.top10Movies.isNotEmpty()) {
                        item(key = "ott_top10") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Top 10 on ${platform.name}",
                                    color = colors.onBackground,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                val rowState = rememberLazyListState()
                                LazyRow(
                                    state = rowState,
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    itemsIndexed(hubData.top10Movies, key = { _, it -> "top_${it.key}" }) { idx, item ->
                                        Box(
                                            modifier = Modifier
                                                .width(142.dp)
                                                .clickable { onItemClick(item) }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.CenterEnd)
                                                    .width(114.dp)
                                                    .aspectRatio(2f / 3f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(colors.surfaceVariant)
                                            ) {
                                                AsyncImage(
                                                    model = item.posterUrl,
                                                    contentDescription = item.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Text(
                                                text = "${idx + 1}",
                                                color = brandAccent,
                                                fontSize = 58.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier
                                                    .align(Alignment.BottomStart)
                                                    .offset(x = (-2).dp, y = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (hubData.tamilPicks.isNotEmpty()) {
                        item(key = "ott_tamil") {
                            OttHorizontalRow("Tamil on ${platform.name}", hubData.tamilPicks, brandAccent, onItemClick)
                        }
                    }
                    if (hubData.popularMovies.isNotEmpty()) {
                        item(key = "ott_movies") {
                            OttHorizontalRow("Top Rated Movies", hubData.popularMovies, brandAccent, onItemClick)
                        }
                    }
                    if (hubData.popularSeries.isNotEmpty()) {
                        item(key = "ott_series") {
                            OttHorizontalRow("Popular TV Series", hubData.popularSeries, brandAccent, onItemClick)
                        }
                    }
                    if (hubData.horrorThrillers.isNotEmpty()) {
                        item(key = "ott_thrillers") {
                            OttHorizontalRow("Horror & Thrillers", hubData.horrorThrillers, brandAccent, onItemClick)
                        }
                    }
                    if (hubData.top10Movies.isEmpty() && hubData.popularMovies.isEmpty() && hubData.popularSeries.isEmpty()) {
                        item(key = "ott_empty") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MiniReelSparkle(accentColor = brandAccent)
                                Text("No regional TMDB listings yet", color = colors.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OttHorizontalRow(
    title: String,
    items: List<MediaItem>,
    accent: Color,
    onItemClick: (MediaItem) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val rowState = rememberLazyListState()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            color = colors.onBackground,
            fontSize = 17.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        LazyRow(
            state = rowState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items, key = { "${title}_${it.key}" }) { item ->
                Column(modifier = Modifier.width(114.dp).clickable { onItemClick(item) }) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceVariant)
                    ) {
                        AsyncImage(
                            model = item.posterUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (item.rating > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.72f),
                                border = BorderStroke(0.5.dp, accent.copy(alpha = 0.7f)),
                                modifier = Modifier.align(Alignment.TopEnd).padding(5.dp)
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
