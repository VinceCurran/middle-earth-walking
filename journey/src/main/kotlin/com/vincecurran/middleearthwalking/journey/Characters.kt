package com.vincecurran.middleearthwalking.journey

enum class Side { GANDALF, FRIEND, FOE, RIDER }

/** Someone in the story on one day of it. [note] says what they are up to. */
data class Character(val name: String, val side: Side, val point: MapPoint, val note: String)

/** The last day of a sighting that never ends. */
private const val EVER_AFTER = Int.MAX_VALUE

/**
 * At [point] from the evening of day [from] to the evening of day [until], or walking with the members of the Fellowship
 * on [with]. [note] holds from the morning of [from] until the next sighting.
 */
internal class Sighting private constructor(
    val from: Int, private val point: MapPoint?, val with: Route?, val note: String, val until: Int,
) {
    constructor(from: Int, at: MapPoint, note: String, until: Int = from) : this(from, at, null, note, until)
    constructor(from: Int, with: Route, note: String, until: Int = from) : this(from, null, with, note, until)

    fun at(daysDone: Double): MapPoint = point ?: checkNotNull(with).run { pointAt(kmAt(daysDone)) }
}

/** Dated [sightings] of one character or group. Between two sightings they are drawn moving steadily, in daylight. */
internal class Track(val name: String, val side: Side, val sightings: List<Sighting>) {
    constructor(name: String, side: Side, vararg sightings: Sighting) : this(name, side, sightings.toList())

    /** Null before the day of the first sighting and after that of the last. */
    fun on(time: StoryTime): Character? {
        if (time.day < sightings.first().from || time.day > sightings.last().until) return null
        return Character(name, side, pointAt(time.daysDone), sightings.last { it.from <= time.day }.note)
    }

    private fun pointAt(daysDone: Double): MapPoint {
        val here = sightings.lastOrNull { it.from <= daysDone } ?: return sightings.first().let { it.at(it.from.toDouble()) }
        val next = sightings.getOrNull(sightings.indexOf(here) + 1)
        if (next == null || daysDone <= here.until) return here.at(daysDone)
        val left = here.at(here.until.toDouble())
        // Setting out with the Fellowship from where they all are, so along the same road.
        if (next.with != null && next.at(here.until.toDouble()) == left) return next.at(daysDone)
        val part = ((daysDone - here.until) / (next.from - here.until)).toFloat()
        val bound = next.at(next.from.toDouble())
        return MapPoint(left.x + (bound.x - left.x) * part, left.y + (bound.y - left.y) * part)
    }
}

/**
 * Where everyone who has no route of their own is on each day after Frodo left Bag End. The Black Riders are in
 * [BlackRiders]. Members of the Fellowship are here only for the days before their routes begin.
 *
 * Dates follow https://tolkiengateway.net/wiki/Third_Age_3018 and https://tolkiengateway.net/wiki/Third_Age_3019.
 * Where the book leaves a gap, the note says that the place is a guess.
 */
object Characters {
    private val warWon = mar(26)

