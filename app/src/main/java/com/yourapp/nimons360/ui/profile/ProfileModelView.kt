package com.yourapp.nimons360.ui.profile

import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.nimons360.data.api.ApiService
import com.yourapp.nimons360.data.model.UpdateProfileRequest
import com.yourapp.nimons360.ui.home.AVATAR_COLORS
import com.yourapp.nimons360.utils.TokenManager
import kotlinx.coroutines.launch
import kotlin.math.abs

class ProfileModelView(
    private val apiService: ApiService,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _fullName = MutableLiveData<String>()
    val fullName: LiveData<String> = _fullName

    private val _email = MutableLiveData<String>()
    val email: LiveData<String> = _email

    private val _avatarColor = MutableLiveData<String>()
    val avatarColor: LiveData<String> = _avatarColor

    private val _isUpdating = MutableLiveData<Boolean>()
    val isUpdating: LiveData<Boolean> = _isUpdating

    private val _updateError = MutableLiveData<String?>()
    val updateError: LiveData<String?> = _updateError

    init {
        _fullName.value = tokenManager.getFullName() ?: ""
        _email.value = tokenManager.getEmail() ?: ""
        _avatarColor.value = AVATAR_COLORS[abs(tokenManager.getUserId()) % AVATAR_COLORS.size]
    }

    fun fetchUserProfile() {
        viewModelScope.launch {
            try {
                val response = apiService.getProfile()
                if (response.isSuccessful) {
                    val user = response.body()?.data
                    user?.let {
                        _fullName.value = it.fullName
                        _email.value = it.email
                        _avatarColor.value = AVATAR_COLORS[abs(it.id) % AVATAR_COLORS.size]

                        tokenManager.saveFullName(it.fullName)
                        tokenManager.saveEmail(it.email)
                        tokenManager.saveUserId(it.id)
                    }
                }
            } catch (e: Exception) {
                Log.e("ProfileModelView", "Error fetching profile", e)
            }
        }
    }

    fun updateFullName(newName: String) {
        if (newName.isBlank()) return
        _isUpdating.value = true
        viewModelScope.launch {
            try {
                val response = apiService.updateProfile(UpdateProfileRequest(newName))
                _fullName.value = response.data.fullName
                tokenManager.saveFullName(response.data.fullName)
                _updateError.value = null
            } catch (e: Exception) {
                Log.e("ProfileModelView", "Error updating profile", e)
                _updateError.value = "Gagal memperbarui nama"
            } finally {
                _isUpdating.value = false
            }
        }
    }
}
