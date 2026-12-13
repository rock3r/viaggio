package dev.viaggio

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ConfirmationShareTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun htmlAndSelectionUseTextOnly() {
        val html = Intent(Intent.ACTION_SEND).setType("text/html")
            .putExtra(Intent.EXTRA_HTML_TEXT, "<p>Train confirmation</p><p>Tokyo to Kamakura</p><p>20 May 2027, 09:16</p>")
        val selection = Intent(Intent.ACTION_PROCESS_TEXT).putExtra(Intent.EXTRA_PROCESS_TEXT, example)
        for (intent in listOf(html, selection)) {
            assertEquals(extractBooking(example), extractBooking(intent.inlineConfirmation()!!.text))
        }
    }

    @Test fun sharingGuardRejectsLocalFilesLinksAndMissingGrants() = runBlocking {
        for (address in listOf("file:///invalid.ics", "https://example.invalid/test.ics",
            "content://dev.viaggio.fake/event", "content://10@fake.provider/test")) {
            val stream = Intent(Intent.ACTION_SEND).setType("text/calendar")
                .putExtra(Intent.EXTRA_STREAM, Uri.parse(address))
            assertNull(stream.inlineConfirmation())
            assertTrue(context.readConfirmation(stream).text.isBlank())
            stream.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            assertTrue(context.readConfirmation(stream).text.isBlank())
        }
    }

    @Test fun rejectAmbiguousShares() {
        val one = ClipData.newPlainText("One", example)
        one.addItem(ClipData.Item("Second event"))
        val intent = Intent(Intent.ACTION_SEND).setType("text/plain").apply { clipData = one }
        val result = intent.inlineConfirmation()!!
        assertTrue(result.text.isEmpty())
        assertTrue(result.notice.isNotBlank())
    }
}
