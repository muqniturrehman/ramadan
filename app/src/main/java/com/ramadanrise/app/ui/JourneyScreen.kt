package com.ramadanrise.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.Badge
import com.ramadanrise.app.core.BadgeStats
import com.ramadanrise.app.core.Badges
import com.ramadanrise.app.core.Certificate
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Fitrana
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Habit
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.RamadanPeriod
import com.ramadanrise.app.core.Tier
import com.ramadanrise.app.data.Groups
import com.ramadanrise.app.data.Repo
import java.time.LocalDate

private val ashraNames = listOf(
    "Mercy" to "رحمت",
    "Forgiveness" to "مغفرت",
    "Freedom from the Fire" to "جہنم سے نجات",
)

/** The last Ramadan day that can be logged now: none before Ramadan, today during it, all of them after. */
private fun lastEditable(period: RamadanPeriod, today: LocalDate): Int = when {
    today.isBefore(period.start) -> 0
    else -> period.dayOf(today) ?: period.length
}

@Composable
fun JourneyScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val duaCounts by Repo.duaCounts.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val phase = rememberPhase(s)
    val period = phase.period
    val log = logs[period.hijriYear] ?: RamadanLog(period.hijriYear)
    val today = phase.today.date
    val calDay = period.dayOf(today)
    val last = lastEditable(period, today)
    val stats = remember(log, book, duaCounts) { BadgeStats.of(log, book, duaCounts) }
    val days = checkDays(phase)
    var editing by remember { mutableStateOf<Int?>(null) }
    var badgeOpen by remember { mutableStateOf<Badge?>(null) }

    val subtitle = when {
        calDay != null -> {
            val (en, ur) = ashraNames[period.ashraOf(calDay) - 1]
            L("Day $calDay of ${period.length} · $en", "${period.length} میں سے $calDay واں دن · $ur")
        }
        today.isBefore(period.start) -> L("Ramadan ${period.hijriYear}", "رمضان ${period.hijriYear}")
        else -> L("Ramadan ${period.hijriYear} · complete", "رمضان ${period.hijriYear} · مکمل")
    }

    TabPage(
        header = { JourneyHero(period, log, calDay, last, subtitle) { editing = it } },
        action = L("Share my progress", "اپنی پیش رفت شیئر کریں") to { nav.open(Page.SHARE, "journey") },
        bleed = true,
        actionIcon = RiseIcons.Share,
    ) {
        item { LightCount(period, log, today, days.fast ?: last) }
        if (days.deeds != null || days.taraweeh != null) {
            item { DeedsBlock(period, days, log, today) }
        } else {
            item { HabitsBlock(today) }
        }
        item { BadgesRow(stats) { badgeOpen = it } }
        if (Groups.available) item { GroupsEntryCard() }
        item { CertificateCard(stats, period) }
        item {
            val owed = log.owedFasts
            Section(L("Your Ramadan", "آپ کا رمضان"), top = 24.dp) {
                if (last > 0) LinkRow(L("Edit a day", "کوئی دن درج کریں"), { nav.push(Page.FASTS) }, value = L("${log.fastedCount + log.excusedCount} of $last", "$last میں سے ${log.fastedCount + log.excusedCount}"))
                LinkRow(
                    L("Ramadan goals", "رمضان کے اہداف"), { nav.push(Page.GOALS) },
                    value = L("Quran ${log.quranJuz} of ${s.goals.quranJuzTarget}", "قرآن ${s.goals.quranJuzTarget} میں سے ${log.quranJuz}"),
                )
                if (log.excusedCount + log.missedCount > 0) {
                    LinkRow(
                        L("Fasts to make up", "قضا روزے"), { nav.push(Page.FASTS) },
                        value = if (owed > 0) L("$owed left", "$owed باقی") else L("All done", "سب مکمل"),
                    )
                }
            }
        }
    }
    editing?.let { d -> FastSheet(period, d, log.fast(d), isToday = period.dateOf(d) == today) { editing = null } }
    badgeOpen?.let { b -> BadgeSheet(b, stats) { badgeOpen = null } }
}

/** A point on a hanging string: a quadratic curve from (x0, a) to (x1, a), sagging through (cx, a + 2·sag). */
private class StringCurve(val x0: Float, val x1: Float, val cx: Float, val a: Float, val sag: Float) {
    private fun point(t: Float): Offset {
        val cy = a + 2 * sag
        val u = 1 - t
        return Offset(u * u * x0 + 2 * t * u * cx + t * t * x1, u * u * a + 2 * t * u * cy + t * t * a)
    }

