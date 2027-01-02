package com.baiju13.attendx.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.baiju13.attendx.data.AdminRepository
import com.baiju13.attendx.data.AdminStudentResponse
import com.baiju13.attendx.data.AdminTeacherResponse
import com.baiju13.attendx.data.AuditLogResponse
import com.baiju13.attendx.data.ClassResponse
import com.baiju13.attendx.data.CreateClassRequest
import com.baiju13.attendx.data.CreateTeacherRequest
import com.baiju13.attendx.data.SubjectResponse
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
    val creating: Boolean = false,
    val subjects: List<SubjectResponse> = emptyList(),
    val classes: List<ClassResponse> = emptyList(),
    val teachers: List<AdminTeacherResponse> = emptyList(),
    val students: List<AdminStudentResponse> = emptyList(),
    val importing: Boolean = false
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
            val subjects = async { repository.subjects() }
            val classes = async { repository.classes() }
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
                subjects = subjects.await().getOrNull() ?: _state.value.subjects,
                classes = classes.await().getOrNull() ?: _state.value.classes,
                teachers = teacherResult.getOrNull() ?: _state.value.teachers,
                students = studentResult.getOrNull() ?: _state.value.students,
                error = if (users.isEmpty()) error else null
            )
        }
    }

    fun createSubject(code: String, name: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(creating = true, error = null, message = null)
            val result = repository.createSubject(code.trim().uppercase(), name.trim())
            _state.value = _state.value.copy(creating = false)
            result.fold(
                onSuccess = {
                    _state.value = _state.value.copy(message = "Subject created: ${it.code}")
                    load()
                },
                onFailure = {
                    _state.value = _state.value.copy(error = it.message ?: "Could not create subject")
                }
            )
        }
    }

    fun createClass(subjectId: String, teacherId: String, section: String, semester: Int) {
        viewModelScope.launch {
            _state.value = _state.value.copy(creating = true, error = null, message = null)
            val result = repository.createClass(
                CreateClassRequest(subjectId, teacherId, section.trim().uppercase(), semester)
            )
            _state.value = _state.value.copy(creating = false)
            result.fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        message = "Class created: ${it.subjectCode} ${it.section} (${it.teacherName})"
                    )
                    load()
                },
                onFailure = {
                    _state.value = _state.value.copy(error = it.message ?: "Could not create class")
                }
            )
        }
    }

    fun enroll(classId: String, studentId: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(creating = true, error = null, message = null)
            val result = repository.enroll(classId, studentId)
            _state.value = _state.value.copy(creating = false)
            result.fold(
                onSuccess = {
                    _state.value = _state.value.copy(
                        message = "Enrolled: ${it.studentName} in ${it.subjectCode} ${it.section}"
                    )
                    load()
                },
                onFailure = {
                    _state.value = _state.value.copy(error = it.message ?: "Could not enroll student")
                }
            )
        }
    }

    // CSV header: subjectCode,subjectName,teacherEmail,section,semester,studentEmail
    // studentEmail khali chhodo to sirf subject + class banega, enrollment nahi.
    fun importCsv(text: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(importing = true, error = null, message = null)
            val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
            val rows = if (lines.firstOrNull()?.startsWith("subjectCode", true) == true)
                lines.drop(1) else lines

            val subjectByCode = _state.value.subjects
                .associateBy { it.code.uppercase() }.toMutableMap()
            val classByKey = _state.value.classes
                .associateBy { "${it.subjectCode.uppercase()}|${it.section.uppercase()}|${it.semester}" }
                .toMutableMap()
            val teacherByEmail = _state.value.teachers
                .filter { it.active }.associateBy { it.email.lowercase() }
            val studentByEmail = _state.value.students
                .filter { it.active }.associateBy { it.email.lowercase() }

            var subjectsMade = 0
            var classesMade = 0
            var enrolled = 0
            val failures = mutableListOf<String>()

            rows.forEachIndexed { index, line ->
                val rowNo = index + 2
                val cols = line.split(",").map { it.trim() }
                if (cols.size < 5) {
                    failures.add("Row $rowNo: columns kam hain")
                    return@forEachIndexed
                }
                val code = cols[0].uppercase()
                val name = cols[1]
                val teacherEmail = cols[2].lowercase()
                val section = cols[3].uppercase()
                val semester = cols[4].toIntOrNull()
                val studentEmail = cols.getOrNull(5)?.lowercase().orEmpty()

                if (code.isBlank() || name.isBlank() || section.isBlank() ||
                    semester == null || semester !in 1..12) {
                    failures.add("Row $rowNo: code/name/section/semester galat hai")
                    return@forEachIndexed
                }
                val teacher = teacherByEmail[teacherEmail]
                if (teacher == null) {
                    failures.add("Row $rowNo: teacher nahi mila ($teacherEmail)")
                    return@forEachIndexed
                }

                var subject = subjectByCode[code]
                if (subject == null) {
                    val created = repository.createSubject(code, name)
                    subject = created.getOrNull()
                    if (subject == null) {
                        failures.add("Row $rowNo: subject nahi bana (${created.exceptionOrNull()?.message})")
                        return@forEachIndexed
                    }
                    subjectByCode[code] = subject
                    subjectsMade++
                }

                val classKey = "$code|$section|$semester"
                var academicClass = classByKey[classKey]
                if (academicClass == null) {
                    val created = repository.createClass(
                        CreateClassRequest(subject.id, teacher.id, section, semester)
                    )
                    academicClass = created.getOrNull()
                    if (academicClass == null) {
                        failures.add("Row $rowNo: class nahi bani (${created.exceptionOrNull()?.message})")
                        return@forEachIndexed
                    }
                    classByKey[classKey] = academicClass
                    classesMade++
                }

                if (studentEmail.isNotBlank()) {
                    val student = studentByEmail[studentEmail]
                    if (student == null) {
                        failures.add("Row $rowNo: student nahi mila ($studentEmail)")
                        return@forEachIndexed
                    }
                    val result = repository.enroll(academicClass.id, student.id)
                    if (result.isSuccess) enrolled++
                    else failures.add(
                        "Row $rowNo: enroll fail (${result.exceptionOrNull()?.message})"
                    )
                }
            }

            _state.value = _state.value.copy(importing = false)
            val summary = "CSV import: $subjectsMade subjects, $classesMade classes, " +
                "$enrolled enrollments, ${failures.size} failed"
            _state.value = _state.value.copy(
                message = summary,
                error = failures.take(5).joinToString("\n").ifBlank { null }
            )
            load()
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
