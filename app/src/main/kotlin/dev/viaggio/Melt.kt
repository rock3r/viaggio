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
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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

private val Plum = Color(0xFF420F32)
private val Cream = Color(0xFFFFF0E5)
private val Guava = Color(0xFFFF8FA7)
private val Mango = Color(0xFFFFC54F)
private val Sorbet = Color(0xFFB80045)
private val Lilita = FontFamily(Font(R.font.melt_lilita))

val Melt = Study(
    name = "Melt",
    family = Family.Organic,
    idea = "Tokyo’s sunset rolls into a boarding pass. The new gate blooms out of the hills.",
    colors = lightColorScheme(
        primary = Sorbet, onPrimary = Color.White,
        primaryContainer = Color(0xFFFFD5DA), onPrimaryContainer = Plum,
        secondary = Color(0xFF8E2453), onSecondary = Color.White,
        secondaryContainer = Guava, onSecondaryContainer = Plum,
        tertiary = Color(0xFF834500), onTertiary = Color.White,
        tertiaryContainer = Mango, onTertiaryContainer = Plum,
        background = Cream, onBackground = Plum, surface = Cream, onSurface = Plum,
        surfaceVariant = Color(0xFFFFDCD7), onSurfaceVariant = Color(0xFF744253),
        surfaceContainerLowest = Color(0xFFFFF9F5), surfaceContainerLow = Color(0xFFFFE7DE),
        surfaceContainer = Color(0xFFFFDFD8), surfaceContainerHigh = Color(0xFFFFD6CF),
        surfaceContainerHighest = Color(0xFFFFCBC7),
        surfaceBright = Color(0xFFFFF8F3), surfaceDim = Color(0xFFF3CEC9),
        inverseSurface = Plum, inverseOnSurface = Cream, inversePrimary = Guava,
        outline = Color(0xFF936174), outlineVariant = Color(0xFFE4B6AF),
    ),
    display = Lilita,
    art = R.drawable.melt,
    trip = { MeltTrip(it) },
    flight = { MeltFlight(it) },
)

@Composable
private fun MeltType(text: String, size: Int, modifier: Modifier = Modifier, ink: Color = Plum) {
    Text(
        text, modifier, color = ink, maxLines = 1,
        style = TextStyle(fontFamily = Lilita, lineHeight = 1.1.em, letterSpacing = (-0.018).em),
        autoSize = TextAutoSize.StepBased(minFontSize = 14.sp, maxFontSize = size.sp),
    )
}

// The two ridgelines shift in opposite directions. Their layout bounds stay still during a press.
private fun Modifier.hills(fill: Color, pull: State<Float>, joined: Boolean = false) = drawWithCache {
    val path = Path()
    val w = size.width
    val h = size.height
    val lip = 12.dp.toPx()
    onDrawBehind {
        val bend = pull.value
        val x = w * (.49f + .18f * bend)
        path.reset()
        path.moveTo(0f, lip)
        path.cubicTo(x * .4f, -lip, x * .6f, lip * (3 - bend), x, lip)
        path.cubicTo(w * .84f, -lip * (1 + bend), w * .86f, lip * (2 + bend), w, lip)
        if (joined) {
            path.lineTo(w, h)
            path.lineTo(0f, h)
        } else {
            path.lineTo(w, h - lip)
            path.cubicTo(w * .77f, h + lip, w * .56f, h - 3 * lip, w - x, h - lip)
            path.cubicTo(w * .22f, h + lip * (1 + bend), w * .08f, h - 2 * lip, 0f, h - lip)
        }
        path.close()
        drawPath(path, fill)
    }
}

// Each petal is a smooth lobe, not a pointed star. Under pressure the valleys fill in.
private fun Modifier.sun(fill: Color, pull: State<Float>? = null) = drawWithCache {
    val path = Path()
    val radius = size.minDimension / 2
    onDrawBehind {
        val bend = pull?.value ?: 0f
        path.reset()
        for (i in 0..120) {
            val a = i * PI / 60
            val ripple = (.072f - .06f * bend) * (1f + cos(a * 10).toFloat())
            val r = radius * (1f - ripple)
            val x = center.x + r * cos(a + bend * .42).toFloat()
            val y = center.y + r * sin(a + bend * .42).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, fill)
    }
}

