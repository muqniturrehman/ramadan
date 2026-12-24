package com.ramadanrise.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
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
import com.ramadanrise.app.core.PhaseKind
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

@OptIn(ExperimentalLayoutApi::class)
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

    val subtitle = when {
        calDay != null -> {
            val (en, ur) = ashraNames[period.ashraOf(calDay) - 1]
            L("Day $calDay of ${period.length} · $en", "${period.length} میں سے $calDay واں دن · $ur")
        }
        today.isBefore(period.start) -> L("Ramadan ${period.hijriYear}", "رمضان ${period.hijriYear}")
        else -> L("Ramadan ${period.hijriYear} · complete", "رمضان ${period.hijriYear} · مکمل")
    }

    TabPage(
        header = { TabHeader(L("Journey", "سفر"), subtitle) },
        action = L("Share my progress", "اپنی پیش رفت شیئر کریں") to { nav.open(Page.SHARE, "journey") },
    ) {
        item { JourneyHero(period, log, today) }
        item { FastChain(period, log, calDay, Modifier.padding(top = 20.dp)) }
        item {
            Column(Modifier.padding(top = 14.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Swatch(SwatchKind.FASTED, L("Fasted", "رکھا"))
                    Swatch(SwatchKind.EXCUSED, L("Excused", "عذر"))
                    if (log.missedCount > 0) Swatch(SwatchKind.MISSED, L("Missed", "چھوٹا"))
                    if (calDay != null) Swatch(SwatchKind.TODAY, L("Today", "آج"))
                }
                if (last > 0) Link(L("Edit a day", "کوئی دن درج کریں"), { nav.push(Page.FASTS) })
            }
        }
        if (days.deeds != null || days.taraweeh != null) {
            item { DeedsBlock(period, days, log, today) }
        } else {
            item { HabitsBlock(today) }
        }
        if (Groups.available) item { GroupsEntryCard() }
        item {
            val earned = Badges.all.count { it.level(stats) > 0 }
            val ready = Certificate.entries.count { it.unlocked(stats, period.length) }
            val owed = log.owedFasts
            Section(L("Badges and goals", "بیجز اور اہداف")) {
                LinkRow(L("Badges", "بیجز"), { nav.push(Page.BADGES) }, value = L("$earned earned", "$earned حاصل"))
                LinkRow(L("Certificates", "اسناد"), { nav.push(Page.CERTIFICATES) }, value = if (ready > 0) L("$ready ready", "$ready تیار") else null)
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
}

/** The big number: days done, or before Ramadan, days to go. */
@Composable
private fun JourneyHero(period: RamadanPeriod, log: RamadanLog, today: LocalDate) {
    val lang = LocalLang.current
    val before = today.isBefore(period.start)
    val number = if (before) period.daysUntilStart(today).toString() else "${log.fastedCount + log.excusedCount}"
    val line = if (before) L("days until Ramadan", "دن رمضان میں") else L("days done so far", "دن مکمل")
    val sub = when {
        before -> L("Expected on ", "متوقع: ") + Fmt.date(period.start, lang, "EEEE d MMMM")
        else -> buildList {
            add(L("${log.fastedCount} fasted", "${log.fastedCount} روزے"))
            if (log.excusedCount > 0) add(L("${log.excusedCount} excused", "${log.excusedCount} عذر"))
            if (log.missedCount > 0) add(L("${log.missedCount} missed", "${log.missedCount} چھوٹے"))
        }.joinToString(if (lang == Lang.UR) "، " else ", ")
    }
    Row(Modifier.padding(top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(number, color = RiseColors.Text, style = CountdownStyle)
        Spacer(Modifier.width(16.dp))
        Column {
            BodyText(line)
            MutedText(sub)
        }
    }
}

private enum class SwatchKind { FASTED, EXCUSED, MISSED, TODAY, LATER }

/** The shape every Ramadan day is drawn as: a small arch, rounded at the top. */
private fun DrawScope.dayArch(kind: SwatchKind, x: Float, y: Float, w: Float, h: Float, top: Float, bottom: Float, fill: Color, ink: Color, line: Color, muted: Color) {
    fun shape(inset: Float) = Path().apply {
        addRoundRect(
            RoundRect(
                x + inset, y + inset, x + w - inset, y + h - inset,
                topLeftCornerRadius = CornerRadius(top - inset), topRightCornerRadius = CornerRadius(top - inset),
                bottomRightCornerRadius = CornerRadius(bottom), bottomLeftCornerRadius = CornerRadius(bottom),
            ),
        )
    }
    val u = density
    when (kind) {
        SwatchKind.FASTED -> drawPath(shape(0f), fill)
        SwatchKind.EXCUSED -> drawPath(shape(u), fill, style = Stroke(2 * u))
        SwatchKind.TODAY -> drawPath(shape(u), ink, style = Stroke(2 * u))
        SwatchKind.MISSED -> {
            drawPath(shape(0.75f * u), muted, style = Stroke(1.5f * u))
            drawLine(muted, Offset(x + w * 0.3f, y + h * 0.55f), Offset(x + w * 0.7f, y + h * 0.55f), 1.5f * u)
        }
        SwatchKind.LATER -> drawPath(shape(0.5f * u), line, style = Stroke(u))
    }
}

/** Every day of Ramadan, ten to a row. Read-only: "Edit a day" opens the list. */
@Composable
private fun FastChain(period: RamadanPeriod, log: RamadanLog, today: Int?, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fill = RiseColors.Progress
    val ink = RiseColors.Text
    val line = RiseColors.Hairline2
    val muted = RiseColors.Muted
    val rows = (period.length + 9) / 10
    val description = L(
        "Ramadan days: ${log.fastedCount} fasted, ${log.excusedCount} excused, ${log.missedCount} missed",
        "رمضان کے دن: ${log.fastedCount} روزے، ${log.excusedCount} عذر، ${log.missedCount} چھوٹے",
    )
    Canvas(modifier.fillMaxWidth().height((rows * 30 + (rows - 1) * 9).dp).semantics { contentDescription = description }) {
        val gap = 9.dp.toPx()
        val w = (size.width - 9 * gap) / 10
        val h = 30.dp.toPx()
        for (d in 1..period.length) {
            val col = (d - 1) % 10
            val row = (d - 1) / 10
            val x = if (rtl) size.width - (col + 1) * w - col * gap else col * (w + gap)
            val y = row * (h + gap)
            val kind = when (log.fast(d)) {
                FastMark.FASTED -> SwatchKind.FASTED
                FastMark.EXCUSED -> SwatchKind.EXCUSED
                FastMark.MISSED -> SwatchKind.MISSED
                FastMark.NONE -> if (d == today) SwatchKind.TODAY else SwatchKind.LATER
            }
            dayArch(kind, x, y, w, h, 12.dp.toPx(), 3.dp.toPx(), fill, ink, line, muted)
        }
    }
}

@Composable
private fun Swatch(kind: SwatchKind, label: String) {
    val fill = RiseColors.Progress
    val ink = RiseColors.Text
    val line = RiseColors.Hairline2
    val muted = RiseColors.Muted
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(width = 14.dp, height = 18.dp)) {
            dayArch(kind, 0f, 0f, size.width, size.height, 7.dp.toPx(), 2.dp.toPx(), fill, ink, line, muted)
        }
        Spacer(Modifier.width(6.dp))
        Text(label, color = RiseColors.Muted, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Today's good deeds in Ramadan: tick boxes, two to a row, then the day's challenge. */
@Composable
private fun DeedsBlock(period: RamadanPeriod, days: CheckDays, log: RamadanLog, today: LocalDate) {
    val nav = LocalNav.current
    val view = LocalView.current
    val book by Repo.book.collectAsStateWithLifecycle()
    val year = period.hijriYear
    fun deed(d: Deed, day: Int?, on: Boolean) {
        if (day == null) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        nav.celebrate(Repo.setDeed(year, day, d, on))
    }
    val items = buildList<Triple<String, Boolean, (Boolean) -> Unit>> {
        days.deeds?.let { day ->
            add(Triple(Deed.QURAN.label.str(), log.deed(Deed.QURAN, day)) { on: Boolean -> deed(Deed.QURAN, day, on) })
        }
        days.taraweeh?.let { night ->
            add(Triple(Deed.TARAWEEH.label.str(), log.deed(Deed.TARAWEEH, night)) { on: Boolean -> deed(Deed.TARAWEEH, night, on) })
        }
        days.deeds?.let { day ->
            add(Triple(Deed.CHARITY.label.str(), log.deed(Deed.CHARITY, day)) { on: Boolean -> deed(Deed.CHARITY, day, on) })
            add(Triple(L("Dhikr", "ذکر"), log.deed(Deed.DHIKR, day)) { on: Boolean -> deed(Deed.DHIKR, day, on) })
            add(Triple(Habit.MORNING.label.str(), book.has(today, Habit.MORNING)) { on: Boolean -> Repo.setHabit(today, Habit.MORNING, on) })
            add(Triple(Habit.EVENING.label.str(), book.has(today, Habit.EVENING)) { on: Boolean -> Repo.setHabit(today, Habit.EVENING, on) })
        }
    }
    Column(Modifier.padding(top = 28.dp)) {
        Hairline()
        Spacer(Modifier.height(22.dp))
        TitleText(L("Today's good deeds", "آج کے نیک اعمال"))
        MutedText(L("Tick what you did today.", "آج جو کیا اس پر نشان لگائیں۔"), Modifier.padding(top = 2.dp))
        Column(Modifier.padding(top = 6.dp)) {
            items.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pair.forEach { (label, checked, change) -> CheckRow(label, checked, change, Modifier.weight(1f)) }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            days.deeds?.let { day ->
                CheckRow(
                    L("Today's challenge: ", "آج کا چیلنج: ") + com.ramadanrise.app.core.Content.challenge(day).str(),
                    log.deed(Deed.CHALLENGE, day),
                    { on -> deed(Deed.CHALLENGE, day, on) },
                )
            }
        }
    }
}

/** Outside Ramadan: small daily habits. */
@Composable
private fun HabitsBlock(today: LocalDate) {
    val book by Repo.book.collectAsStateWithLifecycle()
    val view = LocalView.current
    val habits = Habit.entries
    Column(Modifier.padding(top = 28.dp)) {
        Hairline()
        Spacer(Modifier.height(22.dp))
        TitleText(L("Today's good habits", "آج کی اچھی عادتیں"))
        MutedText(L("Small, steady deeds are the most beloved to Allah.", "چھوٹے مگر مسلسل اعمال اللہ کو سب سے محبوب ہیں۔"), Modifier.padding(top = 2.dp))
        Column(Modifier.padding(top = 6.dp)) {
            habits.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pair.forEach { h ->
                        CheckRow(h.label.str(), book.has(today, h), { on ->
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            Repo.setHabit(today, h, on)
                        }, Modifier.weight(1f))
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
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
        TitleText(b.title.str())
        MutedText(
            L("${Fmt.num(b.value(stats))} ${b.measure.en}", "${b.measure.ur}: ${Fmt.num(b.value(stats))}") +
                if (b.ramadan) L(". Starts again each Ramadan.", "۔ ہر رمضان نئے سرے سے۔") else "",
            Modifier.padding(top = 2.dp),
        )
        Column(Modifier.padding(top = 12.dp)) {
            Hairline()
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