    fun at(x: Float): Offset {
        var lo = 0f
        var hi = 1f
        repeat(30) {
            val mid = (lo + hi) / 2
            if (point(mid).x < x) lo = mid else hi = mid
        }
        return point(lo)
    }

    /** The string as a path, in pixels at [u] pixels per dp. */
    fun path(u: Float): Path = Path().apply { moveTo(x0 * u, a * u); quadraticTo(cx * u, (a + 2 * sag) * u, x1 * u, a * u) }
}

/**
 * Every day of Ramadan as a lantern on three strings under the night sky: lit for a fast, silver when excused,
 * pulsing for today, dark for days to come. Tap a day that has come to mark or change it.
 */
@Composable
private fun JourneyHero(period: RamadanPeriod, log: RamadanLog, calDay: Int?, last: Int, subtitle: String, onDay: (Int) -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val framed = RiseColors.light
    val top = if (framed) 0.dp else WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val height = if (framed) 290.dp else 352.dp
    val first = if (framed) 44f else 120f
    val twinkle by rememberLoop(3000, still = .4f)
    val clock = LocalClock.current
    val moon = remember(clock.value / 3600) { moonPhaseAt(clock.value) }
    val ground = RiseColors.Night
    val night = Brush.verticalGradient(
        0f to Color(0xFF070A22), .52f to Color(0xFF141A46), .84f to Color(0xFF2B1838), 1f to if (framed) Color(0xFF2B1838) else ground,
    )
    val sky: @Composable (Modifier) -> Unit = { m ->
        BoxWithConstraints(m.background(night)) {
            val wDp = maxWidth.value
            val k = wDp / 390f
            val curves = List(3) { sw -> StringCurve(-20f * k, 410f * k, 195f * k, top.value + first + sw * 74f, 22f) }
            StarsCanvas(Modifier.fillMaxWidth().height(top + if (framed) 220.dp else 300.dp), 30, 13, .95f)
            Canvas(Modifier.matchParentSize()) {
                val u = density
                drawMoon(Offset(if (rtl) size.width - 342f * k * u else 342f * k * u, (top.value + if (framed) 34f else 58f) * u), 13f * u, moon)
                curves.forEach { c ->
                    drawPath(c.path(u), Color(0x61FFE6C8), style = Stroke(1.2f * u))
                    for (i in 0 until 24) {
                        val fx = (-4f + i * 17.4f) * k
                        val pt = c.at(fx)
                        val a = .35f + .65f * (0.5f + 0.5f * kotlin.math.sin(2 * Math.PI.toFloat() * (twinkle + i * .37f / 3f)))
                        drawCircle(Color(0xFFFFD27A), 1.6f * u, Offset(pt.x * u, (pt.y + 1.5f) * u), alpha = a)
                    }
                }
            }
            for (d in 1..period.length) {
                val sw = (d - 1) / 10
                val j = (d - 1) % 10
                if (sw > 2) break
                val lx = (30f + j * 36.6f) * k
                val pt = curves[sw].at(lx)
                // offset() already mirrors in Urdu, so day 1 hangs on the right there.
                val x = pt.x
                val state = when (log.fast(d)) {
                    FastMark.FASTED -> LanternState.LIT
                    FastMark.EXCUSED -> LanternState.EXCUSED
                    FastMark.MISSED -> LanternState.UNLIT
                    FastMark.NONE -> if (d == calDay) LanternState.DUE else LanternState.UNLIT
                }
                val label = L("Day $d", "$d رمضان") + ", " + when (log.fast(d)) {
                    FastMark.FASTED -> L("fasted", "روزہ رکھا")
                    FastMark.EXCUSED -> L("excused", "عذر")
                    FastMark.MISSED -> L("missed", "رہ گیا")
                    FastMark.NONE -> if (d == calDay) L("today", "آج") else L("not marked", "درج نہیں")
                }
                Box(
                    Modifier
                        .offset(x = (x - 17f).dp, y = (pt.y - 2f).dp)
                        .size(width = 34.dp, height = 58.dp)
                        .then(if (d <= last) Modifier.clickable(role = Role.Button) { onDay(d) } else Modifier)
                        .semantics(mergeDescendants = true) { contentDescription = label },
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Lantern(state, Modifier.padding(top = 2.dp), width = 22.dp, sway = state == LanternState.LIT && d % 3 == 0)
                    if (d == calDay && log.fast(d) == FastMark.NONE) {
                        Box(
                            Modifier
                                .padding(top = 40.dp)
                                .wrapContentWidth(unbounded = true)
                                .clip(RoundedCornerShape(9.dp))
                                .background(RiseColors.Tap)
                                .padding(horizontal = 6.dp, vertical = 1.dp),
                        ) { Text(L("Today", "آج"), color = RiseColors.OnTap, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), maxLines = 1) }
                    }
                }
            }
        }
    }
    if (!framed) {
        Box(Modifier.fillMaxWidth().height(height + top)) {
            sky(Modifier.matchParentSize())
            Column(Modifier.padding(start = Margin, end = Margin, top = top + 28.dp)) {
                Text(L("Journey", "سفر"), color = SkyInk.Title, style = MaterialTheme.typography.headlineMedium)
                Text(subtitle, color = SkyInk.Soft, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 3.dp))
            }
        }
    } else {
        Column(Modifier.statusBarsPadding().padding(start = Margin, end = Margin, top = 28.dp)) {
            TitleOnPage(L("Journey", "سفر"), subtitle)
            sky(Modifier.padding(top = 16.dp).fillMaxWidth().height(height).clip(RoundedCornerShape(28.dp)))
        }
    }
}