@Composable
private fun MeltTrip(j: Journey) {
    val input = remember { MutableInteractionSource() }
    val down by input.collectIsPressedAsState()
    val pull = animateFloatAsState(
        if (down) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "Hills",
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(Cream)) {
        val short = compactHeight
        val (titleSize, skyFraction) = when {
            short -> 48 to .21f
            maxHeight < 690.dp -> 68 to .31f
            else -> 89 to .35f
        }
        val skyline = minOf(maxWidth * .66f, maxHeight * skyFraction)
        val skyFocus = if (skyline > maxWidth * .56f) Alignment.TopCenter else Alignment.Center
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 18.dp, top = if (short) 6.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MeltType("Tokyo", titleSize, Modifier.weight(1f).semantics { heading() })
                IconButton(onClick = j.share, modifier = Modifier.size(54.dp).sun(Guava)) {
                    Icon(Icons.Rounded.Share, contentDescription = "Share trip", tint = Plum)
                }
            }
            Text(
                "Japan  ·  14–21 May 2027", Modifier.padding(start = 25.dp, top = 2.dp, bottom = if (short) 4.dp else 8.dp),
                color = Plum, style = MaterialTheme.typography.titleMedium,
            )
            Column(
                Modifier.fillMaxWidth().testTag("openFlight").clickable(
                    interactionSource = input, indication = ripple(color = Cream),
                    role = Role.Button, onClickLabel = "View flight", onClick = j.openFlight,
                ),
                verticalArrangement = Arrangement.spacedBy((-28).dp),
            ) {
                Image(
                    painterResource(R.drawable.melt), contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(skyline).clip(MeltSky),
                    contentScale = ContentScale.Crop,
                    alignment = skyFocus,
                )
                Column(
                    Modifier.hills(Plum, pull, joined = true).padding(horizontal = 24.dp)
                        .padding(top = 26.dp, bottom = if (short) 30.dp else 36.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        MeltType("ANA NH 208", 24, Modifier.weight(1f), Cream)
                        MeltStatus(Cream)
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward, null,
                            Modifier.padding(start = 12.dp).background(Guava, CircleShape).padding(7.dp), tint = Plum,
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            MeltType("MXP", 45, ink = Cream)
                            MeltType("14:15", 23, ink = Cream)
                        }
                        MeltArc(Modifier.weight(.94f), pull)
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            MeltType("HND", 45, ink = Cream)
                            MeltType("10:05 +1", 23, ink = Cream)
                        }
                    }
                }
                MeltGate(pull, expanded = false)
            }
            if (j.plans.isNotEmpty()) {
                MeltType("Itinerary", 32, Modifier.padding(start = 24.dp, top = 16.dp, bottom = 6.dp).semantics { heading() })
                j.plans.forEach { plan -> MeltPlan(plan) { j.openPlan(plan) } }
            }
        }
    }
}

private val MeltSky = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0f, h * .12f)
    cubicTo(w * .35f, -.1f * h, w * .37f, h * .18f, w * .66f, .02f * h)
    cubicTo(w * .76f, -.03f * h, w * .88f, .07f * h, w, .035f * h)
    lineTo(w, h)
    lineTo(0f, h)
    close()
}

@Composable
private fun MeltArc(modifier: Modifier, pull: State<Float>) {
    Box(
        modifier.height(58.dp).drawWithCache {
            val line = Path()
            val stroke = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
            onDrawBehind {
                val y = size.height * .64f
                val rise = size.height * (.52f - .24f * pull.value)
                line.reset()
                line.moveTo(0f, y)
                line.cubicTo(size.width * .24f, y - rise, size.width * .76f, y - rise, size.width, y)
                drawPath(line, Guava, style = stroke)
                drawCircle(Guava, 4.dp.toPx(), Offset(0f, y))
                drawCircle(Guava, 4.dp.toPx(), Offset(size.width, y))
            }
        },
        contentAlignment = Alignment.TopCenter,
    ) {
        Icon(
            Icons.Rounded.Flight, null, modifier = Modifier.size(32.dp).graphicsLayer {
                rotationZ = 80f + pull.value * 22f
                translationY = pull.value * 10.dp.toPx()
            }.background(Plum, CircleShape), tint = Mango,
        )
    }
}

@Composable
private fun MeltStatus(ink: Color) {
    Icon(Icons.Rounded.CheckCircle, null, Modifier.size(18.dp), tint = ink)
    Text("On time", Modifier.padding(start = 5.dp), color = ink, style = MaterialTheme.typography.labelLarge)
}

