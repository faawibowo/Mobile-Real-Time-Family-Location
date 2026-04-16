package com.yourapp.nimons360.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.yourapp.nimons360.data.api.ApiClient
import com.yourapp.nimons360.ui.home.HomeViewModel
import com.yourapp.nimons360.utils.TokenManager

class ViewModelFactory(private val tokenManager: TokenManager) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            val apiService = ApiClient.getApiService(tokenManager)
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(apiService, tokenManager) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}