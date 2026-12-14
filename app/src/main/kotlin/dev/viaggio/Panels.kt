@file:OptIn(ExperimentalMaterial3Api::class)

package dev.viaggio

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

enum class Page {
    Closed, Add, Mail, Review, New, Details, Edit, Remove, Share, Gate, Follow, Merge, Link,
    Trips, NewTrip, EditTrip, DeleteTrip, ImportTrip,
}

@Serializable
data class Panel(
    val page: Page = Page.Closed,
    val plan: Plan? = null,
    val incoming: List<Plan> = emptyList(),
    val fromLink: Boolean = false,
    val file: Itinerary? = null,
) {
    companion object {
        fun edit(plan: Plan, imported: Boolean) = Panel(if (imported) Page.Review else Page.Edit, plan)
    }
}

@Composable
internal fun TripPanel(
    study: Study, panel: Panel, shelf: Shelf, show: (Panel) -> Unit,
    update: (Shelf, String) -> Unit, message: (String) -> Unit,
) {
    if (panel.page == Page.Closed) return
    val active = shelf.active
    val trip = active.itinerary
    val plans = trip.plans
    fun save(items: List<Plan>, note: String) {
        update(shelf.open(active.copy(itinerary = trip.copy(plans = items.inOrder()))), note)
    }
    val dismiss = { show(Panel()) }
    val p = panel.plan
    val context = LocalContext.current
    val shape = when (study.family) {
        Family.Organic -> RoundedCornerShape(42.dp, 42.dp)
        Family.Type -> RoundedCornerShape(6.dp, 6.dp)
        Family.Retro -> RoundedCornerShape(16.dp, 16.dp)
    }
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded)),
        containerColor = study.colors.surface,
        contentColor = study.colors.onSurface,
        shape = shape,
    ) {
        key(panel.page, panel.plan) {
            Column(Modifier.fillMaxWidth().onPreviewKeyEvent { event ->
                if (event.key == Key.Escape && event.type == KeyEventType.KeyUp) {
                    dismiss()
                    true
                } else false
            }.imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp).padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                val title = when (panel.page) {
                    Page.Closed -> return@Column
                    Page.Trips -> "My trips"
                    Page.NewTrip -> "New trip"
                    Page.EditTrip -> "Edit trip"
                    Page.DeleteTrip -> "Delete trip?"
                    Page.ImportTrip -> "Import trip"
                    Page.Add -> "Add to ${trip.destination}"
                    Page.Mail -> "From email"
                    Page.New -> "New plan"
                    Page.Review -> "Check details"
                    Page.Edit -> "Edit plan"
                    Page.Remove -> "Remove plan?"
                    Page.Details -> p!!.title
                    Page.Share -> "Share ${trip.destination}"
                    Page.Gate -> "ANA NH 208"
                    Page.Follow -> "Following NH 208"
                    Page.Link -> "Open trip link"
                    Page.Merge -> "Import plans"
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f), fontFamily = study.display, fontSize = 30.sp, lineHeight = 36.sp)
                    IconButton(dismiss) { Icon(Icons.Outlined.Close, "Close") }
                }
                when (panel.page) {
                    Page.Closed -> Unit
                    Page.Trips -> {
                        Primary("New trip") { show(Panel(Page.NewTrip)) }
                        OpenFile(trip, show)
                        HorizontalDivider()
                        TripList(study, shelf) { update(shelf.open(it), "") }
                    }
                    Page.NewTrip, Page.EditTrip -> {
                        TripEditor(active.takeIf { panel.page == Page.EditTrip }, { show(Panel(Page.DeleteTrip)) }) {
                            update(shelf.open(it), "")
                        }
                    }
                    Page.DeleteTrip -> {
                        Text("Remove ${trip.destination} and its bookings from this device? This won’t cancel any reservations.")
                        Primary("Delete") { update(shelf.removeActive(), "Trip deleted") }
                        TextButton(dismiss) { Text("Keep trip") }
                    }
                    Page.ImportTrip -> {
                        val file = panel.file!!
                        Text("${file.destination} · ${file.dates}\n${file.zone}", style = MaterialTheme.typography.titleMedium)
                        val match = shelf.trips.firstOrNull { it.itinerary.copy(plans = emptyList()) == file.copy(plans = emptyList()) }
                        val existing = match?.itinerary?.plans.orEmpty()
                        val fresh = file.plans - existing.map { it.copy(reference = "") }.toSet()
                        when {
                            match != null && fresh.isEmpty() -> Text("This trip is already saved. No new plans.")
                            existing.size + fresh.size > 100 -> Text("These plans would exceed the 100-plan limit.")
                            else -> {
                                Text(if (match == null) "Save a separate trip on this device."
                                    else "Add only new plans to the matching trip. Keep your saved references.")
                                fresh.forEach { Text("${it.iso} · ${it.time} ${it.zone}\n${it.title} · ${it.detail}") }
                                Primary(if (match == null) "Import trip" else "Merge plans") {
                                    val target = match ?: Trip(file)
                                    update(shelf.open(target.copy(itinerary = file.copy(plans = (existing + fresh).inOrder()))), "")
                                }
                            }
                        }
                    }
                    Page.Add -> {
                        Text("Enter manually", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Kind.entries.forEachIndexed { i, kind ->
                                val icon = when (kind) {
                                    Kind.Flight -> Icons.Outlined.FlightTakeoff
                                    Kind.Train -> Icons.Outlined.Train
                                    Kind.Hotel -> Icons.Outlined.Hotel
                                    Kind.Parking -> Icons.Outlined.LocalParking
                                }
                                val ticket = when (study.family) {
                                    Family.Organic -> if (i % 2 == 0) RoundedCornerShape(32.dp, 14.dp, 32.dp, 14.dp)
                                        else RoundedCornerShape(14.dp, 32.dp, 14.dp, 32.dp)
                                    Family.Retro -> RoundedCornerShape(10.dp)
                                    Family.Type -> RoundedCornerShape(2.dp)
                                }
                                Surface(
                                    onClick = {
                                        val date = if (trip.demo) "2027-05-15" else trip.start
                                        show(Panel(Page.New, Plan(kind, "", "", date, "", trip.zone)))
                                    },
                                    shape = ticket, color = study.colors.surfaceContainerHigh,
                                    modifier = Modifier.widthIn(min = 72.dp).weight(1f),
                                ) {
                                    Column(Modifier.padding(vertical = 16.dp, horizontal = 3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(icon, null, Modifier.size(32.dp), tint = study.colors.primary)
                                        Text(kind.name, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                        HorizontalDivider(Modifier.padding(top = 8.dp))
                        Action(Icons.Outlined.MailOutline, "From email", "Paste a confirmation or try a sample") { show(Panel(Page.Mail)) }
                        if (trip.demo) Action(Icons.Outlined.Link, "Open trip link", "Paste a Viaggio review link") { show(Panel(Page.Link)) }
                        OpenFile(trip, show)
                    }
                    Page.Mail -> {
                        var mail by rememberSaveable { mutableStateOf("") }
                        Text("You can also share selected text from your mail app directly to Viaggio.")
                        OutlinedTextField(mail, { mail = it.take(16_384) }, Modifier.fillMaxWidth(),
                            label = { Text("Booking confirmation") }, minLines = 4, maxLines = 8)
                        TextButton({ mail = if (trip.demo) "Parking: P3 Long Stay\nLocation: Malpensa T1\n14 May 12:15\nReference: PK-841"
                            else "Hotel: Grand Hotel\nLocation: ${trip.destination}\n${trip.start} 15:00\nReference: SAMPLE" }) {
                            Text("Use sample email")
                        }
                        Primary("Review details", mail.isNotBlank()) { show(Panel.edit(reviewEmail(mail, trip), true)) }
                    }
                    Page.Link -> {
                        val scope = rememberCoroutineScope()
                        // Keep the invite out of saved state and the serialized panel.
                        var link by remember { mutableStateOf("") }
                        var loading by remember { mutableStateOf(false) }
                        var error by remember { mutableStateOf<String?>(null) }
                        Text("Paste a link you trust. Viaggio will download plans for review without sending yours.")
                        OutlinedTextField(link, { link = it; error = null }, Modifier.fillMaxWidth(),
                            label = { Text("Review link") }, singleLine = true, enabled = !loading,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), isError = error != null)
                        error?.let {
                            Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
                        }
                        Primary(if (loading) "Loading plans…" else "Review plans", !loading && link.isNotBlank()) {
                            val endpoint = tripEndpoint(link)
                            if (endpoint == null) {
                                error = "Paste an HTTPS Viaggio review link or its API link."
                            } else {
                                error = null
                                loading = true
                                scope.launch {
                                    val incoming = withContext(Dispatchers.IO) { fetchTrip(endpoint) }
                                    loading = false
                                    if (incoming == null) error = "Couldn’t load plans. Check the link and your connection, then try again."
                                    else show(Panel(Page.Merge, incoming = incoming, fromLink = true))
                                }
                            }
                        }
                    }
                    Page.Merge -> {
                        val existing = plans.map { it.copy(reference = "") }
                        val fresh = panel.incoming - existing.toSet()
                        if (fresh.isEmpty()) Text("All these plans are already in your trip.")
                        else if (plans.size + fresh.size > 100) Text("These plans would exceed the 100-plan limit.")
                        else {
                            Text("Only new plans will be added. Existing plans stay on this device.")
                            fresh.forEach { Text("${it.date} · ${it.time} · ${it.title}\n${it.detail}") }
                            Primary("Add to trip") { save(plans + fresh, if (panel.fromLink) "Plans imported" else "Trip file imported") }
                        }
                    }
                    Page.New, Page.Edit, Page.Review -> PlanEditor(panel, trip, ::save)
                    Page.Details -> {
                        Text("${p!!.kind} · ${p.date} · ${p.time}", style = MaterialTheme.typography.titleMedium)
                        if (!trip.demo) Text("${p.iso} · ${p.zone}")
                        if (p.detail.isNotBlank()) Text(p.detail)
                        if (p.reference.isNotBlank()) Text("Booking reference: ${p.reference}")
                        if (!trip.demo && p.kind == Kind.Flight) FlightLookup(p.title, p.iso, p.detail)
                        BookingActions(p)
                        Primary("Edit plan") { show(Panel.edit(p, false)) }
                        TextButton({ show(Panel(Page.Remove, p)) }) { Text("Remove from trip") }
                    }
                    Page.Remove -> {
                        Text("Remove ${p!!.title} on ${p.date} from ${trip.destination}? This won’t cancel your booking.")
                        Primary("Remove") { save(plans - p, "Plan removed") }
                        TextButton({ show(Panel(Page.Details, p)) }) { Text("Keep plan") }
                    }
                    Page.Share -> SharePanel(study, active, dismiss, message)
                    Page.Gate -> {
                        Text("Milan MXP → Tokyo HND   ·   14 May", style = MaterialTheme.typography.titleMedium)
                        Surface(shape = MaterialTheme.shapes.extraLarge, color = study.colors.primary) {
                            Column(Modifier.fillMaxWidth().padding(24.dp)) {
                                Text("Terminal 1   /   Gate changed from B12")
                                Text("B24", fontFamily = study.display, fontSize = 86.sp, lineHeight = 106.sp)
                                Text("Boarding 13:35   ·   In 10 min", style = MaterialTheme.typography.titleLarge)
                            }
                        }
                        Text("Seat 18A   ·   Economy   ·   Departs 14:15", style = MaterialTheme.typography.titleMedium)
                        Text("Sample flight · Local time in Milan is 13:25")
                        BookingActions()
                    }
                    Page.Follow -> {
                        val permission = rememberLauncherForActivityResult(RequestPermission()) { granted ->
                            if (granted) updateFlight(context, true)
                            else message("System notifications are off. Follow the flight in Viaggio.")
                            dismiss()
                        }
                        Text("Gate B24   /   Boards in 10 min", style = MaterialTheme.typography.titleMedium,
                            color = study.colors.primary)
                        Text("This flight is simulated. Where else would you like to see it?")
                        Action(Icons.Outlined.Notifications, "Show live update", "On your lock screen and in notifications") {
                            if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            else { updateFlight(context, true); dismiss() }
                        }
                        Action(Icons.Outlined.Widgets, "Pin flight widget", "Switch between times and seat details") {
                            if (!pinFlight(context)) message("Add Viaggio from your launcher’s widget picker")
                            dismiss()
                        }
                        BookingActions()
                        TextButton(dismiss, Modifier.fillMaxWidth()) { Text("Keep in app") }
                    }
                }
            }
        }
    }
}

@Composable
private fun OpenFile(trip: Itinerary, show: (Panel) -> Unit) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var error by remember { mutableStateOf<String?>(null) }
    val openFile = rememberLauncherForActivityResult(OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val raw = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.use { it.readSnapshot() }
                } catch (_: IOException) { null } catch (_: SecurityException) { null }
            }
            val personal = raw?.let(::importPersonal)
            val legacy = if (personal == null) raw?.let(::importTrip) else null
            when {
                personal != null -> show(Panel(Page.ImportTrip, file = personal))
                legacy == null -> error = "Choose a valid Viaggio JSON file up to 128 KB."
                !trip.demo -> error = "Open the Tokyo demo to import this older file."
                else -> show(Panel(Page.Merge, incoming = legacy))
            }
        }
    }
    Action(Icons.Outlined.FileOpen, "Open trip file", "From another device or the local API") {
        openFile.launch(arrayOf("application/json", "text/plain"))
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
}

