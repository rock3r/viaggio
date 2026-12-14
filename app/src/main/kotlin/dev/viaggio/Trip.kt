package dev.viaggio

import java.time.DateTimeException
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class Kind { Flight, Train, Hotel, Parking }

@Serializable
data class Plan(
    val kind: Kind,
    val title: String,
    val detail: String,
    @SerialName("date") val iso: String,
    val time: String,
    val zone: String,
    val reference: String = "",
) {
    val date get() = LocalDate.parse(iso).format(shortDate)
    val start get() = LocalDate.parse(iso).atTime(LocalTime.parse(time)).atZone(ZoneId.of(zone))

    fun validFor(trip: Itinerary): Boolean = title.isNotBlank() && title.length <= 80 &&
        detail.length <= 120 && reference.length <= 40 && validTime &&
        iso in trip.start..trip.end && iso.asDate() != null && zone in tripZones &&
        start.toLocalTime() == LocalTime.parse(time) && start.toLocalDate().toString() == iso
}

private val shortDate = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val fullDate = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
internal val tripZones by lazy {
    val regions = setOf("Africa", "America", "Antarctica", "Arctic", "Asia", "Atlantic", "Australia", "Europe", "Indian", "Pacific")
    ZoneId.getAvailableZoneIds().filter { it.substringBefore('/') in regions }.sorted() + "UTC"
}

internal fun String.asDate(): LocalDate? = try {
    LocalDate.parse(this).takeIf { it.year in 1900..2100 && it.toString() == this }
} catch (_: DateTimeException) { null }

@Serializable
data class Itinerary(
    val format: String, val destination: String, val start: String, val end: String,
    val zone: String, val plans: List<Plan>,
) {
    val demo get() = format == "viaggio/1"
    val valid get() = destination.isNotBlank() && destination.length <= 80 && zone in tripZones &&
        start.asDate() != null && end.asDate() != null && start <= end &&
        plans.size <= 100 && plans.all { it.validFor(this) }

    val dates: String get() {
        val a = LocalDate.parse(start)
        val b = LocalDate.parse(end)
        if (a == b) return a.format(fullDate)
        val first = when {
            a.year != b.year -> a.format(fullDate)
            a.month != b.month -> a.format(shortDate)
            else -> a.dayOfMonth.toString()
        }
        return "$first–${b.format(fullDate)}"
    }

    fun export(): String = if (demo) plans.exportTrip() else
        Json.encodeToString(copy(plans = plans.map { it.copy(reference = "") }))

    fun summary(flightOnly: Boolean) = buildString {
        appendLine("$destination · $dates")
        val entries = if (demo) (plans + demoFlight).inOrder() else plans
        for (plan in entries) {
            if (flightOnly && (if (demo) plan != demoFlight else plan.kind != Kind.Flight)) continue
            val local = if (demo) "${plan.date} · ${plan.time}" else "${plan.iso} · ${plan.time} ${plan.zone}"
            appendLine("$local · ${plan.title}")
            if (plan.detail.isNotBlank()) appendLine(plan.detail)
        }
        append(if (demo) "Local times · Viaggio demo" else "Local times · Viaggio")
    }
}

// Artwork and the optional weather location stay on this device.
@Serializable
internal data class Trip(
    val itinerary: Itinerary, val place: Place? = null, val painter: Boolean = false,
    val id: String = UUID.randomUUID().toString(),
)

@Serializable
internal data class Shelf(val trips: List<Trip>, val selected: String) {
    val active get() = trips.first { it.id == selected }

    fun open(trip: Trip) = Shelf(trips.filterNot { it.id == trip.id } + trip, trip.id)

    fun removeActive(): Shelf {
        val remaining = trips.filterNot { it.id == selected }
        return Shelf(remaining, remaining.last().id)
    }
}

internal fun importPersonal(payload: String): Itinerary? = try {
    val trip = Json.decodeFromString<Itinerary>(payload)
    trip.takeIf { it.format == "viaggio/2" && it.valid && it.plans.all { p -> p.reference.isEmpty() } }
        ?.copy(plans = trip.plans.distinct().inOrder())
} catch (_: IllegalArgumentException) { null }

internal val demo = Itinerary("viaggio/1", "Tokyo", "2027-05-14", "2027-05-21", "Asia/Tokyo", emptyList())
internal fun demoZone(iso: String) = if (iso == demo.start) "Europe/Rome" else demo.zone

