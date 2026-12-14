@file:OptIn(ExperimentalMaterial3Api::class)

package dev.viaggio

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.delay

internal fun Itinerary.art(painter: Boolean) = when (destination.substringBefore(',').trim().lowercase()) {
    "lisbon", "lisboa", "lisbona" -> if (painter) R.drawable.lisbon_painter else R.drawable.lisbon_nano
    "reine", "lofoten" -> if (painter) R.drawable.reine_painter else R.drawable.reine_nano
    else -> if (painter) R.drawable.sky_painter else R.drawable.sky_nano
}

@Composable
internal fun PersonalTrip(study: Study, trip: Trip, actions: Journey, edit: () -> Unit) {
    val route = trip.itinerary
    val colors = study.colors
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(route.destination, Modifier.weight(1f), maxLines = 3,
                autoSize = TextAutoSize.StepBased(20.sp, 62.sp),
                style = TextStyle(fontFamily = study.display, fontWeight = FontWeight.Black))
            IconButton(edit) { Icon(Icons.Outlined.Edit, "Edit trip") }
            FilledIconButton(actions.share) { Icon(Icons.Outlined.Share, "Share trip") }
        }
        Text(route.dates, Modifier.padding(start = 22.dp, end = 16.dp, bottom = 14.dp),
            style = MaterialTheme.typography.titleMedium, color = colors.primary)
        Image(painterResource(route.art(trip.painter)), null, Modifier.fillMaxWidth().aspectRatio(16 / 9f),
            contentScale = ContentScale.Crop)
        if (!actions.paired) Stops(study, trip, actions)
        trip.place?.let {
            Box(Modifier.padding(22.dp)) { Weather(it, LocalDate.parse(route.start), LocalDate.parse(route.end)) }
        }
    }
}

@Composable
internal fun TripTimeline(study: Study, trip: Trip, actions: Journey) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("Itinerary", Modifier.padding(20.dp), fontFamily = study.display, style = MaterialTheme.typography.displaySmall)
        Stops(study, trip, actions)
    }
}

