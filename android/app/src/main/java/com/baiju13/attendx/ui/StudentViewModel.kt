package com.baiju13.attendx.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baiju13.attendx.data.AttendanceRecordResponse
import com.baiju13.attendx.data.AttendanceSummaryResponse
import com.baiju13.attendx.data.ClassResponse
import com.baiju13.attendx.data.StudentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.async

data class StudentUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val classes: List<Pair<ClassResponse, AttendanceSummaryResponse?>> = emptyList(),
    val history: List<AttendanceRecordResponse> = emptyList(),
    val marking: Boolean = false,
    val markMessage: String? = null,
    val deviceError: String? = null,
    val historyPage: Int = 0,
    val historyTotalPages: Int = 1,
    val loadingMoreHistory: Boolean = false
)

class StudentViewModel(private val repository: StudentRepository) : ViewModel() {

    private val _state = MutableStateFlow(StudentUiState())
    val state: StateFlow<StudentUiState> = _state

    fun load() {
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            val cachedClasses = repository.cachedClasses()
            val cachedHistory = repository.cachedHistory()
            if (cachedClasses.isNotEmpty() || cachedHistory.isNotEmpty()) {
                _state.value = _state.value.copy(
                    classes = cachedClasses,
                    history = cachedHistory
                )
            }
            val classesDeferred = async { repository.classesWithSummary() }
            val historyDeferred = async { repository.history() }
            val classesResult = classesDeferred.await()
            val historyResult = historyDeferred.await()
            _state.value = _state.value.copy(
                loading = false,
                error = classesResult.exceptionOrNull()?.message
                    ?: historyResult.exceptionOrNull()?.message,
                classes = classesResult.getOrDefault(cachedClasses),
                history = historyResult.getOrNull()?.content ?: cachedHistory,
                historyPage = historyResult.getOrNull()?.page ?: 0,
                historyTotalPages = historyResult.getOrNull()?.totalPages ?: 1
            )
        }
    }

    fun loadMoreHistory() {
        val s = _state.value
        if (s.loadingMoreHistory || s.historyPage + 1 >= s.historyTotalPages) return
        _state.value = s.copy(loadingMoreHistory = true)
        viewModelScope.launch {
            repository.history(s.historyPage + 1)
                .onSuccess { page ->
                    _state.value = _state.value.copy(
                        loadingMoreHistory = false,
                        history = _state.value.history + page.content,
                        historyPage = page.page,
                        historyTotalPages = page.totalPages
                    )
                }
                .onFailure { e ->
                    _state.value = _state.value.copy(loadingMoreHistory = false, error = e.message)
                }
        }
    }

    fun ensureDevice(deviceId: String) {
        _state.value = _state.value.copy(deviceError = null)
        viewModelScope.launch {
            repository.registerDevice(deviceId)
                .onSuccess { _state.value = _state.value.copy(deviceError = null) }
                .onFailure { e -> _state.value = _state.value.copy(deviceError = e.message) }
        }
    }

    fun mark(token: String, latitude: Double, longitude: Double, deviceId: String) {
        if (_state.value.marking) return
        _state.value = _state.value.copy(marking = true, markMessage = null)
        viewModelScope.launch {
            repository.mark(token, latitude, longitude, deviceId)
                .onSuccess { record ->
                    _state.value = _state.value.copy(
                        marking = false,
                        markMessage = "Marked ${record.status} for ${record.subjectCode}"
                    )
                    load()
                }
                .onFailure { e ->
                    _state.value = _state.value.copy(marking = false, markMessage = e.message)
                }
        }
    }

    fun clearMarkMessage() {
        _state.value = _state.value.copy(markMessage = null)
    }
}


