package com.vincecurran.middleearthwalking

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import com.vincecurran.middleearthwalking.journey.stepsToKm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The words on the widget. [percent] is how much of the road is behind the walker. */
internal data class WidgetText(val today: String, val place: String, val next: String, val percent: Int)

internal fun widgetText(settings: Settings, latest: Latest?, zone: ZoneId = ZoneId.systemDefault(), now: Instant = Instant.now()): WidgetText {
    val from = settings.countFrom
        ?: return WidgetText("Not set out yet", settings.route.start.name, "Open the app to begin", 0)
    // A reading from before the walker started again, or entered their progress, says nothing about this journey.
    val reading = latest?.takeIf { it.from == from }
    val progress = settings.progress(reading?.steps ?: 0)
    val at = reading?.at?.atZone(zone)
    val today = if (at == null || at.toLocalDate() != now.atZone(zone).toLocalDate()) {
        "Open the app for today's ${settings.units.many}"
    } else {
        val time = at.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
        "${settings.units.short(stepsToKm(reading.stepsToday, settings.stepsPerMile))} today ($time)"
    }
    val next = progress.nextStop?.let { "${settings.units.short(progress.kmToNextStop)} to ${it.name}" } ?: "The end of the road"
    return WidgetText(today, progress.lastStop.name, next, (progress.fraction * 100).toInt())
}

/**
 * Today's distance, the last stop reached and the way to the next one, on the home screen.
 *
 * The app redraws it after each reading. Android also asks for an update every half hour, which reads the steps if
 * the walker lets the app do so while it is closed. It reads them here and not in WorkManager, because starting work
 * from an update makes Android ask for another update.
 */
class JourneyWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                draw(context)
                // Android stops a receiver that takes over ten seconds.
                withTimeoutOrNull(8_000) { read(context) }
                draw(context)
            } catch (e: Exception) {
                // The last reading stays up, with its time, until the next update.
                Log.w("JourneyWidget", "Could not update the widget", e)
            } finally {
                pending.finish()
            }
        }
    }

    private suspend fun read(context: Context) {
        val steps = StepSource(context)
        if (!steps.available || !steps.hasPermission() || !steps.canReadInBackground()) return
        val store = JourneySettings(context)
        val from = store.settings.first().countFrom ?: return
        store.setLatest(steps.latest(from))
    }

    companion object {
        private fun ids(context: Context): IntArray =
            AppWidgetManager.getInstance(context)?.getAppWidgetIds(ComponentName(context, JourneyWidget::class.java)) ?: IntArray(0)

        fun placed(context: Context): Boolean = ids(context).isNotEmpty()

        /** Shows the latest saved reading on every copy of the widget. */
        suspend fun draw(context: Context) {
            val ids = ids(context)
            if (ids.isEmpty()) return
            val store = JourneySettings(context)
            val views = views(context, widgetText(store.settings.first(), store.latest()))
            AppWidgetManager.getInstance(context).updateAppWidget(ids, views)
        }

        internal fun views(context: Context, text: WidgetText) = RemoteViews(context.packageName, R.layout.widget).apply {
            setTextViewText(R.id.widget_today, text.today)
            setTextViewText(R.id.widget_place, text.place)
            setTextViewText(R.id.widget_next, text.next)
            setProgressBar(R.id.widget_progress, 100, text.percent, false)
            val open = Intent(context, MainActivity::class.java)
            setOnClickPendingIntent(android.R.id.background, PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE))
        }
    }
}
