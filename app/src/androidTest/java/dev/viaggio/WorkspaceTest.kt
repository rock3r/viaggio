package dev.viaggio

import android.content.Intent
import android.provider.CalendarContract
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test

class WorkspaceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ViewModelProvider(ui.activity)[TripModel::class.java]
    private fun click(text:String) {
        ui.onAllNodes(hasText(text) and hasClickAction()).onFirst().performScrollTo().performClick()
        ui.waitForIdle()
    }

    @Test fun createImportEditInspectCalendarAndRemove() {
        val subject = "Lisbon journey"
        val item = "Lisbon to Porto"
        val message = "Train confirmation\n$item\n12 August 2028 09:00"
        ui.runOnIdle { model.launch(Intent("dev.viaggio.TRIPS")) }
        click("Create a trip")
        ui.onNodeWithText("Trip name").performTextInput(subject)
        ui.onNodeWithText("Create trip").performClick()
        ui.waitForIdle()
        val id = ui.runOnIdle { model.tripId }
        try {
            ui.runOnIdle {
                assertFalse(model.demo)
                assertEquals(subject,model.destination)
                model.launch(Intent(Intent.ACTION_PROCESS_TEXT).putExtra(Intent.EXTRA_PROCESS_TEXT, message))
            }
            ui.onNodeWithText("Check the details").assertExists()
            ui.onNodeWithText("Private notes (optional)").performTextInput("Coach 4")
            click("Save to itinerary")
            ui.activityRule.scenario.recreate()
            ui.runOnIdle {
                assertEquals(subject, model.destination)
                assertEquals("Coach 4", model.stops.single().note)
                assertEquals("2028-08-12", model.stops.single().date)
                assertEquals("Coach 4", ui.activity.library().first { it.id == id }.bookings.single().note)
            }
            click(item)
            ui.onNodeWithContentDescription("Booking actions").performClick()
            ui.onNodeWithText("Add to calendar").assertExists()
            ui.onNodeWithText("Find on map").assertExists()
            ui.onAllNodes(hasText("Edit booking") and hasClickAction()).onLast().performClick()
            ui.waitForIdle()
            ui.onNodeWithText("Local time").performTextReplacement("10:45")
            ui.onNodeWithText("10:45").assertExists()
            ui.onNodeWithText("Save changes").performScrollTo().assertIsEnabled().performSemanticsAction(
                androidx.compose.ui.semantics.SemanticsActions.OnClick
            )
            ui.waitUntil(5000) { model.pages.last() == Page.Plan }
            ui.runOnIdle {
                val leg = model.stops.single()
                assertEquals("10:45",leg.time)
                val intent = leg.calendarIntent()
                assertEquals(Intent.ACTION_INSERT,intent.action)
                assertEquals(CalendarContract.Events.CONTENT_URI,intent.data)
                assertTrue(intent.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,0)>0)
                assertFalse(intent.extras.toString().contains("Coach 4"))
            }
            click(item)
            click("Remove booking")
            ui.onNodeWithText("Remove").performClick()
            ui.waitForIdle()
            ui.runOnIdle { assertTrue(model.stops.isEmpty()) }
        } finally {
            ui.runOnIdle { if (id.isNotBlank()) model.deleteTrip(id) }
        }
    }

    @Test fun hostedTripUpdatesGateWithoutUploadingNotes() {
        assumeTrue("Opt-in live service", InstrumentationRegistry.getArguments().getString("remote") == "true")
        runBlocking {
            val plan = cloudTrip("session","",payload(baseTrip).put("gate","B12").put("demo",true))
            try {
                assertTrue(plan.bookings.all { it.note.isEmpty() })
                assertEquals("B12",plan.gate)
                val added = cloudTrip("bookings",plan.key,payload(listOf(extractBooking(example).copy(note="Private"))))
                assertEquals(6,added.bookings.size)
                assertTrue(added.bookings.all { it.note.isEmpty() })
                ui.runOnIdle {
                    model.activate("")
                    model.pair(plan.key)
                    model.update(changed = false, tracking = true)
                    assertTrue(model.tracking)
                }
                cloudTrip("gate",plan.key,JSONObject().put("gate","B18"))
                ui.waitUntil(30_000) { model.changed }
                assertTrue(ui.activity.tripPrefs.getBoolean("changed", false))
                val notifications = ui.activity.getSystemService(android.app.NotificationManager::class.java)
                ui.waitUntil(5000) { notifications.activeNotifications.any {
                    it.id == 208 && it.notification.extras.getCharSequence("android.title").toString().contains("B18")
                } }
            } finally {
                ui.runOnIdle { model.pair(""); model.update(changed = false,tracking = false) }
                requestTrip("session",plan.key,delete = true)
            }
        }
    }
}
