package app.openstatemap.ui

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.rounded.Close
import app.openstatemap.BaseMap
import app.openstatemap.BuildConfig
import app.openstatemap.HistoryMode
import app.openstatemap.R
import app.openstatemap.Settings
import app.openstatemap.ThemeMode

@Composable
fun SettingsDialog(
    settings: Settings,
    onDismiss: () -> Unit,
    onLanguageChanged: () -> Unit,
    onOpenOffline: () -> Unit,
    tick: (HapticFeedbackType) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(36.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.86f),
        ) {
            Column(Modifier.padding(top = 24.dp, start = 24.dp, end = 24.dp, bottom = 12.dp)) {
                Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMediumEmphasized)
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    Section(stringResource(R.string.setting_language)) {
                        Choice(
                            options = listOf("system" to stringResource(R.string.lang_system), "en" to "English", "uk" to "Українська"),
                            selected = settings.language,
                        ) {
                            tick(HapticFeedbackType.SegmentTick)
                            if (it != settings.language) {
                                settings.updateLanguage(it)
                                onLanguageChanged()
                            }
                        }
                    }
                    Section(stringResource(R.string.setting_theme)) {
                        Choice(
                            options = listOf(
                                ThemeMode.SYSTEM to stringResource(R.string.theme_system),
                                ThemeMode.LIGHT to stringResource(R.string.theme_light),
                                ThemeMode.DARK to stringResource(R.string.theme_dark),
                            ),
                            selected = settings.themeMode,
                        ) { tick(HapticFeedbackType.SegmentTick); settings.updateThemeMode(it) }
                        SwitchRow(stringResource(R.string.setting_amoled), stringResource(R.string.setting_amoled_desc), settings.amoled) {
                            tick(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff); settings.updateAmoled(it)
                        }
                        SwitchRow(stringResource(R.string.setting_monet), stringResource(R.string.setting_monet_desc), settings.dynamicColor) {
                            tick(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff); settings.updateDynamicColor(it)
                        }
                    }
                    Section(stringResource(R.string.setting_map_view)) {
                        Choice(
                            options = listOf(
                                BaseMap.STANDARD to stringResource(R.string.map_standard),
                                BaseMap.DETAILED to stringResource(R.string.map_detailed),
                                BaseMap.SATELLITE to stringResource(R.string.map_satellite),
                            ),
                            selected = settings.baseMap,
                        ) { tick(HapticFeedbackType.SegmentTick); settings.updateBaseMap(it) }
                    }
                    Section(stringResource(R.string.setting_markers), action = {
                        TextButton(onClick = { tick(HapticFeedbackType.ContextClick); settings.setAllMarkers(!settings.allMarkersOn) }) {
                            Text(stringResource(if (settings.allMarkersOn) R.string.hide_all else R.string.show_all))
                        }
                    }) {
                        SwitchRow(stringResource(R.string.setting_nato), stringResource(R.string.setting_nato_desc), settings.nato) { tick(onOff(it)); settings.updateNato(it) }
                        SwitchRow(stringResource(R.string.kind_unit), null, settings.units) { tick(onOff(it)); settings.updateUnits(it) }
                        SwitchRow(stringResource(R.string.kind_hq), null, settings.hq) { tick(onOff(it)); settings.updateHq(it) }
                        SwitchRow(stringResource(R.string.kind_airport), null, settings.airfields) { tick(onOff(it)); settings.updateAirfields(it) }
                        SwitchRow(stringResource(R.string.kind_direction), null, settings.directions) { tick(onOff(it)); settings.updateDirections(it) }
                        SwitchRow(stringResource(R.string.kind_railway), null, settings.railways) { tick(onOff(it)); settings.updateRailways(it) }
                    }
                    Section(stringResource(R.string.setting_fort)) {
                        SwitchRow(stringResource(R.string.setting_fort_show), null, settings.fortifications) { tick(onOff(it)); settings.updateFortifications(it) }
                        SwitchRow(stringResource(R.string.setting_fort_simple), null, settings.fortSimple) { tick(onOff(it)); settings.updateFortSimple(it) }
                    }
                    Section(stringResource(R.string.setting_general)) {
                        SwitchRow(stringResource(R.string.setting_center), stringResource(R.string.setting_center_desc), settings.centerMarker) { tick(onOff(it)); settings.updateCenterMarker(it) }
                        SwitchRow(stringResource(R.string.setting_imperial), stringResource(R.string.setting_imperial_desc), settings.imperial) { tick(onOff(it)); settings.updateImperial(it) }
                        SwitchRow(stringResource(R.string.setting_borders), stringResource(R.string.setting_borders_desc), settings.polygonBorders) { tick(onOff(it)); settings.updatePolygonBorders(it) }
                    }
                    Section(stringResource(R.string.setting_accessibility)) {
                        SwitchRow(stringResource(R.string.setting_animations), stringResource(R.string.setting_animations_desc), settings.animations) { tick(onOff(it)); settings.updateAnimations(it) }
                        Row(
                            Modifier.fillMaxWidth().clickable { tick(HapticFeedbackType.ContextClick); onOpenOffline() }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.offline_maps), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null)
                        }
                    }
                    Section(stringResource(R.string.setting_history)) {
                        Choice(
                            options = listOf(
                                HistoryMode.ARROWS to stringResource(R.string.history_arrows),
                                HistoryMode.CALENDAR to stringResource(R.string.history_calendar),
                                HistoryMode.SLIDER to stringResource(R.string.history_slider),
                            ),
                            selected = settings.historyMode,
                        ) { tick(HapticFeedbackType.SegmentTick); settings.updateHistoryMode(it) }
                    }
                    Section(stringResource(R.string.setting_feedback)) {
                        SwitchRow(stringResource(R.string.settings_haptics), stringResource(R.string.settings_haptics_desc), settings.haptics) {
                            if (it) tick(HapticFeedbackType.ToggleOn)
                            settings.updateHaptics(it)
                        }
                    }
                    Section(stringResource(R.string.about_title)) {
                        Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TextButton(onClick = { tick(HapticFeedbackType.ContextClick); onDismiss() }, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

private fun onOff(on: Boolean) = if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff

@Composable
private fun Section(title: String, action: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmallEmphasized, color = MaterialTheme.colorScheme.primary)
            action?.invoke()
        }
        content()
    }
}

@Composable
private fun <T> Choice(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
        options.forEachIndexed { i, (value, label) ->
            ToggleButton(
                checked = value == selected,
                onCheckedChange = { onSelect(value) },
                modifier = Modifier.weight(1f),
                shapes = when (i) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                },
            ) { Text(label, maxLines = 1) }
        }
    }
}

@Composable
private fun SwitchRow(title: String, desc: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (desc != null) Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            thumbContent = {
                Icon(if (checked) Icons.Rounded.Check else Icons.Rounded.Close, null, Modifier.size(SwitchDefaults.IconSize))
            },
        )
    }
}
