@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Four continuous lanes. Their station heights follow their labels, including at large font scales.
@Composable
internal fun RibbonBend(exit: Boolean = false, gateChanged: Boolean? = null) {
    val target = if (gateChanged == true) 1f else 0f
    val signal by if (LocalCompanion.current) rememberUpdatedState(target) else
        animateFloatAsState(target, MotionScheme.standard().defaultSpatialSpec(), label = "Interchange signal")
    val ink = MaterialTheme.colorScheme.surface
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
            // Move the direction markers toward the active station only on an actual gate update.
            if (gateChanged != null && size.width >= 224.dp.toPx()) {
                val distance = size.width - 188.dp.toPx()
                val x = size.width - 72.dp.toPx() - signal * distance
                repeat(3) { n ->
                    val tip = Offset(x + 18.dp.toPx() * n, 16.dp.toPx())
                    val wing = 13.dp.toPx()
                    val strokeWidth = 5.dp.toPx()
                    drawLine(ink, tip + Offset(wing, -wing), tip + Offset(-1.dp.toPx(), 1.dp.toPx()), strokeWidth)
                    drawLine(ink, tip + Offset(wing, wing), tip + Offset(-1.dp.toPx(), -1.dp.toPx()), strokeWidth)
                }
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
    RibbonBend(gateChanged = j.changed)
    NextStation(j, details = false)
    AirportStations(j, details = false)
    RibbonBend(exit = true)
}

@Composable
internal fun LineFlight(j: Journey) {
    Spacer(Modifier.height(12.dp))
    RibbonBend(gateChanged = j.changed)
    NextStation(j, details = true)
    AirportStations(j, details = true)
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
                Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).retroPress(j::flight)
                    .padding(vertical = 8.dp).heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Flight details", Modifier.weight(1f), color = amber, style = MaterialTheme.typography.titleMedium)
                Box(Modifier.size(42.dp).background(amber, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = night)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun AirportStations(j: Journey, details: Boolean) {
    val train = baseTrip.first { it.kind == "Train" }
    var transfer by rememberSaveable { mutableStateOf(false) }
    @Composable
    fun station(city: String, time: String, airport: String, date: String, arrival: Boolean = false) {
        Station(marker = if (arrival) lagoon else chalk) {
            HorizontalDivider()
            val link = if (arrival) Modifier.clip(RoundedCornerShape(6.dp))
                .retroPress({ transfer = true }, "Show train transfer at Haneda") else Modifier
            Column(Modifier.fillMaxWidth().then(link)) {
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
                FlowRow(
                    Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(airport, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                    if (arrival) Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Train, null, Modifier.size(18.dp), tint = lagoon)
                        Text("Transfer", Modifier.padding(horizontal = 4.dp), color = lagoon, style = MaterialTheme.typography.labelLarge)
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(16.dp), tint = lagoon)
                    }
                }
                if (details) Stamp(date, Modifier.padding(top = 4.dp), ink = lagoon)
                Spacer(Modifier.height(12.dp))
            }
        }
    }
    station("Milan", "11:10", "MXP  ·  Malpensa", "18 MAY")
    station("Tokyo", "07:30 +1", "HND  ·  Haneda", "19 MAY", arrival = true)
    if (transfer) TransferSign(train, { transfer = false }) {
        transfer = false
        j.open(train)
    }
}

/** In the arrivals hall, turn the connection into a question a local can read. */
@Composable
internal fun TransferSign(train: Stop, onClose: () -> Unit, onTrain: () -> Unit) {
    var japanese by rememberSaveable { mutableStateOf(false) }
    RetroSheet("Haneda transfer", onClose) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Stamp("19 MAY  /  TOKYO TIME", ink = lagoon)
            Text("Land at 07:30  ·  1h 35m until the train", style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(chalk)) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Stamp("KEIKYU AIRPORT LINE", ink = blueInk)
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        PosterTitle("SHINAGAWA", posterSize(.212f, 88), Faces.condensed, color = night)
                    }
                    Text("${train.time}  ·  Platform 2", color = blueInk, style = MaterialTheme.typography.titleLarge)
                }
                RailIllustration(japanese)
                Column(Modifier.padding(16.dp).semantics(mergeDescendants = true) {
                    liveRegion = LiveRegionMode.Polite
                }) {
                    val spatial = MotionScheme.standard()
                    val effects = MaterialTheme.motionScheme
                    AnimatedVisibility(
                        visible = japanese,
                        enter = expandVertically(spatial.defaultSpatialSpec(), expandFrom = Alignment.Top) +
                            fadeIn(effects.defaultEffectsSpec()),
                        exit = shrinkVertically(spatial.fastSpatialSpec(), shrinkTowards = Alignment.Top) +
                            fadeOut(effects.fastEffectsSpec())
                    ) {
                        Text(
                            "品川駅に行きたいです。京急線の乗り場はどこですか？",
                            modifier = Modifier.padding(bottom = 8.dp),
                            color = night, fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge.copy(
                                localeList = LocaleList("ja-JP"), fontSize = 25.sp, lineHeight = 36.sp
                            )
                        )
                    }
                    Text("I’m going to Shinagawa Station. Where do I catch the Keikyu Line?",
                        color = blueInk, style = MaterialTheme.typography.bodyLarge)
                }
            }
            Spacer(Modifier.height(16.dp))
            ActionBar(if (japanese) "English only" else "Ask in Japanese", amber, night,
                { japanese = !japanese }, icon = Icons.Rounded.Translate)
            TextButton(onClick = onTrain, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("View train booking")
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
            }
        }
    }
}

@Composable
private fun RailIllustration(japanese: Boolean) {
    // One train arrives as the card turns bilingual. Never move the station name or schedule.
    val slide by animateFloatAsState(
        if (japanese) 1f else 0f, MotionScheme.standard().defaultSpatialSpec(), label = "Keikyu arrival"
    )
    Canvas(Modifier.fillMaxWidth().aspectRatio(400f / 78f).clipToBounds()) {
        scale(size.width / 400f, size.height / 78f, Offset.Zero) {
            inkBox(blueInk, 0f, 0f, 400f, 78f)
            retroBands.forEachIndexed { index, color ->
                inkBox(color, 0f, 17f + index * 10, 400f, 10f)
            }
            inkBox(chalk, 0f, 68f, 400f, 2f)
            translate(56f + slide * 167f, 0f) {
                repeat(4) { car ->
                    translate(156f * car, 0f) {
                        val paint = Color(0xffcc3828)
                        for (x in listOf(22f, 128f)) {
                            drawCircle(night, 8f, Offset(x, 60f))
                            drawCircle(chalk, 3f, Offset(x, 60f))
                        }
                        drawRoundRect(paint, Offset(0f, 7f), Size(153f, 54f), CornerRadius(8f))
                        inkBox(chalk, 0f, 17f, 153f, 29f)
                        inkBox(night, 0f, 19f, 21f, 25f)
                        for (window in 0..5) {
                            val x = 26f + 21f * window
                            if (window == 0 || window == 5) inkBox(chalk, x - 1f, 16f, 19f, 42f)
                            drawRoundRect(blueInk, Offset(x, 20f), Size(17f, 20f), CornerRadius(2f))
                        }
                        drawCircle(amber, 3.5f, Offset(8f, 52f))
                        inkBox(chalk, 8f, 9f, 12f, 4f)
                    }
                }
            }
        }
    }
}
