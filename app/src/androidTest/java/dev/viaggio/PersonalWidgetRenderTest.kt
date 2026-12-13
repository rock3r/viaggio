package dev.viaggio

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

class PersonalWidgetRenderTest {
    @Test fun demoOrUnknownWidgetsCannotChooseATrip() {
        val app = InstrumentationRegistry.getInstrumentation().targetContext
        assertFalse(PersonalWidget.pin(app, ""))
        val spoof = Intent(PersonalWidget.OPEN).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, 37)
        assertNull(PersonalWidget.tripId(app, spoof))
    }

    @Test fun reapplyingRemovedStateClearsEveryBookingFieldOnALauncherView() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext
        val train = Stop("Train", "Reykjavík express", "2030-07-26", "06:10", "SEAT-SECRET")
        val plan = TravelPlan("test", "Iceland", listOf(train, train.copy(time = "16:00")))
        val card = widgetCard(plan.id, plan, ZoneId.of("Atlantic/Reykjavik"), Instant.EPOCH)
        instrumentation.runOnMainSync {
            val widget = PersonalWidget()
            val parent = FrameLayout(app)
            val root = widget.views(app, 0, "test-fixture", card).apply(app, parent)
            val open = root.findViewById<View>(R.id.personal_open)
            val cycle = root.findViewById<View>(R.id.personal_cycle)
            val density = app.resources.displayMetrics.density
            fun exact(dp: Int) = View.MeasureSpec.makeMeasureSpec(
                (dp * density).roundToInt(), View.MeasureSpec.EXACTLY
            )
            root.measure(exact(280), exact(120))
            root.layout(0, 0, root.measuredWidth, root.measuredHeight)
            assertEquals(View.VISIBLE, cycle.visibility)
            assertTrue(cycle.width >= (48 * density).roundToInt())
            val spoken = open.contentDescription.toString()
            assertTrue(spoken.contains(train.title))
            assertTrue(spoken.contains(train.time))
            assertFalse(spoken.contains(train.note))
            assertEquals(train.kind, root.findViewById<TextView>(R.id.personal_kind).text.toString())
            widget.views(app, 0, null, WidgetCard(WidgetPhase.Removed)).reapply(app, root)
            val removed = open.contentDescription.toString()
            assertFalse(removed.contains(plan.name))
            assertFalse(removed.contains(train.title))
            assertFalse(removed.contains(train.note))
            assertEquals(View.GONE, cycle.visibility)
            assertTrue(cycle.contentDescription.isNullOrEmpty())
            for (id in listOf(R.id.personal_clock, R.id.personal_kind, R.id.personal_name, R.id.personal_date)) {
                assertTrue(root.findViewById<TextView>(id).text.isEmpty())
            }
            assertEquals(app.getString(R.string.personal_widget_trips),
                root.findViewById<TextView>(R.id.personal_booking).text.toString())
        }
    }
}
