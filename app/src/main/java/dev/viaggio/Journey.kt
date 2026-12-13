package dev.viaggio

import android.app.Application
import android.content.Intent
import androidx.core.content.edit
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

// Each navigation entry receives its own page, even while two panes are on screen.
class Journey(val page: Page, private val model: TripModel, private val onTrack: () -> Unit) {
    val stops get() = model.stops
    val changed get() = model.changed
    val tracking get() = model.tracking
    val gate get() = if (changed) "B18" else "B12"

    fun flight() = model.go(Page.Flight)
    fun plan() = model.go(Page.Plan)
    fun add() = model.go(Page.Add)
    fun share() = model.go(Page.Share)
    fun open(stop: Stop) {
        if (stop == outbound) return flight()
        model.selected = stop
        model.go(Page.Booking)
    }
    fun toggleTracking() = onTrack()
    fun changeGate() = model.update(changed = true)
}

class TripModel(private val app: Application, private val state: SavedStateHandle) : AndroidViewModel(app) {
    private val prefs = app.tripPrefs
    var library by mutableStateOf(app.library())
        private set
    var tripId by mutableStateOf(prefs.getString("active", "")?.takeIf { id -> library.any { it.id == id } }.orEmpty())
        private set
    val current get() = library.firstOrNull { it.id == tripId }
    val demo get() = tripId.isEmpty()
    val destination get() = current?.name ?: "Tokyo"
    var pairingVersion by mutableIntStateOf(0)
        private set
    fun keyFor(id: String = tripId): String {
        pairingVersion
        return prefs.getString("room-$id", null).orEmpty()
    }
    fun pair(token: String, id: String = tripId) {
        require(token.isEmpty() || tripKey.matches(token))
        prefs.edit { if (token.isEmpty()) remove("room-$id") else putString("room-$id", token) }
        pairingVersion++
        app.scheduleTracking()
    }

    private var extras by mutableStateOf(app.additions())
    val stops by derivedStateOf {
        val plan = current
        if (plan == null) (baseTrip + extras).sortedWith(stopOrder)
        else {
            val place = app.destinationZone(plan.id)
            plan.bookings.sortedWith(compareBy<Stop>({
                it.day().atTime(java.time.LocalTime.parse(it.time)).atZone(it.eventZone(place)).toInstant()
            }, { it.title }))
        }
    }
    var selected by mutableStateOf(stops.getOrNull(state["selected"] ?: -1))
    var style by mutableIntStateOf(prefs.getInt("style", 9).takeIf { it in lineup || it in alternates } ?: lineup.first())
        private set
    var changed by mutableStateOf(prefs.getBoolean("changed", false))
        private set
    var tracking by mutableStateOf(prefs.getBoolean("tracking", false) && app.notificationsAllowed())
        private set
    var sharedItem by mutableStateOf(stops.getOrNull(state["share"] ?: -1))
        private set
    var incoming by mutableStateOf(state.get<String>("draft").orEmpty())
        private set
    var importHint by mutableStateOf(state.get<String>("hint").orEmpty())
        private set
    var loading by mutableStateOf(false)
        private set
    private var reading: kotlinx.coroutines.Job? = null
    var suggestionId by mutableStateOf(state.get<String>("suggestion"))
        private set
    var pages by mutableStateOf(state.get<ArrayList<String>>("pages")?.map(Page::valueOf) ?: listOf(Page.Today))
        private set

