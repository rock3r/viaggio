package dev.viaggio

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Rule
import org.junit.Test

class WindowTest {
    @get:Rule val app = createAndroidComposeRule<ComponentActivity>()

    @Test fun expandedWindowHasBothPanes() {
        app.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        app.waitUntil(5000) {
            app.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        }
        compare(DpSize(1200.dp, 800.dp), 1f, wide = true)
    }

    @Test fun smallWindowAtLargerType() {
        compare(DpSize(360.dp, 640.dp), 1.3f, wide = false)
    }

    private fun compare(size: DpSize, fontScale: Float, wide: Boolean) {
        app.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(size) then
                DeviceConfigurationOverride.FontScale(fontScale)) {
                Box(Modifier.fillMaxSize().testTag("window")) { Viaggio() }
            }
        }
        for (study in studies) {
            app.onNodeWithTag("designTab").performClick()
            val choice = "choose${study.name}"
            app.onNodeWithTag("studies").performScrollToNode(hasTestTag(choice))
            app.onNodeWithTag(choice).performClick()
            capture("${study.name}-${if (wide) "wide" else "small"}")
            val flight = app.onNodeWithTag("openFlight")
            if (!flight.isDisplayed()) flight.performScrollTo()
            flight.assertIsDisplayed()
            if (wide) {
                app.onNodeWithTag("airTab").assertDoesNotExist()
                if (study == Relay) {
                    flight.performClick()
                    app.onNodeWithText("Terminal 1   /   Gate changed from B12").assertExists()
                    app.onNodeWithContentDescription("Close").performClick()
                }
            } else {
                app.onNodeWithText("B24", useUnmergedTree = true).assertIsDisplayed()
                flight.performClick()
                capture("${study.name}-detail")
            }
            val track = app.onNodeWithTag("track")
            if (!track.isDisplayed()) track.performScrollTo()
            track.assertIsDisplayed()
            app.onNodeWithTag("tripTab").performClick()
        }
    }

    private fun capture(name: String) {
        val args = InstrumentationRegistry.getArguments()
        if (args.getString("capture") != "true") return
        val dir = File(checkNotNull(args.getString("additionalTestOutputDir")))
        dir.mkdirs()
        val image = app.onNodeWithTag("window").captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }
}
