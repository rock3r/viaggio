package dev.viaggio

import androidx.core.content.edit
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.util.UUID

class DestinationStorageTest {
    @Test fun zonesStayLocalToOnePlanAndCanBeRemoved() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val id = UUID.randomUUID().toString()
        val key = "destination-$id"
        try {
            context.tripPrefs.edit {
                putString(key, """{"name":"Reykjavik","latitude":64.13548,"longitude":-21.89541,"timezone":"Atlantic/Reykjavik"}""")
            }
            assertEquals(ZoneId.of("Atlantic/Reykjavik"), context.destinationZone(id))
            assertNull(context.destinationZone("$id-other"))
            context.tripPrefs.edit { putString(key, "corrupt data") }
            assertNull(context.destinationZone(id))
        } finally {
            context.forgetDestination(id)
        }
        assertFalse(context.tripPrefs.contains(key))
    }
}
