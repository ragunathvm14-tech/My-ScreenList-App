package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.tmdb.MediaItem
import com.example.data.tmdb.TmdbMediaType
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String = "",
    val avatarUri: String? = null, // Local internal-storage path copied from Android Photo Picker
    val dateOfBirth: String = "1998-01-01",
    val country: String = "IN",
    val stateRegion: String = "Tamil Nadu",
    val preferredMovieLanguagesCsv: String = "ta,en",
    val preferredSeriesLanguagesCsv: String = "ta,en,ko",
    val interfaceLanguage: String = "English",
    val themeMode: String = "dark", // "dark", "light", "system"
    val accentPreset: String = "purple", // "purple", "indigo", "teal", "amber"
    val ageFilterEnabled: Boolean = false,
    val maxAllowedAgeTier: String = "Adult", // Strictly "7+", "13+", "16+", or "Adult"
    val isOwner: Boolean = false,
    val pinSaltBase64: String? = null,
    val pinHashBase64: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val hasPin: Boolean get() = !pinSaltBase64.isNullOrBlank() && !pinHashBase64.isNullOrBlank()

    val preferredMovieLanguages: List<String>
        get() = preferredMovieLanguagesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }

    val preferredSeriesLanguages: List<String>
        get() = preferredSeriesLanguagesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}

/**
 * Lightweight offline record ONLY for titles saved to a user's list (Watchlist, Watched, Custom Collections).
 * Keeps device storage footprint tiny!
 */
@JsonClass(generateAdapter = true)
@Entity(tableName = "saved_titles")
data class SavedTitleEntity(
    @PrimaryKey val mediaKey: String, // e.g. "movie:550" or "tv:1399"
    val tmdbId: Int,
    val mediaType: String, // "movie" or "tv"
    val title: String,
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val releaseDate: String = "",
    val rating: Double = 0.0,
    val originalLanguage: String = "en",
    val genreIdsCsv: String = ""
) {
    val genreIds: List<Int>
        get() = genreIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() }

    fun toMediaItem(): MediaItem = MediaItem(
        tmdbId = tmdbId,
        mediaType = if (mediaType == "tv") TmdbMediaType.TV else TmdbMediaType.MOVIE,
        title = title,
        posterPath = posterPath,
        backdropPath = backdropPath,
        releaseDate = releaseDate,
        rating = rating,
        originalLanguage = originalLanguage,
        genreIds = genreIds
    )

    companion object {
        fun fromMediaItem(item: MediaItem): SavedTitleEntity = SavedTitleEntity(
            mediaKey = item.key,
            tmdbId = item.tmdbId,
            mediaType = item.mediaType.wireValue,
            title = item.title,
            posterPath = item.posterPath,
            backdropPath = item.backdropPath,
            releaseDate = item.releaseDate,
            rating = item.rating,
            originalLanguage = item.originalLanguage,
            genreIdsCsv = item.genreIds.distinct().joinToString(",")
        )
    }
}

@JsonClass(generateAdapter = true)
@Entity(tableName = "watch_entries", primaryKeys = ["profileId", "titleId"])
data class WatchEntryEntity(
    val profileId: String,
    val titleId: String, // mediaKey e.g. "movie:550"
    val status: String, // WatchStatus.id
    val personalRating: Int = 0,
    val isFavourite: Boolean = false,
    val watchDateMillis: Long? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@JsonClass(generateAdapter = true)
@Entity(
    tableName = "episode_progress",
    primaryKeys = ["profileId", "titleId", "seasonNumber", "episodeNumber"]
)
data class EpisodeProgressEntity(
    val profileId: String,
    val titleId: String,
    val seasonNumber: Int,
    val episodeNumber: Int,
    val isWatched: Boolean = true,
    val watchedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "custom_collections")
data class CustomCollectionEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val name: String,
    val description: String = "",
    val isPinned: Boolean = false,
    val isHidden: Boolean = false,
    val isAdultOnly: Boolean = false,
    val colorKey: String = "default",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "collection_items", primaryKeys = ["collectionId", "titleId"])
data class CollectionItemEntity(
    val collectionId: String,
    val titleId: String, // mediaKey
    val addedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class ScreenlistBackupPayload(
    val backupVersion: Int = 5,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val profiles: List<ProfileEntity> = emptyList(),
    val savedTitles: List<SavedTitleEntity> = emptyList(),
    val watchEntries: List<WatchEntryEntity> = emptyList(),
    val episodeProgress: List<EpisodeProgressEntity> = emptyList(),
    val customCollections: List<CustomCollectionEntity> = emptyList(),
    val collectionItems: List<CollectionItemEntity> = emptyList()
)

data class BackupImportPreview(
    val payload: ScreenlistBackupPayload,
    val profileCount: Int,
    val watchEntryCount: Int,
    val collectionCount: Int,
    val duplicateProfileCount: Int,
    val duplicateWatchEntryCount: Int
)
