package com.ramadanrise.app.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ramadanrise.app.R
import com.ramadanrise.app.data.Repo
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

// "Noor": Ramadan is a month of light. Every fast, prayer and good deed lights a lantern, under the real sky
// outside. This file holds the parts that make the app feel alive: the sky, the moon, the skyline, lanterns,
// sparks, and the buttons. Motion is gentle, stops when the phone asks for less motion, and never carries meaning
// on its own: every state also has its own shape, colour and words.

// ------------------------------------------------------------------ motion

/** True when the phone is set to remove animations. Tests also cancel looping motion, so screens stay still there. */
@Composable
fun rememberReducedMotion(): Boolean {
    val ctx = LocalContext.current
    return remember(ctx) {
        runCatching { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) }.getOrDefault(1f) == 0f
    }
}

/** A 0..1 phase that loops every [periodMs]; it stays at [still] when motion is reduced. */
@Composable
fun rememberLoop(periodMs: Int, still: Float = 0f): State<Float> {
    if (rememberReducedMotion()) return remember { mutableFloatStateOf(still) }
    val t = rememberInfiniteTransition(label = "loop")
    return t.animateFloat(0f, 1f, infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart), label = "phase")
}

/** A soft chime and a light buzz for the big moments. Both follow the "Sound and vibration" setting; the chime only plays when the ringer is on. */
object Moments {
    fun celebrate(ctx: Context, view: View, chime: Boolean = true) {
        if (!Repo.settings.value.moments) return
        view.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
        if (chime) chime(ctx)
    }

