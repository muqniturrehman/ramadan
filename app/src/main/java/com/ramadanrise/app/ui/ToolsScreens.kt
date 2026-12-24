package com.ramadanrise.app.ui

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ramadanrise.app.ads.BannerAd
import com.ramadanrise.app.core.Cities
import com.ramadanrise.app.core.Content
import com.ramadanrise.app.core.Fitrana
import com.ramadanrise.app.core.Fmt
import com.ramadanrise.app.core.Lang
import com.ramadanrise.app.core.NisabBasis
import com.ramadanrise.app.core.QiblaCalc
import com.ramadanrise.app.core.RamadanLog
import com.ramadanrise.app.core.Zakat
import com.ramadanrise.app.core.ZakatInput
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.share.ShareCards
import kotlin.math.abs
import kotlin.math.roundToInt

// ---------------------------------------------------------------------- hub

private data class ToolItem(val emoji: String, val en: String, val ur: String, val subEn: String, val subUr: String, val page: Page?)

private val tools = listOf(
    ToolItem("📿", "Tasbeeh", "تسبیح", "Count dhikr, hit your daily goal", "ذکر گنیں، روزانہ ہدف پورا کریں", Page.TASBEEH),
    ToolItem("🤲", "Duas", "دعائیں", "Sehri, Iftar, Ashra, Laylatul Qadr", "سحری، افطار، عشرے، شبِ قدر", Page.DUAS),
    ToolItem("🧭", "Qibla", "قبلہ", "Compass to the Kaaba", "کعبہ کی سمت کمپاس", Page.QIBLA),
    ToolItem("💰", "Zakat", "زکوٰۃ", "Gold, silver, cash, business", "سونا، چاندی، نقدی، کاروبار", Page.ZAKAT),
    ToolItem("🌾", "Fitrana & Fidya", "فطرانہ و فدیہ", "Per person, ${Fitrana.RATES_YEAR} rates", "فی کس، ${Fitrana.RATES_YEAR} کی شرح", Page.FITRANA),
    ToolItem("⏰", "Alarm check", "الارم چیک", "Make sure Sehri rings", "یقینی بنائیں کہ سحری کا الارم بجے", Page.ALARMS),
    ToolItem("⚙️", "Settings", "سیٹنگز", "City, timings, reminders", "شہر، اوقات، یاد دہانیاں", Page.SETTINGS),
    ToolItem("💌", "Invite family", "گھر والوں کو دعوت", "Share Ramadan Rise", "رمضان رائز شیئر کریں", null),
)

@Composable
fun ToolsScreen() {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val lang = LocalLang.current
    Column(Modifier.fillMaxSize()) {
        TopBar(L("Tools", "ٹولز"))
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(tools.chunked(2)) { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { t ->
                        RiseCard(
                            Modifier.weight(1f),
                            onClick = {
                                if (t.page != null) nav.push(t.page)
                                else ShareCards.shareText(
                                    ctx,
                                    if (lang == Lang.UR) "رمضان رائز: سحری و افطار کے درست اوقات، سحری الارم، روزوں کا ریکارڈ اور دعائیں۔ میرے ساتھ شامل ہوں! 🌙"
                                    else "Ramadan Rise: accurate Sehri & Iftar times, a Sehri alarm that wakes you, a fasting tracker and duas. Join me! 🌙",
                                )
                            },
                        ) {
                            Text(t.emoji, fontSize = 30.sp)
                            Spacer(Modifier.height(6.dp))
                            Text(L(t.en, t.ur), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                            Text(L(t.subEn, t.subUr), color = RiseColors.Dim, style = MaterialTheme.typography.labelSmall, maxLines = 2, modifier = Modifier.height(32.dp))
                        }
                    }
                }
            }
        }
        BannerAd()
    }
}

