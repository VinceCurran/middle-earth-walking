package com.vincecurran.middleearthwalking.journey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StopsTest {
    private val frodo = Routes.frodoAndSam

    @Test
    fun `there is somewhere new to reach at least every 25 miles on every route`() {
        Routes.all.forEach { route ->
            route.stops.zipWithNext { a, b ->
                val gap = (b.km - a.km) / KM_PER_MILE
                assertTrue("${route.id}: ${a.name} to ${b.name} is $gap miles", gap > 0 && gap <= 25)
            }
        }
    }

    @Test
    fun `the main places are among the stops, where they were`() {
        Routes.all.forEach { route ->
            assertEquals(route.waypoints.map { it.name to it.km }, route.stops.filter { it.main }.map { it.name to it.km })
        }
    }

    @Test
    fun `every stop has a note, and no two in a row share a name`() {
        Routes.all.forEach { route ->
            assertTrue(route.stops.all { it.note.isNotBlank() })
            route.stops.zipWithNext { a, b -> assertTrue("${route.id}: ${a.name}", a.name != b.name) }
        }
    }

    @Test
    fun `progress names the next small stop as well as the next main place`() {
        val p = Progress(frodo, 100.0)
        assertEquals("Oak wood", p.lastStop.name)
        assertEquals("Farmer Maggot's house", p.nextStop?.name)
        assertEquals("Bucklebury", p.next?.name)
        assertTrue(p.kmToNextStop < p.kmToNext)
    }

    @Test
    fun `stops since an earlier look are only the new ones`() {
        val p = Progress(frodo, 100.0)
        assertEquals(listOf("Woody End", "Oak wood"), p.stopsSince(60.0).map { it.name })
        assertTrue(p.stopsSince(p.km).isEmpty())
        // A longer stride setting can put the walker further back than before.
        assertTrue(p.stopsSince(150.0).isEmpty())
        // Standing exactly on a stop counts as having seen it.
        assertTrue(p.stopsSince(p.lastStop.km).isEmpty())
    }

    @Test
    fun `nothing is left to reach at the end`() {
        val p = Progress(frodo, 9_999.0)
        assertEquals("Mount Doom", p.lastStop.name)
        assertNull(p.nextStop)
    }
}
