package com.baiju13.attendx.data

import com.baiju13.attendx.BuildConfig

import com.google.gson.Gson
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    private val BASE_URL = BuildConfig.BASE_URL

    fun create(tokenStore: TokenStore): ApiService {
        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(buildClient(tokenStore, 60))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }

    fun streamClient(tokenStore: TokenStore): OkHttpClient = buildClient(tokenStore, 0)

    fun sessionEventsUrl(sessionId: String): String =
        BASE_URL + "api/teacher/sessions/" + sessionId + "/events"

    private fun buildClient(tokenStore: TokenStore, readTimeoutSec: Long): OkHttpClient {
        val authInterceptor = Interceptor { chain ->
            val request = chain.request()
            val isAuthCall = request.url.encodedPath.contains("/api/auth/")
            val token = tokenStore.cachedAccessToken
            val builder = request.newBuilder()
            if (!isAuthCall && token != null) {
                builder.header("Authorization", "Bearer $token")
            }
            chain.proceed(builder.build())
        }

        val authenticator = object : Authenticator {
            override fun authenticate(route: Route?, response: Response): Request? {
                if (response.request.url.encodedPath.contains("/api/auth/")) return null
                if (responseCount(response) >= 2) return null
                synchronized(this) {
                    val failedToken = response.request.header("Authorization")
                        ?.removePrefix("Bearer ")
                    val currentToken = tokenStore.cachedAccessToken
                    if (currentToken != null && currentToken != failedToken) {
                        return response.request.newBuilder()
                            .header("Authorization", "Bearer $currentToken")
                            .build()
                    }
                    val refreshToken = tokenStore.cachedRefreshToken ?: return null
                    val body = Gson().toJson(RefreshRequest(refreshToken))
                        .toRequestBody("application/json".toMediaType())
                    val refreshRequest = Request.Builder()
                        .url(BASE_URL + "api/auth/refresh")
                        .post(body)
                        .build()
                    val refreshResponse = try {
                        OkHttpClient().newCall(refreshRequest).execute()
                    } catch (e: java.io.IOException) {
                        return null
                    }
                    if (!refreshResponse.isSuccessful) {
                        if (refreshResponse.code in listOf(400, 401, 403)) {
                            runBlocking { tokenStore.clear() }
                        }
                        return null
                    }

                    val login = Gson().fromJson(
                        refreshResponse.body?.string(), LoginResponse::class.java
                    ) ?: return null
                    runBlocking { tokenStore.save(login) }
                    return response.request.newBuilder()
                        .header("Authorization", "Bearer ${login.accessToken}")
                        .build()
                }
            }

            private fun responseCount(response: Response): Int {
                var count = 1
                var prior = response.priorResponse
                while (prior != null) {
                    count++
                    prior = prior.priorResponse
                }
                return count
            }
        }

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .authenticator(authenticator)
            .addInterceptor(logging)
            .connectTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
            .build()
    }
}
