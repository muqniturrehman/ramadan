package com.ramadanrise.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.format.DateFormat
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ramadanrise.app.ads.Ads
import com.ramadanrise.app.alarm.CheckIns
import com.ramadanrise.app.alarm.Scheduler
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.ui.DeepLink
import com.ramadanrise.app.ui.RiseRoot
import com.ramadanrise.app.ui.RiseTheme
import com.ramadanrise.app.widget.RiseWidget

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        Repo.init(this)
        if (savedInstanceState == null) handle(intent)
        if (Repo.settings.value.onboardingDone) Ads.start(this)
        setContent {
            RiseTheme { RiseRoot(is24 = DateFormat.is24HourFormat(this)) }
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

    override fun onResume() {
        super.onResume()
        // Permissions may have changed in system settings while we were away.
        Scheduler.rescheduleAll(this)
        RiseWidget.updateAll(this)
    }
}
