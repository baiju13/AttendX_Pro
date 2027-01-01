package com.baiju13.attendx.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baiju13.attendx.data.AttendanceRecordResponse
import com.baiju13.attendx.data.ClassResponse
import com.baiju13.attendx.data.RosterEntryResponse
import com.baiju13.attendx.data.SessionResponse
import com.baiju13.attendx.data.TeacherRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll

data class TeacherUiState(
    val historyClass: ClassResponse? = null,
    val historySessions: List<SessionResponse> = emptyList(),
    val historyLoading: Boolean = false,
    val historyPage: Int = 0,
    val historyTotalPages: Int = 1,
    val historyLoadingMore: Boolean = false,
    val editSession: SessionResponse? = null,
    val editRecords: List<AttendanceRecordResponse> = emptyList(),
    val editRoster: List<RosterEntryResponse> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val classes: List<ClassResponse> = emptyList(),
    val startingClassId: String? = null,
    val session: SessionResponse? = null,
    val qrToken: String? = null,
    val qrSecondsLeft: Int = 0,
    val records: List<AttendanceRecordResponse> = emptyList(),
    val sessionRoster: List<RosterEntryResponse> = emptyList(),
    val roster: List<RosterEntryResponse> = emptyList(),
    val rosterClass: ClassResponse? = null,
    val rosterLoading: Boolean = false,
    val message: String? = null,
    val pendingSyncCount: Int = 0,)

class TeacherViewModel(private val repository: TeacherRepository) : ViewModel() {

