package dev.viaggio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp

val lineup = listOf(1, 3, 2, 6, 7, 4, 9, 10, 8)
val alternates = listOf(0, 5, 11)

fun nameOf(id: Int) = when (id / 4) {
    0 -> OrganicName(id)
    1 -> TypeName(id - 4)
    else -> RetroName(id - 8)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Picker(model: TripModel, onClose: () -> Unit) {
    var includeAlternates by rememberSaveable { mutableStateOf(model.style in alternates) }
    val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val widgets = remember(context) { AppWidgetManager.getInstance(context) }
    fun close(action: () -> Unit = {}) {
        scope.launch {
            sheet.hide()
            if (!sheet.isVisible) {
                action()
                onClose()
            }
        }
    }
    ModalBottomSheet(onDismissRequest = onClose, sheetState = sheet) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Design studio", style = MaterialTheme.typography.headlineMedium)
                Text(if (model.demo) "Tokyo  /  Demo trip" else model.destination, style = MaterialTheme.typography.bodyMedium)
            }
            IconButton(onClick = { close() }) { Icon(Icons.Rounded.Close, "Close") }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(if (LocalDensity.current.fontScale > 1.12f) 146.dp else 111.dp),
            contentPadding = PaddingValues(20.dp, 12.dp, 20.dp, 28.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val groups = listOf("Organic", "Typography", "Modern retro")
            (if (includeAlternates) groups + "Alternates" else groups).forEachIndexed { index, family ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(family, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.titleMedium)
                }
                items(if (index == 3) alternates else lineup.filter { it / 4 == index }) { id ->
                    val selected = model.style == id
                    Design(id) {
                        val colors = MaterialTheme.colorScheme
                        Surface(
                            onClick = { close { model.choose(id) } },
                            color = colors.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                if (selected) 2.dp else 1.dp, if (selected) colors.primary else colors.outlineVariant
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(
                                Modifier.heightIn(min = 78.dp).padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    val swatches = when (id) {
                                        9, 8 -> retroBands
                                        else -> listOf(colors.primary, colors.tertiaryContainer, colors.onSurface)
                                    }
                                    swatches.forEach { color ->
                                        Box(Modifier.size(17.dp)
                                            .clip(if (index == 0) CircleShape else RoundedCornerShape(3.dp))
                                            .background(color))
                                        Spacer(Modifier.width(2.dp))
                                    }
                                    Spacer(Modifier.weight(1f))
                                    if (selected) Icon(Icons.Rounded.CheckCircle, "Selected", Modifier.size(18.dp))
                                }
                                Text(nameOf(id), style = MaterialTheme.typography.headlineSmall,
                                    fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                TextButton(onClick = { includeAlternates = !includeAlternates }) {
                    Text(if (includeAlternates) "Hide alternates" else "Show 3 alternates")
                }
            }
            if (widgets.isRequestPinAppWidgetSupported) item(span = { GridItemSpan(maxLineSpan) }) {
                OutlinedButton(onClick = {
                    close {
                        widgets.requestPinAppWidget(ComponentName(context, TripWidget::class.java), null, null)
                    }
                }, modifier = Modifier.heightIn(min = 52.dp)) {
                    Text("Add flight widget to Home")
                }
            }
            if (model.changed) item(span = { GridItemSpan(maxLineSpan) }) {
                TextButton(onClick = { close { model.update(changed = false) } }) { Text("Reset gate to B12") }
            }
        }
    }
}
