package dev.viaggio

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import javax.net.ssl.HttpsURLConnection
import kotlin.math.roundToInt

private data class City(val title: String, val lat: Double, val lon: Double, val zone: ZoneId) {
    fun json() = JSONObject().put("name", title).put("latitude", lat)
        .put("longitude", lon).put("timezone", zone.id).toString()
}

private fun JSONObject.city(): City? = runCatching {
    val title = listOf(getString("name"), optString("admin1"), optString("country"))
        .filter { it.isNotBlank() }.distinct().joinToString(", ")
    val lat = getDouble("latitude")
    val lon = getDouble("longitude")
    require(title.isNotBlank() && lat in -90.0..90.0 && lon in -180.0..180.0)
    City(title, lat, lon, ZoneId.of(getString("timezone")))
}.getOrNull()

private fun Context.destination(id: String): City? = runCatching {
    tripPrefs.getString("destination-$id", null)?.let { JSONObject(it).city() }
}.getOrNull()

fun Context.destinationZone(tripId: String): ZoneId? = destination(tripId)?.zone

fun Context.forgetDestination(tripId: String) {
    tripPrefs.edit { remove("destination-$tripId") }
    PersonalWidget.refresh(this)
}

@Composable
private fun rememberCity(id: String): City? {
    val context = LocalContext.current
    var city by remember(id) { mutableStateOf(context.destination(id)) }
    DisposableEffect(context, id) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == "destination-$id") city = context.destination(id)
        }
        context.tripPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { context.tripPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return city
}

@Composable
fun rememberDestinationZone(tripId: String): ZoneId? = rememberCity(tripId)?.zone

@Composable
fun rememberDestinationName(tripId: String): String? = rememberCity(tripId)?.title

private class RequestLimit : Exception()

private suspend fun fetchDestination(url: String): String = withContext(Dispatchers.IO) {
    val connection = URL(url).openConnection() as HttpsURLConnection
    try {
        connection.connectTimeout = 6000
        connection.readTimeout = 8000
        connection.instanceFollowRedirects = false
        connection.useCaches = false
        if (connection.responseCode == 429) throw RequestLimit()
        check(connection.responseCode == 200)
        connection.inputStream.bufferedReader().use { reader ->
            val buffer = CharArray(32 * 1024)
            var count = 0
            while (count < buffer.size) {
                val read = reader.read(buffer, count, buffer.size - count)
                if (read == -1) break
                count += read
            }
            require(count < buffer.size)
            String(buffer, 0, count)
        }
    } finally {
        connection.disconnect()
    }
}

private fun Exception.readable(): String = when (this) {
    is CancellationException -> throw this
    is RequestLimit -> "Open-Meteo is busy. Try again in a few minutes."
    else -> "Couldn’t reach Open-Meteo. Check your connection and try again."
}

private val dateLabel = DateTimeFormatter.ofPattern("EEE d MMM")
private val localClock = DateTimeFormatter.ofPattern("HH:mm")

internal fun forecastRange(bookings: List<LocalDate>, today: LocalDate): String {
    val first = bookings.minOrNull() ?: return "Add a dated booking for a trip forecast."
    val last = bookings.maxOrNull()!!
    val cutoff = today.plusDays(15)
    return when {
        last < today -> "Forecast unavailable for past dates."
        first > cutoff -> "Check back from ${first.minusDays(15).format(DateTimeFormatter.ofPattern("d MMM yyyy"))} for trip weather."
        else -> "Trip forecast · ${maxOf(today, first).format(dateLabel)}" +
            if (minOf(cutoff, last) > maxOf(today, first)) " – ${minOf(cutoff, last).format(dateLabel)}" else ""
    }
}

internal fun weatherLabel(code: Int): String = when (code) {
    0 -> "Clear"
    1 -> "Mainly clear"
    2 -> "Partly cloudy"
    3 -> "Overcast"
    45, 48 -> "Fog"
    51, 53, 55 -> "Drizzle"
    56, 57 -> "Freezing drizzle"
    61, 63, 65 -> "Rain"
    66, 67 -> "Freezing rain"
    71, 73, 75, 77 -> "Snow"
    80, 81, 82 -> "Showers"
    85, 86 -> "Snow showers"
    95 -> "Thunderstorm"
    96, 99 -> "Thunderstorm with hail"
    else -> "Conditions unavailable"
}

private data class Weather(val summary: String, val daily: Map<LocalDate, String>)

private fun parseWeather(raw: String): Weather {
    val json = JSONObject(raw)
    val current = json.getJSONObject("current")
    val stamp = LocalDateTime.parse(current.getString("time"))
    val temp = current.optDouble("temperature_2m")
    val reading = if (temp.isFinite()) "${temp.roundToInt()} °C · " else ""
    val daily = json.getJSONObject("daily")
    val dates = daily.getJSONArray("time")
    val days = (0 until dates.length()).associate { i ->
        val day = LocalDate.parse(dates.getString(i))
        val low = daily.getJSONArray("temperature_2m_min").optDouble(i)
        val high = daily.getJSONArray("temperature_2m_max").optDouble(i)
        val label = weatherLabel(daily.getJSONArray("weather_code").optInt(i, -1))
        day to if (low.isFinite() && high.isFinite()) "${low.roundToInt()}–${high.roundToInt()} °C · $label"
            else "Forecast unavailable"
    }
    return Weather("$reading${weatherLabel(current.optInt("weather_code", -1))} · ${stamp.format(localClock)}, ${stamp.format(dateLabel)}", days)
}

