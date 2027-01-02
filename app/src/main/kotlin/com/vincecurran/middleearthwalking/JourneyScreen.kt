package com.vincecurran.middleearthwalking

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vincecurran.middleearthwalking.journey.BlackRiders
import com.vincecurran.middleearthwalking.journey.Characters
import com.vincecurran.middleearthwalking.journey.Companion
import com.vincecurran.middleearthwalking.journey.KM_PER_MILE
import com.vincecurran.middleearthwalking.journey.MapPoint
import com.vincecurran.middleearthwalking.journey.Progress
import com.vincecurran.middleearthwalking.journey.Route
import com.vincecurran.middleearthwalking.journey.Routes
import com.vincecurran.middleearthwalking.journey.Side
import com.vincecurran.middleearthwalking.journey.Stop
import com.vincecurran.middleearthwalking.journey.point
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.abs
import kotlin.math.roundToInt

enum class Tab(val title: String, @DrawableRes val icon: Int) {
    JOURNEY("Journey", R.drawable.ic_journey),
    MAP("Map", R.drawable.ic_map),
    STORY("Story", R.drawable.ic_story),
    FELLOWSHIP("Fellowship", R.drawable.ic_fellowship),
    SETTINGS("Settings", R.drawable.ic_settings),
    ABOUT("About", R.drawable.ic_about),
}

/** Today's steps and the journey's. They differ on a day when the journey began partway through. */
internal fun stepsText(settings: Settings, steps: Long, today: Long, zone: ZoneId = ZoneId.systemDefault(), day: LocalDate = LocalDate.now(zone)): String {
    val from = settings.countFrom?.atZone(zone)
    val since = when {
        from == null || (settings.headStart == null && from.toLocalDate() < day) -> "%,d in all".format(steps)
        from.toLocalDate() < day -> "%,d since ${mediumDate(from.toLocalDate())}".format(steps)
        // The journey counts everything from midnight, so there is nothing to tell apart.
        from.toInstant() == day.atStartOfDay(zone).toInstant() -> "%,d in all".format(steps)
        else -> {
            val time = from.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
            "%,d of them since ${if (settings.headStart == null) "you set out at " else ""}$time".format(steps)
        }
    }
    return "%,d steps today, $since".format(today)
}

/** [fellowship] draws the group's tab, and is null in a build without groups. [friends] go on the Journey tab and the map. */
@Composable
fun JourneyScreen(
    state: UiState,
    onAskPermission: () -> Unit,
    onRetry: () -> Unit,
    onChooseRoute: (Route) -> Unit,
    onStepsPerMile: (Int) -> Unit,
    onRestart: () -> Unit,
    onAlerts: (Boolean) -> Unit = {},
    onAllowWidget: () -> Unit = {},
    onHeight: (Height) -> Unit = {},
    onUnits: (Units) -> Unit = {},
    onSaveBackup: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onEnterProgress: (setOut: LocalDate, km: Double) -> Unit = { _, _ -> },
    friends: List<Walker> = emptyList(),
    fellowship: (@Composable (UiState.Walking) -> Unit)? = null,
) {
    var tab by rememberSaveable { mutableStateOf(Tab.JOURNEY) }
    var showDays by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        bottomBar = { if (state is UiState.Walking) TabBar(tab, showFellowship = fellowship != null) { tab = it; showDays = false } },
    ) { insets ->
        when (state) {
            UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            UiState.HealthConnectMissing -> Message(
                insets,
                "This app counts steps through Health Connect, which isn't ready on this phone. " +
                    "Install or update Health Connect from the Play Store, then try again.",
                "Try again",
                onRetry,
            )
            UiState.NeedsPermission -> Message(
                insets,
                "The road starts at your door. Allow access to your steps and every one of them counts.",
                "Allow step access",
                onAskPermission,
            )
            UiState.ReadFailed -> Message(insets, "Your steps couldn't be read just now.", "Try again", onRetry)
            is UiState.Walking -> Column(Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets)) {
                if (tab != Tab.SETTINGS && tab != Tab.ABOUT && !showDays) RoutePicker(state.settings.route, onChooseRoute)
                Box(Modifier.weight(1f)) {
                    when (tab) {
                        Tab.JOURNEY -> if (showDays) DaysScreen(state) { showDays = false } else Journey(state, friends) { showDays = true }
                        Tab.MAP -> JourneyMap(
                            state.progress,
                            state.companions,
                            friends,
                            Characters.on(state.storyTime) + BlackRiders.on(state.storyTime),
                        )
                        Tab.STORY -> StoryScreen(state.storyTime.day)
                        Tab.FELLOWSHIP -> fellowship?.invoke(state)
                        Tab.SETTINGS -> SettingsScreen(
                            state, fellowship != null, onAlerts, onAllowWidget, onStepsPerMile, onHeight, onUnits, onEnterProgress,
                            onSaveBackup, onOpenBackup, onRestart,
                        )
                        Tab.ABOUT -> AboutScreen(state.settings.units, showFellowship = fellowship != null)
                    }
                }
            }
        }
    }
}

