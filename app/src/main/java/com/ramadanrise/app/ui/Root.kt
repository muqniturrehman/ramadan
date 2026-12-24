package com.ramadanrise.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.ads.Ads
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.data.Celebration
import com.ramadanrise.app.data.Repo

enum class Tab { TODAY, PRAYERS, DUAS, JOURNEY, MORE }

enum class Page {
    DUAS, TASBEEH, QIBLA, ZAKAT, FITRANA, ALARMS, SETTINGS, CITY, GOALS, PRIVACY,
    DUA, TIMETABLE, NOTIFICATIONS, CERTIFICATES, SHARE, QAZA, TEST_MODE, GROUPS, GROUP,
}

/** A page plus its argument (the dua id, what to share...). */
data class Route(val page: Page, val arg: String = "")

/** Navigation and celebration hooks available to every screen. */
class Nav(
    val open: (Page, String) -> Unit,
    val pop: () -> Unit,
    val goTab: (Tab) -> Unit,
    val celebrate: (Celebration?) -> Unit,
) {
    fun push(p: Page) = open(p, "")
}

val LocalNav = staticCompositionLocalOf<Nav> { error("Nav not provided") }

private val pagesWithInterstitial = setOf(Page.ZAKAT, Page.FITRANA, Page.QIBLA)

/** [clockOverride], [startTab] and [startPages] exist for screenshot tests. */
@Composable
fun RiseRoot(
    is24: Boolean,
    clockOverride: State<Long>? = null,
    startTab: Tab = Tab.TODAY,
    startPages: List<Route> = emptyList(),
) {
    val settings by Repo.settings.collectAsStateWithLifecycle()
    val clock = clockOverride ?: rememberClock()
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(startTab) }
    val stack: SnapshotStateList<Route> = rememberSaveable(
        saver = listSaver(
            save = { it.map { r -> r.page.name + "|" + r.arg } },
            restore = { saved ->
                mutableStateListOf(*saved.mapNotNull { e -> Page.entries.firstOrNull { it.name == e.substringBefore('|') }?.let { Route(it, e.substringAfter('|', "")) } }.toTypedArray())
            },
        ),
    ) { mutableStateListOf(*startPages.toTypedArray()) }
    var celebration by remember { mutableStateOf<Celebration?>(null) }

    val nav = remember {
        Nav(
            open = { p, arg ->
                if (p == Page.DUAS) {
                    stack.clear()
                    tab = Tab.DUAS
                } else if (stack.lastOrNull() != Route(p, arg)) {
                    stack.add(Route(p, arg))
                }
            },
            pop = {
                if (stack.isNotEmpty()) {
                    val left = stack.removeAt(stack.lastIndex)
                    if (left.page in pagesWithInterstitial) (ctx as? Activity)?.let { Ads.maybeShowInterstitial(it) }
                }
            },
            goTab = { t -> stack.clear(); tab = t },
            celebrate = { c -> celebration = c },
        )
    }

    // Screens that notifications ask for.
    val link by DeepLink.pending.collectAsStateWithLifecycle()
    LaunchedEffect(link, settings.onboardingDone) {
        val l = link ?: return@LaunchedEffect
        if (!settings.onboardingDone) return@LaunchedEffect
        when {
            l == "PRAYERS" -> nav.goTab(Tab.PRAYERS)
            l == "TASBEEH" -> { stack.clear(); stack.add(Route(Page.TASBEEH)) }
            l.startsWith("DUA:") -> { stack.clear(); tab = Tab.DUAS; stack.add(Route(Page.DUA, l.removePrefix("DUA:"))) }
            l == "NOTIFICATIONS" -> { stack.clear(); stack.add(Route(Page.NOTIFICATIONS)) }
        }
        DeepLink.pending.value = null
    }

    // A new look rebuilds everything below, so nothing keeps a colour from the old one.
    key(settings.theme) {
    RiseTheme(settings.lang, settings.theme) {
    CompositionLocalProvider(
        LocalLang provides settings.lang,
        LocalIs24 provides is24,
        LocalClock provides clock,
        LocalNav provides nav,
        LocalLayoutDirection provides if (settings.lang == Lang.UR) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        Box(Modifier.fillMaxSize().background(RiseColors.Night)) {
            if (!settings.onboardingDone) {
                OnboardingScreen()
                return@Box
            }
            BackHandler(enabled = stack.isNotEmpty() || tab != Tab.TODAY) {
                if (stack.isNotEmpty()) nav.pop() else tab = Tab.TODAY
            }
            val route = stack.lastOrNull()
            if (route != null) {
                when (route.page) {
                    Page.DUAS -> Unit
                    Page.DUA -> DuaDetailScreen(route.arg)
                    Page.TASBEEH -> TasbeehScreen()
                    Page.QIBLA -> QiblaScreen()
                    Page.ZAKAT -> ZakatScreen()
                    Page.FITRANA -> FitranaScreen()
                    Page.ALARMS -> AlarmCheckScreen()
                    Page.SETTINGS -> SettingsScreen()
                    Page.CITY -> CityPickerScreen(onDone = { nav.pop() })
                    Page.GOALS -> GoalsScreen()
                    Page.PRIVACY -> PrivacyScreen()
                    Page.TIMETABLE -> TimetableScreen()
                    Page.NOTIFICATIONS -> NotificationSettingsScreen()
                    Page.CERTIFICATES -> CertificatesScreen()
                    Page.GROUPS -> GroupsScreen()
                    Page.GROUP -> GroupBoardScreen(route.arg)
                    Page.SHARE -> SharePreviewScreen(route.arg)
                    Page.QAZA -> QazaScreen()
                    Page.TEST_MODE -> TestModeScreen()
                }
            } else {
                Scaffold(
                    containerColor = Color.Transparent,
                    bottomBar = { RiseNavBar(tab) { tab = it } },
                ) { pad ->
                    Box(Modifier.fillMaxSize().padding(bottom = pad.calculateBottomPadding())) {
                        when (tab) {
                            Tab.TODAY -> TodayScreen()
                            Tab.PRAYERS -> PrayersScreen()
                            Tab.DUAS -> DuasScreen()
                            Tab.JOURNEY -> JourneyScreen()
                            Tab.MORE -> MoreScreen()
                        }
                    }
                }
            }
            celebration?.let { c -> CelebrationDialog(c) { celebration = null } }
        }
    }
    }
    }
}

