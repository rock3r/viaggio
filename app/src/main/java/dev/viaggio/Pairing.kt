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
        Text(if (open) "Hide device sharing" else "Share between devices")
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
