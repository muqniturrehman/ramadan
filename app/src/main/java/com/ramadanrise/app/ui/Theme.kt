package com.ramadanrise.app.ui

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.ramadanrise.app.R
import androidx.core.view.WindowCompat
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.ThemeId
import com.ramadanrise.app.core.Tier

/**
 * Three looks, each from a real place in Pakistan's Islamic art. Flat colours only: depth comes from frames,
 * arches, rulings and tiles, never from gradients.
 *
 * - Sandstone: the Badshahi Mosque at night. Carved red sandstone, white marble inlay and lamplight. Dark.
 * - Mushaf: an illuminated Quran page. Paper, gold leaf, lapis, vermilion and malachite. Light.
 * - Kashi: Lahore's glazed tiles (Wazir Khan Mosque). Cobalt, turquoise and saffron on white glaze. Light.
 *
 * Every screen reads colours through [RiseColors], whose names are the roles they play in Sandstone:
 * [RiseColors.Night] is "the page", [RiseColors.Gold] "the accent", [RiseColors.NightDeep] "the niche, and the
 * ink on an accent button". A light theme fills the same roles with its own colours.
 */
@Immutable
class Palette(
    val id: ThemeId,
    val light: Boolean,
    /** The page. */
    val night: Color,
    /** Niches, the tab bar, and the text on an accent button. */
    val nightDeep: Color,
    val card: Color,
    /** Raised or pressed panels, idle chips. */
    val cardHigh: Color,
    /** An empty mark or an unlit shape. */
    val cardTop: Color,
    val stroke: Color,
    /** Inlay lines and rulings in frames. */
    val line: Color,
    /** The accent: actions, progress, the one highlight per screen. */
    val gold: Color,
    val dawn: Color,
    val rose: Color,
    val mint: Color,
    val sky: Color,
    val text: Color,
    val dim: Color,
    val muted: Color,
    /** Frames, stars and dividers. */
    val ornament: Color,
    /** A lit lamp, a kept fast. [litEdge] outlines it where the page is light. */
    val lit: Color,
    val litEdge: Color,
    /** Small capitals over a block. */
    val inscription: Color,
    /** The second colour of a pattern (jaali, tile crosses). */
    val pattern: Color,
    val moonLit: Color,
    val moonShade: Color,
    /** Badge tiers, bronze to diamond, readable on this page. */
    val tiers: List<Color>,
    val scrim: Color,
)

object Palettes {
    val Sandstone = Palette(
        id = ThemeId.SANDSTONE, light = false,
        night = Color(0xFF331610), nightDeep = Color(0xFF26100B), card = Color(0xFF4A2116),
        cardHigh = Color(0xFF5A2A1C), cardTop = Color(0xFF6E3A27),
        stroke = Color(0x33EFE6D6), line = Color(0x8CEFE6D6),
        gold = Color(0xFFE0B15A), dawn = Color(0xFFE0915E), rose = Color(0xFFF09A80), mint = Color(0xFF8DBE97), sky = Color(0xFFBCC8D4),
        text = Color(0xFFEFE6D6), dim = Color(0xFFCDB4A0), muted = Color(0xFFB09682),
        ornament = Color(0xFFE0B15A), lit = Color(0xFFE0B15A), litEdge = Color(0xFFE0B15A),
        inscription = Color(0xFFE0B15A), pattern = Color(0xFFEFE6D6),
        moonLit = Color(0xFFEFE6D6), moonShade = Color(0xFF26100B),
        tiers = listOf(Color(0xFFC98A5E), Color(0xFFD4D7DD), Color(0xFFE0B15A), Color(0xFF9FD3CC)),
        scrim = Color(0xCC1A0905),
    )

    /** Paper and gold leaf. Lapis for actions, vermilion for headings, malachite for what's done. */
    val Mushaf = Palette(
        id = ThemeId.MUSHAF, light = true,
        night = Color(0xFFF1E7D1), nightDeep = Color(0xFFFCF8EE), card = Color(0xFFF8F1E1),
        cardHigh = Color(0xFFE9DDC2), cardTop = Color(0xFFD6C6A2),
        stroke = Color(0x2E1F1A14), line = Color(0xB3A47F2C),
        gold = Color(0xFF1E3A6E), dawn = Color(0xFFA0541A), rose = Color(0xFFA8362A), mint = Color(0xFF2E6A4C), sky = Color(0xFF4F6A8F),
        text = Color(0xFF1F1A14), dim = Color(0xFF5A4D3B), muted = Color(0xFF6E604B),
        ornament = Color(0xFFA47F2C), lit = Color(0xFFB8913A), litEdge = Color(0xFF7D5F1E),
        inscription = Color(0xFFA8362A), pattern = Color(0xFF1E3A6E),
        moonLit = Color(0xFFB8913A), moonShade = Color(0xFFEFE4CB),
        tiers = listOf(Color(0xFF8E5A2E), Color(0xFF5E6773), Color(0xFF7D5F1E), Color(0xFF236E71)),
        scrim = Color(0x991F1A14),
    )

