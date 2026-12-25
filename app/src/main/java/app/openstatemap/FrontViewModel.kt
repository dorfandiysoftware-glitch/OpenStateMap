package app.openstatemap

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.openstatemap.data.FrontLineRepository
import app.openstatemap.data.FrontParser
import app.openstatemap.data.RawSnapshot
import app.openstatemap.data.SnapshotRef
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class FrontUiState(
    val loading: Boolean = false,
    val front: FrontParser.Result? = null,
    val shownTime: Instant? = null,
    /** All published snapshots, oldest first; empty until the list has been downloaded. */
    val snapshots: List<SnapshotRef> = emptyList(),
    /** Index into [snapshots] of the snapshot on screen, or -1 when unknown. */
    val index: Int = -1,
    val fromCache: Boolean = false,
    val error: Boolean = false,
    /** Bumped every time [front] changes so the map knows to redraw. */
    val version: Int = 0,
) {
    val isLatest: Boolean get() = snapshots.isEmpty() || index == snapshots.lastIndex || index == -1
}

private class Processed(val front: FrontParser.Result, val time: Instant?)

class FrontViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = FrontLineRepository(app)
    private val _state = MutableStateFlow(FrontUiState())
    val state: StateFlow<FrontUiState> = _state.asStateFlow()

    private val memory = object : LinkedHashMap<Long, Processed>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, Processed>?) = size > 8
    }
    private var job: Job? = null

    init {
        val cached = repo.cachedLatest()
        if (cached != null) {
            runCatching { process(cached) }.getOrNull()?.let {
                _state.value = FrontUiState(front = it.front, shownTime = it.time, fromCache = true, version = 1)
            }
        }
        refresh()
    }

    private fun process(raw: RawSnapshot) = Processed(FrontParser.process(raw.geoJson), raw.time)

    /** Re-downloads the latest snapshot and the snapshot list, and jumps to the latest. */
    fun refresh() {
        if (_state.value.loading) return
        job?.cancel()
        _state.value = _state.value.copy(loading = true, error = false)
        job = viewModelScope.launch {
            val latest = withContext(Dispatchers.IO) { runCatching { repo.fetchLatest().let { it to process(it) } } }
            val list = withContext(Dispatchers.IO) { runCatching { repo.fetchList() } }
            val cur = _state.value
            val l = latest.getOrNull()
            if (l == null) {
                _state.value = cur.copy(loading = false, error = true, fromCache = cur.front != null)
                return@launch
            }
            val (raw, p) = l
            raw.id?.let { memory[it] = p }
            var snaps = list.getOrNull().orEmpty()
            if (raw.id != null && snaps.none { it.id == raw.id }) snaps = (snaps + SnapshotRef(raw.id, raw.time)).sortedBy { it.id }
            val idx = if (raw.id != null) snaps.indexOfFirst { it.id == raw.id } else -1
            _state.value = FrontUiState(
                front = p.front, shownTime = p.time ?: snaps.getOrNull(idx)?.time, snapshots = snaps,
                index = if (snaps.isNotEmpty() && idx == -1) snaps.lastIndex else idx, fromCache = false, version = cur.version + 1,
            )
        }
    }

    fun select(i: Int) {
        val s = _state.value
        if (s.snapshots.isEmpty()) return
        val idx = i.coerceIn(0, s.snapshots.lastIndex)
        if (idx == s.index && !s.error) return
        val ref = s.snapshots[idx]
        val previous = s.index
        job?.cancel()
        _state.value = s.copy(index = idx, loading = true, error = false)
        job = viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                runCatching { memory[ref.id] ?: process(repo.fetchById(ref.id)).also { memory[ref.id] = it } }
            }
            val cur = _state.value
            _state.value = res.fold(
                onSuccess = { cur.copy(loading = false, front = it.front, shownTime = ref.time ?: it.time, fromCache = false, version = cur.version + 1) },
                onFailure = { cur.copy(loading = false, error = true, index = previous) },
            )
        }
    }

    fun selectLatest() = select(_state.value.snapshots.lastIndex)

    /** Jumps to the newest snapshot published on or before [date]; the oldest one if the date is before the archive. */
    fun selectDate(date: LocalDate, zone: ZoneId = ZoneId.systemDefault()) {
        val snaps = _state.value.snapshots
        if (snaps.isEmpty()) return
        val idx = snaps.indexOfLast { it.time != null && !it.time.atZone(zone).toLocalDate().isAfter(date) }
        select(if (idx == -1) 0 else idx)
    }
}