    /** The chime alone (the tasbeeh has its own buzz). Off with the "Sound and vibration" setting or a silent ringer. */
    fun chime(ctx: Context) {
        if (!Repo.settings.value.moments) return
        val am = ctx.getSystemService(AudioManager::class.java) ?: return
        if (am.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        runCatching {
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val player = MediaPlayer.create(ctx, R.raw.chime, attrs, am.generateAudioSessionId()) ?: return
            player.setVolume(0.55f, 0.55f)
            player.setOnCompletionListener { it.release() }
            player.start()
        }
    }

    /** A light tap for small choices. */
    fun tap(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
}

// ------------------------------------------------------------------ colours used on the sky (the same in every look)

object SkyInk {
    val Title = Color(0xFFFFF6EA)
    val Text = Color(0xFFFFF3E4)
    val Soft = Color(0xC7FFF3E4)
    val Shadow = Shadow(Color(0x730A081E), Offset(0f, 2f), 18f)
    val Glow = Shadow(Color(0x8CFFC878), Offset.Zero, 52f)
}

// ------------------------------------------------------------------ the sky

/** The sky at a time of day. Each one keeps white text readable. */
enum class SkyKind(val stops: Array<Pair<Float, Color>>, val stars: Int, val starAlpha: Float, val warm: Float) {
    NIGHT(arrayOf(0f to Color(0xFF040A22), .45f to Color(0xFF0B1A48), .8f to Color(0xFF16306E), 1f to Color(0xFF1F3F86)), 30, 1f, 0f),
    SEHRI(arrayOf(0f to Color(0xFF060B26), .45f to Color(0xFF0F1D50), .8f to Color(0xFF22306F), 1f to Color(0xFF3A3A7E)), 26, .9f, 0f),
    DAWN(arrayOf(0f to Color(0xFF121A45), .4f to Color(0xFF2A306C), .66f to Color(0xFF55457F), .86f to Color(0xFF9A5F86), 1f to Color(0xFFE79A7A)), 12, .55f, .35f),
    DAY(arrayOf(0f to Color(0xFF0D2457), .42f to Color(0xFF1C4589), .72f to Color(0xFF3567A8), .9f to Color(0xFF5F7FB6), 1f to Color(0xFFB59A86)), 0, 0f, .3f),
    AFTERNOON(arrayOf(0f to Color(0xFF0E1F4D), .4f to Color(0xFF22417F), .66f to Color(0xFF4A5590), .84f to Color(0xFF9A6170), 1f to Color(0xFFE8995A)), 0, 0f, .5f),
    SUNSET(arrayOf(0f to Color(0xFF1A1440), .25f to Color(0xFF3E2160), .5f to Color(0xFF87365E), .7f to Color(0xFFD2583F), .84f to Color(0xFFF08F45), 1f to Color(0xFFFFC066)), 6, .5f, .7f),
    EVENING(arrayOf(0f to Color(0xFF070C2B), .5f to Color(0xFF15245C), .82f to Color(0xFF2C3170), 1f to Color(0xFF5B3B70)), 18, .8f, .15f),
}

/** Picks the sky for [now] from the day's times. */
fun skyAt(now: java.time.ZonedDateTime, t: com.ramadanrise.app.core.DayTimes): SkyKind = when {
    now.isBefore(t.fajr.minusMinutes(75)) -> SkyKind.NIGHT
    now.isBefore(t.fajr) -> SkyKind.SEHRI
    now.isBefore(t.sunrise.plusMinutes(30)) -> SkyKind.DAWN
    now.isBefore(t.asr) -> SkyKind.DAY
    now.isBefore(t.maghrib.minusMinutes(45)) -> SkyKind.AFTERNOON
    now.isBefore(t.maghrib.plusMinutes(25)) -> SkyKind.SUNSET
    now.isBefore(t.isha.plusMinutes(20)) -> SkyKind.EVENING
    else -> SkyKind.NIGHT
}

/** How much of the moon is lit tonight, and whether it is growing. */
data class MoonPhase(val lit: Float, val waxing: Boolean)

private const val SYNODIC = 29.530588853

fun moonPhaseAt(epochSec: Long): MoonPhase {
    val jd = epochSec / 86_400.0 + 2_440_587.5
    val age = ((jd - 2_451_550.1) % SYNODIC + SYNODIC) % SYNODIC
    return MoonPhase(((1 - cos(2 * PI * age / SYNODIC)) / 2).toFloat(), age < SYNODIC / 2)
}

private class Star(val x: Float, val y: Float, val r: Float, val alpha: Float, val offset: Float, val speed: Int)

private fun makeStars(n: Int, seed: Int): List<Star> {
    val rnd = Random(seed)
    return List(n) {
        val y = rnd.nextFloat()
        Star(
            x = 0.02f + rnd.nextFloat() * 0.96f,
            y = y,
            r = if (rnd.nextFloat() < .1f) 1.5f else listOf(.7f, .8f, 1f, 1.2f)[rnd.nextInt(4)],
            alpha = 1f - y * .55f,
            offset = rnd.nextFloat(),
            speed = 1 + rnd.nextInt(2),
        )
    }
}

/** Twinkling stars over the top [height] of the area. [phase] is a looping 0..1 value. */
private fun DrawScope.drawStars(stars: List<Star>, height: Float, maxAlpha: Float, phase: Float) {
    val u = density
    stars.forEach { s ->
        val tw = 0.5f + 0.5f * sin(2 * PI.toFloat() * (phase * s.speed + s.offset))
        val a = (maxAlpha * s.alpha * (0.3f + 0.7f * tw)).coerceIn(0f, 1f)
        val c = Offset(s.x * size.width, 4 * u + s.y * (height - 4 * u))
        drawCircle(Color(0xFFFFF0D2), s.r * 2.4f * u, c, alpha = a * .22f)
        drawCircle(Color(0xFFFFF6E0), s.r * u, c, alpha = a)
    }
}

/** The moon at [c], lit as it really is tonight, with a soft halo. */
fun DrawScope.drawMoon(c: Offset, r: Float, phase: MoonPhase) {
    drawCircle(Brush.radialGradient(listOf(Color(0x73FFF5DC), Color(0x00FFF5DC)), c, r * 2.8f), r * 2.8f, c)
    drawCircle(Color.White, r, c, alpha = .10f)
    val f = phase.lit.coerceIn(0f, 1f)
    if (f < 0.02f) return
    val rx = r * abs(2 * f - 1)
    val lit = Path().apply {
        moveTo(c.x, c.y - r)
        arcTo(Rect(c.x - r, c.y - r, c.x + r, c.y + r), -90f, 180f, false)
        arcTo(Rect(c.x - rx, c.y - r, c.x + rx, c.y + r), 90f, if (f > .5f) 180f else -180f, false)
        close()
    }
    if (phase.waxing) drawPath(lit, Color(0xFFFFF3D6))
    else scale(-1f, 1f, c) { drawPath(lit, Color(0xFFFFF3D6)) }
}

/** The path of the sun from the left end of the horizon to the right ([t] 0..1), mirrored for Urdu. */
private fun DrawScope.drawSunPath(cx: Float, yb: Float, r: Float, t: Float, rtl: Boolean) {
    val u = density
    val arcRect = Rect(cx - r, yb - r, cx + r, yb + r)
    val track = Path().apply { addArc(arcRect, 180f, 180f) }
    drawPath(
        track, Color(0x80FFF0DC),
        style = Stroke(2 * u, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1.5f * u, 7f * u))),
    )
    val tt = t.coerceIn(0f, 1f)
    if (tt > 0.005f) {
        drawArc(
            Color(0xFFFFC96B), if (rtl) 0f else 180f, if (rtl) -180f * tt else 180f * tt, false,
            arcRect.topLeft, arcRect.size, style = Stroke(3 * u, cap = StrokeCap.Round),
        )
    }
    if (tt > .03f && tt < .995f) {
        val th = PI * (1 - tt)
        val sx = cx + (if (rtl) -1 else 1) * r * cos(th).toFloat()
        val sy = yb - r * sin(th).toFloat()
        val s = Offset(sx, sy)
        drawCircle(
            Brush.radialGradient(0f to Color(0xFFFFF0C2), .35f to Color(0x8CFFC970), 1f to Color(0x00FF9A3C), center = s, radius = 26 * u),
            26 * u, s,
        )
        drawCircle(Color(0xFFFFE6A8), 8.5f * u, s)
    }
}

