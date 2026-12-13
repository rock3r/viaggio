@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
package dev.viaggio

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// A single transit line belongs to the itinerary. On wide screens the other pane
// is a departure board or a booking, never a second copy of this route.
@Composable
internal fun TokyoRoute(model: TripModel, journey: Journey) {
    val scheme = MaterialTheme.colorScheme
    val current = when (model.pages.last()) {
        Page.Booking -> model.selected
        Page.Add -> model.editing
        else -> outbound
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(scheme.surfaceContainerLow)) {
        val tight = maxHeight < 450.dp
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start=18.dp, end=4.dp).heightIn(min=if(tight) 52.dp else 80.dp),
                verticalAlignment=Alignment.CenterVertically) {
                Text(if (journey.page == Page.Plan) "ITINERARY" else "TOKYO",fontFamily=Faces.condensed,fontWeight=FontWeight.Bold,
                    fontSize=if(tight) 32.sp else 44.sp,modifier=Modifier.weight(1f).semantics { heading() })
                IconButton(journey::add) { Icon(Icons.Rounded.Add,"Add booking",tint=amber) }
                StyleButton()
            }
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom=12.dp)) {
                val lineSize = 4.dp
                Canvas(Modifier.fillMaxWidth().height(32.dp)) {
                    val width=lineSize.toPx()
                    val r=30.dp.toPx()
                    val corner=Offset(50.dp.toPx(),size.height)
                    retroBands.forEachIndexed { index,color ->
                        val radius=r-index*width
                        drawLine(color, Offset(corner.x,size.height-radius),Offset(size.width,size.height-radius),width)
                        drawArc(color,180f,90f,false,corner-Offset(radius,radius),Size(radius*2,radius*2),style=Stroke(width))
                    }
                }
                journey.stops.forEachIndexed { index, stop ->
                    val marked = current == stop
                    val last = index == journey.stops.lastIndex
                    val ink=if(marked) amber else scheme.onSurface
                    Row(Modifier.fillMaxWidth().drawBehind {
                        val width=lineSize.toPx()
                        val y=size.height/2
                        retroBands.forEachIndexed { n,band ->
                            drawRect(band,Offset(18.dp.toPx()+n*width,0f),Size(width,if(last)y else size.height))
                        }
                        val station=Offset(26.dp.toPx(),y)
                        drawCircle(scheme.surfaceContainerLow, (if(marked) 15 else 12).dp.toPx(),station)
                        drawCircle(ink,(if(marked) 11 else 7).dp.toPx(),station)
                        drawCircle(scheme.surfaceContainerLow, (if(marked) 5 else 3).dp.toPx(),station)
                    }.retroPress({ journey.open(stop) },if(stop == outbound)"Open flight details" else "Open ${stop.kind.lowercase()}")
                        .semantics { selected=marked }.padding(start=46.dp,end=8.dp),
                        verticalAlignment=Alignment.CenterVertically){
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if(marked) amber.copy(alpha=.14f) else Color.Transparent)
                            .heightIn(min=if(tight) 48.dp else 80.dp)
                            .padding(horizontal=10.dp,vertical=if(tight) 2.dp else 10.dp),
                            verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)){
                                Text(stop.title,style=MaterialTheme.typography.titleMedium,color=ink)
                                Text("${stop.date}  ·  ${stop.kind}",style=MaterialTheme.typography.bodyMedium,color=scheme.onSurfaceVariant)
                            }
                            Column(Modifier.padding(start=5.dp),horizontalAlignment=Alignment.End) {
                                if (stop == outbound) Text("Departs", style=MaterialTheme.typography.labelMedium, color=ink)
                                Text(stop.time,fontFamily=Faces.mono,fontWeight=FontWeight.Bold,fontSize=14.sp,color=ink)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BoardingSummary(j: Journey) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val short = maxHeight < 495.dp
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
        ) {
            Text("Milan to Tokyo", Modifier.padding(horizontal = 18.dp).semantics { heading() },
                style = MaterialTheme.typography.headlineLarge)
            BoardingBoard(j, short, summary = true)
            Button(j::flight, Modifier.padding(horizontal = 18.dp).fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(10.dp)) {
                Text("Flight details", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                Icon(Icons.Rounded.FlightTakeoff, null)
            }
        }
    }
}

