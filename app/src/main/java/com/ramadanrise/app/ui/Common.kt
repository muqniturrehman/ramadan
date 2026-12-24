package com.ramadanrise.app.ui

import com.ramadanrise.app.core.AppClock
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.unit.sp
import com.ramadanrise.app.core.Lang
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
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = L("Back", "واپس"), tint = RiseColors.Text)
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

@Composable
fun RiseCard(
    modifier: Modifier = Modifier,
    brush: Brush? = null,
    onClick: (() -> Unit)? = null,
    padding: Dp = 16.dp,
    border: Color = RiseColors.Stroke,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (brush != null) Modifier.background(brush) else Modifier.background(RiseColors.Card))
            .border(if (border == RiseColors.Stroke) 1.dp else 1.5.dp, border, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                color = RiseColors.Gold,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(6.dp),
            )
        }
    }
}

@Composable
fun GoldButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RiseColors.Gold, contentColor = RiseColors.Night),
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
}

@Composable
fun GhostButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = RiseColors.Text) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
    ) { Text(text, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

/** A circular progress ring with content in the middle. */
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
            val w = stroke.toPx()
            val arcSize = Size(this.size.width - w, this.size.height - w)
            val topLeft = Offset(w / 2, w / 2)
            drawArc(Color.White.copy(alpha = 0.10f), 0f, 360f, false, topLeft, arcSize, style = Stroke(w))
            drawArc(
                color, -90f, 360f * progress.coerceIn(0f, 1f), false, topLeft, arcSize,
                style = Stroke(w, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

@Composable
fun ToggleRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit, enabled: Boolean = true) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled) { onChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = if (enabled) RiseColors.Text else RiseColors.Muted, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedTrackColor = RiseColors.Gold,
                checkedThumbColor = RiseColors.Night,
                uncheckedTrackColor = RiseColors.CardHigh,
                uncheckedThumbColor = RiseColors.Dim,
            ),
        )
    }
}

@Composable
fun Stepper(label: String, value: Int, onChange: (Int) -> Unit, range: IntRange, step: Int = 1, display: (Int) -> String = { it.toString() }) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        RoundIconText("−", enabled = value - step >= range.first) { onChange((value - step).coerceIn(range)) }
        Text(
            display(value),
            color = RiseColors.Gold,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(64.dp),
        )
        RoundIconText("+", enabled = value + step <= range.last) { onChange((value + step).coerceIn(range)) }
    }
}

@Composable
fun RoundIconText(symbol: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(if (enabled) RiseColors.CardHigh else RiseColors.Card)
            .border(1.dp, RiseColors.Stroke, CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(symbol, color = if (enabled) RiseColors.Text else RiseColors.Muted, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
}

/** Pill-shaped single choice. */
@Composable
fun <T> Choices(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            val on = o == selected
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (on) RiseColors.Gold else RiseColors.CardHigh)
                    .border(1.dp, if (on) RiseColors.Gold else RiseColors.Stroke, RoundedCornerShape(14.dp))
                    .clickable { onSelect(o) }
                    .padding(vertical = 12.dp, horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(o),
                    color = if (on) RiseColors.Night else RiseColors.Text,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
fun ProgressBar(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.12f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(color),
        )
    }
}

/** Twinkling stars for night cards. Positions are fixed so they don't jump on recomposition. */
@Composable
fun Stars(modifier: Modifier = Modifier, count: Int = 14) {
    // Upper right only: clear of the pills on top, the big countdown on the left and the text lines below.
    val stars = remember { val r = Random(7); List(count) { Triple(0.64f + r.nextFloat() * 0.34f, 0.12f + r.nextFloat() * 0.5f, 0.6f + r.nextFloat() * 1.6f) } }
    Canvas(modifier) {
        stars.forEach { (x, y, s) ->
            drawCircle(Color.White.copy(alpha = 0.45f), radius = s.dp.toPx(), center = Offset(x * size.width, y * size.height))
        }
    }
}

/** A short burst of falling confetti for celebrations. */
@Composable
fun Confetti(modifier: Modifier = Modifier) {
    val colors = listOf(RiseColors.Gold, RiseColors.Dawn, RiseColors.Mint, RiseColors.Sky, RiseColors.Rose, Color.White)
    val parts = remember {
        val r = Random(System.nanoTime())
        List(70) {
            floatArrayOf(r.nextFloat(), -r.nextFloat() * 0.5f, 0.6f + r.nextFloat() * 0.9f, r.nextFloat() * 6f, r.nextFloat() * 360f, r.nextInt(colors.size).toFloat())
        }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(2800, easing = LinearEasing)) }
    Canvas(modifier) {
        val time = t.value
        if (time >= 1f) return@Canvas
        parts.forEach { p ->
            val x = p[0] * size.width + sin(time * 10f + p[3]) * 18.dp.toPx()
            val y = (p[1] + time * p[2] * 1.4f) * size.height
            val c = colors[p[5].toInt()].copy(alpha = (1f - time).coerceIn(0f, 1f))
            rotate(p[4] + time * 360f, Offset(x, y)) {
                drawRect(c, topLeft = Offset(x - 5.dp.toPx(), y - 3.dp.toPx()), size = Size(10.dp.toPx(), 6.dp.toPx()))
            }
        }
    }
}

