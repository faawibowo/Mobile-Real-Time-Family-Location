package com.yourapp.nimons360.ui.map

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.LocationListener
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yourapp.nimons360.data.model.MemberPresencePayload
import com.yourapp.nimons360.data.model.PresencePayload
import com.yourapp.nimons360.data.websocket.WebSocketClient
import com.yourapp.nimons360.ui.livestream.StreamingState
import com.yourapp.nimons360.utils.TokenManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import com.yourapp.nimons360.data.local.AppDatabase
import com.yourapp.nimons360.data.local.FavoriteLocation

// AndroidViewModel so we can access application context for sensors/location/battery/network
class MapViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val webSocketClient = WebSocketClient()
    private val tokenManager = TokenManager(context)

    // permission state
    private val _locationPermissionGranted = MutableStateFlow(false)
    val locationPermissionGranted: StateFlow<Boolean> = _locationPermissionGranted

    // list of other family members' locations received from server
    private val _members = MutableStateFlow<List<MemberPresencePayload>>(emptyList())
    val members: StateFlow<List<MemberPresencePayload>> = _members

    // current device state to send
    private var currentLat = 0.0
    private var currentLng = 0.0
    private var currentRotation = 0f

    // exposed so MapFragment can update the user's marker
    private val _userLocation = MutableStateFlow<Pair<Double, Double>?>(null)
    val userLocation: StateFlow<Pair<Double, Double>?> = _userLocation

    private val _userRotation = MutableStateFlow(0f)
    val userRotation: StateFlow<Float> = _userRotation

    private var locationManager: LocationManager? = null
    private var sensorManager: SensorManager? = null
    private var sendJob: Job? = null

    // tracks when each member was last seen, to detect offline members (>5s = offline)
    private val memberLastSeen = mutableMapOf<Int, Long>()

    private val db = AppDatabase.getDatabase(application)
    private val favoriteDao = db.favoriteLocationDao()

    private val _favoriteLocations = MutableStateFlow<List<FavoriteLocation>>(emptyList())
    val favoriteLocations: StateFlow<List<FavoriteLocation>> = _favoriteLocations

    fun loadFavoriteLocations() {
        viewModelScope.launch {
            _favoriteLocations.value = favoriteDao.getAll()
        }
    }

    fun addFavoriteLocation(label: String, lat: Double, lng: Double) {
        viewModelScope.launch {
            favoriteDao.insert(FavoriteLocation(label = label, latitude = lat, longitude = lng))
            loadFavoriteLocations()
        }
    }

    fun removeFavoriteLocation(location: FavoriteLocation) {
        viewModelScope.launch {
            favoriteDao.delete(location)
            loadFavoriteLocations()
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _locationPermissionGranted.value = granted
    }

    // open WebSocket connection and start listening for incoming member updates
    fun connect() {
        val token = tokenManager.getToken() ?: return
        webSocketClient.connect(token)

        // collect incoming member presence updates from server
        viewModelScope.launch {
            webSocketClient.messages.collect { incoming ->
                memberLastSeen[incoming.userId] = System.currentTimeMillis() // record when we last heard from them
                val updated = _members.value.toMutableList()
                val index = updated.indexOfFirst { it.userId == incoming.userId }
                if (index >= 0) updated[index] = incoming else updated.add(incoming)
                _members.value = updated
            }
        }

        // every second, remove members we haven't heard from in 5+ seconds (considered offline)
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                val staleIds = memberLastSeen.filter { now - it.value > 5000 }.keys
                if (staleIds.isNotEmpty()) {
                    _members.value = _members.value.filter { it.userId !in staleIds }
                    staleIds.forEach { memberLastSeen.remove(it) }
                }
                delay(1000)
            }
        }
    }

    // start reading GPS + orientation sensor and sending presence every second
    fun startLocationUpdates() {
        locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager

        // register orientation (compass) sensor
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        sensorManager?.registerListener(sensorListener, rotationSensor, SensorManager.SENSOR_DELAY_NORMAL)

        // request GPS updates every 1 second (also NETWORK as fallback for emulator)
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
            try {
                if (locationManager?.isProviderEnabled(provider) == true) {
                    locationManager?.requestLocationUpdates(provider, 1000L, 0f, locationListener)
                }
            } catch (e: SecurityException) {
                // permission not granted
            }
        }

        // send our presence + ping to server every second
        sendJob = viewModelScope.launch {
            while (isActive) {
                sendPresence()
                webSocketClient.sendPing() // keep connection alive
                delay(1000)
            }
        }
    }

    // collect current device data and send to server
    private fun sendPresence() {
        val battery = getBatteryInfo()
        val network = getNetworkStatus()
        val name = tokenManager.getFullName() ?: "Unknown"

        // kalau lagi streaming, ikutin state dari StreamingState supaya
        // presence kita juga nyebarin info stream ke semua family member
        val metadata: Map<String, Any> = if (StreamingState.isStreaming) {
            mapOf("isStreaming" to true, "streamChannel" to StreamingState.channelName)
        } else {
            emptyMap()
        }

        webSocketClient.sendPresence(
            PresencePayload(
                name = name,
                latitude = currentLat,
                longitude = currentLng,
                rotation = currentRotation,
                batteryLevel = battery.first,
                isCharging = battery.second,
                internetStatus = network,
                metadata = metadata
            )
        )
    }

    // updates currentLat/Lng whenever GPS gets a new position
    private val locationListener = LocationListener { location ->
        currentLat = location.latitude
        currentLng = location.longitude
        _userLocation.value = Pair(currentLat, currentLng)
    }

    // updates currentRotation whenever device orientation changes
    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                val rotationMatrix = FloatArray(9)
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                val orientation = FloatArray(3)
                SensorManager.getOrientation(rotationMatrix, orientation)
                // orientation[0] is azimuth (compass heading) in radians, convert to degrees
                currentRotation = Math.toDegrees(orientation[0].toDouble()).toFloat()
                _userRotation.value = currentRotation
            }
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    // reads battery level and charging status from system broadcast
    private fun getBatteryInfo(): Pair<Int, Boolean> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = (level * 100 / scale)
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
        return Pair(batteryPct, isCharging)
    }

    // checks current network type: wifi, mobile, or none
    private fun getNetworkStatus(): String {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val capabilities = cm.getNetworkCapabilities(cm.activeNetwork) ?: return "none"
        return when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "mobile"
            else -> "none"
        }
    }

    fun stopLocationUpdates() {
        locationManager?.removeUpdates(locationListener)
        sensorManager?.unregisterListener(sensorListener)
        sendJob?.cancel()
    }

    // close WebSocket and stop all sensors
    fun disconnect() {
        stopLocationUpdates()
        webSocketClient.disconnect()
    }

    // called when ViewModel is destroyed (e.g. app closed)
    override fun onCleared() {
        super.onCleared()
        disconnect()
    }
}