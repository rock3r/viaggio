package dev.viaggio

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

private val bloomPine = Color(0xFF083D29)
private val bloomShadow = Color(0xFF052B22)
private val bloomPaper = Color(0xFFFFF1D8)
private val bloomLime = Color(0xFFD4EB81)
private val bloomPersimmon = Color(0xFFC33219)
private val bloomSage = Color(0xFFCBDEBE)
private val bloomType = FontFamily(Font(R.font.bloom_caprasimo))

val Bloom = Study(
    name = "Bloom",
    family = Family.Organic,
    idea = "A paper garden where the new gate blooms beside the route.",
    colors = darkColorScheme(
        primary = bloomLime, onPrimary = bloomShadow,
        primaryContainer = Color(0xFF435F22), onPrimaryContainer = Color(0xFFE6F9B4),
        inversePrimary = Color(0xFF415D0E),
        secondary = bloomSage, onSecondary = bloomShadow,
        secondaryContainer = bloomLime, onSecondaryContainer = bloomShadow,
        tertiary = Color(0xFFFFB297), onTertiary = Color(0xFF581802),
        tertiaryContainer = bloomPersimmon, onTertiaryContainer = bloomPaper,
        background = bloomPine, onBackground = bloomPaper,
        surface = bloomPine, onSurface = bloomPaper,
        surfaceVariant = Color(0xFF24543A), onSurfaceVariant = bloomSage,
        surfaceBright = Color(0xFF316349), surfaceDim = bloomShadow,
        surfaceContainerLowest = Color(0xFF04251B), surfaceContainerLow = Color(0xFF093523),
        surfaceContainer = Color(0xFF10452F), surfaceContainerHigh = Color(0xFF194F37),
        surfaceContainerHighest = Color(0xFF29593F),
        inverseSurface = bloomPaper, inverseOnSurface = bloomShadow,
        outline = Color(0xFF8BAB91), outlineVariant = Color(0xFF50745C),
    ),
    display = bloomType,
    art = R.drawable.bloom,
    trip = { BloomTrip(it) },
    flight = { BloomFlight(it) },
)

