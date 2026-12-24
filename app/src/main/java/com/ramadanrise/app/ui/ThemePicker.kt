package com.ramadanrise.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ramadanrise.app.core.ThemeId

/** A look's name and where it comes from, for the picker and for screen readers. */
fun themeName(id: ThemeId): Pair<String, String> = when (id) {
    ThemeId.SANDSTONE -> "Sandstone" to "سنگِ سرخ"
    ThemeId.MUSHAF -> "Mushaf" to "مصحف"
    ThemeId.KASHI -> "Kashi" to "کاشی"
}

fun themeOrigin(id: ThemeId): Pair<String, String> = when (id) {
    ThemeId.SANDSTONE -> "Badshahi Mosque at night" to "بادشاہی مسجد کی رات"
    ThemeId.MUSHAF -> "An illuminated Quran page" to "سنہری قرآنی صفحہ"
    ThemeId.KASHI -> "Lahore's blue tiles" to "لاہور کی نیلی ٹائلیں"
}

/**
 * Three looks side by side, each a small picture of Today drawn in its own colours, so the choice is seen rather
 * than described. It is a single choice, so each look has a radio button under it. Choosing one changes the whole
 * app at once.
 */
@Composable
fun ThemePicker(selected: ThemeId, modifier: Modifier = Modifier, previewHeight: Dp = 120.dp, onPick: (ThemeId) -> Unit) {
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ThemeId.entries.forEach { id ->
            val on = id == selected
            val (en, ur) = themeName(id)
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onPick(id) })
                    .padding(bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Canvas(
                    Modifier
                        .fillMaxWidth()
                        .height(previewHeight)
                        .clip(RoundedCornerShape(12.dp))
                        .border(if (on) 2.dp else 1.dp, if (on) RiseColors.Tap else RiseColors.Hairline2, RoundedCornerShape(12.dp)),
                ) { drawLookPreview(id) }
                Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = on,
                        onClick = null,
                        colors = RadioButtonDefaults.colors(selectedColor = RiseColors.Tap, unselectedColor = RiseColors.Tap),
                    )
                    Text(
                        L(en, ur),
                        color = RiseColors.Text,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
    }
}

/** A thumbnail of Today in a look's colours: its faint background ornament, a countdown, and the tap-coloured button. */
private fun DrawScope.drawLookPreview(id: ThemeId) {
    val p = Palettes.of(id)
    val w = size.width
    val h = size.height
    val d = density
    drawRect(p.night)
    // The look's ornament, as faint as on Today.
    when (id) {
        ThemeId.SANDSTONE -> {
            val aw = w * 0.62f
            val x0 = (w - aw) / 2
            val arch = pointedArch(x0, x0 + aw, h * 0.42f, h * 0.12f, h * 0.66f, close = false)
            drawPath(arch, p.deco, style = Stroke(1.2f * d))
        }
        ThemeId.MUSHAF -> {
            drawRect(p.deco, Offset(w * 0.14f, h * 0.12f), Size(w * 0.72f, h * 0.52f), style = Stroke(1.2f * d))
            drawRect(p.deco, Offset(w * 0.14f + 3 * d, h * 0.12f + 3 * d), Size(w * 0.72f - 6 * d, h * 0.52f - 6 * d), style = Stroke(0.6f * d))
        }
        ThemeId.KASHI -> {
            listOf(0.2f, 0.4f, 0.6f, 0.8f).forEach { f -> drawPath(starPath(w * f, h * 0.14f, 4.5f * d), p.deco, style = Stroke(1 * d)) }
        }
    }
    // Title line and countdown in the look's ink.
    drawRoundRect(p.text.copy(alpha = 0.9f), Offset(w * 0.3f, h * 0.30f), Size(w * 0.4f, 3.5f * d), androidx.compose.ui.geometry.CornerRadius(2 * d))
    drawRoundRect(p.text, Offset(w * 0.22f, h * 0.38f), Size(w * 0.56f, 9 * d), androidx.compose.ui.geometry.CornerRadius(3 * d))
    // The day bar in the progress colour.
    drawRoundRect(p.hairline2, Offset(w * 0.2f, h * 0.56f), Size(w * 0.6f, 2.5f * d), androidx.compose.ui.geometry.CornerRadius(2 * d))
    drawRoundRect(p.progress, Offset(w * 0.2f, h * 0.56f), Size(w * 0.36f, 2.5f * d), androidx.compose.ui.geometry.CornerRadius(2 * d))
    // The main button.
    drawRoundRect(p.gold, Offset(w * 0.1f, h * 0.74f), Size(w * 0.8f, h * 0.13f), androidx.compose.ui.geometry.CornerRadius(4 * d))
}
