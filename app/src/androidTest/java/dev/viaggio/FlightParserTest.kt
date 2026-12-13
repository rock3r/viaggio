package dev.viaggio

import java.time.LocalDate
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

// Android's org.json handles explicit null differently from many desktop implementations.
class FlightParserTest {
    private val date = LocalDate.of(2027, 5, 18)
    private val flight = """
        {
          "flight":{"iata":"NH208"},
          "flight_status":"active",
          "departure":{
            "iata":"MXP","timezone":"Europe/Rome",
            "scheduled":"2027-05-18T23:50:00+02:00","estimated":"2027-05-19T00:10:00+02:00",
            "actual":"2027-05-19T00:15:00+02:00","delay":25,"gate":"B18","terminal":"1"
          },
          "arrival":{
            "iata":"HND","timezone":"Asia/Tokyo",
            "scheduled":"2027-05-19T19:00:00+09:00","estimated":"2027-05-19T18:55:00+09:00",
            "actual":null,"gate":null,"baggage":"9"
          }
        }
    """.trimIndent()

    private fun parse(vararg rows: String) = matchingFlights(
        JSONObject("""{"data":[${rows.joinToString(",")}]}"""), "NH 208", date
    )

    @Test fun scheduledLocalDayWinsOverActualAndOnlyTheExactFlightMatches() {
        val leg = parse(flight, flight.replace("NH208", "NH207"),
            flight.replace("05-18", "05-17"), flight.replace("NH208", "NH208A")).single()
        assertEquals("In flight", leg.status)
        assertEquals(25L, leg.from.change)
        assertEquals(-5L, leg.to.change)
        assertEquals("B18", leg.from.gate)
        assertEquals("1", leg.from.terminal)
        assertEquals("9", leg.to.baggage)
        assertNull(leg.to.gate)
        assertNull(leg.to.actual)
        assertEquals(date.plusDays(1), leg.from.actual?.toLocalDate())
    }

    @Test fun utcTimestampIsConvertedToAirportDateBeforeFiltering() {
        val utc = flight.replace("2027-05-18T23:50:00+02:00", "2027-05-17T23:10:00Z")
        assertEquals(1, parse(utc).single().from.scheduled?.hour)
        assertTrue(parse(utc.replace("05-17", "05-18")).isEmpty())
    }

    @Test fun nullsAreMissingAndUnverifiableRowsAreExcluded() {
        val minimal = """{"flight":{"iata":"NH208"},"departure":{"scheduled":"2027-05-18T08:30:00+02:00","gate":null,"delay":null},"arrival":null}"""
        val result = parse(minimal, """{"flight":{"iata":"NH208"},"departure":{"scheduled":null}}""",
            """{"flight":null}""", """{"departure":null}""").single()
        assertEquals("Status unavailable", result.status)
        assertNull(result.from.change)
        assertNull(result.from.gate)
        assertNull(result.to.scheduled)
        assertNull(result.to.baggage)
        assertTrue(parse().isEmpty())
    }

    @Test fun distinctSegmentsSurviveWhileExactDuplicatesCollapse() {
        val alternate = flight.replace("MXP", "FCO").replace("23:50", "18:30")
        assertEquals(listOf("FCO", "MXP"), parse(flight, alternate, flight).map { it.from.airport })
    }
}
