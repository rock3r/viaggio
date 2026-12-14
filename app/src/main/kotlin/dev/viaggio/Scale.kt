package dev.viaggio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val scaleFace = FontFamily(Font(R.font.scale_anton))
private val scaleSheet = Color(0xFFF8F8F5)
private val scaleInk = Color(0xFF121313)
private val scaleGraphite = Color(0xFF525555)
private val scaleSignal = Color(0xFFC6320C)

val Scale = Study(
    name = "Scale",
    family = Family.Type,
    idea = "A folding photo poster. The new gate takes over the masthead.",
    colors = lightColorScheme(
        primary = scaleSignal, onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDBCF), onPrimaryContainer = Color(0xFF631400),
        inversePrimary = Color(0xFFFFB59E),
        secondary = scaleInk, onSecondary = scaleSheet,
        secondaryContainer = scaleInk, onSecondaryContainer = scaleSheet,
        tertiary = scaleGraphite, onTertiary = Color.White,
        tertiaryContainer = Color(0xFFE2E4E3), onTertiaryContainer = scaleInk,
        background = scaleSheet, onBackground = scaleInk,
        surface = scaleSheet, onSurface = scaleInk, surfaceTint = scaleInk,
        inverseSurface = scaleInk, inverseOnSurface = scaleSheet,
        surfaceVariant = Color(0xFFE4E5E2), onSurfaceVariant = scaleGraphite,
        outline = Color(0xFF6C7171), outlineVariant = Color(0xFFA7ACAA),
        surfaceDim = Color(0xFFD9DAD7), surfaceBright = Color.White,
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF3F3F0),
        surfaceContainer = Color(0xFFEFEFEC), surfaceContainerHigh = Color(0xFFE9E9E6),
        surfaceContainerHighest = Color(0xFFE3E3E0),
    ),
    display = scaleFace,
    art = R.drawable.scale,
    trip = { ScaleTrip(it) },
    flight = { ScaleFlight(it) },
)

// Anton has 0.86 em caps in a 1.5 em line box. Center just the caps in the poster grid.
@Composable
private fun ScaleWord(value: String, size: Dp, modifier: Modifier = Modifier, color: Color = scaleInk) {
    Text(
        text = value,
        modifier = modifier.height(size).wrapContentHeight(unbounded = true),
        style = TextStyle(
            fontFamily = scaleFace, fontSize = with(LocalDensity.current) { size.toSp() },
            letterSpacing = (-0.012).em, color = color,
        ),
        maxLines = 1,
        softWrap = false,
    )
}

@Composable
private fun Modifier.pressFold(input: MutableInteractionSource): Modifier {
    val pressed by input.collectIsPressedAsState()
    val fold = animateFloatAsState(
        if (pressed) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "Poster pressure",
    )
    return graphicsLayer {
        transformOrigin = TransformOrigin(.5f, 1f)
        scaleY = 1f - .14f * fold.value
        scaleX = 1f - .03f * fold.value
    }
}

