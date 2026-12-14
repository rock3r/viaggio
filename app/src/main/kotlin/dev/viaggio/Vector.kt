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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.rounded.DirectionsRailway
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val VCarbon = Color(0xFF151413)
private val VPaper = Color(0xFFFFEBD0)
private val VMuted = Color(0xFFCFC1B2)
private val VFlame = Color(0xFFFF602C)
private val VSun = Color(0xFFFFAB40)
private val VRule = Color(0xFF494139)
private val VType = FontFamily(
    Font(R.font.vector_500, FontWeight.Medium),
    Font(R.font.vector_700, FontWeight.Bold),
    Font(R.font.vector_black_italic, FontWeight.Black, FontStyle.Italic),
)

val Vector = Study(
    name = "Vector",
    family = Family.Retro,
    idea = "A jet livery cuts across the timetable to flag a new gate.",
    colors = darkColorScheme(
        primary = VFlame, onPrimary = VCarbon,
        primaryContainer = Color(0xFF803218), onPrimaryContainer = VPaper,
        secondary = VSun, onSecondary = VCarbon,
        secondaryContainer = VFlame, onSecondaryContainer = VCarbon,
        tertiary = VPaper, onTertiary = VCarbon,
        tertiaryContainer = Color(0xFF594126), onTertiaryContainer = VPaper,
        background = VCarbon, onBackground = VPaper,
        surface = VCarbon, onSurface = VPaper,
        surfaceVariant = Color(0xFF3B332D), onSurfaceVariant = VMuted,
        surfaceDim = VCarbon, surfaceBright = Color(0xFF453D36),
        surfaceContainerLowest = Color(0xFF0E0D0C), surfaceContainerLow = Color(0xFF1D1B19),
        surfaceContainer = Color(0xFF24211E), surfaceContainerHigh = Color(0xFF2D2824),
        surfaceContainerHighest = Color(0xFF38322C), surfaceTint = VFlame,
        outline = Color(0xFFA99B8F), outlineVariant = VRule,
        inverseSurface = VPaper, inverseOnSurface = VCarbon, inversePrimary = Color(0xFF9C3000),
        error = Color(0xFFFFB4A6), onError = Color(0xFF561005),
        errorContainer = Color(0xFF792115), onErrorContainer = Color(0xFFFFDFD7),
    ),
    display = VType,
    art = R.drawable.vector,
    trip = { VectorTrip(it) },
    flight = { VectorFlight(it) },
)

@Composable
private fun VectorText(
    text: String,
    size: Int,
    color: Color = VPaper,
    modifier: Modifier = Modifier,
    bold: Boolean = false,
) {
    Text(
        text, modifier, color, fontFamily = VType, fontSize = size.sp,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
        letterSpacing = 0.sp, lineHeight = (size + 5).sp,
    )
}

@Composable
private fun VectorDisplay(text: String, size: Int, color: Color = VPaper) {
    Text(
        text, color = color, fontFamily = VType, fontWeight = FontWeight.Black,
        fontStyle = FontStyle.Italic, fontSize = size.sp, letterSpacing = (-0.04).em,
        lineHeight = size.sp,
    )
}

@Composable
private fun VectorWordmark(text: String, size: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        VectorDisplay(text, size)
        Spacer(Modifier.width(12.dp))
        Canvas(Modifier.size(width = 52.dp, height = 39.dp)) {
            val height = this.size.height
            listOf(VFlame, VSun, VPaper).forEachIndexed { index, color ->
                val x = index * 13.dp.toPx()
                val blade = Path().apply {
                    moveTo(x + 14.dp.toPx(), 0f)
                    lineTo(x + 24.dp.toPx(), 0f)
                    lineTo(x + 10.dp.toPx(), height)
                    lineTo(x, height)
                    close()
                }
                drawPath(blade, color)
            }
        }
    }
}

