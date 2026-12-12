package dev.viaggio

import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Page { Today, Plan, Flight, Add, Share, Booking }

val kinds = listOf("Flight", "Hotel", "Train", "Parking")
val dates = (18..26).map { "$it May" }

data class Stop(val kind: String, val title: String, val date: String, val time: String, val note: String) {
    val valid get() = kind in kinds && title.isNotBlank() && title.length <= 80 && date in dates &&
        note.length <= 240 && Regex("""(?:[01]\d|2[0-3]):[0-5]\d""").matches(time)

    fun sameBooking(other: Stop) = kind == other.kind && title.trim().equals(other.title.trim(), true) &&
        time == other.time && date == other.date
}

val outbound = Stop("Flight", "Milan to Tokyo", "18 May", "11:10", "NH 208 · MXP → HND")
val baseTrip = listOf(
    Stop("Parking", "Malpensa P2", "18 May", "08:40", "Terminal 1 · Level 2, row E"),
    outbound,
    Stop("Train", "Haneda to Shinagawa", "19 May", "09:05", "Keikyu Airport Line · Platform 2"),
    Stop("Hotel", "Hotel Kumo", "19 May", "15:00", "Shinjuku · Check out 26 May by 11:00"),
    Stop("Flight", "Tokyo to Milan", "26 May", "12:45", "NH 207 · HND → MXP")
)
val stopOrder = compareBy<Stop>({ it.date }, { it.time }, { it.title })
const val example = "Train confirmation\nTokyo to Kamakura\n20 May 2027, 09:16\nJR Yokosuka Line · Platform 1"

// The importer proposes a draft only. Missing dates and times require an explicit choice.
fun extractBooking(text: String): Stop {
    val input = text.take(12_000)
    val kind = when {
        Regex("""\b(hotel|stay|check.in|room)\b""", RegexOption.IGNORE_CASE).containsMatchIn(input) -> "Hotel"
        Regex("""\b(park|parking|car park)\b""", RegexOption.IGNORE_CASE).containsMatchIn(input) -> "Parking"
        Regex("""\b(train|rail|railway|railroad|shinkansen|express)\b""", RegexOption.IGNORE_CASE).containsMatchIn(input) -> "Train"
        Regex("""\b(flight|boarding|airways|airline|departure)\b""", RegexOption.IGNORE_CASE).containsMatchIn(input) -> "Flight"
        else -> ""
    }
    val may = Regex("""(?i)\b(?:(1[89]|2[0-6])\s+may|may\s+(1[89]|2[0-6])|2027-05-(1[89]|2[0-6]))\b""")
    val date = may.find(input)?.let { match ->
        // Never silently move a confirmation from another year into this demo trip.
        val year = Regex("""^\s*,?\s*(\d{4})\b""").find(input.substring(match.range.last + 1))
        if (year != null && year.groupValues[1] != "2027") return@let ""
        match.groupValues.drop(1).first { it.isNotEmpty() } + " May"
    }.orEmpty()
    val clock = Regex("""(?i)\b([01]?\d|2[0-3]):([0-5]\d)(?:\s*(am|pm))?\b""").find(input)
    val time = clock?.let {
        val (h, m, suffix) = it.destructured
        if (suffix.isNotBlank() && h.toInt() !in 1..12) return@let ""
        val hour = if (suffix.isBlank()) h.toInt() else h.toInt() % 12 + if (suffix.equals("pm", true)) 12 else 0
        LocalTime.of(hour, m.toInt()).format(DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT))
    }.orEmpty()
    val lines = input.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
    val title = lines.firstOrNull {
        !it.contains("confirmation", true) && !it.contains("booking reference", true) &&
            !may.containsMatchIn(it) && !it.startsWith("From:", true)
    } ?: lines.firstOrNull().orEmpty()
    return Stop(kind, title.take(80), date, time, "")
}

fun itinerary(stops: List<Stop>, changed: Boolean, notes: Boolean): String = buildString {
    appendLine("Tokyo  /  18–26 May 2027")
    appendLine("Viaggio demo · All times local")
    for (stop in stops) {
        appendLine()
        appendLine("${stop.date} · ${stop.time}   ${stop.kind}")
        appendLine(stop.title)
        if (stop == outbound) appendLine("NH 208 · Gate ${if (changed) "B18" else "B12"} · Boards 10:25")
        if (notes && stop.note.isNotBlank()) appendLine(stop.note)
    }
}.trimEnd()
