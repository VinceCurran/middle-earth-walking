package com.vincecurran.middleearthwalking

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.vincecurran.middleearthwalking.journey.Progress
import com.vincecurran.middleearthwalking.journey.Stop
import com.vincecurran.middleearthwalking.journey.stopsSince
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** Notifications for stops reached while the app is closed. */
class StopAlerts(private val context: Context) {
    private val notifications = NotificationManagerCompat.from(context)

    val allowed: Boolean get() = notifications.areNotificationsEnabled()

    fun schedule() {
        val check = PeriodicWorkRequestBuilder<StopWorker>(CHECK_MINUTES, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, check)
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(WORK)
    }

    /** Takes down a notification the walker no longer needs, because they are looking at the app. */
    fun clear() = notifications.cancel(NOTIFICATION)

    /** Announces the last of [reached], and names any others passed on the way to it. */
    @SuppressLint("MissingPermission") // Without the permission, areNotificationsEnabled is false.
    fun announce(reached: List<Stop>, progress: Progress, units: Units) {
        if (reached.isEmpty() || !allowed) return
        val channel = NotificationChannel(CHANNEL, "Stops reached", NotificationManager.IMPORTANCE_DEFAULT)
        notifications.createNotificationChannel(channel)
        notifications.notify(NOTIFICATION, build(reached, progress, units))
    }

    private fun build(reached: List<Stop>, progress: Progress, units: Units): Notification {
        val stop = reached.last()
        val details = listOfNotNull(
            stop.note,
            reached.dropLast(1).takeIf { it.isNotEmpty() }?.let { "On the way: ${it.joinToString { s -> s.name }}." },
            progress.nextStop?.let { "Next is ${it.name}, in ${units.of(progress.kmToNextStop)}." },
        )
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_journey)
            .setContentTitle("You reached ${stop.name}")
            .setContentText(stop.note)
            .setStyle(NotificationCompat.BigTextStyle().bigText(details.joinToString("\n")))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
    }

    private companion object {
        const val WORK = "stops"
        const val CHANNEL = "stops"
        const val NOTIFICATION = 1
        const val CHECK_MINUTES = 30L
    }
}

/** Reads the steps now and then, and announces any stop reached since the last look. */
class StopWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val steps = StepSource(applicationContext)
        val store = JourneySettings(applicationContext)
        try {
            val settings = store.settings.first()
            val start = settings.countFrom ?: return Result.success()
            if (!settings.alerts || !steps.available || !steps.hasPermission() || !steps.canReadInBackground()) {
                return Result.success()
            }
            val progress = settings.progress(steps.stepsSince(start))
            val seenKm = store.seenKm(settings)
            store.setSeen(settings, progress.km)
            if (seenKm != null) StopAlerts(applicationContext).announce(progress.stopsSince(seenKm), progress, settings.units)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // The next check, half an hour on, picks up whatever this one missed.
            Log.w("StopWorker", "Could not check for new stops", e)
        }
        return Result.success()
    }
}
