package dev.viaggio

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale

/** Reviewable content only. A failed import always leaves the manual form available. */
data class Confirmation(val text: String, val notice: String = "")

internal const val maxConfirmationBytes = 256 * 1024
internal const val maxReviewChars = 12_000
internal const val sizeHint = "Share a file up to 256 KiB or paste just the booking details."
internal const val manualHint = "Couldn’t read this confirmation. Paste the details or enter the booking manually."
private const val lengthHint = "Select up to 12,000 characters for one booking and share again."

private val calendarStart = Regex("""(?im)^BEGIN:(?:VCALENDAR|VEVENT)\s*$""")
private val htmlStart = Regex("""(?i)<(?:!doctype html|html|body|table|div|p|br|span|b|strong)(?:\s|/?>)""")
private val mailStart = Regex("""(?im)^(?:mime-version|content-type|message-id):""")
private val unsafeFormatting = Regex("""[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F\u202A-\u202E\u2066-\u2069]""")

fun prepareConfirmation(text: String, mime: String = "text/plain", subject: String = ""): Confirmation {
    if (text.length > maxConfirmationBytes) return Confirmation("", sizeHint)
    val raw = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').trim()
    val type = mime.substringBefore(';').trim().lowercase()
    if (type == "message/rfc822" || mailStart.containsMatchIn(raw.substringBefore("\n\n").take(4096))) {
        return confirmationBytes(raw.toByteArray(), "message/rfc822")
    }
    return prepareBody(raw, type, subject)
}

private fun prepareBody(raw: String, type: String, subject: String): Confirmation {
    if (type in calendarTypes || calendarStart.containsMatchIn(raw)) return reviewCalendar(raw)
    val body = if (type == "text/html" || htmlStart.containsMatchIn(raw)) htmlText(raw) else raw
    val title = subject.replace(Regex("""[\r\n]+"""), " ").trim()
    val clean = (if (title.isNotBlank() && !body.startsWith(title)) "$title\n$body" else body)
        .replace(unsafeFormatting, "").trim()
    return when {
        clean.length > maxReviewChars -> Confirmation("", lengthHint)
        clean.isBlank() -> Confirmation("", manualHint)
        else -> Confirmation(clean)
    }
}

internal val calendarTypes = setOf("text/calendar", "application/ics", "application/x-ical")
internal val confirmationTypes = calendarTypes + setOf("text/plain", "text/html", "message/rfc822")

// Decode text only. No WebView, external resources, CSS evaluation or link resolution.
private fun htmlText(raw: String): String {
    val result = StringBuilder()
    var at = 0
    while (at < raw.length) {
        val next = raw.indexOf('<', at)
        if (next < 0) { result.append(raw, at, raw.length); break }
        result.append(raw, at, next)
        if (raw.startsWith("<!--", next)) {
            val end = raw.indexOf("-->", next + 4)
            if (end < 0) break
            at = end + 3
            continue
        }
        val end = raw.indexOf('>', next + 1)
        if (end < 0) break
        val tag = raw.substring(next + 1, end).trimStart().takeWhile { it.isLetter() || it == '/' }
            .trimEnd('/').lowercase()
        at = end + 1
        when (tag) {
            "script", "style", "head", "template", "noscript", "svg" -> {
                val last = raw.indexOf("</$tag>", at, ignoreCase = true)
                if (last < 0) break
                at = last + tag.length + 3
            }
            "br", "hr", "div", "/div", "p", "/p", "tr", "/tr", "li", "/li", "h", "/h" -> result.append('\n')
            "td", "/td", "th", "/th" -> result.append(' ')
        }
    }
    val decoded = Regex("""&(#x[\dA-Fa-f]{1,6}|#\d{1,7}|[a-zA-Z]{2,8});""").replace(result) { match ->
        val value = match.groupValues[1]
        when (value.lowercase()) {
            "nbsp", "thinsp", "ensp", "emsp" -> " "
            "amp" -> "&"
            "quot" -> "\""
            "apos" -> "'"
            "lt" -> "<"
            "gt" -> ">"
            "ndash" -> "–"
            "rarr" -> "→"
            else -> {
                val n = if (value.startsWith("#x")) value.drop(2).toIntOrNull(16)
                    else value.removePrefix("#").toIntOrNull()
                if (n != null && n in 32..0x10ffff && n !in 0xd800..0xdfff) String(Character.toChars(n))
                else match.value
            }
        }
    }
    return decoded.lineSequence().map { it.trim() }.filter(String::isNotEmpty).joinToString("\n")
}

