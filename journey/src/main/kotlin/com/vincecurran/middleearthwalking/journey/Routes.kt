package com.vincecurran.middleearthwalking.journey

const val KM_PER_MILE = 1.609344

/**
 * A place on a route. [km] is the distance walked from the start of that route.
 *
 * [arrives] and [leaves] are days after Frodo left Bag End. They differ where the walkers rested.
 * [at] is its position on the map.
 */
data class Waypoint(
    val name: String,
    val km: Double,
    val arrives: Int,
    val leaves: Int,
    val note: String,
    val at: MapPoint,
)

/**
 * Somewhere to reach along the way: a [main] place, which is also a [Waypoint], or a smaller stop between two.
 * [at] is null where the map only follows the road.
 */
data class Stop(val name: String, val km: Double, val note: String, val main: Boolean, val at: MapPoint?)

/** The walkers ended [day] at [km] from the start of their route. */
data class Camp(val day: Int, val km: Double)

/** [kmFromBagEnd] is how far along the road from Bag End the route starts. */
data class Route(
    val id: String,
    val walkers: String,
    val kmFromBagEnd: Double,
    val waypoints: List<Waypoint>,
    /** Every place and stop, in walking order. */
    val stops: List<Stop>,
    /** Where the walkers ended each day, in date order, from the evening before they set out. Some days are missing. */
    val camps: List<Camp>,
) {
    val start get() = waypoints.first()
    val end get() = waypoints.last()
    val totalKm get() = end.km
}

/**
 * Leg lengths are estimates from two published tables:
 *  - km legs: https://lord-of-the-steps.ru/en/blog/frodos-route (credits Fonstad's Atlas of Middle-earth)
 *  - mile legs: https://lotroplayers.com/2013/09/26/walking-into-mordor/
 *
 * Dates follow the Tale of Years, as listed at https://tolkiengateway.net/wiki/Third_Age_3018
 * and https://tolkiengateway.net/wiki/Third_Age_3019.
 */
object Routes {
    private class Leg(
        val to: String,
        val at: MapPoint,
        val km: Double,
        val arrives: Int,
        val leaves: Int,
        val note: String,
        val stretch: Stretch,
    )

    private fun km(
        to: String, at: MapPoint, km: Int, arrives: Int, note: String,
        stretch: Stretch, leaves: Int = arrives,
    ) = Leg(to, at, km.toDouble(), arrives, leaves, note, stretch)

    private fun miles(
        to: String, at: MapPoint, miles: Int, arrives: Int, note: String,
        stretch: Stretch, leaves: Int = arrives,
    ) = Leg(to, at, miles * KM_PER_MILE, arrives, leaves, note, stretch)

    private val leavesRivendell = dec(25)
    private val fellowshipBreaks = feb(26)

    private val bagEndToBree = listOf(
        km("Bucklebury", Places.bucklebury, 115, sep(25),
            "Across the Brandywine, with Black Riders behind.", Stops.toBucklebury, leaves = sep(26),
        ),
        km("Bree", Places.bree, 100, sep(29),
            "The Prancing Pony, and a Ranger in the corner.", Stops.toBree, leaves = sep(30),
        ),
    )
    private val breeToRivendell = listOf(
        km("Weathertop", Places.weathertop, 170, oct(6),
            "The old watchtower, and an attack in the night.", Stops.toWeathertop,
        ),
        km("Rivendell", Places.rivendell, 350, oct(20),
            "Over the Ford to the house of Elrond.", Stops.toRivendell, leaves = leavesRivendell,
        ),
    )
    private val rivendellToAmonHen = listOf(
        km("Moria", Places.moria, 550, jan(13),
            "The pass was closed, so the road goes under the mountains.", Stops.toMoria,
        ),
        km("Lothlórien", Places.lothlorien, 195, jan(17),
            "Rest among the mallorn trees.", Stops.toLothlorien, leaves = feb(16),
        ),
        km("Amon Hen", Places.amonHen, 625, feb(25),
            "Down the Anduin to where the Fellowship breaks.", Stops.toAmonHen, leaves = fellowshipBreaks,
        ),
    )
    private val hunt =
        miles("Isengard", Places.isengard, 484, mar(5),
            "Over Rohan on the trail of the Orcs, then to Saruman's ruined gate.", Stops.theHunt,
        )
    private val pathsOfTheDead =
        miles("Minas Tirith", Places.minasTirith, 786, mar(15),
            "By Dunharrow and the Paths of the Dead.", Stops.pathsOfTheDead, leaves = mar(18),
        )
    private val blackGate = miles("The Black Gate", Places.blackGate, 138, mar(25),
        "The last march, to buy the Ring-bearer time.", Stops.toTheBlackGate,
    )
    private val carriedToIsengard =
        miles("Isengard", Places.isengard, 355, mar(2),
            "Taken by Orcs, then carried by Ents.", Stops.carriedByOrcs, leaves = mar(5),
        )

