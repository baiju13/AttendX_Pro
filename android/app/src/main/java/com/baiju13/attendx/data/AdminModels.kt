package com.baiju13.attendx.data

data class AdminTeacherResponse(
    val id: String,
    val userId: String,
    val email: String,
    val fullName: String,
    val employeeCode: String?,
    val active: Boolean
)

data class AdminStudentResponse(
    val id: String,
    val userId: String,
    val email: String,
    val fullName: String,
    val rollNumber: String?,
    val active: Boolean
)

data class AuditLogResponse(
    val id: String,
    val actorId: String?,
    val actorEmail: String?,
    val action: String,
    val entity: String?,
    val entityId: String?,
    val details: String?,
    val createdAt: String?
)

data class ResetPasswordRequest(val newPassword: String)

data class SetActiveRequest(val active: Boolean)

data class CreateTeacherRequest(
    val email: String,
    val password: String,
    val fullName: String,
    val employeeCode: String
)

data class UserResponse(
    val id: String,
    val email: String,
    val role: String,
    val fullName: String?
)
