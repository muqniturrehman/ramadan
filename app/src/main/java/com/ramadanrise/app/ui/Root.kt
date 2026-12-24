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

/** Four tabs, each with an icon and a label. Everything else is a page inside one of them. */
enum class Tab { TODAY, PRAYERS, JOURNEY, MORE }

enum class Page {
    DUAS, DUA, TASBEEH, QIBLA, ZAKAT, FITRANA, ALARMS, CITY, GOALS, PRIVACY, TIMETABLE, NOTIFICATIONS,
    CERTIFICATES, SHARE, QAZA, TEST_MODE, GROUPS, GROUP,
    /** Settings, one small page each. */
    LOCATION, DATES, LANGUAGE, LOOK,
    /** Before Ramadan: the checklist behind "Get ready". */
    PREP,
    BADGES,
    /** Journey's "Edit a day": every fast of the month. */
    FASTS,
    /** Prayers on earlier days, with the totals. */
    EARLIER,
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
                if (stack.lastOrNull() != Route(p, arg)) stack.add(Route(p, arg))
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
            l.startsWith("DUA:") -> { stack.clear(); tab = Tab.MORE; stack.add(Route(Page.DUAS)); stack.add(Route(Page.DUA, l.removePrefix("DUA:"))) }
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
                    Page.DUAS -> DuasScreen()
                    Page.DUA -> DuaDetailScreen(route.arg)
                    Page.TASBEEH -> TasbeehScreen()
                    Page.QIBLA -> QiblaScreen()
                    Page.ZAKAT -> ZakatScreen()
                    Page.FITRANA -> FitranaScreen()
                    Page.ALARMS -> AlarmCheckScreen()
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
                    Page.LOCATION -> LocationScreen()
                    Page.DATES -> DatesScreen()
                    Page.LANGUAGE -> LanguageScreen()
                    Page.LOOK -> LookScreen()
                    Page.PREP -> PrepScreen()
                    Page.BADGES -> BadgesScreen()
                    Page.FASTS -> FastsScreen()
                    Page.EARLIER -> EarlierDaysScreen()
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

/** The tab bar: four tabs, each an icon over its label. The open tab is in the tap colour, the rest muted. */
@Composable
private fun RiseNavBar(selected: Tab, onSelect: (Tab) -> Unit) {
    val items = listOf(
        Triple(Tab.TODAY, RiseIcons.TabToday, L("Today", "آج")),
        Triple(Tab.PRAYERS, RiseIcons.TabPrayers, L("Prayers", "نماز")),
        Triple(Tab.JOURNEY, RiseIcons.TabJourney, L("Journey", "سفر")),
        Triple(Tab.MORE, RiseIcons.TabMore, L("More", "مزید")),
    )
    Column(Modifier.fillMaxWidth().background(RiseColors.Nav)) {
        Hairline()
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 12.dp)
                .selectableGroup(),
        ) {
            items.forEach { (t, icon, label) ->
                val on = selected == t
                val tint = if (on) RiseColors.Tap else RiseColors.Dim
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .selectable(selected = on, onClick = { onSelect(t) }, role = Role.Tab)
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(
                        label,
                        color = tint,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (on) textFontsFor(LocalLang.current).semi else FontWeight.Normal,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** A plain dialog: what happened, any badge it unlocked, one button and, for a badge, a Share link. */
@Composable
fun CelebrationDialog(c: Celebration, onDismiss: () -> Unit) {
    val nav = LocalNav.current
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(RiseColors.Sheet)
                .padding(24.dp),
        ) {
            TitleText(c.title.str())
            Spacer(Modifier.height(6.dp))
            MutedText(c.message.str())
            if (c.streak > 1) {
                Spacer(Modifier.height(10.dp))
                BodyText(L("${c.streak}-day streak", "${c.streak} دن کا سلسلہ"))
            }
            c.badges.forEach { u ->
                Spacer(Modifier.height(14.dp))
                Hairline()
                Spacer(Modifier.height(12.dp))
                BodyText(L("New badge: ", "نیا بیج: ") + u.badge.title.str() + " · " + u.tier.label.str())
                MutedText(u.badge.measure.str())
            }
            Spacer(Modifier.height(22.dp))
            RiseButton(L("Keep rising", "آگے بڑھیں"), onDismiss)
            c.badges.lastOrNull()?.let { u ->
                Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) {
                    Link(L("Share this badge", "یہ بیج شیئر کریں"), {
                        onDismiss()
                        nav.open(Page.SHARE, "badge:${u.badge.id}:${u.tier.ordinal}")
                    })
                }
            }
        }
    }
}