@Composable
fun EmojiBadge(emoji: String, size: Dp = 44.dp, bg: Color = RiseColors.CardHigh) {
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Text(emoji, fontSize = (size.value * 0.48f).sp)
    }
}

@Composable
fun Pill(text: String, color: Color = RiseColors.Gold, bg: Color = color.copy(alpha = 0.16f)) {
    Text(
        text,
        color = color,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

// ------------------------------------------------------------- v2 components

/** Large title at the top of each tab, with an optional line under it and actions on the right. */
@Composable
fun TabHeader(title: String, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            if (subtitle != null) {
                Text(subtitle, color = RiseColors.Dim, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            // A greeting with a long name steps down a size and may wrap, instead of being cut off.
            Text(
                title,
                color = RiseColors.Text,
                style = if (title.length > 20) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        actions()
    }
}

/** A round icon button with a soft background. */
@Composable
fun IconAction(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, tint: Color = RiseColors.Text, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(horizontal = 4.dp)
            .size(42.dp)
            .clip(CircleShape)
            .background(RiseColors.CardHigh)
            .border(1.dp, RiseColors.Stroke, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = description, tint = tint, modifier = Modifier.size(20.dp)) }
}

/** A selectable pill for filters and categories. */
@Composable
fun TagChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text,
        color = if (selected) RiseColors.Night else RiseColors.Text,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) RiseColors.Gold else RiseColors.CardHigh)
            .border(1.dp, if (selected) RiseColors.Gold else RiseColors.Stroke, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

/** A small number tile: emoji, big value, label. */
@Composable
fun StatTile(emoji: String, value: String, label: String, modifier: Modifier = Modifier, accent: Color = RiseColors.Text) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(RiseColors.CardHigh)
            .border(1.dp, RiseColors.Stroke, RoundedCornerShape(18.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(emoji, fontSize = 20.sp)
        Text(value, color = accent, fontWeight = FontWeight.Bold, fontSize = 20.sp, maxLines = 1)
        Text(label, color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2)
    }
}

/** A badge medal: a scalloped rim in the tier's colour around the badge emoji. Grey and dimmed when locked. */
@Composable
fun Medal(emoji: String, tierColor: Color?, modifier: Modifier = Modifier, size: Dp = 64.dp) {
    val rim = tierColor ?: Color(0xFF3B4170)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val points = 20
            val path = androidx.compose.ui.graphics.Path()
            for (i in 0 until points * 2) {
                val a = Math.PI * i / points
                val rr = if (i % 2 == 0) r else r * 0.9f
                val x = c.x + (rr * kotlin.math.cos(a)).toFloat()
                val y = c.y + (rr * kotlin.math.sin(a)).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, rim)
            drawCircle(
                Brush.radialGradient(listOf(Color(0xFF3A2E7A), Color(0xFF120E33)), center = Offset(c.x - r * 0.3f, c.y - r * 0.3f), radius = r * 1.2f),
                radius = r * 0.78f, center = c,
            )
            drawCircle(rim, radius = r * 0.78f, center = c, style = Stroke(r * 0.05f))
        }
        Text(emoji, fontSize = (size.value * 0.36f).sp, color = if (tierColor == null) Color.White.copy(alpha = 0.35f) else Color.White)
    }
}

/** A short line of supporting text under a card title. */
@Composable
fun Hint(text: String, modifier: Modifier = Modifier, color: Color = RiseColors.Dim) {
    Text(text, color = color, style = MaterialTheme.typography.bodySmall, modifier = modifier)
}
