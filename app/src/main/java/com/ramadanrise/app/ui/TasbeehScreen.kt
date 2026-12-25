package com.ramadanrise.app.ui

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.BeadView
import com.ramadanrise.app.core.ImamBead
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.Tasbeeh
import com.ramadanrise.app.core.TasbeehEvent
import com.ramadanrise.app.core.TasbeehGroup
import com.ramadanrise.app.core.TasbeehPreset
import com.ramadanrise.app.core.TasbeehPrefs
import com.ramadanrise.app.core.TasbeehState
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.data.Celebration
import com.ramadanrise.app.data.Repo
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// The tasbeeh: a misbaha of light under a night sky, the same in every look, like the big moments.
// Everything below Undo and Reset counts, so a thumb can count without looking: each count lights the next bead
// with a click you can feel, every 33 the ring flares, and a guided set moves on to its next phrase by itself.
// Undo and Reset sit above the counting area, away from the thumb, and a reset can be undone. The count is saved
// after every tap, the screen stays on, and the volume keys count too. There are no ads on this page.

/** While the tasbeeh is open, either volume key counts one. MainActivity hands the key presses over. */
object VolumeKeys {
    @Volatile
    var onPress: (() -> Unit)? = null
}

private object Ink {
    val Gold = Color(0xFFFFC86E)
    val GoldDeep = Color(0xFFE39A33)
    val GoldHi = Color(0xFFFFF4D6)
    val Link = Color(0xFFFFC970)
    val Glass = Color(0x17FFFFFF)
    val GlassLine = Color(0x29FFFFFF)
    val BeadDark = Color(0xFF161C48)
    val BeadMid = Color(0xFF2C3574)
    val BeadRim = Color(0x40FFFFFF)
    val Thread = Color(0x4DFFC86E)
}

private val Ground = Brush.verticalGradient(
    0f to Color(0xFF050A22), .36f to Color(0xFF0B1642), .7f to Color(0xFF17194A), 1f to Color(0xFF2B1631),
)

