package com.ramadanrise.app.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.view.HapticFeedbackConstants
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.Achievements
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.Content
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Fiqh
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.Phase
import com.ramadanrise.app.core.PhaseEngine
import com.ramadanrise.app.core.PhaseKind
import com.ramadanrise.app.core.PrayerKey
import com.ramadanrise.app.core.RamadanCalendar
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.RamadanPeriod
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.data.Celebration
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** The phase (night, fasting, before Ramadan...) re-evaluated every second, recomposing only on change. */
@Composable
fun rememberPhase(s: AppSettings): Phase {
    val clock = LocalClock.current
    val zone = remember(s) { ZoneId.of(s.timeConfig().city.zone) }
    val phase by remember(s) { derivedStateOf { PhaseEngine.phase(zonedNow(clock.value, zone), s) } }
    return phase
}

/** Which Ramadan day each kind of check-in belongs to at this moment. */
data class CheckDays(val fast: Int?, val deeds: Int?, val taraweeh: Int?)

fun checkDays(phase: Phase): CheckDays {
    val calDay = phase.period.dayOf(phase.today.date)
    return when (phase.kind) {
        PhaseKind.FASTING -> CheckDays(phase.day, calDay, phase.day)
        PhaseKind.NIGHT -> CheckDays(phase.day?.minus(1)?.takeIf { it >= 1 }, calDay, phase.day)
        PhaseKind.CHAND_RAAT -> CheckDays(phase.day, calDay, null)
        else -> CheckDays(null, null, null)
    }
}

@Composable
fun TodayScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val flags by Repo.flags.collectAsStateWithLifecycle()
    val phase = rememberPhase(s)
    val period = phase.period
    val log = logs[period.hijriYear] ?: RamadanLog(period.hijriYear)
    val nav = LocalNav.current
    val days = checkDays(phase)
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val is24 = LocalIs24.current

    Column(Modifier.fillMaxSize()) {
        TopBar(L("Ramadan Rise", "رمضان رائز")) {
            Row(
                Modifier.clip(RoundedCornerShape(50)).clickable { nav.push(Page.CITY) }.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.LocationOn, null, tint = RiseColors.Gold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(2.dp))
                Text(
                    s.city().name.str(), color = RiseColors.Dim, style = MaterialTheme.typography.labelLarge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(96.dp),
                )
            }
            IconButton(onClick = { nav.push(Page.SETTINGS) }) {
                Icon(Icons.Filled.Settings, contentDescription = L("Settings", "سیٹنگز"), tint = RiseColors.Text)
            }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item { Hero(phase, s, log) }
            item { TimesStrip(phase, s) }
            moonPrompt(phase, s, flags)?.let { prompt -> item { prompt() } }
            if (days.fast != null) {
                item { FastCheckIn(period, days.fast, log, phase.kind == PhaseKind.FASTING && days.fast == phase.day) }
            }
            if (phase.kind == PhaseKind.BEFORE_RAMADAN) {
                item { PrepCard(phase, logs, flags) }
            }
            if (phase.kind == PhaseKind.AFTER_RAMADAN || phase.kind == PhaseKind.CHAND_RAAT) {
                item { JourneySummaryCard(period, log, s) }
            }
            val sparkDay = phase.day ?: period.dayOf(phase.today.date)
            item {
                if (sparkDay != null && phase.kind != PhaseKind.AFTER_RAMADAN) {
                    SparkCard(sparkDay) {
                        val t = TimesEngine.dayTimes(s.timeConfig(), period.dateOf(sparkDay))
                        ShareCards.share(
                            ctx, ShareCards.today(ctx, s, period, sparkDay, t, Content.spark(sparkDay), is24),
                            "ramadan-rise-day-$sparkDay",
                            if (lang == Lang.UR) "آج کا اسپارک ✨" else "Today's Spark ✨",
                        )
                    }
                } else {
                    OffSeasonSpark(phase)
                }
            }
            if (days.deeds != null || days.taraweeh != null) {
                if (days.deeds != null) item { ChallengeCard(period, days.deeds, log) }
                item { DeedsCard(period, days, log, s) }
                item { ProgressCard(period, days, log, s) }
                item { NextBadgeCard(log, s) }
            }
            ashraOrQadr(phase)?.let { card -> item { card() } }
            item { PrayerTimesCard(phase, s) }
        }
    }
}

