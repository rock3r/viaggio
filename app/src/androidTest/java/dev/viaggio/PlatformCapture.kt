package dev.viaggio

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class PlatformCapture {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ViewModelProvider(ui.activity)[TripModel::class.java]

    private fun save(name: String) {
        ui.waitForIdle()
        Thread.sleep(480)
        val frame = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        try {
            File(ui.activity.filesDir, "$name.png").outputStream().use {
                check(frame.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally { frame.recycle() }
    }

    @Test fun customArtwork() {
        assumeTrue("Opt-in Worker check", InstrumentationRegistry.getArguments().getString("remoteArt") == "true")
        val key = "Reykjavík, Iceland"
        val id = ui.runOnIdle {
            model.activate("")
            model.choose(9)
            model.createTrip("Reykjavík")
            model.add(listOf(
                Stop("Flight", "London to Keflavík", "2028-07-26", "06:10", ""),
                Stop("Hotel", "Old Harbour", "2028-07-26", "15:00", "")
            ))
            model.go(Page.Today)
            model.tripId
        }
        try {
            ui.onNodeWithContentDescription("Change trip cover").performClick()
            ui.onNodeWithText("City and country").performTextReplacement(key)
            ui.onNodeWithText("City and country").performImeAction()
            ui.waitForIdle()
            ui.onNodeWithText("Get destination print").performScrollTo().assertIsEnabled().performSemanticsAction(
                androidx.compose.ui.semantics.SemanticsActions.OnClick
            )
            ui.waitUntil(30000) { ui.activity.tripPrefs.getString("cover-$id",null) == "Print · $key" }
            ui.activityRule.scenario.recreate()
            ui.waitUntil(5000) { ui.onAllNodesWithContentDescription("Print · $key").fetchSemanticsNodes().isNotEmpty() }
            save("Iceland")
        } finally {
            ui.runOnIdle { model.activate(""); model.deleteTrip(id); model.choose(9) }
        }
    }

    @Test fun demo() {
        assumeTrue("Disposable emulator only", InstrumentationRegistry.getArguments().getString("platform") == "true")
        val planId = ui.runOnIdle {
            model.activate("")
            model.choose(1)
            model.createTrip("Lisbon in spring")
            model.add(listOf(
                Stop("Flight", "Milan to Lisbon", "2028-04-04", "07:20", ""),
                Stop("Train", "Oriente to Porto", "2028-04-04", "12:45", ""),
                Stop("Hotel", "Casa da Música", "2028-04-04", "16:00", ""),
                Stop("Train", "Porto to Oriente", "2028-04-08", "11:00", "")
            ))
            model.go(Page.Plan)
            model.tripId
        }
        try {
            save("Planner")
            ui.runOnIdle { model.go(Page.Today) }
            save("Cover")
            ui.onNodeWithContentDescription("Change trip cover").performClick()
            ui.onNodeWithText("Lisbon · Nano Banana 3").performClick()
            save("Banana")
            ui.runOnIdle { model.go(Page.Trips) }
            save("Trips")
            ui.runOnIdle {
                model.activate("")
                model.choose(9)
                model.go(Page.Flight)
            }
            ui.waitForIdle()
            ui.onNodeWithContentDescription("Booking actions").performClick()
            save("Actions")
            ui.activityRule.scenario.recreate()
            ui.runOnIdle {
                model.choose(6)
                model.go(Page.Share)
            }
            ui.onNodeWithText("Share between devices").performScrollTo().performClick()
            ui.onNodeWithText("Review shared trip").performScrollTo()
            save("Cloud")
        } finally {
            ui.runOnIdle { model.activate(""); model.deleteTrip(planId); model.choose(9) }
        }
    }
}