private fun reviewCalendar(raw: String): Confirmation {
    // Folded RFC 5545 lines continue after exactly one space or tab.
    val lines = raw.replace(Regex("""\n[ \t]"""), "").lines()
    val first = lines.indexOfFirst { it.equals("BEGIN:VEVENT", true) }
    if (first < 0) return Confirmation("", "No calendar event found. Enter the booking manually.")
    val event = mutableListOf<String>()
    var depth = 0
    var ended = false
    for (line in lines.drop(first + 1)) {
        if (line.equals("BEGIN:VEVENT", true)) break
        if (line.equals("END:VEVENT", true)) { ended = depth == 0; break }
        if (line.startsWith("BEGIN:", true)) { depth++; continue }
        if (line.startsWith("END:", true)) { depth--; continue }
        if (depth == 0) event += line
    }
    if (!ended) return Confirmation("", "Incomplete calendar event. Enter the booking manually.")
    if (lines.any { it.equals("METHOD:CANCEL", true) } || event.any { it.equals("STATUS:CANCELLED", true) }) {
        return Confirmation("", "This event was cancelled. Check your existing booking.")
    }
    fun fields(name: String) = event.filter { it.substringBefore(':').substringBefore(';').equals(name, true) }
    val summary = fields("SUMMARY").singleOrNull()?.substringAfter(':', "").orEmpty()
        .replace(Regex("""\\[nN]"""), " ").replace("\\,", ",").replace("\\;", ";")
        .replace(unsafeFormatting, "").trim()
    val start = fields("DTSTART").singleOrNull()
    val categories = fields("CATEGORIES").firstOrNull()?.substringAfter(':', "").orEmpty()
    val canonical = buildString {
        appendLine("BEGIN:VEVENT")
        appendLine("SUMMARY:$summary")
        if (categories.isNotBlank()) appendLine("CATEGORIES:$categories")
        if (start != null) appendLine(start)
        append("END:VEVENT")
    }
    if (canonical.length > maxReviewChars) return Confirmation("", lengthHint)
    val draft = calendarBooking(canonical, true) ?: return Confirmation("", manualHint)
    val warnings = buildList {
        if (lines.count { it.equals("BEGIN:VEVENT", true) } > 1) add("Only the first calendar event is shown. Add other events separately.")
        if (fields("RRULE").isNotEmpty() || fields("RDATE").isNotEmpty()) add("Repeats are omitted.")
        when {
            start?.endsWith("Z", true) == true -> add("UTC start. Enter the local date and time.")
            draft.date.isBlank() -> add("Enter the local date and time.")
            draft.time.isBlank() -> add("Enter the local time.")
            else -> add("Check the event’s local time. Only the start is imported.")
        }
        if (draft.kind.isBlank()) add("Choose a booking type.")
    }
    return Confirmation(canonical, warnings.joinToString(" "))
}

internal fun calendarBooking(input: String, custom: Boolean): Stop? {
    if (!input.startsWith("BEGIN:VEVENT\n")) return null
    val lines = input.lines()
    val title = lines.firstOrNull { it.startsWith("SUMMARY:") }?.substringAfter(':').orEmpty()
    val categories = lines.firstOrNull { it.startsWith("CATEGORIES:") }.orEmpty()
    val raw = lines.firstOrNull { it.substringBefore(';').substringBefore(':').equals("DTSTART", true) }
        ?.substringAfter(':', "").orEmpty()
    val match = Regex("""(\d{8})(?:T(\d{2})(\d{2})(?:00)?)?""").matchEntire(raw)
    val date = match?.let { runCatching {
        LocalDate.parse(it.groupValues[1], DateTimeFormatter.BASIC_ISO_DATE).toString().asTripDate()
    }.getOrNull() }
    val time = if (date == null) "" else runCatching {
        LocalTime.of(match.groupValues[2].toInt(), match.groupValues[3].toInt())
            .format(DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT))
    }.getOrDefault("")
    val zone = if (custom) lines.firstOrNull { it.startsWith("DTSTART;",ignoreCase=true) }
        ?.substringBefore(':')?.split(';')?.firstOrNull { it.startsWith("TZID=",ignoreCase=true) }
        ?.substringAfter('=')?.trim('"')?.takeIf { runCatching { java.time.ZoneId.of(it) }.isSuccess }.orEmpty()
        else ""
    return Stop(bookingKind("$title\n$categories"), title.take(80), bookingDay(date?.toString().orEmpty(), custom), time, "", zone)
}

private fun decoded(bytes: ByteArray, encoding: String): String {
    val charset = Charset.forName(encoding)
    require(charset.name() in setOf("UTF-8", "US-ASCII", "ISO-8859-1", "windows-1252", "UTF-16", "UTF-16BE", "UTF-16LE"))
    val value = charset.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
    require('\u0000' !in value)
    return value.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n').trim()
}

