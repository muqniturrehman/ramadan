package com.ramadanrise.app.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.ads.Ads
import com.ramadanrise.app.alarm.Reliability
import com.ramadanrise.app.core.Cities
import com.ramadanrise.app.core.Fiqh
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.data.Celebration
import com.ramadanrise.app.data.MomentKind
import com.ramadanrise.app.data.Repo

private const val STEPS = 5

@Composable
fun OnboardingScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    var step by rememberSaveable { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val nav = LocalNav.current

    fun finish() {
        Repo.setFlag("prep_goals")
        Repo.updateSettings { it.copy(onboardingDone = true) }
        (ctx as? Activity)?.let { Ads.start(it) }
        nav.celebrate(
            Celebration(
                "🌙", Tx("Bismillah! Your journey begins", "بسم اللہ! آپ کا سفر شروع"),
                Tx(
                    "Your Sehri alarm, Iftar reminder and daily reminder are set. Rise for Sehri, rise in Iman.",
                    "آپ کا سحری الارم، افطار کی یاد دہانی اور روزانہ کی یاد دہانی تیار ہیں۔ سحری کے لیے اٹھیں، ایمان میں بلند ہوں۔",
                ),
                kind = MomentKind.WELCOME,
            ),
        )
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        // Where you are in the five steps: a quiet bar, not something to tap.
        Row(Modifier.fillMaxWidth().padding(start = Margin, end = Margin, top = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(STEPS) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (i <= step) RiseColors.Progress else RiseColors.Hairline2),
                )
            }
        }
        Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = Margin)) {
            if (step > 0) BackLink { step-- }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (step) {
                0 -> WelcomeStep(s.lang)
                1 -> PlaceStep()
                2 -> FiqhStep(s.fiqh)
                3 -> GoalsStep()
                else -> RemindersStep()
            }
        }
        MainAction(
            when (step) {
                0 -> L("Let's begin", "شروع کریں")
                STEPS - 1 -> L("Start my journey", "میرا سفر شروع کریں")
                else -> L("Next", "آگے")
            },
        ) { if (step < STEPS - 1) step++ else finish() }
    }
}

