package dev.viaggio

import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class PersonalWidgetTest {
    private val zone = ZoneId.of("Europe/Paris")
    private val before = Instant.parse("2030-07-11T21:59:00Z")
    private val first = Stop("Train", "Train to Lyon", "2030-07-12", "00:00", "Private seat reference")
    private val second = Stop("Hotel", "Courtyard", "2030-07-12", "15:00", "Room key 0362")
    private val last = Stop("Flight", "Return flight", "2030-07-14", "08:00", "Reservation code XYZ")
    private val plan = TravelPlan("fr", "Lyon weekend", listOf(last, second, first))

    @Test fun departureZoneOverridesDestinationAndSortsByInstant() {
        val train = first.copy(zoneId = "Europe/Lisbon")
        val flight = last.copy(zoneId = "Europe/Rome", date = train.date, time = "00:30")
        val trip = plan.copy(bookings = listOf(train, flight))
        val next = widgetCard(plan.id, trip, zone, before).leg!!
        assertEquals(flight.title, next.title)
        assertEquals(Instant.parse("2030-07-11T22:30:00Z"), next.start)
        assertEquals("Europe/Rome", next.zone.id)
        assertEquals(train.title, widgetCard(plan.id, trip, zone, next.start.plusSeconds(60)).leg!!.title)
    }

    @Test fun detectsMissingAndRepeatedWallTimes() {
        val leg = first.copy(zoneId = "Europe/Rome", date = "2027-03-28", time = "02:30")
        assertTrue(leg.localOffsets()!!.isEmpty())
        assertEquals(2, leg.copy(date = "2027-10-31").localOffsets()!!.size)
    }

    @Test fun requiresTheExplicitPersonalTripEvenWhenOtherTripsAreAvailable() {
        assertEquals(WidgetCard(WidgetPhase.Unlinked), widgetCard(null, plan, zone, before))
        assertEquals(WidgetCard(WidgetPhase.Removed), widgetCard("different", plan, zone, before))
        assertEquals(WidgetCard(WidgetPhase.Removed), widgetCard("fr", null, zone, before))
        val demo = TravelPlan("", "Tokyo", baseTrip)
        assertEquals(WidgetCard(WidgetPhase.Removed), widgetCard("", demo, zone, before))
    }

    @Test fun emptyAndCompletedAreDifferentAndDoNotResurfaceOldDetails() {
        val empty = widgetCard(plan.id, plan.copy(bookings = emptyList()), zone, before)
        val finished = widgetCard(plan.id, plan, zone, Instant.parse("2030-07-14T06:01:00Z"))
        assertEquals(WidgetCard(WidgetPhase.Empty, plan.name), empty)
        assertEquals(WidgetCard(WidgetPhase.Finished, plan.name), finished)
    }

    @Test fun localMidnightUsesDestinationDaylightSavingAndTheWholeMinute() {
        val card = widgetCard(plan.id, plan, zone, before)
        assertEquals("00:00", card.leg?.time)
        assertEquals("2030-07-12", card.leg?.day.toString())
        assertEquals(Instant.parse("2030-07-11T22:00:00Z"), card.leg?.start)
        val rollover = Instant.parse("2030-07-11T22:01:00Z")
        assertEquals(rollover, card.nextChange)
        assertEquals(first.title, widgetCard(plan.id, plan, zone, rollover.minusMillis(1)).leg?.title)
        assertEquals(second.title, widgetCard(plan.id, plan, zone, rollover).leg?.title)
    }

    @Test fun cyclesOnlyUpcomingRowsAndAlwaysSchedulesTheEarliestRollover() {
        val cards = (0..3).map { widgetCard(plan.id, plan, zone, before, it) }
        assertEquals(listOf(first.title, second.title, last.title, first.title), cards.map { it.leg?.title })
        assertEquals(1, cards.map { it.nextChange }.distinct().size)
        assertEquals(3, cards.first().count)
        assertEquals(2, cards[2].index)
        val later = widgetCard(plan.id, plan, zone, Instant.parse("2030-07-12T14:00:00Z"), 1)
        assertEquals(1, later.count)
        assertEquals(0, later.index)
        assertEquals(last.title, later.leg?.title)
    }

    @Test fun formattingStateNeverContainsNotesOrDemoSampleDates() {
        for (index in plan.bookings.indices) {
            val card = widgetCard(plan.id, plan, zone, before, index)
            assertFalse(plan.bookings.any { card.toString().contains(it.note) })
        }
        val mixed = plan.copy(bookings = baseTrip + plan.bookings)
        val card = widgetCard(mixed.id, mixed, zone, Instant.parse("2026-01-01T00:00:00Z"))
        assertEquals(first.title, card.leg?.title)
        assertEquals(3, card.count)
    }

    @Test fun tiedTimesHaveStableOrderAfterLibraryEdits() {
        val simultaneous = second.copy(time = first.time)
        val edited = plan.copy(bookings = listOf(first, simultaneous))
        val reversed = edited.copy(bookings = edited.bookings.reversed())
        val initial = widgetCard(plan.id, edited, zone, before)
        assertEquals(initial, widgetCard(plan.id, reversed, zone, before))
        assertEquals(simultaneous.title, initial.leg?.title)
        assertEquals(first.title, widgetCard(plan.id, edited, zone, before, 1).leg?.title)
    }
}
