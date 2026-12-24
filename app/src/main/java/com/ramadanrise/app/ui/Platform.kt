package com.ramadanrise.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.ramadanrise.app.core.Cities
import com.ramadanrise.app.data.Repo
import java.time.ZoneId

/** Increments each time the screen resumes, so permission states are re-read after visiting Settings. */
@Composable
fun rememberResumeTick(): Int {
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        tick++
        onPauseOrDispose { }
    }
    return tick
}

/** Coarse, on-device location: only used to pick the nearest city. Nothing is uploaded. */
object Locator {
    fun hasPermission(ctx: Context): Boolean =
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun find(ctx: Context, onResult: (Location?) -> Unit) {
        if (!hasPermission(ctx)) return onResult(null)
        val lm = ctx.getSystemService(LocationManager::class.java) ?: return onResult(null)
        val enabled = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        val last = enabled.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
        if (last != null && System.currentTimeMillis() - last.time < 6 * 3_600_000L) return onResult(last)
        val provider = enabled.firstOrNull { it != LocationManager.PASSIVE_PROVIDER } ?: return onResult(last)

        var done = false
        val finish = { loc: Location? ->
            if (!done) {
                done = true
                onResult(loc ?: last)
            }
        }
        val cancel = CancellationSignal()
        Handler(Looper.getMainLooper()).postDelayed({ cancel.cancel(); finish(null) }, 15_000L)
        LocationManagerCompat.getCurrentLocation(lm, provider, cancel, ContextCompat.getMainExecutor(ctx)) { finish(it) }
    }

    /** Saves a GPS location as the user's place. */
    fun use(loc: Location) {
        Repo.updateSettings {
            it.copy(cityId = Cities.GPS_ID, customLat = loc.latitude, customLng = loc.longitude, customZone = ZoneId.systemDefault().id)
        }
    }
}
