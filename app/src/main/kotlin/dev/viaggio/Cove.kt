package dev.viaggio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.exp
import kotlin.math.sin

private val coveInk = Color(0xFF061F50)
private val coveSea = Color(0xFF0D339B)
private val coveMist = Color(0xFFEDF3FF)
private val coveSand = Color(0xFFFFF6E4)
private val coveFoam = Color(0xFFA0F4EE)
private val coveFlare = Color(0xFFDAFF86)
private val coveType = FontFamily(Font(R.font.cove_bricolage))

val Cove = Study(
    name = "Cove",
    family = Family.Organic,
    idea = "An ultramarine tide lifts the new gate into reach.",
    colors = lightColorScheme(
        primary = coveSea, onPrimary = coveSand,
        primaryContainer = Color(0xFFD1E1FF), onPrimaryContainer = coveInk,
        inversePrimary = Color(0xFFAAC6FF),
        secondary = Color(0xFF006865), onSecondary = Color.White,
        secondaryContainer = coveFoam, onSecondaryContainer = coveInk,
        tertiary = Color(0xFF466000), onTertiary = Color.White,
        tertiaryContainer = coveFlare, onTertiaryContainer = coveInk,
        background = coveMist, onBackground = coveInk,
        surface = coveMist, onSurface = coveInk,
        surfaceVariant = Color(0xFFDAE5FB), onSurfaceVariant = Color(0xFF405478),
        surfaceBright = Color(0xFFF8FBFF), surfaceDim = Color(0xFFC7D5F2),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF4F8FF),
        surfaceContainer = Color(0xFFE2EDFF), surfaceContainerHigh = Color(0xFFD9E7FF),
        surfaceContainerHighest = Color(0xFFCFDFFC),
        inverseSurface = coveInk, inverseOnSurface = coveMist,
        outline = Color(0xFF63769A), outlineVariant = Color(0xFFB6C6E4),
    ),
    display = coveType,
    art = R.drawable.cove,
    trip = { BoxWithConstraints(Modifier.fillMaxSize()) { CoveTrip(it, compactHeight, maxHeight < 450.dp) } },
    flight = { BoxWithConstraints(Modifier.fillMaxSize()) { CoveFlight(it, maxHeight < 450.dp) } },
)

