package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CatalogRoot(
    val schemaVersion: Int = 4,
    val generatedNote: String = "Local Offline Catalog",
    val titles: List<MediaTitle> = emptyList(),
    val franchises: List<FranchiseInfo> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MediaTitle(
    val id: String,
    val type: String, // "movie" or "series"
    val title: String,
    val originalTitle: String,
    val year: Int,
    val releaseDate: String,
    val runtimeMinutes: Int,
    val originalLanguage: String,
    val country: String,
    val genres: List<String>,
    val categoryTags: List<String> = emptyList(),
    val moodTags: List<String> = emptyList(),
    val rating: Double,
    val ageRating: String, // Strictly "7+", "13+", "16+", or "Adult"
    val releaseType: String = "Theatrical", // "Theatrical" or "OTT"
    val directorOrCreator: String,
    val cast: List<String>,
    val overview: String,
    val posterAccentStart: String = "#14B8A6",
    val posterAccentEnd: String = "#0F172A",
    val bannerDrawable: String = "world", // "hero", "banned", "scifi", "world"
    val franchiseId: String? = null,
    val releaseOrder: Int? = null,
    val storyOrder: Int? = null,
    val audioInfo: AudioInfo = AudioInfo(),
    val watchProviders: List<WatchProvider> = emptyList(),
    val banInfo: BanInfo? = null,
    val horrorAnalysis: HorrorAnalysis? = null,
    val seasons: List<SeasonInfo> = emptyList()
) {
    val isMovie: Boolean get() = type.equals("movie", ignoreCase = true)
    val isSeries: Boolean get() = type.equals("series", ignoreCase = true)
    val isAdult: Boolean get() = ageRating.equals("Adult", ignoreCase = true) || ageRating == "18+"
    val isBannedInIndia: Boolean get() =
        categoryTags.contains("banned-in-india") ||
            (banInfo?.bannedCountries?.any { it.equals("India", ignoreCase = true) } == true)
    val isBannedAnywhere: Boolean get() =
        banInfo != null && banInfo.bannedCountries.isNotEmpty()
    val totalEpisodes: Int get() = seasons.sumOf { it.episodes.size }
    val ageTierNumeric: Int
        get() = when (ageRating) {
            "7+" -> 7
            "13+" -> 13
            "16+" -> 16
            "Adult", "18+" -> 18
            else -> 13
        }
}

@JsonClass(generateAdapter = true)
data class AudioInfo(
    val originalAudio: String = "Unknown",
    val dubbedAudio: List<String> = emptyList(),
    val subtitles: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class WatchProvider(
    val platform: String,
    val accessType: String, // "Subscription", "Rent", "Purchase", "Licensed Offline Download"
    val region: String = "Global",
    val officialUrl: String
)

@JsonClass(generateAdapter = true)
data class BanInfo(
    val bannedCountries: List<String>,
    val banYear: Int,
    val banStatus: String, // "Banned", "Partially Banned", "Released After Cuts", "Restricted"
    val reason: String
)

@JsonClass(generateAdapter = true)
data class HorrorAnalysis(
    val story: Int,
    val direction: Int,
    val acting: Int,
    val cinematography: Int,
    val atmosphere: Int,
    val originality: Int,
    val scareFactor: Int,
    val verdictTag: String, // e.g. "Underrated Gem", "Modern Classic", "Polarizing"
    val evidenceNote: String
)

@JsonClass(generateAdapter = true)
data class SeasonInfo(
    val seasonNumber: Int,
    val title: String,
    val episodes: List<EpisodeInfo>
)

@JsonClass(generateAdapter = true)
data class EpisodeInfo(
    val episodeNumber: Int,
    val title: String,
    val releaseDate: String,
    val runtimeMinutes: Int,
    val overview: String
)

@JsonClass(generateAdapter = true)
data class FranchiseInfo(
    val id: String,
    val name: String,
    val description: String,
    val accentHex: String,
    val totalInstallments: Int
)

enum class WatchStatus(val id: String, val label: String) {
    NONE("none", "Not Tracked"),
    PLAN_TO_WATCH("plan_to_watch", "Plan to Watch"),
    WATCHING("watching", "Watching"),
    WATCHED("watched", "Watched"),
    DROPPED("dropped", "Dropped");

    companion object {
        fun fromId(id: String?): WatchStatus = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class ContentMode(val label: String) {
    ALL("All"),
    MOVIES("Movies"),
    SERIES("TV Series"),
    FRANCHISES("Franchises")
}

data class FilterCriteria(
    val originalLanguage: String = "All",
    val genre: String = "All",
    val ottPlatform: String = "All",
    val ageRating: String = "All" // Strictly "All", "7+", "13+", "16+", "18+"
) {
    val activeCount: Int
        get() = listOf(originalLanguage, genre, ottPlatform, ageRating).count { it != "All" }

    val isEmpty: Boolean get() = activeCount == 0
}
