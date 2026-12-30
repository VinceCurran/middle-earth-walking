package com.vincecurran.middleearthwalking.journey

enum class Region(val title: String) {
    ERIADOR("The Shire to Rivendell"),
    MOUNTAINS("Misty Mountains and Lothlórien"),
    ROHAN("Rohan and Isengard"),
    GONDOR("Gondor"),
    MORDOR("Mordor and its borders"),
    NORTH("Mirkwood and Dale"),
}

/** [day] counts from the day Frodo left Bag End. */
data class StoryEvent(val day: Int, val region: Region, val text: String)

/** The story around one [day]. Each list runs in date order. */
data class StoryMoment(
    val day: Int,
    val passed: List<StoryEvent>,
    val today: List<StoryEvent>,
    val comingUp: List<StoryEvent>,
    /** The latest thing to have happened in each region, up to and including today. */
    val latest: Map<Region, StoryEvent>,
)

/**
 * What happens where, told in our own words. Dates follow the Tale of Years, as listed at
 * https://tolkiengateway.net/wiki/Third_Age_3018, https://tolkiengateway.net/wiki/Third_Age_3019
 * and https://valarguild.org/tolkien/encyc/events/timeline/Great_Years.htm.
 */
object Story {
    val events: List<StoryEvent> = buildList {
        fun on(day: Int, region: Region, text: String) = add(StoryEvent(day, region, text))

        on(sep(23), Region.ERIADOR, "Frodo leaves Bag End as Black Riders enter the Shire.")
        on(sep(23), Region.ROHAN, "Gandalf tames Shadowfax and rides north for the Shire.")
        on(sep(24), Region.ERIADOR, "Elves scare off a Rider near Woody End and shelter the hobbits.")
        on(sep(25), Region.ERIADOR, "The hobbits cross the Brandywine by ferry, just ahead of a Rider.")
        on(sep(26), Region.ERIADOR, "Old Man Willow traps the hobbits. Tom Bombadil sets them free.")
        on(sep(28), Region.ERIADOR, "A Barrow-wight catches the hobbits, and Bombadil saves them again.")
        on(sep(29), Region.ERIADOR, "Frodo reaches Bree and meets Strider.")
        on(sep(30), Region.ERIADOR, "The inn at Bree is raided. Strider leads the hobbits into the wild.")
        on(oct(3), Region.ERIADOR, "Gandalf fights the Riders by night on Weathertop.")
        on(oct(6), Region.ERIADOR, "The Witch-king wounds Frodo below Weathertop.")
        on(oct(11), Region.ERIADOR, "Glorfindel drives the Riders from the Last Bridge.")
        on(oct(18), Region.ERIADOR, "Glorfindel finds Frodo at dusk. Gandalf reaches Rivendell.")
        on(oct(20), Region.ERIADOR, "Frodo escapes over the Ford, and a flood sweeps the Riders away.")
        on(oct(24), Region.ERIADOR, "Frodo wakes, healed. Boromir rides into Rivendell that night.")
        on(oct(25), Region.ERIADOR, "The Council of Elrond meets, and Frodo offers to take the Ring.")
        on(dec(18), Region.ERIADOR, "Elrond names the nine who will go.")
        on(dec(25), Region.ERIADOR, "The Fellowship leaves Rivendell at dusk.")
        on(jan(8), Region.MOUNTAINS, "The Fellowship reaches Hollin.")
        on(jan(11), Region.MOUNTAINS, "Snow on Caradhras stops the Fellowship at the pass.")
        on(jan(13), Region.MOUNTAINS, "The Fellowship enters Moria, and Gollum starts to follow.")
        on(jan(15), Region.MOUNTAINS, "Gandalf falls at the Bridge of Khazad-dûm.")
        on(jan(17), Region.MOUNTAINS, "The Fellowship comes to Caras Galadhon in Lothlórien.")
        on(jan(25), Region.MOUNTAINS, "Gandalf throws down the Balrog from the peak, and dies.")
        on(feb(14), Region.MOUNTAINS, "Gandalf returns to life on the mountain top.")
        on(feb(16), Region.MOUNTAINS, "The Fellowship leaves Lothlórien by boat.")
        on(feb(17), Region.MOUNTAINS, "The eagle Gwaihir carries Gandalf to Lothlórien.")
        on(feb(25), Region.ROHAN, "Saruman's army wins at the Fords of Isen, and Théoden's son is killed.")
        on(feb(25), Region.GONDOR, "The Fellowship passes the Argonath and camps below Amon Hen.")
        on(feb(26), Region.GONDOR, "The Fellowship breaks. Boromir dies, and Orcs carry off Merry and Pippin.")
        on(feb(26), Region.MORDOR, "Frodo and Sam set off alone into the Emyn Muil.")
        on(feb(27), Region.ROHAN, "Éomer defies his king and rides after the Orcs.")
        on(feb(29), Region.ROHAN, "The Riders destroy the Orcs. Merry and Pippin escape and meet Treebeard.")
        on(feb(29), Region.MORDOR, "Frodo and Sam climb down from the hills and catch Gollum.")
        on(feb(30), Region.ROHAN, "The Ents gather to decide. Aragorn meets Éomer on the plains.")
        on(mar(1), Region.ROHAN, "Aragorn finds Gandalf alive, and they make for Edoras.")
        on(mar(1), Region.MORDOR, "Gollum leads Frodo and Sam into the Dead Marshes.")
        on(mar(2), Region.ROHAN, "Gandalf frees Théoden from Saruman's hold. The Ents march on Isengard.")
        on(mar(3), Region.ROHAN, "Battle is joined at Helm's Deep, while the Ents wreck Isengard.")
        on(mar(4), Region.ROHAN, "Théoden and Gandalf ride from Helm's Deep to Isengard.")
        on(mar(4), Region.MORDOR, "Frodo reaches the waste before the Black Gate.")
        on(mar(5), Region.ROHAN, "Saruman refuses to yield. Pippin looks into the seeing-stone.")
        on(mar(5), Region.MORDOR, "Frodo finds the Black Gate shut and turns south.")
        on(mar(6), Region.ROHAN, "Aragorn shows himself to Sauron in the seeing-stone.")
        on(mar(7), Region.GONDOR, "The beacons of Gondor are lit. Faramir finds Frodo in Ithilien.")
        on(mar(8), Region.GONDOR, "Aragorn takes the Paths of the Dead and summons the dead at Erech.")
        on(mar(9), Region.GONDOR, "Gandalf and Pippin reach Minas Tirith.")
        on(mar(9), Region.ROHAN, "The Red Arrow comes to Théoden: Gondor asks for help.")
        on(mar(9), Region.MORDOR, "Darkness starts to spread out of Mordor.")
        on(mar(10), Region.ROHAN, "The Rohirrim muster and ride for Gondor.")
        on(mar(10), Region.GONDOR, "Gandalf rescues Faramir outside the gates of Minas Tirith.")
        on(mar(10), Region.MORDOR, "Frodo sees the army of Minas Morgul march to war.")
        on(mar(11), Region.MOUNTAINS, "Lothlórien is attacked for the first time.")
        on(mar(11), Region.GONDOR, "Denethor sends Faramir to hold Osgiliath.")
        on(mar(11), Region.ROHAN, "Enemies pour into eastern Rohan from the north.")
        on(mar(12), Region.ROHAN, "The Ents drive the invaders out of Rohan.")
        on(mar(12), Region.MORDOR, "Gollum leads Frodo into Shelob's lair.")
        on(mar(13), Region.GONDOR, "Faramir is wounded. Aragorn captures the enemy fleet at Pelargir.")
        on(mar(13), Region.MORDOR, "Orcs take Frodo to the Tower of Cirith Ungol.")
        on(mar(14), Region.GONDOR, "Minas Tirith is besieged. The Wild Men guide the Rohirrim closer.")
        on(mar(14), Region.MORDOR, "Sam finds Frodo in the Tower.")
        on(mar(14), Region.NORTH, "Easterlings push back King Brand, and the Battle of Dale begins.")
        on(mar(15), Region.GONDOR, "The Battle of the Pelennor Fields. Théoden falls, and the city is saved.")
        on(mar(15), Region.MORDOR, "Frodo and Sam escape the Tower and head north.")
        on(mar(15), Region.MOUNTAINS, "Lothlórien is attacked again.")
        on(mar(15), Region.NORTH, "Thranduil beats back the army of Dol Guldur under the trees of Mirkwood.")
        on(mar(16), Region.GONDOR, "The captains agree to march on Mordor, to draw Sauron's eye.")
        on(mar(17), Region.NORTH, "King Brand and King Dáin fall at Dale. Their people are besieged in Erebor.")
        on(mar(18), Region.GONDOR, "The Host of the West marches from Minas Tirith.")
        on(mar(18), Region.MORDOR, "Orcs sweep Frodo and Sam into their marching column.")
        on(mar(19), Region.MORDOR, "Frodo and Sam slip away and take the road towards Barad-dûr.")
        on(mar(22), Region.MOUNTAINS, "Lothlórien is attacked for the third time.")
        on(mar(22), Region.MORDOR, "Frodo and Sam leave the road and turn towards Mount Doom.")
        on(mar(23), Region.GONDOR, "The Host leaves Ithilien, and Aragorn lets the frightened turn back.")
        on(mar(24), Region.MORDOR, "Frodo and Sam reach the foot of Mount Doom. The Host camps near the Black Gate.")
        on(mar(25), Region.MORDOR, "The Ring goes into the fire, and Sauron falls.")
    }

    /** The [passed] events before [day], everything on it and the [comingUp] events after it. */
    fun around(day: Int, passed: Int = 3, comingUp: Int = 3): StoryMoment {
        val soFar = events.filter { it.day <= day }
        return StoryMoment(
            day = day,
            passed = soFar.filter { it.day < day }.takeLast(passed),
            today = soFar.filter { it.day == day },
            comingUp = events.filter { it.day > day }.take(comingUp),
            latest = soFar.associateBy { it.region },
        )
    }
}
