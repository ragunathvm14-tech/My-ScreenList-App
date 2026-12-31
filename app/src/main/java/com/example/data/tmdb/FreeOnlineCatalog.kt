package com.example.data.tmdb

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * 100% FREE, NO-API-KEY live online catalog powered by:
 * - Apple iTunes Store Official RSS Top Movies API (https://itunes.apple.com/{cc}/rss/topmovies/...)
 *   -> Real 2025/2026 movies, 2:3 vertical high-res posters (600x900bb.jpg), direct official .m4v
 *      trailer previews, full synopsis, director, release date, and regional storefront charts.
 *   (Note: Apple's legacy /search?media=movie endpoint returns empty results; RSS feeds are live & fast.)
 * - TVMaze Public API (https://api.tvmaze.com)
 *   -> Real TV series, ratings, images, cast photos, and full seasons/episodes.
 * - Wikipedia Open Search & REST Summary API (fallback for arbitrary movie title searches).
 */
class FreeOnlineCatalog {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build()

    private val feedCache = ConcurrentHashMap<String, List<MediaItem>>()
    private val feedLocks = ConcurrentHashMap<String, Mutex>()
    private val detailCache = ConcurrentHashMap<String, RichMediaDetail>()
    private val episodesCache = ConcurrentHashMap<String, List<TmdbEpisodeDto>>()
    private val tvSearchCache = ConcurrentHashMap<String, List<MediaItem>>()
    private val wikiSearchCache = ConcurrentHashMap<String, List<MediaItem>>()
    private val tvPoolLock = Mutex()
    @Volatile
    private var tvShowsPool: List<MediaItem>? = null

    private fun httpGet(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "MyScreenlist/4.0 (Android; FreeOnlineCatalog)")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code} for $url")
            return resp.body?.string().orEmpty()
        }
    }

    private fun encode(s: String): String = URLEncoder.encode(s, "UTF-8")

    private fun safePositiveIntId(raw: String): Int {
        val asLong = raw.trim().toLongOrNull()
        val candidate = if (asLong != null && asLong > 0L) {
            (asLong and 0x7FFFFFFFL).toInt()
        } else {
            raw.hashCode() and 0x7FFFFFFF
        }
        return if (candidate == 0) 100001 else candidate
    }

    // -------------------- MOVIES (iTunes Official RSS Feeds) --------------------

    private fun rssUrl(country: String = "in", genreId: Int? = null, limit: Int = 50): String {
        val cc = country.lowercase().trim().ifBlank { "in" }
        val genrePart = if (genreId != null) "/genre=$genreId" else ""
        return "https://itunes.apple.com/$cc/rss/topmovies/limit=$limit$genrePart/json"
    }

    private suspend fun fetchRssFeed(
        country: String = "in",
        genreId: Int? = null,
        limit: Int = 50,
        langHint: String = "en",
        filterAdult: Boolean = false
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val key = "${country.lowercase()}_${genreId ?: "all"}_$limit"
        feedCache[key]?.let { cached ->
            return@withContext if (filterAdult) cached.filterNot { it.adult } else cached
        }
        val mutex = feedLocks.getOrPut(key) { Mutex() }
        mutex.withLock {
            feedCache[key]?.let { cached ->
                return@withLock if (filterAdult) cached.filterNot { it.adult } else cached
            }
            val url = rssUrl(country, genreId, limit)
            val jsonStr = runCatching { httpGet(url) }.getOrNull() ?: return@withLock emptyList()
            val items = parseRssFeed(jsonStr, langHint)
            if (items.isNotEmpty()) {
                feedCache[key] = items
            }
            if (filterAdult) items.filterNot { it.adult } else items
        }
    }

    private fun parseRssFeed(jsonStr: String, langHint: String): List<MediaItem> {
        val feed = runCatching { JSONObject(jsonStr).optJSONObject("feed") }.getOrNull() ?: return emptyList()
        val entryAny = feed.opt("entry") ?: return emptyList()
        val entries = when (entryAny) {
            is JSONArray -> buildList {
                for (i in 0 until entryAny.length()) {
                    entryAny.optJSONObject(i)?.let { add(it) }
                }
            }
            is JSONObject -> listOf(entryAny)
            else -> emptyList()
        }

        val items = mutableListOf<MediaItem>()
        for (obj in entries) {
            val item = obj.toRssMovieMediaItem(langHint) ?: continue
            items.add(item)
        }
        return items.distinctBy { it.tmdbId }
    }

    private fun JSONObject.toRssMovieMediaItem(langHint: String): MediaItem? {
        val rawId = optJSONObject("id")?.optJSONObject("attributes")?.optString("im:id")
            ?.ifBlank { optJSONObject("id")?.optString("label") }
            .orEmpty()
        if (rawId.isBlank()) return null
        val id = safePositiveIntId(rawId)

        val title = optJSONObject("im:name")?.optString("label")?.trim().orEmpty()
        if (title.isBlank()) return null

        val imagesArr = optJSONArray("im:image")
        val largestImg = if (imagesArr != null && imagesArr.length() > 0) {
            imagesArr.optJSONObject(imagesArr.length() - 1)?.optString("label").orEmpty()
        } else ""

        // Upgrade small RSS thumbnail path (e.g. /115x170bb.png) to crisp vertical 2:3 movie poster
        val posterHi = upgradeAppleArtwork(largestImg, "600x900bb.jpg")
        val backdropHi = upgradeAppleArtwork(largestImg, "1000x1500bb.jpg")

        val summary = optJSONObject("summary")?.optString("label")?.trim().orEmpty()
        val director = optJSONObject("im:artist")?.optString("label")?.trim().orEmpty()
        val genreName = optJSONObject("category")?.optJSONObject("attributes")?.optString("label")?.trim().orEmpty()
        val releaseRaw = optJSONObject("im:releaseDate")?.optString("label")?.take(10).orEmpty()
        val storeLink = optJSONObject("id")?.optString("label")?.takeIf { it.isNotBlank() }

        // Extract direct official .m4v video trailer preview if present
        var previewUrl: String? = null
        val linksAny = opt("link")
        if (linksAny is JSONArray) {
            for (i in 0 until linksAny.length()) {
                val attrs = linksAny.optJSONObject(i)?.optJSONObject("attributes") ?: continue
                if (attrs.optString("rel") == "enclosure" || attrs.optString("title").equals("Preview", true)) {
                    attrs.optString("href").takeIf { it.isNotBlank() }?.let { previewUrl = it }
                }
            }
        }

        val genreIds = mapGenreToIds(genreName, "$title $summary")
        val detectedLang = inferLanguage(title, summary, genreName, langHint)
        val isAdult = isLikelyMature(genreName, title, summary)

        val item = MediaItem(
            tmdbId = id,
            mediaType = TmdbMediaType.MOVIE,
            title = title,
            originalTitle = title,
            overview = summary,
            posterPath = posterHi,
            backdropPath = backdropHi,
            releaseDate = releaseRaw,
            rating = 0.0,
            originalLanguage = detectedLang,
            genreIds = genreIds,
            adult = isAdult
        )

        val hasTamil = detectedLang == "ta" ||
            summary.contains("tamil", true) ||
            title.contains("tamil", true)
        val hasEnglish = detectedLang == "en" || genreName.isNotBlank()

        val newDetail = RichMediaDetail(
            item = item,
            tagline = listOfNotNull(
                genreName.takeIf { it.isNotBlank() },
                releaseRaw.take(4).takeIf { it.isNotBlank() }
            ).joinToString(" • "),
            runtimeMinutes = 0,
            genres = listOfNotNull(genreName.takeIf { it.isNotBlank() }),
            spokenLanguages = listOf(TmdbLanguages.displayEnglish(detectedLang)),
            isTamilAvailable = hasTamil,
            isEnglishAvailable = hasEnglish,
            directorOrCreator = director,
            trailerYoutubeKey = null,
            trailerDirectUrl = previewUrl,
            providersStream = listOfNotNull(
                storeLink?.let { OttProvider("Apple TV", null) }
            ),
            providersLink = storeLink
        )
        // Prefer English / Latin-script details over foreign storefront translations (e.g., ZH from Taiwan)
        val existingDetail = detailCache[item.key]
        val incomingHasForeignScript = containsForeignScript(summary) || containsForeignScript(title)
        val existingHasForeignScript = existingDetail?.let {
            containsForeignScript(it.item.overview) || containsForeignScript(it.item.title)
        } ?: true
        if (existingDetail == null || (!incomingHasForeignScript && existingHasForeignScript)) {
            detailCache[item.key] = newDetail
        }
        return item
    }

    private fun containsForeignScript(text: String): Boolean {
        if (text.isBlank()) return false
        for (ch in text) {
            val block = Character.UnicodeBlock.of(ch)
            if (block == Character.UnicodeBlock.CJK_UNIFIED_IDEOGRAPHS ||
                block == Character.UnicodeBlock.CJK_COMPATIBILITY_IDEOGRAPHS ||
                block == Character.UnicodeBlock.HIRAGANA ||
                block == Character.UnicodeBlock.KATAKANA ||
                block == Character.UnicodeBlock.HANGUL_SYLLABLES ||
                block == Character.UnicodeBlock.THAI ||
                block == Character.UnicodeBlock.ARABIC ||
                block == Character.UnicodeBlock.CYRILLIC
            ) return true
        }
        return false
    }

    private fun upgradeAppleArtwork(url: String, targetSize: String): String? {
        if (url.isBlank()) return null
        val regex = Regex("""/\d+x\d+bb\.(png|jpg|webp)$""", RegexOption.IGNORE_CASE)
        return if (regex.containsMatchIn(url)) {
            url.replace(regex, "/$targetSize")
        } else {
            url
        }
    }

    private fun isLikelyMature(genreName: String, title: String, summary: String): Boolean {
        val text = "$genreName $title $summary".lowercase()
        return text.contains("serial killer") ||
            text.contains("explicit") ||
            text.contains("nc-17") ||
            text.contains("erotic") ||
            text.contains("gangs of wasseypur")
    }

    private suspend fun getWarmMoviePool(filterAdult: Boolean = false): List<MediaItem> {
        val englishKeys = setOf("in_all_100", "in_4401_50", "in_4413_50", "in_4408_40", "in_4432_100", "in_4431_60", "us_all_50")
        val cached = englishKeys.flatMap { feedCache[it].orEmpty() }.distinctBy { it.tmdbId }
        if (cached.size >= 80) {
            return if (filterAdult) cached.filterNot { it.adult } else cached
        }
        coroutineScope {
            listOf(
                async { fetchRssFeed("in", null, 100, "en", false) },
                async { fetchRssFeed("in", 4401, 50, "en", false) },
                async { fetchRssFeed("in", 4413, 50, "en", false) },
                async { fetchRssFeed("in", 4408, 40, "en", false) },
                async { fetchRssFeed("in", 4432, 100, "ta", false) },
                async { fetchRssFeed("in", 4431, 60, "hi", false) },
                async { fetchRssFeed("us", null, 50, "en", false) }
            ).awaitAll()
        }
        val all = englishKeys.flatMap { feedCache[it].orEmpty() }.distinctBy { it.tmdbId }
        return if (filterAdult) all.filterNot { it.adult } else all
    }

    // -------------------- WIKIPEDIA FILM SEARCH FALLBACK --------------------

    private fun searchWikipediaMovies(query: String): List<MediaItem> {
        val q = query.trim()
        if (q.length < 2) return emptyList()
        val cacheKey = q.lowercase()
        wikiSearchCache[cacheKey]?.let { return it }

        val searchTerm = if (q.contains("film", true) || q.contains("movie", true)) q else "$q film"
        val url = "https://en.wikipedia.org/w/api.php?action=query&generator=search" +
            "&gsrsearch=${encode(searchTerm)}&gsrlimit=12&prop=pageimages|extracts" +
            "&piprop=thumbnail&pithumbsize=500&exintro=1&explaintext=1&exchars=320&format=json"
        val jsonStr = runCatching { httpGet(url) }.getOrNull() ?: return emptyList()
        val pagesObj = runCatching { JSONObject(jsonStr).optJSONObject("query")?.optJSONObject("pages") }.getOrNull()
            ?: return emptyList()

        val results = mutableListOf<MediaItem>()
        val keys = pagesObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val p = pagesObj.optJSONObject(k) ?: continue
            val pageId = p.optInt("pageid", 0)
            if (pageId == 0) continue
            val rawTitle = p.optString("title").trim()
            val extract = p.optString("extract").trim()
            // Keep primarily film/movie articles with real thumbnails
            val looksLikeFilm = rawTitle.contains("film", true) ||
                rawTitle.contains("movie", true) ||
                extract.contains(" film", true) ||
                extract.contains("directed by", true)
            if (!looksLikeFilm) continue

            val cleanTitle = rawTitle.replace(Regex("""\s*\([^)]*film[^)]*\)\s*""", RegexOption.IGNORE_CASE), "").trim()
            val yearMatch = Regex("""\b(19|20)\d{2}\b""").find("$rawTitle $extract")?.value.orEmpty()
            val thumb = p.optJSONObject("thumbnail")?.optString("source")?.ifBlank { null }
            val lang = inferLanguage(rawTitle, extract, "", "en")
            val genreIds = mapGenreToIds("", "$rawTitle $extract")
            val id = 900_000_000 + (abs(pageId) % 90_000_000)

            val item = MediaItem(
                tmdbId = id,
                mediaType = TmdbMediaType.MOVIE,
                title = cleanTitle.ifBlank { rawTitle },
                originalTitle = rawTitle,
                overview = extract,
                posterPath = thumb,
                backdropPath = thumb,
                releaseDate = if (yearMatch.isNotBlank()) "$yearMatch-01-01" else "",
                rating = 0.0,
                originalLanguage = lang,
                genreIds = genreIds
            )
            detailCache.putIfAbsent(
                item.key,
                RichMediaDetail(
                    item = item,
                    tagline = if (yearMatch.isNotBlank()) "Film • $yearMatch" else "Online Film Info",
                    genres = genreIds.mapNotNull { gid ->
                        TmdbGenres.movieFilterOptions.firstOrNull { it.second == gid.toString() }?.first
                    },
                    spokenLanguages = listOf(TmdbLanguages.displayEnglish(lang)),
                    isTamilAvailable = lang == "ta" || extract.contains("tamil", true),
                    isEnglishAvailable = lang == "en"
                )
            )
            results.add(item)
        }
        val ordered = results.sortedByDescending { it.posterPath != null }
        if (ordered.isNotEmpty()) wikiSearchCache[cacheKey] = ordered
        return ordered
    }

    // -------------------- TV SERIES (TVMaze Free API) --------------------

    private suspend fun fetchTvPool(): List<MediaItem> = withContext(Dispatchers.IO) {
        tvShowsPool?.let { return@withContext it }
        tvPoolLock.withLock {
            tvShowsPool?.let { return@withLock it }
            val jsonStr = runCatching { httpGet("https://api.tvmaze.com/shows?page=0") }.getOrNull()
                ?: return@withLock emptyList()
            val arr = runCatching { JSONArray(jsonStr) }.getOrNull() ?: return@withLock emptyList()
            val list = mutableListOf<MediaItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                obj.toTvMediaItem()?.let { list.add(it) }
            }
            val sorted = list.sortedByDescending { it.rating }
            if (sorted.isNotEmpty()) tvShowsPool = sorted
            sorted
        }
    }

    private fun searchTvShows(query: String, filterAdult: Boolean = false): List<MediaItem> {
        val cacheKey = "${query.lowercase()}_$filterAdult"
        tvSearchCache[cacheKey]?.let { return it }
        val url = "https://api.tvmaze.com/search/shows?q=${encode(query)}"
        val jsonStr = runCatching { httpGet(url) }.getOrNull() ?: return emptyList()
        val arr = runCatching { JSONArray(jsonStr) }.getOrNull() ?: return emptyList()
        val items = mutableListOf<MediaItem>()
        for (i in 0 until arr.length()) {
            val showObj = arr.optJSONObject(i)?.optJSONObject("show") ?: continue
            val item = showObj.toTvMediaItem() ?: continue
            if (filterAdult && item.adult) continue
            items.add(item)
        }
        if (items.isNotEmpty()) tvSearchCache[cacheKey] = items
        return items
    }

    private fun JSONObject.toTvMediaItem(): MediaItem? {
        val id = optInt("id", 0)
        if (id == 0) return null
        val name = optString("name").trim()
        if (name.isBlank()) return null

        val imageObj = optJSONObject("image")
        val poster = imageObj?.optString("medium")?.ifBlank { null }
            ?: imageObj?.optString("original")?.ifBlank { null }
        val backdrop = imageObj?.optString("original")?.ifBlank { poster }
        val ratingObj = optJSONObject("rating")
        val avg = if (ratingObj != null && !ratingObj.isNull("average")) ratingObj.optDouble("average", 0.0) else 0.0
        val summaryClean = optString("summary").replace(Regex("<[^>]*>"), "").trim()
        val langRaw = optString("language").ifBlank { "English" }
        val langIso = languageNameToIso(langRaw)
        val genresArr = optJSONArray("genres")
        val genreNames = buildList {
            if (genresArr != null) {
                for (i in 0 until genresArr.length()) {
                    genresArr.optString(i).takeIf { it.isNotBlank() }?.let { add(it) }
                }
            }
        }
        val genreIds = genreNames.flatMap { mapGenreToIds(it, name) }.distinct()
        val isAdult = genreNames.any { it.equals("Adult", true) }

        return MediaItem(
            tmdbId = id,
            mediaType = TmdbMediaType.TV,
            title = name,
            originalTitle = name,
            overview = summaryClean,
            posterPath = poster,
            backdropPath = backdrop,
            releaseDate = optString("premiered").take(10),
            rating = avg,
            originalLanguage = langIso,
            genreIds = genreIds,
            adult = isAdult
        )
    }

    // -------------------- PUBLIC REPOSITORY METHODS --------------------

    suspend fun fetchCategory(
        spec: HomeCategorySpec,
        overrideType: TmdbMediaType? = null,
        page: Int = 1,
        filterAdult: Boolean = true
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        if (filterAdult && spec.isAdultCategory) return@withContext Result.success(emptyList())
        runCatching {
            val effectiveType = overrideType ?: spec.mediaType
            if (effectiveType == TmdbMediaType.TV) {
                val pool = fetchTvPool()
                val filtered = when (spec.id) {
                    "trending_tv", "tv_top_rated" -> pool
                    "tv_crime_mystery" -> pool.filter { 80 in it.genreIds || 9648 in it.genreIds }
                    "tv_scifi_fantasy" -> pool.filter { 878 in it.genreIds || 14 in it.genreIds }
                    "tv_action_adventure" -> pool.filter { 28 in it.genreIds || 12 in it.genreIds }
                    "tv_drama" -> pool.filter { 18 in it.genreIds }
                    "tv_comedy" -> pool.filter { 35 in it.genreIds }
                    "tv_animation_anime" -> pool.filter { 16 in it.genreIds }
                    "tv_korean_kdrama", "pref_tv_ko" -> searchTvShows("korean", filterAdult).ifEmpty { searchTvShows("drama", filterAdult) }
                    "tv_japanese_series", "pref_tv_ja" -> searchTvShows("anime", filterAdult)
                    "tv_indian_series", "pref_tv_ta" -> searchTvShows("tamil", filterAdult).ifEmpty { searchTvShows("india", filterAdult) }
                    "pref_tv_hi" -> searchTvShows("hindi", filterAdult)
                    "pref_tv_te" -> searchTvShows("telugu", filterAdult)
                    "pref_tv_ml" -> searchTvShows("malayalam", filterAdult)
                    "pref_tv_en" -> pool.filter { it.originalLanguage == "en" }
                    "tv_spanish_series", "pref_tv_es" -> searchTvShows("spanish", filterAdult)
                    "tv_turkish_series", "pref_tv_tr" -> searchTvShows("turkish", filterAdult)
                    "tv_french_series", "pref_tv_fr" -> searchTvShows("french", filterAdult)
                    "tv_family" -> pool.filter { 10751 in it.genreIds }
                    "tv_kids" -> searchTvShows("kids", filterAdult)
                    "tv_documentaries" -> pool.filter { 99 in it.genreIds }
                    "tv_war_politics" -> pool.filter { 10752 in it.genreIds }
                    "tv_mature_adult" -> pool.filter { 80 in it.genreIds || 53 in it.genreIds }
                    else -> {
                        val lang = spec.params["with_original_language"].orEmpty()
                        if (lang.isNotBlank()) searchTvShows(TmdbLanguages.displayEnglish(lang), filterAdult)
                        else pool
                    }
                }.ifEmpty { pool.take(20) }

                val pageSize = 20
                val from = ((page - 1) * pageSize).coerceAtLeast(0)
                val slice = if (from < filtered.size) filtered.drop(from).take(pageSize) else emptyList()
                applyBadges(slice, spec, page)
            } else {
                val list = fetchMoviesForCategory(spec, filterAdult)
                val pageSize = 24
                val from = ((page - 1) * pageSize).coerceAtLeast(0)
                val slice = if (from < list.size) list.drop(from).take(pageSize) else emptyList()
                applyBadges(slice, spec, page)
            }
        }
    }

    private suspend fun fetchMoviesForCategory(spec: HomeCategorySpec, filterAdult: Boolean): List<MediaItem> {
        val raw = when (spec.id) {
            "trending_movies" -> fetchRssFeed("in", null, 100, "en", filterAdult)
            "tamil_cinema", "pref_movie_ta" -> {
                val regional = fetchRssFeed("in", 4432, 100, "ta", filterAdult)
                val tamilMatches = regional.filter {
                    val text = "${it.title} ${it.overview}".lowercase()
                    it.originalLanguage == "ta" || text.contains("tamil") || text.contains("chennai") ||
                        text.contains("kollywood") || text.contains("siddharth") || text.contains("vijay") ||
                        text.contains("rajini") || text.contains("dhanush") || text.contains("suriya")
                }
                val wikiTamil = searchWikipediaMovies("2024 Tamil film").filter { it.posterPath != null }
                (tamilMatches + wikiTamil + regional.take(15)).distinctBy { it.title.lowercase() }
            }
            "pref_movie_en" -> fetchRssFeed("us", null, 80, "en", filterAdult)
            "top_rated_movies" -> fetchRssFeed("us", 4406, 50, "en", filterAdult)
                .ifEmpty { fetchRssFeed("in", 4406, 50, "en", filterAdult) }
            "action_blockbusters" -> fetchRssFeed("in", 4401, 60, "en", filterAdult)
            "scifi_adventures" -> fetchRssFeed("in", 4413, 60, "en", filterAdult)
            "magic_world" -> {
                val scifi = fetchRssFeed("us", 4413, 60, "en", filterAdult)
                val family = fetchRssFeed("in", 4410, 50, "en", filterAdult)
                (family + scifi).filter {
                    val t = "${it.title} ${it.overview}".lowercase()
                    t.contains("harry potter") || t.contains("magic") || t.contains("wizard") ||
                        t.contains("fantasy") || t.contains("ring") || t.contains("dune") || 14 in it.genreIds
                }.ifEmpty { scifi }
            }
            "thriller_movies" -> fetchRssFeed("in", 4416, 60, "en", filterAdult)
            "feel_good" -> fetchRssFeed("in", 4404, 50, "en", filterAdult)
            "mystery_crime" -> fetchRssFeed("us", 4416, 60, "en", filterAdult)
            "comedy_movies" -> fetchRssFeed("us", 4404, 50, "en", filterAdult)
            "romance_movies" -> fetchRssFeed("in", 4412, 50, "en", filterAdult)
            "drama_movies" -> fetchRssFeed("in", 4406, 60, "en", filterAdult)
            "animation_anime" -> fetchRssFeed("in", 4402, 50, "ja", filterAdult)
                .ifEmpty { fetchRssFeed("us", 4402, 50, "ja", filterAdult) }
            "family_friendly" -> fetchRssFeed("in", 4410, 50, "en", filterAdult)
            "adventure_epics" -> fetchRssFeed("us", 4401, 60, "en", filterAdult)
            "malayalam_cinema", "pref_movie_ml" -> {
                val regional = fetchRssFeed("in", 4432, 100, "ml", filterAdult)
                val matches = regional.filter { "${it.title} ${it.overview}".lowercase().let { t -> t.contains("malayalam") || t.contains("kerala") || t.contains("kumbalangi") || t.contains("kochi") } }
                val wiki = searchWikipediaMovies("2024 Malayalam film").filter { it.posterPath != null }
                (matches + wiki + regional.drop(10).take(12)).distinctBy { it.title.lowercase() }
            }
            "telugu_cinema", "pref_movie_te" -> {
                val regional = fetchRssFeed("in", 4432, 100, "te", filterAdult)
                val wiki = searchWikipediaMovies("2024 Telugu film").filter { it.posterPath != null }
                (wiki + regional.drop(20).take(14)).distinctBy { it.title.lowercase() }
            }
            "hindi_cinema", "pref_movie_hi" -> fetchRssFeed("in", 4431, 60, "hi", filterAdult)
            "kannada_cinema", "pref_movie_kn" -> {
                val wiki = searchWikipediaMovies("2024 Kannada film").filter { it.posterPath != null }
                (wiki + fetchRssFeed("in", 4432, 100, "kn", filterAdult).drop(30).take(12)).distinctBy { it.title.lowercase() }
            }
            "bengali_cinema", "pref_movie_bn" -> {
                val wiki = searchWikipediaMovies("Bengali film").filter { it.posterPath != null }
                (wiki + fetchRssFeed("in", 4432, 100, "bn", filterAdult).drop(40).take(10)).distinctBy { it.title.lowercase() }
            }
            "marathi_cinema", "pref_movie_mr" -> {
                val regional = fetchRssFeed("in", 4432, 100, "mr", filterAdult)
                val matches = regional.filter { "${it.title} ${it.overview}".lowercase().let { t -> t.contains("marathi") || t.contains("maharashtra") || t.contains("pune") || t.contains("fandry") } }
                (matches + regional.drop(50).take(10)).distinctBy { it.title.lowercase() }
            }
            "punjabi_cinema", "pref_movie_pa" -> {
                val regional = fetchRssFeed("in", 4432, 100, "pa", filterAdult)
                val matches = regional.filter { "${it.title} ${it.overview}".lowercase().let { t -> t.contains("punjabi") || t.contains("jatt") || t.contains("punjab") } }
                (matches + regional.take(10)).distinctBy { it.title.lowercase() }
            }
            "korean_movies", "pref_movie_ko" -> fetchRssFeed("kr", null, 40, "ko", filterAdult)
            "japanese_movies", "pref_movie_ja" -> fetchRssFeed("jp", null, 40, "ja", filterAdult)
            "chinese_movies", "pref_movie_zh" -> fetchRssFeed("tw", null, 40, "zh", filterAdult)
            "thai_movies", "pref_movie_th" -> fetchRssFeed("th", null, 40, "th", filterAdult)
            "french_movies", "pref_movie_fr" -> fetchRssFeed("fr", null, 40, "fr", filterAdult)
            "spanish_movies", "pref_movie_es" -> fetchRssFeed("es", null, 40, "es", filterAdult)
            "german_movies", "pref_movie_de" -> fetchRssFeed("de", null, 40, "de", filterAdult)
            "italian_movies", "pref_movie_it" -> fetchRssFeed("it", null, 40, "it", filterAdult)
            "turkish_movies", "pref_movie_tr" -> fetchRssFeed("tr", null, 40, "tr", filterAdult)
            "documentaries" -> fetchRssFeed("in", 4405, 40, "en", filterAdult)
            "history_war" -> fetchRssFeed("in", 4403, 50, "en", filterAdult)
            "music_musical" -> fetchRssFeed("in", 4411, 40, "en", filterAdult)
            "western_classics" -> fetchRssFeed("in", 4418, 40, "en", filterAdult)
            "horror_acclaimed" -> fetchRssFeed("us", 4408, 50, "en", filterAdult)
            "horror_movies" -> fetchRssFeed("in", 4408, 50, "en", filterAdult)
                .ifEmpty { fetchRssFeed("in", 4409, 50, "en", filterAdult) }
            "upcoming_movies" -> fetchRssFeed("us", null, 100, "en", filterAdult)
                .sortedByDescending { it.releaseDate }
            "mature_adult_thriller" -> fetchRssFeed("us", 4416, 50, "en", false)
            "mature_adult_horror" -> fetchRssFeed("us", 4409, 50, "en", false)
                .ifEmpty { fetchRssFeed("in", 4409, 50, "en", false) }
            "mature_adult_romance" -> fetchRssFeed("us", 4412, 50, "en", false)
            "mature_adult_gritty" -> fetchRssFeed("in", 4431, 60, "hi", false)
            "mature_adult_mysteries" -> fetchRssFeed("us", 4406, 50, "en", false).drop(15)
            "banned_controversial_classics" -> fetchRssFeed("in", 4407, 40, "en", false)
            else -> {
                val lang = spec.params["with_original_language"].orEmpty().lowercase()
                when (lang) {
                    "ta", "ml", "te", "kn", "bn", "mr", "pa" -> fetchRssFeed("in", 4432, 80, lang, filterAdult)
                    "hi" -> fetchRssFeed("in", 4431, 60, "hi", filterAdult)
                    "ko" -> fetchRssFeed("kr", null, 40, "ko", filterAdult)
                    "ja" -> fetchRssFeed("jp", null, 40, "ja", filterAdult)
                    "zh" -> fetchRssFeed("tw", null, 40, "zh", filterAdult)
                    "th" -> fetchRssFeed("th", null, 40, "th", filterAdult)
                    "fr" -> fetchRssFeed("fr", null, 40, "fr", filterAdult)
                    "es" -> fetchRssFeed("es", null, 40, "es", filterAdult)
                    "de" -> fetchRssFeed("de", null, 40, "de", filterAdult)
                    "it" -> fetchRssFeed("it", null, 40, "it", filterAdult)
                    "tr" -> fetchRssFeed("tr", null, 40, "tr", filterAdult)
                    else -> fetchRssFeed("in", null, 50, "en", filterAdult)
                }
            }
        }
        return raw.filter { !it.posterPath.isNullOrBlank() }
    }

    private fun applyBadges(items: List<MediaItem>, spec: HomeCategorySpec, page: Int): List<MediaItem> =
        items.mapIndexed { idx, item ->
            val badge = when {
                spec.isAdultCategory -> "ADULT"
                spec.isTop10Badge && page == 1 && idx < 10 -> "TOP 10"
                spec.isNewlyAddedBadge && idx % 4 == 0 -> "NEWLY ADDED"
                else -> item.badgeText
            }
            item.copy(badgeText = badge)
        }

    suspend fun fetchCuratedFranchises(filterAdult: Boolean = true): Result<List<FranchiseCollectionResult>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val pool = getWarmMoviePool(filterAdult)
                val curatedDefs = listOf(
                    Triple(1241, "Harry Potter Collection", listOf("harry potter")),
                    Triple(86311, "The Avengers & Marvel", listOf("avengers", "spider-man", "iron man", "thor", "marvel", "deadpool", "venom", "captain america")),
                    Triple(263, "DC & Batman Collection", listOf("batman", "dark knight", "superman", "joker", "justice league", "aquaman")),
                    Triple(119, "Lord of the Rings & Fantasy", listOf("lord of the rings", "hobbit", "dune", "narnia")),
                    Triple(9485, "Fast & Furious & Action", listOf("fast", "furious", "mission", "wick", "bourne", "mad max")),
                    Triple(328, "Jurassic & Sci-Fi Epics", listOf("jurassic", "avatar", "matrix", "star wars", "interstellar", "alien")),
                    Triple(9649, "Animated Favorites", listOf("toy story", "shrek", "despicable", "minions", "frozen", "kung fu panda", "inside out")),
                    Triple(404609, "Conjuring & Horror Universe", listOf("conjuring", "annabelle", "insidious", "scream", "saw", "halloween", "alien"))
                )
                val built = curatedDefs.mapNotNull { (id, name, keywords) ->
                    val matches = pool.filter { m ->
                        val t = m.title.lowercase()
                        keywords.any { kw -> t.contains(kw) }
                    }.sortedBy { it.releaseDate.ifBlank { "9999" } }
                    if (matches.isEmpty()) null else FranchiseCollectionResult(
                        id = id,
                        name = name,
                        posterPath = matches.firstOrNull()?.posterPath,
                        backdropPath = matches.firstOrNull()?.backdropPath,
                        parts = matches.take(15)
                    )
                }
                if (built.isNotEmpty()) built else {
                    // Always guarantee rich curated rows from live top movies & action/sci-fi feeds
                    listOf(
                        FranchiseCollectionResult(
                            id = 1001,
                            name = "Action & Epic Blockbusters",
                            posterPath = fetchRssFeed("in", 4401, 20, "en", filterAdult).firstOrNull()?.posterPath,
                            parts = fetchRssFeed("in", 4401, 20, "en", filterAdult)
                        ),
                        FranchiseCollectionResult(
                            id = 1002,
                            name = "Sci-Fi & Fantasy Worlds",
                            posterPath = fetchRssFeed("in", 4413, 20, "en", filterAdult).firstOrNull()?.posterPath,
                            parts = fetchRssFeed("in", 4413, 20, "en", filterAdult)
                        ),
                        FranchiseCollectionResult(
                            id = 1003,
                            name = "Indian Cinema Hits",
                            posterPath = fetchRssFeed("in", 4431, 20, "hi", filterAdult).firstOrNull()?.posterPath,
                            parts = fetchRssFeed("in", 4431, 20, "hi", filterAdult)
                        )
                    ).filter { it.parts.isNotEmpty() }
                }
            }
        }

    suspend fun searchFranchises(query: String, filterAdult: Boolean = true): Result<List<FranchiseCollectionResult>> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isBlank()) return@withContext fetchCuratedFranchises(filterAdult)
            runCatching {
                val pool = getWarmMoviePool(filterAdult)
                val localMatches = pool.filter {
                    it.title.contains(trimmed, true) || it.overview.contains(trimmed, true)
                }
                val wikiMatches = if (localMatches.size < 4) searchWikipediaMovies(trimmed) else emptyList()
                val combined = (localMatches + wikiMatches).distinctBy { it.title.lowercase() }
                    .sortedBy { it.releaseDate.ifBlank { "9999" } }
                if (combined.isEmpty()) emptyList() else listOf(
                    FranchiseCollectionResult(
                        id = abs(trimmed.lowercase().hashCode()).coerceAtLeast(1),
                        name = "$trimmed Collection",
                        posterPath = combined.firstOrNull()?.posterPath,
                        backdropPath = combined.firstOrNull()?.backdropPath,
                        parts = combined.take(20)
                    )
                )
            }
        }

    suspend fun search(
        query: String,
        mediaTypeFilter: TmdbMediaType?,
        languageIso: String,
        genreId: String,
        filterAdult: Boolean = true
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = query.trim()
            val genreNum = genreId.toIntOrNull()
            if (mediaTypeFilter == TmdbMediaType.TV) {
                val results = if (q.isNotBlank()) searchTvShows(q, filterAdult)
                else fetchTvPool().filter { !(filterAdult && it.adult) }
                results.filter { item ->
                    (languageIso.isBlank() || item.originalLanguage.equals(languageIso, true)) &&
                        (genreNum == null || genreNum in item.genreIds)
                }
            } else {
                val pool = getWarmMoviePool(filterAdult)
                val filteredPool = pool.filter { item ->
                    val matchQ = q.isBlank() || item.title.contains(q, true) || item.overview.contains(q, true)
                    val matchLang = languageIso.isBlank() || item.originalLanguage.equals(languageIso, true)
                    val matchGenre = genreNum == null || genreNum in item.genreIds
                    matchQ && matchLang && matchGenre
                }
                val wikiExtras = if (q.isNotBlank() && filteredPool.size < 8) {
                    val langWord = if (languageIso.isNotBlank()) " ${TmdbLanguages.displayEnglish(languageIso)}" else ""
                    searchWikipediaMovies("$q$langWord")
                } else emptyList()
                val tvExtras = if (mediaTypeFilter == null && q.isNotBlank()) {
                    searchTvShows(q, filterAdult).take(8)
                } else emptyList()

                (filteredPool + wikiExtras + tvExtras).distinctBy { it.key }.take(40)
            }
        }
    }

    suspend fun fetchDetail(tmdbId: Int, mediaType: TmdbMediaType): Result<RichMediaDetail> =
        withContext(Dispatchers.IO) {
            runCatching {
                val key = "${mediaType.wireValue}:$tmdbId"
                if (mediaType == TmdbMediaType.TV) {
                    val showJson = httpGet("https://api.tvmaze.com/shows/$tmdbId?embed[]=cast&embed[]=episodes")
                    val obj = JSONObject(showJson)
                    val base = obj.toTvMediaItem() ?: error("Show not found")
                    val genresArr = obj.optJSONArray("genres")
                    val genres = buildList {
                        if (genresArr != null) {
                            for (i in 0 until genresArr.length()) add(genresArr.optString(i))
                        }
                    }.filter { it.isNotBlank() }

                    val embedded = obj.optJSONObject("_embedded")
                    val castArr = embedded?.optJSONArray("cast")
                    val cast = buildList {
                        if (castArr != null) {
                            for (i in 0 until minOf(castArr.length(), 14)) {
                                val c = castArr.optJSONObject(i) ?: continue
                                val p = c.optJSONObject("person") ?: continue
                                val ch = c.optJSONObject("character")
                                add(
                                    CastMember(
                                        name = p.optString("name"),
                                        role = ch?.optString("name").orEmpty(),
                                        profileUrl = p.optJSONObject("image")?.optString("medium")?.ifBlank { null }
                                    )
                                )
                            }
                        }
                    }

                    val epsArr = embedded?.optJSONArray("episodes")
                    val epsBySeason = mutableMapOf<Int, MutableList<TmdbEpisodeDto>>()
                    if (epsArr != null) {
                        for (i in 0 until epsArr.length()) {
                            val e = epsArr.optJSONObject(i) ?: continue
                            val sNum = e.optInt("season", 1)
                            val eNum = e.optInt("number", i + 1)
                            epsBySeason.getOrPut(sNum) { mutableListOf() }.add(
                                TmdbEpisodeDto(
                                    episodeNumber = eNum,
                                    name = e.optString("name").ifBlank { "Episode $eNum" },
                                    overview = e.optString("summary").replace(Regex("<[^>]*>"), "").trim(),
                                    airDate = e.optString("airdate").ifBlank { null },
                                    runtime = e.optInt("runtime", 0).takeIf { it > 0 }
                                )
                            )
                        }
                    }
                    epsBySeason.forEach { (sNum, list) ->
                        episodesCache["$tmdbId-$sNum"] = list
                    }
                    val seasons = epsBySeason.keys.sorted().map { sNum ->
                        TmdbSeasonSummaryDto(
                            seasonNumber = sNum,
                            name = "Season $sNum",
                            episodeCount = epsBySeason[sNum]?.size ?: 0,
                            airDate = epsBySeason[sNum]?.firstOrNull()?.airDate
                        )
                    }
                    val networkName = obj.optJSONObject("network")?.optString("name")?.ifBlank { null }
                        ?: obj.optJSONObject("webChannel")?.optString("name")?.ifBlank { null }
                    val similar = fetchTvPool()
                        .filter { it.tmdbId != tmdbId && it.genreIds.any { g -> g in base.genreIds } }
                        .take(12)
                    val officialSite = obj.optString("officialSite").ifBlank { obj.optString("url") }.ifBlank { null }

                    val rich = RichMediaDetail(
                        item = base,
                        tagline = obj.optString("status").takeIf { it.isNotBlank() }?.let { "Status: $it" }.orEmpty(),
                        runtimeMinutes = obj.optInt("averageRuntime", obj.optInt("runtime", 0)),
                        numberOfSeasons = seasons.size,
                        genres = genres,
                        spokenLanguages = listOf(TmdbLanguages.displayEnglish(base.originalLanguage)),
                        isTamilAvailable = base.originalLanguage == "ta",
                        isEnglishAvailable = base.originalLanguage == "en",
                        directorOrCreator = networkName.orEmpty(),
                        cast = cast,
                        providersStream = listOfNotNull(networkName?.let { OttProvider(it, null) }),
                        providersLink = officialSite,
                        similar = similar,
                        seasons = seasons
                    )
                    detailCache[key] = rich
                    rich
                } else {
                    val cached = detailCache[key]
                    val pool = getWarmMoviePool(false)
                    val baseDetail = if (cached != null) {
                        val similar = pool
                            .filter { it.tmdbId != tmdbId && (it.genreIds.any { g -> g in cached.item.genreIds } || it.originalLanguage == cached.item.originalLanguage) }
                            .take(12)
                        cached.copy(similar = similar)
                    } else {
                        val matched = pool.firstOrNull { it.tmdbId == tmdbId } ?: error("Details unavailable")
                        detailCache[matched.key] ?: RichMediaDetail(item = matched)
                    }
                    // If overview or title came from a foreign storefront (e.g. Taiwan ZH), replace with clean English info!
                    if (containsForeignScript(baseDetail.item.overview) || baseDetail.item.overview.isBlank()) {
                        val wikiMatch = searchWikipediaMovies(baseDetail.item.title).firstOrNull {
                            !containsForeignScript(it.overview) && it.overview.isNotBlank()
                        }
                        if (wikiMatch != null) {
                            val fixedLang = if (baseDetail.item.originalLanguage in setOf("zh", "ja", "ko", "th", "fr", "es", "de", "it", "tr") &&
                                !containsForeignScript(baseDetail.item.title)
                            ) {
                                "en"
                            } else {
                                baseDetail.item.originalLanguage
                            }
                            baseDetail.copy(
                                item = baseDetail.item.copy(
                                    overview = wikiMatch.overview,
                                    originalLanguage = fixedLang
                                ),
                                isEnglishAvailable = true
                            )
                        } else {
                            baseDetail.copy(
                                item = baseDetail.item.copy(
                                    originalLanguage = if (containsForeignScript(baseDetail.item.overview) && !containsForeignScript(baseDetail.item.title)) "en" else baseDetail.item.originalLanguage
                                )
                            )
                        }
                    } else {
                        baseDetail
                    }
                }
            }
        }

    suspend fun fetchSeasonEpisodes(tvId: Int, seasonNumber: Int): Result<List<TmdbEpisodeDto>> =
        withContext(Dispatchers.IO) {
            runCatching {
                episodesCache["$tvId-$seasonNumber"]?.let { return@runCatching it }
                val json = httpGet("https://api.tvmaze.com/shows/$tvId/episodes")
                val arr = JSONArray(json)
                val list = mutableListOf<TmdbEpisodeDto>()
                for (i in 0 until arr.length()) {
                    val e = arr.optJSONObject(i) ?: continue
                    if (e.optInt("season", 1) != seasonNumber) continue
                    val eNum = e.optInt("number", i + 1)
                    list.add(
                        TmdbEpisodeDto(
                            episodeNumber = eNum,
                            name = e.optString("name").ifBlank { "Episode $eNum" },
                            overview = e.optString("summary").replace(Regex("<[^>]*>"), "").trim(),
                            airDate = e.optString("airdate").ifBlank { null },
                            runtime = e.optInt("runtime", 0).takeIf { it > 0 }
                        )
                    )
                }
                episodesCache["$tvId-$seasonNumber"] = list
                list
            }
        }

    suspend fun fetchOttHub(
        platform: OttPlatformSpec,
        filterAdult: Boolean = false
    ): Result<OttHubData> = withContext(Dispatchers.IO) {
        runCatching {
            val (genreMain, genreAlt, tvQuery, useRegional) = when (platform.id) {
                "netflix" -> listOf(4416, 4406, "stranger", false)
                "jiohotstar" -> listOf(4401, 4410, "marvel", false)
                "prime" -> listOf(4413, 4401, "boys", false)
                "apple" -> listOf(4413, 4406, "ted", false)
                "sonyliv" -> listOf(4431, 4416, "crime", true)
                "zee5" -> listOf(4431, 4404, "india", true)
                "sunnxt" -> listOf(4432, 4401, "tamil", true)
                else -> listOf(4432, 4412, "drama", true)
            }
            coroutineScope {
                val topDef = async { fetchRssFeed("in", genreMain as Int, 20, if (useRegional as Boolean) "ta" else "en", filterAdult) }
                val popDef = async { fetchRssFeed("us", genreAlt as Int, 20, "en", filterAdult) }
                val tvDef = async { searchTvShows(tvQuery as String, filterAdult).ifEmpty { fetchTvPool().take(14) } }
                val taDef = async { fetchRssFeed("in", 4432, 24, "ta", filterAdult) }
                val hrDef = async { fetchRssFeed("in", 4408, 20, "en", filterAdult) }

                OttHubData(
                    platform = platform,
                    top10Movies = topDef.await().take(10).mapIndexed { idx, it -> it.copy(badgeText = "#${idx + 1}") },
                    popularMovies = popDef.await(),
                    popularSeries = tvDef.await().take(16),
                    tamilPicks = taDef.await(),
                    horrorThrillers = hrDef.await()
                )
            }
        }
    }

    suspend fun fetchCategoryRecommendations(
        savedItems: List<MediaItem>,
        excludeKeys: Set<String>,
        filterAdult: Boolean = true
    ): Result<List<CategoryRecommendationShelf>> = withContext(Dispatchers.IO) {
        if (savedItems.isEmpty()) return@withContext Result.success(emptyList())
        runCatching {
            val pool = getWarmMoviePool(filterAdult)
            val counts = mutableMapOf<Int, Int>()
            savedItems.forEach { item ->
                item.genreIds.forEach { gid -> counts[gid] = (counts[gid] ?: 0) + 1 }
            }
            val topGenres = counts.entries.sortedByDescending { it.value }.take(3).map { it.key }
            if (topGenres.isEmpty()) return@runCatching emptyList()

            topGenres.mapNotNull { gid ->
                val name = TmdbGenres.movieFilterOptions.firstOrNull { it.second == gid.toString() }?.first
                    ?: return@mapNotNull null
                val items = pool.filter { gid in it.genreIds && it.key !in excludeKeys }.take(14)
                if (items.isEmpty()) null else CategoryRecommendationShelf(
                    id = "free_rec_$gid",
                    title = "More $name Picks",
                    categoryLabel = name,
                    mediaType = TmdbMediaType.MOVIE,
                    items = items
                )
            }
        }
    }

    private fun mapGenreToIds(genreName: String, titleAndDesc: String): List<Int> {
        val g = genreName.lowercase()
        val t = titleAndDesc.lowercase()
        val ids = mutableListOf<Int>()
        if (g.contains("action") || g.contains("adventure") || t.contains("battle") || t.contains("mission")) ids.add(28)
        if (g.contains("adventure") || t.contains("epic") || t.contains("odyssey")) ids.add(12)
        if (g.contains("sci-fi") || g.contains("science") || t.contains("space") || t.contains("dune")) ids.add(878)
        if (g.contains("fantasy") || t.contains("harry potter") || t.contains("magic") || t.contains("wizard") || t.contains("mythic")) ids.add(14)
        if (g.contains("horror") || t.contains("conjuring") || t.contains("ghost") || t.contains("haunted") || t.contains("demon")) ids.add(27)
        if (g.contains("thriller") || t.contains("suspense") || t.contains("killer")) ids.add(53)
        if (g.contains("mystery") || t.contains("detective") || t.contains("secret")) ids.add(9648)
        if (g.contains("crime") || t.contains("gangster") || t.contains("heist")) ids.add(80)
        if (g.contains("romance") || g.contains("love") || t.contains("romantic")) ids.add(10749)
        if (g.contains("comedy") || t.contains("hilarious")) ids.add(35)
        if (g.contains("family") || g.contains("kids")) ids.add(10751)
        if (g.contains("animation") || g.contains("anime")) ids.add(16)
        if (g.contains("drama")) ids.add(18)
        if (g.contains("documentary")) ids.add(99)
        if (g.contains("music") || g.contains("concert")) ids.add(10402)
        if (g.contains("war") || g.contains("history")) ids.add(10752)
        if (g.contains("western")) ids.add(37)
        return ids.distinct()
    }

    private fun languageNameToIso(name: String): String = when (name.lowercase().trim()) {
        "tamil" -> "ta"
        "hindi" -> "hi"
        "malayalam" -> "ml"
        "telugu" -> "te"
        "kannada" -> "kn"
        "korean" -> "ko"
        "japanese" -> "ja"
        "spanish" -> "es"
        "french" -> "fr"
        "german" -> "de"
        "turkish" -> "tr"
        "chinese" -> "zh"
        "thai" -> "th"
        "italian" -> "it"
        else -> "en"
    }

    private fun inferLanguage(title: String, desc: String, genreName: String, hint: String): String {
        val text = "$title $desc $genreName".lowercase()
        return when {
            text.contains("tamil") || text.contains("kollywood") -> "ta"
            text.contains("telugu") || text.contains("tollywood") -> "te"
            text.contains("malayalam") || text.contains("mollywood") -> "ml"
            text.contains("kannada") || text.contains("sandalwood") -> "kn"
            text.contains("marathi") -> "mr"
            text.contains("punjabi") -> "pa"
            text.contains("bengali") -> "bn"
            text.contains("bollywood") || text.contains("hindi") -> "hi"
            hint != "en" && hint.isNotBlank() -> hint
            else -> "en"
        }
    }
}
