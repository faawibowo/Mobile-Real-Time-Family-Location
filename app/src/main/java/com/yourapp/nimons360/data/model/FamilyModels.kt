package com.yourapp.nimons360.data.model

import com.google.gson.annotations.SerializedName

// WRAPPER RESPONSE UMUM
data class BaseResponse<T>(
    @SerializedName("data") val data: T
)

// MODEL DATA FAMILY

// Digunakan untuk GET /api/families
data class FamilyBasic(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("iconUrl") val iconUrl: String
)

// Digunakan untuk GET /api/me/families
data class MyFamily(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("iconUrl") val iconUrl: String,
    @SerializedName("familyCode") val familyCode: String,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("updatedAt") val updatedAt: String,
    @SerializedName("members") val members: List<MemberFull>
)

// Digunakan untuk GET /api/families/discover
data class DiscoverFamily(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("iconUrl") val iconUrl: String,
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("members") val members: List<MemberBasic>
)

// Digunakan untuk GET /api/families/:familyId dan POST /api/families
data class FamilyDetail(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("iconUrl") val iconUrl: String,
    @SerializedName("isMember") val isMember: Boolean,
    @SerializedName("familyCode") val familyCode: String?, // Nullable karena kalau bukan member, code tidak dikirim
    @SerializedName("createdAt") val createdAt: String,
    @SerializedName("updatedAt") val updatedAt: String?,
    @SerializedName("members") val members: List<MemberBasic>
)

// MODEL MEMBER

data class MemberFull(
    @SerializedName("id") val id: Int,
    @SerializedName("fullName") val fullName: String,
    @SerializedName("email") val email: String,
    @SerializedName("joinedAt") val joinedAt: String
)

data class MemberBasic(
    @SerializedName("fullName") val fullName: String,
    @SerializedName("email") val email: String
)

// REQUEST BODY

data class CreateFamilyRequest(
    @SerializedName("name") val name: String,
    @SerializedName("iconUrl") val iconUrl: String
)

data class JoinFamilyRequest(
    @SerializedName("familyId") val familyId: Int,
    @SerializedName("familyCode") val familyCode: String
)

data class LeaveFamilyRequest(
    @SerializedName("familyId") val familyId: Int
)

// RESPONSE SPECIFIC

data class JoinFamilyResponse(
    @SerializedName("joined") val joined: Boolean
)

data class LeaveFamilyResponse(
    @SerializedName("left") val left: Boolean
)