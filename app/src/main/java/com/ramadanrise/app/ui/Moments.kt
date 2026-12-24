package com.ramadanrise.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.em
import com.ramadanrise.app.core.Duas
import com.ramadanrise.app.data.Celebration
import com.ramadanrise.app.data.MomentKind
import kotlin.math.PI
import kotlin.math.cos

// The big moments. They are where the app says "well done", so they are full-screen, warm and lit, and they always
// end with one clear button. They use the same lamplight colours in every look.

private val MomentGround = Color(0xFF110603)
private val MomentTitle = Color(0xFFFFF6E6)
private val MomentText = Color(0xE0FFF0DE)
private val MomentLink = Color(0xFFFFC970)

private val emoji = Regex("[\\x{2190}-\\x{21FF}\\x{2300}-\\x{23FF}\\x{2460}-\\x{27BF}\\x{2B00}-\\x{2BFF}\\x{1F000}-\\x{1FAFF}\\x{FE0F}\\x{200D}]")

/** The text without emoji: the pictures here say it instead. */
fun stripEmoji(text: String): String = emoji.replace(text, "").replace(Regex("\\s{2,}"), " ").trim()

/**
 * A celebration, over the whole screen: a fast kept lights a big lantern, all five prayers light five, a badge turns
 * and shines. An excused day gets a quiet silver lantern, a missed one a gentle word. A tap on the button closes it.
 */
