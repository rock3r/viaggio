package dev.viaggio

import android.content.Context
import androidx.core.content.edit
import java.time.Instant
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/**
 * AppFunctions can only offer drafts to the inbox the owner has explicitly chosen.
 * No external caller gets the booking text back. All access stays in the app process.
 */
internal const val assistantTarget = "assistant-target"
internal const val reviewKey = "assistant-review"
internal data class Suggestion(val id: String, val trip: String, val draft: Confirmation, val created: Long)
private const val WEEK = 7L * 24 * 60 * 60 * 1_000
private val inboxLock = Any()

internal fun Context.suggestions(now: Long = System.currentTimeMillis()): List<Suggestion> = synchronized(inboxLock) {
    val items = JSONArray(tripPrefs.getString(reviewKey, "[]"))
    val rows = List(items.length()) { i ->
        val item = items.getJSONObject(i)
        Suggestion(item.getString("id"), item.getString("trip"),
            Confirmation(item.getString("text"), item.optString("notice")), item.getLong("created"))
    }.filter { it.created > now - WEEK }
    if (rows.size < items.length()) saveSuggestions(rows)
    rows
}

private fun Context.saveSuggestions(items: List<Suggestion>): Boolean {
    val data = JSONArray(items.map {
        JSONObject().put("id",it.id).put("trip",it.trip).put("text",it.draft.text)
            .put("notice",it.draft.notice).put("created",it.created)
    })
    return tripPrefs.edit().putString(reviewKey, data.toString()).commit()
}

internal fun Context.discardSuggestion(id: String) = synchronized(inboxLock) {
    saveSuggestions(suggestions().filterNot { it.id == id })
}

internal fun Context.removeSuggestionsForTrip(id: String) = synchronized(inboxLock) {
    if (tripPrefs.getString(assistantTarget,null) == id) tripPrefs.edit { remove(assistantTarget) }
    saveSuggestions(suggestions().filterNot { it.trip == id })
}

private fun Context.assistantPlan(): TravelPlan? {
    val id = tripPrefs.getString(assistantTarget,null) ?: return null
    return library().firstOrNull { it.id == id }
}

internal fun Context.offerBooking(raw: String): String {
    if (raw.isBlank() || raw.length > maxReviewChars) return "Provide one confirmation of up to 12,000 characters."
    val draft = prepareConfirmation(raw)
    if (draft.text.isBlank()) return draft.notice
    return synchronized(inboxLock) {
        val plan = assistantPlan() ?: return@synchronized "Select a trip for AppFunctions in Viaggio under Trips first."
        val pending = suggestions()
        if (pending.any { it.trip == plan.id && it.draft.text == draft.text }) return@synchronized "Already awaiting review in Trips."
        if (pending.size >= 12) return@synchronized "Inbox full. Review pending bookings in Viaggio first."
        val item = Suggestion(UUID.randomUUID().toString(),plan.id,draft,System.currentTimeMillis())
        if (saveSuggestions(pending + item)) "Draft received. Open Trips in Viaggio to review and save it."
        else "Could not store a draft. Check device storage."
    }
}

// Return only a category and the local schedule. User-supplied names, email, notes
// and booking references are deliberately excluded from assistant responses.
internal fun Context.nextPersonalBooking(now: Instant = Instant.now()): String {
    val plan = assistantPlan() ?: return "Select a trip for AppFunctions in Viaggio under Trips first."
    val zone = destinationZone(plan.id)
    val next = widgetCard(plan.id, plan, zone, now).leg ?: return "No upcoming bookings."
    return "${next.kind} · ${next.day} · ${next.time} (${next.zone.id})"
}
