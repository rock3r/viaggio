package dev.viaggio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

@Composable
internal fun Edition.Masthead() {
    Row(
        Modifier.fillMaxWidth().padding(start = margin, end = 10.dp).heightIn(min = 60.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Four mastheads, with the style picker in the same position in each.
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            when (this@Masthead) {
                Edition.Aperture -> {
                    Canvas(Modifier.size(24.dp)) {
                        val d = size.width
                        val wing = Path().apply {
                            moveTo(0f, .20f * d)
                            lineTo(.36f * d, .20f * d)
                            lineTo(.48f * d, .59f * d)
                            lineTo(.8f * d, 0f)
                            lineTo(d, 0f)
                            lineTo(.46f * d, d)
                            lineTo(.27f * d, d)
                            close()
                        }
                        drawPath(wing, accent)
                    }
                    Text(
                        "viaggio", Modifier.padding(start = 7.dp), fontFamily = face, fontSize = 23.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = (-.05).em,
                    )
                }
                Edition.Folio -> {
                    Box(Modifier.size(16.dp).background(accent, CircleShape))
                    Text(
                        "Viaggio", Modifier.padding(start = 8.dp), fontSize = 24.sp,
                        fontFamily = face, letterSpacing = (-.04).em, fontWeight = FontWeight.Bold,
                    )
                }
                Edition.Dispatch -> {
                    Icon(Icons.Rounded.FlightTakeoff, null, Modifier.size(26.dp), tint = accent)
                    Index("Viaggio  /  18 May", Modifier.padding(start = 10.dp), ink)
                }
                Edition.Interval -> {
                    Canvas(Modifier.size(24.dp)) {
                        drawCircle(accent, style = Stroke(width = 2.dp.toPx()))
                        drawLine(accent, center, Offset(size.width * .78f, size.height * .26f), 2.dp.toPx())
                        drawLine(accent, center, Offset(size.width * .31f, size.height * .29f), 2.dp.toPx())
                    }
                    Index("Tue, 18 May", Modifier.padding(start = 10.dp), ink)
                }
            }
        }
        StyleButton()
    }
}

/** A photograph fading into the instrument panel. All type is live Compose text. */
@Composable
internal fun ApertureCover(j: Journey) = with(Edition.Aperture) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val window = (maxWidth * .38f).coerceIn(108.dp, 218.dp)
        TypePhoto(R.drawable.t_street, Modifier.matchParentSize(), Alignment.BottomCenter)
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to paper.copy(alpha = .80f), .25f to Color.Transparent,
                    .38f to Color.Transparent, .63f to paper.copy(alpha = .60f), 1f to paper,
                ),
            ),
        )
        Column(Modifier.fillMaxWidth()) {
            Masthead()
            Column(
                Modifier.fillMaxWidth().clickable(
                    role = Role.Button, onClickLabel = "Open itinerary", onClick = j::plan,
                ).padding(horizontal = margin),
            ) {
                PhotoInsert(Modifier.fillMaxWidth().height(window)) { /* The full cover is already behind us. */ }
                Display("Tokyo", 158, Modifier.fillMaxWidth(), spacing = -.072f)
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Index("18–26 May 2027", Modifier.weight(1f), ink)
                    Text("Itinerary", fontWeight = FontWeight.Bold, color = accent)
                    Icon(Icons.Rounded.ArrowOutward, null, Modifier.padding(start = 4.dp).size(20.dp), accent)
                }
            }
        }
    }
    Column(
        Modifier.fillMaxWidth().clickable(
            role = Role.Button, onClickLabel = "Open flight details", onClick = j::flight,
        ).padding(horizontal = margin, vertical = 14.dp),
    ) {
        Rule()
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                FlightLine(j)
                Display("MXP → HND", 46, Modifier.padding(top = 5.dp))
            }
            DetailsAction()
        }
        Spacer(Modifier.height(20.dp))
        BoardingStrip(j)
        ChangedNote(j)
    }
}