@Composable
fun CelebrationMoment(c: Celebration, onDismiss: () -> Unit) {
    val nav = LocalNav.current
    val ctx = LocalContext.current
    val view = LocalView.current
    val lively = c.kind != MomentKind.MISSED && c.kind != MomentKind.EXCUSED
    LaunchedEffect(c) { Moments.celebrate(ctx, view, chime = lively) }
    BackHandler(onBack = onDismiss)
    val rise = remember(c) { Animatable(0f) }
    LaunchedEffect(c) { rise.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
    val badge = c.badges.lastOrNull()
    val medal = c.kind == MomentKind.BADGE && badge != null
    val title = when {
        c.kind == MomentKind.FAST -> L("Day ${c.day} kept", "روزہ ${c.day} مکمل")
        c.kind == MomentKind.PERFECT -> L("All five prayers", "پانچوں نمازیں")
        medal -> L("New badge", "نیا بیج")
        else -> stripEmoji(c.title.str())
    }
    val sub = when {
        medal -> badge!!.badge.title.str() + " · " + badge.tier.label.str()
        c.kind == MomentKind.PERFECT -> L("Five lanterns lit today. ", "آج پانچوں قندیلیں روشن ہیں۔ ") + stripEmoji(c.message.str())
        else -> stripEmoji(c.message.str())
    }
    val chip = when {
        c.kind == MomentKind.PERFECT && c.streak > 1 -> L("${c.streak} perfect days in a row", "مسلسل ${c.streak} مکمل دن")
        c.kind == MomentKind.PERFECT -> L("Perfect day", "مکمل دن")
        c.streak > 1 && (c.kind == MomentKind.FAST || c.kind == MomentKind.EXCUSED) -> L("${c.streak}-day streak", "${c.streak} دن کا تسلسل")
        else -> null
    }
    val share: String? = when (c.kind) {
        MomentKind.FAST -> "journey"
        MomentKind.PERFECT -> "today"
        MomentKind.WELCOME -> null
        else -> badge?.let { "badge:${it.badge.id}:${it.tier.ordinal}" }
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(MomentGround)
            .clickable(remember { MutableInteractionSource() }, indication = null) { }
            .semantics { contentDescription = title },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    0f to Color(0x6BFFBE5A), .3f to Color(0x4D783214), .62f to Color(0x00100603),
                    center = Offset(size.width / 2, size.height * .34f), radius = size.maxDimension * .62f,
                ),
            )
        }
        StarsCanvas(Modifier.fillMaxWidth().height(300.dp), 18, 77, .8f)
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(Modifier.size(300.dp, 220.dp), contentAlignment = Alignment.Center) {
                BreathingGlow(Modifier.size(280.dp).offset(y = 8.dp))
                when {
                    medal -> Medal(tierColor(badge!!.tier))
                    c.kind == MomentKind.EXCUSED -> Lantern(LanternState.EXCUSED, Modifier.offset(y = (-10).dp), width = 112.dp, sway = true)
                    c.kind == MomentKind.PERFECT -> Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(5) { Lantern(LanternState.LIT, width = 40.dp, sway = true) }
                    }
                    c.kind == MomentKind.MISSED -> IconDisc(RiseIcons.Sprout, Color(0xFF86EBC0), size = 112.dp, iconSize = 56.dp, fill = Color(0x264FD69C))
                    else -> Lantern(LanternState.LIT, Modifier.offset(y = (-10).dp), width = 112.dp, sway = true)
                }
                if (lively) {
                    Sparks(1, Modifier.matchParentSize(), centerY = .45f, rMin = 90f, rMax = 175f, n = 30, seed = 11)
                    SparkFountain(Modifier.matchParentSize(), n = 12)
                }
            }
            val lift = Modifier.graphicsLayer { translationY = (1 - rise.value) * 18.dp.toPx(); alpha = rise.value }
            Text(
                title, color = MomentTitle, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, fontFamily = HeadingFontFor(), lineHeight = 1.2.em),
                modifier = lift.padding(top = 22.dp),
            )
            Text(sub, color = MomentText, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge, modifier = lift.padding(top = 8.dp))
            if (chip != null) StreakChip(chip, Modifier.padding(top = 18.dp), onDark = true)
            if (c.kind == MomentKind.FAST && c.length > 0) MonthDots(c.lit, c.length, c.day, Modifier.padding(top = 26.dp))
            if (!medal) {
                c.badges.forEach { u ->
                    Text(
                        L("New badge: ", "نیا بیج: ") + u.badge.title.str() + " · " + u.tier.label.str(),
                        color = MomentLink, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                }
            }
            Spacer(Modifier.height(34.dp))
            MainButton(
                when (c.kind) {
                    MomentKind.MISSED -> L("In sha Allah", "ان شاء اللہ")
                    MomentKind.WELCOME -> L("Bismillah", "بسم اللہ")
                    else -> L("Alhamdulillah", "الحمدللہ")
                },
                onDismiss, colors = ButtonInk.Gold,
            )
            if (share != null) {
                Row(
                    Modifier
                        .padding(top = 10.dp)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .clickable(role = Role.Button) { onDismiss(); nav.open(Page.SHARE, share) }
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(RiseIcons.Share, null, tint = MomentLink, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (medal) L("Share this badge", "یہ بیج شیئر کریں") else L("Share as a story", "اسٹوری شیئر کریں"),
                        color = MomentLink, style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

/** The month as dots: lit ones for the days done, a ring for today, faint ones for the days to come. */
@Composable
private fun MonthDots(lit: Int, length: Int, day: Int, modifier: Modifier = Modifier) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        val rows = (length + 14) / 15
        Canvas(Modifier.size(width = 236.dp, height = (rows * 16).dp)) {
            val gap = size.width / 15f
            val r = 4.dp.toPx()
            for (i in 0 until length) {
                val col = i % 15
                val row = i / 15
                val x = gap * (if (rtl) 14 - col else col) + gap / 2
                val y = row * 16.dp.toPx() + 8.dp.toPx()
                if (i < lit) {
                    drawCircle(Color(0x66FFC25C), r * 2f, Offset(x, y))
                    drawCircle(Color(0xFFFFC25C), r, Offset(x, y))
                } else drawCircle(Color(0x33FFF0DE), r, Offset(x, y))
            }
        }
        val left = (length - day).coerceAtLeast(0)
        Text(
            if (left == 0) L("The whole month is lit", "پورا مہینہ روشن ہو گیا")
            else L("$left more days to light", "مزید $left دن روشن کرنے ہیں"),
            color = MomentText, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp),
        )
    }
}

/** A medal in its tier's colour that turns slowly, like a coin catching the light. */
@Composable
private fun Medal(color: Color) {
    val turn by rememberLoop(6000, still = 0f)
    Box(
        Modifier
            .size(132.dp)
            .graphicsLayer {
                val e = (0.5f - 0.5f * cos(PI.toFloat() * turn))
                rotationY = 360f * e
                cameraDistance = 12 * density
            }
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(color.copy(alpha = 1f), lerpTo(color, Color.White, .35f), color)))
            .border(4.dp, Color(0x66FFFFFF), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(RiseIcons.Medal, null, tint = Color(0xFF2A1206), modifier = Modifier.size(64.dp))
    }
}

private fun lerpTo(a: Color, b: Color, t: Float) = Color(
    a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f,
)

@Composable
private fun HeadingFontFor() = if (LocalLang.current == com.ramadanrise.app.core.Lang.UR) Gulzar else HeadingFont

// ------------------------------------------------------------------ Iftar time

/** The sky at Iftar: the sun just down, the city dark against it. */
private val iftarSky = arrayOf(
    0f to Color(0xFF1A1440), .22f to Color(0xFF3E2160), .44f to Color(0xFF87365E), .62f to Color(0xFFD2583F),
    .73f to Color(0xFFF08F45), .82f to Color(0xFFFFC066), .86f to Color(0xFFFFD98A), 1f to Color(0xFFFFD98A),
)

/**
 * Iftar time: when the app opens in the hour after Iftar and the day's fast isn't marked yet, the screen turns to
 * sunset with the dua for breaking the fast. One button marks the fast; "Not today" opens the other answers.
 */
