@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

internal val night = Color(0xff10100f)
internal val chalk = Color(0xfffff2da)
internal val persimmon = Color(0xffff7241)
internal val amber = Color(0xffffc74c)
internal val lagoon = Color(0xff5dc7b6)
internal val paper = Color(0xffffeecf)
internal val blueInk = Color(0xff0a2b45)
internal val orbit = Color(0xff8fe4d2)
internal val retroBands = listOf(Color(0xffe34e39), persimmon, amber, lagoon)
internal const val GLOW = 0
internal const val LINES = 1
internal const val POST = 2
internal const val SPACE = 3

fun RetroName(i: Int) = when (i) {
    GLOW -> "Afterglow"
    LINES -> "Interchange"
    POST -> "Airpost"
    else -> "Orbital"
}

@Composable
fun RetroTheme(i: Int, content: @Composable () -> Unit) {
    val ink = when (i) {
        GLOW -> night
        LINES -> Color(0xff131415)
        POST -> Color(0xff101920)
        else -> Color(0xff070e13)
    }
    val accent = when (i) {
        GLOW -> persimmon
        LINES -> amber
        POST -> paper
        else -> orbit
    }
    val alt = if (i == GLOW || i == LINES) lagoon else persimmon
    val scheme = darkColorScheme(
        primary = accent, onPrimary = ink,
        secondary = alt, onSecondary = ink,
        tertiary = amber, onTertiary = night,
        background = ink, onBackground = chalk,
        surface = ink, onSurface = chalk,
        surfaceVariant = ink.tone(chalk, .12f), onSurfaceVariant = ink.tone(chalk, .75f),
        surfaceContainerLowest = ink, surfaceContainerLow = ink.tone(chalk, .035f),
        surfaceContainer = ink.tone(chalk, .055f), surfaceContainerHigh = ink.tone(chalk, .09f),
        surfaceContainerHighest = ink.tone(chalk, .13f),
        primaryContainer = ink.tone(accent, .3f), onPrimaryContainer = chalk,
        secondaryContainer = accent, onSecondaryContainer = ink,
        tertiaryContainer = ink.tone(amber, .29f), onTertiaryContainer = chalk,
        outline = ink.tone(chalk, .55f), outlineVariant = ink.tone(chalk, .22f),
        inversePrimary = Color(0xff844122), inverseOnSurface = ink, inverseSurface = chalk
    )
    val body = Faces.human
    val headline = when (i) {
        GLOW -> Faces.human
        SPACE -> Faces.sans
        else -> Faces.condensed
    }
    val label = if (i == SPACE || i == POST) Faces.mono else body
    val base = Typography()
    val type = base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = headline, fontWeight = FontWeight.Bold),
        displayMedium = base.displayMedium.copy(fontFamily = headline, fontWeight = FontWeight.Bold),
        displaySmall = base.displaySmall.copy(fontFamily = headline, fontWeight = FontWeight.Bold),
        headlineLarge = base.headlineLarge.copy(fontFamily = headline, fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontFamily = headline, fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontFamily = headline, fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontFamily = body, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = body, fontWeight = FontWeight.Bold),
        titleSmall = base.titleSmall.copy(fontFamily = body, fontWeight = FontWeight.Bold),
        bodyLarge = base.bodyLarge.copy(fontFamily = body),
        bodyMedium = base.bodyMedium.copy(fontFamily = body),
        bodySmall = base.bodySmall.copy(fontFamily = body),
        labelLarge = base.labelLarge.copy(fontFamily = body, fontWeight = FontWeight.Bold),
        labelMedium = base.labelMedium.copy(fontFamily = label, fontWeight = FontWeight.Bold),
        labelSmall = base.labelSmall.copy(fontFamily = label, fontWeight = FontWeight.Bold)
    )
    val radius = if (i == GLOW) 16.dp else 6.dp
    MaterialTheme(
        colorScheme = scheme,
        typography = type,
        shapes = Shapes(
            small = RoundedCornerShape(radius / 2),
            medium = RoundedCornerShape(radius),
            large = RoundedCornerShape(radius),
            extraLarge = RoundedCornerShape(radius * 1.5f)
        ),
        motionScheme = MotionScheme.expressive(),
        content = content
    )
}

private fun Color.tone(other: Color, amount: Float) = androidx.compose.ui.graphics.lerp(this, other, amount)

