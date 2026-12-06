package com.antigravity.driftclock

import java.text.DateFormatSymbols
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class ClockTime(
    val hour: String,
    val minute: String,
    val meridiem: String? = null,
)

object ClockFormatter {
    fun now(use24Hour: Boolean, locale: Locale = Locale.getDefault()): ClockTime =
        format(System.currentTimeMillis(), use24Hour, TimeZone.getDefault(), locale)

    fun format(
        epochMillis: Long,
        use24Hour: Boolean,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.getDefault(),
    ): ClockTime {
        val calendar = Calendar.getInstance(timeZone, locale).apply {
            timeInMillis = epochMillis
        }
        val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
        val hour = if (use24Hour) {
            hour24
        } else {
            calendar.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        }
        val meridiem = if (use24Hour) {
            null
        } else {
            DateFormatSymbols.getInstance(locale).amPmStrings[calendar.get(Calendar.AM_PM)]
        }
        return ClockTime(
            hour = String.format(Locale.ROOT, "%02d", hour),
            minute = String.format(Locale.ROOT, "%02d", calendar.get(Calendar.MINUTE)),
            meridiem = meridiem,
        )
    }

    /** Keeps the minute display aligned to the wall clock without a one-second ticker. */
    fun delayUntilNextMinute(nowMillis: Long): Long = 60_000L - nowMillis.mod(60_000L) + 25L
}