@Composable
private fun VectorTrip(j: Journey) {
    BoxWithConstraints(Modifier.fillMaxSize().background(VCarbon)) {
        val typeWidth = maxWidth / LocalDensity.current.fontScale
        val compact = typeWidth < 365.dp
        val shallow = maxHeight < 440.dp
        val posterFraction = if (compactHeight) 0.30f else 0.36f
        val posterHeight = minOf(maxWidth * (504f / 760f), maxHeight * posterFraction, 320.dp)
        val interaction = remember { MutableInteractionSource() }
        val pressing by interaction.collectIsPressedAsState()

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                VectorWordmark("Tokyo", when {
                    shallow -> 48
                    compact -> 52
                    typeWidth < 380.dp -> 66
                    else -> 81
                })
                IconButton(onClick = j.share, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Share, contentDescription = "Share trip", tint = VPaper)
                }
            }
            VectorText("Japan   /   14–21 May 2027", 16, modifier = Modifier.padding(start = 21.dp, bottom = 12.dp))

            Column(
                Modifier.fillMaxWidth().testTag("openFlight").clickable(
                    interactionSource = interaction, indication = LocalIndication.current,
                    role = Role.Button, onClickLabel = "Open flight details", onClick = j.openFlight,
                ),
            ) {
                Image(
                    painterResource(R.drawable.vector), contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(posterHeight),
                    contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
                )
                VectorGate(compact, pressing)
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VectorText("ANA NH 208", 19, modifier = Modifier.weight(1f), bold = true)
                    VectorText("Flight details", 15, VSun, bold = true)
                    Spacer(Modifier.width(7.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, Modifier.size(20.dp), VSun)
                }
                VectorRoute(compact, detailed = false)
            }
            j.plans.forEach { plan ->
                HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = VRule)
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { j.openPlan(plan) }
                        .heightIn(min = 80.dp).padding(horizontal = 20.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    val icon = when (plan.kind) {
                        Kind.Train -> Icons.Rounded.DirectionsRailway
                        Kind.Hotel -> Icons.Rounded.Hotel
                        Kind.Parking -> Icons.Rounded.LocalParking
                        Kind.Flight -> Icons.Rounded.FlightTakeoff
                    }
                    Icon(icon, plan.kind.name, Modifier.size(27.dp), VSun)
                    Column(Modifier.weight(1f)) {
                        VectorText(plan.title, 19, bold = true)
                        VectorText("${plan.date}   /   ${plan.time}", 16, VMuted)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = VPaper)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun VectorGate(compact: Boolean, engaged: Boolean) {
    val wing by animateFloatAsState(
        targetValue = if (engaged) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), label = "Livery spread",
    )
    Row(
        Modifier.fillMaxWidth().gateTransition().background(VCarbon).drawBehind {
            // Fan the livery upright on pressure, keeping the two readouts still.
            val shoulder = size.width * .56f + 7.dp.toPx() * wing
            val slant = (if (compact) 18.dp else 25.dp).toPx() * (1f - wing)
            val band = (if (compact) 7.dp else 9.dp).toPx() + 3.dp.toPx() * wing
            listOf(VPaper, VSun, VFlame).forEachIndexed { i, color ->
                val edge = shoulder + (2 - i) * band
                drawPath(Path().apply {
                    moveTo(0f, 0f)
                    lineTo(edge + slant, 0f)
                    lineTo(edge, size.height)
                    lineTo(0f, size.height)
                    close()
                }, color)
            }
        }.padding(horizontal = if (compact) 14.dp else 18.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            VectorText("Gate changed", 17, VCarbon, bold = true)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                VectorDisplay("B24", if (compact) 37 else 50, VCarbon)
                RetroFormerGate(VType, VCarbon, 14)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            VectorText("Boarding", if (compact) 15 else 16, VPaper, bold = true)
            VectorDisplay("13:35", if (compact) 29 else 37, VSun)
        }
    }
}