@Composable
private fun TabBar(selected: Tab, showFellowship: Boolean, onSelect: (Tab) -> Unit) {
    NavigationBar {
        Tab.entries.filter { it != Tab.FELLOWSHIP || showFellowship }.forEach { tab ->
            NavigationBarItem(
                selected = tab == selected,
                onClick = { onSelect(tab) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                // Six names are a squeeze on a narrow phone, so long ones shrink to fit.
                label = { Text(tab.title, maxLines = 1, autoSize = TextAutoSize.StepBased(8.sp, LocalTextStyle.current.fontSize)) },
            )
        }
    }
}

@Composable
private fun Message(insets: PaddingValues, text: String, action: String, onAction: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(insets).padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Button(onAction) { Text(action) }
    }
}

@Composable
private fun Journey(state: UiState.Walking, friends: List<Walker>, onShowDays: () -> Unit) {
    val progress = state.progress
    val route = progress.route
    // The stretch being walked starts open. Opening or closing others lasts until the walker reaches the next place.
    val open = remember(route, progress.last) { mutableStateMapOf(progress.last.name to true) }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp),
    ) {
        item { ProgressCard(state, onShowDays) }
        if (!state.counting) item { NoStepsCard(inOwnerProfile(LocalContext.current)) }
        if (friends.isNotEmpty()) item { Friends(friends, state) }
        item { Fellowship(state) }
        item { GandalfAndRiders(state) }
        stretches(route).forEach { (place, stops) ->
            val isOpen = open[place.name] == true
            item(key = "${route.id}/${place.km}") {
                StopRow(place, progress, state.settings.units, stops.size, isOpen) { open[place.name] = !isOpen }
            }
            if (isOpen) items(stops, key = { "${route.id}/${it.km}" }) { StopRow(it, progress, state.settings.units) }
        }
    }
}

/** Each main place, with the smaller stops between it and the next one. */
private fun stretches(route: Route): List<Pair<Stop, List<Stop>>> {
    val main = route.stops.indices.filter { route.stops[it].main }
    return main.mapIndexed { i, from ->
        route.stops[from] to route.stops.subList(from + 1, main.getOrElse(i + 1) { from + 1 })
    }
}

@Composable
private fun RoutePicker(selected: Route, onChoose: (Route) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Routes.all.forEach { route ->
            FilterChip(route == selected, { onChoose(route) }, { Text(route.walkers) })
        }
    }
}

@Composable
private fun ProgressCard(state: UiState.Walking, onShowDays: () -> Unit) {
    val progress = state.progress
    val next = progress.nextStop
    val units = state.settings.units
    Card(
        Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (next == null) "You reached ${progress.lastStop.name}" else "${units.of(progress.kmToNextStop)} to ${next.name}",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text("${progress.lastStop.name}: ${progress.lastStop.note}")
            LinearProgressIndicator({ progress.fraction.toFloat() }, Modifier.fillMaxWidth().padding(vertical = 4.dp))
            progress.next?.takeIf { next?.main == false }?.let {
                Text("${units.of(progress.kmToNext)} to ${it.name}, the next main place")
            }
            Text("${units.outOf(progress.km, progress.route.totalKm)} walked")
            Text(stepsText(state.settings, state.steps, state.stepsToday))
            state.settings.startedAt?.let {
                val day = it.atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
                Text("Set out on $day", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onShowDays, contentPadding = PaddingValues(0.dp)) { Text("See each day") }
        }
    }
}

/** The people in the walker's own group, from the one who has walked furthest. */
@Composable
private fun Friends(friends: List<Walker>, state: UiState.Walking) {
    Column(Modifier.padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Text("Your friends", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
            Text(
                "Ahead or behind by how far each of you has walked",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        friends.sortedByDescending { it.km }.forEach {
            PersonRow(it.name, news(it), gap(it.kmAheadOf(state.progress), state.settings.units))
        }
    }
}

@Composable
private fun Fellowship(state: UiState.Walking) {
    Column(Modifier.padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "The Fellowship on day ${state.daysWalking}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
        )
        state.companions.forEach { CompanionRow(it, state.settings.units) }
    }
}

@Composable
private fun CompanionRow(companion: Companion, units: Units) =
    PersonRow(companion.route.walkers, place(companion), companion.kmAhead?.let { gap(it, units) })

@Composable
internal fun PersonRow(name: String, note: String, distance: String?) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(
                note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        distance?.let { Text(it, fontWeight = FontWeight.Medium) }
    }
}

