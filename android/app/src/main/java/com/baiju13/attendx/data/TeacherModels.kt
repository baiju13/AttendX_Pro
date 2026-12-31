package com.baiju13.attendx.data

data class StartSessionRequest(
    val latitude: Double,
    val longitude: Double,
    val radiusM: Int
)

data class SessionResponse(
    val id: String,
    val classId: String,
    val subjectCode: String,
    val section: String,
    val startedAt: String?,
    val endedAt: String?,
    val active: Boolean,
    val latitude: Double,
    val longitude: Double,
    val radiusM: Int
)

data class QrTokenResponse(
    val sessionId: String,
    val qrToken: String,
    val expiresAt: String?
)

data class ManualMarkRequest(
    val studentId: String,
    val status: String
)

data class RosterEntryResponse(
    val studentId: String,
    val fullName: String,
    val rollNumber: String?,
    val present: Long,
    val late: Long,
    val absent: Long,
    val percentage: Double
)
