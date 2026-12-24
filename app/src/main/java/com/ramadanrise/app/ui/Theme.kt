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
 * Three looks, each from a real place in Pakistan's Islamic art. Flat colours only, no gradients, glows or heavy
 * shadows. Each look has two accents: [RiseColors.Tap] for everything tappable and [RiseColors.Progress] for
 * what is done. Ornament stays faint, behind the countdown, and is never tappable.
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
    /** The tab bar. */
    val nav: Color,
    /** Bottom sheets and dialogs. */
    val sheet: Color,
    /** Fills bars, ticks and the 30-day chain. Never text, never tappable. */
    val progress: Color,
    /** Text on a filled button. */
    val onTap: Color,
    /** Faint ornament lines behind the countdown. */
    val deco: Color,
    /** Dividers. [hairline2] is the stronger one, for outlines of empty marks. */
    val hairline: Color,
    val hairline2: Color,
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
        scrim = Color(0xBD140805),
        nav = Color(0xFF2A120D), sheet = Color(0xFF4A2116), progress = Color(0xFF8DBE97), onTap = Color(0xFF26100B),
        deco = Color(0x1AEFE6D6), hairline = Color(0x29EFE6D6), hairline2 = Color(0x4DEFE6D6),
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
        scrim = Color(0x8C1F1A14),
        nav = Color(0xFFFAF4E6), sheet = Color(0xFFFCF8EE), progress = Color(0xFF9C7A2A), onTap = Color(0xFFFCF8EE),
        deco = Color(0x73A47F2C), hairline = Color(0x241F1A14), hairline2 = Color(0x471F1A14),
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
        scrim = Color(0x8C14213D),
        nav = Color(0xFFFFFFFF), sheet = Color(0xFFFFFFFF), progress = Color(0xFF137284), onTap = Color(0xFFFFFFFF),
        deco = Color(0x2614213D), hairline = Color(0x2114213D), hairline2 = Color(0x4214213D),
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
    /** The one colour that means "you can tap this": buttons, links, the active tab. Same as [Gold]. */
    val Tap: Color get() = current.gold
    val OnTap: Color get() = current.onTap
    val Progress: Color get() = current.progress
    val Nav: Color get() = current.nav
    val Sheet: Color get() = current.sheet
    val Deco: Color get() = current.deco
    val Hairline: Color get() = current.hairline
    val Hairline2: Color get() = current.hairline2
    val Scrim: Color get() = current.scrim
    val theme: ThemeId get() = current.id
    val light: Boolean get() = current.light
}

/** A badge tier's colour in the look in use. */
fun tierColor(t: Tier): Color = RiseColors.current.tiers[t.ordinal]

// ------------------------------------------------------------------- fonts

/**
 * A look's one font family and its three text sizes: [big] for the countdown and big numbers, [title] for
 * headings, [body] for everything else, buttons and tab labels included. Weights: [semi] for headings and links,
 * [bold] for button labels.
 */
class ThemeFonts(
    val family: FontFamily,
    val big: Float,
    val title: Float,
    val body: Float,
    val semi: FontWeight,
    val bold: FontWeight,
    val bodyLine: Float,
    val titleLine: Float,
) {
    /** Kept for drawing code that asks for a heading face: it is the same family now. */
    val heading: FontFamily get() = family
}

/** Alegreya Sans: a warm humanist sans. */
private val sandstoneFonts = ThemeFonts(
    family = FontFamily(
        Font(R.font.alegreya_sans_regular, FontWeight.Normal),
        Font(R.font.alegreya_sans_medium, FontWeight.Medium),
        Font(R.font.alegreya_sans_bold, FontWeight.Bold),
        Font(R.font.alegreya_sans_italic, FontWeight.Normal, FontStyle.Italic),
    ),
    big = 48f, title = 21f, body = 17f, semi = FontWeight.Medium, bold = FontWeight.Bold, bodyLine = 1.4f, titleLine = 1.25f,
)

/** Markazi Text: a book face from the same designer as Gulzar, so English and Urdu sit together on the page. */
private val mushafFonts = ThemeFonts(
    family = FontFamily(
        Font(R.font.markazi_regular, FontWeight.Normal),
        Font(R.font.markazi_medium, FontWeight.Medium),
        Font(R.font.markazi_semibold, FontWeight.SemiBold),
    ),
    big = 54f, title = 24f, body = 19f, semi = FontWeight.SemiBold, bold = FontWeight.SemiBold, bodyLine = 1.35f, titleLine = 1.2f,
)

/** Readex Pro: clear and even, at home beside tile inscriptions. */
private val kashiFonts = ThemeFonts(
    family = FontFamily(
        Font(R.font.readex_pro_regular, FontWeight.Normal),
        Font(R.font.readex_pro_medium, FontWeight.Medium),
        Font(R.font.readex_pro_semibold, FontWeight.SemiBold),
    ),
    big = 44f, title = 20f, body = 16f, semi = FontWeight.Medium, bold = FontWeight.SemiBold, bodyLine = 1.45f, titleLine = 1.25f,
)

/** Gulzar: Nastaliq, the way Urdu is written and read. Android has no Nastaliq of its own. One weight only. */
val Gulzar = FontFamily(Font(R.font.gulzar_regular))

