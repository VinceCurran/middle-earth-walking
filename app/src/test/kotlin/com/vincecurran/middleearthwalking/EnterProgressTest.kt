package com.vincecurran.middleearthwalking

import com.vincecurran.middleearthwalking.journey.KM_PER_MILE
import com.vincecurran.middleearthwalking.journey.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class EnterProgressTest {
    private val route = Routes.byId(null)
    private val setOut = Instant.parse("2026-11-01T00:00:00Z")
    private val entered = Instant.parse("2026-12-30T09:00:00Z")

    @Test
    fun `steps count on top of what was entered, from the moment it was`() {
        val moved = Settings(route, setOut, 2_000, headStart = HeadStart(100 * KM_PER_MILE, entered))
        assertEquals(entered, moved.countFrom)
        assertEquals(100 * KM_PER_MILE, moved.progress(0).km, 1e-9)
        assertEquals(103 * KM_PER_MILE, moved.progress(6_000).km, 1e-9)
    }

    @Test
    fun `without a head start, every step since setting out counts`() {
        val settings = Settings(route, setOut, 2_000)
        assertEquals(setOut, settings.countFrom)
        assertEquals(3 * KM_PER_MILE, settings.progress(6_000).km, 1e-9)
    }

    @Test
    fun `a new stride leaves the entered miles alone`() {
        val moved = Settings(route, setOut, 2_000, headStart = HeadStart(50.0, entered))
        assertEquals(50.0, moved.copy(stepsPerMile = 3_000).progress(0).km, 1e-9)
    }

    @Test
    fun `distances read with a point or a comma, and only along the route`() {
        assertEquals(12.5 * KM_PER_MILE, readDistance(" 12.5 ", Units.MILES, route)!!, 1e-9)
        assertEquals(12.5 * KM_PER_MILE, readDistance("12,5", Units.MILES, route)!!, 1e-9)
        assertEquals(route.totalKm, readDistance("%.1f".format(route.totalKm / KM_PER_MILE), Units.MILES, route)!!, 0.1)
        assertEquals(12.5, readDistance("12.5", Units.KILOMETRES, route)!!, 1e-9)
        assertEquals(route.totalKm, readDistance("%.1f".format(route.totalKm), Units.KILOMETRES, route)!!, 0.1)
        listOf("", "far", "-1", "NaN", "Infinity", "99999").forEach { assertNull(it, readDistance(it, Units.MILES, route)) }
    }

    @Test
    fun `leagues are typed with the miles on top`() {
        assertEquals(71 * KM_PER_MILE, readLeagues("23", "2", route)!!, 1e-9)
        assertEquals(74 * KM_PER_MILE, readLeagues("23", "5", route)!!, 1e-9)
        assertEquals(69 * KM_PER_MILE, readLeagues("23", "", route)!!, 1e-9)
        assertEquals(1.5 * KM_PER_MILE, readLeagues("", "1.5", route)!!, 1e-9)
        val (leagues, miles) = toLeaguesAndMiles(route.totalKm)
        assertEquals(route.totalKm, readLeagues(leagues, miles, route)!!, 0.1)
        for ((l, m) in listOf("" to "", "x" to "1", "-1" to "5", "1" to "-1", "593" to "50")) assertNull("$l, $m", readLeagues(l, m, route))
    }

    @Test
    fun `friends see the day a walker set out, even from an old update`() {
        val zone = ZoneId.systemDefault()
        val updated = LocalDate.of(2026, 12, 20).atTime(18, 0).atZone(zone).toInstant()
        assertEquals(LocalDate.of(2026, 12, 8), Walker("a", "Rosie", route.id, 1.0, 12, updated).setOut)
    }
}
