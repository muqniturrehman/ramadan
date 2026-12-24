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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.layout.layout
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

// -------------------------------------------------------------- the rules
//
// One look for each kind of thing, so nobody has to guess what can be tapped:
// - The main button is a pill in the tap colour with a 3D lip, one per screen, docked above the tabs ([MainButton]).
// - Smaller actions are tinted pills ([TonalPill]). Choices open as big tiles in a bottom sheet ([ChoiceTile]).
// - A link is text in [RiseColors.Tap], often with a chevron ([Link]); a row that opens a page ends in a chevron ([LinkRow]).
// - Text in the ink or muted colour is information. [RiseColors.Progress] fills rings and marks; [RiseColors.ProgressInk] is its text colour.
// - Light (lanterns, sparks, the sky) shows what is done and what is waiting. It is never the only sign: words say it too.

/** Page side margin. */
val Margin = 20.dp

/** A heading in the title size. */
@Composable
fun TitleText(text: String, modifier: Modifier = Modifier, color: Color = RiseColors.Text, align: TextAlign? = null) {
    Text(text, color = color, style = MaterialTheme.typography.titleMedium, textAlign = align, modifier = modifier)
}

/** Body text in the muted colour. */
@Composable
fun MutedText(text: String, modifier: Modifier = Modifier, align: TextAlign? = null, maxLines: Int = Int.MAX_VALUE) {
    Text(text, color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge, textAlign = align, maxLines = maxLines, overflow = TextOverflow.Ellipsis, modifier = modifier)
}

/** Body text in ink. */
@Composable
fun BodyText(text: String, modifier: Modifier = Modifier, color: Color = RiseColors.Text, align: TextAlign? = null) {
    Text(text, color = color, style = MaterialTheme.typography.bodyLarge, textAlign = align, modifier = modifier)
}

/** A thin divider. */
@Composable
fun Hairline(modifier: Modifier = Modifier, color: Color = RiseColors.Hairline) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

/** The chevron that ends a link. It points the way the language reads. */
@Composable
fun Chevron(modifier: Modifier = Modifier, color: Color = RiseColors.Tap, size: Dp = 16.dp) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier.size(size)) {
        val u = this.size.width / 24f
        val p = Path().apply {
            if (rtl) { moveTo(15 * u, 5 * u); lineTo(8 * u, 12 * u); lineTo(15 * u, 19 * u) }
            else { moveTo(9 * u, 5 * u); lineTo(16 * u, 12 * u); lineTo(9 * u, 19 * u) }
        }
        drawPath(p, color, style = Stroke(width = 2.2f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** The weight of button labels in the look in use. */
@Composable
@ReadOnlyComposable
private fun buttonWeight(): FontWeight = textFontsFor(LocalLang.current).bold

/** The main button style, the full width it is given. See [MainButton]. */
@Composable
fun RiseButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    MainButton(text, onClick, modifier, enabled = enabled, height = 56.dp)
}

/** The one secondary style: text in the tap colour, with a chevron when it opens something. At least 48dp tall. */
@Composable
fun Link(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, chevron: Boolean = true, enabled: Boolean = true) {
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val c = if (enabled) RiseColors.Tap else RiseColors.Dim
        Text(text, color = c, style = MaterialTheme.typography.labelLarge.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize * .94f))
        if (chevron) {
            Spacer(Modifier.width(4.dp))
            Chevron(color = c)
        }
    }
}

/**
 * A whole row that opens something: label (and a muted line under it), an optional muted value, then the
 * chevron in the tap colour. 56dp tall at least, with a divider under it.
 */
@Composable
fun LinkRow(title: String, onClick: () -> Unit, sub: String? = null, value: String? = null, enabled: Boolean = true) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = if (enabled) RiseColors.Text else RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
                if (sub != null) Text(sub, color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
            }
            if (value != null) {
                Spacer(Modifier.width(12.dp))
                Text(value, color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End, modifier = Modifier.widthIn(max = 180.dp))
            }
            Spacer(Modifier.width(10.dp))
            Chevron(color = if (enabled) RiseColors.Tap else RiseColors.Dim, size = 18.dp)
        }
        Hairline()
    }
}

/** A row of information: like [LinkRow] but not tappable, so it has no chevron. */
@Composable
fun InfoRow(title: String, value: String? = null, sub: String? = null, dim: Boolean = false) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, color = if (dim) RiseColors.Dim else RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
                if (sub != null) Text(sub, color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
            }
            if (value != null) {
                Spacer(Modifier.width(12.dp))
                Text(value, color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.End)
            }
        }
        Hairline()
    }
}

/** A group of rows under a heading, on a raised card. The last row's divider is tucked under the card's edge. */
@Composable
fun Section(title: String, modifier: Modifier = Modifier, sub: String? = null, top: Dp = 28.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().padding(top = top)) {
        Text(title, color = RiseColors.Text, style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize * .9f))
        if (sub != null) MutedText(sub, Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(10.dp))
        RowCard(content = content)
    }
}

