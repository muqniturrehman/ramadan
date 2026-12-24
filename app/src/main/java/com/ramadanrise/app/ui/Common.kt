package com.ramadanrise.app.ui

import com.ramadanrise.app.core.AppClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.ThemeId
import com.ramadanrise.app.core.Tx
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.sin
import kotlin.random.Random

// ------------------------------------------------------------------ locals

val LocalLang = staticCompositionLocalOf { Lang.EN }
val LocalIs24 = staticCompositionLocalOf { false }

/** Epoch seconds, ticking once a second. Read `.value` only where the UI must tick. */
val LocalClock = staticCompositionLocalOf<State<Long>> { mutableLongStateOf(AppClock.millis() / 1000) }

/** Picks the English or Urdu text for the current language. Short name on purpose: it is used everywhere. */
@Suppress("ComposableNaming")
@Composable
@ReadOnlyComposable
fun L(en: String, ur: String): String = if (LocalLang.current == Lang.UR) ur else en

@Composable
@ReadOnlyComposable
fun Tx.str(): String = get(LocalLang.current)

@Composable
fun rememberClock(): State<Long> = produceState(AppClock.millis() / 1000) {
    while (true) {
        delay(1000 - AppClock.millis() % 1000 + 5)
        value = AppClock.millis() / 1000
    }
}

fun zonedNow(epochSec: Long, zone: ZoneId): ZonedDateTime = Instant.ofEpochSecond(epochSec).atZone(zone)

// -------------------------------------------------------------- components

/** How a panel stands out: plain sandstone, a dark niche for what matters today, or lit with gold for achievements. */
enum class Tone { Panel, Niche, Lit }

/** Small capitals in gold above a block, like the band of an inscription. Urdu has no capitals. */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = RiseColors.Inscription, align: TextAlign? = null) {
    val lang = LocalLang.current
    Text(
        if (lang == Lang.UR) text else text.uppercase(),
        color = color,
        style = eyebrowStyle(lang),
        textAlign = align,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(60.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(RiseIcons.Back, contentDescription = L("Back", "واپس"), tint = RiseColors.Text, modifier = Modifier.size(24.dp))
            }
        } else {
            Spacer(Modifier.width(14.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = RiseColors.Text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        actions()
    }
}

/** Draws a rectangle inset into the element: the marble or gold inlay line of a carved panel. */
fun Modifier.inlay(color: Color, inset: Dp = 4.dp, width: Dp = 1.dp): Modifier = drawWithCache {
    val i = inset.toPx()
    val w = width.toPx()
    onDrawWithContent {
        drawContent()
        drawRect(color, Offset(i + w / 2, i + w / 2), Size(size.width - 2 * i - w, size.height - 2 * i - w), style = Stroke(w))
    }
}

/**
 * The frame of a panel in the look in use. Sandstone: a marble inlay line. Mushaf: a gilded ruling, doubled with
 * lapis on niches. Kashi: a grout line with a small glazed square in each corner.
 */
fun Modifier.panelFrame(tone: Tone, border: Color?): Modifier = when (RiseColors.theme) {
    ThemeId.SANDSTONE -> {
        val line = border ?: when (tone) {
            Tone.Panel -> RiseColors.Text.copy(alpha = 0.16f)
            Tone.Niche -> RiseColors.Text.copy(alpha = 0.5f)
            Tone.Lit -> RiseColors.Gold.copy(alpha = 0.75f)
        }
        (if (tone == Tone.Niche) this.border(1.dp, RiseColors.Text.copy(alpha = 0.14f), RoundedCornerShape(3.dp)) else this).inlay(line)
    }
    ThemeId.MUSHAF -> drawWithCache {
        val w = 1.dp.toPx()
        val gold = border ?: if (tone == Tone.Panel) RiseColors.Ornament.copy(alpha = 0.55f) else RiseColors.Ornament
        val lapis = RiseColors.Gold.copy(alpha = if (tone == Tone.Lit) 0.9f else 0.55f)
        fun rule(inset: Float, color: Color, width: Float) =
            Pair(Offset(inset + width / 2, inset + width / 2), Triple(color, width, inset))
        val rules = buildList {
            add(rule(0f, RiseColors.Text.copy(alpha = 0.12f), w))
            add(rule(3.dp.toPx(), gold, if (tone == Tone.Panel) w else w * 1.6f))
            if (tone != Tone.Panel) add(rule(6.dp.toPx(), lapis, w * 0.8f))
        }
        onDrawWithContent {
            drawContent()
            rules.forEach { (at, spec) ->
                val (color, width, inset) = spec
                drawRect(color, at, Size(size.width - 2 * inset - width, size.height - 2 * inset - width), style = Stroke(width))
            }
        }
    }
    ThemeId.KASHI -> drawWithCache {
        val w = 1.dp.toPx()
        val sq = 5.dp.toPx()
        val edge = border ?: when (tone) {
            Tone.Panel -> RiseColors.Text.copy(alpha = 0.16f)
            Tone.Niche -> RiseColors.Gold.copy(alpha = 0.5f)
            Tone.Lit -> RiseColors.Gold
        }
        val corner = if (tone == Tone.Lit) RiseColors.Lit else if (tone == Tone.Niche) RiseColors.Pattern else RiseColors.Gold.copy(alpha = 0.55f)
        onDrawWithContent {
            drawContent()
            drawRect(edge, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(if (tone == Tone.Lit) w * 1.5f else w))
            listOf(Offset(0f, 0f), Offset(size.width - sq, 0f), Offset(0f, size.height - sq), Offset(size.width - sq, size.height - sq)).forEach {
                drawRect(corner, it, Size(sq, sq))
            }
        }
    }
}

/**
 * A panel: square corners and a fine frame inside the edge (see [panelFrame]). No shadows, no gradients.
 * [border] overrides the frame colour.
 */
@Composable
fun RiseCard(
    modifier: Modifier = Modifier,
    tone: Tone = Tone.Panel,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    border: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(if (RiseColors.theme == ThemeId.SANDSTONE) 3.dp else 1.dp)
    val fill = if (tone == Tone.Niche) RiseColors.NightDeep else RiseColors.Card
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .panelFrame(tone, border)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding + 3.dp),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                color = RiseColors.Gold,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(2.dp)).clickable(onClick = onAction).padding(6.dp),
            )
        }
    }
}

