package com.example.data.tmdb

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TmdbPagedResponse(
    val page: Int = 1,
    val results: List<TmdbMediaDto> = emptyList(),
    @Json(name = "total_pages") val totalPages: Int = 1,
    @Json(name = "total_results") val totalResults: Int = 0
)

@JsonClass(generateAdapter = true)
data class TmdbMediaDto(
    val id: Int,
    @Json(name = "media_type") val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    @Json(name = "original_title") val originalTitle: String? = null,
    @Json(name = "original_name") val originalName: String? = null,
    val overview: String? = null,
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "first_air_date") val firstAirDate: String? = null,
    @Json(name = "vote_average") val voteAverage: Double = 0.0,
    @Json(name = "vote_count") val voteCount: Int = 0,
    @Json(name = "original_language") val originalLanguage: String = "en",
    @Json(name = "genre_ids") val genreIds: List<Int> = emptyList(),
    val adult: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TmdbDetailDto(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    @Json(name = "original_title") val originalTitle: String? = null,
    @Json(name = "original_name") val originalName: String? = null,
    val tagline: String? = null,
    val overview: String? = null,
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null,
    @Json(name = "release_date") val releaseDate: String? = null,
    @Json(name = "first_air_date") val firstAirDate: String? = null,
    val runtime: Int? = null,
    @Json(name = "episode_run_time") val episodeRunTime: List<Int>? = null,
    @Json(name = "number_of_seasons") val numberOfSeasons: Int? = null,
    @Json(name = "vote_average") val voteAverage: Double = 0.0,
    @Json(name = "vote_count") val voteCount: Int = 0,
    @Json(name = "original_language") val originalLanguage: String = "en",
    val adult: Boolean = false,
    val genres: List<TmdbGenreDto> = emptyList(),
    @Json(name = "spoken_languages") val spokenLanguages: List<TmdbLanguageDto> = emptyList(),
    @Json(name = "production_countries") val productionCountries: List<TmdbCountryDto> = emptyList(),
    @Json(name = "belongs_to_collection") val belongsToCollection: TmdbCollectionRefDto? = null,
    val videos: TmdbVideosWrapper? = null,
    val credits: TmdbCreditsWrapper? = null,
    @Json(name = "watch/providers") val watchProviders: TmdbWatchProvidersWrapper? = null,
    val similar: TmdbPagedResponse? = null,
    val recommendations: TmdbPagedResponse? = null,
    val translations: TmdbTranslationsWrapper? = null,
    val images: TmdbImagesWrapper? = null,
    val seasons: List<TmdbSeasonSummaryDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbGenreDto(val id: Int, val name: String)

@JsonClass(generateAdapter = true)
data class TmdbLanguageDto(
    @Json(name = "english_name") val englishName: String = "",
    @Json(name = "iso_639_1") val iso: String = "",
    val name: String = ""
)

@JsonClass(generateAdapter = true)
data class TmdbCountryDto(
    @Json(name = "iso_3166_1") val iso: String = "",
    val name: String = ""
)

@JsonClass(generateAdapter = true)
data class TmdbCollectionRefDto(
    val id: Int,
    val name: String,
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbCollectionSearchResponse(
    val page: Int = 1,
    val results: List<TmdbCollectionSearchItemDto> = emptyList(),
    @Json(name = "total_pages") val totalPages: Int = 1,
    @Json(name = "total_results") val totalResults: Int = 0
)

@JsonClass(generateAdapter = true)
data class TmdbCollectionSearchItemDto(
    val id: Int,
    val name: String = "",
    val overview: String? = null,
    @Json(name = "poster_path") val posterPath: String? = null,
    @Json(name = "backdrop_path") val backdropPath: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbCollectionDetailDto(
    val id: Int,
    val name: String,
    val overview: String? = null,
    val parts: List<TmdbMediaDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbVideosWrapper(val results: List<TmdbVideoDto> = emptyList())

@JsonClass(generateAdapter = true)
data class TmdbVideoDto(
    val key: String = "",
    val name: String = "",
    val site: String = "",
    val type: String = "",
    @Json(name = "official") val official: Boolean = false
)

@JsonClass(generateAdapter = true)
data class TmdbImagesWrapper(
    val backdrops: List<TmdbImageDto> = emptyList(),
    val logos: List<TmdbImageDto> = emptyList(),
    val posters: List<TmdbImageDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbImageDto(
    @Json(name = "file_path") val filePath: String = "",
    @Json(name = "iso_639_1") val iso: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    @Json(name = "vote_average") val voteAverage: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class TmdbCreditsWrapper(
    val cast: List<TmdbCastDto> = emptyList(),
    val crew: List<TmdbCrewDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbCastDto(
    val id: Int,
    val name: String,
    val character: String? = null,
    @Json(name = "profile_path") val profilePath: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbCrewDto(
    val id: Int,
    val name: String,
    val job: String = ""
)

@JsonClass(generateAdapter = true)
data class TmdbWatchProvidersWrapper(
    val results: Map<String, TmdbCountryProvidersDto> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class TmdbCountryProvidersDto(
    val link: String? = null,
    val flatrate: List<TmdbProviderDto> = emptyList(),
    val free: List<TmdbProviderDto> = emptyList(),
    val ads: List<TmdbProviderDto> = emptyList(),
    val rent: List<TmdbProviderDto> = emptyList(),
    val buy: List<TmdbProviderDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbProviderDto(
    @Json(name = "provider_id") val providerId: Int,
    @Json(name = "provider_name") val providerName: String,
    @Json(name = "logo_path") val logoPath: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbWatchProviderCatalogResponse(
    val results: List<TmdbProviderDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbTranslationsWrapper(
    val translations: List<TmdbTranslationDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbTranslationDto(
    @Json(name = "iso_639_1") val iso: String = "",
    @Json(name = "english_name") val englishName: String = "",
    val name: String = ""
)

@JsonClass(generateAdapter = true)
data class TmdbSeasonSummaryDto(
    @Json(name = "season_number") val seasonNumber: Int,
    val name: String = "",
    @Json(name = "episode_count") val episodeCount: Int = 0,
    @Json(name = "air_date") val airDate: String? = null
)

@JsonClass(generateAdapter = true)
data class TmdbSeasonDetailDto(
    @Json(name = "season_number") val seasonNumber: Int,
    val name: String = "",
    val episodes: List<TmdbEpisodeDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class TmdbEpisodeDto(
    @Json(name = "episode_number") val episodeNumber: Int,
    val name: String = "",
    val overview: String? = null,
    @Json(name = "air_date") val airDate: String? = null,
    val runtime: Int? = null
)
