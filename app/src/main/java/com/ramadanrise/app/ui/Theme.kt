package com.ramadanrise.app.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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
import com.ramadanrise.app.core.Lang

/**
 * Sandstone: the Badshahi Mosque at night. Carved red sandstone, white marble inlay and lamplight.
 * Flat colours only: depth comes from frames, arches and inlay lines, never from gradients.
 */
object RiseColors {
    /** The page: night stone. */
    val Night = Color(0xFF331610)
    /** Niches and the tab bar, a step darker than the page. */
    val NightDeep = Color(0xFF26100B)
    /** Sandstone panels. */
    val Card = Color(0xFF4A2116)
    /** Raised or pressed panels, idle chips. */
    val CardHigh = Color(0xFF5A2A1C)
    /** An empty mark or an unlit shape. */
    val CardTop = Color(0xFF6E3A27)
    /** A hairline, marble at low strength. */
    val Stroke = Color(0x33EFE6D6)
    /** Marble inlay lines in frames. */
    val Line = Color(0x8CEFE6D6)

    /** Lamplight: progress, actions and the one accent per screen. */
    val Gold = Color(0xFFE0B15A)
    /** Late prayers. */
    val Dawn = Color(0xFFE0915E)
    /** Carnelian: missed. */
    val Rose = Color(0xFFF09A80)
    /** Jade: done, in jamaat. */
    val Mint = Color(0xFF8DBE97)
    /** Cool marble: excused. */
    val Sky = Color(0xFFBCC8D4)

    /** White marble: text. */
    val Text = Color(0xFFEFE6D6)
    val Dim = Color(0xFFCDB4A0)
    /** Still 4.5:1 on panels. */
    val Muted = Color(0xFFB09682)
}

// ------------------------------------------------------------------- fonts

/** Marcellus: letters cut in stone, for headings and numbers. One weight, so bold is never faked. */
val Marcellus = FontFamily(Font(R.font.marcellus_regular))

/** Alegreya Sans: a warm humanist sans for body text. */
val AlegreyaSans = FontFamily(
    Font(R.font.alegreya_sans_regular, FontWeight.Normal),
    Font(R.font.alegreya_sans_medium, FontWeight.Medium),
    Font(R.font.alegreya_sans_bold, FontWeight.Bold),
    Font(R.font.alegreya_sans_italic, FontWeight.Normal, FontStyle.Italic),
)

/** Amiri: classical Naskh for Quranic Arabic and duas. */
val Amiri = FontFamily(Font(R.font.amiri_regular))

/** Gulzar: Nastaliq, the way Urdu is written and read. Android has no Nastaliq of its own. */
val Gulzar = FontFamily(Font(R.font.gulzar_regular))

private val centred = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

private fun display(size: Float, line: Float = 1.15f, spacing: TextUnit = 0.sp) = TextStyle(
    fontFamily = Marcellus,
    fontWeight = FontWeight.Normal,
    fontSynthesis = FontSynthesis.None,
    fontSize = size.sp,
    lineHeight = line.em,
    letterSpacing = spacing,
    lineHeightStyle = centred,
)

private fun body(size: Float, weight: FontWeight = FontWeight.Normal, line: Float = 1.36f) = TextStyle(
    fontFamily = AlegreyaSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.em,
    lineHeightStyle = centred,
)

private val typographyEn = Typography(
    displayLarge = display(56f, 1.05f),
    displayMedium = display(44f, 1.08f),
    displaySmall = display(36f, 1.1f),
    headlineLarge = display(32f),
    headlineMedium = display(28f),
    headlineSmall = display(25f),
    titleLarge = display(22f, 1.2f),
    titleMedium = display(19.5f, 1.25f),
    titleSmall = body(15.5f, FontWeight.Bold, 1.3f),
    bodyLarge = body(17.5f),
    bodyMedium = body(16f),
    bodySmall = body(14.5f, line = 1.34f),
    labelLarge = body(15.5f, FontWeight.Medium, 1.25f),
    labelMedium = body(14f, FontWeight.Medium, 1.25f),
    labelSmall = body(12.5f, FontWeight.Medium, 1.25f),
)

/**
 * Urdu in Gulzar Nastaliq. Its letters climb and fall far more than Latin ones, so every style gets a tall line,
 * set in em so text that changes its own size keeps the room it needs.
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

fun typographyFor(lang: Lang): Typography = if (lang == Lang.UR) typographyUr else typographyEn

/** Countdowns: Marcellus with tabular digits so they don't jitter, in both languages. */
val CountdownStyle = TextStyle(
    fontFamily = Marcellus,
    fontSynthesis = FontSynthesis.None,
    fontSize = 54.sp,
    lineHeight = 1.05.em,
    fontFeatureSettings = "tnum",
    letterSpacing = 0.5.sp,
    lineHeightStyle = centred,
)

/** Small capitals in gold over a block, like an inscription band. Urdu has no capitals, so it gets a plain label. */
fun eyebrowStyle(lang: Lang): TextStyle =
    if (lang == Lang.UR) nastaliq(13.5f, 1.8f)
    else display(12.5f, 1.25f, spacing = 1.6.sp)

private val scheme = darkColorScheme(
    primary = RiseColors.Gold,
    onPrimary = RiseColors.NightDeep,
    primaryContainer = RiseColors.CardHigh,
    onPrimaryContainer = RiseColors.Gold,
    secondary = RiseColors.Mint,
    onSecondary = RiseColors.NightDeep,
    secondaryContainer = RiseColors.CardHigh,
    onSecondaryContainer = RiseColors.Text,
    tertiary = RiseColors.Mint,
    onTertiary = RiseColors.NightDeep,
    background = RiseColors.Night,
    onBackground = RiseColors.Text,
    surface = RiseColors.Card,
    onSurface = RiseColors.Text,
    surfaceVariant = RiseColors.CardHigh,
    onSurfaceVariant = RiseColors.Dim,
    surfaceContainerLowest = RiseColors.NightDeep,
    surfaceContainerLow = RiseColors.Card,
    surfaceContainer = RiseColors.Card,
    surfaceContainerHigh = RiseColors.Card,
    surfaceContainerHighest = RiseColors.CardHigh,
    surfaceTint = Color.Transparent,
    inverseSurface = RiseColors.Text,
    inverseOnSurface = RiseColors.NightDeep,
    outline = RiseColors.Muted,
    outlineVariant = RiseColors.Stroke,
    error = RiseColors.Rose,
    onError = RiseColors.NightDeep,
    scrim = Color(0xCC1A0905),
)

/** Cut stone: corners are barely softened. */
private val shapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(2.dp),
    medium = RoundedCornerShape(3.dp),
    large = RoundedCornerShape(4.dp),
    extraLarge = RoundedCornerShape(6.dp),
)

@Composable
fun RiseTheme(lang: Lang = Lang.EN, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typographyFor(lang), shapes = shapes, content = content)
}
