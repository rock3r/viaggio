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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Train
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
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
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

private val SignalInk = Color(0xFF0D1110)
private val SignalPaper = Color(0xFFFFEBC7)
private val SignalFog = Color(0xFFC4CBC2)
private val SignalLagoon = Color(0xFF79DFCE)
private val SignalGold = Color(0xFFFFCE55)
private val SignalBands = listOf(Color(0xFFFC4932), Color(0xFFFF7226), Color(0xFFFFA021), SignalGold)
private val SignalFace = FontFamily(
    Font(R.font.signal_asap_medium, FontWeight.Medium),
    Font(R.font.signal_asap_bold, FontWeight.Bold),
    Font(R.font.signal_asap_black, FontWeight.Black),
)

val Signal = Study(
    name = "Signal",
    family = Family.Retro,
    idea = "The setting sun becomes a gate sign. Its bands light up for flight updates.",
    colors = darkColorScheme(
        primary = SignalGold, onPrimary = SignalInk,
        primaryContainer = Color(0xFF633E0E), onPrimaryContainer = SignalPaper,
        secondary = SignalLagoon, onSecondary = SignalInk,
        secondaryContainer = Color(0xFF145858), onSecondaryContainer = Color(0xFFA2FFEA),
        tertiary = Color(0xFFFF9168), onTertiary = SignalInk,
        tertiaryContainer = Color(0xFF7A2917), onTertiaryContainer = Color(0xFFFFE0CE),
        error = Color(0xFFFFA08F), onError = SignalInk,
        errorContainer = Color(0xFF752116), onErrorContainer = Color(0xFFFFDAD1),
        background = SignalInk, onBackground = SignalPaper,
        surface = SignalInk, onSurface = SignalPaper,
        surfaceVariant = Color(0xFF26322F), onSurfaceVariant = SignalFog,
        surfaceDim = SignalInk, surfaceBright = Color(0xFF35423F),
        surfaceContainerLowest = Color(0xFF080B0A), surfaceContainerLow = Color(0xFF101715),
        surfaceContainer = Color(0xFF161F1D), surfaceContainerHigh = Color(0xFF1B2B28),
        surfaceContainerHighest = Color(0xFF283835),
        inverseSurface = SignalPaper, inverseOnSurface = SignalInk, inversePrimary = Color(0xFF7E3B00),
        outline = Color(0xFF889690), outlineVariant = Color(0xFF384641),
    ),
    display = SignalFace,
    art = R.drawable.signal,
    trip = { SignalTrip(it) },
    flight = { SignalFlight(it) },
)

@Composable
private fun SignalText(
    text: String,
    size: Int,
    modifier: Modifier = Modifier,
    color: Color = SignalPaper,
    weight: FontWeight = FontWeight.Bold,
) {
    val display = weight == FontWeight.Black
    Text(
        text, modifier, color = color,
        style = TextStyle(
            fontFamily = SignalFace, fontWeight = weight, fontSize = size.sp,
            letterSpacing = if (display) (-0.035).em else 0.em,
            lineHeight = if (display) 1.05.em else 1.22.em,
        ),
        autoSize = if (display) TextAutoSize.StepBased(24.sp, size.sp, 1.sp) else null,
        maxLines = if (display) 1 else Int.MAX_VALUE,
    )
}

