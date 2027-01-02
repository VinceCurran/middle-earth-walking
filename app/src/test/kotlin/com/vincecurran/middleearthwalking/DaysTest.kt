package com.vincecurran.middleearthwalking

import com.vincecurran.middleearthwalking.journey.KM_PER_MILE
import com.vincecurran.middleearthwalking.journey.Routes
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class DaysTest {
    private val first = LocalDate.of(2026, 12, 31)
    private val settings = Settings(Routes.byId("aragorn"), Instant.EPOCH, stepsPerMile = 2_000)
    private val days = listOf(DaySteps(first, 4_000), DaySteps(first.plusDays(1), 0), DaySteps(first.plusDays(2), 1_000))

    private fun miles(km: Double) = km / KM_PER_MILE

    @Test
    fun `each day has its own distance and carries on from the day before`() {
        val walked = walkedDays(settings, days)
        assertEquals(listOf(2.0, 0.0, 0.5), walked.map { miles(it.km) })
        assertEquals(listOf(2.0, 2.0, 2.5), walked.map { miles(it.end.km) })
        assertEquals(settings.progress(5_000).km, walked.last().end.km, 1e-9)
    }

    @Test
    fun `the days carry on from miles entered by hand`() {
        val walked = walkedDays(settings.copy(headStart = HeadStart(10 * KM_PER_MILE, Instant.EPOCH)), days)
        assertEquals(2.0, miles(walked.first().km), 1e-9)
        assertEquals(12.0, miles(walked.first().end.km), 1e-9)
    }

    @Test
    fun `the last two days go by name`() {
        val today = first.plusDays(2)
        assertEquals("Today", dayName(today, today))
        assertEquals("Yesterday", dayName(today.minusDays(1), today))
    }
}
