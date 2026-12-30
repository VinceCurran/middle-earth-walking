package com.vincecurran.middleearthwalking.journey

/**
 * Where a route's walkers were on one day. Between dated places they are assumed to keep a steady pace.
 *
 * [from] is the last place they reached, and [to] the one they are heading for, or null if they are staying put.
 * [roadKm] is their distance from Bag End along their own road.
 */
data class Whereabouts(val route: Route, val from: Waypoint, val to: Waypoint?, val roadKm: Double)

/** Null until the walkers have set out. [day] counts from the day Frodo left Bag End. */
fun Route.whereabouts(day: Int): Whereabouts? {
    if (day < start.leaves) return null
    val from = waypoints.last { it.arrives <= day }
    val to = waypoints.getOrNull(waypoints.indexOf(from) + 1)
    if (to == null || day <= from.leaves) return Whereabouts(this, from, null, kmFromBagEnd + from.km)
    val pace = (to.km - from.km) / (to.arrives - from.leaves)
    return Whereabouts(this, from, to, kmFromBagEnd + from.km + pace * (day - from.leaves))
}

/** One line of the comparison. [kmAhead] is negative when they are behind the player. */
data class Companion(val route: Route, val whereabouts: Whereabouts?, val kmAhead: Double?, val daysUntilTheySetOut: Int)

/**
 * Compares the player with everyone in the Fellowship [daysWalking] days after setting out.
 *
 * The player sets out on the day their chosen route does, so on Frodo's route day 30 is Frodo's day 30,
 * and on Boromir's route day 0 is the day the Fellowship left Rivendell.
 * Companions are listed from the furthest along, with those yet to set out last.
 */
fun compare(progress: Progress, daysWalking: Int): List<Companion> {
    val day = storyDay(progress.route, daysWalking)
    val playerKm = progress.route.kmFromBagEnd + progress.km
    return Routes.all.map { route ->
        val there = route.whereabouts(day)
        Companion(route, there, there?.let { it.roadKm - playerKm }, (route.start.leaves - day).coerceAtLeast(0))
    }.sortedWith(compareBy(nullsLast(reverseOrder())) { it.kmAhead })
}