/** The big number: days of light so far (or, before Ramadan, days to go), with the streak. */
@Composable
private fun LightCount(period: RamadanPeriod, log: RamadanLog, today: LocalDate, streakDay: Int) {
    val lang = LocalLang.current
    val before = today.isBefore(period.start)
    val number = if (before) period.daysUntilStart(today).toString() else "${log.fastedCount + log.excusedCount}"
    val line = if (before) L("days until Ramadan", "دن رمضان میں") else L("days of light", "روشن دن")
    val streak = if (before) 0 else log.streak(streakDay)
    val sub = when {
        before -> L("Expected on ", "متوقع: ") + Fmt.date(period.start, lang, "EEEE d MMMM")
        log.fastedCount + log.excusedCount + log.missedCount == 0 -> L("Each fast you keep lights a lantern.", "ہر روزہ ایک قندیل روشن کرتا ہے۔")
        else -> buildList {
            add(L("${log.fastedCount} fasted", "${log.fastedCount} روزے"))
            if (log.excusedCount > 0) add(L("${log.excusedCount} excused", "${log.excusedCount} عذر"))
            if (log.missedCount > 0) add(L("${log.missedCount} missed", "${log.missedCount} رہ گئے"))
        }.joinToString(if (lang == Lang.UR) "، " else ", ") + if (log.excusedCount > 0) L(". Excused days count too.", "۔ عذر والے دن بھی شمار ہوتے ہیں۔") else ""
    }
    Column(Modifier.padding(top = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                Text(number, color = RiseColors.TapHi, style = numStyle(52f, FontWeight.SemiBold).copy(lineHeight = 56.sp))
                Spacer(Modifier.width(10.dp))
                Text(line, color = RiseColors.Text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 8.dp))
            }
            if (streak > 0) {
                Row(
                    Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(20.dp)).background(RiseColors.Tonal).padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(RiseIcons.FlameFilled, null, tint = Color(0xFFF2A23A), modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(L("$streak-day streak", "$streak دن کا تسلسل"), color = RiseColors.TonalInk, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp), maxLines = 1)
                }
            }
        }
        Text(sub, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
    }
}

