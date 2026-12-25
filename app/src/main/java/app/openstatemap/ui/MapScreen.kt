package app.openstatemap.ui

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.openstatemap.FrontUiState
import app.openstatemap.R
import app.openstatemap.Settings
import app.openstatemap.data.LinkCamera
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private fun prettyTime(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return try {
        OffsetDateTime.parse(raw).atZoneSameInstant(java.time.ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
    } catch (_: Exception) {
        raw
    }
}

@Composable
fun MapScreen(
    state: FrontUiState,
    settings: Settings,
    camera: LinkCamera?,
    cameraToken: Int,
    onRefresh: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    fun tick(type: HapticFeedbackType) { if (settings.haptics) haptic.performHapticFeedback(type) }
    var showSettings by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        FrontMap(
            geoJson = state.snapshot?.geoJson,
            version = state.version,
            ukrainianLabels = settings.ukrainianLabels,
            camera = camera,
            cameraToken = cameraToken,
            modifier = Modifier.fillMaxSize(),
        )

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 2.dp,
        ) {
            Row(
                Modifier.padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val snap = state.snapshot
                val time = prettyTime(snap?.publishedAt)
                val text = when {
                    snap == null && state.loading -> stringResource(R.string.status_loading)
                    snap == null && state.error -> stringResource(R.string.status_error)
                    snap == null -> stringResource(R.string.status_empty)
                    state.fromCache -> stringResource(R.string.status_cached, time)
                    else -> stringResource(R.string.status_updated, time)
                }
                Text(
                    text,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (state.error && snap == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                )
                if (state.loading) {
                    LoadingIndicator(Modifier.size(40.dp))
                } else {
                    FilledTonalIconButton(onClick = {
                        tick(HapticFeedbackType.ContextClick)
                        onRefresh()
                    }) { Icon(Icons.Rounded.Refresh, stringResource(R.string.refresh)) }
                }
                IconButton(onClick = {
                    tick(HapticFeedbackType.ContextClick)
                    showSettings = true
                }) { Icon(Icons.Rounded.Settings, stringResource(R.string.settings)) }
            }
        }
    }

    if (showSettings) {
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineSmall)
                SettingRow(stringResource(R.string.settings_haptics), stringResource(R.string.settings_haptics_desc), settings.haptics) {
                    // Feedback is decided by the NEW value so turning it on is felt and turning it off is silent.
                    if (it) haptic.performHapticFeedback(HapticFeedbackType.ToggleOn)
                    settings.updateHaptics(it)
                }
                SettingRow(stringResource(R.string.settings_dynamic), stringResource(R.string.settings_dynamic_desc), settings.dynamicColor) {
                    tick(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    settings.updateDynamicColor(it)
                }
                SettingRow(stringResource(R.string.settings_labels), stringResource(R.string.settings_labels_desc), settings.ukrainianLabels) {
                    tick(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    settings.updateUkrainianLabels(it)
                }
                Text(stringResource(R.string.about_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = { tick(HapticFeedbackType.ContextClick); showSettings = false }, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(R.string.close))
                }
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
