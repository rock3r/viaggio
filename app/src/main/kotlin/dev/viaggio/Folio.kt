package dev.viaggio

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ArrowOutward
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val FolioPaper = Color(0xFFF9F6EF)
private val FolioInk = Color(0xFF1D1916)
private val FolioGraphite = Color(0xFF605B55)
private val FolioRule = Color(0xFFAEA598)
private val FolioSeal = Color(0xFFAD301B)
private val FolioSerif = FontFamily(
    Font(R.font.folio_serif),
    Font(R.font.folio_italic, style = FontStyle.Italic),
)

val Folio = Study(
    name = "Folio",
    family = Family.Type,
    idea = "A rising sun sets the destination in type, then marks the changed gate.",
    colors = lightColorScheme(
        primary = FolioSeal, onPrimary = Color.White,
        primaryContainer = Color(0xFFFFDAD0), onPrimaryContainer = Color(0xFF561400),
        secondary = FolioGraphite, onSecondary = Color.White,
        secondaryContainer = Color(0xFFEADFD2), onSecondaryContainer = FolioInk,
        tertiary = FolioSeal, onTertiary = Color.White,
        tertiaryContainer = Color(0xFFFFDAD0), onTertiaryContainer = Color(0xFF561400),
        background = FolioPaper, onBackground = FolioInk,
        surface = FolioPaper, onSurface = FolioInk, surfaceTint = FolioSeal,
        surfaceVariant = Color(0xFFEBE7DF), onSurfaceVariant = FolioGraphite,
        surfaceDim = Color(0xFFDED9D0), surfaceBright = Color(0xFFFFFCF6),
        surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFF5F1E9),
        surfaceContainer = Color(0xFFF1EDE5), surfaceContainerHigh = Color(0xFFECE7DF),
        surfaceContainerHighest = Color(0xFFE4DED4),
        inverseSurface = FolioInk, inverseOnSurface = FolioPaper, inversePrimary = Color(0xFFFFB49F),
        outline = Color(0xFF797268), outlineVariant = FolioRule,
    ),
    display = FolioSerif,
    art = R.drawable.folio,
    trip = { FolioTrip(it) },
    flight = { FolioFlight(it) },
)

// Set short display strings on Instrument's cap line instead of its full 1.30 em
// line box. Body copy keeps its natural, scalable line boxes.
@Composable
private fun FolioPrint(
    text: String,
    em: Dp,
    modifier: Modifier = Modifier,
    italic: Boolean = false,
    color: Color = FolioInk,
    strong: Boolean = false,
) {
    Text(
        text,
        modifier.layout { measurable, constraints ->
            val type = measurable.measure(constraints)
            layout(type.width, (em * if (italic) 1.01f else .82f).roundToPx()) {
                type.placeRelative(0, (em * .77f).roundToPx() - type[FirstBaseline])
            }
        },
        style = TextStyle(
            color = color, fontFamily = FolioSerif,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            fontWeight = if (strong) FontWeight.Bold else FontWeight.Normal,
            fontSize = with(LocalDensity.current) { em.toSp() },
        ),
        softWrap = false,
    )
}

@Composable
private fun FolioNote(
    text: String,
    modifier: Modifier = Modifier,
    size: Int = 15,
    ink: Color = FolioInk,
    caps: Boolean = false,
) {
    Text(
        text, modifier,
        style = TextStyle(
            color = ink, fontFamily = FontFamily.SansSerif,
            fontWeight = if (ink == FolioGraphite) FontWeight.Normal else FontWeight.Medium,
            fontSize = size.sp, lineHeight = (size + 5).sp,
            letterSpacing = if (caps) 1.3.sp else 0.sp,
        ),
    )
}

@Composable
private fun FolioImprint(text: String, em: Dp, city: Boolean) {
    // Only the cover gets an entrance. The gate and its seal travel as one piece.
    var printed by rememberSaveable { mutableStateOf(!city) }
    val impression = remember { Animatable(if (printed) 1f else 0f) }
    val inkSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(Unit) {
        if (!printed) {
            printed = true
            impression.animateTo(1f, inkSpec)
        }
    }
    FolioPrint(
        text, em,
        (if (city) Modifier else Modifier.gateTransition().background(FolioPaper)).semantics { heading() }.drawBehind {
            val radius = em.toPx() * .35f
            val x = size.width * if (city) .93f else .81f
            val y = em.toPx() * (if (city) .32f else .4f) + radius * (1f - impression.value)
            drawCircle(Color(0xFFE5472B), radius, Offset(x, y))
        }.graphicsLayer {
            if (city) translationX = size.width * -.075f * (1f - impression.value)
        },
        italic = city,
        strong = !city,
    )
}