@Composable
private fun VectorRoute(compact: Boolean, detailed: Boolean) {
    val codeSize = if (compact) 35 else 47
    val crossing = remember { Animatable(if (detailed) 0f else 1f) }
    val flightSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(detailed) {
        if (detailed) crossing.animateTo(1f, flightSpec)
    }
    Column(Modifier.padding(horizontal = 20.dp, vertical = if (detailed) 22.dp else 14.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            VectorDisplay("MXP", codeSize)
            Canvas(Modifier.weight(1f).padding(horizontal = 12.dp).height(32.dp)) {
                val jet = minOf(size.height, size.width)
                val mid = size.height / 2
                val tail = (size.width - jet) * crossing.value.coerceIn(0f, 1f)
                val stripe = 3.dp.toPx()
                listOf(VPaper, VSun, VFlame).forEachIndexed { index, color ->
                    drawRect(color, Offset(0f, mid + (index - 1.5f) * stripe), Size(tail, stripe))
                }
                val plane = Path().apply {
                    moveTo(tail, mid + jet * .2f)
                    lineTo(tail + jet * .06f, mid)
                    lineTo(tail, mid - jet * .2f)
                    lineTo(tail + jet * .08f, mid - jet * .2f)
                    lineTo(tail + jet * .2f, mid - jet * .07f)
                    lineTo(tail + jet * .45f, mid - jet * .07f)
                    lineTo(tail + jet * .29f, mid - jet * .48f)
                    lineTo(tail + jet * .41f, mid - jet * .48f)
                    lineTo(tail + jet * .72f, mid - jet * .07f)
                    cubicTo(tail + jet * 1.1f, mid - jet * .09f, tail + jet * 1.1f, mid + jet * .09f, tail + jet * .72f, mid + jet * .07f)
                    lineTo(tail + jet * .41f, mid + jet * .48f)
                    lineTo(tail + jet * .29f, mid + jet * .48f)
                    lineTo(tail + jet * .45f, mid + jet * .07f)
                    lineTo(tail + jet * .2f, mid + jet * .07f)
                    lineTo(tail + jet * .08f, mid + jet * .2f)
                    close()
                }
                drawPath(plane, VPaper)
            }
            VectorDisplay("HND", codeSize)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            VectorText("Departs", 15, VMuted)
            VectorText("Arrives", 15, VMuted)
        }
        if (detailed) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    VectorText("14:15", 28, bold = true)
                    VectorText("Fri 14 May", 16)
                    Spacer(Modifier.height(12.dp))
                    VectorText("Milan Malpensa", 16, bold = true)
                    VectorText("Terminal 1", 16, VMuted)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    VectorText("10:05", 28, bold = true)
                    VectorText("Sat 15 May", 16)
                    Spacer(Modifier.height(12.dp))
                    VectorText("Tokyo Haneda", 16, bold = true)
                    VectorText("Terminal 3", 16, VMuted)
                }
            }
            Spacer(Modifier.height(18.dp))
            VectorText("Nonstop   /   12h 50m   /   Local times", 15, VMuted)
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                VectorText("14:15  ·  14 May", 16, bold = true)
                VectorText("10:05  ·  15 May", 16, bold = true)
            }
        }
    }
}

@Composable
private fun VectorFlight(j: Journey) {
    BoxWithConstraints(Modifier.fillMaxSize().background(VCarbon)) {
        val typeWidth = maxWidth / LocalDensity.current.fontScale
        val shallow = maxHeight < 440.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth().padding(start = if (j.paired) 20.dp else 6.dp, end = 20.dp)
                    .heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!j.paired) {
                    IconButton(j.back, Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = VPaper)
                    }
                    Spacer(Modifier.width(6.dp))
                }
                VectorText("ANA", 20, modifier = Modifier.weight(1f), bold = true)
                VectorText("On time", 18, VSun, bold = true)
            }
            Column(Modifier.padding(start = 17.dp, bottom = if (shallow) 8.dp else 20.dp)) {
                VectorWordmark("NH 208", when {
                    shallow -> 48
                    typeWidth < 320.dp -> 50
                    typeWidth < 380.dp -> 68
                    else -> 82
                })
            }
            VectorGate(typeWidth < 365.dp, j.tracking)
            VectorRoute(typeWidth < 365.dp, detailed = true)
            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = VRule)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    VectorText("Seat", 15, VMuted)
                    VectorText("18A", 18, bold = true)
                }
                Column {
                    VectorText("Cabin", 15, VMuted)
                    VectorText("Economy", 18, bold = true)
                }
                Column(horizontalAlignment = Alignment.End) {
                    VectorText("Aircraft", 15, VMuted)
                    VectorText("Boeing 787-9", 18, bold = true)
                }
            }
            Row(
                Modifier.fillMaxWidth().testTag("track").background(MaterialTheme.colorScheme.surfaceContainer)
                    .toggleable(value = j.tracking, role = Role.Switch, onValueChange = { j.toggleTracking() })
                    .padding(horizontal = 20.dp, vertical = 15.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                VectorText("Flight tracking", 19, modifier = Modifier.weight(1f), bold = true)
                VectorText(if (j.tracking) "On" else "Off", 17, if (j.tracking) VFlame else VMuted, bold = true)
                Switch(checked = j.tracking, onCheckedChange = null)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}
