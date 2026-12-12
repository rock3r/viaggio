package dev.viaggio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun Edition.FlightLine(j: Journey, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.FlightTakeoff, null, Modifier.size(21.dp), tint = accent)
        Index("NH 208", Modifier.padding(horizontal = 10.dp), ink, 14)
        Box(Modifier.size(5.dp).background(accent, CircleShape))
        Index("On time", Modifier.padding(start = 9.dp), accent)
        if (j.tracking) {
            Icon(
                Icons.Rounded.NotificationsActive, "Tracking enabled",
                Modifier.padding(start = 8.dp).size(18.dp), tint = accent,
            )
        }
    }
}

@Composable
internal fun Edition.ChangedNote(j: Journey) {
    if (j.changed) {
        val announce = !LocalCompanion.current
        Text(
            "New gate ${j.gate} · Was B12",
            Modifier.fillMaxWidth().padding(vertical = 10.dp)
                .semantics { if (announce) liveRegion = LiveRegionMode.Polite },
            fontWeight = FontWeight.Bold, color = accent,
        )
    }
}

@Composable
internal fun Edition.BoardingStrip(j: Journey, size: Int = 36) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1.38f)) {
            Index("Boarding")
            Display("10:25", size)
        }
        Column(Modifier.weight(1.1f)) {
            Index(if (j.changed) "New gate" else "Gate")
            Typesetter(j.gate, gateChange = true) { Display(it, size, color = accent) }
        }
        Column(Modifier.weight(.9f)) {
            Index("Seat")
            Display("14A", size)
        }
    }
}

@Composable
internal fun Edition.Contents(j: Journey, compact: Boolean) {
    val embedded = LocalEmbeddedPlan.current
    if (compact || embedded) {
        Row(
            Modifier.fillMaxWidth().padding(start = margin, end = 10.dp, top = if (embedded) 16.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Display(if (this@Contents == Edition.Dispatch) "ITINERARY" else "Itinerary", if (compact) 32 else 52)
                Index("Tokyo · 18–26 May", color = sub)
            }
            if (!embedded) StyleButton()
        }
    } else if (this == Edition.Aperture) {
        Box(Modifier.fillMaxWidth()) {
            TypePhoto(R.drawable.t_street, Modifier.matchParentSize())
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(listOf(paper.copy(alpha = .74f), paper.copy(alpha = .57f), paper)),
                ),
            )
            Column(Modifier.fillMaxWidth()) {
                Masthead()
                Spacer(Modifier.height(38.dp))
                Display("Itinerary", 82, Modifier.padding(horizontal = margin))
                Index("Tokyo  /  18–26 May", Modifier.padding(horizontal = margin), ink)
            }
        }
    } else {
        Masthead()
        Column(Modifier.fillMaxWidth().padding(horizontal = margin)) {
            Rule(bold = this@Contents != Edition.Interval)
            when (this@Contents) {
                Edition.Aperture -> Unit // its masthead spans the full photograph above
                Edition.Folio -> {
                    Display("Itinerary", 68, bold = false)
                    TypePhoto(R.drawable.t_fuji, Modifier.fillMaxWidth().height(80.dp), BiasAlignment(0f, -.46f))
                    Index("Tokyo  /  18–26 May", Modifier.padding(top = 8.dp), ink)
                }
                Edition.Dispatch -> {
                    Display("ITINERARY", 94)
                    Index("MXP — HND  /  18–26 MAY", color = accent)
                }
                Edition.Interval -> {
                    Display("Tokyo", 64)
                    Index("Itinerary  /  18–26 May", color = accent)
                }
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = margin)) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = j::add, modifier = Modifier.weight(1.25f).heightIn(min = 48.dp),
                shape = controlShape, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Rounded.Add, null, Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add booking")
            }
            OutlinedButton(
                onClick = j::share, modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                shape = controlShape, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
            ) {
                Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
        }
        j.stops.forEachIndexed { index, stop ->
            if (j.stops.getOrNull(index - 1)?.date != stop.date) {
                if (index > 0) Spacer(Modifier.height(14.dp))
                DateSection(stop.date)
            } else {
                Rule()
            }
            StopRow(j, stop)
        }
    }
}

@Composable
private fun Edition.DateSection(date: String) {
    val label = Modifier.fillMaxWidth().semantics { heading() }
    when (this) {
        Edition.Folio -> {
            Rule(bold = true)
            Display(date, 32, label.padding(vertical = 7.dp), color = accent, bold = false)
        }
        Edition.Dispatch -> {
            Index(date, label.background(accent).padding(horizontal = 10.dp, vertical = 6.dp), paper)
        }
        Edition.Aperture -> {
            Rule()
            Index(date, label.padding(vertical = 12.dp), accent)
        }
        Edition.Interval -> {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Display(date, 30, Modifier.semantics { heading() }.padding(end = 14.dp), accent)
                Rule()
            }
        }
    }
}