@Composable
private fun CoveTrip(j: Journey, short: Boolean, low: Boolean) {
    val flightInput = remember { MutableInteractionSource() }
    val pressed by flightInput.collectIsPressedAsState()
    Column(Modifier.fillMaxSize().background(coveMist).verticalScroll(rememberScrollState())) {
        Column(Modifier.background(coveSea)) {
            CovePrint(short = short, low = low)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Tokyo", color = coveSand, fontFamily = coveType,
                        style = TextStyle(lineHeight = 1.em, letterSpacing = (-0.035).em),
                        maxLines = 1, autoSize = TextAutoSize.StepBased(30.sp, if (low) 36.sp else if (short) 54.sp else 86.sp, 2.sp),
                    )
                    Text("Japan  ·  14–21 May 2027", color = coveMist, style = MaterialTheme.typography.titleMedium)
                }
                IconButton(
                    onClick = j.share,
                    modifier = Modifier.size(54.dp).background(coveSand, CircleShape),
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share trip", tint = coveSea)
                }
            }
            Spacer(Modifier.height(if (short) 4.dp else 12.dp))
        }
        Column(
            Modifier.fillMaxWidth().coveShore().padding(horizontal = 14.dp)
                .testTag("openFlight").clip(RoundedCornerShape(28.dp))
                .clickable(
                    interactionSource = flightInput, indication = ripple(color = coveFoam),
                    role = Role.Button, onClickLabel = "Open flight details", onClick = j.openFlight,
                ).padding(vertical = if (low) 4.dp else 10.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("ANA NH 208", Modifier.weight(1f), coveSand, style = MaterialTheme.typography.titleMedium,
                    maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 16.sp))
                Text(
                    "Boarding 13:35", Modifier.fillMaxWidth(.56f), color = coveFlare, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End, maxLines = 1, lineHeight = 1.15.em,
                    autoSize = TextAutoSize.StepBased(13.sp, if (low) 22.sp else 26.sp),
                )
            }
            CoveRoute(inverted = true, low = low)
            Spacer(Modifier.height(if (short) 2.dp else 8.dp))
            Row(
                Modifier.fillMaxWidth().coveTide(coveFlare, flightPressed = pressed).heightIn(min = if (low) 82.dp else 96.dp)
                    .padding(horizontal = if (short) 16.dp else 22.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "B24", Modifier.weight(.85f).gateTransition().background(coveFlare, RoundedCornerShape(8.dp)),
                    color = coveInk, fontFamily = coveType, textAlign = TextAlign.Center,
                    maxLines = 1, autoSize = TextAutoSize.StepBased(26.sp, 52.sp), lineHeight = 1.em,
                )
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text("Gate changed", color = coveInk, style = MaterialTheme.typography.titleMedium,
                        autoSize = TextAutoSize.StepBased(12.sp, 16.sp), maxLines = 2)
                    Text("Was B12", color = coveInk, style = MaterialTheme.typography.bodyMedium)
                }
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForward, null, tint = coveFlare,
                    modifier = Modifier.size(40.dp).background(coveInk, CircleShape).padding(8.dp),
                )
            }
        }
        Text(
            "Next stops", Modifier.padding(start = 22.dp, top = 14.dp, bottom = 6.dp),
            color = coveInk, fontFamily = coveType, fontSize = 32.sp, lineHeight = 36.sp,
        )
        j.plans.forEach { plan ->
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { j.openPlan(plan) }
                    .padding(horizontal = 22.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column {
                    Text(plan.time, color = coveSea, fontSize = 22.sp, fontFamily = coveType)
                    Text(plan.date, color = coveInk, style = MaterialTheme.typography.bodySmall)
                }
                val icon = when (plan.kind) {
                    Kind.Flight -> Icons.Rounded.Flight
                    Kind.Train -> Icons.Rounded.Train
                    Kind.Hotel -> Icons.Rounded.Bed
                    Kind.Parking -> Icons.Rounded.LocalParking
                }
                Icon(icon, null, tint = coveSea)
                Column(Modifier.weight(1f)) {
                    Text(plan.title, color = coveInk, style = MaterialTheme.typography.titleMedium)
                    if (plan.detail.isNotBlank()) {
                        Text(plan.detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = coveSea)
            }
        }
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun CoveFlight(j: Journey, low: Boolean) {
    Column(Modifier.fillMaxSize().background(coveMist).verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().background(coveSea)) {
            Row(
                Modifier.fillMaxWidth().padding(start = if (j.paired) 22.dp else 6.dp, end = 22.dp, top = if (low) 0.dp else 8.dp)
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!j.paired) {
                    IconButton(onClick = j.back) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Navigate up", tint = coveSand)
                    }
                }
                Text("ANA NH 208", Modifier.weight(1f), color = coveSand, fontFamily = coveType,
                    maxLines = 1, autoSize = TextAutoSize.StepBased(14.sp, 24.sp))
                Icon(Icons.Rounded.Check, null, tint = coveFoam, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("On time", color = coveFoam, style = MaterialTheme.typography.labelLarge)
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = if (low) 2.dp else 12.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Gate changed", color = coveFlare, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "B24", Modifier.gateTransition().background(coveSea, RoundedCornerShape(12.dp)),
                        color = coveFlare, fontFamily = coveType,
                        style = TextStyle(lineHeight = 1.em),
                        maxLines = 1, autoSize = TextAutoSize.StepBased(32.sp, if (low) 76.sp else 118.sp, 2.sp),
                    )
                    Text("Terminal 1  ·  Was B12", color = coveSand, style = MaterialTheme.typography.bodyMedium)
                }
                Column {
                    Text("Boarding", color = coveFoam, style = MaterialTheme.typography.labelLarge)
                    Text("13:35", color = coveFoam, fontFamily = coveType, fontSize = 34.sp, lineHeight = 36.sp)
                    Spacer(Modifier.height(if (low) 4.dp else 10.dp))
                    Text("Seat", color = coveFoam, style = MaterialTheme.typography.labelLarge)
                    Text("18A", color = coveSand, fontFamily = coveType, fontSize = 26.sp, lineHeight = 28.sp)
                }
            }
        }
        CovePrint(panorama = true, low = low)
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = if (low) 4.dp else 8.dp).fillMaxWidth().testTag("track")
                .clip(RoundedCornerShape(24.dp)).coveTide(coveSand, tracking = j.tracking)
                .toggleable(
                    value = j.tracking, interactionSource = null, indication = ripple(color = coveSea),
                    role = Role.Switch, onValueChange = { j.toggleTracking() },
                ).padding(horizontal = 24.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Flight tracking", Modifier.weight(1f), color = coveInk, style = MaterialTheme.typography.titleMedium)
            Text(if (j.tracking) "On" else "Off", color = coveSea, style = MaterialTheme.typography.labelLarge)
            Switch(checked = j.tracking, onCheckedChange = null)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
            CoveRoute(inverted = false)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Milan Malpensa", color = coveInk, style = MaterialTheme.typography.titleMedium)
                    Text("Fri 14 May", color = coveInk, style = MaterialTheme.typography.bodyMedium)
                    Text("Terminal 1", color = coveInk, style = MaterialTheme.typography.bodyMedium)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Text("Tokyo Haneda", color = coveInk, style = MaterialTheme.typography.titleMedium)
                    Text("Sat 15 May", color = coveInk, style = MaterialTheme.typography.bodyMedium)
                    Text("Terminal 3", color = coveInk, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(
                "12h 50m  ·  Local times  ·  13:25 in Milan", modifier = Modifier.padding(horizontal = 10.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                "Boeing 787-9  ·  Economy", modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                color = coveInk, style = MaterialTheme.typography.titleMedium,
            )
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun CoveRoute(inverted: Boolean, low: Boolean = false) {
    val ink = if (inverted) coveSand else coveSea
    val trail = if (inverted) coveFoam else coveInk
    val code = TextStyle(fontFamily = coveType, color = ink, lineHeight = 1.1.em)
    val codeSize = TextAutoSize.StepBased(20.sp, if (low) 32.sp else 46.sp)
    val time = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = ink)
    Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("MXP", Modifier.weight(1f), style = code, autoSize = codeSize, maxLines = 1)
            Box(Modifier.weight(1f).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxWidth().height(38.dp)) {
                    val w = size.width
                    val h = size.height
                    val path = Path().apply {
                        moveTo(0f, h * 0.8f)
                        cubicTo(w * 0.2f, h * 0.16f, w * 0.73f, h * 0.2f, w, h * 0.8f)
                    }
                    drawPath(path, trail, style = Stroke(1.5.dp.toPx()))
                    drawCircle(trail, 3.dp.toPx(), Offset(0f, h * 0.8f))
                    drawCircle(trail, 3.dp.toPx(), Offset(w, h * 0.8f))
                }
                Icon(
                    Icons.Rounded.Flight, null, tint = trail,
                    modifier = Modifier.padding(bottom = 10.dp).size(26.dp).rotate(90f),
                )
            }
            Text("HND", Modifier.weight(1f), style = code, autoSize = codeSize, maxLines = 1,
                textAlign = TextAlign.End)
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Departs 14:15", Modifier.weight(1f), style = time,
                maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 17.sp))
            Text("Nonstop", color = trail, style = MaterialTheme.typography.labelLarge)
            Text("10:05 +1", Modifier.weight(1f), style = time, textAlign = TextAlign.End,
                maxLines = 1, autoSize = TextAutoSize.StepBased(12.sp, 17.sp))
        }
    }
}

