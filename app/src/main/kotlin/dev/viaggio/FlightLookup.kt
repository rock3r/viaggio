package dev.viaggio

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.*
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import java.io.IOException
import java.net.URI
import java.net.URL
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val designator = Regex("([A-Za-z][A-Za-z0-9]|[0-9][A-Za-z]) *([0-9]{1,4}[A-Za-z]?)")
private val airportCode = Regex("[A-Za-z]{3}")
private val routeSeparator = Regex("""\s+(?i:to)\s+|→|->|–|-""")
private val routeCode = Regex("""\b[A-Z]{3}\b""")
private val flightJson = Json { ignoreUnknownKeys = true }
private val localTime = DateTimeFormatter.ofPattern("d MMM HH:mm", Locale.ENGLISH)
private val snapshotTime = DateTimeFormatter.ofPattern("d MMM yyyy HH:mm 'UTC'", Locale.ENGLISH).withZone(ZoneOffset.UTC)

internal fun guessAirports(route: String): Pair<String, String>? {
    val stops = route.split(routeSeparator)
    if (stops.size != 2) return null
    val (origin, destination) = stops.map { stop ->
        val code = routeCode.findAll(stop).singleOrNull()?.value ?: return null
        if (code in setOf("PNR", "REF", "TBD", "TBA") || !stop.trimEnd().removeSuffix(")").endsWith(code)) return null
        code
    }
    return if (origin == destination) null else origin to destination
}

internal fun guessFlightNumber(title: String): String {
    // Only a whole designator, optionally after a flight label or airline abbreviation.
    val text = title.trim()
    val prefix = text.substringBefore(' ')
    val candidate = when {
        designator.matches(text) -> text
        prefix.removeSuffix(":").equals("flight", true) -> text.substringAfter(' ').trimStart()
        prefix.matches(Regex("[A-Z]{3}")) && prefix != "REF" && prefix != "PNR" -> text.substringAfter(' ').trimStart()
        else -> return ""
    }
    return candidate.takeIf(designator::matches)?.uppercase().orEmpty()
}

internal class FlightQuery private constructor(
    val carrier: String, val number: String, val date: String, val origin: String, val destination: String,
) {
    companion object {
        fun from(flight: String, date: String, from: String, to: String): FlightQuery? {
            val (carrier, number) = designator.matchEntire(flight.trim())?.destructured ?: return null
            if (number.none { it in '1'..'9' } || !airportCode.matches(from.trim()) || !airportCode.matches(to.trim()) ||
                from.trim().equals(to.trim(), true) || date.length != 10) return null
            try {
                LocalDate.parse(date)
            } catch (_: DateTimeException) {
                return null
            }
            return FlightQuery(carrier.uppercase(), number.trimStart('0').uppercase(), date,
                from.trim().uppercase(), to.trim().uppercase())
        }
    }

    fun matches(code: String, digits: String) = carrier == code && number == digits.trimStart('0')
}

private fun validKey(key: CharSequence) = key.length in 1..512 && key.all { it in '!'..'~' }

@Serializable
private class FlightSnapshot(
    val carrierCode: String, val flightNumber: String, val date: String, val fetchedAt: String,
    val departure: Stop, val arrival: Stop, val status: FlightStatus, val alternates: List<Leg>,
    val codeshares: List<Codeshare> = emptyList(), val operatedBy: String? = null, val cached: Boolean? = null,
    val providerFlightId: String? = null, val diverted: Stop? = null,
)

@Serializable private class Codeshare(val carrier: String, val flightNumber: String)
@Serializable private class Leg(
    val departureIata: String, val arrivalIata: String, val selected: Boolean, val providerFlightId: String? = null,
)
@Serializable private class FlightStatus(
    val label: String, val description: String? = null, val delayed: Boolean = false,
    val cancelled: Boolean = false, val diverted: Boolean = false,
)
@Serializable private class Airport(val iata: String, val timezone: String? = null)
@Serializable private class FlightTime(val local: String? = null, val utc: String? = null)

