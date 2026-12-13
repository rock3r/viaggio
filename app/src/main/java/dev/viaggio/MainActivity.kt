@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi::class
)

package dev.viaggio

import android.Manifest
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.view.WindowCompat
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import kotlinx.coroutines.launch
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.*

// The same handoff applies to taps, Up and system Back. The two surfaces
// take turns owning the transit line, including on the shortest phone layout.
private object RouteMotion {
    private const val clearMillis = 85
    private const val revealMillis = 145
    val clear = tween<Float>(clearMillis)
    val reveal = tween<Float>(revealMillis, delayMillis = clearMillis)
    val lift = tween<IntOffset>(revealMillis, delayMillis = clearMillis)
}

class MainActivity : ComponentActivity() {
    private val model by viewModels<TripModel>()
    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_ESCAPE && model.pages.size > 1) {
            model.back()
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) model.launch(intent)
        setContent { Viaggio(model) }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                applicationContext.scheduleTracking()
                while (isActive) {
                    val key = model.keyFor("")
                    if (model.tracking && key.isNotEmpty() && applicationContext.notificationsAllowed()) {
                        try {
                            val changed = applicationContext.fetchGate(key)
                            if (key == model.keyFor("") && model.tracking &&
                                (changed != model.changed || changed != tripPrefs.getBoolean("changed", false))) {
                                model.update(changed = changed)
                            }
                        } catch (cancel: CancellationException) { throw cancel }
                        catch (e: CloudFailure) {
                            if (e.code == 404 && key == model.keyFor("")) model.pair("", "")
                        } catch (_: Exception) { /* Keep the last gate while offline. */ }
                    }
                    delay(12_000)
                }
            }
        }
    }
}

private val destinations = listOf(
    Triple(Page.Today, "Today", Icons.Rounded.FlightTakeoff),
    Triple(Page.Plan, "Itinerary", Icons.Rounded.CalendarMonth),
    Triple(Page.Trips, "Trips", Icons.Rounded.Luggage),
    Triple(Page.Share, "Share", Icons.Rounded.Share)
)
val LocalPaired = staticCompositionLocalOf { false }
val LocalEmbeddedPlan = staticCompositionLocalOf { false }
val LocalCompanion = staticCompositionLocalOf { false }
private val LocalStylePicker = staticCompositionLocalOf<() -> Unit> { {} }

@Composable
fun StyleButton() {
    IconButton(onClick = LocalStylePicker.current) {
        Icon(Icons.Rounded.Palette, "Change design")
    }
}

@Composable
fun Design(id: Int, content: @Composable () -> Unit) {
    when (id / 4) {
        0 -> OrganicTheme(id, content)
        1 -> TypeTheme(id - 4, content)
        else -> RetroTheme(id - 8, content)
    }
}

@Composable
fun Viaggio(model: TripModel) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val snacks = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val message: (String) -> Unit = {
        scope.launch {
            snacks.currentSnackbarData?.dismiss()
            snacks.showSnackbar(it)
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        model.update(tracking = allowed)
        if (!model.tracking) message("Notifications are off. You can still check this flight here.")
    }
    val haptic = LocalHapticFeedback.current
    val track: () -> Unit = {
        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
        when {
            model.tracking -> model.update(tracking = false)
            context.notificationsAllowed() -> model.update(tracking = true)
            Build.VERSION.SDK_INT >= 33 -> permission.launch(Manifest.permission.POST_NOTIFICATIONS)
            else -> message("Turn on notifications in Android settings to follow this flight.")
        }
    }
    val pending = rememberPending()
    val id = model.style
    Design(id) {
        val view = LocalView.current
        val palette = MaterialTheme.colorScheme
        val light = palette.surface.luminance() > .5f
        SideEffect {
            if (context is ComponentActivity) {
                val bars = WindowCompat.getInsetsController(context.window, view)
                bars.isAppearanceLightStatusBars = light
                bars.isAppearanceLightNavigationBars = light
            }
        }
        val wide = currentWindowAdaptiveInfoV2().windowSizeClass.isWidthAtLeastBreakpoint(600)
        val smallNav = !currentWindowAdaptiveInfoV2().windowSizeClass.isWidthAtLeastBreakpoint(360) && androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.1f
        val active = model.pages.last { page -> destinations.any { it.first == page } }
        CompositionLocalProvider(LocalStylePicker provides { choosing = true }) {
            NavigationSuiteScaffold(
                layoutType = if (wide) NavigationSuiteType.NavigationRail else NavigationSuiteType.NavigationBar,
                navigationSuiteColors = NavigationSuiteDefaults.colors(
                    navigationBarContainerColor = palette.surface,
                    navigationRailContainerColor = palette.surface
                ),
                navigationSuiteItems = {
                    destinations.forEach { (page, name, icon) ->
                        item(
                            selected = active == page,
                            onClick = { model.go(page) },
                            icon = {
                                if (page == Page.Trips && pending.isNotEmpty()) {
                                    BadgedBox(badge = { Badge { Text(pending.size.toString()) } }) { Icon(icon, null) }
                                } else Icon(icon, null)
                            },
                            label = { Text(if (smallNav && page == Page.Plan) "Plan" else name) }
                        )
                    }
                }
            ) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snacks) },
                    containerColor = palette.surface,
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { insets ->
                    val strategy = rememberListDetailSceneStrategy<Page>()
                    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
                    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
                    // Never crossfade two copies of the Interchange line. The departing
                    // surface clears before the next route is revealed.
                    val routeTransition: AnimatedContentTransitionScope<*>.() -> ContentTransform = {
                        (fadeIn(RouteMotion.reveal) + slideInVertically(RouteMotion.lift) { it / 60 })
                            .togetherWith(fadeOut(RouteMotion.clear))
                    }
                    val detailMotion = if (id == 9) {
                        NavDisplay.transitionSpec(routeTransition) + NavDisplay.popTransitionSpec(routeTransition)
                    } else NavDisplay.transitionSpec {
                        (slideInHorizontally(spatial) { minOf(it / 8, 112) } + fadeIn(effects)) togetherWith
                            (slideOutHorizontally(spatial) { -minOf(it / 20, 42) } + fadeOut(effects))
                    } + NavDisplay.popTransitionSpec {
                        (slideInHorizontally(spatial) { -minOf(it / 20, 42) } + fadeIn(effects)) togetherWith
                            (slideOutHorizontally(spatial) { minOf(it / 8, 112) } + fadeOut(effects))
                    }
                    val transition: AnimatedContentTransitionScope<*>.() -> ContentTransform = {
                        fadeIn(effects) togetherWith fadeOut(effects)
                    }
                    NavDisplay(
                        backStack = model.pages,
                        modifier = Modifier.fillMaxSize().padding(insets).consumeWindowInsets(insets).imePadding(),
                        onBack = { model.back() },
                        sceneStrategies = listOf(strategy),
                        transitionSpec = if (id == 9) routeTransition else transition,
                        popTransitionSpec = if (id == 9) routeTransition else transition,
                        entryProvider = { page ->
                            val metadata = when (page) {
                                Page.Today, Page.Plan -> ListDetailSceneStrategy.listPane(
                                    sceneKey = page,
                                    detailPlaceholder = {
                                        val paired = when {
                                            model.demo && model.style == 9 -> Page.Flight
                                            page == Page.Today -> Page.Plan
                                            model.demo -> Page.Flight
                                            else -> Page.Booking
                                        }
                                        CompositionLocalProvider(
                                            LocalEmbeddedPlan provides (paired == Page.Plan),
                                            LocalCompanion provides (paired == Page.Plan)
                                        ) {
                                            Pane(paired, model, track, message, placeholder = true)
                                        }
                                    }
                                )
                                Page.Share, Page.Trips -> emptyMap()
                                else -> ListDetailSceneStrategy.detailPane(sceneKey = active) + detailMotion
                            }
                            NavEntry(page, metadata = metadata) {
                                val follows = it != model.pages.last() || it == Page.Plan
                                CompositionLocalProvider(LocalCompanion provides follows) {
                                    Pane(it, model, track, message)
                                }
                            }
                        }
                    )
                }
            }
            if (choosing) Picker(model, onClose = { choosing = false })
        }
    }
}

