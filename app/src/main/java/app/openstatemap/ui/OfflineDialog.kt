package app.openstatemap.ui

import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import app.openstatemap.BaseMap
import app.openstatemap.R
import app.openstatemap.offline.OfflineMessage
import app.openstatemap.offline.OfflineViewModel
import app.openstatemap.offline.Preset
import org.maplibre.android.geometry.LatLngBounds

@Composable
fun OfflineDialog(
    baseMap: BaseMap,
    viewport: Pair<LatLngBounds, Double>?,
    onDismiss: () -> Unit,
    tick: (HapticFeedbackType) -> Unit,
) {
    val vm: OfflineViewModel = viewModel()
    val ui by vm.state.collectAsState()
    val ctx = LocalContext.current
    val baseName = stringResource(
        when (baseMap) {
            BaseMap.STANDARD -> R.string.map_standard
            BaseMap.DETAILED -> R.string.map_detailed
            BaseMap.SATELLITE -> R.string.map_satellite
        }
    )
    val overview = stringResource(R.string.offline_ukraine_overview)
    val detailed = stringResource(R.string.offline_ukraine_detailed)
    val visible = stringResource(R.string.offline_visible_area)

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(36.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.86f),
        ) {
            Column(Modifier.padding(top = 24.dp, start = 24.dp, end = 24.dp, bottom = 12.dp)) {
                Text(stringResource(R.string.offline_maps), style = MaterialTheme.typography.headlineMediumEmphasized)
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(stringResource(R.string.offline_intro, baseName), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                    Text(stringResource(R.string.offline_download), style = MaterialTheme.typography.titleSmallEmphasized, color = MaterialTheme.colorScheme.primary)
                    DownloadButton(overview) { tick(HapticFeedbackType.ContextClick); vm.download(Preset.UKRAINE_OVERVIEW, baseMap, viewport, baseName, overview) }
                    DownloadButton(detailed) { tick(HapticFeedbackType.ContextClick); vm.download(Preset.UKRAINE_DETAILED, baseMap, viewport, baseName, detailed) }
                    DownloadButton(visible) { tick(HapticFeedbackType.ContextClick); vm.download(Preset.VISIBLE_AREA, baseMap, viewport, baseName, visible) }

                    when (val m = ui.message) {
                        OfflineMessage.None -> Unit
                        OfflineMessage.NoViewport -> Text(stringResource(R.string.offline_no_viewport), color = MaterialTheme.colorScheme.error)
                        is OfflineMessage.TooLarge -> Text(stringResource(R.string.offline_too_large, m.tiles), color = MaterialTheme.colorScheme.error)
                        is OfflineMessage.Failed -> Text(stringResource(R.string.offline_failed, m.reason), color = MaterialTheme.colorScheme.error)
                    }

                    Text(stringResource(R.string.offline_saved), style = MaterialTheme.typography.titleSmallEmphasized, color = MaterialTheme.colorScheme.primary)
                    if (ui.regions.isEmpty()) {
                        Text(stringResource(R.string.offline_none), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ui.regions.forEach { r ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(r.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        if (r.error != null) stringResource(R.string.offline_failed, r.error)
                                        else if (r.complete) stringResource(R.string.offline_done, Formatter.formatShortFileSize(ctx, r.bytes))
                                        else stringResource(R.string.offline_progress, (r.progress * 100).toInt(), Formatter.formatShortFileSize(ctx, r.bytes)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (r.error != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (!r.complete) {
                                    IconButton(onClick = { tick(HapticFeedbackType.ContextClick); vm.toggle(r.id) }) {
                                        Icon(if (r.active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, stringResource(if (r.active) R.string.offline_pause else R.string.offline_resume))
                                    }
                                }
                                IconButton(onClick = { tick(HapticFeedbackType.Confirm); vm.delete(r.id) }) { Icon(Icons.Rounded.Delete, stringResource(R.string.offline_delete)) }
                            }
                            if (!r.complete) LinearProgressIndicator(progress = { r.progress }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    Text(stringResource(R.string.offline_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { tick(HapticFeedbackType.ContextClick); onDismiss() }, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.close)) }
            }
        }
    }
}

@Composable
private fun DownloadButton(label: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Rounded.Download, null)
        Text(label, Modifier.padding(start = 8.dp))
    }
}
