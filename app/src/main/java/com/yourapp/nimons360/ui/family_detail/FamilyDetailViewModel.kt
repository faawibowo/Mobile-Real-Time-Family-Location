package com.yourapp.nimons360.ui.family_detail

import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.nimons360.data.api.ApiService
import com.yourapp.nimons360.data.model.FamilyDetail
import com.yourapp.nimons360.data.model.JoinFamilyRequest
import com.yourapp.nimons360.data.model.LeaveFamilyRequest
import com.yourapp.nimons360.data.websocket.WebSocketClient
import com.yourapp.nimons360.utils.TokenManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class FamilyDetailViewModel(
    private val apiService: ApiService,
    private val tokenManager: TokenManager  // tambahin ini buat dapetin token untuk WebSocket presence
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

    // map dari email ke channel name
    // kalau email ada di sini, berarti si orang itu lagi livestream
    // format: "user@email.com" -> "user_42"
    val liveStreamingMap = MutableLiveData<Map<String, String>>(emptyMap())

    // WebSocket buat dengerin presence update (read-only, kita ga ngirim apa-apa dari sini)
    private val presenceWebSocket = WebSocketClient()

    // track kapan terakhir kali dapet update dari tiap email
    // dipake buat ngehapus orang yang udah stop stream tapi ga kasih notif
    private val lastSeenMap = mutableMapOf<String, Long>()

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
                    // mulai dengerin presence setelah data ke-load
                    connectPresence()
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

    // konek ke WebSocket dan dengerin siapa yang lagi streaming
    // setiap kali ada member_presence_updated masuk, kita cek metadatanya
    private fun connectPresence() {
        val token = tokenManager.getToken() ?: return
        presenceWebSocket.connect(token)

        viewModelScope.launch {
            presenceWebSocket.messages.collect { presence ->
                val email = presence.email
                val isStreaming = presence.metadata["isStreaming"] as? Boolean == true
                val channelName = presence.metadata["streamChannel"] as? String

                if (isStreaming && channelName != null) {
                    // update kapan terakhir kita denger dari orang ini
                    lastSeenMap[email] = System.currentTimeMillis()
                    val current = liveStreamingMap.value.orEmpty().toMutableMap()
                    current[email] = channelName
                    liveStreamingMap.postValue(current)
                } else {
                    // dia bilang ga streaming, hapus dari live map
                    if (lastSeenMap.containsKey(email)) {
                        lastSeenMap.remove(email)
                        val current = liveStreamingMap.value.orEmpty().toMutableMap()
                        current.remove(email)
                        liveStreamingMap.postValue(current)
                    }
                }
            }
        }

        // sweep setiap 2 detik - hapus orang yang udah >6 detik ga ada update
        // ini buat handle kasus stream mati tiba-tiba (crash, internet putus, dll)
        viewModelScope.launch {
            while (isActive) {
                delay(2000)
                val now = System.currentTimeMillis()
                val stale = lastSeenMap.filter { now - it.value > 6000 }.keys.toSet()
                if (stale.isNotEmpty()) {
                    stale.forEach { lastSeenMap.remove(it) }
                    val current = liveStreamingMap.value.orEmpty().toMutableMap()
                    stale.forEach { current.remove(it) }
                    liveStreamingMap.postValue(current)
                }
            }
        }
    }

    // channel name buat kita sendiri kalau mau mulai stream
    fun getMyStreamChannelName(): String = "user_${tokenManager.getUserId()}"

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

    override fun onCleared() {
        super.onCleared()
        // putus WebSocket kalau screen udah ditutup
        presenceWebSocket.disconnect()
    }
}
