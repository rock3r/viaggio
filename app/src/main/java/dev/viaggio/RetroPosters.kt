package dev.viaggio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.random.Random

// Original travel posters, in a 400-unit coordinate space. No bitmaps or type in the art.
@Composable
internal fun TokyoSunset(modifier: Modifier = Modifier, daybreak: () -> Float = { 0f }) {
    Canvas(modifier.fillMaxWidth().aspectRatio(400f / 226f).clipToBounds()) {
        scale(size.width / 400f, size.height / 226f, Offset.Zero) { sunset(daybreak()) }
    }
}

@Composable
internal fun TokyoBay(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().aspectRatio(400f / 204f).clipToBounds()) {
        scale(size.width / 400f, size.height / 204f, Offset.Zero) { bay() }
    }
}

internal fun DrawScope.inkBox(ink: Color, x: Float, y: Float, w: Float, h: Float) {
    drawRect(ink, Offset(x, y), Size(w, h))
}

private fun DrawScope.poly(ink: Color, vararg points: Int) {
    val p = Path()
    p.moveTo(points[0].toFloat(), points[1].toFloat())
    for (n in 2 until points.size step 2) p.lineTo(points[n].toFloat(), points[n + 1].toFloat())
    p.close()
    drawPath(p, ink)
}

private fun DrawScope.streak(ink: Color, x: Float, y: Float, w: Float, thickness: Float) =
    drawLine(ink, Offset(x, y), Offset(x + w, y), thickness, cap = StrokeCap.Round)

