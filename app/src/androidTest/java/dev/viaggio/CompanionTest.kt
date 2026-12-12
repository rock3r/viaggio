package dev.viaggio

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

class CompanionTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Test fun explicitRoundTripToLocalService() {
        val token = InstrumentationRegistry.getArguments().getString("pairingKey")
        assumeTrue("Requires the local API and adb reverse", token != null)
        runBlocking {
            val booking = extractBooking(example).copy(note = "local only")
            val sent = exchange(token!!, listOf(booking))
            val fetched = exchange(token, null)
            assertEquals(sent, fetched)
            assertTrue(fetched.bookings.any { it.sameBooking(booking) && it.note.isEmpty() })
            assertTrue(baseTrip.all { seed -> fetched.bookings.any { it.sameBooking(seed) } })
        }
    }

    @Test fun trackingUpdatesNotificationAndStops() {
        assumeTrue("Requires permission to post", context.notificationsAllowed())
        val manager = context.getSystemService(NotificationManager::class.java)
        try {
            for ((changed, gate) in listOf(false to "B12", true to "B18")) {
                context.publishFlight(changed, true)
                val until = System.currentTimeMillis() + 3000
                do {
                    val title = manager.activeNotifications.firstOrNull { it.id == 208 }
                        ?.notification?.extras?.getCharSequence("android.title").toString()
                    if (gate in title) break
                    Thread.sleep(100)
                    assertTrue("Notification did not change to $gate", System.currentTimeMillis() < until)
                } while (true)
            }
        } finally {
            context.publishFlight(false, false)
        }
    }

    @Test fun widgetAndServiceAreRegistered() {
        val pm = context.packageManager
        assertNotNull(pm.getReceiverInfo(android.content.ComponentName(context, TripWidget::class.java), 0))
        if (Build.VERSION.SDK_INT >= 36) {
            val info = pm.getServiceInfo(android.content.ComponentName(context, ViaggioFunctions::class.java), 0)
            assertEquals("android.permission.BIND_APP_FUNCTION_SERVICE", info.permission)
        }
        val before = context.tripPrefs.getBoolean("arrival", false)
        val widget = TripWidget()
        val flip = Intent(TripWidget.FLIP)
        widget.onReceive(context, flip)
        assertEquals(!before, context.tripPrefs.getBoolean("arrival", before))
        widget.onReceive(context, flip)
        assertEquals(before, context.tripPrefs.getBoolean("arrival", !before))
    }
}
