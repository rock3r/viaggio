package dev.viaggio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.DirectionsRailway
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TransitBlack = Color(0xFF0C0D0D)
private val TransitWhite = Color(0xFFF7F7F5)
private val TransitSignal = Color(0xFFEBF537)
private val TransitSilver = Color(0xFFB8BCBC)
private val TransitLine = Color(0xFF5C6161)
private val TransitDisplay = FontFamily(Font(R.font.transit_condensed))
private val TransitMedium = FontFamily(Font(R.font.transit_medium))

val Transit = Study(
    name = "Transit",
    family = Family.Type,
    idea = "Platform lettering at speed. A single signal stripe calls out the new gate.",
    colors = darkColorScheme(
        primary = TransitSignal, onPrimary = TransitBlack,
        primaryContainer = TransitSignal, onPrimaryContainer = TransitBlack,
        secondary = TransitWhite, onSecondary = TransitBlack,
        secondaryContainer = Color(0xFF414517), onSecondaryContainer = TransitSignal,
        tertiary = TransitSilver, onTertiary = TransitBlack,
        tertiaryContainer = TransitLine, onTertiaryContainer = TransitWhite,
        background = TransitBlack, onBackground = TransitWhite,
        surface = TransitBlack, onSurface = TransitWhite, surfaceTint = TransitSignal,
        surfaceVariant = Color(0xFF313434), onSurfaceVariant = TransitSilver,
        surfaceDim = TransitBlack, surfaceBright = Color(0xFF373A3A),
        surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF161818),
        surfaceContainer = Color(0xFF1B1D1D), surfaceContainerHigh = Color(0xFF242627),
        surfaceContainerHighest = Color(0xFF323435),
        inverseSurface = TransitWhite, inverseOnSurface = TransitBlack, inversePrimary = Color(0xFF545900),
        outline = Color(0xFF898F8E), outlineVariant = TransitLine,
    ),
    display = TransitDisplay,
    art = R.drawable.transit,
    trip = { TransitTrip(it) },
    flight = { TransitFlight(it) },
)

// The sign face is Archivo ExtraCondensed ExtraBold. Fit its capitals and
// lining figures to the sign grid, independent of the leading in Archivo Medium.
@Composable
private fun TransitCaps(text: String, em: Dp, modifier: Modifier = Modifier, ink: Color = TransitWhite) {
    Text(
        text,
        modifier.layout { measurable, constraints ->
            val sign = measurable.measure(constraints)
            layout(sign.width, (em * .76f).roundToPx()) {
                sign.placeRelative(0, (em * .72f).roundToPx() - sign[FirstBaseline])
            }
        },
        style = TextStyle(
            color = ink, fontFamily = TransitDisplay,
            fontSize = with(LocalDensity.current) { em.toSp() },
        ),
        softWrap = false,
    )
}

@Composable
private fun TransitLabel(text: String, modifier: Modifier = Modifier, size: Int = 15, ink: Color = TransitWhite) {
    Text(text, modifier, style = TextStyle(
        color = ink, fontFamily = TransitMedium, fontSize = size.sp, lineHeight = (size + 4).sp,
    ))
}

@Composable
private fun TransitBoarding(text: String) {
    Text(text, style = TextStyle(
        color = TransitBlack, fontFamily = TransitDisplay, fontSize = 22.sp, lineHeight = 26.sp,
    ))
}

@Composable
private fun TransitTrip(j: Journey) {
    val input = remember { MutableInteractionSource() }
    val pressed by input.collectIsPressedAsState()
    val advance = animateFloatAsState(
        if (pressed) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "Platform advance",
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(TransitBlack)) {
        val width = maxWidth
        val margin = (width * .05f).coerceIn(16.dp, 32.dp)
        val shallow = maxHeight < 420.dp
        val hero = if (shallow) (maxHeight * .36f).coerceAtLeast(116.dp)
            else minOf(width * .665f, maxHeight * .43f).coerceAtLeast(162.dp)
        val inset = if (shallow) 7.dp else 12.dp
        val clock = (width * .10f).coerceAtMost(49.dp)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            TransitPlatform(j, margin, hero, minOf(width * .282f, hero * .54f))
            Column(
                Modifier.fillMaxWidth().testTag("openFlight")
                    .clickable(
                        interactionSource = input, indication = ripple(),
                        role = Role.Button, onClickLabel = "Open flight", onClick = j.openFlight,
                    ),
            ) {
                Row(
                    Modifier.fillMaxWidth().background(TransitSignal).transitStripes(.88f) { advance.value }
                        .padding(start = margin, end = width * .13f, top = inset, bottom = inset),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TransitCaps("B24", (width * .263f).coerceAtMost(if (shallow) 94.dp else 132.dp),
                        Modifier.gateTransition().background(TransitSignal).graphicsLayer {
                            translationX = margin.toPx() * .42f * advance.value
                        }, TransitBlack)
                    Column(Modifier.padding(start = margin)) {
                        TransitLabel("Gate changed", size = 17, ink = TransitBlack)
                        TransitLabel("from B12", size = 15, ink = TransitBlack)
                        TransitBoarding("Boards 13:35")
                    }
                }
                TransitStop("14:15", "Departs", Kind.Flight, clock, margin, first = true,
                    last = j.plans.isEmpty(), inset = if (shallow) 10.dp else 23.dp) {
                    TransitLabel("ANA NH 208", size = 16)
                    Row(Modifier.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        TransitCaps("MXP", clock)
                        TransitArrow(Modifier.padding(horizontal = 8.dp).size(width * .086f, 18.dp))
                        TransitCaps("HND", clock)
                    }
                    TransitLabel("Today  ·  On\u00a0time", size = 14, ink = TransitSilver)
                }
            }
            j.plans.forEachIndexed { index, plan ->
                TransitStop(
                    plan.time, plan.date, plan.kind, clock, margin,
                    modifier = Modifier.clickable(role = Role.Button) { j.openPlan(plan) },
                    last = index == j.plans.lastIndex,
                ) {
                    TransitLabel(plan.title, size = 18)
                    if (plan.detail.isNotBlank()) {
                        TransitLabel(plan.detail, Modifier.padding(top = 4.dp), 14, TransitSilver)
                    }
                }
            }
        }
    }
}

