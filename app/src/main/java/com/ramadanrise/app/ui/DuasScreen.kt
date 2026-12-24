package com.ramadanrise.app.ui

import android.content.Intent
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import com.ramadanrise.app.core.Lang
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.em
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.core.Dua
import com.ramadanrise.app.core.DuaCat
import com.ramadanrise.app.core.Duas
import com.ramadanrise.app.core.Habit
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards
import java.time.ZoneId

private const val FAVOURITES = "FAV"

@Composable
fun DuasScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val favs by Repo.favDuas.collectAsStateWithLifecycle()
    val counts by Repo.duaCounts.collectAsStateWithLifecycle()
    val book by Repo.book.collectAsStateWithLifecycle()
    val nav = LocalNav.current
    val clock = LocalClock.current
    val today = zonedNow(clock.value, ZoneId.of(s.timeConfig().city.zone)).toLocalDate()
    var filter by rememberSaveable { mutableIntStateOf(-1) } // -1 all, -2 favourites, else DuaCat ordinal
    val list = when (filter) {
        -1 -> Duas.all
        -2 -> Duas.all.filter { it.id in favs }
        else -> Duas.inCat(DuaCat.entries[filter])
    }
    Column(Modifier.fillMaxSize()) {
        TabHeader(L("Duas & adhkar", "دعائیں اور اذکار"), subtitle = L("${Duas.all.size} duas with their virtues and sources", "${Duas.all.size} دعائیں، فضیلت اور حوالوں کے ساتھ"))
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Box(Modifier.padding(horizontal = 16.dp)) { DuaOfDayCard(today, book, counts) } }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item { TagChip(L("All", "سب"), filter == -1, { filter = -1 }) }
                    item { TagChip(L("Saved", "محفوظ"), filter == -2, { filter = -2 }) }
                    items(DuaCat.entries) { c -> TagChip(c.label.str(), filter == c.ordinal, { filter = c.ordinal }) }
                }
            }
            if (list.isEmpty()) {
                item {
                    Hint(
                        L("Tap the heart on any dua to keep it here.", "کسی بھی دعا پر دل کا نشان دبائیں تاکہ وہ یہاں محفوظ ہو جائے۔"),
                        Modifier.fillMaxWidth().padding(24.dp),
                    )
                }
            }
            items(list, key = { it.id }) { d ->
                Box(Modifier.padding(horizontal = 16.dp)) {
                    DuaRow(d, d.id in favs, counts[d.id] ?: 0) { nav.open(Page.DUA, d.id) }
                }
            }
        }
    }
}

