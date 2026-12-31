package com.example.data

import androidx.compose.ui.graphics.Color
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

enum class StickerStyle(val id: String, val label: String) {
    CUTOUT("cutout", "Cutout"),
    POLAROID("polaroid", "Polaroid"),
    TAPE("tape", "Tape"),
    BADGE("badge", "Badge");

    companion object {
        fun fromId(id: String?): StickerStyle = entries.firstOrNull { it.id == id } ?: CUTOUT
    }
}

enum class NoteColorTheme(
    val id: String,
    val label: String,
    val darkBg: Color,
    val lightBg: Color,
    val swatch: Color
) {
    DEFAULT("default", "Default", Color(0xFF1D1B27), Color(0xFFFFFFFF), Color(0xFF6B6680)),
    INDIGO("indigo", "Midnight", Color(0xFF1D2442), Color(0xFFEAF0FF), Color(0xFF4F6DF5)),
    SAGE("sage", "Sage", Color(0xFF172C25), Color(0xFFE8F7F0), Color(0xFF2EA578)),
    AMBER("amber", "Cinema Gold", Color(0xFF2D2514), Color(0xFFFFF5E0), Color(0xFFD99A26)),
    ROSE("rose", "Rose", Color(0xFF301B26), Color(0xFFFFEAF2), Color(0xFFD95B8A)),
    SLATE("slate", "Slate", Color(0xFF1B2733), Color(0xFFEBF3FA), Color(0xFF4D82B8)),
    PLUM("plum", "Velvet", Color(0xFF2A1B38), Color(0xFFF3EBFF), Color(0xFF9159D8));

    companion object {
        fun fromId(id: String?): NoteColorTheme = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

object NotePresets {
    val TAGS = listOf("Watched Log", "Review", "Quotes", "Watchlist", "Personal")
}

@JsonClass(generateAdapter = true)
data class NoteChecklistItem(
    val id: String = UUID.randomUUID().toString().take(8),
    val text: String,
    val checked: Boolean = false
)

@JsonClass(generateAdapter = true)
data class MovieStickerAttachment(
    val mediaKey: String,
    val tmdbId: Int,
    val mediaType: String = "movie", // "movie" or "tv"
    val title: String,
    val posterUrl: String? = null,
    val addedDateMillis: Long = System.currentTimeMillis(),
    val style: String = StickerStyle.CUTOUT.id,
    val tiltDeg: Float = 0f,
    val isWatched: Boolean = true,
    val customCropPath: String? = null, // Saved local PNG path of manually cut movie name from poster
    val logoUrl: String? = null, // Official transparent studio title card logo URL from TMDB images
    val trailerYoutubeKey: String? = null, // Official YouTube trailer/title-card video key from TMDB videos
    val trailerDirectUrl: String? = null // Direct .m4v/.mp4 studio trailer preview video URL (Apple iTunes)
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "movie_notes")
data class MovieNoteEntity(
    @PrimaryKey val id: String = "note-${UUID.randomUUID().toString().take(10)}",
    val profileId: String,
    val title: String = "",
    val content: String = "",
    val colorKey: String = NoteColorTheme.DEFAULT.id,
    val tag: String = "Watched Log",
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isHidden: Boolean = false,
    val checklistJson: String = "[]",
    val stickersJson: String = "[]",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

object NoteCodec {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val checklistType = Types.newParameterizedType(List::class.java, NoteChecklistItem::class.java)
    private val stickerType = Types.newParameterizedType(List::class.java, MovieStickerAttachment::class.java)
    private val checklistAdapter = moshi.adapter<List<NoteChecklistItem>>(checklistType)
    private val stickerAdapter = moshi.adapter<List<MovieStickerAttachment>>(stickerType)

    fun parseChecklist(json: String): List<NoteChecklistItem> =
        if (json.isBlank()) emptyList()
        else runCatching { checklistAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    fun encodeChecklist(items: List<NoteChecklistItem>): String =
        runCatching { checklistAdapter.toJson(items) }.getOrDefault("[]")

    fun parseStickers(json: String): List<MovieStickerAttachment> =
        if (json.isBlank()) emptyList()
        else runCatching { stickerAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    fun encodeStickers(items: List<MovieStickerAttachment>): String =
        runCatching { stickerAdapter.toJson(items) }.getOrDefault("[]")

    fun formatShortDate(millis: Long): String {
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun formatCompactDateTime(millis: Long): String {
        val fmt = SimpleDateFormat("dd MMM • h:mm a", Locale.getDefault())
        return fmt.format(Date(millis))
    }

    fun deterministicTilt(seedKey: String): Float {
        val h = seedKey.hashCode()
        val choices = listOf(-4.5f, -2.8f, -1.5f, 1.5f, 2.6f, 4.2f)
        val idx = ((h % choices.size) + choices.size) % choices.size
        return choices[idx]
    }
}
