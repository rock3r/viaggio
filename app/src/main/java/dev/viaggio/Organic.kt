@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package dev.viaggio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.*

private enum class Garden(
    val title: String, val paper: Color, val ink: Color, val button: Color, val onButton: Color,
    val quiet: Color, val tint: Color, val pop: Color, val art: Int
) {
    Tide("Tidepool", Color(0xFFF0F5F5), Color(0xFF061C55), Color(0xFF0940CD), Color.White,
        Color(0xFFDFE8ED), Color(0xFF96E4DE), Color(0xFFFFC557), R.drawable.o_tidepool),
    Petal("Hanami", Color(0xFFFFF2EB), Color(0xFF4B0A32), Color(0xFF770A3D), Color(0xFFFFF8E9),
        Color(0xFFF9E0D9), Color(0xFFFFAEC1), Color(0xFFFFBE2E), R.drawable.o_hanami),
    Night("Firefly", Color(0xFF0F1124), Color(0xFFF2F4FF), Color(0xFFDDFF73), Color(0xFF0F1124),
        Color(0xFF20253F), Color(0xFF364076), Color(0xFF82FDE7), R.drawable.o_firefly),
    Crane("Grove", Color(0xFFF2F1DF), Color(0xFF003B30), Color(0xFF005343), Color(0xFFFFFFFF),
        Color(0xFFE0E7D1), Color(0xFFB4D665), Color(0xFFFFAC7F), R.drawable.o_grove);

    val display get() = when (this) {
        Tide -> Faces.sans
        Petal, Crane -> Faces.slab
        Night -> Faces.human
    }
    val onPop get() = if (this == Night) onButton else ink
    val card get() = if (this == Night) quiet else Color.White
}

fun OrganicName(i: Int) = Garden.entries[i].title

@Composable
fun OrganicTheme(i: Int, content: @Composable () -> Unit) {
    val g = Garden.entries[i]
    val night = g == Garden.Night
    val scheme = (if (night) darkColorScheme() else lightColorScheme()).copy(
        primary = g.button, onPrimary = g.onButton,
        primaryContainer = g.tint, onPrimaryContainer = g.ink,
        secondary = g.button, onSecondary = g.onButton,
        secondaryContainer = g.tint, onSecondaryContainer = g.ink,
        tertiary = g.button, onTertiary = g.onButton,
        tertiaryContainer = g.pop, onTertiaryContainer = g.onPop,
        background = g.paper, onBackground = g.ink, surface = g.paper, onSurface = g.ink,
        surfaceVariant = g.quiet, onSurfaceVariant = g.ink.copy(alpha = .8f),
        surfaceContainerLowest = g.paper, surfaceContainerLow = g.card,
        surfaceContainer = g.quiet, surfaceContainerHigh = g.quiet, surfaceContainerHighest = g.quiet,
        surfaceTint = g.button, outline = g.ink.copy(alpha = .56f), outlineVariant = g.ink.copy(alpha = .22f),
        inverseSurface = g.ink, inverseOnSurface = g.paper, inversePrimary = g.tint
    )
    val base = Typography()
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        typography = Typography(
            headlineLarge = base.headlineLarge.copy(fontFamily = g.display, fontWeight = FontWeight.Bold),
            headlineMedium = base.headlineMedium.copy(fontFamily = g.display, fontWeight = FontWeight.Bold),
            headlineSmall = base.headlineSmall.copy(fontFamily = g.display, fontWeight = FontWeight.Bold),
            titleLarge = base.titleLarge.copy(fontFamily = g.display, fontWeight = FontWeight.Bold),
            titleMedium = base.titleMedium.copy(fontFamily = Faces.sans, fontWeight = FontWeight.Bold),
            bodyLarge = base.bodyLarge.copy(fontFamily = Faces.sans),
            bodyMedium = base.bodyMedium.copy(fontFamily = Faces.sans),
            labelLarge = base.labelLarge.copy(fontFamily = Faces.sans, fontWeight = FontWeight.Bold),
            labelMedium = base.labelMedium.copy(fontFamily = Faces.sans, fontWeight = FontWeight.Bold)
        ),
        shapes = Shapes(
            small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(36.dp)
        ),
        content = content
    )
}

private val LocalMeasure = staticCompositionLocalOf { 412f }
private val small: Boolean @Composable get() = LocalMeasure.current < 332f

