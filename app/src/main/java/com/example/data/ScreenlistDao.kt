package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScreenlistDao {
    // Profiles
    @Query("SELECT * FROM profiles ORDER BY isOwner DESC, createdAtMillis ASC")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY isOwner DESC, createdAtMillis ASC")
    suspend fun getAllProfiles(): List<ProfileEntity>

    @Query("SELECT * FROM profiles WHERE id = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: String): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfiles(profiles: List<ProfileEntity>)

    @Query("DELETE FROM profiles WHERE id = :profileId AND isOwner = 0")
    suspend fun deleteNonOwnerProfile(profileId: String)

    // Saved Titles (offline cache ONLY for user lists)
    @Query("SELECT * FROM saved_titles")
    fun observeSavedTitles(): Flow<List<SavedTitleEntity>>

    @Query("SELECT * FROM saved_titles")
    suspend fun getAllSavedTitles(): List<SavedTitleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedTitle(title: SavedTitleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedTitles(titles: List<SavedTitleEntity>)

    // Watch Entries
    @Query("SELECT * FROM watch_entries WHERE profileId = :profileId ORDER BY updatedAtMillis DESC")
    fun observeWatchEntries(profileId: String): Flow<List<WatchEntryEntity>>

    @Query("SELECT * FROM watch_entries")
    suspend fun getAllWatchEntries(): List<WatchEntryEntity>

    @Query("SELECT * FROM watch_entries WHERE profileId = :profileId AND titleId = :titleId LIMIT 1")
    suspend fun getWatchEntry(profileId: String, titleId: String): WatchEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchEntry(entry: WatchEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWatchEntries(entries: List<WatchEntryEntity>)

    @Query("DELETE FROM watch_entries WHERE profileId = :profileId AND titleId = :titleId")
    suspend fun deleteWatchEntry(profileId: String, titleId: String)

    @Query("DELETE FROM watch_entries WHERE profileId = :profileId")
    suspend fun deleteAllWatchEntriesForProfile(profileId: String)

    // Episode Progress
    @Query("SELECT * FROM episode_progress WHERE profileId = :profileId")
    fun observeEpisodeProgress(profileId: String): Flow<List<EpisodeProgressEntity>>

    @Query("SELECT * FROM episode_progress")
    suspend fun getAllEpisodeProgress(): List<EpisodeProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisodeProgress(progress: EpisodeProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEpisodeProgressList(items: List<EpisodeProgressEntity>)

    @Query("DELETE FROM episode_progress WHERE profileId = :profileId AND titleId = :titleId AND seasonNumber = :season AND episodeNumber = :episode")
    suspend fun deleteEpisodeProgress(profileId: String, titleId: String, season: Int, episode: Int)

    @Query("DELETE FROM episode_progress WHERE profileId = :profileId")
    suspend fun deleteAllEpisodeProgressForProfile(profileId: String)

    // Custom Collections
    @Query("SELECT * FROM custom_collections WHERE profileId = :profileId ORDER BY isPinned DESC, createdAtMillis ASC")
    fun observeCollections(profileId: String): Flow<List<CustomCollectionEntity>>

    @Query("SELECT * FROM custom_collections")
    suspend fun getAllCollections(): List<CustomCollectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollection(collection: CustomCollectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollections(collections: List<CustomCollectionEntity>)

    @Query("DELETE FROM custom_collections WHERE id = :collectionId")
    suspend fun deleteCollection(collectionId: String)

    @Query("DELETE FROM custom_collections WHERE profileId = :profileId")
    suspend fun deleteAllCollectionsForProfile(profileId: String)

    // Collection Items
    @Query(
        """
        SELECT ci.* FROM collection_items ci
        INNER JOIN custom_collections cc ON cc.id = ci.collectionId
        WHERE cc.profileId = :profileId
        ORDER BY ci.addedAtMillis DESC
        """
    )
    fun observeCollectionItemsForProfile(profileId: String): Flow<List<CollectionItemEntity>>

    @Query("SELECT * FROM collection_items")
    suspend fun getAllCollectionItems(): List<CollectionItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollectionItem(item: CollectionItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollectionItems(items: List<CollectionItemEntity>)

    @Query("DELETE FROM collection_items WHERE collectionId = :collectionId AND titleId = :titleId")
    suspend fun deleteCollectionItem(collectionId: String, titleId: String)

    @Query("DELETE FROM collection_items WHERE collectionId = :collectionId")
    suspend fun deleteAllItemsInCollection(collectionId: String)

    // Movie Notes & Sticker Scrapbook
    @Query("SELECT * FROM movie_notes WHERE profileId = :profileId ORDER BY isPinned DESC, updatedAtMillis DESC")
    fun observeNotes(profileId: String): Flow<List<MovieNoteEntity>>

    @Query("SELECT * FROM movie_notes")
    suspend fun getAllNotes(): List<MovieNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: MovieNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(notes: List<MovieNoteEntity>)

    @Query("DELETE FROM movie_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: String)

    @Query("DELETE FROM movie_notes WHERE profileId = :profileId")
    suspend fun deleteAllNotesForProfile(profileId: String)

    // Backup replace cleanup
    @Query("DELETE FROM movie_notes")
    suspend fun clearNotes()

    @Query("DELETE FROM collection_items")
    suspend fun clearCollectionItems()

    @Query("DELETE FROM custom_collections")
    suspend fun clearCustomCollections()

    @Query("DELETE FROM episode_progress")
    suspend fun clearEpisodeProgress()

    @Query("DELETE FROM watch_entries")
    suspend fun clearWatchEntries()

    @Query("DELETE FROM saved_titles")
    suspend fun clearSavedTitles()

    @Query("DELETE FROM profiles")
    suspend fun clearProfiles()
}
