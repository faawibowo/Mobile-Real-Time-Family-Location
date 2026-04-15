package com.yourapp.nimons360.data.api

import okhttp3.Interceptor
import okhttp3.Response
import android.content.Context
import com.yourapp.nimons360.utils.AuthEventBus
import com.yourapp.nimons360.utils.TokenManager


class AuthInterceptor(
    private val tokenManager: TokenManager,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(
            chain.request().newBuilder()
                .addHeader("Authorization", "Bearer ${tokenManager.getToken()}")
                .build()
        )

        // Token expired -. auto logout

        if (response.code == 401) {
            tokenManager.clearToken()
            AuthEventBus.emitUnauthorized()
        }
        return response
    }
}