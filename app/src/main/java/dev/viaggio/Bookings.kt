package dev.viaggio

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
    var source by rememberSaveable { mutableStateOf(model.incoming) }
    var reviewing by rememberSaveable { mutableStateOf(source.isNotBlank()) }
    var importing by rememberSaveable { mutableStateOf(false) }
    Form {
        if (importing) {
            Text("From a confirmation", style = MaterialTheme.typography.headlineMedium)
            Text("Paste a booking or share text from your email app to Viaggio. Extraction runs on this device.")
            OutlinedTextField(source, { source = it.take(12000) }, label = { Text("Confirmation text") },
                minLines = 4, maxLines = 9, modifier = Modifier.fillMaxWidth())
            TextButton(onClick = { source = example }) { Text("Use sample train email") }
            Action("Review details", { importing = false; reviewing = true }, source.isNotBlank())
            TextButton(onClick = { importing = false; source = "" }) { Text("Enter manually") }
            return@Form
        }
        val draft = remember(source) { extractBooking(source) }
        var kind by rememberSaveable(source) { mutableStateOf(if (reviewing) draft.kind else "Flight") }
        var title by rememberSaveable(source) { mutableStateOf(draft.title) }
        var date by rememberSaveable(source) { mutableStateOf(if (reviewing) draft.date else "19 May") }
        var time by rememberSaveable(source) { mutableStateOf(draft.time) }
        var note by rememberSaveable(source) { mutableStateOf("") }
        val stop = Stop(kind, title.trim(), date, time.trim(), note.trim())
        val duplicate = model.stops.any { it.sameBooking(stop) }
        if (!reviewing) {
            OutlinedButton(onClick = { importing = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ForwardToInbox, null)
                Spacer(Modifier.width(10.dp))
                Text("Import confirmation")
            }
            Text("Enter manually", style = MaterialTheme.typography.headlineSmall)
        } else {
            Text("Check the details", style = MaterialTheme.typography.headlineMedium)
            Text("Only the fields below will be saved. Check local time and date against the original.")
            Card(Modifier.fillMaxWidth()) {
                Text(source.take(400), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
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
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                OutlinedButton(onClick = { selecting = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(date.ifEmpty { "Date" })
                    Icon(Icons.Rounded.ArrowDropDown, null)
                }
                DropdownMenu(expanded = selecting, onDismissRequest = { selecting = false }) {
                    dates.forEach { day ->
                        DropdownMenuItem(text = { Text(day) }, onClick = { date = day; selecting = false })
                    }
                }
            }
            OutlinedTextField(time, { time = it.take(5) }, label = { Text("Local time") },
                placeholder = { Text("09:16") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), modifier = Modifier.weight(1f))
        }
        Text("Tokyo  ·  18–26 May 2027   /   24-hour time", style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(note, { note = it.take(240) }, label = { Text("Private notes (optional)") },
            maxLines = 3, modifier = Modifier.fillMaxWidth())
        if (duplicate) Text("Already in your itinerary.", color = MaterialTheme.colorScheme.error)
        else if (time.length == 5 && !Regex("""(?:[01]\d|2[0-3]):[0-5]\d""").matches(time))
            Text("Use a time between 00:00 and 23:59.", color = MaterialTheme.colorScheme.error)
        Action("Save to itinerary", {
            if (model.add(listOf(stop)) == 1) {
                model.go(Page.Plan)
                message("Added ${stop.title}")
            }
        }, stop.valid && !duplicate)
    }
}

@Composable
fun Booking(model: TripModel) {
    val item = model.selected ?: return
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
    var confirm by rememberSaveable { mutableStateOf(false) }
    Form {
        Text(item.title, style = MaterialTheme.typography.headlineLarge)
        HorizontalDivider()
        Text("${item.date}  ·  ${item.time}", style = MaterialTheme.typography.headlineMedium)
        Text("Local time   /   2027", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (item.note.isNotEmpty()) Text(item.note, style = MaterialTheme.typography.bodyLarge)
        Action("View itinerary", { model.go(Page.Plan) })
        if (item !in baseTrip) TextButton(onClick = { confirm = true }) { Text("Remove booking") }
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
    var notes by rememberSaveable(item) { mutableStateOf(false) }
    val preview = itinerary(if (item != null) listOf(item) else model.stops, model.changed, notes)
    Form {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (item != null) "Share ${item.kind.lowercase()}" else "Share Tokyo", Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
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
                putExtra(Intent.EXTRA_SUBJECT, "Tokyo · May 2027")
                putExtra(Intent.EXTRA_TEXT, preview)
            }
            context.startActivity(Intent.createChooser(send, "Share trip"))
        })
        if (item == null) PairDevices(model, message)
        if (item != null) TextButton(onClick = { model.go(Page.Share) }) { Text("Share full itinerary instead") }
        Card(Modifier.fillMaxWidth()) {
            Text("Message preview", Modifier.padding(18.dp, 16.dp, 18.dp, 0.dp),
                style = MaterialTheme.typography.titleMedium)
            Text(preview, Modifier.padding(18.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