/**
 * A mosque skyline drawn for the app: a great dome between two smaller ones, little kiosks, and a minaret at each
 * side, on a long wall. It is filled with the colour below it, so the sky seems to end behind the city.
 */
fun skylinePath(w: Float, h: Float, u: Float): Path {
    val width = w / u
    val k = (h / u) / 80f
    val cx = width / 2f
    val p = Path()
    fun x(v: Float) = v * u
    fun y(v: Float) = v * k * u
    fun rect(x0: Float, y0: Float, x1: Float, y1: Float) {
        p.moveTo(x(x0), y(y1)); p.lineTo(x(x0), y(y0)); p.lineTo(x(x1), y(y0)); p.lineTo(x(x1), y(y1)); p.close()
    }
    fun dome(cxd: Float, by: Float, dw: Float, dh: Float) {
        val x0 = cxd - dw / 2; val x1 = cxd + dw / 2; val top = by - dh
        p.moveTo(x(x0), y(by))
        p.cubicTo(x(x0 - dw * .07f), y(by - dh * .55f), x(cxd - dw * .26f), y(top + dh * .14f), x(cxd), y(top))
        p.cubicTo(x(cxd + dw * .26f), y(top + dh * .14f), x(x1 + dw * .07f), y(by - dh * .55f), x(x1), y(by))
        p.close()
    }
    fun finial(fx: Float, fy: Float, fh: Float = 4f) = rect(fx - .8f, fy - fh, fx + .8f, fy)
    fun minaret(mx: Float, top: Float, mw: Float) {
        rect(mx - mw / 2, top + 10, mx + mw / 2, 80f)
        rect(mx - mw / 2 - 2, top + 22, mx + mw / 2 + 2, top + 25)
        rect(mx - mw / 2 - 2, top + 40, mx + mw / 2 + 2, top + 43)
        dome(mx, top + 10, mw + 5, 8f)
        finial(mx, top + 2, 3f)
    }
    rect(0f, 68f, width, 80f)
    rect(0f, 50f, maxOf(0f, cx - 171), 80f)
    rect(maxOf(0f, cx - 171), 57f, cx - 149, 80f)
    rect(minOf(width, cx + 171), 50f, width, 80f)
    rect(cx + 149, 57f, minOf(width, cx + 171), 80f)
    minaret(cx - 135, 4f, 9f)
    minaret(cx + 135, 4f, 9f)
    rect(cx - 111, 46f, cx + 111, 80f)
    for (kx in listOf(cx - 103, cx + 103)) { rect(kx - 3, 34f, kx + 3, 46f); dome(kx, 34f, 8f, 6f); finial(kx, 28f, 3f) }
    for (dx in listOf(cx - 67, cx + 67)) { dome(dx, 46f, 42f, 21f); finial(dx, 25f, 4f) }
    rect(cx - 28, 31f, cx + 28, 46f)
    for (kx in listOf(cx - 26, cx + 26)) { rect(kx - 2.5f, 24f, kx + 2.5f, 31f); dome(kx, 24f, 7f, 5f); finial(kx, 19f, 3f) }
    dome(cx, 31f, 62f, 26f)
    finial(cx, 5f, 5f)
    return p
}

/** Twinkling stars only, over any ground. */
@Composable
fun StarsCanvas(modifier: Modifier, n: Int, seed: Int, maxAlpha: Float) {
    val stars = remember(n, seed) { makeStars(n, seed) }
    val phase by rememberLoop(4800, still = .37f)
    Canvas(modifier) { drawStars(stars, size.height, maxAlpha, phase) }
}

/**
 * The living sky: its colours follow the time of day, stars twinkle when it is dark, the moon shows tonight's
 * phase, the sun travels its path ([sunT], or none at night), and the skyline sits at the bottom in [cityColor].
 * [moonAt] is where the moon goes, as fractions of the width and height.
 */
