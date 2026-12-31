package com.vincecurran.middleearthwalking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.vincecurran.middleearthwalking.journey.Route
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

fun mediumDate(date: LocalDate): String = date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

/** Reads a distance as typed, with a point or a comma, as a distance along [route]. Null if they can't be on it. */
fun readDistance(typed: String, units: Units, route: Route): Double? {
    val distance = typed.trim().replace(',', '.').toDoubleOrNull() ?: return null
    // Showing the end of the route rounds it, so what the walker reads there has to be accepted.
    return (distance * units.km).takeIf { it >= 0 && it < route.totalKm + 0.1 * units.km }?.coerceAtMost(route.totalKm)
}

/** Opens a form for the day the walker set out and how far they have come, for someone who has changed phones. */
@Composable
fun EnterProgress(label: String, state: UiState.Walking, onEnter: (setOut: LocalDate, km: Double) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton({ open = true }) { Text(label) }
    if (open) {
        ProgressForm(state, onDismiss = { open = false }) { setOut, km ->
            open = false
            onEnter(setOut, km)
        }
    }
}

@Composable
private fun ProgressForm(state: UiState.Walking, onDismiss: () -> Unit, onEnter: (LocalDate, Double) -> Unit) {
    val route = state.progress.route
    val units = state.settings.units
    val today = LocalDate.now()
    var setOut by rememberSaveable { mutableStateOf(today.minusDays(state.daysWalking.toLong())) }
    var typed by rememberSaveable { mutableStateOf("%.1f".format(state.progress.km / units.km)) }
    var choosingDate by rememberSaveable { mutableStateOf(false) }
    val km = readDistance(typed, units, route)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter your progress") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("This replaces the journey on this phone. Steps you take from now on count on top.")
                OutlinedButton({ choosingDate = true }, Modifier.fillMaxWidth()) { Text("Set out on ${mediumDate(setOut)}") }
                OutlinedTextField(
                    typed,
                    { typed = it },
                    Modifier.fillMaxWidth(),
                    label = { Text("${units.label} walked so far") },
                    supportingText = { Text("From ${route.start.name}, up to ${units.of(route.totalKm)}") },
                    isError = km == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = { TextButton({ km?.let { onEnter(setOut, it) } }, enabled = km != null) { Text("Save") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
    if (choosingDate) {
        SetOutPicker(setOut, today, onDismiss = { choosingDate = false }) {
            setOut = it
            choosingDate = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetOutPicker(chosen: LocalDate, today: LocalDate, onDismiss: () -> Unit, onChoose: (LocalDate) -> Unit) {
    // The picker counts days in UTC, whatever the phone's time zone.
    fun LocalDate.inPicker() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val latest = today.inPicker()
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = chosen.inPicker(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= latest
            override fun isSelectableYear(year: Int) = year <= today.year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton({
                picker.selectedDateMillis?.let { onChoose(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
            }) { Text("Choose") }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    ) { DatePicker(picker) }
}