@Composable
private fun TransitPlatform(j: Journey, margin: Dp, height: Dp, title: Dp) {
    var arrived by rememberSaveable { mutableStateOf(false) }
    val approach = remember { Animatable(if (arrived) 0f else 1f) }
    val approachSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        if (!arrived) {
            arrived = true
            approach.animateTo(0f, approachSpec)
        }
    }
    Box(Modifier.fillMaxWidth().height(height)) {
        val shadows = Brush.verticalGradient(
            0f to Color.Black.copy(alpha = .85f), .36f to Color.Transparent,
            .5f to Color.Transparent, .64f to Color.Black.copy(alpha = .44f),
        )
        Image(
            painterResource(R.drawable.transit), contentDescription = null,
            modifier = Modifier.fillMaxSize().drawWithContent {
                drawContent()
                drawRect(shadows)
            },
            contentScale = ContentScale.Crop,
        )
        Row(
            Modifier.fillMaxWidth().padding(start = margin, top = 4.dp, end = margin - 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TransitLabel("JAPAN   /   14–21 MAY 2027", Modifier.weight(1f), 14)
            IconButton(onClick = j.share) {
                Icon(Icons.Outlined.Share, contentDescription = "Share trip", tint = TransitWhite)
            }
        }
        // Expand down the track, stopping just before the passenger's silhouette.
        TransitCaps(
            "TOKYO", title,
            Modifier.align(Alignment.BottomStart).padding(start = margin, bottom = margin)
                .semantics { heading() }.graphicsLayer {
                    transformOrigin = TransformOrigin(0f, .5f)
                    scaleX = 1f - .29f * approach.value
                    translationX = -margin.toPx() * approach.value
                },
            TransitSignal,
        )
    }
}

private fun Modifier.transitStripes(start: Float, advance: () -> Float) = drawBehind {
    val pitch = size.width * (1f - start) / 3f
    val shift = pitch * .7f * advance()
    clipRect {
        repeat(4) { stripe ->
            val x = size.width * start + stripe * pitch + shift
            drawLine(
                TransitBlack, Offset(x - pitch * .2f, size.height * 1.1f),
                Offset(x + pitch * 2.2f, -size.height * .1f), pitch * .5f,
            )
        }
    }
}

@Composable
private fun TransitArrow(modifier: Modifier) {
    Canvas(modifier) {
        val tip = Offset(size.width - 2.dp.toPx(), center.y)
        val stroke = (size.height * .15f).coerceAtMost(5.dp.toPx())
        drawLine(TransitWhite, Offset(0f, center.y), tip, stroke)
        val wing = size.height * .43f
        drawLine(TransitWhite, tip, tip - Offset(wing, wing), stroke)
        drawLine(TransitWhite, tip, tip - Offset(wing, -wing), stroke)
    }
}

@Composable
private fun TransitStop(
    time: String,
    date: String,
    kind: Kind,
    clock: Dp,
    margin: Dp,
    modifier: Modifier = Modifier,
    first: Boolean = false,
    last: Boolean,
    inset: Dp = 18.dp,
    content: @Composable () -> Unit,
) {
    val tint = if (first) TransitSignal else TransitWhite
    val timeWidth = clock * 2.14f
    val symbol = when (kind) {
        Kind.Flight -> Icons.Outlined.FlightTakeoff
        Kind.Train -> Icons.Outlined.DirectionsRailway
        Kind.Hotel -> Icons.Outlined.Hotel
        Kind.Parking -> Icons.Outlined.LocalParking
    }
    Row(
        modifier.fillMaxWidth().padding(horizontal = margin).drawBehind {
            val x = (timeWidth + 15.dp).toPx()
            val gap = 19.dp.toPx()
            if (!first) drawLine(TransitLine, Offset(x, 0f), Offset(x, center.y - gap), 2.dp.toPx())
            if (!last) drawLine(TransitLine, Offset(x, center.y + gap), Offset(x, size.height), 2.dp.toPx())
        }.padding(vertical = inset),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(timeWidth)) {
            TransitCaps(time, clock)
            TransitLabel(date, Modifier.padding(top = 4.dp), 14, if (first) TransitWhite else TransitSilver)
        }
        Icon(symbol, kind.name, Modifier.size(30.dp).padding(3.dp), tint)
        Column(Modifier.weight(1f).padding(start = 12.dp)) { content() }
        Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.size(21.dp), tint)
    }
}

