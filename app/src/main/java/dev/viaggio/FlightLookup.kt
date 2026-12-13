package dev.viaggio

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import android.util.Base64
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URL
import java.security.MessageDigest
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.net.ssl.HttpsURLConnection

private val flightPattern = Regex("""(?i)\b([A-Z][A-Z0-9]|[0-9][A-Z])[ -]?([0-9]{1,4})([A-Z]?)\b""")

internal fun iataNumber(input: String, fromTitle: Boolean = false): String? {
    val match = if (fromTitle) flightPattern.find(input) else flightPattern.matchEntire(input.trim())
    val (carrier, digits, suffix) = match?.destructured ?: return null
    if (digits.toInt() == 0) return null
    return carrier.uppercase() + digits.toInt() + suffix.uppercase()
}

internal data class FlightEnd(
    val airport: String,
    val scheduled: OffsetDateTime?,
    val actual: OffsetDateTime?,
    val estimated: OffsetDateTime?,
    val delay: Int?,
    val terminal: String?,
    val gate: String?,
    val baggage: String?,
) {
    val change: Long? get() {
        val latest = actual ?: estimated
        return if (scheduled != null && latest != null) Duration.between(scheduled, latest).toMinutes()
            else delay?.toLong()
    }
}

internal data class FlightLeg(val status: String, val from: FlightEnd, val to: FlightEnd)

private fun JSONObject.field(name: String): String? =
    if (isNull(name)) null else optString(name).trim().take(80).takeIf { it.isNotBlank() && it != "null" }

private fun JSONObject.flightEnd(): FlightEnd {
    val zone = field("timezone")?.let { runCatching { ZoneId.of(it) }.getOrNull() }
    fun timestamp(name: String): OffsetDateTime? = field(name)?.let { value ->
        runCatching {
            val parsed = OffsetDateTime.parse(value)
            zone?.let { parsed.atZoneSameInstant(it).toOffsetDateTime() } ?: parsed
        }.getOrNull()
    }
    return FlightEnd(
        field("iata") ?: field("airport") ?: "Airport unavailable",
        timestamp("scheduled"), timestamp("actual"), timestamp("estimated"),
        field("delay")?.toIntOrNull(), field("terminal"), field("gate"), field("baggage"),
    )
}

internal fun matchingFlights(payload: JSONObject, number: String, date: LocalDate): List<FlightLeg> {
    val requested = iataNumber(number) ?: return emptyList()
    val data = payload.getJSONArray("data")
    return (0 until data.length()).mapNotNull { i ->
        val row = data.optJSONObject(i) ?: return@mapNotNull null
        val code = row.optJSONObject("flight")?.field("iata") ?: return@mapNotNull null
        if (iataNumber(code) != requested) return@mapNotNull null
        // Match the airport-local scheduled day, even for departures delayed past midnight.
        val from = row.optJSONObject("departure")?.flightEnd() ?: return@mapNotNull null
        if (from.scheduled?.toLocalDate() != date) return@mapNotNull null
        val arrival = row.optJSONObject("arrival") ?: JSONObject()
        val status = when (row.field("flight_status")) {
            "scheduled" -> "Scheduled"
            "active" -> "In flight"
            "landed" -> "Landed"
            "cancelled", "canceled" -> "Cancelled"
            "diverted" -> "Diverted"
            "incident" -> "Incident reported"
            else -> "Status unavailable"
        }
        FlightLeg(status, from, arrival.flightEnd())
    }.distinct().sortedBy { it.from.scheduled }
}

// Serialize reservations and persist them before network I/O. Failed attempts also consume a slot.
// Count both the booking and the requested service so edits and duplicate legs share a limit.
private val counterLock = Any()
private const val dayMillis = 86_400_000L
internal data class FlightAttempt(val time: Long, val booking: String, val service: String)
internal data class FlightBudget(val leg: Int, val total: Int) {
    val available get() = leg > 0 && total > 0
}

internal fun flightBudget(attempts: List<FlightAttempt>, target: FlightAttempt): FlightBudget {
    val recent = attempts.count {
        it.time > target.time - dayMillis && (it.booking == target.booking || it.service == target.service)
    }
    val monthly = attempts.count { it.time > target.time - 31 * dayMillis }
    return FlightBudget((8 - recent).coerceAtLeast(0), (80 - monthly).coerceAtLeast(0))
}

private fun fingerprint(text: String) = Base64.encodeToString(
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray()), Base64.NO_WRAP
)

private class LookupFailure(val hint: String) : Exception()

