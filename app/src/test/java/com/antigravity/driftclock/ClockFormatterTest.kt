package com.antigravity.driftclock

import java.time.Instant
import java.util.Locale
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ClockFormatterTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    @Test
    fun `midnight uses two digits in 24 hour mode`() {
        val result = ClockFormatter.format(
            epochMillis = Instant.parse("2026-12-06T00:05:00Z").toEpochMilli(),
            use24Hour = true,
            timeZone = utc,
            locale = Locale.US,
        )

        assertEquals("00", result.hour)
        assertEquals("05", result.minute)
        assertNull(result.meridiem)
    }

    @Test
    fun `late evening keeps 24 hour value`() {
        val result = ClockFormatter.format(
            epochMillis = Instant.parse("2026-12-06T23:09:00Z").toEpochMilli(),
            use24Hour = true,
            timeZone = utc,
            locale = Locale.US,
        )

        assertEquals("23", result.hour)
        assertEquals("09", result.minute)
    }

    @Test
    fun `twelve hour mode converts midnight and adds meridiem`() {
        val result = ClockFormatter.format(
            epochMillis = Instant.parse("2026-12-06T00:30:00Z").toEpochMilli(),
            use24Hour = false,
            timeZone = utc,
            locale = Locale.US,
        )

        assertEquals("12", result.hour)
        assertEquals("AM", result.meridiem)
    }

    @Test
    fun `twelve hour mode converts afternoon`() {
        val result = ClockFormatter.format(
            epochMillis = Instant.parse("2026-12-06T13:30:00Z").toEpochMilli(),
            use24Hour = false,
            timeZone = utc,
            locale = Locale.US,
        )

        assertEquals("01", result.hour)
        assertEquals("PM", result.meridiem)
    }

    @Test
    fun `minute delay stays aligned at both ends of a minute`() {
        assertEquals(60_025L, ClockFormatter.delayUntilNextMinute(120_000L))
        assertEquals(125L, ClockFormatter.delayUntilNextMinute(179_900L))
    }
}
