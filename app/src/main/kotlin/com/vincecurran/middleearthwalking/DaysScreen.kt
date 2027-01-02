package com.vincecurran.middleearthwalking

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vincecurran.middleearthwalking.journey.Progress
import com.vincecurran.middleearthwalking.journey.stepsToKm
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The steps that counted towards the journey on [date]. */
data class DaySteps(val date: LocalDate, val steps: Long)

/** One day of the journey: [km] walked, and where that left the walker. */
data class WalkedDay(val date: LocalDate, val steps: Long, val km: Double, val end: Progress)

/** Works out each of [days], given from the first to the last, with the walker's stride as it is now. */
fun walkedDays(settings: Settings, days: List<DaySteps>): List<WalkedDay> {
    var total = 0L
    return days.map {
        total += it.steps
        WalkedDay(it.date, it.steps, stepsToKm(it.steps, settings.stepsPerMile), settings.progress(total))
    }
}

/** What was walked on each day of the journey, from the latest. */
@Composable
fun DaysScreen(state: UiState.Walking, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val units = state.settings.units
    val today = LocalDate.now()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                TextButton(onBack, contentPadding = PaddingValues(0.dp)) { Text("Back to your journey") }
                Text("Day by day", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
                Text("${units.of(state.progress.km)} walked in all", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        val days = state.days
        if (days == null) {
            item { Text("Your days couldn't be read just now. Your journey isn't affected.") }
        } else {
            items(walkedDays(state.settings, days).asReversed(), key = { it.date.toEpochDay() }) {
                PersonRow(dayName(it.date, today), "%,d steps, ${units.of(it.end.km)} in all".format(it.steps), units.short(it.km))
            }
        }
        state.settings.headStart?.takeIf { it.km > 0 }?.let {
            item { PersonRow("Before that", "Entered by hand or restored from a backup", units.short(it.km)) }
        }
    }
}

internal fun dayName(date: LocalDate, today: LocalDate): String = when (date) {
    today -> "Today"
    today.minusDays(1) -> "Yesterday"
    else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))
}