    /** White glaze and cobalt. Turquoise in the pattern, saffron for what's lit, leaf green for what's done. */
    val Kashi = Palette(
        id = ThemeId.KASHI, light = true,
        night = Color(0xFFF3F1EA), nightDeep = Color(0xFFFFFFFF), card = Color(0xFFFCFBF7),
        cardHigh = Color(0xFFE6E9F1), cardTop = Color(0xFFC9D0DD),
        stroke = Color(0x2914213D), line = Color(0x8C1D3C8F),
        gold = Color(0xFF1D3C8F), dawn = Color(0xFF9A5B0C), rose = Color(0xFFB0301F), mint = Color(0xFF2F7A4A), sky = Color(0xFF137284),
        text = Color(0xFF14213D), dim = Color(0xFF4A5670), muted = Color(0xFF5C6680),
        ornament = Color(0xFF1D3C8F), lit = Color(0xFFE3A02F), litEdge = Color(0xFF9A5B0C),
        inscription = Color(0xFF1D3C8F), pattern = Color(0xFF1E9BB0),
        moonLit = Color(0xFFE3A02F), moonShade = Color(0xFFE6E9F1),
        tiers = listOf(Color(0xFF8E5A2E), Color(0xFF5E6773), Color(0xFF7D5F1E), Color(0xFF137284)),
        scrim = Color(0x9914213D),
    )

    fun of(id: ThemeId): Palette = when (id) {
        ThemeId.SANDSTONE -> Sandstone
        ThemeId.MUSHAF -> Mushaf
        ThemeId.KASHI -> Kashi
    }
}

/**
 * The colours of the look in use, by role. [current] is set from the settings before the app composes (and the
 * whole screen is rebuilt when it changes), so drawing code and share images can read it too.
 */
object RiseColors {
    @Volatile
    var current: Palette = Palettes.Sandstone

    val Night: Color get() = current.night
    val NightDeep: Color get() = current.nightDeep
    val Card: Color get() = current.card
    val CardHigh: Color get() = current.cardHigh
    val CardTop: Color get() = current.cardTop
    val Stroke: Color get() = current.stroke
    val Line: Color get() = current.line
    val Gold: Color get() = current.gold
    val Dawn: Color get() = current.dawn
    val Rose: Color get() = current.rose
    val Mint: Color get() = current.mint
    val Sky: Color get() = current.sky
    val Text: Color get() = current.text
    val Dim: Color get() = current.dim
    val Muted: Color get() = current.muted
    val Ornament: Color get() = current.ornament
    val Lit: Color get() = current.lit
    val LitEdge: Color get() = current.litEdge
    val Inscription: Color get() = current.inscription
    val Pattern: Color get() = current.pattern
    val MoonLit: Color get() = current.moonLit
    val MoonShade: Color get() = current.moonShade
    val theme: ThemeId get() = current.id
    val light: Boolean get() = current.light
}

/** A badge tier's colour in the look in use. */
fun tierColor(t: Tier): Color = RiseColors.current.tiers[t.ordinal]

// ------------------------------------------------------------------- fonts

/** A look's Latin faces. Scales even out their different x-heights so text keeps the same weight on the page. */
class ThemeFonts(val heading: FontFamily, val body: FontFamily, val headingScale: Float = 1f, val bodyScale: Float = 1f)

private val sandstoneFonts = ThemeFonts(
    // Marcellus: letters cut in stone, for headings and numbers. One weight, so bold is never faked.
    heading = FontFamily(Font(R.font.marcellus_regular)),
    // Alegreya Sans: a warm humanist sans for body text.
    body = FontFamily(
        Font(R.font.alegreya_sans_regular, FontWeight.Normal),
        Font(R.font.alegreya_sans_medium, FontWeight.Medium),
        Font(R.font.alegreya_sans_bold, FontWeight.Bold),
        Font(R.font.alegreya_sans_italic, FontWeight.Normal, FontStyle.Italic),
    ),
)