@Composable
fun TasbeehScreen(arg: String = "") {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val state by Repo.tasbeeh.collectAsStateWithLifecycle()
    val prefs by Repo.tasbeehPrefs.collectAsStateWithLifecycle()
    val phase = rememberPhase(s)
    val year = phase.period.hijriYear
    val ramadanDay = phase.period.dayOf(phase.today.date)
    val dayKey = ramadanDay ?: phase.today.date.toEpochDay().toInt()
    val log = logs[year] ?: RamadanLog(year)
    val today = if (log.dhikrDay == dayKey) log.dhikrToday else 0
    val dailyGoal = s.goals.dhikrDaily
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val view = LocalView.current
    val buzz = remember(ctx) { TasbeehBuzz(ctx) }
    val reduced = rememberReducedMotion()

    // A link can open a given tasbeeh (a dua's counter, a reminder).
    LaunchedEffect(arg) {
        if (Tasbeeh.find(arg) != null) Repo.switchTasbeeh(arg)
    }

    val preset = Tasbeeh.byId(state.presetId)
    val target = Tasbeeh.target(preset, state.step, prefs.goal)
    val finished = Tasbeeh.finished(state, prefs.goal)
    val beads = Tasbeeh.beads(state.count, target)

    val history = remember { mutableStateListOf<TasbeehState>() }
    var ticks by remember { mutableIntStateOf(0) }
    var flare by remember { mutableIntStateOf(0) }
    var tapAt by remember { mutableStateOf(Offset.Unspecified) }
    var cleared by remember { mutableStateOf<TasbeehState?>(null) }
    var notice by remember { mutableStateOf<Tx?>(null) }
    var pending by remember { mutableStateOf<Celebration?>(null) }
    var picking by remember { mutableStateOf(false) }
    var tuning by remember { mutableStateOf(false) }

    fun count(at: Offset?) {
        val cur = Repo.tasbeeh.value
        val p = Repo.tasbeehPrefs.value
        val (next, ev) = Tasbeeh.tap(cur, p.goal)
        if (ev == TasbeehEvent.NONE) return
        history.add(cur)
        if (history.size > 500) history.removeAt(0)
        Repo.setTasbeeh(next)
        cleared = null
        ticks++
        tapAt = at ?: Offset.Unspecified
        if (ev != TasbeehEvent.COUNT) flare++
        if (p.vibrate) {
            when (ev) {
                TasbeehEvent.COUNT -> buzz.tick()
                TasbeehEvent.ROUND -> buzz.round()
                TasbeehEvent.STEP -> buzz.step()
                else -> buzz.done()
            }
        }
        if (ev == TasbeehEvent.TARGET || ev == TasbeehEvent.DONE) Moments.chime(ctx)
        val c = Repo.addDhikr(year, dayKey, 1, dailyGoal, ramadanDay)
        if (c != null) {
            val b = c.badges.lastOrNull()
            notice = if (b != null) Tx("New badge: ${b.badge.title.en}", "نیا بیج: ${b.badge.title.ur}")
            else Tx("Daily goal reached: $dailyGoal today", "روزانہ ہدف مکمل: آج $dailyGoal")
            // A badge gets its big moment, but not in the middle of counting: when the set is done, or on leaving.
            if (b != null) pending = c
        }
        if (ev == TasbeehEvent.DONE) pending?.let { nav.celebrate(it); pending = null }
    }

    fun undo() {
        val prev = history.removeLastOrNull() ?: return
        Repo.setTasbeeh(prev)
        Repo.removeDhikr(year, dayKey)
        if (Repo.tasbeehPrefs.value.vibrate) buzz.tick()
    }

    fun reset() {
        val cur = Repo.tasbeeh.value
        cleared = if (cur.started) cur else null
        history.clear()
        Repo.setTasbeeh(TasbeehState(cur.presetId))
    }

    val onCount by rememberUpdatedState<(Offset?) -> Unit> { at -> count(at) }

    // Count without looking: the screen stays on, and the volume keys count while this page is open.
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    DisposableEffect(prefs.volumeKeys) {
        VolumeKeys.onPress = if (prefs.volumeKeys) ({ onCount(null) }) else null
        onDispose { VolumeKeys.onPress = null }
    }
    // The night sky needs light status bar icons, whatever the look.
    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        val wasLight = bars?.isAppearanceLightStatusBars
        val navWasLight = bars?.isAppearanceLightNavigationBars
        bars?.isAppearanceLightStatusBars = false
        bars?.isAppearanceLightNavigationBars = false
        onDispose {
            if (wasLight != null) bars.isAppearanceLightStatusBars = wasLight
            if (navWasLight != null) bars.isAppearanceLightNavigationBars = navWasLight
        }
    }
    val leaving by rememberUpdatedState(pending)
    DisposableEffect(Unit) { onDispose { leaving?.let { nav.celebrate(it) } } }
    LaunchedEffect(notice) { if (notice != null) { delay(3_500); notice = null } }
    LaunchedEffect(cleared) { if (cleared != null) { delay(6_000); cleared = null } }

    val light = when {
        finished -> 1f
        preset.guided -> Tasbeeh.setProgress(state).let { (a, b) -> a / b.toFloat() }
        target != null -> (state.count / target.toFloat()).coerceAtMost(1f)
        else -> beads.lit / Tasbeeh.BEADS.toFloat()
    }

    Box(Modifier.fillMaxSize().background(Ground)) {
        StarsCanvas(Modifier.fillMaxWidth().fillMaxHeight(.5f), 36, 29, .8f)
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // Nastaliq letters stand taller than their line, so Urdu gets a little more room above the title.
            val headTop = if (s.lang == Lang.UR) 10.dp else 4.dp
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = 12.dp, end = 12.dp, top = headTop), verticalAlignment = Alignment.CenterVertically) {
                GlassButton(RiseIcons.Back, L("Back", "واپس")) { nav.pop() }
                Text(
                    L("Tasbeeh", "تسبیح"), color = SkyInk.Title, style = MaterialTheme.typography.titleMedium.onSky(),
                    modifier = Modifier.weight(1f).padding(horizontal = 14.dp), maxLines = 1,
                )
                GlassButton(RiseIcons.Sliders, L("Counter settings", "کاؤنٹر کی ترتیبات")) { tuning = true }
            }
            PhraseCard(preset, state, prefs.goal, { picking = true }, Modifier.padding(horizontal = 16.dp))
            if (preset.guided) StepTrack(preset, state, finished, Modifier.padding(start = 22.dp, end = 22.dp, top = 12.dp))
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                GlassPill(RiseIcons.StepBack, L("Undo", "ایک واپس"), enabled = history.isNotEmpty()) { undo() }
                GlassPill(RiseIcons.Undo, L("Reset", "نئے سرے سے"), enabled = state.started) { reset() }
            }

            // The counting area: everything from here to the bottom edge.
            val countLabel = L("Count one", "ایک گنیں")
            val said = when {
                finished -> L("Done", "مکمل")
                target != null -> L("${state.count} of $target", "$target میں سے ${state.count}")
                else -> "${state.count}"
            }
            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) { detectTapGestures(onTap = { onCount(it) }) }
                    .semantics {
                        role = Role.Button
                        contentDescription = "$countLabel. $said"
                        onClick(countLabel) { onCount(null); true }
                    },
            ) {
                // Room under the ring for the hint, or the buttons once a set is done. The same in every state, so the
                // ring never jumps while counting.
                val d = minOf(maxWidth - 36.dp, (maxHeight - 84.dp) / 1.1f).coerceIn(150.dp, 330.dp)
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(d, d * 1.1f)) {
                        if (finished) BreathingGlow(Modifier.size(d).align(Alignment.TopCenter))
                        BeadRing(beads, ticks, flare, light, Modifier.fillMaxSize())
                        if (finished) SparkFountain(Modifier.size(d).align(Alignment.TopCenter), rMin = d.value * .2f, rMax = d.value * .48f)
                        if (flare > 0 && !reduced) {
                            Sparks(flare, Modifier.size(d).align(Alignment.TopCenter), rMin = d.value * .34f, rMax = d.value * .56f, n = 18, seed = flare)
                        }
                        Box(Modifier.size(d).align(Alignment.TopCenter), contentAlignment = Alignment.Center) {
                            CountFace(preset, state, target, finished, beads, ticks, d.value)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (finished) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MainButton(
                                L("Start again", "دوبارہ شروع کریں"), { history.clear(); Repo.setTasbeeh(TasbeehState(preset.id)) },
                                Modifier.weight(1f), height = 52.dp, colors = ButtonInk.Gold,
                            )
                            GlassPill(RiseIcons.Beads, L("Another dhikr", "دوسرا ذکر"), enabled = true, Modifier.heightIn(min = 52.dp)) { picking = true }
                        }
                    } else {
                        if (!state.started && history.isEmpty()) {
                            Text(
                                if (prefs.volumeKeys) L("Tap anywhere here to count, or press a volume key", "یہاں کہیں بھی ٹیپ کریں، یا والیوم کا بٹن دبائیں")
                                else L("Tap anywhere here to count", "گننے کے لیے یہاں کہیں بھی ٹیپ کریں"),
                                color = Ink.Gold, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                        Text(
                            if (today >= dailyGoal) L("Today $today · daily goal done ✓", "آج $today · روزانہ ہدف مکمل ✓")
                            else L("Today $today of $dailyGoal", "آج $dailyGoal میں سے $today"),
                            color = SkyInk.Soft, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                }
                Ripple(tapAt, ticks, Modifier.fillMaxSize())
                Notice(notice, RiseIcons.Sparkle, Modifier.align(Alignment.TopCenter).padding(top = 10.dp))
                androidx.compose.animation.AnimatedVisibility(
                    cleared != null, Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
                    enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut(),
                ) {
                    Row(
                        Modifier.clip(RoundedCornerShape(24.dp)).background(Color(0xF0201A3E)).border(1.dp, Ink.GlassLine, RoundedCornerShape(24.dp))
                            .padding(start = 18.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(L("Count cleared", "گنتی صاف ہو گئی"), color = SkyInk.Text, style = MaterialTheme.typography.bodyMedium)
                        SkyLink(L("Undo", "واپس لائیں")) {
                            cleared?.let { if (it.presetId == Repo.tasbeeh.value.presetId) Repo.setTasbeeh(it) }
                            cleared = null
                        }
                    }
                }
            }
        }
    }

    if (picking) {
        val shelf by Repo.tasbeehShelf.collectAsStateWithLifecycle()
        PresetSheet(state, shelf, prefs.goal, onPick = { id ->
            picking = false
            if (id != Repo.tasbeeh.value.presetId) {
                history.clear()
                cleared = null
                Repo.switchTasbeeh(id)
            }
        }, onDismiss = { picking = false })
    }
    if (tuning) TuneSheet(prefs) { tuning = false }
}

