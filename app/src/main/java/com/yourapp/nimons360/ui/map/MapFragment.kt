package com.yourapp.nimons360.ui.map

import android.Manifest
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.yourapp.nimons360.MainActivity
import com.yourapp.nimons360.R
import com.yourapp.nimons360.data.model.MemberPresencePayload
import com.yourapp.nimons360.databinding.FragmentMapBinding
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Marker

class MapFragment : Fragment() {

    private var _binding: FragmentMapBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MapViewModel by viewModels()

    // marker for the current user (shows arrow indicating phone orientation)
    private var userMarker: Marker? = null
    private var mapCenteredOnUser = false

    // keeps track of other members' markers by userId so we can update instead of re-add
    private val memberMarkers = mutableMapOf<Int, Marker>()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onPermissionResult(granted)
        if (granted) {
            setupUserMarker()
            viewModel.startLocationUpdates()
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

        Configuration.getInstance().userAgentValue = requireContext().packageName

        binding.mapView.setTileSource(TileSourceFactory.MAPNIK)
        binding.mapView.setMultiTouchControls(true)
        binding.mapView.controller.setZoom(5.0)
        binding.mapView.controller.setCenter(GeoPoint(-2.5, 118.0))

        viewModel.connect()

        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.members.collect { members ->
                updateMemberMarkers(members)
            }
        }

        // update user marker position as GPS updates come in
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.userLocation.collect { location ->
                location ?: return@collect
                val point = GeoPoint(location.first, location.second)
                userMarker?.position = point
                // center map on first fix, then let user pan freely
                if (!mapCenteredOnUser) {
                    binding.mapView.controller.animateTo(point)
                    binding.mapView.controller.setZoom(15.0)
                    mapCenteredOnUser = true
                }
                binding.mapView.invalidate()
            }
        }

        // rotate user marker icon as phone orientation changes
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.userRotation.collect { degrees ->
                userMarker?.rotation = degrees
                binding.mapView.invalidate()
            }
        }

        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    // creates the current user's marker with a directional arrow icon
    private fun setupUserMarker() {
        val marker = Marker(binding.mapView)
        marker.icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_user_arrow)
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        marker.title = "You"

        // apply last known state immediately so the marker shows up after rotation/recreation
        viewModel.userLocation.value?.let { (lat, lng) ->
            val point = GeoPoint(lat, lng)
            marker.position = point
            binding.mapView.controller.animateTo(point)
            binding.mapView.controller.setZoom(15.0)
            mapCenteredOnUser = true
        }
        marker.rotation = viewModel.userRotation.value

        binding.mapView.overlays.add(marker)
        userMarker = marker
        binding.mapView.invalidate()
    }

    // adds or updates a marker for each family member received from server
    private fun updateMemberMarkers(members: List<MemberPresencePayload>) {
        val currentIds = members.map { it.userId }.toSet()
        memberMarkers.keys.filter { it !in currentIds }.forEach { id ->
            binding.mapView.overlays.remove(memberMarkers[id])
            memberMarkers.remove(id)
        }

        members.forEach { member ->
            val point = GeoPoint(member.latitude, member.longitude)
            val marker = memberMarkers.getOrPut(member.userId) {
                Marker(binding.mapView).also { binding.mapView.overlays.add(it) }
            }
            marker.position = point
            marker.rotation = member.rotation
            marker.title = member.fullName
            marker.snippet = "Battery: ${member.batteryLevel}% | ${member.internetStatus}"
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        }

        binding.mapView.invalidate()
    }

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        viewModel.disconnect()
        _binding = null
    }
}
