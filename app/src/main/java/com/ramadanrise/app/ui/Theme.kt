package com.ramadanrise.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Night-to-dawn palette: deep indigo nights, a gold crescent and a warm sunrise. */
object RiseColors {
    val Night = Color(0xFF0A0F2C)
    val NightDeep = Color(0xFF060920)
    val Indigo = Color(0xFF2B2160)
    val Card = Color(0xFF141A42)
    val CardHigh = Color(0xFF1E2558)
    val CardTop = Color(0xFF272F6B)
    val Stroke = Color(0x1FFFFFFF)
    val Gold = Color(0xFFF5C451)
    val Dawn = Color(0xFFE58E3A)
    val Rose = Color(0xFFE8687F)
    val Mint = Color(0xFF4FD1A5)
    val Sky = Color(0xFF7FA7FF)
    val Text = Color(0xFFEEF0FF)
    val Dim = Color(0xFFB8BEE6)
    val Muted = Color(0xFF7F87BF)

    val Emerald = Color(0xFF2FBF8F)
    val Lavender = Color(0xFFB9A7FF)

    val background = Brush.verticalGradient(listOf(Color(0xFF0E1438), Night, NightDeep))
    val goldButton = Brush.horizontalGradient(listOf(Color(0xFFF8D477), Color(0xFFF0B43C)))

    /** Sky colours through the day, used behind the next-prayer hero. */
    val fajrSky = Brush.linearGradient(listOf(Color(0xFF1B2466), Color(0xFF5B3F8F), Color(0xFFE08A6A)))
    val morningSky = Brush.linearGradient(listOf(Color(0xFF2F6FB8), Color(0xFF5A9BD8), Color(0xFFF2C77B)))
    val asrSky = Brush.linearGradient(listOf(Color(0xFF3263A8), Color(0xFFB98A5E), Color(0xFFE9A657)))
    val sunsetSky = Brush.linearGradient(listOf(Color(0xFF3A2C7A), Color(0xFFB4537A), Color(0xFFF08D49)))
    val nightSky = Brush.linearGradient(listOf(Color(0xFF0C1240), Color(0xFF231C5E), Color(0xFF3B2A7A)))
    val nightHero = Brush.verticalGradient(listOf(Color(0xFF231C5E), Color(0xFF10143A)))
    val dayHero = Brush.verticalGradient(listOf(Color(0xFFE58E3A), Color(0xFFA0507C), Color(0xFF2B2160)))
    val prepHero = Brush.verticalGradient(listOf(Color(0xFF3A2C7A), Color(0xFF151A4A)))
    val eidHero = Brush.verticalGradient(listOf(Color(0xFFF5C451), Color(0xFFE58E3A), Color(0xFF3A2C7A)))
}

private val scheme = darkColorScheme(
    primary = RiseColors.Gold,
    onPrimary = RiseColors.Night,
    primaryContainer = RiseColors.Indigo,
    onPrimaryContainer = RiseColors.Gold,
    secondary = RiseColors.Dawn,
    onSecondary = RiseColors.Night,
    tertiary = RiseColors.Mint,
    background = RiseColors.Night,
    onBackground = RiseColors.Text,
    surface = RiseColors.Card,
    onSurface = RiseColors.Text,
    surfaceVariant = RiseColors.CardHigh,
    onSurfaceVariant = RiseColors.Dim,
    surfaceContainer = RiseColors.Card,
    surfaceContainerHigh = RiseColors.CardHigh,
    surfaceContainerHighest = RiseColors.CardHigh,
    surfaceContainerLow = RiseColors.Card,
    outline = RiseColors.Muted,
    outlineVariant = RiseColors.Stroke,
    error = RiseColors.Rose,
)

private val base = Typography()

private val typography = Typography(
    displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Bold),
    displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Bold),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(lineHeight = 24.sp),
    bodyMedium = base.bodyMedium.copy(lineHeight = 21.sp),
)

/** Tabular digits so countdowns don't jitter. */
val CountdownStyle = TextStyle(fontSize = 46.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum", letterSpacing = 1.sp)

@Composable
fun RiseTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