@Composable
private fun CovePrint(panorama: Boolean = false, short: Boolean = false, low: Boolean = false) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val height = when {
            low -> 68.dp
            panorama -> (maxWidth * .41f).coerceAtMost(200.dp)
            short -> (maxWidth * .36f).coerceAtMost(138.dp)
            LocalDensity.current.fontScale > 1.1f -> (maxWidth * .52f).coerceAtMost(234.dp)
            else -> (maxWidth * .62f).coerceAtMost(290.dp)
        }
        Image(
            painterResource(R.drawable.cove), null,
            modifier = Modifier.fillMaxWidth().height(height).drawWithCache {
                val w = size.width
                val h = size.height
                val rim = Path().apply {
                    moveTo(0f, h * .88f)
                    cubicTo(w * .30f, h * .68f, w * .47f, h * 1.13f, w, h * .83f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                val crest = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * .15f)
                    cubicTo(w * .51f, -h * .14f, w * .39f, .34f * h, 0f, .12f * h)
                    close()
                }
                onDrawWithContent {
                    drawContent()
                    if (panorama) drawPath(crest, coveSea)
                    drawPath(rim, if (panorama) coveMist else coveSea)
                }
            },
            contentScale = ContentScale.Crop,
            alignment = if (panorama || low) Alignment.Center else Alignment.TopCenter,
        )
    }
}

