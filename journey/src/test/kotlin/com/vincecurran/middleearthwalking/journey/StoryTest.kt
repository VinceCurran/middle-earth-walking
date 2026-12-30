package com.vincecurran.middleearthwalking.journey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryTest {
    @Test
    fun `events are listed in date order, within the quest`() {
        val days = Story.events.map { it.day }
        assertEquals(days.sorted(), days)
        assertEquals(sep(23), days.first())
        assertEquals(mar(25), days.last())
    }

    @Test
    fun `a day splits the story into passed, today and coming up`() {
        val moment = Story.around(mar(15))
        assertTrue(moment.passed.all { it.day < mar(15) })
        assertEquals(3, moment.passed.size)
        assertEquals(4, moment.today.size)
        assertEquals(listOf(mar(16), mar(17), mar(18)), moment.comingUp.map { it.day })
    }

    @Test
    fun `each region shows its latest news and quiet regions show none`() {
        val latest = Story.around(oct(23)).latest
        assertEquals(oct(20), latest.getValue(Region.ERIADOR).day)
        assertEquals(sep(23), latest.getValue(Region.ROHAN).day)
        assertEquals(setOf(Region.ERIADOR, Region.ROHAN), latest.keys)
    }

    @Test
    fun `the story ends with the quest`() {
        val moment = Story.around(500)
        assertTrue(moment.today.isEmpty() && moment.comingUp.isEmpty())
        assertEquals(mar(25), moment.passed.last().day)
    }

    @Test
    fun `days turn into dates in the story`() {
        assertEquals("23 September", storyDate(0))
        assertEquals("1 October", storyDate(oct(1)))
        assertEquals("30 December", storyDate(dec(30)))
        assertEquals("Yule", storyDate(dec(30) + 1))
        assertEquals("Yule", storyDate(dec(30) + 2))
        assertEquals("1 January", storyDate(jan(1)))
        assertEquals("25 March", storyDate(184))
    }

    @Test
    fun `the story day counts from when the chosen route sets out`() {
        assertEquals(30, storyDay(Routes.frodoAndSam, 30))
        assertEquals(dec(27), storyDay(Routes.boromir, 2))
    }
}
