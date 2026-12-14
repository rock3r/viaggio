@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DirectionsRailway
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Pine = Color(0xFF041F19)
private val Cypress = Color(0xFF103D32)
private val Pistachio = Color(0xFFDBFF38)
private val Moon = Color(0xFFF8FBE8)
private val Mist = Color(0xFFB3D2C5)
private val Seafoam = Color(0xFF72F2C1)
private val Unbounded = FontFamily(Font(R.font.orbit_unbounded))

val Orbit = Study(
    name = "Orbit",
    family = Family.Organic,
    idea = "A night flight path with a luminous gate. Turn tracking on to send a satellite around it.",
    colors = darkColorScheme(
        primary = Pistachio, onPrimary = Pine,
        primaryContainer = Color(0xFF354E09), onPrimaryContainer = Color(0xFFE6FF86),
        secondary = Seafoam, onSecondary = Pine,
        secondaryContainer = Color(0xFF215D46), onSecondaryContainer = Color(0xFFB3FFD4),
        tertiary = Color(0xFFFCBD88), onTertiary = Color(0xFF4B2806),
        tertiaryContainer = Color(0xFF613817), onTertiaryContainer = Color(0xFFFFDCC1),
        background = Pine, onBackground = Moon, surface = Pine, onSurface = Moon,
        surfaceVariant = Color(0xFF28473E), onSurfaceVariant = Mist,
        surfaceContainerLowest = Color(0xFF021610), surfaceContainerLow = Color(0xFF092A21),
        surfaceContainer = Color(0xFF0C3228), surfaceContainerHigh = Cypress,
        surfaceContainerHighest = Color(0xFF205042),
        surfaceBright = Color(0xFF285346), surfaceDim = Color(0xFF031D17),
        inverseSurface = Moon, inverseOnSurface = Pine, inversePrimary = Color(0xFF486100),
        outline = Color(0xFF84A89B), outlineVariant = Color(0xFF3E6458),
    ),
    display = Unbounded,
    art = R.drawable.orbit,
    trip = { OrbitTrip(it) },
    flight = { BoxWithConstraints(Modifier.fillMaxSize()) { OrbitFlight(it, maxHeight < 450.dp) } },
)

@Composable
private fun OrbitType(text: String, size: Int, modifier: Modifier = Modifier, ink: Color = Moon) {
    Text(
        text, modifier, color = ink, maxLines = 1,
        style = TextStyle(fontFamily = Unbounded, letterSpacing = (-.035).em, lineHeight = 1.23.em),
        autoSize = TextAutoSize.StepBased(minFontSize = 13.sp, maxFontSize = size.sp),
    )
}

private val Approach = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0f, 0f)
    lineTo(w, 0f)
    lineTo(w, h * .65f)
    cubicTo(w, h * 1.04f, w * .82f, h * 1.12f, w * .7f, h * .84f)
    cubicTo(w * .57f, h * .55f, w * .19f, h * 1.03f, 0f, h * .46f)
    close()
}

