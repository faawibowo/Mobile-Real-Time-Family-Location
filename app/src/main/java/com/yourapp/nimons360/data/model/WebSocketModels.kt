package com.yourapp.nimons360.data.model

// payload for server
data class PresencePayload(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val rotation: Float,
    val batteryLevel: Int,
    val isCharging: Boolean,
    val internetStatus: String,
    val metadata: Map<String, Any> = emptyMap()
)

// payload wrapper
data class PresenceMessage(
    val type: String = "update_presence",
    val payload: PresencePayload,
    val timestamp: String
)

// member payload from server
data class MemberPresencePayload(
    val userId: Int,
    val email: String,
    val fullName: String,
    val latitude: Double,
    val longitude: Double,
    val rotation: Float,
    val batteryLevel: Int,
    val isCharging: Boolean,
    val internetStatus: String,
    val metadata: Map<String, Any> = emptyMap()
)

// incoming member payload wrapper
data class ServerMessage(
    val type: String,
    val payload: MemberPresencePayload,
    val timestamp: String
)

// ping message to keep connection alive
data class PingMessage(
    val type: String = "ping",
    val payload: Map<String, Any> = emptyMap(),
    val timestamp: String
)

