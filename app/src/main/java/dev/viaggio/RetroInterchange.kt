package dev.viaggio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

// Four continuous lanes. Their station heights follow their labels, including at large font scales.
@Composable
internal fun RibbonBend(exit: Boolean = false) {
    Canvas(Modifier.fillMaxWidth().height(64.dp)) {
        scale(1f, if (exit) -1f else 1f) {
            val centerX = 88.dp.toPx()
            val endY = 64.dp.toPx()
            val stroke = 8.dp.toPx()
            retroBands.forEachIndexed { index, color ->
                val r = (60 - index * 8).dp.toPx()
                drawLine(color, Offset(centerX, endY - r), Offset(size.width, endY - r), stroke)
                drawArc(color, 180f, 90f, false, Offset(centerX - r, endY - r),
                    Size(r * 2, r * 2), style = Stroke(stroke))
            }
        }
    }
}

@Composable
internal fun Station(
    modifier: Modifier = Modifier, marker: Color? = chalk, current: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val ink = MaterialTheme.colorScheme.surface
    Column(
        modifier.fillMaxWidth().drawBehind {
            val width = 8.dp.toPx()
            retroBands.forEachIndexed { n, color ->
                inkBox(color, (24 + n * 8).dp.toPx(), 0f, width, size.height)
            }
            if (marker != null) {
                val center = Offset(40.dp.toPx(), 25.dp.toPx())
                drawCircle(ink, (if (current) 23 else 17).dp.toPx(), center)
                drawCircle(marker, (if (current) 17 else 11).dp.toPx(), center)
                if (current) drawCircle(ink, 7.dp.toPx(), center)
            }
        }.padding(start = 80.dp, end = 20.dp),
        content = content
    )
}

@Composable
internal fun Interchange(j: Journey, short: Boolean) {
    if (!short) Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            PosterTitle("TOKYO", posterSize(.376f, 104), Faces.condensed)
        }
        Column(horizontalAlignment = Alignment.End) {
            Stamp("18–26 MAY", ink = amber)
            ItineraryButton(j)
        }
    }
    RibbonBend()
    NextStation(j, details = false)
    AirportStations(details = false)
    RibbonBend(exit = true)
}

@Composable
internal fun LineFlight(j: Journey) {
    Spacer(Modifier.height(12.dp))
    RibbonBend()
    NextStation(j, details = true)
    AirportStations(details = true)
    RibbonBend(exit = true)
}

@Composable
private fun NextStation(j: Journey, details: Boolean) {
    Station(marker = amber, current = true) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 50.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.FlightTakeoff, null, Modifier.size(22.dp), tint = amber)
            Spacer(Modifier.width(6.dp))
            Text("NH 208", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            OnTime()
        }
        GateNotice(j)
        BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)) {
            val size = posterSize(.248f, 88)
            val room = maxWidth.value / LocalDensity.current.fontScale
            val contextStyle = if (room < 200) MaterialTheme.typography.bodyMedium
                else MaterialTheme.typography.bodyLarge
            // Equal halves keep the two labels, values and sublabels on common baselines.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Stamp("BOARDING", ink = amber)
                    PosterTitle("10:25", size, Faces.condensed, spacing = -.015f)
                    Text("In 42 min", style = contextStyle)
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                    Stamp("GATE", ink = amber)
                    GateValue(j, size, Faces.condensed, amber, lineHeight = 1.08f)
                    when {
                        room >= 282 -> Text("MXP · Terminal 1", style = contextStyle)
                        room >= 152 -> Text("Terminal 1", style = contextStyle)
                        else -> Text("T1", Modifier.semantics { contentDescription = "Terminal 1" }, style = contextStyle)
                    }
                }
            }
        }
        if (details) {
            Text("Seat 14A  ·  Window", style = MaterialTheme.typography.titleMedium)
            Text("13h 20m  ·  Local times", style = MaterialTheme.typography.bodyMedium)
        } else {
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = j::flight)
                    .padding(vertical = 12.dp).heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Flight details", Modifier.weight(1f), color = amber, style = MaterialTheme.typography.titleMedium)
                Box(Modifier.size(42.dp).background(amber, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = night)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun AirportStations(details: Boolean) {
    @Composable
    fun station(city: String, time: String, airport: String, date: String) {
        Station {
            HorizontalDivider()
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                if (maxWidth.value / LocalDensity.current.fontScale > 230) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(city, style = MaterialTheme.typography.titleLarge)
                        Text(time, style = MaterialTheme.typography.titleLarge)
                    }
                } else {
                    Column(Modifier.padding(top = 10.dp)) {
                        Text(city, style = MaterialTheme.typography.titleLarge)
                        Text(time, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
            Text(airport, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            if (details) Stamp(date, Modifier.padding(top = 4.dp), ink = lagoon)
            Spacer(Modifier.height(18.dp))
        }
    }
    station("Milan", "11:10", "MXP  ·  Malpensa", "18 MAY")
    station("Tokyo", "07:30 +1", "HND  ·  Haneda", "19 MAY")
}
