package com.ramadanrise.app.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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
        TopBar(L("Ramadan ${period.hijriYear} timetable", "رمضان ${period.hijriYear} کے اوقات"), onBack = { nav.pop() }) {
            IconButton(onClick = {
                ShareCards.share(
                    ctx, ShareCards.timetable(ctx, s, period, is24), "ramadan-${period.hijriYear}-timetable",
                    if (lang == Lang.UR) "رمضان ${period.hijriYear} سحری و افطار کے اوقات — ${s.city().name.ur}" else "Ramadan ${period.hijriYear} Sehri & Iftar timetable — ${s.city().name.en}",
                )
            }) { Icon(Icons.Filled.Share, contentDescription = L("Share timetable", "اوقات شیئر کریں"), tint = RiseColors.Gold) }
        }
        LazyColumn(
            Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                RiseCard(padding = 14.dp) {
                    Text("${s.city().name.str()} · ${s.fiqh.label.str()}", color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                    Text(
                        L(
                            "Starts ${Fmt.date(period.start, lang, "EEE d MMM yyyy")} (moon sighting may shift it by a day — fix it in Settings). Sehri and Iftar include a 1-minute safety margin.",
                            "آغاز ${Fmt.date(period.start, lang, "EEE d MMM yyyy")} (رویتِ ہلال سے ایک دن آگے پیچھے ہو سکتا ہے — سیٹنگز میں درست کریں)۔ سحری اور افطار میں 1 منٹ احتیاط شامل ہے۔",
                        ),
                        color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            stickyHeader {
                Row(Modifier.fillMaxWidth().background(RiseColors.Night).padding(horizontal = 12.dp, vertical = 8.dp)) {
                    HeaderCell(L("Day", "روزہ"), 0.7f)
                    HeaderCell(L("Date", "تاریخ"), 1.6f)
                    HeaderCell(L("Sehri", "سحری"), 1.2f)
                    HeaderCell(L("Iftar", "افطار"), 1.2f)
                }
            }
            items(rows, key = { it.first }) { (d, t) ->
                val date = period.dateOf(d)
                val isToday = date == today
                if (d == 1 || d == 11 || d == 21) {
                    Text(
                        Content.ashraTitles[period.ashraOf(d) - 1].str(),
                        color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = if (d == 1) 0.dp else 10.dp, bottom = 2.dp, start = 4.dp),
                    )
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            when {
                                isToday -> RiseColors.CardHigh
                                date.isBefore(today) -> RiseColors.Card.copy(alpha = 0.5f)
                                else -> RiseColors.Card
                            },
                        )
                        .then(if (isToday) Modifier.border(1.5.dp, RiseColors.Gold, RoundedCornerShape(3.dp)) else Modifier)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val c = if (date.isBefore(today)) RiseColors.Muted else RiseColors.Text
                    Row(Modifier.weight(0.7f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Text("$d", color = c, style = MaterialTheme.typography.titleMedium.copy(fontFamily = HeadingFont))
                        if (period.isOddLastTenNight(d)) {
                            Spacer(Modifier.width(4.dp))
                            androidx.compose.foundation.Canvas(Modifier.size(9.dp)) { drawPath(starPath(size.width / 2, size.height / 2, size.width / 2), RiseColors.Gold) }
                        }
                    }
                    Text(Fmt.date(date, lang), color = c, modifier = Modifier.weight(1.6f), textAlign = TextAlign.Center)
                    Text(Fmt.time(t.sehriEnd, is24), color = c, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                    Text(Fmt.time(t.iftar, is24), color = if (date.isBefore(today)) RiseColors.Muted else RiseColors.Gold, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1.2f), textAlign = TextAlign.Center)
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                Text(
                    L(
                        "A gold star marks the odd nights of the last ten (seek Laylatul Qadr on the night before that fast). Times are calculated offline with the ${s.method().label.en} method.",
                        "سنہری ستارہ آخری عشرے کی طاق راتوں کی نشانی ہے (اس روزے سے پہلے والی رات شبِ قدر تلاش کریں)۔ اوقات ${s.method().label.ur} طریقے سے آف لائن نکالے گئے ہیں۔",
                    ),
                    color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        BannerAd()
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.HeaderCell(text: String, weight: Float) {
    Text(text, color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(weight), textAlign = TextAlign.Center)
}

/** Spacer helper so rows line up in RTL too. */
@Composable
fun HSpace(w: Int) = Spacer(Modifier.width(w.dp))

@Composable
fun Dot(color: Color) = Spacer(Modifier.width(10.dp).height(10.dp).clip(RoundedCornerShape(2.dp)).background(color))
