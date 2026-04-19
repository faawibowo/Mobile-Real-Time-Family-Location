package com.yourapp.nimons360.ui.livestream

// global singleton to keep track of whether we're currently streaming
// both MapViewModel and LivestreamActivity read/write this
// so if the map is also running, it'll pick up the streaming state too
object StreamingState {
    @Volatile var isStreaming = false
    @Volatile var channelName = ""
}