@Composable
fun OrganicScreen(i: Int, j: Journey) {
    val garden = Garden.entries[i]
    BoxWithConstraints(
        Modifier.fillMaxSize().background(garden.paper),
        contentAlignment = Alignment.TopCenter
    ) {
        val width = maxWidth.coerceAtMost(560.dp)
        CompositionLocalProvider(
            LocalContentColor provides garden.ink,
            LocalMeasure provides width.value / LocalDensity.current.fontScale
        ) {
            key(i, j.page) {
                Column(
                    Modifier.width(width).verticalScroll(rememberScrollState()).padding(bottom = 22.dp)
                ) {
                    if (j.page == Page.Today || (j.page == Page.Plan && !LocalEmbeddedPlan.current)) {
                        garden.Masthead()
                    }
                    when (j.page) {
                        Page.Today -> when (garden) {
                            Garden.Tide -> Tidepool(j)
                            Garden.Petal -> Hanami(j)
                            Garden.Night -> Firefly(j)
                            Garden.Crane -> Grove(j)
                        }
                        Page.Plan -> garden.Plan(j)
                        Page.Flight -> garden.Flight(j)
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun Label(
    value: String, size: Number, modifier: Modifier = Modifier,
    color: Color = LocalContentColor.current, font: FontFamily = Faces.sans,
    bold: Boolean = true, align: TextAlign? = null, tracking: Float = 0f
) {
    val s = size.toFloat()
    Text(
        value, modifier, color = color, fontSize = s.sp, fontFamily = font,
        letterSpacing = tracking.sp, lineHeight = (s * if (s >= 30) 1.12f else 1.32f).sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, textAlign = align
    )
}

@Composable
private fun Garden.Masthead() {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp).heightIn(min = if (small) 48.dp else 60.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // A four-petal compass. The tipped petal points northeast.
        Canvas(Modifier.size(29.dp)) {
            val r = size.width
            repeat(4) { n ->
                rotate(n * 90f) {
                    drawCircle(if (n == 0) pop else button, r * .225f, Offset(r * .721f, r * .279f))
                }
            }
            drawCircle(paper, r * .157f)
        }
        Spacer(Modifier.width(6.dp))
        Label("Viaggio", 22, font = Faces.human, tracking = -.7f)
        Spacer(Modifier.weight(1f))
        if (!small) Label("Tue, 18 May", 13)
        Spacer(Modifier.width(6.dp))
        StyleButton()
    }
}

// Two liquid lobes around one hit target. The bridge fills when pressed, with no change to layout.
private fun DrawScope.droplet(pressure: Float): Path {
    val r = minOf(size.height / 2f, size.width / 5f, 29.dp.toPx())
    val d = size.width - 2 * r
    val p = pressure.coerceIn(0f, 1f)
    val notch = r * (.65f - .64f * p)
    val h = size.height
    val w = size.width
    return Path().apply {
        moveTo(r, 0f)
        lineTo(d - r, 0f)
        cubicTo(d - .34f*r, 0f, d - .32f*r, notch, d, notch)
        cubicTo(d + .32f*r, notch, d + .34f*r, 0f, d + r, 0f)
        cubicTo(d + 1.552f*r, 0f, w, .448f*r, w, r)
        lineTo(w, h - r)
        cubicTo(w, h - .448f*r, d + 1.552f*r, h, d + r, h)
        cubicTo(d + .34f*r, h, d + .32f*r, h - notch, d, h - notch)
        cubicTo(d - .32f*r, h - notch, d - .34f*r, h, d - r, h)
        lineTo(r, h)
        cubicTo(.448f*r, h, 0f, h - .448f*r, 0f, h - r)
        lineTo(0f, r)
        cubicTo(0f, .448f*r, .448f*r, 0f, r, 0f)
        close()
    }
}

@Composable
private fun Garden.Melt(
    label: String, action: () -> Unit, modifier: Modifier = Modifier, fill: Color = button,
    text: Color = onButton, icon: ImageVector = Icons.AutoMirrored.Rounded.ArrowForward,
    selected: Boolean? = null
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val squish = animateFloatAsState(
        if (pressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), label = "Join action and arrow"
    )
    val confirmation = animateFloatAsState(
        if (selected == true) 1f else 0f, animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "Mark tracking toggle"
    )
    Row(
        modifier.fillMaxWidth().heightIn(min = 58.dp)
            .drawWithContent {
                val contour = droplet(squish.value)
                // Change the foreground and background together to preserve contrast.
                drawPath(contour, fill)
                clipPath(contour) {
                    val t = squish.value.coerceIn(0f, 1f)
                    drawCircle(text.copy(alpha = .09f * t), 28.dp.toPx(),
                        Offset(size.width - (29 + 20 * t).dp.toPx(), center.y))
                    this@drawWithContent.drawContent()
                    if (focused) drawPath(contour, text, style = Stroke(width = 5.dp.toPx()))
                }
            }
            .pointerHoverIcon(PointerIcon.Hand)
            .semantics { if (selected != null) stateDescription = if (selected) "Tracking on" else "Tracking off" }
            .clickable(interactionSource = source, indication = ripple(color = text), role = Role.Button, onClick = action),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Label(label, 17, Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 13.dp),
            text, align = TextAlign.Center)
        Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(25.dp).graphicsLayer {
                translationX = -12.dp.toPx() * squish.value
                val joined = confirmation.value.coerceIn(0f, 1f)
                scaleX = 1f + .15f * sin(joined * PI.toFloat())
                scaleY = scaleX
                rotationZ = squish.value * -22f
            }, tint = text)
        }
    }
}

@Composable
private fun Garden.GateNotice(j: Journey) {
    val companion = LocalCompanion.current
    val notice: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().background(pop, RoundedCornerShape(16.dp))
                .semantics(mergeDescendants = true) {
                    if (!companion) liveRegion = LiveRegionMode.Polite
                }.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Campaign, null, tint = onPop)
            Spacer(Modifier.width(8.dp))
            Label("Gate changed from B12 to ${j.gate}", 15, color = onPop)
        }
    }
    if (companion) {
        if (j.changed) notice()
    } else {
        AnimatedVisibility(
            visible = j.changed,
            enter = expandVertically(
                animationSpec = MotionScheme.standard().fastSpatialSpec(), expandFrom = Alignment.Top
            ) + fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
            exit = ExitTransition.None
        ) { notice() }
    }
}