@Composable
private fun MeltGate(pull: State<Float>, expanded: Boolean) {
    Row(
        Modifier.fillMaxWidth().hills(Guava, pull)
            .padding(start = 24.dp, end = 14.dp, top = 19.dp, bottom = 19.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            MeltType("Gate changed", if (expanded) 31 else 28)
            Text("Was B12", color = Plum, style = MaterialTheme.typography.bodyLarge)
            if (expanded) {
                Text("Boarding", Modifier.padding(top = 14.dp), color = Plum, style = MaterialTheme.typography.titleMedium)
                MeltType("13:35", 38)
            } else {
                Text("Boarding 13:35", Modifier.padding(top = 5.dp), color = Plum, style = MaterialTheme.typography.titleMedium)
            }
        }
        Box(
            Modifier.weight(if (expanded) 1.04f else .76f, fill = false)
                .widthIn(max = if (expanded) 199.dp else 127.dp).aspectRatio(1f).sun(Mango, pull),
            contentAlignment = Alignment.Center,
        ) {
            MeltType("B24", if (expanded) 86 else 58, Modifier.fillMaxWidth(.73f).wrapContentWidth())
        }
    }
}

@Composable
private fun MeltPlan(plan: Plan, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon = when (plan.kind) {
            Kind.Train -> Icons.Rounded.Train
            Kind.Flight -> Icons.Rounded.Flight
            Kind.Hotel -> Icons.Rounded.Bed
            Kind.Parking -> Icons.Rounded.LocalParking
        }
        Icon(icon, null, Modifier.size(48.dp).sun(if (plan.kind == Kind.Hotel) Mango else Guava).padding(12.dp), tint = Plum)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(plan.title, color = Plum, style = MaterialTheme.typography.titleMedium)
            Text("${plan.date}  ·  ${plan.time}", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Sorbet)
    }
}

@Composable
private fun MeltFlight(j: Journey) {
    val input = remember { MutableInteractionSource() }
    val down by input.collectIsPressedAsState()
    val pull = animateFloatAsState(
        if (down) 1f else if (j.tracking) .4f else 0f,
        MaterialTheme.motionScheme.fastSpatialSpec(), label = "Gate petals",
    )
    Column(Modifier.fillMaxSize().background(Cream).verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 22.dp, top = 12.dp, bottom = 8.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!j.paired) {
                IconButton(onClick = j.back, modifier = Modifier.size(48.dp).sun(Guava)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = Plum)
                }
            }
            MeltType("ANA NH 208", 30, Modifier.weight(1f).padding(horizontal = 9.dp).semantics { heading() })
            MeltStatus(Plum)
        }
        MeltGate(pull, expanded = true)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(40.dp)).background(Plum).testTag("track")
                .toggleable(
                    value = j.tracking, role = Role.Switch, interactionSource = input,
                    indication = ripple(color = Guava), onValueChange = { j.toggleTracking() },
                ).padding(horizontal = 19.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MeltType("Flight tracking", 23, Modifier.weight(1f), Cream)
            Text(if (j.tracking) "On" else "Off", color = Cream, style = MaterialTheme.typography.titleMedium)
            Switch(
                j.tracking, onCheckedChange = null, modifier = Modifier.padding(start = 10.dp),
                colors = SwitchDefaults.colors(
                    checkedTrackColor = Mango, checkedThumbColor = Plum,
                    uncheckedTrackColor = Cream, uncheckedThumbColor = Plum, uncheckedBorderColor = Cream,
                ),
            )
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp)) {
            MeltStop("14:15", "Fri 14 May", "Milan MXP", "Malpensa · Terminal 1")
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Flight, null, Modifier.size(28.dp).graphicsLayer { rotationZ = 155f }, tint = Sorbet)
                Text("Nonstop  ·  12h 50m", Modifier.padding(start = 10.dp), color = Sorbet, style = MaterialTheme.typography.titleMedium)
            }
            MeltStop("10:05", "Sat 15 May", "Tokyo HND", "Haneda · Terminal 3")
            Text(
                "All times local", Modifier.padding(top = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium,
            )
        }
        Row(
            Modifier.fillMaxWidth().hills(Mango, pull).padding(horizontal = 24.dp, vertical = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MeltType("Seat 18A", 35, Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text("Economy", fontWeight = FontWeight.Bold, color = Plum)
                Text("Boeing 787-9", color = Plum, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun MeltStop(clock: String, day: String, city: String, airport: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(.78f)) {
            MeltType(clock, 42)
            Text(day, color = Plum, style = MaterialTheme.typography.bodyMedium)
        }
        Column(Modifier.weight(1f)) {
            MeltType(city, 30)
            Text(airport, color = Plum, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
