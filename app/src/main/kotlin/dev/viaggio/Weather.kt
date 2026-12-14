package dev.viaggio

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.*
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.net.URLEncoder
import java.time.DateTimeException
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class Place(val name: String, val zone: String, val latitude: Double, val longitude: Double)

private val Place.valid get() = latitude in -90.0..90.0 && longitude in -180.0..180.0 && zone in tripZones
private val weatherJson = Json { ignoreUnknownKeys = true }
private const val forecastLength = 16
private val dayLabel = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)

internal fun cityUrl(destination: String): String? {
    val query = destination.trim()
    if (query.length < 2) return null
    return "https://geocoding-api.open-meteo.com/v1/search?name=${URLEncoder.encode(query, "UTF-8")}" +
        "&count=5&language=en&format=json"
}

// Request the same local forecast window for every trip. Dates never go in the URL.
internal fun forecastUrl(place: Place) =
    "https://api.open-meteo.com/v1/forecast?latitude=${place.latitude}&longitude=${place.longitude}" +
        "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
        "&timezone=${URLEncoder.encode(place.zone, "UTF-8")}&forecast_days=$forecastLength"

@Serializable
private data class CitySearch(val results: List<City> = emptyList())

@Serializable
private data class City(
    val name: String? = null, val country: String? = null,
    val admin1: String? = null, val admin2: String? = null,
    val timezone: String? = null, val latitude: Double? = null, val longitude: Double? = null,
)

internal fun parseCities(payload: String): List<Place> {
    val cities = weatherJson.decodeFromString<CitySearch>(payload).results.take(5)
    return cities.mapNotNull { city ->
        if (city.name.isNullOrBlank() || city.country.isNullOrBlank() || city.timezone == null ||
            city.latitude == null || city.longitude == null) return@mapNotNull null
        val namesakes = cities.filter { it.name == city.name && it.country == city.country }
        val region = when {
            namesakes.size == 1 -> null
            namesakes.count { it.admin1 == city.admin1 } > 1 -> city.admin2
            else -> city.admin1
        }
        val name = listOfNotNull(city.name, region?.takeIf { it.isNotBlank() && it != city.name }, city.country)
            .joinToString(", ")
        Place(name, city.timezone, city.latitude, city.longitude).takeIf { it.valid }
    }.distinct()
}

internal fun forecastWindow(start: LocalDate, end: LocalDate, today: LocalDate) =
    maxOf(start, today)..minOf(end, today.plusDays(forecastLength - 1L))

@Serializable
private data class Forecast(val daily: Daily)

@Serializable
private data class Daily(
    val time: List<String>,
    @SerialName("temperature_2m_min") val low: List<Double?>,
    @SerialName("temperature_2m_max") val high: List<Double?>,
    @SerialName("weather_code") val codes: List<Int?> = emptyList(),
    @SerialName("precipitation_probability_max") val precipitation: List<Int?> = emptyList(),
)

internal data class ForecastDay(val date: LocalDate, val low: Int, val high: Int, val summary: String)

internal fun parseForecast(payload: String, window: ClosedRange<LocalDate>): List<ForecastDay> {
    val daily = weatherJson.decodeFromString<Forecast>(payload).daily
    return daily.time.mapIndexedNotNull { index, day ->
        val date = LocalDate.parse(day)
        if (date !in window) return@mapIndexedNotNull null
        val low = daily.low.getOrNull(index) ?: return@mapIndexedNotNull null
        val high = daily.high.getOrNull(index) ?: return@mapIndexedNotNull null
        val condition = when (daily.codes.getOrNull(index)) {
            0 -> "Clear"
            1 -> "Mostly clear"
            2 -> "Partly cloudy"
            3 -> "Overcast"
            45, 48 -> "Fog"
            51, 53, 55 -> "Drizzle"
            56, 57 -> "Freezing drizzle"
            61, 63 -> "Rain"
            65 -> "Heavy rain"
            66, 67 -> "Freezing rain"
            71, 73, 77 -> "Snow"
            75 -> "Heavy snow"
            80, 81, 82 -> "Rain showers"
            85, 86 -> "Snow showers"
            95, 97 -> "Thunderstorms"
            96, 99 -> "Thunderstorms with hail"
            else -> "Conditions unavailable"
        }
        val chance = daily.precipitation.getOrNull(index)?.takeIf { it in 0..100 }
        val summary = if (chance == null) condition else "$condition · Precip. up to $chance%"
        ForecastDay(date, low.roundToInt(), high.roundToInt(), summary)
    }.distinctBy { it.date }.sortedBy { it.date }
}