@Composable
private fun DuaRow(d: Dua, fav: Boolean, count: Int, onClick: () -> Unit) {
    RiseCard(onClick = onClick, padding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(d.cat.icon, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(d.title.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(d.cat.label.str() + if (count > 0) L(" · recited $count×", " · $count بار پڑھی") else "", color = RiseColors.Dim, style = MaterialTheme.typography.labelMedium)
            }
            IconButton(onClick = { Repo.toggleFavDua(d.id) }) {
                Icon(
                    if (fav) RiseIcons.HeartFilled else RiseIcons.Heart,
                    contentDescription = if (fav) L("Saved", "محفوظ") else L("Save", "محفوظ کریں"),
                    tint = if (fav) RiseColors.Rose else RiseColors.Muted,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        d.virtue?.let {
            Spacer(Modifier.height(6.dp))
            Text(it.str(), color = RiseColors.Gold.copy(alpha = 0.95f), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}
/** One dua in a mihrab under a hanging lamp: Arabic, transliteration, meaning in both languages, its virtue and source. */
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

    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().height(58.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { nav.pop() }) {
                Icon(RiseIcons.Back, contentDescription = L("Back", "واپس"), tint = RiseColors.Text, modifier = Modifier.size(24.dp))
            }
            Eyebrow(if (isToday) L("Dua of the day", "آج کی دعا") else d.cat.label.str(), Modifier.weight(1f), align = TextAlign.Center)
            IconButton(onClick = { Repo.toggleFavDua(d.id) }) {
                Icon(if (fav) RiseIcons.HeartFilled else RiseIcons.Heart, if (fav) L("Saved", "محفوظ") else L("Save", "محفوظ کریں"), tint = if (fav) RiseColors.Rose else RiseColors.Text, modifier = Modifier.size(22.dp))
            }
            IconButton(onClick = { nav.open(Page.SHARE, "dua:${d.id}") }) {
                Icon(RiseIcons.Share, L("Share", "شیئر"), tint = RiseColors.Text, modifier = Modifier.size(22.dp))
            }
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(d.title.str(), color = RiseColors.Text, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            item {
                ArchHero(lamp = true) {
                    ArabicText(d.arabic, size = if (d.arabic.length > 220) 21 else if (d.arabic.length > 120) 23 else 26)
                    Spacer(Modifier.height(10.dp))
                    Eyebrow(d.source.str(), align = TextAlign.Center)
                }
            }
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                    Text(d.transliteration, color = RiseColors.Dim, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = AlegreyaSans, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic, lineHeight = 1.35.em), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    Text(d.meaning.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                    // The other language too: Urdu readers often want the English, and English readers the Urdu.
                    val other = if (lang == Lang.UR) d.meaning.en else d.meaning.ur
                    if (other.isNotBlank() && other != d.meaning.str()) {
                        Spacer(Modifier.height(6.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides if (lang == Lang.UR) LayoutDirection.Ltr else LayoutDirection.Rtl) {
                            Text(
                                other,
                                color = RiseColors.Dim,
                                style = if (lang == Lang.UR) MaterialTheme.typography.bodyMedium.copy(fontFamily = AlegreyaSans, lineHeight = 1.35.em)
                                else MaterialTheme.typography.bodyMedium.copy(fontFamily = Gulzar, fontSize = 15.sp, lineHeight = 1.95.em),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
            d.virtue?.let { v ->
                item {
                    RiseCard(padding = 14.dp) {
                        Eyebrow(L("Its virtue", "فضیلت"), Modifier.fillMaxWidth(), align = TextAlign.Center)
                        Spacer(Modifier.height(4.dp))
                        Text(v.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
            d.whenTo?.let { w -> item { InfoCard(RiseIcons.Alarm, L("When to read", "کب پڑھیں"), w.str(), RiseColors.Sky) } }
            item {
                RiseCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(RiseIcons.Book, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(L("Source", "حوالہ"), color = RiseColors.Dim, style = MaterialTheme.typography.labelLarge)
                            Text(d.source.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium)
                        }
                        d.link?.let { url ->
                            Row(
                                Modifier.clip(RoundedCornerShape(2.dp)).clickable {
                                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                }.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(L("Read", "پڑھیں"), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Icon(RiseIcons.Forward, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    d.note?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it.str(), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (d.count > 1) {
                item { Counter(d.count, tally, onTap = { tally++ ; view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }, onReset = { tally = 0 }) }
            }
            item {
                val total = counts[d.id] ?: 0
                val doneToday = isToday && book.has(today, Habit.DUA)
                Text(
                    when {
                        doneToday -> L("Recited today · $total× in total", "آج پڑھ لی · کل $total بار")
                        total > 0 -> L("Recited $total× in total", "کل $total بار پڑھی")
                        else -> L("Recite it now and log it — it counts towards your dua badges.", "ابھی پڑھیں اور درج کریں — یہ آپ کے دعا بیجز میں شمار ہوگی۔")
                    },
                    color = if (doneToday) RiseColors.Mint else RiseColors.Dim, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(L("Share", "شیئر"), {
                ShareCards.shareText(
                    ctx,
                    buildString {
                        append(d.title.get(lang)).append("\n\n").append(d.arabic).append("\n\n").append(d.transliteration).append("\n\n").append(d.meaning.get(lang))
                        d.virtue?.let { append("\n\n").append(it.get(lang)) }
                        append("\n— ").append(d.source.get(lang))
                    },
                )
            }, Modifier.weight(1f), icon = RiseIcons.Share)
            GoldButton(L("I recited it", "میں نے پڑھ لی"), {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                nav.celebrate(Repo.reciteDua(d.id, today))
                tally = 0
            }, Modifier.weight(1.6f), icon = RiseIcons.Check)
        }
    }
}

@Composable
private fun InfoCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String, accent: Color) {
    RiseCard {
        Row {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, color = accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(body, color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
@Composable
private fun Counter(target: Int, value: Int, onTap: () -> Unit, onReset: () -> Unit) {
    val progress by animateFloatAsState((value % (target + 1)) / target.toFloat(), label = "count")
    RiseCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L("Count as you recite", "پڑھتے ہوئے گنیں"), color = RiseColors.Text, style = MaterialTheme.typography.titleMedium)
                Hint(L("Recite $target times. Tap the circle each time.", "$target بار پڑھیں۔ ہر بار دائرہ دبائیں۔"))
                if (value > 0) {
                    Text(L("Reset", "دوبارہ"), color = RiseColors.Gold, modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(3.dp)).clickable(onClick = onReset).padding(4.dp))
                }
            }
            Box(
                Modifier.size(96.dp).clip(CircleShape).background(RiseColors.NightDeep).clickable(onClick = onTap),
                contentAlignment = Alignment.Center,
            ) {
                Ring(if (value >= target) 1f else progress, if (value >= target) RiseColors.Mint else RiseColors.Gold, size = 96.dp, stroke = 7.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$value", color = RiseColors.Text, style = CountdownStyle.copy(fontSize = 28.sp))
                        Text("/ $target", color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        if (value >= target) {
            Spacer(Modifier.height(8.dp))
            Text(L("Done — MashaAllah! Tap “I recited it” to log it.", "مکمل — ماشاءاللہ! درج کرنے کے لیے ”میں نے پڑھ لی“ دبائیں۔"), color = RiseColors.Mint, style = MaterialTheme.typography.labelLarge)
        }
    }
}
