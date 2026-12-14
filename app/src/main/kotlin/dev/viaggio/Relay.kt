@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.rounded.DirectionsRailway
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val RelayNight = Color(0xFF1B1A17)
private val RelayGold = Color(0xFFFFB91C)
private val RelayMilk = Color(0xFFFFF0D3)
private val RelayAsh = Color(0xFFD1C7B3)
private val RelayRail = listOf(Color(0xFFF6D296), Color(0xFFD62F16), RelayGold)
private val RelayType = FontFamily(
    Font(R.font.relay_medium, FontWeight.Medium),
    Font(R.font.relay_bold, FontWeight.Bold),
    Font(R.font.relay_black, FontWeight.Black),
)

val Relay = Study(
    name = "Relay",
    family = Family.Retro,
    idea = "The tower’s signal ribbons become a transit line through every stop.",
    colors = darkColorScheme(
        primary = RelayGold, onPrimary = RelayNight,
        primaryContainer = Color(0xFF62450A), onPrimaryContainer = RelayMilk,
        secondary = Color(0xFFF6D296), onSecondary = RelayNight,
        secondaryContainer = RelayGold, onSecondaryContainer = RelayNight,
        tertiary = Color(0xFFFF9476), onTertiary = Color(0xFF451204),
        tertiaryContainer = Color(0xFF7C2D1A), onTertiaryContainer = RelayMilk,
        background = RelayNight, onBackground = RelayMilk,
        surface = RelayNight, onSurface = RelayMilk,
        surfaceVariant = Color(0xFF3C3831), onSurfaceVariant = RelayAsh,
        surfaceDim = RelayNight, surfaceBright = Color(0xFF49443C),
        surfaceContainerLowest = Color(0xFF12110F), surfaceContainerLow = Color(0xFF21201D),
        surfaceContainer = Color(0xFF282620), surfaceContainerHigh = Color(0xFF302E27),
        surfaceContainerHighest = Color(0xFF3E3B34), surfaceTint = RelayGold,
        outline = Color(0xFFA39A88), outlineVariant = Color(0xFF544F45),
        inverseSurface = RelayMilk, inverseOnSurface = RelayNight, inversePrimary = Color(0xFF774A00),
        error = Color(0xFFFFAF9C), onError = Color(0xFF550D00),
        errorContainer = Color(0xFF7D2113), onErrorContainer = Color(0xFFFFDED6),
    ),
    display = RelayType,
    art = R.drawable.relay,
    trip = { RelayTrip(it) },
    flight = { RelayFlight(it) },
)

@Composable
private fun RelayText(
    text: String,
    size: Int,
    color: Color = RelayMilk,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Medium,
) {
    Text(
        text, modifier, color, fontFamily = RelayType, fontSize = size.sp, fontWeight = weight,
        letterSpacing = if (size >= 32) (-0.025).em else 0.em,
        lineHeight = if (size >= 32) size.sp else (size + 4).sp,
    )
}

private val RailCenter = 36.dp
private val RailBand = 6.dp
private val RailInset = 72.dp

@Composable
internal fun RetroFormerGate(face: FontFamily, color: Color, size: Int) {
    Text(
        buildAnnotatedString {
            append("from ")
            withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) { append("B12") }
        },
        color = color, fontFamily = face, fontWeight = FontWeight.Medium,
        fontSize = size.sp, lineHeight = (size + 4).sp, letterSpacing = 0.sp,
    )
}