@Composable
private fun ScalePoster(
    headingSize: Dp,
    photoHeight: Dp,
    scroll: ScrollState,
    flight: Boolean,
    headingHeight: Dp = headingSize,
) {
    val motion = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    Column(verticalArrangement = Arrangement.spacedBy(if (flight) 0.dp else (-8).dp)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScaleWord(
                if (flight) "B24" else "TOKYO", headingSize,
                modifier = (if (flight) Modifier.gateTransition().background(scaleSheet) else
                    Modifier.height(headingHeight).wrapContentHeight(unbounded = true))
                    .semantics { heading() }.graphicsLayer {
                        // Keep the baseline at the wing, even when the shallow poster starts folded.
                        val fold = if (motion?.scaleFactor == 0f) 0f else (scroll.value / headingHeight.toPx()).coerceIn(0f, 1f)
                        transformOrigin = TransformOrigin(0f, .5f)
                        scaleY = (headingHeight / headingSize) * (1f - 0.58f * fold)
                        translationY = headingHeight.toPx() * .29f * fold
                        scaleX = 1f - 0.13f * fold
                    },
                color = if (flight) scaleSignal else scaleInk,
            )
            if (flight) {
                Column(Modifier.weight(1f).padding(start = 12.dp), horizontalAlignment = Alignment.End) {
                    Text("Gate changed", fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.End)
                    Text("from B12", fontSize = 15.sp, color = scaleGraphite)
                    Spacer(Modifier.height(10.dp))
                    Text("Boarding", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = scaleSignal)
                    Text("13:35", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = scaleSignal)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(photoHeight).clipToBounds()) {
            Image(
                painterResource(R.drawable.scale), contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
            )
            Spacer(Modifier.fillMaxSize().background(Brush.verticalGradient(
                0f to scaleSheet, 0.16f to scaleSheet.copy(alpha = 0f),
            )))
        }
    }
}

@Composable
private fun ScaleRoute(size: Dp, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        ScaleWord("MXP", size)
        Canvas(Modifier.weight(1f).padding(horizontal = size * 0.12f).height(size * 0.54f)) {
            val tip = Offset(this.size.width - 2.dp.toPx(), center.y)
            val wing = this.size.height * 0.46f
            val stroke = (this.size.height * 0.14f).coerceAtLeast(3.dp.toPx())
            drawLine(scaleInk, Offset(0f, center.y), tip, stroke)
            drawLine(scaleInk, tip - Offset(wing, wing), tip + Offset(stroke * 0.3f, stroke * 0.3f), stroke)
            drawLine(scaleInk, tip - Offset(wing, -wing), tip + Offset(stroke * 0.3f, -stroke * 0.3f), stroke)
        }
        ScaleWord("HND", size)
    }
}

@Composable
private fun ScaleTrip(j: Journey) {
    val scroll = rememberScrollState()
    val input = remember { MutableInteractionSource() }
    BoxWithConstraints(Modifier.fillMaxSize().background(scaleSheet)) {
        val width = maxWidth - 40.dp
        val short = maxHeight < 560.dp
        val shallow = maxHeight < 420.dp
        val title = width * .435f
        val titleHeight = if (shallow) minOf(title, maxHeight * .26f) else title
        val gate = if (shallow) minOf(width * .244f, 60.dp) else width * .244f
        val photo = when {
            shallow -> (maxHeight - titleHeight - gate - 132.dp).coerceAtLeast(56.dp)
            short -> (maxHeight - titleHeight - gate - 168.dp).coerceAtLeast(80.dp)
            else -> minOf(maxWidth * 0.67f, maxHeight * 0.35f).coerceAtLeast(160.dp)
        }
        val gap = if (shallow) 4.dp else 8.dp
        Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(bottom = 24.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = if (shallow) 0.dp else 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Japan", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("14–21 May 2027", Modifier.weight(1f).padding(start = 16.dp), color = scaleGraphite, fontSize = 15.sp)
                IconButton(onClick = j.share) { Icon(Icons.Outlined.Share, contentDescription = "Share trip") }
            }
            ScalePoster(title, photo, scroll, flight = false, headingHeight = titleHeight)
            Column(
                Modifier.fillMaxWidth().testTag("openFlight")
                    .clickable(
                        interactionSource = input, indication = ripple(color = scaleSignal),
                        role = Role.Button, onClickLabel = "Open flight", onClick = j.openFlight,
                    ).padding(horizontal = 20.dp, vertical = if (short) gap else 16.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ANA NH 208", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("On time", Modifier.weight(1f).padding(start = 12.dp), fontSize = 15.sp, color = scaleGraphite)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(28.dp))
                }
                Spacer(Modifier.height(gap))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.fillMaxWidth(0.578f)) {
                        ScaleRoute(if (shallow) minOf(width * .134f, 44.dp) else width * .134f, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(gap))
                        Text("Boarding 13:35", color = scaleSignal, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Departs 14:15 · Milan", fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 19.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        ScaleWord("B24", gate, Modifier.gateTransition().background(scaleSheet).pressFold(input), scaleSignal)
                        Text("Gate changed", fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 19.sp, textAlign = TextAlign.End)
                        Text("from B12", color = scaleGraphite, fontSize = 15.sp, lineHeight = 19.sp)
                    }
                }
            }
            j.plans.forEach { plan ->
                HorizontalDivider(Modifier.padding(horizontal = 20.dp))
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { j.openPlan(plan) }
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.width(width * 0.285f)) {
                        ScaleWord(plan.time, minOf(width * 0.105f, 40.dp))
                        Text(plan.date, color = scaleGraphite, fontSize = 14.sp)
                    }
                    Column(Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(plan.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        if (plan.detail.isNotBlank()) Text(plan.detail, color = scaleGraphite, fontSize = 15.sp)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
            }
        }
    }
}