@Serializable
private class Stop(
    val airport: Airport, val terminal: String? = null, val gate: String? = null, val baggage: String? = null,
    val times: Map<String, FlightTime?> = emptyMap(),
) {
    fun local(field: String): LocalDateTime? {
        val time = times[field] ?: return null
        time.local?.let { return LocalDateTime.parse(it, DateTimeFormatter.ISO_DATE_TIME) }
        val zone = airport.timezone ?: return null
        return time.utc?.let { LocalDateTime.ofInstant(Instant.parse(it), ZoneId.of(zone)) }
    }

    fun summary(label: String): String {
        fun time(kind: String): String? {
            val gateTime = local("${kind}Gate")
            val value = gateTime ?: local("${kind}Runway") ?: return null
            val runway = if (gateTime == null) " runway" else ""
            return "${kind.replaceFirstChar { it.uppercase() }}$runway ${value.format(localTime)}"
        }
        val location = buildList {
            add("$label ${airport.iata}")
            if (!terminal.isNullOrBlank()) add("Terminal $terminal")
            if (!gate.isNullOrBlank()) add("Gate $gate")
            if (!baggage.isNullOrBlank()) add("Baggage $baggage")
        }.joinToString(" · ")
        val clocks = listOfNotNull(time("scheduled"), time("actual") ?: time("estimated"))
        return if (clocks.isEmpty()) location else location + "\n" + clocks.joinToString(" · ")
    }
}

internal sealed interface FlightResult
internal data class FlightError(val message: String) : FlightResult
internal data class CheckedFlight(val leg: String, val status: String, val stops: List<String>, val source: String) : FlightResult

private fun FlightSnapshot.forQuery(query: FlightQuery): FlightResult {
    val main = query.matches(carrierCode, flightNumber)
    val scheduled = (departure.local("scheduledGate") ?: departure.local("scheduledRunway"))?.toLocalDate()
    if ((!main && codeshares.none { query.matches(it.carrier, it.flightNumber) }) || date != query.date ||
        (scheduled != null && scheduled.toString() != date) || departure.airport.iata != query.origin ||
        arrival.airport.iata != query.destination) {
        return FlightError("FlightByte returned a different flight, date or route. Check your booking.")
    }
    if (alternates.isNotEmpty()) {
        val leg = alternates.singleOrNull { it.departureIata == query.origin && it.arrivalIata == query.destination }
        if (leg == null || alternates.singleOrNull { it.selected } != leg ||
            (providerFlightId != null && leg.providerFlightId != null && leg.providerFlightId != providerFlightId)) {
            return FlightError("Couldn’t identify a single matching leg. Check with the airline.")
        }
    }
    require(status.label.isNotBlank())
    val share = if (main) "" else " · Codeshare with $carrierCode$flightNumber"
    val leg = "${query.carrier}${query.number} · ${query.origin} → ${query.destination}$share"
    val details = buildList {
        add(status.label)
        if (status.cancelled) add("Cancelled")
        if (status.diverted) add("Diverted")
        if (status.delayed) add("Delayed")
        if (!status.description.isNullOrBlank()) add(status.description)
        if (!operatedBy.isNullOrBlank()) add("Operated by $operatedBy")
    }.distinct().joinToString(" · ")
    val stops = listOfNotNull(departure.summary("Depart"), arrival.summary("Arrive"), diverted?.summary("Diverted to"))
    val cache = if (cached == true) " · Cached" else ""
    return CheckedFlight(leg, details, stops, "FlightByte · ${snapshotTime.format(Instant.parse(fetchedAt))}$cache")
}

private val unreadable = FlightError("Couldn’t verify the flight data. Check with the airline.")
private val unavailable = FlightError("Couldn’t reach FlightByte. Check your connection or try later.")

internal fun FlightQuery.checkFlight(apiKey: String, open: (URL) -> HttpsURLConnection = {
    it.openConnection() as HttpsURLConnection
}): FlightResult {
    if (!validKey(apiKey)) return FlightError("Enter your FlightByte API key without spaces.")
    val url = "https://api.flightbyte.dev/v1/flights/$carrier/$number/$date?origin=$origin&destination=$destination"
    try {
        val connection = open(URI.create(url).toURL())
        try {
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("x-api-key", apiKey)
            // Never display a response body or exception as an error: it could echo private input.
            when (connection.responseCode) {
                200 -> Unit
                204, 404 -> return FlightError("No matching flight. Check the route and date. Coverage is usually a few days either side of today.")
                400 -> return FlightError("Check the flight number, departure date and both airport codes.")
                401, 403 -> return FlightError("FlightByte denied access. Check your key and account.")
                402, 429 -> return FlightError("FlightByte limit reached. Wait for your quota to reset.")
                else -> return unavailable
            }
            val data = connection.inputStream.use { it.readSnapshot() } ?: return unreadable
            return flightJson.decodeFromString<FlightSnapshot>(data).forQuery(this)
        } finally {
            connection.disconnect()
        }
    } catch (_: IOException) {
        return unavailable
    } catch (_: SecurityException) {
        return unavailable
    } catch (_: IllegalArgumentException) {
        return unreadable
    } catch (_: DateTimeException) {
        return unreadable
    }
}