@Composable
private fun BloomTrip(j: Journey) {
    val flightInput = remember { MutableInteractionSource() }
    val pressed by flightInput.collectIsPressedAsState()
    BoxWithConstraints(Modifier.fillMaxSize().background(bloomPine)) {
        val short = compactHeight
        val low = maxHeight < 450.dp
        val gardenHeight = when {
            low -> maxHeight * .17f
            short -> maxHeight * .25f
            else -> (maxWidth * .57f).coerceAtMost(286.dp)
        }
        val diameter = (maxWidth * .43f).coerceIn(136.dp, if (low) 138.dp else 194.dp)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth().background(bloomPaper)
                    .padding(horizontal = 22.dp, vertical = if (short) 6.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Tokyo", color = bloomPine, fontFamily = bloomType, maxLines = 1,
                        autoSize = TextAutoSize.StepBased(30.sp, if (low) 34.sp else if (short) 54.sp else 76.sp, 2.sp),
                        style = TextStyle(letterSpacing = (-.035).em, lineHeight = 1.08.em),
                    )
                    Text("Japan  ·  14–21 May 2027", color = bloomPine, style = MaterialTheme.typography.titleMedium)
                }
                IconButton(onClick = j.share, modifier = Modifier.size(58.dp).bloomPetals(bloomPine)) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share trip", tint = bloomPaper)
                }
            }
            Box(
                Modifier.fillMaxWidth().height(gardenHeight).drawWithCache {
                    val w = size.width
                    val h = size.height
                    val paper = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, .38f * h)
                        cubicTo(.71f * w, .66f * h, .25f * w, .24f * h, 0f, .65f * h)
                        close()
                    }
                    onDrawBehind { drawPath(paper, bloomPaper) }
                }.padding(horizontal = 14.dp),
            ) {
                Image(
                    painterResource(R.drawable.bloom), null, Modifier.fillMaxSize().clip(bloomCanopy),
                    contentScale = ContentScale.Crop,
                    alignment = if (short) BiasAlignment(0f, -.55f) else Alignment.Center,
                )
            }
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp).testTag("openFlight")
                    .clip(RoundedCornerShape(32.dp)).clickable(
                        interactionSource = flightInput, indication = ripple(color = bloomLime),
                        role = Role.Button, onClickLabel = "Open flight details", onClick = j.openFlight,
                    ).padding(horizontal = 8.dp, vertical = if (low) 4.dp else 10.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 4.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.FlightTakeoff, null, Modifier.size(28.dp), tint = bloomLime)
                    Column(Modifier.weight(1.35f)) {
                        Text("ANA NH 208", color = bloomPaper, fontWeight = FontWeight.Bold, maxLines = 1,
                            autoSize = TextAutoSize.StepBased(12.sp, 22.sp), lineHeight = 1.15.em)
                        Text("On time", color = bloomLime, style = MaterialTheme.typography.labelLarge)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Boarding", color = bloomLime, style = MaterialTheme.typography.titleSmall)
                        Text("13:35", color = bloomLime, fontWeight = FontWeight.Bold, maxLines = 1,
                            autoSize = TextAutoSize.StepBased(17.sp, if (low) 25.sp else 30.sp), lineHeight = 1.1.em)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(26.dp), tint = bloomPaper)
                }
                Row(Modifier.fillMaxWidth().padding(top = if (low) 2.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).padding(end = 6.dp).bloomStem().padding(start = 22.dp)) {
                        BloomStop("14:15", "MXP", if (short) "Milan · 14 May" else "Milan · Fri 14 May")
                        Spacer(Modifier.height(if (low) 14.dp else 26.dp))
                        BloomStop("10:05", "HND", if (short) "Tokyo · 15 May" else "Tokyo · Sat 15 May")
                    }
                    BloomGate(diameter, interactive = true, unfurl = pressed)
                }
            }
            Text(
                "Other plans", modifier = Modifier.padding(start = 22.dp, top = 12.dp, bottom = 6.dp),
                color = bloomPaper, fontFamily = bloomType, fontSize = 26.sp, lineHeight = 32.sp,
            )
            j.plans.forEach { plan ->
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { j.openPlan(plan) }
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val icon = when (plan.kind) {
                        Kind.Flight -> Icons.Rounded.FlightTakeoff
                        Kind.Train -> Icons.Rounded.Train
                        Kind.Hotel -> Icons.Rounded.Bed
                        Kind.Parking -> Icons.Rounded.LocalParking
                    }
                    Icon(icon, null, Modifier.size(24.dp), tint = bloomLime)
                    Column(Modifier.weight(1f)) {
                        Text(plan.title, color = bloomPaper, style = MaterialTheme.typography.titleMedium)
                        if (plan.detail.isNotBlank()) {
                            Text(plan.detail, color = bloomSage, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(plan.time, color = bloomPaper, style = MaterialTheme.typography.titleMedium)
                        Text(plan.date, color = bloomSage, style = MaterialTheme.typography.labelMedium)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = bloomSage)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BloomFlight(j: Journey) {
    BoxWithConstraints(Modifier.fillMaxSize().background(bloomPine)) {
        val low = maxHeight < 450.dp
        val diameter = if (low) 146.dp else (maxWidth * .53f).coerceIn(180.dp, 232.dp)
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Row(
                Modifier.fillMaxWidth().padding(start = if (j.paired) 22.dp else 6.dp, end = 22.dp, top = if (low) 0.dp else 8.dp)
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!j.paired) {
                    IconButton(onClick = j.back) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Navigate up", tint = bloomPaper)
                    }
                }
                Text("ANA NH 208", Modifier.weight(1f), color = bloomPaper, fontWeight = FontWeight.Bold,
                    maxLines = 1, autoSize = TextAutoSize.StepBased(14.sp, 22.sp))
                Text("On time", color = bloomLime, style = MaterialTheme.typography.titleSmall)
            }
            Box(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = if (low) 2.dp else 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painterResource(R.drawable.bloom), null,
                    Modifier.fillMaxWidth().height(diameter * .82f).clip(bloomCanopy),
                    contentScale = ContentScale.Crop,
                )
                BloomGate(diameter, interactive = false, unfurl = j.tracking)
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = if (low) 2.dp else 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                listOf("Boarding" to "13:35", "Terminal" to "1", "Seat" to "18A").forEach { (label, value) ->
                    val boarding = label == "Boarding"
                    Column(Modifier.weight(if (boarding) 1.25f else 1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(label, color = bloomSage, style = MaterialTheme.typography.labelLarge)
                        Text(value, color = if (boarding) bloomLime else bloomPaper, fontWeight = FontWeight.Bold,
                            maxLines = 1, autoSize = TextAutoSize.StepBased(16.sp, if (boarding) 28.sp else 24.sp),
                            lineHeight = 1.15.em)
                    }
                }
            }
            Row(
                Modifier.padding(horizontal = 18.dp, vertical = if (low) 4.dp else 12.dp).fillMaxWidth().testTag("track")
                    .clip(RoundedCornerShape(38.dp, 12.dp, 38.dp, 12.dp))
                    .background(if (j.tracking) bloomLime else bloomPaper)
                    .toggleable(value = j.tracking, role = Role.Switch) { j.toggleTracking() }
                    .padding(start = 10.dp, end = 20.dp).padding(vertical = if (low) 4.dp else 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(50.dp).bloomPetals(bloomPine, open = j.tracking),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (j.tracking) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                        null, tint = bloomPaper,
                    )
                }
                Text("Track flight", Modifier.weight(1f), color = bloomShadow, style = MaterialTheme.typography.titleMedium)
                Text(if (j.tracking) "On" else "Off", color = bloomShadow, style = MaterialTheme.typography.labelLarge)
                Switch(
                    checked = j.tracking, onCheckedChange = null,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = bloomPine, checkedThumbColor = bloomPaper,
                        uncheckedTrackColor = bloomPaper, uncheckedThumbColor = bloomPine,
                        uncheckedBorderColor = bloomPine,
                    ),
                )
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp).bloomStem().padding(start = 26.dp)) {
                BloomStop("14:15", "MXP · Departs", "Milan Malpensa · Fri 14 May")
                Text(
                    "Nonstop  ·  12h 50m", Modifier.padding(vertical = 16.dp),
                    color = bloomLime, style = MaterialTheme.typography.labelLarge,
                )
                BloomStop("10:05", "HND · Arrives", "Tokyo Haneda · Sat 15 May")
                Text("Terminal 3", color = bloomSage, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                "Economy  ·  Boeing 787-9", Modifier.padding(start = 22.dp, top = 10.dp),
                color = bloomPaper, style = MaterialTheme.typography.titleMedium,
            )
            Text(
                "13:25 in Milan  ·  All times local", Modifier.padding(start = 22.dp, bottom = 28.dp),
                color = bloomSage, style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun BloomStop(time: String, code: String, detail: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            time, modifier = Modifier.weight(1f, fill = false), color = bloomPaper,
            fontWeight = FontWeight.Bold, maxLines = 1, autoSize = TextAutoSize.StepBased(14.sp, 23.sp, 1.sp),
            style = TextStyle(lineHeight = 1.12.em),
        )
        Text(code, color = bloomLime, style = MaterialTheme.typography.titleSmall)
    }
    Text(detail, color = bloomSage, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun BloomGate(diameter: Dp, interactive: Boolean, unfurl: Boolean) {
    val caption = TextStyle(color = bloomPaper, fontWeight = FontWeight.Bold, lineHeight = 1.2.em)
    val captionSize = TextAutoSize.StepBased(10.sp, if (interactive) 14.sp else 16.sp, 1.sp)
    Column(
        Modifier.width(diameter).heightIn(min = diameter)
            .gateTransition().bloomPetals(bloomPersimmon, interactive = interactive, unfurl = unfurl)
            .padding(horizontal = diameter * .15f, vertical = diameter * .13f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("Gate changed", style = caption, maxLines = 1, autoSize = captionSize)
        Text(
            "B24", color = bloomPaper, fontWeight = FontWeight.Black, maxLines = 1,
            style = TextStyle(lineHeight = 1.1.em, letterSpacing = (-.025).em),
            autoSize = TextAutoSize.StepBased(26.sp, if (interactive) 54.sp else 70.sp, 2.sp),
        )
        Text("Was B12", style = caption, maxLines = 1, autoSize = captionSize)
    }
}

private val bloomCanopy = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0f, .57f * h)
    cubicTo(0f, .31f * h, .09f * w, .11f * h, .25f * w, .14f * h)
    cubicTo(.32f * w, -.03f * h, .51f * w, -.03f * h, .57f * w, .08f * h)
    cubicTo(.79f * w, -.07f * h, w, .12f * h, w, .45f * h)
    cubicTo(w, .68f * h, .92f * w, .82f * h, .84f * w, .82f * h)
    cubicTo(.77f * w, .99f * h, .60f * w, 1.04f * h, .47f * w, .92f * h)
    cubicTo(.38f * w, 1.04f * h, .19f * w, .97f * h, .17f * w, .87f * h)
    cubicTo(.07f * w, .87f * h, 0f, .76f * h, 0f, .57f * h)
    close()
}

private fun Modifier.bloomStem() = drawWithCache {
    val h = size.height
    val x = 9.dp.toPx()
    val start = Offset(x, 17.dp.toPx())
    val end = Offset(x, h - 35.dp.toPx())
    val branch = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(-x, h * .42f, 2f * x, h * .55f, end.x, end.y)
    }
    val leaf = Path().apply {
        moveTo(x * .86f, h * .5f)
        quadraticTo(.1f * x, h * .49f, 0f, h * .5f - x * 1.4f)
        quadraticTo(1.1f * x, h * .5f - x, .86f * x, h * .5f)
    }
    onDrawBehind {
        drawPath(branch, bloomLime, style = Stroke(1.75.dp.toPx()))
        drawPath(leaf, bloomLime)
        drawCircle(bloomLime, 5.dp.toPx(), start)
        drawCircle(bloomLime, 4.dp.toPx(), end, style = Stroke(2.dp.toPx()))
    }
}

