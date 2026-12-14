package dev.viaggio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.sharp.ArrowBack
import androidx.compose.material.icons.automirrored.sharp.ArrowForward
import androidx.compose.material.icons.automirrored.sharp.KeyboardArrowRight
import androidx.compose.material.icons.sharp.FlightLand
import androidx.compose.material.icons.sharp.FlightTakeoff
import androidx.compose.material.icons.sharp.Hotel
import androidx.compose.material.icons.sharp.LocalParking
import androidx.compose.material.icons.sharp.Share
import androidx.compose.material.icons.sharp.Train
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val ExpressBlack = Color(0xFF0B0B0B)
private val ExpressWhite = Color(0xFFFFF0D6)
private val ExpressSteel = Color(0xFFB7BEC6)
private val ExpressCyan = Color(0xFF3CD6FF)
private val ExpressLivery = listOf(Color(0xFF1468EE), ExpressCyan, Color(0xFFFF422A))
private val ExpressFace = FontFamily(
    Font(R.font.express_archivo_medium, FontWeight.Medium),
    Font(R.font.express_archivo_extrabold, FontWeight.ExtraBold),
    Font(R.font.express_archivo_italic, FontWeight.Black, FontStyle.Italic),
)

val Express = Study(
    name = "Express",
    family = Family.Retro,
    idea = "A high-speed timetable. Follow the train stripes from takeoff to check-in.",
    colors = darkColorScheme(
        primary = ExpressCyan, onPrimary = ExpressBlack,
        primaryContainer = Color(0xFF004B64), onPrimaryContainer = Color(0xFFC4F0FF),
        secondary = Color(0xFF9AC8FF), onSecondary = Color(0xFF001932),
        secondaryContainer = Color(0xFF114DB3), onSecondaryContainer = ExpressWhite,
        tertiary = Color(0xFFFF8569), onTertiary = ExpressBlack,
        tertiaryContainer = Color(0xFF7A2010), onTertiaryContainer = Color(0xFFFFE3D9),
        background = ExpressBlack, onBackground = ExpressWhite,
        surface = ExpressBlack, onSurface = ExpressWhite,
        surfaceVariant = Color(0xFF262B30), onSurfaceVariant = ExpressSteel,
        surfaceDim = ExpressBlack, surfaceBright = Color(0xFF383E44),
        surfaceContainerLowest = Color(0xFF030507), surfaceContainerLow = Color(0xFF101214),
        surfaceContainer = Color(0xFF171A1D), surfaceContainerHigh = Color(0xFF22272D),
        surfaceContainerHighest = Color(0xFF2B3036),
        inverseSurface = ExpressWhite, inverseOnSurface = ExpressBlack, inversePrimary = Color(0xFF005F80),
        outline = Color(0xFF87929C), outlineVariant = Color(0xFF394149),
        error = Color(0xFFFF9F92), onError = ExpressBlack,
        errorContainer = Color(0xFF831C13), onErrorContainer = Color(0xFFFFE4DE),
    ),
    display = ExpressFace,
    art = R.drawable.express,
    trip = { ExpressTrip(it) },
    flight = { ExpressFlight(it) },
)

@Composable
private fun ExpressText(
    value: String,
    size: Int,
    modifier: Modifier = Modifier,
    color: Color = ExpressWhite,
    weight: FontWeight = FontWeight.ExtraBold,
) {
    val italic = weight == FontWeight.Black
    Text(
        value, modifier, color = color,
        style = TextStyle(
            fontFamily = ExpressFace, fontWeight = weight, fontSize = size.sp,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            letterSpacing = if (italic) (-0.035).em else 0.em,
            lineHeight = if (italic) 1.02.em else 1.22.em,
        ),
        autoSize = if (italic) TextAutoSize.StepBased(20.sp, size.sp, 1.sp) else null,
        maxLines = if (italic) 1 else Int.MAX_VALUE,
    )
}

// One continuous set of rails behind the stops, even when a plan wraps over multiple lines.
private val ExpressTrackWidth = 56.dp

private fun Modifier.expressTrack() = drawBehind {
    ExpressLivery.forEachIndexed { i, color ->
        val x = ExpressTrackWidth.toPx() / 2 + (i - 1) * 8.dp.toPx()
        drawRect(color, Offset(x - 3.dp.toPx(), 0f), Size(6.dp.toPx(), size.height))
    }
}

@Composable
private fun ExpressStop(icon: ImageVector) {
    Box(
        Modifier.size(ExpressTrackWidth, 44.dp).background(ExpressBlack),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, Modifier.size(28.dp), tint = ExpressWhite)
    }
}

