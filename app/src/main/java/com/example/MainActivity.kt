package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import coil.Coil
import coil.ImageLoader
import okhttp3.OkHttpClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.MovieNoteEntity
import com.example.data.MovieStickerAttachment
import com.example.data.NoteCodec
import com.example.data.NoteColorTheme
import com.example.data.ProfileEntity
import com.example.data.StickerStyle
import com.example.model.WatchStatus
import com.example.data.tmdb.HomeCategorySpec
import com.example.data.tmdb.MediaItem
import com.example.ui.MainViewModel
import com.example.ui.components.MassLaunchSplash
import com.example.ui.components.MovieRiftEntryAnimation
import com.example.ui.components.PinKeypadDialog
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.VaultDialogMode
import com.example.ui.components.VaultPasswordDialog
import com.example.ui.screens.CategoryGridScreen
import com.example.ui.screens.CollectionScreenV2
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.ExploreScreenV2
import com.example.ui.screens.HelpSettingsScreen
import com.example.ui.screens.NoteEditorScreen
import com.example.ui.screens.NotesScreen
import com.example.ui.screens.OttDetailScreen
import com.example.ui.screens.ProfilePhotoDialog
import com.example.ui.theme.ScreenlistTheme
import kotlinx.coroutines.launch

// 3 bottom navigation tabs: Explore, My Collection & Notes (Settings opens via top-right ProfileAvatar!)
enum class ScreenlistTab(val route: String, val label: String) {
    EXPLORE("explore", "Explore"),
    COLLECTION("collection", "Collection"),
    NOTES("notes", "Notes")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Coil.setImageLoader {
            ImageLoader.Builder(this)
                .okHttpClient {
                    OkHttpClient.Builder()
                        .addInterceptor { chain ->
                            val req = chain.request().newBuilder()
                                .header("User-Agent", "MyScreenlist/4.0 (Android; Coil)")
                                .build()
                            chain.proceed(req)
                        }
                        .build()
                }
                .crossfade(true)
                .build()
        }
        enableEdgeToEdge()
        setContent {
            MyScreenlistApp()
        }
    }
}

