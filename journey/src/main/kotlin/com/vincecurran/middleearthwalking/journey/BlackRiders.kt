package com.vincecurran.middleearthwalking.journey

/**
 * Where the Black Riders are on each day after Frodo left Bag End.
 *
 * Dated sightings follow https://tolkiengateway.net/wiki/Third_Age_3018, https://tolkiengateway.net/wiki/Third_Age_3019
 * and https://tolkiengateway.net/wiki/Nazg%C3%BBl. Between sightings they are drawn moving steadily from one to the
 * next. The book leaves gaps, above all from the Ford of Bruinen until they are seen again on wings, and the notes
 * for those days say that the place is a guess.
 */
object BlackRiders {
    private val greenway = spot(31.95, 29.0)

    private val shireBand = Track(
        "Four Black Riders", Side.RIDER,
        listOf(
            Sighting(sep(23), Places.bagEnd, "Four have entered the Shire. Khamûl asks for Baggins in Hobbiton."),
            Sighting(sep(24), Places.woodyEnd, "One sniffs along the road near Woody End, and Elves drive it off."),
            Sighting(
                sep(25), Places.bucklebury, "They watch the ferry and the roads around Bucklebury. Two try Bree.",
                until = sep(29),
            ),
            Sighting(sep(30), Places.bucklebury, "They break into Crickhollow, find it empty and ride for Weathertop."),
            Sighting(oct(3), Places.weathertop, "They fight Gandalf by night on Weathertop."),
            Sighting(oct(4), Places.weathertop, "Four chase Gandalf north, away from Frodo."),
            Sighting(oct(12), Places.northernHills, "They have lost Gandalf in the hills, and turn back to the hunt."),
            Sighting(oct(20), Places.fordOfBruinen, "All nine reach the Ford, and the flood takes their horses."),
        ),
    )

    private val roadBand = Track(
        "Five Black Riders", Side.RIDER,
        listOf(
            Sighting(sep(23), Places.sarnFord, "The Witch-king's five scatter the Rangers at Sarn Ford."),
            Sighting(sep(25), greenway, "They guard the Greenway below Bree.", until = sep(29)),
            Sighting(sep(30), Places.bree, "The inn at Bree is raided. They ride out along the East Road."),
            Sighting(oct(3), Places.weathertop, "They fight Gandalf by night on Weathertop."),
            Sighting(oct(4), Places.weathertop, "They keep watch on Weathertop.", until = oct(5)),
            Sighting(oct(6), Places.weathertop, "The Witch-king stabs Frodo in the camp below Weathertop."),
            Sighting(oct(11), Places.lastBridge, "Three hold the Last Bridge until Glorfindel drives them off."),
            Sighting(oct(12), Places.lastBridge, "They search the Road and the woods for Frodo."),
            Sighting(oct(20), Places.fordOfBruinen, "All nine reach the Ford, and the flood takes their horses."),
        ),
    )

    private val afterTheFord = Track(
        "Black Riders, on foot", Side.RIDER,
        listOf(
            Sighting(oct(21), Places.fordOfBruinen, "Without horses, they make their way back to Mordor. Their place is a guess."),
            Sighting(nov(20), spot(40.6, 52.9), "Still on the long road to Mordor. Their place is a guess."),
            Sighting(dec(24), Places.minasMorgul, "Back in Mordor. The date is a guess."),
        ),
    )

    private val witchKing = Track(
        "The Witch-king", Side.RIDER,
        listOf(
            Sighting(
                dec(25), Places.minasMorgul, "The Witch-king is in Minas Morgul, as far as anyone knows.",
                until = mar(9),
            ),
            Sighting(mar(10), Places.minasMorgul, "The Witch-king leads the army out of Minas Morgul."),
            Sighting(mar(12), Places.osgiliath, "The Witch-king forces the river at Osgiliath."),
            Sighting(mar(13), Places.pelennor, "The Witch-king's army overruns the Pelennor.", until = mar(14)),
            Sighting(mar(15), Places.pelennor, "Éowyn and Merry kill the Witch-king before the gates of Minas Tirith."),
        ),
    )

    private val winged = Track(
        "Winged Nazgûl", Side.RIDER,
        listOf(
            Sighting(
                dec(25), Places.minasMorgul, "The others are in Mordor, and are given winged beasts to ride.",
                until = feb(20),
            ),
            Sighting(feb(23), Places.sarnGebir, "Legolas shoots one out of the sky above Sarn Gebir."),
            Sighting(mar(2), Places.deadMarshes, "One passes over the Dead Marshes, and Gollum won't move."),
            Sighting(mar(4), Places.blackGate, "They fly over the waste before the Black Gate."),
            Sighting(mar(5), spot(42.1, 53.4), "One flies over the camp near Isengard. The others are not far."),
            Sighting(mar(6), Places.edoras, "One passes over Edoras while Pippin sleeps."),
            Sighting(
                mar(10), Places.pelennor, "They hunt Faramir's men outside Minas Tirith, then circle over the siege.",
                until = mar(17),
            ),
            Sighting(mar(21), Places.hennethAnnun, "They shadow the Host of the West through Ithilien, high up."),
            Sighting(mar(24), Places.blackGate, "Eight wait above the Black Gate."),
            Sighting(mar(25), Places.mountDoom, "They race for Mount Doom, too late, and burn with it."),
        ),
    )

    private val bands = listOf(shireBand, roadBand, afterTheFord, witchKing, winged)

    /** Everyone still abroad at [time]. Empty once the quest is over. */
    fun on(time: StoryTime): List<Character> = bands.mapNotNull { it.on(time) }
}
