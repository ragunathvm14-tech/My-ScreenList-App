package com.example.data.tmdb

import com.example.BuildConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

enum class TmdbMediaType(val wireValue: String, val label: String) {
    MOVIE("movie", "Movie"),
    TV("tv", "TV Series")
}

data class MediaItem(
    val tmdbId: Int,
    val mediaType: TmdbMediaType,
    val title: String,
    val originalTitle: String = title,
    val overview: String = "",
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val releaseDate: String = "",
    val rating: Double = 0.0,
    val originalLanguage: String = "en",
    val genreIds: List<Int> = emptyList(),
    val badgeText: String? = null,
    val adult: Boolean = false
) {
    val key: String get() = "${mediaType.wireValue}:$tmdbId"
    val year: String get() = releaseDate.take(4)
    val posterUrl: String?
        get() = posterPath?.let {
            if (it.startsWith("http://") || it.startsWith("https://")) it
            else "https://image.tmdb.org/t/p/w342$it"
        }
    val backdropUrl: String?
        get() = backdropPath?.let {
            if (it.startsWith("http://") || it.startsWith("https://")) it
            else "https://image.tmdb.org/t/p/w780$it"
        }
    val languageLabel: String get() = TmdbLanguages.displayNative(originalLanguage)
    val languageEnglish: String get() = TmdbLanguages.displayEnglish(originalLanguage)
}

data class RichMediaDetail(
    val item: MediaItem,
    val tagline: String = "",
    val runtimeMinutes: Int = 0,
    val numberOfSeasons: Int = 0,
    val genres: List<String> = emptyList(),
    val countries: List<String> = emptyList(),
    val spokenLanguages: List<String> = emptyList(),
    val availableTranslations: List<String> = emptyList(),
    val isTamilAvailable: Boolean = false,
    val isEnglishAvailable: Boolean = false,
    val directorOrCreator: String = "",
    val cast: List<CastMember> = emptyList(),
    val trailerYoutubeKey: String? = null,
    val trailerDirectUrl: String? = null,
    val trailerTitle: String? = null,
    val providersStream: List<OttProvider> = emptyList(),
    val providersFree: List<OttProvider> = emptyList(),
    val providersRent: List<OttProvider> = emptyList(),
    val providersBuy: List<OttProvider> = emptyList(),
    val providersLink: String? = null,
    val collectionId: Int? = null,
    val collectionName: String? = null,
    val collectionParts: List<MediaItem> = emptyList(),
    val similar: List<MediaItem> = emptyList(),
    val seasons: List<TmdbSeasonSummaryDto> = emptyList(),
    val voteCount: Int = 0,
    val alternateBackdropUrl: String? = null,
    val titleLogoUrl: String? = null
)

data class OttPlatformSpec(
    val id: String,
    val name: String,
    val shortName: String,
    val providerIds: String,
    val accentHex: Long,
    val secondaryHex: Long
)

data class OttHubData(
    val platform: OttPlatformSpec,
    val top10Movies: List<MediaItem> = emptyList(),
    val popularMovies: List<MediaItem> = emptyList(),
    val popularSeries: List<MediaItem> = emptyList(),
    val tamilPicks: List<MediaItem> = emptyList(),
    val horrorThrillers: List<MediaItem> = emptyList()
)

object OttCatalog {
    val PLATFORMS: List<OttPlatformSpec> = listOf(
        OttPlatformSpec("netflix", "Netflix", "N", "8", 0xFFE50914, 0xFF7B0810),
        OttPlatformSpec("jiohotstar", "JioHotstar", "JH", "122|2336", 0xFF0072FF, 0xFF00C6FF),
        OttPlatformSpec("prime", "Prime Video", "P", "119|9", 0xFF00A8E1, 0xFF004E7C),
        OttPlatformSpec("apple", "Apple TV+", "TV+", "350", 0xFFDADADA, 0xFF4A4A55),
        OttPlatformSpec("sonyliv", "SonyLIV", "SL", "237", 0xFF7C3AED, 0xFFFFB300),
        OttPlatformSpec("zee5", "ZEE5", "Z5", "232", 0xFF9C27B0, 0xFF2DE2E6),
        OttPlatformSpec("sunnxt", "Sun NXT", "SUN", "309", 0xFFFF6D00, 0xFFFFC107),
        OttPlatformSpec("aha", "aha", "aha", "532", 0xFFFF5252, 0xFFFF9100)
    )
}

data class CastMember(
    val name: String,
    val role: String,
    val profileUrl: String?
)

data class OttProvider(
    val name: String,
    val logoUrl: String?
)

data class HomeCategorySpec(
    val id: String,
    val title: String,
    val mediaType: TmdbMediaType,
    val params: Map<String, String> = emptyMap(),
    val isTrending: Boolean = false,
    val isTop10Badge: Boolean = false,
    val isNewlyAddedBadge: Boolean = false,
    val isAdultCategory: Boolean = false,
    val curatedMovieIds: List<Int> = emptyList()
)

data class FranchiseCollectionResult(
    val id: Int,
    val name: String,
    val overview: String = "",
    val posterPath: String? = null,
    val backdropPath: String? = null,
    val parts: List<MediaItem> = emptyList()
) {
    val posterUrl: String?
        get() = posterPath?.let {
            if (it.startsWith("http://") || it.startsWith("https://")) it
            else "https://image.tmdb.org/t/p/w342$it"
        }
    val backdropUrl: String?
        get() = backdropPath?.let {
            if (it.startsWith("http://") || it.startsWith("https://")) it
            else "https://image.tmdb.org/t/p/w780$it"
        }
}

data class CategoryRecommendationShelf(
    val id: String,
    val title: String,
    val categoryLabel: String,
    val mediaType: TmdbMediaType,
    val items: List<MediaItem>
)

object TmdbLanguages {
    private val nativeMap = mapOf(
        "ta" to "தமிழ்",
        "hi" to "हिन्दी",
        "ml" to "മലയാളം",
        "te" to "తెలుగు",
        "kn" to "ಕನ್ನಡ",
        "bn" to "বাংলা",
        "mr" to "मराठी",
        "pa" to "ਪੰਜਾਬੀ",
        "ko" to "Korean",
        "ja" to "Japanese",
        "zh" to "Chinese",
        "th" to "Thai",
        "fr" to "French",
        "es" to "Spanish",
        "de" to "German",
        "it" to "Italian",
        "tr" to "Turkish",
        "en" to "English"
    )
    private val englishMap = mapOf(
        "ta" to "Tamil",
        "hi" to "Hindi",
        "ml" to "Malayalam",
        "te" to "Telugu",
        "kn" to "Kannada",
        "bn" to "Bengali",
        "mr" to "Marathi",
        "pa" to "Punjabi",
        "ko" to "Korean",
        "ja" to "Japanese",
        "zh" to "Chinese",
        "th" to "Thai",
        "fr" to "French",
        "es" to "Spanish",
        "de" to "German",
        "it" to "Italian",
        "tr" to "Turkish",
        "en" to "English"
    )
    val filterOptions = listOf(
        "All" to "",
        "Tamil" to "ta",
        "English" to "en",
        "Hindi" to "hi",
        "Malayalam" to "ml",
        "Telugu" to "te",
        "Kannada" to "kn",
        "Bengali" to "bn",
        "Marathi" to "mr",
        "Punjabi" to "pa",
        "Korean" to "ko",
        "Japanese" to "ja",
        "Chinese" to "zh",
        "Thai" to "th",
        "French" to "fr",
        "Spanish" to "es",
        "German" to "de",
        "Italian" to "it",
        "Turkish" to "tr"
    )

    val recommendOptions = listOf(
        "Tamil" to "ta",
        "English" to "en",
        "Malayalam" to "ml",
        "Telugu" to "te",
        "Hindi" to "hi",
        "Kannada" to "kn",
        "Korean" to "ko",
        "Japanese" to "ja",
        "Chinese" to "zh",
        "Thai" to "th",
        "French" to "fr",
        "Spanish" to "es",
        "German" to "de"
    )

    fun displayNative(iso: String): String = nativeMap[iso.lowercase()] ?: iso.uppercase()
    fun displayEnglish(iso: String): String = englishMap[iso.lowercase()] ?: iso.uppercase()
}

object TmdbGenres {
    val movieFilterOptions = listOf(
        "All" to "",
        "Action" to "28",
        "Adventure" to "12",
        "Animation" to "16",
        "Comedy" to "35",
        "Crime" to "80",
        "Documentary" to "99",
        "Drama" to "18",
        "Family" to "10751",
        "Fantasy & Magic" to "14",
        "History" to "36",
        "Horror" to "27",
        "Music" to "10402",
        "Mystery" to "9648",
        "Romance" to "10749",
        "Sci-Fi" to "878",
        "Thriller" to "53",
        "War" to "10752",
        "Western" to "37"
    )

    val ottFilterOptions = listOf(
        "All" to "",
        "Netflix" to "8",
        "Prime Video" to "119",
        "JioHotstar" to "122",
        "Apple TV+" to "350",
        "SonyLIV" to "237",
        "ZEE5" to "232",
        "Sun NXT" to "309",
        "Crunchyroll" to "283",
        "YouTube Free" to "192"
    )

    val contentTypeOptions = listOf("Default", "All", "Movies", "TV Series", "Anime", "Cartoons")

