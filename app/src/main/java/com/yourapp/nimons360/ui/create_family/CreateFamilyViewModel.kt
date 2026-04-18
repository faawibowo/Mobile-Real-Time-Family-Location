package com.yourapp.nimons360.ui.create_family

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.nimons360.data.api.ApiService
import com.yourapp.nimons360.data.model.CreateFamilyRequest
import com.yourapp.nimons360.data.model.FamilyDetail
import kotlinx.coroutines.launch

class CreateFamilyViewModel(
    private val apiService: ApiService
) : ViewModel() {

    val isLoading = MutableLiveData(false)
    val errorMessage = MutableLiveData<String?>(null)
    val createSuccess = MutableLiveData<FamilyDetail?>(null)
    val currentUserLetter = MutableLiveData("?")

    init {
        loadUserLetter()
    }

    private fun loadUserLetter() {
        viewModelScope.launch {
            try {
                val resp = apiService.getProfile()
                if (resp.isSuccessful) {
                    val name = resp.body()?.data?.fullName ?: ""
                    currentUserLetter.value =
                        name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                }
            } catch (_: Exception) { }
        }
    }

    fun createFamily(name: String, iconUrl: String) {
        if (name.isBlank()) {
            errorMessage.value = "Nama family tidak boleh kosong"
            return
        }
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            try {
                val resp = apiService.createFamily(CreateFamilyRequest(name.trim(), iconUrl))
                if (resp.isSuccessful) {
                    createSuccess.value = resp.body()?.data
                } else {
                    errorMessage.value = "Gagal membuat family (${resp.code()})"
                }
            } catch (e: Exception) {
                errorMessage.value = "Koneksi gagal: ${e.message}"
            } finally {
                isLoading.value = false
            }
        }
    }
}