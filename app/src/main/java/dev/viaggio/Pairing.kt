package dev.viaggio

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class Snapshot(val bookings: List<Stop>, val changed: Boolean)

// Only the companion on this device's loopback interface can be reached.
// ADB reverse can bridge this endpoint to a PC for prototype sessions.
suspend fun exchange(key: String, send: List<Stop>?): Snapshot = withContext(Dispatchers.IO) {
    val endpoint = if (send == null) "trip" else "bookings"
    val api = URL("http://127.0.0.1:8714/v1/$endpoint").openConnection() as HttpURLConnection
    try {
        api.connectTimeout = 3000
        api.readTimeout = 4000
        api.instanceFollowRedirects = false
        api.setRequestProperty("Authorization", "Bearer $key")
        if (send != null) {
            api.doOutput = true
            api.setRequestProperty("Content-Type", "application/json")
            val payload = JSONObject().put("bookings", JSONArray(send.map { it.publicFields() }))
            api.outputStream.use { it.write(payload.toString().toByteArray()) }
        }
        check(api.responseCode == 200)
        val data = api.inputStream.bufferedReader().use { reader ->
            val buffer = CharArray(128 * 1024)
            var count = 0
            while (count < buffer.size) {
                val n = reader.read(buffer, count, buffer.size - count)
                if (n < 0) break
                count += n
            }
            require(count < buffer.size)
            JSONObject(String(buffer, 0, count))
        }
        require(data.getString("name") == "Tokyo" && data.getInt("year") == 2027)
        val gate = data.getJSONObject("flight").getString("gate")
        require(gate == "B12" || gate == "B18")
        Snapshot(parseStops(data.getJSONArray("bookings")), gate == "B18")
    } finally {
        api.disconnect()
    }
}

@Composable
fun PairDevices(model: TripModel, message: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var key by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var preview by remember { mutableStateOf<CloudTrip?>(null) }
    var ending by remember { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val token = model.keyFor()
    val scope = rememberCoroutineScope()
    val demo = model.demo
    val name = model.destination
    fun sync(action: String) {
        if (busy) return
        val rows = model.stops
        val id = model.tripId
        val gate = if (model.changed) "B18" else "B12"
        busy = true
        status = "Connecting…"
        preview = null
        scope.launch {
            try {
                if (action == "delete") {
                    requestTrip("session", token, delete = true)
                    model.pair("", id)
                    status = "Shared trip closed. Local bookings are still here."
                    return@launch
                }
                val result = when (action) {
                    "session" -> cloudTrip(action, "", payload(rows).put("name", name).put("demo", demo).put("gate", gate))
                    "bookings" -> cloudTrip(action, token, payload(rows))
                    "gate" -> cloudTrip(action, token, JSONObject().put("gate", gate))
                    else -> cloudTrip("trip", token.ifEmpty { key })
                }
                if (model.tripId != id) return@launch
                if (action == "session") {
                    model.pair(result.key)
                    status = "Ready. Send your trip key to the other device."
                } else {
                    val same = result.demo == demo && result.name == name
                    val additions = result.bookings.filter { item -> !same || rows.none { it.sameBooking(item) } }
                    preview = result.copy(bookings = additions)
                    status = when (action) {
                        "gate" -> "Gate sent to the shared trip."
                        "bookings" -> "Bookings sent. Existing copies stay in place."
                        else -> "Review the shared trip before applying it."
                    }
                }
            } catch (cancel: CancellationException) { throw cancel }
            catch (e: CloudFailure) {
                status = when(e.code) {
                    404, 401 -> "This key is invalid or expired. Check it or disconnect."
                    429 -> "Too many requests. Try again in a minute."
                    400, 413 -> "Check the details. Shared trips accept up to 200 bookings and 64 KiB."
                    else -> "Sharing is unavailable. Try again later."
                }
            } catch (_: Exception) { status = "Couldn’t connect. Check your connection and try again." }
            finally { busy = false }
        }
    }
    OutlinedButton({ open = !open }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Icon(Icons.Rounded.Devices, null)
        Spacer(Modifier.width(10.dp))
        Text(if (open) "Hide device sharing" else "Share between devices")
    }
    if (!open) return
    Text("Shared trip", style = MaterialTheme.typography.headlineSmall)
    Text("Use sample data only. Anyone with the key can read, add to or close this trip. Travel dates, times, titles and categories go to viaggio.seebs.biz for seven days. Private notes stay here.")
    if (token.isEmpty()) {
        Button({ sync("session") }, Modifier.fillMaxWidth(), enabled = !busy) { Text("Start sharing") }
        Text("Or join a trip", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(key, { key = it.trim().take(64); preview = null; status = "" },
            Modifier.fillMaxWidth(), enabled = !busy, singleLine = true,
            label = { Text("Trip key") }, visualTransformation = PasswordVisualTransformation())
        OutlinedButton({ sync("trip") }, Modifier.fillMaxWidth(), enabled = tripKey.matches(key) && !busy) {
            Text("Review shared trip")
        }
    } else {
        Text("Connected · $name", style = MaterialTheme.typography.titleMedium)
        if (demo) Text("Track NH 208 to follow shared gates automatically. In the background Android chooses when to check.")
        Text("Send adds bookings. Edits and deletions don’t replace earlier copies.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ sync("trip") }, enabled = !busy) { Text("Refresh") }
            OutlinedButton({ sync("bookings") }, enabled = !busy) { Text("Send bookings") }
            if (demo) OutlinedButton({ sync("gate") }, enabled = !busy) { Text("Send gate") }
            OutlinedButton({
                val clip = android.content.ClipData.newPlainText("Viaggio trip key", token)
                if (android.os.Build.VERSION.SDK_INT >= 33) {
                    clip.description.extras = android.os.PersistableBundle().apply {
                        putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE, true)
                    }
                }
                context.getSystemService(android.content.ClipboardManager::class.java).setPrimaryClip(clip)
                status = "Trip key copied."
            }) { Text("Copy trip key") }
            OutlinedButton({
                val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, token)
                }
                context.startActivity(android.content.Intent.createChooser(send, "Send trip key"))
            }) { Text("Share key") }
            TextButton({ model.pair(""); key = ""; preview = null; status = "Disconnected." }, enabled = !busy) { Text("Disconnect") }
            TextButton({ ending = true }, enabled = !busy) { Text("End sharing") }
        }
    }
    if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
    if (status.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodyLarge)
    preview?.let { result ->
        val same = result.demo == demo && result.name == name
        Text(result.name + (result.gate?.let { " · Gate $it" } ?: ""), style = MaterialTheme.typography.titleLarge)
        if (!same) Text(if (result.demo) "Switch to the Tokyo demo." else "This creates a separate trip on this device.")
        Text("${result.bookings.size} incoming · Revision ${result.revision}")
        result.bookings.forEach { Text("${it.date} · ${it.time} · ${it.title}") }
        Button({
            if (!same) {
                if (result.demo) model.activate("") else model.createTrip(result.name)
            }
            val n = model.add(result.bookings)
            model.pair(result.key)
            result.gate?.let { model.update(changed = it == "B18") }
            model.go(Page.Plan)
            message("Connected · $n bookings added")
        }, Modifier.fillMaxWidth()) { Text("Apply to this device") }
    }
    if (ending) AlertDialog(
        onDismissRequest = { ending = false },
        title = { Text("End sharing for everyone?") },
        text = { Text("The key will stop working and the server copy will be removed. This doesn’t erase bookings saved on devices.") },
        confirmButton = { TextButton({ ending = false; sync("delete") }) { Text("End for everyone") } },
        dismissButton = { TextButton({ ending = false }) { Text("Cancel") } }
    )
    if (demo) LocalPair(model, message)
}

