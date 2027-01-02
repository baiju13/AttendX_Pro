package com.baiju13.attendx.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.DELETE
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("api/auth/refresh")
    suspend fun refresh(@Body request: RefreshRequest): Response<LoginResponse>

    @POST("api/auth/logout")
    suspend fun logout(@Body request: RefreshRequest): Response<Unit>

    @GET("api/me")
    suspend fun me(): Response<MeResponse>

    @GET("api/student/classes")
    suspend fun myClasses(): Response<List<ClassResponse>>

    @GET("api/student/classes/{classId}/attendance-summary")
    suspend fun classSummary(@Path("classId") classId: String): Response<AttendanceSummaryResponse>

    @GET("api/student/attendance/history")
    suspend fun attendanceHistory(@Query("page") page: Int = 0, @Query("size") size: Int = 20): Response<PageResponse<AttendanceRecordResponse>>
    @POST("api/student/devices")
    suspend fun registerDevice(@Body request: RegisterDeviceRequest): Response<DeviceResponse>

    @POST("api/student/attendance/mark")
    suspend fun markAttendance(@Body request: MarkAttendanceRequest): Response<AttendanceRecordResponse>

    @GET("api/teacher/classes")
    suspend fun teacherClasses(): Response<List<ClassResponse>>

    @POST("api/teacher/classes/{classId}/sessions")
    suspend fun startSession(@Path("classId") classId: String, @Body request: StartSessionRequest): Response<SessionResponse>

    @POST("api/teacher/sessions/{sessionId}/end")
    suspend fun endSession(@Path("sessionId") sessionId: String): Response<SessionResponse>

    @GET("api/teacher/sessions/{sessionId}/qr-token")
    suspend fun qrToken(@Path("sessionId") sessionId: String): Response<QrTokenResponse>

    @GET("api/teacher/sessions/{sessionId}/records")
    suspend fun sessionRecords(@Path("sessionId") sessionId: String): Response<List<AttendanceRecordResponse>>

    @POST("api/teacher/sessions/{sessionId}/manual-mark")
    suspend fun manualMark(@Path("sessionId") sessionId: String, @Body request: ManualMarkRequest): Response<AttendanceRecordResponse>


    @GET("api/teacher/classes/{classId}/sessions")
    suspend fun classSessions(@Path("classId") classId: String, @Query("page") page: Int = 0, @Query("size") size: Int = 20): Response<PageResponse<SessionResponse>>
    @GET("api/teacher/classes/{classId}/roster")
    suspend fun roster(@Path("classId") classId: String): Response<List<RosterEntryResponse>>

    @GET("api/admin/teachers")
    suspend fun adminTeachers(): Response<List<AdminTeacherResponse>>

    @GET("api/admin/students")
    suspend fun adminStudents(): Response<List<AdminStudentResponse>>

    @GET("api/admin/audit-logs")
    suspend fun adminAuditLogs(): Response<List<AuditLogResponse>>

    @POST("api/admin/teachers")
    suspend fun adminCreateTeacher(@Body request: CreateTeacherRequest): Response<UserResponse>

    @PATCH("api/admin/users/{userId}/password")
    suspend fun adminResetPassword(@Path("userId") userId: String, @Body request: ResetPasswordRequest): Response<Unit>

    @PATCH("api/admin/users/{userId}/active")
    suspend fun adminSetActive(@Path("userId") userId: String, @Body request: SetActiveRequest): Response<Unit>

    @DELETE("api/admin/users/{userId}/devices")
    suspend fun adminResetDevices(@Path("userId") userId: String): Response<Unit>
    @GET("api/admin/subjects")
    suspend fun adminSubjects(): Response<List<SubjectResponse>>

    @POST("api/admin/subjects")
    suspend fun adminCreateSubject(@Body request: CreateSubjectRequest): Response<SubjectResponse>

    @GET("api/admin/classes")
    suspend fun adminClasses(): Response<List<ClassResponse>>

    @POST("api/admin/classes")
    suspend fun adminCreateClass(@Body request: CreateClassRequest): Response<ClassResponse>

    @POST("api/admin/enrollments")
    suspend fun adminEnroll(@Body request: EnrollStudentRequest): Response<EnrollmentResponse>
}
