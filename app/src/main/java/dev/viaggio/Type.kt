@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** The four editions share travel facts and typesetting tools, but use different grids. */
internal enum class Edition(val ink: Color, val paper: Color, val accent: Color, val dark: Boolean) {
    Aperture(Color(0xFFF6F6F5), Color(0xFF0D0E0E), Color(0xFFD8FE66), true),
    Folio(Color(0xFF221F1D), Color(0xFFFAF7EF), Color(0xFFB32D19), false),
    Dispatch(Color(0xFF101219), Color(0xFFF9F9F9), Color(0xFF173FE5), false),
    Interval(Color(0xFFF6F3E9), Color(0xFF191E23), Color(0xFFFFC159), true);

    val sub = lerp(ink, paper, .29f)
    val faint = lerp(paper, ink, .23f)
    val margin get() = if (this == Dispatch) 16.dp else 22.dp
    val controlShape
        get() = when (this) {
            Aperture -> CircleShape
            Folio, Dispatch -> RoundedCornerShape(2.dp)
            Interval -> RoundedCornerShape(12.dp)
        }
    val face: FontFamily
        get() = when (this) {
            Aperture -> Faces.sans
            Folio -> Faces.slab
            Dispatch -> Faces.condensed
            Interval -> Faces.human
        }

    fun colors(): ColorScheme {
        val base = if (dark) darkColorScheme() else lightColorScheme()
        val accentPaper = lerp(paper, accent, .16f)
        val neutral = lerp(paper, ink, .10f)
        return base.copy(
            primary = accent, onPrimary = paper, primaryContainer = accentPaper, onPrimaryContainer = ink,
            secondary = ink, onSecondary = paper, secondaryContainer = accent, onSecondaryContainer = paper,
            tertiary = accent, onTertiary = paper, tertiaryContainer = accentPaper, onTertiaryContainer = ink,
            background = paper, onBackground = ink, surface = paper, onSurface = ink,
            surfaceTint = Color.Transparent, surfaceVariant = neutral, onSurfaceVariant = sub,
            surfaceContainerLowest = paper, surfaceContainerLow = lerp(paper, ink, .025f),
            surfaceContainer = lerp(paper, ink, .045f), surfaceContainerHigh = lerp(paper, ink, .07f),
            surfaceContainerHighest = neutral, outline = lerp(ink, paper, .42f), outlineVariant = faint,
            inverseSurface = ink, inverseOnSurface = paper, inversePrimary = accentPaper,
        )
    }
}

fun TypeName(i: Int) = Edition.entries[i].name

@Composable
fun TypeTheme(i: Int, content: @Composable () -> Unit) {
    val e = Edition.entries[i]
    val display = e.face
    val body = if (e == Edition.Interval) Faces.human else Faces.sans
    val type = remember(display, body) {
        val base = Typography()
        fun TextStyle.headline() = copy(fontFamily = display, fontWeight = FontWeight.Bold)
        Typography(
            displayLarge = base.displayLarge.headline(),
            displayMedium = base.displayMedium.headline(),
            displaySmall = base.displaySmall.headline(),
            headlineLarge = base.headlineLarge.headline(),
            headlineMedium = base.headlineMedium.headline(),
            headlineSmall = base.headlineSmall.headline(),
            titleLarge = base.titleLarge.headline(),
            titleMedium = base.titleMedium.copy(fontFamily = body, fontWeight = FontWeight.Bold),
            titleSmall = base.titleSmall.copy(fontFamily = body, fontWeight = FontWeight.Bold),
            bodyLarge = base.bodyLarge.copy(fontFamily = body),
            bodyMedium = base.bodyMedium.copy(fontFamily = body),
            bodySmall = base.bodySmall.copy(fontFamily = body),
            labelLarge = base.labelLarge.copy(fontFamily = body, fontWeight = FontWeight.Bold),
            labelMedium = base.labelMedium.copy(fontFamily = body, fontWeight = FontWeight.Bold),
            labelSmall = base.labelSmall.copy(fontFamily = body),
        )
    }
    MaterialExpressiveTheme(
        colorScheme = remember(e) { e.colors() },
        typography = type,
        motionScheme = MotionScheme.expressive(),
        shapes = Shapes(small = e.controlShape),
        content = content,
    )
}