@Composable
private fun Garden.Art(modifier: Modifier) {
    Image(painterResource(art), null, modifier, contentScale = ContentScale.FillBounds)
}

@Composable
private fun Garden.Route(inkColor: Color, detailed: Boolean = false) {
    val labelSize = (LocalMeasure.current * .109f).coerceIn(23f, 48f)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Label("MXP", labelSize, color = inkColor, font = display, tracking = -1.3f)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Flight, null, Modifier.size(24.dp).graphicsLayer { rotationZ = 90f }, tint = inkColor)
            Canvas(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(18.dp)) {
                val interval = 7.dp.toPx()
                var x = 0f
                while (x < size.width) {
                    if (abs(x - center.x) > 15.dp.toPx()) {
                        drawCircle(inkColor.copy(alpha = .62f), 1.5.dp.toPx(), Offset(x, center.y))
                    }
                    x += interval
                }
            }
        }
        Label("HND", labelSize, color = inkColor, font = display, tracking = -1.3f)
    }
    if (detailed) {
        Row(Modifier.fillMaxWidth()) {
            Label("Milan Malpensa", 14, Modifier.weight(1f), inkColor, bold = false)
            Label("Tokyo Haneda", 14, Modifier.weight(1f), inkColor, bold = false, align = TextAlign.End)
        }
    }
}

@Composable
private fun Garden.FlightStatus(j: Journey, foreground: Color, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.FlightTakeoff, null, Modifier.size(21.dp), tint = foreground)
        Spacer(Modifier.width(8.dp))
        Label("NH 208", 15, color = foreground)
        Spacer(Modifier.weight(1f))
        Row(Modifier.background(tint, CircleShape).padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (j.tracking) {
                Icon(Icons.Rounded.NotificationsActive, "Tracking",
                    Modifier.padding(end = 4.dp).size(16.dp), tint = ink)
            }
            Label("On time", 13, color = ink)
        }
    }
}

@Composable
private fun Garden.PlanLink(j: Journey) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(quiet)
            .clickable(role = Role.Button, onClick = j::plan)
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(46.dp).background(tint, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.CalendarMonth, null, tint = ink)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Label("Trip itinerary", 17)
            Label("${j.stops.size} bookings  ·  9 days", 13, bold = false)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
    }
}

@Composable
private fun Tidepool(j: Journey) = with(Garden.Tide) {
    var times by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    Column(Modifier.padding(horizontal = 16.dp)) {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(40.dp, 40.dp, 8.dp, 8.dp))
                .background(Color(0xFFD0F1F1))
        ) {
            if (small) {
                Image(painterResource(art), null,
                    Modifier.align(Alignment.CenterEnd).fillMaxWidth(.53f).height(125.dp)
                        .clip(RoundedCornerShape(topStart = 60.dp, bottomStart = 60.dp)),
                    contentScale = ContentScale.Crop, alignment = Alignment.CenterEnd)
            } else {
                PassingTrain(Modifier.fillMaxWidth().aspectRatio(380f / 256), times)
            }
            Column(Modifier.fillMaxWidth(.47f).padding(start = 18.dp, top = 18.dp)) {
                Label("Tokyo", LocalMeasure.current * .126f, color = ink, font = display,
                    tracking = -2f, modifier = Modifier.semantics { heading() })
                Label("18–26 May", min(16f, LocalMeasure.current * .049f),
                    Modifier.padding(start = 3.dp))
            }
        }
        Spacer(Modifier.height(4.dp))
        Column(
            Modifier.fillMaxWidth().background(button, RoundedCornerShape(8.dp, 8.dp, 36.dp, 36.dp))
                .padding(horizontal = 20.dp, vertical = if (small) 12.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (small) 7.dp else 10.dp)
        ) {
            FlightStatus(j, onButton)
            RouteSwitch(times) {
                times = !times
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }
            GateNotice(j)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val valueSize = if (small) 19 else 23
                listOf("Boarding" to "10:25", "Gate" to j.gate, "Seat" to "14A").forEach { (name, value) ->
                    Column {
                        Label(name, 13, color = onButton, bold = false)
                        Label(value, valueSize, color = if (name == "Gate") pop else onButton)
                    }
                }
            }
            Spacer(Modifier.height(1.dp))
            Melt("Flight details", j::flight, fill = Color.White, text = button)
        }
        Spacer(Modifier.height(12.dp))
        PlanLink(j)
    }
}

