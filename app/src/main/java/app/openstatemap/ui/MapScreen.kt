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
import androidx.compose.material.icons.rounded.CenterFocusWeak
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material.icons.rounded.Search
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.openstatemap.FrontUiState
import app.openstatemap.R
import app.openstatemap.Settings
import app.openstatemap.data.FrontParser
import app.openstatemap.data.LinkCamera
import java.text.NumberFormat
import java.time.LocalDate

fun parseColor(hex: String, fallback: Color = Color(0xFFE5484D)): Color =
    try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { fallback }

@Composable
fun areaText(km2: Double, imperial: Boolean, numbers: NumberFormat): String =
    if (imperial) stringResource(R.string.area_mi2, numbers.format(km2 * 0.386102))
    else stringResource(R.string.area_km2, numbers.format(km2))

@Composable
fun kindName(kind: String): String = when (kind) {
    FrontParser.OCCUPIED -> stringResource(R.string.kind_occupied)
    FrontParser.LIBERATED -> stringResource(R.string.kind_liberated)
    FrontParser.GRAY -> stringResource(R.string.kind_gray)
    FrontParser.FORT -> stringResource(R.string.kind_fort)
    FrontParser.UNIT -> stringResource(R.string.kind_unit)
    FrontParser.PLACE -> stringResource(R.string.kind_place)
    FrontParser.AIRPORT -> stringResource(R.string.kind_airport)
    FrontParser.HQ -> stringResource(R.string.kind_hq)
    FrontParser.RAILWAY -> stringResource(R.string.kind_railway)
    FrontParser.DIRECTION -> stringResource(R.string.kind_direction)
    else -> stringResource(R.string.kind_gray)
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
    var menuOpen by remember { mutableStateOf(false) }
    var feature by remember { mutableStateOf<FeatureInfo?>(null) }
    val density = LocalDensity.current
    val insets = WindowInsets.safeDrawing
    val toolbarSpace = 96.dp
    val numbers = NumberFormat.getIntegerInstance(locale)
    var viewport by remember { mutableStateOf<Pair<org.maplibre.android.geometry.LatLngBounds, Double>?>(null) }
    var showOffline by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var jump by remember { mutableStateOf<LinkCamera?>(null) }
    var jumpToken by remember { mutableStateOf(0) }
    var center by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    val imperial = settings.imperial

    Box(Modifier.fillMaxSize()) {
        FrontMap(
            geoJson = state.front?.geoJson,
            version = state.version,
            ukrainianLabels = ukrainian,
            darkMap = darkMap,
            options = settings.mapOptions,
            camera = camera,
            cameraToken = cameraToken,
            jump = jump,
            jumpToken = jumpToken,
            onFeature = { feature = it; if (it != null) tick(HapticFeedbackType.ContextClick) },
            onCenter = { la, lo -> center = la to lo },
            onViewport = { b, z -> viewport = b to z },
            insetTopPx = insets.getTop(density),
            bottomBarPx = insets.getBottom(density) + with(density) { toolbarSpace.toPx() }.toInt(),
            modifier = Modifier.fillMaxSize(),
        )

        // Info cards at the top so they never cover the history toolbar.
        Column(
            Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 64.dp, end = 12.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val info = feature
            if (info != null) {
                Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(start = 20.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(parseColor(info.color)))
                                Text(kindName(info.kind), style = MaterialTheme.typography.labelLargeEmphasized, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (info.title.isNotBlank()) Text(info.title, style = MaterialTheme.typography.titleMediumEmphasized)
                            if (info.areaKm2 > 0) Text(areaText(info.areaKm2, imperial, numbers), style = MaterialTheme.typography.bodyMedium)
                            if (info.description.isNotBlank()) Text(info.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { feature = null }) { Icon(Icons.Rounded.Close, stringResource(R.string.close)) }
                    }
                }
            }
            if (showLegend) LegendCard(state.front?.legend.orEmpty(), numbers, imperial)
        }

        Box(Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp)) {
            HistoryBar(state, settings.historyMode, locale, ::tick, onRefresh, onSelect, onSelectLatest, onSelectDate)
        }

        if (settings.centerMarker) {
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Rounded.CenterFocusWeak, null, Modifier.size(36.dp), tint = MaterialTheme.colorScheme.primary)
                center?.let { (la, lo) ->
                    Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f)) {
                        Text(String.format(java.util.Locale.US, "%.5f, %.5f", la, lo), Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        FloatingActionButtonMenu(
            expanded = menuOpen,
            modifier = Modifier.align(Alignment.BottomEnd).windowInsetsPadding(WindowInsets.safeDrawing).padding(end = 12.dp, bottom = toolbarSpace),
            button = {
                ToggleFloatingActionButton(checked = menuOpen, onCheckedChange = { tick(HapticFeedbackType.ContextClick); menuOpen = it }) {
                    Icon(if (menuOpen) Icons.Rounded.Close else Icons.Rounded.Menu, stringResource(R.string.menu))
                }
            },
        ) {
            FloatingActionButtonMenuItem(
                onClick = { tick(HapticFeedbackType.ContextClick); showSearch = true; menuOpen = false },
                icon = { Icon(Icons.Rounded.Search, null) },
                text = { Text(stringResource(R.string.search)) },
            )
            FloatingActionButtonMenuItem(
                onClick = { tick(HapticFeedbackType.ContextClick); showLegend = !showLegend; menuOpen = false },
                icon = { Icon(Icons.Rounded.Layers, null) },
                text = { Text(stringResource(R.string.legend)) },
            )
            FloatingActionButtonMenuItem(
                onClick = { tick(HapticFeedbackType.ContextClick); showSettings = true; menuOpen = false },
                icon = { Icon(Icons.Rounded.Settings, null) },
                text = { Text(stringResource(R.string.settings)) },
            )
        }
    }

    if (showSettings) {
        SettingsDialog(settings, onDismiss = { showSettings = false }, onLanguageChanged = onLanguageChanged, onOpenOffline = { showOffline = true }, tick = ::tick)
    }
    if (showSearch) {
        SearchDialog(
            language = if (ukrainian) "uk" else "en",
            onPick = { jump = LinkCamera(it.zoom, it.lat, it.lon); jumpToken++; showSearch = false },
            onDismiss = { showSearch = false },
            tick = ::tick,
        )
    }
    if (showOffline) {
        OfflineDialog(settings.baseMap, viewport, onDismiss = { showOffline = false }, tick = ::tick)
    }
}

@Composable
private fun LegendCard(legend: List<FrontParser.LegendEntry>, numbers: NumberFormat, imperial: Boolean) {
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(R.string.legend), style = MaterialTheme.typography.titleSmallEmphasized)
            if (legend.isEmpty()) {
                Text(stringResource(R.string.status_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            legend.forEach { e ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(parseColor(e.color)))
                    Text(kindName(e.kind), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    if (e.areaKm2 >= 1.0) {
                        Text(areaText(e.areaKm2, imperial, numbers), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
