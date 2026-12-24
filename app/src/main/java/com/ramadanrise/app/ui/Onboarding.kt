package com.ramadanrise.app.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.R
import com.ramadanrise.app.ads.Ads
import com.ramadanrise.app.alarm.Reliability
import com.ramadanrise.app.core.City
import com.ramadanrise.app.core.Cities
import com.ramadanrise.app.core.Fiqh
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.Tx
import com.ramadanrise.app.data.Celebration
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
                    "Your Sehri alarm, Iftar reminder and daily Spark are set. Rise for Sehri, rise in Iman.",
                    "آپ کا سحری الارم، افطار کی یاد دہانی اور روزانہ اسپارک تیار ہیں۔ سحری کے لیے اٹھیں، ایمان میں بلند ہوں۔",
                ),
            ),
        )
    }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        // Progress dots
        Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(STEPS) { i ->
                Box(
                    Modifier
                        .weight(1f)
                        .height(3.dp)
                        .background(if (i <= step) RiseColors.Gold else RiseColors.Text.copy(alpha = 0.18f)),
                )
            }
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
        Row(Modifier.fillMaxWidth().padding(20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (step > 0) GhostButton(L("Back", "واپس"), { step-- }, Modifier.weight(1f))
            GoldButton(
                when (step) {
                    0 -> L("Let's begin", "شروع کریں")
                    STEPS - 1 -> L("Start my journey", "میرا سفر شروع کریں")
                    else -> L("Next", "آگے")
                },
                { if (step < STEPS - 1) step++ else finish() },
                Modifier.weight(2f),
            )
        }
    }
}

@Composable
private fun StepHeader(title: String, subtitle: String) {
    Column(Modifier.padding(horizontal = 20.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = RiseColors.Text)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = RiseColors.Dim)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun WelcomeStep(lang: Lang) {
    // Centred when it fits, scrollable on short screens.
    BoxWithConstraints(Modifier.fillMaxSize()) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = maxHeight).padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ArchHero(Modifier.widthIn(max = 340.dp), moonAge = 3f) {
            Text(L("Ramadan Rise", "رمضان رائز"), style = MaterialTheme.typography.headlineMedium, color = RiseColors.Text, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Fleuron(width = 96.dp)
            Spacer(Modifier.height(8.dp))
            Text(L("Rise for Sehri. Rise in Iman.", "سحری کے لیے اٹھیں، ایمان میں بلند ہوں۔"), color = RiseColors.Gold, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(20.dp))
        Text(
            L(
                "Accurate Sehri & Iftar times, a Sehri alarm that really wakes you, daily motivation, streaks and badges — so this becomes your best Ramadan yet.",
                "درست سحری و افطار کے اوقات، ایسا سحری الارم جو واقعی جگائے، روزانہ حوصلہ افزائی، تسلسل اور بیجز — تاکہ یہ آپ کا اب تک کا بہترین رمضان بنے۔",
            ),
            color = RiseColors.Dim, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(28.dp))
        Eyebrow(L("Choose your language", "اپنی زبان منتخب کریں"), color = RiseColors.Dim)
        Spacer(Modifier.height(10.dp))
        Choices(listOf(Lang.EN, Lang.UR), lang, { if (it == Lang.EN) "English" else "اردو" }, { l -> Repo.updateSettings { it.copy(lang = l) } })
        Spacer(Modifier.height(22.dp))
        Eyebrow(L("Choose your look", "اپنا انداز منتخب کریں"), color = RiseColors.Dim)
        Spacer(Modifier.height(10.dp))
        val theme = RiseColors.theme
        ThemePicker(theme, previewHeight = 60.dp) { th -> Repo.updateSettings { it.copy(theme = th) } }
    }
}
}

@Composable
private fun PlaceStep() {
    Column(Modifier.fillMaxSize()) {
        StepHeader(L("Where will you fast?", "آپ کہاں روزے رکھیں گے؟"), L("Times are calculated for your city — fully offline.", "اوقات آپ کے شہر کے مطابق نکالے جاتے ہیں — بالکل آف لائن۔"))
        CityList(Modifier.weight(1f), onPicked = {})
    }
}

