package dev.viaggio

import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.content.edit
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class PersonalTripTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ViewModelProvider(ui.activity)[TripModel::class.java]

    @Test fun invitationRequiresReviewAndOwnerChoosesDepartureZone() {
        val app = ui.activity.application
        val prefs = app.tripPrefs
        val previous = prefs.getString(assistantTarget, null)
        val trip = ui.runOnIdle {
            model.createTrip("Lisbon")
            model.tripId
        }
        try {
            val text = "Train confirmation\nLisbon to Porto\n22 February 2031, 09:16"
            prefs.edit { remove(assistantTarget) }
            assertTrue(app.offerBooking(text).startsWith("Select a trip"))
            prefs.edit { putString(assistantTarget, trip) }
            assertTrue(app.offerBooking(text).startsWith("Draft received"))
            assertTrue(app.offerBooking(text).startsWith("Already awaiting"))
            assertEquals(1, app.suggestions().count { it.trip == trip })
            ui.runOnIdle {
                assertTrue(model.stops.isEmpty())
                model.go(Page.Trips)
            }
            ui.onNodeWithText("Review booking").performScrollTo().performClick()
            ui.waitForIdle()
            ui.onNodeWithText("Time zone · ", substring = true).performScrollTo().performClick()
            ui.onNodeWithText("Search time zones").performTextInput("Lisbon")
            ui.onNodeWithText("Europe/Lisbon").performSemanticsAction(SemanticsActions.OnClick)
            ui.waitForIdle()
            ui.onNodeWithText("Time zone · Europe/Lisbon").assertExists()
            ui.onNodeWithText("Save to itinerary").performScrollTo().assertIsEnabled()
                .performSemanticsAction(SemanticsActions.OnClick)
            ui.waitForIdle()
            assertTrue(app.suggestions().none { it.trip == trip })
            val saved = app.library().single { it.id == trip }.bookings.single()
            assertEquals("Europe/Lisbon", saved.zoneId)
            val date = Instant.parse("2031-02-22T09:00:00Z")
            assertEquals("Train · 2031-02-22 · 09:16 (Europe/Lisbon)", app.nextPersonalBooking(date))
            assertEquals(Instant.parse("2031-02-22T09:16:00Z").toEpochMilli(),
                saved.calendarIntent().getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, -1))
            app.offerBooking("Hotel confirmation\nPorto Riverside\n23 February 2031, 14:00")
            ui.runOnIdle { model.deleteTrip(trip) }
            assertFalse(prefs.contains(assistantTarget))
            assertTrue(app.suggestions().none { it.trip == trip })
        } finally {
            ui.runOnIdle { if (model.library.any { it.id == trip }) model.deleteTrip(trip) }
            prefs.edit { putString(assistantTarget, previous) }
        }
    }

    @Test fun wideFlightHasOneGateAndSwitchesToAnotherStation() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("wide") == "true")
        ui.runOnIdle {
            model.launch(Intent().putExtra("design", 9).putExtra("page", "Flight").putExtra("changed", true))
        }
        ui.onNodeWithText("Malpensa P2").assertIsDisplayed()
        ui.onAllNodesWithText("10:25").assertCountEquals(1).onFirst().assertIsDisplayed()
        ui.onAllNodesWithText("B18").assertCountEquals(1).onFirst().assertIsDisplayed()
        ui.onNodeWithText("Hotel Kumo").performScrollTo().performClick()
        ui.waitForIdle()
        ui.onNodeWithText("B18").assertDoesNotExist()
        ui.onNodeWithText("Milan to Tokyo").performScrollTo().performClick()
        ui.waitForIdle()
        ui.onNodeWithText("B18").assertIsDisplayed()
    }
}
