package dev.viaggio

import android.app.Application
import android.content.Intent
import androidx.core.content.edit
import androidx.compose.runtime.*
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle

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
    private var extras by mutableStateOf(app.additions())
    val stops by derivedStateOf { (baseTrip + extras).sortedWith(stopOrder) }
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

    fun launch(intent: Intent) {
        if (intent.action == Intent.ACTION_SEND) {
            incoming = listOfNotNull(intent.getStringExtra(Intent.EXTRA_SUBJECT),
                intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()).joinToString("\n").take(12000)
            go(Page.Plan)
            go(Page.Add)
        } else if (intent.action == "dev.viaggio.FLIGHT") {
            go(Page.Today)
            go(Page.Flight)
        } else if (BuildConfig.DEBUG && intent.hasExtra("design")) {
            // Deterministic preview entry points, never accept writes or private data through them.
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
        if (page != Page.Add && pages.last() == Page.Add) incoming = ""
        when (page) {
            Page.Today -> stack(listOf(Page.Today))
            Page.Plan, Page.Share -> stack(listOf(Page.Today, page))
            else -> stack(pages.takeWhile { it == Page.Today || it == Page.Plan } + page)
        }
    }

    fun back() {
        if (pages.last() == Page.Add) incoming = ""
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
    }

    fun add(items: List<Stop>): Int {
        val added = mutableListOf<Stop>()
        for (item in items) {
            if (item.valid && stops.none { it.sameBooking(item) } && added.none { it.sameBooking(item) }) added += item
        }
        extras = extras + added
        app.saveAdditions(extras)
        return added.size
    }

    fun remove(stop: Stop) {
        extras = extras - stop
        app.saveAdditions(extras)
        back()
    }
}