    // Legitimate rating tiers (no explicit pornography)
    val ageRatingOptions = listOf("All", "7+", "13+", "16+", "18+ / R-Rated")
    val parentalTierOptions = listOf("7+", "13+", "16+", "Adult")

    val releaseEraOptions = listOf("All", "2025-26", "2020s", "2010s", "2000s", "1990s", "Classic")

    val sortOptions = listOf(
        "Relevance" to "relevance",
        "Top Rated" to "rating",
        "Newest" to "newest",
        "A–Z" to "title"
    )

    val specialStatusOptions = listOf("All", "Free to Watch", "Award Winners", "Banned & Censored")
}

object HomeCategories {
    // Well-organized MOVIE categories: Trending, Tamil, Fan Favorites & mainstream first;
    // Horror clearly organized lower down; 18+ Mature & Banned strictly at the very end!
    val MOVIE_CATEGORIES: List<HomeCategorySpec> = listOf(
        HomeCategorySpec(
            id = "trending_movies",
            title = "Trending Now",
            mediaType = TmdbMediaType.MOVIE,
            isTrending = true,
            isTop10Badge = true
        ),
        HomeCategorySpec(
            id = "tamil_cinema",
            title = "Tamil Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "ta", "sort_by" to "popularity.desc"),
            isNewlyAddedBadge = true
        ),
        HomeCategorySpec(
            id = "top_rated_movies",
            title = "Fan Favorites (Top Rated)",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("sort_by" to "vote_average.desc", "vote_count.gte" to "1800")
        ),
        HomeCategorySpec(
            id = "dvd_releases",
            title = "DVD & Home Video Releases",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_release_type" to "5", "sort_by" to "popularity.desc"),
            isNewlyAddedBadge = true
        ),
        HomeCategorySpec(
            id = "action_blockbusters",
            title = "Action Blockbusters",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "28", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "scifi_adventures",
            title = "Sci-Fi & Space",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "878", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "magic_world",
            title = "Magic World & Fantasy",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "14,12", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "thriller_movies",
            title = "Thriller Movies",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "53", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "feel_good",
            title = "Feel-Good Movies",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "35,10751", "sort_by" to "vote_average.desc", "vote_count.gte" to "350")
        ),
        HomeCategorySpec(
            id = "mystery_crime",
            title = "Mystery & Crime",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "9648,80", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "comedy_movies",
            title = "Comedy",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "35", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "romance_movies",
            title = "Romance",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "10749", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "drama_movies",
            title = "Emotional Drama",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "18", "sort_by" to "vote_average.desc", "vote_count.gte" to "500")
        ),
        HomeCategorySpec(
            id = "animation_anime",
            title = "Animation & Anime",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "16", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "cartoons_kids_movies",
            title = "Cartoons & Animated Movies",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "16,10751", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "family_friendly",
            title = "Family Friendly",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "10751", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "adventure_epics",
            title = "Adventure Epics",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "12", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "malayalam_cinema",
            title = "Malayalam Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "ml", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "telugu_cinema",
            title = "Telugu Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "te", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "hindi_cinema",
            title = "Hindi Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "hi", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "documentaries",
            title = "Documentaries",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "99", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "kannada_cinema",
            title = "Kannada Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "kn", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "bengali_cinema",
            title = "Bengali Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "bn", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "marathi_cinema",
            title = "Marathi Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "mr", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "punjabi_cinema",
            title = "Punjabi Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "pa", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "korean_movies",
            title = "Korean Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "ko", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "japanese_movies",
            title = "Japanese Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "ja", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "chinese_movies",
            title = "Chinese Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "zh", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "thai_movies",
            title = "Thai Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "th", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "french_movies",
            title = "French Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "fr", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "spanish_movies",
            title = "Spanish Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "es", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "german_movies",
            title = "German Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "de", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "italian_movies",
            title = "Italian Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "it", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "turkish_movies",
            title = "Turkish Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_original_language" to "tr", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "history_war",
            title = "History & War",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "36,10752", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "music_musical",
            title = "Music & Musical",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "10402", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "western_classics",
            title = "Western Classics",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "37", "sort_by" to "vote_average.desc", "vote_count.gte" to "200")
        ),
        HomeCategorySpec(
            id = "horror_acclaimed",
            title = "Horror — Best Rated by Fans",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "27", "sort_by" to "vote_average.desc", "vote_count.gte" to "900")
        ),
        HomeCategorySpec(
            id = "horror_movies",
            title = "Horror — Haunted & Supernatural",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "27", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "upcoming_movies",
            title = "Upcoming Releases",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("sort_by" to "popularity.desc", "primary_release_date.gte" to "2026-01-01")
        ),
        HomeCategorySpec(
            id = "superhero_comics",
            title = "Superhero & Comic Universes",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "28,878,12", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "anime_movies_spotlight",
            title = "Anime Movies & Studio Classics",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "16", "with_original_language" to "ja", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "heist_gangster",
            title = "Heists, Mafia & Gangster Epics",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "80,53", "sort_by" to "vote_count.desc")
        ),
        HomeCategorySpec(
            id = "sports_biopic",
            title = "Sports & True Stories",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "18,36", "sort_by" to "vote_average.desc", "vote_count.gte" to "300")
        ),
        HomeCategorySpec(
            id = "survival_disaster",
            title = "Survival & Disaster Thrillers",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "53,12", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "cyberpunk_future",
            title = "Dystopian & Future Sci-Fi",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "878,53", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "classic_gold",
            title = "Golden Classics & Timeless Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("sort_by" to "vote_average.desc", "primary_release_date.lte" to "1999-12-31", "vote_count.gte" to "1000")
        ),
        HomeCategorySpec(
            id = "free_public_domain",
            title = "Free & Public Domain Classics",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("sort_by" to "vote_count.desc", "primary_release_date.lte" to "1979-12-31")
        ),
        // Mature R-Rated Movies at the end (hidden when Adult filter is ON; Banned moved to Filter!)
        HomeCategorySpec(
            id = "mature_dvd_uncut",
            title = "Uncut & Director's Cut DVD Releases",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf(
                "certification_country" to "US",
                "certification.gte" to "R",
                "with_release_type" to "5",
                "sort_by" to "popularity.desc"
            ),
            isAdultCategory = true,
            isNewlyAddedBadge = true
        ),
        HomeCategorySpec(
            id = "mature_cult_classics",
            title = "18+ Cult Classics & Midnight Epics",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf(
                "certification_country" to "US",
                "certification.gte" to "R",
                "sort_by" to "vote_count.desc",
                "vote_average.gte" to "7.2"
            ),
            isAdultCategory = true
        ),
        HomeCategorySpec(
            id = "mature_gritty_action",
            title = "Gritty 18+ Action & Crime Sagas",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf(
                "certification_country" to "US",
                "certification.gte" to "R",
                "with_genres" to "28,80",
                "sort_by" to "popularity.desc"
            ),
            isAdultCategory = true
        ),
        HomeCategorySpec(
            id = "mature_dark_scifi",
            title = "Mature Dark Sci-Fi & Dystopia",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf(
                "certification_country" to "US",
                "certification.gte" to "R",
                "with_genres" to "878,53",
                "sort_by" to "popularity.desc"
            ),
            isAdultCategory = true
        ),
        HomeCategorySpec(
            id = "mature_adult_thriller",
            title = "Mature Thrillers & Midnight Noir",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf(
                "certification_country" to "US",
                "certification.gte" to "R",
                "with_genres" to "53,80",
                "sort_by" to "popularity.desc",
                "vote_count.gte" to "200"
            ),
            isAdultCategory = true
        ),
        HomeCategorySpec(
            id = "mature_adult_horror",
            title = "Mature Psychological & Survival Horror",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf(
                "certification_country" to "US",
                "certification.gte" to "R",
                "with_genres" to "27",
                "sort_by" to "popularity.desc",
                "vote_count.gte" to "150"
            ),
            isAdultCategory = true
        ),
        HomeCategorySpec(
            id = "mature_adult_romance",
            title = "Mature Romance & Intense Drama",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf(
                "certification_country" to "US",
                "certification.gte" to "R",
                "with_genres" to "18,10749",
                "sort_by" to "popularity.desc",
                "vote_count.gte" to "150"
            ),
            isAdultCategory = true
        ),
        HomeCategorySpec(
            id = "mature_adult_gritty",
            title = "Raw, Gritty & Unfiltered Cinema",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf(
                "certification_country" to "US",
                "certification.gte" to "R",
                "with_genres" to "80,18",
                "sort_by" to "vote_count.desc",
                "vote_count.gte" to "600"
            ),
            isAdultCategory = true
        ),
        HomeCategorySpec(
            id = "mature_adult_mysteries",
            title = "Crime Sagas & Dark Mysteries",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf(
                "certification_country" to "US",
                "certification.gte" to "R",
                "with_genres" to "9648,80",
                "sort_by" to "vote_average.desc",
                "vote_count.gte" to "400"
            ),
            isAdultCategory = true
        )
    )

    // Dedicated TV SERIES categories (valid TMDB TV genre IDs!) shown when "TV series" is selected
    val TV_CATEGORIES: List<HomeCategorySpec> = listOf(
        HomeCategorySpec(
            id = "trending_tv",
            title = "Trending TV Series",
            mediaType = TmdbMediaType.TV,
            isTrending = true,
            isTop10Badge = true
        ),
        HomeCategorySpec(
            id = "tv_crime_mystery",
            title = "Crime & Mystery Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "80,9648", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_scifi_fantasy",
            title = "Magic, Sci-Fi & Fantasy Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "10765", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_action_adventure",
            title = "Action & Adventure Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "10759", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_drama",
            title = "Drama Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "18", "sort_by" to "vote_average.desc", "vote_count.gte" to "300")
        ),
        HomeCategorySpec(
            id = "tv_comedy",
            title = "Feel-Good & Comedy Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "35", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_animation_anime",
            title = "Animation & Anime Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "16", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_cartoons",
            title = "Cartoons & Kids Animated Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "16,10762", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_anime_series",
            title = "Anime Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "16", "with_original_language" to "ja", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_korean_kdrama",
            title = "Korean Hits & K-Dramas",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_original_language" to "ko", "sort_by" to "popularity.desc"),
            isNewlyAddedBadge = true
        ),
        HomeCategorySpec(
            id = "tv_japanese_series",
            title = "Japanese Drama & Anime",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_original_language" to "ja", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_indian_series",
            title = "Tamil & Indian Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_original_language" to "ta|hi|ml|te", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_spanish_series",
            title = "Spanish Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_original_language" to "es", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_turkish_series",
            title = "Turkish Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_original_language" to "tr", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_french_series",
            title = "French Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_original_language" to "fr", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_family",
            title = "Family Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "10751", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_kids",
            title = "Kids Shows",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "10762", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_documentaries",
            title = "Docuseries",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "99", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_war_politics",
            title = "War & Politics Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "10768", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "tv_top_rated",
            title = "Top Rated Series All Time",
            mediaType = TmdbMediaType.TV,
            params = mapOf("sort_by" to "vote_average.desc", "vote_count.gte" to "500")
        ),
        HomeCategorySpec(
            id = "tv_mature_adult",
            title = "Adult Crime & Mature Drama Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf(
                "with_genres" to "80,18",
                "sort_by" to "popularity.desc",
                "vote_count.gte" to "200"
            ),
            isAdultCategory = true
        )
    )

    val ANIME_CARTOONS_CATEGORIES: List<HomeCategorySpec> = listOf(
        HomeCategorySpec(
            id = "top_anime_series",
            title = "Top Anime Series",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "16", "with_original_language" to "ja", "sort_by" to "popularity.desc"),
            isTop10Badge = true
        ),
        HomeCategorySpec(
            id = "top_anime_movies",
            title = "Anime Movies & Studio Ghibli",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "16", "with_original_language" to "ja", "sort_by" to "vote_average.desc", "vote_count.gte" to "250")
        ),
        HomeCategorySpec(
            id = "cartoons_classic_kids",
            title = "Classic Cartoons & Kids Shows",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "16,10762", "sort_by" to "popularity.desc"),
            isNewlyAddedBadge = true
        ),
        HomeCategorySpec(
            id = "animated_blockbusters",
            title = "Pixar, Disney & DreamWorks Movies",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "16,10751", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "anime_action_shonen",
            title = "Action & Shonen Anime",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "16,10759", "with_original_language" to "ja", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "cartoons_superhero",
            title = "Animated Superhero & Action Cartoons",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "16,10759", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "anime_fantasy_isekai",
            title = "Magic, Fantasy & Isekai Anime",
            mediaType = TmdbMediaType.TV,
            params = mapOf("with_genres" to "16,10765", "with_original_language" to "ja", "sort_by" to "popularity.desc")
        ),
        HomeCategorySpec(
            id = "cartoons_family_kids",
            title = "Family & Kids Animation",
            mediaType = TmdbMediaType.MOVIE,
            params = mapOf("with_genres" to "16,35,10751", "sort_by" to "vote_average.desc", "vote_count.gte" to "200")
        ),
        HomeCategorySpec(
            id = "mature_anime_uncensored",
            title = "Mature & Uncensored Anime",
            mediaType = TmdbMediaType.TV,
            params = mapOf(
                "certification_country" to "US",
                "certification.gte" to "R",
                "with_genres" to "16",
                "with_original_language" to "ja",
                "sort_by" to "popularity.desc"
            ),
            isAdultCategory = true
        )
    )

    // Backwards-compat default alias
    val ALL: List<HomeCategorySpec> = MOVIE_CATEGORIES

    // Iconic Worldwide TMDB Collection IDs (Hollywood, Tamil, Hindi, Telugu, Anime, Horror, Animation)
    val CURATED_FRANCHISES: List<Pair<Int, String>> = listOf(
        1241 to "Harry Potter Collection",
        86311 to "The Avengers & MCU",
        119 to "The Lord of the Rings",
        121938 to "The Hobbit",
        10 to "Star Wars Saga",
        263 to "The Dark Knight Trilogy",
        531241 to "Spider-Man (MCU)",
        556 to "Spider-Man (Raimi)",
        573436 to "Spider-Verse",
        9485 to "Fast & Furious",
        404609 to "John Wick",
        295 to "Pirates of the Caribbean",
        328 to "Jurassic Park & World",
        87359 to "Mission: Impossible",
        8650 to "Transformers",
        726871 to "Dune",
        529892 to "Baahubali",
        87096 to "Avatar",
        2344 to "The Matrix",
        495527 to "Jumanji",
        9649 to "Toy Story",
        8945 to "Mad Max",
        645 to "James Bond 007",
        748 to "X-Men",
        448150 to "Deadpool",
        528 to "The Terminator",
        8091 to "Alien",
        1570 to "Die Hard",
        84 to "Indiana Jones",
        264 to "Back to the Future",
        313086 to "The Conjuring Universe",
        2980 to "Ghostbusters",
        230 to "The Godfather",
        2150 to "Shrek",
        86066 to "Despicable Me & Minions",
        77816 to "Kung Fu Panda",
        89137 to "How to Train Your Dragon",
        386382 to "Frozen",
        173710 to "Planet of the Apes",
        115575 to "Star Trek",
        1575 to "Rocky & Creed",
        131635 to "The Hunger Games",
        284433 to "Guardians of the Galaxy",
        468552 to "Wonder Woman",
        209131 to "DC Extended Universe",
        1709 to "Planet Earth & Nature",
        656 to "Scream",
        656085 to "KGF Collection",
        735 to "Blade"
    )

    fun forType(
        type: TmdbMediaType,
        filterAdult: Boolean = false,
        preferredLanguages: List<String> = emptyList()
    ): List<HomeCategorySpec> {
        val base = if (type == TmdbMediaType.TV) TV_CATEGORIES else MOVIE_CATEGORIES
        val filtered = if (filterAdult) base.filterNot { it.isAdultCategory } else base
        val cleanLangs = preferredLanguages
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
            .distinct()
        if (cleanLangs.isEmpty()) return filtered

        val prioritized = cleanLangs.map { iso ->
            val existing = filtered.firstOrNull { spec ->
                !spec.isAdultCategory && spec.params["with_original_language"]?.equals(iso, ignoreCase = true) == true
            }
            existing ?: HomeCategorySpec(
                id = "pref_${type.wireValue}_$iso",
                title = if (type == TmdbMediaType.TV) {
                    "${TmdbLanguages.displayEnglish(iso)} Series"
                } else {
                    "${TmdbLanguages.displayEnglish(iso)} Cinema"
                },
                mediaType = type,
                params = mapOf("with_original_language" to iso, "sort_by" to "popularity.desc"),
                isNewlyAddedBadge = true
            )
        }
        val prioritizedIds = prioritized.map { it.id }.toSet()
        return prioritized + filtered.filterNot { it.id in prioritizedIds }
    }
}