@Composable
fun GoldButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(2.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = RiseColors.Gold,
            contentColor = RiseColors.NightDeep,
            disabledContainerColor = RiseColors.CardHigh,
            disabledContentColor = RiseColors.Muted,
        ),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, fontSize = MaterialTheme.typography.bodyLarge.fontSize, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = RiseColors.Text, icon: ImageVector? = null) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(2.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        border = BorderStroke(1.dp, if (color == RiseColors.Text) RiseColors.Dim.copy(alpha = 0.8f) else color.copy(alpha = 0.7f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A thin ring that fills with [color]; the number sits inside in HeadingFont. */
@Composable
fun Ring(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    stroke: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = (stroke * 0.5f).coerceAtLeast(2.5.dp).toPx()
            val arcSize = Size(this.size.width - w, this.size.height - w)
            val topLeft = Offset(w / 2, w / 2)
            drawArc(RiseColors.Text.copy(alpha = 0.14f), 0f, 360f, false, topLeft, arcSize, style = Stroke(1.dp.toPx()))
            drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Butt))
        }
        content()
    }
}

@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val (icon, label) = splitEmoji(title)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(2.dp))
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (enabled) RiseColors.Gold else RiseColors.Muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, color = if (enabled) RiseColors.Text else RiseColors.Muted, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = RiseColors.Gold,
                checkedThumbColor = RiseColors.NightDeep,
                checkedBorderColor = RiseColors.Gold,
                uncheckedTrackColor = RiseColors.NightDeep,
                uncheckedThumbColor = RiseColors.Dim,
                uncheckedBorderColor = RiseColors.Dim.copy(alpha = 0.6f),
            ),
        )
    }
}

