package com.baiju13.attendx.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baiju13.attendx.data.AdminRepository
import com.baiju13.attendx.data.AuditLogResponse
import com.baiju13.attendx.data.CreateTeacherRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AdminUser(
    val userId: String,
    val fullName: String,
    val email: String,
    val detail: String,
    val role: String,
    val active: Boolean
)

data class AdminUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val users: List<AdminUser> = emptyList(),
    val auditLogs: List<AuditLogResponse> = emptyList(),
    val busyUserId: String? = null,
    val creating: Boolean = false
)

class AdminViewModel(private val repository: AdminRepository) : ViewModel() {

    private val _state = MutableStateFlow(AdminUiState())
    val state: StateFlow<AdminUiState> = _state

    fun load() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            val teachers = async { repository.teachers() }
            val students = async { repository.students() }
            val logs = async { repository.auditLogs() }
            val teacherResult = teachers.await()
            val studentResult = students.await()
            val logResult = logs.await()

            val users = mutableListOf<AdminUser>()
            teacherResult.getOrNull()?.forEach {
                users.add(AdminUser(it.userId, it.fullName, it.email,
                    it.employeeCode ?: "", "TEACHER", it.active))
            }
            studentResult.getOrNull()?.forEach {
                users.add(AdminUser(it.userId, it.fullName, it.email,
                    it.rollNumber ?: "", "STUDENT", it.active))
            }
            val error = teacherResult.exceptionOrNull()?.message
                ?: studentResult.exceptionOrNull()?.message
            _state.value = _state.value.copy(
                loading = false,
                users = users.sortedBy { it.fullName.lowercase() },
                auditLogs = logResult.getOrNull() ?: _state.value.auditLogs,
                error = if (users.isEmpty()) error else null
            )
        }
    }

    fun resetPassword(user: AdminUser, newPassword: String) {
        runAction(user, "Password reset for ${user.fullName}") {
            repository.resetPassword(user.userId, newPassword)
        }
    }

    fun setActive(user: AdminUser, active: Boolean) {
        val text = if (active) "Account activated: ${user.fullName}"
                   else "Account deactivated: ${user.fullName}"
        runAction(user, text) { repository.setActive(user.userId, active) }
    }

    fun resetDevices(user: AdminUser) {
        runAction(user, "Devices reset for ${user.fullName}") {
            repository.resetDevices(user.userId)
        }
    }

    fun createTeacher(email: String, password: String, fullName: String, employeeCode: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(creating = true, error = null, message = null)
            val result = repository.createTeacher(
                CreateTeacherRequest(email.trim(), password, fullName.trim(), employeeCode.trim())
            )
            _state.value = _state.value.copy(creating = false)
            result.fold(
                onSuccess = {
                    _state.value = _state.value.copy(message = "Teacher created: $fullName")
                    load()
                },
                onFailure = {
                    _state.value = _state.value.copy(error = it.message ?: "Could not create teacher")
                }
            )
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null, error = null)
    }

    private fun runAction(user: AdminUser, successText: String,
                          block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busyUserId = user.userId, error = null, message = null)
            val result = block()
            _state.value = _state.value.copy(busyUserId = null)
            result.fold(
                onSuccess = {
                    _state.value = _state.value.copy(message = successText)
                    load()
                },
                onFailure = {
                    _state.value = _state.value.copy(error = it.message ?: "Action failed")
                }
            )
        }
    }
}
