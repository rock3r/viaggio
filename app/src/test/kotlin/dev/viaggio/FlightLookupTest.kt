package dev.viaggio

import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import org.junit.Assert.*
import org.junit.Test

class FlightLookupTest {
    private val date = "2026-09-08"
    private val query = FlightQuery.from(" sq 0025 ", date, "jfk", "Fra")!!
    private val sentinel = "test-only-not-a-key"
    private val snapshot = """{
        "flightKey":"SQ25:2026-09-08@JFK-FRA","carrierCode":"SQ","flightNumber":"25","date":"2026-09-08",
        "providerFlightId":"1407084032","fetchedAt":"2026-09-09T08:15:00.000Z","cached":true,
        "carrier":{"iata":"SQ","name":"Singapore Airlines"},"operatedBy":"Singapore Airlines",
        "codeshares":[{"carrier":"LH","name":"Lufthansa","flightNumber":"9761"}],
        "departure":{"airport":{"iata":"JFK","timezone":"America/New_York"},"terminal":"4","gate":"A6",
          "times":{"scheduledGate":{"utc":"2026-09-09T00:55:00.000Z","local":"2026-09-08T20:55:00.000"},
                   "estimatedGate":{"utc":"2026-09-09T01:20:00.000Z"},
                   "actualGate":{"utc":"2026-09-09T01:21:00.000Z","local":"2026-09-08T21:21:00.000"}}},
        "arrival":{"airport":{"iata":"FRA","timezone":"Europe/Berlin"},"terminal":"1","baggage":"16",
          "times":{"scheduledGate":{"utc":"2026-09-09T08:45:00.000Z","local":"2026-09-09T10:45:00.000"},
                   "estimatedGate":{"utc":"2026-09-09T09:00:00.000Z"}}},
        "status":{"label":"En route","phase":"en_route","delayed":true,"cancelled":false,"diverted":false},
        "alternates":[
          {"departureIata":"FRA","arrivalIata":"SIN","providerFlightId":"1407084031","selected":false},
          {"departureIata":"JFK","arrivalIata":"FRA","providerFlightId":"1407084032","selected":true}],
        "timeline":[],"equipment":{"iata":"388"}
    }"""

    private class Response(url: URL, private val code: Int, private val body: String) : HttpsURLConnection(url) {
        var closed = false
        override fun getResponseCode() = code
        override fun getInputStream() = body.byteInputStream()
        override fun disconnect() { closed = true }
        override fun usingProxy() = false
        override fun connect() = error("Unexpected network access")
        override fun getCipherSuite() = error("No TLS in fixture")
        override fun getServerCertificates() = error("No TLS in fixture")
        override fun getLocalCertificates() = error("No TLS in fixture")
    }

    private fun lookup(body: String = snapshot, flight: FlightQuery = query) =
        flight.checkFlight(sentinel) { Response(it, 200, body) }

    @Test fun onlySuggestsAnUnambiguousAirportPair() {
        assertEquals("JFK" to "FRA", guessAirports("New York (JFK) → Frankfurt (FRA)"))
        assertEquals("FCO" to "LIS", guessAirports("Rome FCO to Lisbon LIS"))
        assertEquals("HND" to "MXP", guessAirports("HND-MXP"))
        for (route in listOf("JFK to JFK", "JFK → FRA → SIN", "PNR → FRA", "Rome to Lisbon", "LHR/LGW to FCO", "FCO to LIS via CDG")) {
            assertNull(guessAirports(route))
        }
    }

    @Test fun onlySuggestsASingleStandaloneFlightNumber() {
        assertEquals("NH 208", guessFlightNumber("ANA NH 208"))
        assertEquals("3U008A", guessFlightNumber("Flight: 3u008a"))
        assertEquals("A33160", guessFlightNumber("A33160"))
        for (text in listOf("May 14", "NH208 / NH209", "PNR SQ25", "Ref: AB1234", "NH208 private notes", "123456")) {
            assertEquals("", guessFlightNumber(text))
        }
    }

    @Test fun rejectsMalformedInputsBeforeARequestCanBeMade() {
        for (number in listOf("SQ", "SQ0000", "SQ12345", "SQA25", "SQ2/5", "SQ25?refresh=true")) {
            assertNull(FlightQuery.from(number, date, "JFK", "FRA"))
        }
        assertNull(FlightQuery.from("SQ25", "2026-02-29", "JFK", "FRA"))
        assertNull(FlightQuery.from("SQ25", date, "JFK&flightId=1", "FRA"))
        assertNull(FlightQuery.from("SQ25", date, "JFK", "jfk"))
        for (key in listOf("", " ", "invalid\r\nother: header")) {
            assertTrue(query.checkFlight(key) { error("Invalid header reached transport") } is FlightError)
        }
    }