@Composable
private fun OrbitTrip(j: Journey) {
    val input = remember { MutableInteractionSource() }
    val pressed by input.collectIsPressedAsState()
    val turn = animateFloatAsState(
        if (pressed) .5f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "Gate orbit",
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(Pine)) {
        val short = compactHeight
        val low = maxHeight < 450.dp
        val sky = when {
            low -> maxHeight * .21f
            short -> (maxWidth * .47f).coerceAtMost(maxHeight * .30f)
            else -> (maxHeight * .36f).coerceIn(maxWidth * .51f, maxWidth * .65f)
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 22.dp)) {
            Box(Modifier.fillMaxWidth()) {
                Image(
                    painterResource(R.drawable.orbit), null, Modifier.fillMaxWidth().height(sky).clip(Approach),
                    contentScale = ContentScale.Crop,
                )
                IconButton(
                    onClick = j.share,
                    modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).size(50.dp).background(Pine, CircleShape),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share trip", tint = Moon)
                }
                Column(Modifier.fillMaxWidth().padding(start = 21.dp, top = sky * .775f, end = 14.dp)) {
                    OrbitType("Tokyo", if (low) 34 else if (short) 50 else 62, Modifier.fillMaxWidth(.67f).semantics { heading() })
                    Text(
                        "Japan   ·   14–21 May 2027", Modifier.padding(start = 2.dp, top = 4.dp),
                        color = Mist, style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = if (short) 10.dp else 19.dp)
                    .clip(RoundedCornerShape(34.dp, 34.dp, if (low) 66.dp else 88.dp, 34.dp)).background(Cypress)
                    .testTag("openFlight").clickable(
                        interactionSource = input, indication = ripple(color = Pistachio),
                        role = Role.Button, onClickLabel = "View flight", onClick = j.openFlight,
                    ).padding(start = 19.dp, end = 12.dp, top = if (low) 4.dp else 12.dp, bottom = if (low) 6.dp else 14.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Flight, null, Modifier.size(26.dp).rotate(36f), tint = Pistachio)
                    OrbitType("ANA NH 208", 19, Modifier.weight(1f).padding(horizontal = 6.dp))
                    OrbitStatus()
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowForward, null,
                        Modifier.padding(start = 8.dp).background(Pine, CircleShape).padding(6.dp), tint = Moon,
                    )
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(if (short) 1f else .89f).drawBehind {
                        val x = 12.dp.toPx()
                        val top = Offset(x, 12.dp.toPx())
                        val bottom = Offset(x, size.height - top.y)
                        drawLine(Mist, top, bottom, 1.5.dp.toPx())
                        drawCircle(Seafoam, 5.dp.toPx(), top)
                        drawCircle(Cypress, 5.dp.toPx(), bottom)
                        drawCircle(Mist, 5.dp.toPx(), bottom, style = Stroke(2.dp.toPx()))
                    }.padding(start = if (short) 24.dp else 30.dp)) {
                        Text("MXP · Milan", color = Mist, style = MaterialTheme.typography.titleSmall)
                        Text("Boarding", color = Seafoam, style = MaterialTheme.typography.titleSmall)
                        OrbitType("13:35", if (low) 25 else 30, ink = Seafoam)
                        Text("Departs 14:15", Modifier.padding(bottom = if (short) 4.dp else 10.dp),
                            color = Moon, style = MaterialTheme.typography.titleSmall)
                        OrbitType("10:05 +1", 19)
                        Text("HND · Tokyo", color = Mist, style = MaterialTheme.typography.titleSmall)
                    }
                    OrbitGate(Modifier.weight(1.1f), turn, expanded = false, low = low)
                }
            }
            j.plans.forEachIndexed { index, plan ->
                OrbitPlan(plan, last = index == j.plans.lastIndex) { j.openPlan(plan) }
            }
        }
    }
}

@Composable
private fun OrbitStatus() {
    Box(Modifier.size(8.dp).background(Seafoam, CircleShape))
    Text("On time", Modifier.padding(start = 4.dp), color = Seafoam, style = MaterialTheme.typography.labelLarge)
}

private fun orbitRadius(x: Float, y: Float) = 1f + .46f * x * y * x * y