internal fun place(companion: Companion): String {
    val there = companion.whereabouts
    if (there == null) {
        val days = companion.daysUntilTheySetOut
        return "Leaving ${companion.route.start.name} in $days ${if (days == 1) "day" else "days"}"
    }
    val to = there.to ?: return "At ${there.from.name}"
    return "Between ${there.from.name} and ${to.name}"
}

/** They have no road of their own to measure along, so this gives the straight line from the player. */
@Composable
private fun GandalfAndRiders(state: UiState.Walking) {
    val riders = BlackRiders.on(state.storyTime)
    val you = state.progress.point
    Column(Modifier.padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Text(
                "Gandalf and the Black Riders",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Rough distances from you, in a straight line on the map",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        (Characters.on(state.storyTime).filter { it.side == Side.GANDALF } + riders).forEach {
            PersonRow(it.name, it.note, away(you, it.point, state.settings.units))
        }
        if (riders.isEmpty()) PersonRow("The Black Riders", "They are gone for good.", null)
    }
}

internal fun away(you: MapPoint, them: MapPoint, units: Units): String {
    val miles = you.distanceTo(them)
    if (miles.roundToInt() < 5) return "Beside you"
    return "${(miles * KM_PER_MILE / units.km).roundToInt()} ${units.many} ${you.directionTo(them)}"
}

internal fun gap(kmAhead: Double, units: Units): String = when {
    abs(kmAhead) < 0.05 * KM_PER_MILE -> "Beside you"
    kmAhead > 0 -> "${units.short(kmAhead)} ahead"
    else -> "${units.short(-kmAhead)} behind"
}

/** A place on the trail. A main place with [stopsAfter] stops beyond it opens and closes them when tapped. */
@Composable
private fun StopRow(
    stop: Stop,
    progress: Progress,
    units: Units,
    stopsAfter: Int = 0,
    open: Boolean = false,
    onToggle: () -> Unit = {},
) {
    val reached = progress.reached(stop)
    // A closed stretch stands in for the stops hidden inside it.
    val onThisStretch = stop.main && !open && stop.km == progress.last.km && stop != progress.lastStop
    val here = stop == progress.lastStop || onThisStretch
    val colors = MaterialTheme.colorScheme
    val dot = when {
        here -> 16.dp
        stop.main -> 12.dp
        else -> 8.dp
    }
    val toggle = if (stopsAfter == 0) Modifier else {
        Modifier.clickable(onClickLabel = if (open) "Hide stops" else "Show stops", onClick = onToggle)
    }
    Row(Modifier.fillMaxWidth().then(toggle).height(IntrinsicSize.Min)) {
        Box(Modifier.width(24.dp).fillMaxHeight(), Alignment.TopCenter) {
            if (stop.km < progress.route.totalKm) {
                // The line below a place is the road out of it, so it is walked once the next place is reached.
                val walked = reached && !here
                Box(
                    Modifier.padding(top = 8.dp).width(2.dp).fillMaxHeight()
                        .background(if (walked) colors.primary else colors.outlineVariant),
                )
            }
            Box(
                Modifier.padding(top = (12.dp - dot / 2)).size(dot)
                    .background(if (reached) colors.primary else colors.outlineVariant, CircleShape),
            )
        }
        Column(Modifier.padding(start = 12.dp, bottom = if (stop.main) 20.dp else 14.dp)) {
            Text(
                stop.name,
                style = if (stop.main) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                fontWeight = if (here) FontWeight.Bold else FontWeight.Medium,
                color = if (reached) colors.onSurface else colors.onSurfaceVariant,
            )
            Text(
                units.mark(stop.km).replaceFirstChar(Char::uppercase) + when {
                    onThisStretch -> ", you are on the road from here"
                    here -> ", the last place you reached"
                    else -> ""
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (reached) Text(stop.note, style = MaterialTheme.typography.bodyMedium)
            if (stopsAfter > 0) {
                Text(
                    if (open) "Hide stops" else "Show $stopsAfter stops",
                    Modifier.padding(top = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.primary,
                )
            }
        }
    }
}