@Composable
fun PageFrame(title: String, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    val nav = LocalNav.current
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TopBar(title, onBack = { nav.pop() })
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

// ---------------------------------------------------------------------- duas

@Composable
fun DuasScreen() {
    PageFrame(L("Duas", "دعائیں")) {
        items(Content.duas, key = { it.id }) { d ->
            RiseCard {
                Text(d.title.str(), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(d.arabic, color = RiseColors.Text, fontSize = 24.sp, lineHeight = 42.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(8.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(d.transliteration, color = RiseColors.Dim, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(6.dp))
                Text(d.meaning.str(), color = RiseColors.Text, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text(d.source.str(), color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

// ------------------------------------------------------------------- tasbeeh

private val phrases = listOf(
    "سُبْحَانَ اللّٰهِ" to "SubhanAllah",
    "اَلْحَمْدُ لِلّٰهِ" to "Alhamdulillah",
    "اَللّٰهُ أَكْبَرُ" to "Allahu Akbar",
    "أَسْتَغْفِرُ اللّٰهَ" to "Astaghfirullah",
    "لَا إِلٰهَ إِلَّا اللّٰهُ" to "La ilaha illallah",
    "اَللّٰهُمَّ صَلِّ عَلٰى مُحَمَّدٍ" to "Durood",
)

@Composable
fun TasbeehScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val logs by Repo.logs.collectAsStateWithLifecycle()
    val phase = rememberPhase(s)
    val period = phase.period
    val log = logs[period.hijriYear] ?: RamadanLog(period.hijriYear)
    val ramadanDay = period.dayOf(phase.today.date)
    val dayKey = ramadanDay ?: phase.today.date.toEpochDay().toInt()
    val today = if (log.dhikrDay == dayKey) log.dhikrToday else 0
    val goal = s.goals.dhikrDaily
    val nav = LocalNav.current
    val view = LocalView.current
    var phrase by rememberSaveable { mutableIntStateOf(0) }
    var round by rememberSaveable { mutableIntStateOf(0) }
    val pulse by animateFloatAsState(if (round % 2 == 0) 1f else 0.97f, tween(90), label = "pulse")

    PageFrame(L("Tasbeeh", "تسبیح")) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                phrases.take(3).forEachIndexed { i, p -> PhraseChip(p.second, i == phrase, Modifier.weight(1f)) { phrase = i } }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                phrases.drop(3).forEachIndexed { i, p -> PhraseChip(p.second, i + 3 == phrase, Modifier.weight(1f)) { phrase = i + 3 } }
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(8.dp))
                Text(phrases[phrase].first, color = RiseColors.Gold, fontSize = 28.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier
                        .size((250 * pulse).dp)
                        .clip(CircleShape)
                        .background(RiseColors.prepHero)
                        .border(3.dp, RiseColors.Gold, CircleShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            round++
                            val c = Repo.addDhikr(period.hijriYear, dayKey, 1, goal, ramadanDay)
                            val n = today + 1
                            view.performHapticFeedback(
                                if (n % 33 == 0 || c != null) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP,
                            )
                            if (c != null) nav.celebrate(c)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Ring(today / goal.toFloat(), RiseColors.Gold, size = 230.dp, stroke = 10.dp) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$today", color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Bold)
                            Text(L("of $goal today", "آج $goal میں سے"), color = RiseColors.Dim)
                            Text(L("Tap anywhere in the circle", "دائرے میں کہیں بھی ٹیپ کریں"), color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    L(
                        "Rounds of 33 today: ${today / 33} · Total this Ramadan: ${Fmt.num(log.dhikrTotal)}",
                        "آج 33 کے چکر: ${today / 33} · اس رمضان کل: ${Fmt.num(log.dhikrTotal)}",
                    ),
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(12.dp))
                GhostButton(L("Reset today's count", "آج کی گنتی صفر کریں"), { Repo.resetDhikrToday(period.hijriYear, dayKey) })
            }
        }
        item {
            Text(
                L("“Verily, in the remembrance of Allah do hearts find rest.” — Quran 13:28", "”خبردار! اللہ کے ذکر ہی سے دلوں کو اطمینان ملتا ہے۔“ — القرآن 13:28"),
                color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PhraseChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Text(
        label,
        color = if (selected) RiseColors.Night else RiseColors.Text,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
        textAlign = TextAlign.Center,
        maxLines = 1,
        style = MaterialTheme.typography.labelMedium,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) RiseColors.Gold else RiseColors.CardHigh)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
    )
}

// --------------------------------------------------------------------- qibla

private const val KAABA_LAT = 21.4225
private const val KAABA_LNG = 39.8262

@Composable
fun QiblaScreen() {
    val s by Repo.settings.collectAsStateWithLifecycle()
    val city = s.city()
    val ctx = LocalContext.current
    val view = LocalView.current
    val qibla = remember(city) { QiblaCalc.bearing(city.lat, city.lng) }
    val distance = remember(city) { Cities.distanceKm(city.lat, city.lng, KAABA_LAT, KAABA_LNG) }
    var heading by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    var accuracyLow by remember { mutableStateOf(false) }
    var wasAligned by remember { mutableStateOf(false) }

    DisposableEffect(city) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensor == null) {
            hasSensor = false
            return@DisposableEffect onDispose { }
        }
        val declination = GeomagneticField(city.lat.toFloat(), city.lng.toFloat(), 0f, System.currentTimeMillis()).declination
        val rot = FloatArray(9)
        val orient = FloatArray(3)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rot, e.values)
                SensorManager.getOrientation(rot, orient)
                val azimuth = ((Math.toDegrees(orient[0].toDouble()) + declination + 360) % 360).toFloat()
                // Low-pass filter that handles the 359° → 0° wrap.
                var delta = azimuth - heading
                if (delta > 180) delta -= 360
                if (delta < -180) delta += 360
                heading = (heading + delta * 0.15f + 360) % 360
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                accuracyLow = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
            }
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }

    val diff = (((qibla - heading) % 360 + 540) % 360 - 180).toFloat()
    val aligned = hasSensor && abs(diff) < 4f
    if (aligned != wasAligned) {
        wasAligned = aligned
        if (aligned) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    PageFrame(L("Qibla", "قبلہ")) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    when {
                        aligned -> L("You're facing the Qibla 🕋", "آپ کا رخ قبلہ کی طرف ہے 🕋")
                        hasSensor -> L("Turn until the arrow points up", "گھومیں یہاں تک کہ تیر اوپر کی طرف ہو")
                        else -> L("Qibla direction, with north at the top", "قبلہ کی سمت، شمال اوپر کی طرف")
                    },
                    color = if (aligned) RiseColors.Mint else RiseColors.Text, style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(16.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(Modifier.size(290.dp), contentAlignment = Alignment.Center) {
                        // The dial turns with the phone so "N" always points north and 🕋 to Makkah.
                        Box(Modifier.size(290.dp).rotate(if (hasSensor) -heading else 0f)) {
                            Canvas(Modifier.matchParentSize()) {
                                val r = size.minDimension / 2
                                drawCircle(RiseColors.Card, r)
                                drawCircle(RiseColors.Gold.copy(alpha = 0.6f), r, style = Stroke(3.dp.toPx()))
                                for (deg in 0 until 360 step 15) {
                                    rotate(deg.toFloat()) {
                                        val long = deg % 90 == 0
                                        drawLine(
                                            if (long) RiseColors.Gold else RiseColors.Muted,
                                            Offset(center.x, center.y - r + 6.dp.toPx()),
                                            Offset(center.x, center.y - r + (if (long) 22 else 14).dp.toPx()),
                                            strokeWidth = (if (long) 3 else 2).dp.toPx(),
                                        )
                                    }
                                }
                            }
                            Text("N", color = RiseColors.Gold, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopCenter).padding(top = 26.dp))
                            Box(Modifier.matchParentSize().rotate(qibla.toFloat())) {
                                Text("🕋", fontSize = 26.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp))
                            }
                        }
                        // The arrow shows where to face, relative to the top of the phone.
                        Canvas(Modifier.size(170.dp).rotate(if (hasSensor) diff else qibla.toFloat())) {
                            val path = Path().apply {
                                moveTo(center.x, center.y - size.height * 0.48f)
                                lineTo(center.x + 22.dp.toPx(), center.y)
                                lineTo(center.x, center.y - 10.dp.toPx())
                                lineTo(center.x - 22.dp.toPx(), center.y)
                                close()
                            }
                            drawPath(path, if (aligned) RiseColors.Mint else RiseColors.Gold)
                            drawCircle(Color.White, 6.dp.toPx())
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    L("Qibla: ${qibla.roundToInt()}° from true north", "قبلہ: شمال سے ${qibla.roundToInt()}° پر"),
                    color = RiseColors.Text, fontWeight = FontWeight.SemiBold,
                )
                Text(
                    L("${city.name.en} → Makkah: ${Fmt.num(distance.roundToInt().toLong())} km", "${city.name.ur} سے مکہ: ${Fmt.num(distance.roundToInt().toLong())} کلومیٹر"),
                    color = RiseColors.Dim,
                )
            }
        }
        item {
            RiseCard {
                Text(
                    when {
                        !hasSensor -> L(
                            "This phone has no compass sensor. Face ${qibla.roundToInt()}° clockwise from north (use the sun or a map).",
                            "اس فون میں کمپاس سینسر نہیں۔ شمال سے گھڑی کی سمت ${qibla.roundToInt()}° کی طرف رخ کریں۔",
                        )
                        accuracyLow -> L(
                            "Compass needs calibrating: move your phone in a figure-8 a few times, away from metal and magnets.",
                            "کمپاس کیلیبریٹ کریں: فون کو کئی بار 8 کی شکل میں گھمائیں، دھات اور مقناطیس سے دور رہ کر۔",
                        )
                        else -> L(
                            "Hold the phone flat, away from metal, speakers and magnets. Phone compasses can be off by a few degrees.",
                            "فون کو سیدھا رکھیں، دھات، اسپیکر اور مقناطیس سے دور۔ فون کمپاس میں چند ڈگری کا فرق ہو سکتا ہے۔",
                        )
                    },
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

// --------------------------------------------------------------------- zakat

@Composable
fun ZakatScreen() {
    var gold by rememberSaveable { mutableStateOf("") }
    var goldRate by rememberSaveable { mutableStateOf("") }
    var silver by rememberSaveable { mutableStateOf("") }
    var silverRate by rememberSaveable { mutableStateOf("") }
    var cash by rememberSaveable { mutableStateOf("") }
    var business by rememberSaveable { mutableStateOf("") }
    var receivable by rememberSaveable { mutableStateOf("") }
    var debts by rememberSaveable { mutableStateOf("") }
    var basis by rememberSaveable { mutableStateOf(NisabBasis.SILVER) }
    fun d(v: String) = v.replace(",", "").toDoubleOrNull() ?: 0.0
    val r = Zakat.calculate(
        ZakatInput(d(gold), d(goldRate), d(silver), d(silverRate), d(cash), d(business), d(receivable), d(debts), basis),
    )
    val needRate = (basis == NisabBasis.SILVER && d(silverRate) <= 0) || (basis == NisabBasis.GOLD && d(goldRate) <= 0)

    PageFrame(L("Zakat calculator", "زکوٰۃ کیلکولیٹر")) {
        item {
            Text(
                L("Enter today's market rates per tola (11.664 g). Leave blank what you don't have.", "آج کے بازار کے نرخ فی تولہ (11.664 گرام) درج کریں۔ جو چیز نہیں، وہ خالی چھوڑ دیں۔"),
                color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
            )
        }
        item {
            RiseCard {
                Text(L("Gold & silver", "سونا اور چاندی"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoneyField(L("Gold (tola)", "سونا (تولہ)"), gold, { gold = it }, Modifier.weight(1f))
                    MoneyField(L("Rate / tola", "نرخ فی تولہ"), goldRate, { goldRate = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MoneyField(L("Silver (tola)", "چاندی (تولہ)"), silver, { silver = it }, Modifier.weight(1f))
                    MoneyField(L("Rate / tola", "نرخ فی تولہ"), silverRate, { silverRate = it }, Modifier.weight(1f))
                }
            }
        }
        item {
            RiseCard {
                Text(L("Cash & business", "نقدی اور کاروبار"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                MoneyField(L("Cash & bank balance (Rs)", "نقدی اور بینک بیلنس (روپے)"), cash, { cash = it })
                MoneyField(L("Business stock (Rs)", "کاروباری مال (روپے)"), business, { business = it })
                MoneyField(L("Money owed to you (Rs)", "دوسروں پر واجب الادا رقم (روپے)"), receivable, { receivable = it })
                MoneyField(L("Debts due now (Rs)", "فوری واجب الادا قرض (روپے)"), debts, { debts = it })
            }
        }
        item {
            RiseCard {
                Text(L("Nisab based on", "نصاب کی بنیاد"), color = RiseColors.Text, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Choices(NisabBasis.entries.toList(), basis, { it.label.str() }, { basis = it })
                Text(
                    L("Many Pakistani scholars use silver, which is lower, so more people give.", "پاکستان کے اکثر علماء چاندی کا نصاب لیتے ہیں جو کم ہے، تاکہ زیادہ لوگ زکوٰۃ دیں۔"),
                    color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
        item {
            RiseCard(brush = if (r.isDue) RiseColors.eidHero else RiseColors.prepHero) {
                Text(L("Net zakatable wealth", "قابلِ زکوٰۃ خالص مال"), color = Color.White.copy(alpha = 0.85f))
                Text(Fmt.money(r.netWealth), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (needRate) L("Enter the ${if (basis == NisabBasis.SILVER) "silver" else "gold"} rate to check nisab.", "نصاب جانچنے کے لیے ${if (basis == NisabBasis.SILVER) "چاندی" else "سونے"} کا نرخ درج کریں۔")
                    else L("Nisab: ${Fmt.money(r.nisab)}", "نصاب: ${Fmt.money(r.nisab)}"),
                    color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(10.dp))
                Text(L("Zakat due (2.5%)", "واجب زکوٰۃ (2.5%)"), color = Color.White)
                Text(Fmt.money(r.zakat), color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                if (!r.isDue && !needRate) {
                    Text(L("Below nisab — no zakat due. You can still give sadaqah. 🤲", "نصاب سے کم — زکوٰۃ واجب نہیں۔ صدقہ پھر بھی دے سکتے ہیں۔ 🤲"), color = Color.White)
                }
            }
        }
        item {
            Text(
                L(
                    "Zakat is due on wealth held for one lunar year. For 2026 the government's bank-deduction nisab was ${Fmt.money(Zakat.OFFICIAL_NISAB_2026_PKR)}. This is a guide — ask a scholar about your situation.",
                    "زکوٰۃ اس مال پر ہے جس پر ایک قمری سال گزر جائے۔ 2026 میں بینک کٹوتی کا سرکاری نصاب ${Fmt.money(Zakat.OFFICIAL_NISAB_2026_PKR)} تھا۔ یہ رہنمائی ہے — اپنی صورتحال کے لیے عالم سے پوچھیں۔",
                ),
                color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Composable
fun MoneyField(label: String, value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() || it == '.' || it == ',' }.take(14)) },
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth().padding(top = 6.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RiseColors.Gold,
            unfocusedBorderColor = RiseColors.Stroke,
            focusedLabelColor = RiseColors.Gold,
            unfocusedLabelColor = RiseColors.Dim,
            focusedTextColor = RiseColors.Text,
            unfocusedTextColor = RiseColors.Text,
            cursorColor = RiseColors.Gold,
        ),
    )
}

// ------------------------------------------------------------------- fitrana

@Composable
fun FitranaScreen() {
    var members by rememberSaveable { mutableIntStateOf(4) }
    var rateId by rememberSaveable { mutableStateOf(Fitrana.rates.first().id) }
    var custom by rememberSaveable { mutableStateOf("") }
    var fidyaFasts by rememberSaveable { mutableIntStateOf(0) }
    val chosen = Fitrana.rates.first { it.id == rateId }
    val rate = custom.toIntOrNull()?.takeIf { it > 0 } ?: chosen.perPerson

    PageFrame(L("Fitrana & Fidya", "فطرانہ و فدیہ")) {
        item {
            RiseCard {
                Text(L("Fitrana (Sadaqat-ul-Fitr)", "فطرانہ (صدقۃ الفطر)"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                Text(L("Give for every family member before the Eid prayer.", "عید کی نماز سے پہلے گھر کے ہر فرد کی طرف سے ادا کریں۔"), color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
                Stepper(L("Family members", "گھر کے افراد"), members, { members = it }, 1..30)
                Text(L("Pay according to", "ادائیگی کی بنیاد"), color = RiseColors.Text, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(6.dp))
                Fitrana.rates.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 8.dp)) {
                        row.forEach { fr ->
                            val on = fr.id == rateId && custom.isBlank()
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (on) RiseColors.Gold else RiseColors.CardHigh)
                                    .clickable { rateId = fr.id; custom = "" }
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(fr.name.str(), color = if (on) RiseColors.Night else RiseColors.Text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                Text("Rs ${Fmt.num(fr.perPerson.toLong())}", color = if (on) RiseColors.Night else RiseColors.Gold, fontWeight = FontWeight.Bold)
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                MoneyField(L("Or your local rate per person (Rs)", "یا اپنے علاقے کی فی کس شرح (روپے)"), custom, { custom = it.filter(Char::isDigit) })
                Spacer(Modifier.height(12.dp))
                Text(L("Total Fitrana", "کل فطرانہ"), color = RiseColors.Dim)
                Text(Fmt.money(Fitrana.fitrana(members, rate).toDouble()), color = RiseColors.Text, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Text(
                    L(
                        "Minimum rates set by Pakistan's Council of Islamic Ideology for ${Fitrana.RATES_YEAR}. Those who can afford it are encouraged to give by dates, raisins or munaqqa. Check the new rates announced before Ramadan.",
                        "${Fitrana.RATES_YEAR} کے لیے اسلامی نظریاتی کونسل کی کم از کم شرح۔ استطاعت رکھنے والے کھجور، کشمش یا منقیٰ کے حساب سے دیں۔ رمضان سے پہلے اعلان ہونے والی نئی شرح دیکھ لیں۔",
                    ),
                    color = RiseColors.Muted, style = MaterialTheme.typography.labelSmall,
                )
            }
        }
        item {
            RiseCard {
                Text(L("Fidya", "فدیہ"), color = RiseColors.Gold, fontWeight = FontWeight.Bold)
                Text(
                    L("For those who cannot fast and cannot make it up later (old age, chronic illness). One fidya per fast equals one person's Fitrana.", "ان کے لیے جو روزہ نہیں رکھ سکتے اور بعد میں بھی قضا ممکن نہیں (بڑھاپا، دائمی بیماری)۔ ایک روزے کا فدیہ ایک فرد کے فطرانے کے برابر ہے۔"),
                    color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall,
                )
                Stepper(L("Fasts", "روزے"), fidyaFasts, { fidyaFasts = it }, 0..30)
                Text(Fmt.money(Fitrana.fidya(fidyaFasts, rate).toDouble()), color = RiseColors.Text, fontSize = 26.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