/** A good deed as a tile that turns green when done. */
@Composable
private fun DeedTile(label: String, icon: ImageVector, on: Boolean, onToggle: (Boolean) -> Unit, modifier: Modifier, sub: String? = null) {
    var burst by remember { mutableIntStateOf(0) }
    val prog = RiseColors.Progress
    val fg = if (on) (if (RiseColors.light) RiseColors.ProgressInk else Color(0xFFBFF3DA)) else RiseColors.Text
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier
            .heightIn(min = 60.dp)
            .clip(shape)
            .background(if (on) prog.copy(alpha = .14f) else RiseColors.Card)
            .border(1.5.dp, if (on) prog.copy(alpha = .55f) else RiseColors.Hairline, shape)
            .toggleable(value = on, role = Role.Checkbox) { v -> if (v) burst++; onToggle(v) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(38.dp)) {
            Box(
                Modifier.matchParentSize().clip(CircleShape).background(if (on) prog.copy(alpha = .22f) else RiseColors.CardHigh),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = if (on) fg else RiseColors.Dim, modifier = Modifier.size(20.dp)) }
            if (on) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-4).dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(RiseColors.Night)
                        .padding(2.dp)
                        .clip(CircleShape)
                        .background(prog),
                    contentAlignment = Alignment.Center,
                ) { Icon(RiseIcons.Tick, null, tint = if (RiseColors.light) Color.White else Color(0xFF0E2A1C), modifier = Modifier.size(11.dp)) }
            }
            BurstOver(burst, rMin = 24f, rMax = 46f, n = 10)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = fg, style = MaterialTheme.typography.labelLarge.copy(fontSize = if (LocalLang.current == Lang.UR) 16.sp else 15.sp), maxLines = 2)
            if (sub != null) Text(sub, color = fg.copy(alpha = .85f), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** Today's good deeds in Ramadan: tiles, two to a row, then the day's challenge across the row. */
@Composable
private fun DeedsBlock(period: RamadanPeriod, days: CheckDays, log: RamadanLog, today: LocalDate) {
    val nav = LocalNav.current
    val view = LocalView.current
    val book by Repo.book.collectAsStateWithLifecycle()
    val year = period.hijriYear
    fun deed(d: Deed, day: Int?, on: Boolean) {
        if (day == null) return
        Moments.tap(view)
        nav.celebrate(Repo.setDeed(year, day, d, on))
    }
    data class Item(val label: String, val icon: ImageVector, val on: Boolean, val set: (Boolean) -> Unit, val sub: String? = null)
    val items = buildList {
        days.deeds?.let { day -> add(Item(Deed.QURAN.label.str(), RiseIcons.Book, log.deed(Deed.QURAN, day), { on -> deed(Deed.QURAN, day, on) })) }
        days.taraweeh?.let { night -> add(Item(Deed.TARAWEEH.label.str(), RiseIcons.MoonThin, log.deed(Deed.TARAWEEH, night), { on -> deed(Deed.TARAWEEH, night, on) })) }
        days.deeds?.let { day ->
            add(Item(Deed.CHARITY.label.str(), RiseIcons.Heart, log.deed(Deed.CHARITY, day), { on -> deed(Deed.CHARITY, day, on) }))
            add(Item(L("Dhikr", "ذکر"), RiseIcons.Beads, log.deed(Deed.DHIKR, day), { on -> deed(Deed.DHIKR, day, on) }))
            add(Item(Habit.MORNING.label.str(), RiseIcons.Sunrise, book.has(today, Habit.MORNING), { on -> Moments.tap(view); Repo.setHabit(today, Habit.MORNING, on) }))
            add(Item(Habit.EVENING.label.str(), RiseIcons.Sunset, book.has(today, Habit.EVENING), { on -> Moments.tap(view); Repo.setHabit(today, Habit.EVENING, on) }))
            add(Item(L("Today's challenge", "آج کا چیلنج"), RiseIcons.Star, log.deed(Deed.CHALLENGE, day), { on -> deed(Deed.CHALLENGE, day, on) }, com.ramadanrise.app.core.Content.challenge(day).str()))
        }
    }
    val done = items.count { it.on }
    Column(Modifier.padding(top = 26.dp)) {
        SectionTitle(L("Today's good deeds", "آج کے نیک اعمال"), end = L("$done of ${items.size} done", "${items.size} میں سے $done"))
        // Pairs of plain deeds; the challenge (with its line of text) always gets a row of its own.
        val plain = items.filter { it.sub == null }
        val wide = items.filter { it.sub != null }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            plain.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { DeedTile(it.label, it.icon, it.on, it.set, Modifier.weight(1f).fillMaxHeight()) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            wide.forEach { DeedTile(it.label, it.icon, it.on, it.set, Modifier.fillMaxWidth(), it.sub) }
        }
    }
}

/** Outside Ramadan: small daily habits. */
@Composable
private fun HabitsBlock(today: LocalDate) {
    val book by Repo.book.collectAsStateWithLifecycle()
    val view = LocalView.current
    val habits = Habit.entries
    val icons = mapOf(Habit.QURAN to RiseIcons.Book, Habit.MORNING to RiseIcons.Sunrise, Habit.EVENING to RiseIcons.Sunset, Habit.DUA to RiseIcons.Hands)
    val done = habits.count { book.has(today, it) }
    Column(Modifier.padding(top = 26.dp)) {
        SectionTitle(L("Today's good habits", "آج کی اچھی عادتیں"), end = L("$done of ${habits.size} done", "${habits.size} میں سے $done"))
        MutedText(L("Small, steady deeds are the most beloved to Allah.", "چھوٹے مگر مسلسل اعمال اللہ کو سب سے محبوب ہیں۔"), Modifier.padding(bottom = 10.dp))
        TileGrid(habits.size, gap = 10.dp) { i, m ->
            val h = habits[i]
            DeedTile(h.label.str(), icons[h] ?: RiseIcons.Star, book.has(today, h), { on -> Moments.tap(view); Repo.setHabit(today, h, on) }, m)
        }
    }
}

/** The icon on a badge's medal. */
fun badgeIcon(b: Badge): ImageVector = when (b.id) {
    "fasts" -> RiseIcons.Crescent
    "streak", "salah_streak" -> RiseIcons.Flame
    "quran" -> RiseIcons.Book
    "taraweeh" -> RiseIcons.NightStar
    "qadr" -> RiseIcons.Sparkle
    "charity" -> RiseIcons.Heart
    "challenges" -> RiseIcons.Star
    "dhikr" -> RiseIcons.Beads
    "prayers" -> RiseIcons.Dome
    "perfect" -> RiseIcons.Medal
    "fajr" -> RiseIcons.Sunrise
    "jamaat" -> RiseIcons.Together
    "duas_known" -> RiseIcons.Scroll
    else -> RiseIcons.Hands
}

/** A medal: shining in its tier's colour when earned, a dashed ring with a lock when not. */
@Composable
fun MedalDisc(b: Badge, tier: Tier?, size: Dp = 64.dp) {
    if (tier != null) {
        val c = tierColor(tier)
        Box(
            Modifier
                .size(size)
                .drawBehind {
                    drawCircle(c.copy(alpha = .30f), this.size.minDimension / 2 + 6.dp.toPx())
                    drawCircle(c.copy(alpha = .35f), this.size.minDimension / 2 + 3.dp.toPx())
                    drawCircle(
                        Brush.radialGradient(
                            0f to Color.White, .38f to c, 1f to c.copy(alpha = .75f),
                            center = Offset(this.size.width * .35f, this.size.height * .3f), radius = this.size.width * .8f,
                        ),
                    )
                },
            contentAlignment = Alignment.Center,
        ) { Icon(badgeIcon(b), null, tint = Color(0xFF3A2208), modifier = Modifier.size(size * .44f)) }
    } else {
        val ring = RiseColors.FrameDim
        Box(
            Modifier.size(size).drawBehind {
                drawCircle(ring, this.size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))))
            },
            contentAlignment = Alignment.Center,
        ) { Icon(RiseIcons.Lock, null, tint = RiseColors.Muted, modifier = Modifier.size(size * .38f)) }
    }
}