@Composable
fun SkyCanvas(
    kind: SkyKind,
    modifier: Modifier,
    sunT: Float?,
    moon: MoonPhase?,
    cityColor: Color,
    moonAt: Offset = Offset(.85f, .3f),
    cityHeight: Dp = 80.dp,
    starsUpTo: Float = .78f,
    seed: Int = 27,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val stars = remember(kind, seed) { makeStars(kind.stars, seed) }
    val phase by rememberLoop(4800, still = .37f)
    Canvas(modifier.clipToBounds()) {
        val u = density
        val w = size.width
        val h = size.height
        drawRect(Brush.verticalGradient(*kind.stops, startY = 0f, endY = h))
        if (kind == SkyKind.NIGHT || kind == SkyKind.SEHRI) {
            drawRect(Brush.radialGradient(listOf(Color(0x61FFE2A0), Color(0x00FFE2A0)), Offset(w / 2, -h * .12f), h * .62f))
        }
        val yb = h - 40 * u
        val r = w / 2 - 23 * u
        if (kind.warm > 0f) {
            val gx = if (sunT != null) {
                val th = PI * (1 - sunT.coerceIn(0f, 1f))
                w / 2 + (if (rtl) -1 else 1) * r * cos(th).toFloat()
            } else w / 2
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC878).copy(alpha = kind.warm), Color(0x00FFAA5A)), Offset(gx, yb + 10 * u), 150 * u), 150 * u, Offset(gx, yb + 10 * u))
        }
        if (stars.isNotEmpty()) drawStars(stars, h * starsUpTo, kind.starAlpha, phase)
        if (moon != null) {
            val mx = if (rtl) w * (1 - moonAt.x) else w * moonAt.x
            drawMoon(Offset(mx, h * moonAt.y), 14 * u, moon)
        }
        if (sunT != null) drawSunPath(w / 2, yb, r, sunT, rtl)
        val ch = cityHeight.toPx()
        translate(0f, h - ch + 1 * u) { drawPath(skylinePath(w, ch, u), cityColor) }
    }
}

// ------------------------------------------------------------------ lanterns

/** How a lantern looks: lit (done), excused (counts, in silver), due (waiting for you), or unlit. */
enum class LanternState { LIT, EXCUSED, DUE, UNLIT }

private class LanternInk(val frame: Color, val cap: Color?, val body: Color?, val win: Color?, val glow: Float)

private fun inkOf(state: LanternState): LanternInk = when (state) {
    LanternState.LIT -> LanternInk(RiseColors.LanFrame, Color(0xFFE9A23B), Color(0xFFFFC25C), Color(0xFFFFF3CF), 1f)
    LanternState.EXCUSED -> LanternInk(Color(0xFF8F88AE), Color(0xFFBDB5DA), Color(0xFFDCD6F0), Color(0xFFF7F4FF), .4f)
    LanternState.DUE -> LanternInk(RiseColors.Tap, null, Color(0x1FFFBE5A), Color(0x4DFFC86E), .22f)
    LanternState.UNLIT -> LanternInk(RiseColors.FrameDim, null, null, null, 0f)
}

/** Draws a lantern [w] wide (it is 1.6 times as tall) with its top-left at the origin. */
fun DrawScope.drawLantern(state: LanternState, w: Float, glow: Float = 1f) {
    val ink = inkOf(state)
    val s = w / 40f
    fun o(x: Float, y: Float) = Offset(x * s, y * s)
    val sw = 1.6f * s
    if (ink.glow > 0f && glow > 0f) {
        val c = o(20f, 34f)
        val r = 24f * s * glow.coerceAtLeast(1f)
        drawCircle(
            Brush.radialGradient(0f to Color(0xF2FFD27A), .42f to Color(0x6BFFB547), 1f to Color(0x00FF9A2E), center = c, radius = r),
            r, c, alpha = (ink.glow * glow).coerceIn(0f, 1f),
        )
    }
    val stroke = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    drawLine(ink.frame, o(20f, 0f), o(20f, 5f), sw, cap = StrokeCap.Round)
    drawCircle(ink.frame, 2.5f * s, o(20f, 7.5f), style = Stroke(sw))
    val cap = Path().apply { moveTo(11.5f * s, 17f * s); quadraticTo(20f * s, 6.5f * s, 28.5f * s, 17f * s); close() }
    ink.cap?.let { drawPath(cap, it) }
    drawPath(cap, ink.frame, style = stroke)
    drawRoundRect(ink.frame, o(9f, 17f), Size(22f * s, 3.2f * s), CornerRadius(1.2f * s))
    val body = Path().apply { moveTo(11f * s, 20.2f * s); lineTo(29f * s, 20.2f * s); lineTo(27f * s, 47f * s); lineTo(13f * s, 47f * s); close() }
    ink.body?.let { drawPath(body, it) }
    drawPath(body, ink.frame, style = stroke)
    val win = Path().apply {
        moveTo(16.6f * s, 27f * s); quadraticTo(20f * s, 22f * s, 23.4f * s, 27f * s); lineTo(23.4f * s, 42f * s); lineTo(16.6f * s, 42f * s); close()
    }
    ink.win?.let { drawPath(win, it) }
    drawPath(win, ink.frame, style = Stroke(1f * s), alpha = .7f)
    drawPath(Path().apply { moveTo(12.2f * s, 47f * s); lineTo(27.8f * s, 47f * s); lineTo(25f * s, 52.5f * s); lineTo(15f * s, 52.5f * s); close() }, ink.frame)
    drawPath(Path().apply { moveTo(18.4f * s, 52.5f * s); lineTo(21.6f * s, 52.5f * s); lineTo(20f * s, 58f * s); close() }, ink.frame)
}