private val urduFonts = ThemeFonts(
    family = Gulzar,
    big = 46f, title = 24f, body = 19f, semi = FontWeight.Normal, bold = FontWeight.Normal, bodyLine = 1.75f, titleLine = 1.6f,
)

fun fontsFor(id: ThemeId): ThemeFonts = when (id) {
    ThemeId.SANDSTONE -> sandstoneFonts
    ThemeId.MUSHAF -> mushafFonts
    ThemeId.KASHI -> kashiFonts
}

/** The fonts the screen uses: Gulzar for Urdu in every look, else the look's own family. */
fun textFontsFor(lang: Lang, id: ThemeId = RiseColors.theme): ThemeFonts = if (lang == Lang.UR) urduFonts else fontsFor(id)

/** The look's family. Numbers use it in both languages. */
val HeadingFont: FontFamily get() = fontsFor(RiseColors.theme).family

/** The look's family. */
val BodyFont: FontFamily get() = fontsFor(RiseColors.theme).family

/** Amiri: classical Naskh for Quranic Arabic and duas. */
val Amiri = FontFamily(Font(R.font.amiri_regular))

private val centred = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

private fun style(f: ThemeFonts, size: Float, weight: FontWeight, line: Float) = TextStyle(
    fontFamily = f.family,
    fontWeight = weight,
    fontSynthesis = FontSynthesis.None,
    fontSize = size.sp,
    lineHeight = line.em,
    lineHeightStyle = centred,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

/** Every Material slot maps to one of the three sizes, so no screen can add a fourth. */
private fun typographyOf(f: ThemeFonts): Typography {
    val big = style(f, f.big, f.semi, if (f === urduFonts) 1.5f else 1.1f)
    val title = style(f, f.title, f.semi, f.titleLine)
    val body = style(f, f.body, FontWeight.Normal, f.bodyLine)
    val label = style(f, f.body, f.semi, f.bodyLine)
    return Typography(
        displayLarge = big, displayMedium = big, displaySmall = big,
        headlineLarge = big, headlineMedium = big, headlineSmall = title,
        titleLarge = title, titleMedium = title, titleSmall = title,
        bodyLarge = body, bodyMedium = body, bodySmall = body,
        labelLarge = label, labelMedium = label, labelSmall = label,
    )
}

private val typographyCache = HashMap<Pair<Lang, ThemeId>, Typography>()

fun typographyFor(lang: Lang, theme: ThemeId = RiseColors.theme): Typography =
    typographyCache.getOrPut(lang to theme) { typographyOf(textFontsFor(lang, theme)) }

/** Countdowns and big numbers: the look's family at the big size, with figures of equal width. */
val CountdownStyle: TextStyle
    get() {
        val f = fontsFor(RiseColors.theme)
        return TextStyle(
            fontFamily = f.family,
            fontWeight = f.semi,
            fontSynthesis = FontSynthesis.None,
            fontSize = f.big.sp,
            lineHeight = 1.1.em,
            fontFeatureSettings = "tnum",
            lineHeightStyle = centred,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        )
    }

private fun schemeFor(p: Palette): ColorScheme {
    return if (p.light) lightColorScheme(
        primary = p.gold, onPrimary = p.nightDeep, primaryContainer = p.cardHigh, onPrimaryContainer = p.gold,
        secondary = p.mint, onSecondary = p.nightDeep, secondaryContainer = p.cardHigh, onSecondaryContainer = p.text,
        tertiary = p.mint, onTertiary = p.nightDeep,
        background = p.night, onBackground = p.text, surface = p.card, onSurface = p.text,
        surfaceVariant = p.cardHigh, onSurfaceVariant = p.dim,
        surfaceContainerLowest = p.nightDeep, surfaceContainerLow = p.sheet, surfaceContainer = p.card,
        surfaceContainerHigh = p.sheet, surfaceContainerHighest = p.cardHigh, surfaceTint = Color.Transparent,
        inverseSurface = p.text, inverseOnSurface = p.nightDeep, outline = p.muted, outlineVariant = p.stroke,
        error = p.rose, onError = p.nightDeep, scrim = p.scrim,
    ) else darkColorScheme(
        primary = p.gold, onPrimary = p.nightDeep, primaryContainer = p.cardHigh, onPrimaryContainer = p.gold,
        secondary = p.mint, onSecondary = p.nightDeep, secondaryContainer = p.cardHigh, onSecondaryContainer = p.text,
        tertiary = p.mint, onTertiary = p.nightDeep,
        background = p.night, onBackground = p.text, surface = p.card, onSurface = p.text,
        surfaceVariant = p.cardHigh, onSurfaceVariant = p.dim,
        surfaceContainerLowest = p.nightDeep, surfaceContainerLow = p.sheet, surfaceContainer = p.card,
        surfaceContainerHigh = p.sheet, surfaceContainerHighest = p.cardHigh, surfaceTint = Color.Transparent,
        inverseSurface = p.text, inverseOnSurface = p.nightDeep, outline = p.muted, outlineVariant = p.stroke,
        error = p.rose, onError = p.nightDeep, scrim = p.scrim,
    )
}

/** One corner for every button (14dp); sheets and dialogs are rounder. */
private val shapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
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
