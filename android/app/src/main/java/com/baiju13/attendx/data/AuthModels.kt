package com.baiju13.attendx.data

data class LoginRequest(val email: String, val password: String)

data class RefreshRequest(val refreshToken: String)

data class LoginResponse(
    val userId: String,
    val email: String,
    val role: String,
    val accessToken: String,
    val refreshToken: String
)

data class MeResponse(
    val userId: String,
    val email: String,
    val role: String,
    val fullName: String?
)

data class ApiError(
    val status: Int,
    val error: String?,
    val message: String?,
    val path: String?
)