    var editing by mutableStateOf(if (state.get<Boolean>("edit") == true) selected else null)
        private set
    // Another activity can accept a share while this one is in the background.
    // Keep its changes when this activity subsequently saves a booking.
    private val libraryChanges = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == "library") {
            val updated = app.library()
            if (updated != library) {
                val removed = !demo && updated.none { it.id == tripId }
                library = updated
                if (removed) {
                    activate(prefs.getString("active", "")?.takeIf { id -> updated.any { it.id == id } }.orEmpty())
                    go(Page.Trips)
                } else if (selected != null && selected !in stops && !demo) {
                    selected = null
                    go(Page.Plan)
                }
            }
        }
    }

    init { prefs.registerOnSharedPreferenceChangeListener(libraryChanges) }
    override fun onCleared() {
        prefs.unregisterOnSharedPreferenceChangeListener(libraryChanges)
        super.onCleared()
    }

    fun edit(item: Stop) {
        selected = item
        editing = item
        state["edit"] = true
        go(Page.Add)
    }
    private fun saveLibrary(items: List<TravelPlan>) {
        library = items
        prefs.edit { putString("library", JSONArray(items.map { it.json() }).toString()) }
        PersonalWidget.refresh(app)
    }
    fun activate(id: String) {
        require(id.isEmpty() || library.any { it.id == id })
        tripId = id
        prefs.edit { putString("active", id) }
        selected = null
        sharedItem = null
        state["share"] = -1
        incoming = ""
        clearEdit()
        go(Page.Today)
    }
    fun review(confirmation: Confirmation, pending: String? = null) {
        go(Page.Plan)
        incoming = confirmation.text
        importHint = confirmation.notice
        suggestionId = pending
        go(Page.Add)
    }

    fun acceptDraft() {
        suggestionId?.let { app.discardSuggestion(it) }
        suggestionId = null
    }

    private fun leaveForm() {
        reading?.cancel()
        loading = false
        incoming = ""
        suggestionId = null
        importHint = ""
        clearEdit()
    }

    fun createTrip(name: String) {
        require(name.isNotBlank() && name.length <= 60)
        val trip = TravelPlan(UUID.randomUUID().toString(), name.trim(), emptyList())
        saveLibrary(library + trip)
        activate(trip.id)
    }
    fun deleteTrip(id: String) {
        require(id.isNotBlank())
        if (tripId == id) activate("")
        prefs.edit { remove("room-$id") }
        app.removeSuggestionsForTrip(id)
        app.forgetDestination(id)
        app.forgetCover(id)
        saveLibrary(library.filterNot { it.id == id })
        if (demo) go(Page.Trips)
    }

    private fun clearEdit() { editing = null; state["edit"] = false }
    private fun replaceExtras(items: List<Stop>) {
        val plan = current
        if (plan != null) saveLibrary(library.map { if(it.id == plan.id) plan.copy(bookings = items) else it })
        else { extras = items; app.saveAdditions(items) }
    }
    fun saveEdit(item: Stop): Boolean {
        val original = editing ?: return false
        val rows = current?.bookings ?: extras
        if (original !in rows || !eligible(item) || rows.any { it != original && it.sameBooking(item) }) return false
        replaceExtras(rows.map { if (it == original) item else it })
        selected = item
        go(Page.Plan)
        return true
    }
    private fun eligible(s: Stop) = s.valid && s.localOffsets()?.isEmpty() != true && (if (demo) s.date in dates else s.date.asTripDate() != null)

    fun launch(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_PROCESS_TEXT) {
            val inline = intent.inlineConfirmation()
            if (inline != null) review(inline)
            else {
                review(Confirmation("", "If the transfer was interrupted, share the file again."))
                loading = true
                reading = viewModelScope.launch {
                    val result = app.readConfirmation(intent)
                    incoming = result.text
                    importHint = result.notice
                    state["draft"] = incoming
                    state["hint"] = importHint
                    loading = false
                }
            }
        } else if (intent.action == PersonalWidget.OPEN) {
            val id = PersonalWidget.tripId(app, intent)
            if (id != null && library.any { it.id == id }) activate(id) else go(Page.Trips)
        } else if (intent.action == "dev.viaggio.ADD") {
            go(Page.Plan)
            go(Page.Add)
        } else if (intent.action == "dev.viaggio.TRIPS") {
            go(Page.Trips)
        } else if (intent.action == "dev.viaggio.FLIGHT") {
            activate("")
            go(Page.Flight)
        } else if (intent.action == Intent.ACTION_MAIN && demo && !prefs.contains("active")) {
            go(Page.Trips)
        } else if (BuildConfig.DEBUG && intent.hasExtra("design")) {
            // Deterministic preview entry points, never accept writes or private data through them.
            if (!demo) activate("")
            val i = intent.getIntExtra("design", -1)
            if (i in 0..11) style = i
            val page = Page.entries.firstOrNull { it.name == intent.getStringExtra("page") } ?: Page.Today
            if (page == Page.Booking) selected = baseTrip[3]
            if (page == Page.Add && intent.getBooleanExtra("sample", false)) incoming = example
            changed = intent.getBooleanExtra("changed", false)
            go(if (page in listOf(Page.Add, Page.Booking)) Page.Plan else Page.Today)
            go(page)
        }
    }

    private fun stack(items: List<Page>) {
        pages = items
        state["draft"] = incoming
        state["hint"] = importHint
        state["suggestion"] = suggestionId
        state["pages"] = ArrayList(items.map { it.name })
        state["selected"] = stops.indexOf(selected)
    }

    fun shareOnly(stop: Stop?) {
        sharedItem = stop
        state["share"] = stops.indexOf(stop)
        stack(pages.filterNot { it == Page.Share } + Page.Share)
    }

    fun go(page: Page) {
        if (page == Page.Share) {
            sharedItem = null
            state["share"] = -1
        }
        if (page != Page.Add && pages.last() == Page.Add) leaveForm()
        when (page) {
            Page.Today -> stack(listOf(Page.Today))
            Page.Plan, Page.Share, Page.Trips -> stack(listOf(Page.Today, page))
            else -> stack(pages.takeWhile { it == Page.Today || it == Page.Plan } + page)
        }
    }

    fun back() {
        if (pages.last() == Page.Add) leaveForm()
        if (pages.size > 1) stack(pages.dropLast(1))
    }

    fun choose(id: Int) {
        style = id
        prefs.edit { putInt("style", id) }
        TripWidget.refresh(app)
    }

    fun update(changed: Boolean = this.changed, tracking: Boolean = this.tracking) {
        this.changed = changed
        this.tracking = tracking && app.notificationsAllowed()
        prefs.edit {
            putBoolean("changed", changed)
            putBoolean("tracking", this@TripModel.tracking)
        }
        app.publishFlight(changed, this.tracking)
        app.scheduleTracking()
    }

    fun add(items: List<Stop>): Int {
        val added = mutableListOf<Stop>()
        for (item in items) {
            if (eligible(item) && stops.none { it.sameBooking(item) } && added.none { it.sameBooking(item) }) added += item
        }
        if (added.isNotEmpty()) replaceExtras((current?.bookings ?: extras) + added)
        return added.size
    }

    fun remove(stop: Stop) {
        replaceExtras((current?.bookings ?: extras) - stop)
        if (pages.last() == Page.Booking) back()
    }
}