/** Four badges: the ones you've earned first, then the nearest to earn. */
@Composable
private fun BadgesRow(stats: BadgeStats, onOpen: (Badge) -> Unit) {
    val nav = LocalNav.current
    val shown = remember(stats) {
        Badges.all.sortedWith(compareByDescending<Badge> { it.level(stats) }.thenByDescending { it.progress(stats) }).take(4)
    }
    Column(Modifier.padding(top = 26.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("Badges", "بیجز"), color = RiseColors.Text, style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize * .9f), modifier = Modifier.weight(1f))
            Link(L("See all ${Badges.all.size}", "تمام ${Badges.all.size} دیکھیں"), { nav.push(Page.BADGES) })
        }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            shown.forEach { b ->
                val tier = b.tier(stats)
                Column(
                    Modifier
                        .width(78.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) { onOpen(b) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MedalDisc(b, tier)
                    Text(b.title.str(), color = RiseColors.Text, style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp), textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.padding(top = 8.dp))
                    Text(tier?.label?.str() ?: L("Locked", "مقفل"), color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), maxLines = 1)
                }
            }
        }
    }
}

/** How close the Ramadan certificate is. */
@Composable
private fun CertificateCard(stats: BadgeStats, period: RamadanPeriod) {
    val nav = LocalNav.current
    val (done, need) = Certificate.RAMADAN.progress(stats, period.length)
    val left = (need - done).coerceAtLeast(0)
    Row(
        Modifier
            .padding(top = 18.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(RiseColors.Card)
            .border(1.dp, RiseColors.Hairline, RoundedCornerShape(22.dp))
            .clickable(role = Role.Button) { nav.push(Page.CERTIFICATES) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconDisc(RiseIcons.Ribbon, Accent.coral, size = 42.dp, iconSize = 22.dp, fill = Accent.coral.copy(alpha = .17f))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(L("Ramadan certificate", "رمضان کی سند"), color = RiseColors.Text, style = MaterialTheme.typography.titleSmall)
            Text(
                if (left == 0) L("Ready, with your name on it", "تیار، آپ کے نام کے ساتھ")
                else L("Log all $need days as fasted or excused · $left to go", "تمام $need دن روزہ یا عذر کے ساتھ درج کریں · $left باقی"),
                color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp),
            )
            ProgressBar(done.toFloat() / need.coerceAtLeast(1), Modifier.padding(top = 8.dp), color = RiseColors.Tap, height = 6.dp)
        }
        Spacer(Modifier.width(8.dp))
        Chevron(color = RiseColors.Muted, size = 18.dp)
    }
}