// The flight and the shore share a continuous block of ink. The gate straddles the waterline.
private fun Modifier.coveShore() = drawWithCache {
    val w = size.width
    val y = size.height - 63.dp.toPx()
    val swell = 28.dp.toPx()
    val water = Path().apply {
        moveTo(0f, 0f)
        lineTo(w, 0f)
        lineTo(w, y - swell)
        cubicTo(.72f * w, y + swell, .26f * w, y - swell, 0f, y + swell)
        close()
    }
    onDrawBehind { drawPath(water, coveSea) }
}

// Squeeze the two banks around the press, displacing the adjacent water outwards.
@Composable
private fun Modifier.coveTide(color: Color, flightPressed: Boolean = false, tracking: Boolean = false): Modifier {
    var finger by remember { mutableFloatStateOf(0f) }
    var pressed by remember { mutableStateOf(false) }
    val pressure = animateFloatAsState(
        if (pressed) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "Tidal squeeze",
    )
    val lift = animateFloatAsState(
        if (flightPressed) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "Lift gate crest",
    )
    val tide = animateFloatAsState(
        if (tracking) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "Tracking tide",
    )
    return pointerInput(Unit) {
        awaitEachGesture {
            finger = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).position.x
            pressed = true
            try {
                waitForUpOrCancellation(pass = PointerEventPass.Initial)
            } finally {
                pressed = false
            }
        }
    }.drawWithCache {
        val w = size.width
        val h = size.height
        val bank = Path()
        val foam = Path()
        val lip = 6.dp.toPx()
        val radius = 30.dp.toPx().coerceAtMost(w / 2)
        val reach = 52.dp.toPx()
        onDrawBehind {
            val x0 = finger.coerceIn(radius, w - radius)
            val depth = pressure.value * lip * 1.65f
            val phase = lift.value * 3.14159f
            fun wave(x: Float): Float {
                val d = (x - x0) / reach
                return depth * (1f - 2f * d * d) * exp(-d * d)
            }
            bank.reset()
            val crest = lip * .85f * sin(phase)
            val left = wave(radius)
            val right = wave(w - radius)
            bank.moveTo(radius, lip + left - crest)
            for (i in 1..64) {
                val t = i / 64f
                val x = radius + (w - 2f * radius) * t
                bank.lineTo(x, lip * (1f - .85f * sin(t * 6.283f + phase)) + wave(x))
            }
            bank.cubicTo(w + lip, lip + right - crest, w + lip, h - lip - right - crest, w - radius, h - lip - right - crest)
            for (i in 63 downTo 0) {
                val t = i / 64f
                val x = radius + (w - 2f * radius) * t
                bank.lineTo(x, h - lip * (1f + .85f * sin(t * 6.283f + phase)) - wave(x))
            }
            bank.cubicTo(-lip, h - lip - left - crest, -lip, lip + left - crest, radius, lip + left - crest)
            bank.close()
            // The switch sends a single curling front across the strip; the text stays still.
            val fill = tide.value.coerceIn(0f, 1f)
            drawPath(bank, if (fill == 1f) coveFoam else color)
            if (fill > 0f && fill < 1f) {
                val x = w + h - (w + 2f * h) * fill
                foam.reset()
                foam.moveTo(w, 0f)
                foam.lineTo(x, 0f)
                foam.cubicTo(x - h, h * .35f, x + h, h * .65f, x, h)
                foam.lineTo(w, h)
                foam.close()
                clipPath(bank) { drawPath(foam, coveFoam) }
            }
        }
    }
}
