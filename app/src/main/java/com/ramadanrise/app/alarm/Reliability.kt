package com.ramadanrise.app.alarm

import android.app.NotificationManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.AlarmClock
import android.provider.Settings
import com.ramadanrise.app.core.Tx
import androidx.core.net.toUri

/**
 * Helpers for the "Alarm check" screen. Budget phones popular in Pakistan (Vivo, Oppo,
 * Realme, Xiaomi, Infinix, Tecno) kill background apps aggressively, which is the main
 * reason Sehri alarms fail. We never request REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
 * (restricted on Play); we open the right settings page and explain what to tap.
 */
object Reliability {
    private val brand: String get() = (Build.MANUFACTURER ?: "").lowercase()

    enum class Oem { XIAOMI, VIVO, OPPO_REALME, TRANSSION, SAMSUNG, HUAWEI, ONEPLUS, OTHER }

    val oem: Oem
        get() = when {
            brand.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco") -> Oem.XIAOMI
            brand.contains("vivo") || brand.contains("iqoo") -> Oem.VIVO
            brand.contains("oppo") || brand.contains("realme") -> Oem.OPPO_REALME
            brand.contains("infinix") || brand.contains("tecno") || brand.contains("itel") || brand.contains("transsion") -> Oem.TRANSSION
            brand.contains("samsung") -> Oem.SAMSUNG
            brand.contains("huawei") || brand.contains("honor") -> Oem.HUAWEI
            brand.contains("oneplus") -> Oem.ONEPLUS
            else -> Oem.OTHER
        }

    fun notificationsOn(ctx: Context): Boolean = Notifier.canPost(ctx)

    fun exactAlarmsOn(ctx: Context): Boolean = Scheduler.canExact(ctx)

    fun batteryUnrestricted(ctx: Context): Boolean =
        ctx.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(ctx.packageName) == true

    fun alarmChannelOn(ctx: Context): Boolean {
        val ch = ctx.getSystemService(NotificationManager::class.java)?.getNotificationChannel(Notifier.CH_ALARM)
        return ch == null || ch.importance >= NotificationManager.IMPORTANCE_DEFAULT
    }

    private fun tryStart(ctx: Context, i: Intent): Boolean = try {
        ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        false
    } catch (e: SecurityException) {
        false
    }

    fun openAppDetails(ctx: Context) {
        tryStart(ctx, Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${ctx.packageName}".toUri()))
    }

    fun openNotificationSettings(ctx: Context) {
        val i = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
        if (!tryStart(ctx, i)) openAppDetails(ctx)
    }

    fun openExactAlarmSettings(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val i = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${ctx.packageName}".toUri())
            if (tryStart(ctx, i)) return
        }
        openAppDetails(ctx)
    }

