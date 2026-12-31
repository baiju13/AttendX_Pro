package com.baiju13.attendx.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cached_classes")
data class CachedClassEntity(
    @PrimaryKey val id: String,
    val subjectCode: String,
    val subjectName: String,
    val teacherName: String?,
    val section: String,
    val semester: Int
)

fun ClassResponse.toEntity() = CachedClassEntity(
    id = id,
    subjectCode = subjectCode,
    subjectName = subjectName,
    teacherName = teacherName,
    section = section,
    semester = semester
)

fun CachedClassEntity.toResponse() = ClassResponse(
    id = id,
    subjectCode = subjectCode,
    subjectName = subjectName,
    teacherName = teacherName,
    section = section,
    semester = semester
)


@Entity(tableName = "cached_summaries")
data class CachedSummaryEntity(
    @PrimaryKey val classId: String,
    val subjectCode: String,
    val section: String,
    val totalSessions: Long,
    val present: Long,
    val late: Long,
    val absent: Long,
    val percentage: Double
)

fun AttendanceSummaryResponse.toEntity() = CachedSummaryEntity(
    classId, subjectCode, section, totalSessions, present, late, absent, percentage
)

fun CachedSummaryEntity.toResponse() = AttendanceSummaryResponse(
    classId, subjectCode, section, totalSessions, present, late, absent, percentage
)

@Entity(tableName = "cached_history")
data class CachedHistoryEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val studentId: String,
    val subjectCode: String,
    val studentName: String?,
    val rollNumber: String?,
    val status: String,
    val source: String,
    val markedAt: String?
)

fun AttendanceRecordResponse.toEntity() = CachedHistoryEntity(
    id, sessionId, studentId, subjectCode, studentName, rollNumber, status, source, markedAt
)

fun CachedHistoryEntity.toResponse() = AttendanceRecordResponse(
    id, sessionId, studentId, subjectCode, studentName, rollNumber, status, source, markedAt
)


@Entity(tableName = "cached_teacher_classes")
data class CachedTeacherClassEntity(
    @PrimaryKey val id: String,
    val subjectCode: String,
    val subjectName: String,
    val teacherName: String?,
    val section: String,
    val semester: Int
)

fun ClassResponse.toTeacherEntity() = CachedTeacherClassEntity(
    id, subjectCode, subjectName, teacherName, section, semester
)

fun CachedTeacherClassEntity.toResponse() = ClassResponse(
    id, subjectCode, subjectName, teacherName, section, semester
)

@Entity(tableName = "pending_manual_marks", primaryKeys = ["sessionId", "studentId"])
data class PendingManualMarkEntity(
    val sessionId: String,
    val studentId: String,
    val status: String,
    val createdAt: Long
)


