package dev.viaggio

import android.view.ViewTreeObserver
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bed
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Reservation view for the Hotel Kumo sample. User-entered stays use the general editor. */
@Composable
fun TypeBooking(i: Int, stop: Stop, onPlan: () -> Unit) = with(Edition.entries[i]) {
    CompositionLocalProvider(LocalContentColor provides ink) {
        BoxWithConstraints(Modifier.fillMaxSize().background(paper)) {
            val compact = maxHeight < 540.dp || maxWidth < 350.dp || LocalDensity.current.fontScale > 1.15f
            val spread = maxWidth >= 640.dp
            val inset = if (compact) 16.dp else margin
            val scroll = rememberScrollState()
            if (spread) {
                Row(
                    Modifier.fillMaxSize().verticalScroll(scroll).padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f)) {
                        StayCover(stop.title, compact)
                        StayTimes(stop, Modifier.padding(horizontal = inset), compact)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = inset)) {
                        StayInfo(stop, onPlan)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                    StayCover(stop.title, compact)
                    Column(Modifier.fillMaxWidth().padding(horizontal = inset)) {
                        StayTimes(stop, Modifier, compact)
                        StayInfo(stop, onPlan)
                    }
                }
            }
        }
    }
}

@Composable
private fun Edition.StayCover(title: String, compact: Boolean) {
    val inset = if (compact) 16.dp else margin
    val heading = Modifier.fillMaxWidth().semantics { heading() }
    val city = "Shinjuku · Tokyo"
    when (this) {
        Edition.Aperture -> Box(Modifier.fillMaxWidth()) {
            TypePhoto(R.drawable.t_street, Modifier.matchParentSize(), BiasAlignment(0f, .43f))
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(0f to Color.Transparent, .32f to paper.copy(alpha = .46f), 1f to paper),
                ),
            )
            Column(Modifier.fillMaxWidth().padding(horizontal = inset)) {
                Spacer(Modifier.height(if (compact) 36.dp else 106.dp))
                Display(title, 82, heading, spacing = -.065f)
                Index("$city  /  7 nights", Modifier.padding(vertical = 10.dp), ink)
            }
        }
        Edition.Dispatch -> Column(Modifier.fillMaxWidth().padding(horizontal = inset)) {
            Rule(bold = true)
            Display(title.uppercase(), 91, heading)
            Triptych(Modifier.fillMaxWidth().height(if (compact) 48.dp else 94.dp))
            Index("$city  /  7 nights", Modifier.padding(vertical = 11.dp), ink)
        }
        Edition.Folio -> Column(Modifier.fillMaxWidth().padding(horizontal = inset)) {
            Rule(bold = true)
            Display(title, 76, heading.padding(vertical = 5.dp), bold = false)
            Box(Modifier.fillMaxWidth().height(if (compact) 56.dp else 102.dp)) {
                TypePhoto(R.drawable.t_fuji, Modifier.matchParentSize(), BiasAlignment(0f, -.44f))
                Canvas(Modifier.matchParentSize()) {
                    drawCircle(accent, size.height * .18f, Offset(size.width * .82f, size.height * .28f))
                }
            }
            Index("$city  /  7 nights", Modifier.padding(vertical = 11.dp), ink)
        }
        Edition.Interval -> Column(Modifier.fillMaxWidth().padding(horizontal = inset)) {
            Display(title, 66, heading)
            Box(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                Column(Modifier.fillMaxWidth(.56f)) {
                    Index(city, color = ink)
                    Display("7 nights", if (compact) 35 else 57, color = accent)
                }
                Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                    TypePhoto(R.drawable.t_street, Modifier.fillMaxWidth(.4f).fillMaxHeight(), BiasAlignment(0f, .49f))
                }
            }
        }
    }
}

@Composable
private fun Edition.StayTimes(stop: Stop, modifier: Modifier, compact: Boolean) {
    val boldRule = this == Edition.Dispatch
    val size = when {
        compact -> 40
        boldRule -> 72
        else -> 54
    }
    Column(modifier.fillMaxWidth()) {
        Rule(bold = boldRule)
        Row(
            Modifier.fillMaxWidth().padding(vertical = if (compact) 9.dp else 15.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Index("Check-in")
                Display(stop.time, size, color = accent)
                Text("Wed ${stop.date} 2027", style = MaterialTheme.typography.bodyMedium)
            }
            Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
                Index("Check-out")
                Display("11:00", size)
                Text("Wed 26 May 2027", style = MaterialTheme.typography.bodyMedium)
            }
        }
        Rule(bold = boldRule)
    }
}

@Composable
private fun Edition.StayInfo(stop: Stop, onPlan: () -> Unit) {
    StayReference(stop)
    Rule()
    StayLine(Icons.Rounded.Bed, "Queen room · 1 guest", "Breakfast included")
    Rule()
    StayLine(Icons.AutoMirrored.Rounded.DirectionsWalk, "Shinjuku Station", "South exit · 6 min walk")
    Spacer(Modifier.height(9.dp))
    Button(
        onClick = onPlan,
        shape = controlShape,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
    ) {
        Text("View itinerary", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(20.dp))
    }
    Spacer(Modifier.height(18.dp))
}

@Composable
private fun Edition.StayLine(icon: ImageVector, title: String, note: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 11.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(25.dp), tint = sub)
        Column(Modifier.padding(start = 16.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(note, style = MaterialTheme.typography.bodyMedium, color = sub)
        }
    }
}

@Composable
private fun Edition.StayReference(stop: Stop) {
    // Deliberately omit the code from layout and semantics when concealed. Never save a reveal.
    var revealed by remember(stop) { mutableStateOf(false) }
    val view = LocalView.current
    DisposableEffect(view, stop) {
        val observer = view.viewTreeObserver
        val listener = ViewTreeObserver.OnWindowFocusChangeListener { focused ->
            if (!focused) revealed = false
        }
        observer.addOnWindowFocusChangeListener(listener)
        onDispose {
            if (observer.isAlive) observer.removeOnWindowFocusChangeListener(listener)
        }
    }
    val action = if (revealed) "Hide" else "Show"
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClickLabel = "$action reservation code") { revealed = !revealed }
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Index("Reservation code")
            Text(
                if (revealed) "KUMO-7206" else "•••• ••••",
                modifier = if (revealed) Modifier else Modifier.clearAndSetSemantics {},
                fontFamily = Faces.mono, fontWeight = FontWeight.Bold, fontSize = 20.sp,
            )
        }
        Icon(
            if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
            null, Modifier.size(21.dp), tint = accent,
        )
        Text(action, Modifier.padding(start = 7.dp), color = accent, fontWeight = FontWeight.Bold)
    }
}
