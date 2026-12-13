package dev.viaggio

import android.app.Application
import android.content.Intent
import androidx.core.content.edit
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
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
    val stops by derivedStateOf { (current?.bookings ?: (baseTrip + extras)).sortedWith(stopOrder) }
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
    var pages by mutableStateOf(state.get<ArrayList<String>>("pages")?.map(Page::valueOf) ?: listOf(Page.Today))
        private set

    var editing by mutableStateOf(if (state.get<Boolean>("edit") == true) selected else null)
        private set
    fun edit(item: Stop) {
        editing = item
        state["edit"] = true
        go(Page.Add)
    }
    private fun saveLibrary(items: List<TravelPlan>) {
        library = items
        prefs.edit { putString("library", JSONArray(items.map { it.json() }).toString()) }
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
        app.forgetDestination(id)
        app.forgetCover(id)
        saveLibrary(library.filterNot { it.id == id })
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
    private fun eligible(s: Stop) = s.valid && (if (demo) s.date in dates else s.date.asTripDate() != null)

    fun launch(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND || intent.action == Intent.ACTION_PROCESS_TEXT) {
            incoming = listOfNotNull(intent.getStringExtra(Intent.EXTRA_SUBJECT),
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString(),
                intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()).joinToString("\n").take(12000)
            go(Page.Plan)
            go(Page.Add)
        } else if (intent.action == "dev.viaggio.ADD") {
            go(Page.Plan)
            go(Page.Add)
        } else if (intent.action == "dev.viaggio.TRIPS") {
            go(Page.Trips)
        } else if (intent.action == "dev.viaggio.FLIGHT") {
            activate("")
            go(Page.Flight)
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
        if (page != Page.Add && pages.last() == Page.Add) { incoming = ""; clearEdit() }
        when (page) {
            Page.Today -> stack(listOf(Page.Today))
            Page.Plan, Page.Share, Page.Trips -> stack(listOf(Page.Today, page))
            else -> stack(pages.takeWhile { it == Page.Today || it == Page.Plan } + page)
        }
    }

    fun back() {
        if (pages.last() == Page.Add) { incoming = ""; clearEdit() }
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
        back()
    }
}