@Composable
private fun SignalTrip(j: Journey) {
    BoxWithConstraints(Modifier.fillMaxSize().background(SignalInk), contentAlignment = Alignment.TopCenter) {
        val widthAtScale = maxWidth / LocalDensity.current.fontScale
        val short = maxHeight < 680.dp
        val compactWindow = compactHeight
        val shallow = maxHeight < 440.dp
        val interaction = remember { MutableInteractionSource() }
        val pressed by interaction.collectIsPressedAsState()
        val posterLimit = when {
            shallow -> maxHeight * .21f
            compactWindow -> maxHeight * .27f
            short -> 238.dp
            else -> 290.dp
        }
        val posterHeight = (maxWidth / 1.56f).coerceAtMost(posterLimit)
        val flightPadding = when {
            shallow -> 6.dp
            compactWindow -> 10.dp
            else -> 16.dp
        }
        val titleSize = when {
            shallow -> 38
            compactWindow -> 52
            short -> 60
            else -> 72
        }
        Column(
            Modifier.widthIn(max = 512.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = if (compactWindow) 8.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    SignalText("Tokyo", titleSize, Modifier.semantics { heading() }, weight = FontWeight.Black)
                    SignalText("Japan   /   14–21 May 2027", 16, color = SignalPaper, weight = FontWeight.Medium)
                }
                IconButton(onClick = j.share, modifier = Modifier.size(48.dp).background(SignalPaper, CircleShape)) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share trip", tint = SignalInk)
                }
            }
            Image(
                painterResource(R.drawable.signal), contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(posterHeight),
                alignment = if (compactWindow) Alignment.TopCenter else BiasAlignment(0f, -0.5f),
                contentScale = ContentScale.Crop,
            )
            Column(
                Modifier.fillMaxWidth().testTag("openFlight")
                    .clickable(
                        interactionSource = interaction, indication = LocalIndication.current,
                        role = Role.Button, onClickLabel = "View flight", onClick = j.openFlight,
                    )
                    .padding(vertical = flightPadding),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.FlightTakeoff, null, tint = SignalPaper)
                    SignalText("ANA NH 208", 18, Modifier.weight(1f))
                    SignalText("On time", 16, color = SignalLagoon)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = SignalPaper)
                }
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = flightPadding),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    val routeSize = when {
                        widthAtScale < 290.dp -> 17
                        widthAtScale < 360.dp -> 19
                        else -> 21
                    }
                    Column {
                        SignalText("Departs", 14, color = SignalFog)
                        SignalText("MXP  14:15", routeSize)
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = SignalGold)
                    Column(horizontalAlignment = Alignment.End) {
                        SignalText("Arrives", 14, color = SignalFog)
                        Row {
                            SignalText("HND  10:05", routeSize)
                            SignalText(" +1", 14, color = SignalGold)
                        }
                    }
                }
                SignalGate(detail = false, pressed = pressed)
            }
            j.plans.forEachIndexed { index, plan ->
                if (j.plans.getOrNull(index - 1)?.iso != plan.iso) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        SignalText(plan.date, 18, Modifier.semantics { heading() }, color = SignalGold)
                        HorizontalDivider(Modifier.weight(1f))
                    }
                }
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { j.openPlan(plan) }
                        .heightIn(min = 68.dp).padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val icon = when (plan.kind) {
                        Kind.Flight -> Icons.Rounded.FlightTakeoff
                        Kind.Train -> Icons.Rounded.Train
                        Kind.Hotel -> Icons.Rounded.Hotel
                        Kind.Parking -> Icons.Rounded.LocalParking
                    }
                    Icon(icon, null, tint = SignalLagoon)
                    Column(Modifier.weight(1f)) {
                        SignalText(plan.title, 18)
                        if (plan.detail.isNotBlank()) SignalText(plan.detail, 15, color = SignalFog, weight = FontWeight.Medium)
                    }
                    SignalText(plan.time, 18)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = SignalFog)
                }
            }
        }
    }
}

