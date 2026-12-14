@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package dev.viaggio

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider

class StudyProvider : PreviewParameterProvider<Study> {
    override val values = studies.asSequence()
    override fun getDisplayName(index: Int) = studies[index].name
}

private val sample = Journey(
    plans = connections, tracking = false, paired = false,
    openFlight = {}, openPlan = {}, share = {}, add = {}, toggleTracking = {}, back = {},
)

@Preview(group = "Trip", widthDp = 411, heightDp = 772)
@Preview(group = "Trip, large text", widthDp = 360, heightDp = 510, fontScale = 1.3f)
@Composable
private fun TripPreview(@PreviewParameter(StudyProvider::class) study: Study) {
    MaterialExpressiveTheme(colorScheme = study.colors) { study.trip(sample) }
}

@Preview(group = "Flight", widthDp = 411, heightDp = 772)
@Composable
private fun FlightPreview(@PreviewParameter(StudyProvider::class) study: Study) {
    MaterialExpressiveTheme(colorScheme = study.colors) { study.flight(sample) }
}