// Switch the same strip between place codes and local times. Leave the boarding time in view.
@Composable
private fun Garden.RouteSwitch(times: Boolean, change: () -> Unit) {
    // Reserve the same two lines in either mode, even at the compact breakpoint.
    val size = min(43f, LocalMeasure.current * .098f)
    val flip = animateFloatAsState(if (times) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), label = "Move between cities and dates")
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(RoundedCornerShape(16.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(
                role = Role.Button,
                onClickLabel = if (times) "Show airports" else "Show local departure and arrival times",
                onClick = change
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (arrival in listOf(false, true)) {
            if (arrival) {
                Column(Modifier.width(68.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.SwapHoriz, null, Modifier.graphicsLayer {
                        rotationZ = 180f * flip.value
                    }, tint = tint)
                    Label(if (times) "Airports" else "Times", if (small) 11 else 13, color = tint)
                }
            }
            Crossfade(times,
                Modifier.weight(1f), MaterialTheme.motionScheme.fastEffectsSpec(), label = "Airport local clock"
            ) { show ->
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = if (arrival) Alignment.End else Alignment.Start
                ) {
                    val place = if (arrival) "HND" else "MXP"
                    val time = if (arrival) "07:30" else "11:10"
                    Label(if (show) time else place, size, color = onButton, tracking = -1.3f)
                    Label(
                        if (show) if (arrival) "19 May" else "18 May"
                        else if (arrival) "Tokyo" else "Milan",
                        14, color = onButton, bold = false
                    )
                }
            }
        }
    }
}

@Composable
private fun Hanami(j: Journey) = with(Garden.Petal) {
    var showGate by rememberSaveable { mutableStateOf(false) }
    var countdown by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val changeClock = {
        countdown = !countdown
        haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
    }
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1.05f).padding(start = 5.dp)) {
                Label("Tokyo", LocalMeasure.current * .147f, font = display, tracking = -2.2f,
                    modifier = Modifier.semantics { heading() })
                Label("18–26 May 2027", if (small) 13 else 16, Modifier.padding(start = 3.dp, top = 4.dp))
            }
            LuckyCat(
                Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(34.dp))
                    .pointerHoverIcon(PointerIcon.Hand)
                    .semantics { contentDescription = "Lucky cat" }
                    .clickable(role = Role.Button, onClickLabel = "Switch boarding clock", onClick = changeClock),
                cue = if (countdown) 1 else 0
            )
        }
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier.fillMaxWidth().background(button, RoundedCornerShape(32.dp, 32.dp, 8.dp, 8.dp))
                .padding(horizontal = 20.dp, vertical = if (small) 12.dp else 16.dp)
        ) {
            FlightStatus(j, onButton)
            Spacer(Modifier.height(6.dp))
            Route(onButton)
            if (!small) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Label("Milan · T1", 15, color = onButton, bold = false)
                    Label("Tokyo Haneda", 15, color = onButton, bold = false)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val valueSize = (LocalMeasure.current * .106f).coerceAtMost(48f)
            val pad = if (small) 12.dp else 17.dp
            Column(
                Modifier.weight(1.22f).clip(RoundedCornerShape(8.dp, 8.dp, 8.dp, 48.dp)).background(tint)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (countdown) "Show boarding time" else "Show minutes until boarding",
                        onClick = changeClock
                    ).padding(vertical = pad),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(if (countdown) "Boards in" else "Boarding", 15)
                    Icon(Icons.Rounded.SwapHoriz, null, Modifier.padding(start = 5.dp).size(18.dp))
                }
                Crossfade(countdown, animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "Boarding in minutes") { relative ->
                    Label(if (relative) "42 min" else "10:25", valueSize,
                        Modifier.fillMaxWidth(), font = Faces.human, tracking = -1.2f, align = TextAlign.Center)
                }
            }
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(8.dp, 8.dp, 48.dp, 8.dp)).background(pop)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable(role = Role.Button, onClickLabel = "Enlarge gate") {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        showGate = true
                    }.padding(vertical = pad),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(if (j.changed) "New gate" else "Gate", if (small && j.changed) 13 else 15)
                    Icon(Icons.Rounded.OpenInFull, null, Modifier.padding(start = 5.dp).size(16.dp))
                }
                Label(j.gate, valueSize, font = Faces.human, tracking = -1.2f)
            }
        }
        Spacer(Modifier.height(13.dp))
        GateNotice(j)
        if (j.changed) Spacer(Modifier.height(8.dp))
        Melt("Flight details", j::flight)
        Spacer(Modifier.height(16.dp))
        PlanLink(j)
    }
    if (showGate) GateSign(j) { showGate = false }
}

