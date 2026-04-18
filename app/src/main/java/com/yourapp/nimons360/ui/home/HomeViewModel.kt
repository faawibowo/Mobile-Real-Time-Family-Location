package com.yourapp.nimons360.ui.home

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.map
import androidx.lifecycle.viewModelScope
import com.yourapp.nimons360.data.api.ApiService
import com.yourapp.nimons360.data.model.DiscoverFamily
import com.yourapp.nimons360.data.model.MemberFull
import com.yourapp.nimons360.data.model.MyFamily
import com.yourapp.nimons360.utils.TokenManager
import kotlinx.coroutines.launch

class HomeViewModel(
    private val apiService: ApiService,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _myFamilies = MutableLiveData<List<MyFamily>>()
    val myFamilies: LiveData<List<MyFamily>> = _myFamilies

    private val _discoverFamilies = MutableLiveData<List<DiscoverFamily>>()
    val discoverFamilies: LiveData<List<DiscoverFamily>> = _discoverFamilies

    private val _isLoading = MutableLiveData<Boolean>()
    val isLoading: LiveData<Boolean> = _isLoading

    private val _fullName = MutableLiveData<String>().apply {
        value = tokenManager.getFullName() ?: ""
    }
    val fullName: LiveData<String> = _fullName

    val initials: LiveData<String> = _fullName.map { name ->
        name.firstOrNull()?.toString()?.uppercase() ?: ""
    }

    private val _avatarColor = MutableLiveData<String>().apply {
        value = AVATAR_COLORS[kotlin.math.abs(tokenManager.getUserId()) % AVATAR_COLORS.size]
    }
    val avatarColor: LiveData<String> = _avatarColor

    private val _errorMessage = MutableLiveData<String>()
    val errorMessage: LiveData<String> = _errorMessage

    fun fetchUserProfile() {
        viewModelScope.launch {
            try {
                val response = apiService.getProfile()
                if (response.isSuccessful) {
                    val user = response.body()?.data
                    user?.let {
                        tokenManager.saveFullName(it.fullName)
                        tokenManager.saveUserId(it.id)
                        _fullName.value = it.fullName
                        _avatarColor.value = AVATAR_COLORS[kotlin.math.abs(it.id) % AVATAR_COLORS.size]
                    }
                }
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Error fetching profile", e)
                _errorMessage.value = "Gagal memuat profil: ${e.message ?: "Terjadi kesalahan"}"
            }
        }
    }

    fun fetchMyFamilies() {
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val response = apiService.getMyFamilies()
                if (response.isSuccessful) {
                    _myFamilies.value = response.body()?.data ?: emptyList()
                } else {
                    _errorMessage.value = "Gagal memuat daftar keluarga"
                }
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Error fetching families", e)
                _errorMessage.value = "Terjadi kesalahan koneksi"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun fetchDiscoverFamilies(){
        _isLoading.value = true
        viewModelScope.launch {
            try {
                val response = apiService.getDiscoverFamilies()
                if (response.isSuccessful) {
                    _discoverFamilies.value = response.body()?.data ?: emptyList()
                } else {
                    _errorMessage.value = "Gagal memuat daftar keluarga"
                }
            } catch (e: Exception) {
                Log.e("HomeViewModel", "Error fetching families", e)
                _errorMessage.value = "Terjadi kesalahan koneksi"
            } finally {
                _isLoading.value = false
            }
        }
    }
}