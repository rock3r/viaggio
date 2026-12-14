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
import android.os.Bundle
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

private const val FLIGHT_CHANNEL = "flight_tracking"
private const val FLIGHT_NOTIFICATION = 208
private const val TOGGLE_DETAILS = "dev.viaggio.TOGGLE_FLIGHT_DETAILS"

private fun openFlightIntent(context: Context): PendingIntent = PendingIntent.getActivity(
    context,
    0,
    Intent(context, MainActivity::class.java).setAction("dev.viaggio.FLIGHT")
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
    PendingIntent.FLAG_IMMUTABLE,
)

fun updateFlight(context: Context, tracking: Boolean) {
    val manager = NotificationManagerCompat.from(context)
    if (!tracking) {
        manager.cancel(FLIGHT_NOTIFICATION)
        return
    }
    if (Build.VERSION.SDK_INT >= 33 &&
        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) return
    if (!manager.areNotificationsEnabled()) return

    manager.createNotificationChannel(
        NotificationChannel(FLIGHT_CHANNEL, context.getText(R.string.flight_channel), NotificationManager.IMPORTANCE_LOW),
    )
    // Keep the system template: custom notification views would prevent Live Update promotion.
    val builder = NotificationCompat.Builder(context, FLIGHT_CHANNEL)
        .setSmallIcon(R.drawable.flight_plane)
        .setColor(context.getColor(R.color.flight_orange))
        .setContentTitle(context.getText(R.string.flight_notification_title))
        .setContentText(context.getText(R.string.flight_notification_text))
        .setStyle(NotificationCompat.BigTextStyle().bigText(context.getText(R.string.flight_notification_expanded)))
        .setContentIntent(openFlightIntent(context))
        .setCategory(NotificationCompat.CATEGORY_STATUS)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setShowWhen(false)
        .setShortCriticalText(context.getString(R.string.flight_gate))
        .setRequestPromotedOngoing(true)
    val notification = builder.build()
    // Android 16's original rules require colourization. Later releases prohibit it.
    val useLegacyStyle = Build.VERSION.SDK_INT == 36 && !notification.hasPromotableCharacteristics()
    manager.notify(FLIGHT_NOTIFICATION, if (useLegacyStyle) builder.setColorized(true).build() else notification)
}

fun pinFlight(context: Context): Boolean {
    val manager = context.getSystemService(AppWidgetManager::class.java) ?: return false
    if (!manager.isRequestPinAppWidgetSupported) return false
    val extras = Bundle().apply {
        putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, RemoteViews(context.packageName, R.layout.flight_widget))
    }
    return manager.requestPinAppWidget(ComponentName(context, FlightWidget::class.java), extras, null)
}

class FlightWidget : AppWidgetProvider() {
    private fun pages(context: Context) = context.getSharedPreferences("flight_widget", Context.MODE_PRIVATE)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TOGGLE_DETAILS) return super.onReceive(context, intent)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val pages = pages(context)
        val key = id.toString()
        pages.edit().putBoolean(key, !pages.getBoolean(key, false)).apply()
        onUpdate(context, AppWidgetManager.getInstance(context), intArrayOf(id))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val editor = pages(context).edit()
        appWidgetIds.forEach { editor.remove(it.toString()) }
        editor.apply()
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val pages = pages(context)
        for (id in appWidgetIds) {
            val details = pages.getBoolean(id.toString(), false)
            val toggle = Intent(context, FlightWidget::class.java).setAction(TOGGLE_DETAILS)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            val views = RemoteViews(context.packageName, R.layout.flight_widget).apply {
                fun field(view: Int, schedule: Int, detail: Int) {
                    setTextViewText(view, context.getText(if (details) detail else schedule))
                }
                field(R.id.flight_headline, R.string.flight_route, R.string.flight_seat)
                field(R.id.flight_first_label, R.string.flight_boarding, R.string.flight_origin)
                field(R.id.flight_first_time, R.string.flight_board_time, R.string.flight_departure)
                field(R.id.flight_second_label, R.string.flight_departs, R.string.flight_destination)
                field(R.id.flight_second_time, R.string.flight_departure, R.string.flight_arrival)
                field(R.id.flight_toggle, R.string.flight_details, R.string.flight_times)
                setContentDescription(
                    android.R.id.background,
                    context.getText(if (details) R.string.flight_details_description else R.string.flight_times_description),
                )
                setOnClickPendingIntent(android.R.id.background, openFlightIntent(context))
                setOnClickPendingIntent(
                    R.id.flight_toggle,
                    PendingIntent.getBroadcast(context, id, toggle, PendingIntent.FLAG_IMMUTABLE),
                )
            }
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
