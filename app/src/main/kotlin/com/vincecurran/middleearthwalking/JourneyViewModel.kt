package com.vincecurran.middleearthwalking

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vincecurran.middleearthwalking.journey.Companion
import com.vincecurran.middleearthwalking.journey.Progress
import com.vincecurran.middleearthwalking.journey.Route
import com.vincecurran.middleearthwalking.journey.compare
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Whether the walker hears about stops while the app is closed. */
enum class Alerts {
    OFF,
    ON,

    /** Asked for, but Android or Health Connect hasn't been given permission. */
    BLOCKED,

    /** This phone's Health Connect can't share steps with a closed app. */
    IMPOSSIBLE,
}

sealed interface UiState {
    data object Loading : UiState
    data object HealthConnectMissing : UiState
    data object NeedsPermission : UiState
    data object ReadFailed : UiState
    data class Walking(
        val settings: Settings,
        val progress: Progress,
        val steps: Long,
        val stepsToday: Long,
        val daysWalking: Int,
        val companions: List<Companion>,
        val alerts: Alerts = Alerts.OFF,
    ) : UiState
}

private sealed interface Reading {
    data object Pending : Reading
    data object Unavailable : Reading
    data object NoPermission : Reading
    data object Failed : Reading
    /** [sinceStart] was counted from [from]. */
    data class Steps(val from: Instant, val sinceStart: Long, val today: Long, val alerts: Alerts) : Reading
}

class JourneyViewModel(app: Application) : AndroidViewModel(app) {
    private val steps = StepSource(app)
    private val settings = JourneySettings(app)
    private val stopAlerts = StopAlerts(app)
    private val reading = MutableStateFlow<Reading>(Reading.Pending)

    val state: StateFlow<UiState> = combine(settings.settings, reading) { s, r ->
        when (r) {
            Reading.Pending -> UiState.Loading
            Reading.Unavailable -> UiState.HealthConnectMissing
            Reading.NoPermission -> UiState.NeedsPermission
            Reading.Failed -> UiState.ReadFailed
            is Reading.Steps -> walking(s, r)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    private fun walking(s: Settings, r: Reading.Steps): UiState.Walking {
        // Just after the walker starts again or enters their progress, the last reading is for the old journey.
        val steps = if (r.from == s.countFrom) r.sinceStart else 0
        val progress = s.progress(steps)
        val zone = ZoneId.systemDefault()
        val setOut = s.startedAt?.atZone(zone)?.toLocalDate() ?: LocalDate.now(zone)
        val days = ChronoUnit.DAYS.between(setOut, LocalDate.now(zone)).toInt().coerceAtLeast(0)
        return UiState.Walking(s, progress, steps, r.today, days, compare(progress, days), r.alerts)
    }

    fun refresh() {
        viewModelScope.launch {
            reading.value = try {
                read()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Health Connect reports rate limits, revoked permission and IO faults as exceptions.
                Log.w("JourneyViewModel", "Could not read steps", e)
                Reading.Failed
            }
        }
    }

    private suspend fun read(): Reading {
        if (!steps.available) return Reading.Unavailable
        if (!steps.hasPermission()) return Reading.NoPermission
        val midnight = startOfToday()
        // The journey starts on the day the walker first grants access.
        val from = settings.settings.first().countFrom ?: midnight.also { settings.setStart(it) }
        val sinceStart = steps.stepsSince(from)
        // The app now shows these stops, so there is no need to announce them later.
        val now = settings.settings.first()
        if (now.countFrom == from) settings.setSeen(now, now.progress(sinceStart).km)
        stopAlerts.clear()
        return Reading.Steps(from, sinceStart, steps.stepsSince(midnight), checkAlerts(now.alerts))
    }

    /** Starts or stops the background checks to match what the walker wants and has allowed. */
    private suspend fun checkAlerts(wanted: Boolean): Alerts {
        val alerts = when {
            !steps.backgroundPossible -> Alerts.IMPOSSIBLE
            !wanted -> Alerts.OFF
            stopAlerts.allowed && steps.canReadInBackground() -> Alerts.ON
            else -> Alerts.BLOCKED
        }
        if (alerts == Alerts.ON) stopAlerts.schedule() else stopAlerts.cancel()
        return alerts
    }

    fun setAlerts(on: Boolean) {
        viewModelScope.launch {
            settings.setAlerts(on)
            refresh()
        }
    }

    fun chooseRoute(route: Route) {
        viewModelScope.launch {
            settings.setRoute(route)
            refresh()
        }
    }

    fun setStepsPerMile(value: Int) {
        viewModelScope.launch {
            settings.setStepsPerMile(value)
            refresh()
        }
    }

    /** Goes back to the start of the route, counting from this moment. */
    fun restart() {
        viewModelScope.launch {
            settings.setStart(Instant.now())
            refresh()
        }
    }

    /** Carries on a journey that began on [setOut] with [km] already walked, counting new steps from this moment. */
    fun enterProgress(setOut: LocalDate, km: Double) {
        viewModelScope.launch {
            // Stored to the millisecond, so that it still matches after it is read back.
            val now = Instant.ofEpochMilli(System.currentTimeMillis())
            settings.setStart(setOut.atStartOfDay(ZoneId.systemDefault()).toInstant(), HeadStart(km, now))
            refresh()
        }
    }

    private fun startOfToday(): Instant = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
}
