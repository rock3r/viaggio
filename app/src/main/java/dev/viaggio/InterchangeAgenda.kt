@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlinx.coroutines.delay

private data class Departure(val stop: Stop, val start: ZonedDateTime) {
    val instant: Instant = start.toInstant()
    val day: LocalDate = start.toLocalDate()
}

private data class Route(
    val entries: List<Departure>,
    val minute: Instant,
    val home: ZoneId,
    val place: ZoneId?,
    val locale: Locale
) {
    val next = entries.firstOrNull { it.instant >= minute }
    val first = entries.minOfOrNull { it.day }
    val last = entries.maxOfOrNull { it.day }
    val dayFormat = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale)
    val clockFormat = DateTimeFormatter.ofPattern("HH:mm", locale)
    val zoneFormat = DateTimeFormatter.ofPattern("z", locale)

    // Preserve instant ordering even when crossing midnight moves the local date backwards.
    fun today(): List<Departure> {
        val start = next ?: return entries.takeLast(1)
        return entries.dropWhile { it.instant < minute }.takeWhile { it.day == start.day }
    }

    fun span(): String {
        val a = first ?: return ""
        val b = last ?: return ""
        val end = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
        if (a == b) return a.format(end)
        val begin = when {
            a.year != b.year -> end
            a.month != b.month -> DateTimeFormatter.ofPattern("d MMM", locale)
            else -> DateTimeFormatter.ofPattern("d", locale)
        }
        return a.format(begin) + " – " + b.format(end)
    }
}

@Composable
private fun rememberRoute(plan: TravelPlan, stops: List<Stop>): Route {
    val place = rememberDestinationZone(plan.id)
    val minute by produceState(Instant.now().truncatedTo(ChronoUnit.MINUTES)) {
        while (true) {
            value = Instant.now().truncatedTo(ChronoUnit.MINUTES)
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    val home = ZoneId.systemDefault()
    val locale = LocalConfiguration.current.locales[0] ?: Locale.ENGLISH
    val entries = remember(stops, place, home) {
        stops.map { stop ->
            val start = stop.day().atTime(LocalTime.parse(stop.time)).atZone(stop.eventZone(place))
            Departure(stop, start)
        }.sortedBy { it.instant }
    }
    return remember(entries, minute, home, place, locale) { Route(entries, minute, home, place, locale) }
}

@Composable
fun InterchangeAgenda(journey: Journey, model: TripModel) {
    val plan = model.current ?: return
    val detail = model.pages.last() == Page.Booking || model.pages.last() == Page.Add
    if (LocalEmbeddedPlan.current || (LocalPaired.current && (journey.page == Page.Plan || detail))) {
        InterchangeList(journey, model)
        return
    }
    val route = rememberRoute(plan, model.stops)
    val today = journey.page == Page.Today
    // The second pane owns the route. Keep the primary pane for the trip itself.
    val showRoute = !today || !LocalPaired.current
    val entries = if (today) route.today() else route.entries
    key(plan.id, journey.page) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val short = maxHeight < 495.dp || maxHeight.value / LocalDensity.current.fontScale < 390
            val coverFirst = today && (!short || !showRoute || entries.isEmpty())
            LazyColumn(
                Modifier.widthIn(max = 664.dp).fillMaxSize(),
                contentPadding = PaddingValues(bottom = 26.dp)
            ) {
                item("masthead") { AgendaHeading(plan, journey, route, today, short) }
                if (coverFirst) item("cover") { AgendaCover(plan) }
                if (showRoute) {
                    if (entries.isEmpty()) item("empty") { FirstStop() }
                    else stations(entries, route, journey, today = today, compact = short)
                }
                if (today && !coverFirst) item("cover") { AgendaCover(plan) }
                item("city") {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
                        DestinationGuide(plan)
                    }
                }
            }
        }
    }
}