private suspend fun Context.allowance(item: Stop, number: String, reserve: Boolean) = withContext(Dispatchers.IO) {
    synchronized(counterLock) {
        val now = System.currentTimeMillis()
        val target = FlightAttempt(now, fingerprint("${item.date}/${item.time}/${item.title.trim().lowercase()}"),
            fingerprint("${item.date}/$number"))
        val prefs = getSharedPreferences("flight-meter", Context.MODE_PRIVATE)
        val rows = JSONArray(prefs.getString("attempts", "[]"))
        val attempts = List(rows.length()) { i ->
            val row = rows.getJSONArray(i)
            FlightAttempt(row.getLong(0), row.getString(1), row.getString(2))
        }.filter { it.time > now - 31 * dayMillis }
        val remaining = flightBudget(attempts, target)
        if (!reserve) return@synchronized remaining
        if (!remaining.available) throw LookupFailure("Local limit reached. Check the airline for updates.")
        val ledger = JSONArray()
        for (entry in attempts + target) ledger.put(JSONArray().put(entry.time).put(entry.booking).put(entry.service))
        // SharedPreferences.edit {} discards the commit result. Never send without reserving quota.
        if (!prefs.edit().putString("attempts", ledger.toString()).commit()) {
            throw LookupFailure("Couldn’t record local usage. No request was sent.")
        }
        flightBudget(attempts + target, target)
    }
}

private fun providerError(code: String): Nothing = throw LookupFailure(when (code) {
    "401", "101", "102", "invalid_access_key", "missing_access_key", "inactive_user" ->
        "Check the API key and your Aviationstack account."
    "403", "105", "function_access_restricted" -> "Aviationstack denied access. Check your plan."
    "429", "104", "usage_limit_reached", "rate_limit_reached" ->
        "Aviationstack’s request limit was reached. Check your account before retrying."
    "400", "validation_error" -> "Aviationstack rejected the lookup. Check the flight number."
    else -> "Aviationstack is unavailable. Try again later."
})

private suspend fun flightRequest(number: String, date: LocalDate, secret: String) = withContext(Dispatchers.IO) {
    // Never log a request, raw response, exception or provider-supplied error message.
    val url = URL("https://api.aviationstack.com/v1/flights?access_key=${Uri.encode(secret)}&flight_iata=${Uri.encode(number)}")
    val api = url.openConnection() as HttpsURLConnection
    try {
        api.connectTimeout = 6000
        api.readTimeout = 9000
        api.instanceFollowRedirects = false
        api.useCaches = false
        api.setRequestProperty("Cache-Control", "no-store")
        val code = api.responseCode
        if (code != 200) providerError(code.toString())
        val payload = api.inputStream.bufferedReader().use { reader ->
            val buffer = CharArray(512 * 1024)
            var count = 0
            while (count < buffer.size) {
                val n = reader.read(buffer, count, buffer.size - count)
                if (n == -1) break
                count += n
            }
            require(count < buffer.size)
            JSONObject(String(buffer, 0, count))
        }
        payload.optJSONObject("error")?.let { providerError(it.optString("code")) }
        if (!payload.optBoolean("success", true)) providerError("")
        matchingFlights(payload, number, date)
    } finally {
        api.disconnect()
    }
}

private val moment = DateTimeFormatter.ofPattern("HH:mm · d MMM")
private val shortDate = DateTimeFormatter.ofPattern("d MMM yyyy")

@Composable
private fun AirportReading(label: String, end: FlightEnd) {
    val type = MaterialTheme.typography
    Text("$label · ${end.airport}", style = type.titleMedium, fontWeight = FontWeight.Bold)
    val latest = end.actual ?: end.estimated
    (latest ?: end.scheduled)?.let { stamp ->
        val heading = when {
            end.actual != null -> "Actual"
            latest != null -> "Estimated"
            else -> "Scheduled"
        }
        Text("${stamp.format(moment)} · $heading", style = type.titleMedium)
    } ?: Text("Time unavailable")
    val details = listOfNotNull(
        if (latest != null) end.scheduled?.let { "Scheduled ${it.format(moment)}" } else null,
        end.change?.let { when {
            it > 0 -> "$it min late"
            it < 0 -> "${-it} min early"
            else -> "On time"
        } },
        end.terminal?.let { "Terminal $it" },
        end.gate?.let { "Gate $it" },
        end.baggage?.let { "Baggage $it" },
    )
    if (details.isNotEmpty()) Text(details.joinToString(" · "), style = type.bodyMedium)
}

