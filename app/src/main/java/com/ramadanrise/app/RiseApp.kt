package com.ramadanrise.app

import android.app.Application
import com.ramadanrise.app.alarm.Notifier
import com.ramadanrise.app.alarm.Scheduler
import com.ramadanrise.app.data.Repo
import com.ramadanrise.app.widget.RiseWidget

class RiseApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Repo.init(this)
        Notifier.createChannels(this, Repo.settings.value.lang)
        Repo.onChange = { settingsChanged ->
            if (settingsChanged) {
                Notifier.createChannels(this, Repo.settings.value.lang)
                Scheduler.rescheduleAll(this)
            }
            RiseWidget.updateAll(this)
        }
    }
}