@Composable
fun RetroScreen(i: Int, j: Journey) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.surface), contentAlignment = Alignment.TopCenter) {
        // Decide before applying scrolling. Wide, short landscape panes need the same priority as small phones.
        val compact = maxHeight < 590.dp || maxHeight < maxWidth.coerceAtMost(640.dp) * 1.25f ||
            maxWidth.value / LocalDensity.current.fontScale < 280
        val short = maxHeight < 440.dp
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
            key(j.page, i) {
                Column(
                    Modifier.widthIn(max = 640.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                ) {
                    if (j.page == Page.Plan && LocalEmbeddedPlan.current) Spacer(Modifier.height(12.dp))
                    else if (short && i == LINES && j.page == Page.Today) {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BoxWithConstraints(Modifier.weight(1f)) {
                                PosterTitle("TOKYO", posterSize(.34f, 42), Faces.condensed)
                            }
                            Stamp("18–26 MAY", ink = amber)
                            StyleButton()
                        }
                    } else if (j.page == Page.Today || j.page == Page.Plan) RetroHeader(i)
                    when (j.page) {
                        Page.Today -> when (i) {
                            GLOW -> Afterglow(j, compact)
                            LINES -> Interchange(j, short)
                            POST -> Airpost(j, compact)
                            SPACE -> Orbital(j, compact)
                        }
                        Page.Plan -> RetroPlan(i, j, short)
                        Page.Flight -> if (i == LINES && (short || LocalPaired.current)) {
                            BoardingBoard(j, short)
                        } else {
                            when (i) {
                                GLOW -> GlowFlight(j, compact)
                                POST -> PostFlight(j, compact)
                                LINES -> LineFlight(j)
                                SPACE -> SpaceFlight(j, compact)
                            }
                            FlightActions(i, j)
                        }
                        else -> Unit
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

/** Size headlines to the pane. Body text always follows the system font scale. */
@Composable
internal fun BoxWithConstraintsScope.posterSize(fraction: Float, max: Int): Float =
    (maxWidth.value * fraction / LocalDensity.current.fontScale).coerceIn(18f, max.toFloat())

@Composable
internal fun PosterTitle(
    value: String, size: Float, family: FontFamily, modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current, spacing: Float = -.035f
) {
    Text(
        value, modifier.semantics { heading() }, color,
        style = TextStyle(
            fontFamily = family, fontWeight = FontWeight.Bold,
            fontSize = size.sp, letterSpacing = (size * spacing).sp, lineHeight = (size * 1.08f).sp
        )
    )
}

@Composable
internal fun Stamp(
    value: String, modifier: Modifier = Modifier, ink: Color = LocalContentColor.current,
    small: Boolean = false
) {
    Text(
        value, modifier, ink,
        style = TextStyle(
            fontFamily = Faces.mono, fontWeight = FontWeight.Bold, letterSpacing = .5.sp,
            fontSize = if (small) 11.sp else 12.sp, lineHeight = if (small) 16.sp else 17.sp
        )
    )
}

@Composable
private fun RetroHeader(i: Int) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (i != LINES) {
            RetroLogo(i)
            Spacer(Modifier.width(8.dp))
        }
        Text(
            if (i == POST) "VIAGGIO" else "Viaggio",
            fontFamily = if (i == SPACE) Faces.sans else Faces.human, fontWeight = FontWeight.Bold,
            fontSize = if (i == POST) 17.sp else 20.sp,
            letterSpacing = if (i == POST) 1.5.sp else (-.5).sp
        )
        Spacer(Modifier.weight(1f))
        StyleButton()
    }
}

@Composable
private fun RetroLogo(i: Int) {
    Canvas(Modifier.size(width = 34.dp, height = 28.dp)) {
        val w = size.width
        val h = size.height
        if (i == SPACE) {
            drawCircle(orbit, h * .38f, style = Stroke(h * .085f))
            drawCircle(orbit, h * .11f)
            drawLine(orbit, Offset(w * .04f, h * .9f), Offset(w * .96f, h * .1f), h * .08f)
            drawCircle(persimmon, h * .11f, Offset(w * .82f, h * .22f))
        } else {
            retroBands.forEachIndexed { n, color ->
                val x = n * w * .17f
                drawLine(
                    color, Offset(x + .06f * w, h * .84f),
                    Offset(x + .41f * w, h * .16f), w * .125f
                )
            }
        }
    }
}

@Composable
internal fun Modifier.retroPress(action: () -> Unit, label: String? = null): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val pressure by animateFloatAsState(
        if (pressed) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "Press plate"
    )
    return graphicsLayer {
        scaleX = 1f - .024f * pressure
        scaleY = 1f - .045f * pressure
    }.clickable(
        interactionSource = source, indication = LocalIndication.current, role = Role.Button,
        onClickLabel = label, onClick = action
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RetroSheet(
    title: String, onClose: () -> Unit,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit
) {
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    val dismiss: () -> Unit = {
        scope.launch {
            sheet.hide()
            if (!sheet.isVisible) onClose()
        }
    }
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheet, containerColor = MaterialTheme.colorScheme.surface) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            IconButton(onClick = dismiss) { Icon(Icons.Rounded.Close, "Close") }
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            content(dismiss)
        }
    }
}

