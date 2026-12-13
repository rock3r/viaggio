package dev.viaggio

import java.util.Base64
import org.junit.Assert.*
import org.junit.Test

class ConfirmationTest {
    private val first = """
        BEGIN:VEVENT
        UID:PRIVATE
        SUMMARY:Train Roma\, Tiburtina to
          Firenze
        DTSTART;TZID=Europe/Rome:20280421T090500
        DTEND;TZID=Europe/Rome:20280421T120000
        DESCRIPTION:Private notes
        BEGIN:VALARM
        TRIGGER:-PT15M
        END:VALARM
        END:VEVENT
    """.trimIndent()
    private fun calendar(event: String) = "BEGIN:VCALENDAR\n$event\nEND:VCALENDAR".replace("\n", "\r\n")

    @Test fun onlyFirstEventIsShownWithExplicitWarning() {
        val content = calendar(first + "\n" + first.replace("Roma", "Paris"))
        val result = prepareConfirmation(content, "text/calendar")
        assertTrue(result.notice.contains("Only the first"))
        for (omission in listOf("PRIVATE", "Private notes", "VALARM", "DTEND", "Paris")) {
            assertFalse(result.text.contains(omission))
        }
        val expected = Stop("Train", "Train Roma, Tiburtina to Firenze", "2028-04-21", "09:05", "", "Europe/Rome")
        assertEquals(expected, extractBooking(result.text, true))
        assertEquals(expected, extractBooking(content, true))
    }

    @Test fun missingZoneConversionAndIncompleteEventsRequireReview() {
        val utc = prepareConfirmation(calendar(first.replace("T090500", "T090500Z")))
        assertTrue(utc.notice.contains("UTC"))
        assertEquals("", extractBooking(utc.text, true).date)
        val allDay = extractBooking(calendar(first.replace("T090500", "")), true)
        assertEquals("2028-04-21", allDay.date)
        assertEquals("", allDay.time)
        assertFalse(extractBooking(calendar(first.replace("T090500", "T246100")), true).valid)
        assertFalse(extractBooking(calendar(first.replace("20280421", "20280230")), true).valid)
        assertFalse(extractBooking(calendar(first.replace("END:VEVENT", "")), true).valid)
        assertFalse(extractBooking(calendar("METHOD:CANCEL\n$first"), true).valid)
    }

    @Test fun rawHtmlDropsActiveContentAndNeverFollowsLinks() {
        val body = """<html><head><title>Payment 20 May 2028</title></head>
            <script>Flight 23 May 2028 09:00</script><img src="https://invalid.example">
            <p>Hotel confirmation</p><p>Hotel A &amp; B</p>
            <table><tr><td>Check-in</td><td>5&nbsp;October&nbsp;2028</td><td>14&#58;00</td></tr>
            <tr><td>Check-out</td><td>8 October 2028</td><td>10:00</td></tr></table></html>"""
        val result = prepareConfirmation(body, "text/html")
        assertFalse(result.text.contains("https"))
        assertEquals(Stop("Hotel", "Hotel A & B", "2028-10-05", "14:00", ""), extractBooking(result.text, true))
    }

    @Test fun messageSelectsBodyAndIgnoresTransportHeadersAndAttachments() {
        val message = """
            From: sender@example.invalid
            Date: Thu, 3 Oct 2024 12:45:00 +0100
            Subject: =?utf-8?Q?Train_confirmation?=
            MIME-Version: 1.0
            Content-Type: multipart/mixed;
             boundary="mixed"

            --mixed
            Content-Type: text/plain
            Content-Disposition: attachment

            Hotel 1 May 2028 08:00
            --mixed
            Content-Type: text/plain; charset=UTF-8
            Content-Transfer-Encoding: quoted-printable

            Milano to Lu=
            gano
            Departure 21 aprile 2028 09=3A16
            Arrival 21 aprile 2028 10=3A45
            --mixed--
        """.trimIndent()
        val result = confirmationBytes(message.toByteArray(), "message/rfc822")
        assertFalse(result.text.contains("sender"))
        assertFalse(result.text.contains("Hotel"))
        assertEquals(Stop("Train", "Milano to Lugano", "2028-04-21", "09:16", ""), extractBooking(result.text, true))
    }

    @Test fun base64AndMalformedMail() {
        val headers = "Content-Type: text/plain; charset=utf-8\nContent-Transfer-Encoding: base64\n\n"
        val body = Base64.getEncoder().encodeToString(example.toByteArray())
        val result = prepareConfirmation(headers + body, "message/rfc822")
        assertEquals(extractBooking(example), extractBooking(result.text))
        assertTrue(prepareConfirmation(headers + "***", "message/rfc822").text.isEmpty())
    }

    @Test fun ambiguousNumericAndMultipleDatesAreNeverGuessed() {
        assertEquals("", extractBooking("Train 06/07/2028 08:00", true).date)
        assertEquals("2028-06-17", extractBooking("Train 06/17/2028 08:00", true).date)
        assertEquals("2028-06-17", extractBooking("Train 17/06/2028 08:00", true).date)
        val two = extractBooking("Flight 2027-05-01 09:00\nFlight 2027-05-02 12:40", true)
        assertEquals("", two.date)
        assertEquals("", two.time)
        assertFalse(extractBooking("Hotel 2027-05-01 23:30 UTC", true).valid)
        assertFalse(extractBooking("Train 2027-05-01T10:00:00Z", true).valid)
    }

    @Test fun explicitDepartureBeatsBoardingAndPayment() {
        val draft = extractBooking("Flight confirmation\nNH 208 Milan to Tokyo\nBooking date 6 May 2027 08:00\nBoarding 10:25\nDeparture 18 May 2027 11:10\nArrival 19 May 2027 07:30", true)
        assertEquals(Stop("Flight", "NH 208 Milan to Tokyo", "2027-05-18", "11:10", ""), draft)
    }

    @Test fun hotelArrivalAndCompactClockLabels() {
        val hotel = extractBooking("Hotel Kumo\nArrival 19 May 2027, 15:00\nDeparture 26 May 2027, 11:00", true)
        assertEquals(Stop("Hotel", "Hotel Kumo", "2027-05-19", "15:00", ""), hotel)
        val parking = extractBooking("Parking P2\nDate: 25 October 2028\nTime:08:09", true)
        assertEquals(Stop("Parking", "Parking P2", "2028-10-25", "08:09", ""), parking)
    }

    @Test fun rejectsOversizeOrCorruptStreamsInsteadOfTruncating() {
        assertEquals("", confirmationBytes(ByteArray(maxConfirmationBytes + 1), "text/plain").text)
        assertEquals("", confirmationBytes(byteArrayOf(0xc3.toByte()), "text/plain").text)
        assertEquals("", confirmationBytes(byteArrayOf(0, 1, 2), "text/plain").text)
        assertEquals("", prepareConfirmation(example + "x".repeat(maxReviewChars)).text)
        assertFalse(extractBooking(example + "x".repeat(maxReviewChars)).valid)
    }
}
