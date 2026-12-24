package com.ramadanrise.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.Achievement
import com.ramadanrise.app.core.Achievements
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.Fitrana
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.RamadanPeriod
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards

@Composable
fun JourneyScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val phase = rememberPhase(s)
    val period = phase.period
    val log = logs[period.hijriYear] ?: RamadanLog(period.hijriYear)
    val ctx = LocalContext.current
    val nav = LocalNav.current
    val today = phase.today.date
    val calDay = period.dayOf(today)
    val lastEditable = when {
        today.isBefore(period.start) -> 0
        calDay != null -> calDay
        else -> period.length
    }
    val streakDay = if (lastEditable == 0) 0 else lastEditable
    var editing by remember { mutableStateOf<Int?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopBar(L("My journey", "میرا سفر")) {
            IconButton(onClick = {
                ShareCards.share(
                    ctx, ShareCards.progress(ctx, s, log, period, streakDay), "ramadan-rise-journey",
                    if (s.lang == Lang.UR) "میرا رمضان کا سفر 🌙 آپ بھی شامل ہوں!" else "My Ramadan journey 🌙 Join me!",
                )
            }) { Icon(Icons.Filled.Share, contentDescription = L("Share", "شیئر"), tint = RiseColors.Gold) }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                RiseCard(brush = RiseColors.prepHero) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Stat("🌙", "${log.fastedCount}/${s.goals.fasts}", L("fasts", "روزے"))
                        Stat("🔥", "${log.streak(streakDay)}", L("streak", "تسلسل"))
                        Stat("🏆", "${log.bestStreak()}", L("best", "بہترین"))
                        Stat("🏅", "${Achievements.unlockedIds(log, s.goals).size}/${Achievements.all.size}", L("badges", "بیج"))
                    }
                }
            }
            item { FastGrid(period, log, lastEditable) { editing = it } }
            item { QazaCard(period, log) }
            item { SectionLabel(L("Badges", "بیجز")) }
            items(Achievements.all.chunked(2)) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { BadgeTile(it, log, s, Modifier.weight(1f)) }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            item {
                RiseCard(onClick = { nav.push(Page.GOALS) }) {
                    Text(L("🎯 My goals", "🎯 میرے اہداف"), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                    Text(
                        L(
                            "${s.goals.fasts} fasts · ${s.goals.quranJuzTarget} juz · ${s.goals.taraweeh} Taraweeh · ${s.goals.dhikrDaily} dhikr a day · ${s.goals.charityDays} charity days",
                            "${s.goals.fasts} روزے · ${s.goals.quranJuzTarget} پارے · ${s.goals.taraweeh} تراویح · روزانہ ${s.goals.dhikrDaily} ذکر · ${s.goals.charityDays} دن صدقہ",
                        ),
                        color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
                    )
                    Text(L("Edit ›", "تبدیل کریں ›"), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }

    editing?.let { day ->
        DayDialog(period, day, log.fast(day), onDismiss = { editing = null }) { mark ->
            editing = null
            nav.celebrate(Repo.markFast(period.hijriYear, day, mark))
        }
    }
}

@Composable
private fun FastGrid(period: RamadanPeriod, log: RamadanLog, lastEditable: Int, onPick: (Int) -> Unit) {
    RiseCard {
        Text(L("Fasting tracker", "روزوں کا ریکارڈ"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
        Text(
            L("Tap a day to log it. Excused days (illness, travel, periods) never break your streak.", "کسی دن پر ٹیپ کر کے درج کریں۔ عذر والے دن (بیماری، سفر، ایام) تسلسل نہیں توڑتے۔"),
            color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(12.dp))
        (1..period.length).chunked(6).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                week.forEach { d ->
                    DayCell(d, log.fast(d), d <= lastEditable, d == lastEditable, period.isOddLastTenNight(d), Modifier.weight(1f)) { onPick(d) }
                }
                repeat(6 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Legend(RiseColors.Mint, L("Fasted", "رکھا"))
            Legend(RiseColors.Sky, L("Excused", "عذر"))
            Legend(RiseColors.Rose, L("Missed", "چھوٹا"))
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Dot(color)
        Spacer(Modifier.width(6.dp))
        Text(label, color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun DayCell(day: Int, mark: FastMark, editable: Boolean, isToday: Boolean, oddNight: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bg = when (mark) {
        FastMark.FASTED -> RiseColors.Mint
        FastMark.EXCUSED -> RiseColors.Sky
        FastMark.MISSED -> RiseColors.Rose
        FastMark.NONE -> RiseColors.CardHigh
    }
    Box(
        modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(if (isToday) 2.dp else 1.dp, if (isToday) RiseColors.Gold else RiseColors.Stroke, RoundedCornerShape(12.dp))
            .alpha(if (editable || mark != FastMark.NONE) 1f else 0.45f)
            .clickable(enabled = editable, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (mark == FastMark.FASTED) "✓" else "$day",
            color = if (mark == FastMark.NONE) RiseColors.Text else RiseColors.Night,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
        )
        if (oddNight) Text("✨", fontSize = 9.sp, modifier = Modifier.align(Alignment.TopEnd).padding(2.dp))
    }
}

@Composable
private fun DayDialog(period: RamadanPeriod, day: Int, current: FastMark, onDismiss: () -> Unit, onPick: (FastMark) -> Unit) {
    val lang = LocalLang.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RiseColors.CardHigh,
        title = { Text(L("Day $day · ${Fmt.date(period.dateOf(day), lang)}", "$day رمضان · ${Fmt.date(period.dateOf(day), lang)}"), color = RiseColors.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    FastMark.FASTED to L("✓ I fasted", "✓ روزہ رکھا"),
                    FastMark.EXCUSED to L("🤍 Excused (illness, travel, periods)", "🤍 عذر (بیماری، سفر، ایام)"),
                    FastMark.MISSED to L("Missed", "چھوٹ گیا"),
                    FastMark.NONE to L("Clear", "صاف کریں"),
                ).forEach { (mark, label) ->
                    Text(
                        label,
                        color = if (mark == current) RiseColors.Gold else RiseColors.Text,
                        fontWeight = if (mark == current) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(RiseColors.Card)
                            .clickable { onPick(mark) }
                            .padding(14.dp),
                    )
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(L("Close", "بند کریں"), color = RiseColors.Gold) } },
    )
}

@Composable
private fun QazaCard(period: RamadanPeriod, log: RamadanLog) {
    val nav = LocalNav.current
    val owed = log.owedFasts
    val missedOrExcused = log.excusedCount + log.missedCount
    if (missedOrExcused == 0) return
    RiseCard {
        Text(L("🌱 Qaza (make-up) fasts", "🌱 قضا روزے"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
        Text(
            if (owed > 0) L("$owed left to make up. ${log.qazaMadeUp} done. Each one counts — keep going.", "$owed باقی ہیں۔ ${log.qazaMadeUp} مکمل۔ ہر روزہ قیمتی ہے — جاری رکھیں۔")
            else L("All make-up fasts done. MashaAllah! 🌟", "تمام قضا روزے مکمل۔ ماشاءاللہ! 🌟"),
            color = RiseColors.Dim,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GoldButton(L("+1 made up", "+1 قضا رکھا"), { Repo.updateLog(period.hijriYear) { it.copy(qazaMadeUp = (it.qazaMadeUp + 1).coerceAtMost(missedOrExcused)) } }, Modifier.weight(1f), enabled = owed > 0)
            GhostButton(L("Undo", "واپس"), { Repo.updateLog(period.hijriYear) { it.copy(qazaMadeUp = (it.qazaMadeUp - 1).coerceAtLeast(0)) } }, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            L(
                "Unable to fast at all (old age, chronic illness)? Fidya is about Rs ${Fitrana.rates.first().perPerson} per fast (${Fitrana.RATES_YEAR} minimum).",
                "روزہ رکھنے کی بالکل طاقت نہیں (بڑھاپا، دائمی بیماری)؟ فدیہ فی روزہ تقریباً ${Fitrana.rates.first().perPerson} روپے (${Fitrana.RATES_YEAR} کی کم از کم شرح)۔",
            ),
            color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.clickable { nav.push(Page.FITRANA) },
        )
    }
}

@Composable
private fun BadgeTile(a: Achievement, log: RamadanLog, s: AppSettings, modifier: Modifier) {
    val unlocked = a.unlocked(log, s.goals)
    val cur = a.current(log, s.goals)
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (unlocked) RiseColors.prepHero else SolidColor(RiseColors.Card))
            .border(1.dp, if (unlocked) RiseColors.Gold else RiseColors.Stroke, RoundedCornerShape(18.dp))
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(a.emoji, fontSize = 30.sp, modifier = Modifier.alpha(if (unlocked) 1f else 0.4f))
        // Long names ("Ramadan Champion", Urdu titles) shrink to fit one line instead of being cut.
        BasicText(
            a.title.str(),
            style = MaterialTheme.typography.bodyLarge.copy(color = RiseColors.Text, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
            maxLines = 1,
            autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 16.sp),
        )
        Text(a.desc.str(), color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 2, modifier = Modifier.height(32.dp))
        Spacer(Modifier.height(6.dp))
        if (unlocked) Text(L("Unlocked ✓", "حاصل ✓"), color = RiseColors.Gold, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        else {
            ProgressBar(cur / a.target.toFloat(), RiseColors.Gold, height = 6.dp)
            Text("$cur / ${a.target}", color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall)
        }
    }
}