private fun DrawScope.sunset(morning: Float) {
    val sky = lerp(night, Color(0xff205570), morning)
    if (morning > 0f) inkBox(sky, 0f, 0f, 400f, 200f)
    val sun = lerp(Color(0xffff5b32), Color(0xffffdf7b), morning)
    val coral = lerp(Color(0xffcd3c28), Color(0xffa4ded9), morning)
    val indigo = lerp(Color(0xff27404b), Color(0xff297786), morning)
    val plum = lerp(Color(0xff462d34), Color(0xff11445b), morning)
    val ash = Color(0xffe6c6a9)
    val starlight = chalk.copy(alpha = 1f - morning)
    val rnd = Random(22)
    repeat(40) {
        val x = rnd.nextFloat() * 400
        val y = 10 + rnd.nextFloat() * 115
        drawCircle(starlight, rnd.nextFloat() * .62f + .2f, Offset(x, y))
    }
    for ((x, y) in listOf(44 to 36, 155 to 12, 375 to 66)) {
        poly(starlight, x, y - 5, x + 1, y - 1, x + 4, y, x + 1, y + 1, x, y + 5, x - 1, y + 1, x - 4, y, x - 1, y - 1)
    }

    // Split the descending sun into progressively narrower bands.
    val disk = Offset(270f + 32f * morning, 115f - 43f * morning)
    drawCircle(sun, 92f - morning * 40f, disk)
    repeat(7) { n ->
        inkBox(sky, 175f, 96f + n * 9f, 190f, 1f + n * .86f)
    }
    streak(coral, 308f, 78f, 112f, 4f)
    streak(coral, 345f, 73f, 38f, 2f)
    streak(coral, 362f, 83f, 24f, 2f)
    streak(coral, 117f, 107f, 92f, 3f)
    streak(coral, 153f, 102f, 38f, 1f)
    streak(coral, 127f, 111f, 41f, 1f)

    // The ribbons stay attached to the tail as the jet changes pitch on approach.
    val fly = morning * 39f
    val bands = listOf(lagoon, amber, persimmon, Color(0xffdd4332))
    bands.forEachIndexed { index, ink ->
        val s = index * 10f
        val p = Path().apply {
            moveTo(-12f, 79f + s)
            cubicTo(106f, 79f + s, 119f, 80f + s - fly, 213f, 31f + s * .14f + fly)
            lineTo(213f, 32.5f + s * .14f + fly)
            cubicTo(123f, 90f + s - fly, 97f, 89f + s, -12f, 89f + s)
            close()
        }
        drawPath(p, ink)
    }
    translate(213f, 34f + fly) {
        rotate(-27f + 43f * morning, Offset.Zero) {
            poly(chalk, 0, 0, -4, -10, 0, -10, 8, -4, 25, -5, 14, -25, 20, -25, 39, -5,
                51, -5, 58, -2, 60, 0, 57, 2, 51, 4, 39, 4, 20, 24, 14, 24, 25, 4, 8, 3,
                0, 9, -4, 9)
            inkBox(chalk, 27f, -16f, 9f, 3f)
            inkBox(chalk, 27f, 12f, 9f, 3f)
            streak(night, 48f, -2f, 5f, 1.5f)
        }
    }

    // Fuji, snow gullies, foothills and the last traces of haze.
    poly(indigo, 44, 192, 106, 168, 147, 153, 183, 135, 214, 118, 237, 96, 251, 96,
        255, 98, 258, 96, 267, 96, 281, 111, 298, 125, 327, 143, 375, 164, 417, 171, 417, 225, 0, 225)
    poly(chalk, 162, 146, 193, 128, 214, 116, 237, 95, 250, 96, 254, 97, 258, 95, 267, 96,
        281, 111, 298, 125, 306, 130, 278, 119, 271, 111, 279, 127, 263, 111, 256, 107,
        260, 121, 253, 115, 248, 128, 248, 110, 231, 138, 241, 111, 227, 120, 209, 137,
        222, 119, 195, 141, 207, 129)
    poly(ash, 258, 95, 267, 96, 281, 111, 298, 125, 306, 130, 278, 119, 271, 111,
        279, 127, 263, 111, 256, 107)
    poly(plum, 0, 140, 21, 136, 55, 144, 82, 147, 114, 160, 183, 168, 207, 165, 230, 160,
        257, 165, 302, 151, 357, 151, 389, 135, 400, 137, 400, 216, 0, 216)
    streak(coral, 279f, 144f, 105f, 2f)
    streak(coral, 313f, 148f, 111f, 1f)
    skyline(0, 400, 191, 23, lerp(Color(0xff723a33), Color(0xff226376), morning), 49)
    skyline(0, 400, 202, 32, night, 23, lights = true)
    inkBox(night, 0f, 200f, 400f, 28f)

    // Tokyo Tower. Irregularly spaced lattice and two viewing platforms.
    translate(83f, 188f) {
        val vermilion = Color(0xfff9532c)
        fun rail(ax: Int, ay: Int, bx: Int, by: Int, thickness: Float, ink: Color = vermilion) {
            drawLine(ink, Offset(ax.toFloat(), -ay.toFloat()), Offset(bx.toFloat(), -by.toFloat()), thickness)
        }
        poly(night, -30, 2, -15, -40, -8, -68, -4, -95, -2, -129, 2, -129, 4, -95,
            8, -68, 15, -40, 30, 2)
        rail(0, 131, 0, 164, 1.8f, chalk)
        rail(0, 140, 0, 146, 2f)
        rail(0, 152, 0, 158, 2f)
        rail(0, 119, 0, 134, 4f)
        drawCircle(sun, 2f, Offset(0f, -164f))
        val levels = listOf(130 to 1, 103 to 3, 84 to 5, 68 to 7, 52 to 10, 38 to 14, 21 to 20, 3 to 29)
        levels.zipWithNext().forEachIndexed { index, (a, b) ->
            val fill = if (index == 1 || index == 3) chalk else vermilion
            val h = if (index > 4) 3.5f else 2f
            for (side in listOf(-1, 1)) {
                rail(side * a.second, a.first, side * b.second, b.first, h, fill)
                rail(side * a.second, a.first, -side * b.second, b.first, 1f, fill)
            }
            rail(-b.second, b.first, b.second, b.first, 1f, fill)
        }
        inkBox(vermilion, -6f, -105f, 12f, 5f)
        inkBox(chalk, -14f, -62f, 28f, 7f)
        inkBox(vermilion, -15f, -64f, 30f, 3f)
        inkBox(night, -12f, -59f, 24f, 2f)
    }
    skyline(0, 400, 216, 22, night, 55)
    // An elevated night train cuts across the foreground.
    rotate(-3f, Offset(305f, 194f)) {
        inkBox(night, 169f, 188f, 263f, 12f)
        streak(coral, 189f, 197f, 218f, 1.5f)
        repeat(5) { car ->
            val start = 232f + car * 38f - 52f * morning * morning
            inkBox(ash, start, 189f, 36f, 5f)
            repeat(8) { window -> inkBox(night, start + 2 + window * 4f, 190f, 2.4f, 2.4f) }
        }
    }
}

private fun DrawScope.skyline(
    left: Int, right: Int, floor: Int, height: Int, ink: Color, seed: Int, lights: Boolean = false
) {
    val random = Random(seed)
    var x = left
    while (x < right) {
        val h = random.nextInt(8, height + 1)
        val width = random.nextInt(5, 19)
        val y = (floor - h).toFloat()
        inkBox(ink, x.toFloat(), y, width.toFloat(), h.toFloat())
        if (random.nextBoolean()) inkBox(ink, x + 2f, y - 3f, width * .5f, 4f)
        if (random.nextBoolean()) inkBox(ink, x + 4f, y - 9f, 1f, 9f)
        if (lights) repeat(h / 5) { row ->
            repeat(width / 4) { col ->
                if (random.nextInt(4) == 1) {
                    inkBox(if (col == 0) amber else persimmon, x + 2f + col * 4f, y + 3f + row * 4f, 1.5f, 1.8f)
                }
            }
        }
        x += width - 1
    }
}

