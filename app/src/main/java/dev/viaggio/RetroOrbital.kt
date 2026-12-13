@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
internal fun Orbital(j: Journey, compact: Boolean) {
    var tokyo by rememberSaveable { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BoxWithConstraints(Modifier.weight(1f)) {
            PosterTitle("Tokyo", posterSize(.327f, 84), Faces.sans)
        }
        Column(horizontalAlignment = Alignment.End) {
            Stamp("18–26 MAY", ink = orbit)
            ItineraryButton(j)
        }
    }
    if (compact) CompactBoard(j, orbital = true) else LocalClocks(tokyo) { tokyo = it }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp)) {
        if (!compact) {
            FlightStrip()
            HorizontalDivider(color = orbit.copy(alpha = .4f))
            GateNotice(j)
            PassingFacts(j, printed = false, orbital = true)
        }
        ActionBar("Flight details", orbit, night, j::flight)
    }
    if (compact) LocalClocks(tokyo) { tokyo = it }
}

@Composable
internal fun SpaceFlight(j: Journey, compact: Boolean) {
    if (compact) {
        CompactBoard(j, orbital = true)
        return
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        ServiceNumber()
        AirportPair(orbital = true)
        FlightDuration()
        HorizontalDivider(color = orbit.copy(alpha = .4f))
        GateNotice(j)
        PassingFacts(j, printed = false, orbital = true)
    }
}

@Composable
private fun LocalClocks(tokyo: Boolean, selectCity: (Boolean) -> Unit) {
    val city by animateFloatAsState(
        if (tokyo) 1f else 0f, MaterialTheme.motionScheme.fastEffectsSpec(), label = "Clock locator"
    )
    Box(
        Modifier.fillMaxWidth().aspectRatio(400f / 237f).clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.matchParentSize()) {
            scale(size.width / 400f, size.height / 237f, Offset.Zero) {
                translate(200f, 118f) { globe() }
            }
        }
        // Keep coastlines and graticules static. A time signal follows the centre of the printed arc.
        Canvas(Modifier.matchParentSize()) {
            scale(size.width / 400f, size.height / 237f, Offset.Zero) {
                translate(200f, 118f) {
                    val t = city.coerceIn(0f, 1f)
                    val a = 1f - t
                    val signal = milan * (a * a) + Offset(-8f, -123f) * (2 * a * t) + tokyoCity * (t * t)
                    drawCircle(midnightSea, 5f, signal)
                    drawCircle(chalk, 3f, signal)
                    marker(milan, a)
                    marker(tokyoCity, t)
                }
            }
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        @Composable
        fun RowScope.clock(name: String, time: String, active: Boolean, select: () -> Unit) {
            val shape = RoundedCornerShape(8.dp)
            val color = if (active) orbit else chalk
            Column(
                Modifier.weight(1f).clip(shape).border(1.dp, color.copy(alpha = if (active) 1f else .3f), shape)
                    .background(color.copy(alpha = if (active) .12f else .02f))
                    .selectable(selected = active, onClick = select, role = Role.RadioButton)
                    .heightIn(min = 60.dp).padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Stamp(name, ink = color, small = true)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(time, Modifier.weight(1f), color = color, fontFamily = Faces.mono,
                        fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
                    if (active) Canvas(Modifier.size(12.dp)) {
                        drawCircle(orbit, style = Stroke(1.5.dp.toPx()))
                        drawCircle(orbit, 2.5.dp.toPx())
                    }
                }
            }
        }
        clock("MILAN NOW", "09:43", !tokyo) { selectCity(false) }
        clock("TOKYO NOW", "16:43", tokyo) { selectCity(true) }
    }
    // Both endpoints use the selected zone. The boarding facts below stay airport-local.
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Stamp(if (tokyo) "FLIGHT IN TOKYO TIME  /  JST" else "FLIGHT IN MILAN TIME  /  CEST", ink = orbit)
        Text(
            if (tokyo) "18 May 18:10  →  19 May 07:30" else "18 May 11:10  →  19 May 00:30",
            fontFamily = Faces.mono, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium
        )
    }
}

private val midnightSea = Color(0xff102731)
private val mintLand = Color(0xff388c87)
private val grid = Color(0xff78dac8).copy(alpha = .52f)
private const val radius = 98f
private const val degrees = Math.PI / 180.0
private val centerLat = 43.0 * degrees

/** Orthographic atlas centered on central Asia. Illustrative coastlines, not navigation data. */
private fun project(lon: Int, lat: Int): Offset {
    val angle = (lon - 74) * degrees
    val phi = lat * degrees
    return Offset(
        (radius * cos(phi) * sin(angle)).toFloat(),
        (radius * (sin(centerLat) * cos(phi) * cos(angle) - cos(centerLat) * sin(phi))).toFloat()
    )
}

