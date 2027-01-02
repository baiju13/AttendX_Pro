package com.baiju13.attendx.data

import org.json.JSONObject
import retrofit2.Response
import java.io.IOException

class AdminRepository(private val api: ApiService) {

    suspend fun teachers(): Result<List<AdminTeacherResponse>> = call { api.adminTeachers() }

    suspend fun students(): Result<List<AdminStudentResponse>> = call { api.adminStudents() }

    suspend fun auditLogs(): Result<List<AuditLogResponse>> = call { api.adminAuditLogs() }

    suspend fun createTeacher(request: CreateTeacherRequest): Result<Unit> =
        callUnit { api.adminCreateTeacher(request) }

    suspend fun resetPassword(userId: String, newPassword: String): Result<Unit> =
        callUnit { api.adminResetPassword(userId, ResetPasswordRequest(newPassword)) }

    suspend fun setActive(userId: String, active: Boolean): Result<Unit> =
        callUnit { api.adminSetActive(userId, SetActiveRequest(active)) }

    suspend fun resetDevices(userId: String): Result<Unit> =
        callUnit { api.adminResetDevices(userId) }

    suspend fun subjects(): Result<List<SubjectResponse>> = call { api.adminSubjects() }

    suspend fun createSubject(code: String, name: String): Result<SubjectResponse> =
        call { api.adminCreateSubject(CreateSubjectRequest(code, name)) }

    suspend fun classes(): Result<List<ClassResponse>> = call { api.adminClasses() }

    suspend fun createClass(request: CreateClassRequest): Result<ClassResponse> =
        call { api.adminCreateClass(request) }

    suspend fun enroll(classId: String, studentId: String): Result<EnrollmentResponse> =
        call { api.adminEnroll(EnrollStudentRequest(classId, studentId)) }
    private suspend fun <T> call(block: suspend () -> Response<T>): Result<T> {
        return try {
            val response = block()
            val body = response.body()
            if (response.isSuccessful && body != null) Result.success(body)
            else Result.failure(Exception(errorMessage(response)))
        } catch (e: IOException) {
            Result.failure(Exception("Cannot reach server. Check Wi-Fi and backend."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun callUnit(block: suspend () -> Response<*>): Result<Unit> {
        return try {
            val response = block()
            if (response.isSuccessful) Result.success(Unit)
            else Result.failure(Exception(errorMessage(response)))
        } catch (e: IOException) {
            Result.failure(Exception("Cannot reach server. Check Wi-Fi and backend."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun errorMessage(response: Response<*>): String {
        val raw = try { response.errorBody()?.string() } catch (e: Exception) { null }
        if (!raw.isNullOrBlank()) {
            try {
                val json = JSONObject(raw)
                json.optString("message").takeIf { it.isNotBlank() }?.let { return it }
                json.optString("error").takeIf { it.isNotBlank() }?.let { return it }
            } catch (e: Exception) {
                return raw
            }
        }
        return "Request failed (${response.code()})"
    }
}
