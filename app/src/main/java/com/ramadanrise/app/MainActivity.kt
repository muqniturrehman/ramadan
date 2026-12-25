package com.ramadanrise.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.format.DateFormat
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ramadanrise.app.ads.Ads
import com.ramadanrise.app.alarm.CheckIns
import com.ramadanrise.app.alarm.Scheduler
import com.ramadanrise.app.data.Groups
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.ui.DeepLink
import com.ramadanrise.app.ui.Palettes
import com.ramadanrise.app.ui.RiseColors
import com.ramadanrise.app.ui.RiseRoot
import com.ramadanrise.app.ui.VolumeKeys
import com.ramadanrise.app.widget.RiseWidget

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repo.init(this)
        // The saved look decides the first frame and whether the system bars need dark icons.
        val palette = Palettes.of(Repo.settings.value.theme)
        RiseColors.current = palette
        val bars = if (palette.light) SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT) else SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        if (savedInstanceState == null) handle(intent)
        if (Repo.settings.value.onboardingDone) Ads.start(this)
        setContent {
            RiseRoot(is24 = DateFormat.is24HourFormat(this))
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    /** Notifications open a screen ("PRAYERS", "TASBEEH", "DUA:<id>"). */
    private fun handle(intent: Intent?) {
        intent?.getStringExtra(CheckIns.EXTRA_OPEN)?.let { DeepLink.pending.value = it }
    }

    /** While the tasbeeh is open, either volume key counts one instead of changing the volume. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val onPress = VolumeKeys.onPress
        if (onPress != null && (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) onPress()
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        // Permissions may have changed in system settings while we were away.
        Scheduler.rescheduleAll(this)
        RiseWidget.updateAll(this)
        Groups.syncSoon()
    }
}