    internal val gandalf = Track(
        "Gandalf", Side.GANDALF,
        Sighting(sep(23), Places.edoras, "Has tamed Shadowfax, and rides out of Rohan for the Shire."),
        Sighting(sep(24), Places.fordsOfIsen, "Crosses the Isen and races north."),
        Sighting(sep(27), Places.tharbad, "Crosses the Greyflood."),
        Sighting(sep(28), Places.sarnFord, "Reaches Sarn Ford, days behind the Black Riders."),
        Sighting(sep(29), Places.bagEnd, "Calls on the Gaffer in Hobbiton. Frodo has already gone."),
        Sighting(sep(30), Places.bree, "Finds Crickhollow broken into, and gets to Bree a day too late."),
        Sighting(oct(1), Places.bree, "Leaves Bree, hoping to catch Frodo and Strider on the road."),
        Sighting(oct(3), Places.weathertop, "Fights the Black Riders by night on Weathertop."),
        Sighting(oct(4), Places.weathertop, "Escapes north, drawing four Riders after him."),
        Sighting(oct(12), Places.northernHills, "Comes down from the northern hills to Rivendell. His place is a guess."),
        Sighting(oct(18), Places.rivendell, "Reaches Rivendell, two days ahead of Frodo."),
        Sighting(oct(20), Places.rivendell, "Adds white horses to the flood that sweeps the Riders away."),
        Sighting(oct(21), Places.rivendell, "Waits at Frodo's bedside.", until = oct(24)),
        Sighting(oct(25), Places.rivendell, "Tells the Council about Saruman, and stays to plan the quest.", until = dec(24)),
        Sighting(dec(25), Routes.aragorn, "Leads the Fellowship south from Rivendell.", until = jan(12)),
        Sighting(jan(13), Routes.aragorn, "Opens the doors of Moria, and leads the way in."),
        Sighting(jan(15), Places.khazadDum, "Breaks the Bridge of Khazad-dûm, and falls with the Balrog."),
        Sighting(jan(16), Places.khazadDum, "Fights the Balrog far below Moria, then up the Endless Stair."),
        Sighting(jan(23), Places.zirakzigil, "Fights the Balrog on the mountain top.", until = jan(24)),
        Sighting(jan(25), Places.zirakzigil, "Throws down the Balrog, and dies."),
        Sighting(jan(26), Places.zirakzigil, "Lies dead on the mountain top.", until = feb(13)),
        Sighting(feb(14), Places.zirakzigil, "Returns to life, and lies in a trance.", until = feb(16)),
        Sighting(feb(17), Places.lothlorien, "Is carried to Lothlórien by the eagle Gwaihir, and clothed in white."),
        Sighting(feb(18), Places.lothlorien, "Heals in Lothlórien, then goes south to Fangorn. His place is a guess."),
        Sighting(mar(1), Places.fangornEdge, "Meets Aragorn, Legolas and Gimli in Fangorn."),
        Sighting(mar(2), Places.edoras, "Frees Théoden from Saruman's hold."),
        Sighting(mar(3), Places.fordsOfIsen, "Rides to gather the scattered men of the Westfold."),
        Sighting(mar(4), Places.helmsDeep, "Brings help to Helm's Deep at dawn, then sets out for Isengard."),
        Sighting(mar(5), Routes.pippin, "Breaks Saruman's staff. That night he rides off with Pippin."),
        Sighting(mar(6), Routes.pippin, "Rides for Minas Tirith on Shadowfax, with Pippin.", until = mar(8)),
        Sighting(mar(9), Places.minasTirith, "Reaches Minas Tirith and speaks with Denethor."),
        Sighting(mar(10), Places.minasTirith, "Rides out to rescue Faramir from the Nazgûl."),
        Sighting(mar(11), Places.minasTirith, "Readies Minas Tirith for the siege, and holds its walls.", until = mar(14)),
        Sighting(mar(15), Places.minasTirith, "Faces the Witch-king at the gate, and saves Faramir from the fire."),
        Sighting(mar(16), Places.minasTirith, "Tells the captains to march on Mordor.", until = mar(17)),
        Sighting(mar(18), Routes.aragorn, "Marches to the Black Gate with the Host of the West.", until = mar(24)),
        Sighting(mar(25), Places.blackGate, "Flies to Mount Doom on Gwaihir to find Frodo and Sam."),
        Sighting(warWon, Places.blackGate, "The war is won.", until = EVER_AFTER),
    )

    private val companions = listOf(
        Track(
            "Aragorn", Side.FRIEND,
            Sighting(sep(23), Places.bree, "Watches the roads near Bree for Frodo.", until = sep(28)),
            Sighting(sep(29), Places.bree, "Climbs the gate at Bree, and has a word with Frodo at the inn."),
        ),
        Track(
            "Boromir", Side.FRIEND,
            Sighting(
                sep(23), Places.tharbad,
                "Is looking for Rivendell. He lost his horse at Tharbad and goes on foot. His place is a guess.",
            ),
            Sighting(oct(24), Places.rivendell, "Rides into Rivendell at night."),
            Sighting(oct(25), Places.rivendell, "Tells the Council his dream, and waits in Rivendell.", until = dec(24)),
        ),
        Track(
            "Legolas", Side.FRIEND,
            Sighting(
                sep(23), Places.elvenkingsHalls,
                "Is bringing Elrond the news that Gollum has escaped. His place is a guess.",
            ),
            Sighting(oct(24), Places.rivendell, "Is in Rivendell, waiting for the quest to start.", until = dec(24)),
        ),
        Track(
            "Gimli", Side.FRIEND,
            Sighting(
                sep(23), Places.dale, "Travels from Erebor to Rivendell with his father Glóin. His place is a guess.",
            ),
            Sighting(oct(24), Places.rivendell, "Is in Rivendell, waiting for the quest to start.", until = dec(24)),
        ),
    )

