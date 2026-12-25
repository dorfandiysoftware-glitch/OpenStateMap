package app.openstatemap.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.openstatemap.FrontUiState
import app.openstatemap.R
import app.openstatemap.Settings
import app.openstatemap.data.FrontParser
import app.openstatemap.data.LinkCamera
import java.time.LocalDate

fun parseColor(hex: String, fallback: Color = Color(0xFFE5484D)): Color =
    try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { fallback }

@Composable
fun kindName(kind: String): String = when (kind) {
    FrontParser.OCCUPIED -> stringResource(R.string.kind_occupied)
    FrontParser.LIBERATED -> stringResource(R.string.kind_liberated)
    FrontParser.GRAY -> stringResource(R.string.kind_gray)
    FrontParser.FORT -> stringResource(R.string.kind_fort)
    FrontParser.UNIT -> stringResource(R.string.kind_unit)
    FrontParser.PLACE -> stringResource(R.string.kind_place)
    else -> stringResource(R.string.kind_area)
}

@Composable
fun MapScreen(
    state: FrontUiState,
    settings: Settings,
    darkMap: Boolean,
    camera: LinkCamera?,
    cameraToken: Int,
    onRefresh: () -> Unit,
    onSelect: (Int) -> Unit,
    onSelectLatest: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onLanguageChanged: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    fun tick(type: HapticFeedbackType) { if (settings.haptics) haptic.performHapticFeedback(type) }
    val locale = LocalConfiguration.current.locales[0]
    val ukrainian = locale.language == "uk"
    var showSettings by remember { mutableStateOf(false) }
    var showLegend by remember { mutableStateOf(false) }
    var feature by remember { mutableStateOf<FeatureInfo?>(null) }

    Box(Modifier.fillMaxSize()) {
        FrontMap(
            geoJson = state.front?.geoJson,
            version = state.version,
            ukrainianLabels = ukrainian,
            darkMap = darkMap,
            camera = camera,
            cameraToken = cameraToken,
            onFeature = { feature = it; if (it != null) tick(HapticFeedbackType.ContextClick) },
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            Modifier.align(Alignment.TopEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SmallFloatingActionButton(
                onClick = { tick(HapticFeedbackType.ContextClick); showLegend = !showLegend },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) { Icon(Icons.Rounded.Layers, stringResource(R.string.legend)) }
            SmallFloatingActionButton(
                onClick = { tick(HapticFeedbackType.ContextClick); showSettings = true },
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) { Icon(Icons.Rounded.Settings, stringResource(R.string.settings)) }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val info = feature
            if (info != null) {
                Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 20.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(parseColor(info.color)))
                                Text(kindName(info.kind), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (info.title.isNotBlank()) Text(info.title, style = MaterialTheme.typography.titleMedium)
                            if (info.description.isNotBlank()) Text(info.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { feature = null }) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
                    }
                }
            }
            if (showLegend) LegendCard(state.front?.legend.orEmpty())
            HistoryBar(state, settings.historyMode, locale, ::tick, onRefresh, onSelect, onSelectLatest, onSelectDate)
        }
    }

    if (showSettings) {
        SettingsDialog(settings, onDismiss = { showSettings = false }, onLanguageChanged = onLanguageChanged, tick = ::tick)
    }
}

@Composable
private fun LegendCard(legend: List<FrontParser.LegendEntry>) {
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.legend), style = MaterialTheme.typography.titleSmall)
            if (legend.isEmpty()) {
                Text(stringResource(R.string.status_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            legend.forEach { e ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(parseColor(e.color)))
                    Text(kindName(e.kind), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