class TmdbRepository {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val service: TmdbService = Retrofit.Builder()
        .baseUrl("https://api.themoviedb.org/3/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(TmdbService::class.java)

    private val freeCatalog = FreeOnlineCatalog()

    @Volatile
    private var customApiKeyOverride: String = ""

    private val buildConfigApiKey: String
        get() = runCatching {
            BuildConfig::class.java.getField("TMDB_API_KEY").get(null) as? String
        }.getOrNull().orEmpty().trim()

    fun setCustomApiKey(key: String) {
        customApiKeyOverride = key.trim()
    }

    val isUsingCustomKey: Boolean
        get() = customApiKeyOverride.length >= 16

    val apiKey: String
        get() = customApiKeyOverride.ifBlank { buildConfigApiKey }

    val isApiKeyConfigured: Boolean
        get() = apiKey.isNotBlank() && apiKey != "MY_TMDB_API_KEY" && apiKey.length >= 16

    suspend fun validateApiKey(candidate: String): Result<Unit> = withContext(Dispatchers.IO) {
        val clean = candidate.trim()
        if (clean.length < 16) {
            return@withContext Result.failure(IllegalArgumentException("Enter a valid TMDB API key."))
        }
        runCatching {
            val resp = service.getTrending("movie", clean, 1)
            if (resp.results.isEmpty()) error("TMDB returned empty response.")
        }
    }

    suspend fun fetchCategory(
        spec: HomeCategorySpec,
        overrideType: TmdbMediaType? = null,
        page: Int = 1,
        filterAdult: Boolean = true
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured) {
            return@withContext freeCatalog.fetchCategory(spec, overrideType, page, filterAdult)
        }
        if (filterAdult && spec.isAdultCategory) {
            return@withContext Result.success(emptyList())
        }
        runCatching {
            // Curated list (e.g., Banned & Controversial Classics fetched directly from TMDB)
            if (spec.curatedMovieIds.isNotEmpty()) {
                if (page > 1) return@runCatching emptyList()
                return@runCatching coroutineScope {
                    spec.curatedMovieIds.map { id ->
                        async {
                            runCatching {
                                val dto = service.getMovieDetail(id, apiKey, "")
                                if (dto.posterPath.isNullOrBlank()) null
                                else MediaItem(
                                    tmdbId = dto.id,
                                    mediaType = TmdbMediaType.MOVIE,
                                    title = dto.title ?: dto.name ?: "Untitled",
                                    originalTitle = dto.originalTitle ?: dto.originalName ?: "",
                                    overview = dto.overview.orEmpty(),
                                    posterPath = dto.posterPath,
                                    backdropPath = dto.backdropPath,
                                    releaseDate = dto.releaseDate.orEmpty(),
                                    rating = dto.voteAverage,
                                    originalLanguage = dto.originalLanguage,
                                    genreIds = dto.genres.map { it.id },
                                    badgeText = null,
                                    adult = dto.adult
                                )
                            }.getOrNull()
                        }
                    }.awaitAll().filterNotNull()
                }
            }

            val effectiveType = overrideType ?: spec.mediaType
            val response = if (spec.isTrending) {
                service.getTrending(effectiveType.wireValue, apiKey, page)
            } else {
                val queryParams = spec.params.toMutableMap()
                queryParams["include_adult"] = (!filterAdult || spec.isAdultCategory).toString()
                if (effectiveType == TmdbMediaType.TV) {
                    queryParams.remove("primary_release_date.gte")
                }
                if (effectiveType == TmdbMediaType.MOVIE) {
                    service.discoverMovies(apiKey, page, queryParams)
                } else {
                    service.discoverTv(apiKey, page, queryParams)
                }
            }
            response.results
                .filter { !it.posterPath.isNullOrBlank() }
                .filter { !(filterAdult && it.adult) }
                .mapIndexed { idx, dto ->
                    val badge = when {
                        spec.isTop10Badge && page == 1 && idx < 10 -> "TOP 10"
                        spec.isNewlyAddedBadge && idx % 4 == 0 -> "NEWLY ADDED"
                        else -> null
                    }
                    dto.toMediaItem(effectiveType, badge)
                }
        }
    }