// ----------------------------------------------------------------------- hero

@Composable
private fun Hero(phase: Phase, s: AppSettings, log: RamadanLog) {
    val period = phase.period
    val nav = LocalNav.current
    val lang = LocalLang.current
    val is24 = LocalIs24.current
    val brush = when (phase.kind) {
        PhaseKind.NIGHT -> RiseColors.nightHero
        PhaseKind.FASTING -> RiseColors.dayHero
        PhaseKind.BEFORE_RAMADAN -> RiseColors.prepHero
        PhaseKind.CHAND_RAAT, PhaseKind.AFTER_RAMADAN -> RiseColors.eidHero
    }
    val starry = phase.kind == PhaseKind.NIGHT || phase.kind == PhaseKind.BEFORE_RAMADAN
    RiseCard(brush = brush, padding = 20.dp) {
        Box(Modifier.fillMaxWidth()) {
            // Stars sit behind the text and keep to the right-hand side, away from the numbers.
            if (starry) Stars(Modifier.matchParentSize())
            Column {
                when (phase.kind) {
                    PhaseKind.BEFORE_RAMADAN -> {
                        val daysLeft = period.daysUntilStart(phase.today.date)
                        Pill(L("Ramadan ${period.hijriYear} AH", "رمضان ${period.hijriYear} ہجری"))
                        Spacer(Modifier.height(10.dp))
                        Text(L("Ramadan begins in", "رمضان شروع ہونے میں"), color = RiseColors.Dim)
                        if (daysLeft >= 2 || phase.target == null) {
                            Text(L("$daysLeft days", "$daysLeft دن"), style = CountdownStyle, color = Color.White)
                        } else {
                            Countdown(phase)
                        }
                        Text(
                            L(
                                "Expected ${Fmt.date(period.start, lang, "EEEE d MMMM yyyy")} · subject to moon sighting",
                                "متوقع ${Fmt.date(period.start, lang, "EEEE d MMMM yyyy")} · رویتِ ہلال سے مشروط",
                            ),
                            color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            L("The best preparation starts today. Set your intention and rise.", "بہترین تیاری آج سے شروع ہوتی ہے۔ نیت کریں اور اٹھ کھڑے ہوں۔"),
                            color = Color.White, style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    PhaseKind.NIGHT, PhaseKind.FASTING -> {
                        val day = phase.day ?: 1
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Pill(L("Day $day of ${period.length}", "${period.length} میں سے $day واں روزہ"), color = Color.White, bg = Color.Black.copy(alpha = 0.22f))
                            Spacer(Modifier.width(8.dp))
                            Pill(Content.ashraTitles[period.ashraOf(day) - 1].str().substringAfter("· "), color = RiseColors.Gold, bg = Color.Black.copy(alpha = 0.22f))
                        }
                        Spacer(Modifier.height(12.dp))
                        val fasting = phase.kind == PhaseKind.FASTING
                        Text(if (fasting) L("Iftar in", "افطار میں") else L("Sehri ends in", "سحری ختم ہونے میں"), color = Color.White.copy(alpha = 0.85f))
                        Countdown(phase)
                        val targetTime = phase.target?.let { Fmt.time(it, is24) } ?: ""
                        Text(
                            if (fasting) L("Iftar at $targetTime", "افطار $targetTime پر") else L("Sehri ends at $targetTime", "سحری $targetTime پر ختم"),
                            color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium,
                        )
                        if (fasting) {
                            Spacer(Modifier.height(12.dp))
                            FastProgress(phase)
                        } else {
                            Spacer(Modifier.height(10.dp))
                            // At night phase.day is the coming fast, so this is night `day`.
                            val oddNight = day in 21..29 && day % 2 == 1
                            Text(
                                if (oddNight) {
                                    L(
                                        "✨ Tonight may be Laylatul Qadr — better than a thousand months. Pray, make dua, give.",
                                        "✨ آج کی رات شبِ قدر ہو سکتی ہے — ہزار مہینوں سے بہتر۔ نماز، دعا اور صدقہ کریں۔",
                                    )
                                } else {
                                    L("Rise for Sehri — there is blessing in it. 🌙", "سحری کے لیے اٹھیں — اس میں برکت ہے۔ 🌙")
                                },
                                color = if (oddNight) RiseColors.Gold else Color.White, style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    PhaseKind.CHAND_RAAT -> {
                        Text("🌙", fontSize = 40.sp)
                        Text(L("Chand Raat Mubarak!", "چاند رات مبارک!"), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(
                            L(
                                "You completed Ramadan with ${log.fastedCount} fasts. Eid ul-Fitr is expected tomorrow, in sha Allah.",
                                "آپ نے ${log.fastedCount} روزوں کے ساتھ رمضان مکمل کیا۔ ان شاء اللہ کل عید الفطر متوقع ہے۔",
                            ),
                            color = Color.White,
                        )
                        Spacer(Modifier.height(12.dp))
                        GoldButton(L("Pay Fitrana before Eid prayer", "عید کی نماز سے پہلے فطرانہ ادا کریں"), { nav.push(Page.FITRANA) }, Modifier.fillMaxWidth())
                    }
                    PhaseKind.AFTER_RAMADAN -> {
                        val next = RamadanCalendar.next(period, s)
                        Text("🎉", fontSize = 40.sp)
                        Text(L("Eid Mubarak!", "عید مبارک!"), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        Text(
                            L(
                                "You kept ${log.fastedCount} fasts this Ramadan. Keep the habits alive — fast six days of Shawwal.",
                                "آپ نے اس رمضان ${log.fastedCount} روزے رکھے۔ عادتیں قائم رکھیں — شوال کے چھ روزے رکھیں۔",
                            ),
                            color = Color.White,
                        )
                        Spacer(Modifier.height(8.dp))
                        Pill(
                            L("Next Ramadan in ${next.daysUntilStart(phase.today.date)} days", "اگلا رمضان ${next.daysUntilStart(phase.today.date)} دن میں"),
                            color = Color.White, bg = Color.Black.copy(alpha = 0.22f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Countdown(phase: Phase) {
    val clock = LocalClock.current
    val target = phase.target ?: return
    val left = target.toEpochSecond() - clock.value
    Text(Fmt.hms(left), style = CountdownStyle, color = Color.White)
}

@Composable
private fun FastProgress(phase: Phase) {
    val clock = LocalClock.current
    val now = zonedNow(clock.value, phase.today.iftar.zone)
    val p = PhaseEngine.fastProgress(now, phase.today)
    val pct = (p * 100).toInt()
    ProgressBar(p, RiseColors.Gold, height = 10.dp)
    Spacer(Modifier.height(8.dp))
    val line = when {
        pct < 25 -> L("Strong start! Allah sees every hour of your patience.", "زبردست آغاز! اللہ آپ کے صبر کا ہر لمحہ دیکھ رہا ہے۔")
        pct < 50 -> L("$pct% done. Keep your tongue and eyes fasting too.", "$pct% مکمل۔ زبان اور آنکھوں کا بھی روزہ رکھیں۔")
        pct < 75 -> L("$pct% done — more than halfway. Hold on!", "$pct% مکمل — آدھے سے زیادہ سفر طے۔ ڈٹے رہیں!")
        pct < 95 -> L("$pct% done. Almost there — prepare your Iftar dua.", "$pct% مکمل۔ منزل قریب ہے — افطار کی دعا تیار رکھیں۔")
        else -> L("Iftar is near. Make dua — this is a blessed time.", "افطار قریب ہے۔ دعا مانگیں — یہ قبولیت کا وقت ہے۔")
    }
    Text(line, color = Color.White, style = MaterialTheme.typography.bodyMedium)
}

// ---------------------------------------------------------------- times strip

@Composable
private fun TimesStrip(phase: Phase, s: AppSettings) {
    val is24 = LocalIs24.current
    val lang = LocalLang.current
    val nav = LocalNav.current
    // After Iftar, people want tomorrow's times.
    val date = if (phase.kind == PhaseKind.NIGHT && phase.target != null) phase.target.toLocalDate() else phase.today.date
    val t = remember(date, s) { TimesEngine.dayTimes(s.timeConfig(), date) }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TimeBox(L("Sehri ends", "سحری کا اختتام"), Fmt.time(t.sehriEnd, is24), "🌙", Modifier.weight(1f))
        TimeBox(L("Iftar", "افطار"), Fmt.time(t.iftar, is24), "🌅", Modifier.weight(1f))
    }
    Text(
        L("${Fmt.date(date, lang)} · ${s.fiqh.label.en} · tap for full timetable", "${Fmt.date(date, lang)} · ${s.fiqh.label.ur} · مکمل اوقات کے لیے دبائیں"),
        color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
        modifier = Modifier.padding(top = 6.dp).clickable { nav.goTab(Tab.TIMETABLE) },
    )
}

@Composable
private fun TimeBox(label: String, time: String, emoji: String, modifier: Modifier) {
    val nav = LocalNav.current
    RiseCard(modifier, onClick = { nav.goTab(Tab.TIMETABLE) }, padding = 14.dp) {
        Text("$emoji  $label", color = RiseColors.Dim, style = MaterialTheme.typography.labelLarge)
        Text(time, color = RiseColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.headlineSmall)
    }
}

// --------------------------------------------------------------- moon prompts

/** In-app version of the moon-sighting questions (the notifications ask the same). */
private fun moonPrompt(phase: Phase, s: AppSettings, flags: Set<String>): (@Composable () -> Unit)? {
    val p = phase.period
    val date = phase.today.date
    val year = p.hijriYear
    val shift = s.shiftFor(year)
    if ((date == p.start.minusDays(1) || date == p.start) && "moonOk_$year" !in flags) {
        return {
            RiseCard {
                Text(L("🌙 Moon sighting", "🌙 رویتِ ہلال"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                Text(
                    L(
                        "We expect the first fast on ${Fmt.date(p.start, LocalLang.current, "EEEE d MMM")}. If your country announced a different day, fix it here so alarms ring on the right morning.",
                        "پہلا روزہ ${Fmt.date(p.start, LocalLang.current, "EEEE d MMM")} کو متوقع ہے۔ اگر اعلان مختلف دن کا ہوا ہے تو یہاں درست کریں تاکہ الارم صحیح صبح بجے۔",
                    ),
                    color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostButton(L("A day earlier", "ایک دن پہلے"), { Repo.setMoonCorrection(year, shift = shift - 1) }, Modifier.weight(1f))
                    GhostButton(L("A day later", "ایک دن بعد"), { Repo.setMoonCorrection(year, shift = shift + 1) }, Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                GoldButton(L("Dates are correct ✓", "تاریخ درست ہے ✓"), { Repo.setFlag("moonOk_$year") }, Modifier.fillMaxWidth())
            }
        }
    }
    val day = p.dayOf(date)
    if (day == 29 && s.lengthFor(year) == null) {
        return {
            RiseCard(brush = RiseColors.prepHero) {
                Text(L("🌙 Eid moon tonight?", "🌙 آج عید کا چاند؟"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                Text(
                    L(
                        "After the moon-sighting announcement tonight, tell us whether Eid is tomorrow so no Sehri alarm rings on Eid morning.",
                        "آج رات چاند کے اعلان کے بعد بتائیں کہ کیا کل عید ہے، تاکہ عید کی صبح سحری کا الارم نہ بجے۔",
                    ),
                    color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GoldButton(L("Eid tomorrow", "کل عید"), { Repo.setMoonCorrection(year, length = 29) }, Modifier.weight(1f))
                    GhostButton(L("One more fast", "ایک روزہ اور"), { Repo.setMoonCorrection(year, length = 30) }, Modifier.weight(1f))
                }
            }
        }
    }
    return null
}

// ------------------------------------------------------------------- check-in

@Composable
private fun FastCheckIn(period: RamadanPeriod, day: Int, log: RamadanLog, fastingNow: Boolean) {
    val nav = LocalNav.current
    val view = LocalView.current
    val mark = log.fast(day)
    val streak = log.streak(day)
    RiseCard {
        Text(
            if (fastingNow) L("Today's fast · Day $day", "آج کا روزہ · $day رمضان") else L("How did fast $day go?", "$day رمضان کا روزہ کیسا رہا؟"),
            style = MaterialTheme.typography.titleMedium, color = RiseColors.Text,
        )
        Text(
            if (fastingNow) L("Log it at Iftar — or now if you're unwell or travelling.", "افطار پر درج کریں — یا ابھی، اگر طبیعت خراب ہے یا سفر میں ہیں۔")
            else L("Logging keeps your streak alive.", "اندراج سے آپ کا تسلسل قائم رہتا ہے۔"),
            color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MarkChip(L("✓ Fasted", "✓ رکھا"), RiseColors.Mint, mark == FastMark.FASTED, Modifier.weight(1.3f)) {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                nav.celebrate(Repo.markFast(period.hijriYear, day, if (mark == FastMark.FASTED) FastMark.NONE else FastMark.FASTED))
            }
            MarkChip(L("Excused", "عذر"), RiseColors.Sky, mark == FastMark.EXCUSED, Modifier.weight(1f)) {
                nav.celebrate(Repo.markFast(period.hijriYear, day, if (mark == FastMark.EXCUSED) FastMark.NONE else FastMark.EXCUSED))
            }
            MarkChip(L("Missed", "چھوٹ گیا"), RiseColors.Rose, mark == FastMark.MISSED, Modifier.weight(1f)) {
                nav.celebrate(Repo.markFast(period.hijriYear, day, if (mark == FastMark.MISSED) FastMark.NONE else FastMark.MISSED))
            }
        }
        if (streak > 0) {
            Spacer(Modifier.height(10.dp))
            Text(
                L("🔥 $streak-day streak · excused days never break it", "🔥 $streak دن کا تسلسل · عذر والے دن اسے نہیں توڑتے"),
                color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun MarkChip(text: String, color: Color, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) color else color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) RiseColors.Night else color, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

// ---------------------------------------------------------------------- spark

@Composable
private fun SparkCard(day: Int, onShare: () -> Unit) {
    val spark = Content.spark(day)
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("✨ Today's Spark", "✨ آج کا اسپارک"), color = RiseColors.Gold, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = onShare) { Icon(Icons.Filled.Share, contentDescription = L("Share", "شیئر"), tint = RiseColors.Dim) }
        }
        Text(spark.text.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
        spark.ref?.let {
            Spacer(Modifier.height(6.dp))
            Text("— " + it.str(), color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun OffSeasonSpark(phase: Phase) {
    // Eid week, and Shawwal (more than ~295 days before the next Ramadan), get the "keep it going" set.
    val afterRamadan = phase.kind == PhaseKind.AFTER_RAMADAN || phase.kind == PhaseKind.CHAND_RAAT ||
        (phase.kind == PhaseKind.BEFORE_RAMADAN && phase.period.daysUntilStart(phase.today.date) > 295)
    val spark = Content.offSeasonSpark(phase.today.date.toEpochDay(), afterRamadan)
    RiseCard {
        Text(L("✨ Spark", "✨ اسپارک"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(spark.text.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
        spark.ref?.let { Text("— " + it.str(), color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium) }
    }
}

// ------------------------------------------------------------ challenge/deeds

@Composable
private fun ChallengeCard(period: RamadanPeriod, day: Int, log: RamadanLog) {
    val nav = LocalNav.current
    val done = log.deed(Deed.CHALLENGE, day)
    RiseCard(brush = if (done) RiseColors.prepHero else null) {
        Text(L("⭐ Today's mini challenge", "⭐ آج کا چھوٹا چیلنج"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(Content.challenge(day).str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(10.dp))
        if (done) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(L("Done! MashaAllah 🌟", "ہو گیا! ماشاءاللہ 🌟"), color = RiseColors.Mint, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(
                    L("Undo", "واپس"), color = RiseColors.Dim,
                    modifier = Modifier.clickable { Repo.setDeed(period.hijriYear, day, Deed.CHALLENGE, false) }.padding(6.dp),
                )
            }
        } else {
            GoldButton(L("I did it ✓", "میں نے کر لیا ✓"), { nav.celebrate(Repo.setDeed(period.hijriYear, day, Deed.CHALLENGE, true)) }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun DeedsCard(period: RamadanPeriod, days: CheckDays, log: RamadanLog, s: AppSettings) {
    val nav = LocalNav.current
    val view = LocalView.current
    val deeds = listOf(Deed.PRAYERS, Deed.QURAN, Deed.TARAWEEH, Deed.DHIKR, Deed.CHARITY)
    RiseCard {
        Text(L("Today's good deeds", "آج کے نیک اعمال"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
        Text(L("Tap what you did. Small deeds, every day.", "جو کیا اس پر ٹیپ کریں۔ چھوٹے اعمال، ہر روز۔"), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(10.dp))
        deeds.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                row.forEach { deed ->
                    val day = if (deed == Deed.TARAWEEH) days.taraweeh else days.deeds
                    val done = day != null && log.deed(deed, day)
                    DeedChip(deed, done, day != null, Modifier.weight(1f)) {
                        if (day == null) return@DeedChip
                        if (deed == Deed.DHIKR && !done) {
                            nav.push(Page.TASBEEH)
                            return@DeedChip
                        }
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        nav.celebrate(Repo.setDeed(period.hijriYear, day, deed, !done))
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Text(
            L("Dhikr opens the tasbeeh: reach ${s.goals.dhikrDaily} to tick it.", "ذکر پر تسبیح کھلے گی: ${s.goals.dhikrDaily} پورے ہونے پر نشان لگے گا۔"),
            color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
        )
    }
}

@Composable
private fun DeedChip(deed: Deed, done: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (done) RiseColors.Gold.copy(alpha = 0.22f) else RiseColors.CardHigh)
            .border(1.dp, if (done) RiseColors.Gold else RiseColors.Stroke, RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(if (done) "✅" else deed.emoji, fontSize = 22.sp)
        Text(
            deed.label.str(), color = if (enabled) RiseColors.Text else RiseColors.Muted,
            style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

// ------------------------------------------------------------------ progress

@Composable
private fun ProgressCard(period: RamadanPeriod, days: CheckDays, log: RamadanLog, s: AppSettings) {
    val g = s.goals
    val streak = log.streak(days.fast ?: days.deeds ?: 0)
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("Your Ramadan so far", "آپ کا رمضان اب تک"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, modifier = Modifier.weight(1f))
            Pill(L("🔥 $streak · best ${log.bestStreak()}", "🔥 $streak · بہترین ${log.bestStreak()}"))
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            GoalRing(L("Fasts", "روزے"), log.fastedCount, g.fasts, RiseColors.Gold)
            GoalRing(L("Quran juz", "پارے"), log.quranJuz, g.quranJuzTarget, RiseColors.Mint)
            GoalRing(L("Taraweeh", "تراویح"), log.deedCount(Deed.TARAWEEH), g.taraweeh, RiseColors.Sky)
            GoalRing(L("Charity", "صدقہ"), log.deedCount(Deed.CHARITY), g.charityDays, RiseColors.Dawn)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("📖 Quran: ${log.quranJuz} of ${g.quranJuzTarget} juz", "📖 قرآن: ${g.quranJuzTarget} میں سے ${log.quranJuz} پارے"), color = RiseColors.Text, modifier = Modifier.weight(1f))
            RoundIconText("−", enabled = log.quranJuz > 0) { Repo.updateLog(period.hijriYear) { it.copy(quranJuz = (it.quranJuz - 1).coerceAtLeast(0)) } }
            Spacer(Modifier.width(8.dp))
            val nav = LocalNav.current
            RoundIconText("+") {
                val goals = s.goals
                val before = Achievements.unlockedIds(Repo.log(period.hijriYear), goals)
                val after = Repo.updateLog(period.hijriYear) { it.copy(quranJuz = (it.quranJuz + 1).coerceAtMost(g.quranJuzTarget.coerceAtLeast(30) * 3)) }
                val fresh = Achievements.all.filter { it.id in Achievements.unlockedIds(after, goals) && it.id !in before }
                if (fresh.isNotEmpty()) {
                    nav.celebrate(
                        Celebration(
                            "📖", Tx("Quran milestone!", "قرآن کا سنگِ میل!"),
                            Tx("${after.quranJuz} juz read. Keep the Quran close.", "${after.quranJuz} پارے مکمل۔ قرآن سے جڑے رہیں۔"), fresh,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalRing(label: String, value: Int, goal: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Ring(if (goal > 0) value / goal.toFloat() else 0f, color, size = 66.dp, stroke = 7.dp) {
            Text("$value", color = RiseColors.Text, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        Text("/ $goal", color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun NextBadgeCard(log: RamadanLog, s: AppSettings) {
    val nav = LocalNav.current
    val next = Achievements.nextUp(log, s.goals) ?: return
    val cur = next.current(log, s.goals)
    RiseCard(onClick = { nav.goTab(Tab.JOURNEY) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            EmojiBadge(next.emoji)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(L("Next badge: ${next.title.en}", "اگلا بیج: ${next.title.ur}"), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                Text(next.desc.str(), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                ProgressBar(cur / next.target.toFloat(), RiseColors.Gold)
            }
            Spacer(Modifier.width(10.dp))
            Text("$cur/${next.target}", color = RiseColors.Gold, fontWeight = FontWeight.Bold)
        }
    }
}

// ----------------------------------------------------------- ashra & qadr

private fun ashraOrQadr(phase: Phase): (@Composable () -> Unit)? {
    val day = phase.day ?: return null
    if (phase.kind != PhaseKind.NIGHT && phase.kind != PhaseKind.FASTING) return null
    val period = phase.period
    // At night, phase.day is the coming fast, so the night is `day`; odd nights 21..29.
    if (phase.kind == PhaseKind.NIGHT && period.isOddLastTenNight(day)) {
        return { DuaHighlight(L("✨ Tonight may be Laylatul Qadr", "✨ آج شبِ قدر ہو سکتی ہے"), "laylatul_qadr", RiseColors.eidHero) }
    }
    val ashra = period.ashraOf(day)
    return { DuaHighlight(Content.ashraTitles[ashra - 1].str(), Content.ashraDuaId(ashra), null) }
}

@Composable
private fun DuaHighlight(title: String, duaId: String, brush: androidx.compose.ui.graphics.Brush?) {
    val nav = LocalNav.current
    val dua = Content.dua(duaId)
    RiseCard(brush = brush, onClick = { nav.push(Page.DUAS) }) {
        Text(title, color = if (brush != null) Color.White else RiseColors.Gold, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(dua.arabic, color = Color.White, fontSize = 22.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(), lineHeight = 38.sp)
        Spacer(Modifier.height(6.dp))
        Text(dua.meaning.str(), color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Text(L("All duas ›", "تمام دعائیں ›"), color = if (brush != null) Color.White else RiseColors.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
    }
}

// ------------------------------------------------------------------ prayers

@Composable
private fun PrayerTimesCard(phase: Phase, s: AppSettings) {
    val is24 = LocalIs24.current
    val clock = LocalClock.current
    val minute = clock.value / 60
    val cfg = s.timeConfig()
    val next = remember(minute, s) { TimesEngine.nextPrayer(cfg, zonedNow(clock.value, ZoneId.of(cfg.city.zone))) }
    RiseCard {
        Text(L("Prayer times", "نماز کے اوقات"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
        Spacer(Modifier.height(6.dp))
        phase.today.prayers.forEach { slot ->
            val isNext = slot.key == next.key && slot.time.toLocalDate() == next.time.toLocalDate()
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isNext) RiseColors.Gold.copy(alpha = 0.16f) else Color.Transparent)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(slot.key.label.str(), color = if (slot.key == PrayerKey.SUNRISE) RiseColors.Dim else RiseColors.Text, modifier = Modifier.weight(1f))
                if (isNext) {
                    val mins = ChronoUnit.MINUTES.between(zonedNow(clock.value, slot.time.zone), slot.time)
                    Text(L("in ${mins / 60}h ${mins % 60}m  ", "${mins / 60} گھنٹے ${mins % 60} منٹ میں  "), color = RiseColors.Gold, style = MaterialTheme.typography.labelMedium)
                }
                Text(Fmt.time(slot.time, is24), color = if (isNext) RiseColors.Gold else RiseColors.Text, fontWeight = FontWeight.SemiBold)
            }
        }
        Text(
            L("${cfg.method.label.en} · Asr: ${if (s.fiqh == Fiqh.HANAFI) "Hanafi" else "Standard"}", "${cfg.method.label.ur} · عصر: ${if (s.fiqh == Fiqh.HANAFI) "حنفی" else "عام"}"),
            color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp),
        )
    }
}

// --------------------------------------------------------------- preparation

private data class PrepItem(val key: String, val emoji: String, val en: String, val ur: String, val page: Page?)

private val prepItems = listOf(
    PrepItem("prep_goals", "🎯", "Set your Ramadan goals", "رمضان کے اہداف طے کریں", Page.GOALS),
    PrepItem("prep_alarm", "⏰", "Test your Sehri alarm", "سحری الارم ٹیسٹ کریں", Page.ALARMS),
    PrepItem("prep_widget", "📱", "Add the countdown widget to your home screen", "ہوم اسکرین پر کاؤنٹ ڈاؤن ویجٹ لگائیں", null),
    PrepItem("prep_duas", "🤲", "Learn the Sehri, Iftar and Ashra duas", "سحری، افطار اور عشروں کی دعائیں سیکھیں", Page.DUAS),
    PrepItem("prep_zakat", "💰", "Work out your Zakat", "اپنی زکوٰۃ کا حساب لگائیں", Page.ZAKAT),
)

@Composable
private fun PrepCard(phase: Phase, logs: Map<Int, RamadanLog>, flags: Set<String>) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val done = prepItems.count { it.key in flags }
    // Owed fasts from the previous Ramadan, if the user tracked it here.
    val owed = logs.values.filter { it.hijriYear < phase.period.hijriYear }.maxByOrNull { it.hijriYear }?.owedFasts ?: 0
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(L("Get Ramadan-ready", "رمضان کی تیاری"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text, modifier = Modifier.weight(1f))
            Ring(done / prepItems.size.toFloat(), RiseColors.Mint, size = 44.dp, stroke = 5.dp) {
                Text("$done/${prepItems.size}", color = RiseColors.Text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(8.dp))
        prepItems.forEach { item ->
            val isDone = item.key in flags
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                        if (item.page != null) {
                            if (item.key != "prep_alarm") Repo.setFlag(item.key)
                            nav.push(item.page)
                        } else {
                            Repo.setFlag(item.key)
                            showWidgetHelp(ctx)
                        }
                    }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (isDone) "✅" else item.emoji, fontSize = 20.sp)
                Spacer(Modifier.width(10.dp))
                Text(L(item.en, item.ur), color = if (isDone) RiseColors.Dim else RiseColors.Text, modifier = Modifier.weight(1f))
                Text("›", color = RiseColors.Muted, fontSize = 20.sp)
            }
        }
        if (owed > 0) {
            Spacer(Modifier.height(6.dp))
            Text(
                L("🌱 You have $owed qaza fasts from last Ramadan. Make them up before this one — log them in Journey.", "🌱 پچھلے رمضان کے $owed قضا روزے باقی ہیں۔ اس رمضان سے پہلے رکھ لیں — سفر میں درج کریں۔"),
                color = RiseColors.Gold, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/** Asks the launcher to pin the widget where supported; otherwise the user adds it by long-pressing the home screen. */
private fun showWidgetHelp(ctx: Context) {
    val mgr = android.appwidget.AppWidgetManager.getInstance(ctx)
    val provider = android.content.ComponentName(ctx, com.ramadanrise.app.widget.RiseWidget::class.java)
    if (mgr != null && mgr.isRequestPinAppWidgetSupported) {
        mgr.requestPinAppWidget(provider, null, null)
    } else {
        android.widget.Toast.makeText(
            ctx,
            if (Repo.settings.value.lang == Lang.UR) "ہوم اسکرین کو دبا کر رکھیں › ویجٹس › رمضان رائز"
            else "Long-press your home screen › Widgets › Ramadan Rise",
            android.widget.Toast.LENGTH_LONG,
        ).show()
    }
}

// -------------------------------------------------------------- after Ramadan

@Composable
private fun JourneySummaryCard(period: RamadanPeriod, log: RamadanLog, s: AppSettings) {
    val ctx = LocalContext.current
    val badges = Achievements.all.count { it.unlocked(log, s.goals) }
    RiseCard {
        Text(L("Your Ramadan in numbers", "آپ کا رمضان، اعداد میں"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Stat("🌙", "${log.fastedCount}", L("fasts", "روزے"))
            Stat("🔥", "${log.bestStreak()}", L("best streak", "بہترین تسلسل"))
            Stat("📖", "${log.quranJuz}", L("juz", "پارے"))
            Stat("🏅", "$badges", L("badges", "بیج"))
        }
        Spacer(Modifier.height(12.dp))
        GoldButton(
            L("Share my journey", "اپنا سفر شیئر کریں"),
            {
                ShareCards.share(
                    ctx, ShareCards.progress(ctx, s, log, period, period.length), "ramadan-rise-journey",
                    if (s.lang == Lang.UR) "میرا رمضان کا سفر 🌙" else "My Ramadan journey 🌙",
                )
            },
            Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun Stat(emoji: String, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(emoji, fontSize = 22.sp)
        Text(value, color = RiseColors.Text, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text(label, color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall)
    }
}