private val milan = project(9, 45)
private val tokyoCity = project(140, 36)
private val continents = listOf(
    intArrayOf(
        -9, 37, -9, 43, -1, 44, -5, 48, 4, 52, 8, 54, 9, 58, 12, 57, 14, 54, 22, 55,
        24, 59, 29, 60, 22, 60, 24, 66, 18, 63, 16, 57, 11, 58, 5, 59, 8, 64, 16, 69,
        27, 71, 41, 67, 39, 65, 33, 66, 35, 63, 46, 67, 54, 69, 61, 69, 65, 72, 72, 69,
        66, 67, 73, 67, 80, 72, 87, 73, 102, 78, 111, 76, 115, 74, 106, 73, 113, 71,
        127, 73, 134, 72, 143, 73, 154, 71, 164, 69, 175, 70, 181, 67, 183, 65, 170, 61,
        163, 63, 161, 60, 163, 56, 157, 51, 155, 57, 158, 61, 144, 59, 140, 54, 136, 55,
        141, 51, 133, 43, 128, 40, 129, 35, 126, 35, 124, 40, 120, 40, 118, 38, 122, 37,
        120, 34, 122, 31, 120, 27, 116, 22, 109, 21, 107, 21, 109, 13, 105, 8, 101, 12,
        100, 8, 104, 2, 100, 5, 96, 17, 91, 22, 86, 21, 80, 14, 78, 8, 74, 12, 70, 21,
        68, 23, 65, 25, 58, 25, 55, 27, 50, 30, 48, 29, 51, 25, 56, 26, 60, 22, 57, 18,
        45, 13, 43, 15, 40, 21, 34, 28, 36, 36, 30, 36, 26, 40, 23, 38, 21, 39, 18, 43,
        13, 46, 18, 40, 16, 38, 11, 43, 7, 44, 3, 42, -1, 38, -5, 36
    ),
    intArrayOf(-17, 21, -6, 34, 10, 37, 10, 33, 20, 32, 32, 31, 39, 18, 44, 12, 52, 12,
        49, 6, 42, 0, 40, -8, 34, -18, 29, -23, 16, -12, 11, 0, -2, 7, -13, 14),
    intArrayOf(130, 32, 134, 35, 139, 36, 140, 41, 142, 40, 141, 35, 135, 34, 131, 31),
    intArrayOf(140, 42, 142, 45, 146, 44, 144, 42),
    intArrayOf(141, 47, 143, 54, 144, 49, 143, 46),
    intArrayOf(-5, 50, -3, 55, -6, 58, -2, 59, 1, 52),
    intArrayOf(79, 10, 81, 8, 80, 6),
    intArrayOf(120, 22, 122, 25, 121, 22),
    intArrayOf(110, 3, 118, 7, 119, 1, 116, -4, 110, -1),
    intArrayOf(121, 17, 124, 10, 126, 6, 122, 7, 120, 15),
    intArrayOf(95, 6, 103, 1, 106, -5, 100, -2)
)
private val lakes = listOf(
    intArrayOf(49, 46, 52, 47, 54, 43, 52, 41, 54, 37, 49, 38, 50, 42, 47, 43),
    intArrayOf(28, 43, 31, 46, 36, 45, 40, 43, 38, 41, 29, 42),
    intArrayOf(103, 52, 109, 55, 108, 52)
)

private fun DrawScope.marker(origin: Offset, value: Float) {
    drawCircle(midnightSea, 5f, origin)
    drawCircle(chalk, 3.2f, origin)
    drawCircle(chalk.copy(alpha = value), 7f + value * 3f, origin, style = Stroke(1.4f))
    drawCircle(orbit.copy(alpha = value * .65f), 13f + value * 3f, origin, style = Stroke(1f))
}

private fun DrawScope.globe() {
    val rnd = Random(1977)
    repeat(190) {
        drawCircle(chalk.copy(alpha = .72f), rnd.nextFloat() * .8f,
            Offset(rnd.nextFloat() * 400f - 200, rnd.nextFloat() * 235f - 118))
    }
    drawCircle(midnightSea, radius, Offset.Zero)
    fun land(points: IntArray, color: Color) {
        val path = Path()
        val first = project(points[0], points[1])
        path.moveTo(first.x, first.y)
        for (i in 2 until points.size step 2) {
            val pt = project(points[i], points[i + 1])
            path.lineTo(pt.x, pt.y)
        }
        path.close()
        drawPath(path, color)
    }
    continents.forEach { land(it, mintLand) }
    lakes.forEach { land(it, midnightSea) }
    fun graticule(points: IntProgression, longitude: (Int) -> Int, latitude: (Int) -> Int) {
        val path = Path()
        var drawing = false
        for (step in points) {
            val lon = longitude(step)
            val lat = latitude(step)
            val z = sin(centerLat) * sin(lat * degrees) +
                cos(centerLat) * cos(lat * degrees) * cos((lon - 74) * degrees)
            if (z < 0) {
                drawing = false
                continue
            }
            val pt = project(lon, lat)
            if (drawing) path.lineTo(pt.x, pt.y) else path.moveTo(pt.x, pt.y)
            drawing = true
        }
        drawPath(path, grid, style = Stroke(.55f))
    }
    for (lon in -180 until 180 step 15) graticule(-48..90 step 3, { lon }, { it })
    for (lat in -45..75 step 15) graticule(-180..180 step 3, { it }, { lat })
    drawCircle(orbit, radius, Offset.Zero, style = Stroke(1.3f))
    for (angle in 0 until 360 step 3) {
        val vector = Offset(cos(angle * degrees).toFloat(), sin(angle * degrees).toFloat())
        val major = angle % 30 == 0
        drawLine(if (major) orbit else grid, vector * 104f, vector * if (major) 111f else 106f, .9f)
    }
    for (sign in listOf(-1, 1)) {
        val ex = 145f * sign
        drawLine(orbit, Offset(ex - 5f, 0f), Offset(ex + 5f, 0f), 1f)
        drawLine(orbit, Offset(ex, -5f), Offset(ex, 5f), 1f)
        drawLine(grid, Offset(ex + 12 * sign, 0f), Offset(208f * sign, 0f), .7f)
    }
    // A three-ink route connects the two clock targets.
    listOf(Color(0xffee4734), persimmon, amber).forEachIndexed { n, ink ->
        val arc = Path().apply {
            moveTo(milan.x, milan.y)
            quadraticTo(-8f, -133f + n * 10, tokyoCity.x, tokyoCity.y)
        }
        drawPath(arc, ink, style = Stroke(5f, cap = StrokeCap.Round))
    }
}
