package dev.viaggio

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class TravelPlan(val id: String, val name: String, val bookings: List<Stop>) {
    fun json() = JSONObject().put("id", id).put("name", name).put("bookings",
        JSONArray(bookings.map { it.publicFields().put("note", it.note) }))
}
fun Context.library(): List<TravelPlan> {
    val array = JSONArray(tripPrefs.getString("library", "[]"))
    return List(array.length()) {
        val row = array.getJSONObject(it)
        TravelPlan(row.getString("id"), row.getString("name"), parseStops(row.getJSONArray("bookings")))
    }
}

private val dateFormat = DateTimeFormatter.ofPattern("EEE, d MMM yyyy")
@Composable
fun MyTrips(model: TripModel) {
    var create by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var deleting by remember { mutableStateOf<TravelPlan?>(null) }
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.widthIn(max = 760.dp).fillMaxWidth(), contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("My trips", Modifier.weight(1f), style = type.displaySmall, fontWeight = FontWeight.Bold)
                    StyleButton()
                }
                Text("Choose a trip to see its plans and add bookings.", style = type.bodyLarge)
            }
            item {
                Button({ create = true }, Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Icon(Icons.Rounded.Add, null)
                    Text("Create a trip", Modifier.padding(start = 8.dp))
                }
            }
            items(listOf(TravelPlan("", "Tokyo", baseTrip)) + model.library, key = { "trip-" + it.id }) { plan ->
                val sample = plan.id.isEmpty()
                val current = model.tripId == plan.id
                val count = plan.bookings.size
                Surface(onClick = { model.activate(plan.id) }, shape = RoundedCornerShape(24.dp),
                    color = if (current) colors.primaryContainer else colors.surfaceContainerHigh) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (sample) Image(painterResource(R.drawable.o_hanami), null, Modifier.size(68.dp))
                        else DestinationThumbnail(plan)
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            if (current) Text("Current trip", style = type.labelLarge)
                            Text(plan.name, style = type.headlineSmall, fontWeight = FontWeight.Bold)
                            Text(if (sample) "Demo · 18–26 May 2027" else when(count){
                                0 -> "Add your first booking"
                                1 -> "1 booking"
                                else -> "$count bookings"
                            })
                        }
                        if (!sample) IconButton({ deleting = plan }) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete ${plan.name}")
                        }
                    }
                }
            }
            item {
                Text("Tokyo has a simulated flight, a Home widget and a Live Update. New trips start empty and stay on this device until you share them.",
                    color = colors.onSurfaceVariant, style = type.bodyMedium)
            }
        }
    }
    if (create) AlertDialog(
        onDismissRequest = { create = false },
        title = { Text("Where to?") },
        text = { OutlinedTextField(name, { name = it.take(60) }, singleLine = true,
            label = { Text("Trip name") }, placeholder = { Text("Lisbon in spring") }) },
        confirmButton = { TextButton({ model.createTrip(name); create = false; name = "" },
            enabled = name.isNotBlank()) { Text("Create trip") } },
        dismissButton = { TextButton({ create = false }) { Text("Cancel") } }
    )
    deleting?.let { plan ->
        AlertDialog(onDismissRequest = { deleting = null },
            title = { Text("Delete ${plan.name}?") },
            text = { Text("This removes all its bookings and private notes from this device. Shared copies stay available until they expire.") },
            confirmButton = { TextButton({ model.deleteTrip(plan.id); deleting = null }) { Text("Delete trip") } },
            dismissButton = { TextButton({ deleting = null }) { Text("Cancel") } })
    }
}

@Composable
fun PersonalAgenda(journey: Journey, model: TripModel) {
    val plan = model.current ?: return
    val rows = model.stops
    val today = journey.page == Page.Today
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    val zone = rememberDestinationZone(plan.id) ?: java.time.ZoneId.systemDefault()
    val now = java.time.LocalDateTime.now(zone)
    val next = rows.firstOrNull { it.day().atTime(java.time.LocalTime.parse(it.time)) >= now }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(Modifier.widthIn(max = 780.dp).fillMaxWidth(), contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (today) "Today" else "Itinerary", Modifier.weight(1f), style = type.titleLarge)
                    StyleButton()
                }
                Text(plan.name, style = type.displaySmall, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                if (today) {
                    DestinationCover(plan,model.style)
                    Spacer(Modifier.height(12.dp))
                    val subtitle = when {
                        rows.isEmpty() -> "Start with a flight, stay, train or parking."
                        next == null -> "Trip complete · ${rows.size} bookings"
                        else -> "Coming up · ${next.day().format(dateFormat)}"
                    }
                    Text(subtitle, style = type.titleMedium)
                }
            }
            item {
                FilledTonalButton(journey::add, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                    Icon(Icons.Rounded.Add, null)
                    Text("Add booking", Modifier.padding(start = 8.dp))
                }
            }
            val visible = if (today && next != null) rows.dropWhile { it != next }.takeWhile { it.date == next.date } else rows
            for ((day, legs) in visible.groupBy { it.day() }) {
                if (!today || next == null) item { Text(day.format(dateFormat), style = type.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
                items(legs) { leg ->
                    Surface(onClick = { journey.open(leg) }, shape = RoundedCornerShape(20.dp), color = colors.surfaceContainerHigh) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(leg.time, style = type.titleLarge, fontWeight = FontWeight.Bold)
                            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                Text(leg.kind, style = type.labelLarge)
                                Text(leg.title, style = type.titleMedium)
                            }
                            Icon(Icons.Rounded.ChevronRight, null)
                        }
                    }
                }
            }
            if (today) item { OutlinedButton(journey::plan, Modifier.fillMaxWidth()) { Text("View itinerary") } }
            item { DestinationGuide(plan) }
        }
    }
}
