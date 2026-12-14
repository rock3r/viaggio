package dev.viaggio

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.CalendarContract
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.core.content.IntentCompat
import androidx.core.content.FileProvider
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import org.json.JSONObject
import org.junit.After
import org.junit.Rule
import org.junit.Test

class JourneyTest {
    @get:Rule val app = createAndroidComposeRule<MainActivity>()

    @After fun resetFixture() {
        app.activity.getSharedPreferences("viaggio", 0).edit().clear().apply()
    }

    private fun capture(name: String) {
        val args = InstrumentationRegistry.getArguments()
        if (args.getString("capture") != "true") return
        val dir = File(checkNotNull(args.getString("additionalTestOutputDir")))
        dir.mkdirs()
        app.waitForIdle()
        Thread.sleep(400)
        val image = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }

    private fun choose(study: Study) {
        app.onNodeWithTag("designTab").performClick()
        val choice = "choose${study.name}"
        app.onNodeWithTag("studies").performScrollToNode(hasTestTag(choice))
        app.onNodeWithTag(choice).performClick()
    }

    private fun openFlight() {
        app.onNodeWithTag("openFlight").assertIsDisplayed()
        if (!paired) app.onNodeWithTag("openFlight").performClick()
        app.onNodeWithTag("track").assertHasClickAction()
    }

    private val paired get() = app.onAllNodesWithTag("airTab").fetchSemanticsNodes().isEmpty()

    @Test fun personalTripKeepsBookingsSeparateFromTheStudy() {
        choose(Relay)
        capture("Study")
        app.onNodeWithTag("tripsTab").performClick()
        app.onNodeWithText("New trip").performClick()
        app.onNodeWithTag("destination").performTextReplacement("Lisbon")
        app.onNodeWithTag("zone").performTextReplacement("Europe/Lisbon")
        app.onNodeWithTag("First day").performTextReplacement("2028-02-28")
        app.onNodeWithTag("Last day").performTextReplacement("2028-03-01")
        app.onNodeWithText("Create trip").performScrollTo()
        capture("NewTrip")
        app.onNodeWithText("Create trip").performClick()
        app.onNodeWithText("Add first plan").assertExists()
        capture("EmptyTrip")
        app.onNodeWithTag("airTab").assertDoesNotExist()
        val mail = "Flight: TP 821\nRoute: Rome FCO to Lisbon LIS\n28 February 2028 09:30\nZone: Europe/Rome\nPNR: TESTONLY"
        app.activity.startActivity(Intent(app.activity, MainActivity::class.java).setAction(Intent.ACTION_SEND)
            .setType("text/plain").putExtra(Intent.EXTRA_TEXT, mail))
        app.waitUntil(5000) { app.onAllNodesWithTag("planTitle").fetchSemanticsNodes().isNotEmpty() }
        app.onNodeWithTag("zone").assertTextContains("Europe/Rome")
        app.onNodeWithText("Add to trip").performScrollTo()
        capture("PersonalReview")
        app.onNodeWithText("Add to trip").performClick()
        app.onNodeWithTag("addTab").performClick()
        app.onNodeWithText("Hotel").performClick()
        app.onNodeWithTag("planTitle").performTextReplacement("Casa das Andorinhas")
        app.onNodeWithTag("time").performTextReplacement("15:00")
        app.onNodeWithTag("zone").assertTextContains("Europe/Lisbon")
        app.onNodeWithText("Add to trip").performScrollTo().performClick()
        app.activityRule.scenario.recreate()
        app.onNode(hasText("Lisbon") and !hasClickAction()).assertIsDisplayed()
        app.onNodeWithText("Hotel K5").assertDoesNotExist()
        capture("Lisbon")
        app.onNodeWithText("TP 821").performScrollTo().performClick()
        app.onNodeWithText("Booking reference: TESTONLY").assertExists()
        app.onNodeWithText("Check flight status").performClick()
        app.onNodeWithTag("flightNumber").assertTextContains("TP 821")
        app.onNodeWithTag("flightOrigin").assertTextContains("FCO")
        app.onNodeWithTag("flightDestination").assertTextContains("LIS")
        app.onNodeWithText("Check now").performScrollTo().assertIsNotEnabled()
        capture("FlightCheck")
        app.onNodeWithTag("flightApiKey").performTextInput("placeholder")
        app.onNodeWithText("Check now").assertIsEnabled()
        app.onNodeWithText("Close flight check").performScrollTo().performClick()
        app.onNodeWithText("Check flight status").performClick()
        app.onNodeWithTag("flightApiKey").assertTextContains("")
        app.onNodeWithContentDescription("Close").performScrollTo().performClick()
        app.onNodeWithContentDescription("Share trip").performClick()
        app.onNodeWithText("Flights only").performClick()
        app.onNodeWithText("09:30 Europe/Rome · TP 821", substring = true).assertExists()
        app.onNodeWithText("TESTONLY", substring = true).assertDoesNotExist()
        app.onNodeWithText("NH 208", substring = true).assertDoesNotExist()
        capture("TripShare")
        app.onNodeWithText("Postcard").performClick()
        capture("LisbonCard")
        app.onNodeWithContentDescription("Close").performClick()
        app.onNodeWithTag("tripsTab").performClick()
        capture("MyTrips")
        app.onNode(hasText("Tokyo · Demo") and hasClickAction()).performClick()
        app.onNodeWithText("TP 821").assertDoesNotExist()
        app.onNodeWithTag("openFlight").assertExists()
        app.onNodeWithTag("tripsTab").performClick()
        app.onNodeWithText("Lisbon").performClick()
        app.onNodeWithContentDescription("Edit trip").performClick()
        app.onNodeWithText("Painter").performScrollTo().performClick()
        app.onNodeWithText("Save trip").performScrollTo().performClick()
        app.onNodeWithText("TP 821").assertExists()
        capture("LisbonPainter")
        app.onNodeWithContentDescription("Edit trip").performClick()
        app.onNodeWithText("Delete trip").performScrollTo().performClick()
        capture("DeleteTrip")
        app.onNodeWithText("Delete").performClick()
        app.onNodeWithTag("openFlight").assertExists()
    }

