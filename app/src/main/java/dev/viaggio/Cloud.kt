package dev.viaggio

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

const val cloudRoot = "https://viaggio.seebs.biz/v1"
internal val tripKey = Regex("[0-9a-f]{32}")
internal class CloudFailure(val code: Int) : Exception()

internal data class CloudTrip(
    val name: String, val demo: Boolean, val bookings: List<Stop>,
    val gate: String?, val key: String, val revision: Int
)
internal fun payload(items: List<Stop>) = JSONObject().put("bookings", JSONArray(items.map { it.publicFields() }))

internal suspend fun requestTrip(path: String, token: String, payload: JSONObject? = null, delete: Boolean = false): JSONObject =
    withContext(Dispatchers.IO) {
        require(tripKey.matches(token) || (path == "session" && payload != null && !delete && token.isEmpty()))
        val api = URL("$cloudRoot/$path").openConnection() as HttpURLConnection
        try {
            api.instanceFollowRedirects = false
            api.connectTimeout = 8000
            api.readTimeout = 8000
            api.useCaches = false
            if (token.isNotEmpty()) api.setRequestProperty("Authorization", "Bearer $token")
            if (delete) api.requestMethod = "DELETE"
            if (payload != null) {
                val data = payload.toString().toByteArray()
                api.requestMethod = "POST"
                api.doOutput = true
                api.setFixedLengthStreamingMode(data.size)
                api.setRequestProperty("Content-Type", "application/json")
                api.outputStream.use { it.write(data) }
            }
            if (api.responseCode !in 200..201) throw CloudFailure(api.responseCode)
            api.inputStream.bufferedReader().use { reader ->
                val data = CharArray(128 * 1024)
                var n = 0
                while (n < data.size) {
                    val read = reader.read(data, n, data.size - n)
                    if (read < 0) break
                    n += read
                }
                check(n < data.size)
                JSONObject(String(data, 0, n))
            }
        } finally { api.disconnect() }
    }

internal suspend fun cloudTrip(path: String, token: String, body: JSONObject? = null): CloudTrip {
    val result = requestTrip(path, token, body)
    val demo = result.getBoolean("demo")
    val rows = parseStops(result.getJSONArray("bookings")).map { it.copy(note = "") }
    val gate = result.optJSONObject("flight")?.getString("gate")
    val key = result.optString("key", token)
    val name = result.getString("name")
    require(name.length in 1..60 && name.isNotBlank() && tripKey.matches(key))
    require(!demo || (name == "Tokyo" && gate in listOf("B12", "B18")))
    require(rows.all { if (demo) it.date in dates else it.date.asTripDate() != null })
    return CloudTrip(name, demo, rows, gate, key, result.getInt("revision"))
}

// Poll only the gate of an explicitly paired and tracked Tokyo trip.
// Shared bookings require review and never overwrite notes in the background.
internal suspend fun Context.fetchGate(key: String): Boolean {
    val gate = requestTrip("flight", key).getJSONObject("flight").getString("gate")
    require(gate == "B12" || gate == "B18")
    return gate == "B18"
}

private const val flightJobId = 208
internal fun Context.scheduleTracking() {
    val scheduler = getSystemService(JobScheduler::class.java)
    if (!tripPrefs.getBoolean("tracking", false) || !tripPrefs.contains("room-")) {
        scheduler.cancel(flightJobId)
        return
    }
    if (scheduler.getPendingJob(flightJobId) == null) {
        val job = JobInfo.Builder(flightJobId, ComponentName(this, GateJob::class.java))
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(15 * 60_000L)
            .build()
        scheduler.schedule(job)
    }
}

class GateJob : JobService() {
    private val worker = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var running: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val key = tripPrefs.getString("room-", null) ?: return false
        if (!tripPrefs.getBoolean("tracking", false) || !notificationsAllowed()) return false
        running = worker.launch {
            try {
                val changed = fetchGate(key)
                if (key == tripPrefs.getString("room-", null) && tripPrefs.getBoolean("tracking", false) &&
                    changed != tripPrefs.getBoolean("changed", false)) {
                    tripPrefs.edit { putBoolean("changed", changed) }
                    publishFlight(changed, true)
                }
            } catch (cancel: CancellationException) { throw cancel }
            catch (e: CloudFailure) {
                if (e.code == 404 && key == tripPrefs.getString("room-", null)) {
                    tripPrefs.edit { remove("room-") }
                    scheduleTracking()
                }
            } catch (_: Exception) { /* Keep last-known gate when offline. */ }
            if (isActive) jobFinished(params, false)
        }
        return true
    }
    override fun onStopJob(params: JobParameters): Boolean { running?.cancel(); return false }
    override fun onDestroy() { worker.cancel(); super.onDestroy() }
}
