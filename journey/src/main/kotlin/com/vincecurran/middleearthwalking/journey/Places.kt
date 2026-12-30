package com.vincecurran.middleearthwalking.journey

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt

/** A point on the map: roughly miles east ([x]) and south ([y]) of Bag End. */
data class MapPoint(val x: Float, val y: Float) {
    /** In a straight line, so roughly miles. */
    fun distanceTo(other: MapPoint): Float = hypot(other.x - x, other.y - y)

    /** The compass direction [other] lies in, such as "south-east". */
    fun directionTo(other: MapPoint): String {
        val turn = atan2(other.x - x, y - other.y) / (2 * PI)
        return compass[(turn * compass.size).roundToInt().mod(compass.size)]
    }

    private companion object {
        val compass = listOf("north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west")
    }
}

/** The whole of Jean Tinland's map, in miles across and down. Its author draws it 2,000 miles wide. */
private const val MAP_WIDTH = 2000
private const val MAP_HEIGHT = MAP_WIDTH * 15_600f / 22_800

/** The point [east] per cent of the way across Jean Tinland's map and [south] per cent of the way down it. */
fun spot(east: Double, south: Double) = MapPoint(
    ((east - 27.18) / 100 * MAP_WIDTH).toFloat(),
    ((south - 23.44) / 100 * MAP_HEIGHT).toFloat(),
)

/**
 * Places on Jean Tinland's map (GPL-3.0, https://github.com/Jean-Tinland/middle-earth). Most positions come from its
 * list of places, assets/data/pois.json. The rest are set by eye to match the drawing.
 */
internal object Places {
    val bagEnd = spot(27.18, 23.44)
    val bucklebury = spot(28.95, 25.6)
    val bree = spot(32.0, 25.4)
    val weathertop = spot(36.17, 25.15)
    val rivendell = spot(45.63, 24.13)
    val moria = spot(43.75, 35.77)
    val lothlorien = spot(49.79, 38.63)
    val amonHen = spot(55.1, 56.6)
    val deadMarshes = spot(59.05, 55.69)
    val blackGate = spot(61.9, 57.23)
    val minasMorgul = spot(61.9, 64.54)
    val cirithUngol = spot(62.3, 64.0)
    val mountDoom = spot(65.3, 61.8)
    val isengard = spot(41.77, 52.2)
    val minasTirith = spot(58.56, 65.57)

    // Smaller stops that the road is drawn through.
    val woodyEnd = spot(28.15, 26.37)
    val tomBombadil = spot(30.9, 26.4)
    val barrowDowns = spot(31.43, 27.4)
    val lastBridge = spot(41.33, 23.9)
    val hollin = spot(41.5, 33.5)
    val redhorn = spot(45.3, 34.0)
    val dimrillDale = spot(46.3, 36.9)
    val undeeps = spot(53.85, 45.54)
    val brownLands = spot(54.9, 47.0)
    val sarnGebir = spot(54.75, 53.4)
    val hennethAnnun = spot(60.2, 62.0)
    val crossRoads = spot(61.0, 64.9)
    val morgai = spot(62.9, 62.3)
    val isenmouthe = spot(63.7, 59.57)
    val fangornEdge = spot(48.9, 48.5)
    val edoras = spot(46.59, 57.89)
    val helmsDeep = spot(43.44, 55.11)
    val fordsOfIsen = spot(42.26, 52.9)
    val dunharrow = spot(46.59, 59.8)
    val erech = spot(46.77, 61.88)
    val linhir = spot(52.14, 72.59)
    val pelargir = spot(57.57, 73.42)
    val firienWood = spot(53.53, 62.03)
    val druadan = spot(57.94, 64.46)
    val osgiliath = spot(59.89, 65.06)

    // Places off the Fellowship's roads.
    val sarnFord = spot(30.3, 30.5)
    val tharbad = spot(35.63, 36.79)
    val northernHills = spot(42.66, 15.67)
    val fordOfBruinen = spot(44.97, 25.0)
    val khazadDum = spot(45.6, 36.2)
    val zirakzigil = spot(45.2, 35.7)
    val elvenkingsHalls = spot(59.34, 17.0)
    val dale = spot(61.52, 16.04)
    val eastfold = spot(48.54, 60.68)
    val fangorn = spot(46.75, 46.22)
    val dolAmroth = spot(45.22, 71.53)
    val pelennor = spot(59.1, 65.4)
    val baradDur = spot(67.44, 61.53)
}

/** Where someone [routeKm] along this route is on the map. */
fun Route.pointAt(routeKm: Double): MapPoint = pathTo(routeKm).last()

/** The line on the map from the start of the route to [routeKm] along it, through every stop with a set position. */
fun Route.pathTo(routeKm: Double): List<MapPoint> {
    val km = routeKm.coerceIn(0.0, totalKm)
    val path = mutableListOf(start.at)
    placed.zipWithNext { (fromKm, from), (toKm, to) ->
        if (km <= fromKm) return path
        val part = ((km - fromKm) / (toKm - fromKm)).toFloat()
        path += if (part >= 1f) to else MapPoint(from.x + (to.x - from.x) * part, from.y + (to.y - from.y) * part)
    }
    return path
}

private val Route.placed: List<Pair<Double, MapPoint>> get() = stops.mapNotNull { stop -> stop.at?.let { stop.km to it } }

/** Where the player is on the map. */
val Progress.point: MapPoint get() = route.pointAt(km)

/** Where the walkers are on the map. */
val Whereabouts.point: MapPoint get() = route.pointAt(roadKm - route.kmFromBagEnd)
