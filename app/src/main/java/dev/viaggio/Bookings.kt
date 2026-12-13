@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
package dev.viaggio

import java.time.LocalDate
import java.time.Instant
import java.time.ZoneOffset
import java.time.ZoneId
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ForwardToInbox
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun Form(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 620.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            content = content
        )
    }
}

@Composable
private fun Action(text: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick, Modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = enabled) {
        Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun AddBooking(model: TripModel, message: (String) -> Unit) {
    if (model.loading) {
        Form {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text("Reading the confirmation on this device…")
            TextButton(model::back) { Text("Cancel") }
        }
        return
    }
    val editing = model.editing
    var guidance by rememberSaveable { mutableStateOf(model.importHint) }
    var source by rememberSaveable { mutableStateOf(model.incoming) }
    var reviewing by rememberSaveable { mutableStateOf(source.isNotBlank()) }
    var importing by rememberSaveable { mutableStateOf(false) }
    Form {
        if (guidance.isNotBlank()) Notice(guidance)
        if (importing) {
            Text("From a confirmation", style = MaterialTheme.typography.headlineMedium)
            Text("Paste a confirmation or share text, a calendar event or an email file to Viaggio. Review one booking at a time.")
            OutlinedTextField(source, { source = it.take(12000) }, label = { Text("Confirmation text") },
                minLines = 4, maxLines = 9, modifier = Modifier.fillMaxWidth())
            if (model.demo) TextButton(onClick = { source = example }) { Text("Use sample train email") }
            if (model.demo) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((label, sample) in listOf(
                    "Flight" to "Flight confirmation\nTokyo to Sapporo\n22 May 2027, 08:15",
                    "Hotel" to "Hotel confirmation\nKamakura Guesthouse\n20 May 2027, 16:00",
                    "Parking" to "Parking confirmation\nHaneda P3\n26 May 2027, 10:30"
                )) {
                    SuggestionChip(onClick = { source = sample }, label = { Text(label) })
                }
            }
            Action("Review details", {
                val parsed = prepareConfirmation(source)
                guidance = parsed.notice
                if (parsed.text.isNotBlank()) {
                    source = parsed.text
                    importing = false
                    reviewing = true
                }
            }, source.isNotBlank())
            TextButton(onClick = { importing = false; source = "" }) { Text("Enter manually") }
            return@Form
        }
        val draft = remember(source, editing, model.demo) { editing ?: extractBooking(source, custom = !model.demo) }
        var kind by rememberSaveable(source) { mutableStateOf(if (reviewing || editing != null) draft.kind else "Flight") }
        var title by rememberSaveable(source) { mutableStateOf(draft.title) }
        var date by rememberSaveable(source) { mutableStateOf(if (reviewing || editing != null) draft.date else if (model.demo) "19 May" else LocalDate.now().toString()) }
        var time by rememberSaveable(source) { mutableStateOf(draft.time) }
        var note by rememberSaveable(source) { mutableStateOf(draft.note) }
        val place = rememberDestinationZone(model.tripId)
        var zone by rememberSaveable(source, model.tripId) {
            mutableStateOf(if (model.demo) "" else draft.zoneId.ifBlank { (place ?: ZoneId.systemDefault()).id })
        }
        val stop = Stop(kind, title.trim(), date, time.trim(), note.trim(), zone)
        val offsets = stop.localOffsets()
        val duplicate = model.stops.any { it != editing && it.sameBooking(stop) }
        if (editing != null) {
            Text("Update this booking in ${model.destination}. Shared copies keep the original details.")
        } else if (!reviewing) {
            OutlinedButton(onClick = { importing = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ForwardToInbox, null)
                Spacer(Modifier.width(10.dp))
                Text("Import confirmation")
            }
            Text("Enter manually", style = MaterialTheme.typography.headlineSmall)
        } else {
            Text("Check the details", style = MaterialTheme.typography.headlineMedium)
            if (model.suggestionId != null) Text("Suggested by an assistant. Check against the original confirmation.")
            Text("Review the local date and time. Only the fields below will be saved.")
            DraftTrip(model, Confirmation(source, guidance))
            Card(Modifier.fillMaxWidth()) {
                var expanded by rememberSaveable(source) { mutableStateOf(false) }
                Text(if (expanded) source else source.take(300), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                if (source.length > 300) TextButton({ expanded = !expanded }, Modifier.padding(horizontal=12.dp)) {
                    Text(if (expanded) "Show less" else "Read full confirmation")
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            kinds.forEach { value ->
                FilterChip(selected = kind == value, onClick = { kind = value }, label = { Text(value) })
            }
        }
        OutlinedTextField(title, { title = it.take(80) }, label = { Text("Booking title") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        var selecting by rememberSaveable { mutableStateOf(false) }
        if (selecting && !model.demo) {
            val picker = rememberDatePickerState(initialSelectedDateMillis =
                date.asTripDate()?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(), yearRange = 1900..2199)
            DatePickerDialog(onDismissRequest = { selecting = false },
                confirmButton = { TextButton({
                    picker.selectedDateMillis?.let {
                        date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString()
                    }
                    selecting = false
                }, enabled = picker.selectedDateMillis != null) { Text("Set date") } },
                dismissButton = { TextButton({ selecting = false }) { Text("Cancel") } }) {
                DatePicker(state = picker)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { selecting = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(date.ifEmpty { "Date" })
                    Icon(Icons.Rounded.ArrowDropDown, null)
                }
                DropdownMenu(expanded = selecting && model.demo, onDismissRequest = { selecting = false }) {
                    dates.forEach { day ->
                        DropdownMenuItem(text = { Text(day) }, onClick = { date = day; selecting = false })
                    }
                }
            }
            OutlinedTextField(time, { time = it.take(5) }, label = { Text("Local time") },
                placeholder = { Text("09:16") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), modifier = Modifier.weight(1f))
        }
        if (model.demo) Text("Tokyo · 18–26 May 2027 · 24-hour time", style = MaterialTheme.typography.bodyMedium)
        else {
            BookingZone(zone, place) { zone = it }
            if (offsets?.isEmpty() == true) Text("The clock skips this time. Check the local time and time zone.", color = MaterialTheme.colorScheme.error)
            if (offsets != null && offsets.size > 1) Text("This hour occurs twice. Using the first occurrence (UTC${offsets.first()}).")
        }
        if (reviewing && date.isBlank()) Text(if (model.demo) "Check the date or choose a personal trip above." else "Select a date for this booking.")
        OutlinedTextField(note, { note = it.take(240) }, label = { Text("Private notes (optional)") },
            maxLines = 3, modifier = Modifier.fillMaxWidth())
        if (duplicate) Text("Already in your itinerary.", color = MaterialTheme.colorScheme.error)
        else if (time.length == 5 && !Regex("""(?:[01]\d|2[0-3]):[0-5]\d""").matches(time))
            Text("Use a time between 00:00 and 23:59.", color = MaterialTheme.colorScheme.error)
        Action(if (editing == null) "Save to itinerary" else "Save changes", {
            if (editing != null) {
                if (model.saveEdit(stop)) message("Updated ${stop.title}") else message("Check this booking and try again.")
            } else if (model.add(listOf(stop)) == 1) {
                model.acceptDraft()
                model.go(Page.Plan)
                message("Added ${stop.title}")
            }
        }, stop.valid && !duplicate && offsets?.isEmpty() != true)
    }
}

@Composable
private fun BookingZone(current: String, place: ZoneId?, select: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    OutlinedButton({ open = true }, Modifier.fillMaxWidth().heightIn(min = 50.dp)) {
        Icon(Icons.Rounded.Schedule, null)
        Text("Time zone · " + current.replace('_', ' '), Modifier.weight(1f).padding(horizontal = 10.dp))
        Icon(Icons.Rounded.ArrowDropDown, null)
    }
    if (!open) return
    var query by rememberSaveable { mutableStateOf("") }
    val zones = remember(place, current) {
        (listOfNotNull(current, place?.id, ZoneId.systemDefault().id, "UTC") +
            ZoneId.getAvailableZoneIds().sorted()).distinct()
    }
    val matches = remember(query, zones) {
        zones.filter { it.contains(query.trim().replace(' ', '_'), ignoreCase = true) }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = { open = false }) {
        Surface(shape = MaterialTheme.shapes.extraLarge) {
            Column(Modifier.fillMaxWidth().heightIn(max = 540.dp).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(query, { query = it }, singleLine = true,
                        label = { Text("Search time zones") }, modifier = Modifier.weight(1f))
                    IconButton({ open = false }) { Icon(Icons.Rounded.Close, "Cancel") }
                }
                if (matches.isEmpty()) Text("Try a region or city, such as Lisbon.", Modifier.padding(12.dp))
                key(query) {
                    LazyColumn(Modifier.weight(1f)) {
                        items(matches, key = { it }) { id ->
                            TextButton({ select(id); open = false }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                                Text(id.replace('_', ' '), Modifier.weight(1f))
                                if (id == current) Icon(Icons.Rounded.Check, "Selected")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Booking(model: TripModel, selected: Stop? = model.selected) {
    val item = selected ?: return
    if (item == baseTrip[3]) {
        val style = model.style
        val onPlan = { model.go(Page.Plan) }
        when (style / 4) {
            0 -> OrganicBooking(style, item, onPlan)
            1 -> TypeBooking(style - 4, item, onPlan)
            else -> RetroBooking(style - 8, item, onPlan)
        }
        return
    }
    var confirm by rememberSaveable(item) { mutableStateOf(false) }
    Form {
        Text(item.title, style = MaterialTheme.typography.headlineLarge)
        val plan = model.current
        if (model.style == 9 && plan != null && item.date.asTripDate() != null) {
            BookingTime(plan, item)
        } else {
            HorizontalDivider()
            Text("${item.date}  ·  ${item.time}", style = MaterialTheme.typography.headlineMedium)
            Text("Local time · Calendar uses ${item.eventZone(rememberDestinationZone(model.tripId)).id}", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (item.note.isNotEmpty()) Text(item.note, style = MaterialTheme.typography.bodyLarge)
        if (item.kind == "Flight") FlightLookup(item)
        if (!LocalPaired.current) Action("View itinerary", { model.go(Page.Plan) })
        if (item !in baseTrip) {
            OutlinedButton(onClick = { model.edit(item) }, Modifier.fillMaxWidth()) { Text("Edit booking") }
            TextButton(onClick = { confirm = true }) { Text("Remove booking") }
        }
    }
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        title = { Text("Remove ${item.title}?") },
        text = { Text("This removes it from the trip on this device.") },
        confirmButton = { TextButton(onClick = { model.remove(item) }) { Text("Remove") } },
        dismissButton = { TextButton(onClick = { confirm = false }) { Text("Cancel") } }
    )
}

@Composable
fun ShareTrip(model: TripModel, message: (String) -> Unit) {
    val context = LocalContext.current
    val item = model.sharedItem
    var notes by rememberSaveable(item, model.tripId) { mutableStateOf(false) }
    val preview = itinerary(if (item != null) listOf(item) else model.stops, model.changed, notes, model.current?.name)
    Form {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (item != null) "Share ${item.kind.lowercase()}" else "Share ${model.destination}", Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
            StyleButton()
        }
        Text("Send a snapshot. Later changes stay on this device.")
        Row(
            Modifier.fillMaxWidth().toggleable(notes, role = Role.Switch) { notes = it }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Lock, null)
            Text("Include private notes", Modifier.padding(horizontal = 12.dp).weight(1f))
            Switch(notes, onCheckedChange = null)
        }
        Action(if (item != null) "Share this booking" else "Share itinerary", {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, model.current?.name ?: "Tokyo · May 2027")
                putExtra(Intent.EXTRA_TEXT, preview)
            }
            context.startActivity(Intent.createChooser(send, "Share trip"))
        })
        if (item == null) key(model.tripId) { PairDevices(model, message) }
        if (item != null) TextButton(onClick = { model.go(Page.Share) }) { Text("Share full itinerary instead") }
        Card(Modifier.fillMaxWidth()) {
            Text("Message preview", Modifier.padding(18.dp, 16.dp, 18.dp, 0.dp),
                style = MaterialTheme.typography.titleMedium)
            Text(preview, Modifier.padding(18.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
