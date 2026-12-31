package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Ultra-Premium Velvet Obsidian Cinema Palette (deep rich contrast, zero dullness)
val ObsidianBg = Color(0xFF060510)
val ObsidianSurface = Color(0xFF0E0B1E)
val ObsidianSurfaceElevated = Color(0xFF17132E)
val ObsidianSurfaceHigh = Color(0xFF231B42)
val ObsidianOutline = Color(0xFF473778)
val ObsidianOutlineSubtle = Color(0xFF271F48)
val AlabasterText = Color(0xFFFAF8FF)
val SlateMutedText = Color(0xFFB3A7D6)
val SlateSubtleText = Color(0xFF8375AD)

// Crisp Pure-White Luxury Light Palette
val SnowBg = Color(0xFFFFFFFF)
val PureSurface = Color(0xFFF9F7FF)
val MistSurfaceElevated = Color(0xFFF0EBFF)
val MistSurfaceHigh = Color(0xFFE3D9FF)
val LightOutline = Color(0xFFC8B8F2)
val LightOutlineSubtle = Color(0xFFE8E0FA)
val InkText = Color(0xFF100C22)
val CharcoalMutedText = Color(0xFF534778)

// Vivid Semantic & Accent Colors
val CrimsonBanned = Color(0xFFFF2E63)
val CrimsonBannedDarkBg = Color(0xFF3E0A1B)
val GoldRating = Color(0xFFFFC847)
val EmeraldWatched = Color(0xFF00E5A3)
val SkyWatching = Color(0xFF2DE2FF)
val RoseDropped = Color(0xFFFF6B9E)

// Luxury OTT Brand Accents
val ElectricCyan = Color(0xFF2DE2E6)
val RoyalGold = Color(0xFFFFC847)
val VelvetMagenta = Color(0xFFE040FB)

// Selectable Accent Presets — vivid, jewel-toned, unmistakable
enum class AccentPreset(
    val id: String,
    val label: String,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkContainer: Color,
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightContainer: Color,
    val secondary: Color
) {
    EMERALD(
        id = "emerald",
        label = "Emerald",
        darkPrimary = Color(0xFF10B981),
        darkOnPrimary = Color(0xFF002116),
        darkContainer = Color(0xFF063D2B),
        lightPrimary = Color(0xFF047857),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFD1FAE5),
        secondary = Color(0xFFFFC847)
    ),
    AMBER(
        id = "amber",
        label = "Gold",
        darkPrimary = Color(0xFFFFC847),
        darkOnPrimary = Color(0xFF2C1800),
        darkContainer = Color(0xFF472C00),
        lightPrimary = Color(0xFFD97706),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFFFF1C7),
        secondary = Color(0xFF10B981)
    ),
    PURPLE(
        id = "purple",
        label = "Prism",
        darkPrimary = Color(0xFFB86BFF),
        darkOnPrimary = Color(0xFFFFFFFF),
        darkContainer = Color(0xFF2D1659),
        lightPrimary = Color(0xFF7B2FF7),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFEDE2FF),
        secondary = Color(0xFF2DE2FF)
    ),
    TEAL(
        id = "teal",
        label = "Cyan",
        darkPrimary = Color(0xFF2DE2E6),
        darkOnPrimary = Color(0xFF00282C),
        darkContainer = Color(0xFF0A3D47),
        lightPrimary = Color(0xFF008B99),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFCFFAFE),
        secondary = Color(0xFFFFC847)
    ),
    INDIGO(
        id = "indigo",
        label = "Crimson",
        darkPrimary = Color(0xFFFF4D79),
        darkOnPrimary = Color(0xFFFFFFFF),
        darkContainer = Color(0xFF471024),
        lightPrimary = Color(0xFFE11D48),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFFFE4EC),
        secondary = Color(0xFFFFC847)
    ),
    OCEAN(
        id = "ocean",
        label = "Ocean",
        darkPrimary = Color(0xFF4DA3FF),
        darkOnPrimary = Color(0xFF001D3D),
        darkContainer = Color(0xFF0F2F57),
        lightPrimary = Color(0xFF1D4ED8),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFDBEAFE),
        secondary = Color(0xFF38BDF8)
    ),
    SUNSET(
        id = "sunset",
        label = "Coral",
        darkPrimary = Color(0xFFFF7A59),
        darkOnPrimary = Color(0xFF2B0E04),
        darkContainer = Color(0xFF4A1D12),
        lightPrimary = Color(0xFFEA580C),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFFFEDD5),
        secondary = Color(0xFFFFC847)
    ),
    ROSE(
        id = "rose",
        label = "Rose",
        darkPrimary = Color(0xFFF472B6),
        darkOnPrimary = Color(0xFF330A20),
        darkContainer = Color(0xFF4D1533),
        lightPrimary = Color(0xFFDB2777),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightContainer = Color(0xFFFCE7F3),
        secondary = Color(0xFFFFC847)
    );

    companion object {
        fun fromId(id: String?): AccentPreset = entries.firstOrNull { it.id == id } ?: EMERALD
    }
}

enum class ThemeModePreference(val id: String, val label: String) {
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "System");

    companion object {
        fun fromId(id: String?): ThemeModePreference = entries.firstOrNull { it.id == id } ?: DARK
    }
}
