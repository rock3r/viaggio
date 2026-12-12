package dev.viaggio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun RetroPlan(i: Int, j: Journey, short: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val isPrint = i == POST
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
        Stamp("TOKYO  /  18–26 MAY 2027", ink = scheme.primary)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val condensed = i == LINES || isPrint
            val size = posterSize(if (condensed) .207f else .177f, if (short) 32 else 76)
            PosterTitle(
                if (condensed) "ITINERARY" else "Itinerary", size,
                when (i) {
                    GLOW -> Faces.human
                    SPACE -> Faces.sans
                    else -> Faces.condensed
                }
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val shape = if (i == GLOW) CircleShape else RoundedCornerShape(8.dp)
            Button(
                onClick = j::add, shape = shape,
                modifier = Modifier.weight(1.45f).heightIn(min = 50.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.Add, null, Modifier.size(19.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add booking")
            }
            OutlinedButton(
                onClick = j::share, shape = shape,
                modifier = Modifier.weight(1f).heightIn(min = 50.dp),
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp)
            ) {
                Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
        }
        GateNotice(j)
    }
    val days = j.stops.groupBy { it.date }
    when (i) {
        POST -> Column(
            Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            days.forEach { (date, stops) ->
                PaperTicket {
                    Stamp(date.uppercase(), Modifier.fillMaxWidth()
                        .background(Color(0xfffac274)).padding(horizontal = 18.dp, vertical = 12.dp))
                    stops.forEachIndexed { index, stop ->
                        if (index > 0) TearLine()
                        StopLine(i, j, stop, Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
        LINES -> {
            RibbonBend()
            days.forEach { (date, stops) ->
                Station(marker = null) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            date.uppercase(), Modifier.semantics { heading() }, color = amber,
                            fontFamily = Faces.condensed, fontWeight = FontWeight.Bold,
                            fontSize = 26.sp, lineHeight = 30.sp
                        )
                        Spacer(Modifier.width(14.dp))
                        HorizontalDivider(Modifier.weight(1f), color = amber.copy(alpha = .65f), thickness = 2.dp)
                    }
                }
                for (stop in stops) {
                    Station(
                        marker = if (stop == outbound) amber else chalk,
                        current = stop == outbound
                    ) {
                        StopLine(i, j, stop)
                        if (stop != stops.last()) HorizontalDivider()
                    }
                }
            }
            RibbonBend(exit = true)
        }
        else -> Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            days.forEach { (date, stops) ->
                if (i == GLOW) {
                    Text(date, Modifier.padding(vertical = 12.dp),
                        color = persimmon, style = MaterialTheme.typography.titleLarge)
                } else {
                    Stamp(date.uppercase(), Modifier.fillMaxWidth().drawBehind {
                        inkBox(orbit, 0f, 0f, 4.dp.toPx(), size.height)
                    }.padding(horizontal = 14.dp, vertical = 8.dp), ink = orbit)
                }
                for (stop in stops) {
                    StopLine(i, j, stop)
                    HorizontalDivider()
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun StopLine(i: Int, j: Journey, stop: Stop, modifier: Modifier = Modifier) {
    val ink = LocalContentColor.current
    val accent = if (i == POST) Color(0xffa63118) else MaterialTheme.colorScheme.primary
    val symbol = when (stop.kind) {
        "Flight" -> Icons.Rounded.FlightTakeoff
        "Train" -> Icons.Rounded.Train
        "Hotel" -> Icons.Rounded.Hotel
        else -> Icons.Rounded.LocalParking
    }
    val highlighted = stop == outbound
    BoxWithConstraints(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = { j.open(stop) }).then(modifier)
            .padding(vertical = 12.dp)
    ) {
        val tight = maxWidth.value / LocalDensity.current.fontScale < 280
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (i == GLOW && !tight) {
                Box(
                    Modifier.size(44.dp).background(if (highlighted) accent else ink.copy(alpha = .09f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(symbol, null, Modifier.size(22.dp), tint = if (highlighted) night else ink)
                }
                Spacer(Modifier.width(12.dp))
            } else if (i == SPACE && !tight) {
                Text(stop.time, Modifier.width(78.dp), color = orbit, fontFamily = Faces.mono,
                    fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (i != GLOW || tight) {
                        Icon(symbol, null, Modifier.size(17.dp), tint = accent)
                        Spacer(Modifier.width(6.dp))
                    }
                    val time = if (i == SPACE && !tight) "" else "${stop.time}  "
                    Stamp("$time${stop.kind.uppercase()}", ink = accent, small = true)
                }
                Text(stop.title, Modifier.padding(vertical = 2.dp),
                    fontFamily = Faces.human, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp)
                if (stop.note.isNotBlank()) {
                    Text(stop.note, style = MaterialTheme.typography.bodyMedium, color = ink.copy(alpha = .82f))
                }
                if (highlighted) {
                    Text("Board 10:25  ·  Gate ${j.gate}", color = accent, style = MaterialTheme.typography.labelLarge)
                }
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, Modifier.size(24.dp), tint = ink)
        }
    }
}