// A display to hold up across the lounge. The passenger's seat never appears on it.
@Composable
private fun Garden.GateSign(j: Journey, close: () -> Unit) {
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    ModalBottomSheet(onDismissRequest = close, sheetState = sheet, containerColor = pop, contentColor = ink) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                Modifier.fillMaxWidth().background(paper, RoundedCornerShape(28.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LuckyCat(Modifier.size(if (small) 68.dp else 86.dp), cue = 1, greet = true)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Label("NH 208  ·  Tokyo", if (small) 18 else 24, font = Faces.human)
                    Label("Boards at 10:25", 16, bold = false)
                }
            }
            Spacer(Modifier.height(22.dp))
            Label("MXP Terminal 1", 18)
            Label(if (j.changed) "Meet at the new gate" else "Meet at gate", if (small) 22 else 30,
                font = display, align = TextAlign.Center)
            Label(j.gate, min(164f, LocalMeasure.current * .39f),
                Modifier.semantics { heading() }, font = Faces.human, tracking = -4f)
            Spacer(Modifier.height(20.dp))
            Melt("Close", {
                scope.launch {
                    sheet.hide()
                    if (!sheet.isVisible) close()
                }
            }, icon = Icons.Rounded.Close)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun Garden.NightDial(walk: Int) {
    var localTime by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val reserve = animateFloatAsState(
        targetValue = walk * 6f,
        animationSpec = MotionScheme.standard().fastSpatialSpec(), label = "Minutes set aside for walking"
    )
    // At 09:43, 18 out of the last 60 minutes to boarding have elapsed.
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(380f / 252)
        .clickable(
            role = Role.Button,
            onClickLabel = if (localTime) "Show time left" else "Show boarding time"
        ) {
            localTime = !localTime
            haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
        }) {
        Art(Modifier.matchParentSize())
        Canvas(Modifier.matchParentSize()) {
            val unit = size.width / 380f
            val radius = 119.5f * unit
            val bounds = center - Offset(radius, radius)
            val dialSize = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
            val track = Stroke(width = 5f * unit, cap = StrokeCap.Round)
            drawArc(button, -90f, 108f, false, bounds, dialSize, style = track)
            val arc = reserve.value.coerceIn(0f, 210f)
            drawArc(pop, -90f, -arc, false, bounds, dialSize, style = track)
            val point = Math.toRadians(-90.0 - arc)
            val leave = center + Offset(cos(point).toFloat() * radius, sin(point).toFloat() * radius)
            drawCircle(paper, unit * 10, leave)
            rotate(-arc, leave) {
                drawPath(Path().apply {
                    val x = leave.x
                    val y = leave.y
                    val a = 12f * unit
                    moveTo(x, y - a)
                    quadraticTo(x, y, x + a, y)
                    quadraticTo(x, y, x, y + a)
                    quadraticTo(x, y, x - a, y)
                    quadraticTo(x, y, x, y - a)
                    close()
                }, pop)
            }
            val theta = Math.toRadians(18.0)
            drawCircle(button, 9f * unit, center + Offset(
                cos(theta).toFloat() * radius, sin(theta).toFloat() * radius))
        }
        // Keep both faces inside the empty sky, independent of the pane's outer gutters.
        val unit = maxWidth.value / (380f * LocalDensity.current.fontScale)
        // The wider clock starts below the crescent. Centre each face independently
        // so neither moves when its shorter counterpart leaves the crossfade.
        val clockInset = maxWidth * .025f
        Crossfade(localTime, Modifier.fillMaxWidth().fillMaxHeight(.72f),
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "Boarding clock") { clock ->
            Column(
                Modifier.fillMaxSize().offset(y = if (clock) clockInset else 0.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Label(if (clock) "10:25" else "42", (if (clock) 38f else 55f) * unit,
                    color = button, font = display, tracking = -1.6f)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(if (clock) "Milan time" else if (small) "min left" else "min to board",
                        max(11f, 14f * unit))
                    Icon(Icons.Rounded.SwapHoriz, null, Modifier.padding(start = 3.dp).size(15.dp), tint = pop)
                }
            }
        }
    }
}

