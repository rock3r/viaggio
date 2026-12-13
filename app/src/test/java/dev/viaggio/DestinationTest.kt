package dev.viaggio

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class DestinationTest {
    private val today = LocalDate.of(2028, 2, 20)

    @Test fun sixteenDayHorizonIsInclusiveInDestinationCalendar() {
        val lastDay = LocalDate.of(2028, 3, 6)
        assertTrue(forecastRange(listOf(lastDay), today).startsWith("Trip forecast"))
        assertTrue(forecastRange(listOf(lastDay.plusDays(1)), today).startsWith("Check back"))
        assertEquals(
            forecastRange(listOf(today, lastDay), today),
            forecastRange(listOf(today.plusDays(20), today.minusDays(1)), today)
        )
    }

    @Test fun emptyAndCompletedTripsDoNotImplyAvailableDailyForecasts() {
        assertTrue(forecastRange(emptyList(), today).startsWith("Add a dated booking"))
        assertTrue(forecastRange(listOf(today.minusDays(1)), today).contains("past dates"))
        assertTrue(forecastRange(listOf(today), today).startsWith("Trip forecast"))
    }

    @Test fun wmoConditionsDistinguishFreezingAndMissingData() {
        assertEquals("Clear", weatherLabel(0))
        assertEquals("Rain", weatherLabel(63))
        assertEquals("Freezing rain", weatherLabel(66))
        assertEquals("Thunderstorm with hail", weatherLabel(99))
        assertEquals("Conditions unavailable", weatherLabel(-1))
    }
}