// A printer's rule inks in beneath the selected word, not across its glyphs.
private fun Modifier.folioUnderline(progress: () -> Float) = drawBehind {
    val length = size.width * progress().coerceIn(0f, 1f)
    val y = size.height + 2.dp.toPx()
    if (length > 0f) drawLine(FolioSeal, Offset(0f, y), Offset(length, y), 2.dp.toPx())
}

@Composable
private fun FolioTrip(j: Journey) {
    val input = remember { MutableInteractionSource() }
    val pressed by input.collectIsPressedAsState()
    val press = animateFloatAsState(
        if (pressed) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "Gate impression",
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(FolioPaper)) {
        val width = maxWidth
        val margin = (width * .06f).coerceIn(18.dp, 32.dp)
        val shallow = maxHeight < 420.dp
        val spread = shallow || width > maxHeight * .62f
        val cover = when {
            shallow -> minOf(width * .34f, maxHeight * .26f)
            spread -> width * .34f
            else -> width * .805f
        }
        val inset = if (shallow) 7.dp else 16.dp
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(start = margin, end = margin - 12.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FolioNote("JAPAN", size = 12, caps = true)
                HorizontalDivider(Modifier.padding(horizontal = 12.dp).width(26.dp), color = FolioInk)
                FolioNote("14–21 MAY 2027", Modifier.weight(1f), size = 12, caps = true)
                IconButton(onClick = j.share) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share trip", tint = FolioInk)
                }
            }
            // Open a facing page for the photograph in shallow panes instead of
            // cropping away either the tower or Fuji to fit a short banner.
            Box(Modifier.fillMaxWidth().height(cover)) {
                val fade = if (spread) {
                    Brush.horizontalGradient(0f to FolioPaper, .21f to FolioPaper.copy(alpha = 0f))
                } else {
                    Brush.verticalGradient(0f to FolioPaper, .46f to FolioPaper.copy(alpha = 0f))
                }
                Image(
                    painterResource(R.drawable.folio), contentDescription = null,
                    modifier = Modifier.align(Alignment.BottomEnd)
                        .fillMaxWidth(if (spread) .54f else 1f)
                        .height(if (spread) cover else width * .56f)
                        .drawWithContent {
                            drawContent()
                            drawRect(fade)
                        },
                    contentScale = ContentScale.Crop, alignment = Alignment.TopCenter,
                )
                Box(Modifier.align(if (spread) Alignment.CenterStart else Alignment.TopStart)
                    .padding(start = if (spread) margin else width * .038f)) {
                    FolioImprint("Tokyo", minOf(width * if (spread) .183f else .389f, cover * .84f), city = true)
                }
            }
            Column(
                Modifier.fillMaxWidth().testTag("openFlight")
                    .clickable(
                        interactionSource = input, indication = ripple(color = FolioSeal),
                        role = Role.Button, onClickLabel = "Open flight", onClick = j.openFlight,
                    ).padding(horizontal = margin, vertical = inset),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FolioNote("TODAY   /   ANA NH 208", Modifier.weight(1f), size = 12, caps = true)
                    FolioPrint("On time", 24.dp, italic = true)
                    Icon(Icons.Outlined.ArrowOutward, null, Modifier.padding(start = 14.dp).size(22.dp), FolioInk)
                }
                val type = (width * .172f).coerceAtMost(if (shallow) 56.dp else 88.dp)
                Row(
                    Modifier.padding(top = if (shallow) 4.dp else 12.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FolioPrint("MXP", type)
                    HorizontalDivider(Modifier.weight(1f).padding(horizontal = 10.dp), thickness = 1.5.dp, color = FolioGraphite)
                    FolioPrint("to", 30.dp, italic = true)
                    HorizontalDivider(Modifier.weight(1f).padding(horizontal = 10.dp), thickness = 1.5.dp, color = FolioGraphite)
                    FolioPrint("HND", type)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    FolioNote("Departs 14:15", Modifier.weight(1f))
                    FolioNote("Arrives 10:05 +1")
                }
                HorizontalDivider(Modifier.padding(vertical = inset), color = FolioRule)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        FolioNote("Gate changed", size = 17, ink = FolioSeal)
                        Text(
                            buildAnnotatedString {
                                append("Boards 13:35")
                                withStyle(SpanStyle(color = FolioGraphite, fontSize = 14.sp, fontWeight = FontWeight.Normal)) {
                                    append(" · In 10 min")
                                }
                            },
                            color = FolioInk, fontSize = 16.sp, lineHeight = 21.sp,
                            fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
                        )
                    }
                    FolioOldGate()
                    FolioPrint("B24", type, Modifier.padding(start = 12.dp).gateTransition().background(FolioPaper)
                        .graphicsLayer { translationY = 2.dp.toPx() * press.value }
                        .folioUnderline { press.value }, color = FolioSeal, strong = true)
                }
            }
            j.plans.forEach { plan ->
                HorizontalDivider(Modifier.padding(horizontal = margin), color = FolioRule)
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { j.openPlan(plan) }
                        .padding(horizontal = margin, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.width((width * .22f).coerceIn(76.dp, 112.dp))) {
                        FolioPrint(plan.time, 29.dp)
                        FolioNote(plan.date, Modifier.padding(top = 4.dp), 14, FolioGraphite)
                    }
                    Column(Modifier.weight(1f)) {
                        FolioNote(plan.title, size = 17)
                        if (plan.detail.isNotBlank()) FolioNote(plan.detail, size = 14, ink = FolioGraphite)
                    }
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = FolioGraphite)
                }
            }
        }
    }
}

