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

    // agora engine - handles all the video streaming stuff
    private var rtcEngine: RtcEngine? = null

    // websocket to broadcast our live status to family members
    // only used in broadcaster mode
    private val presenceWebSocket = WebSocketClient()
    private val presenceScope = CoroutineScope(Dispatchers.IO)
    private var presenceJob: Job? = null

    // read from the intent sent by FamilyDetailFragment
    private val role by lazy { intent.getStringExtra(EXTRA_ROLE) ?: ROLE_AUDIENCE }
    private val channelName by lazy { intent.getStringExtra(EXTRA_CHANNEL) ?: "" }
    private val isBroadcaster get() = role == ROLE_BROADCASTER

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLivestreamBinding.inflate(layoutInflater)
        setContentView(binding.root)

        tokenManager = TokenManager(applicationContext)

        // set stop button text based on role
        binding.btnStop.text = if (isBroadcaster) "Stop Streaming" else "Stop Watching"
        binding.btnStop.setOnClickListener { finish() }

        // update StreamingState so MapViewModel also broadcasts isStreaming = true if it's running
        if (isBroadcaster) {
            StreamingState.isStreaming = true
            StreamingState.channelName = channelName
        }

        initAgora()
        joinChannel()

        // broadcaster needs to send presence every second so family members can see the LIVE badge
        if (isBroadcaster) startPresenceBroadcast()
    }

    private fun initAgora() {
        val handler = object : IRtcEngineEventHandler() {

            // we successfully joined the channel
            override fun onJoinChannelSuccess(channel: String, uid: Int, elapsed: Int) {
                runOnUiThread {
                    binding.tvStatus.text = if (isBroadcaster) "● Live" else "Joining stream..."
                }
                // start camera preview right after joining
                if (isBroadcaster) {
                    runOnUiThread { setupLocalVideo() }
                }
            }

            // a broadcaster joined the channel - important for audience side
            // we can only set up remote video after this fires
            override fun onUserJoined(uid: Int, elapsed: Int) {
                runOnUiThread {
                    binding.tvStatus.text = "Watching stream"
                    setupRemoteVideo(uid)
                }
            }

            // broadcaster left or lost connection
            override fun onUserOffline(uid: Int, reason: Int) {
                runOnUiThread {
                    Toast.makeText(this@LivestreamActivity, "Stream ended", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }

            // something went wrong - show the error code for debugging
            override fun onError(err: Int) {
                runOnUiThread {
                    Toast.makeText(this@LivestreamActivity, "Agora error: $err", Toast.LENGTH_SHORT).show()
                }
            }
        }

        // create the engine using App ID from local.properties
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
            // broadcaster publishes camera + mic, audience just subscribes
            publishCameraTrack = isBroadcaster
            publishMicrophoneTrack = isBroadcaster
            autoSubscribeVideo = !isBroadcaster
            autoSubscribeAudio = !isBroadcaster
        }
        // null token = testing mode (no certificate), fine for this project
        rtcEngine?.joinChannel(null, channelName, 0, options)
    }

    // show local camera preview for the broadcaster
    private fun setupLocalVideo() {
        val surfaceView = SurfaceView(this)
        binding.videoContainer.removeAllViews()
        binding.videoContainer.addView(surfaceView)
        rtcEngine?.setupLocalVideo(VideoCanvas(surfaceView, VideoCanvas.RENDER_MODE_HIDDEN, 0))
        rtcEngine?.startPreview()
    }

    // show incoming video from the broadcaster for the audience
    private fun setupRemoteVideo(uid: Int) {
        val surfaceView = SurfaceView(this)
        binding.videoContainer.removeAllViews()
        binding.videoContainer.addView(surfaceView)
        rtcEngine?.setupRemoteVideo(VideoCanvas(surfaceView, VideoCanvas.RENDER_MODE_HIDDEN, uid))
    }

    // send presence to WebSocket every second with isStreaming = true in metadata
    // this is what makes the LIVE badge show up on family members' screens
    private fun startPresenceBroadcast() {
        val token = tokenManager.getToken() ?: return
        presenceWebSocket.connect(token)

        presenceJob = presenceScope.launch {
            while (isActive) {
                val name = tokenManager.getFullName() ?: "Unknown"
                presenceWebSocket.sendPresence(
                    PresencePayload(
                        name = name,
                        // we don't care about location here, just the metadata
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

        // clear streaming state so presence stops including the live info
        if (isBroadcaster) {
            StreamingState.isStreaming = false
            StreamingState.channelName = ""
        }

        // stop sending presence and close the WebSocket
        presenceJob?.cancel()
        presenceScope.cancel()
        presenceWebSocket.disconnect()

        // clean up agora
        rtcEngine?.apply {
            stopPreview()
            leaveChannel()
        }
        RtcEngine.destroy()
        rtcEngine = null
    }
}
