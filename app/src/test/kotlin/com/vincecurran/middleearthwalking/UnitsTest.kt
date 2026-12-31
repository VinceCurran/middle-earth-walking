package com.vincecurran.middleearthwalking

import com.vincecurran.middleearthwalking.journey.KM_PER_MILE
import com.vincecurran.middleearthwalking.journey.MapPoint
import org.junit.Assert.assertEquals
import org.junit.Test

class UnitsTest {
    @Test
    fun `the same distance in miles and kilometres`() {
        val km = 100 * KM_PER_MILE
        assertEquals("100.0 miles", Units.MILES.of(km))
        assertEquals("160.9 km", Units.KILOMETRES.of(km))
        assertEquals("mile 100.0", Units.MILES.mark(km))
        assertEquals("km 160.9", Units.KILOMETRES.mark(km))
    }

    @Test
    fun `a league is three miles`() {
        assertEquals("45.0 leagues", Units.LEAGUES.of(135 * KM_PER_MILE))
        assertEquals("6,750 steps a league", Units.LEAGUES.stride(2_250))
        assertEquals("33 leagues east", away(MapPoint(0f, 0f), MapPoint(100f, 0f), Units.LEAGUES))
    }

    @Test
    fun `stride and distances to others follow the units`() {
        assertEquals("2,250 steps a mile", Units.MILES.stride(2_250))
        assertEquals("1,398 steps a km", Units.KILOMETRES.stride(2_250))
        assertEquals("16.1 km ahead", gap(10 * KM_PER_MILE, Units.KILOMETRES))
        assertEquals("100 miles east", away(MapPoint(0f, 0f), MapPoint(100f, 0f), Units.MILES))
        assertEquals("161 km east", away(MapPoint(0f, 0f), MapPoint(100f, 0f), Units.KILOMETRES))
    }
}