/** The date line and photograph work together as the contents link. */
@Composable
internal fun FolioCover(j: Journey) = with(Edition.Folio) {
    Masthead()
    Column(
        Modifier.fillMaxWidth().clickable(
            role = Role.Button, onClickLabel = "Open itinerary", onClick = j::plan,
        ).padding(horizontal = margin),
    ) {
        Rule(bold = true)
        Display("Tokyo", 142, Modifier.fillMaxWidth(), align = TextAlign.Center, bold = false, spacing = -.065f)
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Index("18–26 May 2027", Modifier.weight(1f), ink)
            Text("Itinerary", fontFamily = face, fontSize = 18.sp, color = accent)
            Icon(Icons.Rounded.ArrowOutward, null, Modifier.padding(start = 6.dp).size(19.dp), tint = accent)
        }
        FujiPrint()
    }
    Column(
        Modifier.fillMaxWidth().clickable(
            role = Role.Button, onClickLabel = "Open flight details", onClick = j::flight,
        ).padding(horizontal = margin, vertical = 20.dp),
    ) {
        FlightLine(j)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 10.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Display("Milan to Tokyo", 43, Modifier.weight(1f), bold = false)
            DetailsAction()
        }
        Rule()
        Spacer(Modifier.height(14.dp))
        BoardingStrip(j)
        ChangedNote(j)
    }
}

@Composable
internal fun Edition.FujiPrint() {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        PhotoInsert(Modifier.fillMaxWidth().height((maxWidth * .53f).coerceIn(164.dp, 276.dp))) {
            Box(Modifier.fillMaxSize()) {
                TypePhoto(R.drawable.t_fuji, Modifier.matchParentSize(), BiasAlignment(0f, -.26f))
                // A single spot ink over a monochrome landscape.
                Canvas(Modifier.matchParentSize()) {
                    drawCircle(accent, size.minDimension * .14f, Offset(size.width * .81f, size.height * .25f))
                }
            }
        }
    }
}

/** An information-first departure board. The destination strip doubles as access to the plan. */
@Composable
internal fun DispatchCover(j: Journey) = with(Edition.Dispatch) {
    Masthead()
    Column(
        Modifier.fillMaxWidth().clickable(
            role = Role.Button, onClickLabel = "Open itinerary", onClick = j::plan,
        ).padding(horizontal = margin),
    ) {
        Rule(bold = true)
        Display("TOKYO", 183, Modifier.fillMaxWidth(), spacing = -.035f)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            PhotoInsert(Modifier.fillMaxWidth().height((maxWidth * .32f).coerceIn(104.dp, 186.dp))) {
                Triptych(Modifier.fillMaxSize())
            }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 50.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Index("18–26 May", Modifier.weight(1f), ink)
            Index("Itinerary", color = accent)
            Icon(Icons.Rounded.ArrowOutward, null, Modifier.padding(start = 5.dp).size(18.dp), accent)
        }
        Rule(bold = true)
    }
    Column(
        Modifier.fillMaxWidth().clickable(
            role = Role.Button, onClickLabel = "Open flight details", onClick = j::flight,
        ).padding(horizontal = margin),
    ) {
        FlightLink(j, compact = false)
        Rule()
        GateBoard(j)
        ChangedNote(j)
        Rule(bold = true)
    }
}

@Composable
internal fun Edition.Triptych(modifier: Modifier) {
    Box(modifier) {
        TypePhoto(R.drawable.t_street, Modifier.matchParentSize(), BiasAlignment(0f, .4f))
        Canvas(Modifier.matchParentSize()) {
            for (p in listOf(.5f, .75f)) {
                val x = size.width * p
                drawLine(paper, Offset(x, 0f), Offset(x, size.height), 4.dp.toPx())
            }
        }
    }
}

