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
    private val tokenManager: TokenManager  // needed to get the JWT token for WebSocket
) : ViewModel() {

    val familyDetail = MutableLiveData<FamilyDetail?>(null)
    val currentUserEmail = MutableLiveData<String?>(null)
    val isLoading = MutableLiveData(false)
    val errorMessage = MutableLiveData<String?>(null)

    // one-time events
    val joinSuccess = MutableLiveData(false)
    val leaveSuccess = MutableLiveData(false)
    val joinError = MutableLiveData<String?>(null)
    val leaveError = MutableLiveData<String?>(null)
    val codeCopied = MutableLiveData(false)

    // maps email -> channel name for members who are currently live
    // if an email is in here, that person is streaming right now
    // format: "user@email.com" -> "user_42"
    val liveStreamingMap = MutableLiveData<Map<String, String>>(emptyMap())

    // read-only WebSocket just to listen for presence updates, we don't send anything from here
    private val presenceWebSocket = WebSocketClient()

    // guard to prevent connectPresence() from being called twice
    // can happen because loadDetail() gets called again after joinFamily() succeeds
    private var presenceConnected = false

    // tracks when we last heard from each email, used to clean up stale streamers
    private val lastSeenMap = mutableMapOf<String, Long>()

    fun loadDetail(familyId: Int) {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            try {
                // load current user email for the "You" badge
                val profileResp = apiService.getProfile()
                if (profileResp.isSuccessful) {
                    currentUserEmail.value = profileResp.body()?.data?.email
                }

                // load family detail
                val resp = apiService.getFamilyDetail(familyId)
                if (resp.isSuccessful) {
                    familyDetail.value = resp.body()?.data
                    // start listening for presence updates once data is loaded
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

    // connect to WebSocket and listen for who's currently streaming
    // every incoming member_presence_updated gets checked for isStreaming in metadata
    private fun connectPresence() {
        if (presenceConnected) return  // don't connect twice
        presenceConnected = true
        val token = tokenManager.getToken() ?: return
        presenceWebSocket.connect(token)

        viewModelScope.launch {
            presenceWebSocket.messages.collect { presence ->
                val email = presence.email
                val isStreaming = presence.metadata["isStreaming"] as? Boolean == true
                val channelName = presence.metadata["streamChannel"] as? String

                if (isStreaming && channelName != null) {
                    // this person is live, save their email and channel name
                    lastSeenMap[email] = System.currentTimeMillis()
                    val current = liveStreamingMap.value.orEmpty().toMutableMap()
                    current[email] = channelName
                    liveStreamingMap.postValue(current)
                } else {
                    // they said they're not streaming, remove them from the map
                    if (lastSeenMap.containsKey(email)) {
                        lastSeenMap.remove(email)
                        val current = liveStreamingMap.value.orEmpty().toMutableMap()
                        current.remove(email)
                        liveStreamingMap.postValue(current)
                    }
                }
            }
        }

        // sweep every 2 seconds - remove anyone we haven't heard from in >6 seconds
        // handles the case where a stream dies unexpectedly (crash, no internet, etc.)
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

    // channel name for our own stream, format is "user_<userId>"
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
        // disconnect WebSocket when the screen is closed
        presenceWebSocket.disconnect()
    }
}
