package com.baiju13.attendx.data

import org.json.JSONObject
import retrofit2.Response
import kotlinx.coroutines.flow.first
import java.io.IOException

    class StudentRepository(
        private val api: ApiService,
        private val classDao: ClassDao
    ) {

        suspend fun classesWithSummary(): Result<List<Pair<ClassResponse, AttendanceSummaryResponse?>>> {
            val classesResult = call { api.myClasses() }
            val classes = classesResult.getOrElse { error ->
                val cached = classDao.observeClasses().first()
                if (cached.isEmpty()) return Result.failure(error)
                val summaries = classDao.summaries().associateBy { it.classId }
                return Result.success(cached.map { entity ->
                    entity.toResponse() to summaries[entity.id]?.toResponse()
                })
            }
            classDao.clearAll()
            classDao.insertAll(classes.map { it.toEntity() })
            val pairs = classes.map { cls ->
                cls to call { api.classSummary(cls.id) }.getOrNull()
            }
            classDao.clearSummaries()
            classDao.insertSummaries(pairs.mapNotNull { it.second?.toEntity() })
            return Result.success(pairs)
        }

        suspend fun cachedClasses(): List<Pair<ClassResponse, AttendanceSummaryResponse?>> {
            val cached = classDao.observeClasses().first()
            val summaries = classDao.summaries().associateBy { it.classId }
            return cached.map { it.toResponse() to summaries[it.id]?.toResponse() }
        }

        suspend fun cachedHistory(): List<AttendanceRecordResponse> =
            classDao.history().map { it.toResponse() }
        suspend fun history(page: Int = 0): Result<PageResponse<AttendanceRecordResponse>> {
            val result = call { api.attendanceHistory(page) }
            return result.fold(
                onSuccess = { pageResponse ->
                    if (page == 0) {
                        classDao.clearHistory()
                        classDao.insertHistory(pageResponse.content.map { it.toEntity() })
                    }
                    Result.success(pageResponse)
                },
                onFailure = { error ->
                    val cached = classDao.history()
                    if (cached.isEmpty() || page > 0) Result.failure(error)
                    else Result.success(PageResponse(cached.map { it.toResponse() }, 0, cached.size, cached.size.toLong(), 1))
                }
            )
        }

    suspend fun registerDevice(deviceId: String): Result<DeviceResponse> =
        call { api.registerDevice(RegisterDeviceRequest(deviceId)) }

    suspend fun mark(token: String, latitude: Double, longitude: Double, deviceId: String): Result<AttendanceRecordResponse> =
        call { api.markAttendance(MarkAttendanceRequest(token.trim(), latitude, longitude, deviceId)) }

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