/** Search box + "use my location" + city list. Shared by onboarding and the city picker. */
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

    Column(modifier.padding(horizontal = 20.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(3.dp))
                .background(RiseColors.Gold.copy(alpha = 0.14f))
                .border(1.dp, RiseColors.Gold.copy(alpha = 0.5f), RoundedCornerShape(3.dp))
                .clickable { if (Locator.hasPermission(ctx)) locate() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.LocationOn, null, tint = RiseColors.Gold)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(L("Use my location", "میری لوکیشن استعمال کریں"), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        locating -> L("Finding you…", "تلاش جاری ہے…")
                        failed -> L("Couldn't get a location. Pick your city below.", "لوکیشن نہیں ملی۔ نیچے سے اپنا شہر چنیں۔")
                        s.cityId == Cities.GPS_ID -> s.city().name.str()
                        else -> L("Approximate location, stays on your phone", "اندازاً لوکیشن، فون میں ہی رہتی ہے")
                    },
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
                )
            }
            if (locating) CircularProgressIndicator(Modifier.size(22.dp), color = RiseColors.Gold, strokeWidth = 2.dp)
            else if (s.cityId == Cities.GPS_ID) Icon(Icons.Filled.Check, null, tint = RiseColors.Mint)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = RiseColors.Dim) },
            placeholder = { Text(L("Search city (Lahore, Karachi, London…)", "شہر تلاش کریں (لاہور، کراچی…)")) },
            shape = RoundedCornerShape(3.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = RiseColors.Gold,
                unfocusedBorderColor = RiseColors.Stroke,
                focusedTextColor = RiseColors.Text,
                unfocusedTextColor = RiseColors.Text,
                cursorColor = RiseColors.Gold,
            ),
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 12.dp)) {
            items(results, key = { it.id }) { city ->
                CityRow(city, city.id == s.cityId) {
                    Repo.updateSettings { it.copy(cityId = city.id) }
                    onPicked()
                }
            }
        }
    }
}

@Composable
private fun CityRow(city: City, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) RiseColors.Gold.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(city.name.str(), color = RiseColors.Text, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            Text(city.country.str(), color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall)
        }
        if (selected) Icon(Icons.Filled.Check, null, tint = RiseColors.Gold)
    }
}

