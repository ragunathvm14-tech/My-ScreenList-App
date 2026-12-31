package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackupImportPreview
import com.example.data.CollectionItemEntity
import com.example.data.CustomCollectionEntity
import com.example.data.EpisodeProgressEntity
import com.example.data.MovieNoteEntity
import com.example.data.MovieStickerAttachment
import com.example.data.NoteCodec
import com.example.data.NoteColorTheme
import com.example.data.ProfileEntity
import com.example.data.SavedTitleEntity
import com.example.data.ScreenlistDatabase
import com.example.data.ScreenlistRepository
import com.example.data.StickerStyle
import com.example.data.WatchEntryEntity
import com.example.data.tmdb.CategoryRecommendationShelf
import com.example.data.tmdb.FranchiseCollectionResult
import com.example.data.tmdb.HomeCategories
import com.example.data.tmdb.HomeCategorySpec
import com.example.data.tmdb.MediaItem
import com.example.data.tmdb.OttHubData
import com.example.data.tmdb.OttPlatformSpec
import com.example.data.tmdb.RichMediaDetail
import com.example.data.tmdb.TmdbEpisodeDto
import com.example.data.tmdb.TmdbMediaType
import com.example.data.tmdb.TmdbRepository
import com.example.model.WatchStatus
import com.example.security.PinHasher
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.ThemeModePreference
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

enum class ExploreMode(val label: String) {
    MOVIES("Movies"),
    TV("TV series"),
    ANIME_CARTOONS("Anime & Cartoons"),
    FRANCHISES("Franchises")
}

enum class HomeTypeFilter(val label: String, val mediaType: TmdbMediaType?) {
    TV("TV", TmdbMediaType.TV),
    MOVIES("Movies", TmdbMediaType.MOVIE),
    ALL("All", null)
}

data class HomeShelfState(
    val spec: HomeCategorySpec,
    val items: List<MediaItem> = emptyList(),
    val isLoading: Boolean = false
)

data class SearchFilterState(
    val contentType: String = "Default",
    val languageIso: String = "",
    val dubbedLanguageIso: String = "",
    val genreId: String = "",
    val ottProviderId: String = "",
    val ageRating: String = "All",
    val releaseEra: String = "All",
    val sortBy: String = "relevance",
    val specialStatus: String = "All"
) {
    val activeCount: Int
        get() = listOf(
            contentType != "Default",
            languageIso.isNotBlank(),
            dubbedLanguageIso.isNotBlank(),
            genreId.isNotBlank(),
            ottProviderId.isNotBlank(),
            ageRating != "All",
            releaseEra != "All",
            sortBy != "relevance",
            specialStatus != "All"
        ).count { it }
}