@Composable
internal fun upcomingBooking(model: TripModel): Stop? {
    val plan = model.current ?: return null
    val route = rememberRoute(plan, model.stops)
    return (route.next ?: route.entries.lastOrNull())?.stop
}

@Composable
internal fun EmptyItinerary(journey: Journey) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Text("Start your itinerary", style = MaterialTheme.typography.headlineMedium)
        Text("Share a confirmation to Viaggio or add the details here.")
        Button(journey::add) { Text("Add your first booking") }
    }
}

@Composable
internal fun BookingTime(plan: TravelPlan, item: Stop) {
    val route = rememberRoute(plan, listOf(item))
    val entry = route.entries.single()
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PrimaryTime(entry, route, entry.instant >= route.minute)
        Text("${entry.day.format(route.dayFormat)}  ·  ${entry.start.zone.id.replace('_', ' ')}",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** On an open detail, show only destinations to jump to. A placeholder shows the remaining journey. */
@Composable
fun InterchangeList(journey: Journey, model: TripModel) {
    val plan = model.current ?: return
    val route = rememberRoute(plan, model.stops)
    val preview = LocalEmbeddedPlan.current
    val window = androidx.compose.ui.platform.LocalWindowInfo.current
    val short = with(LocalDensity.current) { window.containerSize.height.toDp() < 510.dp }
    val entries = if (preview) route.entries.filter { it.instant >= route.minute } else route.entries
    val selected = when {
        preview -> null
        model.pages.last() == Page.Booking -> model.selected
        model.pages.last() == Page.Add -> model.editing
        else -> (route.next ?: entries.lastOrNull())?.stop
    }
    val index = entries.indexOfFirst { it.stop == selected }
    key(plan.id, preview) {
        val state = rememberLazyListState(initialFirstVisibleItemIndex = (index - 1).coerceAtLeast(0))
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp).heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (preview) "Coming up" else "Itinerary",
                    Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
                if (!preview && model.pages.last() != Page.Add) {
                    IconButton(onClick = journey::add) { Icon(Icons.Rounded.Add, "Add booking", tint = amber) }
                }
            }
            if (entries.isEmpty()) {
                Text(
                    if (route.entries.isEmpty()) "Your bookings will appear here." else "No upcoming bookings.",
                    Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodyLarge
                )
            } else {
                LazyColumn(Modifier.fillMaxWidth().weight(1f), state = state, contentPadding = PaddingValues(bottom = 16.dp)) {
                    stations(entries, route, journey, today = false, compact = !preview || short, selectedStop = selected)
                }
            }
        }
    }
}