    private val bagEndToBreeKm = bagEndToBree.sumOf { it.km }
    private val bagEndToRivendellKm = bagEndToBreeKm + breeToRivendell.sumOf { it.km }

    private fun route(
        id: String,
        walkers: String,
        start: String,
        leaves: Int,
        at: MapPoint,
        note: String,
        legs: List<Leg>,
        kmFromBagEnd: Double = 0.0,
    ): Route {
        var walked = 0.0
        val waypoints = mutableListOf(Waypoint(start, 0.0, leaves, leaves, note, at))
        val stops = mutableListOf(Stop(start, 0.0, note, main = true, at))
        // A night on the next leg replaces one at the place where it starts.
        val camps = sortedMapOf(leaves - 1 to 0.0)
        legs.forEach { leg ->
            val stretch = leg.stretch
            stretch.nights.forEach {
                camps[it.day] = walked + leg.km * (it.mile - stretch.from) / (stretch.to - stretch.from)
            }
            stretch.stops.mapTo(stops) {
                val km = walked + leg.km * (it.mile - stretch.from) / (stretch.to - stretch.from)
                Stop(it.name, km, it.note, main = false, it.at)
            }
            walked += leg.km
            (leg.arrives..maxOf(leg.arrives, leg.leaves - 1)).forEach { camps[it] = walked }
            waypoints += Waypoint(leg.to, walked, leg.arrives, leg.leaves, leg.note, leg.at)
            stops += Stop(leg.to, walked, leg.note, main = true, leg.at)
        }
        return Route(id, walkers, kmFromBagEnd, waypoints, stops, camps.map { (day, km) -> Camp(day, km) })
    }

    val frodoAndSam = route(
        "frodo-sam", "Frodo and Sam", "Bag End", sep(23), Places.bagEnd, "Out of the door and onto the road.",
        bagEndToBree + breeToRivendell + rivendellToAmonHen + listOf(
            km("Dead Marshes", Places.deadMarshes, 255, mar(1),
                "Lights in the water. Don't follow them.", Stops.toDeadMarshes,
            ),
            km("Minas Morgul", Places.minasMorgul, 280, mar(10),
                "Past the pale tower to the foot of the stairs.", Stops.toMinasMorgul,
            ),
            km("Cirith Ungol", Places.cirithUngol, 35, mar(12),
                "Up the stairs and through Shelob's tunnel.", Stops.toCirithUngol, leaves = mar(15),
            ),
            km("Mount Doom", Places.mountDoom, 190, mar(25),
                "Across Gorgoroth to the fire. The quest is done.", Stops.toMountDoom,
            ),
        ),
    )

    val aragorn = route(
        "aragorn", "Aragorn", "Bree", sep(30), Places.bree, "Strider leads four hobbits into the wild.",
        breeToRivendell + rivendellToAmonHen + listOf(hunt, pathsOfTheDead, blackGate),
        kmFromBagEnd = bagEndToBreeKm,
    )

    val legolasAndGimli = route(
        "legolas-gimli", "Legolas and Gimli", "Rivendell", leavesRivendell, Places.rivendell,
        "Nine walkers set out from Elrond's house.",
        rivendellToAmonHen + listOf(hunt, pathsOfTheDead, blackGate),
        kmFromBagEnd = bagEndToRivendellKm,
    )

    val pippin = route(
        "pippin", "Pippin", "Bag End", sep(23), Places.bagEnd, "Out of the door and onto the road.",
        bagEndToBree + breeToRivendell + rivendellToAmonHen + listOf(
            carriedToIsengard,
            miles("Minas Tirith", Places.minasTirith, 517, mar(9),
                "On Shadowfax with Gandalf, to the White City.", Stops.withGandalf, leaves = mar(18),
            ),
            blackGate,
        ),
    )

    val merry = route(
        "merry", "Merry", "Bag End", sep(23), Places.bagEnd, "Out of the door and onto the road.",
        bagEndToBree + breeToRivendell + rivendellToAmonHen + listOf(
            carriedToIsengard,
            miles("Minas Tirith", Places.minasTirith, 578, mar(15),
                "By Dunharrow and Edoras, with the Riders of Rohan.", Stops.withTheRohirrim,
            ),
        ),
    )

    val boromir = route(
        "boromir", "Boromir", "Rivendell", leavesRivendell, Places.rivendell, "Nine walkers set out from Elrond's house.",
        rivendellToAmonHen,
        kmFromBagEnd = bagEndToRivendellKm,
    )

    val all = listOf(frodoAndSam, aragorn, legolasAndGimli, pippin, merry, boromir)

    fun byId(id: String?): Route = all.firstOrNull { it.id == id } ?: frodoAndSam
}
