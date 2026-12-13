package dev.viaggio

import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.core.content.edit

@Composable
internal fun DraftTrip(model: TripModel, source: Confirmation) {
    var open by rememberSaveable(source.text,model.tripId) {
        mutableStateOf(model.demo && extractBooking(source.text).date.isBlank())
    }
    var name by rememberSaveable { mutableStateOf("") }
    val fixed = model.suggestionId != null
    if (fixed) Text("Save to ${model.destination}", style=MaterialTheme.typography.titleLarge)
    else OutlinedButton({ open = true }, Modifier.fillMaxWidth().heightIn(min=50.dp)) {
        Icon(Icons.Rounded.Luggage, null)
        Text(if (model.demo) "Tokyo demo · Choose trip" else "Save to ${model.destination}", Modifier.weight(1f).padding(horizontal=10.dp))
        Icon(Icons.Rounded.ArrowDropDown, null)
    }
    if (!open) return
    // A destination can change the date format. Reparse from the confirmation
    // only after a deliberate choice rather than carrying demo dates into a real trip.
    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("Where does this belong?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                Text(if (model.demo) "Create a trip or choose an existing one to keep this confirmation with your plans." else "Switching trips resets your edits to the original confirmation.")
                OutlinedTextField(name,{ name = it.take(60) },label={ Text("New trip name") },singleLine=true)
                for (plan in model.library) {
                    OutlinedButton({
                        open = false
                        if (plan.id != model.tripId) {
                            model.activate(plan.id)
                            model.review(source)
                        }
                    },Modifier.fillMaxWidth()) { Text(plan.name) }
                }
            }
        },
        confirmButton = { TextButton({
            open = false
            model.createTrip(name)
            model.review(source)
        },enabled=name.isNotBlank()) { Text("Create trip") } },
        dismissButton = { TextButton({ open=false }) { Text("Cancel") } }
    )
}

@Composable
internal fun rememberPending(): List<Suggestion> {
    val context = LocalContext.current
    var items by remember { mutableStateOf(context.suggestions()) }
    DisposableEffect(context) {
        val listener=SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if(key == reviewKey || key == null) items=context.suggestions()
        }
        context.tripPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { context.tripPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return items
}

@Composable
internal fun ReviewDraft(model: TripModel, item: Suggestion) {
    val plan = model.library.firstOrNull { it.id == item.trip } ?: return
    val context=LocalContext.current
    var discard by remember { mutableStateOf(false) }
    val draft = remember(item.id) { extractBooking(item.draft.text, true) }
    Surface(shape=MaterialTheme.shapes.medium,color=MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Review for ${plan.name}",style=MaterialTheme.typography.titleLarge)
            Text(draft.title.ifBlank { "Booking suggestion" },maxLines=2)
            FlowRow(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Button({
                    model.activate(plan.id)
                    model.review(item.draft,item.id)
                }) { Text("Review booking") }
                OutlinedButton({ discard = true }) { Text("Discard") }
            }
        }
    }
    if (discard) AlertDialog(
        onDismissRequest={ discard=false },
        title={ Text("Discard this suggestion?") },
        text={ Text("Your saved itinerary stays the same.") },
        confirmButton={ TextButton({ context.discardSuggestion(item.id); discard=false }) { Text("Discard draft") } },
        dismissButton={ TextButton({ discard=false }) { Text("Cancel") } }
    )
}

@Composable
internal fun TripSettings(plan: TravelPlan, delete: () -> Unit, close: () -> Unit) {
    val context = LocalContext.current
    val prefs = context.tripPrefs
    var enabled by remember(plan.id) { mutableStateOf(prefs.getString(assistantTarget,null) == plan.id) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest=close,
        title={ Text(plan.name) },
        text={
            Column(Modifier.verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(9.dp)) {
                Text("Home screen",style=MaterialTheme.typography.titleLarge)
                Text("The widget shows this trip’s name, booking titles and times. Tap the arrow to see later bookings.")
                if(PersonalWidget.canPin(context)) {
                    Button({
                        if (PersonalWidget.pin(context,plan.id)) close() else error=true
                    },Modifier.fillMaxWidth().heightIn(min=48.dp)) {
                        Icon(Icons.Rounded.Widgets,null)
                        Text("Pin trip widget",Modifier.padding(start=8.dp))
                    }
                } else Text("This launcher doesn’t support pinning widgets.")
                if(error) Text("Widget request failed. Try again on your home launcher.")
                HorizontalDivider()
                Text("AppFunctions",style=MaterialTheme.typography.titleLarge)
                if (Build.VERSION.SDK_INT >= 36) {
                    Text("Allow compatible assistants to suggest a booking for this trip and read its next booking type and local time. No titles or notes are returned.")
                    Text("Only one trip can be enabled. Review suggestions in Trips. Unreviewed drafts expire after seven days.")
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text(if(enabled) "Assistants allowed" else "Allow assistants",Modifier.weight(1f),fontWeight=FontWeight.Bold)
                        Switch(enabled, { allow ->
                            enabled=allow
                            prefs.edit { if(allow) putString(assistantTarget, plan.id) else remove(assistantTarget) }
                        },modifier=Modifier.semantics { contentDescription="Allow assistants for this trip" })
                    }
                } else Text("Requires Android 16 or later.")
                HorizontalDivider()
                TextButton(delete) { Text("Delete trip",color=MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton={ TextButton(close) { Text("Done") } }
    )
}
