package com.yourapp.nimons360.ui.map

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class MapViewModel: ViewModel() {
    private val _locationPermissionGranted = MutableStateFlow(false)
    val locationPermissionGranted: StateFlow<Boolean> = _locationPermissionGranted

    fun onPermissionResult(granted: Boolean) {
        _locationPermissionGranted.value = granted
    }
}