package com.yourapp.nimons360.ui.livestream

// objek singleton buat nyimpen state streaming secara global
// ini dipake sama MapViewModel dan LivestreamActivity biar keduanya konsisten
// kalau LivestreamActivity aktif, MapViewModel juga ikutan broadcast isStreaming = true
object StreamingState {
    @Volatile var isStreaming = false
    @Volatile var channelName = ""
}
