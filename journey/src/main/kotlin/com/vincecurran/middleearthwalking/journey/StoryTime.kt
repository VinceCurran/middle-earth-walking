package com.vincecurran.middleearthwalking.journey

import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.sin

/**
 * A moment in the story. [day] counts from the day Frodo left Bag End, and [daylight] is the part of that day's
 * daylight that has gone by: 0 until sunrise and 1 from sunset. Everyone travels only in daylight.
 */
data class StoryTime(val day: Int, val daylight: Double) {
    constructor(day: Int, clock: LocalTime) : this(day, daylightGone(day, clock))

    /** 3.0 is the evening of day 3, and 3.5 is halfway through the daylight of day 4. */
    internal val daysDone: Double get() = day - 1 + daylight

    companion object {
        fun evening(day: Int) = StoryTime(day, 1.0)
    }
}

/**
 * Tolkien put Hobbiton and Rivendell at about the latitude of Oxford, where the shortest day has close to 8 hours of
 * light. Frodo left Bag End at the autumn equinox, so day 0 has 12 hours, and noon is in the middle of every day.
 */
private fun daylightGone(day: Int, clock: LocalTime): Double {
    val hours = 12 - 4.2 * sin(2 * PI * day / 365)
    val sunrise = 12 - hours / 2
    return ((clock.toSecondOfDay() / 3600.0 - sunrise) / hours).coerceIn(0.0, 1.0)
}