@Composable
private fun Pane(
    page: Page, model: TripModel, track: () -> Unit, message: (String) -> Unit, placeholder: Boolean = false
) {
    val windowWidth = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.width
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Navigation 3 allocates panes after window insets and rail space are known.
        // Narrow single-pane landscapes still need the complete standalone screen.
        val paired = placeholder || windowWidth - constraints.maxWidth > with(androidx.compose.ui.platform.LocalDensity.current) { 240.dp.toPx() }
        CompositionLocalProvider(LocalPaired provides paired) {
            PaneContent(page, model, track, message, placeholder)
        }
    }
}

@Composable
private fun PaneContent(
    page: Page, model: TripModel, track: () -> Unit, message: (String) -> Unit, placeholder: Boolean
) {
    val journey = Journey(page, model, track)
    if (placeholder && page == Page.Flight && model.style == 9 && model.pages.last() == Page.Today) {
        BoardingSummary(journey)
        return
    }
    val booking = if (placeholder && page == Page.Booking && !model.demo) {
        upcomingBooking(model) ?: run { EmptyItinerary(journey); return }
    } else model.selected
    if (model.demo && model.style == 9 && LocalPaired.current && (page == Page.Today || page == Page.Plan)) {
        TokyoRoute(model, journey)
        return
    }
    val narrow = !currentWindowAdaptiveInfoV2().windowSizeClass.isWidthAtLeastBreakpoint(360)
    val heading = when (page) {
        Page.Flight -> if (narrow) "Flight" else "Flight details"
        Page.Add -> if (model.editing != null) "Edit booking" else if (narrow) "Booking" else if (model.incoming.isBlank()) "Add booking" else "Review booking"
        Page.Booking -> booking?.kind
        else -> null
    }
    Column(Modifier.fillMaxSize()) {
        if (heading != null) {
            TopAppBar(
                title = { Text(heading, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                windowInsets = WindowInsets(0),
                navigationIcon = {
                    if (!placeholder) IconButton(onClick = model::back) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Navigate up")
                    }
                },
                actions = {
                    if (page != Page.Add) IconButton(onClick = {
                        model.shareOnly(if (page == Page.Flight) outbound else booking)
                    }) {
                        Icon(Icons.Rounded.Share, if (page == Page.Flight) "Share flight" else "Share booking")
                    }
                    if (page == Page.Add) StyleButton()
                    else BookingTools(if (page == Page.Flight) outbound else booking, model, message)
                }
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (page) {
                Page.Trips -> MyTrips(model)
                Page.Add -> key(model.tripId,model.incoming,model.editing) { AddBooking(model, message) }
                Page.Share -> ShareTrip(model, message)
                Page.Booking -> key(booking) { Booking(model, booking) }
                else -> if (model.demo) Cover(model.style, journey) else PersonalAgenda(journey, model)
            }
        }
    }
}

@Composable
fun Cover(id: Int, journey: Journey) {
    when (id / 4) {
        0 -> OrganicScreen(id, journey)
        1 -> TypeScreen(id - 4, journey)
        else -> RetroScreen(id - 8, journey)
    }
}
