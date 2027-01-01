package com.baiju13.attendx.data

import org.json.JSONObject
import retrofit2.Response
import java.io.IOException
import android.content.Context
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import okhttp3.Request

class TeacherRepository(
    private val api: ApiService,
    private val classDao: ClassDao,
    private val context: Context,
    private val tokenStore: TokenStore
) {

    val pendingSyncCount = classDao.observePendingCount()
    suspend fun classes(): Result<Pair<List<ClassResponse>, Boolean>> {
        val result = call { api.teacherClasses() }
        return result.fold(
            onSuccess = { classes ->
                classDao.clearTeacherClasses()
                classDao.insertTeacherClasses(classes.map { it.toTeacherEntity() })
                Result.success(classes to false)
            },
            onFailure = { error ->
                val cached = classDao.teacherClasses().map { it.toResponse() }
                if (cached.isNotEmpty() && error.message?.startsWith("Cannot reach") == true) {
                    Result.success(cached to true)
                } else {
                    Result.failure(error)
                }
            }
        )
    }

    suspend fun startSession(classId: String, latitude: Double, longitude: Double, radiusM: Int): Result<SessionResponse> =
        call { api.startSession(classId, StartSessionRequest(latitude, longitude, radiusM)) }

    suspend fun endSession(sessionId: String): Result<SessionResponse> =
        call { api.endSession(sessionId) }

    suspend fun qrToken(sessionId: String): Result<QrTokenResponse> =
        call { api.qrToken(sessionId) }

    suspend fun records(sessionId: String): Result<List<AttendanceRecordResponse>> =
        call { api.sessionRecords(sessionId) }

    suspend fun manualMark(sessionId: String, studentId: String, status: String): Result<Boolean> {
        return try {
            val response = api.manualMark(sessionId, ManualMarkRequest(studentId, status))
            if (response.isSuccessful) {
                Result.success(false)
            } else {
                Result.failure(Exception(errorMessage(response)))
            }
        } catch (e: IOException) {
            classDao.insertPendingManualMark(
                PendingManualMarkEntity(sessionId, studentId, status, System.currentTimeMillis())
            )
            ManualMarkSyncWorker.enqueue(context)
            Result.success(true)
        }
    }

    suspend fun sessions(classId: String, page: Int = 0): Result<PageResponse<SessionResponse>> =
        call { api.classSessions(classId, page) }

    suspend fun roster(classId: String): Result<List<RosterEntryResponse>> =
        call { api.roster(classId) }

    fun sessionEvents(sessionId: String): Flow<AttendanceRecordResponse> = callbackFlow {
        val request = Request.Builder()
            .url(ApiClient.sessionEventsUrl(sessionId))
            .header("Accept", "text/event-stream")
            .build()
        val call = ApiClient.streamClient(tokenStore).newCall(request)
        val job = launch(Dispatchers.IO) {
            try {
                call.execute().use { response ->
                    if (!response.isSuccessful) throw IOException("Stream failed (${response.code})")
                    val source = response.body?.source() ?: throw IOException("Empty stream")
                    var event = ""
                    while (!source.exhausted()) {
                        val line = source.readUtf8Line() ?: break
                        when {
                            line.startsWith("event:") -> event = line.removePrefix("event:").trim()
                            line.startsWith("data:") && event == "record" -> {
                                val json = line.removePrefix("data:").trim()
                                try {
                                    trySend(Gson().fromJson(json, AttendanceRecordResponse::class.java))
                                } catch (e: Exception) { }
                            }
                            line.isEmpty() -> event = ""
                        }
                    }
                }
                close()
            } catch (e: Exception) {
                close(e)
            }
        }
        awaitClose { call.cancel(); job.cancel() }
    }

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

