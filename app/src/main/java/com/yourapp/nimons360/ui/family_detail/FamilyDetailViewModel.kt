package com.yourapp.nimons360.ui.family_detail

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.nimons360.data.api.ApiService
import com.yourapp.nimons360.data.model.FamilyDetail
import com.yourapp.nimons360.data.model.JoinFamilyRequest
import com.yourapp.nimons360.data.model.LeaveFamilyRequest
import kotlinx.coroutines.launch

class FamilyDetailViewModel(
    private val apiService: ApiService
) : ViewModel() {

    val familyDetail = MutableLiveData<FamilyDetail?>(null)
    val currentUserEmail = MutableLiveData<String?>(null)
    val isLoading = MutableLiveData(false)
    val errorMessage = MutableLiveData<String?>(null)

    // Event satu kali
    val joinSuccess = MutableLiveData(false)
    val leaveSuccess = MutableLiveData(false)
    val joinError = MutableLiveData<String?>(null)
    val leaveError = MutableLiveData<String?>(null)
    val codeCopied = MutableLiveData(false)

    fun loadDetail(familyId: Int) {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            try {
                // Load current user email untuk "You" badge
                val profileResp = apiService.getProfile()
                if (profileResp.isSuccessful) {
                    currentUserEmail.value = profileResp.body()?.data?.email
                }

                // Load family detail
                val resp = apiService.getFamilyDetail(familyId)
                if (resp.isSuccessful) {
                    familyDetail.value = resp.body()?.data
                } else {
                    errorMessage.value = "Gagal memuat family (${resp.code()})"
                }
            } catch (e: Exception) {
                errorMessage.value = "Koneksi gagal: ${e.message}"
            } finally {
                isLoading.value = false
            }
        }
    }

    fun joinFamily(familyId: Int, code: String) {
        viewModelScope.launch {
            isLoading.value = true
            joinError.value = null
            try {
                val resp = apiService.joinFamily(JoinFamilyRequest(familyId, code))
                if (resp.isSuccessful && resp.body()?.data?.joined == true) {
                    joinSuccess.value = true
                    loadDetail(familyId)
                } else {
                    joinError.value = "Kode salah atau sudah bergabung"
                }
            } catch (e: Exception) {
                joinError.value = "Koneksi gagal: ${e.message}"
            } finally {
                isLoading.value = false
            }
        }
    }

    fun leaveFamily(familyId: Int) {
        viewModelScope.launch {
            isLoading.value = true
            leaveError.value = null
            try {
                val resp = apiService.leaveFamily(LeaveFamilyRequest(familyId))
                if (resp.isSuccessful && resp.body()?.data?.left == true) {
                    leaveSuccess.value = true
                } else {
                    leaveError.value = "Gagal keluar dari family"
                }
            } catch (e: Exception) {
                leaveError.value = "Koneksi gagal: ${e.message}"
            } finally {
                isLoading.value = false
            }
        }
    }
}