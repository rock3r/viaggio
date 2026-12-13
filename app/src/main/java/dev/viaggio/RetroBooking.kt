package dev.viaggio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

/** The illustrated stay in the demo itinerary. Other reservations use the general detail view. */
@Composable
fun RetroBooking(i: Int, stop: Stop, onPlan: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val accent = if (i == POST) Color(0xffa63118) else colors.primary
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.surface), contentAlignment = Alignment.TopCenter) {
        val compact = maxHeight < 600.dp || maxWidth.value / LocalDensity.current.fontScale < 280
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
            Column(
                Modifier.widthIn(max = 580.dp).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(bottom = 24.dp)
            ) {
                when (i) {
                    LINES -> if (LocalPaired.current) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
                            Text(stop.title,style=MaterialTheme.typography.headlineLarge)
                            Stamp("SHINJUKU  /  TOKYO  /  2027", Modifier.padding(vertical = 8.dp), amber)
                            StayDates(i,stop,accent)
                            RoomAndBreakfast(accent)
                            SouthExit(accent)
                            ReservationCode(stop,accent)
                        }
                    } else {
                        Row(
                            Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BoxWithConstraints(Modifier.weight(1f)) {
                                val size = posterSize(.34f, if (compact) 54 else 78)
                                PosterTitle(stop.title.uppercase().replace(" ", "\n"), size, Faces.condensed)
                            }
                            HotelKey(Modifier.fillMaxWidth(if (compact) .38f else .43f))
                        }
                        Stamp("SHINJUKU  /  TOKYO  /  2027", Modifier.padding(start = 20.dp, bottom = 16.dp), amber)
                        RibbonBend()
                        Station(marker = amber, current = true) { StayDates(i, stop, accent) }
                        Station { RoomAndBreakfast(accent) }
                        Station { SouthExit(accent) }
                        Station(marker = null) { ReservationCode(stop, accent) }
                        RibbonBend(exit = true)
                    }
                    POST -> Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        PaperTicket {
                            StayPoster(i, stop, accent, compact)
                            Column(Modifier.padding(horizontal = 18.dp)) {
                                RoomAndBreakfast(accent)
                                SouthExit(accent)
                            }
                            TearLine()
                            Column(Modifier.padding(start = 18.dp, end = 18.dp, bottom = 14.dp)) {
                                ReservationCode(stop, accent)
                            }
                            ActionBar("View itinerary", persimmon, night, onPlan, radius = 0)
                        }
                    }
                    else -> {
                        StayPoster(i, stop, accent, compact)
                        Column(Modifier.padding(horizontal = 20.dp)) {
                            RoomAndBreakfast(accent)
                            SouthExit(accent)
                            ReservationCode(stop, accent)
                        }
                    }
                }
                if (i != POST) {
                    ActionBar(
                        "View itinerary", accent, night, onPlan,
                        Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        radius = if (i == GLOW) 28 else 6
                    )
                }
            }
        }
    }
}

@Composable
private fun StayPoster(i: Int, stop: Stop, accent: Color, compact: Boolean) {
    val printed = i == POST
    val inset = if (printed) 18.dp else 20.dp
    Stamp("SHINJUKU  /  TOKYO  /  2027", Modifier.padding(start = inset, top = 14.dp), accent)
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = inset, vertical = 6.dp)) {
        PosterTitle(
            if (printed) stop.title.uppercase() else stop.title,
            posterSize(if (printed) .182f else .16f, 78),
            when (i) {
                POST -> Faces.condensed
                SPACE -> Faces.sans
                else -> Faces.human
            }
        )
    }
    if (compact) {
        Column(Modifier.padding(horizontal = inset)) { StayDates(i, stop, accent) }
        if (printed) TearLine()
    }
    Canvas(Modifier.fillMaxWidth().aspectRatio(400f / 166f).clipToBounds()) {
        scale(size.width / 400f, size.height / 166f, Offset.Zero) { shinjuku(i) }
    }
    if (!compact) {
        if (printed) TearLine()
        Column(Modifier.padding(horizontal = inset)) { StayDates(i, stop, accent) }
    }
}

