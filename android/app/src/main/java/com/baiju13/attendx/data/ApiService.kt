package com.baiju13.attendx.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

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
    suspend fun attendanceHistory(): Response<List<AttendanceRecordResponse>>
    @POST("api/student/devices")
    suspend fun registerDevice(@Body request: RegisterDeviceRequest): Response<DeviceResponse>

    @POST("api/student/attendance/mark")
    suspend fun markAttendance(@Body request: MarkAttendanceRequest): Response<AttendanceRecordResponse>
}