@Composable
fun Stepper(label: String, value: Int, onChange: (Int) -> Unit, range: IntRange, step: Int = 1, display: (Int) -> String = { it.toString() }) {
    val (icon, text) = splitEmoji(label)
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
        }
        Text(text, color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        RoundIconText("−", enabled = value - step >= range.first) { onChange((value - step).coerceIn(range)) }
        Text(
            display(value),
            color = RiseColors.Gold,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.width(64.dp),
        )
        RoundIconText("+", enabled = value + step <= range.last) { onChange((value + step).coerceIn(range)) }
    }
}

/** A small square stone button for − and +. */
@Composable
fun RoundIconText(symbol: String, enabled: Boolean = true, onClick: () -> Unit) {
    val icon = when (symbol) {
        "−", "-" -> RiseIcons.Minus
        "+" -> RiseIcons.Plus
        "‹" -> RiseIcons.Back
        "›" -> RiseIcons.Forward
        else -> null
    }
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(RiseColors.NightDeep)
            .border(1.dp, if (enabled) RiseColors.Dim.copy(alpha = 0.6f) else RiseColors.Stroke, RoundedCornerShape(2.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { if (icon != null) contentDescription = symbol },
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (enabled) RiseColors.Text else RiseColors.Muted, modifier = Modifier.size(18.dp))
        } else {
            Text(symbol, color = if (enabled) RiseColors.Text else RiseColors.Muted, fontSize = 20.sp)
        }
    }
}

/** Single choice as a row of stone tabs; the chosen one is lit. */
@Composable
fun <T> Choices(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            val on = o == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (on) RiseColors.Gold else RiseColors.NightDeep)
                    .border(1.dp, if (on) RiseColors.Gold else RiseColors.Dim.copy(alpha = 0.45f), RoundedCornerShape(2.dp))
                    .clickable { onSelect(o) }
                    .padding(vertical = 12.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(o),
                    color = if (on) RiseColors.NightDeep else RiseColors.Text,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

/** A flat gold line on a faint marble track. */
@Composable
fun ProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 4.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .background(RiseColors.Text.copy(alpha = 0.14f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .background(color),
        )
    }
}

/** A few small marble stars, fixed in place, for night panels. */
@Composable
fun Stars(modifier: Modifier = Modifier, count: Int = 9) {
    val stars = remember { val r = Random(7); List(count) { Triple(0.66f + r.nextFloat() * 0.3f, 0.1f + r.nextFloat() * 0.5f, 1.6f + r.nextFloat() * 1.8f) } }
    Canvas(modifier) {
        stars.forEach { (x, y, s) ->
            drawPath(starPath(x * size.width, y * size.height, s.dp.toPx(), s.dp.toPx() * 0.45f, points = 4), RiseColors.Text.copy(alpha = 0.5f))
        }
    }
}

/** A short shower of gold stars and marble diamonds for celebrations. */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val colors = listOf(RiseColors.Gold, RiseColors.Gold, RiseColors.Text, RiseColors.Mint)
    val parts = remember {
        val r = Random(System.nanoTime())
        List(56) {
            floatArrayOf(r.nextFloat(), -r.nextFloat() * 0.5f, 0.6f + r.nextFloat() * 0.9f, r.nextFloat() * 6f, r.nextFloat() * 360f, r.nextInt(colors.size).toFloat(), r.nextFloat())
        }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(2800, easing = LinearEasing)) }
    Canvas(modifier) {
        val time = t.value
        if (time >= 1f) return@Canvas
        parts.forEach { p ->
            val x = p[0] * size.width + sin(time * 8f + p[3]) * 14.dp.toPx()
            val y = (p[1] + time * p[2] * 1.4f) * size.height
            val c = colors[p[5].toInt()].copy(alpha = (1f - time).coerceIn(0f, 1f))
            val s = (3f + p[6] * 3f).dp.toPx()
            rotate(p[4] + time * 120f, Offset(x, y)) {
                if (p[6] > 0.45f) drawPath(starPath(x, y, s, s * 0.766f), c) else drawPath(diamondPath(Offset(x, y), s * 0.8f), c)
            }
        }
    }
}

