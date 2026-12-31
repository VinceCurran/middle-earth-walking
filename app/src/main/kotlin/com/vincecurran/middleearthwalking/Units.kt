package com.vincecurran.middleearthwalking

import com.vincecurran.middleearthwalking.journey.KM_PER_MILE
import kotlin.math.roundToInt

/** What distances are shown in. Everything is stored in kilometres. [label] is how Settings names it. */
enum class Units(val label: String, val km: Double, private val one: String, val many: String) {
    MILES("Miles", KM_PER_MILE, "mile", "miles"),
    KILOMETRES("Kilometres", 1.0, "km", "km"),

    /** About three miles, as in the book. */
    LEAGUES("Leagues", 3 * KM_PER_MILE, "league", "leagues");

    fun number(km: Double): String = "%,.1f".format(km / this.km)

    /** A distance, such as "3.1 miles". */
    fun of(km: Double): String = "${number(km)} $many"

    /** How far along a road something is, such as "mile 63.0" or "km 101.4". */
    fun mark(km: Double): String = "$one ${number(km)}"

    fun stride(stepsPerMile: Int): String = "%,d steps a %s".format((stepsPerMile / KM_PER_MILE * km).roundToInt(), one)
}
