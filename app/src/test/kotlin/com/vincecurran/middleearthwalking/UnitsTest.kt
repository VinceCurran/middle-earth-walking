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
        fun leagues(miles: Double) = Units.LEAGUES.of(miles * KM_PER_MILE)
        assertEquals("45 leagues", leagues(135.0))
        assertEquals("23 leagues and 2 miles", leagues(71.0))
        assertEquals("1 league and 1 mile", leagues(4.2))
        assertEquals("23 leagues 2 mi", Units.LEAGUES.short(71 * KM_PER_MILE))
        assertEquals("23 leagues and 2 miles along", Units.LEAGUES.mark(71 * KM_PER_MILE))
        assertEquals("6,750 steps a league", Units.LEAGUES.stride(2_250))
        assertEquals("33 leagues east", away(MapPoint(0f, 0f), MapPoint(100f, 0f), Units.LEAGUES))
    }

    @Test
    fun `under a league it is in miles, and rounding never leaves three over`() {
        fun leagues(miles: Double) = Units.LEAGUES.of(miles * KM_PER_MILE)
        assertEquals("0.0 miles", leagues(0.0))
        assertEquals("2.9 miles", leagues(2.94))
        assertEquals("1 league", leagues(2.96))
        assertEquals("2 leagues", leagues(5.6))
        assertEquals("1" to "0.0", toLeaguesAndMiles(2.96 * KM_PER_MILE))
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