@Composable
private fun RelayStop(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    iconLabel: String? = null,
    active: Boolean = false,
    posterPress: State<Float>? = null,
    shallow: Boolean = false,
    last: Boolean = false,
    content: @Composable () -> Unit,
) {
    val fromPoster = posterPress != null
    val station = when {
        shallow -> 32.dp
        fromPoster -> 48.dp
        else -> 40.dp
    }
    Box(
        modifier.fillMaxWidth().heightIn(min = 76.dp).drawBehind {
            val band = RailBand.toPx()
            val y = station.toPx()
            val reach = posterPress?.value?.coerceIn(0f, 1f) ?: 0f
            // Seam positions in the 760 px tower print, before the ribbons narrow into the line.
            val seams = floatArrayOf(0f, 37f, 111f, 138f)
            RelayRail.forEachIndexed { i, color ->
                val x = RailCenter.toPx() + (i - 1.5f) * band
                if (fromPoster) {
                    val left = size.width * seams[i] / 760f
                    val right = size.width * seams[i + 1] / 760f
                    val bend = 15.dp.toPx()
                    val ribbon = Path().apply {
                        moveTo(left, 0f)
                        cubicTo(left - bend, bend, x, y * .5f, x, y)
                        lineTo(x + band, y)
                        cubicTo(x + band, y * .5f, right - bend, bend, right, 0f)
                        close()
                    }
                    clipRect { drawPath(ribbon, color) }
                    if (i == 1 && reach > 0f) {
                        clipRect(bottom = size.height * reach) { drawPath(ribbon, RelayMilk) }
                    }
                }
                val start = if (fromPoster) y else 0f
                val end = if (last) y else size.height
                drawRect(color, Offset(x, start), Size(band, end - start))
            }
            if (reach > 0f) {
                val stop = Offset(RailCenter.toPx(), y)
                val head = size.height * reach
                if (!last && head > y) {
                    drawLine(RelayMilk, stop, Offset(stop.x, head), band)
                }
                drawCircle(RelayGold, (24 + 6 * reach).dp.toPx(), stop, style = Stroke(3.dp.toPx()))
            }
        },
    ) {
        Box(
            Modifier.padding(start = RailCenter - 25.dp, top = station - 25.dp)
                .size(50.dp).background(RelayNight, CircleShape).padding(4.dp)
                .background(if (active) RelayGold else RelayMilk, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, iconLabel, Modifier.size(25.dp), RelayNight)
        }
        Column(Modifier.fillMaxWidth().padding(start = RailInset, end = 18.dp)) { content() }
    }
}