data class AppUiState(
    val isReady: Boolean = false,
    val isApiKeyConfigured: Boolean = false,
    val customTmdbApiKey: String = "",
    val isValidatingApiKey: Boolean = false,
    val profiles: List<ProfileEntity> = emptyList(),
    val activeProfile: ProfileEntity? = null,
    val savedTitlesMap: Map<String, SavedTitleEntity> = emptyMap(),
    val watchEntriesMap: Map<String, WatchEntryEntity> = emptyMap(),
    val episodeProgress: List<EpisodeProgressEntity> = emptyList(),
    val customCollections: List<CustomCollectionEntity> = emptyList(),
    val collectionItems: List<CollectionItemEntity> = emptyList(),
    val notes: List<MovieNoteEntity> = emptyList(),
    val exploreMode: ExploreMode = ExploreMode.MOVIES,
    val homeTypeFilter: HomeTypeFilter = HomeTypeFilter.MOVIES,
    val homeShelves: List<HomeShelfState> = HomeCategories.MOVIE_CATEGORIES.map { HomeShelfState(it) },
    val isHomeLoading: Boolean = false,
    val homeError: String? = null,
    val curatedFranchises: List<FranchiseCollectionResult> = emptyList(),
    val franchiseSearchResults: List<FranchiseCollectionResult> = emptyList(),
    val isFranchisesLoading: Boolean = false,
    val searchQuery: String = "",
    val searchTypeFilter: HomeTypeFilter = HomeTypeFilter.MOVIES,
    val searchFilters: SearchFilterState = SearchFilterState(),
    val searchResults: List<MediaItem> = emptyList(),
    val isSearching: Boolean = false,
    val isLoadingMoreSearch: Boolean = false,
    val hasMoreSearchResults: Boolean = false,
    val searchError: String? = null,
    val recommendedItems: List<MediaItem> = emptyList(),
    val categoryRecommendations: List<CategoryRecommendationShelf> = emptyList(),
    val isRecsLoading: Boolean = false,
    val ottProviderLogos: Map<String, String> = emptyMap(),
    val offlineSaveEnabled: Boolean = false,
    val hasVaultPassword: Boolean = false,
    val isVaultUnlocked: Boolean = false,
    val storageUsedKb: Long = 0L,
    val importPreview: BackupImportPreview? = null,
    val snackMessage: String? = null
) {
    val themeMode: ThemeModePreference
        get() = ThemeModePreference.fromId(activeProfile?.themeMode)

    val accentPreset: AccentPreset
        get() = AccentPreset.fromId(activeProfile?.accentPreset)

    val activeAgeYears: Int
        get() = activeProfile?.let { PinHasher.calculateAgeYears(it.dateOfBirth) } ?: 25

    val isUnder18: Boolean get() = activeAgeYears < 18

    // ON hides Adult results; OFF allows all results including Adult
    val filter18Plus: Boolean get() = activeProfile?.ageFilterEnabled == true

    val maxAllowedAgeTier: String
        get() {
            val raw = activeProfile?.maxAllowedAgeTier ?: if (filter18Plus) "16+" else "Adult"
            return if (raw == "18+") "Adult" else raw
        }

    val preferredLanguageIsos: List<String>
        get() = activeProfile?.preferredMovieLanguagesCsv
            ?.split(",")
            ?.map { it.trim().lowercase() }
            ?.filter { it.isNotBlank() }
            ?.distinct()
            .orEmpty()
            .ifEmpty { listOf("en") }

    val watchedList: List<Pair<MediaItem, WatchEntryEntity>>
        get() = watchEntriesMap.values
            .filter { it.status == WatchStatus.WATCHED.id }
            .sortedByDescending { it.watchDateMillis ?: it.updatedAtMillis }
            .mapNotNull { e -> savedTitlesMap[e.titleId]?.toMediaItem()?.let { it to e } }

    val watchlist: List<Pair<MediaItem, WatchEntryEntity>>
        get() = watchEntriesMap.values
            .filter { it.status == WatchStatus.PLAN_TO_WATCH.id }
            .sortedByDescending { it.updatedAtMillis }
            .mapNotNull { e -> savedTitlesMap[e.titleId]?.toMediaItem()?.let { it to e } }

    val savedMovies: List<MediaItem>
        get() {
            val allSavedKeys = watchEntriesMap.keys + collectionItems.map { it.titleId }.toSet()
            return allSavedKeys
                .mapNotNull { savedTitlesMap[it]?.toMediaItem() }
                .filter { it.mediaType == TmdbMediaType.MOVIE }
                .sortedBy { it.title.lowercase() }
        }

    val savedSeries: List<MediaItem>
        get() {
            val allSavedKeys = watchEntriesMap.keys + collectionItems.map { it.titleId }.toSet()
            return allSavedKeys
                .mapNotNull { savedTitlesMap[it]?.toMediaItem() }
                .filter { it.mediaType == TmdbMediaType.TV }
                .sortedBy { it.title.lowercase() }
        }

    fun titlesForCollection(collectionId: String): List<MediaItem> {
        return collectionItems
            .filter { it.collectionId == collectionId }
            .sortedByDescending { it.addedAtMillis }
            .mapNotNull { savedTitlesMap[it.titleId]?.toMediaItem() }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val localRepo = ScreenlistRepository(
        application.applicationContext,
        ScreenlistDatabase.getInstance(application.applicationContext).screenlistDao()
    )
    private val tmdbRepo = TmdbRepository()

    private val _exploreMode = MutableStateFlow(ExploreMode.MOVIES)
    private val _homeTypeFilter = MutableStateFlow(HomeTypeFilter.MOVIES)
    private val _homeShelves = MutableStateFlow(HomeCategories.MOVIE_CATEGORIES.map { HomeShelfState(it, isLoading = true) })
    private val _isHomeLoading = MutableStateFlow(false)
    private val _homeError = MutableStateFlow<String?>(null)

    private val _curatedFranchises = MutableStateFlow<List<FranchiseCollectionResult>>(emptyList())
    private val _franchiseSearchResults = MutableStateFlow<List<FranchiseCollectionResult>>(emptyList())
    private val _isFranchisesLoading = MutableStateFlow(false)

    private val _searchQuery = MutableStateFlow("")
    private val _searchTypeFilter = MutableStateFlow(HomeTypeFilter.MOVIES)
    private val _searchFilters = MutableStateFlow(SearchFilterState())
    private val _searchResults = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _isSearching = MutableStateFlow(false)
    private val _isLoadingMoreSearch = MutableStateFlow(false)
    private val _hasMoreSearchResults = MutableStateFlow(false)
    private val _searchPage = MutableStateFlow(1)
    private val _searchError = MutableStateFlow<String?>(null)

    private val _recommendedItems = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _categoryRecommendations = MutableStateFlow<List<CategoryRecommendationShelf>>(emptyList())
    private val _isRecsLoading = MutableStateFlow(false)

    private val _isReady = MutableStateFlow(false)
    private val _customTmdbApiKey = MutableStateFlow("")
    private val _isValidatingApiKey = MutableStateFlow(false)
    private val _isVaultUnlocked = MutableStateFlow(false)
    private val _storageUsedKb = MutableStateFlow(0L)
    private val _importPreview = MutableStateFlow<BackupImportPreview?>(null)
    private val _snackMessage = MutableStateFlow<String?>(null)

    // Detail screen reactive state
    private val _detailState = MutableStateFlow<RichMediaDetail?>(null)
    val detailState: StateFlow<RichMediaDetail?> = _detailState.asStateFlow()

    private val _isDetailLoading = MutableStateFlow(false)
    val isDetailLoading: StateFlow<Boolean> = _isDetailLoading.asStateFlow()

    private val _detailError = MutableStateFlow<String?>(null)
    val detailError: StateFlow<String?> = _detailError.asStateFlow()

    private val _seasonEpisodes = MutableStateFlow<List<TmdbEpisodeDto>>(emptyList())
    val seasonEpisodes: StateFlow<List<TmdbEpisodeDto>> = _seasonEpisodes.asStateFlow()

    // Direct online movie search for Notes (inserts into note only, never saves to Collection)
    private var noteSearchJob: kotlinx.coroutines.Job? = null
    private val _noteMovieSearchResults = MutableStateFlow<List<MediaItem>>(emptyList())
    val noteMovieSearchResults: StateFlow<List<MediaItem>> = _noteMovieSearchResults.asStateFlow()

    private val _isSearchingNoteMovies = MutableStateFlow(false)
    val isSearchingNoteMovies: StateFlow<Boolean> = _isSearchingNoteMovies.asStateFlow()

    private val _noteMovieSearchError = MutableStateFlow<String?>(null)
    val noteMovieSearchError: StateFlow<String?> = _noteMovieSearchError.asStateFlow()

    // Full category grid pagination state
    private val _categoryItems = MutableStateFlow<List<MediaItem>>(emptyList())
    val categoryItems: StateFlow<List<MediaItem>> = _categoryItems.asStateFlow()

    private val _categoryPage = MutableStateFlow(1)
    private val _isCategoryLoading = MutableStateFlow(false)
    val isCategoryLoading: StateFlow<Boolean> = _isCategoryLoading.asStateFlow()

    // OTT Platform Hub reactive state
    private val _selectedOtt = MutableStateFlow<OttPlatformSpec?>(null)
    val selectedOtt: StateFlow<OttPlatformSpec?> = _selectedOtt.asStateFlow()

    private val _ottHubData = MutableStateFlow<OttHubData?>(null)
    val ottHubData: StateFlow<OttHubData?> = _ottHubData.asStateFlow()

    private val _isOttLoading = MutableStateFlow(false)
    val isOttLoading: StateFlow<Boolean> = _isOttLoading.asStateFlow()

    private val _ottError = MutableStateFlow<String?>(null)
    val ottError: StateFlow<String?> = _ottError.asStateFlow()

    private val _ottProviderLogos = MutableStateFlow<Map<String, String>>(emptyMap())

    private val activeProfileFlow = combine(
        localRepo.profilesFlow,
        localRepo.activeProfileIdFlow
    ) { profiles, activeId ->
        profiles.firstOrNull { it.id == activeId } ?: profiles.firstOrNull()
    }

    private val notesForActiveProfileFlow = activeProfileFlow.flatMapLatest { profile ->
        if (profile == null) flowOf(emptyList<MovieNoteEntity>())
        else localRepo.observeNotes(profile.id)
    }

    private val profileDataFlow = activeProfileFlow.flatMapLatest { profile ->
        if (profile == null) {
            flowOf(Triple(emptyList<WatchEntryEntity>(), emptyList<EpisodeProgressEntity>(), emptyList<CustomCollectionEntity>() to emptyList<CollectionItemEntity>()))
        } else {
            combine(
                localRepo.observeWatchEntries(profile.id),
                localRepo.observeEpisodeProgress(profile.id),
                localRepo.observeCollections(profile.id),
                localRepo.observeCollectionItems(profile.id)
            ) { entries, episodes, cols, items ->
                Triple(entries, episodes, cols to items)
            }
        }
    }

    private val homeControlFlow = combine(_homeTypeFilter, _homeShelves, _isHomeLoading, _homeError) { filter, shelves, loading, err ->
        listOf(filter, shelves, loading, err)
    }

    private val searchControlFlow = combine(_searchQuery, _searchTypeFilter, _searchFilters, _searchResults, _isSearching) { q, t, f, r, loading ->
        listOf(q, t, f, r, loading)
    }

    private data class RecsAndPrefs(
        val recommended: List<MediaItem>,
        val categoryRecs: List<CategoryRecommendationShelf>,
        val isRecsLoading: Boolean,
        val offlineSaveEnabled: Boolean,
        val ottProviderLogos: Map<String, String>
    )

    val uiState: StateFlow<AppUiState> = combine(
        localRepo.profilesFlow,
        activeProfileFlow,
        localRepo.savedTitlesFlow,
        profileDataFlow
    ) { profiles, active, saved, scoped ->
        AppUiState(
            profiles = profiles,
            activeProfile = active,
            savedTitlesMap = saved.associateBy { it.mediaKey },
            watchEntriesMap = scoped.first.associateBy { it.titleId },
            episodeProgress = scoped.second,
            customCollections = scoped.third.first,
            collectionItems = scoped.third.second
        )
    }.combine(homeControlFlow) { state, hc ->
        @Suppress("UNCHECKED_CAST")
        state.copy(
            homeTypeFilter = hc[0] as HomeTypeFilter,
            homeShelves = hc[1] as List<HomeShelfState>,
            isHomeLoading = hc[2] as Boolean,
            homeError = hc[3] as String?
        )
    }.combine(searchControlFlow) { state, sc ->
        @Suppress("UNCHECKED_CAST")
        state.copy(
            searchQuery = sc[0] as String,
            searchTypeFilter = sc[1] as HomeTypeFilter,
            searchFilters = sc[2] as SearchFilterState,
            searchResults = sc[3] as List<MediaItem>,
            isSearching = sc[4] as Boolean
        )
    }.combine(
        combine(
            combine(_isReady, _searchError, _storageUsedKb, _importPreview, _snackMessage) { a, b, c, d, e -> listOf(a, b, c, d, e) },
            combine(_recommendedItems, _categoryRecommendations, _isRecsLoading, localRepo.offlineSaveEnabledFlow, _ottProviderLogos) { r, cr, rl, off, logos ->
                RecsAndPrefs(r, cr, rl, off, logos)
            },
            combine(_exploreMode, _curatedFranchises, _franchiseSearchResults, _isFranchisesLoading, _customTmdbApiKey) { em, cf, fs, fl, ck -> listOf(em, cf, fs, fl, ck) }
        ) { extra, recs, fran -> Triple(extra, recs, fran) }
    ) { state, (extra, recs, fran) ->
        @Suppress("UNCHECKED_CAST")
        state.copy(
            isReady = extra[0] as Boolean,
            isApiKeyConfigured = tmdbRepo.isApiKeyConfigured,
            customTmdbApiKey = fran[4] as String,
            searchError = extra[1] as String?,
            storageUsedKb = extra[2] as Long,
            importPreview = extra[3] as BackupImportPreview?,
            snackMessage = extra[4] as String?,
            recommendedItems = recs.recommended,
            categoryRecommendations = recs.categoryRecs,
            isRecsLoading = recs.isRecsLoading,
            offlineSaveEnabled = recs.offlineSaveEnabled,
            ottProviderLogos = recs.ottProviderLogos,
            exploreMode = fran[0] as ExploreMode,
            curatedFranchises = fran[1] as List<FranchiseCollectionResult>,
            franchiseSearchResults = fran[2] as List<FranchiseCollectionResult>,
            isFranchisesLoading = fran[3] as Boolean
        )
    }.combine(_isValidatingApiKey) { state, validating ->
        state.copy(isValidatingApiKey = validating)
    }.combine(notesForActiveProfileFlow) { state, notesList ->
        state.copy(notes = notesList)
    }.combine(combine(localRepo.hasVaultPasswordFlow, _isVaultUnlocked) { hasPw, unlocked -> hasPw to unlocked }) { state, (hasPw, unlocked) ->
        state.copy(hasVaultPassword = hasPw, isVaultUnlocked = unlocked)
    }.combine(combine(_isLoadingMoreSearch, _hasMoreSearchResults) { lm, hm -> lm to hm }) { state, (lm, hm) ->
        state.copy(isLoadingMoreSearch = lm, hasMoreSearchResults = hm)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppUiState())

    init {
        viewModelScope.launch {
            localRepo.ensureDefaultProfile()
            val savedKey = localRepo.customTmdbApiKeyFlow.first().trim()
            if (savedKey.isNotBlank()) {
                tmdbRepo.setCustomApiKey(savedKey)
                _customTmdbApiKey.value = savedKey
            }
            _storageUsedKb.value = localRepo.getLocalStorageSummaryKb()
            _isReady.value = true
            launch { syncCollectionToDefaultNotes() }
            launch { loadOttLogos() }
            loadHomeFeeds()
            loadRecommendations()
        }
    }

    private fun defaultNoteTarget(profileId: String, mediaType: TmdbMediaType): Triple<String, String, String> {
        return if (mediaType == TmdbMediaType.TV) {
            Triple("default_series_$profileId", "Series", NoteColorTheme.INDIGO.id)
        } else {
            Triple("default_movies_$profileId", "Movies", NoteColorTheme.AMBER.id)
        }
    }

    private suspend fun syncCollectionToDefaultNotes(profileIdOverride: String? = null) {
        val profileId = profileIdOverride ?: activeProfileFlow.first()?.id ?: return
        val savedMap = localRepo.savedTitlesFlow.first().associateBy { it.mediaKey }
        val entries = localRepo.observeWatchEntries(profileId).first()
        val entriesByTitle = entries.associateBy { it.titleId }
        val profileColIds = localRepo.observeCollections(profileId).first().map { it.id }.toSet()
        val colItems = localRepo.observeCollectionItems(profileId).first()
            .filter { it.collectionId in profileColIds }
        val colAddedByTitle = colItems.groupBy { it.titleId }
            .mapValues { (_, list) -> list.maxOfOrNull { it.addedAtMillis } ?: System.currentTimeMillis() }

        val activeSavedKeys = (
            entries.filter { it.status != WatchStatus.NONE.id }.map { it.titleId } +
                colItems.map { it.titleId }
            ).toSet()

        val allSavedItems = activeSavedKeys.mapNotNull { key ->
            val saved = savedMap[key] ?: return@mapNotNull null
            val entry = entriesByTitle[key]
            val item = saved.toMediaItem()
            val dateMillis = entry?.watchDateMillis ?: entry?.updatedAtMillis ?: colAddedByTitle[key] ?: System.currentTimeMillis()
            val isWatched = entry?.status == WatchStatus.WATCHED.id
            Triple(item, dateMillis, isWatched)
        }

        val (moviesNoteId, moviesTitle, moviesColor) = defaultNoteTarget(profileId, TmdbMediaType.MOVIE)
        val movieItems = allSavedItems.filter { it.first.mediaType != TmdbMediaType.TV }
        if (movieItems.isNotEmpty()) {
            autoAttachStickersToNote(
                profileId = profileId,
                noteId = moviesNoteId,
                noteTitle = moviesTitle,
                tag = "Movies",
                colorKey = moviesColor,
                itemsWithStatus = movieItems
            )
        }

        val (seriesNoteId, seriesTitle, seriesColor) = defaultNoteTarget(profileId, TmdbMediaType.TV)
        val seriesItems = allSavedItems.filter { it.first.mediaType == TmdbMediaType.TV }
        if (seriesItems.isNotEmpty()) {
            autoAttachStickersToNote(
                profileId = profileId,
                noteId = seriesNoteId,
                noteTitle = seriesTitle,
                tag = "Series",
                colorKey = seriesColor,
                itemsWithStatus = seriesItems
            )
        }
    }

    private suspend fun autoAttachStickersToNote(
        profileId: String,
        noteId: String,
        noteTitle: String,
        tag: String,
        colorKey: String,
        itemsWithStatus: List<Triple<MediaItem, Long, Boolean>>,
        logoUrl: String? = null,
        trailerYoutubeKey: String? = null,
        trailerDirectUrl: String? = null
    ) {
        if (itemsWithStatus.isEmpty()) return
        val existingNote = localRepo.observeNotes(profileId).first().firstOrNull { it.id == noteId }
        val currentStickers = existingNote?.let { NoteCodec.parseStickers(it.stickersJson) }.orEmpty()
        val byKey = linkedMapOf<String, MovieStickerAttachment>()
        currentStickers.forEach { byKey[it.mediaKey] = it }
        itemsWithStatus.forEach { (item, dateMillis, isItemWatched) ->
            val prev = byKey[item.key]
            val matchingDetail = _detailState.value?.takeIf { it.item.key == item.key }
            val resolvedTrailer = trailerDirectUrl ?: prev?.trailerDirectUrl
                ?: matchingDetail?.trailerDirectUrl
                ?: tmdbRepo.getCachedDirectTrailer(item.key)
            val resolvedYtKey = trailerYoutubeKey ?: prev?.trailerYoutubeKey ?: matchingDetail?.trailerYoutubeKey
            val resolvedLogo = logoUrl ?: prev?.logoUrl ?: matchingDetail?.titleLogoUrl
            byKey[item.key] = MovieStickerAttachment(
                mediaKey = item.key,
                tmdbId = item.tmdbId,
                mediaType = item.mediaType.wireValue,
                title = item.title,
                posterUrl = item.posterUrl ?: prev?.posterUrl,
                addedDateMillis = prev?.addedDateMillis ?: dateMillis,
                style = prev?.style ?: StickerStyle.CUTOUT.id,
                tiltDeg = NoteCodec.deterministicTilt(item.key),
                isWatched = isItemWatched,
                customCropPath = prev?.customCropPath,
                logoUrl = resolvedLogo,
                trailerYoutubeKey = resolvedYtKey,
                trailerDirectUrl = resolvedTrailer
            )
        }
        val encodedStickers = NoteCodec.encodeStickers(byKey.values.toList())
        if (existingNote != null && existingNote.stickersJson == encodedStickers) return
        val now = System.currentTimeMillis()
        val updatedNote = (existingNote ?: MovieNoteEntity(
            id = noteId,
            profileId = profileId,
            title = noteTitle,
            content = "",
            colorKey = colorKey,
            tag = tag,
            isPinned = true,
            isArchived = false,
            createdAtMillis = now,
            updatedAtMillis = now
        )).copy(
            stickersJson = encodedStickers,
            updatedAtMillis = existingNote?.updatedAtMillis ?: now
        )
        localRepo.saveNote(updatedNote)
    }

    fun applyTmdbApiKey(rawKey: String) {
        val clean = rawKey.trim()
        if (clean.isBlank()) {
            clearCustomTmdbApiKey()
            return
        }
        viewModelScope.launch {
            _isValidatingApiKey.value = true
            val check = tmdbRepo.validateApiKey(clean)
            check.onSuccess {
                tmdbRepo.setCustomApiKey(clean)
                localRepo.setCustomTmdbApiKey(clean)
                _customTmdbApiKey.value = clean
                _homeError.value = null
                _ottProviderLogos.value = emptyMap()
                _curatedFranchises.value = emptyList()
                launch { loadOttLogos() }
                loadHomeFeeds()
                loadRecommendations()
                if (_searchQuery.value.isNotBlank() || _searchFilters.value.activeCount > 0) {
                    executeSearch()
                }
                showSnack("TMDB API key applied — loading live TMDB catalog")
            }.onFailure { err ->
                showSnack(err.message ?: "Invalid TMDB API key — staying on free catalog")
            }
            _isValidatingApiKey.value = false
        }
    }

    fun clearCustomTmdbApiKey() {
        viewModelScope.launch {
            tmdbRepo.setCustomApiKey("")
            localRepo.setCustomTmdbApiKey("")
            _customTmdbApiKey.value = ""
            _homeError.value = null
            _ottProviderLogos.value = emptyMap()
            _curatedFranchises.value = emptyList()
            launch { loadOttLogos() }
            loadHomeFeeds()
            loadRecommendations()
            if (_searchQuery.value.isNotBlank() || _searchFilters.value.activeCount > 0) {
                executeSearch()
            }
            showSnack("Switched to Free Live Online Catalog")
        }
    }

    private suspend fun loadOttLogos() {
        tmdbRepo.fetchOttProviderLogos("IN").onSuccess { map ->
            if (map.isNotEmpty()) _ottProviderLogos.value = map
        }
    }

    fun setExploreMode(mode: ExploreMode) {
        val changed = _exploreMode.value != mode
        _exploreMode.value = mode
        val mappedFilter = when (mode) {
            ExploreMode.MOVIES -> HomeTypeFilter.MOVIES
            ExploreMode.TV -> HomeTypeFilter.TV
            ExploreMode.ANIME_CARTOONS -> HomeTypeFilter.ALL
            ExploreMode.FRANCHISES -> HomeTypeFilter.MOVIES
        }
        _homeTypeFilter.value = mappedFilter
        _searchTypeFilter.value = mappedFilter

        val hasActiveSearch = _searchQuery.value.isNotBlank() || _searchFilters.value.activeCount > 0
        if (hasActiveSearch) {
            executeSearch()
        } else if (changed) {
            loadHomeFeeds()
        } else if (mode == ExploreMode.FRANCHISES && _curatedFranchises.value.isEmpty()) {
            loadCuratedFranchises()
        }
    }

    fun setHomeTypeFilter(filter: HomeTypeFilter) {
        val mode = if (filter == HomeTypeFilter.TV) ExploreMode.TV else ExploreMode.MOVIES
        setExploreMode(mode)
    }

    fun loadHomeFeeds(overridePreferredLanguages: List<String>? = null) {
        viewModelScope.launch {
            val mode = _exploreMode.value
            if (mode == ExploreMode.FRANCHISES) {
                loadCuratedFranchises()
                return@launch
            }

            _isHomeLoading.value = true
            _homeError.value = null
            val filterAdult = uiState.value.filter18Plus
            val prefLangs = overridePreferredLanguages ?: uiState.value.preferredLanguageIsos
            val specs = if (mode == ExploreMode.ANIME_CARTOONS) {
                HomeCategories.ANIME_CARTOONS_CATEGORIES
            } else {
                val targetType = if (mode == ExploreMode.TV) TmdbMediaType.TV else TmdbMediaType.MOVIE
                HomeCategories.forType(
                    type = targetType,
                    filterAdult = filterAdult,
                    preferredLanguages = prefLangs
                )
            }

            _homeShelves.value = specs.map { HomeShelfState(it, isLoading = true) }

            val updated = specs.map { spec ->
                async {
                    val res = tmdbRepo.fetchCategory(
                        spec = spec,
                        overrideType = spec.mediaType,
                        page = 1,
                        filterAdult = filterAdult
                    )
                    HomeShelfState(spec = spec, items = res.getOrDefault(emptyList()), isLoading = false)
                }
            }.awaitAll()

            _homeShelves.value = updated
            if (updated.all { it.items.isEmpty() }) {
                _homeError.value = "Could not load online catalog right now. Check your internet connection and tap Retry."
            }
            _isHomeLoading.value = false
        }
    }

    private fun loadCuratedFranchises() {
        if (_isFranchisesLoading.value) return
        viewModelScope.launch {
            _isFranchisesLoading.value = true
            _homeError.value = null
            val res = tmdbRepo.fetchCuratedFranchises(filterAdult = uiState.value.filter18Plus)
            res.onSuccess { _curatedFranchises.value = it }
                .onFailure { _homeError.value = it.message ?: "Failed to load franchises" }
            _isFranchisesLoading.value = false
        }
    }

    fun loadRecommendations() {
        viewModelScope.launch {
            val current = uiState.value
            val allSaved = (
                current.watchedList.map { it.first } +
                    current.watchlist.map { it.first } +
                    current.savedMovies +
                    current.savedSeries
                ).distinctBy { it.key }
            if (allSaved.isEmpty()) {
                _recommendedItems.value = emptyList()
                _categoryRecommendations.value = emptyList()
                return@launch
            }
            _isRecsLoading.value = true
            val excludeKeys = current.watchEntriesMap.keys + current.collectionItems.map { it.titleId }.toSet()

            val catDeferred = async {
                tmdbRepo.fetchCategoryRecommendations(
                    savedItems = allSaved,
                    excludeKeys = excludeKeys,
                    filterAdult = current.filter18Plus
                )
            }
            val seedDeferred = async {
                tmdbRepo.fetchRecommendationsForSeeds(
                    seeds = allSaved,
                    excludeKeys = excludeKeys,
                    filterAdult = current.filter18Plus
                )
            }

            _categoryRecommendations.value = catDeferred.await().getOrDefault(emptyList())
            _recommendedItems.value = seedDeferred.await().getOrDefault(emptyList())
            _isRecsLoading.value = false
        }
    }

    fun openCategoryGrid(spec: HomeCategorySpec) {
        _categoryItems.value = _homeShelves.value.firstOrNull { it.spec.id == spec.id }?.items.orEmpty()
        _categoryPage.value = 1
        if (_categoryItems.value.isEmpty()) {
            loadMoreForCategory(spec, reset = true)
        }
    }

    fun openFranchiseGrid(franchise: FranchiseCollectionResult) {
        _categoryItems.value = franchise.parts
        _categoryPage.value = 1
    }

    fun loadMoreForCategory(spec: HomeCategorySpec, reset: Boolean = false) {
        if (_isCategoryLoading.value) return
        viewModelScope.launch {
            _isCategoryLoading.value = true
            val nextPage = if (reset) 1 else _categoryPage.value + 1
            val res = tmdbRepo.fetchCategory(
                spec = spec,
                overrideType = spec.mediaType,
                page = nextPage,
                filterAdult = uiState.value.filter18Plus
            )
            res.onSuccess { list ->
                val merged = if (reset) list else (_categoryItems.value + list).distinctBy { it.key }
                _categoryItems.value = merged
                _categoryPage.value = nextPage
            }.onFailure { err ->
                showSnack(err.message ?: "Failed to load more titles")
            }
            _isCategoryLoading.value = false
        }
    }

    fun onSearchQueryChange(q: String) {
        _searchQuery.value = q
    }

    fun setSearchTypeFilter(filter: HomeTypeFilter) {
        _searchTypeFilter.value = filter
        executeSearch()
    }

    fun applySearchFilters(filters: SearchFilterState) {
        _searchFilters.value = filters
        executeSearch()
    }

    fun clearSearchFilters() {
        _searchFilters.value = SearchFilterState()
        executeSearch()
    }

    fun clearSearch() {
        _searchQuery.value = ""
        _searchResults.value = emptyList()
        _franchiseSearchResults.value = emptyList()
        _searchPage.value = 1
        _hasMoreSearchResults.value = false
        _searchError.value = null
    }

    fun executeSearch() {
        viewModelScope.launch {
            val mode = _exploreMode.value
            val query = _searchQuery.value.trim()
            val filters = _searchFilters.value
            if (query.isBlank() && filters.activeCount == 0) {
                _searchResults.value = emptyList()
                _franchiseSearchResults.value = emptyList()
                _searchPage.value = 1
                _hasMoreSearchResults.value = false
                return@launch
            }

            _isSearching.value = true
            _searchPage.value = 1
            _hasMoreSearchResults.value = false
            _searchError.value = null

            if (mode == ExploreMode.FRANCHISES) {
                val res = tmdbRepo.searchFranchises(query = query, filterAdult = uiState.value.filter18Plus)
                res.onSuccess {
                    _franchiseSearchResults.value = it
                    _searchResults.value = emptyList()
                }.onFailure {
                    _searchError.value = it.message ?: "Franchise search failed"
                }
            } else {
                val effectiveType: TmdbMediaType? = when (filters.contentType) {
                    "All", "Anime", "Cartoons" -> null
                    "Movies" -> TmdbMediaType.MOVIE
                    "TV Series" -> TmdbMediaType.TV
                    else -> when (mode) {
                        ExploreMode.TV -> TmdbMediaType.TV
                        ExploreMode.ANIME_CARTOONS -> null
                        else -> TmdbMediaType.MOVIE
                    }
                }
                val isAnimeSearch = filters.contentType == "Anime" || (mode == ExploreMode.ANIME_CARTOONS && filters.contentType == "Default")
                val isCartoonSearch = filters.contentType == "Cartoons" || (mode == ExploreMode.ANIME_CARTOONS && filters.contentType == "Default")
                val res = tmdbRepo.searchPaged(
                    query = query,
                    mediaTypeFilter = effectiveType,
                    languageIso = filters.languageIso,
                    dubbedLanguageIso = filters.dubbedLanguageIso,
                    genreId = if (mode == ExploreMode.ANIME_CARTOONS && filters.genreId.isBlank()) "16" else filters.genreId,
                    ottProviderId = filters.ottProviderId,
                    ageRating = filters.ageRating,
                    releaseEra = filters.releaseEra,
                    sortBy = filters.sortBy,
                    specialStatus = filters.specialStatus,
                    animeOnly = filters.contentType == "Anime" || (isAnimeSearch && !isCartoonSearch),
                    cartoonOnly = isCartoonSearch,
                    filterAdult = uiState.value.filter18Plus,
                    page = 1
                )
                res.onSuccess { (items, hasMore) ->
                    _searchResults.value = items
                    _hasMoreSearchResults.value = hasMore
                    _franchiseSearchResults.value = emptyList()
                }.onFailure {
                    _searchError.value = it.message ?: "Search failed"
                }
            }
            _isSearching.value = false
        }
    }

    fun loadMoreSearchResults() {
        if (_isLoadingMoreSearch.value || _isSearching.value || !_hasMoreSearchResults.value) return
        val mode = _exploreMode.value
        if (mode == ExploreMode.FRANCHISES) return
        viewModelScope.launch {
            _isLoadingMoreSearch.value = true
            val nextPage = _searchPage.value + 1
            val filters = _searchFilters.value
            val query = _searchQuery.value.trim()
            val effectiveType: TmdbMediaType? = when (filters.contentType) {
                "All", "Anime", "Cartoons" -> null
                "Movies" -> TmdbMediaType.MOVIE
                "TV Series" -> TmdbMediaType.TV
                else -> when (mode) {
                    ExploreMode.TV -> TmdbMediaType.TV
                    ExploreMode.ANIME_CARTOONS -> null
                    else -> TmdbMediaType.MOVIE
                }
            }
            val isCartoonSearch = filters.contentType == "Cartoons" || (mode == ExploreMode.ANIME_CARTOONS && filters.contentType == "Default")
            val res = tmdbRepo.searchPaged(
                query = query,
                mediaTypeFilter = effectiveType,
                languageIso = filters.languageIso,
                dubbedLanguageIso = filters.dubbedLanguageIso,
                genreId = if (mode == ExploreMode.ANIME_CARTOONS && filters.genreId.isBlank()) "16" else filters.genreId,
                ottProviderId = filters.ottProviderId,
                ageRating = filters.ageRating,
                releaseEra = filters.releaseEra,
                sortBy = filters.sortBy,
                specialStatus = filters.specialStatus,
                animeOnly = filters.contentType == "Anime",
                cartoonOnly = isCartoonSearch,
                filterAdult = uiState.value.filter18Plus,
                page = nextPage
            )
            res.onSuccess { (items, hasMore) ->
                val merged = (_searchResults.value + items).distinctBy { it.key }
                _searchResults.value = merged
                _searchPage.value = nextPage
                _hasMoreSearchResults.value = hasMore && items.isNotEmpty()
            }.onFailure {
                showSnack("Could not load more results")
            }
            _isLoadingMoreSearch.value = false
        }
    }

    fun openDetail(item: MediaItem) {
        _detailState.value = RichMediaDetail(item = item)
        _detailError.value = null
        _seasonEpisodes.value = emptyList()
        viewModelScope.launch {
            _isDetailLoading.value = true
            val country = uiState.value.activeProfile?.country ?: "IN"
            val res = tmdbRepo.fetchDetail(item.tmdbId, item.mediaType, country)
            res.onSuccess { rich ->
                _detailState.value = rich
                if (item.mediaType == TmdbMediaType.TV && rich.seasons.isNotEmpty()) {
                    loadSeasonEpisodes(item.tmdbId, rich.seasons.first().seasonNumber)
                }
            }.onFailure {
                _detailError.value = "Offline or catalog unavailable — showing saved details."
            }
            _isDetailLoading.value = false
        }
    }

    fun loadSeasonEpisodes(tvId: Int, seasonNumber: Int) {
        viewModelScope.launch {
            tmdbRepo.fetchSeasonEpisodes(tvId, seasonNumber).onSuccess {
                _seasonEpisodes.value = it
            }
        }
    }

    fun closeDetail() {
        _detailState.value = null
    }

    fun openOttPlatform(platform: OttPlatformSpec) {
        _selectedOtt.value = platform
        _ottHubData.value = null
        _ottError.value = null
        viewModelScope.launch {
            _isOttLoading.value = true
            val region = uiState.value.activeProfile?.country ?: "IN"
            val res = tmdbRepo.fetchOttHub(platform, region = region, filterAdult = uiState.value.filter18Plus)
            res.onSuccess { _ottHubData.value = it }
                .onFailure { _ottError.value = it.message ?: "Failed to load ${platform.name}" }
            _isOttLoading.value = false
        }
    }

    fun closeOttPlatform() {
        _selectedOtt.value = null
        _ottHubData.value = null
        _ottError.value = null
    }

    fun saveWatchMemberships(
        item: MediaItem,
        status: WatchStatus,
        collectionIds: Set<String>,
        saveToNotes: Boolean = true
    ) {
        val profile = uiState.value.activeProfile ?: return
        viewModelScope.launch {
            localRepo.syncTitleMemberships(profile.id, item, status, collectionIds, uiState.value.customCollections)
            val isSavedInCollection = status != WatchStatus.NONE || collectionIds.isNotEmpty()
            if (isSavedInCollection || saveToNotes) {
                val now = System.currentTimeMillis()
                val (noteId, noteTitle, noteColor) = defaultNoteTarget(profile.id, item.mediaType)
                val matchingDetail = _detailState.value?.takeIf { it.item.key == item.key }
                autoAttachStickersToNote(
                    profileId = profile.id,
                    noteId = noteId,
                    noteTitle = noteTitle,
                    tag = noteTitle,
                    colorKey = noteColor,
                    itemsWithStatus = listOf(Triple(item, now, status == WatchStatus.WATCHED)),
                    logoUrl = matchingDetail?.titleLogoUrl,
                    trailerYoutubeKey = matchingDetail?.trailerYoutubeKey,
                    trailerDirectUrl = matchingDetail?.trailerDirectUrl
                )
            }
            _storageUsedKb.value = localRepo.getLocalStorageSummaryKb()
            val targetNoteLabel = if (item.mediaType == TmdbMediaType.TV) "Series" else "Movies"
            showSnack(
                if (isSavedInCollection) "Saved to Collection & \"$targetNoteLabel\" note!"
                else "Updated in ${profile.name}'s collections"
            )
            loadRecommendations()
        }
    }

    fun quickSetStatus(item: MediaItem, status: WatchStatus) {
        val profile = uiState.value.activeProfile ?: return
        viewModelScope.launch {
            localRepo.setWatchStatus(profile.id, item, status)
            if (status != WatchStatus.NONE) {
                syncCollectionToDefaultNotes(profile.id)
            }
            _storageUsedKb.value = localRepo.getLocalStorageSummaryKb()
            showSnack(if (status == WatchStatus.NONE) "Removed" else "Moved to ${status.label}")
            loadRecommendations()
        }
    }

    fun setOfflineSaveEnabled(enabled: Boolean) {
        viewModelScope.launch {
            localRepo.setOfflineSaveEnabled(enabled)
            showSnack(if (enabled) "Offline save enabled" else "Offline save skipped (optional)")
        }
    }

    fun addAllToCollection(
        items: List<MediaItem>,
        status: WatchStatus,
        existingCollectionId: String?,
        newCollectionName: String?
    ) {
        val profile = uiState.value.activeProfile ?: return
        if (items.isEmpty()) return
        viewModelScope.launch {
            val targetId = when {
                !newCollectionName.isNullOrBlank() ->
                    localRepo.createCollection(profile.id, newCollectionName.trim(), "Franchise collection").id
                else -> existingCollectionId
            }
            if (status == WatchStatus.NONE && targetId.isNullOrBlank()) {
                showSnack("Select Watched, Watchlist, or a collection")
                return@launch
            }
            // Save strictly to Collection + auto-sync only into default "Movies" / "Series" notes (never create franchise notes)
            localRepo.addAllTitlesToCollection(profile.id, items, status, targetId)
            syncCollectionToDefaultNotes(profile.id)
            _storageUsedKb.value = localRepo.getLocalStorageSummaryKb()
            val label = when {
                !newCollectionName.isNullOrBlank() -> "\"${newCollectionName.trim()}\""
                !targetId.isNullOrBlank() -> uiState.value.customCollections.firstOrNull { it.id == targetId }?.name ?: "collection"
                else -> status.label
            }
            showSnack("Added ${items.size} titles to $label")
            loadRecommendations()
        }
    }

    fun toggleEpisode(item: MediaItem, season: Int, episode: Int, watched: Boolean) {
        val profile = uiState.value.activeProfile ?: return
        viewModelScope.launch {
            localRepo.setEpisodeWatched(profile.id, item, season, episode, watched)
            if (watched) {
                syncCollectionToDefaultNotes(profile.id)
            }
        }
    }

    fun createCollection(name: String, desc: String = "") {
        val profile = uiState.value.activeProfile ?: return
        if (name.isBlank()) return
        viewModelScope.launch {
            localRepo.createCollection(profile.id, name, desc)
            showSnack("Created \"$name\"")
        }
    }

    fun renameCollection(col: CustomCollectionEntity, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            localRepo.renameCollection(col, newName)
            showSnack("Renamed collection")
        }
    }

    fun updateCollection(col: CustomCollectionEntity) {
        if (col.name.isBlank()) return
        viewModelScope.launch {
            localRepo.updateCollection(col)
            showSnack("Updated \"${col.name.trim()}\"")
        }
    }

    fun toggleHideCollection(col: CustomCollectionEntity) {
        viewModelScope.launch {
            localRepo.updateCollection(col.copy(isHidden = !col.isHidden))
            showSnack(if (!col.isHidden) "Moved \"${col.name}\" to Hidden" else "Unhid \"${col.name}\"")
        }
    }

    fun addTitleToCollection(colId: String, item: MediaItem) {
        val profile = uiState.value.activeProfile
        viewModelScope.launch {
            localRepo.addTitleToCollection(colId, item)
            if (profile != null) {
                syncCollectionToDefaultNotes(profile.id)
            }
            showSnack("Added ${item.title}")
        }
    }

    fun deleteCollection(colId: String) {
        viewModelScope.launch {
            localRepo.deleteCollection(colId)
            showSnack("Collection deleted")
        }
    }

    fun removeFromCollection(colId: String, mediaKey: String) {
        viewModelScope.launch {
            localRepo.removeTitleFromCollection(colId, mediaKey)
            showSnack("Removed from collection")
        }
    }

    fun switchProfile(profileId: String) {
        viewModelScope.launch {
            localRepo.setActiveProfileId(profileId)
            syncCollectionToDefaultNotes(profileId)
            showSnack("Switched profile")
            loadHomeFeeds()
            loadRecommendations()
        }
    }

    fun createProfile(
        name: String,
        dob: String,
        country: String,
        prefMovieLangs: List<String>,
        avatarUri: Uri?,
        pin: String?
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val id = "profile-${UUID.randomUUID().toString().take(8)}"
            val savedAvatar = avatarUri?.let { localRepo.saveProfileAvatar(id, it).getOrNull() }
            val hashed = pin?.takeIf { it.length == 4 }?.let { PinHasher.hashPin(it) }
            val profile = ProfileEntity(
                id = id,
                name = name.trim(),
                avatarUri = savedAvatar,
                dateOfBirth = dob.trim().ifBlank { "2000-01-01" },
                country = country,
                preferredMovieLanguagesCsv = prefMovieLangs.joinToString(",").ifBlank { "ta,en" },
                preferredSeriesLanguagesCsv = prefMovieLangs.joinToString(",").ifBlank { "ta,en" },
                themeMode = "dark",
                accentPreset = "emerald",
                ageFilterEnabled = true,
                maxAllowedAgeTier = "16+",
                isOwner = false,
                pinSaltBase64 = hashed?.saltBase64,
                pinHashBase64 = hashed?.hashBase64
            )
            localRepo.saveProfile(profile, makeActive = true)
            _storageUsedKb.value = localRepo.getLocalStorageSummaryKb()
            showSnack("Created \"${profile.name}\"")
            loadRecommendations()
        }
    }

    fun updateProfile(profile: ProfileEntity, newAvatarUri: Uri? = null) {
        val oldLangs = uiState.value.activeProfile?.preferredMovieLanguagesCsv
        viewModelScope.launch {
            val savedAvatar = if (newAvatarUri != null) {
                localRepo.saveProfileAvatar(profile.id, newAvatarUri).getOrNull() ?: profile.avatarUri
            } else profile.avatarUri
            localRepo.saveProfile(profile.copy(avatarUri = savedAvatar))
            _storageUsedKb.value = localRepo.getLocalStorageSummaryKb()
            if (oldLangs != profile.preferredMovieLanguagesCsv) {
                loadHomeFeeds()
            }
            showSnack("Updated ${profile.name}")
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            localRepo.deleteProfile(profileId)
            showSnack("Profile removed")
        }
    }

    fun setProfilePin(profile: ProfileEntity, pin: String?) {
        viewModelScope.launch {
            val updated = if (pin.isNullOrBlank()) {
                profile.copy(pinSaltBase64 = null, pinHashBase64 = null)
            } else {
                val hashed = PinHasher.hashPin(pin)
                profile.copy(pinSaltBase64 = hashed.saltBase64, pinHashBase64 = hashed.hashBase64)
            }
            localRepo.saveProfile(updated)
            showSnack(if (pin.isNullOrBlank()) "PIN removed" else "PIN enabled (SHA-256)")
        }
    }

    fun verifyPin(profile: ProfileEntity, pin: String): Boolean =
        PinHasher.verifyPin(pin, profile.pinSaltBase64, profile.pinHashBase64)

    fun setThemeMode(mode: ThemeModePreference) {
        val profile = uiState.value.activeProfile ?: return
        viewModelScope.launch { localRepo.saveProfile(profile.copy(themeMode = mode.id)) }
    }

    fun setAccentPreset(preset: AccentPreset) {
        val profile = uiState.value.activeProfile ?: return
        viewModelScope.launch { localRepo.saveProfile(profile.copy(accentPreset = preset.id)) }
    }

    fun setAgeFilter(enabled: Boolean) {
        val profile = uiState.value.activeProfile ?: return
        val currentIsAdult = profile.maxAllowedAgeTier == "Adult" || profile.maxAllowedAgeTier == "18+"
        val newTier = if (enabled && currentIsAdult) "16+" else if (!enabled) "Adult" else profile.maxAllowedAgeTier
        viewModelScope.launch {
            localRepo.saveProfile(profile.copy(ageFilterEnabled = enabled, maxAllowedAgeTier = newTier))
            loadHomeFeeds()
            loadRecommendations()
            if (_searchQuery.value.isNotBlank() || _searchFilters.value.activeCount > 0) {
                executeSearch()
            }
            showSnack(if (enabled) "Adult filter ON — showing up to $newTier" else "Adult filter OFF — showing all ratings")
        }
    }

    fun setMaxAgeTier(tier: String) {
        val profile = uiState.value.activeProfile ?: return
        val normalized = if (tier == "18+") "Adult" else tier
        val filterEnabled = normalized != "Adult"
        viewModelScope.launch {
            localRepo.saveProfile(profile.copy(maxAllowedAgeTier = normalized, ageFilterEnabled = filterEnabled))
            loadHomeFeeds()
            loadRecommendations()
            showSnack(if (filterEnabled) "Max rating set to $normalized (Adult hidden)" else "All ratings enabled including Adult")
        }
    }

    fun setPreferredLanguages(languageIsos: List<String>) {
        val profile = uiState.value.activeProfile ?: return
        val clean = languageIsos.map { it.trim().lowercase() }.filter { it.isNotBlank() }.distinct()
        if (clean.isEmpty()) return
        val csv = clean.joinToString(",")
        viewModelScope.launch {
            localRepo.saveProfile(
                profile.copy(
                    preferredMovieLanguagesCsv = csv,
                    preferredSeriesLanguagesCsv = csv
                )
            )
            loadHomeFeeds(overridePreferredLanguages = clean)
            val names = clean.joinToString(", ") { com.example.data.tmdb.TmdbLanguages.displayEnglish(it) }
            showSnack("Explore priority: $names")
        }
    }

    fun saveProfileEmail(email: String) {
        val profile = uiState.value.activeProfile ?: return
        val trimmed = email.trim()
        viewModelScope.launch {
            localRepo.saveProfile(profile.copy(email = trimmed))
            showSnack(if (trimmed.isBlank()) "Email cleared" else "Email saved to profile on this device")
        }
    }

    suspend fun exportBackupJson(): String = localRepo.exportBackupJson()

    fun previewBackupImport(json: String) {
        viewModelScope.launch {
            localRepo.parseAndPreviewBackup(json)
                .onSuccess { _importPreview.value = it }
                .onFailure { showSnack("Invalid backup: ${it.message}") }
        }
    }

    fun dismissImportPreview() { _importPreview.value = null }

    fun confirmImport(replaceAll: Boolean) {
        val preview = _importPreview.value ?: return
        viewModelScope.launch {
            localRepo.applyBackupImport(preview.payload, replaceAll)
            _importPreview.value = null
            _storageUsedKb.value = localRepo.getLocalStorageSummaryKb()
            showSnack(if (replaceAll) "Replaced local lists" else "Merged backup")
        }
    }

    fun saveNote(note: MovieNoteEntity) {
        val profileId = uiState.value.activeProfile?.id ?: return
        viewModelScope.launch {
            localRepo.saveNote(note.copy(profileId = profileId))
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            localRepo.deleteNote(noteId)
            showSnack("Note deleted")
        }
    }

    fun togglePinNote(note: MovieNoteEntity) {
        viewModelScope.launch {
            localRepo.saveNote(note.copy(isPinned = !note.isPinned))
            showSnack(if (!note.isPinned) "Note pinned" else "Note unpinned")
        }
    }

    fun toggleArchiveNote(note: MovieNoteEntity) {
        viewModelScope.launch {
            localRepo.saveNote(note.copy(isArchived = !note.isArchived))
            showSnack(if (!note.isArchived) "Moved to Archive" else "Restored from Archive")
        }
    }

    fun toggleHideNote(note: MovieNoteEntity) {
        viewModelScope.launch {
            localRepo.saveNote(note.copy(isHidden = !note.isHidden))
            showSnack(if (!note.isHidden) "Note hidden in Vault" else "Note unhidden")
        }
    }

    fun setVaultPassword(password: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val ok = runCatching {
                localRepo.setVaultPassword(password)
                _isVaultUnlocked.value = true
                showSnack("Hidden Vault password set")
            }.isSuccess
            onDone(ok)
        }
    }

    fun unlockVault(password: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = localRepo.verifyVaultPassword(password)
            if (ok) {
                _isVaultUnlocked.value = true
            }
            onResult(ok)
        }
    }

    fun changeVaultPassword(oldPassword: String, newPassword: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = localRepo.verifyVaultPassword(oldPassword)
            if (ok) {
                localRepo.setVaultPassword(newPassword)
                _isVaultUnlocked.value = true
                showSnack("Vault password updated")
            }
            onResult(ok)
        }
    }

    fun clearVaultPassword() {
        viewModelScope.launch {
            localRepo.clearVaultPassword()
            _isVaultUnlocked.value = false
            showSnack("Vault password removed")
        }
    }

    fun lockVault() {
        _isVaultUnlocked.value = false
    }

    fun saveStickerCrop(
        mediaKey: String,
        bitmap: Bitmap,
        onSaved: (String) -> Unit
    ) {
        viewModelScope.launch {
            localRepo.saveStickerCropBitmap(mediaKey, bitmap)
                .onSuccess { path ->
                    _storageUsedKb.value = localRepo.getLocalStorageSummaryKb()
                    onSaved(path)
                }
                .onFailure {
                    showSnack("Could not save sticker cutout")
                }
        }
    }

    fun saveManualCutoutToWatchedNote(
        item: MediaItem,
        bitmap: Bitmap
    ) {
        val profile = uiState.value.activeProfile ?: return
        viewModelScope.launch {
            localRepo.saveStickerCropBitmap(item.key, bitmap)
                .onSuccess { path ->
                    val (noteId, noteTitle, noteColor) = defaultNoteTarget(profile.id, item.mediaType)
                    val existingNote = localRepo.observeNotes(profile.id).first().firstOrNull { it.id == noteId }
                    val currentStickers = existingNote?.let { NoteCodec.parseStickers(it.stickersJson) }.orEmpty()
                    val byKey = linkedMapOf<String, MovieStickerAttachment>()
                    currentStickers.forEach { byKey[it.mediaKey] = it }
                    val now = System.currentTimeMillis()
                    val prev = byKey[item.key]
                    byKey[item.key] = (prev ?: MovieStickerAttachment(
                        mediaKey = item.key,
                        tmdbId = item.tmdbId,
                        mediaType = item.mediaType.wireValue,
                        title = item.title,
                        posterUrl = item.posterUrl,
                        addedDateMillis = now,
                        style = StickerStyle.CUTOUT.id,
                        tiltDeg = NoteCodec.deterministicTilt(item.key),
                        isWatched = true
                    )).copy(
                        posterUrl = item.posterUrl ?: prev?.posterUrl,
                        customCropPath = path
                    )
                    val updatedNote = (existingNote ?: MovieNoteEntity(
                        id = noteId,
                        profileId = profile.id,
                        title = noteTitle,
                        content = "",
                        colorKey = noteColor,
                        tag = noteTitle,
                        isPinned = true,
                        createdAtMillis = now,
                        updatedAtMillis = now
                    )).copy(
                        stickersJson = NoteCodec.encodeStickers(byKey.values.toList()),
                        updatedAtMillis = now
                    )
                    localRepo.saveNote(updatedNote)
                    _storageUsedKb.value = localRepo.getLocalStorageSummaryKb()
                    showSnack("Cut & saved ${item.title} sticker to \"$noteTitle\" note!")
                }
                .onFailure {
                    showSnack("Could not save poster cutout")
                }
        }
    }

    fun duplicateNote(note: MovieNoteEntity) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val copy = note.copy(
                id = "note-${UUID.randomUUID().toString().take(10)}",
                title = if (note.title.isBlank()) "Copy" else "${note.title} (Copy)",
                isPinned = false,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            localRepo.saveNote(copy)
            showSnack("Note duplicated")
        }
    }

    fun searchMoviesForNote(query: String) {
        val clean = query.trim()
        noteSearchJob?.cancel()
        if (clean.isBlank()) {
            _noteMovieSearchResults.value = emptyList()
            _isSearchingNoteMovies.value = false
            _noteMovieSearchError.value = null
            return
        }
        noteSearchJob = viewModelScope.launch {
            _isSearchingNoteMovies.value = true
            _noteMovieSearchError.value = null
            kotlinx.coroutines.delay(280L)
            val res = tmdbRepo.searchPaged(
                query = clean,
                mediaTypeFilter = null,
                languageIso = "",
                genreId = "",
                ottProviderId = "",
                ageRating = "All",
                filterAdult = uiState.value.filter18Plus,
                page = 1
            )
            res.onSuccess { (items, _) ->
                _noteMovieSearchResults.value = items
            }.onFailure { err ->
                _noteMovieSearchResults.value = emptyList()
                _noteMovieSearchError.value = err.message ?: "Offline — you can still add \"$clean\" directly"
            }
            _isSearchingNoteMovies.value = false
        }
    }

    fun clearNoteMovieSearch() {
        noteSearchJob?.cancel()
        _noteMovieSearchResults.value = emptyList()
        _isSearchingNoteMovies.value = false
        _noteMovieSearchError.value = null
    }

    suspend fun resolveStickerOfficialMedia(sticker: MovieStickerAttachment): MovieStickerAttachment {
        val mType = if (sticker.mediaType == "tv") TmdbMediaType.TV else TmdbMediaType.MOVIE
        val media = tmdbRepo.resolveStickerOfficialMedia(sticker.title, sticker.tmdbId, mType)
        return sticker.copy(
            tmdbId = if (sticker.tmdbId <= 0 && media.resolvedTmdbId != null) media.resolvedTmdbId else sticker.tmdbId,
            posterUrl = sticker.posterUrl ?: media.posterUrl,
            logoUrl = if (media.tmdbVerified) media.logoUrl else (sticker.logoUrl ?: media.logoUrl),
            trailerYoutubeKey = if (media.tmdbVerified && media.trailerYoutubeKey != null) media.trailerYoutubeKey else (sticker.trailerYoutubeKey ?: media.trailerYoutubeKey),
            trailerDirectUrl = media.trailerDirectUrl ?: sticker.trailerDirectUrl
        )
    }

    fun getCachedTrailerUrl(item: MediaItem): String? =
        _detailState.value?.takeIf { it.item.key == item.key }?.trailerDirectUrl
            ?: tmdbRepo.getCachedDirectTrailer(item.key)

    suspend fun resolveTrailerUrlForRift(item: MediaItem): String? {
        val current = _detailState.value?.takeIf { it.item.key == item.key }
        return current?.trailerDirectUrl
            ?: tmdbRepo.getCachedDirectTrailer(item.key)
            ?: tmdbRepo.resolveQuickTrailerUrl(item)
    }

    fun showSnack(msg: String) { _snackMessage.value = msg }
    fun consumeSnack() { _snackMessage.value = null }
}
