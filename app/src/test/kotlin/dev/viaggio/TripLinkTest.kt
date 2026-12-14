package dev.viaggio

import org.junit.Assert.*
import org.junit.Test

class TripLinkTest {
    private val key = "0123456789abcdef0123456789ABCDEF"

    @Test fun derivesOnlyTheTripEndpointOnThePastedOrigin() {
        val site = "https://review.example:8443/$key/"
        val api = "${site}api/trip"
        assertEquals(api, tripEndpoint("  $site#Relay/portrait\n")?.toString())
        assertEquals(api, tripEndpoint(site)?.toString())
        assertEquals(api, tripEndpoint(api)?.toString())
        assertEquals("https://another.example/$key/api/trip",
            tripEndpoint("https://another.example/$key/#Relay/portrait")?.toString())
    }

    @Test fun rejectsNonReviewLinksBeforeConnecting() {
        val site = "https://review.example"
        for (link in listOf(
            "not a link", "http://review.example/$key/", "https:///$key/",
            "https://user@review.example/$key/", "$site:65536/$key/", "$site/$key/?extra=1",
            "$site/${key.drop(1)}/", "$site/${key}0/", "$site/${key.drop(1)}g/",
            "$site/other/$key/", "$site/$key/api/other", "$site/$key/api/trip/extra",
            "$site/$key/%61pi/trip", "$site/$key/../api/trip",
        )) assertNull(link, tripEndpoint(link))
    }

    @Test fun enforcesTheByteLimitBeforeImporting() {
        val trip = connections.exportTrip()
        val atLimit = trip + " ".repeat(128 * 1024 - trip.encodeToByteArray().size)
        assertEquals(connections.map { it.copy(reference = "") }, atLimit.byteInputStream().readTrip())
        assertNull((atLimit + " ").byteInputStream().readTrip())
        assertNull(trip.replace("viaggio/1", "viaggio/2").byteInputStream().readTrip())
    }
}
