package com.ramadanrise.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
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
    DUA, TIMETABLE, NOTIFICATIONS, CERTIFICATES, SHARE, QAZA, TEST_MODE,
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

    CompositionLocalProvider(
        LocalLang provides settings.lang,
        LocalIs24 provides is24,
        LocalClock provides clock,
        LocalNav provides nav,
        LocalLayoutDirection provides if (settings.lang == Lang.UR) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        Box(Modifier.fillMaxSize().background(RiseColors.background)) {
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

@Composable
private fun RiseNavBar(selected: Tab, onSelect: (Tab) -> Unit) {
    NavigationBar(containerColor = RiseColors.NightDeep, tonalElevation = 0.dp) {
        val items = listOf(
            Triple(Tab.TODAY, RiseIcons.Crescent, L("Today", "آج")),
            Triple(Tab.PRAYERS, RiseIcons.Mosque, L("Prayers", "نماز")),
            Triple(Tab.DUAS, RiseIcons.Book, L("Duas", "دعائیں")),
            Triple(Tab.JOURNEY, RiseIcons.Medal, L("Journey", "سفر")),
            Triple(Tab.MORE, RiseIcons.Grid, L("More", "مزید")),
        )
        items.forEach { (t, icon, label) ->
            NavigationBarItem(
                selected = selected == t,
                onClick = { onSelect(t) },
                icon = { Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp)) },
                label = { Text(label, maxLines = 1, fontWeight = if (selected == t) FontWeight.Bold else FontWeight.Medium) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = RiseColors.Night,
                    selectedTextColor = RiseColors.Gold,
                    indicatorColor = RiseColors.Gold,
                    unselectedIconColor = RiseColors.Dim,
                    unselectedTextColor = RiseColors.Dim,
                ),
            )
        }
    }
}

@Composable
fun CelebrationDialog(c: Celebration, onDismiss: () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(if (shown) 1f else 0.4f, spring(dampingRatio = Spring.DampingRatioMediumBouncy), label = "pop")
    Dialog(onDismissRequest = onDismiss) {
        Box(contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (c.big) RiseColors.eidHero else RiseColors.prepHero)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(c.emoji, fontSize = 64.sp, modifier = Modifier.scale(scale))
                Spacer(Modifier.height(8.dp))
                Text(c.title.str(), style = MaterialTheme.typography.headlineSmall, color = Color.White, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(c.message.str(), style = MaterialTheme.typography.bodyLarge, color = Color.White, textAlign = TextAlign.Center)
                if (c.streak > 1) {
                    Spacer(Modifier.height(12.dp))
                    Pill(L("🔥 ${c.streak}-day streak", "🔥 ${c.streak} دن کا تسلسل"), color = Color.White, bg = Color.Black.copy(alpha = 0.25f))
                }
                c.badges.forEach { u ->
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.25f)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Medal(u.badge.emoji, Color(u.tier.argb), size = 52.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(L("Badge unlocked · ", "بیج حاصل · ") + u.tier.label.str(), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                            Text(u.badge.title.str(), color = Color.White, fontWeight = FontWeight.SemiBold)
                            Text(u.badge.measure.str(), color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall)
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
                        }, color = Color.White)
                    }
                    GoldButton(L("Keep rising", "آگے بڑھیں"), onDismiss)
                }
            }
            if (c.big) Confetti(Modifier.matchParentSize())
        }
    }
}
