package com.vincecurran.middleearthwalking

import com.vincecurran.middleearthwalking.journey.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class WidgetTextTest {
    private val setOut = Instant.parse("2026-12-01T00:00:00Z")
    private val now = Instant.parse("2026-12-31T12:00:00Z")
    private val settings = Settings(Routes.byId(null), setOut, 2_000)
    private fun text(settings: Settings, latest: Latest?) = widgetText(settings, latest, ZoneOffset.UTC, now)

    @Test
    fun `shows today's miles, the last stop and the way to the next`() {
        val text = text(settings, Latest(setOut, 24_000, 5_000, now))
        assertTrue(text.today, text.today.startsWith("2.5 miles today ("))
        assertEquals("Birch grove", text.place)
        assertEquals("6.4 miles to Fir-wood camp", text.next)
    }

    @Test
    fun `follows the choice of kilometres`() {
        val text = text(settings.copy(units = Units.KILOMETRES), Latest(setOut, 24_000, 5_000, now))
        assertTrue(text.today, text.today.startsWith("4.0 km today ("))
        assertEquals("10.3 km to Fir-wood camp", text.next)
    }

    @Test
    fun `yesterday's reading isn't passed off as today's`() {
        val text = text(settings, Latest(setOut, 24_000, 5_000, now.minusSeconds(86_400)))
        assertEquals("Open the app for today's miles", text.today)
        assertEquals("Birch grove", text.place)
    }

    @Test
    fun `a reading from before starting again is ignored`() {
        val text = text(settings.copy(startedAt = now), Latest(setOut, 24_000, 5_000, now))
        assertEquals(settings.route.start.name, text.place)
    }

    @Test
    fun `says so before setting out and at the end`() {
        assertEquals("Not set out yet", text(settings.copy(startedAt = null), null).today)
        val end = text(settings, Latest(setOut, 9_000_000, 0, now))
        assertEquals("The end of the road", end.next)
        assertEquals(100, end.percent)
    }
}
