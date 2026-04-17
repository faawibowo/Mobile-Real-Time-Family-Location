package com.yourapp.nimons360.data.api

import com.yourapp.nimons360.data.model.*
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.Path

interface ApiService {
    // Auth
    @POST("api/login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<LoginData>

    // Profile
    @GET("/api/me")
    suspend fun getProfile(): Response<ApiResponse<User>>

    @PATCH("api/me")
    suspend fun updateProfile(@Body request: UpdateProfileRequest): ApiResponse<User>


    // Family //
    // Mengambil semua daftar family
    @GET("/api/families")
    suspend fun getAllFamilies(): Response<ApiResponse<List<FamilyBasic>>>

    // Mengambil daftar family milik pengguna yang sedang login
    @GET("/api/me/families")
    suspend fun getMyFamilies(): Response<ApiResponse<List<MyFamily>>>

    // Mengambil 5 family secara acak
    @GET("/api/families/discover")
    suspend fun getDiscoverFamilies(): Response<ApiResponse<List<DiscoverFamily>>>

    // Mengambil detail suatu family berdasarkan ID
    @GET("/api/families/{familyId}")
    suspend fun getFamilyDetail(
        @Path("familyId") familyId: Int
    ): Response<ApiResponse<FamilyDetail>>

    // Membuat family baru
    @POST("/api/families")
    suspend fun createFamily(
        @Body request: CreateFamilyRequest
    ): Response<ApiResponse<FamilyDetail>>

    // Bergabung ke dalam family
    @POST("/api/families/join")
    suspend fun joinFamily(
        @Body request: JoinFamilyRequest
    ): Response<ApiResponse<JoinFamilyResponse>>

    // Keluar dari family
    @POST("/api/families/leave")
    suspend fun leaveFamily(
        @Body request: LeaveFamilyRequest
    ): Response<ApiResponse<LeaveFamilyResponse>>

}