@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3AdaptiveApi::class)

package dev.viaggio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {
    private var request by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) request = intent
        setContent { Viaggio(request) }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        request = intent
    }
}

@Serializable private data object Home : NavKey
@Serializable private data object Air : NavKey
@Serializable private data object Gallery : NavKey
@Serializable private data object Board : NavKey

private val LocalGateMotion = compositionLocalOf<SharedTransitionScope?> { null }

@Composable
fun Modifier.gateTransition(): Modifier {
    val scope = LocalGateMotion.current ?: return this
    // A spatial bounce at this distance can carry B24 over the flight header.
    val travel = MaterialTheme.motionScheme.defaultEffectsSpec<Rect>()
    val fade = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    return with(scope) {
        sharedBounds(
            rememberSharedContentState("NH 208 gate"), LocalNavAnimatedContentScope.current,
            boundsTransform = BoundsTransform { _, _ -> travel },
            enter = fadeIn(fade), exit = fadeOut(fade),
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Fit),
        )
    }
}

@Composable
fun Viaggio(request: Intent? = null) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("viaggio", Context.MODE_PRIVATE) }
    var selection by rememberSaveable { mutableStateOf(prefs.getString("design", null)) }
    val study = studies.find { it.name == selection } ?: Relay
    fun savedTrips(): Shelf {
        prefs.getString("trips", null)?.let { return Json.decodeFromString(it) }
        val legacy = prefs.getString("plans", null)?.let { Json.decodeFromString<List<DemoPlan>>(it) }
        val tokyo = Trip(demo.copy(plans = legacy?.map { it.plan() } ?: connections), id = "demo")
        return Shelf(listOf(tokyo), tokyo.id)
    }
    var shelf by remember { mutableStateOf(savedTrips()) }
    val trip by rememberUpdatedState(shelf.active)
    val itinerary = trip.itinerary
    var tracking by remember { mutableStateOf(prefs.getBoolean("tracking", false)) }
    val stack = rememberNavBackStack(Home)
    var sheet by rememberSerializable { mutableStateOf(Panel()) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    fun message(text: String) {
        snackbar.currentSnackbarData?.dismiss()
        scope.launch { snackbar.showSnackbar(text) }
    }
    fun home() { while (stack.size > 1) stack.removeLastOrNull() }
    // A share can open another task. Never apply an old editor to a different itinerary.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val latest = savedTrips()
        if (latest.active != shelf.active) {
            sheet = Panel()
            home()
        }
        shelf = latest
        tracking = prefs.getBoolean("tracking", false)
        selection = prefs.getString("design", null)
    }
    fun save(updated: Shelf, note: String) {
        shelf = updated
        prefs.edit().putString("trips", Json.encodeToString(updated)).remove("plans").apply()
        sheet = Panel()
        home()
        if (note.isNotEmpty()) message(note)
    }
    val directive = calculatePaneScaffoldDirective(currentWindowAdaptiveInfoV2())
    val paired = directive.maxHorizontalPartitions > 1
    val strategy = rememberListDetailSceneStrategy<NavKey>(directive = directive)
    val route = stack.last()
    LaunchedEffect(route, sheet.page) {
        if (route == Gallery || sheet.page != Page.Closed) snackbar.currentSnackbarData?.dismiss()
    }
    val actions = Journey(
        itinerary.plans, tracking,
        openFlight = {
            if (stack.last() == Gallery) stack.removeLastOrNull()
            if (paired) {
                if (stack.last() != Board) stack.add(Board)
            }
            else if (stack.last() != Air) stack.add(Air)
        },
        openPlan = { sheet = Panel(Page.Details, plan = it) },
        share = { sheet = Panel(Page.Share) },
        add = { sheet = Panel(Page.Add) },
        toggleTracking = {
            tracking = !tracking
            prefs.edit().putBoolean("tracking", tracking).apply()
            if (tracking) sheet = Panel(Page.Follow)
            else updateFlight(context, false)
        },
        back = ::home,
        paired = paired,
    )
    LaunchedEffect(request) {
        when (request?.action) {
            "dev.viaggio.FLIGHT" -> {
                if (!itinerary.demo) save(shelf.open(shelf.trips.first { it.itinerary.demo }), "")
                sheet = Panel()
                actions.openFlight()
            }
            Intent.ACTION_SEND -> {
                val text = request.getCharSequenceExtra(Intent.EXTRA_TEXT)?.take(16_384)?.toString()
                if (text.isNullOrBlank()) message("Share booking text or paste a confirmation in Add")
                else {
                    home()
                    sheet = Panel.edit(reviewEmail(text, itinerary), imported = true)
                }
            }
        }
    }
    val current by rememberUpdatedState(actions)
    val colors = study.colors
    val activity = context as? ComponentActivity
    SideEffect {
        if (activity != null) {
            val bars = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            bars.isAppearanceLightStatusBars = colors.surface.luminance() > .4f
            bars.isAppearanceLightNavigationBars = colors.surface.luminance() > .4f
        }
    }
    MaterialExpressiveTheme(colorScheme = colors) {
        BoxWithConstraints(Modifier.fillMaxSize().onPreviewKeyEvent { event ->
            if (event.key == Key.Escape && event.type == KeyEventType.KeyUp && stack.size > 1) {
                stack.removeLastOrNull()
                true
            } else false
        }) {
            val rail = maxWidth >= 600.dp
            val navType = if (rail) NavigationSuiteType.WideNavigationRailCollapsed
                else NavigationSuiteType.ShortNavigationBarCompact
            NavigationSuiteScaffold(
                navigationSuiteType = navType,
                containerColor = colors.surface,
                navigationSuiteColors = NavigationSuiteDefaults.colors(
                    shortNavigationBarContainerColor = colors.surface,
                ),
                navigationItems = {
                    NavigationSuiteItem(route == Home || (paired && route == Air), ::home,
                        { Icon(Icons.AutoMirrored.Outlined.EventNote, null) }, { Text(if (itinerary.demo) "Demo" else "Plan") },
                        Modifier.testTag("tripTab"), navType)
                    if (itinerary.demo && !paired) NavigationSuiteItem(route == Air, actions.openFlight,
                        { Icon(Icons.Outlined.Flight, null) }, { Text("Flight") },
                        Modifier.testTag("airTab"), navType)
                    if (itinerary.demo && paired) NavigationSuiteItem(route == Board, actions.openFlight,
                        { Icon(Icons.Outlined.ConfirmationNumber, null) }, { Text("Gate") },
                        Modifier.testTag("gateTab"), navType)
                    NavigationSuiteItem(false, actions.add,
                        { Icon(Icons.Outlined.AddCircleOutline, null) }, { Text("Add") },
                        Modifier.testTag("addTab"), navType)
                    NavigationSuiteItem(false, { sheet = Panel(Page.Trips) },
                        { Icon(Icons.Outlined.Luggage, null) }, { Text("Trips") },
                        Modifier.testTag("tripsTab"), navType)
                    NavigationSuiteItem(route == Gallery, { if (route != Gallery) stack.add(Gallery) },
                        { Icon(Icons.Outlined.Palette, null) }, { Text("Designs") },
                        Modifier.testTag("designTab"), navType)
                },
            ) {
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(
                    if (rail) WindowInsetsSides.Vertical + WindowInsetsSides.End
                    else WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                ))) {
                    val fade = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                    key(study.name, trip.id) {
                        SharedTransitionLayout {
                            CompositionLocalProvider(LocalGateMotion provides if (paired) null else this) {
                                NavDisplay(
                                    backStack = stack,
                                    sceneStrategies = listOf(strategy),
                                    transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
                                    popTransitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) },
                                    entryProvider = entryProvider {
                                        entry<Home>(metadata = ListDetailSceneStrategy.listPane {
                                            Pane {
                                                if (trip.itinerary.demo) study.flight(current)
                                                else TripTimeline(study, trip, current)
                                            }
                                        }) {
                                            Pane {
                                                if (trip.itinerary.demo) study.trip(current)
                                                else PersonalTrip(study, trip, current) { sheet = Panel(Page.EditTrip) }
                                            }
                                        }
                                        entry<Air>(metadata = ListDetailSceneStrategy.detailPane()) {
                                            Pane { study.flight(current) }
                                        }
                                        entry<Board> {
                                            DepartureBoard(study, ::home) { sheet = Panel(Page.Gate) }
                                        }
                                        entry<Gallery> {
                                            val close = { if (stack.last() == Gallery) stack.removeLastOrNull(); Unit }
                                            Designs(study, close, personal = !itinerary.demo) {
                                                selection = it.name
                                                prefs.edit().putString("design", selection).apply()
                                                close()
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                    SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(12.dp))
                }
            }
        }
        TripPanel(study, sheet, shelf, { sheet = it }, ::save, ::message)
    }
}

@Composable
private fun Pane(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 640.dp).fillMaxSize()) { content() }
    }
}
