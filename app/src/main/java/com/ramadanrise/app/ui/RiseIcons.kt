package com.ramadanrise.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Line icons drawn for Ramadan Rise on a 24 x 24 grid: one stroke weight, round ends, no fills,
 * so they sit with the inlay lines of the Sandstone theme. Icon() tints them.
 */
object RiseIcons {
    private fun line(name: String, d: String, width: Float = 1.6f, mirror: Boolean = false): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f, autoMirror = mirror).apply {
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()

    /** The new moon: Today. */
    val Crescent: ImageVector by lazy { line("Crescent", "M15.2 3.6A8.8 8.8 0 1 0 20.6 17.3A7 7 0 0 1 15.2 3.6Z") }
    /** A mosque dome with its finial: prayers. */
    val Dome: ImageVector by lazy { line("Dome", "M4.5 20.5H19.5M6 20.5V13H18V20.5M6.8 13C6.8 9.9 9.3 8.3 12 6.6C14.7 8.3 17.2 9.9 17.2 13M12 6.6V3.6M10.2 20.5V17.6A1.8 1.8 0 0 1 13.8 17.6V20.5") }
    /** An open book: duas. */
    val Book: ImageVector by lazy { line("Book", "M12 6.6C10 5.3 7.3 4.8 4 5.1V18.1C7.3 17.8 10 18.3 12 19.6C14 18.3 16.7 17.8 20 18.1V5.1C16.7 4.8 14 5.3 12 6.6ZM12 6.6V19.6") }
    /** A hanging qandeel lamp: the journey. */
    val Lamp: ImageVector by lazy { line("Lamp", "M10 3.4H14L13.4 5H10.6ZM10.6 5C10.6 7.2 6.5 7.9 6.5 12.4C6.5 16 8.9 17.9 12 17.9C15.1 17.9 17.5 16 17.5 12.4C17.5 7.9 13.4 7.2 13.4 5M10.4 17.9L12 20.6L13.6 17.9M12 20.6V22") }
    /** More. */
    val Dots: ImageVector by lazy { line("Dots", "M5.5 12H5.51M12 12H12.01M18.5 12H18.51", 2.8f) }
    val Back: ImageVector by lazy { line("Back", "M15 5L8 12L15 19", 1.8f, mirror = true) }
    val Forward: ImageVector by lazy { line("Forward", "M9 5L16 12L9 19", 1.8f, mirror = true) }
    val Up: ImageVector by lazy { line("Up", "M5 15L12 8L19 15", 1.8f) }
    val Down: ImageVector by lazy { line("Down", "M5 9L12 16L19 9", 1.8f) }
    val Share: ImageVector by lazy { line("Share", "M12 3.5V14.5M8 7.5L12 3.5L16 7.5M7 10.5H5V20.5H19V10.5H17") }
    val Bell: ImageVector by lazy { line("Bell", "M6 16.5V11A6 6 0 0 1 18 11V16.5L19.6 18.5H4.4ZM10 21A2.2 2.2 0 0 0 14 21") }
    val Pin: ImageVector by lazy { line("Pin", "M12 21S5.5 15.2 5.5 10.5A6.5 6.5 0 0 1 18.5 10.5C18.5 15.2 12 21 12 21ZM12 12.7A2.2 2.2 0 1 0 12 8.3A2.2 2.2 0 1 0 12 12.7Z") }
    val Check: ImageVector by lazy { line("Check", "M5 12.5L9.5 17L19 7.5", 2.0f) }
    val CheckDouble: ImageVector by lazy { line("CheckDouble", "M2.5 12.5L6.5 16.5L14.5 8.5M10.5 15.5L11.5 16.5L19.5 8.5", 1.8f) }
    val Close: ImageVector by lazy { line("Close", "M6.5 6.5L17.5 17.5M17.5 6.5L6.5 17.5", 1.8f) }
    val Plus: ImageVector by lazy { line("Plus", "M12 5V19M5 12H19", 1.8f) }
    val Minus: ImageVector by lazy { line("Minus", "M5 12H19", 1.8f) }
    val Sliders: ImageVector by lazy { line("Sliders", "M4 7H13M17 7H20M4 17H7M11 17H20M15 5V9M9 15V19") }
    val Star: ImageVector by lazy { line("Star", "M12.00 2.80 L14.69 5.49 L18.51 5.49 L18.51 9.31 L21.20 12.00 L18.51 14.69 L18.51 18.51 L14.69 18.51 L12.00 21.20 L9.31 18.51 L5.49 18.51 L5.49 14.69 L2.80 12.00 L5.49 9.31 L5.49 5.49 L9.31 5.49 Z", 1.5f) }
    val Flame: ImageVector by lazy { line("Flame", "M12 3.4C15 6.6 18 9.4 18 13.6A6 6 0 0 1 6 13.6C6 11.4 7 9.7 8.4 8.3C8.7 10.1 9.6 11.3 11 11.8C10.6 8.6 11.2 6.1 12 3.4Z") }
    /** Hands raised in dua. */
    val Hands: ImageVector by lazy { line("Hands", "M10.8 20.5V14.6C10.8 13.9 10.5 13.2 10 12.7L6.6 9.3M3.8 13.8L7.6 18.2V20.5M3.8 13.8V7.4A1.3 1.3 0 0 1 6.4 7.4V10.8M13.2 20.5V14.6C13.2 13.9 13.5 13.2 14 12.7L17.4 9.3M20.2 13.8L16.4 18.2V20.5M20.2 13.8V7.4A1.3 1.3 0 0 0 17.6 7.4V10.8", 1.5f) }
    /** Prayer beads: tasbeeh and dhikr. */
    val Beads: ImageVector by lazy { line("Beads", "M14.74 5.25A1.25 1.25 0 1 0 17.24 5.25A1.25 1.25 0 1 0 14.74 5.25ZM16.86 8.92A1.25 1.25 0 1 0 19.36 8.92A1.25 1.25 0 1 0 16.86 8.92ZM16.12 13.10A1.25 1.25 0 1 0 18.62 13.10A1.25 1.25 0 1 0 16.12 13.10ZM12.87 15.83A1.25 1.25 0 1 0 15.37 15.83A1.25 1.25 0 1 0 12.87 15.83ZM8.63 15.83A1.25 1.25 0 1 0 11.13 15.83A1.25 1.25 0 1 0 8.63 15.83ZM5.38 13.10A1.25 1.25 0 1 0 7.88 13.10A1.25 1.25 0 1 0 5.38 13.10ZM4.64 8.92A1.25 1.25 0 1 0 7.14 8.92A1.25 1.25 0 1 0 4.64 8.92ZM6.76 5.25A1.25 1.25 0 1 0 9.26 5.25A1.25 1.25 0 1 0 6.76 5.25ZM10.6 3.5L12 2.4L13.4 3.5M12 2.4V0.9", 1.3f) }
    val Compass: ImageVector by lazy { line("Compass", "M12 21A9 9 0 1 0 12 3A9 9 0 1 0 12 21ZM14.9 9.1L13 13.9L9.1 15.8L11 11Z") }
    /** The Kaaba: qibla. */
    val Kaaba: ImageVector by lazy { line("Kaaba", "M4 7.6L12 4.6L20 7.6V17.4L12 20.4L4 17.4ZM4 7.6L12 10.6L20 7.6M12 10.6V20.4M4 11L12 14L20 11", 1.5f) }
    val Coins: ImageVector by lazy { line("Coins", "M4 8C4 6.6 7.6 5.5 12 5.5S20 6.6 20 8S16.4 10.5 12 10.5S4 9.4 4 8ZM4 8V12C4 13.4 7.6 14.5 12 14.5S20 13.4 20 12V8M4 12V16C4 17.4 7.6 18.5 12 18.5S20 17.4 20 16V12", 1.5f) }
    val Wheat: ImageVector by lazy { line("Wheat", "M12 21V7.5M12 7.5C10.3 6.6 9.4 4.9 9.4 3.1C11.1 4 12 5.7 12 7.5ZM12 7.5C13.7 6.6 14.6 4.9 14.6 3.1C12.9 4 12 5.7 12 7.5ZM12 12.5C9.9 11.8 8.6 10.2 8.4 8.1C10.5 8.6 11.8 10.4 12 12.5ZM12 12.5C14.1 11.8 15.4 10.2 15.6 8.1C13.5 8.6 12.2 10.4 12 12.5ZM12 17.5C9.9 16.8 8.6 15.2 8.4 13.1C10.5 13.6 11.8 15.4 12 17.5ZM12 17.5C14.1 16.8 15.4 15.2 15.6 13.1C13.5 13.6 12.2 15.4 12 17.5Z", 1.4f) }
    val Alarm: ImageVector by lazy { line("Alarm", "M12 20.5A7.5 7.5 0 1 0 12 5.5A7.5 7.5 0 1 0 12 20.5ZM12 9V13L14.6 14.8M4.4 5.6L6.9 3.6M19.6 5.6L17.1 3.6") }
    val Calendar: ImageVector by lazy { line("Calendar", "M4.5 6.5H19.5V19.5H4.5ZM4.5 10.5H19.5M8.5 4V8M15.5 4V8") }
    val Scroll: ImageVector by lazy { line("Scroll", "M7.5 4.5H19V17.5A2.5 2.5 0 0 1 16.5 20H7M7.5 4.5A2.5 2.5 0 0 0 5 7V9H7.5M7.5 4.5A2.5 2.5 0 0 1 10 7V17.5A2.5 2.5 0 0 1 7 20A2.5 2.5 0 0 1 4.5 17.5V16H10M12.5 8.5H16.5M12.5 11.5H16.5M12.5 14.5H15", 1.5f) }
    val Info: ImageVector by lazy { line("Info", "M12 21A9 9 0 1 0 12 3A9 9 0 1 0 12 21ZM12 11V16.5M12 7.7V7.71") }
    val Lock: ImageVector by lazy { line("Lock", "M6 11H18V20.5H6ZM8.5 11V8A3.5 3.5 0 0 1 15.5 8V11") }
    val Sun: ImageVector by lazy { line("Sun", "M12 16.2A4.2 4.2 0 1 0 12 7.8A4.2 4.2 0 1 0 12 16.2ZM12 2.6V4.6M12 19.4V21.4M2.6 12H4.6M19.4 12H21.4M5.4 5.4L6.8 6.8M17.2 17.2L18.6 18.6M5.4 18.6L6.8 17.2M17.2 6.8L18.6 5.4", 1.5f) }
    val Sunset: ImageVector by lazy { line("Sunset", "M3 17H21M6.5 17A5.5 5.5 0 0 1 17.5 17M12 5.5V8.5M4.6 9.9L6.2 11.1M19.4 9.9L17.8 11.1M8 20.5H16") }
    val Sunrise: ImageVector by lazy { line("Sunrise", "M3 17H21M6.5 17A5.5 5.5 0 0 1 17.5 17M12 4V8.5M9.8 6.2L12 4L14.2 6.2M4.6 10.4L6.2 11.6M19.4 10.4L17.8 11.6M8 20.5H16") }
    val Heart: ImageVector by lazy { line("Heart", "M12 20S4.5 15.4 4.5 9.8A4.3 4.3 0 0 1 12 7.2A4.3 4.3 0 0 1 19.5 9.8C19.5 15.4 12 20 12 20Z") }
    val Edit: ImageVector by lazy { line("Edit", "M4.5 19.5L5.3 15.7L15.6 5.4A1.9 1.9 0 0 1 18.3 5.4L18.6 5.7A1.9 1.9 0 0 1 18.6 8.4L8.3 18.7ZM13.8 7.2L16.8 10.2") }
    /** Back by one: the tasbeeh's Undo. */
    val StepBack: ImageVector by lazy { line("StepBack", "M9 14L4 9L9 4M4 9H14.5A5.5 5.5 0 0 1 14.5 20H11", mirror = true) }
    val Undo: ImageVector by lazy { line("Undo", "M5.5 12A6.5 6.5 0 1 0 7.4 7.4M5 4.5V9H9.5") }
    val Target: ImageVector by lazy { line("Target", "M12 21A9 9 0 1 0 12 3A9 9 0 1 0 12 21ZM12 16.5A4.5 4.5 0 1 0 12 7.5A4.5 4.5 0 1 0 12 16.5ZM12 12V12.01") }
    val Phone: ImageVector by lazy { line("Phone", "M7.5 3.5H16.5V20.5H7.5ZM11 17.5H13") }
    val Hourglass: ImageVector by lazy { line("Hourglass", "M7 3.5H17M7 20.5H17M8 3.5C8 7.5 16 8 16 12S8 16.5 8 20.5M16 3.5C16 7.5 8 8 8 12S16 16.5 16 20.5", 1.5f) }
    val Sprout: ImageVector by lazy { line("Sprout", "M12 21V12.5M12 12.5C12 8.7 9.2 6.3 5.2 6.3C5.2 10.1 8 12.5 12 12.5ZM12 12.5C12 8.7 14.8 6.3 18.8 6.3C18.8 10.1 16 12.5 12 12.5Z", 1.5f) }
    val Sparkle: ImageVector by lazy { line("Sparkle", "M12 3.5L13.8 10.2L20.5 12L13.8 13.8L12 20.5L10.2 13.8L3.5 12L10.2 10.2Z", 1.5f) }
    val Mail: ImageVector by lazy { line("Mail", "M3.5 6.5H20.5V17.5H3.5ZM3.5 6.5L12 13L20.5 6.5") }
    val Camera: ImageVector by lazy { line("Camera", "M4 8H7L8.5 6H15.5L17 8H20V19H4ZM12 16.5A3.5 3.5 0 1 0 12 9.5A3.5 3.5 0 1 0 12 16.5Z") }
    val Chat: ImageVector by lazy { line("Chat", "M4.5 5.5H19.5V15.5H11.5L7 19V15.5H4.5Z") }
    val Link: ImageVector by lazy { line("Link", "M10 14A3.5 3.5 0 0 0 15 14L18 11A3.5 3.5 0 0 0 13 6L12 7M14 10A3.5 3.5 0 0 0 9 10L6 13A3.5 3.5 0 0 0 11 18L12 17", mirror = true) }
    val People: ImageVector by lazy { line("People", "M8 11A2.5 2.5 0 1 0 8 6A2.5 2.5 0 1 0 8 11ZM16 11A2.5 2.5 0 1 0 16 6A2.5 2.5 0 1 0 16 11ZM3.5 19C3.5 16.2 5.5 14.5 8 14.5S12.5 16.2 12.5 19M11.5 19C11.5 16.2 13.5 14.5 16 14.5S20.5 16.2 20.5 19", 1.5f) }
    val NightStar: ImageVector by lazy { line("NightStar", "M13.5 4.2A7.6 7.6 0 1 0 19.8 15.4A6 6 0 0 1 13.5 4.2ZM18.5 3.5L19.1 5L20.6 5.6L19.1 6.2L18.5 7.7L17.9 6.2L16.4 5.6L17.9 5Z", 1.5f) }
    val Flask: ImageVector by lazy { line("Flask", "M9 3.5H15M10 3.5V9.7L5.2 18A1.8 1.8 0 0 0 6.8 20.5H17.2A1.8 1.8 0 0 0 18.8 18L14 9.7V3.5M7.6 14.5H16.4") }
    val Warning: ImageVector by lazy { line("Warning", "M12 4L21 20H3ZM12 10V14.5M12 17.3V17.31") }
    val Home: ImageVector by lazy { line("Home", "M4 11L12 4.5L20 11M6 9.5V20H18V9.5") }
    /** A Mughal arch. */
    val Arch: ImageVector by lazy { line("Arch", "M5 21V11.5C5 7 8.3 4.6 12 3.5C15.7 4.6 19 7 19 11.5V21M9 21V13.5C9 11.6 10.3 10.3 12 9.6C13.7 10.3 15 11.6 15 13.5V21M3.5 21H20.5", 1.5f) }
    /** A star medal: badges. */
    val Medal: ImageVector by lazy { line("Medal", "M12.00 2.90 L14.23 5.13 L17.37 5.13 L17.37 8.27 L19.60 10.50 L17.37 12.73 L17.37 15.87 L14.23 15.87 L12.00 18.10 L9.77 15.87 L6.63 15.87 L6.63 12.73 L4.40 10.50 L6.63 8.27 L6.63 5.13 L9.77 5.13 ZM8.6 16.6L7.4 21.4L12 19.6L16.6 21.4L15.4 16.6", 1.5f) }
    val Gift: ImageVector by lazy { line("Gift", "M4.5 10.5H19.5V20.5H4.5ZM3.5 7.5H20.5V10.5H3.5ZM12 7.5V20.5M12 7.5C10.5 4.5 7 4.3 7 6.2C7 7.3 9 7.5 12 7.5ZM12 7.5C13.5 4.5 17 4.3 17 6.2C17 7.3 15 7.5 12 7.5Z", 1.5f) }
    val Globe: ImageVector by lazy { line("Globe", "M12 21A9 9 0 1 0 12 3A9 9 0 1 0 12 21ZM3.5 12H20.5M12 3C14.5 5.5 15.5 8.7 15.5 12S14.5 18.5 12 21C9.5 18.5 8.5 15.3 8.5 12S9.5 5.5 12 3Z", 1.5f) }
    val Shield: ImageVector by lazy { line("Shield", "M12 3.5L19 6.3V11.5C19 16 16 19.2 12 20.5C8 19.2 5 16 5 11.5V6.3Z") }
    val Download: ImageVector by lazy { line("Download", "M12 4V15M7.5 10.5L12 15L16.5 10.5M5 19.5H19") }
    val Trash: ImageVector by lazy { line("Trash", "M5 7H19M10 7V4.5H14V7M7 7L8 20H16L17 7") }
    val Play: ImageVector by lazy { line("Play", "M8 5.5V18.5L18.5 12Z", mirror = true) }
    val Text: ImageVector by lazy { line("Text", "M5 6.5V5H19V6.5M12 5V19M9.5 19H14.5") }

    // The four tabs, as in the approved sketch: one stroke weight, drawn on the same 24 grid.
    val TabToday: ImageVector by lazy { line("TabToday", "M14.5 3.2a8.8 8.8 0 1 0 6.3 14.1A7.2 7.2 0 0 1 14.5 3.2zM18.4 4.2l.6 1.6 1.6.6-1.6.6-.6 1.6-.6-1.6-1.6-.6 1.6-.6z", 1.9f) }
    val TabPrayers: ImageVector by lazy { line("TabPrayers", "M3.5 20.5h17M5.5 20.5v-7.5a6.5 6.5 0 0 1 13 0v7.5M12 3.2v3.3M9.8 20.5v-4a2.2 2.2 0 0 1 4.4 0v4", 1.9f) }
    val TabJourney: ImageVector by lazy { line("TabJourney", "M12 2.5v2M9 7.2 10 4.5h4l1 2.7M7.8 7.2h8.4l-.8 10H8.6zM10.4 10.2h3.2v4.4h-3.2zM9.5 17.2h5l-1.2 3h-2.6z", 1.9f) }
    val TabMore: ImageVector by lazy { line("TabMore", "M5.8 4H8.7A1.8 1.8 0 0 1 10.5 5.8V8.7A1.8 1.8 0 0 1 8.7 10.5H5.8A1.8 1.8 0 0 1 4 8.7V5.8A1.8 1.8 0 0 1 5.8 4ZM15.3 4H18.2A1.8 1.8 0 0 1 20 5.8V8.7A1.8 1.8 0 0 1 18.2 10.5H15.3A1.8 1.8 0 0 1 13.5 8.7V5.8A1.8 1.8 0 0 1 15.3 4ZM5.8 13.5H8.7A1.8 1.8 0 0 1 10.5 15.3V18.2A1.8 1.8 0 0 1 8.7 20H5.8A1.8 1.8 0 0 1 4 18.2V15.3A1.8 1.8 0 0 1 5.8 13.5ZM15.3 13.5H18.2A1.8 1.8 0 0 1 20 15.3V18.2A1.8 1.8 0 0 1 18.2 20H15.3A1.8 1.8 0 0 1 13.5 18.2V15.3A1.8 1.8 0 0 1 15.3 13.5Z", 1.7f) }

    /** The saved state of [Heart]. */
    val HeartFilled: ImageVector by lazy {
        ImageVector.Builder("HeartFilled", 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString("M12 20S4.5 15.4 4.5 9.8A4.3 4.3 0 0 1 12 7.2A4.3 4.3 0 0 1 19.5 9.8C19.5 15.4 12 20 12 20Z").toNodes(),
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.6f,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()
    }

    /** A filled flame, for streaks. */
    val FlameFilled: ImageVector by lazy {
        ImageVector.Builder("FlameFilled", 24.dp, 24.dp, 24f, 24f).apply {
            addPath(
                pathData = PathParser().parsePathString("M12 2.5c.8 3.2 4.8 5.2 4.8 10a4.8 4.8 0 0 1-9.6 0c0-2.5 1.3-3.8 2.4-4.8.1 2 .9 3.2 2.2 3.4-.6-3.6-.7-5.8.2-8.6z").toNodes(),
                fill = SolidColor(Color.Black),
            )
        }.build()
    }

    val Scale: ImageVector by lazy { line("Scale", "M12 4v16M7 20h10M4.5 7.5h15M7 7.5 4.2 13a2.8 2.8 0 0 0 5.6 0zM17 7.5 14.2 13a2.8 2.8 0 0 0 5.6 0z", 1.8f) }
    val Ribbon: ImageVector by lazy { line("Ribbon", "M12 3.5a5.5 5.5 0 1 0 0 11a5.5 5.5 0 1 0 0-11zM8.8 13.5 7.5 21l4.5-2.6 4.5 2.6-1.3-7.5", 1.8f) }
    val Palette: ImageVector by lazy { line("Palette", "M12 3.5a8.5 8.5 0 1 0 0 17c1.3 0 1.9-.9 1.9-1.8 0-1.4-1.2-1.6-1.2-2.9 0-1 .8-1.8 1.8-1.8h2.1a3.9 3.9 0 0 0 3.9-3.9c0-3.6-3.8-6.6-8.5-6.6zM7.8 9.8a1.2 1.2 0 1 0 0 2.4 1.2 1.2 0 1 0 0-2.4zM10.5 6.3a1.2 1.2 0 1 0 0 2.4 1.2 1.2 0 1 0 0-2.4zM15 6.6a1.2 1.2 0 1 0 0 2.4 1.2 1.2 0 1 0 0-2.4z", 1.8f) }
    val Clock: ImageVector by lazy { line("Clock", "M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17zM12 7.5V12l3 2", 2.1f) }
    val Leaf: ImageVector by lazy { line("Leaf", "M5 19c0-8.3 5.7-14 14-14 0 8.3-5.7 14-14 14zM5 19l7.5-7.5", 2.1f) }
    val Tick: ImageVector by lazy { line("Tick", "M5 12.5l4.2 4.2L19 7", 2.3f) }
    val Cross: ImageVector by lazy { line("Cross", "M7 7l10 10M17 7 7 17", 2.3f) }
    val Together: ImageVector by lazy { line("Together", "M8.5 5a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM3 19.5a5.5 5.5 0 0 1 11 0M15.5 5.2a3 3 0 0 1 0 5.6M16.8 14.2a5.5 5.5 0 0 1 4.2 5.3", 2.1f) }
    val MoonThin: ImageVector by lazy { line("MoonThin", "M15 4a8 8 0 1 0 5 13.5A6.5 6.5 0 0 1 15 4z", 1.8f) }
    val Chevron: ImageVector by lazy { line("Chevron", "M9.5 6l6 6-6 6", 2.2f, mirror = true) }

    /** Looks an icon up by its name; unknown names get the star. */
    fun named(name: String): ImageVector = when (name) {
        "Crescent" -> Crescent
        "Dome" -> Dome
        "Book" -> Book
        "Lamp" -> Lamp
        "Dots" -> Dots
        "Back" -> Back
        "Forward" -> Forward
        "Up" -> Up
        "Down" -> Down
        "Share" -> Share
        "Bell" -> Bell
        "Pin" -> Pin
        "Check" -> Check
        "CheckDouble" -> CheckDouble
        "Close" -> Close
        "Plus" -> Plus
        "Minus" -> Minus
        "Sliders" -> Sliders
        "Star" -> Star
        "Flame" -> Flame
        "Hands" -> Hands
        "Beads" -> Beads
        "Compass" -> Compass
        "Kaaba" -> Kaaba
        "Coins" -> Coins
        "Wheat" -> Wheat
        "Alarm" -> Alarm
        "Calendar" -> Calendar
        "Scroll" -> Scroll
        "Info" -> Info
        "Lock" -> Lock
        "Sun" -> Sun
        "Sunset" -> Sunset
        "Sunrise" -> Sunrise
        "Heart" -> Heart
        "Edit" -> Edit
        "Undo" -> Undo
        "Target" -> Target
        "Phone" -> Phone
        "Hourglass" -> Hourglass
        "Sprout" -> Sprout
        "Sparkle" -> Sparkle
        "Mail" -> Mail
        "Camera" -> Camera
        "Chat" -> Chat
        "Link" -> Link
        "People" -> People
        "NightStar" -> NightStar
        "Flask" -> Flask
        "Warning" -> Warning
        "Home" -> Home
        "Arch" -> Arch
        "Medal" -> Medal
        "Gift" -> Gift
        "Globe" -> Globe
        "Shield" -> Shield
        "Download" -> Download
        "Trash" -> Trash
        "Play" -> Play
        "Text" -> Text
        "HeartFilled" -> HeartFilled
        else -> Star
    }
}