@Composable
private fun RelayTrip(j: Journey) {
    BoxWithConstraints(Modifier.fillMaxSize().background(RelayNight)) {
        val typeWidth = maxWidth / LocalDensity.current.fontScale
        val tight = typeWidth < 345.dp
        val shallow = maxHeight < 440.dp || maxWidth > maxHeight
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val press = animateFloatAsState(
            if (pressed) 1f else 0f,
            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), label = "Relay route light",
        )
        val titleSize = when {
            shallow -> if (tight) 32 else 42
            tight -> 53
            typeWidth < 380.dp -> 66
            typeWidth < 440.dp -> 79
            else -> 92
        }
        // Keep the bottom edge registered to the rail even in a wide, shallow pane.
        val posterHeight = when {
            shallow -> minOf(maxWidth * .46f, maxHeight * .45f)
            compactHeight -> minOf(maxWidth * (504f / 760f), maxHeight * .47f)
            else -> (maxHeight * .60f).coerceIn(maxWidth * .56f, maxWidth * (504f / 760f))
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().height(posterHeight)) {
                Image(
                    painterResource(R.drawable.relay), contentDescription = null,
                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                    alignment = Alignment.BottomCenter,
                )
                // In a low crop the date would land on the red and cream ribbons.
                val titlePaper = if (shallow) {
                    Modifier.background(RelayGold, RoundedCornerShape(bottomEnd = 14.dp))
                        .padding(start = 18.dp, top = 4.dp, end = 12.dp, bottom = 6.dp)
                } else {
                    Modifier.padding(start = 18.dp, top = 12.dp)
                }
                Column(titlePaper) {
                    RelayText("TOKYO", titleSize, RelayNight, weight = FontWeight.Black)
                    RelayText(
                        "Japan  ·  14–21 May 2027", if (tight || shallow) 14 else 17,
                        RelayNight, Modifier.padding(start = 3.dp), FontWeight.Bold,
                    )
                }
                FilledIconButton(
                    onClick = j.share,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(48.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = RelayNight, contentColor = RelayGold),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "Share trip")
                }
            }

            RelayStop(
                Icons.Rounded.Flight,
                Modifier.testTag("openFlight").clickable(
                    interactionSource = interaction, indication = LocalIndication.current,
                    role = Role.Button, onClickLabel = "Open flight details", onClick = j.openFlight,
                ),
                active = true, posterPress = press, shallow = shallow, last = j.plans.isEmpty(),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(top = if (shallow) 16.dp else 32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RelayText("ANA NH 208", if (tight) 21 else 24, weight = FontWeight.Bold)
                    Spacer(Modifier.width(14.dp))
                    RelayText("Fri 14 May", 18, RelayAsh, Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(28.dp), RelayGold)
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 4.dp, bottom = if (shallow) 8.dp else 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val codeSize = when {
                        tight -> 21
                        typeWidth < 380.dp -> 25
                        else -> 30
                    }
                    RelayText("Departs 14:15", if (tight) 16 else 21, RelayAsh)
                    Spacer(Modifier.width(if (tight) 10.dp else 16.dp))
                    RelayText("MXP", codeSize, weight = FontWeight.Bold)
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, "to", Modifier.size(24.dp), RelayMilk)
                    RelayText("HND", codeSize, weight = FontWeight.Bold)
                }
                RelayGate(tight, flight = false, shallow = shallow)
                Spacer(Modifier.height(22.dp))
            }
            j.plans.forEachIndexed { index, plan ->
                val icon = when (plan.kind) {
                    Kind.Train -> Icons.Rounded.DirectionsRailway
                    Kind.Hotel -> Icons.Rounded.Hotel
                    Kind.Flight -> Icons.Rounded.Flight
                    Kind.Parking -> Icons.Rounded.LocalParking
                }
                RelayStop(
                    icon, Modifier.clickable(role = Role.Button) { j.openPlan(plan) },
                    iconLabel = plan.kind.name, last = index == j.plans.lastIndex,
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        Modifier.fillMaxWidth().padding(top = 19.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RelayText(plan.time, 32, weight = FontWeight.Bold)
                        Spacer(Modifier.width(14.dp))
                        RelayText(plan.date, 18, RelayAsh, Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = RelayMilk)
                    }
                    RelayText(plan.title, 23, weight = FontWeight.Bold)
                    if (plan.detail.isNotBlank()) RelayText(plan.detail, 17, RelayAsh)
                    Spacer(Modifier.height(20.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun RelayGate(tight: Boolean, flight: Boolean, shallow: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        RelayText(
            "B24", when {
                tight -> 44
                flight -> 70
                else -> 56
            },
            RelayNight, Modifier.gateTransition().background(RelayGold, RoundedCornerShape(6.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp), FontWeight.Black,
        )
        Spacer(Modifier.width(16.dp))
        Column {
            RelayText("Gate changed", if (tight) 19 else 24, weight = FontWeight.Bold)
            RetroFormerGate(RelayType, RelayAsh, 18)
        }
    }
    Row(Modifier.padding(top = if (shallow) 6.dp else 12.dp), verticalAlignment = Alignment.CenterVertically) {
        RelayText("Boarding 13:35", if (tight) 20 else 27, RelayGold, weight = FontWeight.Black)
        Spacer(Modifier.width(12.dp))
        RelayText(if (flight) "Seat 18A" else "Terminal 1", if (tight) 16 else 18, RelayMilk)
    }
}

@Composable
private fun RelayFlight(j: Journey) {
    BoxWithConstraints(Modifier.fillMaxSize().background(RelayNight)) {
        val tight = maxWidth / LocalDensity.current.fontScale < 350.dp
        val shallow = maxHeight < 440.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = if (shallow) 56.dp else 76.dp)
                    .padding(start = if (j.paired) 20.dp else 6.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!j.paired) {
                    IconButton(onClick = j.back, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = RelayMilk)
                    }
                    Spacer(Modifier.width(8.dp))
                }
                RelayText("ANA NH 208", if (tight) 29 else 39, modifier = Modifier.weight(1f), weight = FontWeight.Black)
                RelayText("On time", 19, RelayGold, weight = FontWeight.Bold)
            }
            RelayBend(top = true)
            RelayStop(Icons.Rounded.Flight, active = true) {
                RelayGate(tight, flight = true, shallow = shallow)
                Spacer(Modifier.height(if (shallow) 12.dp else 26.dp))
            }
            RelayStop(Icons.Rounded.FlightTakeoff) {
                RelayAirport(tight, "Departs", "14:15", "Fri 14 May", "Milan Malpensa", "MXP", 1)
                Column(Modifier.padding(vertical = 22.dp)) {
                    RelayText("Nonstop   ·   12h 50m", 19, RelayGold, weight = FontWeight.Bold)
                    RelayText("Boeing 787-9   ·   Economy", 18, RelayAsh)
                }
            }
            RelayStop(Icons.Rounded.FlightLand) {
                RelayAirport(tight, "Arrives", "10:05", "Sat 15 May", "Tokyo Haneda", "HND", 3)
                RelayText("All times local", 16, RelayAsh, Modifier.padding(top = 12.dp, bottom = 22.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            Row(
                Modifier.fillMaxWidth().testTag("track")
                    .toggleable(value = j.tracking, role = Role.Switch, onValueChange = { j.toggleTracking() })
                    .drawBehind {
                        RelayRail.forEachIndexed { i, color ->
                            val x = RailCenter.toPx() + (i - 1.5f) * RailBand.toPx()
                            drawRect(color, Offset(x, 0f), Size(RailBand.toPx(), size.height))
                        }
                    }.heightIn(min = 68.dp).padding(start = RailInset, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RelayText("Flight tracking", 21, modifier = Modifier.weight(1f), weight = FontWeight.Bold)
                RelayText(if (j.tracking) "On" else "Off", 18, if (j.tracking) RelayGold else RelayAsh)
                Switch(checked = j.tracking, onCheckedChange = null)
            }
            RelayBend(top = false, connected = j.tracking)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RelayAirport(tight: Boolean, label: String, time: String, date: String, name: String, code: String, terminal: Int) {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(
        Modifier.fillMaxWidth().padding(top = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            RelayText(label, 16, RelayAsh)
            RelayText(time, if (tight) 34 else 42, weight = FontWeight.Black)
            RelayText(date, 17, RelayAsh)
        }
        Column(Modifier.weight(1f)) {
            RelayText(name, if (tight) 19 else 24, weight = FontWeight.Bold)
            RelayText("$code  ·  Terminal $terminal", 17, RelayAsh)
        }
    }
}

@Composable
private fun RelayBend(top: Boolean, connected: Boolean = true) {
    val signal = remember { Animatable(if (top || !connected) 0f else 1f) }
    val sweep = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(connected) {
        signal.animateTo(if (connected) 1f else 0f, sweep)
    }
    Canvas(Modifier.fillMaxWidth().height(50.dp)) {
        // The same quarter-turn brings the flight into view and carries its tracking signal out.
        scale(scaleX = 1f, scaleY = if (top) 1f else -1f) {
            val reach = RailInset.toPx()
            val band = RailBand.toPx()
            val progress = signal.value.coerceIn(0f, 1f)
            RelayRail.forEachIndexed { i, color ->
                val x = RailCenter.toPx() + (i - 1) * band
                val y = size.height - (reach - x)
                val turn = Path().apply {
                    moveTo(x, size.height)
                    cubicTo(x, size.height - (reach - x) * .552f, reach - (reach - x) * .552f, y, reach, y)
                    lineTo(size.width, y)
                }
                val stroke = Stroke(width = band)
                drawPath(turn, color.copy(alpha = .23f), style = stroke)
                clipRect(
                    left = if (top) size.width * (1f - progress) else 0f,
                    right = if (top) size.width else reach + (size.width - reach) * progress,
                ) {
                    drawPath(turn, color, style = stroke)
                }
            }
        }
    }
}