    @Test fun sendsOnlyTheConfirmedLegAndHeaderOnceWithoutRedirectsCachingOrEchoingSecrets() {
        for (code in listOf(302, 401, 404, 429, 503)) {
            val calls = mutableListOf<Response>()
            val error = query.checkFlight(sentinel) { url -> Response(url, code, sentinel).also { calls.add(it) } } as FlightError
            val connection = calls.single()
            assertEquals("https://api.flightbyte.dev/v1/flights/SQ/25/$date?origin=JFK&destination=FRA",
                connection.getURL().toString())
            assertEquals("GET", connection.requestMethod)
            assertEquals(mapOf("Accept" to listOf("application/json"), "x-api-key" to listOf(sentinel)),
                connection.requestProperties)
            assertFalse(connection.instanceFollowRedirects)
            assertFalse(connection.useCaches)
            assertTrue(connection.closed)
            assertFalse(error.message.contains(sentinel))
            if (code == 404) assertTrue(error.message.contains("No matching flight"))
            if (code == 429) assertTrue(error.message.contains("quota"))
        }
        val offline = query.checkFlight(sentinel) { throw IOException(sentinel) } as FlightError
        assertFalse(offline.message.contains(sentinel))
    }

    @Test fun usesTheScheduledOriginDateAndAirportLocalTimesWithActualAheadOfEstimated() {
        val flight = lookup() as CheckedFlight
        assertEquals("SQ25 · JFK → FRA", flight.leg)
        assertEquals("En route · Delayed · Operated by Singapore Airlines", flight.status)
        assertEquals(listOf(
            "Depart JFK · Terminal 4 · Gate A6\nScheduled 8 Sep 20:55 · Actual 8 Sep 21:21",
            "Arrive FRA · Terminal 1 · Baggage 16\nScheduled 9 Sep 10:45 · Estimated 9 Sep 11:00",
        ), flight.stops)
        assertEquals("FlightByte · 9 Sep 2026 08:15 UTC · Cached", flight.source)
        val sparse = snapshot.replace(",\"timezone\":\"Europe/Berlin\"", "").replace(",\"baggage\":\"16\"", "")
        assertEquals("Arrive FRA · Terminal 1\nScheduled 9 Sep 10:45", (lookup(sparse) as CheckedFlight).stops.last())
    }

    @Test fun labelsRunwayTimesAndKeepsAnOvernightDelayOnTheScheduledDate() {
        val delayed = snapshot.replace("actualGate", "actualRunway").replace("2026-09-08T21:21", "2026-09-09T00:21")
            .replace("2026-09-09T01:21", "2026-09-09T04:21")
        assertTrue((lookup(delayed) as CheckedFlight).stops.first().endsWith("Actual runway 9 Sep 00:21"))
    }

    @Test fun matchesAnExplicitCodeshareButNeverMixesAirlinesAndFlightNumbers() {
        val share = FlightQuery.from("LH 9761", date, "JFK", "FRA")!!
        assertEquals("LH9761 · JFK → FRA · Codeshare with SQ25", (lookup(flight = share) as CheckedFlight).leg)
        for (number in listOf("SQ9761", "LH25", "SQ25A")) {
            assertTrue(lookup(flight = FlightQuery.from(number, date, "JFK", "FRA")!!) is FlightError)
        }
    }

    @Test fun refusesWrongDatesRoutesAndAmbiguousOrInconsistentLegs() {
        for (bad in listOf(
            snapshot.replace("\"date\":\"2026-09-08\"", "\"date\":\"2026-09-09\""),
            snapshot.replace("2026-09-08T20:55", "2026-09-09T20:55"),
            snapshot.replace("\"iata\":\"JFK\"", "\"iata\":\"EWR\""),
            snapshot.replace("\"iata\":\"FRA\"", "\"iata\":\"MUC\""),
            snapshot.replace("\"FRA\",\"arrivalIata\":\"SIN\"", "\"JFK\",\"arrivalIata\":\"FRA\""),
            snapshot.replace("\"selected\":true", "\"selected\":false"),
            snapshot.replaceFirst("1407084032", "1407084031"),
        )) assertTrue(lookup(bad) is FlightError)
    }

    @Test fun neverDisplaysMalformedOrOversizedDataAsAFlight() {
        for (body in listOf("", "{}", sentinel, snapshot + " ".repeat(128 * 1024))) {
            val error = lookup(body) as FlightError
            assertFalse(error.message.contains(sentinel))
        }
    }
}