/** The line icon for an emoji, in a small framed tile. */
@Composable
fun EmojiBadge(emoji: String, size: Dp = 44.dp, bg: Color = RiseColors.CardHigh) {
    IconTile(glyph(emoji), size = size, tint = RiseColors.Gold)
}

/** A small framed label, like a cartouche. */
@Composable
fun Pill(text: String, color: Color = RiseColors.Gold, bg: Color = color.copy(alpha = 0.1f)) {
    Text(
        text,
        color = color,
        style = MaterialTheme.typography.labelMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(bg)
            .border(1.dp, color.copy(alpha = 0.5f), RoundedCornerShape(2.dp))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    )
}

// ------------------------------------------------------------- v2 components

/** The top of each tab: the date as a gold inscription band, then the title cut in HeadingFont. */
@Composable
fun TabHeader(title: String, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (subtitle != null) Eyebrow(subtitle)
            // A greeting with a long name steps down a size and may wrap, instead of being cut off.
            Text(
                title,
                color = RiseColors.Text,
                style = if (title.length > 22) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.headlineMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        actions()
    }
}

/** A plain line icon with a full-size touch target. */
@Composable
fun IconAction(icon: ImageVector, description: String, tint: Color = RiseColors.Dim, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(46.dp)) {
        Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(23.dp))
    }
}

/** A selectable tab for filters and categories. */
@Composable
fun TagChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text,
        color = if (selected) RiseColors.NightDeep else RiseColors.Text,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (selected) RiseColors.Gold else RiseColors.NightDeep)
            .border(1.dp, if (selected) RiseColors.Gold else RiseColors.Dim.copy(alpha = 0.45f), RoundedCornerShape(2.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/** A small number tile: line icon, the value in HeadingFont, a label. */
@Composable
fun StatTile(emoji: String, value: String, label: String, modifier: Modifier = Modifier, accent: Color = RiseColors.Text) {
    Column(
        modifier
            .clip(RoundedCornerShape(2.dp))
            .background(RiseColors.NightDeep)
            .border(1.dp, RiseColors.Stroke, RoundedCornerShape(2.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(glyph(emoji), contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(value, color = accent, style = MaterialTheme.typography.titleLarge, fontFamily = HeadingFont, maxLines = 1)
        Text(label, color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** A badge medal: an eight-point star in the tier's colour. Faint and dark when locked. */
@Composable
fun Medal(emoji: String, tierColor: Color?, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    Medallion(glyph(emoji), tierColor, modifier, size)
}

/** A short line of supporting text under a card title. */
@Composable
fun Hint(text: String, modifier: Modifier = Modifier, color: Color = RiseColors.Dim) {
    Text(text, color = color, style = MaterialTheme.typography.bodySmall, modifier = modifier)
}

/** A fine marble rule across the page. */
@Composable
fun PageRule(modifier: Modifier = Modifier, color: Color = RiseColors.Text.copy(alpha = 0.18f)) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

/** One line of text that steps its size down until it fits the width (countdowns in narrow arches). */
@Composable
fun FitText(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier, minSize: TextUnit = 24.sp) {
    androidx.compose.foundation.text.BasicText(
        text,
        modifier,
        style = style.copy(color = color),
        maxLines = 1,
        softWrap = false,
        autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = minSize, maxFontSize = style.fontSize, stepSize = 1.sp),
    )
}

private val leadingEmoji = Regex("^[\\x{2190}-\\x{21FF}\\x{2300}-\\x{23FF}\\x{2460}-\\x{27BF}\\x{2B00}-\\x{2BFF}\\x{1F000}-\\x{1FAFF}\\x{FE0F}\\x{200D}]+\\s*")

/** Splits a leading emoji off a label (the data and strings keep them for notifications); the UI draws it as a line icon. */
fun splitEmoji(label: String): Pair<ImageVector?, String> {
    val m = leadingEmoji.find(label) ?: return null to label
    return glyph(m.value) to label.substring(m.range.last + 1)
}