@Composable
private fun FolioOldGate() {
    FolioPrint(
        "B12", 32.dp,
        Modifier.drawWithContent {
            drawContent()
            drawLine(FolioSeal, Offset(0f, size.height * .69f), Offset(size.width, size.height * .15f), 2.5.dp.toPx())
        },
        italic = true, color = FolioGraphite,
    )
}

@Composable
private fun FolioFlight(j: Journey) {
    val ink = animateFloatAsState(
        if (j.tracking) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "Tracking underline",
    )
    BoxWithConstraints(Modifier.fillMaxSize().background(FolioPaper)) {
        val width = maxWidth
        val margin = (width * .06f).coerceIn(18.dp, 32.dp)
        val shallow = maxHeight < 420.dp
        Column(
            Modifier.verticalScroll(rememberScrollState())
                .padding(horizontal = margin, vertical = if (shallow) 4.dp else 12.dp),
        ) {
            Row(Modifier.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!j.paired) {
                    IconButton(onClick = j.back) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to trip", tint = FolioInk)
                    }
                }
                FolioNote("ANA NH 208", size = 16, caps = true)
                HorizontalDivider(Modifier.weight(1f).padding(horizontal = 14.dp), color = FolioInk)
                FolioPrint("On time", 26.dp, italic = true)
            }
            Row(Modifier.padding(vertical = if (shallow) 8.dp else 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    FolioNote("Gate changed", size = 18, ink = FolioSeal)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FolioNote("from", Modifier.padding(end = 8.dp), ink = FolioGraphite)
                        FolioOldGate()
                    }
                }
                FolioImprint("B24", (width * .35f).coerceAtMost(if (shallow) 122.dp else 175.dp), city = false)
            }
            HorizontalDivider(color = FolioInk)
            Row(
                Modifier.fillMaxWidth().padding(vertical = if (shallow) 10.dp else 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val valueSize = (width * .092f).coerceAtMost(44.dp)
                FolioField("BOARDING", "13:35", valueSize, boarding = true)
                FolioField("SEAT", "18A", valueSize)
                FolioField("CABIN", "Economy", valueSize, italic = true)
            }
            HorizontalDivider(color = FolioRule)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).testTag("track")
                    .toggleable(j.tracking, role = Role.Switch) { j.toggleTracking() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FolioNote("Flight tracking", Modifier.weight(1f), 17)
                FolioNote(if (j.tracking) "On" else "Off", Modifier.padding(end = 12.dp).folioUnderline { ink.value }, 17,
                    if (j.tracking) FolioSeal else FolioGraphite)
                Switch(checked = j.tracking, onCheckedChange = null)
            }
            HorizontalDivider(color = FolioInk)
            FolioNote("Local times  /  Nonstop  /  12h 50m", Modifier.padding(top = 22.dp), 14, FolioGraphite)
            val timeSize = (width * .135f).coerceAtMost(70.dp)
            FolioStop("14:15", "Fri 14 May", "Milan · MXP", "Malpensa, Terminal 1", timeSize, "Departs")
            HorizontalDivider(color = FolioRule)
            FolioStop("10:05", "Sat 15 May", "Tokyo · HND", "Haneda, Terminal 3", timeSize, "Arrives")
            HorizontalDivider(color = FolioRule)
            FolioNote("Boeing 787-9", Modifier.padding(vertical = 16.dp), 15, FolioGraphite)
        }
    }
}

@Composable
private fun FolioField(label: String, value: String, valueSize: Dp, italic: Boolean = false, boarding: Boolean = false) {
    val ink = if (boarding) FolioSeal else FolioInk
    Column {
        FolioNote(label, size = 12, ink = ink, caps = true)
        FolioPrint(value, valueSize, Modifier.padding(top = 8.dp), italic = italic, color = ink, strong = boarding)
    }
}

@Composable
private fun FolioStop(time: String, date: String, city: String, airport: String, size: Dp, action: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.fillMaxWidth(.4f)) {
            FolioNote(action, size = 14)
            FolioPrint(time, size)
            FolioNote(date, Modifier.padding(top = 4.dp), 14, FolioGraphite)
        }
        Column {
            FolioNote(city, size = 19)
            FolioNote(airport, Modifier.padding(top = 4.dp), 15, FolioGraphite)
        }
    }
}
