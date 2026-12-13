package dev.viaggio

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import androidx.core.app.NotificationCompat
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

val Context.tripPrefs get() = getSharedPreferences("tokyo-demo", Context.MODE_PRIVATE)

fun Stop.publicFields() = JSONObject().put("kind", kind).put("title", title).put("date", date)
    .put("time", time)

fun parseStops(array: JSONArray): List<Stop> = (0 until array.length()).map { i ->
    val obj = array.getJSONObject(i)
    Stop(obj.getString("kind"), obj.getString("title"), obj.getString("date"),
        obj.getString("time"), obj.optString("note"), obj.optString("zoneId")).also { require(it.valid) }
}

fun Context.additions() = runCatching {
    parseStops(JSONArray(tripPrefs.getString("additions", "[]")))
}.getOrDefault(emptyList())

fun Context.saveAdditions(items: List<Stop>) {
    tripPrefs.edit { putString("additions", JSONArray(items.map { it.publicFields().put("note", it.note) }).toString()) }
}

private const val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT

private fun Context.openFlight() = PendingIntent.getActivity(
    this, 1, Intent(this, MainActivity::class.java).setAction("dev.viaggio.FLIGHT")
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), flags
)

fun Context.notificationsAllowed() =
    (Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED) && getSystemService(NotificationManager::class.java).areNotificationsEnabled()

fun Context.publishFlight(changed: Boolean, tracking: Boolean) {
    val manager = getSystemService(NotificationManager::class.java)
    if (!tracking || !notificationsAllowed()) {
        manager.cancel(208)
    } else {
        manager.createNotificationChannel(NotificationChannel(
            "departures", "Demo flight updates", NotificationManager.IMPORTANCE_DEFAULT
        ))
        val gate = if (changed) "New gate B18" else "Gate B12"
        val update = NotificationCompat.Builder(this, "departures")
            .setSmallIcon(R.drawable.plane)
            .setContentTitle("NH 208 · $gate")
            .setContentText("Demo · Tokyo · Boards at 10:25 · Terminal 1")
            .setContentIntent(openFlight())
            .setOngoing(true)
            .setRequestPromotedOngoing(true)
            .setShortCriticalText(if (changed) "B18" else "B12")
            .build()
        manager.notify(208, update)
    }
    TripWidget.refresh(this)
}

class TripWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = refresh(context)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != FLIP) return super.onReceive(context, intent)
        val prefs = context.tripPrefs
        prefs.edit { putBoolean("arrival", !prefs.getBoolean("arrival", false)) }
        refresh(context)
    }

    companion object {
        const val FLIP = "dev.viaggio.FLIP"
        fun refresh(context: Context) {
            val arrival = context.tripPrefs.getBoolean("arrival", false)
            val gate = if (context.tripPrefs.getBoolean("changed", false)) "New gate B18" else "Gate B12"
            val flip = PendingIntent.getBroadcast(context, 0,
                Intent(context, TripWidget::class.java).setAction(FLIP), flags)
            val style = context.tripPrefs.getInt("style", 9)
            val (surface, accent) = when (style) {
                0 -> 0xFF0D3ECD to 0xFFFFD35A
                1 -> 0xFF6D0936 to 0xFFFFCB52
                2 -> 0xFF121429 to 0xFFDEFF78
                3 -> 0xFF005348 to 0xFFD8EE80
                4 -> 0xFF0D0E0E to 0xFFD8FE66
                5 -> 0xFF221F1D to 0xFFFFB69B
                6 -> 0xFF153FDE to 0xFFFFFFFF
                8 -> 0xFF10100F to 0xFFFF7241
                10 -> 0xFF101920 to 0xFFFFEECF
                11 -> 0xFF070E13 to 0xFF8FE4D2
                else -> 0xFF131415 to 0xFFFFC74C
            }
            val views = RemoteViews(context.packageName, R.layout.widget).apply {
                setInt(R.id.trip, "setBackgroundColor", surface.toInt())
                setTextColor(R.id.heading, accent.toInt())
                setTextColor(R.id.flip, accent.toInt())
                setImageViewResource(R.id.emblem, when (style) {
                    0 -> R.drawable.o_tidepool
                    1 -> R.drawable.o_hanami
                    2 -> R.drawable.o_firefly
                    3 -> R.drawable.o_grove
                    in 4..7 -> R.drawable.plane
                    else -> R.drawable.ribbon
                })
                setTextViewText(R.id.detail, if (arrival) "Haneda  ·  07:30 +1" else "$gate  ·  Boards 10:25")
                setTextViewText(R.id.flip, if (arrival) "Show boarding   →" else "Show arrival   →")
                setOnClickPendingIntent(R.id.flip, flip)
                setOnClickPendingIntent(R.id.trip, context.openFlight())
            }
            AppWidgetManager.getInstance(context).updateAppWidget(ComponentName(context, TripWidget::class.java), views)
        }
    }
}

@RequiresApi(36)
@AppFunctionServiceEntryPoint(serviceName = "ViaggioFunctions", appFunctionXmlFileName = "viaggio_functions")
abstract class TripFunctions : AppFunctionService() {
    /**
     * Offers a single reservation for the user to review in Viaggio. It does not book travel
     * or add to the itinerary until the owner reviews it. Requires an enabled personal trip.
     * @param confirmationText Plain confirmation text for one flight, train, hotel or parking booking.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun proposeBooking(confirmationText: String): String =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { offerBooking(confirmationText) }

    /** Returns the next booking category and local start time for the trip enabled by its owner. */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun nextTripEvent(): String =
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { nextPersonalBooking() }

    /** Lists the Tokyo trip including added bookings, without private notes. */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    fun tokyoItinerary(): String = itinerary((baseTrip + additions()).sortedWith(stopOrder),
        tripPrefs.getBoolean("changed", false), false)

    /** Returns the next flight and boarding gate for the fictional Tokyo trip. */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    fun nextFlight(): String {
        val gate = if (tripPrefs.getBoolean("changed", false)) "B18" else "B12"
        return "Demo flight NH 208, Milan to Tokyo, 18 May 2027, Terminal 1, gate $gate, boarding at 10:25 local."
    }
}
