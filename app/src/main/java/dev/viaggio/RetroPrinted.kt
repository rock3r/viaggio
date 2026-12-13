@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.FlightLand
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun Afterglow(j: Journey, compact: Boolean) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
        BoxWithConstraints(Modifier.weight(1f)) {
            PosterTitle("Tokyo", posterSize(.346f, 112), Faces.human, spacing = -.055f)
        }
        Column(horizontalAlignment = Alignment.End) {
            Stamp("18–26 MAY", ink = persimmon)
            ItineraryButton(j)
        }
    }
    Spacer(Modifier.height(6.dp))
    if (compact) CompactBoard(j)
    var landing by rememberSaveable { mutableStateOf(false) }
    val morning by animateFloatAsState(
        if (landing) 1f else 0f, MotionScheme.standard().defaultSpatialSpec(), label = "Morning over Haneda"
    )
    TokyoSunset(daybreak = { morning.coerceIn(0f, 1f) })
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(14.dp))
                .background(chalk.copy(alpha = .065f)).selectableGroup().drawBehind {
                    val w = size.width / 2
                    val thickness = 3.dp.toPx()
                    drawRect(
                        androidx.compose.ui.graphics.lerp(persimmon, lagoon, morning.coerceIn(0f, 1f)),
                        Offset(w * morning, size.height - thickness), Size(w, thickness)
                    )
                }.height(IntrinsicSize.Min)
        ) {
            @Composable
            fun RowScope.phase(arrival: Boolean, label: String) {
                val active = landing == arrival
                val ink = if (!active) chalk else if (arrival) lagoon else persimmon
                Row(
                    Modifier.weight(1f).fillMaxHeight().selectable(active, role = Role.RadioButton) { landing = arrival }
                        .heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(if (arrival) Icons.Rounded.FlightLand else Icons.Rounded.FlightTakeoff,
                        null, Modifier.size(20.dp), tint = ink)
                    Spacer(Modifier.width(6.dp))
                    Column {
                        Text(label, color = ink, style = MaterialTheme.typography.labelLarge)
                        Text(if (arrival) "Tokyo · 19 May" else "Milan · 18 May",
                            color = chalk, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            phase(false, "MXP 11:10")
            phase(true, "HND 07:30 +1")
        }
        if (!compact) {
            FlightStrip()
            HorizontalDivider()
            GateNotice(j)
            PassingFacts(j, printed = false)
        }
        ActionBar("Flight details", persimmon, night, j::flight, radius = 30)
    }
}

@Composable
internal fun GlowFlight(j: Journey, compact: Boolean) {
    if (compact) {
        CompactBoard(j)
        return
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        ServiceNumber()
        AirportPair()
    }
    Box(Modifier.fillMaxWidth().padding(top = 12.dp), contentAlignment = Alignment.Center) {
        TokyoSunset(Modifier.fillMaxWidth(.65f))
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        FlightDuration()
        HorizontalDivider()
        GateNotice(j)
        PassingFacts(j, printed = false)
    }
}

/** In short panes the next decision precedes the picture, the route and the two clocks. */
@Composable
internal fun CompactBoard(j: Journey, printed: Boolean = false, orbital: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(horizontal = if (printed) 18.dp else 20.dp)) {
        ServiceNumber(printed)
        HorizontalDivider(color = LocalContentColor.current.copy(alpha = .26f))
        GateNotice(j, paperMode = printed)
        PassingFacts(j, printed, orbital, compact = true)
    }
    if (j.page == Page.Flight) {
        if (printed) TearLine() else HorizontalDivider(Modifier.padding(horizontal = 20.dp))
        Column(Modifier.padding(horizontal = if (printed) 18.dp else 20.dp, vertical = 10.dp)) {
            AirportPair(printed, orbital)
            FlightDuration()
        }
    }
}

@Composable
internal fun ServiceNumber(printed: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.FlightTakeoff, null, Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Text("NH 208", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.weight(1f))
        OnTime(ink = if (printed) Color(0xff12614c) else lagoon)
    }
}

@Composable
internal fun AirportPair(printed: Boolean = false, orbital: Boolean = false) {
    val ink = LocalContentColor.current
    val accent = if (printed) Color(0xffb6311e) else if (orbital) orbit else persimmon
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val size = posterSize(.151f, 68)
        val tight = maxWidth.value / LocalDensity.current.fontScale < 250
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Stamp("18 MAY")
                PosterTitle("MXP", size, if (printed) Faces.condensed else Faces.human)
                Text(if (tight) "Milan\nMalpensa" else "Milan Malpensa",
                    color = ink, style = MaterialTheme.typography.bodyMedium)
                Text("11:10", color = accent, style = MaterialTheme.typography.titleLarge)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null,
                Modifier.size(28.dp).align(Alignment.CenterVertically), tint = accent)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Stamp("19 MAY")
                PosterTitle("HND", size, if (printed) Faces.condensed else Faces.human)
                Text(if (tight) "Tokyo\nHaneda" else "Tokyo Haneda",
                    color = ink, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
                Text("07:30 +1", color = accent, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}

@Composable
internal fun FlightDuration() {
    Text(
        "13h 20m  ·  Local times", modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center
    )
}

@Composable
internal fun FlightStrip(printed: Boolean = false) {
    val accent = if (printed) Color(0xffb6311e) else persimmon
    val statusInk = if (printed) Color(0xff12614c) else lagoon
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val tight = maxWidth.value / LocalDensity.current.fontScale < 296
        if (tight) {
            Column(Modifier.padding(vertical = 10.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Stamp("NH 208", ink = accent)
                    Spacer(Modifier.weight(1f))
                    OnTime(ink = statusInk)
                }
                Stamp("MXP → HND  /  11:10")
            }
        } else {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.FlightTakeoff, null, Modifier.size(23.dp), tint = accent)
                Spacer(Modifier.width(8.dp))
                Text("NH 208", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.width(14.dp))
                Stamp("MXP → HND")
                Spacer(Modifier.weight(1f))
                OnTime(ink = statusInk)
            }
        }
    }
}

