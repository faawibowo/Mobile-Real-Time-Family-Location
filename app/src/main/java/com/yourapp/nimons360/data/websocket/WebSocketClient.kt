package com.yourapp.nimons360.data.websocket

import com.google.gson.Gson
import com.yourapp.nimons360.data.model.MemberPresencePayload
import com.yourapp.nimons360.data.model.PingMessage
import com.yourapp.nimons360.data.model.PresenceMessage
import com.yourapp.nimons360.data.model.PresencePayload
import com.yourapp.nimons360.data.model.ServerMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.time.Instant

class WebSocketClient {
    private var webSocket: WebSocket? = null // saves active refernce
    private val client = OkHttpClient() // web socket client from OkHttp
    private val gson = Gson() // changes JSON -> kotlin object, kotlin objecte -> JSON

    // internal coroutine scope for emitting messages from the WS callback thread
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // flow that emits every time server sends a member_presence_updated
    private val _messages = MutableSharedFlow<MemberPresencePayload>(extraBufferCapacity = 64)
    val messages: SharedFlow<MemberPresencePayload> = _messages

    fun connect(token: String) {
        val request = Request.Builder()
            .url("wss://mad.labpro.hmif.dev/ws/live")
            .addHeader("Authorization", "Bearer $token") // JWT auth in handshake header
            .build()

        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                // connection established
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val message = gson.fromJson(text, ServerMessage::class.java)
                    if (message.type == "member_presence_updated") {
                        // emit on coroutine since we're on OkHttp's background thread
                        scope.launch { _messages.emit(message.payload) }
                    }
                } catch (e: Exception) {
                    // ignore malformed messages
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                // connection dropped - ViewModel will handle reconnect logic
            }
        })
    }

    // serialize payload to JSON and send to server
    fun sendPresence(payload: PresencePayload) {
        val message = PresenceMessage(
            payload = payload,
            timestamp = Instant.now().toString() // ISO 8601 format
        )
        webSocket?.send(gson.toJson(message))
    }

    // send ping to keep connection alive (server expects this periodically)
    fun sendPing() {
        val ping = PingMessage(timestamp = Instant.now().toString())
        webSocket?.send(gson.toJson(ping))
    }

    fun disconnect() {
        webSocket?.close(1000, "Closing")
        webSocket = null
    }
}