@Composable
fun TypeScreen(i: Int, j: Journey) {
    val e = Edition.entries[i]
    CompositionLocalProvider(LocalContentColor provides e.ink) {
        key(e, j.page) {
            val scroll = rememberScrollState()
            // Measure the actual navigation pane, before scrolling removes the height bound.
            BoxWithConstraints(Modifier.fillMaxSize().background(e.paper)) {
                val largeText = LocalDensity.current.fontScale > 1.15f
                val short = maxHeight < 400.dp
                val tight = maxWidth < 350.dp || largeText
                val compactToday = tight || maxHeight < 680.dp || maxWidth > maxHeight
                val split = short && maxWidth >= 500.dp
                val compactPlan = tight || maxHeight < 520.dp
                val compactFlight = tight || maxHeight < 550.dp
                Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    when (j.page) {
                        Page.Today -> if (compactToday) {
                            e.CompactCover(j, short = short, split = split)
                        } else {
                            when (e) {
                                Edition.Aperture -> ApertureCover(j)
                                Edition.Folio -> FolioCover(j)
                                Edition.Dispatch -> DispatchCover(j)
                                Edition.Interval -> IntervalCover(j)
                            }
                        }
                        Page.Plan -> e.Contents(j, compact = compactPlan)
                        Page.Flight -> e.FlightSheet(j, compact = compactFlight)
                        Page.Add, Page.Booking, Page.Share -> Unit
                    }
                    Spacer(Modifier.height(20.dp))
                }
            }
        }
    }
}

/** Only short, fixed display strings shrink to fit. All body copy wraps at the user's scale. */
@Composable
internal fun Edition.Display(
    text: String,
    max: Int,
    modifier: Modifier = Modifier,
    color: Color = ink,
    align: TextAlign = TextAlign.Start,
    bold: Boolean = true,
    spacing: Float = if (this == Edition.Dispatch) -.025f else -.052f,
) {
    Text(
        text = text, modifier = modifier, color = color, textAlign = align, maxLines = 1,
        autoSize = TextAutoSize.StepBased(12.sp, max.sp, 1.sp),
        style = TextStyle(
            fontFamily = face,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            letterSpacing = spacing.em,
            fontFeatureSettings = "'kern', 'tnum'",
        ),
    )
}

@Composable
internal fun Edition.Index(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = sub,
    size: Int = 12,
) {
    Text(
        text.uppercase(), modifier, color = color, fontSize = size.sp,
        fontFamily = Faces.mono, letterSpacing = .06.em, lineHeight = (size + 5).sp,
        fontWeight = FontWeight.Bold,
    )
}

@Composable
internal fun Edition.Rule(bold: Boolean = false) {
    HorizontalDivider(thickness = if (bold) 2.dp else 1.dp, color = if (bold) ink else faint)
}

@Composable
internal fun Edition.Forward(diameter: Int = 44, fill: Color = accent) {
    Box(
        Modifier.size(diameter.dp)
            .background(fill, if (this == Edition.Dispatch) RectangleShape else CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size((diameter * .59f).dp), paper)
    }
}

@Composable
internal fun TypePhoto(id: Int, modifier: Modifier, alignment: Alignment = Alignment.Center) {
    Image(
        painterResource(id), null, modifier, alignment = alignment,
        contentScale = ContentScale.Crop,
    )
}

/** Reserve vertical travel for a changed gate. Clock and tracking labels cross-fade in place. */
@Composable
internal fun <T> Typesetter(
    target: T,
    modifier: Modifier = Modifier,
    gateChange: Boolean = false,
    content: @Composable (T) -> Unit,
) {
    if (LocalCompanion.current) {
        Box(modifier, contentAlignment = Alignment.CenterStart) { content(target) }
        return
    }
    val travel = MotionScheme.standard().fastSpatialSpec<IntOffset>()
    val resize = MotionScheme.standard().fastSpatialSpec<IntSize>()
    val opacity = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedContent(
        targetState = target, modifier = modifier, label = "Replace travel field",
        transitionSpec = {
            if (gateChange) {
                val enter = slideInVertically(travel) { it / 2 } + fadeIn(opacity)
                val exit = slideOutVertically(travel) { -it / 2 } + fadeOut(opacity)
                (enter togetherWith exit).using(SizeTransform { _, _ -> resize })
            } else {
                (fadeIn(opacity) togetherWith fadeOut(opacity)).using(null)
            }
        },
        contentAlignment = Alignment.CenterStart,
    ) { value -> content(value) }
}
