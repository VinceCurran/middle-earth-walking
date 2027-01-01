package com.vincecurran.middleearthwalking.journey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CharactersTest {
    private fun find(name: String, day: Int) = Characters.on(StoryTime.evening(day)).single { it.name == name }

    @Test
    fun `sightings run in order without overlapping`() {
        Characters.tracks.forEach { track ->
            track.sightings.forEach { assertTrue("${track.name}: ${it.note}", it.until >= it.from) }
            track.sightings.zipWithNext { a, b -> assertTrue("${track.name}: ${b.note}", b.from > a.until) }
        }
    }

    @Test
    fun `Gandalf is somewhere on every day`() {
        (0..400).forEach { assertEquals("day $it", "Gandalf", Characters.on(StoryTime.evening(it)).first().name) }
    }

    @Test
    fun `all of the Fellowship is on the map once, every day`() {
        val members = listOf("Frodo", "Sam", "Aragorn", "Legolas", "Gimli", "Pippin", "Merry", "Boromir")
        (0..mar(25)).forEach { day ->
            val onRoutes = Routes.all.filter { it.whereabouts(StoryTime.evening(day)) != null }.flatMap { it.walkers.split(" and ") }
            val names = onRoutes + Characters.on(StoryTime.evening(day)).map { it.name }
            members.forEach { member -> assertEquals("$member on day $day", 1, names.count { it == member }) }
        }
    }

    @Test
    fun `Gandalf keeps company with the right people`() {
        assertEquals(Places.weathertop, find("Gandalf", oct(3)).point)
        assertEquals(Routes.frodoAndSam.whereabouts(StoryTime.evening(jan(5)))!!.point, find("Gandalf", jan(5)).point)
        assertEquals(Routes.pippin.whereabouts(StoryTime.evening(mar(7)))!!.point, find("Gandalf", mar(7)).point)
        assertEquals(Places.minasTirith, find("Gandalf", mar(15)).point)
        assertEquals(Places.blackGate, find("Gandalf", mar(25)).point)
    }

    @Test
    fun `Gandalf walks with the Fellowship from the first step`() {
        listOf(0.0, 0.5, 1.0).forEach { daylight ->
            listOf(dec(25), dec(26), jan(13), mar(18), mar(24)).forEach { day ->
                val time = StoryTime(day, daylight)
                val gandalf = Characters.on(time).single { it.name == "Gandalf" }.point
                val aragorn = Routes.aragorn.whereabouts(time)!!.point
                assertEquals("day $day", aragorn.x, gandalf.x, 0.001f)
                assertEquals("day $day", aragorn.y, gandalf.y, 0.001f)
            }
        }
    }

    @Test
    fun `nobody jumps overnight`() {
        (0..mar(25)).forEach { day ->
            val (evening, morning) = listOf(StoryTime.evening(day), StoryTime(day + 1, 0.0))
                .map { time -> (Characters.on(time) + BlackRiders.on(time)).associate { it.name to it.point } }
            (evening.keys intersect morning.keys).forEach { assertEquals("$it after day $day", evening[it], morning[it]) }
        }
    }

    @Test
    fun `the dead leave the map`() {
        assertTrue(Characters.on(StoryTime.evening(mar(15))).any { it.name == "Théoden" })
        val after = Characters.on(StoryTime.evening(mar(16))).map { it.name }
        assertTrue("Théoden" !in after && "Denethor" !in after)
        assertTrue(Characters.on(StoryTime.evening(mar(26))).none { it.name == "Gollum" || it.name == "Sauron" })
    }

    @Test
    fun `directions follow the compass`() {
        val here = MapPoint(10f, 10f)
        assertEquals("north", here.directionTo(MapPoint(10f, 0f)))
        assertEquals("south-east", here.directionTo(MapPoint(20f, 20f)))
        assertEquals("west", here.directionTo(MapPoint(0f, 10f)))
        assertEquals("north-west", here.directionTo(MapPoint(0f, 0f)))
    }
}