@Composable
private fun PlanEditor(panel: Panel, trip: Itinerary, save: (List<Plan>, String) -> Unit) {
    val plans = trip.plans
    val editing = panel.page == Page.Edit
    var draft by rememberSerializable { mutableStateOf(panel.plan!!) }
    if (panel.page == Page.Review) Text("Check the date and local time for ${trip.destination}. Only these fields will be saved.")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Kind.entries.forEach { kind ->
            FilterChip(draft.kind == kind, { draft = draft.copy(kind = kind) }, { Text(kind.name) })
        }
    }
    OutlinedTextField(draft.title, { draft = draft.copy(title = it.take(80)) },
        Modifier.fillMaxWidth().testTag("planTitle"), label = { Text("Name or number") }, singleLine = true)
    if (!trip.demo) {
        DateField("Booking date", draft.iso) { draft = draft.copy(iso = it) }
        if (draft.iso.asDate() == null || draft.iso !in trip.start..trip.end) Text("Choose a date within ${trip.dates}.")
        ZoneField(draft.zone, if (draft.kind == Kind.Flight || draft.kind == Kind.Train) "Departure time zone" else "Time zone") {
            draft = draft.copy(zone = it)
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (trip.demo) {
            val day = draft.iso.removePrefix("2027-05-").takeIf { it.length <= 2 }.orEmpty()
            OutlinedTextField(day, {
                val iso = "2027-05-${it.filter(Char::isDigit).take(2)}"
                draft = draft.copy(iso = iso, zone = demoZone(iso))
            }, Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                label = { Text("May 2027") }, supportingText = { Text("Day 14–21") },
                isError = day.isNotEmpty() && day.toIntOrNull() !in 14..21, singleLine = true)
        }
        OutlinedTextField(draft.time, { draft = draft.copy(time = it.take(5)) },
            Modifier.weight(1f).testTag("time"), label = { Text("Local time") }, singleLine = true,
            isError = draft.time.length == 5 && !draft.validTime,
            supportingText = { Text("HH:mm · 24h") })
    }
    OutlinedTextField(draft.detail, { draft = draft.copy(detail = it.take(120)) },
        Modifier.fillMaxWidth(), label = { Text("Route or location (optional)") }, singleLine = true)
    OutlinedTextField(draft.reference, { draft = draft.copy(reference = it.take(40)) },
        Modifier.fillMaxWidth(), label = { Text("Private reference (optional)") }, singleLine = true)
    val other = if (editing) plans - panel.plan!! else plans
    val ready = draft.copy(title = draft.title.trim(), detail = draft.detail.trim())
    val duplicate = other.any { it.copy(reference = "") == ready.copy(reference = "") }
    if (duplicate) Text("This plan is already in ${trip.destination}.")
    if (ready.iso.asDate() != null && ready.validTime && ready.zone in tripZones &&
        (ready.start.toLocalTime().toString() != ready.time || ready.start.toLocalDate().toString() != ready.iso)) {
        Text("This local time doesn’t exist because the clocks change. Check the time and zone.")
    }
    if (other.size >= 100) Text("Remove a plan first. This trip holds up to 100 plans.")
    Primary(if (editing) "Save changes" else "Add to trip", ready.validFor(trip) && !duplicate && other.size < 100) {
        save(other + ready, if (editing) "Plan updated" else "${ready.title} added to ${trip.destination}")
    }
}

