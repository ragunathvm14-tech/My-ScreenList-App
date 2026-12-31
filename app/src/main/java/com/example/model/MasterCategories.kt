package com.example.model

enum class CategoryKind {
    TAG,
    GENRE,
    MOOD,
    BANNED_INDIA,
    BANNED_WORLD,
    LANGUAGE,
    SPECIAL
}

data class CategoryDefinition(
    val id: String,
    val title: String,
    val subtitle: String,
    val kind: CategoryKind,
    val matchKey: String = id,
    val isHighlighted: Boolean = false
)

object MasterCategories {
    // Strictly zero omitted categories across all genres, special lists, banned collections, and feel-good moods
    val ALL: List<CategoryDefinition> = listOf(
        // Highlighted regional & worldwide banned collections
        CategoryDefinition(
            id = "banned-in-india",
            title = "Banned Movies in India",
            subtitle = "Censored, restricted, or unreleased theatrical titles",
            kind = CategoryKind.BANNED_INDIA,
            isHighlighted = true
        ),
        CategoryDefinition(
            id = "banned-worldwide",
            title = "Banned Movies by Country",
            subtitle = "Global cinema facing regional bans or cuts",
            kind = CategoryKind.BANNED_WORLD,
            isHighlighted = true
        ),
        // Editorial & special lists
        CategoryDefinition("best-of-all-time", "Best of All Time", "Acclaimed landmarks across decades", CategoryKind.TAG),
        CategoryDefinition("highly-rated", "Highly Rated", "Standout scores from global cinema", CategoryKind.SPECIAL),
        CategoryDefinition("hidden-gems", "Hidden Gems", "Unforgettable titles off the mainstream radar", CategoryKind.TAG),
        CategoryDefinition("underrated", "Underrated", "Deserving far wider discovery", CategoryKind.TAG),
        CategoryDefinition("award-winning", "Award Winning", "Festival & academy honorees", CategoryKind.TAG),
        CategoryDefinition("new-releases", "New Releases", "Recent theatrical & streaming premieres", CategoryKind.TAG),
        CategoryDefinition("upcoming", "Upcoming", "Anticipated titles on the horizon", CategoryKind.TAG),
        CategoryDefinition("international-cinema", "International Cinema", "Voices beyond Hollywood", CategoryKind.TAG),
        CategoryDefinition("regional-cinema", "Regional Cinema", "Tamil, Malayalam, Telugu, Hindi & more", CategoryKind.TAG),
        // World cinema language rows
        CategoryDefinition("lang-tamil", "Tamil Cinema", "Kollywood classics & modern masterworks", CategoryKind.LANGUAGE, "Tamil"),
        CategoryDefinition("lang-hindi", "Hindi Cinema", "Acclaimed Bollywood & indie gems", CategoryKind.LANGUAGE, "Hindi"),
        CategoryDefinition("lang-malayalam", "Malayalam Cinema", "Grounded storytelling & thrillers", CategoryKind.LANGUAGE, "Malayalam"),
        CategoryDefinition("lang-telugu", "Telugu Cinema", "Epic scale & gripping drama", CategoryKind.LANGUAGE, "Telugu"),
        CategoryDefinition("lang-korean", "Korean Cinema", "Razor-sharp thrillers & series", CategoryKind.LANGUAGE, "Korean"),
        CategoryDefinition("lang-japanese", "Japanese Cinema", "Live-action & anime masterpieces", CategoryKind.LANGUAGE, "Japanese"),
        CategoryDefinition("lang-french", "French Cinema", "Nouvelle vague to modern drama", CategoryKind.LANGUAGE, "French"),
        CategoryDefinition("lang-spanish", "Spanish Cinema", "Taut mysteries & heartfelt stories", CategoryKind.LANGUAGE, "Spanish"),
        // Complete Genre List (Zero Omitted)
        CategoryDefinition("genre-action", "Action", "High-velocity spectacle & choreography", CategoryKind.GENRE, "Action"),
        CategoryDefinition("genre-adventure", "Adventure", "Sweeping journeys & expeditions", CategoryKind.GENRE, "Adventure"),
        CategoryDefinition("genre-animation", "Animation", "Hand-drawn & modern animated worlds", CategoryKind.GENRE, "Animation"),
        CategoryDefinition("genre-anime", "Anime", "Japanese animated films & series", CategoryKind.GENRE, "Anime"),
        CategoryDefinition("genre-biography", "Biography", "True lives & defining moments", CategoryKind.GENRE, "Biography"),
        CategoryDefinition("genre-comedy", "Comedy", "Sharp wit & laugh-out-loud stories", CategoryKind.GENRE, "Comedy"),
        CategoryDefinition("genre-crime", "Crime", "Noir underworlds & investigations", CategoryKind.GENRE, "Crime"),
        CategoryDefinition("genre-documentary", "Documentary", "Real-world investigations & portraits", CategoryKind.GENRE, "Documentary"),
        CategoryDefinition("genre-drama", "Drama", "Character-driven emotional cinema", CategoryKind.GENRE, "Drama"),
        CategoryDefinition("genre-family", "Family", "Stories for shared watch nights", CategoryKind.GENRE, "Family"),
        CategoryDefinition("genre-fantasy", "Fantasy", "Mythic worlds & magic systems", CategoryKind.GENRE, "Fantasy"),
        CategoryDefinition("genre-film-noir", "Film-Noir", "Shadows, cynicism & classic crime", CategoryKind.GENRE, "Film-Noir"),
        CategoryDefinition("genre-history", "History", "Period epics & pivotal eras", CategoryKind.GENRE, "History"),
        CategoryDefinition("genre-horror", "Horror", "Supernatural dread & survival terror", CategoryKind.GENRE, "Horror"),
        CategoryDefinition("genre-psych-horror", "Psychological Horror", "Unsettling dread that lingers", CategoryKind.GENRE, "Psychological Horror"),
        CategoryDefinition("genre-music", "Music", "Soundtrack-driven cultural stories", CategoryKind.GENRE, "Music"),
        CategoryDefinition("genre-musical", "Musical", "Song, dance & theatrical energy", CategoryKind.GENRE, "Musical"),
        CategoryDefinition("genre-mystery", "Mystery", "Twisty whodunits & hidden clues", CategoryKind.GENRE, "Mystery"),
        CategoryDefinition("genre-romance", "Romance", "Intimate connections & longing", CategoryKind.GENRE, "Romance"),
        CategoryDefinition("genre-scifi", "Sci-Fi", "Speculative futures & cosmic scale", CategoryKind.GENRE, "Sci-Fi"),
        CategoryDefinition("genre-short", "Short", "Compact stories with lasting punch", CategoryKind.GENRE, "Short"),
        CategoryDefinition("genre-sport", "Sport", "Underdogs, grit & championship glory", CategoryKind.GENRE, "Sport"),
        CategoryDefinition("genre-thriller", "Thriller", "Edge-of-seat tension & suspense", CategoryKind.GENRE, "Thriller"),
        CategoryDefinition("genre-war", "War", "Humanity tested on the frontlines", CategoryKind.GENRE, "War"),
        CategoryDefinition("genre-western", "Western", "Frontier justice & vast horizons", CategoryKind.GENRE, "Western"),
        // Feel-Good Movie Categories
        CategoryDefinition("mood-heartwarming", "Heartwarming", "Warm stories that stay with you", CategoryKind.MOOD, "Heartwarming"),
        CategoryDefinition("mood-uplifting", "Uplifting", "Guaranteed mood-boosters", CategoryKind.MOOD, "Uplifting"),
        CategoryDefinition("mood-inspiring", "Inspiring", "True grit & creative breakthroughs", CategoryKind.MOOD, "Inspiring"),
        CategoryDefinition("mood-friendship", "Friendship", "Bonds that weather everything", CategoryKind.MOOD, "Friendship"),
        CategoryDefinition("mood-family-friendly", "Family Friendly", "Safe & joyful for all ages", CategoryKind.MOOD, "Family Friendly"),
        CategoryDefinition("mood-emotional", "Emotional", "Deep catharsis & unforgettable grace", CategoryKind.MOOD, "Emotional"),
        CategoryDefinition("mood-funny", "Funny", "Lighthearted laughs & chaos", CategoryKind.MOOD, "Funny"),
        CategoryDefinition("mood-hope", "Hope and Motivation", "Resilience & fresh beginnings", CategoryKind.MOOD, "Hope and Motivation")
    )