// Existing installs and the review site use day-of-May records only for the Tokyo study.
@Serializable
internal data class DemoPlan(
    val kind: Kind, val title: String, val detail: String, val day: Int, val time: String, val reference: String = "",
) {
    fun plan(): Plan {
        val iso = "2027-05-$day"
        return Plan(kind, title, detail, iso, time, demoZone(iso), reference)
    }
}

val connections = listOf(
    DemoPlan(Kind.Train, "Tokyo Monorail", "Haneda to Hamamatsuchō", 15, "11:20", "TMR741"),
    DemoPlan(Kind.Hotel, "Hotel K5", "Nihonbashi · 6 nights", 15, "15:00", "K5X942"),
    DemoPlan(Kind.Train, "Shinkansen Hikari", "Tokyo to Kyoto", 18, "08:33", "H501"),
).map { it.plan() }
private val demoFlight = DemoPlan(Kind.Flight, "ANA NH 208", "Milan MXP T1 → Tokyo HND T3\nArrives 15 May · 10:05", 14, "14:15").plan()

private val clock = Regex("""\b(?:[01][0-9]|2[0-3]):[0-5][0-9]\b""")
private val months = Month.values().joinToString("|") { "${it.name.take(3)}(?:${it.name.drop(3)})?" }
private val tripDate = Regex("""(?i)\b(?:(\d{4}-\d\d-\d\d)|(?:(\d{1,2}) ($months)|($months) (\d{1,2}))(?:,? (\d{4}))?)\b""")
private val bookingCode = Regex("""(?i)\b(?:reference|confirmation|PNR|ref)[: #]+([\w-]+)""")
private val kindPattern = Regex("""(?i)\b(flight|train|hotel|parking)\b""")

// Never copy arbitrary email text to a field that could later be shared.
fun reviewEmail(text: String, trip: Itinerary = demo): Plan {
    val category = kindPattern.find(text)?.value
    val kind = Kind.entries.firstOrNull { it.name.equals(category, true) } ?: Kind.Flight
    val date = tripDate.find(text)?.groupValues?.let { fields ->
        if (fields[1].isNotEmpty()) return@let fields[1]
        val day = (fields[2] + fields[5]).padStart(2, '0')
        val month = Month.values().first { it.name.startsWith(fields[3] + fields[4], ignoreCase = true) }
        val suffix = "-${month.value.toString().padStart(2, '0')}-$day"
        if (fields[6].isNotEmpty()) return@let fields[6] + suffix
        // Don't silently guess a year for a multi-year itinerary.
        (LocalDate.parse(trip.start).year..LocalDate.parse(trip.end).year)
            .map { "$it$suffix" }.singleOrNull { it in trip.start..trip.end && it.asDate() != null }
    }.orEmpty()
    fun field(vararg labels: String): String = text.lineSequence()
        .firstOrNull { line -> labels.any { line.trimStart().startsWith("$it:", true) } }
        ?.substringAfter(':')?.trim().orEmpty()
    return Plan(
        kind, field("Name", "Title", kind.name).take(80), field("Location", "Route").take(120),
        date, clock.find(text)?.value.orEmpty(),
        if (trip.demo) demoZone(date) else field("Time zone", "Timezone", "Zone").take(64).ifBlank { trip.zone },
        bookingCode.find(text)?.groupValues?.get(1).orEmpty().take(40),
    )
}

val Plan.validTime get() = clock.matches(time)

fun List<Plan>.inOrder() = sortedBy { it.start.toInstant() }

@Serializable
private data class TripFile(val format: String, val plans: List<DemoPlan>)

fun List<Plan>.exportTrip(): String = Json.encodeToString(
    TripFile("viaggio/1", map { DemoPlan(it.kind, it.title, it.detail, LocalDate.parse(it.iso).dayOfMonth, it.time) }),
)

fun importTrip(payload: String): List<Plan>? = try {
    val file = Json.decodeFromString<TripFile>(payload)
    file.plans.map { it.plan() }.takeIf { plans ->
        file.format == "viaggio/1" && plans.size in 1..100 &&
            plans.all { it.validFor(demo) && it.reference.isEmpty() }
    }?.distinct()?.inOrder()
} catch (_: IllegalArgumentException) {
    null
}