/**
 * One lantern. A due lantern pulses with a ring; [badge] adds the small green tick of a prayer in jamaat. When a
 * lantern turns lit while on screen it ignites: it swells, brightens and throws sparks.
 */
@Composable
fun Lantern(state: LanternState, modifier: Modifier = Modifier, width: Dp = 40.dp, badge: Boolean = false, sway: Boolean = false) {
    val reduced = rememberReducedMotion()
    var last by remember { mutableIntStateOf(state.ordinal) }
    val pop = remember { Animatable(1f) }
    var burst by remember { mutableIntStateOf(0) }
    LaunchedEffect(state) {
        val was = LanternState.entries[last]
        last = state.ordinal
        if (state == LanternState.LIT && was != LanternState.LIT && !reduced) {
            burst++
            pop.snapTo(.55f)
            pop.animateTo(1f, keyframes { durationMillis = 900; 1.18f at 500 using FastOutSlowInEasing })
        }
    }
    val ping by if (state == LanternState.DUE) rememberLoop(1600) else remember { mutableFloatStateOf(0f) }
    val swing by if (sway) rememberLoop(4600, still = .25f) else remember { mutableFloatStateOf(.25f) }
    val tap = RiseColors.Tap
    val ground = RiseColors.Night
    val prog = RiseColors.Progress
    val check = if (RiseColors.light) Color.White else Color(0xFF10301F)
    Box(modifier.size(width, width * 1.6f), contentAlignment = Alignment.TopCenter) {
        Canvas(
            Modifier
                .size(width, width * 1.6f)
                .graphicsLayer {
                    scaleX = pop.value; scaleY = pop.value
                    if (sway) { rotationZ = 3f * sin(2 * PI.toFloat() * swing); transformOrigin = androidx.compose.ui.graphics.TransformOrigin(.5f, 0f) }
                },
        ) {
            val s = size.width / 40f
            if (state == LanternState.DUE) {
                val k = .8f + .75f * ping
                drawCircle(tap, 26f * s * k, Offset(20f * s, 34f * s), alpha = (.95f * (1 - ping)).coerceIn(0f, 1f), style = Stroke(2.dp.toPx()))
            }
            drawLantern(state, size.width, glow = if (pop.value > 1f) pop.value * 1.25f else 1f)
            if (badge) {
                val c = Offset(35.5f * s, 48.5f * s)
                val r = 9.5f.dp.toPx() * (size.width / 40.dp.toPx())
                drawCircle(ground, r, c)
                drawCircle(prog, r - 2.dp.toPx(), c)
                val k = (r - 2.dp.toPx()) / 7f
                val p = Path().apply { moveTo(c.x - 3.2f * k, c.y + .2f * k); lineTo(c.x - 1f * k, c.y + 2.4f * k); lineTo(c.x + 3.4f * k, c.y - 2.2f * k) }
                drawPath(p, check, style = Stroke(1.8f * k, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
        if (burst > 0) Sparks(burst, Modifier.size(width, width * 1.6f), centerY = .53f, rMin = width.value * .85f, rMax = width.value * 1.45f, n = 12)
    }
}

// ------------------------------------------------------------------ sparks

private val sparkColors = listOf(Color(0xFFFFD27A), Color(0xFFFFF3CF), Color(0xFF4FD69C), Color(0xFFFFB547))

private class SparkSeed(val dx: Float, val dy: Float, val r: Float, val delay: Float, val color: Color)

private fun seeds(n: Int, rMin: Float, rMax: Float, seed: Int) = Random(seed).let { rnd ->
    List(n) { i ->
        val a = (i / n.toFloat()) * 2 * PI.toFloat() + (rnd.nextFloat() - .5f) * .5f
        val r = rMin + rnd.nextFloat() * (rMax - rMin)
        SparkSeed(r * cos(a), r * sin(a), listOf(2f, 2.5f, 3f, 3.5f)[rnd.nextInt(4)], rnd.nextFloat(), sparkColors[i % sparkColors.size])
    }
}

/** A burst of sparks flying out from a point, once each time [key] changes. Sizes are in dp. */
@Composable
fun Sparks(key: Int, modifier: Modifier, centerY: Float = .5f, rMin: Float = 34f, rMax: Float = 58f, n: Int = 12, seed: Int = 3) {
    val list = remember(n, rMin, rMax, seed) { seeds(n, rMin, rMax, seed) }
    val t = remember(key) { Animatable(0f) }
    LaunchedEffect(key) { t.animateTo(1f, tween(1100, easing = LinearEasing)) }
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height * centerY)
        val u = density
        list.forEach { s ->
            val p = ((t.value * 1100f - s.delay * 140f) / 950f).coerceIn(0f, 1f)
            if (p <= 0f || p >= 1f) return@forEach
            val e = 1 - (1 - p) * (1 - p) * (1 - p)
            val pos = c + Offset(s.dx * u * e, s.dy * u * e)
            val rr = s.r * u * (1 - .8f * p)
            drawCircle(s.color, rr * 2.2f, pos, alpha = (1 - p) * .35f)
            drawCircle(s.color, rr, pos, alpha = 1 - p)
        }
    }
}

/** Sparks that keep rising out of a point, for the big moments. Still when motion is reduced. */
@Composable
fun SparkFountain(modifier: Modifier, rMin: Float = 60f, rMax: Float = 140f, n: Int = 14, seed: Int = 12) {
    val list = remember(n, rMin, rMax, seed) { seeds(n, rMin, rMax, seed) }
    val phase by rememberLoop(2600, still = -1f)
    if (phase < 0f) return
    Canvas(modifier) {
        val c = Offset(size.width / 2, size.height / 2)
        val u = density
        list.forEach { s ->
            val p = (phase + s.delay) % 1f
            val e = 1 - (1 - p) * (1 - p) * (1 - p)
            val pos = c + Offset(s.dx * u * e, s.dy * u * e)
            val rr = s.r * u * (1 - .8f * p)
            drawCircle(s.color, rr * 2.2f, pos, alpha = (1 - p) * .3f)
            drawCircle(s.color, rr, pos, alpha = (1 - p) * .9f)
        }
    }
}

/** A warm light that breathes slowly behind a big moment. */
@Composable
fun BreathingGlow(modifier: Modifier, color: Color = Color(0xFFFFC86E)) {
    val phase by rememberLoop(3200, still = .5f)
    Canvas(modifier) {
        val k = .94f + .12f * (0.5f - 0.5f * cos(2 * PI.toFloat() * phase))
        val r = size.minDimension / 2 * k
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = .62f), color.copy(alpha = 0f)), center, r), r, center, alpha = .6f + .4f * k / 1.06f)
    }
}

