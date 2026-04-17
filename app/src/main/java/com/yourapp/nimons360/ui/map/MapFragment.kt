package com.yourapp.nimons360.ui.map

import android.Manifest
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.yourapp.nimons360.MainActivity
import com.yourapp.nimons360.data.model.MemberPresencePayload
import com.yourapp.nimons360.databinding.FragmentMapBinding
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

class MapFragment : Fragment() {

    private var _binding: FragmentMapBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MapViewModel by viewModels()
    private var locationOverlay: MyLocationNewOverlay? = null

    // keeps track of other members' markers by userId so we can update instead of re-add
    private val memberMarkers = mutableMapOf<Int, Marker>()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onPermissionResult(granted)
        if (granted) {
            enableLocationOverlay()
            viewModel.startLocationUpdates() // start sending GPS to server once permission granted
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        (requireActivity() as MainActivity).setHeader(title = "Map", isBold = true)

        // osmdroid requires a user agent to download map tiles
        Configuration.getInstance().userAgentValue = requireContext().packageName

        // creates the map UI
        binding.mapView.setTileSource(TileSourceFactory.MAPNIK)
        binding.mapView.setMultiTouchControls(true) // pinch to zoom
        binding.mapView.controller.setZoom(5.0)
        binding.mapView.controller.setCenter(GeoPoint(-2.5, 118.0)) // center on Indonesia

        // connect WebSocket and start receiving other members' locations
        viewModel.connect()

        // observe members list and update their markers on the map
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.members.collect { members ->
                updateMemberMarkers(members)
            }
        }

        // runs permission launcher once screen first appears
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    // adds user position overlay on map if permission's granted
    private fun enableLocationOverlay() {
        locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(requireContext()), binding.mapView)
        locationOverlay!!.enableMyLocation()
        locationOverlay!!.enableFollowLocation() // map camera follows user's position
        binding.mapView.overlays.add(locationOverlay)
        binding.mapView.controller.setZoom(15.0) // zoom in once we know where the user is
        binding.mapView.invalidate() // redraws the map
    }

    // adds or updates a marker for each family member received from server
    private fun updateMemberMarkers(members: List<MemberPresencePayload>) {
        // remove markers for members no longer in the list
        val currentIds = members.map { it.userId }.toSet()
        memberMarkers.keys.filter { it !in currentIds }.forEach { id ->
            binding.mapView.overlays.remove(memberMarkers[id])
            memberMarkers.remove(id)
        }

        // add new marker or update existing one
        members.forEach { member ->
            val point = GeoPoint(member.latitude, member.longitude)
            val marker = memberMarkers.getOrPut(member.userId) {
                Marker(binding.mapView).also { binding.mapView.overlays.add(it) }
            }
            marker.position = point
            marker.title = member.fullName // shown in popup header
            marker.snippet = "Battery: ${member.batteryLevel}% | ${member.internetStatus}" // shown in popup body
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        }

        binding.mapView.invalidate() // redraw map with updated markers
    }

    // activity/fragment listener - pause map tiles when screen goes to background
    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
    }

    // clean up if fragment is destroyed
    override fun onDestroyView() {
        super.onDestroyView()
        viewModel.disconnect() // close WebSocket and stop sensors
        locationOverlay?.disableMyLocation()
        _binding = null
    }
}