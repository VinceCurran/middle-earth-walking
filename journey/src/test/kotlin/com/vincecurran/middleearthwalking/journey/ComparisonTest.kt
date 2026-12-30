package com.vincecurran.middleearthwalking.journey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComparisonTest {
    private val frodo = Routes.frodoAndSam

    private fun List<Companion>.of(route: Route) = single { it.route == route }

    @Test
    fun `the quest lasts from 23 September to 25 March in the Shire calendar`() {
        assertEquals(0, sep(23))
        assertEquals(27, oct(20))
        assertEquals(92, dec(25))
        assertEquals(100, jan(1))
        assertEquals(184, mar(25))
    }

    @Test
    fun `dates run forward along every route`() {
        Routes.all.forEach { route ->
            route.waypoints.forEach { assertTrue("${route.id}: ${it.name}", it.arrives <= it.leaves) }
            route.waypoints.zipWithNext { a, b -> assertTrue("${route.id}: ${b.name}", a.leaves < b.arrives) }
        }
    }

    @Test
    fun `walkers keep a steady pace between dated places`() {
        val there = frodo.whereabouts(sep(28))!!
        // Bucklebury at 115 km on the 26th, Bree at 215 km on the 29th.
        assertEquals(115 + 100 * 2 / 3.0, there.roadKm, 0.001)
        assertEquals("Bucklebury", there.from.name)
        assertEquals("Bree", there.to?.name)
    }

    @Test
    fun `walkers stay put while they rest and after they finish`() {
        listOf(oct(20), nov(15), dec(25)).forEach {
            assertEquals(735.0, frodo.whereabouts(it)!!.roadKm, 0.001)
            assertNull(frodo.whereabouts(it)!!.to)
        }
        assertEquals("Mount Doom", frodo.whereabouts(5_000)!!.from.name)
    }

    @Test
    fun `everyone in the Company is in the same place while it is together`() {
        listOf(dec(25), jan(5), jan(30), feb(20), feb(26)).forEach { day ->
            val places = Routes.all.map { it.whereabouts(day)!!.roadKm }
            assertEquals("day $day", places.min(), places.max(), 0.001)
        }
    }

    @Test
    fun `day 30 of the player's walk is compared with day 30 of the quest`() {
        val companions = compare(Progress(frodo, 100.0), 30)
        assertEquals(635.0, companions.of(frodo).kmAhead!!, 0.001)
        assertEquals("Rivendell", companions.of(Routes.aragorn).whereabouts!!.from.name)
        val boromir = companions.of(Routes.boromir)
        assertNull(boromir.kmAhead)
        assertEquals(62, boromir.daysUntilTheySetOut)
    }

    @Test
    fun `a player ahead of everyone sees them behind`() {
        val companions = compare(Progress(frodo, 500.0), 2)
        assertEquals(-385.0, companions.of(frodo).kmAhead!!, 0.001)
        assertNull(companions.of(Routes.aragorn).whereabouts)
        assertNull(companions.last().kmAhead)
    }

    @Test
    fun `a route that starts at Rivendell sets out with the Company`() {
        val companions = compare(Progress(Routes.boromir, 0.0), 0)
        companions.forEach { assertEquals(it.route.id, 0.0, it.kmAhead!!, 0.001) }
    }

    @Test
    fun `the furthest along come first`() {
        val ahead = compare(Progress(frodo, 0.0), mar(20)).map { it.kmAhead!! }
        assertEquals(ahead.sortedDescending(), ahead)
    }
}