@Composable
private fun StayDates(i: Int, stop: Stop, accent: Color) {
    val condensed = i == LINES || i == POST
    val face = if (condensed) Faces.condensed else if (i == SPACE) Faces.mono else Faces.human
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp)) {
        val size = posterSize(if (condensed) .206f else .144f, if (condensed) 66 else 48)
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Stamp("CHECK-IN", ink = accent, small = true)
                PosterTitle(stop.time, size, face, spacing = -.015f)
                Text("Wed ${stop.date}", style = MaterialTheme.typography.bodyMedium)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Stamp("CHECK-OUT", ink = accent, small = true)
                PosterTitle("11:00", size, face, spacing = -.015f)
                Text("Wed 26 May", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun RoomAndBreakfast(accent: Color) {
    StayInfo(Icons.Rounded.Hotel, "Queen room · 7 nights", "1 guest · Breakfast included", accent)
}

@Composable
private fun SouthExit(accent: Color) {
    StayInfo(Icons.Rounded.Train, "Shinjuku Station", "South exit · 6 min walk", accent)
}

@Composable
private fun StayInfo(symbol: ImageVector, label: String, description: String, accent: Color) {
    val ink = LocalContentColor.current
    HorizontalDivider(color = ink.copy(alpha = .25f))
    Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
        Icon(symbol, null, Modifier.size(24.dp), tint = accent)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(description, color = ink.copy(alpha = .83f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ReservationCode(stop: Stop, accent: Color) {
    // Don't persist personal details in saved state, the accessibility tree or an exit transition.
    var revealed by remember(stop) { mutableStateOf(false) }
    val focused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(focused) { if (!focused) revealed = false }
    val visible = revealed && focused
    val ink = LocalContentColor.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .background(accent.copy(alpha = .11f))
            .clickable(
                role = Role.Button,
                onClickLabel = if (visible) "Hide reservation code" else "Show reservation code"
            ) { revealed = !visible }
            .heightIn(min = 64.dp).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Stamp("RESERVATION", ink = accent, small = true)
            Text(
                if (visible) "KUMO-7206" else "Show code", color = ink,
                fontFamily = if (visible) Faces.mono else Faces.human, fontWeight = FontWeight.Bold,
                fontSize = 17.sp, lineHeight = 24.sp
            )
        }
        Icon(if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, null, tint = accent)
    }
}

// Mid-century motel fob, brass key and a small sun-over-clouds enamel badge.
@Composable
private fun HotelKey(modifier: Modifier) {
    Canvas(modifier.widthIn(max = 176.dp).aspectRatio(170f / 168f).clipToBounds()) {
        scale(size.width / 170f, size.height / 168f, Offset.Zero) {
            val brass = Color(0xffce883a)
            val ring = Offset(86f, 23f)
            drawCircle(chalk, 19f, ring, style = Stroke(5f))
            rotate(34f, Offset(71f, 38f)) {
                drawCircle(brass, 19f, Offset(71f, 46f))
                drawCircle(amber, 16f, Offset(71f, 46f))
                drawCircle(night, 6f, Offset(71f, 39f))
                inkBox(brass, 63f, 59f, 16f, 70f)
                inkBox(amber, 67f, 58f, 11f, 71f)
                inkBox(brass, 70f, 64f, 2f, 60f)
                for (n in 0..2) inkBox(amber, 78f, 95f + n * 13f, if (n == 1) 4f else 9f, 8f)
            }
            rotate(-17f, Offset(96f, 39f)) {
                val tag = Path().apply {
                    moveTo(87f, 30f)
                    quadraticTo(96f, 23f, 105f, 30f)
                    lineTo(145f, 80f)
                    quadraticTo(151f, 89f, 145f, 98f)
                    lineTo(105f, 151f)
                    quadraticTo(96f, 161f, 87f, 151f)
                    lineTo(47f, 98f)
                    quadraticTo(41f, 89f, 47f, 80f)
                    close()
                }
                drawPath(tag, Color(0xffe34b2c))
                drawPath(tag, chalk, style = Stroke(3f))
                scale(.87f, .9f, Offset(96f, 90f)) {
                    drawPath(tag, chalk, style = Stroke(1.7f))
                }
                drawCircle(night, 5f, Offset(96f, 41f))
                drawCircle(amber, 17f, Offset(96f, 81f))
                drawCircle(chalk, 10f, Offset(86f, 96f))
                drawCircle(chalk, 14f, Offset(101f, 93f))
                drawCircle(chalk, 8f, Offset(115f, 98f))
                inkBox(chalk, 86f, 96f, 29f, 10f)
                inkBox(chalk, 73f, 103f, 45f, 3f)
                inkBox(chalk, 86f, 111f, 23f, 2f)
                drawCircle(chalk, 2.8f, Offset(96f, 128f))
            }
            drawLine(chalk, Offset(84f, 42f), Offset(98f, 41f), 4f)
        }
    }
}

/** A three-quarter view of the same hotel at sunset, in daylight and after dark. */
private fun DrawScope.shinjuku(i: Int) {
    val day = i == POST
    val moon = i == SPACE
    val sky = when (i) {
        POST -> paper
        SPACE -> Color(0xff070e13)
        else -> night
    }
    val disk = if (moon) orbit else Color(0xffff5631)
    val mid = when (i) {
        POST -> Color(0xff59b5ac)
        SPACE -> Color(0xff206063)
        else -> Color(0xff853733)
    }
    val shadow = when (i) {
        POST -> blueInk
        SPACE -> Color(0xff122f39)
        else -> Color(0xff332533)
    }
    val facade = if (day) Color(0xffedb560) else if (moon) orbit else Color(0xffe58256)
    val glow = if (day) blueInk else amber
    val random = Random(1976)
    if (!day) repeat(42) {
        drawCircle(chalk, random.nextFloat() + .2f, Offset(random.nextFloat() * 400, random.nextFloat() * 94))
    }
    drawCircle(disk, 58f, Offset(105f, 73f))
    if (moon) drawCircle(sky, 51f, Offset(122f, 60f))
    else for (n in 0..4) inkBox(sky, 44f, 69f + n * 8f, 123f, 1f + n)
    // The west skyline and twin towers of the metropolitan district.
    for (n in 0..28) {
        val x = n * 15f
        val top = 85f + random.nextInt(36)
        inkBox(mid, x, top, 19f, 162f - top)
        inkBox(mid, x + 3f, top - 4f, 10f, 5f)
        if (n % 3 == 0) inkBox(mid, x + 5f, top - 15f, 1f, 16f)
    }
    for (x in listOf(62f, 87f)) {
        inkBox(shadow, x, 69f, 19f, 85f)
        inkBox(shadow, x + 3f, 62f, 13f, 9f)
        inkBox(shadow, x + 9f, 49f, 1.5f, 16f)
        repeat(5) { line -> inkBox(mid, x + 3f + line * 3f, 71f, 1f, 60f) }
    }
    inkBox(shadow, 63f, 98f, 42f, 50f)
    inkBox(shadow, 0f, 130f, 400f, 36f)

    // Perspective bands share the same vanishing point on each facade.
    fun bay(from: Offset, to: Offset, top: Float, bottom: Float, color: Color) {
        fun corner(at: Offset, fraction: Float) = Offset(at.x, at.y + fraction * (164f - at.y))
        val strip = Path()
        val a = corner(from, top)
        val b = corner(to, top)
        val c = corner(to, bottom)
        val d = corner(from, bottom)
        strip.moveTo(a.x, a.y)
        strip.lineTo(b.x, b.y)
        strip.lineTo(c.x, c.y)
        strip.lineTo(d.x, d.y)
        strip.close()
        drawPath(strip, color)
    }
    val corner = Offset(247f, 17f)
    val left = Offset(137f, 56f)
    val right = Offset(355f, 49f)
    inkBox(shadow, 251f, 4f, 1.8f, 32f)
    drawCircle(persimmon, 2f, Offset(252f, 4f))
    for (end in listOf(left, right)) {
        val sunlit = end == left
        bay(corner, end, 0f, 1f, if (sunlit) facade else shadow)
        bay(corner, end, 0f, .035f, if (sunlit) chalk else mid)
        for (row in 0..3) {
            val top = .082f + .15f * row
            for (w in 0..6) {
                val offset = (end - corner) / 7f
                val start = corner + offset * (w + .14f)
                val finish = corner + offset * (w + .86f)
                val lit = !day && random.nextBoolean()
                bay(start, finish, top, top + .09f, if (lit) glow else if (sunlit) shadow else mid)
                bay(start, finish, top + .07f, top + .09f, if (lit) persimmon else night)
            }
        }
        retroBands.forEachIndexed { n, ink -> bay(corner, end, .675f + n * .029f, .705f + n * .029f, ink) }
        bay(corner, end, .80f, 1f, if (sunlit) shadow else mid)
        for (n in 0..4) {
            val step = (end - corner) / 5f
            bay(corner + step * (n + .14f), corner + step * (n + .83f), .84f, 1f,
                if (sunlit) glow else shadow)
        }
    }
    // A projecting sign with a hand-cut K and the horizontal strokes of a cloud.
    inkBox(shadow, 124f, 37f, 30f, 75f)
    inkBox(chalk, 126f, 39f, 26f, 71f)
    inkBox(Color(0xffda422a), 128f, 41f, 22f, 67f)
    inkBox(chalk, 132f, 51f, 4f, 22f)
    drawLine(chalk, Offset(134f, 63f), Offset(146f, 52f), 4f)
    drawLine(chalk, Offset(136f, 61f), Offset(146f, 73f), 4f)
    drawCircle(chalk, 5f, Offset(140f, 90f))
    drawCircle(chalk, 3f, Offset(135f, 92f))
    inkBox(chalk, 132f, 92f, 14f, 3f)
    inkBox(chalk, 136f, 98f, 9f, 1f)
    // A pair of suspended cables and the dark silhouettes at street level.
    for (x in listOf(28f, 385f)) {
        val ink = if (day) blueInk else sky
        inkBox(ink, x, 47f, 4f, 119f)
        inkBox(ink, x - 10f, 52f, 24f, 3f)
        for (n in 0..1) {
            val cable = Path().apply {
                moveTo(x, 54f + n * 9)
                quadraticTo(x + 75f, 126f + n * 8, x + 182f, 95f + n * 6)
            }
            drawPath(cable, ink, style = Stroke(1.2f))
        }
    }
    inkBox(if (day) blueInk else sky, 0f, 162f, 400f, 4f)
}
