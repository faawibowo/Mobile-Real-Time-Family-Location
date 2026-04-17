package com.yourapp.nimons360.data.model

data class User(
    val id: Int,
    val nim: String,
    val email: String,
    val fullName: String,
    val createdAt: String? = null,
    val updatedAt: String? = null
)