package dev.viaggio

import org.junit.Assert.*
import org.junit.Test

class FlightLookupTest {
    @Test fun recognizesIataCodesAndRejectsOtherData() {
        assertEquals("NH208", iataNumber("Milan to Tokyo / nh 0208", fromTitle = true))
        assertEquals("6E242", iataNumber("6E-242"))
        assertEquals("U2738", iataNumber("U2 738"))
        assertEquals("AC12A", iataNumber("ac12a"))
        assertNull(iataNumber("NH208 extra"))
        assertNull(iataNumber("ANA208"))
        assertNull(iataNumber("AB0000"))
        assertNull(iataNumber("2027-05-18", fromTitle = true))
        assertNull(iataNumber("Milan to Tokyo", fromTitle = true))
    }

    private val now = FlightAttempt(4_000_000_000L, "booking", "service")
    private val day = 86_400_000L

    @Test fun legCapFollowsBothBookingAndRequestedFlight() {
        val recent = List(7) { now.copy(time = now.time - 1) }
        assertTrue(flightBudget(recent, now).available)
        assertFalse(flightBudget(recent + now, now.copy(booking = "copy")).available)
        assertFalse(flightBudget(recent + now, now.copy(service = "change")).available)
        assertTrue(flightBudget(recent + now, now.copy(booking = "next", service = "next")).available)
        assertEquals(8, flightBudget(recent + now, now.copy(time = now.time + day)).leg)
    }

    @Test fun accountCapCoversThirtyOneRollingDaysAcrossBookings() {
        val older = List(79) { now.copy(time = now.time - 30 * day) }
        assertEquals(FlightBudget(8, 1), flightBudget(older, now))
        assertFalse(flightBudget(older + now, now).available)
        assertEquals(FlightBudget(8, 79), flightBudget(older + now, now.copy(time = now.time + day)))
    }
}