@Composable
internal fun Edition.GateBoard(j: Journey, compact: Boolean = false) {
    val gateWeight = 1.17f
    Row(
        Modifier.fillMaxWidth().drawBehind {
            val x = size.width * gateWeight / (1 + gateWeight)
            drawLine(faint, Offset(x, 0f), Offset(x, size.height), 1.dp.toPx())
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val changed = j.changed
        Column(
            Modifier.weight(gateWeight).background(if (changed) accent else paper)
                .padding(start = if (changed) 8.dp else 0.dp, end = if (changed) 6.dp else 14.dp, top = 10.dp, bottom = 10.dp),
        ) {
            Index(if (changed) "New gate" else "Gate", color = if (changed) paper else ink)
            Typesetter(j.gate, gateChange = true) {
                Display(it, if (compact) 88 else 144, color = if (changed) paper else accent)
            }
        }
        Column(Modifier.weight(1f).padding(start = 15.dp, top = 10.dp, bottom = 10.dp)) {
            Index("Boarding", color = ink)
            Display("10:25", if (compact) 29 else 46)
            Rule()
            Index("Seat", Modifier.padding(top = 6.dp), ink)
            Display("14A", if (compact) 29 else 46)
        }
    }
}

@Composable
internal fun IntervalCover(j: Journey) = with(Edition.Interval) {
    Masthead()
    Column(Modifier.fillMaxWidth().padding(horizontal = margin)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 68.dp).clickable(
                role = Role.Button, onClickLabel = "Open itinerary", onClick = j::plan,
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Display("Tokyo", 84, spacing = -.06f)
                Index("18–26 May  •  Itinerary", Modifier.padding(vertical = 6.dp))
            }
            Icon(Icons.Rounded.ArrowOutward, null, Modifier.size(34.dp), tint = accent)
        }
        Spacer(Modifier.height(18.dp))
        Box(Modifier.fillMaxWidth()) {
            BoardingClock(Modifier.fillMaxWidth(.56f))
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                TypePhoto(R.drawable.t_street, Modifier.fillMaxWidth(.40f).fillMaxHeight())
            }
        }
        Spacer(Modifier.height(22.dp))
        Rule()
        Column(
            Modifier.fillMaxWidth().clickable(
                role = Role.Button, onClickLabel = "Open flight details", onClick = j::flight,
            ).padding(vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FlightLine(j, Modifier.weight(1f))
                Index("MXP T1 → HND", color = ink)
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1.2f)) {
                    Index(if (j.changed) "New gate" else "Gate")
                    Typesetter(j.gate, gateChange = true) { Display(it, 54, color = accent) }
                }
                Column(Modifier.weight(1f)) {
                    Index("Seat")
                    Display("14A", 54)
                }
                DetailsAction()
            }
            ChangedNote(j)
        }
    }
}

@Composable
internal fun Edition.ClockAndGate(j: Journey, compact: Boolean) {
    Row(Modifier.fillMaxWidth()) {
        BoardingClock(Modifier.weight(1.3f), compact)
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Rule(bold = true)
            Index(if (j.changed) "New gate" else "Gate", Modifier.padding(top = 12.dp), ink)
            Typesetter(j.gate, gateChange = true) {
                Display(it, if (compact) 38 else 62, color = accent)
            }
            Index("Seat", Modifier.padding(top = 8.dp), ink)
            Display("14A", if (compact) 30 else 52)
        }
    }
}

@Composable
internal fun Edition.BoardingClock(modifier: Modifier = Modifier, compact: Boolean = false) {
    var absolute by rememberSaveable { mutableStateOf(false) }
    val action = if (absolute) "Show minutes until boarding" else "Show boarding time"
    Column(
        modifier.clickable(role = Role.Button, onClickLabel = action) { absolute = !absolute },
    ) {
        Rule(bold = true)
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (compact) 34.dp else 50.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Index(if (absolute) "Boarding" else "Boards in", Modifier.weight(1f), ink)
            Icon(Icons.Rounded.SwapVert, null, tint = accent)
        }
        Typesetter(absolute, Modifier.fillMaxWidth()) { isTime ->
            Column(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth().height(if (compact) 76.dp else 144.dp), contentAlignment = Alignment.CenterStart) {
                    Display(
                        text = if (isTime) "10:25" else "42",
                        max = 192, modifier = Modifier.fillMaxWidth(), color = accent,
                        spacing = -.075f,
                    )
                }
                Text(
                    if (isTime) "Milan time" else "min · 10:25",
                    fontSize = if (compact) 17.sp else 21.sp, fontFamily = face, color = accent,
                )
            }
        }
        MinuteScale(absolute)
        Spacer(Modifier.height(if (compact) 8.dp else 16.dp))
    }
}

@Composable
private fun Edition.DetailsAction() {
    Row(
        Modifier.padding(start = 12.dp).background(accent, controlShape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Details", fontWeight = FontWeight.Bold, color = paper, fontSize = 14.sp)
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.padding(start = 5.dp).size(18.dp), paper)
    }
}