    private val _state = MutableStateFlow(TeacherUiState())
    val state: StateFlow<TeacherUiState> = _state
    private var qrJob: Job? = null
    private var recordsJob: Job? = null
    init {
        viewModelScope.launch {
            repository.pendingSyncCount.collect { count ->
                _state.value = _state.value.copy(pendingSyncCount = count)
            }
        }
    }
    fun load() {
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            repository.classes()
                .onSuccess { (classes, offline) ->
                    _state.value = _state.value.copy(
                        loading = false,
                        classes = classes,
                        message = if (offline) "Offline: showing saved classes" else null
                    )
                    if (_state.value.session == null && !offline) {
                        val active = classes.map { cls ->
                            async { repository.sessions(cls.id).getOrNull()?.content?.firstOrNull { it.active } }
                        }.awaitAll().firstOrNull { it != null }
                        if (active != null) {
                            _state.value = _state.value.copy(session = active, message = "Resumed active session")
                            loadSessionRoster(active.classId)
                            startPolling(active.id)
                        }
                    }
                }
                .onFailure { _state.value = _state.value.copy(loading = false, error = it.message) }
        }
    }

    fun startSession(cls: ClassResponse, latitude: Double, longitude: Double, radiusM: Int) {
        if (_state.value.startingClassId != null) return
        _state.value = _state.value.copy(startingClassId = cls.id, error = null)
        viewModelScope.launch {
            repository.startSession(cls.id, latitude, longitude, radiusM)
                .onSuccess { session ->
                    _state.value = _state.value.copy(
                        startingClassId = null, session = session,
                        qrToken = null, records = emptyList(), message = null
                    )
                    loadSessionRoster(session.classId)
                    startPolling(session.id)
                }
                .onFailure {
                    _state.value = _state.value.copy(startingClassId = null, error = it.message)
                }
        }
    }

    fun endSession() {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            repository.endSession(session.id)
                .onSuccess {
                    stopPolling()
                    _state.value = _state.value.copy(
                        session = null, qrToken = null, qrSecondsLeft = 0,
                        records = emptyList(), sessionRoster = emptyList(), message = "Session ended. ${session.subjectCode}"
                    )
                }
                .onFailure { _state.value = _state.value.copy(error = it.message) }
        }
    }

    fun loadRoster(cls: ClassResponse) {
        _state.value = _state.value.copy(rosterClass = cls, rosterLoading = true, roster = emptyList())
        viewModelScope.launch {
            repository.roster(cls.id)
                .onSuccess { _state.value = _state.value.copy(rosterLoading = false, roster = it) }
                .onFailure { _state.value = _state.value.copy(rosterLoading = false, error = it.message) }
        }
    }

    fun closeRoster() {
        _state.value = _state.value.copy(rosterClass = null, roster = emptyList())
    }

    fun loadHistory(cls: ClassResponse) {
        _state.value = _state.value.copy(historyClass = cls, historyLoading = true, historySessions = emptyList())
        viewModelScope.launch {
            repository.sessions(cls.id)
                .onSuccess { _state.value = _state.value.copy(historyLoading = false, historySessions = it.content, historyPage = it.page, historyTotalPages = it.totalPages) }
                .onFailure { _state.value = _state.value.copy(historyLoading = false, error = it.message) }
        }
    }

    fun loadMoreHistory() {
        val s = _state.value
        val cls = s.historyClass ?: return
        if (s.historyLoadingMore || s.historyPage + 1 >= s.historyTotalPages) return
        _state.value = s.copy(historyLoadingMore = true)
        viewModelScope.launch {
            repository.sessions(cls.id, s.historyPage + 1)
                .onSuccess { page ->
                    _state.value = _state.value.copy(
                        historyLoadingMore = false,
                        historySessions = _state.value.historySessions + page.content,
                        historyPage = page.page, historyTotalPages = page.totalPages
                    )
                }
                .onFailure { _state.value = _state.value.copy(historyLoadingMore = false, error = it.message) }
        }
    }

    fun closeHistory() {
        _state.value = _state.value.copy(historyClass = null, historySessions = emptyList(), editSession = null)
    }

    fun openSessionEdit(session: SessionResponse) {
        _state.value = _state.value.copy(editSession = session, editRecords = emptyList(), editRoster = emptyList())
        viewModelScope.launch {
            val recordsDeferred = async { repository.records(session.id) }
            val rosterDeferred = async { repository.roster(session.classId) }
            recordsDeferred.await()
                .onSuccess { _state.value = _state.value.copy(editRecords = it) }
                .onFailure { _state.value = _state.value.copy(error = it.message) }
            rosterDeferred.await()
                .onSuccess { _state.value = _state.value.copy(editRoster = it) }
        }
    }

    fun closeSessionEdit() {
        _state.value = _state.value.copy(editSession = null, editRecords = emptyList(), editRoster = emptyList())
    }

    fun manualMarkPast(studentId: String, status: String) {
        val session = _state.value.editSession ?: return
        viewModelScope.launch {
            repository.manualMark(session.id, studentId, status)
                .onSuccess { queued ->
                    if (queued) {
                        _state.value = _state.value.copy(message = "Saved offline. Will sync when network returns.")
                    } else {
                        repository.records(session.id)
                            .onSuccess { recs -> _state.value = _state.value.copy(editRecords = recs) }
                    }
                }
                .onFailure { _state.value = _state.value.copy(error = it.message) }
        }
    }

    private fun loadSessionRoster(classId: String) {
        viewModelScope.launch {
            repository.roster(classId)
                .onSuccess { _state.value = _state.value.copy(sessionRoster = it) }
        }
    }

    fun manualMark(studentId: String, status: String) {
        val session = _state.value.session ?: return
        viewModelScope.launch {
            repository.manualMark(session.id, studentId, status)
                .onSuccess { queued ->
                    if (queued) {
                        _state.value = _state.value.copy(message = "Saved offline. Will sync when network returns.")
                    } else {
                        refreshRecords(session.id)
                    }
                }
                .onFailure { _state.value = _state.value.copy(error = it.message) }
        }
    }

    fun clearMessage() { _state.value = _state.value.copy(message = null, error = null) }

    private fun startPolling(sessionId: String) {
        stopPolling()
        qrJob = viewModelScope.launch {
            while (isActive) {
                val result = repository.qrToken(sessionId)
                val waitMs = result.fold(
                    onSuccess = { qr ->
                        _state.value = _state.value.copy(qrToken = qr.qrToken)
                        val expiry = try { Instant.parse(qr.expiresAt).toEpochMilli() } catch (e: Exception) { 0L }
                        val left = expiry - System.currentTimeMillis()
                        if (left in 1000..120000) left else 20000L
                    },
                    onFailure = { 5000L }
                )
                var remaining = waitMs
                while (remaining > 0 && isActive) {
                    _state.value = _state.value.copy(qrSecondsLeft = (remaining / 1000).toInt() + 1)
                    delay(500)
                    remaining -= 500
                }
            }
        }
        recordsJob = viewModelScope.launch {
            refreshRecords(sessionId)
            var backoffMs = 2000L
            while (isActive) {
                try {
                    repository.sessionEvents(sessionId).collect { record ->
                        backoffMs = 2000L
                        if (_state.value.session?.id == sessionId) {
                            val merged = _state.value.records
                                .filter { it.studentId != record.studentId } + record
                            _state.value = _state.value.copy(records = merged)
                        }
                    }
                } catch (e: Exception) {
                    if (!isActive) break
                }
                if (!isActive) break
                delay(backoffMs)
                backoffMs = (backoffMs * 2).coerceAtMost(30000L)
                refreshRecords(sessionId)
            }
        }
    }

    private suspend fun refreshRecords(sessionId: String) {
        repository.records(sessionId).onSuccess {
            if (_state.value.session?.id == sessionId)
                _state.value = _state.value.copy(records = it)
        }
    }

    private fun stopPolling() {
        qrJob?.cancel(); recordsJob?.cancel()
        qrJob = null; recordsJob = null
    }

    override fun onCleared() { stopPolling() }
}