// Observe the finger without consuming it: the Material control still owns taps, focus and scroll cancellation.
@Composable
private fun Modifier.bloomPetals(
    color: Color, open: Boolean = true, interactive: Boolean = true, unfurl: Boolean = false,
): Modifier {
    var bearing by remember { mutableFloatStateOf(0f) }
    var pressed by remember { mutableStateOf(false) }
    val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val squeeze = animateFloatAsState(if (pressed) 1f else 0f, spec, label = "Petal pressure")
    val spread = animateFloatAsState(if (open) 1f else 0f, spec, label = "Open blossom")
    val reveal = animateFloatAsState(if (unfurl) 1f else 0f, spec, label = "Unfurl gate petals")
    val finger = if (!interactive) Modifier else Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            bearing = atan2(down.position.y - size.height / 2f, down.position.x - size.width / 2f)
            pressed = true
            try {
                waitForUpOrCancellation(pass = PointerEventPass.Initial)
            } finally {
                pressed = false
            }
        }
    }
    return then(finger).drawWithCache {
        val outline = Path()
        val steps = 160
        val petals = if (size.width < 80.dp.toPx()) 7 else 10
        val phase = FloatArray(steps) { (2 * PI * it / steps).toFloat() }
        val lobes = FloatArray(steps) { .068f * cos(petals * phase[it] + .5f) + .012f * sin(3f * phase[it]) }
        onDrawBehind {
            val amount = squeeze.value
            val bloom = spread.value
            outline.reset()
            for (i in phase.indices) {
                val a = phase[i]
                val distance = 1f - cos(a - bearing)
                val dent = amount * .15f * (1f - 12f * distance) * exp(-8f * distance)
                val radius = .79f + bloom * (.13f + lobes[i]) - dent
                val x = center.x * (1f + radius * cos(a))
                val y = center.y * (1f + radius * sin(a))
                if (i == 0) outline.moveTo(x, y) else outline.lineTo(x, y)
            }
            outline.close()
            // A second layer opens half a petal behind the seal without rotating its lettering.
            if (reveal.value > 0f) {
                rotate(180f / petals * reveal.value) { drawPath(outline, bloomLime) }
            }
            drawPath(outline, color)
        }
    }
}
