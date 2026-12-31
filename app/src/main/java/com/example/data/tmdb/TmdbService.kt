package com.example.data.tmdb

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

interface TmdbService {
    @GET("trending/{media_type}/week")
    suspend fun getTrending(
        @Path("media_type") mediaType: String, // "all", "movie", "tv"
        @Query("api_key") apiKey: String,
        @Query("page") page: Int = 1
    ): TmdbPagedResponse

    @GET("discover/movie")
    suspend fun discoverMovies(
        @Query("api_key") apiKey: String,
        @Query("page") page: Int = 1,
        @QueryMap params: Map<String, String> = emptyMap()
    ): TmdbPagedResponse

    @GET("discover/tv")
    suspend fun discoverTv(
        @Query("api_key") apiKey: String,
        @Query("page") page: Int = 1,
        @QueryMap params: Map<String, String> = emptyMap()
    ): TmdbPagedResponse

    @GET("search/multi")
    suspend fun searchMulti(
        @Query("api_key") apiKey: String,
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbPagedResponse

    @GET("search/movie")
    suspend fun searchMovies(
        @Query("api_key") apiKey: String,
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbPagedResponse

    @GET("search/tv")
    suspend fun searchTv(
        @Query("api_key") apiKey: String,
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbPagedResponse

    @GET("movie/{movie_id}")
    suspend fun getMovieDetail(
        @Path("movie_id") movieId: Int,
        @Query("api_key") apiKey: String,
        @Query("append_to_response") append: String = "videos,credits,watch/providers,similar,recommendations,translations"
    ): TmdbDetailDto

    @GET("tv/{tv_id}")
    suspend fun getTvDetail(
        @Path("tv_id") tvId: Int,
        @Query("api_key") apiKey: String,
        @Query("append_to_response") append: String = "videos,credits,watch/providers,similar,recommendations,translations"
    ): TmdbDetailDto

    @GET("search/collection")
    suspend fun searchCollections(
        @Query("api_key") apiKey: String,
        @Query("query") query: String,
        @Query("page") page: Int = 1,
        @Query("include_adult") includeAdult: Boolean = false
    ): TmdbCollectionSearchResponse

    @GET("collection/{collection_id}")
    suspend fun getCollectionDetail(
        @Path("collection_id") collectionId: Int,
        @Query("api_key") apiKey: String
    ): TmdbCollectionDetailDto

    @GET("tv/{tv_id}/season/{season_number}")
    suspend fun getSeasonDetail(
        @Path("tv_id") tvId: Int,
        @Path("season_number") seasonNumber: Int,
        @Query("api_key") apiKey: String
    ): TmdbSeasonDetailDto

    @GET("watch/providers/movie")
    suspend fun getMovieWatchProviders(
        @Query("api_key") apiKey: String,
        @Query("watch_region") region: String = "IN"
    ): TmdbWatchProviderCatalogResponse
}