@Composable
private fun FiqhStep(fiqh: Fiqh) {
    Column(Modifier.fillMaxSize()) {
        StepHeader(L("Your timings", "آپ کے اوقات"), L("Pakistan publishes Sehri and Iftar for both schools. Choose yours.", "پاکستان میں دونوں مسالک کے اوقات شائع ہوتے ہیں۔ اپنا منتخب کریں۔"))
        Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Fiqh.entries.forEach { f ->
                val on = f == fiqh
                RiseCard(
                    tone = if (on) Tone.Lit else Tone.Panel,
                    border = if (on) RiseColors.Gold else null,
                    onClick = { Repo.updateSettings { it.copy(fiqh = f) } },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(f.label.str(), style = MaterialTheme.typography.titleLarge, color = RiseColors.Text, modifier = Modifier.weight(1f))
                        if (on) Icon(RiseIcons.Check, null, tint = RiseColors.Gold)
                    }
                    Text(f.note.str(), color = RiseColors.Dim)
                }
            }
            Text(
                L("You can fine-tune minutes later in Settings to match your local mosque.", "بعد میں سیٹنگز میں اپنی مسجد کے مطابق منٹ ایڈجسٹ کر سکتے ہیں۔"),
                color = RiseColors.Muted, style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun GoalsStep() {
    Column(Modifier.fillMaxSize()) {
        StepHeader(L("Set your Ramadan goals", "رمضان کے اہداف طے کریں"), L("Small goals, kept daily, become big wins. You can change them anytime.", "روزانہ پورے ہونے والے چھوٹے اہداف بڑی کامیابیاں بنتے ہیں۔ انہیں کبھی بھی بدل سکتے ہیں۔"))
        GoalsEditor(Modifier.padding(horizontal = 20.dp))
    }
}

/** Goal steppers, shared by onboarding and the Goals page. */
@Composable
fun GoalsEditor(modifier: Modifier = Modifier) {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val g = s.goals
    fun set(f: (com.ramadanrise.app.core.Goals) -> com.ramadanrise.app.core.Goals) = Repo.updateSettings { it.copy(goals = f(it.goals)) }
    val tenJuz = L("10 juz", "10 پارے")
    RiseCard(modifier) {
        Stepper("🌙 " + L("Fasts", "روزے"), g.fasts, { v -> set { it.copy(fasts = v) } }, 1..30)
        Stepper(
            "📖 " + L("Quran khatams", "ختمِ قرآن"), g.khatams, { v -> set { it.copy(khatams = v) } }, 0..5,
            display = { if (it == 0) tenJuz else "$it" },
        )
        Stepper("🌙 " + L("Taraweeh nights", "تراویح کی راتیں"), g.taraweeh, { v -> set { it.copy(taraweeh = v) } }, 0..30)
        Row(Modifier.padding(top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(RiseIcons.Beads, contentDescription = null, tint = RiseColors.Gold, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(L("Daily dhikr", "روزانہ ذکر"), color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge)
        }
        Choices(listOf(33, 100, 300, 1000), g.dhikrDaily, { "$it" }, { v -> set { it.copy(dhikrDaily = v) } })
        Spacer(Modifier.height(6.dp))
        Stepper("🤲 " + L("Charity days", "صدقے کے دن"), g.charityDays, { v -> set { it.copy(charityDays = v) } }, 0..30)
    }
}

@Composable
private fun RemindersStep() {
    LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            StepHeader(L("Never miss Sehri", "سحری کبھی نہ چھوٹے"), L("Pick your reminders, then allow the three permissions below so alarms ring on time.", "یاد دہانیاں منتخب کریں، پھر نیچے تین اجازتیں دیں تاکہ الارم وقت پر بجیں۔"))
        }
        item { RemindersEditor(Modifier.padding(horizontal = 20.dp)) }
        item {
            Spacer(Modifier.height(12.dp))
            PermissionsPanel(Modifier.padding(horizontal = 20.dp))
        }
    }
}

/** Reminder toggles, shared by onboarding and Settings. */
@Composable
fun RemindersEditor(modifier: Modifier = Modifier) {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val a = s.alarms
    fun set(f: (com.ramadanrise.app.core.AlarmPrefs) -> com.ramadanrise.app.core.AlarmPrefs) = Repo.updateSettings { it.copy(alarms = f(it.alarms)) }
    RiseCard(modifier) {
        ToggleRow(L("⏰ Sehri wake-up alarm", "⏰ سحری کا الارم"), L("Rings like an alarm clock", "الارم کلاک کی طرح بجے گا"), a.sehriWake, { v -> set { it.copy(sehriWake = v) } })
        if (a.sehriWake) {
            Text(L("Wake me before Sehri ends:", "سحری ختم ہونے سے پہلے جگائیں:"), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
            Choices(listOf(30, 45, 60, 90), a.sehriWakeMinutes, { L("$it min", "$it منٹ") }, { v -> set { it.copy(sehriWakeMinutes = v) } })
            Spacer(Modifier.height(6.dp))
        }
        ToggleRow(L("⏳ Last call (10 min left)", "⏳ آخری کال (10 منٹ باقی)"), null, a.sehriLastCall, { v -> set { it.copy(sehriLastCall = v) } })
        ToggleRow(L("🌅 Iftar time alert", "🌅 افطار کا الرٹ"), null, a.iftarAlert, { v -> set { it.copy(iftarAlert = v) } })
        ToggleRow(L("⏱️ Live Iftar countdown", "⏱️ افطار کا لائیو کاؤنٹ ڈاؤن"), L("Last 20 minutes in your notifications", "آخری 20 منٹ نوٹیفکیشن میں"), a.iftarCountdown, { v -> set { it.copy(iftarCountdown = v) } })
        ToggleRow(L("✨ Daily Spark & streak check-in", "✨ روزانہ اسپارک اور تسلسل کی یاد"), null, a.motivation, { v -> set { it.copy(motivation = v) } })
        ToggleRow(L("🌙 Moon-sighting questions", "🌙 چاند کے بارے میں سوال"), L("Fix the start/Eid date in one tap", "آغاز/عید کی تاریخ ایک ٹیپ میں درست"), a.moonPrompts, { v -> set { it.copy(moonPrompts = v) } })
        ToggleRow(
            L("🕌 “Did you pray?” check-ins", "🕌 ”کیا نماز پڑھی؟“ یاد دہانی"),
            L("Answer Yes or Not yet right from the notification", "نوٹیفکیشن سے ہی ”جی“ یا ”ابھی نہیں“ کہیں"),
            a.prayerCheckIns, { v -> set { it.copy(prayerCheckIns = v) } },
        )
        ToggleRow(L("🤲 Dua of the day", "🤲 آج کی دعا"), L("With its virtue and source", "فضیلت اور حوالے کے ساتھ"), a.duaOfDay, { v -> set { it.copy(duaOfDay = v) } })
        Spacer(Modifier.height(8.dp))
        Text(L("Most notifications in a day:", "دن میں زیادہ سے زیادہ نوٹیفکیشنز:"), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(6.dp))
        Choices(com.ramadanrise.app.core.AlarmPlanner.DAILY_LIMITS, a.dailyLimit, { if (it == 0) L("No limit", "کوئی حد نہیں") else "$it" }, { v -> set { it.copy(dailyLimit = v) } })
        Spacer(Modifier.height(4.dp))
        Text(
            L("Sehri, Iftar and moon questions always come. More options in More › Notifications.", "سحری، افطار اور چاند کے سوال ہمیشہ آئیں گے۔ مزید اختیارات: مزید › نوٹیفکیشنز۔"),
            color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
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

    RiseCard(modifier) {
        Text(L("Make alarms reliable", "الارم کو قابلِ اعتماد بنائیں"), style = MaterialTheme.typography.titleMedium, color = RiseColors.Text)
        Spacer(Modifier.height(8.dp))
        PermissionRow(L("Notifications", "نوٹیفکیشنز"), L("To show alarms and reminders", "الارم اور یاد دہانی دکھانے کے لیے"), notifOk) {
            if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else Reliability.openNotificationSettings(ctx)
        }
        PermissionRow(L("Alarms & reminders", "الارمز اور یاد دہانیاں"), L("So Sehri rings at the exact minute", "تاکہ سحری کا الارم عین وقت پر بجے"), exactOk) {
            Reliability.openExactAlarmSettings(ctx)
        }
        PermissionRow(L("Run in background", "بیک گراؤنڈ میں چلنے دیں"), L("Stops the phone from killing alarms", "فون کو الارم بند کرنے سے روکتا ہے"), batteryOk) {
            Reliability.openBatterySettings(ctx)
        }
        if (Reliability.hasAutostartPage) {
            Spacer(Modifier.height(6.dp))
            Text(Reliability.autostartSteps.str(), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            GhostButton(L("Open auto-start settings", "آٹو اسٹارٹ سیٹنگز کھولیں"), { Reliability.openAutostart(ctx) }, Modifier.fillMaxWidth(), RiseColors.Gold)
        }
    }
}

@Composable
fun PermissionRow(title: String, why: String, ok: Boolean, onFix: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (ok) RiseIcons.Check else RiseIcons.Warning,
            contentDescription = if (ok) L("Allowed", "اجازت ہے") else L("Needs permission", "اجازت درکار"),
            tint = if (ok) RiseColors.Mint else RiseColors.Dawn,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = RiseColors.Text, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(why, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
        }
        if (!ok) {
            Text(
                L("Allow", "اجازت دیں"),
                color = RiseColors.Night,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(RiseColors.Gold).clickable(onClick = onFix).padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }
    }
}