@Composable
internal fun PassingFacts(j: Journey, printed: Boolean, orbital: Boolean = false, compact: Boolean = false) {
    val ink = LocalContentColor.current
    val family = when {
        printed -> Faces.condensed
        orbital -> Faces.mono
        else -> Faces.human
    }
    val tint = when {
        printed -> Color(0xff91412a)
        orbital -> orbit
        else -> ink.copy(alpha = .8f)
    }
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = if (compact) 12.dp else 18.dp)) {
        val twoColumns = maxWidth.value / LocalDensity.current.fontScale < 225
        val size = if (twoColumns) posterSize(if (printed) .181f else .15f, 42)
            else posterSize(if (printed) .142f else .109f, if (printed) 54 else 44)
        @Composable
        fun fact(label: String, value: String, extra: String, gate: Boolean = false) {
            Column {
                Stamp(label, ink = tint, small = compact)
                Spacer(Modifier.height(3.dp))
                if (gate) GateValue(j, size, family, ink)
                else Text(
                    value, fontFamily = family, fontWeight = FontWeight.Bold,
                    fontSize = size.sp, lineHeight = (size * 1.12f).sp, letterSpacing = (-size * .02f).sp
                )
                Text(extra, color = ink, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (twoColumns) {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    fact("BOARDING", "10:25", "In 42 min")
                    fact("GATE", j.gate, "Terminal 1", gate = true)
                }
                if (j.page == Page.Flight) {
                    Spacer(Modifier.height(12.dp))
                    Text("Seat 14A  ·  Window", color = ink, style = MaterialTheme.typography.titleMedium)
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                fact("BOARDING", "10:25", "In 42 min")
                fact("GATE", j.gate, "Terminal 1", gate = true)
                fact("SEAT", "14A", "Window")
            }
        }
    }
}

@Composable
internal fun PaperTicket(content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides blueInk) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(paper),
            content = content
        )
    }
}

@Composable
internal fun TearLine() {
    val edge = MaterialTheme.colorScheme.surface
    Canvas(Modifier.fillMaxWidth().height(20.dp)) {
        drawLine(
            blueInk.copy(alpha = .53f),
            Offset(16.dp.toPx(), center.y), Offset(size.width - 16.dp.toPx(), center.y),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 5.dp.toPx()))
        )
        drawCircle(edge, center.y, Offset(0f, center.y))
        drawCircle(edge, center.y, Offset(size.width, center.y))
    }
}

@Composable
internal fun Airpost(j: Journey, compact: Boolean) {
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp)) {
        PaperTicket {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                val titleSize = posterSize(.296f, 114)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    PosterTitle("TOKYO", titleSize, Faces.condensed, spacing = -.03f)
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Stamp("18–26")
                        Stamp("MAY ’27")
                    }
                }
            }
            if (compact) {
                CompactBoard(j, printed = true)
                TearLine()
                TokyoBay()
            } else {
                TokyoBay()
                TearLine()
                Column(Modifier.padding(horizontal = 18.dp)) {
                    FlightStrip(printed = true)
                    HorizontalDivider(color = blueInk.copy(alpha = .26f))
                    GateNotice(j, paperMode = true)
                    PassingFacts(j, printed = true)
                }
            }
            ActionBar("Flight details", persimmon, night, j::flight, radius = 0)
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AirpostChecklist(Modifier.weight(1f))
            Spacer(Modifier.width(6.dp))
            ItineraryButton(j)
        }
    }
}

@Composable
internal fun PostFlight(j: Journey, compact: Boolean) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        PaperTicket {
            if (compact) {
                CompactBoard(j, printed = true)
            } else {
                Column(Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                    ServiceNumber(printed = true)
                    AirportPair(printed = true)
                    FlightDuration()
                }
                TearLine()
                Column(Modifier.padding(horizontal = 18.dp)) {
                    GateNotice(j, paperMode = true)
                    PassingFacts(j, printed = true)
                }
            }
            Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                retroBands.forEachIndexed { index, color ->
                    inkBox(color, size.width * index / 4, 0f, size.width / 4, size.height)
                }
            }
        }
    }
}
