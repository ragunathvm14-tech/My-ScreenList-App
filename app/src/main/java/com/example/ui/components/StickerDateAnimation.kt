package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * 18 cinematic title-card intro themes.
 * Each plays directly ON the movie name slot (like a looping mini title-card video!):
 *   - Left side: Animated Movie Title Card Video (e.g., Ghost + fog revealing AVAL,
 *     Wizard wand sparks revealing HARRY POTTER, Car morphing into Robot for TRANSFORMERS,
 *     Snowman fishing/soccer/kite for Frozen, Blade slash for AOT/Vikram/Leo, etc.)
 *   - Right side: Clean Watched Date!
 */
enum class CharacterSceneKind(val label: String) {
    EXPLORER_HORROR("Ghost Title Card"),
    WIZARD_CAST("Wizard Spell Card"),
    TRANSFORMER_ROBOT("Mecha Morph Card"),
    SNOWMAN_WINTER("Snowman Card"),
    SOCCER_STRIKER("Soccer Strike Card"),
    KITE_FLYER("Kite Sky Card"),
    ANGLER_FISHING("Fishing Wave Card"),
    HERO_WEB_SWING("Web Swing Card"),
    BAT_HERO_ROOFTOP("Spotlight Hero Card"),
    SAMURAI_NINJA("Blade Slash Card"),
    RACER_DRIFT("Turbo Drift Card"),
    ASTRONAUT_SPACE("Space Warp Card"),
    PIRATE_SAILOR("Pirate Ship Card"),
    MUSICIAN_BAND("Stage Beat Card"),
    DETECTIVE_CLUE("Flashlight Clue Card"),
    DRAGON_KNIGHT("Dragon Flame Card"),
    DANCER_ROMANCE("Petal Heart Card"),
    CHEF_COMEDY("Confetti Fun Card")
}

data class StickerSceneSignature(
    val scene: CharacterSceneKind,
    val subAction: Int,       // 0..2 mini variations
    val primaryColor: Color,
    val secondaryColor: Color,
    val bgTop: Color,
    val bgBottom: Color,
    val cycleDurationMs: Int,
    val fontFamily: FontFamily,
    val fontStyle: FontStyle,
    val letterSpacingSp: Float,
    val uppercase: Boolean,
    val variantIndex: Int,
    val seed: Int
)