@Composable
fun IftarMoment(day: Int, timeLine: String, onKept: () -> Unit, onNotToday: () -> Unit, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val dua = remember { Duas.byId("iftar_sunnah") }
    val moon = remember { MoonPhase(.12f, true) }
    val ground = Color(0xFF1F0D09)
    val urdu = LocalLang.current == com.ramadanrise.app.core.Lang.UR
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(ground)
            .clickable(remember { MutableInteractionSource() }, indication = null) { },
    ) {
        val minH = maxHeight
        // The sky runs down to the skyline, and the skyline always stands just above the buttons: on a tall screen
        // the sky grows; on a short one the page scrolls.
        Layout(
            content = {
                Canvas(Modifier) {
                    val g = size.height
                    drawRect(Brush.verticalGradient(*iftarSky, startY = 0f, endY = g))
                    drawCircle(
                        Brush.radialGradient(listOf(Color(0xE6FFDC96), Color(0x00FFAA50)), Offset(size.width / 2, g - 30.dp.toPx()), 210.dp.toPx()),
                        210.dp.toPx(), Offset(size.width / 2, g - 30.dp.toPx()),
                    )
                    val ch = 86.dp.toPx()
                    drawPath(skylinePath(size.width, ch, density).also { it.translate(Offset(0f, g - ch + 1)) }, ground)
                    // Opposite the close button, which swaps sides in Urdu.
                    val mx = if (layoutDirection == LayoutDirection.Rtl) size.width - 56.dp.toPx() else 56.dp.toPx()
                    drawMoon(Offset(mx, statusTop.toPx() + 64.dp.toPx()), 15.dp.toPx(), moon)
                }
                Column(
                    Modifier.statusBarsPadding().padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                        Spacer(Modifier.weight(1f))
                        val closeLabel = L("Close", "بند کریں")
                        Box(
                            Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0x520F0A1E))
                                .border(1.dp, Color(0x3DFFF0DC), CircleShape)
                                .clickable(role = Role.Button, onClick = onClose)
                                .semantics { contentDescription = closeLabel },
                            contentAlignment = Alignment.Center,
                        ) { Icon(RiseIcons.Close, null, tint = SkyInk.Title, modifier = Modifier.size(20.dp)) }
                    }
                    Text(timeLine.uppercase(), color = Color(0xFFFFD98A), style = numStyle(12f, FontWeight.SemiBold).copy(letterSpacing = 2.sp).onSky(), modifier = Modifier.padding(top = 18.dp), textAlign = TextAlign.Center)
                    Text(
                        L("Iftar time", "افطار کا وقت"), color = SkyInk.Title, textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp, fontFamily = HeadingFontFor()).onSky(glow = true),
                        modifier = Modifier.padding(top = 6.dp).then(if (urdu) Modifier.squash(76.dp) else Modifier),
                    )
                    Text(L("Alhamdulillah, you made it.", "الحمدللہ، آپ نے روزہ پورا کیا۔"), color = SkyInk.Text, style = MaterialTheme.typography.bodyLarge.onSky(), modifier = Modifier.padding(top = 4.dp), textAlign = TextAlign.Center)
                    if (dua != null) {
                        Column(
                            Modifier
                                .padding(top = 26.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0x47280A28))
                                .border(1.dp, Color(0x33FFDCB4), RoundedCornerShape(22.dp))
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(L("DUA AFTER BREAKING THE FAST", "روزہ افطار کرنے کی دعا"), color = Color(0xFFFFD98A), style = MaterialTheme.typography.labelSmall.copy(letterSpacing = if (LocalLang.current == com.ramadanrise.app.core.Lang.UR) 0.sp else 1.6.sp), textAlign = TextAlign.Center)
                            Spacer(Modifier.height(8.dp))
                            ArabicText(dua.arabic, 24, Color.White)
                            if (LocalLang.current != com.ramadanrise.app.core.Lang.UR) {
                                Text(dua.transliteration, color = Color(0xCCFFF3E4), style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                            }
                            Text(dua.meaning.str(), color = SkyInk.Text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                            Text(dua.source.str(), color = Color(0xB3FFF3E4), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
                Column(
                    Modifier.navigationBarsPadding().padding(start = 24.dp, end = 24.dp, top = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    MainButton(L("I kept my fast", "میں نے روزہ رکھا"), onKept, icon = RiseIcons.Tick, colors = ButtonInk.Gold)
                    Box(
                        Modifier
                            .padding(top = 8.dp, bottom = 16.dp)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(role = Role.Button, onClick = onNotToday)
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(L("Not today", "آج نہیں"), color = MomentLink, style = MaterialTheme.typography.labelLarge) }
                }
            },
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        ) { parts, c ->
            val w = c.maxWidth
            val body = parts[1].measure(Constraints.fixedWidth(w))
            val foot = parts[2].measure(Constraints.fixedWidth(w))
            val total = maxOf(minH.roundToPx(), body.height + (86.dp + 28.dp).roundToPx() + foot.height)
            val groundTop = total - foot.height
            val sky = parts[0].measure(Constraints.fixed(w, groundTop))
            layout(w, total) {
                sky.place(0, 0)
                body.place(0, 0)
                foot.place(0, groundTop)
            }
        }
    }
}

/** Day $day · 5:54 PM in Lahore. */
@Composable
fun iftarLine(day: Int, time: String, city: String): String = L("Day $day · $time in $city", "$day رمضان · $city میں $time")
