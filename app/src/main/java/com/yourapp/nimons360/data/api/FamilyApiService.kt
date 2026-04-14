package com.yourapp.nimons360.data.api 

import com.yourapp.nimons360.data.model.* 
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path

interface FamilyApiService {

    // 1. Mengambil semua daftar family
    @GET("/api/families")
    suspend fun getAllFamilies(): Response<BaseResponse<List<FamilyBasic>>>

    // 2. Mengambil daftar family milik pengguna yang sedang login
    @GET("/api/me/families")
    suspend fun getMyFamilies(): Response<BaseResponse<List<MyFamily>>>

    // 3. Mengambil 5 family secara acak
    @GET("/api/families/discover")
    suspend fun getDiscoverFamilies(): Response<BaseResponse<List<DiscoverFamily>>>

    // 4. Mengambil detail suatu family berdasarkan ID
    @GET("/api/families/{familyId}")
    suspend fun getFamilyDetail(
        @Path("familyId") familyId: Int
    ): Response<BaseResponse<FamilyDetail>>

    // 5. Membuat family baru
    @POST("/api/families")
    suspend fun createFamily(
        @Body request: CreateFamilyRequest
    ): Response<BaseResponse<FamilyDetail>>

    // 6. Bergabung ke dalam family
    @POST("/api/families/join")
    suspend fun joinFamily(
        @Body request: JoinFamilyRequest
    ): Response<BaseResponse<JoinFamilyResponse>>

    // 7. Keluar dari family
    @POST("/api/families/leave")
    suspend fun leaveFamily(
        @Body request: LeaveFamilyRequest
    ): Response<BaseResponse<LeaveFamilyResponse>>
}