@Composable
private fun ExpressTrip(j: Journey) {
    BoxWithConstraints(Modifier.fillMaxSize().background(ExpressBlack), contentAlignment = Alignment.TopCenter) {
        val compact = maxWidth / LocalDensity.current.fontScale < 340.dp
        val compactWindow = compactHeight
        val posterLimit = when {
            compactWindow -> maxHeight * 0.31f
            maxHeight < 680.dp -> 222.dp
            else -> 272.dp
        }
        val posterHeight = (maxWidth / 1.82f).coerceAtMost(posterLimit)
        Column(Modifier.widthIn(max = 548.dp).fillMaxWidth().verticalScroll(rememberScrollState())) {
            Image(
                painterResource(R.drawable.express), contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(posterHeight),
                contentScale = ContentScale.Crop,
                alignment = if (compactWindow) BiasAlignment(0f, -0.5f) else Alignment.Center,
            )
            Column(Modifier.fillMaxWidth().expressTrack().padding(bottom = 22.dp)) {
                Row(
                    Modifier.padding(start = ExpressTrackWidth, end = 8.dp, top = 12.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        ExpressText("TOKYO", 72, Modifier.semantics { heading() }, weight = FontWeight.Black)
                        ExpressText("Japan   /   14–21 May 2027", 16, color = ExpressCyan)
                    }
                    IconButton(onClick = j.share, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Sharp.Share, contentDescription = "Share trip", tint = ExpressWhite)
                    }
                }
                HorizontalDivider(Modifier.padding(start = ExpressTrackWidth), color = ExpressWhite)
                Column(
                    Modifier.fillMaxWidth().testTag("openFlight")
                        .clickable(role = Role.Button, onClickLabel = "View flight", onClick = j.openFlight)
                        .padding(vertical = 16.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExpressStop(Icons.Sharp.FlightTakeoff)
                        ExpressTime("14:15", "14 May", compact)
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val code = if (compact) 22 else 27
                                ExpressText("MXP", code)
                                Icon(
                                    Icons.AutoMirrored.Sharp.ArrowForward, null,
                                    Modifier.padding(horizontal = 4.dp).size(20.dp), tint = ExpressWhite,
                                )
                                ExpressText("HND", code)
                            }
                            ExpressText("ANA NH 208", 16, color = ExpressSteel)
                        }
                        Icon(
                            Icons.AutoMirrored.Sharp.KeyboardArrowRight, null,
                            Modifier.padding(end = 10.dp).size(28.dp), tint = ExpressCyan,
                        )
                    }
                    Column(Modifier.padding(start = ExpressTrackWidth, top = 14.dp)) {
                        ExpressGate()
                        Row(
                            Modifier.fillMaxWidth().padding(top = 12.dp, end = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            ExpressText("Boarding 13:35", 17)
                            ExpressText("On time", 17, color = ExpressCyan)
                        }
                    }
                }
                j.plans.forEach { plan ->
                    HorizontalDivider(Modifier.padding(start = ExpressTrackWidth))
                    Row(
                        Modifier.fillMaxWidth().clickable(role = Role.Button) { j.openPlan(plan) }
                            .heightIn(min = 84.dp).padding(vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExpressStop(
                            when (plan.kind) {
                                Kind.Flight -> Icons.Sharp.FlightTakeoff
                                Kind.Train -> Icons.Sharp.Train
                                Kind.Hotel -> Icons.Sharp.Hotel
                                Kind.Parking -> Icons.Sharp.LocalParking
                            },
                        )
                        ExpressTime(plan.time, plan.date, compact)
                        Column(Modifier.weight(1f)) {
                            ExpressText(plan.title, 19)
                            if (plan.detail.isNotBlank()) {
                                ExpressText(plan.detail, 14, color = ExpressSteel, weight = FontWeight.Medium)
                            }
                        }
                        Icon(
                            Icons.AutoMirrored.Sharp.KeyboardArrowRight, null,
                            Modifier.padding(end = 10.dp).size(28.dp), tint = ExpressCyan,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressTime(time: String, date: String, compact: Boolean) {
    Column(Modifier.padding(end = if (compact) 12.dp else 18.dp)) {
        ExpressText(time, if (compact) 23 else 27)
        ExpressText(date, 16, color = ExpressSteel)
    }
}

private fun DrawScope.expressSlash(x: Float, width: Float, lean: Float, color: Color) {
    val stripe = Path().apply {
        moveTo(x, size.height)
        lineTo(x + lean, 0f)
        lineTo(x + lean + width, 0f)
        lineTo(x + width, size.height)
        close()
    }
    drawPath(stripe, color)
}

@Composable
private fun ExpressGate() {
    Row(
        Modifier.fillMaxWidth().clipToBounds().background(ExpressCyan).drawBehind {
            val end = size.width
            expressSlash(end - 46.dp.toPx(), 52.dp.toPx(), 20.dp.toPx(), ExpressBlack)
            expressSlash(end - 42.dp.toPx(), 10.dp.toPx(), 20.dp.toPx(), ExpressLivery.first())
            expressSlash(end - 28.dp.toPx(), 10.dp.toPx(), 20.dp.toPx(), ExpressLivery.last())
        }.heightIn(min = 78.dp).padding(start = 14.dp, end = 49.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Column(Modifier.weight(1.12f)) {
            ExpressText("Gate changed", 17, color = ExpressBlack)
            ExpressText("from B12", 15, color = ExpressBlack, weight = FontWeight.Medium)
        }
        ExpressText("B24", 64, Modifier.weight(1f), color = ExpressBlack, weight = FontWeight.Black)
    }
}

@Composable
private fun ExpressFlight(j: Journey) {
    Box(Modifier.fillMaxSize().background(ExpressBlack), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 548.dp).fillMaxSize()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .expressTrack().padding(top = 14.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!j.paired) {
                        Box(Modifier.width(ExpressTrackWidth).background(ExpressBlack), contentAlignment = Alignment.Center) {
                            IconButton(onClick = j.back, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Sharp.ArrowBack, "Back to trip", tint = ExpressWhite)
                            }
                        }
                    } else {
                        Spacer(Modifier.width(ExpressTrackWidth))
                    }
                    Column(Modifier.weight(1f).padding(end = 16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExpressText("ANA NH 208", 38, Modifier.weight(1f).semantics { heading() }, weight = FontWeight.Black)
                            ExpressText("On time", 16, color = ExpressCyan)
                        }
                        ExpressText("Boeing 787-9   /   Economy", 15, color = ExpressSteel, weight = FontWeight.Medium)
                    }
                }
                HorizontalDivider(Modifier.padding(start = ExpressTrackWidth, top = 20.dp), color = ExpressWhite)
                Spacer(Modifier.height(22.dp))
                ExpressAirport(Icons.Sharp.FlightTakeoff, "MXP", "Milan Malpensa", "Terminal 1", "14:15", "Fri 14 May")
                Column(Modifier.fillMaxWidth().padding(start = ExpressTrackWidth, top = 16.dp)) {
                    ExpressGate()
                    Row(
                        Modifier.fillMaxWidth().padding(end = 16.dp, top = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        ExpressText("Boarding 13:35", 18)
                        ExpressText("Seat 18A", 18)
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 30.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExpressText("Nonstop   /   12h 50m", 16, color = ExpressCyan)
                        HorizontalDivider(Modifier.weight(1f))
                    }
                }
                ExpressAirport(Icons.Sharp.FlightLand, "HND", "Tokyo Haneda", "Terminal 3", "10:05", "Sat 15 May")
                ExpressText(
                    "All times local", 14, Modifier.padding(start = ExpressTrackWidth, top = 16.dp),
                    color = ExpressSteel, weight = FontWeight.Medium,
                )
            }
            ExpressTracker(j)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ExpressAirport(icon: ImageVector, code: String, name: String, terminal: String, time: String, date: String) {
    Row(Modifier.fillMaxWidth().padding(end = 16.dp)) {
        ExpressStop(icon)
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            ExpressText(code, 42, weight = FontWeight.Black)
            ExpressText(name, 17)
            ExpressText(terminal, 15, color = ExpressSteel, weight = FontWeight.Medium)
        }
        Column(horizontalAlignment = Alignment.End) {
            ExpressText(time, 34)
            ExpressText(date, 17, color = ExpressSteel)
        }
    }
}

@Composable
private fun ExpressTracker(j: Journey) {
    val travel = animateFloatAsState(
        if (j.tracking) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), label = "Express tracking lever",
    )
    Row(
        Modifier.fillMaxWidth().clipToBounds().background(ExpressWhite).drawBehind {
            val end = (size.width + 32.dp.toPx()) * travel.value.coerceIn(0f, 1f)
            expressSlash(end - size.width - 64.dp.toPx(), size.width + 32.dp.toPx(), 32.dp.toPx(), ExpressCyan)
        }.testTag("track").toggleable(value = j.tracking, role = Role.Switch) { j.toggleTracking() }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ExpressText("Flight tracking", 20, Modifier.weight(1f), color = ExpressBlack)
        ExpressText(if (j.tracking) "On" else "Off", 18, color = ExpressBlack)
        Canvas(Modifier.size(76.dp, 36.dp).background(ExpressBlack)) {
            val left = (4 + 36 * travel.value.coerceIn(0f, 1f)).dp.toPx()
            ExpressLivery.forEachIndexed { i, color ->
                expressSlash(left + i * 8.dp.toPx(), 6.dp.toPx(), 10.dp.toPx(), color)
            }
        }
    }
}
