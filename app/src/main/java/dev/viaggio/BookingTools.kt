package dev.viaggio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.provider.CalendarContract
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.time.LocalTime
import java.time.ZoneId

internal fun Stop.eventZone(place: ZoneId? = null): ZoneId = when (this) {
    baseTrip[0], outbound -> ZoneId.of("Europe/Rome")
    in baseTrip -> ZoneId.of("Asia/Tokyo")
    else -> zoneId.takeIf { it.isNotBlank() }?.let(ZoneId::of) ?: place ?: ZoneId.systemDefault()
}

internal fun Stop.calendarIntent(place: ZoneId? = null): Intent {
    val start = day().atTime(LocalTime.parse(time)).atZone(eventZone(place))
    return Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI).apply {
        putExtra(CalendarContract.Events.TITLE, "$kind · $title")
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.toInstant().toEpochMilli())
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start.plusHours(1).toInstant().toEpochMilli())
        putExtra(CalendarContract.Events.EVENT_TIMEZONE, start.zone.id)
        putExtra(CalendarContract.Events.DESCRIPTION, "Viaggio · $date at $time (${start.zone.id})")
    }
}

@Composable
fun BookingTools(item: Stop?, model: TripModel, message: (String) -> Unit) {
    item ?: return
    val context = LocalContext.current
    val manager = AppWidgetManager.getInstance(context)
    var open by remember { mutableStateOf(false) }
    fun handoff(intent: Intent, fallback: String) {
        open = false
        try { context.startActivity(intent) }
        catch (_: android.content.ActivityNotFoundException) { message(fallback) }
        catch (_: SecurityException) { message(fallback) }
    }
    IconButton({ open = true }) { Icon(Icons.Rounded.MoreVert, "Booking actions") }
    DropdownMenu(open, onDismissRequest = { open = false }) {
        if (item !in baseTrip) DropdownMenuItem(text = { Text("Edit booking") },
            leadingIcon = { Icon(Icons.Rounded.Edit, null) }, onClick = { open = false; model.edit(item) })
        DropdownMenuItem(text = { Text("Add to calendar") },
            leadingIcon = { Icon(Icons.Rounded.Event, null) },
            onClick = { handoff(item.calendarIntent(context.destinationZone(model.tripId)), "No calendar app available") })
        DropdownMenuItem(text = { Text("Find on map") }, leadingIcon = { Icon(Icons.Rounded.Map, null) },
            onClick = {
                val query = when (item) {
                    outbound -> "Malpensa Airport Terminal 1"
                    baseTrip[2], baseTrip[4] -> "Haneda Airport"
                    else -> item.title + if (model.demo) "" else " ${model.destination}"
                }
                handoff(Intent(Intent.ACTION_VIEW, ("geo:0,0?q=" + Uri.encode(query)).toUri()), "No map app available")
            })
        if (item == outbound && manager.isRequestPinAppWidgetSupported) DropdownMenuItem(
            text = { Text("Pin flight widget") }, leadingIcon = { Icon(Icons.Rounded.Widgets, null) },
            onClick = {
                open = false
                if (!manager.requestPinAppWidget(ComponentName(context, TripWidget::class.java), null, null))
                    message("Your launcher couldn’t pin the widget.")
            })
    }
}
