package com.ramadanrise.app.ui

import android.content.Intent
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.Content
import com.ramadanrise.app.core.Dua
import com.ramadanrise.app.core.DuaCat
import com.ramadanrise.app.core.Duas
import com.ramadanrise.app.core.Habit
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.PhaseKind
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards
import java.time.ZoneId

/** Every dua, grouped by when it is read. Today's duas come first. */
@Composable
fun DuasScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val favs by Repo.favDuas.collectAsStateWithLifecycle()
    val counts by Repo.duaCounts.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val phase = rememberPhase(s)
    val today = phase.today.date
    val ofTheDay = Duas.ofTheDay(today)
    val calDay = phase.period.dayOf(today)
    val oddNight = phase.kind == PhaseKind.NIGHT && phase.day != null && phase.period.isOddLastTenNight(phase.day)

    @Composable
    fun row(d: Dua, sub: String? = null) {
        val n = counts[d.id] ?: 0
        LinkRow(d.title.str(), { nav.open(Page.DUA, d.id) }, sub = sub ?: if (n > 0) L("Recited $n times", "$n بار پڑھی") else null)
    }

    PageFrame(L("Duas", "دعائیں")) {
        item {
            Section(L("For today", "آج کے لیے"), top = 0.dp) {
                row(ofTheDay, L("Dua of the day", "آج کی دعا"))
                if (oddNight) Duas.byId("laylatul_qadr")?.let { row(it, L("Tonight may be Laylatul Qadr", "آج کی رات شبِ قدر ہو سکتی ہے")) }
                if (calDay != null) {
                    val ashra = phase.period.ashraOf(calDay)
                    Duas.byId(Content.ashraDuaId(ashra))?.let { row(it, Content.ashraTitles[ashra - 1].str()) }
                }
            }
        }
        val saved = Duas.all.filter { it.id in favs }
        if (saved.isNotEmpty()) {
            item { Section(L("Saved", "محفوظ"), top = 20.dp) { saved.forEach { row(it) } } }
        }
        DuaCat.entries.forEach { c ->
            item { Section(c.label.str(), top = 20.dp) { Duas.inCat(c).forEach { row(it) } } }
        }
    }
}

/** One dua: Arabic, transliteration, meaning in both languages, its virtue and source. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DuaDetailScreen(id: String) {
    val d = Duas.byId(id) ?: Duas.all.first()
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val view = LocalView.current
    val s by Repo.settings.collectAsStateWithLifecycle()
    val favs by Repo.favDuas.collectAsStateWithLifecycle()
    val counts by Repo.duaCounts.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val clock = LocalClock.current
    val today = zonedNow(clock.value, ZoneId.of(s.timeConfig().city.zone)).toLocalDate()
    val isToday = Duas.ofTheDay(today).id == d.id
    var tally by rememberSaveable(d.id) { mutableIntStateOf(0) }
    val fav = d.id in favs
    val lang = LocalLang.current
    val counting = d.count > 1 && tally < d.count

    fun recite() {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        nav.celebrate(Repo.reciteDua(d.id, today))
        tally = 0
    }

    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TopBar(d.title.str(), onBack = { nav.pop() }) {
            Link(if (fav) L("Saved", "محفوظ ہے") else L("Save", "محفوظ کریں"), { Repo.toggleFavDua(d.id) }, chevron = false)
            Link(L("Share", "شیئر"), { nav.open(Page.SHARE, "dua:${d.id}") }, chevron = false)
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = Margin, end = Margin, top = 4.dp, bottom = 32.dp),
        ) {
            item { MutedText(if (isToday) L("Dua of the day", "آج کی دعا") else d.cat.label.str()) }
            item {
                Column(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp)) {
                    ArabicText(d.arabic, size = if (d.arabic.length > 220) 22 else if (d.arabic.length > 120) 24 else 27)
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Text(
                        d.transliteration, color = RiseColors.Muted,
                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = BodyFont, fontStyle = FontStyle.Italic, lineHeight = 1.4.em),
                    )
                    BodyText(d.meaning.str(), Modifier.padding(top = 12.dp))
                    // The other language too: Urdu readers often want the English, and English readers the Urdu.
                    val other = if (lang == Lang.UR) d.meaning.en else d.meaning.ur
                    if (other.isNotBlank() && other != d.meaning.str()) {
                        CompositionLocalProvider(LocalLayoutDirection provides if (lang == Lang.UR) LayoutDirection.Ltr else LayoutDirection.Rtl) {
                            Text(
                                other,
                                color = RiseColors.Muted,
                                style = if (lang == Lang.UR) MaterialTheme.typography.bodyLarge.copy(fontFamily = BodyFont, lineHeight = 1.4.em)
                                else typographyFor(Lang.UR).bodyLarge,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            )
                        }
                    }
                }
            }
            d.virtue?.let { v -> item { Block(L("Its virtue", "فضیلت"), top = 28.dp) { BodyText(v.str()) } } }
            d.whenTo?.let { w -> item { Block(L("When to read", "کب پڑھیں")) { BodyText(w.str()) } } }
            item {
                Block(L("Source", "حوالہ")) {
                    BodyText(d.source.str())
                    d.note?.let { MutedText(it.str(), Modifier.padding(top = 6.dp)) }
                    d.link?.let { url ->
                        Link(L("Read it at the source", "اصل ماخذ میں پڑھیں"), {
                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        })
                    }
                }
            }
            item {
                val total = counts[d.id] ?: 0
                val doneToday = isToday && book.has(today, Habit.DUA)
                Block(L("Your record", "آپ کا ریکارڈ")) {
                    MutedText(
                        when {
                            doneToday -> L("Recited today. $total times in total.", "آج پڑھ لی۔ کل $total بار۔")
                            total > 0 -> L("Recited $total times in total.", "کل $total بار پڑھی۔")
                            else -> L("Recite it, then tap the button below. It counts towards your dua badges.", "پڑھیں، پھر نیچے کا بٹن دبائیں۔ یہ آپ کے دعا بیجز میں شمار ہوگی۔")
                        },
                    )
                    if (d.count > 1) {
                        MutedText(
                            L("Recite it ${d.count} times. The button counts for you: $tally of ${d.count}.", "اسے ${d.count} بار پڑھیں۔ بٹن آپ کے لیے گنتا ہے: ${d.count} میں سے $tally۔"),
                            Modifier.padding(top = 6.dp),
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                            if (tally > 0) Link(L("Start the count again", "گنتی دوبارہ شروع کریں"), { tally = 0 }, chevron = false)
                            if (counting) Link(L("Log it without counting", "گنے بغیر درج کریں"), { recite() }, chevron = false)
                        }
                    }
                    Link(L("Share as text", "متن کے طور پر شیئر کریں"), {
                        ShareCards.shareText(
                            ctx,
                            buildString {
                                append(d.title.get(lang)).append("\n\n").append(d.arabic).append("\n\n").append(d.transliteration).append("\n\n").append(d.meaning.get(lang))
                                d.virtue?.let { append("\n\n").append(it.get(lang)) }
                                append("\n— ").append(d.source.get(lang))
                            },
                        )
                    })
                }
            }
        }
        MainAction(
            if (counting) L("Count one · $tally of ${d.count}", "ایک گنیں · ${d.count} میں سے $tally") else L("I recited it", "میں نے پڑھ لی"),
        ) {
            if (counting) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                tally++
            } else {
                recite()
            }
        }
    }
}
