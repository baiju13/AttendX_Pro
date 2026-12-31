package com.baiju13.attendx.data

import com.google.gson.Gson
import kotlinx.coroutines.flow.first

class AuthRepository(
    private val api: ApiService,
    private val tokenStore: TokenStore
) {
    val accessToken = tokenStore.accessToken
    val email = tokenStore.email
    val role = tokenStore.role

    suspend fun cachedMe(): MeResponse? = tokenStore.cachedMe()

    suspend fun login(email: String, password: String): Result<LoginResponse> {
        return try {
            val response = api.login(LoginRequest(email.trim(), password))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                tokenStore.save(body)
                Result.success(body)
            } else {
                Result.failure(Exception(parseError(response.errorBody()?.string(), response.code())))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach: ${e.javaClass.simpleName}: ${e.message}"))
        }
    }

    suspend fun me(): Result<MeResponse> {
        return try {
            val response = api.me()
            val body = response.body()
            if (response.isSuccessful && body != null) {
                tokenStore.saveMe(body)
                Result.success(body)
            } else if (response.code() == 401 && refresh()) {
                val retry = api.me()
                val retryBody = retry.body()
                if (retry.isSuccessful && retryBody != null) {
                    tokenStore.saveMe(retryBody)
                    Result.success(retryBody)
                } else Result.failure(Exception("Session expired. Login again."))
            } else {
                Result.failure(Exception(parseError(response.errorBody()?.string(), response.code())))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Cannot reach: ${e.javaClass.simpleName}: ${e.message}"))
        }
    }

    private suspend fun refresh(): Boolean {
        val refreshToken = tokenStore.refreshToken.first() ?: return false
        return try {
            val response = api.refresh(RefreshRequest(refreshToken))
            val body = response.body()
            if (response.isSuccessful && body != null) {
                tokenStore.save(body)
                true
            } else {
                if (response.code() in listOf(400, 401, 403)) tokenStore.clear()
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    suspend fun logout() {
        try {
            val refreshToken = tokenStore.refreshToken.first()
            if (refreshToken != null) api.logout(RefreshRequest(refreshToken))
        } catch (e: Exception) {
            // Local logout proceeds even if server call fails.
        }
        tokenStore.clear()
    }

    private fun parseError(json: String?, code: Int): String {
        if (json.isNullOrBlank()) return "Request failed ($code)"
        return try {
            Gson().fromJson(json, ApiError::class.java).message ?: "Request failed ($code)"
        } catch (e: Exception) {
            "Request failed ($code)"
        }
    }
}