    val AVAILABLE_LANGUAGES = listOf(
        "All", "Tamil", "English", "Hindi", "Malayalam", "Telugu", "Korean", "Japanese", "French", "Spanish", "Persian", "German"
    )

    val PROFILE_LANGUAGES = listOf(
        "Tamil", "English", "Hindi", "Malayalam", "Telugu", "Kannada", "Korean", "Japanese", "French", "Spanish", "German", "Italian"
    )

    val AVAILABLE_GENRES = listOf(
        "All", "Action", "Adventure", "Animation", "Anime", "Biography", "Comedy", "Crime",
        "Documentary", "Drama", "Family", "Fantasy", "Film-Noir", "History", "Horror",
        "Psychological Horror", "Music", "Musical", "Mystery", "Romance", "Sci-Fi",
        "Short", "Sport", "Thriller", "War", "Western"
    )

    val AVAILABLE_OTT_PLATFORMS = listOf(
        "All", "Netflix", "Prime Video", "JioHotstar", "Apple TV+", "SonyLIV", "ZEE5", "MUBI", "Max", "Google TV", "Crunchyroll"
    )

    // Strictly 7+, 13+, 16+, Adult
    val AGE_RATINGS = listOf("All", "7+", "13+", "16+", "Adult")

    val COUNTRIES = listOf(
        "India", "United States", "United Kingdom", "Japan", "South Korea",
        "France", "Spain", "Germany", "Canada", "Australia", "Singapore", "UAE"
    )

    fun matchesCategory(title: MediaTitle, category: CategoryDefinition): Boolean = when (category.kind) {
        CategoryKind.BANNED_INDIA -> title.isBannedInIndia
        CategoryKind.BANNED_WORLD -> title.isBannedAnywhere
        CategoryKind.TAG -> title.categoryTags.contains(category.matchKey)
        CategoryKind.SPECIAL -> title.rating >= 8.3
        CategoryKind.LANGUAGE -> title.originalLanguage.equals(category.matchKey, ignoreCase = true)
        CategoryKind.GENRE -> title.genres.any { it.equals(category.matchKey, ignoreCase = true) }
        CategoryKind.MOOD -> title.moodTags.any { it.equals(category.matchKey, ignoreCase = true) }
    }
}
