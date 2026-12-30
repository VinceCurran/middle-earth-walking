package com.vincecurran.middleearthwalking.journey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CharactersTest {
    private fun find(name: String, day: Int) = Characters.on(day).single { it.name == name }

    @Test
    fun `sightings run in order without overlapping`() {
        Characters.tracks.forEach { track ->
            track.sightings.forEach { assertTrue("${track.name}: ${it.note}", it.until >= it.from) }
            track.sightings.zipWithNext { a, b -> assertTrue("${track.name}: ${b.note}", b.from > a.until) }
        }
    }

    @Test
    fun `Gandalf is somewhere on every day`() {
        (0..400).forEach { assertEquals("day $it", "Gandalf", Characters.on(it).first().name) }
    }

    @Test
    fun `all of the Fellowship is on the map once, every day`() {
        val members = listOf("Frodo", "Sam", "Aragorn", "Legolas", "Gimli", "Pippin", "Merry", "Boromir")
        (0..mar(25)).forEach { day ->
            val onRoutes = Routes.all.filter { it.whereabouts(day) != null }.flatMap { it.walkers.split(" and ") }
            val names = onRoutes + Characters.on(day).map { it.name }
            members.forEach { member -> assertEquals("$member on day $day", 1, names.count { it == member }) }
        }
    }

    @Test
    fun `Gandalf keeps company with the right people`() {
        assertEquals(Places.weathertop, find("Gandalf", oct(3)).point)
        assertEquals(Routes.frodoAndSam.whereabouts(jan(5))!!.point, find("Gandalf", jan(5)).point)
        assertEquals(Routes.pippin.whereabouts(mar(7))!!.point, find("Gandalf", mar(7)).point)
        assertEquals(Places.minasTirith, find("Gandalf", mar(15)).point)
        assertEquals(Places.blackGate, find("Gandalf", mar(25)).point)
    }

    @Test
    fun `the dead leave the map`() {
        assertTrue(Characters.on(mar(15)).any { it.name == "Théoden" })
        val after = Characters.on(mar(16)).map { it.name }
        assertTrue("Théoden" !in after && "Denethor" !in after)
        assertTrue(Characters.on(mar(26)).none { it.name == "Gollum" || it.name == "Sauron" })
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