@Composable
internal fun BoardingBoard(j: Journey, short: Boolean, summary: Boolean = false) {
    val ink = MaterialTheme.colorScheme
    val state by animateColorAsState(if(j.changed) amber else ink.surfaceContainerHigh,
        MaterialTheme.motionScheme.defaultEffectsSpec(),label="Gate change")
    val onGate = if (j.changed) night else amber
    val vertical = if(short) 7.dp else 16.dp
    Column(Modifier.fillMaxWidth().padding(horizontal=18.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom=vertical),verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Rounded.FlightTakeoff,null,Modifier.size(20.dp),tint=amber)
            Text("NH 208",Modifier.weight(1f).padding(start=8.dp),style=MaterialTheme.typography.titleMedium)
            OnTime()
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val scale = LocalDensity.current.fontScale
            val point = (maxWidth.value*.169f / scale).coerceIn(28f,if(short) 58f else 84f)
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min),verticalAlignment=Alignment.CenterVertically) {
                Column(Modifier.weight(1.05f).padding(vertical=vertical)){
                    Stamp("BOARDING",ink=ink.onSurfaceVariant)
                    PosterTitle("10:25",point,Faces.condensed)
                    Text("In 42 min",style=MaterialTheme.typography.bodyMedium)
                }
                Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).drawBehind { drawRect(state) }
                    .semantics(mergeDescendants=true) { liveRegion=LiveRegionMode.Polite }
                    .padding(horizontal=14.dp,vertical=vertical),verticalArrangement=Arrangement.Center) {
                    Stamp(if(j.changed)"NEW GATE" else "GATE",ink=onGate)
                    PosterTitle(j.gate,point,Faces.condensed,color=onGate)
                    Text(if(j.changed)"Was B12" else "Terminal 1",color=if(j.changed)night else chalk,style=MaterialTheme.typography.bodyMedium)
                }
            }
        }
        FlowRow(Modifier.fillMaxWidth().padding(vertical=vertical),horizontalArrangement=Arrangement.SpaceBetween){
            Text("MXP · Terminal 1",style=MaterialTheme.typography.titleMedium)
            Text("Seat 14A · Window",style=MaterialTheme.typography.titleMedium)
        }
        if (!short && !summary) FlightTimes(j)
    }
    if (summary) return
    FlightActions(LINES, j)
    if(short) Column(Modifier.padding(horizontal=18.dp)) { FlightTimes(j) }
}

@Composable
private fun FlightTimes(j: Journey) {
    var transfer by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    HorizontalDivider()
    Row(Modifier.fillMaxWidth().padding(vertical=12.dp),verticalAlignment=Alignment.CenterVertically){
        Column(Modifier.weight(1f)) {
            Text("Milan",style=MaterialTheme.typography.titleLarge)
            Text("18 May · 11:10")
        }
        Icon(Icons.Rounded.Flight,null,Modifier.padding(horizontal=6.dp),tint=amber)
        Column(Modifier.weight(1f),horizontalAlignment=Alignment.End) {
            Text("Tokyo",style=MaterialTheme.typography.titleLarge)
            Text("19 May · 07:30")
        }
    }
    Text("Haneda · 13h 20m · Local times",color=MaterialTheme.colorScheme.onSurfaceVariant)
    TextButton(onClick = { transfer = true }) { Text("Show train transfer at Haneda") }
    if (transfer) TransferSign(baseTrip[2], { transfer = false }) { transfer = false; j.open(baseTrip[2]) }
}