@Composable
private fun Firefly(j: Journey) = with(Garden.Night) {
    var walk by rememberSaveable { mutableIntStateOf(10) }
    val haptic = LocalHapticFeedback.current
    val gap = if (small) 6.dp else 12.dp
    Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(gap)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Label("Tokyo", if (small) 35 else 46,
                Modifier.weight(1f).semantics { heading() }, font = display, tracking = -1.4f)
            Label("18–26 May", 14, color = pop)
        }
        NightDial(walk)
        Column(
            Modifier.background(quiet, RoundedCornerShape(32.dp))
                .padding(horizontal = 18.dp, vertical = if (small) 10.dp else 18.dp),
            verticalArrangement = Arrangement.spacedBy(if (small) 6.dp else 11.dp)
        ) {
            FlightStatus(j, ink)
            GateNotice(j)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Label("MXP → HND", if (small) 18 else 24, font = display)
                    Label("T1  ·  Boards 10:25", if (small) 14 else 15, bold = false)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Label("Gate", 13, color = pop)
                    Label(j.gate, if (small) 27 else 32, color = pop, font = display)
                }
            }
            Melt("Flight details", j::flight)
        }
        // The mint arc consumes the final part of the hour. The simulated boarding clock
        // never moves, so an input changes just the personal time budget.
        val leave = java.time.LocalTime.of(10, 25).minusMinutes(walk.toLong())
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                enabled = walk > 5, onClick = {
                    walk -= 5
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }, modifier = Modifier.size(48.dp).clip(CircleShape).background(quiet)
            ) { Icon(Icons.Rounded.Remove, "Subtract five minutes of walking") }
            Column(
                Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Label("Leave at $leave", 17, color = pop, font = display)
                Label("$walk min walk to gate", if (small) 13 else 14, bold = false)
            }
            IconButton(
                enabled = walk < 35, onClick = {
                    walk += 5
                    haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                }, modifier = Modifier.size(48.dp).clip(CircleShape).background(quiet)
            ) { Icon(Icons.Rounded.Add, "Add five minutes of walking") }
        }
        PlanLink(j)
    }
}

@Composable
private fun Grove(j: Journey) = with(Garden.Crane) {
    var japanese by rememberSaveable { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Label("Tokyo", (LocalMeasure.current * .157f).coerceAtMost(78f),
            Modifier.weight(1f).semantics { heading() }, font = display, tracking = -2.1f)
        Column(horizontalAlignment = Alignment.End) {
            Label("18–26 May", if (small) 13 else 16)
            Label("9 days", 14, bold = false)
        }
    }
    CraneFlight(Modifier.fillMaxWidth().aspectRatio(380f / 194), japanese)
    Column(
        Modifier.fillMaxWidth().background(button, RoundedCornerShape(0.dp, 0.dp, 40.dp, 40.dp))
            .padding(start = 22.dp, end = 22.dp, bottom = if (small) 13.dp else 18.dp, top = 7.dp),
        verticalArrangement = Arrangement.spacedBy(if (small) 7.dp else 10.dp)
    ) {
        FlightStatus(j, onButton)
        GateNotice(j)
        val value = min(53f, LocalMeasure.current * .112f)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Label(if (j.changed) "New gate" else "Gate", 15, color = onButton)
                Label(j.gate, value, color = tint, font = display, tracking = -1.2f)
            }
            Column(Modifier.weight(1.16f), horizontalAlignment = Alignment.End) {
                Label("Boarding", 15, color = onButton)
                Label("10:25", value, color = onButton, font = display, tracking = -1.2f)
            }
        }
        Label("MXP Terminal 1  ·  Seat 14A", if (small) 14 else 17,
            color = onButton, bold = false)
        Melt("Flight details", j::flight, fill = tint, text = ink, icon = Icons.Rounded.FlightTakeoff)
    }
    Row(
        Modifier.fillMaxWidth().pointerHoverIcon(PointerIcon.Hand)
            .clickable(role = Role.Button,
                onClickLabel = if (japanese) "Show in English" else "Show in Japanese"
            ) {
                japanese = !japanese
                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
            }.heightIn(min = 80.dp).padding(horizontal = 21.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Translate, null)
        Spacer(Modifier.width(12.dp))
        Crossfade(japanese, Modifier.weight(1f), MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "Arrival and local train") { translated ->
            Column {
                Label(if (translated) "羽田空港 到着  ·  07:30" else "Haneda arrival  ·  07:30", 15)
                Label(if (translated) "京急線で品川へ  ·  09:05" else "Train to Shinagawa  ·  09:05", 14, bold = false)
            }
        }
        Spacer(Modifier.width(7.dp))
        Box(
            Modifier.width(if (small) 62.dp else 72.dp).background(quiet, CircleShape)
                .padding(vertical = 8.dp), contentAlignment = Alignment.Center
        ) { Label(if (japanese) "EN" else "日本語", 13, color = button) }
    }
    Box(Modifier.padding(horizontal = 16.dp)) { PlanLink(j) }
}

