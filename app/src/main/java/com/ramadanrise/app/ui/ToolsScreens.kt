package com.ramadanrise.app.ui

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.HapticFeedbackConstants
import androidx.compose.material3.Icon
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
import androidx.compose.foundation.selection.selectableGroup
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

/** A page opened from a tab: Back, the title, a scrolling list, and the page's main action docked at the bottom when it has one. */
@Composable
fun PageFrame(
    title: String,
    action: Pair<String, () -> Unit>? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    val nav = LocalNav.current
    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        TopBar(title, onBack = { nav.pop() })
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = Margin, end = Margin, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
        if (action != null) MainAction(action.first, action.second)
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
    var picking by remember { mutableStateOf(false) }

    fun count() {
        val c = Repo.addDhikr(period.hijriYear, dayKey, 1, goal, ramadanDay)
        val n = today + 1
        view.performHapticFeedback(if (n % 33 == 0 || c != null) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP)
        if (c != null) nav.celebrate(c)
    }

    // The count is the page's main action, docked where every main action is.
    PageFrame(L("Tasbeeh", "تسبیح"), action = L("Count one", "ایک گنیں") to { count() }) {
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                ArabicText(phrases[phrase].first, size = 30)
                MutedText(phrases[phrase].second)
                Link(L("Change the phrase", "ذکر بدلیں"), { picking = true })
            }
        }
        item {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(8.dp))
                Ring(today / goal.toFloat(), size = 220.dp, stroke = 10.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$today", color = RiseColors.Text, style = CountdownStyle)
                        MutedText(L("of $goal today", "آج $goal میں سے"))
                    }
                }
                Spacer(Modifier.height(16.dp))
                MutedText(
                    L(
                        "Rounds of 33 today: ${today / 33} · This Ramadan: ${Fmt.num(log.dhikrTotal)}",
                        "آج 33 کے چکر: ${today / 33} · اس رمضان: ${Fmt.num(log.dhikrTotal)}",
                    ),
                    align = TextAlign.Center,
                )
                Link(L("Start today's count again", "آج کی گنتی دوبارہ شروع کریں"), { Repo.resetDhikrToday(period.hijriYear, dayKey) }, chevron = false)
            }
        }
        item {
            MutedText(
                L("“Verily, in the remembrance of Allah do hearts find rest.” Quran 13:28", "”خبردار! اللہ کے ذکر ہی سے دلوں کو اطمینان ملتا ہے۔“ القرآن 13:28"),
                Modifier.fillMaxWidth().padding(top = 8.dp), align = TextAlign.Center,
            )
        }
    }

    if (picking) {
        RiseSheet(onDismiss = { picking = false }) {
            TitleText(L("Choose a phrase", "ذکر منتخب کریں"))
            Spacer(Modifier.height(8.dp))
            Column(Modifier.selectableGroup()) {
                phrases.forEachIndexed { i, p ->
                    RadioRow(p.second, i == phrase, { phrase = i; picking = false }, sub = p.first)
                }
            }
            Link(L("Cancel", "منسوخ"), { picking = false }, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp), chevron = false)
        }
    }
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
                        aligned -> L("You're facing the Qibla", "آپ کا رخ قبلہ کی طرف ہے")
                        hasSensor -> L("Turn until the arrow points up", "گھومیں یہاں تک کہ تیر اوپر کی طرف ہو")
                        else -> L("Qibla direction, with north at the top", "قبلہ کی سمت، شمال اوپر کی طرف")
                    },
                    color = if (aligned) RiseColors.Progress else RiseColors.Text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(16.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(Modifier.size(290.dp), contentAlignment = Alignment.Center) {
                        // The dial turns with the phone so "N" always points north and the Kaaba to Makkah.
                        Box(Modifier.size(290.dp).rotate(if (hasSensor) -heading else 0f)) {
                            Canvas(Modifier.matchParentSize()) {
                                val r = size.minDimension / 2
                                drawCircle(RiseColors.Hairline2, r - 0.5.dp.toPx(), style = Stroke(1.dp.toPx()))
                                for (deg in 0 until 360 step 15) {
                                    rotate(deg.toFloat()) {
                                        val long = deg % 90 == 0
                                        if (long) {
                                            drawLine(
                                                RiseColors.Text,
                                                Offset(center.x, center.y - r + 8.dp.toPx()),
                                                Offset(center.x, center.y - r + 20.dp.toPx()),
                                                strokeWidth = 2.dp.toPx(),
                                            )
                                        } else {
                                            drawLine(
                                                RiseColors.Dim,
                                                Offset(center.x, center.y - r + 10.dp.toPx()),
                                                Offset(center.x, center.y - r + 18.dp.toPx()),
                                                strokeWidth = 1.dp.toPx(),
                                            )
                                        }
                                    }
                                }
                            }
                            Text("N", color = RiseColors.Text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.align(Alignment.TopCenter).padding(top = 26.dp))
                            Box(Modifier.matchParentSize().rotate(qibla.toFloat())) {
                                Icon(RiseIcons.Kaaba, contentDescription = L("Kaaba", "کعبہ"), tint = RiseColors.Text, modifier = Modifier.align(Alignment.TopCenter).padding(top = 24.dp).size(30.dp))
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
                            drawPath(path, if (aligned) RiseColors.Progress else RiseColors.Text)
                            drawCircle(RiseColors.Text, 5.dp.toPx())
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                BodyText(L("Qibla: ${qibla.roundToInt()}° from true north", "قبلہ: شمال سے ${qibla.roundToInt()}° پر"))
                MutedText(L("${city.name.en} to Makkah: ${Fmt.num(distance.roundToInt().toLong())} km", "${city.name.ur} سے مکہ: ${Fmt.num(distance.roundToInt().toLong())} کلومیٹر"))
            }
        }
        item {
            MutedText(
                when {
                    !hasSensor -> L(
                        "This phone has no compass sensor. Face ${qibla.roundToInt()}° clockwise from north (use the sun or a map).",
                        "اس فون میں کمپاس سینسر نہیں۔ شمال سے گھڑی کی سمت ${qibla.roundToInt()}° کی طرف رخ کریں۔",
                    )
                    accuracyLow -> L(
                        "The compass needs calibrating: move your phone in a figure-8 a few times, away from metal and magnets.",
                        "کمپاس کیلیبریٹ کریں: فون کو کئی بار 8 کی شکل میں گھمائیں، دھات اور مقناطیس سے دور رہ کر۔",
                    )
                    else -> L(
                        "Hold the phone flat, away from metal, speakers and magnets. Phone compasses can be off by a few degrees.",
                        "فون کو سیدھا رکھیں، دھات، اسپیکر اور مقناطیس سے دور۔ فون کمپاس میں چند ڈگری کا فرق ہو سکتا ہے۔",
                    )
                },
                Modifier.fillMaxWidth(), align = TextAlign.Center,
            )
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
            MutedText(L("Enter today's market rates per tola (11.664 g). Leave blank what you don't have.", "آج کے بازار کے نرخ فی تولہ (11.664 گرام) درج کریں۔ جو چیز نہیں، وہ خالی چھوڑ دیں۔"))
        }
        item {
            Section(L("Gold and silver", "سونا اور چاندی"), top = 8.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MoneyField(L("Gold (tola)", "سونا (تولہ)"), gold, { gold = it }, Modifier.weight(1f))
                    MoneyField(L("Rate per tola", "نرخ فی تولہ"), goldRate, { goldRate = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MoneyField(L("Silver (tola)", "چاندی (تولہ)"), silver, { silver = it }, Modifier.weight(1f))
                    MoneyField(L("Rate per tola", "نرخ فی تولہ"), silverRate, { silverRate = it }, Modifier.weight(1f))
                }
            }
        }
        item {
            Section(L("Cash and business", "نقدی اور کاروبار"), top = 16.dp) {
                MoneyField(L("Cash and bank balance (Rs)", "نقدی اور بینک بیلنس (روپے)"), cash, { cash = it })
                MoneyField(L("Business stock (Rs)", "کاروباری مال (روپے)"), business, { business = it })
                MoneyField(L("Money owed to you (Rs)", "دوسروں پر واجب الادا رقم (روپے)"), receivable, { receivable = it })
                MoneyField(L("Debts due now (Rs)", "فوری واجب الادا قرض (روپے)"), debts, { debts = it })
            }
        }
        item {
            Section(L("Nisab based on", "نصاب کی بنیاد"), sub = L("Many Pakistani scholars use silver, which is lower, so more people give.", "پاکستان کے اکثر علماء چاندی کا نصاب لیتے ہیں جو کم ہے، تاکہ زیادہ لوگ زکوٰۃ دیں۔"), top = 16.dp) {
                Choices(NisabBasis.entries.toList(), basis, { it.label.str() }, { basis = it }, Modifier.padding(top = 4.dp))
            }
        }
        item {
            Section(L("Zakat due (2.5%)", "واجب زکوٰۃ (2.5%)"), top = 16.dp) {
                Text(Fmt.money(r.zakat), color = RiseColors.Text, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 12.dp))
                if (!r.isDue && !needRate) {
                    MutedText(L("Below nisab, so no zakat is due. You can still give sadaqah.", "نصاب سے کم، اس لیے زکوٰۃ واجب نہیں۔ صدقہ پھر بھی دے سکتے ہیں۔"))
                }
                Spacer(Modifier.height(8.dp))
                Hairline()
                InfoRow(L("Net zakatable wealth", "قابلِ زکوٰۃ خالص مال"), Fmt.money(r.netWealth))
                if (needRate) {
                    InfoRow(L("Nisab", "نصاب"), sub = L("Enter the ${if (basis == NisabBasis.SILVER) "silver" else "gold"} rate to check nisab.", "نصاب جانچنے کے لیے ${if (basis == NisabBasis.SILVER) "چاندی" else "سونے"} کا نرخ درج کریں۔"))
                } else {
                    InfoRow(L("Nisab", "نصاب"), Fmt.money(r.nisab))
                }
            }
        }
        item {
            MutedText(
                L(
                    "Zakat is due on wealth held for one lunar year. For 2026 the government's bank-deduction nisab was ${Fmt.money(Zakat.OFFICIAL_NISAB_2026_PKR)}. This is a guide: ask a scholar about your situation.",
                    "زکوٰۃ اس مال پر ہے جس پر ایک قمری سال گزر جائے۔ 2026 میں بینک کٹوتی کا سرکاری نصاب ${Fmt.money(Zakat.OFFICIAL_NISAB_2026_PKR)} تھا۔ یہ رہنمائی ہے: اپنی صورتحال کے لیے عالم سے پوچھیں۔",
                ),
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
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth().padding(top = 10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RiseColors.Tap,
            unfocusedBorderColor = RiseColors.Hairline2,
            focusedLabelColor = RiseColors.Tap,
            unfocusedLabelColor = RiseColors.Dim,
            focusedTextColor = RiseColors.Text,
            unfocusedTextColor = RiseColors.Text,
            cursorColor = RiseColors.Tap,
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

    PageFrame(L("Fitrana and fidya", "فطرانہ و فدیہ")) {
        item {
            Section(L("Fitrana (Sadaqat-ul-Fitr)", "فطرانہ (صدقۃ الفطر)"), sub = L("Give for every family member before the Eid prayer.", "عید کی نماز سے پہلے گھر کے ہر فرد کی طرف سے ادا کریں۔"), top = 0.dp) {
                Stepper(L("Family members", "گھر کے افراد"), members, { members = it }, 1..30)
                Hairline()
            }
        }
        item {
            Section(L("Pay according to", "ادائیگی کی بنیاد"), top = 8.dp) {
                Column(Modifier.selectableGroup().padding(top = 4.dp)) {
                    Fitrana.rates.forEach { fr ->
                        RadioRow(
                            fr.name.str(), fr.id == rateId && custom.isBlank(), { rateId = fr.id; custom = "" },
                            sub = L("Rs ${Fmt.num(fr.perPerson.toLong())} per person", "فی کس ${Fmt.num(fr.perPerson.toLong())} روپے"),
                        )
                    }
                }
                MoneyField(L("Or your local rate per person (Rs)", "یا اپنے علاقے کی فی کس شرح (روپے)"), custom, { custom = it.filter(Char::isDigit) })
            }
        }
        item {
            Section(L("Total Fitrana", "کل فطرانہ"), top = 16.dp) {
                Text(Fmt.money(Fitrana.fitrana(members, rate).toDouble()), color = RiseColors.Text, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 12.dp))
                MutedText(
                    L(
                        "Minimum rates set by Pakistan's Council of Islamic Ideology for ${Fitrana.RATES_YEAR}. Those who can afford it are encouraged to give by dates, raisins or munaqqa. Check the new rates announced before Ramadan.",
                        "${Fitrana.RATES_YEAR} کے لیے اسلامی نظریاتی کونسل کی کم از کم شرح۔ استطاعت رکھنے والے کھجور، کشمش یا منقیٰ کے حساب سے دیں۔ رمضان سے پہلے اعلان ہونے والی نئی شرح دیکھ لیں۔",
                    ),
                    Modifier.padding(top = 8.dp),
                )
            }
        }
        item {
            Section(
                L("Fidya", "فدیہ"),
                sub = L("For those who cannot fast and cannot make it up later (old age, chronic illness). One fidya per fast equals one person's Fitrana.", "ان کے لیے جو روزہ نہیں رکھ سکتے اور بعد میں بھی قضا ممکن نہیں (بڑھاپا، دائمی بیماری)۔ ایک روزے کا فدیہ ایک فرد کے فطرانے کے برابر ہے۔"),
                top = 16.dp,
            ) {
                Stepper(L("Fasts", "روزے"), fidyaFasts, { fidyaFasts = it }, 0..30)
                Hairline()
                InfoRow(L("Fidya to give", "ادا کرنے کا فدیہ"), Fmt.money(Fitrana.fidya(fidyaFasts, rate).toDouble()))
            }
        }
    }
}
