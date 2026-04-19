package com.yourapp.nimons360.ui.livestream

import android.os.Bundle
import android.view.SurfaceView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.yourapp.nimons360.BuildConfig
import com.yourapp.nimons360.data.model.PresencePayload
import com.yourapp.nimons360.data.websocket.WebSocketClient
import com.yourapp.nimons360.databinding.ActivityLivestreamBinding
import com.yourapp.nimons360.utils.TokenManager
import io.agora.rtc2.ChannelMediaOptions
import io.agora.rtc2.Constants
import io.agora.rtc2.IRtcEngineEventHandler
import io.agora.rtc2.RtcEngine
import io.agora.rtc2.video.VideoCanvas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class LivestreamActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ROLE = "role"
        const val EXTRA_CHANNEL = "channel"
        const val ROLE_BROADCASTER = "broadcaster"
        const val ROLE_AUDIENCE = "audience"
    }

    private lateinit var binding: ActivityLivestreamBinding
    private lateinit var tokenManager: TokenManager

    // agora engine - ini yang handle semua urusan video call
    private var rtcEngine: RtcEngine? = null

    // websocket buat broadcast ke family member bahwa kita lagi live
    // ini cuma dipake di mode broadcaster
    private val presenceWebSocket = WebSocketClient()
    private val presenceScope = CoroutineScope(Dispatchers.IO)
    private var presenceJob: Job? = null

    // baca dari intent yang dikirim FamilyDetailFragment
    private val role by lazy { intent.getStringExtra(EXTRA_ROLE) ?: ROLE_AUDIENCE }
    private val channelName by lazy { intent.getStringExtra(EXTRA_CHANNEL) ?: "" }
    private val isBroadcaster get() = role == ROLE_BROADCASTER

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLivestreamBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tokenManager = TokenManager(applicationContext)

        // setup tombol stop
        binding.btnStop.text = if (isBroadcaster) "Stop Streaming" else "Stop Watching"
        binding.btnStop.setOnClickListener { finish() }

        // kalau broadcaster, update StreamingState supaya MapViewModel juga tau kita lagi live
        if (isBroadcaster) {
            StreamingState.isStreaming = true
            StreamingState.channelName = channelName
        }

        initAgora()
        joinChannel()

        // broadcaster perlu kirim presence ke WebSocket tiap detik
        // biar family member di FamilyDetailFragment bisa tau kita lagi live
        if (isBroadcaster) startPresenceBroadcast()
    }

    private fun initAgora() {
        val handler = object : IRtcEngineEventHandler() {

            // kita berhasil join channel
            override fun onJoinChannelSuccess(channel: String, uid: Int, elapsed: Int) {
                runOnUiThread {
                    binding.tvStatus.text = if (isBroadcaster) "● Live" else "Joining stream..."
                }
                // kalau broadcaster, langsung setup kamera setelah join
                if (isBroadcaster) {
                    runOnUiThread { setupLocalVideo() }
                }
            }

            // ada broadcaster yang join - ini callback yang penting buat penonton
            // pas broadcaster masuk, baru kita bisa setup video-nya
            override fun onUserJoined(uid: Int, elapsed: Int) {
                runOnUiThread {
                    binding.tvStatus.text = "Watching stream"
                    setupRemoteVideo(uid)
                }
            }

            // broadcaster cabut atau internet-nya putus
            override fun onUserOffline(uid: Int, reason: Int) {
                runOnUiThread {
                    Toast.makeText(this@LivestreamActivity, "Stream ended", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }

            // error dari agora - tampilin aja kodenya buat debugging
            override fun onError(err: Int) {
                runOnUiThread {
                    Toast.makeText(this@LivestreamActivity, "Agora error: $err", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // buat RtcEngine dengan App ID dari local.properties
        rtcEngine = RtcEngine.create(applicationContext, BuildConfig.AGORA_APP_ID, handler)

        rtcEngine?.apply {
            enableVideo()
            setChannelProfile(Constants.CHANNEL_PROFILE_LIVE_BROADCASTING)
            setClientRole(
                if (isBroadcaster) Constants.CLIENT_ROLE_BROADCASTER
                else Constants.CLIENT_ROLE_AUDIENCE
            )
        }
    }

    private fun joinChannel() {
        val options = ChannelMediaOptions().apply {
            channelProfile = Constants.CHANNEL_PROFILE_LIVE_BROADCASTING
            clientRoleType = if (isBroadcaster) Constants.CLIENT_ROLE_BROADCASTER
                             else Constants.CLIENT_ROLE_AUDIENCE
            // broadcaster publish kamera dan mic, audience cukup subscribe aja
            publishCameraTrack = isBroadcaster
            publishMicrophoneTrack = isBroadcaster
            autoSubscribeVideo = !isBroadcaster
            autoSubscribeAudio = !isBroadcaster
        }
        // null = no token, ini mode testing, cukup buat project ini
        rtcEngine?.joinChannel(null, channelName, 0, options)
    }

    // setup preview kamera lokal untuk broadcaster
    private fun setupLocalVideo() {
        val surfaceView = SurfaceView(this)
        binding.videoContainer.removeAllViews()
        binding.videoContainer.addView(surfaceView)
        rtcEngine?.setupLocalVideo(VideoCanvas(surfaceView, VideoCanvas.RENDER_MODE_HIDDEN, 0))
        rtcEngine?.startPreview()
    }

    // setup video dari broadcaster untuk penonton
    private fun setupRemoteVideo(uid: Int) {
        val surfaceView = SurfaceView(this)
        binding.videoContainer.removeAllViews()
        binding.videoContainer.addView(surfaceView)
        rtcEngine?.setupRemoteVideo(VideoCanvas(surfaceView, VideoCanvas.RENDER_MODE_HIDDEN, uid))
    }

    // kirim presence ke WebSocket setiap detik dengan metadata isStreaming = true
    // ini yang bikin badge LIVE muncul di FamilyDetail semua family member yang online
    private fun startPresenceBroadcast() {
        val token = tokenManager.getToken() ?: return
        presenceWebSocket.connect(token)

        presenceJob = presenceScope.launch {
            while (isActive) {
                val name = tokenManager.getFullName() ?: "Unknown"
                presenceWebSocket.sendPresence(
                    PresencePayload(
                        name = name,
                        // lat/lng/rotation kita kosongin karena ini bukan update lokasi
                        // yang penting metadata-nya ada isStreaming dan channelName
                        latitude = 0.0,
                        longitude = 0.0,
                        rotation = 0f,
                        batteryLevel = 0,
                        isCharging = false,
                        internetStatus = "wifi",
                        metadata = mapOf(
                            "isStreaming" to true,
                            "streamChannel" to channelName
                        )
                    )
                )
                delay(1000)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()

        // reset streaming state supaya presence berhenti nyebarin info live
        if (isBroadcaster) {
            StreamingState.isStreaming = false
            StreamingState.channelName = ""
        }

        // stop kirim presence dan tutup WebSocket
        presenceJob?.cancel()
        presenceScope.cancel()
        presenceWebSocket.disconnect()

        // bersiin agora
        rtcEngine?.apply {
            stopPreview()
            leaveChannel()
        }
        RtcEngine.destroy()
        rtcEngine = null
    }
}
