package dev.viaggio

import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class JourneyTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ViewModelProvider(ui.activity)[TripModel::class.java]

    private fun load(id: Int, page: Page = Page.Today) {
        ui.runOnIdle {
            model.launch(Intent().putExtra("design", id).putExtra("page", page.name))
        }
        ui.waitForIdle()
    }

    private fun click(label: String) {
        ui.onAllNodes(hasText(label, ignoreCase = true) and hasClickAction())
            .onFirst().performScrollTo().performClick()
        ui.waitForIdle()
    }

    @Test fun gateChangePersistsAcrossDestinationsForEveryShortlistedDesign() {
        for (id in lineup) {
            load(id)
            ui.onAllNodes(hasText("B12", substring = true)).onFirst().assertExists()
            val flight = SemanticsMatcher("flight link") { node ->
                node.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnClick) { null }
                    ?.label == "Open flight details"
            }
            ui.onAllNodes(hasText("Flight details", ignoreCase = true) or flight).onFirst()
                .performScrollTo().performClick()
            ui.waitForIdle()
            click("Simulate gate change")
            ui.onAllNodes(hasText("B18", substring = true)).onFirst().assertExists()
            ui.onNodeWithContentDescription("Navigate up").performClick()
            ui.waitForIdle()
            ui.onAllNodes(hasText("B18", substring = true)).onFirst().assertExists()
            ui.runOnIdle { model.update(changed = false) }
        }
    }

    @Test fun importedBookingRequiresConfirmationAndSurvivesRecreation() {
        load(1, Page.Add)
        click("Import confirmation")
        click("Use sample train email")
        click("Review details")
        ui.activityRule.scenario.recreate()
        ui.waitForIdle()
        ui.onAllNodes(hasText("Tokyo to Kamakura")).onFirst().assertExists()
        ui.runOnIdle { assertFalse(model.stops.contains(extractBooking(example))) }
        click("Save to itinerary")
        ui.runOnIdle {
            assertEquals(Page.Plan, model.pages.last())
            assertEquals("Tokyo to Kamakura", model.stops[4].title)
            // Clean up this test's booking only.
            model.openForTest(extractBooking(example))
        }
        click("Remove booking")
        ui.onNodeWithText("Remove").performClick()
        ui.runOnIdle { assertEquals(baseTrip, model.stops) }
    }

    private fun TripModel.openForTest(stop: Stop) = Journey(Page.Plan, this) {}.open(stop)

    @Test fun scopedFlightDoesNotLeakAccommodation() {
        load(9, Page.Flight)
        ui.onNodeWithContentDescription("Share flight").performClick()
        ui.waitForIdle()
        ui.onNodeWithText("Share this booking").assertExists()
        ui.onAllNodes(hasText("Hotel Kumo", substring = true)).assertCountEquals(0)
        ui.onNodeWithText("Include private notes").performClick()
        ui.onNode(hasText(outbound.note, substring = true)).assertExists()
        click("Share full itinerary instead")
        ui.onNode(hasText(outbound.note, substring = true)).assertDoesNotExist()
        ui.onNode(hasText(baseTrip.first().note, substring = true)).assertDoesNotExist()
        ui.onNode(hasText("Hotel Kumo", substring = true)).assertExists()
    }

    @Test fun handEntryAndPrivateNotes() {
        load(6, Page.Add)
        click("Parking")
        ui.onNodeWithText("Booking title").performTextInput("Garage test")
        ui.onNodeWithText("Local time").performTextInput("14:12")
        ui.onNodeWithText("Private notes (optional)").performTextInput("Test note")
        click("Save to itinerary")
        ui.runOnIdle {
            val item = model.stops.first { it.title == "Garage test" }
            assertEquals("Test note", item.note)
            model.remove(item)
        }
    }

    @Test fun hotelReferenceIsHiddenUntilRequested() {
        for (id in lineup) {
            load(id)
            load(id, Page.Booking)
            ui.onAllNodes(hasText("KUMO-7206", substring = true)).assertCountEquals(0)
            val reveal = SemanticsMatcher("show reservation code") { node ->
                val label = node.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnClick) { null }?.label
                label?.contains("code", ignoreCase = true) == true
            }
            ui.onNode(reveal).performScrollTo().performClick()
            ui.waitForIdle()
            ui.onAllNodes(hasText("KUMO-7206", substring = true)).onFirst().assertExists()
            click("View itinerary")
            ui.runOnIdle { assertEquals(Page.Plan, model.pages.last()) }
        }
    }

    @Test fun shareTargetOpensAReviewWithoutSaving() {
        load(3)
        ui.runOnIdle {
            model.launch(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, example))
            assertEquals(baseTrip, model.stops)
        }
        ui.onNodeWithText("Check the details").assertExists()
        ui.onNodeWithContentDescription("Navigate up").performClick()
        ui.runOnIdle { assertEquals(baseTrip, model.stops) }
    }
}
