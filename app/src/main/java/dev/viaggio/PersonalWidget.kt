package dev.viaggio

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.edit
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.Executors

// Restrict what can reach RemoteViews. A booking note is never part of a card or intent.
internal data class WidgetLeg(
    val title: String, val kind: String, val day: LocalDate, val time: String, val start: Instant, val zone: ZoneId
)

internal enum class WidgetPhase { Unlinked, Removed, Empty, Finished, Upcoming }

internal data class WidgetCard(
    val phase: WidgetPhase,
    val name: String = "",
    val leg: WidgetLeg? = null,
    val index: Int = 0,
    val count: Int = 0,
    val nextChange: Instant? = null
)

/** The displayed minute belongs to the event, including at the exact departure instant. */
internal fun widgetCard(
    tripId: String?, plan: TravelPlan?, zone: ZoneId?, now: Instant, position: Int = 0
): WidgetCard {
    if (tripId == null) return WidgetCard(WidgetPhase.Unlinked)
    if (tripId.isBlank() || plan == null || plan.id != tripId) return WidgetCard(WidgetPhase.Removed)
    val upcoming = plan.bookings.mapNotNull { stop ->
        // Personal bookings use ISO dates. Never infer the sample trip's year.
        val day = stop.date.asTripDate() ?: return@mapNotNull null
        val start = day.atTime(LocalTime.parse(stop.time)).atZone(stop.eventZone(zone)).toInstant()
        if (!start.plusSeconds(60).isAfter(now)) return@mapNotNull null
        WidgetLeg(stop.title, stop.kind, day, stop.time, start, stop.eventZone(zone))
    }.sortedWith(compareBy(WidgetLeg::start, WidgetLeg::title, WidgetLeg::kind))
    if (upcoming.isEmpty()) return WidgetCard(
        if (plan.bookings.isEmpty()) WidgetPhase.Empty else WidgetPhase.Finished, plan.name
    )
    val index = position.coerceAtLeast(0) % upcoming.size
    return WidgetCard(WidgetPhase.Upcoming, plan.name, upcoming[index], index, upcoming.size,
        upcoming.first().start.plusSeconds(60))
}

private const val PIN = "dev.viaggio.widget.PINNED"
private const val ADVANCE = "dev.viaggio.widget.ADVANCE"
private const val UPDATE = "dev.viaggio.widget.UPDATE"
private const val TIMER = "dev.viaggio.widget.TIMER"
private const val ID = AppWidgetManager.EXTRA_APPWIDGET_ID
private const val READ_ONLY = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

private val Context.widgetPrefs get() = getSharedPreferences("personal-widgets", Context.MODE_PRIVATE)
private val Context.widgetProvider get() = ComponentName(this, PersonalWidget::class.java)
private fun tokenUri(token: String) = Uri.Builder().scheme("viaggio").authority("widget").appendPath(token).build()

private fun SharedPreferences.Editor.unlink(id: Int) {
    remove("trip-$id")
    remove("token-$id")
    remove("offset-$id")
    remove("until-$id")
}

