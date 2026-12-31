package com.vincecurran.middleearthwalking

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vincecurran.middleearthwalking.journey.DEFAULT_STEPS_PER_MILE
import com.vincecurran.middleearthwalking.journey.Progress
import com.vincecurran.middleearthwalking.journey.Route
import com.vincecurran.middleearthwalking.journey.Routes
import com.vincecurran.middleearthwalking.journey.stepsPerMile
import com.vincecurran.middleearthwalking.journey.stepsToKm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant

private val Context.dataStore by preferencesDataStore("journey")

/** Distance the walker entered by hand. Steps count on top of it from [enteredAt]. */
data class HeadStart(val km: Double, val enteredAt: Instant)

/** [startedAt] is null until the walker sets out. [alerts] is whether they want to hear about stops they reach. [height] is null if the stride was set by hand. */
data class Settings(
    val route: Route,
    val startedAt: Instant?,
    val stepsPerMile: Int,
    val alerts: Boolean = false,
    val headStart: HeadStart? = null,
    val height: Height? = null,
    val units: Units = Units.MILES,
) {
    /** When steps begin to count, or null until the walker sets out. */
    val countFrom: Instant? get() = headStart?.enteredAt ?: startedAt

    /** Where the walker is, having taken [steps] since [countFrom]. */
    fun progress(steps: Long) = Progress(route, (headStart?.km ?: 0.0) + stepsToKm(steps, stepsPerMile))
}

/** The last step count read: [steps] since [from], and [stepsToday], both as of [at]. */
data class Latest(val from: Instant, val steps: Long, val stepsToday: Long, val at: Instant)

class JourneySettings(private val context: Context) {
    val settings: Flow<Settings> = context.dataStore.data.map { prefs ->
        Settings(
            route = Routes.byId(prefs[ROUTE]),
            startedAt = prefs[STARTED_AT]?.let(Instant::ofEpochMilli),
            stepsPerMile = prefs[STEPS_PER_MILE] ?: DEFAULT_STEPS_PER_MILE,
            alerts = prefs[ALERTS] ?: false,
            headStart = prefs[HEAD_START_AT]?.let { HeadStart(prefs[HEAD_START_KM] ?: 0.0, Instant.ofEpochMilli(it)) },
            height = prefs[HEIGHT_CM]?.let { Height(it, prefs[HEIGHT_IN_FEET] ?: false) },
            units = Units.entries.firstOrNull { it.name == prefs[UNITS] } ?: Units.MILES,
        )
    }

    suspend fun setRoute(route: Route) = save { it[ROUTE] = route.id }

    /** Sets out at [start], or carries on from [headStart] on a journey that began then. */
    suspend fun setStart(start: Instant, headStart: HeadStart? = null) = save { it.start(start, headStart) }

    /** Puts back the journey in [backup]. Steps since it was saved count on top. */
    suspend fun restore(backup: Backup) = save {
        it[ROUTE] = backup.route.id
        it[STEPS_PER_MILE] = backup.stepsPerMile
        it.remove(HEIGHT_CM)
        it.start(backup.startedAt, HeadStart(backup.km, backup.savedAt))
    }

    private fun MutablePreferences.start(start: Instant, headStart: HeadStart?) {
        this[STARTED_AT] = start.toEpochMilli()
        if (headStart == null) {
            remove(HEAD_START_KM)
            remove(HEAD_START_AT)
        } else {
            this[HEAD_START_KM] = headStart.km
            this[HEAD_START_AT] = headStart.enteredAt.toEpochMilli()
        }
    }

    suspend fun setStepsPerMile(steps: Int) = save {
        it[STEPS_PER_MILE] = steps
        it.remove(HEIGHT_CM)
    }

    /** Works out the stride from [height], in place of one set by hand. */
    suspend fun setHeight(height: Height) = save {
        it[STEPS_PER_MILE] = stepsPerMile(height.cm)
        it[HEIGHT_CM] = height.cm
        it[HEIGHT_IN_FEET] = height.inFeet
    }

    suspend fun setUnits(units: Units) = save { it[UNITS] = units.name }

    suspend fun setAlerts(on: Boolean) = save { it[ALERTS] = on }

    /** How far along the walker was when they last saw or were told, or null if that was on another journey. */
    suspend fun seenKm(settings: Settings): Double? {
        val prefs = context.dataStore.data.first()
        return prefs[SEEN_KM].takeIf { prefs[SEEN_JOURNEY] == settings.journey }
    }

    suspend fun setSeen(settings: Settings, km: Double) = save {
        it[SEEN_JOURNEY] = settings.journey
        it[SEEN_KM] = km
    }

    /** What the widget shows between readings, or null before the first one. */
    suspend fun latest(): Latest? {
        val prefs = context.dataStore.data.first()
        return Latest(
            from = Instant.ofEpochMilli(prefs[LATEST_FROM] ?: return null),
            steps = prefs[LATEST_STEPS] ?: return null,
            stepsToday = prefs[LATEST_TODAY] ?: return null,
            at = Instant.ofEpochMilli(prefs[LATEST_AT] ?: return null),
        )
    }

    suspend fun setLatest(latest: Latest) = save {
        it[LATEST_FROM] = latest.from.toEpochMilli()
        it[LATEST_STEPS] = latest.steps
        it[LATEST_TODAY] = latest.stepsToday
        it[LATEST_AT] = latest.at.toEpochMilli()
    }

    private val Settings.journey get() = "${route.id}/${countFrom?.toEpochMilli()}"

    private suspend fun save(change: (MutablePreferences) -> Unit) {
        context.dataStore.edit { change(it) }
    }

    private companion object {
        val ROUTE = stringPreferencesKey("route")
        val STARTED_AT = longPreferencesKey("started_at")
        val HEAD_START_KM = doublePreferencesKey("head_start_km")
        val HEAD_START_AT = longPreferencesKey("head_start_at")
        val STEPS_PER_MILE = intPreferencesKey("steps_per_mile")
        val HEIGHT_CM = doublePreferencesKey("height_cm")
        val HEIGHT_IN_FEET = booleanPreferencesKey("height_in_feet")
        val UNITS = stringPreferencesKey("units")
        val ALERTS = booleanPreferencesKey("alerts")
        val SEEN_JOURNEY = stringPreferencesKey("seen_journey")
        val SEEN_KM = doublePreferencesKey("seen_km")
        val LATEST_FROM = longPreferencesKey("latest_from")
        val LATEST_STEPS = longPreferencesKey("latest_steps")
        val LATEST_TODAY = longPreferencesKey("latest_today")
        val LATEST_AT = longPreferencesKey("latest_at")
    }
}
