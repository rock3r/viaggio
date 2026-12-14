package dev.viaggio

import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.provider.CalendarContract.Events
import java.time.ZoneId
import java.time.ZonedDateTime

private val milan = ZoneId.of("Europe/Rome")
private val tokyo = ZoneId.of("Asia/Tokyo")

// Routes have two endpoints. Only search for a single named place, without stay notes.
internal val Plan.mapLocation: String?
    get() {
        if (kind != Kind.Hotel && kind != Kind.Parking) return null
        val place = detail.substringBefore(" · ").trim()
        return if (place.isEmpty()) null else "$title, $place"
    }

internal fun mapIntent(location: String) =
    Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(location)}"))

private fun calendarEvent(title: String, start: ZonedDateTime) =
    Intent(Intent.ACTION_INSERT, Events.CONTENT_URI)
        .putExtra(Events.TITLE, title)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.toInstant().toEpochMilli())
        .putExtra(Events.EVENT_TIMEZONE, start.zone.id)

internal fun Plan.calendarIntent(): Intent = calendarEvent(title, start).apply {
    if (detail.isNotBlank()) putExtra(Events.DESCRIPTION, detail)
    mapLocation?.let { putExtra(Events.EVENT_LOCATION, it) }
}

internal fun flightCalendarIntent(): Intent {
    val departure = ZonedDateTime.of(2027, 5, 14, 14, 15, 0, 0, milan)
    val arrival = ZonedDateTime.of(2027, 5, 15, 10, 5, 0, 0, tokyo)
    return calendarEvent("ANA NH 208 · Milan MXP → Tokyo HND", departure)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, arrival.toInstant().toEpochMilli())
        .putExtra(Events.EVENT_END_TIMEZONE, arrival.zone.id)
        .putExtra(Events.EVENT_LOCATION, "Milan Malpensa Airport, Terminal 1")
        .putExtra(Events.DESCRIPTION, "Demo flight · Boards 13:35 Milan time. Arrives 10:05 on 15 May at Tokyo Haneda T3.")
}
