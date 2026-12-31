package com.vincecurran.middleearthwalking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vincecurran.middleearthwalking.journey.STEPS_PER_MILE_RANGE
import java.time.LocalDate
import kotlin.math.roundToInt

/** Everything the walker can change, apart from the route, which is picked at the top of the other tabs. */
@Composable
fun SettingsScreen(
    state: UiState.Walking,
    showFellowship: Boolean,
    onAlerts: (Boolean) -> Unit,
    onAllowWidget: () -> Unit,
    onStepsPerMile: (Int) -> Unit,
    onHeight: (Height) -> Unit,
    onUnits: (Units) -> Unit,
    onEnterProgress: (setOut: LocalDate, km: Double) -> Unit,
    onSaveBackup: () -> Unit,
    onOpenBackup: () -> Unit,
    onRestart: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        AlertSwitch(state.alerts, onAlerts)
        if (state.widgetBlocked) WidgetAccess(onAllowWidget)
        Stride(state.settings, onStepsPerMile, onHeight)
        Distances(state.settings.units, onUnits)
        BackupButtons(showFellowship, onSaveBackup, onOpenBackup)
        Column {
            Text("Your journey", style = MaterialTheme.typography.titleMedium)
            EnterProgress("Enter your progress by hand", state, onEnterProgress)
            Restart(onRestart)
        }
    }
}

@Composable
private fun AlertSwitch(alerts: Alerts, onChange: (Boolean) -> Unit) {
    val possible = alerts != Alerts.IMPOSSIBLE
    Row(
        Modifier.fillMaxWidth()
            .toggleable(alerts == Alerts.ON, enabled = possible, role = Role.Switch, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Tell me when I reach a stop", style = MaterialTheme.typography.titleMedium)
            Text(
                when (alerts) {
                    Alerts.OFF, Alerts.ON -> "Checks your steps about every half hour, even when the app is closed."
                    Alerts.BLOCKED ->
                        "Not allowed yet. In your phone's settings, allow notifications for this app, and in " +
                            "Health Connect let it read steps in the background."
                    Alerts.IMPOSSIBLE -> "This needs a newer version of Health Connect than your phone has."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(alerts == Alerts.ON, onCheckedChange = null, enabled = possible)
    }
}

/** Without this access the widget only changes when the app is opened. */
@Composable
private fun WidgetAccess(onAllow: () -> Unit) {
    Column {
        Text("Keep the widget up to date", style = MaterialTheme.typography.titleMedium)
        Text(
            "Let the app read your steps while it is closed, about every half hour. If nothing happens when you tap " +
                "the button, allow it in Health Connect's settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onAllow) { Text("Allow") }
    }
}

@Composable
private fun Stride(settings: Settings, onChange: (Int) -> Unit, onHeight: (Height) -> Unit) {
    var value by remember(settings.stepsPerMile) { mutableFloatStateOf(settings.stepsPerMile.toFloat()) }
    var asking by rememberSaveable { mutableStateOf(false) }
    Column {
        Text("Your stride: ${settings.units.stride(value.roundToInt())}", style = MaterialTheme.typography.titleMedium)
        Text(
            (settings.height?.let { "Worked out from your height, $it. " } ?: "") +
                "Drag to set it by hand. A new stride also applies to steps already counted, so how far you have come can change.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = value,
            onValueChange = { value = (it / 50).roundToInt() * 50f },
            onValueChangeFinished = { onChange(value.roundToInt()) },
            valueRange = STEPS_PER_MILE_RANGE.first.toFloat()..STEPS_PER_MILE_RANGE.last.toFloat(),
        )
        TextButton({ asking = true }) { Text(if (settings.height == null) "Work it out from your height" else "Change your height") }
    }
    if (asking) {
        HeightForm(
            settings.height,
            settings.units,
            onSave = {
                asking = false
                onHeight(it)
            },
            onDismiss = { asking = false },
        )
    }
}

@Composable
private fun Distances(units: Units, onChange: (Units) -> Unit) {
    Column {
        Text("Show distances in", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Units.entries.forEach { FilterChip(it == units, { onChange(it) }, { Text(it.label) }) }
        }
    }
}

@Composable
private fun BackupButtons(showFellowship: Boolean, onSave: () -> Unit, onOpen: () -> Unit) {
    Column {
        Text("Backup", style = MaterialTheme.typography.titleMedium)
        Text(
            "Saves your route, distance, start date and stride to a file. Keep a copy somewhere other than this phone." +
                if (showFellowship) " A fellowship isn't included: join it again with its code." else "",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row {
            TextButton(onSave) { Text("Save a backup") }
            TextButton(onOpen) { Text("Restore a backup") }
        }
    }
}

@Composable
private fun Restart(onRestart: () -> Unit) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    TextButton({ confirming = true }) { Text("Start again from the beginning") }
    if (confirming) {
        StartAgainDialog(
            onStartAgain = {
                confirming = false
                onRestart()
            },
            onDismiss = { confirming = false },
        )
    }
}
