package com.ramadanrise.app

import android.app.Application
import com.ramadanrise.app.alarm.Notifier
import com.ramadanrise.app.alarm.Scheduler
import com.ramadanrise.app.data.Groups
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.widget.RiseWidget

class RiseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Repo.init(this)
        Groups.init(this)
        Notifier.createChannels(this, Repo.settings.value.lang)
        Repo.onChange = { settingsChanged ->
            if (settingsChanged) Notifier.createChannels(this, Repo.settings.value.lang)
            // Logging a prayer or deed also re-plans, so nothing already done gets a reminder.
            Scheduler.rescheduleAll(this)
            RiseWidget.updateAll(this)
            // Boards catch up at most every 15 minutes; opening a board sends at once.
            Groups.syncSoon()
        }
    }
}
