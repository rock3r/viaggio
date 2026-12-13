package dev.viaggio

import java.time.LocalTime
import java.time.LocalDate
import java.time.format.ResolverStyle
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class Page { Today, Plan, Flight, Add, Share, Booking, Trips }

val kinds = listOf("Flight", "Hotel", "Train", "Parking")
val dates = (18..26).map { "$it May" }

data class Stop(val kind: String, val title: String, val date: String, val time: String, val note: String, val zoneId: String = "") {
    val valid get() = kind in kinds && title.isNotBlank() && title.length <= 80 && (date in dates || date.asTripDate() != null) && title.none { it.isISOControl() } &&
        note.length <= 240 && (zoneId.isEmpty() || runCatching { java.time.ZoneId.of(zoneId) }.isSuccess) && Regex("""(?:[01]\d|2[0-3]):[0-5]\d""").matches(time)

    fun localOffsets(): List<java.time.ZoneOffset>? {
        if (zoneId.isBlank() || !valid) return null
        return java.time.ZoneId.of(zoneId).rules.getValidOffsets(day().atTime(LocalTime.parse(time)))
    }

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
fun String.asTripDate(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()?.takeIf { it.year in 1900..2199 }
fun Stop.day(): LocalDate = date.asTripDate() ?: LocalDate.of(2027, 5, date.take(2).toInt())

private val calendarPattern = Regex(
    """(?i)(?<![\p{L}\d])(?:\d{4}-\d{2}-\d{2}|\d{1,2}[/.-]\d{1,2}[/.-]\d{4}|\d{1,2} [a-z]{3,9} \d{4}|[a-z]{3,9} \d{1,2},? \d{4})(?!\d)"""
)
private val demoDay = Regex("""(?i)\b(?:(1[89]|2[0-6]) may|may (1[89]|2[0-6]))\b(?!,? +\d{4}\b)""")
private val localFormats = listOf(Locale.ENGLISH, Locale.ITALIAN).flatMap { language ->
    listOf("d MMM uuuu", "MMM d uuuu", "d MMMM uuuu", "MMMM d uuuu").map {
        java.time.format.DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern(it)
            .toFormatter(language).withResolverStyle(ResolverStyle.STRICT)
    }
}

private fun readDate(raw: String): String {
    raw.asTripDate()?.let { return it.toString() }
    val numbers = Regex("""(\d{1,2})([/.-])(\d{1,2})\2(\d{4})""").matchEntire(raw)
    if (numbers != null) {
        val (first, _, second, year) = numbers.destructured
        val a = first.toInt()
        val b = second.toInt()
        if (a in 1..12 && b in 1..12 && a != b) return ""
        val date = runCatching { LocalDate.of(year.toInt(), minOf(a, b), maxOf(a, b)) }.getOrNull()
        return date?.toString()?.asTripDate()?.toString().orEmpty()
    }
    for (format in localFormats) {
        val parsed = runCatching { LocalDate.parse(raw.replace(",", ""), format) }.getOrNull()
        if (parsed != null && parsed.year in 1900..2199) return parsed.toString()
    }
    return ""
}

fun parseDay(text: String): String =
    calendarPattern.findAll(text).map { readDate(it.value) }.distinct().singleOrNull().orEmpty()

internal fun bookingDay(iso: String, custom: Boolean): String =
    if (custom) iso else iso.asTripDate()?.takeIf { it.year == 2027 && it.monthValue == 5 && it.dayOfMonth in 18..26 }
        ?.let { "${it.dayOfMonth} May" }.orEmpty()

private val categories = mapOf(
    "Hotel" to Regex("""(?i)\b(hotel|hostel|resort|accommodation|albergo|pernottamento|stay|room)\b"""),
    "Parking" to Regex("""(?i)\b(parking|car park|parcheggio)\b"""),
    "Train" to Regex("""(?i)\b(train|rail|railway|railroad|shinkansen|eurostar|treno|trenitalia|frecciarossa|intercity|tgv)\b"""),
    "Flight" to Regex("""(?i)\b(flights?|airways|airlines?|boarding pass|volo|airfare)\b""")
)
internal fun bookingKind(text: String): String {
    val matches = categories.filter { (_, pattern) -> pattern.containsMatchIn(text) }.keys
    if (matches.size == 1) return matches.first()
    val labeled = matches.filter { Regex("""(?i)\b$it (confirmation|booking|reservation)\b""").containsMatchIn(text) }
    if (labeled.size == 1) return labeled.first()
    if (matches.isNotEmpty()) return ""
    return when {
        Regex("""\b(?:[A-Z]{2}|[A-Z]\d|\d[A-Z])[ -]?\d{1,4}[A-Z]?\b""").containsMatchIn(text) -> "Flight"
        Regex("""(?i)\b(park|park & ride)\b""").containsMatchIn(text) -> "Parking"
        Regex("""(?i)\bexpress\b""").containsMatchIn(text) -> "Train"
        else -> ""
    }
}

private val clockPattern = Regex(
    """(?i)(?<![\d+-])(?<!\d:)([0-2]?\d):([0-5]\d)(?::([0-5]\d))?(?: *(am|pm))?(?![\d:])"""
)
private val administrative = Regex(
    """(?i)^(?:from|to|cc|bcc|reply-to|sent|received|subject|message-id|issued|booked on|order date|payment|total|https?)\s*[:#-]"""
)
private val metadata = Regex("""(?i)^(?:booked on|issued on|payment date|date of (?:purchase|issue)|booking date|purchase date|(?:booking|reservation|confirmation) (?:reference|id|code|number))\b""")
private val departure = Regex("""(?i)\b(?:departure|departs?|departing|partenza|entry|pick[ -]?up|ingresso)\b""")
private val checkIn = Regex("""(?i)\b(?:check[ -]?in|arrival|arrivo)\b""")
private val checkOut = Regex("""(?i)\b(?:check[ -]?out|departure|partenza)\b""")
private val endMarker = Regex("""(?i)\b(?:arrival|arrives?|arriving|arrivo|return|check[ -]?out|exit|uscita|boarding(?! pass)|check[ -]?in)\b""")
private val spaces = Regex("""[\t \u00a0\u202f]+""")
private val universalTime = Regex("""(?i)^(?:UTC|GMT|Z)\b""")

private fun clocks(raw: String): List<String> = clockPattern.findAll(raw).map { match ->
    val (hour, minute, seconds, period) = match.destructured
    val h = hour.toInt()
    val after = raw.substring(match.range.last + 1, minOf(raw.length, match.range.last + 13)).trimStart()
    if (h > 23 || period.isNotEmpty() && h !in 1..12 || seconds.isNotEmpty() && seconds != "00" ||
        universalTime.containsMatchIn(after)) return@map ""
    val value = if (period.isBlank()) h else h % 12 + if (period.equals("pm", true)) 12 else 0
    LocalTime.of(value, minute.toInt()).format(DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT))
}.toList()

private fun plainBooking(input: String, custom: Boolean): Stop {
    val mailHeaders = Regex("""(?im)^(?:from|sent|received|message-id):""").containsMatchIn(input)
    val lines = input.lineSequence().map { it.trim().replace(spaces, " ") }
        .filter { it.isNotBlank() && !(mailHeaders && it.startsWith("Date:", true)) &&
            !administrative.containsMatchIn(it) && !metadata.containsMatchIn(it) }
        .toList()
    val kind = bookingKind(lines.joinToString("\n"))
    val primary = if (kind == "Hotel") checkIn else departure
    val secondary = if (kind == "Hotel") checkOut else endMarker
    val candidates = lines.map { line ->
        val start = primary.find(line)?.range?.first
        val end = secondary.find(line, start ?: 0)?.range?.first
        val part = if (end != null) line.take(end) else line
        val all = calendarPattern.findAll(part).map { bookingDay(readDate(it.value), custom) }.toList()
        val day = if (custom || all.isNotEmpty()) all else demoDay.findAll(part).map {
            it.groupValues.drop(1).first(String::isNotEmpty) + " May"
        }.toList()
        Triple(start != null, day, clocks(part.substring(start ?: 0)))
    }
    fun choose(field: (Triple<Boolean, List<String>, List<String>>) -> List<String>): String {
        val explicit = candidates.filter { it.first }.flatMap(field)
        return explicit.ifEmpty { candidates.flatMap(field) }.distinct().singleOrNull().orEmpty()
    }
    val title = lines.firstOrNull {
        !it.contains("confirmation", true) && !calendarPattern.containsMatchIn(it) &&
            !demoDay.containsMatchIn(it) && !clockPattern.containsMatchIn(it) && !it.contains('@')
    } ?: lines.firstOrNull().orEmpty().takeUnless { it.contains('@') }.orEmpty()
    return Stop(kind, title.take(80), choose { it.second }, choose { it.third }, "")
}

fun extractBooking(text: String, custom: Boolean = false): Stop {
    val input = prepareConfirmation(text).text
    val event = calendarBooking(input, custom)
    return event ?: plainBooking(input, custom)
}

fun itinerary(stops: List<Stop>, changed: Boolean, notes: Boolean, name: String? = null): String = buildString {
    appendLine(name ?: "Tokyo  /  18–26 May 2027")
    appendLine(if (name == null) "Viaggio demo · All times local" else "Viaggio · All times local")
    for (stop in stops) {
        appendLine()
        appendLine("${stop.date} · ${stop.time}   ${stop.kind}")
        if (stop.zoneId.isNotBlank()) appendLine(stop.zoneId)
        appendLine(stop.title)
        if (stop == outbound) appendLine("NH 208 · Gate ${if (changed) "B18" else "B12"} · Boards 10:25")
        if (notes && stop.note.isNotBlank()) appendLine(stop.note)
    }
}.trimEnd()
