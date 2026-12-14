package dev.viaggio

import org.junit.Assert.*
import org.junit.Test

class TripTest {
    @Test fun parsesOnlyLabelledDetails() {
        val mail = "Parking: P3\nLocation: T1\nMay 14 09:30\nRef: XY-100\nPrivate: name@email.it"
        assertEquals(Plan(Kind.Parking, "P3", "T1", "2027-05-14", "09:30", "Europe/Rome", "XY-100"), reviewEmail(mail))
        assertFalse(reviewEmail("Flight: NH 208\n13 May 09:00").validFor(demo))
        assertFalse(reviewEmail("Train: Express\n18 May 24:00").validFor(demo))
        assertFalse(reviewEmail("A message with 15 May 10:30").validFor(demo))
    }

    @Test fun publicCopiesOmitReferencesAndRespectScope() {
        val trip = demo.copy(plans = connections)
        val file = connections.exportTrip()
        for (plan in connections) {
            assertFalse(file.contains(plan.reference))
            assertFalse(trip.summary(false).contains(plan.reference))
            assertFalse(trip.summary(true).contains(plan.title))
            assertTrue(trip.summary(false).contains(plan.title))
        }
        assertTrue(trip.summary(true).contains("NH 208"))
        assertEquals(connections.map { it.copy(reference = "") }, importTrip(file))
    }

    @Test fun validatesBeforeMergingAndOrdersByLocalTime() {
        val first = Plan(Kind.Hotel, "Annex", "", "2027-05-15", "00:00", "Asia/Tokyo")
        val file = (connections + first + first).exportTrip()
        assertEquals(listOf("Annex", "Tokyo Monorail", "Hotel K5", "Shinkansen Hikari"),
            importTrip(file)?.map { it.title })
        assertNull(importTrip(file.replace("00:00", "00:60")))
        assertNull(importTrip(file.replace("viaggio/1", "viaggio/2")))
        assertNull(importTrip(file.dropLast(2)))
    }

    private val west = Itinerary("viaggio/2", "Honolulu", "2027-12-31", "2028-01-03", "Pacific/Honolulu", emptyList())

    @Test fun infersDatesAcrossNewYearAndOrdersAcrossTheDateLine() {
        val hotel = reviewEmail("Hotel: Pacific\n31 December 2027 17:00", west)
        val flight = reviewEmail("Flight: FJ 123\nJan 1 10:45\nZone: Pacific/Fiji\nPNR: PRIVATE", west)
        assertEquals("2028-01-01", flight.iso)
        assertEquals("2027-12-31T22:45:00Z", flight.start.toInstant().toString())
        assertEquals(listOf(flight, hotel), listOf(hotel, flight).inOrder())
        val trip = west.copy(plans = listOf(flight, hotel))
        assertTrue(trip.valid)
        val clean = trip.export()
        assertEquals(trip.copy(plans = listOf(flight.copy(reference = ""), hotel)), importPersonal(clean))
        for (copy in listOf(clean, trip.summary(true), trip.summary(false))) {
            assertTrue(copy.contains("Honolulu") && copy.contains("FJ 123"))
            assertFalse(copy.contains("Tokyo") || copy.contains("NH 208") || copy.contains("PRIVATE"))
        }
        assertFalse(trip.summary(true).contains("Pacific\n"))
        assertNull(importPersonal(clean.replace("\"kind\"", "\"reference\":\"bad\",\"kind\"")))
        assertNull(importPersonal(clean.replace("Pacific/Fiji", "Mars/Base")))
        assertNull(importPersonal(clean.replace("2028-01-01", "2028-01-04")))
    }

    @Test fun validLeapDatesAndDaylightSavingGaps() {
        val spring = west.copy(start = "2028-02-26", end = "2028-04-01", zone = "Europe/Rome")
        assertTrue(reviewEmail("Train: Ponte\nFebruary 29, 2028 18:04", spring).validFor(spring))
        assertFalse(reviewEmail("Train: Ponte\n2028-02-30 18:04", spring).validFor(spring))
        assertFalse(reviewEmail("Flight: AZ 112\n2028-03-26 02:30", spring).validFor(spring))
        assertTrue(reviewEmail("Flight: AZ 112\n2028-03-26 03:00", spring).validFor(spring))
        assertNull(importPersonal(west.export().replace("2027-12-31", "2028-01-05")))
        assertEquals(west, importPersonal(west.export()))
    }
}