    @Test fun compareDesigns() {
        if (InstrumentationRegistry.getArguments().getString("capture") != "true") return
        choose(Relay)
        app.onNodeWithTag("designTab").performClick()
        capture("Designs")
        app.onNodeWithTag("tripTab").performClick()
        for (study in studies) {
            choose(study)
            capture("${study.name}-trip")
            openFlight()
            if (!paired) capture("${study.name}-flight")
            app.onNodeWithTag("tripTab").performClick()
            if (study in finalists) {
                app.onNodeWithTag("addTab").performClick()
                capture("${study.name}-add")
                app.onNodeWithText("From email").performClick()
                app.onNodeWithText("Use sample email").performClick()
                app.onNodeWithText("Review details").performClick()
                capture("${study.name}-review")
                app.onNodeWithContentDescription("Close").performClick()
            }
        }
        choose(studies.first())
    }

    @Test fun allDesignsOpenFlightAndPreviewPrivateShare() {
        for (study in studies) {
            choose(study)
            openFlight()
            val track = app.onNodeWithTag("track")
            if (!track.isDisplayed()) track.performScrollTo()
            track.performClick()
            if (study in finalists) capture("${study.name}-follow")
            app.onNodeWithText("Keep in app").performClick()
            track.performClick()
            app.onNodeWithTag("tripTab").performClick()
            app.onNodeWithContentDescription("Share trip").performClick()
            if (study in finalists) capture("${study.name}-share")
            app.onNodeWithText("Flight only").performClick()
            app.onNodeWithText("Share a copy").assertIsEnabled()
            app.onAllNodesWithText("Hotel K5", substring = true).filter(hasAnyAncestor(isDialog())).assertCountEquals(0)
            app.onNodeWithText("Postcard").performClick()
            app.onNodeWithText("Share postcard").assertIsEnabled()
            if (study in finalists) capture("${study.name}-postcard")
            if (InstrumentationRegistry.getArguments().getString("capture") == "true") verifyPostcard(study)
            app.onNodeWithContentDescription("Close").performClick()
        }
        choose(studies.first())
    }