@Composable
private fun Garden.Plan(j: Journey) {
    val embedded = LocalEmbeddedPlan.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Label(if (embedded) "Itinerary" else "Tokyo", if (small || embedded) 36 else 46,
                    Modifier.semantics { heading() }, font = display, tracking = -1.5f)
                Label("18–26 May 2027", 14)
            }
            if (!embedded && this@Plan == Garden.Petal) Art(Modifier.size(if (small) 76.dp else 104.dp))
            if (!embedded && this@Plan == Garden.Night) Art(Modifier.width(108.dp).aspectRatio(380f/252))
        }
        if (!embedded && (this@Plan == Garden.Tide || this@Plan == Garden.Crane)) {
            Spacer(Modifier.height(12.dp))
            Image(
                painterResource(art), null,
                Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(28.dp)),
                contentScale = ContentScale.Crop, alignment = androidx.compose.ui.BiasAlignment(0f, .43f)
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Melt("Add booking", j::add, icon = Icons.Rounded.Add) }
            Spacer(Modifier.width(8.dp))
            FilledTonalIconButton(onClick = j::share, modifier = Modifier.size(58.dp)) {
                Icon(Icons.Rounded.Share, "Share trip")
            }
        }
        Spacer(Modifier.height(6.dp))
        val days = j.stops.groupBy { it.date }
        days.forEach { (date, stops) ->
            Row(
                Modifier.fillMaxWidth().padding(start = 5.dp, top = 18.dp, bottom = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val caption = if (date == "18 May") "Today  ·  $date" else date
                Label(caption, 19, Modifier.semantics { heading() }, font = display)
                if (this@Plan == Garden.Night || this@Plan == Garden.Crane) {
                    HorizontalDivider(Modifier.weight(1f).padding(start = 12.dp), color = tint)
                }
            }
            stops.forEachIndexed { index, stop ->
                StopRow(stop, j, index, stops.size)
                Spacer(Modifier.height(if (this@Plan == Garden.Tide) 3.dp else 6.dp))
            }
        }
    }
}

@Composable
private fun Garden.StopRow(stop: Stop, j: Journey, index: Int, count: Int) {
    val isNow = stop == outbound
    val indicator = when (stop.kind) {
        "Flight" -> Icons.Rounded.FlightTakeoff
        "Train" -> Icons.Rounded.Train
        "Hotel" -> Icons.Rounded.Hotel
        else -> Icons.Rounded.LocalParking
    }
    val shape = when (this) {
        Garden.Tide -> {
            val top = if (index == 0) 28.dp else 6.dp
            val bottom = if (index == count - 1) 28.dp else 6.dp
            RoundedCornerShape(top, top, bottom, bottom)
        }
        Garden.Petal -> RoundedCornerShape(32.dp, 12.dp, 32.dp, 12.dp)
        Garden.Night -> RoundedCornerShape(24.dp)
        Garden.Crane -> RoundedCornerShape(10.dp, 34.dp, 10.dp, 34.dp)
    }
    val foreground = if (isNow) onButton else ink
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (this@StopRow == Garden.Night && !small) {
            Canvas(Modifier.size(width = 30.dp, height = 88.dp)) {
                if (index != 0) drawLine(tint, Offset(center.x, -6.dp.toPx()), center, 2.dp.toPx())
                if (index < count - 1) drawLine(tint, center, Offset(center.x, size.height + 6.dp.toPx()), 2.dp.toPx())
                drawCircle(if (isNow) button else pop, if (isNow) 8.dp.toPx() else 5.dp.toPx())
            }
        }
        Row(
            Modifier.weight(1f).clip(shape).background(if (isNow) button else card)
                .clickable(role = Role.Button, onClickLabel = "Open booking") { j.open(stop) }
                .padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val iconFill = when {
                this@StopRow == Garden.Petal && index % 2 == 0 -> pop
                this@StopRow == Garden.Crane && isNow -> pop
                else -> tint
            }
            val iconShape = if (this@StopRow == Garden.Crane)
                RoundedCornerShape(50, 5, 50, 5) else CircleShape
            Box(Modifier.size(42.dp).background(iconFill, iconShape), contentAlignment = Alignment.Center) {
                Icon(indicator, stop.kind, tint = ink)
            }
            Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                Label(stop.title, 16, color = foreground)
                if (isNow) {
                    Label("Boards 10:25  ·  Gate ${j.gate}", 13, color = foreground)
                    Label("NH 208  ·  Departs ${stop.time}", 13, color = foreground, bold = false)
                    if (j.changed) Label("Gate changed", 13, color = foreground)
                } else {
                    Label("${stop.time}  ·  ${stop.kind}", 13, color = foreground, bold = false)
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = foreground)
        }
    }
}

