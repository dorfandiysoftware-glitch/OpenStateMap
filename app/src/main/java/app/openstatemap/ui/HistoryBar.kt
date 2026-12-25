package app.openstatemap.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.openstatemap.FrontUiState
import app.openstatemap.HistoryMode
import app.openstatemap.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private fun fmtDate(t: Instant?, locale: Locale): String =
    t?.atZone(ZoneId.systemDefault())?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)).orEmpty()

@Composable
fun HistoryBar(
    state: FrontUiState,
    mode: HistoryMode,
    locale: Locale,
    tick: (HapticFeedbackType) -> Unit,
    onRefresh: () -> Unit,
    onSelect: (Int) -> Unit,
    onSelectLatest: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
) {
    val snaps = state.snapshots
    val hasHistory = snaps.size > 1 && state.index >= 0
    val dateText = fmtDate(state.shownTime, locale)
    val status = when {
        state.front == null && state.loading -> stringResource(R.string.status_loading)
        state.front == null && state.error -> stringResource(R.string.status_error)
        state.front == null -> stringResource(R.string.status_empty)
        state.error -> stringResource(R.string.status_error)
        state.fromCache -> stringResource(R.string.status_cached, dateText)
        else -> dateText.ifBlank { stringResource(R.string.status_updated, "") }
    }
    var picking by remember { mutableStateOf(false) }
    var sliderValue by remember { mutableStateOf<Float?>(null) }

    Surface(shape = RoundedCornerShape(32.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh, tonalElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (hasHistory && mode == HistoryMode.ARROWS) {
                    IconButton(onClick = {
                        if (state.index > 0) { tick(HapticFeedbackType.SegmentTick); onSelect(state.index - 1) } else tick(HapticFeedbackType.Reject)
                    }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, stringResource(R.string.previous_day)) }
                }
                Text(
                    status,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (state.error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                )
                if (hasHistory && mode == HistoryMode.ARROWS) {
                    IconButton(onClick = {
                        if (state.index < snaps.lastIndex) { tick(HapticFeedbackType.SegmentTick); onSelect(state.index + 1) } else tick(HapticFeedbackType.Reject)
                    }) { Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, stringResource(R.string.next_day)) }
                }
                if (hasHistory && mode == HistoryMode.CALENDAR) {
                    FilledTonalButton(onClick = { tick(HapticFeedbackType.ContextClick); picking = true }) {
                        Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(18.dp))
                        Text(stringResource(R.string.pick_date), Modifier.padding(start = 8.dp))
                    }
                }
                if (hasHistory && !state.isLatest) {
                    IconButton(onClick = { tick(HapticFeedbackType.Confirm); onSelectLatest() }) { Icon(Icons.Rounded.Today, stringResource(R.string.latest)) }
                }
                if (state.loading) {
                    LoadingIndicator(Modifier.size(44.dp))
                } else {
                    FilledTonalIconButton(onClick = { tick(HapticFeedbackType.ContextClick); onRefresh() }) {
                        Icon(Icons.Rounded.Refresh, stringResource(R.string.refresh))
                    }
                }
            }
            if (hasHistory && mode == HistoryMode.SLIDER) {
                val max = snaps.lastIndex.toFloat()
                val shown = sliderValue ?: state.index.toFloat()
                Slider(
                    value = shown,
                    onValueChange = {
                        val old = Math.round(shown)
                        if (Math.round(it) != old) tick(HapticFeedbackType.SegmentFrequentTick)
                        sliderValue = it
                    },
                    onValueChangeFinished = {
                        sliderValue?.let { v -> onSelect(Math.round(v)) }
                        sliderValue = null
                    },
                    valueRange = 0f..max,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                sliderValue?.let { v ->
                    Text(
                        fmtDate(snaps.getOrNull(Math.round(v))?.time, locale),
                        modifier = Modifier.padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }

    if (picking) {
        val first = snaps.firstOrNull { it.time != null }?.time
        val last = snaps.lastOrNull { it.time != null }?.time
        val zone = ZoneId.systemDefault()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (state.shownTime ?: last)?.atZone(zone)?.toLocalDate()?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val d = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    val lo = first?.atZone(zone)?.toLocalDate()
                    val hi = last?.atZone(zone)?.toLocalDate()
                    return (lo == null || !d.isBefore(lo)) && (hi == null || !d.isAfter(hi))
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { picking = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { ms ->
                        tick(HapticFeedbackType.Confirm)
                        onSelectDate(Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                    picking = false
                }) { Text(stringResource(R.string.ok)) }
            },
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
        ) { DatePicker(state = pickerState) }
    }
}