// ------------------------------------------------------------------ buttons

/**
 * The main button: one per screen, always in the same place. A gold (or lapis, or cobalt) pill with a lighter top,
 * a 3D lip and a soft glow. It presses down when tapped.
 */
/** The colours of a [MainButton]. [Gold] is the lamplight button the big moments use in every look. */
class ButtonInk(val top: Color, val bottom: Color, val lip: Color, val glow: Color, val ink: Color) {
    companion object {
        val Gold = ButtonInk(Color(0xFFFFCB6B), Color(0xFFF6B44B), Color(0xFFA86A1C), Color(0x5CF6B44B), Color(0xFF2A1206))
    }
}

@Composable
fun MainButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    height: Dp = 60.dp,
    colors: ButtonInk? = null,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val press by animateFloatAsState(if (pressed && !reduced) 1f else 0f, spring(dampingRatio = .55f, stiffness = Spring.StiffnessHigh), label = "press")
    val top = if (!enabled) RiseColors.CardTop else colors?.top ?: RiseColors.TapHi
    val bottom = if (!enabled) RiseColors.CardTop else colors?.bottom ?: RiseColors.Tap
    val lip = if (!enabled) RiseColors.Hairline2 else colors?.lip ?: RiseColors.Lip
    val glow = colors?.glow ?: RiseColors.Glow
    val ink = if (!enabled) RiseColors.Dim else colors?.ink ?: RiseColors.OnTap
    val shape = RoundedCornerShape(height / 2)
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = height + 5.dp)
            .drawBehind {
                val lipY = 5.dp.toPx() - 4.dp.toPx() * press
                val h = size.height - 5.dp.toPx()
                if (enabled) {
                    val gw = size.width * .92f
                    drawOval(
                        Brush.radialGradient(listOf(glow, glow.copy(alpha = 0f)), Offset(size.width / 2, h * .9f), gw / 2),
                        Offset((size.width - gw) / 2, h * .9f - 24.dp.toPx()), Size(gw, 48.dp.toPx() + h * .2f),
                    )
                }
                drawRoundRect(lip, Offset(0f, lipY), Size(size.width, h), CornerRadius(h / 2))
            }
            .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = height)
                .graphicsLayer { translationY = 4.dp.toPx() * press }
                .clip(shape)
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .padding(horizontal = 22.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, null, tint = ink, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text, color = ink, style = MaterialTheme.typography.labelLarge.copy(fontSize = 18.sp * labelScale()),
                textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Urdu Nastaliq reads small next to Latin text, so labels in it are set a step larger. */
@Composable
fun labelScale(): Float = if (LocalLang.current == com.ramadanrise.app.core.Lang.UR) 1.08f else 1f

/** A smaller action: a tinted pill, 44dp tall. It shrinks a little when pressed. */
@Composable
fun TonalPill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    container: Color = RiseColors.Tonal,
    ink: Color = RiseColors.TonalInk,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val k by animateFloatAsState(if (pressed && !reduced) .94f else 1f, spring(dampingRatio = .5f, stiffness = Spring.StiffnessMedium), label = "pill")
    Row(
        modifier
            .graphicsLayer { scaleX = k; scaleY = k }
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(container)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = ink, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = ink, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp * labelScale()), maxLines = 1)
    }
}

