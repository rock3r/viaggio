package dev.viaggio

import org.junit.Assert.*
import org.junit.Test

class TripTest {
    @Test fun personalTripsSupportDatesBeyondTokyo() {
        for (date in listOf("4 October 2028", "Oct 4, 2028", "2028-10-04", "4 Oct 2028")) {
            val result = extractBooking("Train confirmation\nNaples to Rome\n$date, 3:21 PM", custom = true)
            assertEquals(Stop("Train", "Naples to Rome", "2028-10-04", "15:21", ""), result)
            assertTrue(result.valid)
            assertTrue(itinerary(listOf(result), false, false, "Italy").startsWith("Italy"))
        }
        assertFalse(extractBooking("Parking\n2027-02-29 12:45", true).valid)
        assertTrue(extractBooking("Parking\n2028-02-29 12:45", true).valid)
        assertFalse(extractBooking("Hotel\n2028-04-31 16:52", true).valid)
        assertFalse(extractBooking("Hotel\n2028-05-01 16:52\n", false).valid)
    }

    @Test fun importReviewsTheFourBookingKinds() {
        for (kind in kinds) {
            val draft = extractBooking("$kind confirmation\nTest booking\nMay 21 2027, 8:09 PM")
            assertEquals(Stop(kind, "Test booking", "21 May", "20:09", ""), draft)
            assertTrue(draft.valid)
        }
        assertEquals(Stop("Train", "Tokyo to Kamakura", "20 May", "09:16", ""), extractBooking(example))
    }

    @Test fun incompleteAndInvalidConfirmationsCannotBeSaved() {
        assertFalse(extractBooking("Reservation").valid)
        assertFalse(extractBooking("Hotel\nJune 19 2027 18:53").valid)
        assertFalse(extractBooking("Train 20 May 99:99").valid)
        assertFalse(extractBooking("Flight 20 May 2028 09:00").valid)
        assertFalse(extractBooking("Hotel May 21, 2026 15:00").valid)
        assertFalse(extractBooking("Train 20 May 18:02 PM").valid)
        assertEquals("00:35", extractBooking("Train 20 May 12:35am").time)
        assertEquals("12:35", extractBooking("Train 20 May 12:35 PM").time)
        assertFalse(outbound.copy(date = "27 May").valid)
        assertFalse(outbound.copy(title = " ").valid)
    }

    @Test fun manualAndImportedBookingsAreOrderedAndComparedByPublicFields() {
        val added = extractBooking(example)
        assertEquals(added, (baseTrip + added).sortedWith(stopOrder)[4])
        assertTrue(added.sameBooking(added.copy(title = "  TOKYO TO KAMAKURA  ", note = "seat 2")))
        assertFalse(added.sameBooking(added.copy(time = "12:45")))
    }

    @Test fun scopedSharingIncludesTheLatestGateAndOmitsNotesUnlessRequested() {
        val summary = itinerary(listOf(outbound), changed = true, notes = false)
        assertTrue(summary.contains("B18"))
        assertFalse(summary.contains("Hotel"))
        assertFalse(summary.contains("B12"))
        assertFalse(summary.contains(outbound.note))
        assertTrue(itinerary(baseTrip, false, true).contains(outbound.note))
    }
}
