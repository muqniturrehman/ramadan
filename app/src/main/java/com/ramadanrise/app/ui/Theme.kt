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
 * "Noor": Ramadan is a month of light. Three looks share one layout; each has a ground, raised surfaces, one tap
 * colour for the main button (with a lighter top, a darker 3D lip and a soft glow), tinted pills for smaller actions,
 * and a progress colour for what is done ([Palette.progressInk] is the one safe for text).
 *
 * - Sandstone: night over the Badshahi Mosque. Deep red-brown, lamplight gold. Dark.
 * - Mushaf: an illuminated Quran page. Paper, lapis and gold. Light.
 * - Kashi: Lahore's glazed tiles. White glaze, cobalt and turquoise. Light.
 *
 * Older screens read colours through [RiseColors] by the roles they first had in Sandstone: [RiseColors.Night] is
 * "the page", [RiseColors.Gold] "the tap colour", [RiseColors.Card] "a raised surface".
 */
@Immutable
class Palette(
    val id: ThemeId,
    val light: Boolean,
    /** The page. */
    val night: Color,
    /** The deepest shade: the tab bar's ground on dark looks. */
    val nightDeep: Color,
    /** Raised surfaces: cards and lists. */
    val card: Color,
    /** Tiles and choices on a card or sheet. */
    val cardHigh: Color,
    /** An empty mark or an unlit shape. */
    val cardTop: Color,
    val stroke: Color,
    /** Inlay lines and rulings in frames. */
    val line: Color,
    /** The tap colour: the main button, links, the active tab. */
    val gold: Color,
    /** The top of the main button's gradient. */
    val tapHi: Color,
    /** The 3D lip under the main button. */
    val lip: Color,
    /** The soft glow under the main button. */
    val glow: Color,
    /** Tinted pills: smaller actions. */
    val tonal: Color,
    val tonalInk: Color,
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
    /** Fills rings, ticks and lit marks. Use [progressInk] for text. */
    val progress: Color,
    val progressInk: Color,
    /** An excused day or prayer: it counts, in a quiet silver-violet. */
    val excused: Color,
    /** The frame of a lit lantern, and the outline of an unlit one. */
    val lanFrame: Color,
    val frameDim: Color,
    /** Text on the main button. */
    val onTap: Color,
    /** Faint ornament lines. */
    val deco: Color,
    /** Dividers. [hairline2] is the stronger one, for outlines of empty marks. */
    val hairline: Color,
    val hairline2: Color,
)

object Palettes {
    val Sandstone = Palette(
        id = ThemeId.SANDSTONE, light = false,
        night = Color(0xFF1F0D09), nightDeep = Color(0xFF170906), card = Color(0xFF2E1610),
        cardHigh = Color(0xFF3D1D15), cardTop = Color(0xFF4A2419),
        stroke = Color(0x2EFFD6AA), line = Color(0x8CEFE6D6),
        gold = Color(0xFFF6B44B), tapHi = Color(0xFFFFCB6B), lip = Color(0xFFA86A1C), glow = Color(0x5CF6B44B),
        tonal = Color(0xFF4A2419), tonalInk = Color(0xFFFFC970),
        dawn = Color(0xFFF29A4A), rose = Color(0xFFF09A80), mint = Color(0xFF7BE3B5), sky = Color(0xFFBCC8D4),
        text = Color(0xFFF8ECDD), dim = Color(0xFFCFB6A3), muted = Color(0xFFA88E7E),
        ornament = Color(0xFFF6B44B), lit = Color(0xFFFFC25C), litEdge = Color(0xFFC98A2E),
        inscription = Color(0xFFF6B44B), pattern = Color(0xFFF8ECDD),
        moonLit = Color(0xFFFFF3D6), moonShade = Color(0xFF1F0D09),
        tiers = listOf(Color(0xFFD9976A), Color(0xFFD4D7DD), Color(0xFFF6B44B), Color(0xFF9FE3DA)),
        scrim = Color(0x9E0A0402),
        nav = Color(0xFF170906), sheet = Color(0xFF2A130E),
        progress = Color(0xFF4FD69C), progressInk = Color(0xFF7BE3B5), excused = Color(0xFFBDB5DA),
        lanFrame = Color(0xFFC98A2E), frameDim = Color(0x57FFDCB4),
        onTap = Color(0xFF2A1206),
        deco = Color(0x1AEFE6D6), hairline = Color(0x21FFD6AA), hairline2 = Color(0x3DFFD6AA),
    )

