package com.vincecurran.middleearthwalking

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.vincecurran.middleearthwalking.journey.Route
import com.vincecurran.middleearthwalking.journey.Routes
import com.vincecurran.middleearthwalking.journey.STEPS_PER_MILE_RANGE
import org.json.JSONException
import org.json.JSONObject
import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** A journey as it stood at [savedAt], [km] along [route]. */
data class Backup(val route: Route, val startedAt: Instant, val km: Double, val stepsPerMile: Int, val savedAt: Instant) {
    fun write(): String = JSONObject()
        .put(KIND, KIND_VALUE)
        .put(VERSION, CURRENT_VERSION)
        .put(ROUTE, route.id)
        .put(STARTED_AT, startedAt.toString())
        .put(KM, km)
        .put(STEPS_PER_MILE, stepsPerMile)
        .put(SAVED_AT, savedAt.toString())
        .toString(2)

    companion object {
        /** Far more than a backup needs, so that a photo picked by mistake isn't read into memory. */
        const val MAX_BYTES = 64 * 1024

        /** Reads what [write] wrote. Null if [text] is anything else, or can't be right as of [now]. */
        fun read(text: String, now: Instant): Backup? = try {
            val json = JSONObject(text)
            Backup(
                route = Routes.all.single { it.id == json.getString(ROUTE) },
                startedAt = Instant.parse(json.getString(STARTED_AT)).truncatedTo(ChronoUnit.MILLIS),
                km = json.getDouble(KM),
                stepsPerMile = json.getInt(STEPS_PER_MILE),
                savedAt = Instant.parse(json.getString(SAVED_AT)).truncatedTo(ChronoUnit.MILLIS),
            ).takeIf {
                json.getString(KIND) == KIND_VALUE && json.getInt(VERSION) == CURRENT_VERSION &&
                    it.km in 0.0..it.route.totalKm && it.stepsPerMile in STEPS_PER_MILE_RANGE &&
                    it.startedAt <= it.savedAt && it.savedAt <= now
            }
        } catch (e: JSONException) {
            null
        } catch (e: DateTimeException) {
            null
        } catch (e: NoSuchElementException) {
            null
        }

        private const val KIND = "kind"
        private const val KIND_VALUE = "middle-earth-walking-backup"
        private const val VERSION = "version"
        private const val CURRENT_VERSION = 1
        private const val ROUTE = "route"
        private const val STARTED_AT = "startedAt"
        private const val KM = "km"
        private const val STEPS_PER_MILE = "stepsPerMile"
        private const val SAVED_AT = "savedAt"
    }
}

/** Shows what is in the chosen file before it replaces the journey on this phone. */
@Composable
internal fun RestoreDialog(backup: Backup, units: Units, onRestore: () -> Unit, onDismiss: () -> Unit) {
    val saved = mediumDate(backup.savedAt.atZone(ZoneId.systemDefault()).toLocalDate())
    val setOut = mediumDate(backup.startedAt.atZone(ZoneId.systemDefault()).toLocalDate())
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restore this journey?") },
        text = {
            Text(
                "${backup.route.walkers}: ${units.of(backup.km)} walked by $saved, having set out on $setOut.\n\n" +
                    "It replaces the journey on this phone. Steps this phone has counted since the backup was saved are added on top.",
            )
        },
        confirmButton = { TextButton(onRestore) { Text("Restore") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}
