package com.vincecurran.middleearthwalking.journey

// Days after 23 September 3018, when Frodo left Bag End. The Tale of Years uses the Shire
// calendar, where every month has 30 days and two Yule days fall between December and January.
private const val YULE_DAYS = 2

internal fun sep(day: Int) = day - 23
internal fun oct(day: Int) = sep(30) + day
internal fun nov(day: Int) = oct(30) + day
internal fun dec(day: Int) = nov(30) + day
internal fun jan(day: Int) = dec(30) + YULE_DAYS + day
internal fun feb(day: Int) = jan(30) + day
internal fun mar(day: Int) = feb(30) + day

/** The date in the story on [day], such as "23 October". Meant for days of the quest, up to 25 March. */
fun storyDate(day: Int): String {
    val yule = dec(30) + 1
    if (day in yule until yule + YULE_DAYS) return "Yule"
    val months = listOf(
        "September" to sep(0), "October" to oct(0), "November" to nov(0), "December" to dec(0),
        "January" to jan(0), "February" to feb(0), "March" to mar(0),
    )
    val (month, zeroth) = months.last { day > it.second }
    return "${day - zeroth} $month"
}

/** The day of the story after [daysWalking] days on [route], counting from the day Frodo left Bag End. */
fun storyDay(route: Route, daysWalking: Int): Int = route.start.leaves + daysWalking.coerceAtLeast(0)