    @Test fun postcardSharesOnlyThePrint() {
        choose(Relay)
        app.onNodeWithContentDescription("Share trip").performClick()
        app.onNodeWithText("Postcard").performClick()
        verifyPostcard(Relay)
    }

    private fun verifyPostcard(study: Study) {
        val monitor = object : Instrumentation.ActivityMonitor() {
            val sent = AtomicReference<Intent>()
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                if (intent.action != Intent.ACTION_CHOOSER) return null
                sent.set(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java))
                return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
            }
        }
        val runner = InstrumentationRegistry.getInstrumentation()
        runner.addMonitor(monitor)
        try {
            app.onNodeWithText("Share postcard").performScrollTo().performClick()
            app.waitUntil(5000) { monitor.sent.get() != null }
            val send = monitor.sent.get()
            check(send.type == "image/png" && !send.hasExtra(Intent.EXTRA_TEXT))
            check(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
            val uri = checkNotNull(IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java))
            check(uri.scheme == "content" && uri == send.clipData?.getItemAt(0)?.uri)
            val image = app.activity.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
            check(kotlin.math.abs(image.width - 1.25 * image.height) < 2)
            check(image.getPixel(image.width / 2, image.height / 2) != image.getPixel(1, image.height - 2))
            val args = InstrumentationRegistry.getArguments()
            if (args.getString("capture") == "true") {
                val dir = File(checkNotNull(args.getString("additionalTestOutputDir")))
                File(dir, "Tokyo-${study.name}.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            image.recycle()
        } finally {
            runner.removeMonitor(monitor)
        }
    }

    @Test fun tripFileAddsOnlyNewBookingsAndPreservesLocalReferences() {
        choose(Relay)
        val context = app.activity
        val file = File(context.cacheDir, "postcards/transfer.json")
        file.parentFile!!.mkdirs()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.postcards", file)
        val picker = object : Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                if (intent.action != Intent.ACTION_OPEN_DOCUMENT && intent.action != Intent.ACTION_CREATE_DOCUMENT) return null
                return Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(uri))
            }
        }
        val runner = InstrumentationRegistry.getInstrumentation()
        runner.addMonitor(picker)
        try {
            app.onNodeWithContentDescription("Share trip").performClick()
            app.onNodeWithText("Save Viaggio trip file").performScrollTo().performClick()
            app.waitUntil(5000) { app.onAllNodesWithText("Trip file saved").fetchSemanticsNodes().isNotEmpty() }
            val copy = JSONObject(file.readText())
            val plans = copy.getJSONArray("plans")
            check(copy.getString("format") == "viaggio/1" && plans.length() == 3)
            check(!copy.toString().contains("K5X942"))
            plans.put(JSONObject("""{"kind":"Train","title":"Narita Express","detail":"Tokyo","day":20,"time":"09:15"}"""))
            file.writeText(copy.toString())
            app.onNodeWithTag("addTab").performClick()
            app.onNodeWithText("Open trip file").performScrollTo().performClick()
            app.waitUntil(5000) { app.onAllNodesWithText("Import plans").fetchSemanticsNodes().isNotEmpty() }
            app.onNodeWithText("20 May · 09:15 · Narita Express", substring = true).assertExists()
            app.onAllNodesWithText("Hotel K5", substring = true).filter(hasAnyAncestor(isDialog())).assertCountEquals(0)
            capture("Transfer")
            app.onNodeWithText("Add to trip").performScrollTo().performClick()
            // The import snackbar covers the last visible row until it disappears.
            app.onNodeWithText("Trip file imported").assertExists()
            app.waitUntil(8000) { app.onAllNodesWithText("Trip file imported").fetchSemanticsNodes().isEmpty() }
            app.onNodeWithText("Hotel K5").performScrollTo().performClick()
            app.onNodeWithText("Booking reference: K5X942").assertExists()
            app.onNodeWithContentDescription("Close").performClick()
            app.onNodeWithText("Narita Express").performScrollTo().performClick()
            app.onNodeWithText("Remove from trip").performClick()
            app.onNodeWithText("Remove").performClick()
        } finally {
            runner.removeMonitor(picker)
            file.delete()
        }
    }

    @Test fun manualEntryKeepsDraftThenOpensFromAnotherDesign() {
        choose(Folio)
        app.onNodeWithTag("addTab").performClick()
        app.onNodeWithText("Train").performClick()
        app.onNodeWithTag("planTitle").performTextReplacement("Keikyu Airport")
        app.onNodeWithTag("time").performTextReplacement("11:05")
        app.activityRule.scenario.recreate()
        app.onNodeWithTag("planTitle").assertTextContains("Keikyu Airport")
        app.onNodeWithText("Add to trip").performScrollTo().performClick()
        choose(Orbit)
        app.onNodeWithText("Keikyu Airport").performScrollTo().performClick()
        app.onNodeWithText("Train · 15 May · 11:05").assertExists()
        app.onNodeWithText("Edit plan").performClick()
        app.onNodeWithTag("time").performTextReplacement("11:10")
        app.onNodeWithText("Save changes").performScrollTo().performClick()
        app.onNodeWithText("Plan updated").assertExists()
        app.onNodeWithTag("planTitle").assertDoesNotExist()
        app.activityRule.scenario.recreate()
        app.onNodeWithText("Keikyu Airport").performScrollTo().performClick()
        app.onNodeWithText("Train · 15 May · 11:10").assertExists()
        app.onNodeWithText("Remove from trip").performClick()
        app.onNodeWithText("Remove").performClick()
    }

    @Test fun incomingShareCanBeCorrectedWithoutSavingOrReplaying() {
        app.onNodeWithTag("designTab").performClick()
        app.activity.startActivity(Intent(app.activity, MainActivity::class.java)
            .setAction(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "Hotel: Nami House\nLocation: Asakusa\nMay 16 15:30\nPNR: VN991"))
        app.waitUntil(4000) { app.onAllNodesWithTag("planTitle").fetchSemanticsNodes().isNotEmpty() }
        app.onNodeWithTag("planTitle").assertTextContains("Nami House")
        app.onNodeWithText("Hotel").assertIsSelected()
        app.onNodeWithTag("time").performTextReplacement("16:10")
        app.activityRule.scenario.recreate()
        app.onNodeWithTag("time").assertTextContains("16:10")
        app.onNodeWithContentDescription("Close").performClick()
        app.activityRule.scenario.recreate()
        app.onNodeWithTag("planTitle").assertDoesNotExist()
        app.onNodeWithText("Nami House").assertDoesNotExist()
    }

    @Test fun warmFlightIntentClosesGalleryAndOpensFlight() {
        app.onNodeWithTag("designTab").performClick()
        app.activity.startActivity(Intent(app.activity, MainActivity::class.java)
            .setAction("dev.viaggio.FLIGHT").addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP))
        app.waitUntil(3000) { app.onAllNodesWithTag("studies").fetchSemanticsNodes().isEmpty() }
        app.onNodeWithTag("track").assertExists()
    }

    @Test fun bookingHandoffsKeepPrivateFieldsOnDevice() {
        choose(Relay)
        val sent = AtomicReference<Intent>()
        val monitor = object : Instrumentation.ActivityMonitor() {
            override fun onStartActivity(intent: Intent): Instrumentation.ActivityResult? {
                if (intent.action !in listOf(Intent.ACTION_VIEW, Intent.ACTION_INSERT)) return null
                sent.set(intent)
                return Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null)
            }
        }
        val runner = InstrumentationRegistry.getInstrumentation()
        runner.addMonitor(monitor)
        try {
            app.onNodeWithText("Hotel K5").performScrollTo().performClick()
            capture("HotelActions")
            app.onNodeWithText("Open in Maps").performClick()
            val location = sent.getAndSet(null).data!!
            check(location.scheme == "geo" && location.schemeSpecificPart == "0,0?q=Hotel K5, Nihonbashi")
            app.onNodeWithText("Add to calendar").performClick()
            val hotel = sent.getAndSet(null)
            check(hotel.data == CalendarContract.Events.CONTENT_URI)
            check(hotel.getStringExtra(CalendarContract.Events.TITLE) == "Hotel K5")
            check(!hotel.extras.toString().contains("K5X942"))
            app.onNodeWithContentDescription("Close").performClick()
            app.onNodeWithContentDescription("Share trip").performClick()
            app.onNodeWithText("Flight only").performClick()
            app.onNodeWithText("Add to calendar").performScrollTo().performClick()
            val flight = sent.get()
            check(!flight.extras.toString().contains("18A"))
            val begin = flight.getLongExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, 0)
            val end = flight.getLongExtra(CalendarContract.EXTRA_EVENT_END_TIME, 0)
            check(begin == java.time.Instant.parse("2027-05-14T12:15:00Z").toEpochMilli())
            check(end == java.time.Instant.parse("2027-05-15T01:05:00Z").toEpochMilli())
        } finally {
            runner.removeMonitor(monitor)
        }
    }

    @Test fun reviewLinkRejectsUnencryptedInputBeforeImport() {
        app.onNodeWithTag("addTab").performClick()
        app.onNodeWithText("Open trip link").performScrollTo().performClick()
        capture("ReviewLink")
        app.onNodeWithText("Review plans").assertIsNotEnabled()
        app.onNode(hasSetTextAction()).performTextReplacement("http://example.com/0123456789abcdef0123456789abcdef/")
        app.onNodeWithText("Review plans").performScrollTo().performClick()
        app.onNodeWithText("Paste an HTTPS", substring = true).assertExists()
        app.onNodeWithText("Import plans").assertDoesNotExist()
    }

    @Test fun reviewBeforeSaving() {
        choose(studies.first())
        app.onNodeWithTag("addTab").performClick()
        capture("Add")
        app.onNodeWithText("From email").performClick()
        app.onNodeWithText("Use sample email").performClick()
        capture("Email")
        app.onNodeWithText("Review details").performClick()
        app.onNodeWithTag("planTitle").assertTextContains("P3 Long Stay")
        capture("Review")
        app.onNodeWithTag("time").performTextReplacement("29:00")
        app.onNodeWithText("Add to trip").assertIsNotEnabled()
        app.onNodeWithTag("time").performTextReplacement("12:15")
        app.onNodeWithText("Add to trip").performScrollTo().performClick()
        capture("Saved")
        app.onNodeWithText("P3 Long Stay", ignoreCase = true).assertExists()
        app.onNodeWithContentDescription("Share trip").performClick()
        capture("Share")
        app.onNodeWithText("12:15 · P3 Long Stay", substring = true).assertExists()
        app.onNodeWithText("PK-841", substring = true).assertDoesNotExist()
        app.onNodeWithContentDescription("Close").performClick()
        app.onNodeWithText("P3 Long Stay", ignoreCase = true).performScrollTo().performClick()
        capture("Details")
        app.onNodeWithText("Booking reference: PK-841").assertExists()
        app.onNodeWithText("Remove from trip").performClick()
        app.onNodeWithText("Remove").performClick()
        app.onNodeWithText("P3 Long Stay", ignoreCase = true).assertDoesNotExist()
    }
}