private enum class Copy(val label: String) { Trip("Whole trip"), Flight("Flight only"), Art("Postcard") }

@Composable
private fun SharePanel(study: Study, active: Trip, dismiss: () -> Unit, message: (String) -> Unit) {
    val trip = active.itinerary
    var copy by rememberSaveable { mutableStateOf(Copy.Trip) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val export = rememberLauncherForActivityResult(CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val success = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(trip.export()) } != null
                } catch (_: IOException) { false }
            }
            dismiss()
            message(if (success) "Trip file saved" else "Couldn’t save. Choose another location.")
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Copy.entries.forEach { option ->
            if (option == Copy.Flight && !trip.demo && trip.plans.none { it.kind == Kind.Flight }) return@forEach
            FilterChip(copy == option, { copy = option }, {
                Text(if (option == Copy.Flight && !trip.demo) "Flights only" else option.label)
            })
        }
    }
    if (copy == Copy.Art) {
        Postcard(study, active.takeUnless { trip.demo })
        return
    }
    val text = trip.summary(copy == Copy.Flight)
    val preview = buildAnnotatedString {
        val heading = SpanStyle(color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
        text.lines().forEachIndexed { index, line ->
            if (index > 0) append('\n')
            if (index == 0 || line.firstOrNull()?.isDigit() == true) withStyle(heading) { append(line) }
            else append(line)
        }
    }
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Text(preview, Modifier.fillMaxWidth().padding(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.Lock, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
        Text(if (trip.demo) "Your seat and booking references stay private."
            else "Private references stay here. Check names and notes before sharing.", style = MaterialTheme.typography.bodyMedium)
    }
    Primary("Share a copy") {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, null))
    }
    if (copy == Copy.Flight && trip.demo) BookingActions()
    if (copy == Copy.Trip && (!trip.demo || trip.plans.isNotEmpty())) TextButton({
        export.launch(if (trip.demo) "Tokyo.json" else "Viaggio-${trip.start}.json")
    }, Modifier.fillMaxWidth()) {
        Text("Save Viaggio trip file")
    }
}