/** Rows on a raised card. Each row draws its own divider; the last one is hidden under the card's edge. */
@Composable
fun RowCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(RiseColors.Card)
            .border(1.dp, RiseColors.Hairline, RoundedCornerShape(22.dp)),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .layout { m, c ->
                    val p = m.measure(c)
                    val cut = 1.dp.roundToPx()
                    layout(p.width, (p.height - cut).coerceAtLeast(0)) { p.place(0, 0) }
                },
            content = content,
        )
    }
}

/** A card with a heading and a block of text. */
@Composable
fun Block(title: String, modifier: Modifier = Modifier, top: Dp = 20.dp, content: @Composable ColumnScope.() -> Unit) {
    SurfaceCard(modifier.padding(top = top), padding = 18.dp) {
        Text(title, color = RiseColors.Text, style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize * .9f))
        Spacer(Modifier.height(6.dp))
        content()
    }
}

/** A thin ring that fills with the progress colour; the number sits inside. */
@Composable
fun Ring(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = RiseColors.Progress,
    size: Dp = 76.dp,
    stroke: Dp = 8.dp,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = (stroke * 0.5f).coerceAtLeast(3.dp).toPx()
            val arcSize = Size(this.size.width - w, this.size.height - w)
            val topLeft = Offset(w / 2, w / 2)
            drawArc(RiseColors.Hairline2, 0f, 360f, false, topLeft, arcSize, style = Stroke(1.5.dp.toPx()))
            drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, topLeft, arcSize, style = Stroke(w, cap = StrokeCap.Round))
        }
        content()
    }
}

/** A setting you switch on or off. The switch is a form control, so it keeps its usual shape. */
@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    val label = splitEmoji(title).second
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(value = checked, enabled = enabled, role = Role.Switch) { onChange(it) }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, color = if (enabled) RiseColors.Text else RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) Text(subtitle, color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = null,
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = RiseColors.Tap,
                    checkedThumbColor = RiseColors.OnTap,
                    checkedBorderColor = RiseColors.Tap,
                    uncheckedTrackColor = Color.Transparent,
                    uncheckedThumbColor = RiseColors.Dim,
                    uncheckedBorderColor = RiseColors.Dim,
                ),
            )
        }
        Hairline()
    }
}

/** A tick box in the tap colour: a form control, so it keeps its usual shape. The whole row toggles it. */
@Composable
fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox) { onChange(it) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(
                checkedColor = RiseColors.Tap,
                uncheckedColor = RiseColors.Tap,
                checkmarkColor = RiseColors.OnTap,
                disabledCheckedColor = RiseColors.Dim,
                disabledUncheckedColor = RiseColors.Dim,
            ),
        )
        Spacer(Modifier.width(12.dp))
        Text(label, color = if (enabled) RiseColors.Text else RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
    }
}

/** A number you change with − and +. The boxes are form controls, outlined in the tap colour. */
@Composable
fun Stepper(label: String, value: Int, onChange: (Int) -> Unit, range: IntRange, step: Int = 1, display: (Int) -> String = { it.toString() }) {
    val text = splitEmoji(label).second
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        RoundIconText("−", enabled = value - step >= range.first) { onChange((value - step).coerceIn(range)) }
        Text(
            display(value),
            color = RiseColors.Text,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.width(64.dp),
        )
        RoundIconText("+", enabled = value + step <= range.last) { onChange((value + step).coerceIn(range)) }
    }
}

/** The − and + boxes of a [Stepper]. */
@Composable
fun RoundIconText(symbol: String, enabled: Boolean = true, onClick: () -> Unit) {
    val icon = when (symbol) {
        "−", "-" -> RiseIcons.Minus
        "+" -> RiseIcons.Plus
        "‹" -> RiseIcons.Back
        "›" -> RiseIcons.Forward
        else -> null
    }
    val c = if (enabled) RiseColors.Tap else RiseColors.Hairline2
    Box(
        Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(1.5.dp, c, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (symbol == "+") "+" else if (symbol == "−" || symbol == "-") "−" else symbol },
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = c, modifier = Modifier.size(20.dp))
        else Text(symbol, color = c, style = MaterialTheme.typography.titleMedium)
    }
}

/** A single choice: radio buttons, a form control, one per row. */
@Composable
fun <T> Choices(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().selectableGroup()) {
        options.forEach { o -> RadioRow(label(o), o == selected, { onSelect(o) }) }
    }
}

