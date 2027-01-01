package com.vincecurran.middleearthwalking.journey

/**
 * Where a route's walkers were at one moment.
 *
 * [from] is the last place they reached, and [to] the one they are heading for, or null if they are at [from].
 * [roadKm] is their distance from Bag End along their own road.
 */
data class Whereabouts(val route: Route, val from: Waypoint, val to: Waypoint?, val roadKm: Double)

/** Null until the day the walkers set out. */
fun Route.whereabouts(at: StoryTime): Whereabouts? {
    if (at.day < start.leaves) return null
    val km = kmAt(at.daysDone)
    val from = waypoints.last { it.km <= km }
    val to = if (km > from.km) waypoints.getOrNull(waypoints.indexOf(from) + 1) else null
    return Whereabouts(this, from, to, kmFromBagEnd + km)
}

/** How far along the route the walkers are after [daysDone], going steadily from each camp to the next. */
internal fun Route.kmAt(daysDone: Double): Double {
    val next = camps.indexOfFirst { it.day >= daysDone }
    if (next < 0) return camps.last().km
    if (next == 0) return camps.first().km
    val (left, bound) = camps[next - 1] to camps[next]
    // Exactly the camp's own distance on arrival, so that they count as being there.
    if (daysDone == bound.day.toDouble() || left.km == bound.km) return bound.km
    return left.km + (bound.km - left.km) * (daysDone - left.day) / (bound.day - left.day)
}

/** One line of the comparison. [kmAhead] is negative when they are behind the player. */
data class Companion(val route: Route, val whereabouts: Whereabouts?, val kmAhead: Double?, val daysUntilTheySetOut: Int)

/**
 * Compares the player with everyone in the Fellowship at the same point in the story. See [storyDay].
 *
 * The player sets out on the day their chosen route does, so on Frodo's route day 30 is Frodo's day 30,
 * and on Boromir's route day 0 is the day the Fellowship left Rivendell.
 * Companions are listed from the furthest along, with those yet to set out last.
 */
fun compare(progress: Progress, at: StoryTime): List<Companion> {
    val playerKm = progress.route.kmFromBagEnd + progress.km
    return Routes.all.map { route ->
        val there = route.whereabouts(at)
        Companion(route, there, there?.let { it.roadKm - playerKm }, (route.start.leaves - at.day).coerceAtLeast(0))
    }.sortedWith(compareBy(nullsLast(reverseOrder())) { it.kmAhead })
}
