package com.yourapp.nimons360.data.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import com.yourapp.nimons360.utils.TokenManager

object ApiClient {
    private const val BASE_URL = "https://mad.labpro.hmif.dev/"
    private var instance: ApiService? = null

    fun getApiService(tokenManager: TokenManager): ApiService {
        return instance ?: synchronized(this) {
            instance ?: buildRetrofit(tokenManager).create(ApiService::class.java).also {
                instance = it
            }
        }
    }

    private fun buildRetrofit(tokenManager: TokenManager): Retrofit {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}