/** One option of a single choice: a radio button, its label, and an optional muted line under it. */
@Composable
fun RadioRow(title: String, selected: Boolean, onClick: () -> Unit, sub: String? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = RiseColors.Tap, unselectedColor = RiseColors.Tap),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
            if (sub != null) Text(sub, color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** A [Stepper] over a short list of values, such as 33, 100, 300 and 1000. */
@Composable
fun ValueStepper(label: String, values: List<Int>, value: Int, onChange: (Int) -> Unit, display: (Int) -> String = { it.toString() }) {
    val index = values.indexOf(value).takeIf { it >= 0 } ?: values.indices.minBy { kotlin.math.abs(values[it] - value) }
    Stepper(label, index, { onChange(values[it]) }, values.indices, display = { display(values[it]) })
}

/** A thin bar filled with the progress colour. */
@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier, color: Color = RiseColors.Progress, height: Dp = 4.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(RiseColors.Hairline2),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(height / 2))
                .background(color),
        )
    }
}

/**
 * The top of a tab: the title, a muted line under it, and at most one link at the end (for example the city).
 * It sits inside a [TabPage], which gives it the page margins.
 */
@Composable
fun TabHeader(title: String, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 24.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f).padding(top = 4.dp)) {
            Text(title, color = RiseColors.Text, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 3.dp))
        }
        Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) { actions() }
    }
}

/** The top of a page: a Back link, then the page's title. */
@Composable
fun TopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Margin)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) BackLink(onBack)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) { actions() }
        }
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            color = RiseColors.Text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
        )
    }
}

/** Back: a round tinted button with a chevron that points the way the language reads. */
@Composable
fun BackLink(onBack: () -> Unit) {
    val label = L("Back", "واپس")
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(RiseColors.Tonal)
            .clickable(role = Role.Button, onClick = onBack)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.graphicsLayer { scaleX = -1f }) { Chevron(color = RiseColors.TonalInk, size = 20.dp) }
    }
}

/** One line of text that steps its size down until it fits the width. */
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

/**
 * A bottom sheet in the look's sheet colour. Used for every "pick one" question: today's fast, a prayer, the moon.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiseSheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = state,
        containerColor = RiseColors.Sheet,
        contentColor = RiseColors.Text,
        scrimColor = RiseColors.Scrim,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 0.dp,
        dragHandle = { Box(Modifier.padding(top = 12.dp, bottom = 6.dp).size(width = 40.dp, height = 5.dp).clip(RoundedCornerShape(3.dp)).background(RiseColors.Hairline2)) },
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = Margin, end = Margin, top = 12.dp, bottom = 16.dp), content = content)
    }
}

/** The one main action of a page, docked at the bottom, always in the same spot. Content fades out under it. */
@Composable
fun MainAction(label: String, onClick: () -> Unit) = DockedButton(label, Modifier, null, onClick)

/** [MainAction] with a place in its parent and an optional icon. */
@Composable
fun DockedButton(label: String, modifier: Modifier, icon: ImageVector?, onClick: () -> Unit) {
    Box(
        modifier
            .fillMaxWidth()
            .dockFade(RiseColors.Night)
            .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 10.dp),
    ) {
        MainButton(label, onClick, icon = icon)
    }
}

/** Lets one item of a padded list (a sky) run from edge to edge. */
fun Modifier.bleed(margin: Dp = Margin): Modifier = layout { m, c ->
    val extra = margin.roundToPx() * 2
    val w = c.maxWidth + extra
    val p = m.measure(c.copy(minWidth = w, maxWidth = w))
    layout(c.maxWidth, p.height) { p.place(-extra / 2, 0) }
}

/**
 * A tab's page: a scrolling list with the page margins, and the main action docked over its bottom when there is
 * one. With [bleed] the header runs from edge to edge (a sky).
 */
@Composable
fun TabPage(
    header: @Composable () -> Unit,
    action: Pair<String, () -> Unit>? = null,
    state: androidx.compose.foundation.lazy.LazyListState = androidx.compose.foundation.lazy.rememberLazyListState(),
    bleed: Boolean = false,
    actionIcon: ImageVector? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        androidx.compose.foundation.lazy.LazyColumn(
            Modifier.fillMaxSize(),
            state = state,
            contentPadding = PaddingValues(start = Margin, end = Margin, bottom = if (action != null) 120.dp else 32.dp),
        ) {
            item { if (bleed) Box(Modifier.bleed()) { header() } else header() }
            content()
        }
        if (action != null) DockedButton(action.first, Modifier.align(Alignment.BottomCenter), actionIcon, action.second)
    }
}

private val leadingEmoji = Regex("^[\\x{2190}-\\x{21FF}\\x{2300}-\\x{23FF}\\x{2460}-\\x{27BF}\\x{2B00}-\\x{2BFF}\\x{1F000}-\\x{1FAFF}\\x{FE0F}\\x{200D}]+\\s*")

/** Splits a leading emoji off a label (the data and strings keep them for notifications). The UI shows the text only. */
fun splitEmoji(label: String): Pair<ImageVector?, String> {
    val m = leadingEmoji.find(label) ?: return null to label
    return glyph(m.value) to label.substring(m.range.last + 1)
}
