package com.vincecurran.middleearthwalking.journey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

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
    fun `camps run forward and never double back`() {
        Routes.all.forEach { route ->
            route.camps.zipWithNext { a, b ->
                assertTrue("${route.id} day ${b.day}", a.day < b.day && a.km <= b.km)
            }
        }
    }

    @Test
    fun `walkers reach every dated place on its date`() {
        Routes.all.forEach { route ->
            route.waypoints.drop(1).forEach {
                val before = route.kmAt(it.arrives - 1.0)
                val after = route.kmAt(it.arrives.toDouble())
                assertTrue("${route.id}: ${it.name}", before < it.km && it.km <= after)
            }
        }
    }

    @Test
    fun `each evening they are where the book has them sleep`() {
        fun evening(day: Int) = frodo.whereabouts(StoryTime.evening(day))!!.roadKm
        fun stop(name: String) = frodo.stops.first { it.name == name }.km
        assertEquals(stop("Fir-wood camp"), evening(sep(23)), 0.001)
        assertEquals(stop("Woody End"), evening(sep(24)), 0.001)
        assertEquals(stop("Crickhollow"), evening(sep(25)), 0.001)
        assertEquals(stop("Tom Bombadil's house"), evening(sep(27)), 0.001)
        assertEquals(stop("Barrow-downs"), evening(sep(28)), 0.001)
        assertEquals(stop("Henneth Annûn"), evening(mar(7)), 0.001)
    }

    @Test
    fun `walkers move in daylight and not at night`() {
        fun km(hour: Int, minute: Int = 0) = frodo.whereabouts(StoryTime(sep(24), LocalTime.of(hour, minute)))!!.roadKm
        val (firWood, woodyEnd) = listOf("Fir-wood camp", "Woody End").map { name -> frodo.stops.first { it.name == name }.km }
        assertEquals(firWood, km(0), 0.001)
        assertEquals(firWood, km(5), 0.001)
        assertEquals((firWood + woodyEnd) / 2, km(12), 0.001)
        assertEquals(woodyEnd, km(19), 0.001)
        assertEquals(woodyEnd, km(23, 59), 0.001)
    }

    @Test
    fun `days are shorter in midwinter`() {
        assertEquals(0.0, StoryTime(dec(21), LocalTime.of(7, 30)).daylight, 0.0)
        assertEquals(1.0, StoryTime(dec(21), LocalTime.of(16, 30)).daylight, 0.0)
        assertTrue(StoryTime(sep(23), LocalTime.of(7, 30)).daylight > 0)
    }

    @Test
    fun `the Company waits for dusk before leaving Rivendell`() {
        val there = Routes.boromir.whereabouts(StoryTime.evening(dec(25)))!!
        assertEquals("Rivendell", there.from.name)
        assertNull(there.to)
    }

    @Test
    fun `walkers stay put while they rest and after they finish`() {
        listOf(oct(20), nov(15), dec(25)).forEach {
            assertEquals(735.0, frodo.whereabouts(StoryTime.evening(it))!!.roadKm, 0.001)
            assertNull(frodo.whereabouts(StoryTime.evening(it))!!.to)
        }
        assertEquals("Mount Doom", frodo.whereabouts(StoryTime.evening(5_000))!!.from.name)
    }

    @Test
    fun `everyone in the Company is in the same place while it is together`() {
        listOf(dec(25), jan(5), jan(30), feb(20), feb(25)).forEach { day ->
            val places = Routes.all.map { it.whereabouts(StoryTime(day, 0.4))!!.roadKm }
            assertEquals("day $day", places.min(), places.max(), 0.001)
        }
    }

    @Test
    fun `day 30 of the player's walk is compared with day 30 of the quest`() {
        val companions = compare(Progress(frodo, 100.0), StoryTime.evening(storyDay(frodo, 30)))
        assertEquals(635.0, companions.of(frodo).kmAhead!!, 0.001)
        assertEquals("Rivendell", companions.of(Routes.aragorn).whereabouts!!.from.name)
        val boromir = companions.of(Routes.boromir)
        assertNull(boromir.kmAhead)
        assertEquals(62, boromir.daysUntilTheySetOut)
    }

    @Test
    fun `a player ahead of everyone sees them behind`() {
        val companions = compare(Progress(frodo, 500.0), StoryTime.evening(sep(26)))
        assertEquals(frodo.stops.first { it.name == "Tom Bombadil's house" }.km - 500, companions.of(frodo).kmAhead!!, 0.001)
        assertNull(companions.of(Routes.aragorn).whereabouts)
        assertNull(companions.last().kmAhead)
    }

    @Test
    fun `a route that starts at Rivendell sets out with the Company`() {
        val companions = compare(Progress(Routes.boromir, 0.0), StoryTime(storyDay(Routes.boromir, 0), 0.0))
        companions.forEach { assertEquals(it.route.id, 0.0, it.kmAhead!!, 0.001) }
    }

    @Test
    fun `the furthest along come first`() {
        val ahead = compare(Progress(frodo, 0.0), StoryTime.evening(mar(20))).map { it.kmAhead!! }
        assertEquals(ahead.sortedDescending(), ahead)
    }
}
