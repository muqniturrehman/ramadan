package com.ramadanrise.app.ui

import com.ramadanrise.app.core.ThemeId
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.Badge
import com.ramadanrise.app.core.BadgeStats
import com.ramadanrise.app.core.Badges
import com.ramadanrise.app.core.Certificate
import com.ramadanrise.app.core.Tier
import com.ramadanrise.app.core.AppSettings
import com.ramadanrise.app.core.Fitrana
import com.ramadanrise.app.core.FastMark
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.RamadanPeriod
import com.ramadanrise.app.data.Groups
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards

@Composable
fun JourneyScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val duaCounts by Repo.duaCounts.collectAsStateWithLifecycle()
    val phase = rememberPhase(s)
    val period = phase.period
    val log = logs[period.hijriYear] ?: RamadanLog(period.hijriYear)
    val nav = LocalNav.current
    val today = phase.today.date
    val calDay = period.dayOf(today)
    val lastEditable = when {
        today.isBefore(period.start) -> 0
        calDay != null -> calDay
        else -> period.length
    }
    val stats = remember(log, book, duaCounts) { BadgeStats.of(log, book, duaCounts) }
    val earned = Badges.tiersEarned(stats)
    var editing by remember { mutableStateOf<Int?>(null) }
    var openBadge by remember { mutableStateOf<Badge?>(null) }

    Column(Modifier.fillMaxSize()) {
        TabHeader(L("My journey", "میرا سفر"), subtitle = L("Badges, certificates and your Ramadan", "بیجز، اسناد اور آپ کا رمضان")) {
            IconAction(Icons.Filled.Share, L("Share", "شیئر"), RiseColors.Gold) { nav.open(Page.SHARE, "journey") }
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                RiseCard(tone = Tone.Niche, padding = 18.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Ring(earned / Badges.maxTiers.toFloat(), RiseColors.Gold, size = 92.dp, stroke = 9.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$earned", color = RiseColors.Text, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                                Text("/ ${Badges.maxTiers}", color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Text(L("Badge tiers earned", "حاصل کردہ بیج درجے"), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                            Hint(L("Every badge has Bronze, Silver, Gold and Diamond. Keep going to climb each one.", "ہر بیج کے چار درجے ہیں: کانسی، چاندی، سونا اور ہیرا۔ جاری رکھیں اور اوپر چڑھیں۔"))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Tier.entries.forEach { t ->
                            val n = Badges.all.count { it.level(stats) > t.ordinal }
                            val tint = tierColor(t)
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(tint.copy(alpha = 0.12f))
                                    .border(1.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("$n", color = tint, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                Text(t.label.str(), color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (Groups.available) item { GroupsEntryCard() }
            item {
                SectionLabel(L("Certificates", "اسناد"), action = L("All ›", "سب ›"), onAction = { nav.push(Page.CERTIFICATES) })
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(Certificate.entries) { c -> CertificateTile(c, stats, period.length) { nav.push(Page.CERTIFICATES) } }
                }
            }
            item { SectionLabel(L("Badges", "بیجز")) }
            items(Badges.all.chunked(3)) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { b -> BadgeTile(b, stats, Modifier.weight(1f)) { openBadge = b } }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            item { SectionLabel(L("Ramadan ${period.hijriYear}", "رمضان ${period.hijriYear}")) }
            item {
                RiseCard {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatTile("🌙", "${log.fastedCount}/${s.goals.fasts}", L("fasts", "روزے"), Modifier.weight(1f), RiseColors.Gold)
                        StatTile("🔥", "${log.streak(lastEditable)}", L("streak", "تسلسل"), Modifier.weight(1f))
                        StatTile("📖", "${log.quranJuz}", L("juz", "پارے"), Modifier.weight(1f))
                        StatTile("🌃", "${log.deedCount(com.ramadanrise.app.core.Deed.TARAWEEH)}", L("Taraweeh", "تراویح"), Modifier.weight(1f))
                    }
                }
            }
            item { FastGrid(period, log, lastEditable) { editing = it } }
            item { QazaCard(period, log) }
            item {
                RiseCard(onClick = { nav.push(Page.GOALS) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(RiseIcons.Target, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(L("My goals", "میرے اہداف"), color = RiseColors.Text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        Icon(RiseIcons.Forward, contentDescription = null, tint = RiseColors.Muted, modifier = Modifier.size(18.dp))
                    }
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
    openBadge?.let { b -> BadgeDialog(b, stats, onDismiss = { openBadge = null }) }
}

@Composable
private fun CertificateTile(c: Certificate, stats: BadgeStats, monthLength: Int, onClick: () -> Unit) {
    val (done, need) = c.progress(stats, monthLength)
    val unlocked = done >= need
    Column(
        Modifier
            .width(150.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(RiseColors.NightDeep)
            .border(1.dp, if (unlocked) RiseColors.Gold else RiseColors.Text.copy(alpha = 0.3f), RoundedCornerShape(3.dp))
            .inlay(if (unlocked) RiseColors.Gold.copy(alpha = 0.45f) else RiseColors.Text.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Medallion(glyph(c.emoji), if (unlocked) RiseColors.Gold else null, size = 44.dp)
        Spacer(Modifier.height(8.dp))
        Text(c.title.str(), color = RiseColors.Text, style = MaterialTheme.typography.titleSmall, maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(8.dp))
        ProgressBar(done / need.toFloat(), RiseColors.Gold, height = 4.dp)
        Text(if (unlocked) L("Ready to share", "شیئر کے لیے تیار") else "$done / $need", color = if (unlocked) RiseColors.Gold else RiseColors.Dim, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun BadgeTile(b: Badge, stats: BadgeStats, modifier: Modifier, onClick: () -> Unit) {
    val tier = b.tier(stats)
    val next = b.nextTier(stats)
    Column(
        modifier
            .clip(RoundedCornerShape(3.dp))
            .background(RiseColors.Card)
            .border(1.dp, tier?.let { tierColor(it).copy(alpha = 0.6f) } ?: RiseColors.Stroke, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Medal(b.emoji, tier?.let { tierColor(it) }, size = 56.dp)
        Spacer(Modifier.height(6.dp))
        Text(b.title.str(), color = RiseColors.Text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, maxLines = 2, minLines = 2)
        Text(tier?.label?.str() ?: L("Locked", "مقفل"), color = tier?.let { tierColor(it) } ?: RiseColors.Muted, style = MaterialTheme.typography.labelSmall)
        if (next != null) {
            Spacer(Modifier.height(6.dp))
            ProgressBar(b.progress(stats), tierColor(next), height = 5.dp)
        }
    }
}

@Composable
private fun BadgeDialog(b: Badge, stats: BadgeStats, onDismiss: () -> Unit) {
    val nav = LocalNav.current
    val level = b.level(stats)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RiseColors.Card,
        icon = { Medal(b.emoji, b.tier(stats)?.let { tierColor(it) }, size = 80.dp) },
        title = { Text(b.title.str(), color = RiseColors.Text, textAlign = TextAlign.Center) },
        text = {
            Column {
                Text(
                    L("${Fmt.num(b.value(stats))} ${b.measure.en}", "${Fmt.num(b.value(stats))} ${b.measure.ur}") + if (b.ramadan) L(" · resets each Ramadan", " · ہر رمضان نئے سرے سے") else "",
                    color = RiseColors.Dim, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Tier.entries.forEachIndexed { i, t ->
                    val got = level > i
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.foundation.Canvas(Modifier.size(14.dp)) {
                            drawPath(starPath(size.width / 2, size.height / 2, size.width / 2), if (got) tierColor(t) else tierColor(t).copy(alpha = 0.25f))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(t.label.str(), color = if (got) RiseColors.Text else RiseColors.Dim, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        if (got) {
                            Icon(RiseIcons.Check, contentDescription = L("earned", "حاصل"), tint = tierColor(t), modifier = Modifier.size(18.dp))
                        } else {
                            Text(Fmt.num(b.tiers[i].toLong()), color = RiseColors.Dim, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (level > 0) {
                TextButton(onClick = {
                    onDismiss()
                    nav.open(Page.SHARE, "badge:${b.id}:${level - 1}")
                }) { Text(L("Share", "شیئر"), color = RiseColors.Gold, fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(L("Close", "بند کریں"), color = RiseColors.Dim) } },
    )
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
            Legend(if (RiseColors.theme == ThemeId.SANDSTONE) RiseColors.Gold else RiseColors.Lit, L("Fasted", "رکھا"))
            Legend(if (RiseColors.theme == ThemeId.SANDSTONE) RiseColors.Text.copy(alpha = 0.82f) else RiseColors.Sky, L("Excused", "عذر"))
            Legend(RiseColors.Rose, L("Missed", "چھوٹا"))
            Row(verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Canvas(Modifier.size(10.dp)) { drawPath(starPath(size.width / 2, size.height / 2, size.width / 2), if (RiseColors.theme == ThemeId.SANDSTONE) RiseColors.Gold else if (RiseColors.theme == ThemeId.MUSHAF) RiseColors.Rose else RiseColors.Dawn) }
                Spacer(Modifier.width(6.dp))
                Text(L("Odd night", "طاق رات"), color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall)
            }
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

/** One fast as a small arch: gold when kept, marble when excused, carnelian outline when missed. */
@Composable
private fun DayCell(day: Int, mark: FastMark, editable: Boolean, isToday: Boolean, oddNight: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val theme = RiseColors.theme
    // In the light looks a kept fast is gilded (Mushaf) or a full tile (Kashi); in Sandstone it is a gold arch.
    val fill = when (mark) {
        FastMark.FASTED -> if (theme == ThemeId.SANDSTONE) RiseColors.Gold else RiseColors.Lit
        FastMark.EXCUSED -> if (theme == ThemeId.SANDSTONE) RiseColors.Text.copy(alpha = 0.82f) else RiseColors.Sky.copy(alpha = 0.85f)
        else -> null
    }
    val line = when {
        mark == FastMark.FASTED && theme != ThemeId.SANDSTONE -> RiseColors.LitEdge
        fill != null -> fill
        mark == FastMark.MISSED -> RiseColors.Rose
        isToday -> RiseColors.Gold
        else -> RiseColors.Text.copy(alpha = if (editable) 0.45f else 0.18f)
    }
    val state = when (mark) {
        FastMark.FASTED -> L("fasted", "رکھا")
        FastMark.EXCUSED -> L("excused", "عذر")
        FastMark.MISSED -> L("missed", "چھوٹ گیا")
        FastMark.NONE -> L("not logged", "درج نہیں")
    }
    val label = L("Day $day, $state", "$day رمضان، $state") + if (oddNight) L(", odd night", "، طاق رات") else ""
    // Numbers sit inside the mark in the light looks, so they need the colour that reads on it.
    val onFill = when {
        fill == null -> null
        theme == ThemeId.MUSHAF && mark == FastMark.FASTED -> RiseColors.Text
        theme == ThemeId.KASHI && mark == FastMark.FASTED -> RiseColors.Gold
        else -> RiseColors.NightDeep
    }
    Box(
        modifier
            .aspectRatio(if (theme == ThemeId.SANDSTONE) 0.8f else 1f)
            .clip(RoundedCornerShape(2.dp))
            .clickable(enabled = editable, onClick = onClick)
            .semantics(mergeDescendants = true) { contentDescription = label },
        contentAlignment = if (theme == ThemeId.SANDSTONE) Alignment.BottomCenter else Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val width = (if (isToday) 2f else 1f) * density
            val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
                width,
                pathEffect = if (mark == FastMark.NONE && !isToday) androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4 * density, 3 * density)) else null,
            )
            when (theme) {
                ThemeId.SANDSTONE -> {
                    val x0 = w * 0.1f
                    val x1 = w * 0.9f
                    val apex = h * 0.03f
                    val spring = apex + (x1 - x0) * 0.62f
                    val arch = pointedArch(x0, x1, spring, apex, h * 0.97f)
                    drawPath(arch, fill ?: RiseColors.NightDeep)
                    drawPath(arch, line, style = stroke)
                    if (oddNight) drawPath(starPath(w / 2, apex + (spring - apex) * 0.62f, w * 0.085f), if (fill != null) RiseColors.NightDeep else RiseColors.Gold)
                }
                ThemeId.MUSHAF -> {
                    val star = starPath(w / 2, h / 2, w * 0.49f)
                    drawPath(star, fill ?: RiseColors.NightDeep)
                    drawPath(star, line, style = stroke)
                    if (oddNight) drawPath(starPath(w / 2, h * 0.17f, w * 0.06f), RiseColors.Rose)
                }
                ThemeId.KASHI -> {
                    val inset = w * 0.04f
                    val s = w - 2 * inset
                    if (mark == FastMark.FASTED) {
                        drawKashiTile(inset, inset, s, heart = 11.5f, dot = null)
                    } else {
                        drawRect(fill ?: RiseColors.NightDeep, Offset(inset, inset), Size(s, s))
                    }
                    drawRect(line, Offset(inset, inset), Size(s, s), style = stroke)
                    if (oddNight) drawPath(starPath(w / 2, inset + s * 0.15f, w * 0.06f), RiseColors.Dawn)
                }
            }
        }
        Text(
            "$day",
            color = when {
                onFill != null -> onFill
                mark == FastMark.MISSED -> RiseColors.Rose
                editable -> RiseColors.Text
                else -> RiseColors.Muted
            },
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = HeadingFont, fontSize = 15.sp),
            modifier = if (theme == ThemeId.SANDSTONE) Modifier.padding(bottom = 6.dp) else Modifier,
        )
    }
}

@Composable
private fun DayDialog(period: RamadanPeriod, day: Int, current: FastMark, onDismiss: () -> Unit, onPick: (FastMark) -> Unit) {
    val lang = LocalLang.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RiseColors.Card,
        shape = RoundedCornerShape(4.dp),
        title = { Text(L("Day $day · ${Fmt.date(period.dateOf(day), lang)}", "$day رمضان · ${Fmt.date(period.dateOf(day), lang)}"), color = RiseColors.Text, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    FastMark.FASTED to L("I fasted", "روزہ رکھا"),
                    FastMark.EXCUSED to L("Excused (illness, travel, periods)", "عذر (بیماری، سفر، ایام)"),
                    FastMark.MISSED to L("Missed", "چھوٹ گیا"),
                    FastMark.NONE to L("Clear", "صاف کریں"),
                ).forEach { (mark, label) ->
                    Text(
                        label,
                        color = if (mark == current) RiseColors.Gold else RiseColors.Text,
                        fontWeight = if (mark == current) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(2.dp))
                            .background(RiseColors.NightDeep)
                            .border(1.dp, if (mark == current) RiseColors.Gold else RiseColors.Stroke, RoundedCornerShape(2.dp))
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(RiseIcons.Sprout, contentDescription = null, tint = RiseColors.Mint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(L("Qaza (make-up) fasts", "قضا روزے"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
        }
        Text(
            if (owed > 0) L("$owed left to make up. ${log.qazaMadeUp} done. Each one counts — keep going.", "$owed باقی ہیں۔ ${log.qazaMadeUp} مکمل۔ ہر روزہ قیمتی ہے — جاری رکھیں۔")
            else L("All make-up fasts done. MashaAllah!", "تمام قضا روزے مکمل۔ ماشاءاللہ!"),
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
