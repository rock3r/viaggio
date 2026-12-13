@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.core.content.edit

private val essentials = listOf("Passport", "Boarding pass", "Phone & charger", "Wallet")
private const val packedKey = "airpost.nh208.20270518.packed"

@Composable
internal fun AirpostChecklist(modifier: Modifier) {
    val prefs = LocalContext.current.tripPrefs
    var packed by remember(prefs) { mutableIntStateOf(prefs.getInt(packedKey, 0)) }
    var opened by rememberSaveable { mutableStateOf(false) }
    val count = packed.countOneBits()
    val done = count == essentials.size
    val summary = if (done) "All packed" else "$count of ${essentials.size} packed"
    val ink = if (done) lagoon else chalk
    Row(
        modifier.clip(RoundedCornerShape(6.dp)).retroPress({ opened = true }, "Open packing checklist")
            .semantics { stateDescription = summary }
            .heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(if (done) Icons.Rounded.Check else Icons.Rounded.Checklist, null, tint = ink)
        Spacer(Modifier.width(6.dp))
        Column {
            Text(if (done) "All packed" else "Checklist", color = ink, style = MaterialTheme.typography.titleMedium)
            Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                essentials.indices.forEach { index ->
                    Box(Modifier.size(16.dp, 3.dp).background(
                        if (index < count) retroBands[index] else chalk.copy(alpha = .4f)
                    ))
                }
            }
        }
    }
    if (!opened) return
    RetroSheet("Cabin checklist", { opened = false }) { dismiss ->
        Column(Modifier.padding(horizontal = 16.dp)) {
            PaperTicket {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
                        Stamp("NH 208  /  18 MAY")
                        Text(summary, style = MaterialTheme.typography.titleLarge)
                    }
                    val progress by animateFloatAsState(
                        if (done) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "Stamp pressure"
                    )
                    val seal = Color(0xff12614c)
                    Box(
                        Modifier.size(58.dp).graphicsLayer {
                            val value = progress.coerceIn(0f, 1f)
                            alpha = value
                            rotationZ = -12f * value
                            scaleX = 1.35f - .35f * progress
                            scaleY = scaleX
                        }.border(2.dp, seal, CircleShape).padding(4.dp).border(1.dp, seal, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Check, null, Modifier.size(36.dp), tint = seal)
                    }
                }
                TearLine()
                essentials.forEachIndexed { index, item ->
                    val bit = 1 shl index
                    val checked = (packed and bit) != 0
                    Row(
                        Modifier.fillMaxWidth().toggleable(
                            value = checked, role = Role.Checkbox,
                            onValueChange = { value ->
                                packed = if (value) packed or bit else packed and bit.inv()
                                prefs.edit { putInt(packedKey, packed) }
                            }
                        ).heightIn(min = 56.dp).padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked, onCheckedChange = null, colors = CheckboxDefaults.colors(
                            checkedColor = blueInk, uncheckedColor = blueInk, checkmarkColor = paper
                        ))
                        Spacer(Modifier.width(14.dp))
                        Text(item, style = MaterialTheme.typography.titleMedium)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(12.dp))
            ActionBar("Back to ticket", persimmon, night, dismiss, icon = Icons.Rounded.Check)
        }
    }
}
