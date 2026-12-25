package app.openstatemap

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.openstatemap.data.FrontLineRepository
import app.openstatemap.data.FrontSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class FrontUiState(
    val loading: Boolean = false,
    val snapshot: FrontSnapshot? = null,
    val fromCache: Boolean = false,
    val error: Boolean = false,
    /** Bumped every time [snapshot] changes so the map knows to redraw. */
    val version: Int = 0,
)

class FrontViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = FrontLineRepository(app)
    private val _state = MutableStateFlow(FrontUiState())
    val state: StateFlow<FrontUiState> = _state.asStateFlow()

    init {
        val cached = repo.cached()
        if (cached != null) _state.value = FrontUiState(snapshot = cached, fromCache = true, version = 1)
        refresh()
    }

    fun refresh() {
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, error = false)
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { repo.fetchLatest() } }
            val cur = _state.value
            _state.value = result.fold(
                onSuccess = { FrontUiState(snapshot = it, fromCache = false, version = cur.version + 1) },
                onFailure = { cur.copy(loading = false, error = true, fromCache = cur.snapshot != null) },
            )
        }
    }
}
