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
    private val wikiSuggestionCache = ConcurrentHashMap<String, String>()
    private val tvPoolLock = Mutex()
    @Volatile
    private var tvShowsPool: List<MediaItem>? = null

    fun getCachedDirectTrailer(key: String): String? = detailCache[key]?.trailerDirectUrl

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

        // Upgrade small RSS thumbnail path (e.g. /115x170bb.png) to crisp vertical 2:3 movie poster.
        // Never duplicate the portrait poster into backdropPath!
        val posterHi = upgradeAppleArtwork(largestImg, "600x900bb.jpg")
        val backdropHi: String? = null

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
        // Prefer English / Latin-script details over foreign storefront translations (e.g., ZH from Taiwan, TH from Thailand)
        val existingDetail = detailCache[item.key]
        val incomingHasForeignScript = containsForeignScript(summary) || containsForeignScript(title)
        val existingHasForeignScript = existingDetail?.let {
            containsForeignScript(it.item.overview) || containsForeignScript(it.item.title)
        } ?: true
        val incomingIsEn = detectedLang == "en"
        val existingIsEn = existingDetail?.item?.originalLanguage == "en"
        if (existingDetail == null ||
            (!incomingHasForeignScript && existingHasForeignScript) ||
            (incomingIsEn && !existingIsEn && !incomingHasForeignScript)
        ) {
            detailCache[item.key] = newDetail
        } else if (incomingIsEn && !existingIsEn) {
            detailCache[item.key] = existingDetail.copy(
                item = existingDetail.item.copy(originalLanguage = "en"),
                isEnglishAvailable = true
            )
        }
        return if (detailCache[item.key]?.item?.originalLanguage == "en" && item.originalLanguage != "en") {
            item.copy(originalLanguage = "en")
        } else {
            item
        }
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

    private fun isExplicitAdultContent(title: String, summary: String): Boolean {
        val text = "$title $summary".lowercase()
        return listOf(
            "pornograph", "xxx", "sex film", "hardcore", "nude woman", "nudity in",
            "erotic film", "stag film", "blue film", "stripper", "adult video"
        ).any { text.contains(it) }
    }

    private fun isLikelyMature(genreName: String, title: String, summary: String): Boolean {
        val text = "$genreName $title $summary".lowercase()
        return text.contains("serial killer") ||
            text.contains("explicit") ||
            text.contains("nc-17") ||
            text.contains("r-rated") ||
            text.contains("rated r") ||
            text.contains("gangs of wasseypur") ||
            isExplicitAdultContent(title, summary)
    }

    private suspend fun getWarmMoviePool(filterAdult: Boolean = false): List<MediaItem> {
        val englishKeys = setOf(
            "in_all_100", "in_4401_50", "in_4402_50", "in_4404_50", "in_4406_50",
            "in_4408_40", "in_4410_50", "in_4412_50", "in_4413_50", "in_4416_50",
            "in_4432_100", "in_4431_60", "us_all_100", "us_4401_50", "us_4404_50",
            "us_4413_50", "us_4416_50"
        )
        val cached = englishKeys.flatMap { feedCache[it].orEmpty() }.distinctBy { it.tmdbId }
        if (cached.size >= 180) {
            return if (filterAdult) cached.filterNot { it.adult } else cached
        }
        coroutineScope {
            listOf(
                async { fetchRssFeed("in", null, 100, "en", false) },
                async { fetchRssFeed("in", 4401, 50, "en", false) },
                async { fetchRssFeed("in", 4402, 50, "ja", false) },
                async { fetchRssFeed("in", 4404, 50, "en", false) },
                async { fetchRssFeed("in", 4406, 50, "en", false) },
                async { fetchRssFeed("in", 4408, 40, "en", false) },
                async { fetchRssFeed("in", 4410, 50, "en", false) },
                async { fetchRssFeed("in", 4412, 50, "en", false) },
                async { fetchRssFeed("in", 4413, 50, "en", false) },
                async { fetchRssFeed("in", 4416, 50, "en", false) },
                async { fetchRssFeed("in", 4432, 100, "ta", false) },
                async { fetchRssFeed("in", 4431, 60, "hi", false) },
                async { fetchRssFeed("us", null, 100, "en", false) },
                async { fetchRssFeed("us", 4401, 50, "en", false) },
                async { fetchRssFeed("us", 4404, 50, "en", false) },
                async { fetchRssFeed("us", 4413, 50, "en", false) },
                async { fetchRssFeed("us", 4416, 50, "en", false) }
            ).awaitAll()
        }
        val all = englishKeys.flatMap { feedCache[it].orEmpty() }.distinctBy { it.tmdbId }
            .map { m -> detailCache[m.key]?.item ?: m }
        return if (filterAdult) all.filterNot { it.adult } else all
    }

    // -------------------- WIKIPEDIA PAGED FILM SEARCH (50+ per page!) --------------------

    private fun searchWikipediaMovies(query: String, limit: Int = 50, offset: Int = 0): Pair<List<MediaItem>, Boolean> {
        val q = query.trim()
        if (q.length < 2) return emptyList<MediaItem>() to false
        val cacheKey = "${q.lowercase()}_${limit}_$offset"
        wikiSearchCache[cacheKey]?.let { return it to (it.size >= 15) }

        val searchTerm = if (q.contains("film", true) || q.contains("movie", true) || q.contains("series", true)) q else "$q film"
        val url = "https://en.wikipedia.org/w/api.php?action=query&generator=search" +
            "&gsrsearch=${encode(searchTerm)}&gsrlimit=${limit.coerceIn(1, 50)}&gsroffset=$offset" +
            "&prop=pageimages|extracts&piprop=thumbnail|original&pithumbsize=600&exintro=1&explaintext=1&exchars=320&format=json"
        val jsonStr = runCatching { httpGet(url) }.getOrNull() ?: return emptyList<MediaItem>() to false
        val root = runCatching { JSONObject(jsonStr) }.getOrNull() ?: return emptyList<MediaItem>() to false
        val hasMore = root.has("continue")
        val pagesObj = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList<MediaItem>() to false

        val results = mutableListOf<MediaItem>()
        val keys = pagesObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val p = pagesObj.optJSONObject(k) ?: continue
            val pageId = p.optInt("pageid", 0)
            if (pageId == 0) continue
            val rawTitle = p.optString("title").trim()
            val extract = p.optString("extract").trim()
            val rawLower = rawTitle.lowercase()
            val isEssayArticle = listOf(
                "nudity in ", "imagery of ", "list of ", "depiction of ",
                "history of ", "cinema of ", "censorship", "films of ",
                "category:", "portrayal of ", "sexuality in ", "outline of ",
                "pornographic film", "erotic film", "adult film", "pornography"
            ).any { rawLower.contains(it) } || rawLower.endsWith(" films")
            if (isEssayArticle) continue
            val looksLikeFilm = rawTitle.contains("film", true) ||
                rawTitle.contains("movie", true) ||
                extract.contains(" film", true) ||
                extract.contains("directed by", true) ||
                extract.contains("television series", true) ||
                extract.contains("anime", true)
            if (!looksLikeFilm) continue

            val cleanTitle = rawTitle.replace(Regex("""\s*\([^)]*(film|movie|series|TV)[^)]*\)\s*""", RegexOption.IGNORE_CASE), "").trim()
            val yearMatch = Regex("""\b(19|20)\d{2}\b""").find("$rawTitle $extract")?.value.orEmpty()
            val thumb = p.optJSONObject("thumbnail")?.optString("source")?.ifBlank { null }
                ?: p.optJSONObject("original")?.optString("source")?.ifBlank { null }
            val lang = inferLanguage(rawTitle, extract, "", "en")
            val genreIds = mapGenreToIds("", "$rawTitle $extract")
            val id = 900_000_000 + (abs(pageId) % 90_000_000)
            if (isExplicitAdultContent(rawTitle, extract)) continue
            val isAdult = isLikelyMature("", rawTitle, extract)

            val item = MediaItem(
                tmdbId = id,
                mediaType = TmdbMediaType.MOVIE,
                title = cleanTitle.ifBlank { rawTitle },
                originalTitle = rawTitle,
                overview = extract,
                posterPath = thumb,
                backdropPath = null, // Never duplicate the portrait poster as the wide top hero image!
                releaseDate = if (yearMatch.isNotBlank()) "$yearMatch-01-01" else "",
                rating = 0.0,
                originalLanguage = lang,
                genreIds = genreIds,
                adult = isAdult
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
        val postered = results.filter { !it.posterPath.isNullOrBlank() }
        val ordered = if (postered.isNotEmpty()) postered else results
        if (ordered.isNotEmpty()) wikiSearchCache[cacheKey] = ordered
        return ordered to hasMore
    }

    private fun searchWikipediaMoviesList(query: String): List<MediaItem> = searchWikipediaMovies(query, 20, 0).first

    fun suggestWikipediaSpelling(query: String): String? {
        val clean = query.trim()
        if (clean.length < 3) return null
        val cacheKey = clean.lowercase()
        wikiSuggestionCache[cacheKey]?.let { return it.ifBlank { null } }
        val url = "https://en.wikipedia.org/w/api.php?action=query&list=search" +
            "&srsearch=${encode("$clean film")}&srinfo=suggestion&srlimit=1&format=json"
        val suggestion = runCatching {
            val jsonStr = httpGet(url)
            val raw = JSONObject(jsonStr)
                .optJSONObject("query")
                ?.optJSONObject("searchinfo")
                ?.optString("suggestion")
                ?.trim()
                .orEmpty()
            raw.replace(Regex("\\s+film$", RegexOption.IGNORE_CASE), "").trim()
        }.getOrNull().orEmpty()
        wikiSuggestionCache[cacheKey] = suggestion
        return suggestion.ifBlank { null }
    }

    private fun isDvdLikeQuery(raw: String): Boolean {
        val norm = raw.lowercase().replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()
        if (norm.isBlank()) return false
        val tokens = norm.split(" ")
        val dvdTokens = setOf("dvd", "dvds", "dvdes", "dvde", "bluray")
        return tokens.any { it in dvdTokens } ||
            norm.contains("blu ray") ||
            norm.contains("home video")
    }

    private fun buildDvdOrTitleVariants(raw: String): List<String> {
        val norm = raw.lowercase().replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()
        val tokens = norm.split(" ").filter { it.isNotBlank() }
        val out = linkedSetOf<String>()
        if (tokens.any { it in setOf("dvdes", "dvde", "dvds", "dvd") }) {
            out.add("DVD")
        }
        if (tokens.any { it in setOf("dvdes", "dvde", "dvds", "dudes") }) {
            out.add("Dude")
            out.add("Devdas")
            out.add("Dudes")
        }
        val stripped = norm.replace(Regex("\\b(movies?|films?|series|shows?)\\b"), "").replace(Regex("\\s+"), " ").trim()
        if (stripped.length >= 2 && stripped != norm && !isDvdLikeQuery(stripped)) {
            out.add(stripped)
        }
        return out.toList()
    }

    private fun editDistance(a: String, b: String): Int {
        val s = a.lowercase()
        val t = b.lowercase()
        if (s == t) return 0
        if (s.isEmpty()) return t.length
        if (t.isEmpty()) return s.length
        val prev = IntArray(t.length + 1) { it }
        val curr = IntArray(t.length + 1)
        for (i in 1..s.length) {
            curr[0] = i
            for (j in 1..t.length) {
                val cost = if (s[i - 1] == t[j - 1]) 0 else 1
                curr[j] = minOf(curr[j - 1] + 1, prev[j] + 1, prev[j - 1] + cost)
            }
            System.arraycopy(curr, 0, prev, 0, curr.size)
        }
        return prev[t.length]
    }

    // -------------------- JIKAN v4 ANIME API (Free, No API Key!) --------------------

    private val animeSearchCache = ConcurrentHashMap<String, List<MediaItem>>()

    private fun searchAnimeJikan(query: String, page: Int = 1, sfwOnly: Boolean = true): List<MediaItem> {
        val q = query.trim()
        val cacheKey = "${q.lowercase()}_${page}_$sfwOnly"
        animeSearchCache[cacheKey]?.let { return it }
        val url = if (q.isNotBlank()) {
            "https://api.jikan.moe/v4/anime?q=${encode(q)}&limit=25&page=$page&sfw=$sfwOnly"
        } else {
            "https://api.jikan.moe/v4/top/anime?limit=25&page=$page&sfw=$sfwOnly"
        }
        val jsonStr = runCatching { httpGet(url) }.getOrNull() ?: return emptyList()
        val arr = runCatching { JSONObject(jsonStr).optJSONArray("data") }.getOrNull() ?: return emptyList()
        val list = mutableListOf<MediaItem>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val malId = obj.optInt("mal_id", 0)
            if (malId == 0) continue
            val title = obj.optString("title_english").ifBlank { obj.optString("title") }.trim()
            if (title.isBlank()) continue
            val synopsis = obj.optString("synopsis").trim()
            val images = obj.optJSONObject("images")?.optJSONObject("jpg")
            val poster = images?.optString("large_image_url")?.ifBlank { images.optString("image_url") }?.ifBlank { null }
            val score = if (obj.isNull("score")) 0.0 else obj.optDouble("score", 0.0)
            val year = obj.optInt("year", 0).takeIf { it > 0 }?.toString()
                ?: obj.optJSONObject("aired")?.optString("from")?.take(4).orEmpty()
            val typeStr = obj.optString("type").lowercase()
            val mediaType = if (typeStr == "movie") TmdbMediaType.MOVIE else TmdbMediaType.TV
            val genreNames = buildList {
                val gArr = obj.optJSONArray("genres")
                if (gArr != null) {
                    for (g in 0 until gArr.length()) {
                        gArr.optJSONObject(g)?.optString("name")?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                }
            }
            val genreIds = (listOf(16) + genreNames.flatMap { mapGenreToIds(it, title) }).distinct()
            val id = 800_000_000 + (malId % 90_000_000)
            val item = MediaItem(
                tmdbId = id,
                mediaType = mediaType,
                title = title,
                originalTitle = obj.optString("title").ifBlank { title },
                overview = synopsis,
                posterPath = poster,
                backdropPath = null,
                releaseDate = if (year.isNotBlank()) "$year-01-01" else "",
                rating = score,
                originalLanguage = "ja",
                genreIds = genreIds,
                badgeText = "ANIME"
            )
            detailCache.putIfAbsent(
                item.key,
                RichMediaDetail(
                    item = item,
                    tagline = "Anime • ${obj.optString("status").ifBlank { year }}",
                    genres = (listOf("Anime") + genreNames).distinct(),
                    spokenLanguages = listOf("Japanese", "English"),
                    isEnglishAvailable = true,
                    providersStream = listOf(OttProvider("Crunchyroll", null)),
                    providersLink = obj.optString("url").ifBlank { null }
                )
            )
            list.add(item)
        }
        if (list.isNotEmpty()) animeSearchCache[cacheKey] = list
        return list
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
        val backdrop: String? = null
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
            if (spec.id in setOf(
                    "top_anime_series", "top_anime_movies", "cartoons_classic_kids",
                    "animated_blockbusters", "anime_action_shonen", "cartoons_superhero",
                    "anime_fantasy_isekai", "cartoons_family_kids"
                )
            ) {
                val list = fetchAnimeAndCartoonCategory(spec, filterAdult)
                val pageSize = 24
                val from = ((page - 1) * pageSize).coerceAtLeast(0)
                val slice = if (from < list.size) list.drop(from).take(pageSize) else emptyList()
                return@runCatching applyBadges(slice, spec, page)
            }
            if (effectiveType == TmdbMediaType.TV) {
                val pool = fetchTvPool()
                val filtered = when (spec.id) {
                    "trending_tv", "tv_top_rated" -> pool
                    "tv_crime_mystery" -> pool.filter { 80 in it.genreIds || 9648 in it.genreIds }
                    "tv_scifi_fantasy" -> pool.filter { 878 in it.genreIds || 14 in it.genreIds }
                    "tv_action_adventure" -> pool.filter { 28 in it.genreIds || 12 in it.genreIds }
                    "tv_drama" -> pool.filter { 18 in it.genreIds }
                    "tv_comedy" -> pool.filter { 35 in it.genreIds }
                    "tv_animation_anime" -> (searchAnimeJikan("", 1, filterAdult).filter { it.mediaType == TmdbMediaType.TV } + pool.filter { 16 in it.genreIds }).distinctBy { it.title.lowercase() }
                    "tv_cartoons" -> (searchTvShows("cartoon", filterAdult) + searchTvShows("tom and jerry", filterAdult) + searchTvShows("ben 10", filterAdult) + pool.filter { 16 in it.genreIds }).distinctBy { it.title.lowercase() }
                    "tv_anime_series" -> searchAnimeJikan("", 1, filterAdult).filter { it.mediaType == TmdbMediaType.TV }.ifEmpty { searchTvShows("anime", filterAdult) }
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

    private suspend fun fetchAnimeAndCartoonCategory(spec: HomeCategorySpec, filterAdult: Boolean): List<MediaItem> {
        val raw = when (spec.id) {
            "top_anime_series" -> searchAnimeJikan("", 1, filterAdult).filter { it.mediaType == TmdbMediaType.TV } +
                searchAnimeJikan("", 2, filterAdult).filter { it.mediaType == TmdbMediaType.TV }
            "top_anime_movies" -> searchAnimeJikan("movie", 1, filterAdult).filter { it.mediaType == TmdbMediaType.MOVIE } +
                searchAnimeJikan("studio ghibli", 1, filterAdult) +
                fetchRssFeed("us", 4402, 40, "ja", filterAdult)
            "cartoons_classic_kids" -> searchTvShows("tom and jerry", filterAdult) +
                searchTvShows("spongebob", filterAdult) +
                searchTvShows("ben 10", filterAdult) +
                searchTvShows("avatar", filterAdult) +
                searchTvShows("gravity falls", filterAdult) +
                searchTvShows("scooby", filterAdult) +
                searchTvShows("pokemon", filterAdult)
            "animated_blockbusters" -> fetchRssFeed("in", 4410, 50, "en", filterAdult) +
                fetchRssFeed("us", 4410, 50, "en", filterAdult) +
                searchWikipediaMoviesList("Pixar Disney DreamWorks animated film").filter { it.posterPath != null }
            "anime_action_shonen" -> searchAnimeJikan("attack on titan", 1, filterAdult).take(5) +
                searchAnimeJikan("demon slayer", 1, filterAdult).take(5) +
                searchAnimeJikan("jujutsu kaisen", 1, filterAdult).take(5) +
                searchAnimeJikan("naruto", 1, filterAdult).take(5) +
                searchAnimeJikan("solo leveling", 1, filterAdult).take(5)
            "cartoons_superhero" -> searchTvShows("batman", filterAdult).filter { 16 in it.genreIds || it.title.contains("animated", true) || it.title.contains("beyond", true) } +
                searchTvShows("spider-man", filterAdult) +
                searchTvShows("teen titans", filterAdult) +
                searchTvShows("invincible", filterAdult) +
                searchTvShows("x-men", filterAdult)
            "anime_fantasy_isekai" -> searchAnimeJikan("frieren", 1, filterAdult).take(5) +
                searchAnimeJikan("fullmetal alchemist", 1, filterAdult).take(5) +
                searchAnimeJikan("spirited away", 1, filterAdult).take(5) +
                searchAnimeJikan("black clover", 1, filterAdult).take(5)
            else -> fetchRssFeed("us", 4410, 50, "en", filterAdult) +
                fetchRssFeed("in", 4410, 40, "en", filterAdult)
        }
        return raw.distinctBy { it.title.lowercase().trim() }.filter { !it.posterPath.isNullOrBlank() }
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
                val wikiTamil = searchWikipediaMoviesList("2024 Tamil film").filter { it.posterPath != null }
                (tamilMatches + wikiTamil + regional.take(15)).distinctBy { it.title.lowercase() }
            }
            "pref_movie_en" -> fetchRssFeed("us", null, 80, "en", filterAdult)
            "top_rated_movies" -> fetchRssFeed("us", 4406, 50, "en", filterAdult)
                .ifEmpty { fetchRssFeed("in", 4406, 50, "en", filterAdult) }
            "dvd_releases" -> {
                val dvdItunes = searchItunesMovies("DVD", filterAdult)
                val dvdWiki = searchWikipediaMoviesList("DVD release home video film").filter { !it.posterPath.isNullOrBlank() }
                val usHome = fetchRssFeed("us", null, 60, "en", filterAdult)
                val taHome = fetchRssFeed("in", 4432, 40, "ta", filterAdult)
                (dvdItunes + dvdWiki + usHome.drop(8) + taHome.take(12))
                    .distinctBy { it.title.lowercase().trim() }
            }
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
            "animation_anime", "anime_movies_spotlight" -> {
                val jikan = searchAnimeJikan("", 1, filterAdult).filter { it.posterPath != null }
                val rss = fetchRssFeed("in", 4402, 50, "ja", filterAdult)
                    .ifEmpty { fetchRssFeed("us", 4402, 50, "ja", filterAdult) }
                (jikan + rss).distinctBy { it.title.lowercase() }
            }
            "cartoons_kids_movies" -> {
                val family = fetchRssFeed("us", 4410, 50, "en", filterAdult) +
                    fetchRssFeed("in", 4410, 40, "en", filterAdult)
                val wiki = searchWikipediaMoviesList("animated cartoon family film").filter { it.posterPath != null }
                (family + wiki).distinctBy { it.title.lowercase() }
            }
            "superhero_comics" -> searchWikipediaMoviesList("superhero film").filter { it.posterPath != null } +
                fetchRssFeed("in", 4401, 50, "en", filterAdult).filter {
                    val t = "${it.title} ${it.overview}".lowercase()
                    t.contains("marvel") || t.contains("batman") || t.contains("spider") || t.contains("avenger") || t.contains("superman") || t.contains("dc") || t.contains("deadpool") || t.contains("hero")
                }
            "heist_gangster" -> searchWikipediaMoviesList("heist gangster film").filter { it.posterPath != null }
                .ifEmpty { fetchRssFeed("us", 4416, 50, "en", filterAdult) }
            "sports_biopic" -> searchWikipediaMoviesList("biographical sports drama film").filter { it.posterPath != null }
                .ifEmpty { fetchRssFeed("in", 4406, 50, "en", filterAdult) }
            "survival_disaster" -> searchWikipediaMoviesList("survival thriller film").filter { it.posterPath != null }
                .ifEmpty { fetchRssFeed("in", 4416, 50, "en", filterAdult) }
            "cyberpunk_future" -> searchWikipediaMoviesList("dystopian sci-fi film").filter { it.posterPath != null }
                .ifEmpty { fetchRssFeed("us", 4413, 50, "en", filterAdult) }
            "classic_gold" -> searchWikipediaMoviesList("classic Hollywood film 1990s").filter { it.posterPath != null }
                .ifEmpty { fetchRssFeed("us", 4406, 50, "en", filterAdult) }
            "free_public_domain" -> searchWikipediaMoviesList("public domain film").filter { it.posterPath != null }
                .ifEmpty { fetchRssFeed("us", 4418, 40, "en", filterAdult) }
            "family_friendly" -> fetchRssFeed("in", 4410, 50, "en", filterAdult)
            "adventure_epics" -> fetchRssFeed("us", 4401, 60, "en", filterAdult)
            "malayalam_cinema", "pref_movie_ml" -> {
                val regional = fetchRssFeed("in", 4432, 100, "ml", filterAdult)
                val matches = regional.filter { "${it.title} ${it.overview}".lowercase().let { t -> t.contains("malayalam") || t.contains("kerala") || t.contains("kumbalangi") || t.contains("kochi") } }
                val wiki = searchWikipediaMoviesList("2024 Malayalam film").filter { it.posterPath != null }
                (matches + wiki + regional.drop(10).take(12)).distinctBy { it.title.lowercase() }
            }
            "telugu_cinema", "pref_movie_te" -> {
                val regional = fetchRssFeed("in", 4432, 100, "te", filterAdult)
                val wiki = searchWikipediaMoviesList("2024 Telugu film").filter { it.posterPath != null }
                (wiki + regional.drop(20).take(14)).distinctBy { it.title.lowercase() }
            }
            "hindi_cinema", "pref_movie_hi" -> fetchRssFeed("in", 4431, 60, "hi", filterAdult)
            "kannada_cinema", "pref_movie_kn" -> {
                val wiki = searchWikipediaMoviesList("2024 Kannada film").filter { it.posterPath != null }
                (wiki + fetchRssFeed("in", 4432, 100, "kn", filterAdult).drop(30).take(12)).distinctBy { it.title.lowercase() }
            }
            "bengali_cinema", "pref_movie_bn" -> {
                val wiki = searchWikipediaMoviesList("Bengali film").filter { it.posterPath != null }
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
            "mature_dvd_uncut" -> {
                val dvdItunes = searchItunesMovies("uncut DVD", false) + searchItunesMovies("director's cut", false)
                val dvdWiki = searchWikipediaMoviesList("R-rated unrated cult film DVD").filter { !it.posterPath.isNullOrBlank() }
                (dvdItunes + dvdWiki + fetchRssFeed("us", 4416, 50, "en", false)).distinctBy { it.title.lowercase().trim() }
            }
            "mature_cult_classics" -> {
                val wiki = searchWikipediaMoviesList("cult film classics").filter { !it.posterPath.isNullOrBlank() }
                (wiki + fetchRssFeed("us", 4406, 50, "en", false)).filter { it.adult || isLikelyMature("", it.title, it.overview) }
                    .distinctBy { it.title.lowercase().trim() }
            }
            "mature_gritty_action" -> {
                (fetchRssFeed("us", 4401, 50, "en", false).filter { it.adult || isLikelyMature("", it.title, it.overview) } +
                    searchWikipediaMoviesList("action crime thriller film").filter { !it.posterPath.isNullOrBlank() })
                    .distinctBy { it.title.lowercase().trim() }
            }
            "mature_dark_scifi" -> {
                (fetchRssFeed("us", 4413, 50, "en", false).filter { it.adult || isLikelyMature("", it.title, it.overview) } +
                    searchWikipediaMoviesList("cyberpunk neo-noir sci-fi film").filter { !it.posterPath.isNullOrBlank() })
                    .distinctBy { it.title.lowercase().trim() }
            }
            "mature_adult_thriller" -> fetchRssFeed("us", 4416, 50, "en", false)
            "mature_adult_horror" -> fetchRssFeed("us", 4409, 50, "en", false)
                .ifEmpty { fetchRssFeed("in", 4409, 50, "en", false) }
            "mature_adult_romance" -> fetchRssFeed("us", 4412, 50, "en", false)
            "mature_adult_gritty" -> fetchRssFeed("in", 4431, 60, "hi", false)
            "mature_adult_mysteries" -> fetchRssFeed("us", 4406, 50, "en", false).drop(15)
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
                spec.isAdultCategory -> "R-RATED"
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
                val adultCuratedDefs = if (!filterAdult) listOf(
                    Triple(700020, "John Wick Anthology & Universe", listOf("john wick", "ballerina", "continental")),
                    Triple(700021, "Deadpool & Wolverine Saga", listOf("deadpool")),
                    Triple(700022, "Alien & Predator Anthology", listOf("alien", "predator", "prometheus", "covenant", "prey")),
                    Triple(700023, "The Matrix Anthology", listOf("matrix")),
                    Triple(700024, "Mad Max Wasteland Saga", listOf("mad max", "furiosa")),
                    Triple(700025, "The Terminator Saga", listOf("terminator")),
                    Triple(700026, "Saw & Jigsaw Sagas", listOf("saw", "jigsaw", "spiral")),
                    Triple(700027, "Scream Slasher Collection", listOf("scream")),
                    Triple(700028, "Kill Bill & Tarantino Classics", listOf("kill bill", "pulp fiction", "django", "basterds", "reservoir")),
                    Triple(700029, "The Godfather & Mafia Epics", listOf("godfather", "scarface", "goodfellas", "casino")),
                    Triple(700030, "Blade Trilogy (Marvel 18+)", listOf("blade")),
                    Triple(700031, "Gangs of Wasseypur & Crime Sagas", listOf("gangs of wasseypur", "sacred games", "mirzapur", "nayakan")),
                    Triple(700032, "DVD Cult Sagas & Director's Cuts", listOf("dvd", "uncut", "director", "extended"))
                ) else emptyList()
                val curatedDefs = adultCuratedDefs + listOf(
                    Triple(1241, "Harry Potter & Wizarding World", listOf("harry potter", "fantastic beasts")),
                    Triple(86311, "The Avengers & Marvel MCU", listOf("avengers", "spider-man", "iron man", "thor", "marvel", "deadpool", "venom", "captain america", "guardians", "black panther", "doctor strange", "loki")),
                    Triple(263, "DC Universe & Batman", listOf("batman", "dark knight", "superman", "joker", "justice league", "aquaman", "wonder woman", "flash", "shazam")),
                    Triple(119, "Lord of the Rings & Hobbit", listOf("lord of the rings", "hobbit")),
                    Triple(726871, "Dune Saga", listOf("dune")),
                    Triple(8650, "Transformers Universe", listOf("transformers", "bumblebee")),
                    Triple(10, "Star Wars Saga", listOf("star wars", "mandalorian")),
                    Triple(9485, "Fast & Furious", listOf("fast", "furious", "hobbs")),
                    Triple(404609, "John Wick Universe", listOf("john wick", "ballerina")),
                    Triple(87359, "Mission: Impossible", listOf("mission: impossible", "mission impossible")),
                    Triple(328, "Jurassic Park & World", listOf("jurassic")),
                    Triple(87096, "Avatar Saga", listOf("avatar")),
                    Triple(2344, "The Matrix", listOf("matrix")),
                    Triple(295, "Pirates of the Caribbean", listOf("pirates of the caribbean")),
                    Triple(8945, "Mad Max", listOf("mad max", "furiosa")),
                    Triple(645, "James Bond 007", listOf("bond", "007", "skyfall", "spectre", "casino royale")),
                    Triple(748, "X-Men & Wolverine", listOf("x-men", "wolverine", "logan")),
                    Triple(528, "The Terminator", listOf("terminator")),
                    Triple(8091, "Alien & Predator", listOf("alien", "predator")),
                    Triple(84, "Indiana Jones", listOf("indiana jones")),
                    Triple(264, "Back to the Future", listOf("back to the future")),
                    Triple(313086, "The Conjuring Universe", listOf("conjuring", "annabelle", "the nun")),
                    Triple(404610, "Horror Icons (Scream / Saw / Insidious)", listOf("insidious", "scream", "saw", "halloween", "evil dead", "final destination")),
                    Triple(9649, "Pixar & Toy Story", listOf("toy story", "inside out", "cars", "incredibles", "finding")),
                    Triple(2150, "Shrek & Kung Fu Panda", listOf("shrek", "kung fu panda", "puss in boots")),
                    Triple(86066, "Despicable Me & Minions", listOf("despicable", "minions")),
                    Triple(386382, "Disney Animation Favorites", listOf("frozen", "moana", "zootopia", "encanto", "lion king")),
                    Triple(529892, "Baahubali & South Epics", listOf("baahubali", "rrr", "kalki", "salaar", "kgf", "pushpa")),
                    Triple(700001, "LCU — Lokesh Cinematic Universe", listOf("kaithi", "vikram", "leo")),
                    Triple(700002, "YRF Spy Universe & Bollywood Hits", listOf("pathaan", "tiger", "war", "jawan", "dhoom", "singham")),
                    Triple(700003, "Attack on Titan (Anime)", listOf("attack on titan")),
                    Triple(700004, "Demon Slayer & Jujutsu Kaisen", listOf("demon slayer", "jujutsu")),
                    Triple(700005, "Naruto & Dragon Ball", listOf("naruto", "dragon ball", "one piece")),
                    Triple(700006, "Studio Ghibli Classics", listOf("spirited", "totoro", "mononoke", "howl", "ponyo")),
                    Triple(700010, "Tom & Jerry, Scooby-Doo & Looney Tunes", listOf("tom and jerry", "scooby", "looney tunes", "bugs bunny")),
                    Triple(700011, "Pokemon, Ben 10 & Kids Cartoons", listOf("pokemon", "ben 10", "spongebob", "avatar")),
                    Triple(230, "Crime Sagas (Godfather / Scarface)", listOf("godfather", "scarface", "goodfellas")),
                    Triple(1575, "Rocky & Creed", listOf("rocky", "creed")),
                    Triple(131635, "Hunger Games & Maze Runner", listOf("hunger games", "maze runner")),
                    Triple(173710, "Planet of the Apes", listOf("planet of the apes")),
                    Triple(115575, "Star Trek", listOf("star trek")),
                    Triple(495527, "Jumanji & Adventure", listOf("jumanji", "mummy", "national treasure")),
                    Triple(700007, "Tamil Mass & Action Legends", listOf("jailer", "master", "beast", "thunivu", "varisu", "amaran", "goat", "vettaiyan")),
                    Triple(700008, "Malayalam Thrillers & Hits", listOf("drishyam", "manjummel", "aavesham", "premalu", "bramayugam", "lucifer", "empuraan")),
                    Triple(700009, "Christopher Nolan Masterpieces", listOf("inception", "interstellar", "oppenheimer", "tenet", "prestige", "memento", "dunkirk"))
                )
                val built = coroutineScope {
                    curatedDefs.map { (id, name, keywords) ->
                        async {
                            val local = pool.filter { m ->
                                val t = m.title.lowercase()
                                keywords.any { kw -> t.contains(kw) }
                            }
                            val extras = if (local.size < 2) {
                                if (id in 700003..700006) searchAnimeJikan(keywords.first(), 1, filterAdult).take(6)
                                else searchWikipediaMoviesList("${keywords.first()} film").filter { it.posterPath != null }.take(5)
                            } else emptyList()
                            val matches = (local + extras).distinctBy { it.title.lowercase() }
                                .sortedBy { it.releaseDate.ifBlank { "9999" } }
                            if (matches.isEmpty()) null else FranchiseCollectionResult(
                                id = id,
                                name = name,
                                posterPath = matches.firstOrNull()?.posterPath,
                                backdropPath = matches.firstOrNull()?.backdropPath,
                                parts = matches.take(20)
                            )
                        }
                    }.awaitAll().filterNotNull()
                }
                if (built.isNotEmpty()) built else listOf(
                    FranchiseCollectionResult(
                        id = 1001,
                        name = "Action & Epic Blockbusters",
                        posterPath = fetchRssFeed("in", 4401, 20, "en", filterAdult).firstOrNull()?.posterPath,
                        parts = fetchRssFeed("in", 4401, 20, "en", filterAdult)
                    )
                ).filter { it.parts.isNotEmpty() }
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
                val wikiMatches = searchWikipediaMovies(trimmed, 30, 0).first
                val animeMatches = searchAnimeJikan(trimmed, 1, filterAdult).take(10)
                var combined = (localMatches + animeMatches + wikiMatches).distinctBy { it.title.lowercase() }
                    .sortedBy { it.releaseDate.ifBlank { "9999" } }
                if (combined.isEmpty()) {
                    val altQueries = buildDvdOrTitleVariants(trimmed) + listOfNotNull(suggestWikipediaSpelling(trimmed))
                    val extra = altQueries.distinct().take(3).flatMap { altQ ->
                        searchItunesMovies(altQ, filterAdult) + searchWikipediaMovies(altQ, 15, 0).first
                    }
                    combined = extra.distinctBy { it.title.lowercase() }
                        .sortedBy { it.releaseDate.ifBlank { "9999" } }
                }
                if (combined.isEmpty()) emptyList() else listOf(
                    FranchiseCollectionResult(
                        id = abs(trimmed.lowercase().hashCode()).coerceAtLeast(1),
                        name = if (isDvdLikeQuery(trimmed)) "DVD & Home Video Movies" else "$trimmed Collection",
                        posterPath = combined.firstOrNull()?.posterPath,
                        backdropPath = combined.firstOrNull()?.backdropPath,
                        parts = combined.take(30)
                    )
                )
            }
        }

    suspend fun searchPaged(
        query: String,
        mediaTypeFilter: TmdbMediaType?,
        languageIso: String,
        genreId: String,
        ageRating: String = "All",
        releaseEra: String = "All",
        sortBy: String = "relevance",
        specialStatus: String = "All",
        animeOnly: Boolean = false,
        cartoonOnly: Boolean = false,
        filterAdult: Boolean = true,
        page: Int = 1
    ): Result<Pair<List<MediaItem>, Boolean>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = query.trim()
            val genreNum = genreId.toIntOrNull()
            val isMature = ageRating.contains("18+") || ageRating.equals("Adult", true) || ageRating.contains("R-Rated", true)
            val effectiveFilterAdult = filterAdult && !isMature
            val wikiOffset = ((page - 1) * 50).coerceAtLeast(0)

            val langWord = if (languageIso.isNotBlank()) " ${TmdbLanguages.displayEnglish(languageIso)}" else ""
            val genreWord = if (genreId.isNotBlank()) {
                " ${TmdbGenres.movieFilterOptions.firstOrNull { it.second == genreId }?.first.orEmpty()}"
            } else ""
            val specialWord = when {
                specialStatus.equals("Banned & Censored", true) -> " banned controversial"
                specialStatus.equals("DVD Releases", true) -> " DVD release home video"
                specialStatus.equals("Award Winners", true) -> " academy award winner"
                specialStatus.equals("Free to Watch", true) -> " public domain full movie"
                cartoonOnly -> " animated cartoon"
                isMature -> " R-rated thriller"
                else -> ""
            }
            val dvdQueryMode = isDvdLikeQuery(q) || specialStatus.equals("DVD Releases", true)
            val effectiveQuery = if (isDvdLikeQuery(q)) {
                "DVD release home video$langWord$genreWord".trim()
            } else {
                "$q$langWord$genreWord$specialWord".trim().ifBlank { "popular" }
            }

            coroutineScope {
                val poolDeferred = if (page == 1 && !animeOnly) {
                    async {
                        val allPool = getWarmMoviePool(effectiveFilterAdult)
                        if (isDvdLikeQuery(q) || (specialStatus.equals("DVD Releases", true) && q.isBlank())) {
                            allPool.filter { item ->
                                val matchLang = languageIso.isBlank() || item.originalLanguage.equals(languageIso, true)
                                val matchGenre = genreNum == null || genreNum in item.genreIds
                                val matchCartoon = !cartoonOnly || (16 in item.genreIds || 10751 in item.genreIds)
                                matchLang && matchGenre && matchCartoon
                            }.take(30)
                        } else {
                            allPool.filter { item ->
                                val matchQ = q.isBlank() ||
                                    item.title.contains(q, true) ||
                                    item.overview.contains(q, true) ||
                                    item.genreIds.any { gid ->
                                        TmdbGenres.movieFilterOptions.firstOrNull { it.second == gid.toString() }
                                            ?.first?.contains(q, true) == true
                                    }
                                val matchLang = languageIso.isBlank() || item.originalLanguage.equals(languageIso, true)
                                val matchGenre = genreNum == null || genreNum in item.genreIds
                                val matchCartoon = !cartoonOnly || (16 in item.genreIds || 10751 in item.genreIds)
                                matchQ && matchLang && matchGenre && matchCartoon
                            }
                        }
                    }
                } else null

                val itunesDeferred = if (mediaTypeFilter != TmdbMediaType.TV && !animeOnly && page == 1 && (q.length >= 2 || specialStatus.equals("DVD Releases", true))) {
                    async {
                        val searchTerm = when {
                            isDvdLikeQuery(q) -> "DVD"
                            specialStatus.equals("DVD Releases", true) && q.isBlank() -> "DVD"
                            cartoonOnly -> "$q animated"
                            else -> q
                        }
                        searchItunesMovies(searchTerm, effectiveFilterAdult)
                    }
                } else null

                val dvdVariantDeferred = if (isDvdLikeQuery(q) && mediaTypeFilter != TmdbMediaType.TV && !animeOnly && page == 1) {
                    async {
                        val variants = buildDvdOrTitleVariants(q).filter { !it.equals("DVD", ignoreCase = true) }.take(3)
                        variants.flatMap { v ->
                            searchItunesMovies(v, effectiveFilterAdult).take(6) +
                                searchWikipediaMovies(v, 8, 0).first.take(4)
                        }
                    }
                } else null

                val wikiDeferred = if (mediaTypeFilter != TmdbMediaType.TV && !animeOnly) {
                    async { searchWikipediaMovies(effectiveQuery, 50, wikiOffset) }
                } else null

                val tvDeferred = if (mediaTypeFilter != TmdbMediaType.MOVIE && !animeOnly) {
                    async {
                        val tvQuery = if (isDvdLikeQuery(q)) "DVD" else q
                        if (tvQuery.isNotBlank() && page == 1) searchTvShows(tvQuery, effectiveFilterAdult)
                        else if (page <= 4) {
                            runCatching {
                                val json = httpGet("https://api.tvmaze.com/shows?page=${page - 1}")
                                val arr = JSONArray(json)
                                buildList {
                                    for (i in 0 until arr.length()) {
                                        arr.optJSONObject(i)?.toTvMediaItem()?.let { item ->
                                            if (!(effectiveFilterAdult && item.adult)) add(item)
                                        }
                                    }
                                }.filter { item ->
                                    (tvQuery.isBlank() || item.title.contains(tvQuery, true) || item.overview.contains(tvQuery, true)) &&
                                        (languageIso.isBlank() || item.originalLanguage.equals(languageIso, true)) &&
                                        (genreNum == null || genreNum in item.genreIds) &&
                                        (!cartoonOnly || 16 in item.genreIds)
                                }
                            }.getOrDefault(emptyList())
                        } else emptyList()
                    }
                } else null

                val animeDeferred = if (animeOnly || cartoonOnly || q.contains("anime", true) || q.contains("cartoon", true) ||
                    q.contains("aot", true) || q.contains("attack on titan", true) || q.contains("naruto", true) ||
                    q.contains("one piece", true) || q.contains("demon slayer", true) ||
                    q.contains("dragon ball", true) || mediaTypeFilter == null
                ) {
                    async { searchAnimeJikan(if (isDvdLikeQuery(q)) "DVD" else q, page, effectiveFilterAdult) }
                } else null

                val poolItems = poolDeferred?.await().orEmpty()
                val itunesItems = itunesDeferred?.await().orEmpty()
                val dvdVariantItems = dvdVariantDeferred?.await().orEmpty()
                val (wikiItems, wikiHasMore) = wikiDeferred?.await() ?: (emptyList<MediaItem>() to false)
                val tvItems = tvDeferred?.await().orEmpty()
                val animeItems = animeDeferred?.await().orEmpty()

                var combinedRaw = (dvdVariantItems + itunesItems + poolItems + animeItems + tvItems + wikiItems)
                    .distinctBy { it.title.lowercase().trim() + "_" + it.mediaType.wireValue }
                    .filter { item ->
                        val matchEra = matchesEra(item.releaseDate, releaseEra)
                        val matchType = mediaTypeFilter == null || item.mediaType == mediaTypeFilter || animeOnly || cartoonOnly
                        val matchLang = languageIso.isBlank() || animeOnly || item.originalLanguage.equals(languageIso, true)
                        val safeAdult = !(effectiveFilterAdult && item.adult) && !isExplicitAdultContent(item.title, item.overview)
                        matchEra && matchType && matchLang && safeAdult
                    }

                // Typo / spell-tolerant fallback if exact search produced zero results on page 1
                if (combinedRaw.isEmpty() && page == 1 && q.length >= 3 && !dvdQueryMode) {
                    val cleanQ = q.replace(Regex("\\b(movies?|films?|series|shows?)\\b", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("\\s+"), " ").trim()
                    val wikiSuggestion = suggestWikipediaSpelling(cleanQ.ifBlank { q })
                    val fuzzyPool = getWarmMoviePool(effectiveFilterAdult).filter { item ->
                        val words = item.title.lowercase().split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
                        words.any { w -> editDistance(w, cleanQ.ifBlank { q }) <= 2 } ||
                            editDistance(item.title, cleanQ.ifBlank { q }) <= 3
                    }
                    val altQueries = listOfNotNull(
                        cleanQ.takeIf { it.length >= 2 && !it.equals(q, true) },
                        wikiSuggestion?.takeIf { it.length >= 2 && !it.equals(q, true) }
                    ).distinct()
                    val fallbackApi = altQueries.flatMap { alt ->
                        val mItems = if (mediaTypeFilter != TmdbMediaType.TV && !animeOnly) {
                            searchItunesMovies(alt, effectiveFilterAdult) + searchWikipediaMovies(alt, 20, 0).first
                        } else emptyList()
                        val tItems = if (mediaTypeFilter != TmdbMediaType.MOVIE && !animeOnly) {
                            searchTvShows(alt, effectiveFilterAdult)
                        } else emptyList()
                        mItems + tItems
                    }
                    combinedRaw = (fallbackApi + fuzzyPool)
                        .distinctBy { it.title.lowercase().trim() + "_" + it.mediaType.wireValue }
                        .filter { item ->
                            val matchEra = matchesEra(item.releaseDate, releaseEra)
                            val matchType = mediaTypeFilter == null || item.mediaType == mediaTypeFilter || animeOnly || cartoonOnly
                            val matchLang = languageIso.isBlank() || animeOnly || item.originalLanguage.equals(languageIso, true)
                            val safeAdult = !(effectiveFilterAdult && item.adult) && !isExplicitAdultContent(item.title, item.overview)
                            matchEra && matchType && matchLang && safeAdult
                        }
                }

                val posteredOnly = combinedRaw.filter { !it.posterPath.isNullOrBlank() }
                val combined = if (posteredOnly.isNotEmpty()) posteredOnly else combinedRaw

                val sorted = when (sortBy) {
                    "rating" -> combined.sortedByDescending { it.rating }
                    "newest" -> combined.sortedByDescending { it.releaseDate }
                    "title" -> combined.sortedBy { it.title.lowercase() }
                    else -> combined
                }
                val hasMore = wikiHasMore || animeItems.size >= 20 || (page < 4 && mediaTypeFilter == TmdbMediaType.TV)
                sorted to hasMore
            }
        }
    }

    private fun matchesEra(date: String, era: String): Boolean {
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

    suspend fun search(
        query: String,
        mediaTypeFilter: TmdbMediaType?,
        languageIso: String,
        genreId: String,
        filterAdult: Boolean = true
    ): Result<List<MediaItem>> = searchPaged(
        query = query,
        mediaTypeFilter = mediaTypeFilter,
        languageIso = languageIso,
        genreId = genreId,
        filterAdult = filterAdult,
        page = 1
    ).map { it.first }

    suspend fun fetchDetail(tmdbId: Int, mediaType: TmdbMediaType): Result<RichMediaDetail> =
        withContext(Dispatchers.IO) {
            runCatching {
                val key = "${mediaType.wireValue}:$tmdbId"
                if (tmdbId >= 800_000_000) {
                    val cached = detailCache[key] ?: error("Details unavailable")
                    val pool = getWarmMoviePool(false)
                    val isAnime = tmdbId in 800_000_000..899_999_999
                    val animeExtra = if (isAnime) {
                        val malId = tmdbId - 800_000_000
                        runCatching {
                            val vJson = httpGet("https://api.jikan.moe/v4/anime/$malId/videos")
                            val promo = JSONObject(vJson).optJSONObject("data")?.optJSONArray("promo")?.optJSONObject(0)
                            val tr = promo?.optJSONObject("trailer")
                            val ytId = tr?.optString("youtube_id")?.ifBlank { null }
                            val wideThumb = tr?.optJSONObject("images")?.optString("maximum_image_url")?.ifBlank { null }
                                ?: tr?.optJSONObject("images")?.optString("large_image_url")?.ifBlank { null }
                            ytId to wideThumb
                        }.getOrNull()
                    } else null
                    val similar = if (isAnime) {
                        val firstWord = cached.item.title.split(" ").firstOrNull().orEmpty()
                        val jikanMore = searchAnimeJikan(firstWord, 1, true).filter { it.tmdbId != tmdbId }
                        val jikanTop = if (jikanMore.size < 8) searchAnimeJikan("", 1, true).filter { it.tmdbId != tmdbId } else emptyList()
                        (jikanMore + jikanTop).distinctBy { it.title.lowercase() }.take(14)
                    } else {
                        val t = cached.item
                        val langName = TmdbLanguages.displayEnglish(t.originalLanguage)
                        val genreName = cached.genres.firstOrNull().orEmpty()
                        val targetGenres = t.genreIds.ifEmpty { mapGenreToIds(genreName, "${t.title} ${t.overview}") }
                        val primaryGenre = targetGenres.firstOrNull()
                        val wikiSim = if (genreName.isNotBlank()) {
                            searchWikipediaMoviesList("$langName $genreName film")
                                .filter { cand ->
                                    cand.posterPath != null && cand.tmdbId != tmdbId &&
                                        (targetGenres.isEmpty() || cand.genreIds.isEmpty() || cand.genreIds.any { it in targetGenres }) &&
                                        !((10749 in cand.genreIds) && (10749 !in targetGenres))
                                }
                        } else emptyList()
                        val poolSim = pool.filter { cand ->
                            cand.tmdbId != tmdbId &&
                                (targetGenres.isEmpty() || cand.genreIds.any { it in targetGenres }) &&
                                !((10749 in cand.genreIds) && (10749 !in targetGenres) && (primaryGenre !in cand.genreIds))
                        }
                            .sortedByDescending { cand ->
                                val sameLang = cand.originalLanguage.equals(t.originalLanguage, true)
                                val shared = cand.genreIds.count { it in targetGenres }
                                val primaryBonus = if (primaryGenre != null && primaryGenre in cand.genreIds) 8 else 0
                                (if (sameLang && shared > 0) 10 else 0) + primaryBonus + shared * 4
                            }
                        (poolSim.take(12) + wikiSim.take(6)).distinctBy { it.title.lowercase() }.take(16)
                    }
                    val animePreviewUrl = runCatching {
                        resolveDirectTrailerAndPoster(cached.item.title, cached.item.mediaType).first
                    }.getOrNull()
                    return@runCatching cached.copy(
                        similar = similar,
                        trailerYoutubeKey = animeExtra?.first ?: cached.trailerYoutubeKey,
                        trailerDirectUrl = animePreviewUrl ?: cached.trailerDirectUrl,
                        alternateBackdropUrl = animeExtra?.second ?: cached.alternateBackdropUrl
                    )
                }
                if (mediaType == TmdbMediaType.TV) {
                    val showJson = httpGet("https://api.tvmaze.com/shows/$tmdbId?embed[]=cast&embed[]=episodes&embed[]=images")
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
                    val showImages = embedded?.optJSONArray("images")
                    var tvBgUrl: String? = null
                    if (showImages != null) {
                        for (i in 0 until showImages.length()) {
                            val img = showImages.optJSONObject(i) ?: continue
                            val t = img.optString("type").lowercase()
                            // Only accept clean widescreen "background" stills (never "banner" title-card strips!)
                            if (t == "background") {
                                val resObj = img.optJSONObject("resolutions")
                                val url = resObj?.optJSONObject("original")?.optString("url")?.ifBlank { null }
                                    ?: resObj?.optJSONObject("medium")?.optString("url")?.ifBlank { null }
                                if (!url.isNullOrBlank()) {
                                    tvBgUrl = url
                                    break
                                }
                            }
                        }
                    }
                    val tvPreviewUrl = runCatching {
                        resolveDirectTrailerAndPoster(base.title, TmdbMediaType.TV).first
                    }.getOrNull()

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
                        trailerDirectUrl = tvPreviewUrl,
                        providersStream = listOfNotNull(networkName?.let { OttProvider(it, null) }),
                        providersLink = officialSite,
                        similar = similar,
                        seasons = seasons,
                        alternateBackdropUrl = tvBgUrl
                    )
                    detailCache[key] = rich
                    rich
                } else {
                    val cached = detailCache[key]
                    val pool = getWarmMoviePool(false)
                    val baseDetail = if (cached != null) {
                        // Strongly prioritize SAME LANGUAGE + SAME GENRE (e.g., Tamil Action -> Tamil Action!)
                        val targetItem = cached.item
                        val isAnime = 16 in targetItem.genreIds && targetItem.originalLanguage == "ja"
                        val targetGenres = targetItem.genreIds.ifEmpty {
                            mapGenreToIds(cached.genres.firstOrNull().orEmpty(), "${targetItem.title} ${targetItem.overview}")
                        }
                        val primaryGenre = targetGenres.firstOrNull()
                        val poolSimilar = pool
                            .filter { cand ->
                                cand.tmdbId != tmdbId &&
                                    (targetGenres.isEmpty() || cand.genreIds.any { it in targetGenres }) &&
                                    !((10749 in cand.genreIds) && (10749 !in targetGenres) && (primaryGenre !in cand.genreIds))
                            }
                            .map { cand ->
                                val sharedGenres = cand.genreIds.count { it in targetGenres }
                                val sameLang = cand.originalLanguage.equals(targetItem.originalLanguage, true)
                                val primaryBonus = if (primaryGenre != null && primaryGenre in cand.genreIds) 8 else 0
                                val score = (if (sameLang && sharedGenres > 0) 10 else 0) +
                                    primaryBonus +
                                    sharedGenres * 4 +
                                    (if (sameLang) 3 else 0)
                                cand to score
                            }
                            .filter { it.second > 0 }
                            .sortedByDescending { it.second }
                            .map { it.first }

                        val extraSimilar = when {
                            isAnime -> searchAnimeJikan(targetItem.title.split(" ").firstOrNull().orEmpty(), 1, true)
                                .filter { it.tmdbId != tmdbId }
                                .take(8)
                            targetItem.originalLanguage == "ta" && poolSimilar.count { it.originalLanguage == "ta" } < 6 ->
                                searchWikipediaMoviesList("Tamil ${cached.genres.firstOrNull().orEmpty()} film")
                                    .filter { cand ->
                                        cand.posterPath != null && cand.tmdbId != tmdbId &&
                                            (targetGenres.isEmpty() || cand.genreIds.isEmpty() || cand.genreIds.any { it in targetGenres }) &&
                                            !((10749 in cand.genreIds) && (10749 !in targetGenres))
                                    }
                                    .take(10)
                            poolSimilar.size < 6 -> {
                                val langName = TmdbLanguages.displayEnglish(targetItem.originalLanguage)
                                val genreName = cached.genres.firstOrNull().orEmpty()
                                searchWikipediaMoviesList("$langName $genreName film")
                                    .filter { cand ->
                                        cand.posterPath != null && cand.tmdbId != tmdbId &&
                                            (targetGenres.isEmpty() || cand.genreIds.isEmpty() || cand.genreIds.any { it in targetGenres }) &&
                                            !((10749 in cand.genreIds) && (10749 !in targetGenres))
                                    }
                                    .take(8)
                            }
                            else -> emptyList()
                        }
                        val merged = (poolSimilar + extraSimilar).distinctBy { it.title.lowercase() }.take(16)
                        cached.copy(similar = merged)
                    } else {
                        val matched = pool.firstOrNull { it.tmdbId == tmdbId } ?: error("Details unavailable")
                        detailCache[matched.key] ?: RichMediaDetail(item = matched)
                    }
                    // Fix foreign storefront language/overview leaks (e.g., Harry Potter showing Thai/Chinese!)
                    val fixedLang = inferLanguage(
                        title = baseDetail.item.title,
                        desc = baseDetail.item.overview,
                        genreName = baseDetail.genres.firstOrNull().orEmpty(),
                        hint = baseDetail.item.originalLanguage
                    )
                    val corrected = if (fixedLang != baseDetail.item.originalLanguage) {
                        baseDetail.copy(
                            item = baseDetail.item.copy(originalLanguage = fixedLang),
                            isEnglishAvailable = baseDetail.isEnglishAvailable || fixedLang == "en"
                        )
                    } else baseDetail

                    if (containsForeignScript(corrected.item.overview) || corrected.item.overview.isBlank()) {
                        val wikiMatch = searchWikipediaMoviesList(corrected.item.title).firstOrNull {
                            !containsForeignScript(it.overview) && it.overview.isNotBlank()
                        }
                        if (wikiMatch != null) {
                            corrected.copy(
                                item = corrected.item.copy(
                                    overview = wikiMatch.overview,
                                    originalLanguage = inferLanguage(corrected.item.title, wikiMatch.overview, "", corrected.item.originalLanguage)
                                ),
                                isEnglishAvailable = true
                            )
                        } else {
                            corrected
                        }
                    } else {
                        corrected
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

    private val knownGlobalEnglishFranchises = listOf(
        "harry potter", "fantastic beasts", "dune", "batman", "dark knight", "superman",
        "avengers", "spider-man", "iron man", "thor", "captain america", "deadpool", "venom",
        "joker", "justice league", "aquaman", "wonder woman", "star wars", "lord of the rings",
        "hobbit", "transformers", "bumblebee", "fast & furious", "john wick", "mission: impossible",
        "jurassic", "avatar", "matrix", "pirates of the caribbean", "mad max", "interstellar",
        "inception", "oppenheimer", "toy story", "shrek", "minions", "despicable me", "frozen",
        "kung fu panda", "inside out", "conjuring", "annabelle", "insidious", "alien", "terminator",
        "indiana jones", "back to the future", "godfather", "rocky", "creed", "hunger games"
    )

    private fun isLikelyEnglishText(title: String, desc: String): Boolean {
        if (containsForeignScript(title) || containsForeignScript(desc)) return false
        val low = " $title $desc ".lowercase()
        val hits = listOf(" the ", " and ", " of ", " in ", " to ", " his ", " her ", " with ", " is ", " for ", " from ", " that ", " learns ", " story ", " world ", " by ", " on ").count { low.contains(it) }
        return hits >= 3 || knownGlobalEnglishFranchises.any { title.lowercase().contains(it) }
    }

    private fun inferLanguage(title: String, desc: String, genreName: String, hint: String): String {
        val text = "$title $desc $genreName".lowercase()
        val lowTitle = title.lowercase()
        return when {
            text.contains("tamil") || text.contains("kollywood") -> "ta"
            text.contains("telugu") || text.contains("tollywood") -> "te"
            text.contains("malayalam") || text.contains("mollywood") -> "ml"
            text.contains("kannada") || text.contains("sandalwood") -> "kn"
            text.contains("marathi") -> "mr"
            text.contains("punjabi") -> "pa"
            text.contains("bengali") -> "bn"
            text.contains("bollywood") || text.contains("hindi") -> "hi"
            knownGlobalEnglishFranchises.any { lowTitle.contains(it) } -> "en"
            hint in setOf("th", "zh", "fr", "es", "de", "it", "tr", "ko", "ja") && isLikelyEnglishText(title, desc) -> "en"
            hint != "en" && hint.isNotBlank() -> hint
            else -> "en"
        }
    }

    /**
     * Resolves an official direct .m4v video trailer URL (and high-res poster fallback) from Apple iTunes
     * without requiring any API key, used by Notes title-card video playback.
     */
    suspend fun resolveDirectTrailerAndPoster(
        title: String,
        mediaType: TmdbMediaType
    ): Pair<String?, String?> = withContext(Dispatchers.IO) {
        val cleanNoYear = title.replace(Regex("\\s*\\(\\d{4}\\)\\s*"), " ").trim()
        if (cleanNoYear.length < 2) return@withContext (null to null)
        val mediaParam = if (mediaType == TmdbMediaType.TV) "tvShow" else "movie"
        // Apple iTunes returns direct .m4v previewUrl clips on tvEpisode (not tvSeason!) and movie entities
        val entityParam = if (mediaType == TmdbMediaType.TV) "tvEpisode" else "movie"
        val countries = if (mediaType == TmdbMediaType.TV) listOf("us", "gb", "in") else listOf("us", "in", "gb")

        val queryVariants = buildList {
            add(cleanNoYear)
            val withoutSubtitle = cleanNoYear.split(":", " - ").firstOrNull()?.trim().orEmpty()
            if (withoutSubtitle.length >= 2 && withoutSubtitle != cleanNoYear) {
                add(withoutSubtitle)
            }
            if (cleanNoYear.contains("Sorcerer's", ignoreCase = true)) {
                add(cleanNoYear.replace("Sorcerer's", "Philosopher's", ignoreCase = true))
            } else if (cleanNoYear.contains("Philosopher's", ignoreCase = true)) {
                add(cleanNoYear.replace("Philosopher's", "Sorcerer's", ignoreCase = true))
            }
        }.distinct()

        var fallbackPoster: String? = null
        var bestGlobalPreview: String? = null
        var bestGlobalScore = -1

        for (queryTitle in queryVariants) {
            val queryNorm = queryTitle.lowercase().replace(Regex("[^a-z0-9 ]"), " ").trim()
            val queryTokens = queryNorm.split(Regex("\\s+")).filter { it.length >= 2 }

            for (country in countries) {
                val url = "https://itunes.apple.com/search?term=${encode(queryTitle)}&media=$mediaParam&entity=$entityParam&limit=15&country=$country"
                val jsonStr = runCatching { httpGet(url) }.getOrNull() ?: continue
                val arr = runCatching { JSONObject(jsonStr).optJSONArray("results") }.getOrNull() ?: continue

                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val preview = obj.optString("previewUrl").trim().takeIf { it.startsWith("http") }
                    val seriesTitle = obj.optString("artistName").ifBlank { obj.optString("collectionName") }.trim()
                    val track = if (mediaType == TmdbMediaType.TV && seriesTitle.isNotBlank()) {
                        seriesTitle
                    } else {
                        obj.optString("trackName").ifBlank { obj.optString("collectionName") }.trim()
                    }
                    val art = obj.optString("artworkUrl100").trim().takeIf { it.startsWith("http") }
                        ?.let { upgradeAppleArtwork(it, "600x900bb.jpg") }
                    if (fallbackPoster == null && art != null) fallbackPoster = art

                    val trackNorm = track.lowercase().replace(Regex("[^a-z0-9 ]"), " ").trim()
                    val matchScore = when {
                        trackNorm == queryNorm -> 100
                        trackNorm.startsWith(queryNorm) -> 80
                        trackNorm.contains(queryNorm) -> 60
                        queryTokens.isNotEmpty() && queryTokens.all { trackNorm.contains(it) } -> 45
                        else -> 0
                    }
                    if (preview != null && matchScore > 0) {
                        val totalScore = matchScore + 25
                        if (totalScore > bestGlobalScore) {
                            bestGlobalScore = totalScore
                            bestGlobalPreview = preview
                            if (art != null) fallbackPoster = art
                        }
                    }
                }
                if (bestGlobalPreview != null && bestGlobalScore >= 105) {
                    return@withContext (bestGlobalPreview to fallbackPoster)
                }
            }
        }
        bestGlobalPreview to fallbackPoster
    }

    /**
     * Live iTunes Movies Search returning real vertical movie posters and direct .m4v trailer previews
     * for free keyword searches even when TMDB API key is not configured.
     */
    private suspend fun searchItunesMovies(
        query: String,
        filterAdult: Boolean = true
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val list = mutableListOf<MediaItem>()
        for (country in listOf("in", "us")) {
            val url = "https://itunes.apple.com/search?term=${encode(q)}&media=movie&entity=movie&limit=25&country=$country"
            val jsonStr = runCatching { httpGet(url) }.getOrNull() ?: continue
            val arr = runCatching { JSONObject(jsonStr).optJSONArray("results") }.getOrNull() ?: continue
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val rawId = obj.optLong("trackId", 0L).takeIf { it > 0L }?.toString() ?: continue
                val id = safePositiveIntId(rawId)
                val title = obj.optString("trackName").trim()
                if (title.isBlank()) continue
                val artRaw = obj.optString("artworkUrl100").trim()
                val poster = upgradeAppleArtwork(artRaw, "600x900bb.jpg") ?: continue
                val preview = obj.optString("previewUrl").trim().takeIf { it.startsWith("http") }
                val summary = obj.optString("longDescription").ifBlank { obj.optString("shortDescription") }.trim()
                val genreName = obj.optString("primaryGenreName").trim()
                val releaseRaw = obj.optString("releaseDate").take(10)
                val director = obj.optString("artistName").trim()
                val advisory = obj.optString("contentAdvisoryRating").lowercase()
                val isAdult = advisory in setOf("r", "nc-17", "unrated") || isLikelyMature(genreName, title, summary)
                if (filterAdult && isAdult) continue

                val genreIds = mapGenreToIds(genreName, "$title $summary")
                val lang = inferLanguage(title, summary, genreName, "en")
                val item = MediaItem(
                    tmdbId = id,
                    mediaType = TmdbMediaType.MOVIE,
                    title = title,
                    originalTitle = title,
                    overview = summary,
                    posterPath = poster,
                    backdropPath = null, // Never repeat portrait poster in top landscape slot
                    releaseDate = releaseRaw,
                    rating = 0.0,
                    originalLanguage = lang,
                    genreIds = genreIds,
                    adult = isAdult
                )
                detailCache.putIfAbsent(
                    item.key,
                    RichMediaDetail(
                        item = item,
                        tagline = listOfNotNull(genreName.takeIf { it.isNotBlank() }, releaseRaw.take(4).takeIf { it.isNotBlank() }).joinToString(" • "),
                        genres = listOfNotNull(genreName.takeIf { it.isNotBlank() }),
                        spokenLanguages = listOf(TmdbLanguages.displayEnglish(lang)),
                        isTamilAvailable = lang == "ta" || summary.contains("tamil", true),
                        isEnglishAvailable = lang == "en",
                        directorOrCreator = director,
                        trailerDirectUrl = preview,
                        providersStream = listOf(OttProvider("Apple TV", null)),
                        providersLink = obj.optString("trackViewUrl").ifBlank { null }
                    )
                )
                list.add(item)
            }
            if (list.size >= 12) break
        }
        list.distinctBy { it.tmdbId }
    }
}