// The satellite draws the surface out towards the track. Keep the type on a level plane.
private fun Modifier.gravity(turn: State<Float>) = drawWithCache {
    val contour = Path()
    val track = Path()
    val stroke = Stroke(1.5.dp.toPx())
    val steps = 128
    val xs = FloatArray(steps) { cos(it * PI * 2 / steps).toFloat() }
    val ys = FloatArray(steps) { sin(it * PI * 2 / steps).toFloat() }
    onDrawBehind {
        val t = turn.value
        val angle = (-.29f + t * 2.52f) * PI
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        val slope = -.10f + t * .19f
        contour.reset()
        track.reset()
        for (i in 0 until steps) {
            val bulge = orbitRadius(xs[i], ys[i])
            val x = xs[i] * bulge
            val y = ys[i] * bulge + x * slope
            val proximity = .5f + .5f * (dx * xs[i] + dy * ys[i])
            val fourth = proximity * proximity * proximity * proximity
            val radius = .425f + .065f * fourth * fourth * fourth * fourth
            val edge = Offset(center.x + size.width * x * radius, center.y + size.height * y * radius)
            val rim = Offset(center.x + size.width * x * .475f, center.y + size.height * y * .475f)
            if (i == 0) {
                contour.moveTo(edge.x, edge.y)
                track.moveTo(rim.x, rim.y)
            } else {
                contour.lineTo(edge.x, edge.y)
                track.lineTo(rim.x, rim.y)
            }
        }
        contour.close()
        track.close()
        drawPath(track, Pistachio, style = stroke)
        drawPath(contour, Pistachio)
        fun onTrack(x: Float, y: Float): Offset {
            val r = .475f * orbitRadius(x, y)
            return Offset(center.x + size.width * x * r, center.y + size.height * (y + x * slope) * r)
        }
        // A short wake follows the same skewed rim, leaving the gate untouched.
        for (i in 1..3) {
            val a = angle - i * .19 * t
            drawCircle(Seafoam, (5 - i).dp.toPx(), onTrack(cos(a).toFloat(), sin(a).toFloat()),
                alpha = t.coerceIn(0f, 1f))
        }
        val satellite = onTrack(dx, dy)
        drawCircle(Pistachio, 10.dp.toPx(), satellite)
        drawCircle(Pine, 5.dp.toPx(), satellite)
    }
}

@Composable
private fun OrbitGate(modifier: Modifier, turn: State<Float>, expanded: Boolean, low: Boolean) {
    val label = if (expanded) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge
    Box(
        modifier.heightIn(min = if (low) 142.dp else if (expanded) 246.dp else 171.dp).gateTransition().gravity(turn),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.fillMaxWidth(.72f).padding(vertical = if (low) 18.dp else if (expanded) 48.dp else 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Gate changed", color = Pine, style = label, fontWeight = FontWeight.Bold, maxLines = 1,
                autoSize = TextAutoSize.StepBased(11.sp, if (expanded) 19.sp else 14.sp),
            )
            OrbitType("B24", if (expanded && !low) 85 else 51, ink = Pine)
            Text("Was B12", color = Pine, style = label)
        }
    }
}

@Composable
private fun OrbitPlan(plan: Plan, last: Boolean, onOpen: () -> Unit) {
    val icon = when (plan.kind) {
        Kind.Flight -> Icons.Rounded.Flight
        Kind.Train -> Icons.Rounded.DirectionsRailway
        Kind.Hotel -> Icons.Rounded.Hotel
        Kind.Parking -> Icons.Rounded.LocalParking
    }
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen)
            .padding(start = 21.dp, end = 18.dp).drawBehind {
                val x = 22.dp.toPx()
                drawLine(Cypress, Offset(x, 0f), Offset(x, if (last) center.y else size.height), 3.dp.toPx())
            }.padding(vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(44.dp).background(Cypress, CircleShape).padding(11.dp), tint = Seafoam)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(plan.title, color = Moon, style = MaterialTheme.typography.titleMedium)
            Text(plan.date, color = Mist, style = MaterialTheme.typography.bodyMedium)
        }
        OrbitType(plan.time, 16)
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.padding(start = 5.dp), tint = Mist)
    }
}

