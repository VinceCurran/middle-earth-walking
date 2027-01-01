package com.vincecurran.middleearthwalking.journey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlackRidersTest {
    @Test
    fun `they are somewhere on every day of the quest, and gone after it`() {
        (0..mar(25)).forEach { assertTrue("day $it", BlackRiders.on(StoryTime.evening(it)).isNotEmpty()) }
        assertTrue(BlackRiders.on(StoryTime.evening(mar(25) + 1)).isEmpty())
    }

    @Test
    fun `they meet Gandalf and later Frodo at Weathertop`() {
        assertEquals(listOf(Places.weathertop, Places.weathertop), BlackRiders.on(StoryTime.evening(oct(3))).map { it.point })
        val five = BlackRiders.on(StoryTime.evening(oct(6))).single { it.name == "Five Black Riders" }
        assertEquals(Places.weathertop, five.point)
        assertEquals(Places.weathertop, Routes.frodoAndSam.whereabouts(StoryTime.evening(oct(6)))!!.point)
    }

    @Test
    fun `they move between sightings`() {
        fun five(day: Int) = BlackRiders.on(StoryTime.evening(day)).single { it.name == "Five Black Riders" }.point
        val (from, to) = five(sep(23)) to five(sep(25))
        assertEquals((from.x + to.x) / 2, five(sep(24)).x, 0.01f)
        assertEquals((from.y + to.y) / 2, five(sep(24)).y, 0.01f)
    }

    @Test
    fun `the Witch-king dies on the Pelennor and the rest fight on`() {
        assertEquals(2, BlackRiders.on(StoryTime.evening(mar(15))).size)
        assertEquals(listOf("Winged Nazgûl"), BlackRiders.on(StoryTime.evening(mar(16))).map { it.name })
    }
}
