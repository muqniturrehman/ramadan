package com.ramadanrise.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Icons the core Material set does not have, drawn on the usual 24 x 24 grid. */
object RiseIcons {
    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(block).build()

    /** A mosque: dome with a crescent, two minarets and an arched door. */
    val Mosque: ImageVector by lazy {
        icon("Mosque") {
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                // Dome
                moveTo(6.5f, 12.5f)
                curveTo(6.5f, 9.6f, 9f, 7.9f, 12f, 6.2f)
                curveTo(15f, 7.9f, 17.5f, 9.6f, 17.5f, 12.5f)
                close()
                // Hall with an arched door cut out
                moveTo(5.5f, 13.5f)
                lineTo(18.5f, 13.5f)
                lineTo(18.5f, 21f)
                lineTo(14f, 21f)
                lineTo(14f, 18f)
                curveTo(14f, 16.8f, 13.1f, 15.9f, 12f, 15.9f)
                curveTo(10.9f, 15.9f, 10f, 16.8f, 10f, 18f)
                lineTo(10f, 21f)
                lineTo(5.5f, 21f)
                close()
                // Minarets
                moveTo(2f, 21f)
                lineTo(2f, 9.5f)
                lineTo(3f, 7.5f)
                lineTo(4f, 9.5f)
                lineTo(4f, 21f)
                close()
                moveTo(20f, 21f)
                lineTo(20f, 9.5f)
                lineTo(21f, 7.5f)
                lineTo(22f, 9.5f)
                lineTo(22f, 21f)
                close()
                // Finial
                moveTo(11.3f, 5.4f)
                lineTo(11.3f, 3.2f)
                lineTo(12.7f, 3.2f)
                lineTo(12.7f, 5.4f)
                close()
            }
        }
    }

    /** An open book, for the duas. */
    val Book: ImageVector by lazy {
        icon("Book") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(11.2f, 6.4f)
                curveTo(9.2f, 5f, 6.3f, 4.6f, 2.5f, 5f)
                lineTo(2.5f, 18.4f)
                curveTo(6.2f, 18f, 9.1f, 18.4f, 11.2f, 19.8f)
                close()
                moveTo(12.8f, 6.4f)
                curveTo(14.8f, 5f, 17.7f, 4.6f, 21.5f, 5f)
                lineTo(21.5f, 18.4f)
                curveTo(17.8f, 18f, 14.9f, 18.4f, 12.8f, 19.8f)
                close()
            }
        }
    }

    /** A medal on a ribbon, for the journey. */
    val Medal: ImageVector by lazy {
        icon("Medal") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(7f, 2f)
                lineTo(10.5f, 2f)
                lineTo(13f, 8f)
                lineTo(10.4f, 9.3f)
                close()
                moveTo(17f, 2f)
                lineTo(13.5f, 2f)
                lineTo(12.2f, 5.2f)
                lineTo(13.6f, 9.3f)
                close()
            }
            path(fill = SolidColor(Color.Black), pathFillType = PathFillType.EvenOdd) {
                moveTo(12f, 8.5f)
                curveTo(15.6f, 8.5f, 18.5f, 11.4f, 18.5f, 15f)
                curveTo(18.5f, 18.6f, 15.6f, 21.5f, 12f, 21.5f)
                curveTo(8.4f, 21.5f, 5.5f, 18.6f, 5.5f, 15f)
                curveTo(5.5f, 11.4f, 8.4f, 8.5f, 12f, 8.5f)
                close()
                // A star cut into the medal
                moveTo(12f, 11.4f)
                lineTo(13.05f, 13.6f)
                lineTo(15.4f, 13.85f)
                lineTo(13.65f, 15.45f)
                lineTo(14.15f, 17.8f)
                lineTo(12f, 16.6f)
                lineTo(9.85f, 17.8f)
                lineTo(10.35f, 15.45f)
                lineTo(8.6f, 13.85f)
                lineTo(10.95f, 13.6f)
                close()
            }
        }
    }

    /** Four rounded squares, for "More". */
    val Grid: ImageVector by lazy {
        icon("Grid") {
            path(fill = SolidColor(Color.Black)) {
                for ((x, y) in listOf(3f to 3f, 13f to 3f, 3f to 13f, 13f to 13f)) {
                    moveTo(x + 1.5f, y)
                    lineTo(x + 6.5f, y)
                    curveTo(x + 7.3f, y, x + 8f, y + 0.7f, x + 8f, y + 1.5f)
                    lineTo(x + 8f, y + 6.5f)
                    curveTo(x + 8f, y + 7.3f, x + 7.3f, y + 8f, x + 6.5f, y + 8f)
                    lineTo(x + 1.5f, y + 8f)
                    curveTo(x + 0.7f, y + 8f, x, y + 7.3f, x, y + 6.5f)
                    lineTo(x, y + 1.5f)
                    curveTo(x, y + 0.7f, x + 0.7f, y, x + 1.5f, y)
                    close()
                }
            }
        }
    }

    /** A crescent moon, for Today. */
    val Crescent: ImageVector by lazy {
        icon("Crescent") {
            path(fill = SolidColor(Color.Black)) {
                moveTo(14.5f, 2.6f)
                curveTo(9.2f, 2.9f, 5f, 7.3f, 5f, 12.6f)
                curveTo(5f, 18.1f, 9.5f, 22.5f, 15f, 22.5f)
                curveTo(17.3f, 22.5f, 19.4f, 21.7f, 21.1f, 20.4f)
                curveTo(16.3f, 20.1f, 12.5f, 16.1f, 12.5f, 11.2f)
                curveTo(12.5f, 7.6f, 14.6f, 4.4f, 17.7f, 3f)
                curveTo(16.7f, 2.7f, 15.6f, 2.6f, 14.5f, 2.6f)
                close()
            }
        }
    }
}
