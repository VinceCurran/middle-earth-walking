package com.vincecurran.middleearthwalking

import com.vincecurran.middleearthwalking.journey.MapPoint
import com.vincecurran.middleearthwalking.journey.spot

/** The name of a land, written around [at], or of a sea or river ([water]). [turn] is in degrees. */
internal class MapName(
    val title: String,
    val at: MapPoint,
    val turn: Float = 0f,
    val small: Boolean = false,
    val water: Boolean = false,
)

/** What part of Jean Tinland's map the app shows, and the names written on it. The drawing itself is in [MapTiles]. */
internal object MapArt {
    /** The corners of the crop that tools/map-tiles.py makes. */
    private val topLeft = spot(100.0 * 144 / 22_800, 100.0 * 144 / 15_600)
    private val bottomRight = spot(100.0 * 20_400 / 22_800, 100.0 * 12_480 / 15_600)

    val west = topLeft.x
    val north = topLeft.y
    val east = bottomRight.x
    val south = bottomRight.y

    val names = listOf(
        MapName("ERIADOR", spot(36.0, 31.5)),
        MapName("RHOVANION", spot(70.0, 31.0)),
        MapName("ROHAN", spot(49.6, 55.6)),
        MapName("GONDOR", spot(50.5, 69.2)),
        MapName("MORDOR", spot(69.5, 65.5)),
        MapName("RHÛN", spot(82.5, 27.0)),
        MapName("THE SEA", spot(17.4, 62.0), water = true),
        MapName("The Shire", spot(26.6, 28.4), small = true),
        MapName("Misty Mountains", spot(48.9, 21.0), turn = 82f, small = true),
        MapName("Mirkwood", spot(58.6, 30.0), small = true),
        MapName("Fangorn", spot(46.75, 46.2), small = true),
        MapName("Lothlórien", spot(49.0, 41.0), small = true),
        MapName("White Mountains", spot(41.0, 62.5), small = true),
        MapName("Dunland", spot(40.35, 43.8), small = true),
        MapName("Enedwaith", spot(34.5, 48.5), small = true),
        MapName("The Brown Lands", spot(57.5, 47.5), small = true),
        MapName("Ithilien", spot(60.3, 70.5), small = true),
        MapName("Angmar", spot(41.4, 11.0), small = true),
        MapName("Iron Hills", spot(71.0, 18.0), small = true),
        MapName("Belfalas", spot(47.0, 75.0), small = true),
        MapName("Bay of Belfalas", spot(42.0, 78.0), small = true, water = true),
        MapName("Sea of Rhûn", spot(81.1, 39.5), small = true, water = true),
        MapName("Sea of Núrnen", spot(74.6, 73.0), small = true, water = true),
    )
}