    private val friends = listOf(
        Track(
            "Fatty Bolger", Side.FRIEND,
            Sighting(sep(23), Places.bucklebury, "Drives to Crickhollow with Merry."),
            Sighting(sep(24), Places.bucklebury, "Stays at Crickhollow, so that Frodo seems to be at home.", until = sep(29)),
            Sighting(sep(30), Places.bucklebury, "Runs from the Black Riders, and raises the alarm in Buckland."),
        ),
        Track(
            "Tom Bombadil", Side.FRIEND,
            Sighting(sep(23), Places.tomBombadil, "Is at home with Goldberry.", until = sep(25)),
            Sighting(sep(26), Places.tomBombadil, "Sings the hobbits free of Old Man Willow, and takes them in.", until = sep(27)),
            Sighting(sep(28), Places.barrowDowns, "Saves the hobbits from the Barrow-wight."),
            Sighting(sep(29), Places.tomBombadil, "Is at home with Goldberry.", until = EVER_AFTER),
        ),
        Track(
            "Barliman Butterbur", Side.FRIEND,
            Sighting(sep(23), Places.bree, "Keeps the Prancing Pony, and a letter he forgot to send.", until = sep(28)),
            Sighting(sep(29), Places.bree, "Remembers Gandalf's letter at last, and gives it to Frodo."),
            Sighting(sep(30), Places.bree, "Keeps the Prancing Pony.", until = EVER_AFTER),
        ),
        Track(
            "Glorfindel", Side.FRIEND,
            Sighting(sep(23), Places.rivendell, "Is in Rivendell.", until = oct(8)),
            Sighting(oct(9), Places.rivendell, "Rides out from Rivendell to look for Frodo."),
            Sighting(oct(11), Places.lastBridge, "Drives three Riders from the Last Bridge, and leaves a green jewel."),
            Sighting(oct(12), Places.lastBridge, "Searches for Frodo's trail."),
            Sighting(oct(18), spot(42.9, 24.4), "Finds Frodo on the Road at dusk."),
            Sighting(oct(20), Places.fordOfBruinen, "Sends Frodo over the Ford on his horse."),
            Sighting(oct(21), Places.rivendell, "Is in Rivendell.", until = EVER_AFTER),
        ),
        Track(
            "Elrond, Arwen and Bilbo", Side.FRIEND,
            Sighting(sep(23), Places.rivendell, "Are in Rivendell.", until = oct(19)),
            Sighting(oct(20), Places.rivendell, "Elrond raises the river against the Riders, then heals Frodo.", until = oct(24)),
            Sighting(oct(25), Places.rivendell, "Elrond holds his Council. Bilbo offers to take the Ring."),
            Sighting(oct(26), Places.rivendell, "Elrond sends scouts out in every direction.", until = dec(17)),
            Sighting(dec(18), Places.rivendell, "Elrond names the nine who will go.", until = dec(24)),
            Sighting(dec(25), Places.rivendell, "Are in Rivendell, waiting for news.", until = mar(25)),
            Sighting(warWon, Places.rivendell, "The war is won.", until = EVER_AFTER),
        ),
        Track(
            "Galadriel and Celeborn", Side.FRIEND,
            Sighting(sep(23), Places.lothlorien, "Rule in Lothlórien.", until = jan(16)),
            Sighting(jan(17), Places.lothlorien, "Welcome the Fellowship to Caras Galadhon.", until = feb(15)),
            Sighting(feb(16), Places.lothlorien, "Say goodbye to the Fellowship, with gifts."),
            Sighting(feb(17), Places.lothlorien, "Guard the borders of Lothlórien.", until = mar(10)),
            Sighting(mar(11), Places.lothlorien, "Hold off three attacks from Dol Guldur.", until = mar(25)),
            Sighting(warWon, Places.lothlorien, "The war is won.", until = EVER_AFTER),
        ),
        Track(
            "Thranduil", Side.FRIEND,
            Sighting(sep(23), Places.elvenkingsHalls, "Rules the Elves of Mirkwood.", until = mar(14)),
            Sighting(mar(15), Places.elvenkingsHalls, "Fights off the army of Dol Guldur.", until = mar(25)),
            Sighting(warWon, Places.elvenkingsHalls, "The war is won.", until = EVER_AFTER),
        ),
        Track(
            "King Dáin and King Brand", Side.FRIEND,
            Sighting(sep(23), Places.dale, "Put off Sauron's messenger, who wants news of Bilbo.", until = mar(13)),
            Sighting(mar(14), Places.dale, "Fight the Easterlings at Dale.", until = mar(16)),
            Sighting(mar(17), Places.dale, "Fall side by side before the gate of Erebor."),
        ),
        Track(
            "Théoden", Side.FRIEND,
            Sighting(sep(23), Places.edoras, "Sits in his hall, under Wormtongue's spell.", until = mar(1)),
            Sighting(mar(2), Places.edoras, "Is freed by Gandalf, and rides to war."),
            Sighting(mar(3), Places.helmsDeep, "Holds Helm's Deep against Saruman's army."),
            Sighting(mar(4), Places.helmsDeep, "Charges out at dawn and wins, then rides for Isengard."),
            Sighting(mar(5), Places.isengard, "Refuses Saruman's offer of peace."),
            Sighting(mar(6), Places.helmsDeep, "Sets out through the hills for Harrowdale."),
            Sighting(mar(9), Places.dunharrow, "Is handed the Red Arrow: Gondor asks for help."),
            Sighting(mar(10), Places.edoras, "Leads the Rohirrim to Gondor."),
            Sighting(mar(13), Places.druadan, "Camps by Drúadan Forest, and is shown a hidden road."),
            Sighting(mar(15), Places.pelennor, "Charges at cockcrow, and falls on the Pelennor."),
        ),
        Track(
            "Éomer", Side.FRIEND,
            Sighting(sep(23), Places.eastfold, "Guards the east of Rohan. His place is a guess.", until = feb(26)),
            Sighting(feb(27), Places.eastfold, "Defies his king, and rides after the Orcs."),
            Sighting(feb(28), Places.fangornEdge, "Surrounds the Orcs beside Fangorn."),
            Sighting(feb(29), Places.fangornEdge, "Destroys the Orcs who took Merry and Pippin."),
            Sighting(feb(30), spot(48.5, 53.0), "Meets Aragorn on the plains, and lends him horses."),
            Sighting(mar(1), Places.edoras, "Is locked up in Edoras for disobeying. The date is a guess."),
            Sighting(mar(2), Places.edoras, "Is set free, and rides to war beside Théoden."),
            Sighting(mar(3), Places.helmsDeep, "Fights beside Aragorn at Helm's Deep."),
            Sighting(mar(4), Places.helmsDeep, "Rides with Théoden to Isengard."),
            Sighting(mar(5), Places.isengard, "Hears Saruman out, and isn't fooled."),
            Sighting(mar(6), Places.helmsDeep, "Rides with Théoden to Harrowdale."),
            Sighting(mar(9), Places.dunharrow, "Is at the muster of Rohan."),
            Sighting(mar(10), Places.edoras, "Rides for Gondor with the Rohirrim."),
            Sighting(mar(13), Places.druadan, "Camps by Drúadan Forest."),
            Sighting(mar(15), Places.pelennor, "Becomes King of Rohan on the battlefield."),
            Sighting(mar(16), Places.minasTirith, "Agrees to march on Mordor.", until = mar(17)),
            Sighting(mar(18), Routes.aragorn, "Marches to the Black Gate with the Host of the West.", until = mar(25)),
            Sighting(warWon, Places.blackGate, "The war is won.", until = EVER_AFTER),
        ),
        Track(
            "Éowyn", Side.FRIEND,
            Sighting(sep(23), Places.edoras, "Cares for Théoden in Edoras, watched by Wormtongue.", until = mar(1)),
            Sighting(mar(2), Places.edoras, "Is left to lead the people of Edoras to safety."),
            Sighting(mar(4), Places.dunharrow, "Leads the people sheltering at Dunharrow.", until = mar(7)),
            Sighting(mar(8), Places.dunharrow, "Watches Aragorn leave for the Paths of the Dead.", until = mar(9)),
            Sighting(mar(10), Places.edoras, "Rides to war as Dernhelm, with Merry on her saddle."),
            Sighting(mar(13), Places.druadan, "Camps by Drúadan Forest, still disguised."),
            Sighting(mar(15), Places.pelennor, "Kills the Witch-king, and is badly hurt."),
            Sighting(mar(16), Places.minasTirith, "Recovers in the Houses of Healing, where she meets Faramir.", until = mar(25)),
            Sighting(warWon, Places.minasTirith, "The war is won.", until = EVER_AFTER),
        ),
        Track(
            "Faramir", Side.FRIEND,
            Sighting(sep(23), Places.minasTirith, "Defends Gondor's border along the Anduin.", until = feb(28)),
            Sighting(feb(29), Places.osgiliath, "Sees the boat that carries Boromir's body down the river."),
            Sighting(mar(1), Places.minasTirith, "Leaves Minas Tirith for Ithilien."),
            Sighting(mar(7), Places.hennethAnnun, "Finds Frodo and Sam, and takes them to Henneth Annûn."),
            Sighting(mar(8), Places.hennethAnnun, "Lets Frodo go, with the Ring."),
            Sighting(mar(9), Places.hennethAnnun, "Sets out for Minas Tirith."),
            Sighting(mar(10), Places.pelennor, "Is chased to the gates by Nazgûl, and saved by Gandalf."),
            Sighting(mar(11), Places.osgiliath, "Is sent to hold Osgiliath."),
            Sighting(mar(12), Places.pelennor, "Falls back to the Causeway Forts."),
            Sighting(mar(13), Places.minasTirith, "Is carried home wounded.", until = mar(14)),
            Sighting(mar(15), Places.minasTirith, "Is saved from his father's pyre, and healed by Aragorn."),
            Sighting(mar(16), Places.minasTirith, "Recovers in the Houses of Healing, where he meets Éowyn.", until = mar(25)),
            Sighting(warWon, Places.minasTirith, "The war is won.", until = EVER_AFTER),
        ),
        Track(
            "Denethor", Side.FRIEND,
            Sighting(sep(23), Places.minasTirith, "Rules Gondor from Minas Tirith.", until = mar(8)),
            Sighting(mar(9), Places.minasTirith, "Questions Pippin about Boromir, and takes him into service.", until = mar(10)),
            Sighting(mar(11), Places.minasTirith, "Sends Faramir to hold Osgiliath.", until = mar(12)),
            Sighting(mar(13), Places.minasTirith, "Sits by his wounded son, and gives up hope.", until = mar(14)),
            Sighting(mar(15), Places.minasTirith, "Burns himself on a pyre."),
        ),
        Track(
            "Prince Imrahil", Side.FRIEND,
            Sighting(sep(23), Places.dolAmroth, "Rules in Dol Amroth, on the coast.", until = mar(4)),
            Sighting(mar(9), Places.minasTirith, "Brings his knights to Minas Tirith."),
            Sighting(mar(10), Places.minasTirith, "Defends Minas Tirith.", until = mar(14)),
            Sighting(mar(15), Places.pelennor, "Rides out to the battle, and sees that Éowyn is alive."),
            Sighting(mar(16), Places.minasTirith, "Agrees to march on Mordor.", until = mar(17)),
            Sighting(mar(18), Routes.aragorn, "Marches to the Black Gate with the Host of the West.", until = mar(25)),
            Sighting(warWon, Places.blackGate, "The war is won.", until = EVER_AFTER),
        ),
        Track(
            "Treebeard", Side.FRIEND,
            Sighting(sep(23), Places.fangorn, "Tends his trees in Fangorn.", until = feb(28)),
            Sighting(feb(29), Places.fangorn, "Finds Merry and Pippin in his forest."),
            Sighting(feb(30), Places.fangorn, "Calls the Ents together to decide.", until = mar(1)),
            Sighting(mar(2), Places.isengard, "Marches on Isengard with the Ents."),
            Sighting(mar(3), Places.isengard, "Floods Isengard."),
            Sighting(mar(4), Places.isengard, "Keeps Saruman shut in his tower.", until = mar(25)),
            Sighting(warWon, Places.isengard, "The war is won.", until = EVER_AFTER),
        ),
    )