@Composable
private fun LocalPair(model: TripModel, message: (String) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var key by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Snapshot?>(null) }
    var status by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    fun connect(publish: Boolean) {
        busy = true
        result = null
        status = "Connecting…"
        scope.launch {
            try {
                val snapshot = exchange(key, if (publish) model.stops else null)
                val additions = snapshot.bookings.filter { item -> model.stops.none { it.sameBooking(item) } }
                result = snapshot.copy(bookings = additions)
                status = if (publish) "Bookings sent." else "Connected."
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                status = "Couldn’t connect. Check the local service, bridge and key. Your trip is unchanged."
            } finally {
                busy = false
            }
        }
    }
    OutlinedButton(onClick = { open = !open }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
        Icon(Icons.Rounded.Devices, null)
        Spacer(Modifier.width(10.dp))
        Text(if (open) "Hide local tools" else "Local developer tools")
    }
    if (!open) return
    Text("Local demo service", style = MaterialTheme.typography.titleLarge)
    Text("Connect devices to the same computer via ADB reverse on port 8714. Send titles, dates, types and times. Private notes stay here.")
    OutlinedTextField(
        key, { key = it.trim().take(128); result = null; status = "" },
        Modifier.fillMaxWidth(), enabled = !busy, singleLine = true,
        label = { Text("Session key") }, visualTransformation = PasswordVisualTransformation()
    )
    val ready = key.length >= 12 && !busy
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button({ connect(false) }, Modifier.weight(1f), enabled = ready) { Text("Fetch") }
        OutlinedButton({ connect(true) }, Modifier.weight(1f), enabled = ready) { Text("Send") }
    }
    if (status.isNotEmpty()) Text(status)
    result?.let { changes ->
        val gate = if (changes.changed) "B18" else "B12"
        val amount = changes.bookings.size
        Text("NH 208 · Gate $gate  /  $amount new bookings", style = MaterialTheme.typography.titleMedium)
        changes.bookings.forEach { Text("${it.date}  ·  ${it.time}  ·  ${it.title}") }
        if (changes.changed != model.changed || amount > 0) {
            Button(onClick = {
                model.add(changes.bookings)
                model.update(changed = changes.changed)
                model.go(Page.Plan)
                message("Itinerary updated")
            }) { Text("Apply to this device") }
        }
    }
}
