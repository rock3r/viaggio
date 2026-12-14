package dev.viaggio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val finalists = listOf(Orbit, Cove, Bloom, Folio, Transit, Scale, Relay, Vector, Signal)
val alternates = listOf(Melt, Afterimage, Express)
val studies = finalists + alternates

@Composable
fun Designs(selected: Study, back: () -> Unit, personal: Boolean = false, choose: (Study) -> Unit) {
    Column {
        TopAppBar(
            title = { Text("Viaggio", fontFamily = selected.display, fontSize = 28.sp) },
            navigationIcon = { IconButton(back) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Up") } },
            windowInsets = WindowInsets(0),
        )
        LazyVerticalGrid(
            columns = if (LocalDensity.current.fontScale > 1.2f) GridCells.Adaptive(140.dp) else GridCells.Fixed(3),
            modifier = Modifier.align(Alignment.CenterHorizontally).widthIn(max = 900.dp).testTag("studies"),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column {
                    Text("${selected.name}  /  ${selected.family.label}", style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary)
                    Text(selected.idea, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            (Family.entries + null).forEach { family ->
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(family?.label ?: "Alternates", Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.titleLarge)
                }
                items(if (family == null) alternates else finalists.filter { it.family == family }, key = { it.name }) { study ->
                    val shape = when (study.family) {
                        Family.Organic -> RoundedCornerShape(30.dp, 10.dp, 30.dp, 10.dp)
                        Family.Type -> RoundedCornerShape(2.dp)
                        Family.Retro -> RoundedCornerShape(12.dp)
                    }
                    Surface(
                        onClick = { choose(study) },
                        modifier = Modifier.testTag("choose${study.name}"),
                        shape = shape,
                        color = study.colors.surface,
                        contentColor = study.colors.onSurface,
                        border = if (selected == study) BorderStroke(3.dp, study.colors.primary)
                            else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box {
                                Image(painterResource(study.art), null, Modifier.fillMaxWidth().aspectRatio(1.45f),
                                    contentScale = ContentScale.Crop)
                                if (selected == study) Icon(Icons.Filled.CheckCircle, "Selected", Modifier
                                    .align(Alignment.TopEnd).padding(6.dp).background(study.colors.surface, CircleShape)
                                    .size(24.dp), tint = study.colors.primary)
                            }
                            Text(study.name, Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                style = TextStyle(fontFamily = study.display), maxLines = 1,
                                autoSize = TextAutoSize.StepBased(13.sp, 20.sp))
                        }
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(if (personal) "Try a different typeface and palette. Your trip keeps its own cover and plans."
                    else "Switch designs without losing plans. This is a sample trip with simulated flight updates.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