    suspend fun fetchCuratedFranchises(
        filterAdult: Boolean = true
    ): Result<List<FranchiseCollectionResult>> = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured) return@withContext freeCatalog.fetchCuratedFranchises(filterAdult)
        runCatching {
            coroutineScope {
                HomeCategories.CURATED_FRANCHISES.map { (id, fallbackName) ->
                    async {
                        runCatching {
                            val detail = service.getCollectionDetail(id, apiKey)
                            val sortedParts = detail.parts
                                .filter { !it.posterPath.isNullOrBlank() && !(filterAdult && it.adult) }
                                .sortedBy { it.releaseDate ?: "9999" }
                                .map { it.toMediaItem(TmdbMediaType.MOVIE) }
                            FranchiseCollectionResult(
                                id = detail.id,
                                name = detail.name.ifBlank { fallbackName },
                                overview = detail.overview.orEmpty(),
                                posterPath = sortedParts.firstOrNull()?.posterPath,
                                backdropPath = sortedParts.firstOrNull()?.backdropPath,
                                parts = sortedParts
                            )
                        }.getOrNull()
                    }
                }.awaitAll().filterNotNull().filter { it.parts.isNotEmpty() }
            }
        }
    }

    suspend fun searchFranchises(
        query: String,
        filterAdult: Boolean = true
    ): Result<List<FranchiseCollectionResult>> = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured) {
            return@withContext freeCatalog.searchFranchises(query, filterAdult)
        }
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext fetchCuratedFranchises(filterAdult)
        runCatching {
            val resp = service.searchCollections(apiKey, trimmed, 1, !filterAdult)
            val effectiveResults = if (resp.results.isNotEmpty()) {
                resp.results
            } else {
                val alt = buildQueryFallbacks(trimmed).firstOrNull()
                if (!alt.isNullOrBlank()) {
                    service.searchCollections(apiKey, alt, 1, !filterAdult).results
                } else emptyList()
            }
            coroutineScope {
                effectiveResults.take(10).map { col ->
                    async {
                        val detail = runCatching { service.getCollectionDetail(col.id, apiKey) }.getOrNull()
                        val sortedParts = detail?.parts.orEmpty()
                            .filter { !it.posterPath.isNullOrBlank() && !(filterAdult && it.adult) }
                            .sortedBy { it.releaseDate ?: "9999" }
                            .map { it.toMediaItem(TmdbMediaType.MOVIE) }
                        if (sortedParts.isEmpty() && col.posterPath.isNullOrBlank()) return@async null
                        FranchiseCollectionResult(
                            id = col.id,
                            name = detail?.name?.ifBlank { col.name } ?: col.name,
                            overview = detail?.overview ?: col.overview.orEmpty(),
                            posterPath = col.posterPath ?: sortedParts.firstOrNull()?.posterPath,
                            backdropPath = col.backdropPath ?: sortedParts.firstOrNull()?.backdropPath,
                            parts = sortedParts
                        )
                    }
                }.awaitAll().filterNotNull()
            }
        }
    }

    private fun isDvdQuery(raw: String): Boolean {
        val norm = raw.lowercase().replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()
        if (norm.isBlank()) return false
        val tokens = norm.split(" ")
        val dvdTokens = setOf("dvd", "dvds", "dvdes", "dvde", "bluray")
        return tokens.any { it in dvdTokens } ||
            norm.contains("blu ray") ||
            norm.contains("home video")
    }

    private fun buildQueryFallbacks(raw: String): List<String> {
        val clean = raw.trim()
        val norm = clean.lowercase().replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()
        val out = linkedSetOf<String>()
        val tokens = norm.split(" ").filter { it.isNotBlank() }
        if (tokens.any { it in setOf("dvdes", "dvde", "dvds", "dvd") }) {
            out.add("DVD")
        }
        if (tokens.any { it in setOf("dvdes", "dvde", "dvds", "dudes") }) {
            out.add("Dude")
            out.add("Devdas")
            out.add("Dudes")
        }
        val stripped = norm.replace(Regex("\\b(movies?|films?|series|shows?)\\b"), "").replace(Regex("\\s+"), " ").trim()
        if (stripped.length >= 2 && stripped != norm) {
            out.add(stripped)
        }
        val wikiSuggestion = runCatching { freeCatalog.suggestWikipediaSpelling(clean) }.getOrNull()
        if (!wikiSuggestion.isNullOrBlank() && !wikiSuggestion.equals(clean, ignoreCase = true)) {
            out.add(wikiSuggestion)
        }
        return out.toList()
    }

    private data class GenreCategoryRule(
        val id: String,
        val label: String,
        val movieGenreIds: Set<Int>,
        val tvGenreIds: Set<Int>,
        val discoverMovieGenres: String,
        val discoverTvGenres: String?
    )

    private val recommendationRules = listOf(
        GenreCategoryRule("horror", "Horror Movies", setOf(27), setOf(), "27", null),
        GenreCategoryRule("thriller", "Thriller Movies", setOf(53), setOf(9648, 80), "53", "9648,80"),
        GenreCategoryRule("magic_fantasy", "Magic World & Fantasy", setOf(14), setOf(10765), "14,12", "10765"),
        GenreCategoryRule("feel_good", "Feel-Good Movies", setOf(35, 10751), setOf(35, 10751), "35,10751", "35"),
        GenreCategoryRule("action", "Action Blockbusters", setOf(28), setOf(10759), "28", "10759"),
        GenreCategoryRule("scifi", "Sci-Fi & Space", setOf(878), setOf(10765), "878", "10765"),
        GenreCategoryRule("crime_mystery", "Mystery & Crime", setOf(80, 9648), setOf(80, 9648), "80,9648", "80,9648"),
        GenreCategoryRule("romance", "Romance", setOf(10749), setOf(), "10749", null),
        GenreCategoryRule("drama", "Emotional Drama", setOf(18), setOf(18), "18", "18"),
        GenreCategoryRule("animation", "Animation & Anime", setOf(16), setOf(16), "16", "16"),
        GenreCategoryRule("adventure", "Adventure Epics", setOf(12), setOf(10759), "12", "10759"),
        GenreCategoryRule("documentary", "Documentaries", setOf(99), setOf(99), "99", "99"),
        GenreCategoryRule("history_war", "History & War", setOf(36, 10752), setOf(10768), "36,10752", "10768"),
        GenreCategoryRule("music", "Music & Musical", setOf(10402), setOf(), "10402", null),
        GenreCategoryRule("western", "Western Classics", setOf(37), setOf(37), "37", "37")
    )

    suspend fun fetchCategoryRecommendations(
        savedItems: List<MediaItem>,
        excludeKeys: Set<String>,
        filterAdult: Boolean = true
    ): Result<List<CategoryRecommendationShelf>> = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured) {
            return@withContext freeCatalog.fetchCategoryRecommendations(savedItems, excludeKeys, filterAdult)
        }
        if (savedItems.isEmpty()) return@withContext Result.success(emptyList())
        runCatching {
            coroutineScope {
                // Enrich up to 4 items that were saved before genreIds tracking existed
                val hydratedItems = savedItems.take(12).map { item ->
                    if (item.genreIds.isNotEmpty()) {
                        async { item }
                    } else {
                        async {
                            val d = runCatching {
                                if (item.mediaType == TmdbMediaType.MOVIE) {
                                    service.getMovieDetail(item.tmdbId, apiKey, "")
                                } else {
                                    service.getTvDetail(item.tmdbId, apiKey, "")
                                }
                            }.getOrNull()
                            if (d != null) item.copy(genreIds = d.genres.map { it.id }) else item
                        }
                    }
                }.awaitAll()

                // Tally saved items per category rule and prefer the user's media type in that category
                val scored = recommendationRules.mapNotNull { rule ->
                    val matching = hydratedItems.filter { item ->
                        val gSet = if (item.mediaType == TmdbMediaType.TV) rule.tvGenreIds else rule.movieGenreIds
                        item.genreIds.any { it in gSet }
                    }
                    if (matching.isEmpty()) null else {
                        val tvCount = matching.count { it.mediaType == TmdbMediaType.TV }
                        val movieCount = matching.size - tvCount
                        val preferredType = if (tvCount > movieCount && rule.discoverTvGenres != null) {
                            TmdbMediaType.TV
                        } else {
                            TmdbMediaType.MOVIE
                        }
                        Triple(rule, matching.size, preferredType)
                    }
                }.sortedByDescending { it.second }.take(5)

                if (scored.isEmpty()) return@coroutineScope emptyList()

                scored.map { (rule, _, mediaType) ->
                    async {
                        val params = mutableMapOf(
                            "sort_by" to if (rule.id == "feel_good" || rule.id == "drama") "vote_average.desc" else "popularity.desc",
                            "include_adult" to (!filterAdult).toString(),
                            "with_genres" to (if (mediaType == TmdbMediaType.TV) rule.discoverTvGenres ?: rule.discoverMovieGenres else rule.discoverMovieGenres)
                        )
                        if (params["sort_by"] == "vote_average.desc") {
                            params["vote_count.gte"] = "300"
                        }
                        val resp = runCatching {
                            if (mediaType == TmdbMediaType.TV) {
                                service.discoverTv(apiKey, 1, params)
                            } else {
                                service.discoverMovies(apiKey, 1, params)
                            }
                        }.getOrNull()
                        val filtered = resp?.results.orEmpty()
                            .filter { !it.posterPath.isNullOrBlank() && !(filterAdult && it.adult) }
                            .map { it.toMediaItem(mediaType) }
                            .filter { it.key !in excludeKeys }
                            .take(15)
                        if (filtered.isEmpty()) null else CategoryRecommendationShelf(
                            id = "cat_rec_${rule.id}_${mediaType.wireValue}",
                            title = "More ${if (mediaType == TmdbMediaType.TV) rule.label.replace("Movies", "Series") else rule.label}",
                            categoryLabel = rule.label,
                            mediaType = mediaType,
                            items = filtered
                        )
                    }
                }.awaitAll().filterNotNull()
            }
        }
    }

    suspend fun fetchRecommendationsForSeeds(
        seeds: List<MediaItem>,
        excludeKeys: Set<String>,
        filterAdult: Boolean = true
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured) {
            return@withContext freeCatalog.fetchCategoryRecommendations(seeds, excludeKeys, filterAdult)
                .map { shelves -> shelves.flatMap { it.items }.distinctBy { it.key }.take(18) }
        }
        if (seeds.isEmpty()) return@withContext Result.success(emptyList())
        runCatching {
            val collected = mutableListOf<MediaItem>()
            seeds.take(3).forEach { seed ->
                val detail = runCatching {
                    if (seed.mediaType == TmdbMediaType.MOVIE) {
                        service.getMovieDetail(seed.tmdbId, apiKey, "recommendations,similar")
                    } else {
                        service.getTvDetail(seed.tmdbId, apiKey, "recommendations,similar")
                    }
                }.getOrNull()
                detail?.let { d ->
                    val seedGenres = (seed.genreIds + d.genres.map { it.id }).toSet()
                    val primaryGenre = seed.genreIds.firstOrNull() ?: d.genres.firstOrNull()?.id
                    val list = (d.recommendations?.results.orEmpty() + d.similar?.results.orEmpty())
                        .map { it.toMediaItem(seed.mediaType) }
                        .filter { cand ->
                            if (seedGenres.isEmpty()) true
                            else {
                                val candGenres = cand.genreIds.toSet()
                                val hasOverlap = candGenres.any { it in seedGenres }
                                val unrelatedRomance = (10749 in candGenres) && (10749 !in seedGenres) && (primaryGenre !in candGenres)
                                hasOverlap && !unrelatedRomance
                            }
                        }
                    collected.addAll(list)
                }
            }
            collected
                .distinctBy { it.key }
                .filter { it.key !in excludeKeys && !it.posterPath.isNullOrBlank() }
                .filter { !(filterAdult && it.adult) }
                .sortedByDescending { it.rating }
                .take(18)
        }
    }

    suspend fun searchPaged(
        query: String,
        mediaTypeFilter: TmdbMediaType?,
        languageIso: String,
        dubbedLanguageIso: String = "",
        genreId: String,
        ottProviderId: String,
        ageRating: String,
        releaseEra: String = "All",
        sortBy: String = "relevance",
        specialStatus: String = "All",
        animeOnly: Boolean = false,
        cartoonOnly: Boolean = false,
        filterAdult: Boolean = true,
        page: Int = 1
    ): Result<Pair<List<MediaItem>, Boolean>> = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured) {
            return@withContext freeCatalog.searchPaged(
                query = query,
                mediaTypeFilter = mediaTypeFilter,
                languageIso = languageIso,
                genreId = genreId,
                ageRating = ageRating,
                releaseEra = releaseEra,
                sortBy = sortBy,
                specialStatus = specialStatus,
                animeOnly = animeOnly,
                cartoonOnly = cartoonOnly,
                filterAdult = filterAdult,
                page = page
            )
        }
        runCatching {
            val isMatureRequested = ageRating.contains("18+") || ageRating.equals("Adult", true) || ageRating.contains("R-Rated", true)
            val includeAdult = !filterAdult || isMatureRequested
            val rawResults: List<MediaItem>
            val hasMore: Boolean

            if (specialStatus.equals("Banned & Censored", true) && query.isBlank()) {
                val bannedIds = listOf(185, 3176, 670, 241, 10234, 979, 8689, 11051, 1643, 9344, 5336, 949, 16869, 629)
                rawResults = if (page > 1) emptyList() else coroutineScope {
                    bannedIds.map { id ->
                        async {
                            runCatching {
                                val dto = service.getMovieDetail(id, apiKey, "")
                                MediaItem(
                                    tmdbId = dto.id,
                                    mediaType = TmdbMediaType.MOVIE,
                                    title = dto.title ?: dto.name ?: "Untitled",
                                    originalTitle = dto.originalTitle ?: "",
                                    overview = dto.overview.orEmpty(),
                                    posterPath = dto.posterPath,
                                    backdropPath = dto.backdropPath,
                                    releaseDate = dto.releaseDate.orEmpty(),
                                    rating = dto.voteAverage,
                                    originalLanguage = dto.originalLanguage,
                                    genreIds = dto.genres.map { it.id },
                                    badgeText = "BANNED",
                                    adult = dto.adult
                                )
                            }.getOrNull()
                        }
                    }.awaitAll().filterNotNull()
                }
                hasMore = false
            } else if (query.isNotBlank()) {
                val dvdMode = isDvdQuery(query)
                val resp = when (mediaTypeFilter) {
                    TmdbMediaType.MOVIE -> service.searchMovies(apiKey, query, page, includeAdult)
                    TmdbMediaType.TV -> service.searchTv(apiKey, query, page, includeAdult)
                    null -> service.searchMulti(apiKey, query, page, includeAdult)
                }
                val primaryMatches = resp.results
                    .filter { it.mediaType == null || it.mediaType == "movie" || it.mediaType == "tv" }
                    .map { dto ->
                        val type = mediaTypeFilter ?: if (dto.mediaType == "tv") TmdbMediaType.TV else TmdbMediaType.MOVIE
                        dto.toMediaItem(type)
                    }
                    .filter { item ->
                        (languageIso.isBlank() || item.originalLanguage.equals(languageIso, ignoreCase = true)) &&
                            (genreId.isBlank() || item.genreIds.contains(genreId.toIntOrNull())) &&
                            (!animeOnly || (16 in item.genreIds && item.originalLanguage == "ja")) &&
                            (!cartoonOnly || (16 in item.genreIds && item.originalLanguage != "ja")) &&
                            matchesReleaseEra(item.releaseDate, releaseEra) &&
                            !(filterAdult && !isMatureRequested && item.adult)
                    }

                if (dvdMode) {
                    val dvdParams = mutableMapOf(
                        "with_release_type" to "5",
                        "sort_by" to "popularity.desc",
                        "include_adult" to includeAdult.toString()
                    )
                    if (languageIso.isNotBlank()) dvdParams["with_original_language"] = languageIso
                    if (genreId.isNotBlank()) dvdParams["with_genres"] = genreId
                    val dvdDiscover = runCatching {
                        service.discoverMovies(apiKey, page, dvdParams)
                    }.getOrNull()
                    val dvdItems = dvdDiscover?.results.orEmpty()
                        .filter { !(filterAdult && !isMatureRequested && it.adult) }
                        .map { it.toMediaItem(TmdbMediaType.MOVIE) }
                        .filter { matchesReleaseEra(it.releaseDate, releaseEra) }

                    val extraTitleItems = if (page == 1 && mediaTypeFilter != TmdbMediaType.TV) {
                        coroutineScope {
                            buildQueryFallbacks(query).take(4).map { altQ ->
                                async {
                                    runCatching {
                                        service.searchMovies(apiKey, altQ, 1, includeAdult).results
                                            .map { it.toMediaItem(TmdbMediaType.MOVIE) }
                                            .filter { !(filterAdult && !isMatureRequested && it.adult) }
                                            .take(6)
                                    }.getOrDefault(emptyList())
                                }
                            }.awaitAll().flatten()
                        }
                    } else emptyList()

                    rawResults = (primaryMatches + extraTitleItems + dvdItems).distinctBy { it.key }
                    hasMore = page < (dvdDiscover?.totalPages ?: resp.totalPages)
                } else if (primaryMatches.isEmpty() && page == 1) {
                    val fallbackMatches = coroutineScope {
                        buildQueryFallbacks(query).take(3).map { altQ ->
                            async {
                                runCatching {
                                    val altResp = when (mediaTypeFilter) {
                                        TmdbMediaType.MOVIE -> service.searchMovies(apiKey, altQ, 1, includeAdult)
                                        TmdbMediaType.TV -> service.searchTv(apiKey, altQ, 1, includeAdult)
                                        null -> service.searchMulti(apiKey, altQ, 1, includeAdult)
                                    }
                                    altResp.results
                                        .filter { it.mediaType == null || it.mediaType == "movie" || it.mediaType == "tv" }
                                        .map { dto ->
                                            val type = mediaTypeFilter ?: if (dto.mediaType == "tv") TmdbMediaType.TV else TmdbMediaType.MOVIE
                                            dto.toMediaItem(type)
                                        }
                                        .filter { item ->
                                            (languageIso.isBlank() || item.originalLanguage.equals(languageIso, ignoreCase = true)) &&
                                                (genreId.isBlank() || item.genreIds.contains(genreId.toIntOrNull())) &&
                                                (!animeOnly || (16 in item.genreIds && item.originalLanguage == "ja")) &&
                                                (!cartoonOnly || (16 in item.genreIds && item.originalLanguage != "ja")) &&
                                                matchesReleaseEra(item.releaseDate, releaseEra) &&
                                                !(filterAdult && !isMatureRequested && item.adult)
                                        }
                                }.getOrDefault(emptyList())
                            }
                        }.awaitAll().flatten().distinctBy { it.key }
                    }
                    rawResults = fallbackMatches
                    hasMore = false
                } else {
                    rawResults = primaryMatches
                    hasMore = page < resp.totalPages
                }
            } else {
                val type = mediaTypeFilter ?: TmdbMediaType.MOVIE
                val params = mutableMapOf(
                    "sort_by" to when (sortBy) {
                        "rating" -> "vote_average.desc"
                        "newest" -> if (type == TmdbMediaType.TV) "first_air_date.desc" else "primary_release_date.desc"
                        "title" -> "original_title.asc"
                        else -> "popularity.desc"
                    },
                    "include_adult" to includeAdult.toString()
                )
                if (specialStatus.equals("DVD Releases", true) && type == TmdbMediaType.MOVIE) {
                    params["with_release_type"] = "5"
                }
                if (sortBy == "rating") params["vote_count.gte"] = "150"
                if (languageIso.isNotBlank()) params["with_original_language"] = languageIso
                if (animeOnly) {
                    params["with_genres"] = if (genreId.isNotBlank()) "16,$genreId" else "16"
                    params["with_original_language"] = "ja"
                } else if (cartoonOnly) {
                    params["with_genres"] = if (genreId.isNotBlank()) "16,$genreId" else "16,10751"
                } else if (genreId.isNotBlank()) {
                    params["with_genres"] = genreId
                }
                if (ottProviderId.isNotBlank()) {
                    params["with_watch_providers"] = ottProviderId
                    params["watch_region"] = "IN"
                }
                if (isMatureRequested && type == TmdbMediaType.MOVIE) {
                    params["certification_country"] = "US"
                    params["certification.gte"] = "R"
                } else if (ageRating == "7+" && type == TmdbMediaType.MOVIE) {
                    params["certification_country"] = "US"
                    params["certification.lte"] = "PG"
                } else if (ageRating == "13+" && type == TmdbMediaType.MOVIE) {
                    params["certification_country"] = "US"
                    params["certification.lte"] = "PG-13"
                }
                when (releaseEra) {
                    "2025-26" -> { params["primary_release_date.gte"] = "2025-01-01" }
                    "2020s" -> { params["primary_release_date.gte"] = "2020-01-01"; params["primary_release_date.lte"] = "2024-12-31" }
                    "2010s" -> { params["primary_release_date.gte"] = "2010-01-01"; params["primary_release_date.lte"] = "2019-12-31" }
                    "2000s" -> { params["primary_release_date.gte"] = "2000-01-01"; params["primary_release_date.lte"] = "2009-12-31" }
                    "1990s" -> { params["primary_release_date.gte"] = "1990-01-01"; params["primary_release_date.lte"] = "1999-12-31" }
                    "Classic" -> { params["primary_release_date.lte"] = "1989-12-31" }
                }
                val resp = if (type == TmdbMediaType.MOVIE) {
                    service.discoverMovies(apiKey, page, params)
                } else {
                    service.discoverTv(apiKey, page, params)
                }
                hasMore = page < resp.totalPages
                rawResults = resp.results
                    .filter { !(filterAdult && !isMatureRequested && it.adult) }
                    .map { it.toMediaItem(type) }
            }

            val hasAnyPoster = rawResults.any { !it.posterPath.isNullOrBlank() }
            val baseFiltered = if (hasAnyPoster) {
                rawResults.filter { !it.posterPath.isNullOrBlank() }
            } else {
                rawResults.filter { query.isNotBlank() }
            }

            val finalList = if (dubbedLanguageIso.isBlank()) {
                baseFiltered
            } else {
                val targetIso = dubbedLanguageIso.lowercase()
                coroutineScope {
                    baseFiltered.take(20).map { item ->
                        async {
                            if (item.originalLanguage.equals(targetIso, ignoreCase = true)) {
                                if (languageIso.isBlank()) item else null
                            } else {
                                val available = runCatching {
                                    val dto = if (item.mediaType == TmdbMediaType.MOVIE) {
                                        service.getMovieDetail(item.tmdbId, apiKey)
                                    } else {
                                        service.getTvDetail(item.tmdbId, apiKey)
                                    }
                                    dto.spokenLanguages.any { it.iso.equals(targetIso, ignoreCase = true) } ||
                                        dto.translations?.translations.orEmpty().any {
                                            it.iso.equals(targetIso, ignoreCase = true)
                                        }
                                }.getOrDefault(false)
                                if (available) item else null
                            }
                        }
                    }.awaitAll().filterNotNull()
                }
            }
            val sorted = when (sortBy) {
                "rating" -> finalList.sortedByDescending { it.rating }
                "newest" -> finalList.sortedByDescending { it.releaseDate }
                "title" -> finalList.sortedBy { it.title.lowercase() }
                else -> finalList
            }
            sorted to hasMore
        }
    }

    suspend fun search(
        query: String,
        mediaTypeFilter: TmdbMediaType?,
        languageIso: String,
        dubbedLanguageIso: String = "",
        genreId: String,
        ottProviderId: String,
        ageRating: String,
        filterAdult: Boolean = true,
        page: Int = 1
    ): Result<List<MediaItem>> = searchPaged(
        query = query,
        mediaTypeFilter = mediaTypeFilter,
        languageIso = languageIso,
        dubbedLanguageIso = dubbedLanguageIso,
        genreId = genreId,
        ottProviderId = ottProviderId,
        ageRating = ageRating,
        filterAdult = filterAdult,
        page = page
    ).map { it.first }

    private fun matchesReleaseEra(date: String, era: String): Boolean {
        if (era == "All" || era.isBlank()) return true
        val y = date.take(4).toIntOrNull() ?: return true
        return when (era) {
            "2025-26" -> y >= 2025
            "2020s" -> y in 2020..2024
            "2010s" -> y in 2010..2019
            "2000s" -> y in 2000..2009
            "1990s" -> y in 1990..1999
            "Classic" -> y < 1990
            else -> true
        }
    }

    suspend fun fetchDetail(
        tmdbId: Int,
        mediaType: TmdbMediaType,
        countryCode: String = "IN"
    ): Result<RichMediaDetail> = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured) {
            return@withContext freeCatalog.fetchDetail(tmdbId, mediaType)
        }
        runCatching {
            val dto = if (mediaType == TmdbMediaType.MOVIE) {
                service.getMovieDetail(tmdbId, apiKey)
            } else {
                service.getTvDetail(tmdbId, apiKey)
            }
            val baseItem = MediaItem(
                tmdbId = dto.id,
                mediaType = mediaType,
                title = dto.title ?: dto.name ?: "Untitled",
                originalTitle = dto.originalTitle ?: dto.originalName ?: "",
                overview = dto.overview.orEmpty(),
                posterPath = dto.posterPath,
                backdropPath = dto.backdropPath,
                releaseDate = dto.releaseDate ?: dto.firstAirDate ?: "",
                rating = dto.voteAverage,
                originalLanguage = dto.originalLanguage,
                genreIds = dto.genres.map { it.id },
                adult = dto.adult
            )

            val videos = dto.videos?.results.orEmpty()
                .filter { it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank() }
            val bestTrailer = videos.firstOrNull { it.type.equals("Trailer", true) && it.official }
                ?: videos.firstOrNull { it.type.equals("Trailer", true) }
                ?: videos.firstOrNull { it.type.equals("Opening Credits", true) }
                ?: videos.firstOrNull { it.type.equals("Teaser", true) }
                ?: videos.firstOrNull()

            // Pick a DIFFERENT widescreen landscape scene still (never reuse the portrait poster or primary title-poster backdrop!)
            val allBackdrops = dto.images?.backdrops.orEmpty()
                .filter { it.filePath.isNotBlank() && it.filePath != dto.posterPath }
            val landscapeBackdrops = allBackdrops.filter { it.width > it.height }
            val chosenBackdrop = landscapeBackdrops
                .filter { it.filePath != dto.backdropPath }
                .sortedByDescending { (if (it.iso == null) 4.0 else 0.0) + it.voteAverage }
                .firstOrNull()
                ?: landscapeBackdrops.sortedByDescending { (if (it.iso == null) 2.0 else 0.0) + it.voteAverage }.firstOrNull()
                ?: dto.backdropPath?.takeIf { it != dto.posterPath }?.let { TmdbImageDto(filePath = it) }
            val distinctBackdropUrl = chosenBackdrop?.filePath?.let { "https://image.tmdb.org/t/p/w1280$it" }

            // Pick the official English or textless PNG studio title card logo (never foreign-script logos!)
            val logos = dto.images?.logos.orEmpty().filter { it.filePath.isNotBlank() }
            val bestLogo = logos
                .filter { it.iso.equals("en", true) }
                .maxByOrNull { it.voteAverage }
                ?: logos.filter { it.iso.isNullOrBlank() }.maxByOrNull { it.voteAverage }
            val titleLogoUrl = bestLogo?.filePath?.let { "https://image.tmdb.org/t/p/w500$it" }

            val regionProviders = dto.watchProviders?.results?.get(countryCode.uppercase())
                ?: dto.watchProviders?.results?.get("IN")
                ?: dto.watchProviders?.results?.get("US")

            val (collectionParts, directTrailerUrl) = coroutineScope {
                val partsDef = async {
                    val collectionRef = dto.belongsToCollection
                    if (collectionRef != null && mediaType == TmdbMediaType.MOVIE) {
                        runCatching {
                            service.getCollectionDetail(collectionRef.id, apiKey).parts
                                .sortedBy { it.releaseDate ?: "9999" }
                                .map { it.toMediaItem(TmdbMediaType.MOVIE) }
                        }.getOrDefault(emptyList())
                    } else emptyList()
                }
                val directDef = async {
                    runCatching { freeCatalog.resolveDirectTrailerAndPoster(baseItem.title, mediaType).first }.getOrNull()
                }
                partsDef.await() to directDef.await()
            }
            val collectionRef = dto.belongsToCollection

            val director = dto.credits?.crew
                ?.firstOrNull { it.job.equals("Director", true) }?.name
                ?: dto.credits?.crew?.firstOrNull { it.job.equals("Executive Producer", true) }?.name
                ?: ""

            val sourceGenreIds = dto.genres.map { it.id }.toSet()
            val primaryGenreId = dto.genres.firstOrNull()?.id
            val rawSimCandidates = (dto.recommendations?.results.orEmpty() + dto.similar?.results.orEmpty())
                .distinctBy { it.id }
                .filter { it.id != dto.id && !it.posterPath.isNullOrBlank() }
            val strictlyMatchedSimilar = if (sourceGenreIds.isNotEmpty()) {
                rawSimCandidates.filter { cand ->
                    val candGenres = cand.genreIds.toSet()
                    val sharesGenre = candGenres.any { it in sourceGenreIds }
                    val unrelatedRomance = (10749 in candGenres) && (10749 !in sourceGenreIds) && (primaryGenreId !in candGenres)
                    sharesGenre && !unrelatedRomance
                }.sortedByDescending { cand ->
                    val primaryBonus = if (primaryGenreId != null && primaryGenreId in cand.genreIds) 5 else 0
                    primaryBonus + cand.genreIds.count { it in sourceGenreIds } * 2
                }
            } else {
                rawSimCandidates
            }

            val backfilledSimilar = if (strictlyMatchedSimilar.size >= 8 || primaryGenreId == null) {
                strictlyMatchedSimilar
            } else {
                val existingIds = strictlyMatchedSimilar.map { it.id }.toSet() + dto.id
                val discoverParams = mapOf(
                    "with_genres" to sourceGenreIds.take(2).joinToString(","),
                    "sort_by" to "popularity.desc",
                    "include_adult" to "false"
                )
                val discoverExtra = runCatching {
                    val r = if (mediaType == TmdbMediaType.MOVIE) {
                        service.discoverMovies(apiKey, 1, discoverParams)
                    } else {
                        service.discoverTv(apiKey, 1, discoverParams)
                    }
                    r.results.filter { it.id !in existingIds && !it.posterPath.isNullOrBlank() }
                }.getOrDefault(emptyList())
                (strictlyMatchedSimilar + discoverExtra).distinctBy { it.id }
            }

            val similarCombined = backfilledSimilar
                .take(15)
                .map { it.toMediaItem(mediaType) }

            val spokenIso = dto.spokenLanguages.map { it.iso.lowercase() }.toSet()
            val transIso = dto.translations?.translations?.map { it.iso.lowercase() }?.toSet().orEmpty()
            val allIso = spokenIso + transIso + dto.originalLanguage.lowercase()

            val hasTamil = "ta" in allIso
            val hasEnglish = "en" in allIso

            val spokenNames = dto.spokenLanguages
                .mapNotNull { it.englishName.ifBlank { it.name }.takeIf(String::isNotBlank) }
                .distinct()
            val transNames = dto.translations?.translations
                ?.mapNotNull { it.englishName.ifBlank { it.name }.takeIf(String::isNotBlank) }
                ?.distinct()
                ?.filterNot { it.equals("Tamil", true) || it.equals("English", true) }
                ?.take(12)
                .orEmpty()

            RichMediaDetail(
                item = baseItem,
                tagline = dto.tagline.orEmpty(),
                runtimeMinutes = dto.runtime ?: dto.episodeRunTime?.firstOrNull() ?: 0,
                numberOfSeasons = dto.numberOfSeasons ?: 0,
                genres = dto.genres.map { it.name },
                countries = dto.productionCountries.map { it.name },
                spokenLanguages = spokenNames,
                availableTranslations = transNames,
                isTamilAvailable = hasTamil,
                isEnglishAvailable = hasEnglish,
                directorOrCreator = director,
                cast = dto.credits?.cast.orEmpty().take(12).map {
                    CastMember(
                        name = it.name,
                        role = it.character.orEmpty(),
                        profileUrl = it.profilePath?.let { p -> "https://image.tmdb.org/t/p/w185$p" }
                    )
                },
                trailerYoutubeKey = bestTrailer?.key,
                trailerDirectUrl = directTrailerUrl,
                trailerTitle = bestTrailer?.name,
                providersStream = regionProviders?.flatrate.orEmpty().map {
                    OttProvider(it.providerName, it.logoPath?.let { p -> "https://image.tmdb.org/t/p/w92$p" })
                },
                providersFree = (regionProviders?.free.orEmpty() + regionProviders?.ads.orEmpty())
                    .distinctBy { it.providerName.lowercase() }
                    .map {
                        OttProvider(it.providerName, it.logoPath?.let { p -> "https://image.tmdb.org/t/p/w92$p" })
                    },
                providersRent = regionProviders?.rent.orEmpty().map {
                    OttProvider(it.providerName, it.logoPath?.let { p -> "https://image.tmdb.org/t/p/w92$p" })
                },
                providersBuy = regionProviders?.buy.orEmpty().map {
                    OttProvider(it.providerName, it.logoPath?.let { p -> "https://image.tmdb.org/t/p/w92$p" })
                },
                providersLink = regionProviders?.link,
                collectionId = collectionRef?.id,
                collectionName = collectionRef?.name,
                collectionParts = collectionParts,
                similar = similarCombined,
                seasons = dto.seasons.filter { it.seasonNumber >= 1 },
                voteCount = dto.voteCount,
                alternateBackdropUrl = distinctBackdropUrl,
                titleLogoUrl = titleLogoUrl
            )
        }
    }

    /**
     * Fetches dedicated OTT platform hub strictly scoped to that streaming service via TMDB watch providers.
     */
    suspend fun fetchOttHub(
        platform: OttPlatformSpec,
        region: String = "IN",
        filterAdult: Boolean = false
    ): Result<OttHubData> = withContext(Dispatchers.IO) {
        if (!isApiKeyConfigured) {
            return@withContext freeCatalog.fetchOttHub(platform, filterAdult)
        }
        runCatching {
            val baseParams = mapOf(
                "with_watch_providers" to platform.providerIds,
                "watch_region" to region.ifBlank { "IN" },
                "include_adult" to (!filterAdult).toString()
            )
            val moviesTopRes = service.discoverMovies(
                apiKey = apiKey,
                params = baseParams + mapOf("sort_by" to "popularity.desc")
            ).results.filter { if (filterAdult) !it.adult else true }

            val popularMoviesRes = service.discoverMovies(
                apiKey = apiKey,
                params = baseParams + mapOf("sort_by" to "vote_average.desc", "vote_count.gte" to "150")
            ).results.filter { if (filterAdult) !it.adult else true }

            val seriesRes = service.discoverTv(
                apiKey = apiKey,
                params = baseParams + mapOf("sort_by" to "popularity.desc")
            ).results.filter { if (filterAdult) !it.adult else true }

            val tamilRes = service.discoverMovies(
                apiKey = apiKey,
                params = baseParams + mapOf("with_original_language" to "ta", "sort_by" to "popularity.desc")
            ).results.filter { if (filterAdult) !it.adult else true }

            val horrorThrillerRes = service.discoverMovies(
                apiKey = apiKey,
                params = baseParams + mapOf("with_genres" to "27|53", "sort_by" to "popularity.desc")
            ).results.filter { if (filterAdult) !it.adult else true }

            OttHubData(
                platform = platform,
                top10Movies = moviesTopRes.take(10).mapIndexed { idx, dto ->
                    dto.toMediaItem(TmdbMediaType.MOVIE, badge = "#${idx + 1}")
                },
                popularMovies = popularMoviesRes.map { it.toMediaItem(TmdbMediaType.MOVIE) },
                popularSeries = seriesRes.map { it.toMediaItem(TmdbMediaType.TV) },
                tamilPicks = tamilRes.map { it.toMediaItem(TmdbMediaType.MOVIE) },
                horrorThrillers = horrorThrillerRes.map { it.toMediaItem(TmdbMediaType.MOVIE) }
            )
        }
    }

    suspend fun fetchOttProviderLogos(region: String = "IN"): Result<Map<String, String>> =
        withContext(Dispatchers.IO) {
            if (!isApiKeyConfigured) return@withContext Result.success(emptyMap())
            runCatching {
                val catalog = service.getMovieWatchProviders(apiKey, region.ifBlank { "IN" }).results
                val byId = catalog.associateBy { it.providerId }
                val out = mutableMapOf<String, String>()
                OttCatalog.PLATFORMS.forEach { spec ->
                    val candidateIds = spec.providerIds.split("|").mapNotNull { it.trim().toIntOrNull() }
                    val matched = candidateIds.firstNotNullOfOrNull { byId[it]?.logoPath }
                    if (!matched.isNullOrBlank()) {
                        out[spec.id] = "https://image.tmdb.org/t/p/w185$matched"
                    }
                }
                out
            }
        }

    suspend fun fetchSeasonEpisodes(tvId: Int, seasonNumber: Int): Result<List<TmdbEpisodeDto>> =
        withContext(Dispatchers.IO) {
            if (!isApiKeyConfigured) return@withContext freeCatalog.fetchSeasonEpisodes(tvId, seasonNumber)
            runCatching { service.getSeasonDetail(tvId, seasonNumber, apiKey).episodes }
        }

    private fun TmdbMediaDto.toMediaItem(type: TmdbMediaType, badge: String? = null): MediaItem = MediaItem(
        tmdbId = id,
        mediaType = type,
        title = title ?: name ?: "Untitled",
        originalTitle = originalTitle ?: originalName ?: "",
        overview = overview.orEmpty(),
        posterPath = posterPath,
        backdropPath = backdropPath,
        releaseDate = releaseDate ?: firstAirDate ?: "",
        rating = voteAverage,
        originalLanguage = originalLanguage,
        genreIds = genreIds,
        badgeText = badge,
        adult = adult
    )

    data class StickerOfficialMedia(
        val resolvedTmdbId: Int? = null,
        val posterUrl: String? = null,
        val logoUrl: String? = null,
        val trailerYoutubeKey: String? = null,
        val trailerDirectUrl: String? = null,
        val tmdbVerified: Boolean = false
    )

    private fun isTitleMatch(queryTitle: String, candidateTitle: String?, candidateOriginal: String?): Boolean {
        val q = queryTitle.lowercase().replace(Regex("[^a-z0-9 ]"), " ").trim()
        if (q.length < 2) return false
        val c1 = candidateTitle.orEmpty().lowercase().replace(Regex("[^a-z0-9 ]"), " ").trim()
        val c2 = candidateOriginal.orEmpty().lowercase().replace(Regex("[^a-z0-9 ]"), " ").trim()
        val matchesOne: (String) -> Boolean = { c ->
            c.length >= 2 && (
                c == q ||
                    c.contains(q) ||
                    (q.contains(c) && c.length >= (q.length * 0.6f).toInt().coerceAtLeast(3))
                )
        }
        return matchesOne(c1) || matchesOne(c2)
    }

    suspend fun resolveStickerOfficialMedia(
        title: String,
        tmdbId: Int,
        mediaType: TmdbMediaType
    ): StickerOfficialMedia = withContext(Dispatchers.IO) {
        coroutineScope {
            val appleDeferred = async {
                runCatching { freeCatalog.resolveDirectTrailerAndPoster(title, mediaType) }
                    .getOrDefault(null to null)
            }
            val tmdbDeferred = async {
                if (!isApiKeyConfigured) {
                    null
                } else {
                    runCatching {
                        val cleanTitle = title.replace(Regex("\\s*\\(\\d{4}\\)\\s*"), " ").trim()
                        val directDto = if (tmdbId in 1..799_999_999) {
                            runCatching {
                                if (mediaType == TmdbMediaType.TV) service.getTvDetail(tmdbId, apiKey)
                                else service.getMovieDetail(tmdbId, apiKey)
                            }.getOrNull()?.takeIf { d ->
                                isTitleMatch(cleanTitle, d.title ?: d.name, d.originalTitle ?: d.originalName)
                            }
                        } else null

                        val dto = directDto ?: run {
                            val resp = if (mediaType == TmdbMediaType.TV) {
                                service.searchTv(apiKey, cleanTitle, 1, includeAdult = false)
                            } else {
                                service.searchMovies(apiKey, cleanTitle, 1, includeAdult = false)
                            }
                            val matchedId = resp.results
                                .firstOrNull { r ->
                                    isTitleMatch(cleanTitle, r.title ?: r.name, r.originalTitle ?: r.originalName)
                                }?.id
                                ?: resp.results.firstOrNull()?.id
                                ?: return@runCatching null
                            if (mediaType == TmdbMediaType.TV) {
                                service.getTvDetail(matchedId, apiKey)
                            } else {
                                service.getMovieDetail(matchedId, apiKey)
                            }
                        }
                        val effectiveId = dto.id
                        val videos = dto.videos?.results.orEmpty()
                            .filter { it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank() }
                        val bestVid = videos.firstOrNull { it.type.equals("Opening Credits", true) }
                            ?: videos.firstOrNull { it.type.equals("Teaser", true) && it.official }
                            ?: videos.firstOrNull { it.type.equals("Trailer", true) && it.official }
                            ?: videos.firstOrNull { it.type.equals("Trailer", true) }
                            ?: videos.firstOrNull()

                        // Strictly English or textless logos — never Arabic or random foreign languages!
                        val logos = dto.images?.logos.orEmpty().filter { it.filePath.isNotBlank() }
                        val bestLogo = logos
                            .filter { it.iso.equals("en", true) }
                            .maxByOrNull { it.voteAverage }
                            ?: logos.filter { it.iso.isNullOrBlank() }.maxByOrNull { it.voteAverage }

                        Triple(
                            effectiveId,
                            bestLogo?.filePath?.let { "https://image.tmdb.org/t/p/w500$it" },
                            bestVid?.key
                        ) to dto.posterPath?.let { "https://image.tmdb.org/t/p/w342$it" }
                    }.getOrNull()
                }
            }

            val (appleDirectUrl, applePoster) = appleDeferred.await()
            val tmdbResult = tmdbDeferred.await()
            val (resolvedId, logoUrl, ytKey) = tmdbResult?.first ?: Triple(null, null, null)
            val tmdbPoster = tmdbResult?.second

            StickerOfficialMedia(
                resolvedTmdbId = resolvedId,
                posterUrl = tmdbPoster ?: applePoster,
                logoUrl = logoUrl,
                trailerYoutubeKey = ytKey,
                trailerDirectUrl = appleDirectUrl,
                tmdbVerified = tmdbResult != null
            )
        }
    }

    fun getCachedDirectTrailer(key: String): String? = freeCatalog.getCachedDirectTrailer(key)

    suspend fun resolveQuickTrailerUrl(item: MediaItem): String? = withContext(Dispatchers.IO) {
        val cached = freeCatalog.getCachedDirectTrailer(item.key)
        if (!cached.isNullOrBlank()) return@withContext cached
        runCatching { freeCatalog.resolveDirectTrailerAndPoster(item.title, item.mediaType).first }.getOrNull()
    }
}
