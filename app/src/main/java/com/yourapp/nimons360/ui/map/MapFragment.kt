package com.yourapp.nimons360.ui.map

import android.Manifest
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.yourapp.nimons360.MainActivity
import com.yourapp.nimons360.databinding.FragmentMapBinding
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

class MapFragment : Fragment() {

    private var _binding: FragmentMapBinding? = null
    private val binding get() = _binding!!
    private val viewModel: MapViewModel by viewModels() // gets (or creates) MapViewModel
    private var locationOverlay: MyLocationNewOverlay? = null // keeps reference so we can disable it on destroy

    // system dialog that asks user for location permission
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true // either fine or coarse is enough
        viewModel.onPermissionResult(granted) // automatic UI update on permission change
        if (granted) enableLocationOverlay() // adds user position overlay on map if permission's granted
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
        locationOverlay?.disableMyLocation()
        _binding = null
    }
}