object MovieStickerAnimator {
    fun resolve(title: String, mediaKey: String, accentFallback: Color): StickerSceneSignature {
        val low = title.lowercase().trim()
        val seed = abs((low + "|" + mediaKey).hashCode())

        val scene = when {
            // Horror / Ghost / Pei padam (Aval, Conjuring, Annabelle, etc.)
            listOf("aval", "pei", "ghost", "horror", "conjuring", "annabelle", "insidious", "nun", "haunted", "demon", "evil", "scream", "saw", "halloween", "chucky", "exorcist", "terrifier", "sinister", "smile", "ring", "bhooth", "stree", "kanchana", "muni", "aranmanai", "pizza", "maya", "demonte").any { low.contains(it) } ->
                CharacterSceneKind.EXPLORER_HORROR
            // Magic / Wizard
            listOf("harry potter", "fantastic beasts", "wizard", "magic", "sorcerer", "doctor strange", "witch", "hogwarts", "merlin", "oz", "spell").any { low.contains(it) } ->
                CharacterSceneKind.WIZARD_CAST
            // Robots / Transformers
            listOf("transformer", "bumblebee", "optimus", "gundam", "pacific rim", "iron man", "robocop", "terminator", "cyborg", "mech", "robot", "enthiran", "2.0", "steel", "wall-e", "big hero").any { low.contains(it) } ->
                CharacterSceneKind.TRANSFORMER_ROBOT
            // Snow / Winter / Snowman
            listOf("frozen", "snow", "snowman", "ice", "winter", "frost", "arctic", "everest", "polar", "santa", "christmas", "elf", "grinch", "olaf", "narnia", "home alone").any { low.contains(it) } ->
                CharacterSceneKind.SNOWMAN_WINTER
            // Soccer / Sports
            listOf("football", "soccer", "goal", "bigil", "messi", "ronaldo", "pele", "fifa", "shaolin soccer", "bend it", "jersey", "coach", "champion", "rocky", "creed", "dangal", "sarpatta", "sport", "cricket", "boxing", "kabbadi", "lagaan", "chak de").any { low.contains(it) } ->
                CharacterSceneKind.SOCCER_STRIKER
            // Kite / Sky / Ghibli
            listOf("kite", "up ", "fly", "wind", "sky", "ghibli", "totoro", "spirited", "weathering", "ponyo", "kiki", "howl", "dream", "paper plane", "balloon").any { low.contains(it) } ->
                CharacterSceneKind.KITE_FLYER
            // Fishing / Ocean / Water
            listOf("fish", "fishing", "jaws", "nemo", "moana", "life of pi", "cast away", "river", "lake", "ocean", "sea", "aquaman", "shark", "whale", "boat", "titanic", "water").any { low.contains(it) } ->
                CharacterSceneKind.ANGLER_FISHING
            // Spider-Man
            listOf("spider-man", "spiderman", "spider verse", "spider-verse", "venom", "web", "peter parker", "miles").any { low.contains(it) } ->
                CharacterSceneKind.HERO_WEB_SWING
            // DC / Batman / Avengers
            listOf("batman", "dark knight", "dc", "joker", "gotham", "superman", "justice league", "flash", "wonder woman", "watchmen", "avenger", "marvel", "captain america", "thor", "black panther", "x-men", "wolverine", "superhero").any { low.contains(it) } ->
                CharacterSceneKind.BAT_HERO_ROOFTOP
            // Anime / Action / Blades
            listOf("attack on titan", "aot", "demon slayer", "jujutsu", "samurai", "john wick", "kill bill", "vikram", "leo", "kaithi", "katana", "blade", "ninja", "ronin", "naruto", "bleach", "dragon ball", "matrix", "kung fu", "karate", "martial").any { low.contains(it) } ->
                CharacterSceneKind.SAMURAI_NINJA
            // Racing / Cars
            listOf("fast", "furious", "mad max", "furiosa", "cars", "ford", "ferrari", "rush", "drive", "gran turismo", "taxi", "racing", "drift", "speed", "baby driver").any { low.contains(it) } ->
                CharacterSceneKind.RACER_DRIFT
            // Space / Sci-Fi
            listOf("interstellar", "gravity", "avatar", "star wars", "jedi", "star trek", "alien", "space", "mars", "martian", "guardians", "galaxy", "odyssey", "apollo", "cosmos", "moon", "dune", "sci", "tron", "inception", "tenet", "loki").any { low.contains(it) } ->
                CharacterSceneKind.ASTRONAUT_SPACE
            // Pirates / Adventure
            listOf("pirate", "caribbean", "one piece", "ship", "treasure", "uncharted", "indiana jones", "jumanji", "island", "mummy", "jungle", "adventure", "sinbad", "jack sparrow").any { low.contains(it) } ->
                CharacterSceneKind.PIRATE_SAILOR
            // Music / Concert
            listOf("music", "whiplash", "rock", "concert", "song", "melody", "bohemian", "soul", "coco", "beat", "sing", "pitch", "guitar", "jazz", "band", "musical", "barbie").any { low.contains(it) } ->
                CharacterSceneKind.MUSICIAN_BAND
            // Detective / Thriller / Mystery
            listOf("sherlock", "knives out", "drishyam", "zodiac", "se7en", "ratsasan", "detective", "mystery", "prisoners", "murder", "clue", "gone girl", "memento", "bond", "007", "mission", "spy", "bourne", "jawan", "pathaan", "agent").any { low.contains(it) } ->
                CharacterSceneKind.DETECTIVE_CLUE
            // Dragon / Mythic / Mass Action
            listOf("dragon", "godzilla", "kong", "hobbit", "lord of the rings", "baahubali", "kgf", "salaar", "rrr", "kalki", "kingdom", "fire", "flame", "phoenix", "gladiator", "braveheart", "troy", "jurassic", "dino", "king").any { low.contains(it) } ->
                CharacterSceneKind.DRAGON_KNIGHT
            // Romance
            listOf("love", "romance", "premalu", "96", "la la land", "heart", "bride", "wedding", "kiss", "notebook", "valentine", "raagam", "kalyanam", "me before you", "sita", "dilwale").any { low.contains(it) } ->
                CharacterSceneKind.DANCER_ROMANCE
            // Comedy
            listOf("comedy", "funny", "deadpool", "minion", "despicable", "shrek", "toy story", "hangover", "mask", "superbad", "chef", "ratatouille", "inside out", "zootopia", "kung fu panda", "bean").any { low.contains(it) } ->
                CharacterSceneKind.CHEF_COMEDY
            else -> CharacterSceneKind.entries[seed % CharacterSceneKind.entries.size]
        }

        val subAction = (seed / 3) % 3

        val (c1, c2, top, bot) = when (scene) {
            CharacterSceneKind.EXPLORER_HORROR -> Quad(Color(0xFFFF3B30), Color(0xFFE2E8F0), Color(0xFF0A050B), Color(0xFF28080E))
            CharacterSceneKind.WIZARD_CAST -> Quad(Color(0xFFFFD54F), Color(0xFFA78BFA), Color(0xFF140D2E), Color(0xFF2E1B5C))
            CharacterSceneKind.TRANSFORMER_ROBOT -> Quad(Color(0xFF38BDF8), Color(0xFFFF6D00), Color(0xFF0F172A), Color(0xFF1E293B))
            CharacterSceneKind.SNOWMAN_WINTER -> Quad(Color(0xFF7DD3FC), Color(0xFFEF4444), Color(0xFF0F2942), Color(0xFF1E4E79))
            CharacterSceneKind.SOCCER_STRIKER -> Quad(Color(0xFF4ADE80), Color(0xFF38BDF8), Color(0xFF0C3B2E), Color(0xFF15803D))
            CharacterSceneKind.KITE_FLYER -> Quad(Color(0xFFFF6B6B), Color(0xFFFFD166), Color(0xFF1B5E91), Color(0xFF3B82B6))
            CharacterSceneKind.ANGLER_FISHING -> Quad(Color(0xFF7DD3FC), Color(0xFFF59E0B), Color(0xFF0C3252), Color(0xFF0369A1))
            CharacterSceneKind.HERO_WEB_SWING -> Quad(Color(0xFFEF4444), Color(0xFF60A5FA), Color(0xFF0B1120), Color(0xFF2C1020))
            CharacterSceneKind.BAT_HERO_ROOFTOP -> Quad(Color(0xFFFACC15), Color(0xFF94A3B8), Color(0xFF070B14), Color(0xFF1B2436))
            CharacterSceneKind.SAMURAI_NINJA -> Quad(Color(0xFFFF5252), Color(0xFFE2E8F0), Color(0xFF1F0A10), Color(0xFF4A131E))
            CharacterSceneKind.RACER_DRIFT -> Quad(Color(0xFFFF9100), Color(0xFF00E5FF), Color(0xFF18181B), Color(0xFF2F2418))
            CharacterSceneKind.ASTRONAUT_SPACE -> Quad(Color(0xFF7DD3FC), Color(0xFFFBBF24), Color(0xFF050816), Color(0xFF152042))
            CharacterSceneKind.PIRATE_SAILOR -> Quad(Color(0xFFFBBF24), Color(0xFF2DD4BF), Color(0xFF0D2E42), Color(0xFF164E63))
            CharacterSceneKind.MUSICIAN_BAND -> Quad(Color(0xFFE879F9), Color(0xFF38BDF8), Color(0xFF1F0B36), Color(0xFF4A125C))
            CharacterSceneKind.DETECTIVE_CLUE -> Quad(Color(0xFFFDE047), Color(0xFF93C5FD), Color(0xFF0F172A), Color(0xFF243044))
            CharacterSceneKind.DRAGON_KNIGHT -> Quad(Color(0xFFFF6E40), Color(0xFFFFD740), Color(0xFF260E09), Color(0xFF5C1E12))
            CharacterSceneKind.DANCER_ROMANCE -> Quad(Color(0xFFFF80AB), Color(0xFFFBCFE8), Color(0xFF3A1330), Color(0xFF7B265A))
            CharacterSceneKind.CHEF_COMEDY -> Quad(Color(0xFFFFD740), Color(0xFF34D399), Color(0xFF1E293B), Color(0xFF334155))
        }

        val (ff, fs, spacing, upper) = when (scene) {
            CharacterSceneKind.EXPLORER_HORROR -> Quad(FontFamily.Serif, FontStyle.Normal, 3.2f, true)
            CharacterSceneKind.WIZARD_CAST -> Quad(FontFamily.Serif, FontStyle.Normal, 1.8f, true)
            CharacterSceneKind.TRANSFORMER_ROBOT,
            CharacterSceneKind.ASTRONAUT_SPACE,
            CharacterSceneKind.RACER_DRIFT -> Quad(FontFamily.Monospace, FontStyle.Normal, 2.2f, true)
            CharacterSceneKind.DANCER_ROMANCE -> Quad(FontFamily.Serif, FontStyle.Italic, 0.8f, false)
            else -> Quad(FontFamily.SansSerif, FontStyle.Normal, 1.4f, true)
        }

        return StickerSceneSignature(
            scene = scene,
            subAction = subAction,
            primaryColor = c1,
            secondaryColor = c2,
            bgTop = top,
            bgBottom = bot,
            cycleDurationMs = listOf(3600, 4200, 4800)[(seed / 9) % 3],
            fontFamily = ff,
            fontStyle = fs,
            letterSpacingSp = spacing,
            uppercase = upper,
            variantIndex = scene.ordinal * 360 + subAction * 120 + (seed % 120),
            seed = seed
        )
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

/**
 * Clean watched-date badge sitting neatly on the RIGHT side beside the animated title card.
 */
@Composable
fun AnimatedMovieDateBadge(
    movieTitle: String,
    mediaKey: String,
    dateText: String,
    verb: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val sig = remember(movieTitle, mediaKey, accentColor) {
        MovieStickerAnimator.resolve(movieTitle, mediaKey, accentColor)
    }

    Column(
        modifier = modifier
            .widthIn(min = 84.dp, max = 122.dp)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .semantics { contentDescription = "$verb $dateText" },
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = dateText,
            color = colors.onSurface,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
        Text(
            text = verb,
            color = sig.primaryColor,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Cinematic Looping Title Card Video placed DIRECTLY where the movie name sits on the LEFT!
 * Replaces static text with a live movie-matched animated intro:
 *   - "Aval" / Horror -> Eerie fog swirls & ghost drifts out as flickering "AVAL" title card appears!
 *   - "Harry Potter" -> Wizard waves wand sparks right across to summon golden "HARRY POTTER"!
 *   - "Transformers" -> Mechanical panels & car silhouette transform while welding title card in!
 *   - "Frozen" / Snow -> Cute snowman fishes / kicks soccer / flies kite across icy card revealing title!
 *   - "AOT" / "Vikram" -> Blade slashes diagonally through mist revealing sharp title card!
 *   - "DC" / "Batman" -> Gotham spotlight beam sweeps across dark clouds to illuminate title card!
 *   - Tap to restart the intro video at any time.
 */
@Composable
fun MovieTitleCardVideo(
    movieTitle: String,
    mediaKey: String,
    posterBgStart: Color,
    posterBgEnd: Color,
    accentColor: Color,
    customCropBitmap: ImageBitmap? = null,
    modifier: Modifier = Modifier
) {
    val sig = remember(movieTitle, mediaKey, accentColor) {
        MovieStickerAnimator.resolve(movieTitle, mediaKey, accentColor)
    }
    var replaySeed by remember(mediaKey) { mutableIntStateOf(0) }

    val infinite = rememberInfiniteTransition(label = "title_vid_${sig.variantIndex}_$replaySeed")
    val t by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = sig.cycleDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "vid_t"
    )

    // Cinematic intro reveal timing:
    //   0.00..0.16 : intro atmosphere/character arrives
    //   0.16..0.52 : movie action sweeps across & reveals the title card!
    //   0.52..0.88 : title card glows boldly while subtle movie animation plays
    //   0.88..1.00 : smooth cinematic fade/reset to replay seamlessly
    val revealP = ((t - 0.14f) / 0.36f).coerceIn(0f, 1f)
    val holdFade = if (t > 0.90f) ((1f - t) / 0.10f).coerceIn(0f, 1f) else 1f
    val titleAlpha = (revealP * 1.15f).coerceIn(0.12f, 1f) * holdFade
    val horrorFlicker = if (sig.scene == CharacterSceneKind.EXPLORER_HORROR) {
        val f = sin(t * 55f)
        if (t in 0.25f..0.78f && f > 0.88f) 0.52f else 1f
    } else 1f
    val titleScale = 0.88f + 0.12f * FastOutSlowInEasing.transform(revealP)

    val displayTitle = if (sig.uppercase) movieTitle.trim().uppercase() else movieTitle.trim()

    Box(
        modifier = modifier
            .widthIn(min = 148.dp, max = 230.dp)
            .height(54.dp)
            .shadow(elevation = 6.dp, shape = RoundedCornerShape(13.dp), clip = false)
            .clip(RoundedCornerShape(13.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        blendDark(sig.bgTop, posterBgStart, 0.32f),
                        blendDark(sig.bgBottom, posterBgEnd, 0.38f)
                    )
                )
            )
            .clickable { replaySeed++ }
            .semantics { contentDescription = "$movieTitle animated title card" },
        contentAlignment = Alignment.Center
    ) {
        // Layer 1: Background cinematic atmosphere & drifting movie elements behind the title
        Canvas(modifier = Modifier.matchParentSize()) {
            drawTitleCardBackLayer(sig, size.width, size.height, t)
        }

        // Layer 2: The ACTUAL Movie Title Card (or user's manually cut poster logo!) wiping/fading in!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .graphicsLayer {
                    scaleX = titleScale
                    scaleY = titleScale
                    alpha = titleAlpha * horrorFlicker
                }
                .drawWithContent {
                    // Sweep wipe reveal synced directly to the character/action moving across the title card
                    val wipeRight = size.width * (0.2f + 0.8f * FastOutSlowInEasing.transform(revealP))
                    clipRect(left = 0f, top = 0f, right = wipeRight, bottom = size.height) {
                        this@drawWithContent.drawContent()
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (customCropBitmap != null) {
                Image(
                    bitmap = customCropBitmap,
                    contentDescription = movieTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.heightIn(min = 26.dp, max = 44.dp)
                )
            } else {
                Text(
                    text = displayTitle,
                    style = TextStyle(
                        fontFamily = sig.fontFamily,
                        fontStyle = sig.fontStyle,
                        fontWeight = FontWeight.Black,
                        fontSize = if (displayTitle.length > 14) 13.sp else if (displayTitle.length > 9) 15.5.sp else 18.sp,
                        letterSpacing = sig.letterSpacingSp.sp,
                        color = if (sig.scene == CharacterSceneKind.EXPLORER_HORROR) Color(0xFFFFE4E6) else Color.White,
                        shadow = Shadow(
                            color = sig.primaryColor.copy(alpha = 0.92f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = if (sig.scene == CharacterSceneKind.EXPLORER_HORROR) 12f else 8f
                        )
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }
        }

        // Layer 3: Foreground movie actor / ghost / wand / slash / car sweeping across the title card!
        Canvas(modifier = Modifier.matchParentSize()) {
            drawTitleCardFrontActor(sig, size.width, size.height, t)
        }

        // Crisp subtle film-frame border
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = sig.primaryColor.copy(alpha = 0.55f + 0.25f * abs(sin(t * 2 * PI).toFloat())),
                style = Stroke(width = 1.6.dp.toPx()),
                cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx())
            )
        }
    }
}

private fun blendDark(a: Color, b: Color, bWeight: Float): Color {
    val aw = 1f - bWeight
    return Color(
        red = (a.red * aw + b.red * bWeight).coerceIn(0f, 1f),
        green = (a.green * aw + b.green * bWeight).coerceIn(0f, 1f),
        blue = (a.blue * aw + b.blue * bWeight).coerceIn(0f, 1f),
        alpha = 1f
    )
}

// ---------- TITLE CARD BACK LAYER (FOG, STARS, SPOTLIGHT, RAIN, WATER) ----------

private fun DrawScope.drawTitleCardBackLayer(sig: StickerSceneSignature, w: Float, h: Float, t: Float) {
    when (sig.scene) {
        CharacterSceneKind.EXPLORER_HORROR -> {
            // Creeping red-black fog & eerie lightning flash behind "AVAL"
            val flash = if (t in 0.12f..0.16f || t in 0.54f..0.57f) 0.36f else 0f
            if (flash > 0f) drawRect(Color(0xFFFFD4D4).copy(alpha = flash))
            for (i in 0..3) {
                val fx = ((i * w * 0.34f + t * w * 0.4f) % (w + 48f)) - 24f
                val fy = h * (0.28f + (i % 2) * 0.36f)
                drawCircle(Color(0xFF991B1B).copy(alpha = 0.22f), radius = 26f, center = Offset(fx, fy))
            }
            // Faint drifting spooky eyes glowing in dark corners before reveal
            val eyeAlpha = if (t < 0.42f) (1f - t / 0.42f) * 0.7f else 0.14f
            drawCircle(Color(0xFFFF3B30).copy(alpha = eyeAlpha), radius = 2.4f, center = Offset(w * 0.12f, h * 0.3f))
            drawCircle(Color(0xFFFF3B30).copy(alpha = eyeAlpha), radius = 2.4f, center = Offset(w * 0.16f, h * 0.3f))
        }
        CharacterSceneKind.BAT_HERO_ROOFTOP,
        CharacterSceneKind.DETECTIVE_CLUE -> {
            // Sweeping spotlight cone illuminating the title card!
            val cx = w * (0.12f + t * 0.76f)
            val beam = Path().apply {
                moveTo(cx - 24f, h)
                lineTo(cx - 8f, 0f)
                lineTo(cx + 28f, 0f)
                lineTo(cx + 22f, h)
                close()
            }
            drawPath(beam, sig.primaryColor.copy(alpha = 0.18f))
        }
        CharacterSceneKind.ASTRONAUT_SPACE -> {
            for (i in 0..9) {
                val sx = ((sig.seed + i * 37) % 100) / 100f * w
                val sy = ((sig.seed + i * 53) % 90) / 100f * h + 4f
                drawCircle(Color.White.copy(alpha = 0.3f + 0.5f * abs(sin(t * 6f + i))), radius = 1.6f, center = Offset(sx, sy))
            }
        }
        CharacterSceneKind.SNOWMAN_WINTER -> {
            drawRect(Color.White.copy(alpha = 0.22f), Offset(0f, h - 8f), Size(w, 8f))
            for (i in 0..10) {
                val sx = ((sig.seed + i * 29) % 100) / 100f * w + sin(t * 6f + i) * 4f
                val sy = (t * h * 1.4f + i * 13f) % h
                drawCircle(Color.White.copy(alpha = 0.55f), radius = 1.7f, center = Offset(sx, sy))
            }
        }
        CharacterSceneKind.ANGLER_FISHING,
        CharacterSceneKind.PIRATE_SAILOR -> {
            drawRect(Color(0xFF0EA5E9).copy(alpha = 0.35f), Offset(0f, h - 12f), Size(w, 12f))
        }
        CharacterSceneKind.SOCCER_STRIKER -> {
            drawRect(Color(0xFF22C55E).copy(alpha = 0.32f), Offset(0f, h - 10f), Size(w, 10f))
        }
        else -> {
            // Subtle warm atmospheric pulse
            drawCircle(
                color = sig.primaryColor.copy(alpha = 0.14f + 0.08f * sin(t * 2 * PI).toFloat()),
                radius = h * 0.85f,
                center = Offset(w * (0.2f + t * 0.6f), h * 0.5f)
            )
        }
    }
}

// ---------- TITLE CARD FRONT ACTORS (GHOST, WAND, CAR->ROBOT, SNOWMAN, BALL, KITE, BLADE, WEB) ----------

private fun DrawScope.drawTitleCardFrontActor(sig: StickerSceneSignature, w: Float, h: Float, t: Float) {
    val sweepX = w * (0.04f + 0.92f * t)
    val c1 = sig.primaryColor
    val c2 = sig.secondaryColor

    when (sig.scene) {
        CharacterSceneKind.EXPLORER_HORROR -> {
            // Ghost ("pei") floats eerily across the title card trailing misty wisps & red ember eyes!
            val gx = w * (0.08f + t * 0.88f)
            val gy = h * 0.5f + sin(t * 4 * PI).toFloat() * 7f
            val ghostAlpha = if (t < 0.72f) (1f - t * 0.35f) * 0.85f else ((1f - t) / 0.28f) * 0.55f
            // Translucent eerie ghostly cloak
            drawCircle(Color(0xFFF1F5F9).copy(alpha = ghostAlpha * 0.45f), radius = 16f, center = Offset(gx, gy))
            drawCircle(Color(0xFFF8FAFC).copy(alpha = ghostAlpha), radius = 9.5f, center = Offset(gx, gy - 4f))
            val skirt = Path().apply {
                moveTo(gx - 9.5f, gy - 4f)
                lineTo(gx - 12f, gy + 11f)
                lineTo(gx - 4f, gy + 7f)
                lineTo(gx + 2f, gy + 12f)
                lineTo(gx + 8f, gy + 7f)
                lineTo(gx + 11f, gy + 11f)
                lineTo(gx + 9.5f, gy - 4f)
                close()
            }
            drawPath(skirt, Color(0xFFE2E8F0).copy(alpha = ghostAlpha))
            // Glowing haunting eyes!
            drawCircle(Color(0xFFFF1744).copy(alpha = ghostAlpha), radius = 1.9f, center = Offset(gx + 1.5f, gy - 5f))
            drawCircle(Color(0xFFFF1744).copy(alpha = ghostAlpha), radius = 1.9f, center = Offset(gx + 5.5f, gy - 5f))
            // Trailing mist wisps behind the ghost
            for (i in 1..4) {
                drawCircle(
                    Color(0xFFFF3B30).copy(alpha = (ghostAlpha * 0.25f) / i),
                    radius = 5f + i * 2f,
                    center = Offset(gx - i * 11f, gy + sin(t * 8f + i) * 3f)
                )
            }
        }

        CharacterSceneKind.WIZARD_CAST -> {
            // Wand tip sweeping sparks across revealing the magical title card!
            val wy = h * 0.5f - sin(t * PI * 2.5).toFloat() * 12f
            drawLine(Color(0xFFD97706), Offset(sweepX - 18f, wy + 12f), Offset(sweepX, wy), strokeWidth = 2.6f, cap = StrokeCap.Round)
            drawCircle(Color(0xFFFFF59D), radius = 5f, center = Offset(sweepX, wy))
            for (i in 0..5) {
                val sx = sweepX - i * 10f
                val sy = wy + sin(t * 14f + i) * 8f
                drawCircle(if (i % 2 == 0) c1 else c2, radius = (3.2f - i * 0.3f).coerceAtLeast(1.2f), center = Offset(sx, sy))
            }
        }

        CharacterSceneKind.TRANSFORMER_ROBOT -> {
            // Car/mecha panels sliding & welding blue energy spark directly across the title!
            val weldX = w * (0.1f + 0.8f * t)
            drawLine(c1, Offset(weldX, 3f), Offset(weldX, h - 3f), strokeWidth = 2.5f)
            drawRoundRect(c2.copy(alpha = 0.8f), Offset(weldX - 8f, h * 0.34f), Size(16f, h * 0.32f), CornerRadius(3f, 3f))
            drawCircle(Color.White, radius = 4f, center = Offset(weldX, h * 0.5f))
        }

        CharacterSceneKind.SNOWMAN_WINTER -> {
            // Little Snowman waddling across the title card edge (fishing / soccer / kite)
            val smX = w * (0.08f + t * 0.84f)
            val gy = h - 5f
            drawCircle(Color.White, radius = 6.5f, center = Offset(smX, gy - 5f))
            drawCircle(Color.White, radius = 4.5f, center = Offset(smX, gy - 13f))
            drawCircle(Color.White, radius = 3.2f, center = Offset(smX, gy - 19f))
            drawLine(c2, Offset(smX - 4f, gy - 16f), Offset(smX + 4f, gy - 16f), strokeWidth = 2f)
            drawLine(Color(0xFFFF7043), Offset(smX + 2f, gy - 19f), Offset(smX + 6f, gy - 18.5f), strokeWidth = 1.6f)
            if (sig.subAction == 0) {
                drawLine(Color(0xFFD97706), Offset(smX + 4f, gy - 14f), Offset(smX + 18f, gy - 22f), strokeWidth = 1.5f)
                drawLine(Color.White, Offset(smX + 18f, gy - 22f), Offset(smX + 20f, gy - 4f), strokeWidth = 1f)
            } else if (sig.subAction == 1) {
                drawCircle(Color.White, radius = 3.2f, center = Offset(smX + 14f, gy - 3f - abs(sin(t * 14f)) * 12f))
            } else {
                drawLine(Color.White, Offset(smX + 4f, gy - 14f), Offset(smX + 18f, 10f), strokeWidth = 1f)
                drawCircle(c2, radius = 3.8f, center = Offset(smX + 18f, 10f))
            }
        }

        CharacterSceneKind.SOCCER_STRIKER -> {
            val bx = sweepX
            val by = h - 8f - abs(sin(t * 3 * PI).toFloat()) * (h * 0.56f)
            drawCircle(Color.White, radius = 5.2f, center = Offset(bx, by))
            drawCircle(Color(0xFF0F172A), radius = 1.8f, center = Offset(bx + 1.5f, by - 1f))
        }

        CharacterSceneKind.KITE_FLYER -> {
            val kx = sweepX
            val ky = 16f + sin(t * 6 * PI).toFloat() * 7f
            drawLine(Color.White.copy(alpha = 0.7f), Offset((kx - 26f).coerceAtLeast(4f), h - 4f), Offset(kx, ky + 5f), strokeWidth = 1.1f)
            val kite = Path().apply {
                moveTo(kx, ky - 6f); lineTo(kx + 6f, ky); lineTo(kx, ky + 6f); lineTo(kx - 6f, ky); close()
            }
            drawPath(kite, c1)
        }

        CharacterSceneKind.ANGLER_FISHING -> {
            val fx = sweepX
            val fy = h - 10f - sin(t * 2 * PI).toFloat() * 20f
            drawOval(c1, Offset(fx - 7f, fy - 4f), Size(14f, 8f))
        }

        CharacterSceneKind.HERO_WEB_SWING -> {
            val hy = h * 0.58f - sin(t * PI).toFloat() * 14f
            drawLine(Color.White.copy(alpha = 0.85f), Offset(w * 0.5f, 0f), Offset(sweepX, hy), strokeWidth = 1.4f)
            drawCircle(c1, radius = 5.2f, center = Offset(sweepX, hy))
        }

        CharacterSceneKind.SAMURAI_NINJA -> {
            if (t in 0.14f..0.72f) {
                val sp = ((t - 0.14f) / 0.58f)
                drawLine(
                    color = Color.White.copy(alpha = (1f - sp).coerceIn(0f, 1f)),
                    start = Offset(w * 0.08f, h * 0.86f),
                    end = Offset(w * (0.12f + 0.84f * sp), h * (0.86f - 0.72f * sp)),
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round
                )
            }
        }

        CharacterSceneKind.RACER_DRIFT -> {
            drawCircle(Color.White.copy(alpha = 0.35f), radius = 5f, center = Offset(sweepX - 16f, h - 7f))
            drawLine(c2, Offset(sweepX - 10f, h - 7f), Offset(sweepX - 24f, h - 7f), strokeWidth = 2.8f, cap = StrokeCap.Round)
            drawRoundRect(c1, Offset(sweepX - 10f, h - 12f), Size(20f, 7f), CornerRadius(3f, 3f))
        }

        CharacterSceneKind.DRAGON_KNIGHT -> {
            for (i in 0..4) {
                val fx = sweepX - i * 8f
                val fy = h * 0.52f + sin(t * 16f + i) * 6f
                drawCircle(if (i % 2 == 0) c2 else c1, radius = (4.5f - i * 0.6f).coerceAtLeast(1.5f), center = Offset(fx, fy))
            }
        }

        CharacterSceneKind.DANCER_ROMANCE -> {
            for (i in 0..3) {
                val px = ((sig.seed + i * 31) % 90 + 5) / 100f * w
                val py = h - ((t * h + i * 16f) % h)
                drawCircle(c1.copy(alpha = 0.7f), radius = 3.2f, center = Offset(px - 1.5f, py))
                drawCircle(c1.copy(alpha = 0.7f), radius = 3.2f, center = Offset(px + 1.5f, py))
            }
        }

        CharacterSceneKind.CHEF_COMEDY -> {
            for (i in 0..5) {
                val cx = ((sig.seed + i * 27) % 92 + 4) / 100f * w
                val cy = (t * h * 1.2f + i * 12f) % h
                drawCircle(if (i % 2 == 0) c1 else c2, radius = 2.6f, center = Offset(cx, cy))
            }
        }

        CharacterSceneKind.MUSICIAN_BAND -> {
            for (i in 0..4) {
                val barH = 6f + abs(sin(t * 12f + i * 1.1f)) * 18f
                drawLine(if (i % 2 == 0) c1 else c2, Offset(12f + i * 7f, h - 5f), Offset(12f + i * 7f, h - 5f - barH), strokeWidth = 3f, cap = StrokeCap.Round)
            }
        }

        CharacterSceneKind.PIRATE_SAILOR -> {
            val sy = h - 12f + sin(t * 6 * PI).toFloat() * 2f
            drawRect(Color(0xFF78350F), Offset(sweepX - 10f, sy - 4f), Size(20f, 6f))
            drawLine(Color(0xFFFEF3C7), Offset(sweepX, sy - 4f), Offset(sweepX, sy - 16f), strokeWidth = 2f)
        }

        CharacterSceneKind.ASTRONAUT_SPACE -> {
            drawCircle(c2, radius = 4f, center = Offset(sweepX, h * 0.25f + sin(t * 4f) * 6f))
        }

        CharacterSceneKind.BAT_HERO_ROOFTOP,
        CharacterSceneKind.DETECTIVE_CLUE -> {
            drawCircle(c1.copy(alpha = 0.7f), radius = 4f, center = Offset(sweepX, h * 0.5f), style = Stroke(1.8f))
        }
    }
}