@Composable
fun MyScreenlistApp(vm: MainViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val detail by vm.detailState.collectAsStateWithLifecycle()
    val isDetailLoading by vm.isDetailLoading.collectAsStateWithLifecycle()
    val detailError by vm.detailError.collectAsStateWithLifecycle()
    val seasonEpisodes by vm.seasonEpisodes.collectAsStateWithLifecycle()
    val categoryItems by vm.categoryItems.collectAsStateWithLifecycle()
    val isCategoryLoading by vm.isCategoryLoading.collectAsStateWithLifecycle()
    val selectedOtt by vm.selectedOtt.collectAsStateWithLifecycle()
    val ottHubData by vm.ottHubData.collectAsStateWithLifecycle()
    val isOttLoading by vm.isOttLoading.collectAsStateWithLifecycle()
    val ottError by vm.ottError.collectAsStateWithLifecycle()
    val noteMovieSearchResults by vm.noteMovieSearchResults.collectAsStateWithLifecycle()
    val isSearchingNoteMovies by vm.isSearchingNoteMovies.collectAsStateWithLifecycle()
    val noteMovieSearchError by vm.noteMovieSearchError.collectAsStateWithLifecycle()

    var showSplash by remember { mutableStateOf(true) }
    var currentTab by remember { mutableStateOf(ScreenlistTab.EXPLORE) }
    var showSettings by remember { mutableStateOf(false) }
    var activeCategorySpec by remember { mutableStateOf<HomeCategorySpec?>(null) }
    var activeFranchiseTitle by remember { mutableStateOf<String?>(null) }
    var editProfileTarget by remember { mutableStateOf<ProfileEntity?>(null) }
    var pinChallengeProfile by remember { mutableStateOf<ProfileEntity?>(null) }
    var pinChallengeError by remember { mutableStateOf<String?>(null) }
    var riftTarget by remember { mutableStateOf<MediaItem?>(null) }
    var activeNote by remember { mutableStateOf<MovieNoteEntity?>(null) }
    var openPickerForActiveNote by remember { mutableStateOf(false) }

    // Centralized Vault password gate for Hidden Notes & Hidden Collections
    var vaultDialogMode by remember { mutableStateOf<VaultDialogMode?>(null) }
    var vaultDialogError by remember { mutableStateOf<String?>(null) }
    var vaultPendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val requestUnlockVault: (() -> Unit) -> Unit = { onUnlocked ->
        when {
            !state.hasVaultPassword -> {
                vaultDialogError = null
                vaultPendingAction = onUnlocked
                vaultDialogMode = VaultDialogMode.SETUP
            }
            state.isVaultUnlocked -> onUnlocked()
            else -> {
                vaultDialogError = null
                vaultPendingAction = onUnlocked
                vaultDialogMode = VaultDialogMode.UNLOCK
            }
        }
    }

    val requireVaultSetup: (() -> Unit) -> Unit = { onReady ->
        if (state.hasVaultPassword) {
            onReady()
        } else {
            vaultDialogError = null
            vaultPendingAction = onReady
            vaultDialogMode = VaultDialogMode.SETUP
        }
    }

    // Hoisted scroll states stay permanently attached because Scaffold never unmounts!
    // Going into a movie / category / OTT / settings and pressing Back returns to the EXACT scroll spot.
    val exploreListState = rememberLazyListState()
    val collectionListState = rememberLazyListState()
    val notesListState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val createNewNote: (Boolean) -> Unit = { _ ->
        val profileId = state.activeProfile?.id ?: "default"
        val now = System.currentTimeMillis()
        openPickerForActiveNote = false
        activeNote = MovieNoteEntity(
            profileId = profileId,
            title = "",
            tag = "Personal",
            stickersJson = "[]",
            createdAtMillis = now,
            updatedAtMillis = now
        )
    }

    val openSyncedDefaultMoviesNote: () -> Unit = {
        val profileId = state.activeProfile?.id ?: "default"
        val defaultId = "default_movies_$profileId"
        val existing = state.notes.firstOrNull { it.id == defaultId }
        if (existing != null) {
            openPickerForActiveNote = false
            activeNote = existing
        } else {
            val now = System.currentTimeMillis()
            val movieStickers = state.savedMovies.map { item ->
                val entry = state.watchEntriesMap[item.key]
                MovieStickerAttachment(
                    mediaKey = item.key,
                    tmdbId = item.tmdbId,
                    mediaType = item.mediaType.wireValue,
                    title = item.title,
                    posterUrl = item.posterUrl,
                    addedDateMillis = entry?.watchDateMillis ?: entry?.updatedAtMillis ?: now,
                    style = StickerStyle.CUTOUT.id,
                    tiltDeg = NoteCodec.deterministicTilt(item.key),
                    isWatched = entry?.status == WatchStatus.WATCHED.id
                )
            }
            openPickerForActiveNote = movieStickers.isEmpty()
            activeNote = MovieNoteEntity(
                id = defaultId,
                profileId = profileId,
                title = "Movies",
                tag = "Movies",
                colorKey = NoteColorTheme.AMBER.id,
                isPinned = true,
                stickersJson = NoteCodec.encodeStickers(movieStickers),
                createdAtMillis = now,
                updatedAtMillis = now
            )
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackMessage) {
        val msg = state.snackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.consumeSnack()
    }

    val openDetailWithRift: (MediaItem) -> Unit = { item ->
        vm.openDetail(item)
        riftTarget = item
    }

    val openProfileSafely: (ProfileEntity) -> Unit = { target ->
        if (target.id != state.activeProfile?.id) {
            if (target.hasPin) {
                pinChallengeError = null
                pinChallengeProfile = target
            } else {
                vm.switchProfile(target.id)
            }
        }
    }

    ScreenlistTheme(
        themeMode = state.themeMode,
        accentPreset = state.accentPreset
    ) {
        val colors = MaterialTheme.colorScheme

        Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
            if (!state.isReady) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = colors.primary)
                }
            } else {
                // Keep the primary Scaffold continuously mounted so LazyListStates never detach or glitch!
                Scaffold(
                    containerColor = colors.background,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Column(
                            modifier = Modifier
                                .background(colors.surface)
                                .statusBarsPadding()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.loki_tree_app_icon_1798713772535),
                                    contentDescription = "My Screenlist icon",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "My Screenlist",
                                    color = colors.onSurface,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.3).sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .clickable { showSettings = true }
                                        .semantics { contentDescription = "Open Settings" }
                                        .testTag("top_bar_profile_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    ProfileAvatar(
                                        name = state.activeProfile?.name ?: "My Profile",
                                        avatarUri = state.activeProfile?.avatarUri,
                                        size = 34.dp,
                                        isActive = true
                                    )
                                }
                            }
                            HorizontalDivider(color = colors.outlineVariant)
                        }
                    },
                    bottomBar = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(colors.surface)
                                .navigationBarsPadding()
                        ) {
                            HorizontalDivider(color = colors.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(58.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ScreenlistTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) colors.primaryContainer else Color.Transparent,
                                        border = if (selected) BorderStroke(1.2.dp, colors.primary) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                            .clickable { currentTab = tab }
                                            .testTag("nav_${tab.route}")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = tab.label,
                                                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                                fontSize = 14.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "screenlist_tabs",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) { tab ->
                        when (tab) {
                            ScreenlistTab.EXPLORE -> ExploreScreenV2(
                                state = state,
                                listState = exploreListState,
                                onQueryChange = vm::onSearchQueryChange,
                                onSubmitSearch = vm::executeSearch,
                                onClearSearch = vm::clearSearch,
                                onApplyFilters = vm::applySearchFilters,
                                onClearFilters = vm::clearSearchFilters,
                                onExploreModeChange = vm::setExploreMode,
                                onCategoryClick = { spec ->
                                    activeFranchiseTitle = null
                                    activeCategorySpec = spec
                                    vm.openCategoryGrid(spec)
                                },
                                onFranchiseClick = { franchise ->
                                    activeCategorySpec = null
                                    activeFranchiseTitle = franchise.name
                                    vm.openFranchiseGrid(franchise)
                                },
                                onOttClick = { platform ->
                                    vm.openOttPlatform(platform)
                                },
                                onAddAllFranchise = { franchise, status, existingId, newName ->
                                    vm.addAllToCollection(franchise.parts, status, existingId, newName)
                                },
                                onItemClick = openDetailWithRift,
                                onRetry = { vm.loadHomeFeeds() },
                                onLoadMoreSearch = vm::loadMoreSearchResults
                            )

                            ScreenlistTab.COLLECTION -> CollectionScreenV2(
                                state = state,
                                listState = collectionListState,
                                onCreateCollection = vm::createCollection,
                                onRenameCollection = vm::renameCollection,
                                onUpdateCollection = vm::updateCollection,
                                onToggleHideCollection = vm::toggleHideCollection,
                                onAddTitleToCollection = vm::addTitleToCollection,
                                onRemoveTitleFromCollection = vm::removeFromCollection,
                                onDeleteCollection = vm::deleteCollection,
                                onRefreshRecommendations = vm::loadRecommendations,
                                onItemClick = openDetailWithRift,
                                onCreateStickerNote = {
                                    currentTab = ScreenlistTab.NOTES
                                    openSyncedDefaultMoviesNote()
                                },
                                onRequestUnlockVault = requestUnlockVault,
                                onRequireVaultSetup = requireVaultSetup,
                                onLockVault = vm::lockVault
                            )

                            ScreenlistTab.NOTES -> NotesScreen(
                                state = state,
                                listState = notesListState,
                                onOpenNote = { note ->
                                    openPickerForActiveNote = false
                                    activeNote = note
                                },
                                onCreateNote = createNewNote,
                                onTogglePin = vm::togglePinNote,
                                onToggleArchive = vm::toggleArchiveNote,
                                onToggleHide = vm::toggleHideNote,
                                onDuplicateNote = vm::duplicateNote,
                                onDeleteNote = vm::deleteNote,
                                onRequestUnlockVault = requestUnlockVault,
                                onLockVault = vm::lockVault
                            )
                        }
                    }
                }

                // Overlay 1: Category / Franchise Full Grid
                AnimatedVisibility(
                    visible = activeCategorySpec != null || activeFranchiseTitle != null,
                    enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220)),
                    exit = fadeOut(tween(160))
                ) {
                    val catSpec = activeCategorySpec
                    val franTitle = activeFranchiseTitle
                    CategoryGridScreen(
                        spec = catSpec,
                        titleOverride = franTitle,
                        items = categoryItems,
                        watchEntries = state.watchEntriesMap,
                        isLoading = isCategoryLoading,
                        showLoadMore = catSpec != null,
                        customCollections = state.customCollections,
                        onAddAllToCollection = if (franTitle != null) {
                            { status, existingId, newName ->
                                vm.addAllToCollection(categoryItems, status, existingId, newName)
                            }
                        } else null,
                        onBack = {
                            activeCategorySpec = null
                            activeFranchiseTitle = null
                        },
                        onLoadMore = { catSpec?.let { vm.loadMoreForCategory(it) } },
                        onItemClick = openDetailWithRift
                    )
                }

                // Overlay 2: OTT Platform Hub
                AnimatedVisibility(
                    visible = selectedOtt != null,
                    enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 10 },
                    exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 10 }
                ) {
                    selectedOtt?.let { ott ->
                        OttDetailScreen(
                            platform = ott,
                            hubData = ottHubData,
                            logoUrl = state.ottProviderLogos[ott.id],
                            isLoading = isOttLoading,
                            errorText = ottError,
                            onBack = { vm.closeOttPlatform() },
                            onRetry = { vm.openOttPlatform(ott) },
                            onItemClick = openDetailWithRift
                        )
                    }
                }

                // Overlay 3: Movie / Series Detail Screen (revealed seamlessly by the District rift tear!)
                AnimatedVisibility(
                    visible = detail != null,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(180))
                ) {
                    detail?.let { currentDetail ->
                        DetailScreen(
                            detail = currentDetail,
                            isLoading = isDetailLoading,
                            errorText = detailError,
                            watchEntry = state.watchEntriesMap[currentDetail.item.key],
                            customCollections = state.customCollections,
                            collectionItems = state.collectionItems,
                            episodeProgress = state.episodeProgress,
                            seasonEpisodes = seasonEpisodes,
                            onBack = {
                                riftTarget = null
                                vm.closeDetail()
                            },
                            onSelectItem = openDetailWithRift,
                            onSelectSeason = { seasonNum -> vm.loadSeasonEpisodes(currentDetail.item.tmdbId, seasonNum) },
                            onToggleEpisode = { s, ep, watched -> vm.toggleEpisode(currentDetail.item, s, ep, watched) },
                            onSaveMemberships = { status, colIds, saveToNotes -> vm.saveWatchMemberships(currentDetail.item, status, colIds, saveToNotes) },
                            onCreateCollection = { name -> vm.createCollection(name) },
                            offlineSaveEnabled = state.offlineSaveEnabled,
                            onToggleOfflineSave = vm::setOfflineSaveEnabled,
                            onSaveManualCutout = { mediaItem, bitmap ->
                                vm.saveManualCutoutToWatchedNote(mediaItem, bitmap)
                            }
                        )
                    }
                }

                // Overlay 4: Settings
                AnimatedVisibility(
                    visible = showSettings,
                    enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 12 },
                    exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 12 }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(colors.background)
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        HelpSettingsScreen(
                            state = state,
                            onBack = { showSettings = false },
                            onEditProfile = { editProfileTarget = it },
                            onSwitchProfile = openProfileSafely,
                            onCreateProfile = vm::createProfile,
                            onUpdateProfileAvatar = { profile, uri -> vm.updateProfile(profile, uri) },
                            onSaveProfileEmail = vm::saveProfileEmail,
                            onSetProfilePin = vm::setProfilePin,
                            onSetAgeFilter = vm::setAgeFilter,
                            onSetMaxAgeTier = vm::setMaxAgeTier,
                            onSetPreferredLanguages = { langs ->
                                vm.setPreferredLanguages(langs)
                                coroutineScope.launch {
                                    exploreListState.scrollToItem(0)
                                }
                            },
                            onSetThemeMode = vm::setThemeMode,
                            onSetAccentPreset = vm::setAccentPreset,
                            onManageVaultPassword = {
                                vaultDialogError = null
                                vaultPendingAction = null
                                vaultDialogMode = if (state.hasVaultPassword) VaultDialogMode.CHANGE else VaultDialogMode.SETUP
                            },
                            onSetOfflineSaveEnabled = vm::setOfflineSaveEnabled,
                            onApplyTmdbApiKey = { key ->
                                vm.applyTmdbApiKey(key)
                                coroutineScope.launch {
                                    exploreListState.scrollToItem(0)
                                }
                            },
                            onUseFreeCatalog = {
                                vm.clearCustomTmdbApiKey()
                                coroutineScope.launch {
                                    exploreListState.scrollToItem(0)
                                }
                            },
                            onExportJson = vm::exportBackupJson,
                            onPreviewImport = vm::previewBackupImport,
                            onConfirmImport = vm::confirmImport,
                            onDismissImport = vm::dismissImportPreview,
                            onNotify = vm::showSnack,
                            showBackButton = true
                        )
                    }
                }

                // Overlay 5: Full-screen Note & Movie Sticker Editor
                AnimatedVisibility(
                    visible = activeNote != null,
                    enter = slideInVertically(tween(240)) { it / 6 } + fadeIn(tween(180)),
                    exit = slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(150))
                ) {
                    activeNote?.let { note ->
                        NoteEditorScreen(
                            initialNote = note,
                            state = state,
                            noteMovieSearchResults = noteMovieSearchResults,
                            isSearchingNoteMovies = isSearchingNoteMovies,
                            noteMovieSearchError = noteMovieSearchError,
                            onSearchMoviesForNote = vm::searchMoviesForNote,
                            onClearNoteMovieSearch = vm::clearNoteMovieSearch,
                            onSave = vm::saveNote,
                            onClose = {
                                vm.clearNoteMovieSearch()
                                activeNote = null
                                openPickerForActiveNote = false
                            },
                            onDelete = vm::deleteNote,
                            onDuplicate = vm::duplicateNote,
                            onOpenMovieDetail = openDetailWithRift,
                            onSaveStickerCrop = { key, bmp, onSaved ->
                                vm.saveStickerCrop(key, bmp, onSaved)
                            },
                            onResolveStickerMedia = vm::resolveStickerOfficialMedia,
                            onRequireVaultSetup = requireVaultSetup,
                            onNotify = vm::showSnack,
                            openStickerPickerOnStart = openPickerForActiveNote
                        )
                    }
                }

                // Trailer-effects + portal entry animation (~5s video clip with skip)!
                // Completely unmounts as soon as it finishes so scrolling & taps are 100% unobstructed.
                riftTarget?.let { target ->
                    MovieRiftEntryAnimation(
                        item = target,
                        initialTrailerUrl = detail?.takeIf { it.item.key == target.key }?.trailerDirectUrl
                            ?: vm.getCachedTrailerUrl(target),
                        onResolveTrailerUrl = { vm.resolveTrailerUrlForRift(target) },
                        onFinished = { riftTarget = null }
                    )
                }
            }

            // Mass entrance splash animation overlay on launch!
            if (showSplash) {
                MassLaunchSplash(onFinished = { showSplash = false })
            }
        }

        editProfileTarget?.let { target ->
            ProfilePhotoDialog(
                dialogTitle = "Edit Profile",
                initial = target,
                onDismiss = { editProfileTarget = null },
                onSave = { name, dob, country, langs, avatarUri, _ ->
                    vm.updateProfile(
                        target.copy(
                            name = name,
                            dateOfBirth = dob,
                            country = country,
                            preferredMovieLanguagesCsv = langs.joinToString(",")
                        ),
                        avatarUri
                    )
                    editProfileTarget = null
                }
            )
        }

        pinChallengeProfile?.let { target ->
            PinKeypadDialog(
                title = "Unlock ${target.name}",
                subtitle = "Enter the 4-digit PIN (salted SHA-256 verified locally).",
                errorMessage = pinChallengeError,
                onDismiss = { pinChallengeProfile = null },
                onPinComplete = { pin ->
                    if (vm.verifyPin(target, pin)) {
                        pinChallengeProfile = null
                        vm.switchProfile(target.id)
                    } else {
                        pinChallengeError = "Incorrect PIN. Try again."
                    }
                }
            )
        }

        vaultDialogMode?.let { mode ->
            VaultPasswordDialog(
                mode = mode,
                errorMessage = vaultDialogError,
                onDismiss = {
                    vaultDialogMode = null
                    vaultDialogError = null
                    vaultPendingAction = null
                },
                onSubmitSetup = { password ->
                    vm.setVaultPassword(password) { ok ->
                        if (ok) {
                            val pending = vaultPendingAction
                            vaultDialogMode = null
                            vaultDialogError = null
                            vaultPendingAction = null
                            pending?.invoke()
                        } else {
                            vaultDialogError = "Password must be at least 4 characters."
                        }
                    }
                },
                onSubmitUnlock = { password ->
                    vm.unlockVault(password) { ok ->
                        if (ok) {
                            val pending = vaultPendingAction
                            vaultDialogMode = null
                            vaultDialogError = null
                            vaultPendingAction = null
                            pending?.invoke()
                        } else {
                            vaultDialogError = "Incorrect password. Try again."
                        }
                    }
                },
                onSubmitChange = { oldPass, newPass ->
                    vm.changeVaultPassword(oldPass, newPass) { ok ->
                        if (ok) {
                            vaultDialogMode = null
                            vaultDialogError = null
                        } else {
                            vaultDialogError = "Current password is incorrect."
                        }
                    }
                },
                onRemovePassword = {
                    vm.clearVaultPassword()
                    vaultDialogMode = null
                    vaultDialogError = null
                }
            )
        }
    }
}