/** Markazi Text: a book face from the same designer as Gulzar, so English and Urdu sit together on the page. */
private val mushafFonts = ThemeFonts(
    heading = FontFamily(Font(R.font.markazi_semibold, FontWeight.Normal), Font(R.font.markazi_semibold, FontWeight.Bold)),
    body = FontFamily(
        Font(R.font.markazi_regular, FontWeight.Normal),
        Font(R.font.markazi_medium, FontWeight.Medium),
        Font(R.font.markazi_semibold, FontWeight.Bold),
    ),
    headingScale = 1.1f,
    bodyScale = 1.17f,
)

/** Reem Kufi, like tile inscriptions, for headings and numbers; Readex Pro for text. */
private val kashiFonts = ThemeFonts(
    heading = FontFamily(Font(R.font.reem_kufi_medium, FontWeight.Normal), Font(R.font.reem_kufi_semibold, FontWeight.Bold)),
    body = FontFamily(
        Font(R.font.readex_pro_regular, FontWeight.Normal),
        Font(R.font.readex_pro_medium, FontWeight.Medium),
        Font(R.font.readex_pro_semibold, FontWeight.Bold),
    ),
    headingScale = 0.95f,
    bodyScale = 0.9f,
)

fun fontsFor(id: ThemeId): ThemeFonts = when (id) {
    ThemeId.SANDSTONE -> sandstoneFonts
    ThemeId.MUSHAF -> mushafFonts
    ThemeId.KASHI -> kashiFonts
}

/** Headings and numbers in the look in use. */
val HeadingFont: FontFamily get() = fontsFor(RiseColors.theme).heading

/** Body text in the look in use. */
val BodyFont: FontFamily get() = fontsFor(RiseColors.theme).body

/** Amiri: classical Naskh for Quranic Arabic and duas. */
val Amiri = FontFamily(Font(R.font.amiri_regular))

/** Gulzar: Nastaliq, the way Urdu is written and read. Android has no Nastaliq of its own. */
val Gulzar = FontFamily(Font(R.font.gulzar_regular))

private val centred = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

private fun display(f: ThemeFonts, size: Float, line: Float = 1.15f, spacing: TextUnit = 0.sp) = TextStyle(
    fontFamily = f.heading,
    fontWeight = FontWeight.Normal,
    fontSynthesis = FontSynthesis.None,
    fontSize = (size * f.headingScale).sp,
    lineHeight = line.em,
    letterSpacing = spacing,
    lineHeightStyle = centred,
)

private fun body(f: ThemeFonts, size: Float, weight: FontWeight = FontWeight.Normal, line: Float = 1.36f) = TextStyle(
    fontFamily = f.body,
    fontWeight = weight,
    fontSize = (size * f.bodyScale).sp,
    lineHeight = line.em,
    lineHeightStyle = centred,
)

private fun typographyEn(f: ThemeFonts) = Typography(
    displayLarge = display(f, 56f, 1.05f),
    displayMedium = display(f, 44f, 1.08f),
    displaySmall = display(f, 36f, 1.1f),
    headlineLarge = display(f, 32f),
    headlineMedium = display(f, 28f),
    headlineSmall = display(f, 25f),
    titleLarge = display(f, 22f, 1.2f),
    titleMedium = display(f, 19.5f, 1.25f),
    titleSmall = body(f, 15.5f, FontWeight.Bold, 1.3f),
    bodyLarge = body(f, 17.5f),
    bodyMedium = body(f, 16f),
    bodySmall = body(f, 14.5f, line = 1.34f),
    labelLarge = body(f, 15.5f, FontWeight.Medium, 1.25f),
    labelMedium = body(f, 14f, FontWeight.Medium, 1.25f),
    labelSmall = body(f, 12.5f, FontWeight.Medium, 1.25f),
)

/**
 * Urdu in Gulzar Nastaliq, in every look. Its letters climb and fall far more than Latin ones, so every style gets
 * a tall line, set in em so text that changes its own size keeps the room it needs.
 */