@Composable
private fun AgendaHeading(plan: TravelPlan, journey: Journey, route: Route, today: Boolean, short: Boolean) {
    FlowRow(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically
    ) {
        Stamp(if (today) "TODAY" else "ITINERARY", Modifier.padding(end = 4.dp), ink = amber)
        Row(verticalAlignment = Alignment.CenterVertically) {
            AddStop(journey)
            StyleButton()
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val fraction = (1.95f / plan.name.length).coerceIn(.095f, .236f)
            val font = posterSize(fraction, if (short) 42 else 88).coerceAtLeast(29f)
            PosterTitle(plan.name, font, Faces.condensed)
        }
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            itemVerticalAlignment = Alignment.CenterVertically
        ) {
            val count = route.entries.size
            val info = when {
                count == 0 -> "No bookings yet"
                today -> route.span()
                count == 1 -> "1 booking"
                else -> "$count bookings"
            }
            Text(info, Modifier.padding(end = 8.dp, top = 4.dp, bottom = 4.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
            TextButton(
                onClick = if (today) journey::plan else journey::share,
                contentPadding = PaddingValues(horizontal = 4.dp), modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(if (today) "View itinerary" else "Share trip")
                Spacer(Modifier.width(6.dp))
                Icon(if (today) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.Share, null, Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun AddStop(journey: Journey) {
    Button(
        onClick = journey::add, shape = RoundedCornerShape(8.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Icon(Icons.Rounded.Add, null, Modifier.size(19.dp))
        Spacer(Modifier.width(6.dp))
        Text("Add booking")
    }
}

@Composable
private fun AgendaCover(plan: TravelPlan) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        DestinationCover(plan, 9)
    }
}

@Composable
private fun FirstStop() {
    Column(Modifier.padding(start = 20.dp, top = 16.dp, end = 20.dp)) {
        Text("What’s your first stop?", style = MaterialTheme.typography.headlineMedium)
        Text("Add a flight, train, hotel or parking reservation to start your route.",
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyLarge)
    }
}

private fun LazyListScope.stations(
    entries: List<Departure>,
    route: Route,
    journey: Journey,
    today: Boolean,
    compact: Boolean,
    selectedStop: Stop? = null
) {
    itemsIndexed(entries) { index, entry ->
        val previous = entries.getOrNull(index - 1)
        if (previous == null || previous.day != entry.day || previous.start.zone != entry.start.zone) {
            DateSign(entry, route, first = index == 0, compact = compact)
        }
        BookingStation(
            entry, route, highlighted = entry == route.next,
            latest = today && route.next == null, chosen = selectedStop == entry.stop,
            last = index == entries.lastIndex, compact = compact, onClick = { journey.open(entry.stop) }
        )
    }
}

// One continuous ribbon. The elbow enters from the end of the first date sign.
// Each lazy row extends the same four lanes, whatever the measured height of its labels.
private fun Modifier.transitLine(compact: Boolean, first: Boolean = false, last: Boolean = false) =
    drawBehind {
        val x = (if (compact) 26 else 34).dp.toPx()
        val lane = (if (compact) 4 else 6).dp.toPx()
        val end = if (last) center.y else size.height
        scale(if (layoutDirection == LayoutDirection.Rtl) -1f else 1f, 1f) {
            retroBands.forEachIndexed { index, ink ->
                val left = x + (index - 2) * lane
                val elbow = if (first) lane * 8 else 0f
                if (first) {
                    val pivot = x + lane * 5
                    val radius = pivot - left - lane / 2
                    val level = elbow - radius
                    drawArc(ink, 180f, 90f, false, Offset(pivot - radius, level),
                        Size(radius * 2, radius * 2), style = Stroke(lane))
                    drawLine(ink, Offset(pivot, level), Offset(size.width, level), lane)
                }
                inkBox(ink, left, elbow, lane, end - elbow)
            }
        }
    }

@Composable
private fun DateSign(entry: Departure, route: Route, first: Boolean, compact: Boolean) {
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    val date = entry.day.format(route.dayFormat)
    val usingDevice = entry.stop.zoneId.isBlank() && route.place == null && entry.start.zone == route.home
    val zone = if (usingDevice) "Device time" else {
        val city = entry.start.zone.id.substringAfterLast('/').replace('_', ' ')
        if (city.length <= 16) city else entry.start.format(route.zoneFormat)
    }
    Column(
        Modifier.fillMaxWidth().padding(top = if (first) 6.dp else 0.dp)
            .transitLine(compact, first = first)
            .padding(start = if (compact) 52.dp else 68.dp, end = 16.dp,
                top = if (first) (if (compact) 26.dp else 36.dp) else 12.dp, bottom = 4.dp)
    ) {
        FlowRow(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) { heading() },
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Stamp(date.uppercase(route.locale), Modifier.padding(end = 8.dp), ink = lagoon)
            Text(zone, color = ink, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun BookingStation(
    entry: Departure,
    route: Route,
    highlighted: Boolean,
    latest: Boolean,
    chosen: Boolean,
    last: Boolean,
    compact: Boolean,
    onClick: () -> Unit
) {
    val stop = entry.stop
    val colors = MaterialTheme.colorScheme
    val past = entry.instant < route.minute
    val focus = highlighted || chosen
    val large = (highlighted || latest) && !compact
    val label = when {
        highlighted -> "Up next"
        latest -> "Most recent"
        else -> null
    }
    val tint by animateColorAsState(
        when {
            focus -> amber
            past -> colors.onSurfaceVariant
            else -> chalk
        }, MaterialTheme.motionScheme.fastEffectsSpec(), label = "Active route station"
    )
    val symbol = when (stop.kind) {
        "Flight" -> Icons.Rounded.FlightTakeoff
        "Train" -> Icons.Rounded.Train
        "Hotel" -> Icons.Rounded.Hotel
        "Parking" -> Icons.Rounded.LocalParking
        else -> Icons.Rounded.Place
    }
    Row(
        Modifier.fillMaxWidth().transitLine(compact, last = last)
            .retroPress(onClick, "Open " + stop.kind.lowercase() + " booking")
            .then(if (chosen) Modifier.semantics { selected = true } else Modifier)
            .padding(end = if (compact) 8.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(if (compact) 52.dp else 68.dp), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(if (compact) 40.dp else 50.dp)
                    .background(colors.surface, CircleShape)
                    .padding(if (focus) 5.dp else 8.dp)
                    .drawBehind { drawCircle(tint) },
                contentAlignment = Alignment.Center
            ) {
                Icon(symbol, null, Modifier.size(if (compact) 17.dp else 21.dp), tint = night)
            }
        }
        Row(
            Modifier.weight(1f)
                .then(if (chosen) Modifier.background(amber.copy(alpha = .14f), RoundedCornerShape(8.dp)) else Modifier)
                .heightIn(min = if (compact) 58.dp else 78.dp)
                .padding(start = if (chosen) 8.dp else 0.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                if (chosen && compact) {
                    Stamp(if (highlighted) "UP NEXT" else stop.kind.uppercase(route.locale), ink = amber)
                } else if (large) {
                    Stamp((label + "  /  " + stop.kind).uppercase(route.locale), ink = if (past) chalk else amber)
                    PrimaryTime(entry, route, highlighted)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stop.time, color = if (focus) amber else chalk,
                            fontFamily = Faces.condensed, fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 23.sp else 29.sp, lineHeight = if (compact) 26.sp else 33.sp
                        )
                        Stamp(
                            if (label == null) stop.kind.uppercase(route.locale)
                            else (label + " · " + stop.kind).uppercase(route.locale),
                            Modifier.align(Alignment.CenterVertically),
                            ink = if (focus) amber else colors.onSurfaceVariant
                        )
                    }
                }
                Text(
                    stop.title, color = if (past && !latest && !chosen) colors.onSurfaceVariant else chalk,
                    style = if (large) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium
                )
            }
            if (large) {
                Box(Modifier.size(38.dp).background(if (past) chalk else amber, CircleShape),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = night)
                }
            } else Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null,
                tint = if (focus) amber else colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun PrimaryTime(entry: Departure, route: Route, upcoming: Boolean) {
    val minutes = ChronoUnit.MINUTES.between(route.minute, entry.instant)
    val local = entry.start.withZoneSameInstant(route.home)
    val days = ChronoUnit.DAYS.between(entry.day, local.toLocalDate())
    val change = when {
        days < 0 -> " · previous day"
        days > 0 -> " · next day"
        else -> ""
    }
    val comparison = when {
        local.offset != entry.start.offset -> local.format(route.clockFormat) + " on device" + change
        !upcoming -> null
        minutes == 0L -> "Now"
        minutes < 60 -> "In $minutes min"
        minutes < 1440 -> if (minutes % 60 == 0L) "In ${minutes / 60}h"
            else "In ${minutes / 60}h ${minutes % 60}m"
        else -> null
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(entry.stop.time, fontFamily = Faces.condensed, fontWeight = FontWeight.Bold,
            fontSize = 53.sp, lineHeight = 58.sp, letterSpacing = (-1).sp, color = if (upcoming) amber else chalk)
        if (comparison != null) {
            Text(comparison, Modifier.align(Alignment.CenterVertically),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