private fun quotedPrintable(body: String): ByteArray {
    val output = ByteArrayOutputStream()
    var i = 0
    while (i < body.length) {
        val c = body[i++]
        when {
            c != '=' -> output.write(c.code)
            body.getOrNull(i) == '\n' -> i++
            else -> {
                output.write(body.substring(i, i + 2).toInt(16))
                i += 2
            }
        }
    }
    return output.toByteArray()
}

private val encodedWord = Regex("""=\?([^?\s]{1,32})\?([bBqQ])\?([^?]{1,500})\?=""")
private fun decodeSubject(raw: String): String = encodedWord.replace(raw) { word ->
    val (charset, kind, value) = word.destructured
    val bytes = if (kind.equals("B", true)) Base64.getDecoder().decode(value)
        else quotedPrintable(value.replace('_', ' '))
    decoded(bytes, charset)
}

private fun String.parameter(name: String): String? =
    Regex("""(?i);\s*$name\s*=\s*(?:"([^"\n]{1,100})"|([^;\s"]{1,100}))""")
        .find(this)?.groupValues?.drop(1)?.firstOrNull { it.isNotBlank() }

private data class MailPart(val type: String, val body: String, val subject: String)

// ISO-8859-1 maps one byte to one character so MIME boundaries can be split before charset decoding.
private fun readMail(source: String, depth: Int = 0): MailPart? {
    if (depth > 4) return null
    val split = source.indexOf("\n\n")
    if (split !in 0..32_768) return null
    val headers = source.take(split).replace(Regex("""\n[ \t]+"""), " ").lines().associate {
        it.substringBefore(':').lowercase() to it.substringAfter(':', "").trim()
    }
    if (headers["content-disposition"]?.startsWith("attachment", true) == true) return null
    val content = headers["content-type"] ?: "text/plain"
    val type = content.substringBefore(';').trim().lowercase()
    val body = source.substring(split + 2)
    val subject = if (depth > 0) "" else runCatching { decodeSubject(headers["subject"].orEmpty()) }.getOrDefault("")
    if (type.startsWith("multipart/")) {
        val boundary = content.parameter("boundary") ?: return null
        val markers = Regex("(?m)^--${Regex.escape(boundary)}(--)?[ \\t]*$").findAll(body).take(33).toList()
        val parts = markers.zipWithNext().mapNotNull { (start, end) ->
            if (start.groupValues[1].isNotEmpty()) return@mapNotNull null
            val sub = body.substring(start.range.last + 1, end.range.first).trim('\n')
            runCatching { readMail(sub, depth + 1) }.getOrNull()
        }
        val pick = parts.firstOrNull { it.type in calendarTypes } ?: parts.firstOrNull { it.type == "text/plain" }
            ?: parts.firstOrNull() ?: return null
        return pick.copy(subject = subject)
    }
    if (type !in confirmationTypes || type == "message/rfc822") return null
    val bytes = when (headers["content-transfer-encoding"]?.lowercase()) {
        "base64" -> Base64.getDecoder().decode(body.filterNot { it.isWhitespace() })
        "quoted-printable" -> quotedPrintable(body)
        "7bit", "8bit", "binary", null -> body.toByteArray(Charsets.ISO_8859_1)
        else -> return null
    }
    val raw = decoded(bytes, content.parameter("charset") ?: "UTF-8")
    return if (raw.isBlank()) null else MailPart(type, raw, subject)
}

internal fun confirmationBytes(bytes: ByteArray, mime: String): Confirmation {
    if (bytes.size > maxConfirmationBytes) return Confirmation("", sizeHint)
    return try {
        val type = mime.substringBefore(';').trim().lowercase()
        require(type in confirmationTypes)
        if (type == "message/rfc822") {
            val part = readMail(String(bytes, Charsets.ISO_8859_1).replace("\r\n", "\n")) ?: return Confirmation("", manualHint)
            val result = prepareBody(part.body, part.type, part.subject)
            if (result.text.isEmpty()) result else result.copy(notice = listOf(result.notice,
                "Review one message body. Attachments are skipped.").filter { it.isNotBlank() }.joinToString(" "))
        } else {
            val utf16 = bytes.size >= 2 && (bytes[0].toInt() == -1 && bytes[1].toInt() == -2 ||
                bytes[0].toInt() == -2 && bytes[1].toInt() == -1)
            prepareConfirmation(decoded(bytes, mime.parameter("charset") ?: if (utf16) "UTF-16" else "UTF-8"), type)
        }
    } catch (_: Exception) {
        Confirmation("", manualHint)
    }
}
