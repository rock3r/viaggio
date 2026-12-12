package dev.viaggio

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.Assume.assumeTrue
import java.io.File

/**
 * Opt-in capture, run on a disposable phone emulator only. One Compose test clock tick
 * per movie frame. Allow Android to finish layout, draw and rasterize before sampling.
 * Unchanging reading holds are represented by a gap in the numbered PNG sequence.
 */
class MotionCapture {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ViewModelProvider(ui.activity)[TripModel::class.java]
    private val clock get() = ui.mainClock
    private lateinit var directory: File
    private var frame = 0

    private fun picture() {
        ui.waitForIdle()
        val shot = checkNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        try {
            File(directory, "%04d.png".format(java.util.Locale.ROOT, frame)).outputStream().use {
                check(shot.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            shot.recycle()
        }
    }

    private fun move(count: Int, before: (Int) -> Unit = {}) {
        repeat(count) {
            before(it)
            clock.advanceTimeByFrame()
            picture()
            frame++
        }
    }

    private fun hold(until: Int) {
        check(frame < until)
        clock.advanceTimeBy((until - frame) * 16L)
        frame = until - 1
        picture()
        frame++
    }

    private fun byAction(label: String) = ui.onNode(SemanticsMatcher("Action $label") { node ->
        node.config.getOrElseNullable(SemanticsActions.OnClick) { null }?.label == label
    })

    private fun flight() = ui.onAllNodes(
        (hasText("Flight details", ignoreCase = true) and hasClickAction()) or
            SemanticsMatcher("Open flight details") {
                it.config.getOrElseNullable(SemanticsActions.OnClick) { null }?.label == "Open flight details"
            }
    ).onFirst()

    private fun SemanticsNodeInteraction.activate() {
        performSemanticsAction(SemanticsActions.OnClick)
    }

    private fun scroll(distance: Float) {
        val pane = ui.onAllNodes(hasScrollAction()).onFirst()
        pane.performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, distance) }
        move(56)
    }

    private fun tour() {
        // Keep the cadence identical even when a short pane puts the demo switch
        // below the fold. A flight event arrives while the user is reading.
        ui.runOnUiThread { model.go(Page.Flight) }
        move(32)
        hold(180)
        ui.runOnUiThread { model.update(changed = true) }
        move(42)
        hold(300)
        ui.runOnUiThread { model.back() }
        move(28)
        hold(390)
        ui.onAllNodes(hasText("B18", substring = true)).onFirst().assertExists()
        ui.runOnUiThread { model.go(Page.Plan) }
        move(28)
        hold(510)
        ui.runOnUiThread {
            model.selected = baseTrip[3]
            model.go(Page.Booking)
        }
        move(32)
        hold(630)
        ui.runOnUiThread { model.back() }
        move(28)
        hold(720)
    }

    private fun gestures(id: Int) {
        when (id) {
            1 -> {
                byAction("Enlarge gate").activate()
                move(44)
                hold(172)
                ui.onNodeWithText("Close").activate()
                move(40)
                hold(250)
                flight().performTouchInput { down(center) }
                Thread.sleep(150)
                move(24)
                hold(290)
                flight().performTouchInput { up() }
                move(36)
                hold(393)
                ui.runOnUiThread { model.back() }
                move(34)
            }
            7 -> {
                byAction("Show boarding time").activate()
                move(26)
                hold(162)
                byAction("Show minutes until boarding").activate()
                move(26)
                hold(248)
                flight().activate()
                move(34)
                hold(386)
                ui.runOnUiThread { model.back() }
                move(34)
            }
            10 -> {
                ui.onNode(hasText("Hotel Kumo", substring = true) and hasClickAction()).activate()
                move(34)
                hold(238)
                ui.runOnUiThread { model.back() }
                move(34)
                hold(319)
                scroll(380f)
                hold(413)
                scroll(-380f)
            }
            else -> error("Unknown gesture")
        }
        hold(510)
    }

    @Test fun film() {
        val options = InstrumentationRegistry.getArguments()
        val spec = options.getString("film") ?: return assumeTrue("Capture disabled", false)
        val id = spec.substringAfter('-').toInt()
        require(id in 0..11 && spec in listOf("tour-$id", "touch-$id"))
        directory = File(ui.activity.filesDir, "motion/$spec").also { dir ->
            dir.mkdirs()
            dir.listFiles()?.filter { it.name.matches(Regex("""\d{4}\.png""")) }?.forEach { it.delete() }
        }
        val page = if (spec == "touch-10") Page.Plan else Page.Today
        ui.runOnIdle {
            model.launch(Intent().putExtra("design", id).putExtra("page", page.name))
        }
        ui.waitForIdle()
        clock.autoAdvance = false
        try {
            picture()
            frame++
            hold(60)
            if (spec.startsWith("touch")) gestures(id) else tour()
        } finally {
            clock.autoAdvance = true
        }
    }
}