@Composable
private fun Stops(study: Study, trip: Trip, actions: Journey) {
    val plans = trip.itinerary.plans
    val colors = study.colors
    if (plans.isEmpty()) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("What’s first?", fontFamily = study.display, style = MaterialTheme.typography.headlineMedium)
            Text("Add a flight, train, hotel or parking spot by hand or from a confirmation email.")
            Button(actions.add, Modifier.heightIn(min = 48.dp)) { Text("Add first plan") }
        }
        return
    }
    val starts = remember(plans) { plans.map { it.start.toInstant() } }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val next by produceState(-1, starts, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = Instant.now()
                value = starts.indexOfFirst { it > now }
                val upcoming = starts.getOrNull(value) ?: break
                delay(Duration.between(now, upcoming).toMillis() + 1)
            }
        }
    }
    plans.forEachIndexed { index, plan ->
        val accent = if (index == next) colors.primary else colors.onSurface
        val icon = when (plan.kind) {
            Kind.Flight -> Icons.Outlined.FlightTakeoff
            Kind.Hotel -> Icons.Outlined.Hotel
            Kind.Train -> Icons.Outlined.Train
            Kind.Parking -> Icons.Outlined.LocalParking
        }
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { actions.openPlan(plan) }.drawBehind {
            val y = if (index == plans.lastIndex) 41.dp.toPx() else size.height
            val x = 38.dp.toPx()
            if (study.family == Family.Retro) {
                listOf(colors.secondary, colors.tertiary, colors.primary).forEachIndexed { i, color ->
                    val at = x + (i - 1) * 5.dp.toPx()
                    drawLine(color, Offset(at, 0f), Offset(at, y), 5.dp.toPx())
                }
            } else drawLine(colors.primary, Offset(x, 0f), Offset(x, y), 3.dp.toPx())
        }.padding(start = 15.dp, end = 16.dp)) {
            Icon(icon, plan.kind.name, Modifier.padding(top = 18.dp).size(46.dp)
                .background(colors.surface, CircleShape).padding(3.dp).background(accent, CircleShape).padding(9.dp),
                tint = if (index == next) colors.onPrimary else colors.surface)
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                if (index > 0) HorizontalDivider(color = colors.outlineVariant)
                Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(plan.time, fontFamily = study.display, color = accent, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineLarge)
                    Column(Modifier.padding(start = 14.dp).weight(1f)) {
                        Text(if (index == next) "Next · ${plan.date}" else plan.date,
                            style = MaterialTheme.typography.labelLarge, color = accent)
                        Text(plan.zone.substringAfterLast('/').replace('_', ' '),
                            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = colors.onSurfaceVariant)
                }
                Text(plan.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                if (plan.detail.isNotBlank()) Text(plan.detail, color = colors.onSurfaceVariant)
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
internal fun TripList(study: Study, shelf: Shelf, select: (Trip) -> Unit) {
    shelf.trips.sortedWith(compareBy({ it.itinerary.demo }, { it.itinerary.start })).forEach { trip ->
        val route = trip.itinerary
        Row(Modifier.fillMaxWidth().selectable(trip == shelf.active, role = Role.RadioButton) { select(trip) }
            .padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(if (route.demo) study.art else route.art(trip.painter)), null,
                Modifier.size(86.dp, 62.dp), contentScale = ContentScale.Crop)
            Column(Modifier.padding(horizontal = 14.dp).weight(1f)) {
                Text(if (route.demo) "Tokyo · Demo" else route.destination, style = MaterialTheme.typography.titleLarge)
                Text(route.dates, color = study.colors.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            }
            if (trip == shelf.active) Icon(Icons.Outlined.CheckCircle, "Current trip", tint = study.colors.primary)
        }
    }
}

@Composable
internal fun DateField(label: String, value: String, onDate: (String) -> Unit) {
    var show by rememberSaveable { mutableStateOf(false) }
    val date = value.asDate()
    OutlinedTextField(value, { onDate(it.take(10)) }, Modifier.fillMaxWidth().testTag(label), singleLine = true,
        label = { Text(label) }, placeholder = { Text("YYYY-MM-DD") }, isError = value.length == 10 && date == null,
        trailingIcon = { IconButton({ show = true }) { Icon(Icons.Outlined.DateRange, "Pick $label") } })
    if (show) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli())
        DatePickerDialog(onDismissRequest = { show = false }, confirmButton = {
            TextButton({
                state.selectedDateMillis?.let { onDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
                show = false
            }, enabled = state.selectedDateMillis != null) { Text("Set date") }
        }, dismissButton = { TextButton({ show = false }) { Text("Cancel") } }) { DatePicker(state) }
    }
}

@Composable
internal fun ZoneField(zone: String, label: String, change: (String) -> Unit) {
    val matches = if (zone in tripZones) emptyList() else tripZones.filter {
        it.contains(zone.trim().replace(' ', '_'), ignoreCase = true)
    }.take(4)
    OutlinedTextField(zone, { change(it.take(64)) }, Modifier.fillMaxWidth().testTag("zone"), singleLine = true,
        label = { Text(label) }, isError = matches.isEmpty() && zone !in tripZones,
        trailingIcon = { IconButton({ change("") }) { Icon(Icons.Outlined.Clear, "Clear time zone") } },
        supportingText = { Text(if (zone in tripZones) "Local time in this zone" else "Type a city such as Rome, or UTC") })
    if (matches.isNotEmpty()) Column {
        matches.forEach { id -> TextButton({ change(id) }, Modifier.heightIn(min = 48.dp)) { Text(id) } }
    }
}

@Composable
internal fun TripEditor(existing: Trip?, remove: () -> Unit, save: (Trip) -> Unit) {
    var draft by rememberSerializable {
        val today = LocalDate.now().toString()
        val deviceZone = ZoneId.systemDefault().id.takeIf { it in tripZones } ?: "UTC"
        mutableStateOf(existing ?: Trip(Itinerary("viaggio/2", "", today, today, deviceZone, emptyList())))
    }
    val route = draft.itinerary
    OutlinedTextField(route.destination, {
        draft = draft.copy(itinerary = route.copy(destination = it.take(80)), place = null)
    }, Modifier.fillMaxWidth().testTag("destination"), label = { Text("Destination") }, singleLine = true)
    if (draft.place == null) FindCity(route.destination) {
        draft = draft.copy(itinerary = route.copy(zone = it.zone), place = it)
    } else TextButton({ draft = draft.copy(place = null) }) { Text("${draft.place?.name} · Change city") }
    ZoneField(route.zone, "Default time zone") {
        draft = draft.copy(itinerary = route.copy(zone = it), place = null)
    }
    DateField("First day", route.start) {
        val end = if (it.asDate() != null && it > route.end) it else route.end
        draft = draft.copy(itinerary = route.copy(start = it, end = end))
    }
    DateField("Last day", route.end) { draft = draft.copy(itinerary = route.copy(end = it)) }
    when {
        route.start.asDate() == null || route.end.asDate() == null -> Text("Use YYYY-MM-DD between 1900 and 2100.")
        route.start > route.end -> Text("The trip must end on or after its first day.")
        route.plans.any { it.iso !in route.start..route.end } -> Text("Keep all saved bookings within the trip dates.")
        existing != null && existing.itinerary.zone != route.zone -> Text("Existing bookings keep their time zones.")
    }
    Text("Trip cover", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(false, true).forEach { painter ->
            val selected = draft.painter == painter
            Column(Modifier.weight(1f).selectable(selected, role = Role.RadioButton) { draft = draft.copy(painter = painter) }) {
                Image(painterResource(route.art(painter)), null, Modifier.fillMaxWidth().aspectRatio(16 / 9f)
                    .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary) else Modifier))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected, null, Modifier.padding(vertical = 10.dp, horizontal = 6.dp))
                    Text(if (painter) "Painter" else "Nano Banana 3", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
    Primary(if (existing == null) "Create trip" else "Save trip", route.valid) {
        save(draft.copy(itinerary = route.copy(destination = route.destination.trim())))
    }
    if (existing != null) TextButton(remove) { Text("Delete trip", color = MaterialTheme.colorScheme.error) }
}