// ---------------------------------------------------------------------- badges

@Composable
fun BadgesScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val duaCounts by Repo.duaCounts.collectAsStateWithLifecycle()
    val phase = rememberPhase(s)
    val log = logs[phase.period.hijriYear] ?: RamadanLog(phase.period.hijriYear)
    val stats = remember(log, book, duaCounts) { BadgeStats.of(log, book, duaCounts) }
    var open by remember { mutableStateOf<Badge?>(null) }
    val earned = Badges.tiersEarned(stats)
    PageFrame(L("Badges", "بیجز")) {
        item {
            MutedText(
                L(
                    "$earned of ${Badges.maxTiers} steps earned. Each badge has four steps: Bronze, Silver, Gold and Diamond.",
                    "${Badges.maxTiers} میں سے $earned درجے حاصل۔ ہر بیج کے چار درجے ہیں: کانسی، چاندی، سونا اور ہیرا۔",
                ),
            )
        }
        Badges.nextUp(stats)?.let { next ->
            item {
                val target = next.nextTarget(stats) ?: 0
                Block(L("Next up", "اگلا"), top = 8.dp) {
                    BodyText(next.title.str() + " · " + (next.nextTier(stats)?.label?.str() ?: ""))
                    MutedText(L("${Fmt.num(next.value(stats))} of ${Fmt.num(target.toLong())} ${next.measure.en}", "${next.measure.ur}: ${Fmt.num(target.toLong())} میں سے ${Fmt.num(next.value(stats))}"))
                    ProgressBar(next.progress(stats), modifier = Modifier.padding(top = 10.dp))
                }
            }
        }
        item {
            Section(L("All badges", "تمام بیجز"), top = 20.dp) {
                Badges.all.forEach { b ->
                    val tier = b.tier(stats)
                    LinkRow(
                        b.title.str(), { open = b },
                        sub = tier?.label?.str() ?: L("Not earned yet", "ابھی حاصل نہیں"),
                        value = b.nextTarget(stats)?.let { "${Fmt.num(b.value(stats))}/${Fmt.num(it.toLong())}" },
                    )
                }
            }
        }
    }
    open?.let { b -> BadgeSheet(b, stats) { open = null } }
}

@Composable
private fun BadgeSheet(b: Badge, stats: BadgeStats, onDismiss: () -> Unit) {
    val nav = LocalNav.current
    val level = b.level(stats)
    RiseSheet(onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MedalDisc(b, b.tier(stats), 56.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                SheetTitle(
                    b.title.str(),
                    L("${Fmt.num(b.value(stats))} ${b.measure.en}", "${b.measure.ur}: ${Fmt.num(b.value(stats))}") +
                        if (b.ramadan) L(". Starts again each Ramadan.", "۔ ہر رمضان نئے سرے سے۔") else "",
                )
            }
        }
        RowCard(Modifier.padding(top = 18.dp)) {
            Tier.entries.forEachIndexed { i, t ->
                Column {
                    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        BodyText(t.label.str(), Modifier.weight(1f), color = if (level > i) RiseColors.Text else RiseColors.Muted)
                        if (level > i) Tick() else MutedText(Fmt.num(b.tiers[i].toLong()))
                    }
                    Hairline()
                }
            }
        }
        if (level > 0) {
            RiseButton(L("Share this badge", "یہ بیج شیئر کریں"), {
                onDismiss()
                nav.open(Page.SHARE, "badge:${b.id}:${level - 1}")
            }, Modifier.fillMaxWidth().padding(top = 20.dp))
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center) {
            Link(L("Close", "بند کریں"), onDismiss, chevron = false)
        }
    }
}