/** The tab bar: a dark stone band under a marble and a gold rule; the open tab is lit gold with a small diamond. */
@Composable
private fun RiseNavBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val items = listOf(
        Triple(Tab.TODAY, RiseIcons.Crescent, L("Today", "آج")),
        Triple(Tab.PRAYERS, RiseIcons.Dome, L("Prayers", "نماز")),
        Triple(Tab.DUAS, RiseIcons.Book, L("Duas", "دعائیں")),
        Triple(Tab.JOURNEY, RiseIcons.Lamp, L("Journey", "سفر")),
        Triple(Tab.MORE, RiseIcons.Dots, L("More", "مزید")),
    )
    Column(Modifier.fillMaxWidth().background(RiseColors.NightDeep)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(RiseColors.Text.copy(alpha = 0.32f)))
        Spacer(Modifier.height(2.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(RiseColors.Gold.copy(alpha = 0.4f)))
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(62.dp)
                .selectableGroup(),
        ) {
            items.forEach { (t, icon, label) ->
                val on = selected == t
                val tint = if (on) RiseColors.Gold else RiseColors.Dim
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(selected = on, onClick = { onSelect(t) }, role = Role.Tab),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Canvas(Modifier.size(width = 10.dp, height = 7.dp)) {
                        if (on) drawPath(diamondPath(Offset(size.width / 2, 0f), 3.5.dp.toPx()), RiseColors.Gold)
                    }
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(23.dp))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        label,
                        color = tint,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** A celebration as a lit niche: an arched panel with the deed's icon in a medal, then the badges it unlocked. */
@Composable
fun CelebrationDialog(c: Celebration, onDismiss: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(if (shown) 1f else 0.6f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "pop")
    val arch = remember { ArchTopShape(rise = 46.dp) }
    Dialog(onDismissRequest = onDismiss) {
        Box(contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(arch)
                    .background(RiseColors.NightDeep)
                    .border(1.5.dp, RiseColors.Gold.copy(alpha = if (c.big) 0.95f else 0.7f), arch)
                    .padding(start = 22.dp, end = 22.dp, top = 30.dp, bottom = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Medallion(glyph(c.emoji), RiseColors.Gold, Modifier.scale(scale), size = 76.dp)
                Spacer(Modifier.height(10.dp))
                Text(c.title.str(), style = MaterialTheme.typography.headlineSmall, color = RiseColors.Text, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(c.message.str(), style = MaterialTheme.typography.bodyLarge, color = RiseColors.Dim, textAlign = TextAlign.Center)
                if (c.streak > 1) {
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(RiseIcons.Flame, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(L("${c.streak}-day streak", "${c.streak} دن کا تسلسل"), color = RiseColors.Gold, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                }
                c.badges.forEach { u ->
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(2.dp)).background(RiseColors.Card).inlay(tierColor(u.tier).copy(alpha = 0.55f), inset = 3.dp).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Medallion(u.badge.icon, tierColor(u.tier), size = 50.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(L("Badge unlocked · ", "بیج حاصل · ") + u.tier.label.str(), color = tierColor(u.tier), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text(u.badge.title.str(), color = RiseColors.Text, style = MaterialTheme.typography.titleMedium)
                            Text(u.badge.measure.str(), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                val nav = LocalNav.current
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    c.badges.lastOrNull()?.let { u ->
                        GhostButton(L("Share", "شیئر"), {
                            onDismiss()
                            nav.open(Page.SHARE, "badge:${u.badge.id}:${u.tier.ordinal}")
                        }, icon = RiseIcons.Share)
                    }
                    GoldButton(L("Keep rising", "آگے بڑھیں"), onDismiss)
                }
            }
            if (c.big) Confetti(Modifier.matchParentSize())
        }
    }
}