/** A raised card: rounded, on the surface colour, with a hairline edge. */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    padding: Dp = 16.dp,
    border: Color = RiseColors.Hairline,
    color: Color = RiseColors.Card,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(color)
            .border(1.dp, border, RoundedCornerShape(22.dp))
            .padding(padding),
        content = content,
    )
}

/** A section's heading, with an optional count or note at the end. */
@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier, end: String? = null) {
    Row(modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.Bottom) {
        Text(title, color = RiseColors.Text, style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize * .9f), modifier = Modifier.weight(1f))
        if (end != null) Text(end, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall)
    }
}

/** A small status chip. */
enum class ChipKind { JAMAAT, DONE, DUE, QUIET, ACTION }

@Composable
fun StatusChip(text: String, kind: ChipKind, modifier: Modifier = Modifier) {
    val (bg, fg) = when (kind) {
        ChipKind.JAMAAT -> RiseColors.Progress.copy(alpha = .16f) to RiseColors.ProgressInk
        ChipKind.DONE -> RiseColors.Tap.copy(alpha = .16f) to RiseColors.TonalInk
        ChipKind.DUE -> RiseColors.Tap to RiseColors.OnTap
        ChipKind.QUIET -> RiseColors.CardHigh to RiseColors.Dim
        ChipKind.ACTION -> Color.Transparent to RiseColors.Tap
    }
    Box(
        modifier
            .heightIn(min = 30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(bg)
            .then(if (kind == ChipKind.ACTION) Modifier.border(1.5.dp, RiseColors.Tap, RoundedCornerShape(15.dp)) else Modifier)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = fg, style = MaterialTheme.typography.labelSmall.copy(fontWeight = if (LocalLang.current == com.ramadanrise.app.core.Lang.UR) FontWeight.Normal else FontWeight.SemiBold), maxLines = 1)
    }
}

/** The streak chip: a flame and the days in a row, in the progress colour. */
@Composable
fun StreakChip(text: String, modifier: Modifier = Modifier, onDark: Boolean = !RiseColors.light) {
    val fg = if (onDark) Color(0xFF86EBC0) else RiseColors.ProgressInk
    Row(
        modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xFF4FD69C).copy(alpha = .16f)).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(RiseIcons.FlameFilled, null, tint = fg, modifier = Modifier.size(17.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp * labelScale()), maxLines = 1)
    }
}