@Composable
private fun OrbitFlight(j: Journey, low: Boolean) {
    val input = remember { MutableInteractionSource() }
    val pressed by input.collectIsPressedAsState()
    val turn = animateFloatAsState(
        when {
            pressed -> if (j.tracking) .85f else .15f
            j.tracking -> 1f
            else -> 0f
        },
        MaterialTheme.motionScheme.defaultSpatialSpec(), label = "Tracking orbit",
    )
    Column(
        Modifier.fillMaxSize().background(Pine).verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = if (low) 0.dp else 12.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!j.paired) {
                IconButton(onClick = j.back, modifier = Modifier.background(Cypress, CircleShape)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Moon)
                }
            }
            OrbitType("ANA NH 208", 22, Modifier.weight(1f).padding(horizontal = 10.dp).semantics { heading() })
            OrbitStatus()
        }
        OrbitGate(
            Modifier.padding(vertical = if (low) 3.dp else 14.dp)
                .widthIn(max = if (low) 290.dp else 450.dp).fillMaxWidth(),
            turn, expanded = true, low = low,
        )
        Row(Modifier.fillMaxWidth().padding(vertical = if (low) 2.dp else 6.dp)) {
            OrbitFact("Terminal", "1", Modifier.weight(1f))
            OrbitFact("Boarding", "13:35", Modifier.weight(1.4f), highlight = true)
            OrbitFact("Seat", "18A", Modifier.weight(1f))
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = if (low) 6.dp else 16.dp)
                .clip(RoundedCornerShape(24.dp)).background(Cypress).testTag("track")
                .toggleable(
                    value = j.tracking, interactionSource = input, indication = ripple(color = Pistachio),
                    role = Role.Switch, onValueChange = { j.toggleTracking() },
                ).padding(vertical = if (low) 8.dp else 14.dp, horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Radar, null, Modifier.size(28.dp), tint = if (j.tracking) Pistachio else Mist)
            Text("Flight tracking", Modifier.weight(1f).padding(horizontal = 10.dp), color = Moon, style = MaterialTheme.typography.titleMedium)
            Text(if (j.tracking) "On" else "Off", color = Moon, style = MaterialTheme.typography.titleMedium)
            Switch(checked = j.tracking, onCheckedChange = null, modifier = Modifier.padding(start = 10.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.Top) {
            OrbitAirport("MXP", "Milan Malpensa", "14:15", "Fri 14 May", "Terminal 1", Modifier.weight(1f), Alignment.Start)
            Icon(
                Icons.Rounded.Flight, null,
                Modifier.width(50.dp).height(46.dp).drawBehind {
                    drawLine(Seafoam, Offset(0f, center.y), Offset(size.width, center.y), 1.5.dp.toPx(), StrokeCap.Round)
                }.padding(9.dp).background(Pine).rotate(90f), tint = Seafoam,
            )
            OrbitAirport("HND", "Tokyo Haneda", "10:05", "Sat 15 May", "Terminal 3", Modifier.weight(1f), Alignment.End)
        }
        Text("Nonstop  ·  12h 50m  ·  Local times", Modifier.padding(top = 18.dp), color = Seafoam, style = MaterialTheme.typography.labelLarge)
        Text("Economy  ·  Boeing 787-9", Modifier.padding(top = 6.dp), color = Mist, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun OrbitFact(label: String, value: String, modifier: Modifier, highlight: Boolean = false) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = if (highlight) Seafoam else Mist, style = MaterialTheme.typography.bodyMedium)
        OrbitType(value, if (highlight) 27 else 23, Modifier.padding(top = 4.dp), if (highlight) Seafoam else Moon)
    }
}

@Composable
private fun OrbitAirport(
    code: String, city: String, time: String, day: String, terminal: String,
    modifier: Modifier, alignment: Alignment.Horizontal,
) {
    Column(modifier, horizontalAlignment = alignment) {
        OrbitType(code, 37, ink = Pistachio)
        Text(city, color = Moon, style = MaterialTheme.typography.titleSmall)
        Text(terminal, color = Mist, style = MaterialTheme.typography.bodyMedium)
        OrbitType(time, 21, Modifier.padding(top = 10.dp))
        Text(day, color = Mist, style = MaterialTheme.typography.bodyMedium)
    }
}