@Composable
private fun StepHeader(title: String, subtitle: String) {
    Column(Modifier.padding(horizontal = Margin)) {
        Text(title, style = MaterialTheme.typography.titleLarge, color = RiseColors.Text)
        Spacer(Modifier.height(6.dp))
        MutedText(subtitle)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun WelcomeStep(lang: Lang) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Margin)) {
        Spacer(Modifier.height(24.dp))
        Text(L("Ramadan Rise", "رمضان رائز"), style = MaterialTheme.typography.headlineMedium, color = RiseColors.Text)
        Spacer(Modifier.height(4.dp))
        Text(L("Rise for Sehri. Rise in Iman.", "سحری کے لیے اٹھیں، ایمان میں بلند ہوں۔"), style = MaterialTheme.typography.titleLarge, color = RiseColors.Text)
        Spacer(Modifier.height(12.dp))
        MutedText(
            L(
                "Accurate Sehri and Iftar times, a Sehri alarm that really wakes you, a daily reminder, and a record of your fasts and prayers.",
                "درست سحری و افطار کے اوقات، ایسا سحری الارم جو واقعی جگائے، روزانہ کی یاد دہانی، اور آپ کے روزوں اور نمازوں کا ریکارڈ۔",
            ),
        )
        Section(L("Language", "زبان")) {
            Choices(listOf(Lang.EN, Lang.UR), lang, { if (it == Lang.EN) "English" else "اردو" }, { l -> Repo.updateSettings { it.copy(lang = l) } }, Modifier.padding(top = 4.dp))
        }
        Section(L("Look", "انداز"), sub = L("You can change it later in More.", "بعد میں مزید میں بدل سکتے ہیں۔")) {
            ThemePicker(RiseColors.theme, Modifier.padding(top = 12.dp), previewHeight = 104.dp) { th -> Repo.updateSettings { it.copy(theme = th) } }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PlaceStep() {
    Column(Modifier.fillMaxSize()) {
        StepHeader(L("Where will you fast?", "آپ کہاں روزے رکھیں گے؟"), L("Times are worked out for your city, fully offline.", "اوقات آپ کے شہر کے مطابق نکالے جاتے ہیں، بالکل آف لائن۔"))
        CityList(Modifier.weight(1f), onPicked = {})
    }
}

/** "Use my location", a search box and the list of cities. Shared by onboarding and the city picker. */
@Composable
fun CityList(modifier: Modifier = Modifier, onPicked: () -> Unit) {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var locating by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val results = remember(query) { Cities.search(query) }

    fun locate() {
        locating = true
        failed = false
        Locator.find(ctx) { loc ->
            locating = false
            if (loc != null) {
                Locator.use(loc)
                onPicked()
            } else {
                failed = true
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) locate() else failed = true
    }

    RowCard(modifier.padding(horizontal = Margin)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(enabled = !locating, role = Role.Button) {
                    if (Locator.hasPermission(ctx)) locate() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(L("Use my location", "میری لوکیشن استعمال کریں"), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
                Text(
                    when {
                        locating -> L("Finding you…", "تلاش جاری ہے…")
                        failed -> L("Couldn't get a location. Pick your city below.", "لوکیشن نہیں ملی۔ نیچے سے اپنا شہر چنیں۔")
                        s.cityId == Cities.GPS_ID -> s.city().name.str()
                        else -> L("Approximate, and it stays on your phone", "اندازاً، اور فون میں ہی رہتی ہے")
                    },
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge,
                )
            }
            Spacer(Modifier.width(12.dp))
            when {
                locating -> CircularProgressIndicator(Modifier.size(22.dp), color = RiseColors.Tap, strokeWidth = 2.dp)
                s.cityId == Cities.GPS_ID -> Tick()
                else -> Chevron(size = 18.dp)
            }
        }
        Hairline()
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = RiseColors.Dim) },
            placeholder = { Text(L("Search for a city", "شہر تلاش کریں"), color = RiseColors.Dim) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RiseColors.Tap,
                unfocusedBorderColor = RiseColors.Hairline2,
                focusedTextColor = RiseColors.Text,
                unfocusedTextColor = RiseColors.Text,
                cursorColor = RiseColors.Tap,
            ),
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f).selectableGroup(), contentPadding = PaddingValues(bottom = 12.dp)) {
            items(results, key = { it.id }) { city ->
                RadioRow(city.name.str(), city.id == s.cityId, {
                    Repo.updateSettings { it.copy(cityId = city.id) }
                    onPicked()
                }, sub = city.country.str())
            }
        }
    }
}

@Composable
private fun FiqhStep(fiqh: Fiqh) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        StepHeader(L("Your timings", "آپ کے اوقات"), L("Pakistan publishes Sehri and Iftar for both schools. Choose yours.", "پاکستان میں دونوں مسالک کے اوقات شائع ہوتے ہیں۔ اپنا منتخب کریں۔"))
        Column(Modifier.padding(horizontal = Margin).selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Fiqh.entries.forEach { f ->
                RadioRow(f.label.str(), f == fiqh, { Repo.updateSettings { it.copy(fiqh = f) } }, sub = f.note.str())
            }
            Spacer(Modifier.height(8.dp))
            MutedText(L("You can fine-tune the minutes later, in More, to match your mosque.", "بعد میں مزید میں جا کر اپنی مسجد کے مطابق منٹ ایڈجسٹ کر سکتے ہیں۔"))
        }
    }
}

@Composable
private fun GoalsStep() {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        StepHeader(L("Set your Ramadan goals", "رمضان کے اہداف طے کریں"), L("Small goals, kept daily, become big wins. You can change them any time.", "روزانہ پورے ہونے والے چھوٹے اہداف بڑی کامیابیاں بنتے ہیں۔ انہیں کبھی بھی بدل سکتے ہیں۔"))
        GoalsEditor(Modifier.padding(horizontal = Margin))
    }
}