@Composable
private fun Edition.StopRow(j: Journey, stop: Stop) {
    val activeFlight = stop == outbound
    val caption = if (activeFlight) {
        if (j.changed) "Boards 10:25 · Gate ${j.gate}\nWas B12 · Seat 14A"
        else "Boards 10:25 · Gate ${j.gate}"
    } else stop.note
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).clickable(
            role = Role.Button, onClickLabel = "Open booking",
        ) { j.open(stop) }.padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1.15f).padding(end = 6.dp)) {
            Display(stop.time, if (this@StopRow == Edition.Dispatch) 32 else 22)
            Index(if (activeFlight) "Departs" else stop.kind, color = if (activeFlight) accent else sub, size = 11)
        }
        Column(Modifier.weight(2.6f).padding(end = 8.dp)) {
            Text(
                stop.title, fontSize = if (this@StopRow == Edition.Folio) 20.sp else 17.sp,
                fontFamily = if (this@StopRow == Edition.Folio) face else Faces.sans,
                fontWeight = FontWeight.Bold,
            )
            if (caption.isNotBlank()) {
                Text(
                    caption, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium,
                    color = if (activeFlight) accent else sub,
                    fontWeight = if (activeFlight) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(21.dp), tint = ink)
    }
}

@Composable
internal fun Edition.FlightSheet(j: Journey, compact: Boolean) {
    if (compact) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            FlightLine(j, Modifier.padding(vertical = 8.dp))
            CompactFacts(j)
            ChangedNote(j)
            Route()
        }
    } else when (this) {
        Edition.Aperture -> {
            Box(Modifier.fillMaxWidth()) {
                TypePhoto(R.drawable.t_fuji, Modifier.matchParentSize())
                Box(
                    Modifier.matchParentSize().background(
                        Brush.verticalGradient(listOf(paper.copy(alpha = .8f), paper.copy(alpha = .57f), paper)),
                    ),
                )
                Column(Modifier.fillMaxWidth().padding(horizontal = margin, vertical = 16.dp)) {
                    FlightLine(j)
                    Spacer(Modifier.height(54.dp))
                    Route()
                }
            }
        }
        Edition.Folio -> {
            Column(Modifier.fillMaxWidth().padding(horizontal = margin)) {
                Rule(bold = true)
                Display("Milan to Tokyo", 47, Modifier.padding(vertical = 8.dp), bold = false)
                TypePhoto(R.drawable.t_fuji, Modifier.fillMaxWidth().height(106.dp), BiasAlignment(0f, -.46f))
                FlightLine(j, Modifier.padding(top = 14.dp, bottom = 8.dp))
                Route()
            }
        }
        Edition.Dispatch -> {
            Column(Modifier.fillMaxWidth().padding(horizontal = margin)) {
                Rule(bold = true)
                FlightLine(j, Modifier.padding(vertical = 10.dp))
                Rule()
                GateBoard(j)
                Rule(bold = true)
                Route()
            }
        }
        Edition.Interval -> {
            Column(Modifier.fillMaxWidth().padding(horizontal = margin)) {
                ClockAndGate(j, compact = false)
                Rule()
                FlightLine(j, Modifier.padding(vertical = 12.dp))
                Route()
            }
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = margin)) {
        if (!compact && (this@FlightSheet == Edition.Folio || this@FlightSheet == Edition.Aperture)) {
            Rule()
            Spacer(Modifier.height(14.dp))
            BoardingStrip(j, size = 44)
        }
        if (!compact) ChangedNote(j)
        Spacer(Modifier.height(12.dp))
        Rule()
        Text(
            "Terminal 1  ·  13h 20m  ·  Nonstop",
            Modifier.fillMaxWidth().padding(vertical = 14.dp), color = sub,
            style = MaterialTheme.typography.bodyMedium,
        )
        TrackToggle(j)
        if (!j.changed) {
            TextButton(
                onClick = j::changeGate,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = controlShape,
            ) { Text("Simulate gate change") }
        }
    }
}

@Composable
private fun Edition.Route() {
    var showMilanClock by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Index("18 May", color = ink)
            Display("MXP", 58)
            Text("Milan Malpensa", color = ink, style = MaterialTheme.typography.bodyMedium)
            Display("11:10", 29, Modifier.padding(top = 4.dp))
            Text("Milan time", color = ink, style = MaterialTheme.typography.bodyMedium)
        }
        Icon(
            Icons.AutoMirrored.Rounded.ArrowForward, null,
            Modifier.padding(horizontal = 8.dp).size(34.dp), tint = accent,
        )
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Index("19 May", color = ink)
            Display("HND", 58)
            Text("Tokyo Haneda", color = ink, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
            // 19 May is the arrival date on both clocks for this fixture.
            val remainingCity = if (showMilanClock) "Tokyo" else "Milan"
            Typesetter(
                showMilanClock,
                Modifier.heightIn(min = 48.dp).clickable(
                    role = Role.Button, onClickLabel = "Show arrival in $remainingCity time",
                ) { showMilanClock = !showMilanClock },
            ) { milan ->
                Column(horizontalAlignment = Alignment.End) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.SwapVert, null, Modifier.size(19.dp), tint = accent)
                        Display(if (milan) "00:30" else "07:30", 29, Modifier.padding(top = 4.dp), accent)
                    }
                    Text(
                        if (milan) "Milan time" else "Tokyo time", color = ink,
                        textAlign = TextAlign.End, style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun Edition.TrackToggle(j: Journey) {
    Box(
        Modifier.fillMaxWidth().clip(controlShape).background(accent)
            .toggleable(j.tracking, role = Role.Switch) { j.toggleTracking() }
            .heightIn(min = 56.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Typesetter(j.tracking) { checked ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    if (checked) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                    null, Modifier.size(21.dp), tint = paper,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    if (checked) "Stop tracking" else "Track flight",
                    color = paper, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                )
            }
        }
    }
}
