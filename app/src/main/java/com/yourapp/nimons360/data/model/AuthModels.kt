package com.yourapp.nimons360.data.model

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginData(
    val token: String,
    val expiresAt: String,
    val user: User
)

data class UpdateProfileRequest(
    val fullName: String
)