@Composable
private fun BookingActions(plan: Plan? = null) {
    val context = LocalContext.current
    var error by remember { mutableStateOf<String?>(null) }
    fun open(intent: Intent, app: String) {
        error = try {
            context.startActivity(intent)
            null
        } catch (_: ActivityNotFoundException) {
            "No $app app is available on this device."
        } catch (_: SecurityException) {
            "This device doesn’t allow opening the $app app."
        }
    }
    if (plan == null) {
        Action(Icons.Outlined.Event, "Add to calendar", "Review flight NH 208 before saving") {
            open(flightCalendarIntent(), "calendar")
        }
    } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AssistChip({ open(plan.calendarIntent(), "calendar") }, { Text("Add to calendar") },
                leadingIcon = { Icon(Icons.Outlined.Event, null, Modifier.size(AssistChipDefaults.IconSize)) })
            plan.mapLocation?.let { location ->
                AssistChip({ open(mapIntent(location), "maps") }, { Text("Open in Maps") },
                    leadingIcon = { Icon(Icons.Outlined.Place, null, Modifier.size(AssistChipDefaults.IconSize)) })
            }
        }
    }
    error?.let {
        Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
internal fun Primary(text: String, enabled: Boolean = true, click: () -> Unit) {
    Button(click, Modifier.fillMaxWidth().heightIn(min = 54.dp), enabled = enabled) { Text(text) }
}

@Composable
private fun Action(icon: ImageVector, title: String, subtitle: String, click: () -> Unit) {
    Surface(click, color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(16.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(icon, null, Modifier.size(48.dp).background(MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.shapes.large).padding(12.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.Outlined.ChevronRight, null)
        }
    }
}
