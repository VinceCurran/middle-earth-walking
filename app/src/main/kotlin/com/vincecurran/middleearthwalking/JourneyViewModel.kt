package com.vincecurran.middleearthwalking

import android.app.Application
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.vincecurran.middleearthwalking.journey.Companion
import com.vincecurran.middleearthwalking.journey.Progress
import com.vincecurran.middleearthwalking.journey.Route
import com.vincecurran.middleearthwalking.journey.StoryTime
import com.vincecurran.middleearthwalking.journey.compare
import com.vincecurran.middleearthwalking.journey.storyDay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.InputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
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
        /** How far the story has got on the walker's day, by the phone's clock. */
        val storyTime: StoryTime,
        val companions: List<Companion>,
        val alerts: Alerts = Alerts.OFF,
        /** False if Health Connect has no steps at all for the last day, which suggests that nothing is counting them. */
        val counting: Boolean = true,
        /** Whether there is a widget that can't read steps while the app is closed, though this phone would allow it. */
        val widgetBlocked: Boolean = false,
        /** The steps behind [steps], from the first day to today, or null if they couldn't be read. */
        val days: List<DaySteps>? = emptyList(),
    ) : UiState
}

private sealed interface Reading {
    data object Pending : Reading
    data object Unavailable : Reading
    data object NoPermission : Reading
    data object Failed : Reading
    /** [sinceStart] was counted from [from]. */
    data class Steps(
        val from: Instant,
        val sinceStart: Long,
        val today: Long,
        val alerts: Alerts,
        val counting: Boolean,
        val widgetBlocked: Boolean,
        val days: List<DaySteps>?,
    ) : Reading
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
        val now = LocalDateTime.now(zone)
        val setOut = s.startedAt?.atZone(zone)?.toLocalDate() ?: now.toLocalDate()
        val days = ChronoUnit.DAYS.between(setOut, now.toLocalDate()).toInt().coerceAtLeast(0)
        val time = StoryTime(storyDay(s.route, days), now.toLocalTime())
        return UiState.Walking(
            s, progress, steps, r.today, days, time, compare(progress, time), r.alerts, r.counting, r.widgetBlocked,
            days = if (r.from == s.countFrom) r.days else emptyList(),
        )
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
        // The journey starts on the day the walker first grants access.
        val from = settings.settings.first().countFrom ?: startOfToday().also { settings.setStart(it) }
        val latest = steps.latest(from)
        settings.setLatest(latest)
        JourneyWidget.draw(getApplication())
        // The app now shows these stops, so there is no need to announce them later.
        val now = settings.settings.first()
        if (now.countFrom == from) settings.setSeen(now, now.progress(latest.steps).km)
        stopAlerts.clear()
        return Reading.Steps(
            from,
            latest.steps,
            latest.stepsToday,
            checkAlerts(now.alerts),
            counting = latest.stepsToday > 0 || steps.stepsSince(latest.at.minus(1, ChronoUnit.DAYS), latest.at) > 0,
            widgetBlocked = JourneyWidget.placed(getApplication()) && steps.backgroundPossible && !steps.canReadInBackground(),
            days = readDays(from, latest.at),
        )
    }

    /** The journey works without the days, so a phone that can't give them still shows everything else. */
    private suspend fun readDays(from: Instant, now: Instant): List<DaySteps>? = try {
        steps.stepsByDay(from, now)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("JourneyViewModel", "Could not read the days", e)
        null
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

    /** Sets the stride to the usual one for this height. */
    fun setHeight(height: Height) {
        viewModelScope.launch {
            settings.setHeight(height)
            refresh()
        }
    }

    fun setUnits(units: Units) {
        viewModelScope.launch {
            settings.setUnits(units)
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

    /** The backup the walker picked, until they say whether to restore it. */
    val offered = MutableStateFlow<Backup?>(null)

    /** Writes the journey to [file], with a fresh reading so that no steps are lost between the two. */
    fun saveBackup(file: Uri) = withFile("Couldn't save the backup. Try again.") {
        val now = settings.settings.first()
        val latest = steps.latest(now.countFrom ?: return@withFile null)
        val backup = Backup(now.route, now.startedAt ?: latest.from, now.progress(latest.steps).km, now.stepsPerMile, latest.at)
        withContext(Dispatchers.IO) {
            // "wt" also clears what was in a file that is being replaced.
            val out = files.openOutputStream(file, "wt") ?: throw IOException("No file to write to")
            out.use { it.write(backup.write().toByteArray()) }
        }
        "Backup saved"
    }

    fun openBackup(file: Uri) = withFile("Couldn't open that file. Try again.") {
        val bytes = withContext(Dispatchers.IO) {
            val input = files.openInputStream(file) ?: throw IOException("No file to read")
            input.buffered().use { it.readAtMost(Backup.MAX_BYTES) }
        }
        offered.value = Backup.read(String(bytes), Instant.now())
        if (offered.value == null) "That file isn't a backup this app can use" else null
    }

    fun restore(backup: Backup) {
        offered.value = null
        viewModelScope.launch {
            settings.restore(backup)
            refresh()
        }
    }

    private val files get() = getApplication<Application>().contentResolver

    /** Runs [work], then shows what it returns, or [failed] if it couldn't be done. */
    private fun withFile(failed: String, work: suspend () -> String?) {
        viewModelScope.launch {
            val message = try {
                work()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("JourneyViewModel", failed, e)
                failed
            }
            message?.let { Toast.makeText(getApplication(), it, Toast.LENGTH_LONG).show() }
        }
    }

    private fun startOfToday(): Instant = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
}

/** Reads the whole stream, unless it is longer than [limit]. */
private fun InputStream.readAtMost(limit: Int): ByteArray {
    val buffer = ByteArray(limit + 1)
    var size = 0
    while (size <= limit) {
        val read = read(buffer, size, buffer.size - size)
        if (read < 0) return buffer.copyOf(size)
        size += read
    }
    throw IOException("Too long to be a backup")
}