@Composable
internal fun FlightLookup(title: String, date: String, route: String) {
    var expanded by remember(title, date, route) { mutableStateOf(false) }
    OutlinedButton({ expanded = !expanded }) { Text(if (expanded) "Close flight check" else "Check flight status") }
    if (!expanded) return

    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    val airports = remember(route) { guessAirports(route) }
    var flight by remember { mutableStateOf(guessFlightNumber(title)) }
    var from by remember { mutableStateOf(airports?.first.orEmpty()) }
    var to by remember { mutableStateOf(airports?.second.orEmpty()) }
    // rememberTextFieldState uses saved state. The key belongs only to this open check.
    val apiKey = remember { TextFieldState() }
    DisposableEffect(apiKey) { onDispose { apiKey.clearText() } }
    var loading by remember { mutableStateOf(false) }
    var result by remember(flight, from, to) { mutableStateOf<FlightResult?>(null) }
    val query = FlightQuery.from(flight, date, from, to)
    val keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false)
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("Departing $date · Local date at origin", style = MaterialTheme.typography.titleMedium)
        Text("Confirm the flight number and three-letter airport codes. Checking sends these, the date and your key " +
            "directly to FlightByte, not your booking reference. Viaggio forgets the key when you close this check.",
            style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(flight, { flight = it }, Modifier.fillMaxWidth().testTag("flightNumber"),
            label = { Text("Flight number (IATA)") }, enabled = !loading, singleLine = true, keyboardOptions = keyboard,
            isError = flight.isNotBlank() && !designator.matches(flight.trim()))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(from, { from = it }, Modifier.weight(1f).testTag("flightOrigin"),
                label = { Text("From (IATA)") }, enabled = !loading, singleLine = true, keyboardOptions = keyboard)
            OutlinedTextField(to, { to = it }, Modifier.weight(1f).testTag("flightDestination"),
                label = { Text("To (IATA)") }, enabled = !loading, singleLine = true, keyboardOptions = keyboard)
        }
        if (query == null && flight.isNotBlank() && from.isNotBlank() && to.isNotBlank()) {
            Text("Check the airline code, flight number and two different airport codes.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Text(buildAnnotatedString {
            val links = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
            withLink(LinkAnnotation.Url("https://app.flightbyte.dev/signup", links)) { append("Get a free FlightByte key") }
            append(" · Free stops at 120 lookups/month unless you’ve bought credits.")
        }, style = MaterialTheme.typography.bodyMedium)
        OutlinedSecureTextField(apiKey, Modifier.fillMaxWidth().testTag("flightApiKey"), enabled = !loading,
            label = { Text("FlightByte API key") }, textObfuscationMode = TextObfuscationMode.Hidden,
            isError = apiKey.text.isNotEmpty() && !validKey(apiKey.text))
        Button(onClick = {
            if (query == null || loading) return@Button
            focus.clearFocus()
            loading = true
            result = null
            scope.launch {
                result = runInterruptible(Dispatchers.IO) { query.checkFlight(apiKey.text.toString()) }
                loading = false
            }
        }, enabled = !loading && query != null && validKey(apiKey.text)) {
            Text(if (loading) "Checking…" else "Check now")
        }
        val notice = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        when (val check = result) {
            null -> Unit
            is FlightError -> Text(check.message, notice, color = MaterialTheme.colorScheme.error)
            is CheckedFlight -> Column(notice, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(check.leg, style = MaterialTheme.typography.titleMedium)
                Text(check.status, style = MaterialTheme.typography.titleSmall)
                check.stops.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                Text("Airport local times · ${check.source}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
