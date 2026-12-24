package com.ramadanrise.app.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.ads.BannerAd
import com.ramadanrise.app.core.Content
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.TimesEngine
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimetableScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val phase = rememberPhase(s)
    val period = phase.period
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val is24 = LocalIs24.current
    val today = phase.today.date
    val rows = remember(s, period) {
        val cfg = s.timeConfig()
        (1..period.length).map { d -> d to TimesEngine.dayTimes(cfg, period.dateOf(d)) }
    }
    val listState = rememberLazyListState()
    val todayIndex = period.dayOf(today)
    // Rows start at list index 2, so index `todayIndex` is yesterday's row, which slides under the sticky header.
    LaunchedEffect(todayIndex) { if (todayIndex != null && todayIndex > 3) listState.scrollToItem(todayIndex) }

    val nav = LocalNav.current
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        TopBar(L("Ramadan ${period.hijriYear} timetable", "رمضان ${period.hijriYear} کے اوقات"), onBack = { nav.pop() })
        LazyColumn(
            Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(start = Margin, end = Margin, bottom = 24.dp),
        ) {
            item {
                MutedText(
                    L(
                        "${s.city().name.en} · ${s.fiqh.label.en}. Starts ${Fmt.date(period.start, lang, "EEE d MMM yyyy")}; moon sighting may move it by a day (change it in More, under Ramadan dates). Sehri and Iftar include a 1-minute safety margin.",
                        "${s.city().name.ur} · ${s.fiqh.label.ur}۔ آغاز ${Fmt.date(period.start, lang, "EEE d MMM yyyy")}؛ رویتِ ہلال سے ایک دن آگے پیچھے ہو سکتا ہے (مزید ← رمضان کی تاریخیں میں بدلیں)۔ سحری اور افطار میں 1 منٹ احتیاط شامل ہے۔",
                    ),
                    Modifier.padding(bottom = 12.dp),
                )
            }
            stickyHeader {
                Column(Modifier.fillMaxWidth().background(RiseColors.Night)) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                        HeaderCell(L("Day", "روزہ"), 0.7f)
                        HeaderCell(L("Date", "تاریخ"), 1.6f)
                        HeaderCell(L("Sehri", "سحری"), 1.2f)
                        HeaderCell(L("Iftar", "افطار"), 1.2f)
                    }
                    Hairline()
                }
            }
            items(rows, key = { it.first }) { (d, t) ->
                val date = period.dateOf(d)
                val isToday = date == today
                val past = date.isBefore(today)
                Column(Modifier.fillMaxWidth()) {
                    if (d == 1 || d == 11 || d == 21) {
                        Text(
                            Content.ashraTitles[period.ashraOf(d) - 1].str(),
                            color = RiseColors.Text, style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(top = if (d == 1) 12.dp else 24.dp, bottom = 6.dp),
                        )
                        Hairline()
                    }
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                        val c = if (past) RiseColors.Dim else RiseColors.Text
                        val style = if (isToday) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyLarge
                        Row(Modifier.weight(0.7f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Text("$d", color = c, style = style)
                            if (period.isOddLastTenNight(d)) {
                                Spacer(Modifier.width(4.dp))
                                androidx.compose.foundation.Canvas(Modifier.size(9.dp)) { drawPath(starPath(size.width / 2, size.height / 2, size.width / 2), RiseColors.Progress) }
                            }
                        }
                        Text(if (isToday) L("Today", "آج") else Fmt.date(date, lang), color = c, style = style, modifier = Modifier.weight(1.6f), textAlign = TextAlign.Center)
                        Text(Fmt.time(t.sehriEnd, is24), color = c, style = style, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                        Text(Fmt.time(t.iftar, is24), color = c, style = style, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                    }
                    Hairline()
                }
            }
            item {
                MutedText(
                    L(
                        "A star marks the odd nights of the last ten (seek Laylatul Qadr on the night before that fast). Times are worked out offline with the ${s.method().label.en} method.",
                        "ستارہ آخری عشرے کی طاق راتوں کی نشانی ہے (اس روزے سے پہلے والی رات شبِ قدر تلاش کریں)۔ اوقات ${s.method().label.ur} طریقے سے آف لائن نکالے گئے ہیں۔",
                    ),
                    Modifier.padding(top = 12.dp),
                )
            }
        }
        MainAction(L("Share the timetable", "اوقات شیئر کریں")) {
            ShareCards.share(
                ctx, ShareCards.timetable(ctx, s, period, is24), "ramadan-${period.hijriYear}-timetable",
                if (lang == Lang.UR) "رمضان ${period.hijriYear} سحری و افطار کے اوقات، ${s.city().name.ur}" else "Ramadan ${period.hijriYear} Sehri and Iftar timetable, ${s.city().name.en}",
            )
        }
        BannerAd()
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.HeaderCell(text: String, weight: Float) {
    Text(text, color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(weight), textAlign = TextAlign.Center)
}
