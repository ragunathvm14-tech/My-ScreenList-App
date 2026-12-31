package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.tmdb.MediaItem
import com.example.model.WatchStatus
import com.example.security.PinHasher
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private val Context.screenlistPrefs: DataStore<Preferences> by preferencesDataStore(name = "screenlist_v5_prefs")

class ScreenlistRepository(
    private val context: Context,
    private val dao: ScreenlistDao
) {
    private val activeProfileKey = stringPreferencesKey("active_profile_id")
    private val offlineSaveKey = booleanPreferencesKey("offline_save_enabled")
    private val customTmdbApiKeyKey = stringPreferencesKey("custom_tmdb_api_key")
    private val vaultPassSaltKey = stringPreferencesKey("vault_pass_salt")
    private val vaultPassHashKey = stringPreferencesKey("vault_pass_hash")

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val backupAdapter = moshi.adapter(ScreenlistBackupPayload::class.java).indent("  ")

    val profilesFlow: Flow<List<ProfileEntity>> = dao.observeProfiles()
    val savedTitlesFlow: Flow<List<SavedTitleEntity>> = dao.observeSavedTitles()
    val activeProfileIdFlow: Flow<String?> = context.screenlistPrefs.data.map { it[activeProfileKey] }
    val offlineSaveEnabledFlow: Flow<Boolean> = context.screenlistPrefs.data.map { it[offlineSaveKey] ?: false }
    val customTmdbApiKeyFlow: Flow<String> = context.screenlistPrefs.data.map { it[customTmdbApiKeyKey].orEmpty() }
    val hasVaultPasswordFlow: Flow<Boolean> = context.screenlistPrefs.data.map {
        !it[vaultPassSaltKey].isNullOrBlank() && !it[vaultPassHashKey].isNullOrBlank()
    }

    suspend fun setVaultPassword(password: String) {
        val clean = password.trim()
        require(clean.length >= 4) { "Password must be at least 4 characters." }
        val salted = PinHasher.hashPin(clean)
        context.screenlistPrefs.edit { prefs ->
            prefs[vaultPassSaltKey] = salted.saltBase64
            prefs[vaultPassHashKey] = salted.hashBase64
        }
    }

    suspend fun verifyVaultPassword(password: String): Boolean {
        val prefs = context.screenlistPrefs.data.first()
        return PinHasher.verifyPin(
            pin = password.trim(),
            saltBase64 = prefs[vaultPassSaltKey],
            hashBase64 = prefs[vaultPassHashKey]
        )
    }

    suspend fun clearVaultPassword() {
        context.screenlistPrefs.edit { prefs ->
            prefs.remove(vaultPassSaltKey)
            prefs.remove(vaultPassHashKey)
        }
    }

    suspend fun setOfflineSaveEnabled(enabled: Boolean) {
        context.screenlistPrefs.edit { it[offlineSaveKey] = enabled }
    }

    suspend fun setCustomTmdbApiKey(key: String) {
        val clean = key.trim()
        context.screenlistPrefs.edit { prefs ->
            if (clean.isBlank()) prefs.remove(customTmdbApiKeyKey)
            else prefs[customTmdbApiKeyKey] = clean
        }
    }

    fun observeWatchEntries(profileId: String): Flow<List<WatchEntryEntity>> =
        dao.observeWatchEntries(profileId)

    fun observeEpisodeProgress(profileId: String): Flow<List<EpisodeProgressEntity>> =
        dao.observeEpisodeProgress(profileId)

    fun observeCollections(profileId: String): Flow<List<CustomCollectionEntity>> =
        dao.observeCollections(profileId)

    fun observeCollectionItems(profileId: String): Flow<List<CollectionItemEntity>> =
        dao.observeCollectionItemsForProfile(profileId)

    fun observeNotes(profileId: String): Flow<List<MovieNoteEntity>> =
        dao.observeNotes(profileId)

    suspend fun saveNote(note: MovieNoteEntity) {
        dao.upsertNote(note.copy(updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun deleteNote(noteId: String) {
        dao.deleteNote(noteId)
    }

    suspend fun ensureDefaultProfile(): ProfileEntity {
        val existing = dao.getAllProfiles()
        if (existing.isNotEmpty()) {
            val savedId = activeProfileIdFlow.first()
            return existing.firstOrNull { it.id == savedId } ?: existing.first().also {
                setActiveProfileId(it.id)
            }
        }
        // Clean editable profile name (no "Primary" label!)
        val owner = ProfileEntity(
            id = "profile-owner",
            name = "My Profile",
            email = "",
            dateOfBirth = "1998-01-01",
            country = "IN",
            stateRegion = "Tamil Nadu",
            preferredMovieLanguagesCsv = "ta,en",
            preferredSeriesLanguagesCsv = "ta,en,ko",
            interfaceLanguage = "English",
            themeMode = "dark",
            accentPreset = "emerald",
            ageFilterEnabled = true,
            maxAllowedAgeTier = "16+",
            isOwner = true
        )
        dao.upsertProfile(owner)
        setActiveProfileId(owner.id)
        return owner
    }

    suspend fun setActiveProfileId(profileId: String) {
        context.screenlistPrefs.edit { it[activeProfileKey] = profileId }
    }

    suspend fun saveProfile(profile: ProfileEntity, makeActive: Boolean = false) {
        dao.upsertProfile(profile)
        if (makeActive) setActiveProfileId(profile.id)
    }

    suspend fun deleteProfile(profileId: String) {
        val target = dao.getProfileById(profileId) ?: return
        if (target.isOwner) return
        val cols = dao.getAllCollections().filter { it.profileId == profileId }
        cols.forEach { dao.deleteAllItemsInCollection(it.id) }
        dao.deleteAllCollectionsForProfile(profileId)
        dao.deleteAllEpisodeProgressForProfile(profileId)
        dao.deleteAllWatchEntriesForProfile(profileId)
        dao.deleteNonOwnerProfile(profileId)

        val remaining = dao.getAllProfiles()
        if (activeProfileIdFlow.first() == profileId && remaining.isNotEmpty()) {
            setActiveProfileId(remaining.first().id)
        }
    }

    /**
     * Copies a user-selected Photo Picker image into compact internal storage (max 256px JPEG).
     * Zero broad storage permissions needed and keeps app storage tiny!
     */
    suspend fun saveProfileAvatar(profileId: String, sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
            val outFile = File(avatarsDir, "$profileId.jpg")
            val input = context.contentResolver.openInputStream(sourceUri)
                ?: throw IllegalArgumentException("Could not open selected image.")
            val original = input.use { BitmapFactory.decodeStream(it) }
                ?: throw IllegalArgumentException("Selected file is not a valid image.")
            val maxDim = 256
            val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
            val targetW = (original.width * scale).toInt().coerceAtLeast(1)
            val targetH = (original.height * scale).toInt().coerceAtLeast(1)
            val scaled = Bitmap.createScaledBitmap(original, targetW, targetH, true)
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, fos)
            }
            if (scaled !== original) scaled.recycle()
            original.recycle()
            outFile.absolutePath
        }
    }

    /**
     * Saves a manually cropped movie-name sticker PNG safely inside internal app storage.
     * Confines the resolved path strictly under filesDir/stickers/.
     */
    suspend fun saveStickerCropBitmap(mediaKey: String, bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val stickersDir = File(context.filesDir, "stickers").apply { mkdirs() }
            val safeName = "sticker_${(mediaKey.hashCode().toUInt().toString(16))}_${System.currentTimeMillis()}.png"
            val outFile = File(stickersDir, safeName).canonicalFile
            val baseCanonical = stickersDir.canonicalFile.path + File.separator
            require(outFile.path.startsWith(baseCanonical)) { "Invalid sticker path" }
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            outFile.absolutePath
        }
    }

    suspend fun saveTitleToOfflineCache(item: MediaItem) {
        dao.upsertSavedTitle(SavedTitleEntity.fromMediaItem(item))
    }

    suspend fun setWatchStatus(profileId: String, item: MediaItem, status: WatchStatus) {
        saveTitleToOfflineCache(item)
        val existing = dao.getWatchEntry(profileId, item.key)
        val now = System.currentTimeMillis()
        if (status == WatchStatus.NONE && existing != null && !existing.isFavourite && existing.personalRating == 0 && existing.notes.isBlank()) {
            dao.deleteWatchEntry(profileId, item.key)
            return
        }
        val watchDate = if (status == WatchStatus.WATCHED) existing?.watchDateMillis ?: now else existing?.watchDateMillis
        dao.upsertWatchEntry(
            (existing ?: WatchEntryEntity(profileId = profileId, titleId = item.key, status = status.id)).copy(
                status = status.id,
                watchDateMillis = watchDate,
                updatedAtMillis = now
            )
        )
    }

    suspend fun updateWatchDetails(
        profileId: String,
        item: MediaItem,
        status: WatchStatus,
        rating: Int,
        isFavourite: Boolean,
        notes: String
    ) {
        saveTitleToOfflineCache(item)
        val existing = dao.getWatchEntry(profileId, item.key)
        val now = System.currentTimeMillis()
        dao.upsertWatchEntry(
            WatchEntryEntity(
                profileId = profileId,
                titleId = item.key,
                status = status.id,
                personalRating = rating.coerceIn(0, 10),
                isFavourite = isFavourite,
                watchDateMillis = if (status == WatchStatus.WATCHED) existing?.watchDateMillis ?: now else existing?.watchDateMillis,
                updatedAtMillis = now,
                notes = notes.trim()
            )
        )
    }

    suspend fun setEpisodeWatched(
        profileId: String,
        item: MediaItem,
        seasonNumber: Int,
        episodeNumber: Int,
        watched: Boolean
    ) {
        saveTitleToOfflineCache(item)
        if (watched) {
            dao.upsertEpisodeProgress(
                EpisodeProgressEntity(
                    profileId = profileId,
                    titleId = item.key,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    isWatched = true
                )
            )
            val existing = dao.getWatchEntry(profileId, item.key)
            if (existing == null || existing.status == WatchStatus.NONE.id || existing.status == WatchStatus.PLAN_TO_WATCH.id) {
                setWatchStatus(profileId, item, WatchStatus.WATCHING)
            }
        } else {
            dao.deleteEpisodeProgress(profileId, item.key, seasonNumber, episodeNumber)
        }
    }

    suspend fun createCollection(profileId: String, name: String, description: String = ""): CustomCollectionEntity {
        val entity = CustomCollectionEntity(
            id = "col-${UUID.randomUUID().toString().take(8)}",
            profileId = profileId,
            name = name.trim(),
            description = description.trim()
        )
        dao.upsertCollection(entity)
        return entity
    }

    suspend fun renameCollection(collection: CustomCollectionEntity, newName: String) {
        dao.upsertCollection(collection.copy(name = newName.trim()))
    }

    suspend fun updateCollection(collection: CustomCollectionEntity) {
        dao.upsertCollection(
            collection.copy(
                name = collection.name.trim(),
                description = collection.description.trim()
            )
        )
    }

    suspend fun addTitleToCollection(collectionId: String, item: MediaItem) {
        saveTitleToOfflineCache(item)
        dao.upsertCollectionItem(CollectionItemEntity(collectionId = collectionId, titleId = item.key))
    }

    suspend fun deleteCollection(collectionId: String) {
        dao.deleteAllItemsInCollection(collectionId)
        dao.deleteCollection(collectionId)
    }

    /**
     * Saves a movie/series into Watchlist/Watched AND multiple Custom Collections in a single action!
     */
    suspend fun syncTitleMemberships(
        profileId: String,
        item: MediaItem,
        status: WatchStatus,
        selectedCollectionIds: Set<String>,
        allProfileCollections: List<CustomCollectionEntity>
    ) {
        saveTitleToOfflineCache(item)
        setWatchStatus(profileId, item, status)
        allProfileCollections.forEach { col ->
            if (col.id in selectedCollectionIds) {
                dao.upsertCollectionItem(CollectionItemEntity(collectionId = col.id, titleId = item.key))
            } else {
                dao.deleteCollectionItem(col.id, item.key)
            }
        }
    }

    /**
     * Adds every movie in a franchise collection into Watchlist/Watched and/or a named Custom Collection in one tap.
     */
    suspend fun addAllTitlesToCollection(
        profileId: String,
        items: List<MediaItem>,
        status: WatchStatus,
        targetCollectionId: String?
    ) {
        items.forEach { item ->
            saveTitleToOfflineCache(item)
            if (status != WatchStatus.NONE) {
                setWatchStatus(profileId, item, status)
            }
            if (!targetCollectionId.isNullOrBlank()) {
                dao.upsertCollectionItem(CollectionItemEntity(collectionId = targetCollectionId, titleId = item.key))
            }
        }
    }

    suspend fun removeTitleFromCollection(collectionId: String, mediaKey: String) {
        dao.deleteCollectionItem(collectionId, mediaKey)
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val payload = ScreenlistBackupPayload(
            backupVersion = 5,
            exportedAtMillis = System.currentTimeMillis(),
            profiles = dao.getAllProfiles(),
            savedTitles = dao.getAllSavedTitles(),
            watchEntries = dao.getAllWatchEntries(),
            episodeProgress = dao.getAllEpisodeProgress(),
            customCollections = dao.getAllCollections(),
            collectionItems = dao.getAllCollectionItems()
        )
        backupAdapter.toJson(payload)
    }

    suspend fun parseAndPreviewBackup(json: String): Result<BackupImportPreview> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = backupAdapter.fromJson(json)
                ?: throw IllegalArgumentException("Invalid backup format.")
            if (payload.profiles.isEmpty()) throw IllegalArgumentException("No profiles found in backup.")
            val existingProfileIds = dao.getAllProfiles().map { it.id }.toSet()
            val existingEntryKeys = dao.getAllWatchEntries().map { "${it.profileId}|${it.titleId}" }.toSet()
            BackupImportPreview(
                payload = payload,
                profileCount = payload.profiles.size,
                watchEntryCount = payload.watchEntries.size,
                collectionCount = payload.customCollections.size,
                duplicateProfileCount = payload.profiles.count { it.id in existingProfileIds },
                duplicateWatchEntryCount = payload.watchEntries.count { "${it.profileId}|${it.titleId}" in existingEntryKeys }
            )
        }
    }

    suspend fun applyBackupImport(payload: ScreenlistBackupPayload, replaceAll: Boolean) =
        withContext(Dispatchers.IO) {
            if (replaceAll) {
                dao.clearCollectionItems()
                dao.clearCustomCollections()
                dao.clearEpisodeProgress()
                dao.clearWatchEntries()
                dao.clearSavedTitles()
                dao.clearProfiles()
            }
            dao.upsertProfiles(payload.profiles)
            dao.upsertSavedTitles(payload.savedTitles)
            dao.upsertWatchEntries(payload.watchEntries)
            dao.upsertEpisodeProgressList(payload.episodeProgress)
            dao.upsertCollections(payload.customCollections)
            dao.upsertCollectionItems(payload.collectionItems)
            val firstId = payload.profiles.firstOrNull { it.isOwner }?.id ?: payload.profiles.firstOrNull()?.id
            if (firstId != null) setActiveProfileId(firstId)
        }

    fun getLocalStorageSummaryKb(): Long {
        val dbFile = context.getDatabasePath("my_screenlist_v6.db")
        val avatarsDir = File(context.filesDir, "avatars")
        val stickersDir = File(context.filesDir, "stickers")
        val avatarsSize = avatarsDir.listFiles()?.sumOf { it.length() } ?: 0L
        val stickersSize = stickersDir.listFiles()?.sumOf { it.length() } ?: 0L
        return (dbFile.length() + avatarsSize + stickersSize) / 1024L
    }
}
