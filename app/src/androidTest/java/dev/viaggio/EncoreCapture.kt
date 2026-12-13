package dev.viaggio

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.ViewModelProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Opt-in portrait takes on a disposable phone emulator, 720 × 1616 at 280 dpi.
 * Run this class with -e film encore-1, etc. Capture actual Compose frames during
 * motion and let the encoder hold the preceding image over each reading pause.
 */
class EncoreCapture {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()
    private val model get() = ViewModelProvider(ui.activity)[TripModel::class.java]
    private val clock get() = ui.mainClock
    private lateinit var directory: File
    private var frame = 0

    private fun picture() {
        ui.waitForIdle()
        val shot = checkNotNull(InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot())
        try {
            File(directory, "%04d.png".format(Locale.ROOT, frame)).outputStream().use {
                check(shot.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            shot.recycle()
        }
        frame++
    }

    private fun move(count: Int) {
        repeat(count) {
            clock.advanceTimeByFrame()
            picture()
        }
    }

    private fun hold(until: Int) {
        check(frame < until) { "Missed cut at $until, now at $frame" }
        clock.advanceTimeBy((until - frame) * 16L)
        frame = until - 1
        picture()
    }

    private fun action(label: String) = ui.onNode(SemanticsMatcher("Action $label") { node ->
        node.config.getOrElseNullable(SemanticsActions.OnClick) { null }?.label == label
    })

    private fun button(text: String) = ui.onNode(hasText(text) and hasClickAction())

    private fun SemanticsNodeInteraction.activate(until: Int, motion: Int = 34) {
        assertIsDisplayed().performSemanticsAction(SemanticsActions.OnClick)
        move(motion)
        hold(until)
    }

    private fun gateUpdate(until: Int) {
        // An external flight event arrives while the traveller is reading Today.
        ui.runOnUiThread { model.update(changed = true) }
        move(46)
        hold(until)
        ui.onAllNodes(hasText("B18", substring = true)).onFirst().assertIsDisplayed()
    }

    // Frame the lower controls before recording on a shorter viewport. On the
    // target phone the full compositions fit and the scroll offset stays zero.
    private fun frameOpening(id: Int) {
        val target = when (id) {
            1 -> action("Enlarge gate")
            3 -> action("Show in Japanese")
            2 -> ui.onNodeWithContentDescription("Add five minutes of walking")
            6 -> action("Show flight times")
            7 -> action("Open flight details")
            4 -> action("Show city clocks")
            9 -> action("Show train transfer at Haneda")
            10 -> action("Open packing checklist")
            8 -> button("HND 07:30 +1")
            else -> error("Unknown design $id")
        }
        if (!target.isDisplayed()) target.performScrollTo()
        target.assertIsDisplayed()
    }

    private fun hanami() {
        action("Show minutes until boarding").activate(150, 56)
        action("Enlarge gate").activate(308, 56)
        button("Close").activate(394, 46)
        action("Switch boarding clock").activate(510, 56)
    }

    private fun grove() {
        action("Show in Japanese").activate(170, 42)
        gateUpdate(292)
        action("Show in English").activate(394, 42)
        action("Show in Japanese").activate(510, 42)
    }

    private fun firefly() {
        for (until in listOf(114, 168, 244)) {
            ui.onNodeWithContentDescription("Add five minutes of walking").activate(until, 28)
        }
        ui.onNodeWithText("Leave at 10:00").assertIsDisplayed()
        action("Show boarding time").activate(332)
        ui.onNodeWithContentDescription("Subtract five minutes of walking").activate(410, 28)
        action("Show time left").activate(510)
    }

    private fun dispatch() {
        action("Show flight times").activate(190)
        gateUpdate(310)
        action("Show photograph").activate(408)
        action("Show flight times").activate(510)
    }

    private fun interval() {
        action("Show boarding time").activate(148, 42)
        action("Open flight details").activate(236)
        action("Show arrival in Milan time").activate(334)
        action("Show arrival in Tokyo time").activate(428)
        ui.onNodeWithContentDescription("Navigate up").activate(510)
    }

    private fun aperture() {
        action("Show city clocks").activate(180)
        action("Show photograph").activate(250)
        action("Open flight details").activate(334)
        action("Show arrival in Milan time").activate(432)
        ui.onNodeWithContentDescription("Navigate up").activate(510)
    }

    private fun interchange() {
        action("Show train transfer at Haneda").activate(182, 52)
        button("Ask in Japanese").activate(368, 48)
        button("View train booking").activate(510, 64)
    }

    private fun airpost() {
        action("Open packing checklist").activate(150, 52)
        button("Passport").activate(196, 24)
        button("Boarding pass").activate(242, 24)
        button("Phone & charger").activate(288, 24)
        button("Wallet").activate(404, 40)
        button("Back to ticket").activate(510, 48)
        action("Open packing checklist").assertIsDisplayed()
        ui.onNodeWithText("All packed").assertIsDisplayed()
    }

    private fun afterglow() {
        button("HND 07:30 +1").activate(174, 42)
        button("MXP 11:10").activate(278, 42)
        gateUpdate(392)
        button("HND 07:30 +1").activate(510, 42)
    }

    private fun today(id: Int) {
        ui.runOnIdle {
            model.launch(Intent().putExtra("design", id).putExtra("page", Page.Today.name))
        }
        ui.waitForIdle()
    }

    @Test fun film() {
        val spec = InstrumentationRegistry.getArguments().getString("film")
            ?: return assumeTrue("Capture disabled", false)
        assumeTrue("Not an encore take", spec.startsWith("encore-"))
        val id = spec.substringAfter('-').toInt()
        require(id in listOf(1, 3, 2, 6, 7, 4, 9, 10, 8) && spec == "encore-$id")
        directory = File(ui.activity.filesDir, "motion/$spec").also { dir ->
            dir.mkdirs()
            dir.listFiles()?.filter { it.name.matches(Regex("""\d{4}\.png""")) }?.forEach { it.delete() }
        }

        // Airpost persists checks across launches. Seed only this demo ticket, then
        // put the original bitset back so a retake starts from the same empty list.
        val prefs = ui.activity.tripPrefs
        val packedKey = "airpost.nh208.20270518.packed"
        val packed = prefs.all[packedKey] as? Int
        val wasChanged = ui.runOnIdle { model.changed }
        try {
            if (id == 10) {
                today(8)
                prefs.edit().remove(packedKey).apply()
            }
            today(id)
            frameOpening(id)
            clock.autoAdvance = false
            picture()
            hold(60)
            when (id) {
                1 -> hanami()
                3 -> grove()
                2 -> firefly()
                6 -> dispatch()
                7 -> interval()
                4 -> aperture()
                9 -> interchange()
                10 -> airpost()
                8 -> afterglow()
            }
            check(frame == 510)
        } finally {
            clock.autoAdvance = true
            if (id == 10) {
                val restore = prefs.edit()
                if (packed == null) restore.remove(packedKey) else restore.putInt(packedKey, packed)
                restore.apply()
            }
            if (id in listOf(3, 6, 8)) ui.runOnIdle { model.update(changed = wasChanged) }
        }
    }
}