    /** Opens the system list where the user can set this app to "Unrestricted"/"Don't optimise". */
    fun openBatterySettings(ctx: Context) {
        if (!tryStart(ctx, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) openAppDetails(ctx)
    }

    private val autostartIntents: List<ComponentName>
        get() = when (oem) {
            Oem.XIAOMI -> listOf(
                ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
            )
            Oem.VIVO -> listOf(
                ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
                ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
                ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"),
            )
            Oem.OPPO_REALME -> listOf(
                ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
                ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
            )
            Oem.TRANSSION -> listOf(
                ComponentName("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity"),
            )
            Oem.HUAWEI -> listOf(
                ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
                ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
            )
            Oem.ONEPLUS -> listOf(
                ComponentName("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity"),
            )
            Oem.SAMSUNG -> listOf(
                ComponentName("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
            )
            Oem.OTHER -> emptyList()
        }

    val hasAutostartPage: Boolean get() = oem != Oem.OTHER

    /** Opens the phone maker's auto-start / background page, or app details as a fallback. */
    fun openAutostart(ctx: Context) {
        for (c in autostartIntents) {
            if (tryStart(ctx, Intent().setComponent(c))) return
        }
        openAppDetails(ctx)
    }

    /** What to tap on this phone, in plain words. */
    val autostartSteps: Tx
        get() = when (oem) {
            Oem.VIVO -> Tx(
                "Vivo: allow Ramadan Rise under \"Background startup\" (or Autostart). Also open Settings › Battery › Background power consumption and allow it.",
                "ویوو: \"بیک گراؤنڈ اسٹارٹ اپ\" (یا آٹو اسٹارٹ) میں رمضان رائز کو اجازت دیں۔ پھر سیٹنگز › بیٹری › بیک گراؤنڈ پاور کنزمپشن میں بھی اجازت دیں۔",
            )
            Oem.OPPO_REALME -> Tx(
                "Oppo / Realme: turn on Auto launch for Ramadan Rise, then in App info › Battery choose \"Allow background activity\".",
                "اوپو / ریئلمی: رمضان رائز کے لیے آٹو لانچ آن کریں، پھر ایپ انفو › بیٹری میں \"بیک گراؤنڈ ایکٹیویٹی کی اجازت\" دیں۔",
            )
            Oem.XIAOMI -> Tx(
                "Xiaomi / Redmi / POCO: turn on Autostart, then in App info › Battery saver choose \"No restrictions\".",
                "شیاؤمی / ریڈمی / پوکو: آٹو اسٹارٹ آن کریں، پھر ایپ انفو › بیٹری سیور میں \"کوئی پابندی نہیں\" منتخب کریں۔",
            )
            Oem.TRANSSION -> Tx(
                "Infinix / Tecno / itel: in Phone Master › Auto-start, allow Ramadan Rise. Also lock the app in recent apps.",
                "انفینکس / ٹیکنو / آئٹیل: فون ماسٹر › آٹو اسٹارٹ میں رمضان رائز کو اجازت دیں۔ ریسنٹ ایپس میں ایپ کو لاک بھی کر دیں۔",
            )
            Oem.SAMSUNG -> Tx(
                "Samsung: in Battery › Background usage limits, make sure Ramadan Rise is not in \"Sleeping\" or \"Deep sleeping\" apps.",
                "سام سنگ: بیٹری › بیک گراؤنڈ یوزج لمٹس میں دیکھیں کہ رمضان رائز \"سلیپنگ\" یا \"ڈیپ سلیپنگ\" ایپس میں نہ ہو۔",
            )
            Oem.HUAWEI -> Tx(
                "Huawei / Honor: in App launch, set Ramadan Rise to \"Manage manually\" and allow all three options.",
                "ہواوے / آنر: ایپ لانچ میں رمضان رائز کو \"مینوئل\" پر رکھیں اور تینوں آپشن آن کریں۔",
            )
            Oem.ONEPLUS -> Tx(
                "OnePlus: allow Auto launch, and set Battery optimisation to \"Don't optimise\".",
                "ون پلس: آٹو لانچ کی اجازت دیں اور بیٹری آپٹیمائزیشن \"Don't optimise\" کریں۔",
            )
            Oem.OTHER -> Tx(
                "Set battery usage for Ramadan Rise to \"Unrestricted\" so alarms ring on time.",
                "رمضان رائز کا بیٹری استعمال \"Unrestricted\" کر دیں تاکہ الارم وقت پر بجیں۔",
            )
        }

    /** Adds a daily alarm to the phone's own Clock app as a backup. Returns false if no clock app accepted it. */
    fun addClockBackup(ctx: Context, hour: Int, minute: Int, label: String): Boolean {
        val i = Intent(AlarmClock.ACTION_SET_ALARM)
            .putExtra(AlarmClock.EXTRA_HOUR, hour)
            .putExtra(AlarmClock.EXTRA_MINUTES, minute)
            .putExtra(AlarmClock.EXTRA_MESSAGE, label)
            .putExtra(AlarmClock.EXTRA_DAYS, arrayListOf(1, 2, 3, 4, 5, 6, 7)) // Calendar.SUNDAY..SATURDAY: daily
            .putExtra(AlarmClock.EXTRA_VIBRATE, true)
            .putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        return tryStart(ctx, i)
    }
}
