package com.vincecurran.middleearthwalking.journey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class JourneyTest {
    private val frodo = Routes.frodoAndSam

    @Test
    fun `route totals match the published figures`() {
        val expectedMiles = mapOf(
            "frodo-sam" to 1779, "aragorn" to 2582, "legolas-gimli" to 2259,
            "pippin" to 2319, "merry" to 2242, "boromir" to 851,
        )
        assertEquals(expectedMiles.keys, Routes.all.map { it.id }.toSet())
        Routes.all.forEach {
            // The two source tables round their legs differently, by up to 2 miles in total.
            assertEquals(it.id, expectedMiles.getValue(it.id).toDouble(), it.totalKm / KM_PER_MILE, 2.0)
        }
        assertEquals(2865.0, frodo.totalKm, 0.001)
    }

    @Test
    fun `waypoints are in walking order`() {
        Routes.all.forEach { route ->
            assertEquals(0.0, route.start.km, 0.0)
            route.waypoints.zipWithNext { a, b -> assertTrue("${route.id}: ${b.name}", a.km < b.km) }
        }
    }

    @Test
    fun `a new walker is at the start`() {
        val p = Progress(frodo, 0.0)
        assertEquals("Bag End", p.last.name)
        assertEquals("Bucklebury", p.next?.name)
        assertEquals(115.0, p.kmToNext, 0.001)
        assertFalse(p.finished)
    }

    @Test
    fun `arriving exactly at a place counts as reaching it`() {
        val p = Progress(frodo, 215.0)
        assertEquals("Bree", p.last.name)
        assertEquals("Weathertop", p.next?.name)
    }

    @Test
    fun `walking past the end stops at the end`() {
        val p = Progress(frodo, 9_999.0)
        assertTrue(p.finished)
        assertEquals("Mount Doom", p.last.name)
        assertNull(p.next)
        assertEquals(1.0, p.fraction, 0.0)
        assertEquals(0.0, p.kmToNext, 0.0)
    }

    @Test
    fun `steps convert using the walker's own stride`() {
        assertEquals(KM_PER_MILE, stepsToKm(2_250, 2_250), 1e-9)
        assertEquals(KM_PER_MILE * 2, stepsToKm(4_000, 2_000), 1e-9)
        assertEquals(0.0, stepsToKm(-5, 2_250), 0.0)
    }

    @Test
    fun `an unknown route falls back to Frodo and Sam`() {
        assertEquals(frodo, Routes.byId("gollum"))
        assertEquals(frodo, Routes.byId(null))
    }
}
