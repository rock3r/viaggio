@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** The illustrated stay in the demo trip. Other imported reservations use the generic detail. */
@Composable
fun OrganicBooking(i: Int, stop: Stop, onPlan: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val night = i == 2
    // Hide the reference immediately on loss of focus. Only the artwork interpolates.
    var revealed by remember(stop, i) { mutableStateOf(false) }
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(focused) { if (!focused) revealed = false }
    val visible = revealed && focused
    val haptic = LocalHapticFeedback.current
    val door = animateFloatAsState(if (visible) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(), label = "Slide open the inn")
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        val width = maxWidth.coerceAtMost(560.dp)
        val compact = width.value / LocalDensity.current.fontScale < 340
        Column(
            Modifier.width(width).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 22.dp)
        ) {
            val head = if (night) colors.surfaceContainer else colors.primary
            val ink = if (night) colors.onSurface else colors.onPrimary
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp, 34.dp, 7.dp, 7.dp))
                    .background(head)
            ) {
                Canvas(Modifier.fillMaxWidth().aspectRatio(380f / 164f)) {
                    kumo(i, door.value.coerceIn(0f, 1f))
                }
                Column(Modifier.padding(horizontal = 18.dp, vertical = if (compact) 10.dp else 15.dp)) {
                    Text(stop.title, Modifier.semantics { heading() }, color = ink,
                        style = MaterialTheme.typography.headlineLarge,
                        fontSize = if (compact) 26.sp else 36.sp, letterSpacing = (-1).sp)
                    Text("Shinjuku, Tokyo  ·  May 2027", color = ink,
                        style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StayTime("Check-in", "Wed, ${stop.date}", stop.time, compact, Modifier.weight(1f)
                    .background(colors.primaryContainer, RoundedCornerShape(7.dp, 7.dp, 7.dp, 30.dp)),
                    colors.onPrimaryContainer)
                StayTime("Check-out", "Wed, 26 May", "11:00", compact, Modifier.weight(1f)
                    .background(colors.tertiaryContainer, RoundedCornerShape(7.dp, 7.dp, 30.dp, 7.dp)),
                    colors.onTertiaryContainer)
            }
            Spacer(Modifier.height(14.dp))
            ReservationCode(visible) {
                revealed = !visible
                haptic.performHapticFeedback(if (revealed) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            }
            Spacer(Modifier.height(6.dp))
            StayNote(Icons.Rounded.Bed, "Queen room  ·  7 nights", "1 guest  ·  Breakfast included")
            StayNote(Icons.Rounded.Train, "Shinjuku Station", "6 min walk from the South exit")
            Spacer(Modifier.height(14.dp))
            Button(onClick = onPlan, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("View itinerary", fontSize = 17.sp)
                Spacer(Modifier.width(10.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null)
            }
        }
    }
}

@Composable
private fun StayTime(
    name: String, date: String, time: String, compact: Boolean, modifier: Modifier, ink: Color
) {
    Column(
        modifier.semantics(mergeDescendants = true) {}
            .padding(vertical = if (compact) 10.dp else 14.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(name, color = ink, style = MaterialTheme.typography.labelLarge)
        Text(time, color = ink, fontFamily = Faces.human, fontWeight = FontWeight.Bold,
            fontSize = if (compact) 25.sp else 34.sp, lineHeight = if (compact) 30.sp else 38.sp)
        Text(date, color = ink, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ReservationCode(visible: Boolean, toggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(if (visible) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer)
            .pointerHoverIcon(PointerIcon.Hand)
            .semantics { stateDescription = if (visible) "Visible" else "Hidden" }
            .clickable(role = Role.Button, onClickLabel = if (visible) "Hide code" else "Show code", onClick = toggle)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text("Reservation code", style = MaterialTheme.typography.bodyMedium)
            if (visible) {
                Text("KUMO-7206", fontFamily = Faces.mono, fontSize = 19.sp, style = MaterialTheme.typography.titleMedium)
            } else {
                Text("Tap to reveal", style = MaterialTheme.typography.titleMedium)
            }
        }
        Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null)
    }
}

@Composable
private fun StayNote(icon: ImageVector, name: String, detail: String) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Column {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private data class InnPalette(
    val sky: Color, val horizon: Color, val roof: Color, val wall: Color, val foliage: Color,
    val accent: Color, val sun: Color, val light: Color
)

private val innPalettes = listOf(
    InnPalette(Color(0xFFD0F1F1), Color(0xFF79D4D9), Color(0xFF061C69), Color(0xFFFFFCED),
        Color(0xFF009794), Color(0xFF1652DA), Color(0xFFFF6625), Color(0xFFFFC557)),
    InnPalette(Color(0xFFFFDCD2), Color(0xFFF9B2A5), Color(0xFF570F37), Color(0xFFFFF8E9),
        Color(0xFFFF8FAE), Color(0xFFCE2149), Color(0xFFF72F62), Color(0xFFFFC451)),
    InnPalette(Color(0xFF181F48), Color(0xFF29377A), Color(0xFF080F2C), Color(0xFF5C62B2),
        Color(0xFF11738D), Color(0xFF56ECDE), Color(0xFFDDFF73), Color(0xFFFFC165)),
    InnPalette(Color(0xFFE8EBCF), Color(0xFFB7D7AC), Color(0xFF003B30), Color(0xFFFFFADE),
        Color(0xFF168461), Color(0xFFFA5727), Color(0xFFFF7846), Color(0xFFBEDC64))
)

// A street-level cutaway. Drawn in a 380 × 164 viewport so the roof, inn and skyline
// keep their proportions when a fold opens. The cloud above the door is the inn's crest.
private fun DrawScope.kumo(variant: Int, open: Float) {
    val p = innPalettes[variant]
    val night = variant == 2
    val blossom = variant == 1
    val unit = size.width / 380f
    withTransform({ scale(unit, unit, Offset.Zero) }) {
        fun block(c: Color, x: Int, y: Int, w: Int, h: Int) {
            drawRect(c, Offset(x.toFloat(), y.toFloat()), Size(w.toFloat(), h.toFloat()))
        }
        fun dot(c: Color, x: Int, y: Int, r: Int) {
            drawCircle(c, r.toFloat(), Offset(x.toFloat(), y.toFloat()))
        }
        fun cloud(c: Color, x: Int, y: Int, r: Int) {
            dot(c, x - r, y, r)
            dot(c, x, y - r / 2, r + r / 2)
            dot(c, x + r, y, r)
            block(c, x - r, y, r * 2, r)
        }
        fun roof(x: Float, y: Float, w: Float, h: Float) {
            val tiles = Path().apply {
                moveTo(x, y)
                quadraticTo(x + w * .17f, y + 3f, x + w * .25f, y - h)
                lineTo(x + w * .75f, y - h)
                quadraticTo(x + w * .83f, y + 3f, x + w, y)
                lineTo(x + w - 9f, y + 8f)
                lineTo(x + 9f, y + 8f)
                close()
            }
            drawPath(tiles, p.roof)
            drawLine(p.accent, Offset(x + 8f, y + 5f), Offset(x + w - 8f, y + 5f), 2f)
        }

        // Sunset, distant towers and rooftop aerials.
        block(p.sky, 0, 0, 380, 164)
        dot(p.sun, 279, 57, 42)
        if (night) {
            dot(p.sky, 295, 44, 37)
            for (k in 0..27) {
                val x = (k * 73 + 15) % 377
                val y = (k * 31 + 9) % 72
                dot(if (k % 3 == 0) p.sun else p.accent, x, y, 1)
                if (k % 4 == 0) {
                    block(p.sun, x - 3, y, 7, 1)
                    block(p.sun, x, y - 3, 1, 7)
                }
            }
        } else {
            cloud(p.wall, 77, 29, 10)
            block(p.wall, 38, 35, 83, 4)
            cloud(p.wall, 313, 56, 7)
            block(p.wall, 273, 60, 74, 3)
        }
        for (k in 0..17) {
            val x = k * 23 - 15
            val y = 41 + ((k * 37 + 5) % 56)
            block(p.horizon, x, y, 20, 128 - y)
            block(p.horizon, x + 7, y - 5, 6, 6)
            for (n in 0..4) {
                block(if (night && n == 1) p.light else p.sky, x + 4, y + 6 + n * 5, 11, 2)
            }
        }
        block(p.horizon, 0, 113, 380, 51)

        // Two wings, warm shoji windows and painted timber frames.
        block(p.wall, 47, 105, 286, 48)
        for (x in listOf(53, 295)) {
            block(p.roof, x, 111, 32, 38)
            block(p.light, x + 4, 115, 24, 28)
            for (n in 1..3) block(p.roof, x + 4 + 6 * n, 115, 1, 28)
            block(p.roof, x + 4, 126, 24, 2)
        }
        roof(27f, 99f, 326f, 21f)
        block(p.wall, 91, 56, 198, 102)
        block(p.roof, 91, 62, 198, 7)
        for (x in listOf(99, 133, 216, 250)) {
            block(p.roof, x, 73, 31, 26)
            block(p.light, x + 3, 76, 25, 20)
            block(p.roof, x + 14, 76, 3, 20)
            block(p.roof, x + 3, 87, 25, 2)
        }
        roof(63f, 57f, 254f, 29f)
        block(p.roof, 123, 23, 134, 5)
        dot(p.accent, 190, 52, 18)
        cloud(if (night) p.roof else p.wall, 190, 55, 6)

        // Awning, split noren curtain and paper lanterns.
        block(p.roof, 92, 113, 196, 44)
        for (k in 0..4) {
            block(p.wall, 100 + k * 11, 119, 7, 32)
            block(p.wall, 229 + k * 11, 119, 7, 32)
        }
        block(p.light, 158, 113, 64, 46)
        // The two screens part before the lanterns brighten. In Hanami the cat waits inside.
        val travel = (open * 21).toInt()
        block(p.roof, 188 - travel, 115, travel * 2 + 4, 41)
        if (blossom && open > .5f) {
            val y = 154 - ((open - .5f) * 32).toInt()
            dot(p.wall, 190, y, 10)
            for (x in listOf(183, 197)) {
                dot(p.wall, x, y - 7, 3)
                dot(p.roof, if (x == 183) 186 else 194, y, 1)
            }
            dot(p.sun, 190, y + 3, 1)
        }
        for (k in 0..3) {
            val shift = if (k < 2) -travel / 2 else travel / 2
            block(p.accent, 158 + k * 16 + shift, 113, 15, 20)
        }
        block(p.wall, 168 - travel / 2, 119, 22, 3)
        block(p.wall, 192 + travel / 2, 119, 20, 3)
        for (x in listOf(142, 238)) {
            drawCircle(p.light.copy(alpha = .27f * open), 18f, Offset(x.toFloat(), 124f))
            block(p.roof, x - 4, 113, 8, 24)
            drawOval(p.sun, Offset(x - 9f, 114f), Size(18f, 21f))
            block(p.light, x - 7, 124, 14, 2)
        }
        roof(76f, 104f, 228f, 9f)
        block(p.roof, 0, 154, 380, 10)
        block(p.wall, 151, 155, 78, 4)
        block(p.wall, 142, 161, 96, 3)

        // Curved trunks frame the gate. The floral pattern changes with the palette.
        for (side in 0..1) {
            fun x(v: Int) = if (side == 0) v else 380 - v
            val lift = side * 16
            val trunk = Path().apply {
                moveTo(x(23).toFloat(), 161f)
                quadraticTo(x(48).toFloat(), 106f, x(11).toFloat(), 67f)
                quadraticTo(x(57).toFloat(), 101f, x(34).toFloat(), 161f)
                close()
            }
            drawPath(trunk, p.roof)
            drawLine(p.roof, Offset(x(36).toFloat(), 114f), Offset(x(67).toFloat(), 88f + lift), 5f)
            cloud(p.foliage, x(16), 70 + lift, 22)
            cloud(p.foliage, x(56), 92 + lift, 15)
            cloud(p.roof, x(12), 149, 24)
            cloud(p.foliage, x(65), 154, 11)
            for (k in 0..12) {
                val cx = x(5 + (k * 31) % 62).toFloat()
                val cy = (if (k < 6) 63 + k * 7 + lift else 134 + (k * 17) % 26).toFloat()
                val r = if (blossom) 4f else 2f
                repeat(5) { n ->
                    val theta = n * 2 * Math.PI / 5
                    val petal = Offset(cx + r * cos(theta).toFloat(), cy + r * sin(theta).toFloat())
                    drawCircle(if (blossom && k % 2 == 0) p.wall else p.accent, r * .8f, petal)
                }
                drawCircle(p.light, r * .55f, Offset(cx, cy))
            }
        }
    }
}
