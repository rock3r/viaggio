package dev.viaggio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ArrowRightAlt
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val afterType = FontFamily(
    Font(R.font.afterimage_light, FontWeight.Light),
    Font(R.font.afterimage_medium, FontWeight.Medium),
)
private val afterNight = Color(0xFF08111A)
private val afterMoon = Color(0xFFF0F7FC)
private val afterFog = Color(0xFFB6C5D3)
private val afterIce = Color(0xFFA6E1FF)
private val afterLabel = TextStyle(
    fontFamily = afterType, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = afterFog,
)
private val afterName = afterLabel.copy(fontSize = 20.sp, letterSpacing = (-0.015).em, color = afterMoon)
private val afterLight = afterName.copy(fontWeight = FontWeight.Light, letterSpacing = (-0.035).em)

val Afterimage = Study(
    name = "Afterimage",
    family = Family.Type,
    idea = "City and gate reflected in wet asphalt, with departure times running down the margin.",
    colors = darkColorScheme(
        primary = afterIce, onPrimary = Color(0xFF00354A),
        primaryContainer = Color(0xFF224B61), onPrimaryContainer = Color(0xFFD9F2FF),
        inversePrimary = Color(0xFF275D78),
        secondary = afterFog, onSecondary = Color(0xFF152C3A),
        secondaryContainer = Color(0xFF294658), onSecondaryContainer = afterMoon,
        tertiary = Color(0xFFC5D7F9), onTertiary = Color(0xFF192E4B),
        tertiaryContainer = Color(0xFF314361), onTertiaryContainer = afterMoon,
        background = afterNight, onBackground = afterMoon,
        surface = afterNight, onSurface = afterMoon, surfaceTint = afterIce,
        inverseSurface = afterMoon, inverseOnSurface = afterNight,
        surfaceVariant = Color(0xFF283844), onSurfaceVariant = afterFog,
        outline = Color(0xFF899BA8), outlineVariant = Color(0xFF384854),
        surfaceDim = afterNight, surfaceBright = Color(0xFF33424F),
        surfaceContainerLowest = Color(0xFF040B13), surfaceContainerLow = Color(0xFF0E1923),
        surfaceContainer = Color(0xFF111F2B), surfaceContainerHigh = Color(0xFF192A36),
        surfaceContainerHighest = Color(0xFF253643),
    ),
    display = afterType,
    art = R.drawable.afterimage,
    trip = { AfterTrip(it) },
    flight = { AfterFlight(it) },
)

@Composable
private fun AfterStreet(j: Journey, scroll: ScrollState, width: Dp, height: Dp, flight: Boolean) {
    val word = if (flight) "B24" else "tokyo"
    val typeSize = if (flight) minOf(width * 0.39f, height * 0.4f) else minOf(width * 0.33f, height * 0.33f)
    val lettering = afterLight.copy(fontSize = with(LocalDensity.current) { typeSize.toSp() })
    val motion = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    val glint by animateFloatAsState(
        if (flight && j.tracking) 0.38f else 0.2f,
        MaterialTheme.motionScheme.defaultEffectsSpec(), label = "Reflected light",
    )
    Box(Modifier.fillMaxWidth().height(height).clipToBounds()) {
        // Keep the signal light in the crop and leave the pedestrian to the left of the type.
        Image(
            painterResource(R.drawable.afterimage), contentDescription = null,
            modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop, alignment = Alignment.CenterEnd,
        )
        Spacer(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to afterNight.copy(alpha = 0.88f), 0.19f to afterNight.copy(alpha = 0.62f),
            0.36f to afterNight.copy(alpha = 0.1f), 0.5f to afterNight.copy(alpha = 0.12f),
            0.61f to afterNight.copy(alpha = 0.56f), 0.82f to afterNight.copy(alpha = 0.85f),
            1f to afterNight,
        )))
        Row(
            Modifier.fillMaxWidth().padding(
                start = if (flight && !j.paired) 10.dp else 24.dp,
                end = if (flight) 24.dp else 10.dp, top = 8.dp,
            ).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (flight) {
                if (!j.paired) {
                    IconButton(onClick = j.back) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Navigate up", tint = afterMoon) }
                }
                Text("ANA NH 208", Modifier.weight(1f), style = afterName)
                Text("On time", style = afterLabel, color = afterMoon)
            } else {
                Text("Japan · 14–21 May 2027", Modifier.weight(1f), style = afterLabel, color = afterMoon, fontSize = 17.sp)
                IconButton(onClick = j.share) { Icon(Icons.Outlined.Share, contentDescription = "Share trip", tint = afterMoon) }
            }
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(end = 22.dp, bottom = typeSize * 0.17f)) {
            // Urbanist's baseline is 0.79 of the line. Its reflection drifts against the scroll.
            Text(
                word, style = lettering, color = afterIce, maxLines = 1,
                modifier = Modifier.clearAndSetSemantics {}.graphicsLayer {
                    val travel = if (motion?.scaleFactor == 0f) 0f else (scroll.value / height.toPx()).coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(1f, 0.8f)
                    scaleY = -0.5f - 0.25f * travel
                    translationX = size.width * 0.16f * travel
                    translationY = size.height * (0.025f + 0.09f * travel)
                    alpha = glint
                },
            )
            Text(
                word, style = lettering, maxLines = 1,
                modifier = Modifier.semantics { heading() }.graphicsLayer {
                    translationX = if (motion?.scaleFactor == 0f) 0f else -minOf(scroll.value * 0.15f, size.width * 0.13f)
                },
            )
        }
        Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(typeSize * 0.26f)
            .background(Brush.verticalGradient(listOf(afterNight.copy(alpha = 0f), afterNight))))
    }
}

