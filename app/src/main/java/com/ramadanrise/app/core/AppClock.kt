package com.ramadanrise.app.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The app's "now". Normally it is the phone's clock. The test build can move it forward or back
 * (More › Test mode) to try Ramadan outside Ramadan: app time = real time + [offsetSeconds].
 *
 * Everything the app decides (phase, countdowns, which reminders are due) reads this clock.
 * AlarmManager and notification timers run on the real clock, so times going to them pass
 * through [toReal]. With no offset both clocks are the same.
 */
object AppClock {
    @Volatile
    var offsetSeconds: Long = 0

    val shifted: Boolean get() = offsetSeconds != 0L

    fun millis(): Long = System.currentTimeMillis() + offsetSeconds * 1000

    fun now(zone: ZoneId): ZonedDateTime = Instant.ofEpochMilli(millis()).atZone(zone)

    fun today(zone: ZoneId): LocalDate = now(zone).toLocalDate()

    /** The real epoch millis of a moment on the app's clock: what AlarmManager needs. */
    fun toReal(appTime: ZonedDateTime): Long = toReal(appTime.toInstant().toEpochMilli())

    fun toReal(appMillis: Long): Long = appMillis - offsetSeconds * 1000

    /** The offset that makes the app's clock read [target] right now. */
    fun offsetFor(target: ZonedDateTime, realNowMillis: Long = System.currentTimeMillis()): Long =
        Math.floorDiv(target.toInstant().toEpochMilli() - realNowMillis, 1000L)
}