@Composable
private fun FlightReadings(number: String, flights: List<FlightLeg>) {
    var selected by remember(flights) { mutableStateOf(flights.singleOrNull()) }
    val type = MaterialTheme.typography
    if (flights.size > 1) {
        Text("Choose your segment", style = type.titleMedium)
        flights.forEach { leg ->
            FilterChip(selected = selected == leg, onClick = { selected = leg }, label = {
                Text("${leg.from.airport} → ${leg.to.airport} · ${leg.from.scheduled?.format(moment)}")
            }, modifier = Modifier.heightIn(min = 48.dp))
        }
    }
    selected?.let { leg ->
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.primaryContainer) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$number · ${leg.status}", style = type.headlineSmall, fontWeight = FontWeight.Bold)
                AirportReading("Departure", leg.from)
                HorizontalDivider()
                AirportReading("Arrival", leg.to)
                Text("Airport local times · Confirm updates with the airline.", style = type.bodySmall)
            }
        }
    }
}

@Composable
fun FlightLookup(item: Stop) {
    if (item.kind != "Flight") return
    var open by remember(item) { mutableStateOf(false) }
    if (!open) {
        OutlinedButton({ open = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Icon(Icons.Rounded.FlightTakeoff, null)
            Text("Check flight status", Modifier.padding(start = 8.dp))
        }
    } else key(item) {
        FlightForm(item) { open = false }
    }
}

@Composable
private fun FlightForm(item: Stop, close: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val type = MaterialTheme.typography
    val date = item.day()
    // Intentionally unsaved. Leaving the lookup drops both the key and flight results.
    val secret = remember { TextFieldState() }
    var input by remember { mutableStateOf(iataNumber(item.title, fromTitle = true).orEmpty()) }
    val number = iataNumber(input)
    var flights by remember { mutableStateOf(emptyList<FlightLeg>()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var budget by remember { mutableStateOf<FlightBudget?>(null) }
    LaunchedEffect(number, busy) {
        if (!busy) {
            budget = null
            try {
                budget = context.allowance(item, number.orEmpty(), false)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                status = "Local usage unavailable. Check your device storage."
            }
        }
    }
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Flight status", Modifier.weight(1f), style = type.titleLarge, fontWeight = FontWeight.Bold)
                IconButton(close) { Icon(Icons.Rounded.Close, "Close and clear API key") }
            }
            Text("Live coverage near departure only. We check ${date.format(shortDate)} against the scheduled local departure on this device.",
                style = type.bodyMedium)
            OutlinedTextField(input, {
                input = it.take(12)
                flights = emptyList()
                status = ""
            }, Modifier.fillMaxWidth(), singleLine = true, enabled = !busy,
                label = { Text("IATA flight number") }, placeholder = { Text("NH 208") },
                isError = input.isNotEmpty() && number == null)
            OutlinedSecureTextField(state = secret, modifier = Modifier.fillMaxWidth(),
                textObfuscationMode = TextObfuscationMode.Hidden, enabled = !busy,
                label = { Text("Aviationstack API key") })
            Text("Each check sends the flight number and your key directly to Aviationstack. Viaggio keeps the key in memory while this panel is open.", style = type.bodyMedium)
            budget?.let {
                Text("Checks left on this device · ${it.leg}/8 for this leg in 24 h · ${it.total}/80 in 31 days",
                    style = type.labelLarge)
                if (!it.available) Text("Local limit reached. Check the airline for updates.", style = type.bodyMedium)
            }
            Text("Failed checks count here. Your account may have other usage or overage charges. Check your plan first.", style = type.bodyMedium)
            TextButton({
                try {
                    context.startActivity(Intent(Intent.ACTION_VIEW, "https://aviationstack.com/pricing".toUri()))
                } catch (_: Exception) { status = "Open aviationstack.com/pricing in a browser." }
            }) { Text("Aviationstack plans and pricing") }
            Button({
                val requested = number ?: return@Button
                val credential = secret.text.toString().trim()
                focus.clearFocus()
                busy = true
                flights = emptyList()
                status = "Checking $requested…"
                scope.launch {
                    try {
                        budget = context.allowance(item, requested, true)
                        flights = flightRequest(requested, date, credential)
                        status = if (flights.isEmpty()) "No live match for $requested on ${date.format(shortDate)}. Check the date and number, or try closer to departure."
                            else "Checked at ${ZonedDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm z"))} · Aviationstack"
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: LookupFailure) {
                        status = e.hint
                    } catch (_: IOException) {
                        status = "Couldn’t reach Aviationstack. Check your connection and try again."
                    } catch (_: Exception) {
                        status = "Unable to verify this flight. Check with the airline."
                    } finally {
                        busy = false
                    }
                }
            }, Modifier.fillMaxWidth().heightIn(min = 52.dp),
                enabled = !busy && budget?.available == true && number != null && secret.text.isNotBlank()) {
                Text(if (flights.isEmpty()) "Check status" else "Refresh status")
            }
            if (status.isNotEmpty()) Text(status, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = type.bodyMedium)
            if (flights.isNotEmpty() && number != null) FlightReadings(number, flights)
        }
    }
}
