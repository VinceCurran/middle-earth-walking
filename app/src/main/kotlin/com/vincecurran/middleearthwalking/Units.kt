package com.vincecurran.middleearthwalking

import com.vincecurran.middleearthwalking.journey.KM_PER_MILE
import kotlin.math.roundToInt

private const val MILES_PER_LEAGUE = 3

/** What distances are shown in. Everything is stored in kilometres. [label] is how Settings names it. */
enum class Units(val label: String, val km: Double, private val one: String, val many: String) {
    MILES("Miles", KM_PER_MILE, "mile", "miles"),
    KILOMETRES("Kilometres", 1.0, "km", "km"),

    /** About three miles, as in the book. Shown as whole leagues and the miles left over. */
    LEAGUES("Leagues", MILES_PER_LEAGUE * KM_PER_MILE, "league", "leagues");

    /** A distance, such as "3.1 miles" or "23 leagues and 2 miles". */
    fun of(km: Double): String = if (this == LEAGUES) leagues(km, " and ", "mile", "miles") else "${number(km)} $many"

    /** The same for where there is little room, such as "23 leagues 2 mi". */
    fun short(km: Double): String = if (this == LEAGUES) leagues(km, " ", "mi", "mi") else of(km)

    /** How much of a road is walked, such as "3.1 of 1,780.2 miles". */
    fun outOf(km: Double, total: Double): String =
        if (this == LEAGUES) "${of(km)} of ${of(total)}" else "${number(km)} of ${of(total)}"

    /** How far along a road something is, such as "mile 63.0" or "21 leagues along". */
    fun mark(km: Double): String = if (this == LEAGUES) "${of(km)} along" else "$one ${number(km)}"

    fun stride(stepsPerMile: Int): String = "%,d steps a %s".format((stepsPerMile / KM_PER_MILE * km).roundToInt(), one)

    private fun number(km: Double): String = "%,.1f".format(km / this.km)
}

/** Under a league it is in miles and tenths, so that a short walk still shows. */
private fun leagues(km: Double, and: String, mile: String, miles: String): String {
    val exact = km / KM_PER_MILE
    if ((exact * 10).roundToInt() < MILES_PER_LEAGUE * 10) return "%.1f miles".format(exact)
    val whole = exact.roundToInt()
    val leagues = whole / MILES_PER_LEAGUE
    val left = whole % MILES_PER_LEAGUE
    val first = "%,d %s".format(leagues, if (leagues == 1) "league" else "leagues")
    return if (left == 0) first else "$first$and$left ${if (left == 1) mile else miles}"
}

/** Whole leagues, and the miles left over to one decimal place, as they are typed by hand. */
internal fun toLeaguesAndMiles(km: Double): Pair<String, String> {
    val tenths = (km / KM_PER_MILE * 10).roundToInt()
    val perLeague = MILES_PER_LEAGUE * 10
    return "${tenths / perLeague}" to "%.1f".format(tenths % perLeague / 10.0)
}