@Composable
private fun Garden.Schedule(j: Journey) {
    val backgroundColor = if (this == Garden.Night) quiet else button
    val foregroundColor = if (this == Garden.Night) ink else onButton
    Column(
        Modifier.fillMaxWidth().background(backgroundColor, RoundedCornerShape(32.dp))
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!small) FlightStatus(j, foregroundColor)
        Route(foregroundColor, detailed = true)
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Label("11:10", 25, color = foregroundColor)
                Label("Tue, 18 May", 14, color = foregroundColor, bold = false)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Label("07:30", 25, color = foregroundColor)
                Label("Wed, 19 May", 14, color = foregroundColor, bold = false)
            }
        }
        HorizontalDivider(color = foregroundColor.copy(alpha = .35f))
        Label("13 h 20 min  ·  Local times", 14, color = foregroundColor)
    }
}

@Composable
private fun Garden.GatePanel(j: Journey) {
    val compact = small
    val gate = if (j.changed) "New gate" else "Gate"
    if (compact) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(quiet),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painterResource(art), null,
                Modifier.fillMaxWidth(.34f).height(110.dp).clip(RoundedCornerShape(24.dp)),
                contentScale = ContentScale.Crop,
                alignment = if (this@GatePanel == Garden.Tide) Alignment.CenterEnd else Alignment.Center
            )
            Column(Modifier.weight(1f).padding(10.dp)) {
                Label("Gate ${j.gate}", 23, font = display)
                Label("Boarding 10:25", 14)
                Label("T1  ·  Seat 14A", 14, bold = false)
            }
        }
        return
    }
    when (this) {
        Garden.Crane -> {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))) {
                Image(painterResource(art), null, Modifier.fillMaxWidth().height(126.dp),
                    contentScale = ContentScale.Crop)
                Label("Gate ${j.gate}", 32, Modifier.fillMaxWidth().background(tint).padding(9.dp),
                    font = display, align = TextAlign.Center)
            }
        }
        Garden.Tide, Garden.Petal, Garden.Night -> {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                    .background(if (this == Garden.Tide) card else paper),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val petal = this@GatePanel == Garden.Petal
                Image(painterResource(art), null,
                    Modifier.weight(if (petal) 1f else 1.28f).height(if (petal) 172.dp else 150.dp)
                        .clip(RoundedCornerShape(26.dp)),
                    contentScale = if (petal) ContentScale.Fit else ContentScale.Crop,
                    alignment = if (this@GatePanel == Garden.Tide) Alignment.CenterEnd else Alignment.Center)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Label(gate, 16)
                    Label(j.gate, min(70f, LocalMeasure.current * .147f),
                        color = if (this@GatePanel == Garden.Night) pop else button,
                        font = display, tracking = -2f)
                }
            }
        }
    }
    Row(
        Modifier.fillMaxWidth().background(card, RoundedCornerShape(24.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        listOf("Terminal" to "1", "Boarding" to "10:25", "Seat" to "14A").forEach { (field, value) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Label(field, if (small) 12 else 14, bold = false)
                Label(value, 20)
            }
        }
    }
}

@Composable
private fun Garden.Flight(j: Journey) {
    val compact = small
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Put the next action before the schedule on narrow or large-font screens.
        if (compact) FlightStatus(j, ink) else Schedule(j)
        GateNotice(j)
        GatePanel(j)
        Melt(
            if (j.tracking) "Stop tracking" else "Track flight", j::toggleTracking,
            fill = if (j.tracking) tint else button,
            text = if (j.tracking) ink else onButton,
            icon = if (j.tracking) Icons.Rounded.Check else Icons.Rounded.Notifications,
            selected = j.tracking
        )
        if (compact) Schedule(j)
        Crossfade(j.changed, animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "Gate update receipt") { changed ->
            if (!changed) {
                TextButton(j::changeGate, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Label("Simulate gate change", 15)
                }
            } else {
                Label("Updated gate ${j.gate}  ·  Boards at 10:25", 15,
                    Modifier.fillMaxWidth().padding(vertical = 14.dp), align = TextAlign.Center)
            }
        }
    }
}