    /** Paper and gold leaf, with lapis for what you tap. */
    val Mushaf = Palette(
        id = ThemeId.MUSHAF, light = true,
        night = Color(0xFFF2E8D2), nightDeep = Color(0xFFEADFC5), card = Color(0xFFFBF5E6),
        cardHigh = Color(0xFFEFE2C4), cardTop = Color(0xFFE6D7B3),
        stroke = Color(0x2E1F1A14), line = Color(0xB3A47F2C),
        gold = Color(0xFF1F3C88), tapHi = Color(0xFF2C4FA8), lip = Color(0xFF132656), glow = Color(0x471F3C88),
        tonal = Color(0xFFE6D7B3), tonalInk = Color(0xFF1F3C88),
        dawn = Color(0xFFB5641E), rose = Color(0xFFA8362A), mint = Color(0xFF2E6A4C), sky = Color(0xFF4F6A8F),
        text = Color(0xFF1F1A14), dim = Color(0xFF5E4E37), muted = Color(0xFF76664E),
        ornament = Color(0xFFA47F2C), lit = Color(0xFFE9A23B), litEdge = Color(0xFF7D5F1E),
        inscription = Color(0xFFA8362A), pattern = Color(0xFF1E3A6E),
        moonLit = Color(0xFFB8913A), moonShade = Color(0xFFEFE4CB),
        tiers = listOf(Color(0xFF8E5A2E), Color(0xFF5E6773), Color(0xFF7D5F1E), Color(0xFF236E71)),
        scrim = Color(0x73281E0A),
        nav = Color(0xFFEADFC5), sheet = Color(0xFFFBF5E6),
        progress = Color(0xFFA87B1E), progressInk = Color(0xFF6E4F0E), excused = Color(0xFF6F66A0),
        lanFrame = Color(0xFF9A6410), frameDim = Color(0x665A4628),
        onTap = Color(0xFFFFF7E6),
        deco = Color(0x73A47F2C), hairline = Color(0x2E6E501E), hairline2 = Color(0x526E501E),
    )