private fun nastaliq(size: Float, line: Float = 1.9f) = TextStyle(
    fontFamily = Gulzar,
    fontWeight = FontWeight.Normal,
    fontSynthesis = FontSynthesis.None,
    fontSize = size.sp,
    lineHeight = line.em,
    lineHeightStyle = centred,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

private val typographyUr = Typography(
    displayLarge = nastaliq(44f, 1.7f),
    displayMedium = nastaliq(36f, 1.7f),
    displaySmall = nastaliq(30f, 1.75f),
    headlineLarge = nastaliq(27f, 1.8f),
    headlineMedium = nastaliq(24f, 1.8f),
    headlineSmall = nastaliq(22f, 1.8f),
    titleLarge = nastaliq(20f, 1.8f),
    titleMedium = nastaliq(18f, 1.85f),
    titleSmall = nastaliq(15.5f),
    bodyLarge = nastaliq(16.5f),
    bodyMedium = nastaliq(15.5f),
    bodySmall = nastaliq(14f),
    labelLarge = nastaliq(14.5f, 1.8f),
    labelMedium = nastaliq(13.5f, 1.8f),
    labelSmall = nastaliq(12.5f, 1.8f),
)

private val typographyCache = HashMap<ThemeId, Typography>()

fun typographyFor(lang: Lang, theme: ThemeId = RiseColors.theme): Typography =
    if (lang == Lang.UR) typographyUr else typographyCache.getOrPut(theme) { typographyEn(fontsFor(theme)) }

/** Countdowns: the look's heading face, in both languages. */
val CountdownStyle: TextStyle
    get() {
        val f = fontsFor(RiseColors.theme)
        return TextStyle(
            fontFamily = f.heading,
            fontSynthesis = FontSynthesis.None,
            fontSize = (54 * f.headingScale).sp,
            lineHeight = 1.05.em,
            fontFeatureSettings = "tnum",
            letterSpacing = 0.5.sp,
            lineHeightStyle = centred,
        )
    }

/** Small capitals over a block, like an inscription band. Urdu has no capitals, so it gets a plain label. */
fun eyebrowStyle(lang: Lang): TextStyle =
    if (lang == Lang.UR) nastaliq(13.5f, 1.8f)
    else display(fontsFor(RiseColors.theme), 12.5f, 1.25f, spacing = 1.6.sp)

private fun schemeFor(p: Palette): ColorScheme {
    return if (p.light) lightColorScheme(
        primary = p.gold, onPrimary = p.nightDeep, primaryContainer = p.cardHigh, onPrimaryContainer = p.gold,
        secondary = p.mint, onSecondary = p.nightDeep, secondaryContainer = p.cardHigh, onSecondaryContainer = p.text,
        tertiary = p.mint, onTertiary = p.nightDeep,
        background = p.night, onBackground = p.text, surface = p.card, onSurface = p.text,
        surfaceVariant = p.cardHigh, onSurfaceVariant = p.dim,
        surfaceContainerLowest = p.nightDeep, surfaceContainerLow = p.card, surfaceContainer = p.card,
        surfaceContainerHigh = p.card, surfaceContainerHighest = p.cardHigh, surfaceTint = Color.Transparent,
        inverseSurface = p.text, inverseOnSurface = p.nightDeep, outline = p.muted, outlineVariant = p.stroke,
        error = p.rose, onError = p.nightDeep, scrim = p.scrim,
    ) else darkColorScheme(
        primary = p.gold, onPrimary = p.nightDeep, primaryContainer = p.cardHigh, onPrimaryContainer = p.gold,
        secondary = p.mint, onSecondary = p.nightDeep, secondaryContainer = p.cardHigh, onSecondaryContainer = p.text,
        tertiary = p.mint, onTertiary = p.nightDeep,
        background = p.night, onBackground = p.text, surface = p.card, onSurface = p.text,
        surfaceVariant = p.cardHigh, onSurfaceVariant = p.dim,
        surfaceContainerLowest = p.nightDeep, surfaceContainerLow = p.card, surfaceContainer = p.card,
        surfaceContainerHigh = p.card, surfaceContainerHighest = p.cardHigh, surfaceTint = Color.Transparent,
        inverseSurface = p.text, inverseOnSurface = p.nightDeep, outline = p.muted, outlineVariant = p.stroke,
        error = p.rose, onError = p.nightDeep, scrim = p.scrim,
    )
}

/** Cut stone, paper and tile: corners are barely softened. */
private val shapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(3.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(6.dp),
)

/**
 * Applies a look. It sets [RiseColors.current] before anything below reads it; callers that let the look change
 * wrap this in key(theme) so the whole screen is rebuilt with the new colours.
 */
@Composable
fun RiseTheme(lang: Lang = Lang.EN, theme: ThemeId = RiseColors.theme, content: @Composable () -> Unit) {
    val palette = Palettes.of(theme)
    RiseColors.current = palette
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = palette.light
                isAppearanceLightNavigationBars = palette.light
            }
        }
    }
    MaterialTheme(colorScheme = schemeFor(palette), typography = typographyFor(lang, theme), shapes = shapes, content = content)
}