/** Goal steppers, shared by onboarding and the Goals page. */
@Composable
fun GoalsEditor(modifier: Modifier = Modifier) {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val g = s.goals
    fun set(f: (com.ramadanrise.app.core.Goals) -> com.ramadanrise.app.core.Goals) = Repo.updateSettings { it.copy(goals = f(it.goals)) }
    val tenJuz = L("10 juz", "10 پارے")
    Column(modifier.fillMaxWidth()) {
        Stepper(L("Fasts", "روزے"), g.fasts, { v -> set { it.copy(fasts = v) } }, 1..30)
        Hairline()
        Stepper(
            L("Quran khatams", "ختمِ قرآن"), g.khatams, { v -> set { it.copy(khatams = v) } }, 0..5,
            display = { if (it == 0) tenJuz else "$it" },
        )
        Hairline()
        Stepper(L("Taraweeh nights", "تراویح کی راتیں"), g.taraweeh, { v -> set { it.copy(taraweeh = v) } }, 0..30)
        Hairline()
        ValueStepper(L("Daily dhikr", "روزانہ ذکر"), listOf(33, 100, 300, 1000), g.dhikrDaily, { v -> set { it.copy(dhikrDaily = v) } })
        Hairline()
        Stepper(L("Charity days", "صدقے کے دن"), g.charityDays, { v -> set { it.copy(charityDays = v) } }, 0..30)
        Hairline()
    }
}

@Composable
private fun RemindersStep() {
    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            StepHeader(L("Never miss Sehri", "سحری کبھی نہ چھوٹے"), L("Pick your reminders, then allow the three permissions below so alarms ring on time.", "یاد دہانیاں منتخب کریں، پھر نیچے تین اجازتیں دیں تاکہ الارم وقت پر بجیں۔"))
        }
        item { RemindersEditor(Modifier.padding(horizontal = Margin)) }
        item { PermissionsPanel(Modifier.padding(horizontal = Margin)) }
    }
}

/** Reminder switches, shared by onboarding and Settings. */
@Composable
fun RemindersEditor(modifier: Modifier = Modifier) {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val a = s.alarms
    fun set(f: (com.ramadanrise.app.core.AlarmPrefs) -> com.ramadanrise.app.core.AlarmPrefs) = Repo.updateSettings { it.copy(alarms = f(it.alarms)) }
    val minWord = L("min", "منٹ")
    val noLimit = L("No limit", "کوئی حد نہیں")
    RowCard(modifier.fillMaxWidth()) {
        ToggleRow(L("Sehri wake-up alarm", "سحری کا الارم"), L("Rings like an alarm clock", "الارم کلاک کی طرح بجے گا"), a.sehriWake, { v -> set { it.copy(sehriWake = v) } })
        if (a.sehriWake) {
            ValueStepper(L("Wake me before Sehri ends", "سحری ختم ہونے سے پہلے جگائیں"), listOf(30, 45, 60, 90), a.sehriWakeMinutes, { v -> set { it.copy(sehriWakeMinutes = v) } }, display = { "$it $minWord" })
            Hairline()
        }
        ToggleRow(L("Last call, 10 minutes left", "آخری کال، 10 منٹ باقی"), null, a.sehriLastCall, { v -> set { it.copy(sehriLastCall = v) } })
        ToggleRow(L("Iftar time alert", "افطار کا الرٹ"), null, a.iftarAlert, { v -> set { it.copy(iftarAlert = v) } })
        ToggleRow(L("Live Iftar countdown", "افطار کا لائیو کاؤنٹ ڈاؤن"), L("The last 20 minutes, in your notifications", "آخری 20 منٹ، نوٹیفکیشن میں"), a.iftarCountdown, { v -> set { it.copy(iftarCountdown = v) } })
        ToggleRow(L("Daily reminder and streak check-in", "روزانہ یاد دہانی اور تسلسل کی یاد"), null, a.motivation, { v -> set { it.copy(motivation = v) } })
        ToggleRow(L("Moon-sighting questions", "چاند کے بارے میں سوال"), L("Fix the start or Eid date in one tap", "آغاز یا عید کی تاریخ ایک ٹیپ میں درست"), a.moonPrompts, { v -> set { it.copy(moonPrompts = v) } })
        ToggleRow(
            L("“Did you pray?” check-ins", "”کیا نماز پڑھی؟“ یاد دہانی"),
            L("Answer Yes or Not yet right from the notification", "نوٹیفکیشن سے ہی ”جی“ یا ”ابھی نہیں“ کہیں"),
            a.prayerCheckIns, { v -> set { it.copy(prayerCheckIns = v) } },
        )
        ToggleRow(L("Dua of the day", "آج کی دعا"), L("With its virtue and source", "فضیلت اور حوالے کے ساتھ"), a.duaOfDay, { v -> set { it.copy(duaOfDay = v) } })
        ValueStepper(
            L("Most reminders in a day", "دن میں زیادہ سے زیادہ یاد دہانیاں"), com.ramadanrise.app.core.AlarmPlanner.DAILY_LIMITS, a.dailyLimit,
            { v -> set { it.copy(dailyLimit = v) } }, display = { if (it == 0) noLimit else "$it" },
        )
        Hairline()
        MutedText(
            L("Sehri, Iftar and moon questions always come. More options are in More, under Notifications.", "سحری، افطار اور چاند کے سوال ہمیشہ آئیں گے۔ مزید اختیارات: مزید ← نوٹیفکیشنز۔"),
            Modifier.padding(top = 8.dp),
        )
    }
}

