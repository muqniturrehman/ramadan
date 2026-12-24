package com.ramadanrise.app.ui

import androidx.compose.ui.graphics.vector.ImageVector
import com.ramadanrise.app.core.Badge
import com.ramadanrise.app.core.Deed
import com.ramadanrise.app.core.DuaCat
import com.ramadanrise.app.core.Habit

/**
 * The data layer keeps its emoji for notifications, which the system draws. Inside the app every one of them
 * is shown as a line icon instead, so nothing looks like a chat message.
 */
fun glyphName(emoji: String): String = when (emoji.replace("\uFE0F", "").trim()) {
    "🌙", "🌜" -> "Crescent"
    "🌃" -> "NightStar"
    "✓", "✅" -> "Check"
    "✨", "🌟" -> "Sparkle"
    "⭐", "💯", "🎉" -> "Star"
    "🤲", "✋" -> "Hands"
    "🔥" -> "Flame"
    "🕌" -> "Dome"
    "📖" -> "Book"
    "⏰", "⏱", "🕐" -> "Alarm"
    "🌅", "🌄" -> "Sunrise"
    "🌆" -> "Sunset"
    "☀" -> "Sun"
    "🌱" -> "Sprout"
    "📿" -> "Beads"
    "🏆", "🏅" -> "Medal"
    "🎯" -> "Target"
    "⏳" -> "Hourglass"
    "🔒" -> "Lock"
    "🤍", "❤", "♡", "💝" -> "Heart"
    "📅" -> "Calendar"
    "🔔" -> "Bell"
    "🕋" -> "Kaaba"
    "🧪" -> "Flask"
    "🧭" -> "Compass"
    "💰" -> "Coins"
    "📜" -> "Scroll"
    "🤝" -> "People"
    "🌾" -> "Wheat"
    "⚙" -> "Sliders"
    "💌" -> "Mail"
    "📸" -> "Camera"
    "💬" -> "Chat"
    "↗", "→" -> "Forward"
    "ℹ" -> "Info"
    "⚠" -> "Warning"
    "↻" -> "Undo"
    "✕" -> "Close"
    "📱" -> "Phone"
    "🏠" -> "Home"
    "🔗" -> "Link"
    "🎁" -> "Gift"
    else -> "Star"
}

fun glyph(emoji: String): ImageVector = RiseIcons.named(glyphName(emoji))

val Badge.icon: ImageVector get() = glyph(emoji)
val Deed.icon: ImageVector get() = if (this == Deed.TARAWEEH) RiseIcons.NightStar else glyph(emoji)
val Habit.icon: ImageVector get() = glyph(emoji)
val DuaCat.icon: ImageVector get() = glyph(emoji)