@Composable
private fun ScaleFlight(j: Journey) {
    val scroll = rememberScrollState()
    val input = remember { MutableInteractionSource() }
    val roll = MaterialTheme.motionScheme.fastSpatialSpec<IntOffset>()
    BoxWithConstraints(Modifier.fillMaxSize().background(scaleSheet)) {
        val width = maxWidth - 40.dp
        val shallow = maxHeight < 420.dp
        val gate = if (shallow) minOf(width * .39f, 116.dp) else width * .39f
        val photo = if (shallow) maxHeight * .22f else minOf(maxWidth * 0.61f, maxHeight * 0.26f).coerceAtLeast(128.dp)
        Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(bottom = 28.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = if (j.paired) 20.dp else 8.dp, end = 20.dp, top = 6.dp)
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!j.paired) {
                    IconButton(onClick = j.back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Navigate up") }
                }
                Text("ANA NH 208", Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("On time", color = scaleGraphite, fontSize = 16.sp)
            }
            ScalePoster(gate, photo, scroll, flight = true)
            Row(
                Modifier.fillMaxWidth().testTag("track")
                    .toggleable(
                        value = j.tracking, interactionSource = input, indication = ripple(color = scaleSignal),
                        role = Role.Switch, onValueChange = { j.toggleTracking() },
                    ).padding(horizontal = 20.dp, vertical = if (shallow) 8.dp else 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Flight tracking", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                AnimatedContent(
                    targetState = j.tracking,
                    modifier = Modifier.padding(horizontal = 12.dp).width(40.dp).pressFold(input).clipToBounds(),
                    contentAlignment = Alignment.Center,
                    transitionSpec = {
                        val direction = if (targetState) 1 else -1
                        slideInVertically(roll) { it * direction } togetherWith
                            slideOutVertically(roll) { -it * direction }
                    },
                    label = "Tracking drum",
                ) { on -> ScaleWord(if (on) "On" else "Off", 28.dp, color = if (on) scaleSignal else scaleInk) }
                Switch(checked = j.tracking, onCheckedChange = null)
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                HorizontalDivider()
                Spacer(Modifier.height(16.dp))
                ScaleRoute(width * 0.205f, Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Milan Malpensa", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Terminal 1", fontSize = 15.sp, color = scaleGraphite)
                        Text("Departs", Modifier.padding(top = 8.dp), fontSize = 15.sp)
                        Text("14:15", fontWeight = FontWeight.Bold, fontSize = 26.sp)
                        Text("Fri 14 May", fontSize = 15.sp, color = scaleGraphite)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Tokyo Haneda", fontSize = 16.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                        Text("Terminal 3", fontSize = 15.sp, color = scaleGraphite)
                        Text("Arrives", Modifier.padding(top = 8.dp), fontSize = 15.sp)
                        Text("10:05", fontWeight = FontWeight.Bold, fontSize = 26.sp)
                        Text("Sat 15 May", fontSize = 15.sp, color = scaleGraphite)
                    }
                }
                Text("12h 50m nonstop · Local times", Modifier.padding(vertical = 16.dp), fontSize = 15.sp)
                HorizontalDivider()
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Seat 18A · Economy", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Boeing 787-9", color = scaleGraphite, fontSize = 16.sp)
                }
            }
        }
    }
}