/** The three permissions alarms need, with live status. */
@Composable
fun PermissionsPanel(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val tick = rememberResumeTick()
    var asked by remember { mutableIntStateOf(0) }
    val notifOk = remember(tick, asked) { Reliability.notificationsOn(ctx) }
    val exactOk = remember(tick, asked) { Reliability.exactAlarmsOn(ctx) }
    val batteryOk = remember(tick, asked) { Reliability.batteryUnrestricted(ctx) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { asked++ }

    Section(L("Make alarms reliable", "الارم کو قابلِ اعتماد بنائیں"), modifier) {
        PermissionRow(L("Notifications", "نوٹیفکیشنز"), L("To show alarms and reminders", "الارم اور یاد دہانی دکھانے کے لیے"), notifOk) {
            if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else Reliability.openNotificationSettings(ctx)
        }
        PermissionRow(L("Alarms and reminders", "الارمز اور یاد دہانیاں"), L("So Sehri rings at the exact minute", "تاکہ سحری کا الارم عین وقت پر بجے"), exactOk) {
            Reliability.openExactAlarmSettings(ctx)
        }
        PermissionRow(L("Run in the background", "بیک گراؤنڈ میں چلنے دیں"), L("Stops the phone from killing alarms", "فون کو الارم بند کرنے سے روکتا ہے"), batteryOk) {
            Reliability.openBatterySettings(ctx)
        }
        if (Reliability.hasAutostartPage) {
            MutedText(Reliability.autostartSteps.str(), Modifier.padding(top = 12.dp))
            Link(L("Open auto-start settings", "آٹو اسٹارٹ سیٹنگز کھولیں"), { Reliability.openAutostart(ctx) })
        }
    }
}

/** A permission: a tick and "Allowed" when it is on; otherwise the whole row is tappable and ends in "Allow ›". */
@Composable
fun PermissionRow(title: String, why: String, ok: Boolean, onFix: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(enabled = !ok, role = Role.Button, onClick = onFix)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
                Text(why, color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(Modifier.width(12.dp))
            if (ok) {
                Tick()
                Spacer(Modifier.width(6.dp))
                Text(L("Allowed", "اجازت ہے"), color = RiseColors.Dim, style = MaterialTheme.typography.bodyLarge)
            } else {
                Text(L("Allow", "اجازت دیں"), color = RiseColors.Tap, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(4.dp))
                Chevron(size = 18.dp)
            }
        }
        Hairline()
    }
}
