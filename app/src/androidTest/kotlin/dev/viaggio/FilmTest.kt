package dev.viaggio

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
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

class FilmTest {
    @get:Rule val app = createAndroidComposeRule<ComponentActivity>()

    @Test fun portrait() = film("portrait", 400, 880)
    @Test fun landscape() = film("landscape", 880, 400)
    @Test fun unfolded() = film("unfolded", 840, 880)
    @Test fun tablet() = film("tablet", 1200, 800)

    private fun film(device: String, width: Int, height: Int) {
        val args = InstrumentationRegistry.getArguments()
        org.junit.Assume.assumeTrue(args.getString("film") == "true")
        val dir = File(checkNotNull(args.getString("additionalTestOutputDir")))
        dir.mkdirs()
        if (width > height) {
            app.activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            app.waitUntil(6000) {
                app.activity.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            }
        }
        app.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.ForcedSize(DpSize(width.dp, height.dp))) {
                // Don't inherit the phone's physical cutout at a foldable's simulated density.
                val viewport = if (width >= 800 && height >= 800) Modifier.consumeWindowInsets(WindowInsets.safeDrawing)
                    else Modifier
                Box(viewport.fillMaxSize().testTag("film")) { Viaggio() }
            }
        }
        val window = app.onNodeWithTag("film")
        for (study in finalists) {
            app.onNodeWithTag("designTab").performClick()
            val choice = "choose${study.name}"
            app.onNodeWithTag("studies").performScrollToNode(hasTestTag(choice))
            app.onNodeWithTag(choice).performClick()
            val flight = app.onNodeWithTag("openFlight")
            if (!flight.isDisplayed()) flight.performScrollTo()
            flight.assertIsDisplayed()
            app.waitForIdle()
            app.mainClock.autoAdvance = false
            try {
                for (frame in 0..55) {
                    when (frame) {
                        1 -> flight.performTouchInput { down(center) }
                        11 -> flight.performTouchInput { up() }
                        33 -> app.onNodeWithTag("tripTab").performClick()
                    }
                    app.mainClock.advanceTimeBy(32)
                    val image = window.captureToImage().asAndroidBitmap()
                    File(dir, "${study.name}-$device-${100 + frame}.jpg").outputStream().use {
                        image.compress(Bitmap.CompressFormat.JPEG, 93, it)
                    }
                    image.recycle()
                }
            } finally {
                app.mainClock.autoAdvance = true
            }
            flight.assertIsDisplayed()
        }
    }
}
