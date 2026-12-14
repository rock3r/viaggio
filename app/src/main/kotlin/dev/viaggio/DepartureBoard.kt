@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DepartureBoard(study: Study, close: () -> Unit, details: () -> Unit) {
    val approach = remember { Animatable(0f) }
    val movement = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(Unit) { approach.animateTo(1f, movement) }
    BoxWithConstraints(Modifier.fillMaxSize().background(study.colors.surface)) {
        val short = maxHeight < 510.dp
        val horizontal = maxWidth >= 600.dp
        val inset = if (short) 14.dp else 26.dp
        val focus = when (study) {
            Relay -> .54f
            Vector, Transit -> .40f
            Folio, Cove -> -.35f
            else -> 0f
        }
        if (horizontal) Image(painterResource(study.art), null,
            Modifier.fillMaxHeight().fillMaxWidth(.38f).graphicsLayer {
                translationX = size.width * -.08f * (1 - approach.value)
            }, alignment = BiasAlignment(focus, 0f), contentScale = ContentScale.Crop)
        Column(Modifier.align(Alignment.CenterEnd).fillMaxWidth(if (horizontal) .62f else 1f)
            .verticalScroll(rememberScrollState()).padding(horizontal = inset, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(if (short) 4.dp else 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("NH 208   /   MXP → HND", Modifier.weight(1f), fontWeight = FontWeight.Bold,
                    style = if (short) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge)
                IconButton(close) { Icon(Icons.Outlined.Close, "Close") }
            }
            Text("Terminal 1   /   Gate changed from B12", style = MaterialTheme.typography.titleMedium)
            Text("B24", Modifier.fillMaxWidth().height(if (short) 94.dp else 208.dp),
                color = study.colors.primary, style = TextStyle(fontFamily = study.display),
                maxLines = 1, autoSize = TextAutoSize.StepBased(50.sp, 200.sp))
            val plane = rememberVectorPainter(Icons.Filled.Flight)
            val routeInk = study.colors.primary
            val tint = remember(routeInk) { ColorFilter.tint(routeInk) }
            Spacer(Modifier.fillMaxWidth().height(if (short) 22.dp else 32.dp).drawBehind {
                val side = size.height
                val end = (size.width - side) * approach.value.coerceIn(0f, 1f)
                drawLine(routeInk, Offset(0f, center.y), Offset(end, center.y), 3.dp.toPx())
                drawCircle(routeInk, 4.dp.toPx(), Offset(4.dp.toPx(), center.y))
                translate(left = end) {
                    rotate(90f, Offset(side / 2, side / 2)) {
                        with(plane) { draw(Size(side, side), colorFilter = tint) }
                    }
                }
            })
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for ((label, value) in listOf("Boarding" to "13:35", "Seat" to "18A", "Departs" to "14:15")) {
                    Column {
                        Text(label)
                        Text(value, fontWeight = FontWeight.Bold, fontSize = if (short) 22.sp else 30.sp)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(onClick = details) { Text("Flight details") }
                Text("Boards in 10 min", style = MaterialTheme.typography.labelLarge, color = study.colors.primary)
            }
        }
    }
}