/** An icon in a tinted circle. */
@Composable
fun IconDisc(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Dp = 38.dp, iconSize: Dp = 20.dp, fill: Color = tint.copy(alpha = .18f)) {
    Box(modifier.size(size).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** One answer in a choice sheet: a big tile with a tinted icon. */
@Composable
fun ChoiceTile(label: String, icon: ImageVector, tint: Color, onClick: () -> Unit, modifier: Modifier = Modifier, selected: Boolean = false) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val k by animateFloatAsState(if (pressed && !reduced) .96f else 1f, spring(dampingRatio = .5f, stiffness = Spring.StiffnessMedium), label = "tile")
    Row(
        modifier
            .graphicsLayer { scaleX = k; scaleY = k }
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(RiseColors.CardHigh)
            .then(if (selected) Modifier.border(2.dp, RiseColors.Tap, RoundedCornerShape(18.dp)) else Modifier)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconDisc(icon, tint)
        Spacer(Modifier.width(12.dp))
        Text(label, color = RiseColors.Text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 16.sp * labelScale()), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** Tiles two to a row, the two in a row the same height; an odd last one spans the row. */
@Composable
fun TileGrid(count: Int, modifier: Modifier = Modifier, gap: Dp = 12.dp, tile: @Composable (index: Int, modifier: Modifier) -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
        (0 until count).chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(gap)) {
                pair.forEach { i -> tile(i, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

/** Accent colours for tool tiles, picked so each reads on the look's surface. */
object Accent {
    val sky: Color get() = if (RiseColors.light) Color(0xFF2F6FD0) else Color(0xFF8CC0FF)
    val coral: Color get() = if (RiseColors.light) Color(0xFFC2493B) else Color(0xFFFF9A8F)
}

/** A tool: its icon and colour, name, a line about it, and where it goes. */
class ToolSpec(val icon: ImageVector, val title: String, val sub: String, val tint: Color, val onClick: () -> Unit)

/** A tool as a big tile: a tinted icon on top, the name and a line under it. */
@Composable
fun ToolTile(t: ToolSpec, modifier: Modifier = Modifier) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val k by animateFloatAsState(if (pressed && !reduced) .96f else 1f, spring(dampingRatio = .5f, stiffness = Spring.StiffnessMedium), label = "tool")
    Column(
        modifier
            .graphicsLayer { scaleX = k; scaleY = k }
            .heightIn(min = 108.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(RiseColors.Card)
            .border(1.dp, RiseColors.Hairline, RoundedCornerShape(22.dp))
            .clickable(source, indication = null, role = Role.Button, onClick = t.onClick)
            .padding(14.dp),
    ) {
        IconDisc(t.icon, t.tint, size = 42.dp, iconSize = 22.dp, fill = t.tint.copy(alpha = .17f))
        Spacer(Modifier.height(10.dp))
        Text(t.title, color = RiseColors.Text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(t.sub, color = RiseColors.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** The tint an answer's icon takes in the look in use. */
object AnswerTint {
    val done: Color get() = if (RiseColors.light) RiseColors.Tap else Color(0xFFF6B44B)
    val jamaat: Color get() = RiseColors.Progress
    val late: Color get() = if (RiseColors.light) Color(0xFFB5641E) else Color(0xFFF29A4A)
    val missed: Color get() = RiseColors.Dim
    val excused: Color get() = RiseColors.Excused
}

/** The city, as a pill on the sky (glass) or on the page (tinted). */
@Composable
fun CityPill(name: String, onClick: () -> Unit, glass: Boolean) {
    val (bg, fg) = if (glass) Color(0x520F0A1E) to Color(0xFFFFF4E6) else RiseColors.Tonal to RiseColors.TonalInk
    Row(
        Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .then(if (glass) Modifier.border(1.dp, Color(0x3DFFF0DC), RoundedCornerShape(20.dp)) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(RiseIcons.Pin, null, tint = fg, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(name, color = fg, style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp * labelScale(), fontWeight = if (LocalLang.current == com.ramadanrise.app.core.Lang.UR) FontWeight.Normal else FontWeight.Medium), maxLines = 1)
    }
}

/** A thin ring for the day of the month, with the number inside. */
@Composable
fun DayRing(day: Int, progress: Float, color: Color, modifier: Modifier = Modifier, size: Dp = 52.dp) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        val track = RiseColors.Hairline2
        Canvas(Modifier.size(size)) {
            val w = 5.dp.toPx()
            val tl = Offset(w / 2, w / 2)
            val sz = Size(this.size.width - w, this.size.height - w)
            drawArc(track, 0f, 360f, false, tl, sz, style = Stroke(w))
            drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, tl, sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        Text("$day", color = RiseColors.Text, style = numStyle(17f, FontWeight.SemiBold))
    }
}

/** Text that sits on the sky: always light, with a soft shadow so it reads on every sky. */
fun TextStyle.onSky(glow: Boolean = false): TextStyle = copy(shadow = if (glow) SkyInk.Glow else SkyInk.Shadow)

/**
 * Takes at most [max] of height and centres the content in it, letting the letters reach past the edges. Android
 * never sets a line shorter than its font, and Nastaliq's font box is about twice as tall as its letters.
 */
fun Modifier.squash(max: Dp): Modifier = layout { m, c ->
    val p = m.measure(c.copy(minHeight = 0, maxHeight = androidx.compose.ui.unit.Constraints.Infinity))
    val h = minOf(p.height, max.roundToPx()).coerceAtLeast(c.minHeight)
    layout(p.width, h) { p.place(0, (h - p.height) / 2) }
}

/** Fills the box behind content with the page colour fading in from transparent, so lists slide under the dock. */
fun Modifier.dockFade(ground: Color): Modifier = drawBehind {
    drawRect(Brush.verticalGradient(0f to ground.copy(alpha = 0f), .42f to ground, 1f to ground))
}

/** A scope helper so callers can place a [Sparks] burst over any box. */
@Composable
fun BoxScope.BurstOver(key: Int, centerY: Float = .5f, rMin: Float = 40f, rMax: Float = 90f, n: Int = 16) {
    if (key > 0) Sparks(key, Modifier.matchParentSize(), centerY, rMin, rMax, n, seed = key)
}
