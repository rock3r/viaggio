package dev.viaggio

import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

internal val BoxWithConstraintsScope.compactHeight get() = maxHeight <= 600.dp

enum class Family(val label: String) {
    Organic("Organic"), Type("Type in motion"), Retro("Modern retro")
}

class Study(
    val name: String,
    val family: Family,
    val idea: String,
    val colors: ColorScheme,
    val display: FontFamily,
    val art: Int,
    val trip: @Composable (Journey) -> Unit,
    val flight: @Composable (Journey) -> Unit,
)

class Journey(
    val plans: List<Plan>,
    val tracking: Boolean,
    val openFlight: () -> Unit,
    val openPlan: (Plan) -> Unit,
    val share: () -> Unit,
    val add: () -> Unit,
    val toggleTracking: () -> Unit,
    val back: () -> Unit,
    val paired: Boolean,
)