    /** White glaze and cobalt, with turquoise for what's done. */
    val Kashi = Palette(
        id = ThemeId.KASHI, light = true,
        night = Color(0xFFEDF2F8), nightDeep = Color(0xFFFFFFFF), card = Color(0xFFFFFFFF),
        cardHigh = Color(0xFFE3EBF5), cardTop = Color(0xFFDCE6FA),
        stroke = Color(0x2914213D), line = Color(0x8C1D3C8F),
        gold = Color(0xFF1D47C9), tapHi = Color(0xFF2F5BE0), lip = Color(0xFF11308E), glow = Color(0x471D47C9),
        tonal = Color(0xFFDCE6FA), tonalInk = Color(0xFF1D47C9),
        dawn = Color(0xFFB5641E), rose = Color(0xFFB0301F), mint = Color(0xFF2F7A4A), sky = Color(0xFF137284),
        text = Color(0xFF0F1E3D), dim = Color(0xFF42537A), muted = Color(0xFF5A6A8E),
        ornament = Color(0xFF1D47C9), lit = Color(0xFFE3A02F), litEdge = Color(0xFF9A5B0C),
        inscription = Color(0xFF1D47C9), pattern = Color(0xFF0E9483),
        moonLit = Color(0xFFE3A02F), moonShade = Color(0xFFE6E9F1),
        tiers = listOf(Color(0xFF8E5A2E), Color(0xFF5E6773), Color(0xFF7D5F1E), Color(0xFF137284)),
        scrim = Color(0x730A1432),
        nav = Color(0xFFFFFFFF), sheet = Color(0xFFFFFFFF),
        progress = Color(0xFF0E9483), progressInk = Color(0xFF0B7568), excused = Color(0xFF6F66A0),
        lanFrame = Color(0xFFA8721A), frameDim = Color(0x5C1E3264),
        onTap = Color(0xFFFFFFFF),
        deco = Color(0x2614213D), hairline = Color(0x1F14326E), hairline2 = Color(0x4214326E),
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
    val TapHi: Color get() = current.tapHi
    val Lip: Color get() = current.lip
    val Glow: Color get() = current.glow
    val Tonal: Color get() = current.tonal
    val TonalInk: Color get() = current.tonalInk
    val OnTap: Color get() = current.onTap
    val Progress: Color get() = current.progress
    val ProgressInk: Color get() = current.progressInk
    val Excused: Color get() = current.excused
    val LanFrame: Color get() = current.lanFrame
    val FrameDim: Color get() = current.frameDim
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
 * A look's fonts: [family] for text and numbers (Readex Pro in every look), [heading] for page titles (Readex Pro,
 * Markazi Text on the Mushaf page, Reem Kufi on the Kashi tiles), and its sizes. [semi] is for headings and labels,
 * [bold] for button labels.
 */
class ThemeFonts(
    val family: FontFamily,
    val heading: FontFamily,
    val big: Float,
    val title: Float,
    val body: Float,
    val semi: FontWeight,
    val bold: FontWeight,
    val bodyLine: Float,
    val titleLine: Float,
    /** Heading faces that run small (Markazi) are set a little larger. */
    val headingScale: Float = 1f,
)

/** Readex Pro: clear, even and friendly, with figures that line up for countdowns. */
private val readex = FontFamily(
    Font(R.font.readex_pro_regular, FontWeight.Normal),
    Font(R.font.readex_pro_medium, FontWeight.Medium),
    Font(R.font.readex_pro_semibold, FontWeight.SemiBold),
)

private val markazi = FontFamily(
    Font(R.font.markazi_regular, FontWeight.Normal),
    Font(R.font.markazi_medium, FontWeight.Medium),
    Font(R.font.markazi_semibold, FontWeight.SemiBold),
)

private val reemKufi = FontFamily(
    Font(R.font.reem_kufi_medium, FontWeight.Medium),
    Font(R.font.reem_kufi_semibold, FontWeight.SemiBold),
)

private val sandstoneFonts = ThemeFonts(readex, readex, 44f, 20f, 16f, FontWeight.SemiBold, FontWeight.SemiBold, 1.5f, 1.25f)
private val mushafFonts = ThemeFonts(readex, markazi, 44f, 20f, 16f, FontWeight.SemiBold, FontWeight.SemiBold, 1.5f, 1.2f, headingScale = 1.25f)
private val kashiFonts = ThemeFonts(readex, reemKufi, 44f, 20f, 16f, FontWeight.SemiBold, FontWeight.SemiBold, 1.5f, 1.25f, headingScale = 1.05f)

/** Gulzar: Nastaliq, the way Urdu is written and read. Android has no Nastaliq of its own. One weight only. */
val Gulzar = FontFamily(Font(R.font.gulzar_regular))

private val urduFonts = ThemeFonts(
    family = Gulzar, heading = Gulzar,
    big = 44f, title = 22f, body = 18f, semi = FontWeight.Normal, bold = FontWeight.Normal, bodyLine = 1.8f, titleLine = 1.6f,
)

fun fontsFor(id: ThemeId): ThemeFonts = when (id) {
    ThemeId.SANDSTONE -> sandstoneFonts
    ThemeId.MUSHAF -> mushafFonts
    ThemeId.KASHI -> kashiFonts
}

/** The fonts the screen uses: Gulzar for Urdu in every look, else the look's own. */
fun textFontsFor(lang: Lang, id: ThemeId = RiseColors.theme): ThemeFonts = if (lang == Lang.UR) urduFonts else fontsFor(id)

/** The look's heading face. Numbers use [BodyFont] in both languages. */
val HeadingFont: FontFamily get() = fontsFor(RiseColors.theme).heading

/** Readex Pro. */
val BodyFont: FontFamily get() = fontsFor(RiseColors.theme).family

/** Amiri: classical Naskh for Quranic Arabic and duas. */
val Amiri = FontFamily(Font(R.font.amiri_regular))

private val centred = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

private fun style(family: FontFamily, size: Float, weight: FontWeight, line: Float) = TextStyle(
    fontFamily = family,
    fontWeight = weight,
    fontSynthesis = FontSynthesis.None,
    fontSize = size.sp,
    lineHeight = line.em,
    lineHeightStyle = centred,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

private fun typographyOf(f: ThemeFonts): Typography {
    val urdu = f === urduFonts
    val hs = f.headingScale
    val big = style(f.family, f.big, f.semi, if (urdu) 1.5f else 1.1f)
    val page = style(f.heading, 24f * hs * (if (urdu) .95f else 1f), f.semi, f.titleLine)
    val title = style(f.heading, f.title * hs, f.semi, f.titleLine)
    val body = style(f.family, f.body, FontWeight.Normal, f.bodyLine)
    val small = style(f.family, f.body - 2f, FontWeight.Normal, f.bodyLine)
    val label = style(f.family, f.body, f.bold, 1.3f.coerceAtLeast(if (urdu) 1.6f else 1.3f))
    val labelSmall = style(f.family, f.body - 3f, if (urdu) FontWeight.Normal else FontWeight.Medium, if (urdu) 1.6f else 1.3f)
    return Typography(
        displayLarge = big, displayMedium = big, displaySmall = big,
        headlineLarge = big, headlineMedium = page, headlineSmall = page,
        titleLarge = page, titleMedium = title, titleSmall = title,
        bodyLarge = body, bodyMedium = body, bodySmall = small,
        labelLarge = label, labelMedium = label, labelSmall = labelSmall,
    )
}

private val typographyCache = HashMap<Pair<Lang, ThemeId>, Typography>()

fun typographyFor(lang: Lang, theme: ThemeId = RiseColors.theme): Typography =
    typographyCache.getOrPut(lang to theme) { typographyOf(textFontsFor(lang, theme)) }

/** Countdowns and big numbers: Readex Pro with figures of equal width, in every look and language. */
val CountdownStyle: TextStyle
    get() = TextStyle(
        fontFamily = BodyFont,
        fontWeight = FontWeight.SemiBold,
        fontSynthesis = FontSynthesis.None,
        fontSize = 44.sp,
        lineHeight = 1.1.em,
        fontFeatureSettings = "tnum",
        lineHeightStyle = centred,
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )

/** Plain text styles in Readex Pro at a given size, for numbers and Latin text inside Urdu screens too. */
fun numStyle(size: Float, weight: FontWeight = FontWeight.Medium): TextStyle = TextStyle(
    fontFamily = BodyFont,
    fontWeight = weight,
    fontSynthesis = FontSynthesis.None,
    fontSize = size.sp,
    lineHeight = 1.25.em,
    fontFeatureSettings = "tnum",
    lineHeightStyle = centred,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

private fun schemeFor(p: Palette): ColorScheme {
    return if (p.light) lightColorScheme(
        primary = p.gold, onPrimary = p.onTap, primaryContainer = p.cardHigh, onPrimaryContainer = p.gold,
        secondary = p.progress, onSecondary = p.onTap, secondaryContainer = p.cardHigh, onSecondaryContainer = p.text,
        tertiary = p.progress, onTertiary = p.onTap,
        background = p.night, onBackground = p.text, surface = p.card, onSurface = p.text,
        surfaceVariant = p.cardHigh, onSurfaceVariant = p.dim,
        surfaceContainerLowest = p.nightDeep, surfaceContainerLow = p.sheet, surfaceContainer = p.card,
        surfaceContainerHigh = p.sheet, surfaceContainerHighest = p.cardHigh, surfaceTint = Color.Transparent,
        inverseSurface = p.text, inverseOnSurface = p.nightDeep, outline = p.muted, outlineVariant = p.stroke,
        error = p.rose, onError = p.nightDeep, scrim = p.scrim,
    ) else darkColorScheme(
        primary = p.gold, onPrimary = p.onTap, primaryContainer = p.cardHigh, onPrimaryContainer = p.gold,
        secondary = p.progress, onSecondary = p.onTap, secondaryContainer = p.cardHigh, onSecondaryContainer = p.text,
        tertiary = p.progress, onTertiary = p.onTap,
        background = p.night, onBackground = p.text, surface = p.card, onSurface = p.text,
        surfaceVariant = p.cardHigh, onSurfaceVariant = p.dim,
        surfaceContainerLowest = p.nightDeep, surfaceContainerLow = p.sheet, surfaceContainer = p.card,
        surfaceContainerHigh = p.sheet, surfaceContainerHighest = p.cardHigh, surfaceTint = Color.Transparent,
        inverseSurface = p.text, inverseOnSurface = p.nightDeep, outline = p.muted, outlineVariant = p.stroke,
        error = p.rose, onError = p.nightDeep, scrim = p.scrim,
    )
}

/** Soft, round corners: cards 22dp, tiles 18dp, pills fully round, sheets 28dp. */
private val shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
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
