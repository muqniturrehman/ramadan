package com.ramadanrise.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
 * Three looks side by side, each a small picture drawn in its own colours, so the choice is seen rather than
 * described. Choosing one changes the whole app at once.
 */
@Composable
fun ThemePicker(selected: ThemeId, modifier: Modifier = Modifier, previewHeight: Dp = 74.dp, onPick: (ThemeId) -> Unit) {
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ThemeId.entries.forEach { id ->
            val on = id == selected
            val (en, ur) = themeName(id)
            val (oen, our) = themeOrigin(id)
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(3.dp))
                    .border(if (on) 2.dp else 1.dp, if (on) RiseColors.Gold else RiseColors.Stroke, RoundedCornerShape(3.dp))
                    .selectable(selected = on, role = Role.RadioButton, onClick = { onPick(id) })
                    .padding(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box {
                    Canvas(Modifier.fillMaxWidth().height(previewHeight).clip(RoundedCornerShape(2.dp))) { drawLookPreview(id) }
                    if (on) {
                        Box(
                            Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(20.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .border(1.dp, RiseColors.NightDeep, RoundedCornerShape(2.dp))
                                .clickable(enabled = false) {},
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(Modifier.size(20.dp)) { drawRect(Palettes.of(id).gold) }
                            Icon(RiseIcons.Check, contentDescription = null, tint = Palettes.of(id).nightDeep, modifier = Modifier.size(14.dp))
                        }
                    }
                }
                Text(
                    L(en, ur),
                    color = RiseColors.Text,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    L(oen, our),
                    color = RiseColors.Dim,
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
    }
}

/** A thumbnail of a look in its own palette: an arch, an illuminated cartouche or a tile frieze. */
private fun DrawScope.drawLookPreview(id: ThemeId) {
    val p = Palettes.of(id)
    val w = size.width
    val h = size.height
    val d = density
    when (id) {
        ThemeId.SANDSTONE -> {
            drawRect(p.card)
            drawRect(p.text.copy(alpha = 0.85f), Offset(4 * d, 4 * d), Size(w - 8 * d, h - 8 * d), style = Stroke(1 * d))
            val aw = h * 0.62f
            val x0 = (w - aw) / 2
            val apex = 9 * d
            val arch = pointedArch(x0, x0 + aw, apex + aw * 0.62f, apex, h - 4 * d)
            drawPath(arch, p.nightDeep)
            drawPath(arch, p.text, style = Stroke(1.2f * d))
            drawMoon(Offset(w / 2, apex + aw * 0.55f), aw * 0.2f, 4f, p.moonLit, p.nightDeep, Color.Transparent)
            listOf(Offset(13 * d, 13 * d), Offset(w - 13 * d, 13 * d)).forEach { drawPath(starPath(it.x, it.y, 4.5f * d), p.gold) }
        }
        ThemeId.MUSHAF -> {
            drawRect(p.card)
            drawRect(p.nightDeep, Offset(8 * d, 8 * d), Size(w - 16 * d, h - 16 * d))
            drawRect(p.ornament, Offset(5 * d, 5 * d), Size(w - 10 * d, h - 10 * d), style = Stroke(2.2f * d))
            drawRect(p.gold, Offset(8.5f * d, 8.5f * d), Size(w - 17 * d, h - 17 * d), style = Stroke(0.7f * d))
            val cy = h * 0.42f
            val cart = cartouchePath(w / 2, cy, w * 0.66f, h * 0.3f)
            drawPath(cart, p.gold)
            drawPath(cart, p.ornament, style = Stroke(1 * d))
            drawCircle(p.nightDeep, h * 0.13f, Offset(w / 2, cy))
            drawCircle(p.ornament, h * 0.13f, Offset(w / 2, cy), style = Stroke(1 * d))
            drawPath(starPath(w / 2, cy, h * 0.085f), p.ornament)
            listOf(0.3f, 0.45f, 0.6f).forEach { f ->
                drawLine(p.text.copy(alpha = 0.35f), Offset(w * 0.22f + (if (f == 0.6f) w * 0.12f else 0f), h * (0.32f + f * 0.62f)), Offset(w * 0.78f - (if (f == 0.6f) w * 0.12f else 0f), h * (0.32f + f * 0.62f)), 1.2f * d)
            }
        }
        ThemeId.KASHI -> {
            drawRect(p.nightDeep)
            val tile = h * 0.36f
            drawKashiFrieze(0f, 0f, w, tile, 1.5f * d)
            drawRect(p.gold, Offset(0.75f * d, 0.75f * d), Size(w - 1.5f * d, h - 1.5f * d), style = Stroke(1.5f * d))
            val cy = tile + (h - tile) / 2
            drawMoon(Offset(w / 2, cy), h * 0.14f, 4f, p.moonLit, p.moonShade, Color.Transparent)
            drawLine(p.gold.copy(alpha = 0.5f), Offset(w * 0.2f, h - 7 * d), Offset(w * 0.8f, h - 7 * d), 1 * d)
        }
    }
}