@Composable
private fun SignalGate(detail: Boolean, pressed: Boolean = false) {
    val pressure = remember { Animatable(if (detail) 1f else 0f) }
    val spring = if (detail) MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
        else MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(pressed) {
        pressure.animateTo(if (pressed) 1f else 0f, spring)
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.weight(1f).gateTransition().clipToBounds().drawBehind {
                // Compress the sunset against the gold sign without moving B24.
                val band = if (detail) 8.dp.toPx() else 6.dp.toPx()
                SignalBands.forEachIndexed { i, color ->
                    val inset = (i + (SignalBands.lastIndex - i) * .62f * pressure.value) * band
                    val radius = size.height / 2 - inset
                    drawRoundRect(
                        color, Offset(-radius, inset), Size(size.width + radius - inset, 2 * radius),
                        CornerRadius(radius),
                    )
                }
            }.heightIn(min = if (detail) 148.dp else 104.dp)
                .padding(start = 12.dp, end = if (detail) 42.dp else 34.dp, top = 24.dp, bottom = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            SignalText("B24", if (detail) 80 else 54, color = SignalInk, weight = FontWeight.Black)
        }
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            SignalText("Gate changed", 19, color = SignalGold)
            RetroFormerGate(SignalFace, SignalFog, 16)
            Spacer(Modifier.height(6.dp))
            if (detail) {
                SignalText("Terminal 1", 17)
            } else {
                SignalText("Boarding", 16)
                SignalText("13:35", 30, weight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun SignalFlight(j: Journey) {
    BoxWithConstraints(Modifier.fillMaxSize().background(SignalInk), contentAlignment = Alignment.TopCenter) {
        val shallow = maxHeight < 440.dp
        Column(
            Modifier.widthIn(max = 512.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(top = 8.dp, bottom = 24.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(start = if (j.paired) 20.dp else 4.dp, end = 20.dp)
                    .heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!j.paired) {
                    IconButton(onClick = j.back) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to trip", tint = SignalPaper)
                    }
                }
                SignalText("ANA NH 208", 26, Modifier.weight(1f).semantics { heading() })
                SignalText("On time", 17, color = SignalLagoon)
            }
            Spacer(Modifier.height(if (shallow) 8.dp else 20.dp))
            SignalGate(detail = true)
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Row(Modifier.fillMaxWidth().padding(vertical = if (shallow) 10.dp else 22.dp)) {
                    Column(Modifier.weight(1f)) {
                        SignalText("Boarding", 17, color = SignalFog)
                        SignalText("13:35", 40, weight = FontWeight.Black)
                        SignalText("In 10 min", 16, color = SignalGold)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        SignalText("Seat", 17, color = SignalFog)
                        SignalText("18A", 40, weight = FontWeight.Black)
                        SignalText("Economy", 16, color = SignalFog, weight = FontWeight.Medium)
                    }
                }
                SignalTracker(j)
                Spacer(Modifier.height(26.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SignalText("MXP", 36, weight = FontWeight.Black)
                    Box(Modifier.weight(1f).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        HorizontalDivider(color = SignalFog)
                        Icon(
                            Icons.Rounded.Flight, null,
                            Modifier.background(SignalInk).padding(horizontal = 8.dp).rotate(90f),
                            tint = SignalPaper,
                        )
                    }
                    SignalText("HND", 36, weight = FontWeight.Black)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        SignalText("Departs", 15, color = SignalFog)
                        SignalText("14:15", 28)
                        SignalText("Fri 14 May", 16, color = SignalGold)
                        Spacer(Modifier.height(10.dp))
                        SignalText("Milan Malpensa", 16, weight = FontWeight.Medium)
                        SignalText("Terminal 1", 16, color = SignalFog, weight = FontWeight.Medium)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        SignalText("Arrives", 15, color = SignalFog)
                        SignalText("10:05", 28)
                        SignalText("Sat 15 May", 16, color = SignalGold)
                        Spacer(Modifier.height(10.dp))
                        SignalText("Tokyo Haneda", 16, weight = FontWeight.Medium)
                        SignalText("Terminal 3", 16, color = SignalFog, weight = FontWeight.Medium)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SignalText("Nonstop · 12h 50m", 16)
                    SignalText("Boeing 787-9", 16)
                }
                SignalText("Local times", 15, color = SignalFog, weight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun SignalTracker(j: Journey) {
    val strength = animateFloatAsState(
        if (j.tracking) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(), label = "Signal reach",
    )
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh).testTag("track")
            .toggleable(value = j.tracking, role = Role.Switch) { j.toggleTracking() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Canvas(Modifier.size(36.dp)) {
            val reach = strength.value.coerceIn(0f, 1f)
            val source = Offset(5.dp.toPx(), center.y)
            drawCircle(if (j.tracking) SignalGold else SignalFog, 3.dp.toPx(), source)
            repeat(3) { index ->
                val r = (10 + index * (5 + 3 * reach)).dp.toPx()
                drawArc(
                    if (reach * 3 > index) SignalBands[2 - index] else SignalFog,
                    -40f, 80f, false, source - Offset(r, r), Size(2 * r, 2 * r),
                    style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
                )
            }
        }
        SignalText("Flight tracking", 18, Modifier.weight(1f))
        SignalText(if (j.tracking) "On" else "Off", 17, color = if (j.tracking) SignalGold else SignalFog)
        Switch(checked = j.tracking, onCheckedChange = null)
    }
}
