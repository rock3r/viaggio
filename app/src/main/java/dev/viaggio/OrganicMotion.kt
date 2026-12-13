@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import kotlin.math.*

// Preserve the original stroke caps, outlines, colours and painter's order. Split each
// flat drawing once, so only the joint or carriage needs a new transform during input.
private fun ImageVector.layer(paths: IntRange): ImageVector {
    val result = ImageVector.Builder(name, defaultWidth, defaultHeight, viewportWidth, viewportHeight)
    for (index in paths) {
        val path = root[index] as VectorPath
        result.addPath(
            pathData = path.pathData, pathFillType = path.pathFillType,
            fill = path.fill, fillAlpha = path.fillAlpha, stroke = path.stroke,
            strokeAlpha = path.strokeAlpha, strokeLineWidth = path.strokeLineWidth,
            strokeLineCap = path.strokeLineCap, strokeLineJoin = path.strokeLineJoin,
            strokeLineMiter = path.strokeLineMiter
        )
    }
    return result.build()
}

@Composable
private fun ArtJoint(
    modifier: Modifier,
    @DrawableRes id: Int,
    moving: IntRange,
    expectedPathCount: Int,
    transform: GraphicsLayerScope.() -> Unit
) {
    val source = ImageVector.vectorResource(id)
    val planes = remember(source) {
        // If a resource changes shape during illustration work, fall back to the full drawing.
        if (source.root.size != expectedPathCount || source.root.any { it !is VectorPath }) {
            listOf(source)
        } else {
            listOf(
                source.layer(0 until moving.first),
                source.layer(moving),
                source.layer(moving.last + 1 until source.root.size)
            )
        }
    }
    Box(modifier.clipToBounds()) {
        planes.forEachIndexed { index, image ->
            val bounds = Modifier.matchParentSize()
            Image(
                imageVector = image, contentDescription = null, contentScale = ContentScale.FillBounds,
                modifier = if (index == 1) bounds.graphicsLayer(block = transform) else bounds
            )
        }
    }
}

@Composable
internal fun LuckyCat(modifier: Modifier, cue: Int, greet: Boolean = false) {
    val paw = remember { Animatable(0f) }
    val fast = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val settle = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    var previous by remember { mutableIntStateOf(if (greet) -1 else cue) }
    LaunchedEffect(cue) {
        if (cue != previous) {
            previous = cue
            paw.animateTo(1f, fast)
            paw.animateTo(-.3f, fast)
            paw.animateTo(0f, settle)
        }
    }
    Box(modifier) {
        // Four paths form the foreleg between the coin and the cheek.
        ArtJoint(Modifier.matchParentSize(), R.drawable.o_hanami, 8..11, 74) {
            transformOrigin = TransformOrigin(70f / 252, 144f / 252)
            rotationZ = -23f * paw.value
        }
        Canvas(Modifier.matchParentSize()) {
            val t = paw.value.coerceIn(0f, 1f)
            if (t <= 0f) return@Canvas
            val radius = size.width * .026f * t
            repeat(3) { k ->
                val origin = Offset(
                    size.width * (.14f - .04f * t + k * .07f),
                    size.height * (.28f - t * (.1f + .06f * k))
                )
                rotate(k * 22f + 36f * t, origin) {
                    val color = if (k == 1) Color(0xFFFFBE2E) else Color(0xFFF12558)
                    drawLine(color, origin - Offset(radius, 0f), origin + Offset(radius, 0f), radius * .4f)
                    drawLine(color, origin - Offset(0f, radius), origin + Offset(0f, radius), radius * .4f)
                }
            }
        }
    }
}

@Composable
internal fun CraneFlight(modifier: Modifier, japanese: Boolean) {
    val crossing = animateFloatAsState(if (japanese) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(), label = "Change direction card")
    // The primaries move around the shoulder while the head and background stay still.
    ArtJoint(modifier, R.drawable.o_grove, 26..28, 89) {
        val phase = crossing.value.coerceIn(0f, 1f)
        transformOrigin = TransformOrigin(166f / 380, 84f / 194)
        rotationZ = -21f * sin(phase * PI.toFloat()) - 3f * phase
    }
}

@Composable
internal fun PassingTrain(modifier: Modifier, times: Boolean) {
    val position = animateFloatAsState(if (times) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(), label = "Switch station clocks")
    // Train body, stripe and windows travel together along the rising viaduct.
    ArtJoint(modifier, R.drawable.o_tidepool, 62..94, 127) {
        translationX = size.width * .198f * position.value
        translationY = -size.height * .052f * position.value
    }
}