@Composable
private fun AfterMoment(
    value: String,
    label: String,
    typeSize: Dp,
    modifier: Modifier = Modifier,
    signal: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.fillMaxWidth(0.4f)) {
            Text(
                value, style = afterLight, color = if (signal) afterIce else afterMoon,
                fontSize = with(LocalDensity.current) { typeSize.toSp() }, maxLines = 1,
            )
            if (label.isNotBlank()) Text(label, style = afterLabel)
        }
        Column(Modifier.weight(1f), content = content)
    }
}

@Composable
private fun AfterTrip(j: Journey) {
    val scroll = rememberScrollState()
    BoxWithConstraints(Modifier.fillMaxSize().background(afterNight)) {
        val pane = maxWidth
        val width = pane - 48.dp
        val clock = minOf(width * 0.137f, 56.dp)
        // Keep the gate and departure rows together above the navigation bar.
        val photo = minOf(pane * 1.06f, maxHeight * 0.55f, maxHeight - 240.dp).coerceAtLeast(180.dp)
        Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(bottom = 24.dp)) {
            AfterStreet(j, scroll, pane, photo, flight = false)
            Column(
                Modifier.fillMaxWidth().testTag("openFlight")
                    .clickable(role = Role.Button, onClickLabel = "Open flight", onClick = j.openFlight),
            ) {
                AfterMoment("B24", "", minOf(width * 0.215f, 96.dp), signal = true) {
                    Text("Gate changed", style = afterName, color = afterIce)
                    Text("from B12", style = afterLabel)
                    Text("Boarding 13:35", Modifier.padding(top = 4.dp), style = afterLabel, color = afterMoon, fontSize = 16.sp)
                }
                AfterMoment("14:15", "Fri 14 May", clock) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val code = with(LocalDensity.current) { minOf(34.dp, width * 0.092f).toSp() }
                        Text("MXP", style = afterName, fontSize = code)
                        Icon(Icons.AutoMirrored.Outlined.ArrowRightAlt, null, Modifier.size(28.dp), tint = afterFog)
                        Text("HND", style = afterName, fontSize = code)
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = afterMoon)
                    }
                    Text("ANA NH 208 · On time", style = afterLabel, fontSize = 14.sp)
                }
            }
            j.plans.forEach { plan ->
                AfterMoment(
                    plan.time, plan.date, clock,
                    Modifier.clickable(role = Role.Button) { j.openPlan(plan) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(plan.title, Modifier.weight(1f), style = afterName)
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = afterFog)
                    }
                    if (plan.detail.isNotBlank()) Text(plan.detail, style = afterLabel)
                }
            }
        }
    }
}

@Composable
private fun AfterFlight(j: Journey) {
    val scroll = rememberScrollState()
    val shift = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    BoxWithConstraints(Modifier.fillMaxSize().background(afterNight)) {
        val pane = maxWidth
        val width = pane - 48.dp
        val clock = minOf(width * 0.137f, 56.dp)
        val photo = minOf(pane * 0.86f, maxHeight * 0.4f).coerceAtLeast(218.dp)
        Column(Modifier.fillMaxWidth().verticalScroll(scroll).padding(bottom = 28.dp)) {
            AfterStreet(j, scroll, pane, photo, flight = true)
            AfterMoment("13:35", "Boarding", clock, signal = true) {
                Text("Gate changed", style = afterName, color = afterIce)
                Text("from B12", style = afterLabel)
            }
            Row(
                Modifier.fillMaxWidth().testTag("track")
                    .toggleable(j.tracking, role = Role.Switch) { j.toggleTracking() }
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedContent(
                    j.tracking,
                    modifier = Modifier.fillMaxWidth(0.4f),
                    transitionSpec = {
                        val way = if (targetState) 1 else -1
                        (slideInHorizontally(shift) { -way * it / 2 } + fadeIn(fade)) togetherWith
                            (slideOutHorizontally(shift) { way * it / 2 } + fadeOut(fade))
                    },
                    label = "Tracking handoff",
                ) { on ->
                    Text(
                        if (on) "On" else "Off", style = afterLight, color = if (on) afterIce else afterFog,
                        fontSize = with(LocalDensity.current) { clock.toSp() },
                    )
                }
                Text("Tracking", Modifier.weight(1f), style = afterName)
                Switch(checked = j.tracking, onCheckedChange = null)
            }
            AfterMoment("14:15", "Fri 14 May", clock) {
                Text("Milan Malpensa", style = afterName)
                Text("MXP · Terminal 1", style = afterLabel)
            }
            AfterMoment("10:05", "Sat 15 May", clock) {
                Text("Tokyo Haneda", style = afterName)
                Text("HND · Terminal 3", style = afterLabel)
            }
            AfterMoment("18A", "Seat", clock) {
                Text("Economy", style = afterName)
                Text("Boeing 787-9", style = afterLabel)
            }
            Text("12h 50m nonstop · Local times", Modifier.padding(horizontal = 24.dp, vertical = 14.dp), style = afterLabel)
        }
    }
}
