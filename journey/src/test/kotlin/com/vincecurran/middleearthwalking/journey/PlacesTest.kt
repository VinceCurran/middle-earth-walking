package com.vincecurran.middleearthwalking.journey

import org.junit.Assert.assertEquals
import org.junit.Test

class PlacesTest {
    private val frodo = Routes.frodoAndSam

    @Test
    fun `each place on a route is where the map puts it`() {
        Routes.all.forEach { route ->
            route.waypoints.forEach { assertEquals("${route.id}: ${it.name}", it.at, route.pointAt(it.km)) }
        }
    }

    @Test
    fun `the map position moves along the road between places`() {
        // Halfway from Bag End to Woody End, the next stop with a set position.
        val woodyEnd = frodo.stops.first { it.name == "Woody End" }
        val there = frodo.pointAt(woodyEnd.km / 2)
        assertEquals(woodyEnd.at!!.x / 2, there.x, 0.01f)
        assertEquals(woodyEnd.at!!.y / 2, there.y, 0.01f)
    }

    @Test
    fun `the path follows the bends and stops at the walker`() {
        assertEquals(listOf(frodo.start.at), frodo.pathTo(0.0))
        assertEquals(
            listOf(
                Places.bagEnd, Places.woodyEnd, Places.bucklebury,
                Places.tomBombadil, Places.barrowDowns, Places.bree,
            ),
            frodo.pathTo(215.0),
        )
        assertEquals(frodo.end.at, frodo.pathTo(9_999.0).last())
    }

    @Test
    fun `companions who are together share a spot on the map`() {
        val spots = Routes.all.map { it.whereabouts(StoryTime.evening(jan(5)))!!.point }
        spots.forEach { assertEquals(0f, it.distanceTo(spots.first()), 0.01f) }
    }
}
