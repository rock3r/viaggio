package dev.viaggio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The gate precedes the photograph on a narrow phone. On a short landscape pane
 *  the destination and photo form the left page, leaving the right for the flight. */
@Composable
internal fun Edition.CompactCover(j: Journey, short: Boolean, split: Boolean) {
    if (split) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(Modifier.weight(1f)) {
                CompactTitle(short = true)
                CompactItinerary(j, short = true)
            }
            Column(Modifier.weight(1.46f)) { CompactTicket(j) }
        }
    } else {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            CompactTitle(short)
            CompactTicket(j)
            Spacer(Modifier.height(12.dp))
            CompactItinerary(j, short)
        }
    }
}

@Composable
private fun Edition.CompactTitle(short: Boolean) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Display(
            if (this@CompactTitle == Edition.Dispatch) "TOKYO" else "Tokyo",
            max = if (short) 32 else 54,
            modifier = Modifier.weight(1f),
            bold = this@CompactTitle != Edition.Folio,
        )
        StyleButton()
    }
}

@Composable
private fun Edition.CompactTicket(j: Journey) {
    Column(
        Modifier.fillMaxWidth().clickable(
            role = Role.Button, onClickLabel = "Open flight details", onClick = j::flight,
        ),
    ) {
        Rule(bold = true)
        FlightLink(j, compact = true)
        CompactFacts(j)
        ChangedNote(j)
    }
}

@Composable
internal fun Edition.FlightLink(j: Journey, compact: Boolean) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 4.dp)) {
            Index("NH 208 · On time", color = ink, size = if (compact) 11 else 13)
            Index("MXP T1 → HND", color = sub, size = if (compact) 11 else 12)
        }
        if (j.tracking) {
            Icon(
                Icons.Rounded.NotificationsActive, "Tracking enabled",
                Modifier.padding(end = 8.dp).size(18.dp), tint = accent,
            )
        }
        Row(
            Modifier.background(accent, controlShape).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (compact) "Details" else "Flight details",
                color = paper, fontSize = 14.sp, fontWeight = FontWeight.Bold,
            )
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.padding(start = 4.dp).size(18.dp), paper)
        }
    }
}

@Composable
internal fun Edition.CompactFacts(j: Journey) {
    when (this) {
        Edition.Dispatch -> {
            Rule()
            GateBoard(j, compact = true)
            Rule(bold = true)
        }
        Edition.Interval -> ClockAndGate(j, compact = true)
        Edition.Aperture, Edition.Folio -> {
            Rule()
            Spacer(Modifier.height(12.dp))
            BoardingStrip(j, size = 34)
            Spacer(Modifier.height(12.dp))
            Rule()
        }
    }
}

@Composable
private fun Edition.CompactItinerary(j: Journey, short: Boolean) {
    Column(
        Modifier.fillMaxWidth().clickable(
            role = Role.Button, onClickLabel = "Open itinerary", onClick = j::plan,
        ),
    ) {
        val frame = Modifier.fillMaxWidth().height(
            when {
                short -> 68.dp
                this@CompactItinerary == Edition.Aperture -> 136.dp
                this@CompactItinerary == Edition.Folio -> 114.dp
                else -> 80.dp
            },
        )
        PhotoInsert(frame) {
            when (this@CompactItinerary) {
                Edition.Folio -> Box(Modifier.fillMaxSize()) {
                    TypePhoto(R.drawable.t_fuji, Modifier.matchParentSize(), BiasAlignment(0f, -.34f))
                    Canvas(Modifier.matchParentSize()) {
                        drawCircle(accent, size.height * .14f, Offset(size.width * .81f, size.height * .25f))
                    }
                }
                Edition.Dispatch -> Triptych(Modifier.fillMaxSize())
                Edition.Aperture -> TypePhoto(R.drawable.t_street, Modifier.fillMaxSize(), BiasAlignment(0f, .52f))
                Edition.Interval -> TypePhoto(R.drawable.t_street, frame, BiasAlignment(0f, .52f))
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Index("18–26 May", Modifier.weight(1f), ink)
            Index("Itinerary", color = accent)
            Icon(Icons.Rounded.ArrowOutward, null, Modifier.padding(start = 4.dp).size(18.dp), accent)
        }
    }
}
