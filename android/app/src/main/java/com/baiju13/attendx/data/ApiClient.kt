package com.baiju13.attendx.data

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    // 127.0.0.1 is the host machine as seen from the Android emulator.
    // For a physical phone on same Wi-Fi, use your PC LAN IP instead.
    private const val BASE_URL = "http://127.0.0.1:8080/"

    fun create(tokenStore: TokenStore): ApiService {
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

        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}