private suspend fun <T> request(url: String, parse: (String) -> T): T? = withContext(Dispatchers.IO) {
    try {
        val connection = URI.create(url).toURL().openConnection() as HttpsURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@withContext null
            connection.inputStream.use { it.readSnapshot() }?.let(parse)
        } finally {
            connection.disconnect()
        }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: DateTimeException) {
        null
    }
}

@Composable
internal fun FindCity(destination: String, onSelect: (Place) -> Unit) {
    val url = cityUrl(destination)
    key(url) {
        var places by remember { mutableStateOf<List<Place>?>(null) }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Caption(if (url == null) "Enter at least two characters to search."
                else "Searching sends the destination text to Open-Meteo.")
            Lookup("Find time zone", url, ::parseCities) { places = it }
            places?.let { matches ->
                if (matches.isEmpty()) Notice("No matches. Try a city name followed by a comma and country.")
                matches.forEach { place ->
                    Surface(onClick = { places = null; onSelect(place) }, shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(place.name, style = MaterialTheme.typography.titleSmall)
                                val sameName = matches.count { it.name == place.name } > 1
                                Caption(if (sameName) "${place.zone} · ${place.latitude}, ${place.longitude}" else place.zone)
                            }
                            Icon(Icons.Outlined.ChevronRight, null)
                        }
                    }
                }
            }
            Attribution(cities = true)
        }
    }
}

@Composable
internal fun Weather(place: Place, start: LocalDate, end: LocalDate) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Weather · ${place.name}", style = MaterialTheme.typography.titleMedium)
        if (!place.valid) {
            Caption("Choose a city with a valid time zone to see its forecast.")
            return@Column
        }
        val today = LocalDate.now(ZoneId.of(place.zone))
        val window = forecastWindow(start, end, today)
        if (window.isEmpty()) {
            Caption("These dates are outside the forecast. Open-Meteo covers $forecastLength days starting today.")
            Attribution(cities = true)
            return@Column
        }
        key(place, start, end, today) {
            var days by remember { mutableStateOf<List<ForecastDay>?>(null) }
            Caption("Checking the weather sends the city’s coordinates and time zone to Open-Meteo, not your trip dates.")
            Lookup(if (days == null) "Show forecast" else "Refresh forecast", forecastUrl(place),
                { parseForecast(it, window) }) { days = it }
            days?.let { forecast ->
                val tripDays = end.toEpochDay() - start.toEpochDay() + 1
                if (forecast.isEmpty()) Notice("No forecast available for these dates. Try again later.")
                else if (forecast.size < tripDays) Caption("Forecast available for ${forecast.size} of $tripDays trip days.")
                forecast.forEach { day ->
                    Column {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(day.date.format(dayLabel), style = MaterialTheme.typography.titleSmall)
                            Text("Low ${day.low}°C · High ${day.high}°C", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(day.summary, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Attribution(cities = false)
        }
    }
}

@Composable
private fun <T> Lookup(label: String, url: String?, parse: (String) -> T, show: (T?) -> Unit) {
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var loading by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    OutlinedButton(onClick = {
        if (url == null || loading) return@OutlinedButton
        focus.clearFocus()
        failed = false
        loading = true
        show(null)
        scope.launch {
            val value = request(url, parse)
            loading = false
            failed = value == null
            show(value)
        }
    }, enabled = url != null && !loading) { Text(if (loading) "Loading…" else label) }
    if (failed) Notice("Couldn’t load data from Open-Meteo. Check your connection and try again.")
}

@Composable
private fun Caption(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Notice(text: String) {
    Text(text, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error)
}

@Composable
private fun Attribution(cities: Boolean) {
    val links = TextLinkStyles(SpanStyle(textDecoration = TextDecoration.Underline))
    Text(buildAnnotatedString {
        if (cities) {
            append("Places: ")
            withLink(LinkAnnotation.Url("https://www.geonames.org/", links)) { append("GeoNames") }
            append(" via ")
        } else append("Forecast (rounded): ")
        withLink(LinkAnnotation.Url("https://open-meteo.com/", links)) { append("Open-Meteo") }
        append(" · ")
        withLink(LinkAnnotation.Url("https://creativecommons.org/licenses/by/4.0/", links)) { append("CC BY 4.0") }
    }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
