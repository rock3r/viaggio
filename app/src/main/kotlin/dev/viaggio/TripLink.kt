package dev.viaggio

import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URISyntaxException
import javax.net.ssl.HttpsURLConnection

private val reviewPath = Regex("/([0-9a-fA-F]{32})/(?:api/trip)?")

internal fun tripEndpoint(link: String): URI? {
    val uri = try {
        URI(link.trim())
    } catch (_: URISyntaxException) {
        return null
    }
    if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrEmpty() ||
        uri.rawUserInfo != null || uri.rawQuery != null || uri.port == 0 || uri.port > 65535) return null
    val key = reviewPath.matchEntire(uri.rawPath.orEmpty())?.groupValues?.get(1) ?: return null
    return uri.resolve("/$key/api/trip")
}

internal fun fetchTrip(endpoint: URI): List<Plan>? = try {
    val connection = endpoint.toURL().openConnection() as HttpsURLConnection
    try {
        connection.instanceFollowRedirects = false
        connection.useCaches = false
        connection.connectTimeout = 10_000
        connection.readTimeout = 10_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("Accept", "application/json")
        if (connection.responseCode == HttpURLConnection.HTTP_OK) connection.inputStream.use { it.readTrip() }
        else null
    } finally {
        connection.disconnect()
    }
} catch (_: IOException) {
    null
} catch (_: SecurityException) {
    null
}

internal fun InputStream.readTrip(): List<Plan>? = readSnapshot()?.let(::importTrip)

// Read one extra byte so an oversized response can't be mistaken for a complete trip.
internal fun InputStream.readSnapshot(): String? {
    val data = ByteArray(128 * 1024 + 1)
    var size = 0
    while (size < data.size) {
        val count = read(data, size, data.size - size)
        if (count < 0) return data.decodeToString(0, size)
        size += count
    }
    return null
}
