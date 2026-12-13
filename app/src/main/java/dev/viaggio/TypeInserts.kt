package dev.viaggio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot

/**
 * A second, useful reading of the same cover. One draw-phase mask keeps the surrounding
 * typography, station clock and hit areas fixed while uncovering the information.
 */
@Composable
internal fun Edition.PhotoInsert(modifier: Modifier, photo: @Composable () -> Unit) {
    val edition = this
    val (label, icon) = when (edition) {
        Edition.Dispatch -> "Flight times" to Icons.Rounded.Schedule
        Edition.Aperture -> "City clocks" to Icons.Rounded.Public
        Edition.Folio -> "Arrival day" to Icons.Rounded.Today
        Edition.Interval -> return photo()
    }
    var open by rememberSaveable { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val progress = animateFloatAsState(
        targetValue = if (open) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "Uncover $label",
    )
    BoxWithConstraints(
        modifier.then(if (focused) Modifier.border(4.dp, Color.White).border(2.dp, Color.Black) else Modifier)
            .semantics { stateDescription = if (open) "$label open" else "Photo" }
            .clickable(
                interactionSource = interaction, indication = LocalIndication.current,
                role = Role.Button, onClickLabel = if (open) "Show photograph" else "Show ${label.lowercase()}",
            ) {
                open = !open
                haptics.performHapticFeedback(if (open) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            },
    ) {
        val tight = maxHeight < 102.dp || maxWidth < 310.dp
        photo()
        val anchored = edition == Edition.Aperture
        if (!open) {
            Row(
                Modifier.align(if (anchored) Alignment.TopEnd else Alignment.BottomEnd)
                    .padding(8.dp).background(Color(0xF20C1018), controlShape)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, null, Modifier.size(16.dp), tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text(
                    label, color = Color.White, fontWeight = FontWeight.Bold,
                    fontSize = 13.sp, lineHeight = 17.sp,
                )
            }
        }
        val front = if (anchored) accent else paper
        val back = if (anchored) paper.copy(alpha = .92f) else accent
        Row(
            Modifier.matchParentSize().then(if (open) Modifier else Modifier.clearAndSetSemantics {})
                .drawWithCache {
                    val shutter = Path()
                    val radius = hypot(size.width, size.height)
                    onDrawWithContent {
                        val t = progress.value.coerceIn(0f, 1f)
                        if (t <= 0f) return@onDrawWithContent
                        if (t >= 1f) {
                            drawContent()
                            return@onDrawWithContent
                        }
                        shutter.reset()
                        when (edition) {
                            Edition.Dispatch -> {
                                // The same 2:1:1 widths used in the photograph, released in order.
                                var x = 0f
                                repeat(3) { panel ->
                                    val right = size.width * (.5f + panel * .25f)
                                    val height = size.height * (1.5f * t - panel * .25f).coerceIn(0f, 1f)
                                    shutter.addRect(Rect(x, 0f, right, height))
                                    x = right
                                }
                            }
                            Edition.Aperture -> shutter.addOval(
                                Rect(Offset(size.width * .84f, size.height * .18f), radius * t),
                            )
                            Edition.Folio -> shutter.addRect(
                                Rect(0f, size.height * (1f - t), size.width, size.height),
                            )
                            Edition.Interval -> Unit
                        }
                        clipPath(shutter) { this@onDrawWithContent.drawContent() }
                    }
                }
                .background(back).padding(horizontal = if (tight) 8.dp else 12.dp),
            horizontalArrangement = Arrangement.spacedBy(if (tight) 6.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val readings = when (edition) {
                Edition.Dispatch -> listOf(
                    "Board" to "10:25", "Depart" to "11:10", "Land +1" to "07:30",
                )
                Edition.Aperture -> listOf("Milan" to "09:43", "Tokyo +7h" to "16:43")
                Edition.Folio -> listOf("Haneda" to "07:30", "Train" to "09:05", "Hotel" to "15:00")
                Edition.Interval -> emptyList()
            }
            readings.forEachIndexed { index, (caption, value) ->
                Column(Modifier.weight(1f)) {
                    Index(caption, color = front, size = if (tight) 10 else 12)
                    Display(value, if (tight) 20 else 48, color = front, spacing = -.025f)
                    if (!tight && edition == Edition.Dispatch) {
                        Index(if (index == 2) "HND · 19" else "MXP · 18", color = front, size = 11)
                    }
                }
            }
            Icon(Icons.Rounded.Close, null, Modifier.size(20.dp), tint = front)
        }
    }
}

/** A minute scale. Countdown reads minutes remaining, wall clock reads the minute hand. */
@Composable
internal fun Edition.MinuteScale(wallTime: Boolean) {
    val marker = animateFloatAsState(
        targetValue = if (wallTime) 25f else 42f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "Boarding clock minutes",
    )
    Canvas(Modifier.fillMaxWidth().height(20.dp)) {
        val step = (size.width - 2.dp.toPx()) / 60
        val now = marker.value
        for (i in 0..60) {
            val x = step * i + 1.dp.toPx()
            val length = if (i % 5 == 0) .68f else .31f
            drawLine(
                if (i <= now) accent else faint,
                Offset(x, size.height * (1f - length)), Offset(x, size.height),
                if (i % 5 == 0) 1.6.dp.toPx() else 1.dp.toPx(),
            )
        }
        val x = step * now + 1.dp.toPx()
        drawLine(accent, Offset(x, 0f), Offset(x, size.height), 3.dp.toPx())
    }
}