    private val foes = listOf(
        Track(
            "Gollum", Side.FOE,
            Sighting(sep(23), Places.moria, "Is probably hiding in Moria, unable to get out.", until = jan(12)),
            Sighting(jan(13), Routes.frodoAndSam, "Picks up Frodo's trail in Moria.", until = jan(16)),
            Sighting(jan(17), Routes.frodoAndSam, "Lurks around Lothlórien, waiting for Frodo.", until = feb(15)),
            Sighting(feb(16), Routes.frodoAndSam, "Follows the boats down the Anduin on a log.", until = feb(25)),
            Sighting(feb(26), Routes.frodoAndSam, "Follows Frodo and Sam into the Emyn Muil.", until = feb(28)),
            Sighting(feb(29), Routes.frodoAndSam, "Is caught by Frodo and Sam, and swears to guide them."),
            Sighting(feb(30), Routes.frodoAndSam, "Guides Frodo and Sam.", until = mar(10)),
            Sighting(mar(11), Places.cirithUngol, "Slips off to see Shelob."),
            Sighting(mar(12), Places.cirithUngol, "Leads Frodo into Shelob's lair, and leaves him there.", until = mar(14)),
            Sighting(mar(15), Routes.frodoAndSam, "Creeps after Frodo and Sam through Mordor.", until = mar(24)),
            Sighting(mar(25), Places.mountDoom, "Takes the Ring, and falls into the fire with it."),
        ),
        Track(
            "Saruman", Side.FOE,
            Sighting(sep(23), Places.isengard, "Builds an army, and lies to both sides about the Ring.", until = feb(24)),
            Sighting(feb(25), Places.isengard, "Sends his army against Rohan.", until = mar(1)),
            Sighting(mar(2), Places.isengard, "Is trapped in his tower while the Ents wreck Isengard.", until = mar(4)),
            Sighting(mar(5), Places.isengard, "Refuses to yield, and Gandalf breaks his staff."),
            Sighting(mar(6), Places.isengard, "Is shut in his tower, guarded by Ents.", until = EVER_AFTER),
        ),
        Track(
            "Wormtongue", Side.FOE,
            Sighting(sep(23), Places.edoras, "Whispers bad advice to Théoden in Edoras.", until = mar(1)),
            Sighting(mar(2), Places.edoras, "Is thrown out of Edoras, and flees to Saruman."),
            Sighting(mar(5), Places.isengard, "Throws the seeing-stone out of Saruman's window."),
            Sighting(mar(6), Places.isengard, "Is shut in the tower with Saruman.", until = EVER_AFTER),
        ),
        Track(
            "Shelob", Side.FOE,
            Sighting(sep(23), Places.cirithUngol, "Waits in her tunnel for something to eat.", until = mar(11)),
            Sighting(mar(12), Places.cirithUngol, "Hunts Frodo and Sam in the dark."),
            Sighting(mar(13), Places.cirithUngol, "Stings Frodo. Sam wounds her, and she crawls away."),
        ),
        Track(
            "Sauron", Side.FOE,
            Sighting(sep(23), Places.baradDur, "Searches for the Ring from Barad-dûr.", until = mar(5)),
            Sighting(mar(6), Places.baradDur, "Sees Aragorn in the seeing-stone, and hurries his attack.", until = mar(15)),
            Sighting(mar(16), Places.baradDur, "Watches the captains of the West, and not his own land.", until = mar(24)),
            Sighting(mar(25), Places.baradDur, "Falls when the Ring is destroyed."),
        ),
    )

    internal val tracks = listOf(gandalf) + companions + friends + foes

    /** Everyone but the Black Riders and the members of the Fellowship on their way, on [day]. Gandalf comes first. */
    fun on(time: StoryTime): List<Character> = tracks.mapNotNull { it.on(time) }
}
