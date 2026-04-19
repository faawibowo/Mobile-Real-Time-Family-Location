package com.yourapp.nimons360.ui.map

import android.Manifest
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.yourapp.nimons360.MainActivity
import com.yourapp.nimons360.R
import com.yourapp.nimons360.data.local.FavoriteLocation
import com.yourapp.nimons360.data.model.MemberPresencePayload
import com.yourapp.nimons360.databinding.FragmentMapBinding
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.MapEventsOverlay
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

    private val favoriteMarkers = mutableMapOf<Int, Marker>()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onPermissionResult(granted)
        if (granted) {
            setupUserMarker()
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

        // tap anywhere on the map to dismiss the info card
        binding.mapView.setOnClickListener { hideInfoCard() }
        binding.btnCloseInfoCard.setOnClickListener { hideInfoCard() }

        // connect WebSocket and start receiving other members' locations
        viewModel.connect()

        // observe members list and update their markers on the map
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

        setupLongPressListener()

        viewModel.loadFavoriteLocations()
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.favoriteLocations.collect { locations ->
                updateFavoriteMarkers(locations)
            }
        }

        binding.fabFavorite.setOnClickListener {
            showFavoriteListDialog()
        }

        // runs permission launcher once screen first appears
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
                Marker(binding.mapView).also { m ->
                    m.icon = buildInitialsMarker(member.fullName)
                    m.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    binding.mapView.overlays.add(m)
                }
            }
            marker.position = point
            marker.rotation = member.rotation
            // tapping a member's pin shows their info card at the bottom
            marker.setOnMarkerClickListener { _, _ ->
                showInfoCard(member)
                true
            }
        }

        binding.mapView.invalidate() // redraw map with updated markers
    }

    // builds a circular bitmap marker with the member's initials
    private fun buildInitialsMarker(fullName: String): BitmapDrawable {
        val size = resources.getDimensionPixelSize(R.dimen.marker_size) // 48dp
        val bitmap = Bitmap.createBitmap(size, size + size / 4, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF6F00")
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = size * 0.06f
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = size * 0.38f
            textAlign = Paint.Align.CENTER
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val tailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF6F00")
            style = Paint.Style.FILL
        }

        val cx = size / 2f
        val cy = size / 2f
        val radius = size / 2f - strokePaint.strokeWidth

        // circle body
        canvas.drawCircle(cx, cy, radius, circlePaint)
        canvas.drawCircle(cx, cy, radius, strokePaint)

        // small downward triangle as a "pin tail"
        val tailPath = android.graphics.Path().apply {
            moveTo(cx - size * 0.12f, cy + radius - 2f)
            lineTo(cx + size * 0.12f, cy + radius - 2f)
            lineTo(cx, size.toFloat() + size / 4f)
            close()
        }
        canvas.drawPath(tailPath, tailPaint)

        // initials (up to 2 letters)
        val initials = fullName.trim().split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it[0].uppercaseChar().toString() }
        canvas.drawText(initials, cx, cy - (textPaint.ascent() + textPaint.descent()) / 2f, textPaint)

        return BitmapDrawable(resources, bitmap)
    }

    // shows the info card at the bottom with the tapped member's details
    private fun showInfoCard(member: MemberPresencePayload) {
        binding.memberName.text = member.fullName
        binding.memberEmail.text = member.email
        binding.memberLocation.text = "Lat: %.4f, Lon: %.4f".format(member.latitude, member.longitude)
        binding.memberBattery.text = "Battery: ${member.batteryLevel}%"
        binding.memberInternet.text = "Internet: ${member.internetStatus}"
        binding.memberInfoCard.visibility = View.VISIBLE
    }

    // hides the info card (e.g. when user taps elsewhere on the map)
    private fun hideInfoCard() {
        binding.memberInfoCard.visibility = View.GONE
    }

    // favorite locations
    private fun setupLongPressListener() {
        val receiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(p: GeoPoint?) = false
            override fun longPressHelper(p: GeoPoint?): Boolean {
                p ?: return false
                showAddFavoriteDialog(p.latitude, p.longitude)
                return true
            }
        }
        binding.mapView.overlays.add(0, MapEventsOverlay(receiver))
    }

    private fun showAddFavoriteDialog(lat: Double, lng: Double) {
        val dialog = Dialog(requireContext())
        dialog.setContentView(R.layout.dialog_add_favorite)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.88).toInt(),
            WindowManager.LayoutParams.WRAP_CONTENT
        )

        val tvCoords  = dialog.findViewById<android.widget.TextView>(R.id.tvCoordinates)
        val tilLabel  = dialog.findViewById<TextInputLayout>(R.id.tilLabel)
        val etLabel   = dialog.findViewById<TextInputEditText>(R.id.etLabel)
        val btnCancel = dialog.findViewById<MaterialButton>(R.id.btnCancelFavorite)
        val btnSave   = dialog.findViewById<MaterialButton>(R.id.btnSaveFavorite)

        tvCoords.text = "%.5f, %.5f".format(lat, lng)

        btnCancel.setOnClickListener { dialog.dismiss() }
        btnSave.setOnClickListener {
            val label = etLabel.text?.toString()?.trim() ?: ""
            if (label.isEmpty()) {
                tilLabel.error = "Nama lokasi tidak boleh kosong"
                return@setOnClickListener
            }
            tilLabel.error = null
            viewModel.addFavoriteLocation(label, lat, lng)
            Toast.makeText(requireContext(), "\"$label\" disimpan sebagai favorit!", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateFavoriteMarkers(locations: List<FavoriteLocation>) {
        val currentIds = locations.map { it.id }.toSet()
        favoriteMarkers.keys.filter { it !in currentIds }.forEach { id ->
            binding.mapView.overlays.remove(favoriteMarkers[id])
            favoriteMarkers.remove(id)
        }

        locations.forEach { loc ->
            if (loc.id !in favoriteMarkers) {
                val marker = Marker(binding.mapView).apply {
                    position = GeoPoint(loc.latitude, loc.longitude)
                    title    = loc.label
                    icon     = buildStarMarker(loc.label)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    setOnMarkerClickListener { _, _ ->
                        showDeleteFavoriteDialog(loc)
                        true
                    }
                }
                binding.mapView.overlays.add(marker)
                favoriteMarkers[loc.id] = marker
            }
        }

        binding.mapView.invalidate()
    }

    private fun buildStarMarker(label: String): BitmapDrawable {
        val size   = 120
        val bitmap = Bitmap.createBitmap(size, size + 20, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFC107")
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = size * 0.07f
        }
        val tailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FFC107")
            style = Paint.Style.FILL
        }
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize  = size * 0.45f
        }

        val cx     = size / 2f
        val cy     = size / 2f
        val radius = size / 2f - strokePaint.strokeWidth

        canvas.drawCircle(cx, cy, radius, circlePaint)
        canvas.drawCircle(cx, cy, radius, strokePaint)

        val tailPath = android.graphics.Path().apply {
            moveTo(cx - size * 0.1f, cy + radius - 2f)
            lineTo(cx + size * 0.1f, cy + radius - 2f)
            lineTo(cx, size.toFloat() + 18f)
            close()
        }
        canvas.drawPath(tailPath, tailPaint)

        canvas.drawText("★", cx, cy - (starPaint.ascent() + starPaint.descent()) / 2f, starPaint)

        return BitmapDrawable(resources, bitmap)
    }

    private fun showDeleteFavoriteDialog(location: FavoriteLocation) {
        AlertDialog.Builder(requireContext())
            .setTitle(location.label)
            .setMessage("Hapus lokasi favorit ini dari peta?")
            .setPositiveButton("Hapus") { _, _ ->
                viewModel.removeFavoriteLocation(location)
                Toast.makeText(requireContext(), "Lokasi dihapus", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun showFavoriteListDialog() {
        val locations = viewModel.favoriteLocations.value
        if (locations.isEmpty()) {
            Toast.makeText(
                requireContext(),
                "Belum ada lokasi favorit. Long press peta untuk menambahkan.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val items = locations
            .map { "⭐ ${it.label}\n   %.5f, %.5f".format(it.latitude, it.longitude) }
            .toTypedArray()

        AlertDialog.Builder(requireContext())
            .setTitle("Lokasi Favorit")
            .setItems(items) { _, index ->
                val loc   = locations[index]
                val point = GeoPoint(loc.latitude, loc.longitude)
                binding.mapView.controller.animateTo(point)
                binding.mapView.controller.setZoom(17.0)
            }
            .setNegativeButton("Tutup", null)
            .show()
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
        _binding = null
    }
}