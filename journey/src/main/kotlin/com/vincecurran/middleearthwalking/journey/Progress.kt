package com.vincecurran.middleearthwalking.journey

const val DEFAULT_STEPS_PER_MILE = 2_250
val STEPS_PER_MILE_RANGE = 1_600..3_000

fun stepsToKm(steps: Long, stepsPerMile: Int): Double {
    require(stepsPerMile > 0) { "stepsPerMile must be positive" }
    return steps.coerceAtLeast(0) * KM_PER_MILE / stepsPerMile
}

/** Where someone who has walked [walkedKm] is on [route]. Distance past the end is ignored. */
class Progress(val route: Route, walkedKm: Double) {
    val km: Double = walkedKm.coerceIn(0.0, route.totalKm)
    val fraction: Double = km / route.totalKm
    val finished: Boolean = km >= route.totalKm

    /** The last place reached. */
    val last: Waypoint = route.waypoints.last { it.km <= km }

    /** The place ahead, or null at the end of the route. */
    val next: Waypoint? = route.waypoints.firstOrNull { it.km > km }

    val kmToNext: Double = next?.let { it.km - km } ?: 0.0

    /** The last stop reached, large or small. */
    val lastStop: Stop = route.stops.last { it.km <= km }

    /** The stop ahead, or null at the end of the route. */
    val nextStop: Stop? = route.stops.firstOrNull { it.km > km }

    val kmToNextStop: Double = nextStop?.let { it.km - km } ?: 0.0

    fun reached(stop: Stop): Boolean = stop.km <= km
}

/** The stops reached since the walker was [seenKm] along the same route. */
fun Progress.stopsSince(seenKm: Double): List<Stop> = route.stops.filter { it.km > seenKm && reached(it) }