@Composable
private fun TransitFlight(j: Journey) {
    val position = animateFloatAsState(
        targetValue = if (j.tracking) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), label = "Tracking sign position",
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(TransitBlack)) {
        val width = maxWidth
        val margin = (width * .05f).coerceIn(16.dp, 32.dp)
        val shallow = maxHeight < 420.dp
        val inset = if (shallow) 8.dp else 16.dp
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = 58.dp)
                    .padding(start = if (j.paired) margin else margin - 12.dp, end = margin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!j.paired) {
                    IconButton(onClick = j.back) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to trip", tint = TransitWhite)
                    }
                }
                TransitLabel("ANA NH 208", Modifier.weight(1f), 18)
                TransitLabel("On time", ink = TransitSignal)
            }
            Column(
                Modifier.fillMaxWidth().background(TransitSignal).transitStripes(.74f) { position.value }
                    .padding(start = margin, end = width * .31f, top = inset, bottom = inset),
            ) {
                TransitLabel("Gate changed from B12", size = 16, ink = TransitBlack)
                TransitCaps("B24", (width * .423f).coerceAtMost(if (shallow) 126.dp else 186.dp),
                    Modifier.padding(vertical = 10.dp).gateTransition().background(TransitSignal)
                        .semantics { heading() }, TransitBlack)
                TransitBoarding("Boarding 13:35   /   Terminal 1")
            }
            Column(Modifier.padding(horizontal = margin)) {
                TransitTracking(j) { position.value }
                HorizontalDivider(color = TransitLine)
                val codeSize = (width * .18f).coerceAtMost(92.dp)
                Row(Modifier.padding(top = 22.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    TransitCaps("MXP", codeSize)
                    TransitArrow(Modifier.weight(1f).padding(horizontal = 16.dp).height(codeSize * .48f))
                    TransitCaps("HND", codeSize)
                }
                Row(Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        TransitLabel("Departs", ink = TransitSilver)
                        TransitLabel("14:15", size = 24)
                        TransitLabel("Fri 14 May", Modifier.padding(vertical = 4.dp))
                        TransitLabel("Milan Malpensa", ink = TransitSilver)
                        TransitLabel("Terminal 1", ink = TransitSilver)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        TransitLabel("Arrives", ink = TransitSilver)
                        TransitLabel("10:05", size = 24)
                        TransitLabel("Sat 15 May", Modifier.padding(vertical = 4.dp))
                        TransitLabel("Tokyo Haneda", ink = TransitSilver)
                        TransitLabel("Terminal 3", ink = TransitSilver)
                    }
                }
                TransitLabel("Local times   /   Nonstop   /   12h 50m", Modifier.padding(vertical = 18.dp), 14, TransitSilver)
                HorizontalDivider(color = TransitLine)
                Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    TransitLabel("Seat 18A")
                    TransitLabel("Economy")
                    TransitLabel("Boeing 787-9")
                }
            }
        }
    }
}

@Composable
private fun TransitTracking(j: Journey, position: () -> Float) {
    val motion = MaterialTheme.motionScheme
    val face = animateColorAsState(
        if (j.tracking) TransitSignal else TransitSilver,
        animationSpec = motion.fastEffectsSpec(), label = "Tracking sign colour",
    )
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp).testTag("track")
            .toggleable(j.tracking, role = Role.Switch) { j.toggleTracking() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (j.tracking) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsNone,
            contentDescription = null, tint = if (j.tracking) TransitSignal else TransitWhite,
        )
        TransitLabel("Flight tracking", Modifier.weight(1f).padding(horizontal = 10.dp), size = 17)
        Box(Modifier.width(96.dp).background(TransitLine).padding(3.dp)) {
            Box(
                Modifier.width(52.dp).heightIn(min = 34.dp)
                    .graphicsLayer { translationX = position().coerceIn(0f, 1f) * 38.dp.toPx() }
                    .drawBehind { drawRect(face.value) },
                contentAlignment = Alignment.Center,
            ) {
                TransitLabel(if (j.tracking) "On" else "Off", Modifier.graphicsLayer {
                    // Echo the platform title's compressed lettering only while the sign travels.
                    val t = position().coerceIn(0f, 1f)
                    scaleX = 1f - .8f * t * (1f - t)
                }, size = 16, ink = TransitBlack)
            }
        }
    }
}