// ----------------------------------------------------------------------- fasts

/** Every Ramadan day so far, to mark or change, and the fasts to make up. */
@Composable
fun FastsScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val lang = LocalLang.current
    val phase = rememberPhase(s)
    val period = phase.period
    val log = logs[period.hijriYear] ?: RamadanLog(period.hijriYear)
    val today = phase.today.date
    val last = lastEditable(period, today)
    var editing by remember { mutableStateOf<Int?>(null) }
    val missedOrExcused = log.excusedCount + log.missedCount
    val owed = log.owedFasts
    val year = period.hijriYear

    PageFrame(
        L("Fasts", "روزے"),
        action = if (owed > 0) L("I made up a fast", "میں نے ایک قضا روزہ رکھا") to {
            Repo.updateLog(year) { it.copy(qazaMadeUp = (it.qazaMadeUp + 1).coerceAtMost(missedOrExcused)) }
            Unit
        } else null,
    ) {
        if (missedOrExcused > 0) {
            item {
                Column {
                    TitleText(L("Fasts to make up", "قضا روزے"))
                    MutedText(
                        if (owed > 0) L("$owed left. ${log.qazaMadeUp} made up so far.", "$owed باقی۔ اب تک ${log.qazaMadeUp} رکھے۔")
                        else L("All made up, masha'Allah.", "سب قضا مکمل، ماشاءاللہ۔"),
                        Modifier.padding(top = 2.dp),
                    )
                    MutedText(
                        L(
                            "If you can't fast at all (old age, a lasting illness), fidya is about Rs ${Fitrana.rates.first().perPerson} a fast (${Fitrana.RATES_YEAR} minimum).",
                            "اگر روزہ رکھنے کی بالکل طاقت نہ ہو (بڑھاپا، دائمی بیماری) تو فدیہ فی روزہ تقریباً ${Fitrana.rates.first().perPerson} روپے ہے (${Fitrana.RATES_YEAR} کی کم از کم شرح)۔",
                        ),
                        Modifier.padding(top = 8.dp),
                    )
                    Row {
                        Link(L("Fitrana and fidya", "فطرانہ اور فدیہ"), { nav.push(Page.FITRANA) })
                        if (log.qazaMadeUp > 0) {
                            Spacer(Modifier.width(28.dp))
                            Link(L("Undo one", "ایک واپس لیں"), { Repo.updateLog(year) { it.copy(qazaMadeUp = (it.qazaMadeUp - 1).coerceAtLeast(0)) } }, chevron = false)
                        }
                    }
                }
            }
        }
        item {
            Section(L("Ramadan ${period.hijriYear}", "رمضان ${period.hijriYear}"), top = if (missedOrExcused > 0) 20.dp else 0.dp) {
                if (last == 0) {
                    MutedText(
                        L("Ramadan hasn't started yet. Days appear here as they come.", "رمضان ابھی شروع نہیں ہوا۔ دن آنے پر یہاں نظر آئیں گے۔"),
                        Modifier.padding(vertical = 12.dp),
                    )
                }
                (last downTo 1).forEach { d ->
                    LinkRow(
                        L("Day $d", "$d رمضان"), { editing = d },
                        sub = Fmt.date(period.dateOf(d), lang, "EEEE d MMMM"),
                        value = when (log.fast(d)) {
                            FastMark.FASTED -> L("Fasted", "رکھا")
                            FastMark.EXCUSED -> L("Excused", "عذر")
                            FastMark.MISSED -> L("Missed", "چھوٹا")
                            FastMark.NONE -> L("Not marked", "درج نہیں")
                        },
                    )
                }
            }
        }
    }
    editing?.let { d ->
        FastSheet(period, d, log.fast(d), isToday = period.dateOf(d) == today) { editing = null }
    }
}
