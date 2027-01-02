package com.vincecurran.middleearthwalking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vincecurran.middleearthwalking.journey.Routes
import kotlin.math.roundToInt

private const val SOURCE = "https://github.com/VinceCurran/middle-earth-walking"
private const val MAP_SOURCE = "https://github.com/Jean-Tinland/middle-earth"

/** What the app is and how it works. [showFellowship] is false in a build without groups. */
@Composable
fun AboutScreen(units: Units, showFellowship: Boolean) {
    val links = LocalUriHandler.current
    val route = Routes.byId(null)
    val length = "%,d".format((route.totalKm / units.km).roundToInt())
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column {
            Text(
                "Middle-earth Walking",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Version ${BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            "Walk to Mordor, one ordinary day at a time. This app turns your daily steps into a journey across " +
                "Middle-earth, in the footsteps of the Fellowship. Frodo and Sam's road from ${route.start.name} to " +
                "${route.stops.last().name} is $length ${units.many}, and the others' roads are there to choose too.",
        )
        Section(
            "How it works",
            "Your phone counts your steps and shares them through Health Connect. The app works out how far you have walked, using " +
                "the stride in Settings. It also shows where each member of the Fellowship was after the " +
                "same number of days, so you can see whether you are keeping up.",
        )
        Section(
            "The tabs",
            listOfNotNull(
                "Journey: how far you have come, in all and day by day, and the next stop.",
                "Map: where you and everyone else are.",
                "Story: what happens in the tale today.",
                "Fellowship: walk together with friends.".takeIf { showFellowship },
                "Settings: your stride, distance units, backups, notifications and starting again.",
            ).joinToString("\n"),
        )
        Section(
            "Your data",
            "The app only reads your steps, and they stay on this phone." +
                if (showFellowship) {
                    " If you join a fellowship, its members see the name you choose, your route, how far you have walked and how many " +
                        "days you have been walking."
                } else {
                    ""
                },
        )
        Section(
            "Credits",
            "The map is by Jean Tinland. Distances are estimates that draw on Karen Wynn Fonstad's Atlas of Middle-earth, " +
                "and dates come from the Tale of Years, as listed on Tolkien Gateway. The app is free software under the " +
                "GNU General Public License, version 3, and comes with no warranty.",
        )
        Column {
            TextButton({ links.openUri(SOURCE) }) { Text("See the app's source code") }
            TextButton({ links.openUri(MAP_SOURCE) }) { Text("See Jean Tinland's map") }
        }
        Text(
            "This is an unofficial fan project, not connected to or endorsed by the Tolkien Estate or Middle-earth Enterprises.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Section(title: String, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}