/** Each instance follows exactly the trip confirmed by the launcher, independent of the active trip. */
class PersonalWidget : AppWidgetProvider() {
    companion object {
        const val OPEN = "dev.viaggio.widget.OPEN"
        private val serial = Executors.newSingleThreadExecutor()

        fun canPin(context: Context): Boolean =
            AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported

        /** True means a pin request was submitted. Only the success callback links the trip. */
        fun pin(context: Context, tripId: String): Boolean {
            if (tripId.isBlank() || !canPin(context) || context.library().none { it.id == tripId }) return false
            // The launcher adds EXTRA_APPWIDGET_ID. Keep this one-shot mutable callback explicit.
            // Encode the selection in the prefilled data, never in replaceable fill-in extras.
            val uri = tokenUri(UUID.randomUUID().toString()).buildUpon().appendPath(tripId).build()
            val mutable = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
            val callback = PendingIntent.getBroadcast(context, 0,
                Intent(context, PersonalWidget::class.java).setAction(PIN).setData(uri),
                PendingIntent.FLAG_ONE_SHOT or mutable)
            val requested = try {
                AppWidgetManager.getInstance(context).requestPinAppWidget(context.widgetProvider, null, callback)
            } catch (_: IllegalStateException) {
                false
            } catch (_: SecurityException) {
                false
            }
            if (!requested) callback.cancel()
            return requested
        }

        /** An exported activity must not switch trips on the strength of a guessed widget ID. */
        fun tripId(context: Context, intent: Intent): String? {
            if (intent.action != OPEN && intent.action != ADVANCE) return null
            val id = intent.getIntExtra(ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            val prefs = context.widgetPrefs
            val token = prefs.getString("token-$id", null) ?: return null
            if (intent.data != tokenUri(token) || !belongsToUs(context, id)) return null
            return prefs.getString("trip-$id", null)?.takeIf { it.isNotBlank() }
        }

        fun refresh(context: Context) {
            if (AppWidgetManager.getInstance(context).getAppWidgetIds(context.widgetProvider).isNotEmpty()) {
                context.sendBroadcast(Intent(context, PersonalWidget::class.java).setAction(UPDATE))
            }
        }

        private fun belongsToUs(context: Context, id: Int): Boolean =
            id != AppWidgetManager.INVALID_APPWIDGET_ID &&
                AppWidgetManager.getInstance(context).getAppWidgetInfo(id)?.provider == context.widgetProvider
    }

    // Serialize taps, edits and timer events. A slow earlier render must not overwrite a deletion.
    private fun enqueue(context: Context, action: (Context) -> Unit) {
        val app = context.applicationContext
        val work = goAsync()
        serial.execute {
            try { action(app) } finally { work?.finish() }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            PIN -> enqueue(context) { app ->
                val data = intent.data ?: return@enqueue
                val parts = data.pathSegments
                if (data.scheme != "viaggio" || data.host != "widget" || parts.size != 2) return@enqueue
                val (token, trip) = parts
                val id = intent.getIntExtra(ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                if (trip.isBlank() || !belongsToUs(app, id) || app.widgetPrefs.contains("trip-$id")) return@enqueue
                app.widgetPrefs.edit {
                    putString("trip-$id", trip)
                    putString("token-$id", token)
                }
                render(app)
            }
            ADVANCE -> enqueue(context) { app ->
                if (tripId(app, intent) != null) render(app, advance = intent.getIntExtra(ID, 0))
            }
            UPDATE, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED ->
                enqueue(context) { render(it, reset = true) }
            TIMER, Intent.ACTION_LOCALE_CHANGED -> enqueue(context) { render(it) }
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        enqueue(context) { render(it) }

    override fun onDeleted(context: Context, ids: IntArray) = enqueue(context) { app ->
        app.widgetPrefs.edit { ids.forEach { unlink(it) } }
        render(app)
    }

    override fun onDisabled(context: Context) = enqueue(context) { app ->
        if (AppWidgetManager.getInstance(app).getAppWidgetIds(app.widgetProvider).isEmpty()) {
            app.widgetPrefs.edit { clear() }
            alarm(app, null)
        }
    }

    private fun render(app: Context, advance: Int? = null, reset: Boolean = false) {
        val manager = AppWidgetManager.getInstance(app)
        val ids = manager.getAppWidgetIds(app.widgetProvider)
        val prefs = app.widgetPrefs
        val library = if (ids.isEmpty()) emptyMap() else app.library().associateBy { it.id }
        val now = Instant.now()
        var deadline: Instant? = null
        for (id in ids) {
            val token = prefs.getString("token-$id", null)
            // A missing binding secret must never expose details on an unlinked host.
            val trip = prefs.getString("trip-$id", null)?.takeIf { it.isEmpty() || !token.isNullOrBlank() }
            val plan = trip?.let { library[it] }
            val until = Instant.ofEpochMilli(prefs.getLong("until-$id", 0))
            val position = if (reset || now >= until) 0 else prefs.getInt("offset-$id", 0)
            val card = widgetCard(trip, plan, plan?.let { app.destinationZone(it.id) }, now,
                if (id == advance) position + 1 else position)
            val next = card.nextChange
            // Browsing another booking is temporary. Return to the first at the earlier
            // of two minutes or the moment the first event rolls out of the list.
            val resume = if (card.index == 0 || next == null) null
                else minOf(next, if (id == advance) now.plusSeconds(120) else until)
            prefs.edit {
                if (card.phase == WidgetPhase.Removed) {
                    unlink(id)
                    putString("trip-$id", "") // Tombstone, no remaining personal identifiers.
                } else if (resume == null) {
                    remove("offset-$id")
                    remove("until-$id")
                } else {
                    putInt("offset-$id", card.index)
                    putLong("until-$id", resume.toEpochMilli())
                }
            }
            val change = resume ?: next
            if (change != null && (deadline == null || change < deadline)) deadline = change
            manager.updateAppWidget(id, views(app, id, token, card))
        }
        alarm(app, deadline)
    }

    // One inexact, non-waking alarm covers every widget. Host periodic updates provide
    // a fallback after reboot or delayed delivery. No exact alarm permission or polling.
    private fun alarm(app: Context, at: Instant?) {
        val operation = PendingIntent.getBroadcast(app, 0,
            Intent(app, PersonalWidget::class.java).setAction(TIMER), READ_ONLY)
        val manager = app.getSystemService(AlarmManager::class.java)
        if (at == null) manager.cancel(operation)
        else manager.set(AlarmManager.RTC, at.toEpochMilli(), operation)
    }

    internal fun views(app: Context, id: Int, token: String?, card: WidgetCard): RemoteViews {
        val linked = token != null && card.phase != WidgetPhase.Removed && card.phase != WidgetPhase.Unlinked
        val uri = if (linked) tokenUri(checkNotNull(token)) else null
        val open = Intent(app, MainActivity::class.java)
            .setAction(if (linked) OPEN else "dev.viaggio.TRIPS").setData(uri).putExtra(ID, id)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val views = RemoteViews(app.packageName, R.layout.personal_widget)
        with(views) {
            setOnClickPendingIntent(R.id.personal_open, PendingIntent.getActivity(app, id, open, READ_ONLY))
            val leg = card.leg
            val position = when {
                leg == null -> app.getString(R.string.personal_widget_brand)
                card.index == 0 -> app.getString(R.string.personal_widget_next)
                else -> app.getString(R.string.personal_widget_index, card.index + 1, card.count)
            }
            setTextViewText(R.id.personal_position, position)
            setTextViewText(R.id.personal_name, card.name)
            setViewVisibility(R.id.personal_facts, if (leg == null) View.GONE else View.VISIBLE)
            setViewVisibility(R.id.personal_empty, if (leg == null) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.personal_cycle, if (card.count > 1) View.VISIBLE else View.GONE)
            val date = leg?.let {
                val local = it.start.atZone(it.zone)
                val suffix = if (it.zone == ZoneId.systemDefault()) local.year.toString()
                    else "UTC" + local.offset.id.replace("Z", "")
                local.format(DateTimeFormatter.ofPattern("d MMM")) + " " + suffix
            }.orEmpty()
            // Explicitly clear text because a launcher can reapply this layout to an existing view.
            setTextViewText(R.id.personal_date, date)
            setTextViewText(R.id.personal_clock, leg?.time.orEmpty())
            setTextViewText(R.id.personal_kind, leg?.kind.orEmpty())
            if (leg != null) {
                setTextViewText(R.id.personal_empty, "")
                setTextViewText(R.id.personal_booking, leg.title)
                setContentDescription(R.id.personal_open, app.getString(R.string.personal_widget_open,
                    card.name, position, leg.kind, date, "${leg.time} ${leg.zone.id}", leg.title))
            } else {
                val (heading, instruction) = when (card.phase) {
                    WidgetPhase.Empty -> R.string.personal_widget_empty to R.string.personal_widget_add
                    WidgetPhase.Finished -> R.string.personal_widget_complete to R.string.personal_widget_history
                    WidgetPhase.Removed -> R.string.personal_widget_removed to R.string.personal_widget_trips
                    else -> R.string.personal_widget_unbound to R.string.personal_widget_choose
                }
                setTextViewText(R.id.personal_empty, app.getString(heading))
                setTextViewText(R.id.personal_booking, app.getString(instruction))
                setContentDescription(R.id.personal_open, listOf(card.name, app.getString(heading),
                    app.getString(instruction)).filter { it.isNotBlank() }.joinToString(". "))
            }
            if (card.count > 1) {
                val label = if (card.index + 1 == card.count) R.string.personal_widget_first
                    else R.string.personal_widget_cycle
                setContentDescription(R.id.personal_cycle, app.getString(label, card.index + 1, card.count))
                val flip = Intent(app, PersonalWidget::class.java).setAction(ADVANCE).setData(uri).putExtra(ID, id)
                setOnClickPendingIntent(R.id.personal_cycle, PendingIntent.getBroadcast(app, id, flip, READ_ONLY))
            } else {
                setContentDescription(R.id.personal_cycle, "")
                setOnClickPendingIntent(R.id.personal_cycle, null)
            }
        }
        return views
    }
}