private fun DrawScope.bay() {
    val cinnabar = Color(0xffef472b)
    val blue = Color(0xff1a6882)
    val foam = Color(0xff76b8b2)
    drawCircle(cinnabar, 65f, Offset(118f, 75f))
    streak(paper, -32f, 53f, 106f, 5f)
    streak(paper, 52f, 47f, 53f, 2f)
    streak(paper, 47f, 59f, 89f, 1f)
    streak(paper, 152f, 80f, 89f, 2f)
    streak(paper, 163f, 85f, 51f, 4f)
    // Hills beyond Tokyo Bay.
    poly(foam, 0, 95, 42, 99, 80, 107, 118, 105, 159, 111, 231, 101, 250, 106,
        313, 96, 354, 101, 400, 92, 400, 146, 0, 146)
    skyline(0, 400, 140, 23, blue, 60)
    inkBox(blue, 157f, 70f, 2f, 54f)
    poly(blue, 152, 123, 156, 91, 160, 91, 164, 123)
    inkBox(blue, 152f, 92f, 12f, 4f)
    inkBox(blue, 154f, 84f, 8f, 3f)
    inkBox(blue, 157.5f, 60f, 1f, 16f)
    skyline(0, 400, 145, 17, blueInk, 27)

    // Suspension bridge. Spacing and slope contract into the distance.
    val masts = listOf(220f to 74f, 322f to 28f)
    for ((x, y) in masts) {
        val far = x < 280
        val d = if (far) 7f else 17f
        val thickness = if (far) 3f else 6f
        for (off in listOf(0f, d)) {
            inkBox(blueInk, x + off, y, thickness, 151f - y)
            inkBox(blueInk, x + off - thickness * .5f, 142f, thickness * 2f, 11f)
        }
        inkBox(blueInk, x, y + thickness, d, thickness)
        inkBox(blueInk, x, y + thickness * 3, d, thickness * .5f)
        inkBox(blueInk, x, y + thickness * 9, d, thickness * .8f)
    }
    val bridge = Path().apply {
        moveTo(112f, 135f)
        quadraticTo(186f, 134f, 222f, 78f)
        quadraticTo(269f, 146f, 325f, 34f)
        quadraticTo(367f, 100f, 445f, 86f)
    }
    drawPath(bridge, blueInk, style = androidx.compose.ui.graphics.drawscope.Stroke(2.4f))
    // Hangers on the main span, following the same quadratic.
    repeat(14) { n ->
        val u = (n + 1) / 15f
        val x = 222 + 94 * u + 9 * u * u
        val y = 78 + 136 * u - 180 * u * u
        drawLine(blueInk, Offset(x, y), Offset(x, 129 - (x - 130) * .149f), 1.3f)
    }
    poly(blueInk, 114, 131, 400, 87, 400, 96, 114, 135)
    inkBox(blue, 0f, 145f, 400f, 59f)
    inkBox(blueInk, 0f, 177f, 400f, 27f)
    val rnd = Random(88)
    repeat(106) { n ->
        val x = rnd.nextFloat() * 420 - 25
        val y = 147f + rnd.nextFloat() * 57
        val color = when {
            x in 77f..130f && n % 3 == 0 -> cinnabar
            n % 4 == 0 -> paper
            y > 172 -> blue
            else -> foam
        }
        streak(color, x, y, 4f + rnd.nextFloat() * 44, rnd.nextFloat() * 2.6f + .75f)
    }
    // A launch crossing in front of the bridge.
    poly(paper, 179, 159, 233, 159, 264, 155, 252, 165, 189, 165)
    poly(paper, 193, 156, 197, 149, 228, 149, 238, 156)
    inkBox(paper, 211f, 141f, 2f, 11f)
    streak(paper, 134f, 166f, 116f, 2f)
    // Three swift silhouettes.
    fun swift(x: Float, y: Float, factor: Float) {
        translate(x, y) {
            scale(factor, factor, Offset.Zero) {
                val wings = Path().apply {
                    moveTo(-28f, -8f)
                    quadraticTo(-12f, -10f, 0f, 0f)
                    quadraticTo(10f, -15f, 28f, -16f)
                    quadraticTo(16f, -13f, 1f, 7f)
                    quadraticTo(-10f, -3f, -28f, -8f)
                }
                drawPath(wings, blueInk)
            }
        }
    }
    swift(192f, 45f, .8f)
    swift(229f, 31f, .47f)
    swift(248f, 51f, .32f)
}