// ------------------------------------------------------------------ parts

/** The phrase to say: Arabic, how it reads, what it means, and its virtue with the reference. Tap to change it. */
@Composable
private fun PhraseCard(p: TasbeehPreset, s: TasbeehState, goal: Int, onClick: () -> Unit, modifier: Modifier) {
    val kicker = when (p.group) {
        TasbeehGroup.GUIDED -> p.title.str()
        TasbeehGroup.HUNDRED -> p.group.title.str()
        TasbeehGroup.ANY -> if (goal > 0) L("Your goal: $goal", "آپ کا ہدف: $goal") else L("No limit", "کوئی حد نہیں")
    }
    val change = L("Change", "بدلیں")
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Ink.Glass)
            .border(1.dp, Ink.GlassLine, RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClickLabel = L("Choose a dhikr", "ذکر منتخب کریں"), onClick = onClick)
            .padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(kicker, color = SkyInk.Soft, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            Row(Modifier.heightIn(min = 36.dp).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(change, color = Ink.Link, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(2.dp))
                Icon(RiseIcons.Down, null, tint = Ink.Link, modifier = Modifier.size(18.dp))
            }
        }
        AnimatedContent(
            p.id to s.step,
            transitionSpec = { (fadeIn(tween(280)) + slideInVertically(tween(280)) { it / 5 }) togetherWith fadeOut(tween(140)) },
            label = "phrase",
        ) { (id, i) ->
            val st = Tasbeeh.byId(id).steps[i]
            Column(Modifier.fillMaxWidth().padding(end = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (st.arabic.isNotEmpty()) ArabicLine(st.arabic)
                else Text(L("Your own dhikr", "اپنا ذکر"), color = SkyInk.Title, style = MaterialTheme.typography.titleLarge.onSky(), modifier = Modifier.padding(vertical = 8.dp))
                if (st.translit.isNotEmpty()) {
                    Text(st.translit, color = SkyInk.Text, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text(st.meaning.str(), color = SkyInk.Soft, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        val virtue = p.virtue
        if (virtue != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                virtue.str(), color = Ink.Gold, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
            )
            p.source?.let {
                Text(
                    it.str(), color = SkyInk.Soft, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().padding(end = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun ArabicLine(text: String) {
    val size = when {
        text.length <= 22 -> 34
        text.length <= 46 -> 27
        else -> 21
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text, color = SkyInk.Title, fontFamily = Amiri, fontSize = size.sp, lineHeight = (size * 1.6f).sp,
            textAlign = TextAlign.Center, style = TextStyle(shadow = SkyInk.Glow), modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A guided set's phrases as segments: done ones full, the current one filling, the rest waiting. */
@Composable
private fun StepTrack(p: TasbeehPreset, s: TasbeehState, finished: Boolean, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        p.steps.forEachIndexed { i, st ->
            val t = st.target ?: 1
            val done = finished || i < s.step
            val now = !finished && i == s.step
            val frac = when {
                done -> 1f
                now -> s.count / t.toFloat()
                else -> 0f
            }
            val shown by animateFloatAsState(frac, tween(220), label = "seg")
            Column(Modifier.weight(if (t <= 1) .45f else 1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x24FFFFFF))) {
                    Box(Modifier.fillMaxWidth(shown).fillMaxHeight().background(Brush.horizontalGradient(listOf(Ink.GoldDeep, Ink.Gold))))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        done -> "✓ $t"
                        now -> "${s.count}/$t"
                        else -> "$t"
                    },
                    color = if (now) Ink.Gold else SkyInk.Soft,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (now) FontWeight.SemiBold else FontWeight.Normal),
                    maxLines = 1,
                )
            }
        }
    }
}

/** The number in the middle of the ring, with what it is out of. It springs a little with every count. */
@Composable
private fun CountFace(p: TasbeehPreset, s: TasbeehState, target: Int?, finished: Boolean, v: BeadView, ticks: Int, ringDp: Float) {
    val reduced = rememberReducedMotion()
    val pop = remember { Animatable(1f) }
    LaunchedEffect(ticks) {
        if (ticks > 0 && !reduced) {
            pop.snapTo(1.09f)
            pop.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
        }
    }
    val number = if (finished) p.total else s.count
    val size = (ringDp * if (number >= 1000) .19f else .25f).coerceIn(40f, 86f)
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            "$number", color = SkyInk.Title,
            style = numStyle(size, FontWeight.SemiBold).copy(shadow = SkyInk.Glow),
            modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value },
        )
        val (label, gold) = when {
            finished -> L("MashaAllah", "ماشاءاللہ") to true
            target != null && s.count >= target -> L("✓ $target · keep going", "✓ $target · جاری رکھیں") to true
            target == 1 -> L("Say it once", "ایک بار پڑھیں") to false
            target != null -> L("of $target", "$target میں سے") to false
            else -> L("Round ${v.round}", "چکر ${v.round}") to false
        }
        Text(label, color = if (gold) Ink.Gold else SkyInk.Soft, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
    }
}

/**
 * The misbaha: 33 beads round the ring, the imam bead and its tassel at the bottom. Counted beads glow like lanterns,
 * the newest one pops, the next one waits with a soft ring, and the light behind the ring grows as the count does.
 * In Urdu the beads run the other way round, as the page reads.
 */
@Composable
private fun BeadRing(v: BeadView, ticks: Int, flare: Int, light: Float, modifier: Modifier) {
    val reduced = rememberReducedMotion()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val pop = remember { Animatable(1f) }
    LaunchedEffect(ticks) {
        if (ticks > 0 && !reduced) {
            pop.snapTo(0f)
            pop.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
    }
    val fl = remember { Animatable(0f) }
    LaunchedEffect(flare) {
        if (flare > 0 && !reduced) {
            fl.snapTo(1f)
            fl.animateTo(0f, tween(1300, easing = LinearOutSlowInEasing))
        }
    }
    val ping by rememberLoop(1500)
    val breathe by rememberLoop(2600, still = .5f)
    val glow by animateFloatAsState(light, tween(450), label = "light")
    Canvas(modifier) {
        val w = size.width
        val center = Offset(w / 2, w / 2)
        val r = w * .4f
        val gap = 15f
        val span = 360f - 2 * gap
        val stepDeg = span / (Tasbeeh.BEADS - 1)
        val br = (2 * PI.toFloat() * r * span / 360f / (Tasbeeh.BEADS - 1)) * .34f
        val line = 1.3.dp.toPx()
        fun at(deg: Float): Offset {
            val a = Math.toRadians(deg.toDouble())
            return Offset(center.x + r * cos(a).toFloat(), center.y + r * sin(a).toFloat())
        }
        fun beadAt(i: Int) = at(if (rtl) 90f - gap - i * stepDeg else 90f + gap + i * stepDeg)

        // Lamplight behind the ring.
        val k = (.2f + .55f * glow + .45f * fl.value).coerceIn(0f, 1f)
        drawCircle(
            Brush.radialGradient(0f to Color(0x70FFB547), .55f to Color(0x26FF9A2E), 1f to Color(0x00FF9A2E), center = center, radius = r * 1.4f),
            r * 1.4f, center, alpha = k,
        )
        // The thread, and the two ends tied to the imam bead.
        val imam = Offset(center.x, center.y + r)
        drawArc(Ink.Thread, if (rtl) 90f - gap - span else 90f + gap, span, false, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r), style = Stroke(line))
        drawLine(Ink.Thread, at(90f + gap), imam, line)
        drawLine(Ink.Thread, at(90f - gap), imam, line)
        if (fl.value > 0f) drawCircle(Ink.Gold, r, center, alpha = .32f * fl.value, style = Stroke(br * 2.8f))

        for (i in 0 until Tasbeeh.BEADS) {
            val c = beadAt(i)
            val lit = i < v.lit
            val newest = lit && i == v.lit - 1
            bead(c, br * if (newest) 1f + .6f * (1f - pop.value) else 1f, lit, glow = if (newest) 1f + (1f - pop.value) else 1f)
            if (!lit && fl.value > 0f) bead(c, br, true, alpha = fl.value)
        }
        // The next bead waits with a soft ring.
        if (v.lit < Tasbeeh.BEADS && v.imam != ImamBead.LIT) {
            val c = beadAt(v.lit)
            drawCircle(Ink.Gold, br * (1.2f + .9f * ping), c, alpha = (.85f * (1 - ping)).coerceIn(0f, 1f), style = Stroke(1.4.dp.toPx()))
        }

        // The imam bead and its tassel.
        val ir = br * 1.55f
        val tasselTop = Offset(imam.x, imam.y + ir * .95f)
        val strands = 9
        val len = w * .13f
        val lit = v.imam == ImamBead.LIT
        for (j in 0 until strands) {
            val f = j / (strands - 1f) - .5f
            val end = Offset(tasselTop.x + f * len * .55f, tasselTop.y + len * (1f - .1f * f * f))
            val path = Path().apply {
                moveTo(tasselTop.x, tasselTop.y)
                quadraticTo(tasselTop.x + f * len * .12f, tasselTop.y + len * .5f, end.x, end.y)
            }
            drawPath(path, if (lit) Ink.Gold else Ink.Thread, alpha = if (lit) .9f else .8f, style = Stroke(1.1.dp.toPx(), cap = StrokeCap.Round))
        }
        drawRoundRect(
            if (lit) Ink.GoldDeep else Color(0xFF6D5A3C), Offset(tasselTop.x - ir * .45f, tasselTop.y - ir * .25f), Size(ir * .9f, ir * .55f),
            androidx.compose.ui.geometry.CornerRadius(ir * .2f),
        )
        when (v.imam) {
            ImamBead.LIT -> bead(imam, ir * (1f + .06f * sin(2 * PI.toFloat() * breathe)), true, glow = 1.5f)
            ImamBead.DUE -> {
                bead(imam, ir, false)
                drawCircle(Ink.Gold, ir * (1.15f + .8f * ping), imam, alpha = (.9f * (1 - ping)).coerceIn(0f, 1f), style = Stroke(1.6.dp.toPx()))
            }
            ImamBead.DIM -> {
                bead(imam, ir, false)
                drawCircle(Ink.Thread, ir, imam, style = Stroke(1.2.dp.toPx()))
            }
        }
    }
}

/** One bead: dark glass when waiting, a glowing gold pearl when counted. */
private fun DrawScope.bead(c: Offset, r: Float, lit: Boolean, glow: Float = 1f, alpha: Float = 1f) {
    if (lit) {
        val gr = r * 2.7f * glow.coerceAtLeast(1f)
        drawCircle(
            Brush.radialGradient(0f to Color(0xC8FFD27A), .45f to Color(0x55FFB547), 1f to Color(0x00FF9A2E), center = c, radius = gr),
            gr, c, alpha = (.85f * alpha * glow.coerceAtMost(1.3f)).coerceIn(0f, 1f),
        )
        drawCircle(
            Brush.radialGradient(0f to Ink.GoldHi, .5f to Ink.Gold, 1f to Ink.GoldDeep, center = c + Offset(-r * .35f, -r * .4f), radius = r * 1.6f),
            r, c, alpha = alpha,
        )
    } else {
        drawCircle(
            Brush.radialGradient(0f to Ink.BeadMid, 1f to Ink.BeadDark, center = c + Offset(-r * .3f, -r * .35f), radius = r * 1.5f),
            r, c, alpha = alpha,
        )
        drawCircle(Ink.BeadRim, r, c, alpha = alpha, style = Stroke(r * .14f))
    }
    drawCircle(Color.White, r * .26f, c + Offset(-r * .36f, -r * .4f), alpha = alpha * if (lit) .85f else .2f)
}

/** A ring of light that spreads from where the finger touched. */
@Composable
private fun Ripple(at: Offset, ticks: Int, modifier: Modifier) {
    val reduced = rememberReducedMotion()
    val t = remember { Animatable(1f) }
    LaunchedEffect(ticks) {
        if (ticks > 0 && !reduced && at.isSpecified) {
            t.snapTo(0f)
            t.animateTo(1f, tween(560, easing = LinearOutSlowInEasing))
        }
    }
    if (!at.isSpecified) return
    Canvas(modifier) {
        val p = t.value
        if (p >= 1f) return@Canvas
        val rr = 16.dp.toPx() + 64.dp.toPx() * p
        drawCircle(
            Brush.radialGradient(listOf(Color(0x55FFC86E), Color(0x00FFC86E)), center = at, radius = rr),
            rr, at, alpha = 1 - p,
        )
        drawCircle(Ink.Gold, rr, at, alpha = .5f * (1 - p), style = Stroke(1.6.dp.toPx()))
    }
}

/** A short line of good news (the daily goal, a new badge) that shows for a moment. */
@Composable
private fun Notice(text: Tx?, icon: ImageVector, modifier: Modifier) {
    var last by remember { mutableStateOf<Tx?>(null) }
    if (text != null) last = text
    AnimatedVisibility(text != null, modifier, enter = fadeIn() + slideInVertically { -it / 2 }, exit = fadeOut()) {
        Row(
            Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x33FFC86E)).border(1.dp, Color(0x66FFC86E), RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = Ink.Gold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text(last?.str().orEmpty(), color = SkyInk.Title, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun GlassButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Ink.Glass)
            .border(1.dp, Ink.GlassLine, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = SkyInk.Text, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun GlassPill(icon: ImageVector, text: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier
            .graphicsLayer { alpha = if (enabled) 1f else .38f }
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(Ink.Glass)
            .border(1.dp, Ink.GlassLine, RoundedCornerShape(22.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = SkyInk.Text, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = SkyInk.Text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp * labelScale()), maxLines = 1)
    }
}

@Composable
private fun SkyLink(text: String, onClick: () -> Unit) {
    Box(
        Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Ink.Link, style = MaterialTheme.typography.labelLarge)
    }
}

// ------------------------------------------------------------------ sheets

@Composable
private fun PresetSheet(current: TasbeehState, shelf: Map<String, TasbeehState>, goal: Int, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    RiseSheet(onDismiss) {
        TitleText(L("Choose a dhikr", "ذکر منتخب کریں"))
        Column(Modifier.verticalScroll(rememberScrollState()).selectableGroup()) {
            TasbeehGroup.entries.forEach { g ->
                Spacer(Modifier.height(16.dp))
                SectionTitle(g.title.str())
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Tasbeeh.presets.filter { it.group == g }.forEach { p ->
                        val at = if (p.id == current.presetId) current else shelf[p.id]
                        PresetRow(p, p.id == current.presetId, at, goal) { onPick(p.id) }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun PresetRow(p: TasbeehPreset, selected: Boolean, at: TasbeehState?, goal: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val sub = when {
        p.pattern != null -> p.pattern!!
        goal > 0 -> L("Your goal: $goal", "آپ کا ہدف: $goal")
        else -> L("No limit", "کوئی حد نہیں")
    }
    // Where it was left, so a half-done dhikr is easy to find again.
    val said = at?.takeIf { it.started }?.let { if (p.guided) Tasbeeh.setProgress(it).first else it.count }
    val line = if (said != null) sub + "  ·  " + L("$said so far", "اب تک $said") else sub
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(if (selected) RiseColors.Tap.copy(alpha = .14f) else RiseColors.CardHigh)
            .then(if (selected) Modifier.border(2.dp, RiseColors.Tap, shape) else Modifier)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(p.title.str(), color = RiseColors.Text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp * labelScale()), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(line, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, maxLines = 1)
        }
        val ar = if (p.guided) "" else p.steps[0].arabic
        if (ar.isNotEmpty() && ar.length <= 46) {
            Spacer(Modifier.width(12.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(ar, color = RiseColors.Text, fontFamily = Amiri, fontSize = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            }
        }
        if (selected) {
            Spacer(Modifier.width(10.dp))
            Icon(RiseIcons.Check, null, tint = RiseColors.Tap, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun TuneSheet(prefs: TasbeehPrefs, onDismiss: () -> Unit) {
    RiseSheet(onDismiss) {
        TitleText(L("Counter settings", "کاؤنٹر کی ترتیبات"))
        Spacer(Modifier.height(12.dp))
        SectionTitle(L("Goal for any-time dhikr", "کسی بھی وقت کے ذکر کا ہدف"))
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Tasbeeh.goals.forEach { g ->
                val on = g == prefs.goal
                Box(
                    Modifier
                        .weight(if (g == 0) 1.6f else 1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (on) RiseColors.Tap else RiseColors.CardHigh)
                        .clickable(role = Role.RadioButton) { Repo.updateTasbeehPrefs { it.copy(goal = g) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (g == 0) L("No limit", "کوئی حد نہیں") else "$g",
                        color = if (on) RiseColors.OnTap else RiseColors.Text, style = MaterialTheme.typography.labelLarge, maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        MutedText(L("Guided sets and the 100-a-day dhikr keep their own counts.", "مکمل تسبیحات اور دن میں 100 بار والے اذکار کی اپنی گنتی ہوتی ہے۔"))
        Spacer(Modifier.height(12.dp))
        ToggleRow(
            L("Vibrate on each count", "ہر گنتی پر وائبریشن"), L("A stronger buzz after every 33.", "ہر 33 کے بعد زیادہ زور سے۔"),
            prefs.vibrate, { v -> Repo.updateTasbeehPrefs { it.copy(vibrate = v) } },
        )
        ToggleRow(
            L("Count with the volume keys", "والیوم بٹن سے گنیں"),
            L("While this page is open, either volume key adds one.", "یہ صفحہ کھلا ہو تو والیوم کا کوئی بھی بٹن ایک گنتا ہے۔"),
            prefs.volumeKeys, { v -> Repo.updateTasbeehPrefs { it.copy(volumeKeys = v) } },
        )
        Spacer(Modifier.height(8.dp))
        MutedText(
            L(
                "The screen stays on while you count. Each dhikr keeps its own count, saved after every tap, so you can leave and come back.",
                "گنتے وقت اسکرین بند نہیں ہوتی۔ ہر ذکر کی اپنی گنتی ہر ٹیپ کے بعد محفوظ ہو جاتی ہے، آپ جا کر واپس آ سکتے ہیں۔",
            ),
        )
    }
}

// ------------------------------------------------------------------ feel

/**
 * The counter's own buzz, so counts can be felt without looking: a click per count, a heavier click every 33, a
 * double click when a phrase is done, and a short pattern when the whole tasbeeh is. It uses the phone's own
 * ready-made effects where there are some.
 */
private class TasbeehBuzz(ctx: Context) {
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= 31) {
            ctx.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            ctx.getSystemService(Vibrator::class.java)
        }
    }.getOrNull()

    fun tick() = effect(if (Build.VERSION.SDK_INT >= 29) VibrationEffect.EFFECT_CLICK else -1, 18)
    fun round() = effect(if (Build.VERSION.SDK_INT >= 29) VibrationEffect.EFFECT_HEAVY_CLICK else -1, 55)
    fun step() = effect(if (Build.VERSION.SDK_INT >= 29) VibrationEffect.EFFECT_DOUBLE_CLICK else -1, 90)
    fun done() = play(VibrationEffect.createWaveform(longArrayOf(0, 70, 90, 70, 90, 160), -1))

    private fun effect(id: Int, fallbackMs: Long) = play(
        if (Build.VERSION.SDK_INT >= 29 && id >= 0) VibrationEffect.createPredefined(id)
        else VibrationEffect.createOneShot(fallbackMs, VibrationEffect.DEFAULT_AMPLITUDE),
    )

    private fun play(e: VibrationEffect) {
        val v = vibrator ?: return
        runCatching { if (v.hasVibrator()) v.vibrate(e) }
    }
}