@Composable
internal fun Notice(text: String) {
    Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun ChooseCity(seed: String, onSelect: (City) -> Unit, close: () -> Unit) {
    var query by rememberSaveable { mutableStateOf(seed) }
    var results by remember { mutableStateOf(emptyList<City>()) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    AlertDialog(
        onDismissRequest = close,
        title = { Text("Choose a destination") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Search sends the text below to Open-Meteo. The selected city and time zone stay on this device.")
                OutlinedTextField(query, {
                    query = it.take(100)
                    results = emptyList()
                    status = ""
                }, singleLine = true, enabled = !busy, label = { Text("City or city, country") })
                Button({
                    focus.clearFocus()
                    busy = true
                    results = emptyList()
                    status = "Searching…"
                    scope.launch {
                        try {
                            val raw = fetchDestination("https://geocoding-api.open-meteo.com/v1/search?name=${Uri.encode(query.trim())}&count=5&language=en&format=json")
                            val rows = JSONObject(raw).optJSONArray("results")
                            results = if (rows == null) emptyList() else (0 until rows.length()).mapNotNull { rows.getJSONObject(it).city() }
                            status = if (results.isEmpty()) "No matches. Try just the city name." else "Select a city to save it."
                        } catch (e: Exception) {
                            status = e.readable()
                        } finally {
                            busy = false
                        }
                    }
                }, Modifier.fillMaxWidth(), enabled = !busy && query.trim().length >= 2) { Text("Search") }
                if (status.isNotEmpty()) Notice(status)
                results.forEach { city ->
                    OutlinedButton({ onSelect(city) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(city.title)
                    }
                }
                Text("Places by GeoNames via Open-Meteo", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(close) { Text("Cancel") } }
    )
}

@Composable
fun DestinationGuide(plan: TravelPlan) {
    val city = rememberCity(plan.id)
    var choose by rememberSaveable(plan.id) { mutableStateOf(false) }
    val context = LocalContext.current
    if (choose) ChooseCity(city?.title?.substringBefore(',') ?: plan.name, { selected ->
        context.tripPrefs.edit { putString("destination-${plan.id}", selected.json()) }
        PersonalWidget.refresh(context)
        choose = false
    }) { choose = false }
    if (city == null) {
        OutlinedButton({ choose = true }, Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
            Icon(Icons.Rounded.Public, null)
            Text("Set city for time and weather", Modifier.padding(start = 8.dp))
        }
    } else key(plan.id, city) {
        GuidePanel(plan, city) { choose = true }
    }
}

@Composable
private fun GuidePanel(plan: TravelPlan, city: City, choose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dates = remember(plan.bookings) { plan.bookings.map { it.day() } }
    var status by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var response by rememberSaveable { mutableStateOf("") }
    val weather = remember(response) { response.takeIf { it.isNotBlank() }?.let(::parseWeather) }
    var now by remember { mutableStateOf(ZonedDateTime.now(city.zone)) }
    LaunchedEffect(city) {
        while (true) {
            now = ZonedDateTime.now(city.zone)
            delay(60000L - System.currentTimeMillis() % 60000L)
        }
    }
    fun open(uri: String) {
        status = try {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri.toUri()))
            ""
        } catch (_: Exception) { "No app is available to open this link." }
    }
    val today = now.toLocalDate()
    val type = MaterialTheme.typography
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(city.title, style = type.titleLarge, fontWeight = FontWeight.Bold)
            Text("${now.format(localClock)} · ${today.format(dateLabel)}", style = type.headlineSmall)
            Text("Local time · ${city.zone.id}", style = type.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton({ open("geo:${city.lat},${city.lon}?q=${city.lat},${city.lon}(${Uri.encode(city.title)})") }) { Text("Map") }
                TextButton(choose) { Text("Change city") }
                TextButton({ context.forgetDestination(plan.id) }) { Text("Remove city") }
            }
            HorizontalDivider()
            Text(forecastRange(dates, today), style = type.titleMedium)
            weather?.let { forecast ->
                Notice(forecast.summary)
                val first = dates.minOrNull()
                val last = dates.maxOrNull()
                if (first != null && last != null) {
                    for ((date, label) in forecast.daily) {
                        if (date in first..last && date >= today) {
                            Text("${date.format(dateLabel)} · $label", style = type.bodyMedium)
                        }
                    }
                }
            }
            Text("Get local conditions and up to 16 days of forecasts. Only the city’s coordinates and time zone go to Open-Meteo.", style = type.bodyMedium)
            if (status.isNotEmpty()) Notice(status)
            FilledTonalButton({
                busy = true
                status = "Getting local weather…"
                scope.launch {
                    try {
                        val raw = fetchDestination("https://api.open-meteo.com/v1/forecast?latitude=${city.lat}&longitude=${city.lon}" +
                            "&forecast_days=16&daily=weather_code,temperature_2m_max,temperature_2m_min" +
                            "&current=weather_code,temperature_2m&timezone=${Uri.encode(city.zone.id)}")
                        parseWeather(raw)
                        response = raw
                        status = ""
                    } catch (e: Exception) {
                        status = e.readable()
                    } finally {
                        busy = false
                    }
                }
            }, Modifier.fillMaxWidth(), enabled = !busy) {
                Text(if (weather == null) "Get weather" else "Refresh weather")
            }
            FlowRow {
                TextButton({ open("https://open-meteo.com/") }) { Text("Open-Meteo") }
                TextButton({ open("https://www.geonames.org/") }) { Text("GeoNames") }
                TextButton({ open("https://creativecommons.org/licenses/by/4.0/") }) { Text("CC BY 4.0") }
            }
        }
    }
}
