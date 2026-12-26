package app.openstatemap.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.openstatemap.data.Geocoder
import app.openstatemap.data.PlaceHit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data object Empty : SearchState
    data class Error(val reason: String) : SearchState
    data class Results(val hits: List<PlaceHit>) : SearchState
}

class SearchViewModel : ViewModel() {
    private val geocoder = Geocoder()
    private val _state = MutableStateFlow<SearchState>(SearchState.Idle)
    val state: StateFlow<SearchState> = _state.asStateFlow()
    private var job: Job? = null

    fun clear() { job?.cancel(); _state.value = SearchState.Idle }

    fun search(query: String, language: String) {
        if (query.isBlank()) return
        job?.cancel()
        _state.value = SearchState.Loading
        job = viewModelScope.launch {
            _state.value = try {
                val hits = withContext(Dispatchers.IO) { geocoder.search(query, language) }
                if (hits.isEmpty()) SearchState.Empty else SearchState.Results(hits)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                SearchState.Error(e.message ?: e.javaClass.simpleName)
            }
        }
    }
}
