package com.vincecurran.middleearthwalking

import com.vincecurran.middleearthwalking.journey.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class StepsTextTest {
    private val midnight = Instant.parse("2026-12-31T00:00:00Z")
    private val afternoon = Instant.parse("2026-12-31T15:12:00Z")
    private val settings = Settings(Routes.byId(null), midnight, 2_000)
    private fun text(settings: Settings, steps: Long) = stepsText(settings, steps, 72, ZoneOffset.UTC, LocalDate.of(2026, 12, 31))

    @Test
    fun `a journey from midnight or an earlier day counts all of today`() {
        assertEquals("72 steps today, 72 in all", text(settings, 72))
        assertEquals("72 steps today, 5,000 in all", text(settings.copy(startedAt = midnight.minusSeconds(3_600)), 5_000))
    }

    @Test
    fun `setting out partway through today says why the journey has fewer steps`() {
        val text = text(settings.copy(startedAt = afternoon), 3)
        assertTrue(text, text.startsWith("72 steps today, 3 of them since you set out at "))
    }

    @Test
    fun `entered progress counts from when it was entered`() {
        val today = text(settings.copy(headStart = HeadStart(10.0, afternoon)), 3)
        assertTrue(today, today.startsWith("72 steps today, 3 of them since ") && "set out" !in today)
        val before = text(settings.copy(headStart = HeadStart(10.0, midnight.minusSeconds(3_600))), 90)
        assertTrue(before, before.startsWith("72 steps today, 90 since "))
    }
}
