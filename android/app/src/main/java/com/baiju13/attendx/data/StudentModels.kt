package com.baiju13.attendx.data

data class ClassResponse(
    val id: String,
    val subjectCode: String,
    val subjectName: String,
    val teacherName: String?,
    val section: String,
    val semester: Int
)

data class AttendanceSummaryResponse(
    val classId: String,
    val subjectCode: String,
    val section: String,
    val totalSessions: Long,
    val present: Long,
    val late: Long,
    val absent: Long,
    val percentage: Double
)

data class AttendanceRecordResponse(
    val id: String,
    val sessionId: String,
    val studentId: String,
    val subjectCode: String,
    val studentName: String?,
    val rollNumber: String?,
    val status: String,
    val source: String,
    val markedAt: String?
)

data class RegisterDeviceRequest(val deviceId: String)

data class DeviceResponse(
    val id: String,
    val deviceId: String,
    val active: Boolean,
    val createdAt: String?
)

data class MarkAttendanceRequest(
    val qrToken: String,
    val latitude: Double,
    val longitude: Double,
    val deviceId: String
)

data class PageResponse<T>(
    val content: List<T>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int
)
