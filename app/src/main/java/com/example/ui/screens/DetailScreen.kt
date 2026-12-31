package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CollectionItemEntity
import com.example.data.CustomCollectionEntity
import com.example.data.EpisodeProgressEntity
import com.example.data.WatchEntryEntity
import com.example.data.tmdb.MediaItem
import com.example.data.tmdb.OttProvider
import com.example.data.tmdb.RichMediaDetail
import com.example.data.tmdb.TmdbEpisodeDto
import com.example.data.tmdb.TmdbMediaType
import com.example.model.WatchStatus
import com.example.ui.components.MovieAtmosphere
import com.example.ui.components.TmdbPosterCard
import com.example.ui.theme.EmeraldWatched
import com.example.ui.theme.GoldRating
import com.example.ui.theme.LocalScreenlistDarkTheme
import java.net.URLEncoder

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    detail: RichMediaDetail,
    isLoading: Boolean,
    errorText: String?,
    watchEntry: WatchEntryEntity?,
    customCollections: List<CustomCollectionEntity>,
    collectionItems: List<CollectionItemEntity>,
    episodeProgress: List<EpisodeProgressEntity>,
    seasonEpisodes: List<TmdbEpisodeDto>,
    onBack: () -> Unit,
    onSelectItem: (MediaItem) -> Unit,
    onSelectSeason: (Int) -> Unit,
    onToggleEpisode: (Int, Int, Boolean) -> Unit,
    onSaveMemberships: (WatchStatus, Set<String>, Boolean) -> Unit,
    onCreateCollection: (String) -> Unit,
    offlineSaveEnabled: Boolean = false,
    onToggleOfflineSave: (Boolean) -> Unit = {},
    onSaveManualCutout: (MediaItem, Bitmap) -> Unit = { _, _ -> }
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val item = detail.item
    val colors = MaterialTheme.colorScheme
    val atmosphere = remember(item.title, detail.genres, item.genreIds) {
        MovieAtmosphere.detect(item.title, detail.genres, item.genreIds)
    }

    var showCollectionSheet by remember { mutableStateOf(false) }
    var activeSeasonNum by remember(item.tmdbId, detail.seasons) {
        mutableIntStateOf(detail.seasons.firstOrNull()?.seasonNumber ?: 1)
    }

    val openUrl: (String) -> Unit = { url ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    val currentStatus = WatchStatus.fromId(watchEntry?.status)
    val currentCollectionIds = remember(collectionItems, item.key) {
        collectionItems.filter { it.titleId == item.key }.map { it.collectionId }.toSet()
    }
    val watchedEpKeys = remember(episodeProgress, item.key) {
        episodeProgress.filter { it.titleId == item.key && it.isWatched }
            .map { "${it.seasonNumber}-${it.episodeNumber}" }.toSet()
    }

    val isDark = LocalScreenlistDarkTheme.current
    val themedBg = if (isDark) atmosphere.pageTintDark else colors.background
    val themedSurface = if (isDark) atmosphere.surfaceTintDark else colors.surface

    val scrollState = rememberScrollState()
    LaunchedEffect(item.key) {
        scrollState.scrollTo(0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(themedBg)
            .verticalScroll(scrollState)
            .navigationBarsPadding()
    ) {
        // Distinct wide landscape scene banner — strictly a DIFFERENT picture from the portrait poster below!
        val distinctLandscapeUrl = detail.alternateBackdropUrl
            ?.takeIf { it.isNotBlank() && it != item.posterUrl }
            ?: item.backdropUrl?.takeIf { it.isNotBlank() && it != item.posterUrl }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(
                    Brush.linearGradient(
                        listOf(
                            atmosphere.accentColor.copy(alpha = 0.36f),
                            themedBg,
                            atmosphere.secondaryColor.copy(alpha = 0.28f)
                        )
                    )
                )
        ) {
            if (!distinctLandscapeUrl.isNullOrBlank()) {
                // Full distinct 16:9 widescreen scene image — clean and unobstructed!
                AsyncImage(
                    model = distinctLandscapeUrl,
                    contentDescription = "${item.title} landscape scene",
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Pure ambient widescreen mood stage when source has no separate 16:9 landscape still
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    atmosphere.accentColor.copy(alpha = 0.48f),
                                    atmosphere.secondaryColor.copy(alpha = 0.24f),
                                    Color(0xFF060812)
                                )
                            )
                        )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.24f),
                                0.65f to Color.Transparent,
                                1.0f to themedBg
                            )
                        )
                    )
            )
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .testTag("detail_back_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Poster thumbnail + Core title info
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
                TmdbPosterCard(item = item, width = 104.dp, onClick = {})
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = item.title,
                        color = colors.onBackground,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 26.sp
                    )
                    if (detail.tagline.isNotBlank()) {
                        Text(
                            text = detail.tagline,
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = GoldRating, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("%.1f".format(item.rating), color = colors.onBackground, style = MaterialTheme.typography.labelLarge)
                        }
                        if (item.year.isNotBlank()) {
                            Text("• ${item.year}", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        }
                        if (detail.runtimeMinutes > 0) {
                            Text("• ${detail.runtimeMinutes}m", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    Text(
                        text = buildString {
                            append("${item.mediaType.label} • ${item.languageEnglish}")
                            if (detail.numberOfSeasons > 0) append(" • ${detail.numberOfSeasons} Seasons")
                            if (item.adult) append(" • 18+ Mature")
                        },
                        color = if (isDark) atmosphere.accentColor else colors.primary,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            if (isLoading) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.primary)
                    Text("Loading languages, trailer, OTT providers & parts...", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (!errorText.isNullOrBlank()) {
                Text(errorText, color = GoldRating, style = MaterialTheme.typography.bodySmall)
            }

            // Primary Action Buttons: Trailer + Add to My Collection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val url = detail.trailerYoutubeKey?.let { "https://www.youtube.com/watch?v=$it" }
                            ?: detail.trailerDirectUrl
                            ?: "https://www.youtube.com/results?search_query=${URLEncoder.encode("${item.title} ${item.year} official trailer", "UTF-8")}"
                        openUrl(url)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("watch_trailer_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (detail.trailerYoutubeKey != null || detail.trailerDirectUrl != null) "Trailer" else "Search Trailer")
                }

                OutlinedButton(
                    onClick = { showCollectionSheet = true },
                    border = BorderStroke(1.dp, colors.primary),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("add_to_collection_button")
                ) {
                    Icon(
                        imageVector = if (currentStatus != WatchStatus.NONE || currentCollectionIds.isNotEmpty()) Icons.Filled.Check else Icons.Filled.BookmarkAdd,
                        contentDescription = null,
                        tint = colors.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            currentCollectionIds.isNotEmpty() -> "In ${currentCollectionIds.size} List${if (currentCollectionIds.size > 1) "s" else ""}"
                            currentStatus != WatchStatus.NONE -> currentStatus.label
                            else -> "Add to My Collection"
                        },
                        color = colors.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Genres
            if (detail.genres.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    detail.genres.forEach { genre ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.surfaceVariant,
                            border = BorderStroke(1.dp, colors.outlineVariant)
                        ) {
                            Text(
                                genre,
                                color = colors.onSurface,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Overview / Details
            if (item.overview.isNotBlank()) {
                Text(item.overview, color = colors.onBackground, style = MaterialTheme.typography.bodyLarge)
            }

            if (detail.directorOrCreator.isNotBlank()) {
                Text(
                    text = "${if (item.mediaType == TmdbMediaType.TV) "Creator" else "Director"}: ${detail.directorOrCreator}",
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.titleSmall
                )
            }

            // Available Languages Card: Tamil -> English -> Original Language -> More Languages
            SectionCard(title = "Language Availability", icon = Icons.Filled.Language) {
                LanguageAvailabilityRow(
                    language = "Tamil",
                    available = detail.isTamilAvailable || item.originalLanguage.equals("ta", ignoreCase = true)
                )
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                LanguageAvailabilityRow(
                    language = "English",
                    available = detail.isEnglishAvailable || item.originalLanguage.equals("en", ignoreCase = true)
                )
                HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Original Language", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = colors.primaryContainer
                    ) {
                        Text(
                            text = item.languageEnglish,
                            color = colors.onPrimaryContainer,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                val otherLanguages = (detail.spokenLanguages + detail.availableTranslations)
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .distinctBy { it.lowercase() }
                    .filterNot {
                        it.equals("Tamil", ignoreCase = true) ||
                            it.equals("English", ignoreCase = true) ||
                            it.equals(item.languageEnglish, ignoreCase = true)
                    }

                if (otherLanguages.isNotEmpty()) {
                    HorizontalDivider(color = colors.outlineVariant.copy(alpha = 0.5f))
                    Text("More Available Languages", color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        otherLanguages.take(12).forEach { lang ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(1.dp, colors.outlineVariant)
                            ) {
                                Text(
                                    text = lang,
                                    color = colors.onSurface,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Cast Row
            if (detail.cast.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cast", color = colors.onBackground, style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(detail.cast) { member ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(74.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(CircleShape)
                                        .background(colors.surfaceVariant)
                                ) {
                                    if (!member.profileUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = member.profileUrl,
                                            contentDescription = member.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(member.name, color = colors.onBackground, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(member.role, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // Official OTT Platforms Card (TMDB Watch Providers ONLY)
            SectionCard(title = "Official OTT Platforms", icon = Icons.Filled.LiveTv) {
                val hasAny = detail.providersFree.isNotEmpty() || detail.providersStream.isNotEmpty() ||
                    detail.providersRent.isNotEmpty() || detail.providersBuy.isNotEmpty()
                if (!hasAny) {
                    Text(
                        "No regional streaming info listed yet. Check availability below.",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    if (detail.providersFree.isNotEmpty()) ProviderGroup("Free / Ad-Supported", detail.providersFree, detail.providersLink, openUrl)
                    if (detail.providersStream.isNotEmpty()) ProviderGroup("Stream", detail.providersStream, detail.providersLink, openUrl)
                    if (detail.providersRent.isNotEmpty()) ProviderGroup("Rent", detail.providersRent, detail.providersLink, openUrl)
                    if (detail.providersBuy.isNotEmpty()) ProviderGroup("Buy", detail.providersBuy, detail.providersLink, openUrl)
                }
            }

            // Verified Free & Official Watch Links (never fake YouTube full-movie links for paid titles!)
            SectionCard(title = "Where to Watch / Free Availability", icon = Icons.Filled.PlayArrow) {
                val encodedFull = URLEncoder.encode("${item.title} ${item.year}".trim(), "UTF-8")
                val encodedYtFree = URLEncoder.encode("${item.title} ${item.year} free full movie", "UTF-8")
                val releaseYear = item.year.toIntOrNull() ?: 9999
                val isLikelyPublicDomain = releaseYear in 1890..1969 || 99 in item.genreIds
                val isAnime = 16 in item.genreIds && item.originalLanguage.equals("ja", true)
                val ytFreeListed = detail.providersFree.any { it.name.contains("YouTube", ignoreCase = true) }
                val links = buildList {
                    if (ytFreeListed || isLikelyPublicDomain) {
                        add("Watch Free on YouTube" to "https://www.youtube.com/results?search_query=$encodedYtFree")
                    }
                    detail.providersFree.forEach { p ->
                        if (!p.name.contains("YouTube", ignoreCase = true)) {
                            val dest = when {
                                p.name.contains("Tubi", true) -> "https://tubitv.com/search/$encodedFull"
                                p.name.contains("Plex", true) -> "https://watch.plex.tv/search?q=$encodedFull"
                                p.name.contains("Pluto", true) -> "https://pluto.tv/search/details?query=$encodedFull"
                                p.name.contains("JioCinema", true) -> "https://www.jiocinema.com/search/$encodedFull"
                                p.name.contains("MX Player", true) -> "https://www.mxplayer.in/search?q=$encodedFull"
                                else -> detail.providersLink ?: "https://www.justwatch.com/in/search?q=$encodedFull"
                            }
                            add("Free on ${p.name}" to dest)
                        }
                    }
                    if (isLikelyPublicDomain) {
                        add("Internet Archive (Public Domain)" to "https://archive.org/search?query=$encodedFull")
                    }
                    if (isAnime) {
                        add("Crunchyroll" to "https://www.crunchyroll.com/search?q=$encodedFull")
                    }
                    add("JustWatch Live Availability" to (detail.providersLink ?: "https://www.justwatch.com/in/search?q=$encodedFull"))
                }.distinctBy { it.first }
                if (detail.providersFree.isEmpty() && !isLikelyPublicDomain && detail.providersStream.isNotEmpty()) {
                    Text(
                        text = "Currently streaming via ${detail.providersStream.joinToString(", ") { it.name }} (not free on YouTube).",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else if (detail.providersFree.isEmpty() && !isLikelyPublicDomain) {
                    Text(
                        text = "No verified free full stream listed right now — check live regional platforms on JustWatch.",
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    links.forEach { (label, url) ->
                        Surface(
                            onClick = { openUrl(url) },
                            shape = RoundedCornerShape(10.dp),
                            color = colors.surfaceVariant,
                            border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = colors.onSurface,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open $label",
                                    tint = colors.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Tamil Movie Reviews (best Tamil review searches — no single biased channel!)
            SectionCard(title = "Best Tamil Reviews", icon = Icons.Filled.PlayCircle) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Tamil Review" to "${item.title} ${item.year} tamil movie review",
                        "Explained (Tamil)" to "${item.title} ${item.year} ending explained tamil",
                        "Public Review" to "${item.title} ${item.year} public review tamil nadu",
                        "Top Critics" to "${item.title} ${item.year} best movie review"
                    ).forEach { (label, query) ->
                        Surface(
                            onClick = {
                                val q = URLEncoder.encode(query, "UTF-8")
                                openUrl("https://www.youtube.com/results?search_query=$q")
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (label == "Tamil Review") colors.primaryContainer else colors.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (label == "Tamil Review") colors.primary else colors.outlineVariant
                            ),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (label == "Tamil Review") colors.onPrimaryContainer else colors.onSurface,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // TV Series Seasons & Episodes
            if (item.mediaType == TmdbMediaType.TV && detail.seasons.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Seasons & Episodes", color = colors.onBackground, style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(detail.seasons) { s ->
                            FilterChip(
                                selected = activeSeasonNum == s.seasonNumber,
                                onClick = {
                                    activeSeasonNum = s.seasonNumber
                                    onSelectSeason(s.seasonNumber)
                                },
                                label = { Text("S${s.seasonNumber}") }
                            )
                        }
                    }
                    seasonEpisodes.forEach { ep ->
                        val key = "$activeSeasonNum-${ep.episodeNumber}"
                        val checked = key in watchedEpKeys
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleEpisode(activeSeasonNum, ep.episodeNumber, !checked) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { onToggleEpisode(activeSeasonNum, ep.episodeNumber, it) }
                            )
                            Column(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
                                Text("E${ep.episodeNumber}. ${ep.name}", color = colors.onBackground, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${ep.airDate.orEmpty()}${if (ep.runtime != null) " • ${ep.runtime}m" else ""}",
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        HorizontalDivider(color = colors.outlineVariant)
                    }
                }
            }

            // Next & Previous Parts (TMDB Franchise Collection)
            if (detail.collectionParts.size > 1) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${detail.collectionName ?: "Franchise"} — All Parts",
                        color = colors.onBackground,
                        style = MaterialTheme.typography.titleLarge
                    )
                    val currentIdx = detail.collectionParts.indexOfFirst { it.tmdbId == item.tmdbId }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(detail.collectionParts) { part ->
                            val partIdx = detail.collectionParts.indexOf(part)
                            val relLabel = when {
                                part.tmdbId == item.tmdbId -> "CURRENT"
                                currentIdx >= 0 && partIdx == currentIdx - 1 -> "PREVIOUS"
                                currentIdx >= 0 && partIdx == currentIdx + 1 -> "NEXT PART"
                                else -> part.year
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                TmdbPosterCard(
                                    item = part.copy(badgeText = null),
                                    width = 112.dp,
                                    onClick = { if (part.tmdbId != item.tmdbId) onSelectItem(part) }
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = relLabel,
                                    color = if (relLabel == "NEXT PART" || relLabel == "PREVIOUS") colors.primary else colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Similar Movies / Series
            if (detail.similar.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("More Like This", color = colors.onBackground, style = MaterialTheme.typography.titleLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(detail.similar, key = { it.key }) { sim ->
                            TmdbPosterCard(item = sim, width = 112.dp, onClick = { onSelectItem(sim) })
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }

    // Multi-Collection Save Bottom Sheet
    if (showCollectionSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var draftStatus by remember(currentStatus) { mutableStateOf(currentStatus) }
        var draftCols by remember(currentCollectionIds) { mutableStateOf(currentCollectionIds) }
        var newColName by remember { mutableStateOf("") }

        ModalBottomSheet(
            onDismissRequest = { showCollectionSheet = false },
            sheetState = sheetState,
            containerColor = colors.surface
        ) {
            val defaultNoteName = if (item.mediaType == TmdbMediaType.TV) "Series" else "Movies"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.CollectionsBookmark, contentDescription = null, tint = colors.primary)
                    Text("Save to My Collection", color = colors.onSurface, style = MaterialTheme.typography.headlineMedium)
                }

                Text("Watch Status", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        WatchStatus.WATCHED to "Watched",
                        WatchStatus.PLAN_TO_WATCH to "Watchlist",
                        WatchStatus.NONE to "None"
                    ).forEach { (status, label) ->
                        FilterChip(
                            selected = draftStatus == status,
                            onClick = { draftStatus = status },
                            label = { Text(label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Offline save (optional)", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (offlineSaveEnabled) "Keep saved details ready offline" else "Skip offline caching if you prefer",
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    Switch(
                        checked = offlineSaveEnabled,
                        onCheckedChange = onToggleOfflineSave
                    )
                }

                Text("Add to Custom Collections", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                if (customCollections.isEmpty()) {
                    Text("Create your first custom collection below.", color = colors.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                } else {
                    customCollections.forEach { col ->
                        val checked = col.id in draftCols
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    draftCols = if (checked) draftCols - col.id else draftCols + col.id
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    draftCols = if (it) draftCols + col.id else draftCols - col.id
                                }
                            )
                            Text(col.name, color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newColName,
                        onValueChange = { newColName = it },
                        placeholder = { Text("New collection name...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newColName.isNotBlank()) {
                                onCreateCollection(newColName.trim())
                                newColName = ""
                            }
                        },
                        enabled = newColName.isNotBlank()
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Create collection")
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.surfaceVariant.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("save_to_notes_toggle"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldWatched,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Auto-saved to \"$defaultNoteName\" Note", color = colors.onSurface, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Saves strictly into your default \"$defaultNoteName\" note (no extra notes created)",
                            color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                Button(
                    onClick = {
                        onSaveMemberships(draftStatus, draftCols, true)
                        showCollectionSheet = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_save_collections_button")
                ) {
                    Text("Save Changes")
                }
            }
        }
    }
}

@Composable
private fun LanguageAvailabilityRow(language: String, available: Boolean) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = language,
            color = colors.onSurface,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = if (available) EmeraldWatched.copy(alpha = 0.16f) else colors.surfaceVariant,
            border = BorderStroke(
                1.dp,
                if (available) EmeraldWatched.copy(alpha = 0.6f) else colors.outlineVariant
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (available) Icons.Filled.CheckCircle else Icons.Filled.Close,
                    contentDescription = if (available) "$language available" else "$language not listed",
                    tint = if (available) EmeraldWatched else colors.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (available) "Available" else "Not listed",
                    color = if (available) EmeraldWatched else colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(19.dp))
                Text(title, color = colors.onSurface, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProviderGroup(
    label: String,
    providers: List<OttProvider>,
    link: String?,
    openUrl: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = colors.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            providers.forEach { provider ->
                Surface(
                    onClick = { if (!link.isNullOrBlank()) openUrl(link) },
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!provider.logoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = provider.logoUrl,
                                contentDescription = provider.name,
                                modifier = Modifier.size(20.dp).clip(RoundedCornerShape(4.dp))
                            )
                        }
                        Text(provider.name, color = colors.onSurface, style = MaterialTheme.typography.labelMedium)
                        if (!link.isNullOrBlank()) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
        }
    }
}