@Composable
internal fun ItineraryButton(j: Journey, modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(8.dp)).retroPress(j::plan)
            .heightIn(min = 48.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Itinerary", fontFamily = Faces.human, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        Spacer(Modifier.width(6.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(19.dp))
    }
}

@Composable
internal fun ActionBar(
    title: String, fill: Color, ink: Color, action: () -> Unit, modifier: Modifier = Modifier,
    radius: Int = 6, icon: ImageVector = Icons.AutoMirrored.Rounded.ArrowForward
) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(radius.dp)).retroPress(action)
            .background(fill, RoundedCornerShape(radius.dp))
            .heightIn(min = 56.dp).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            title, Modifier.weight(1f), ink, fontFamily = Faces.human, fontWeight = FontWeight.Bold,
            fontSize = 18.sp, lineHeight = 24.sp
        )
        Icon(icon, null, Modifier.size(24.dp), tint = ink)
    }
}

@Composable
internal fun OnTime(modifier: Modifier = Modifier, ink: Color = lagoon) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(ink, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text("On time", color = ink, fontFamily = Faces.human, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
internal fun GateNotice(j: Journey, paperMode: Boolean = false) {
    if (LocalCompanion.current) {
        if (j.changed) GateBanner(j.gate, paperMode, announce = false)
        return
    }
    // Keep the previous destination on the outgoing notice during a demo reset.
    var lastGate by remember { mutableStateOf(j.gate) }
    if (j.changed) SideEffect { lastGate = j.gate }
    val effects = MaterialTheme.motionScheme
    val spatial = MotionScheme.standard()
    AnimatedVisibility(
        visible = j.changed,
        enter = expandVertically(spatial.defaultSpatialSpec(), expandFrom = Alignment.Top) +
            fadeIn(effects.defaultEffectsSpec()),
        exit = shrinkVertically(spatial.fastSpatialSpec(), shrinkTowards = Alignment.Top) +
            fadeOut(effects.fastEffectsSpec())
    ) {
        GateBanner(if (j.changed) j.gate else lastGate, paperMode, announce = j.changed)
    }
}

@Composable
private fun GateBanner(gate: String, paperMode: Boolean, announce: Boolean) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {
            if (announce) liveRegion = LiveRegionMode.Polite
        }.background(if (paperMode) blueInk else amber)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val ink = if (paperMode) paper else night
        Icon(Icons.Rounded.Info, null, Modifier.size(20.dp), tint = ink)
        Spacer(Modifier.width(8.dp))
        Text("Gate changed from B12 to $gate", color = ink,
            fontFamily = Faces.human, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}

/** A gate update stamps fresh ink over one value. Never scrolls or animates digits. */
@Composable
internal fun GateValue(
    j: Journey, size: Float, family: FontFamily, ink: Color = LocalContentColor.current,
    lineHeight: Float = 1.12f
) {
    val highlight = if (ink == blueInk) Color(0xffac2d0b) else amber
    val target = if (j.changed) highlight else ink
    val color by if (LocalCompanion.current) rememberUpdatedState(target) else
        animateColorAsState(target, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "Updated gate ink")
    Text(
        j.gate,
        style = TextStyle(
            fontSize = size.sp, lineHeight = (size * lineHeight).sp,
            fontFamily = family, fontWeight = FontWeight.Bold, letterSpacing = (-size * .02f).sp
        ),
        color = { color }
    )
}

@Composable
internal fun FlightActions(i: Int, j: Journey) {
    val scheme = MaterialTheme.colorScheme
    val active = j.tracking
    val target = if (active) 1f else 0f
    val extent by if (LocalCompanion.current) rememberUpdatedState(target) else
        animateFloatAsState(target, MaterialTheme.motionScheme.fastEffectsSpec(), label = "Tracking bands")
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
        val radius = if (i == GLOW) 28 else 6
        ActionBar(
            if (active) "Stop tracking" else "Track flight",
            if (i == LINES && j.changed) scheme.surfaceContainerHighest else scheme.primary,
            if (i == LINES && j.changed) scheme.onSurface else scheme.onPrimary, j::toggleTracking, radius = radius,
            icon = if (active) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications
        )
        Row(
            Modifier.fillMaxWidth().drawBehind {
                if (i != LINES) retroBands.forEachIndexed { index, color ->
                    val x = size.width * index / 4
                    drawRect(color, Offset(x, 0f), Size(size.width * extent / 4, 3.dp.toPx()))
                }
            }.padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center
        ) {
            if (active) {
                Icon(Icons.Rounded.Check, null, Modifier.size(18.dp), tint = lagoon)
                Spacer(Modifier.width(6.dp))
            }
            Text(if (active) "Tracking NH 208" else "Tracking off",
                color = if (active) lagoon else scheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        if (!j.changed) {
            OutlinedButton(
                onClick = j::changeGate,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(radius.dp)
            ) { Text("Simulate gate change") }
        }
    }
}
