package com.ramadanrise.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Draws the Play Store icon (512 x 512) and a transparent logo from the app's own vector
 * drawables into app/build/store. tools/make_store_assets.py builds the rest from these.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36])
class StoreAssetsTest {
    private val out = File("build/store").apply { mkdirs() }
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    private fun draw(c: Canvas, res: Int, size: Int) {
        ContextCompat.getDrawable(ctx, res)!!.apply { setBounds(0, 0, size, size); draw(c) }
    }

    private fun save(name: String, bmp: Bitmap) {
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun playIconAndLogo() {
        // Play Store icon: full-bleed square, Play rounds the corners itself.
        val icon = createBitmap(512, 512)
        Canvas(icon).also {
            draw(it, R.drawable.ic_launcher_background, 512)
            draw(it, R.drawable.ic_launcher_foreground, 512)
        }
        save("icon-512", icon)

        // The crescent-and-sunrise logo alone, transparent, for the feature graphic.
        val logo = createBitmap(1024, 1024)
        draw(Canvas(logo), R.drawable.ic_launcher_foreground, 1024)
        save("logo-1024", logo)
    }
}
