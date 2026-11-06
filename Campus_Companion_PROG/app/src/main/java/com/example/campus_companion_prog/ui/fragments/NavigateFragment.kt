package com.example.campus_companion_prog.ui.fragments

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.addTextChangedListener
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campus_companion_prog.R
import com.example.campus_companion_prog.BuildConfig
import com.example.campus_companion_prog.api.CampusLocation
import com.example.campus_companion_prog.data.CampusRepository
import com.example.campus_companion_prog.data.DeviceLocationProvider
import com.example.campus_companion_prog.databinding.FragmentNavigateBinding
import com.example.campus_companion_prog.domain.WeatherRules
import com.example.campus_companion_prog.ui.activities.LocationDetailActivity
import com.example.campus_companion_prog.ui.adapters.LocationAdapter
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import kotlinx.coroutines.launch

class NavigateFragment : Fragment() {

    private var _binding: FragmentNavigateBinding? = null
    private val binding get() = _binding!!

    private val repository = CampusRepository()
    private lateinit var adapter: LocationAdapter

    private var allLocations: List<CampusLocation> = emptyList()
    private var statusById: Map<String, String> = emptyMap()
    private var weatherCondition: String = "CLEAR"
    private var categoryFilter: CategoryFilter = CategoryFilter.ALL
    private var searchQuery: String = ""
    private var mapView: MapView? = null
    private var campusMap: GoogleMap? = null
    private var mapHasInitialCamera = false
    private val mapMarkerIcons = mutableMapOf<Int, BitmapDescriptor>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNavigateBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        mapView = binding.campusMap
        mapView?.onCreate(savedInstanceState)
        val mapsKeyConfigured = BuildConfig.MAPS_API_KEY.isNotBlank()
        binding.tvMapSetupHint.visibility = if (mapsKeyConfigured) View.GONE else View.VISIBLE
        if (mapsKeyConfigured) {
            mapView?.getMapAsync { map ->
                campusMap = map
                map.uiSettings.isMapToolbarEnabled = false
                map.uiSettings.isZoomControlsEnabled = true
                map.uiSettings.isCompassEnabled = false
                map.moveCamera(
                    CameraUpdateFactory.newLatLngZoom(DEFAULT_CAMPUS_CENTER, DEFAULT_CAMPUS_ZOOM)
                )
                map.setOnInfoWindowClickListener { marker ->
                    (marker.tag as? String)?.let(::openLocationDetails)
                }
                renderMapMarkers()
            }
        }

        adapter = LocationAdapter { location ->
            openLocationDetails(location.id)
        }
        binding.rvLocations.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLocations.isNestedScrollingEnabled = false
        binding.rvLocations.adapter = adapter

        setupSearchFilter()
        setupCategoryToggle()
        loadLocationsWithWeather()
    }

    private fun loadLocationsWithWeather() {
        viewLifecycleOwner.lifecycleScope.launch {
            val coords = DeviceLocationProvider(requireContext()).currentCoordinates()
            val weatherResult = repository.getWeatherRecommendation(coords?.latitude, coords?.longitude)
            val locationsResult = repository.getLocations()

            locationsResult.onFailure { error ->
                Toast.makeText(requireContext(), error.message ?: getString(R.string.could_not_load), Toast.LENGTH_LONG).show()
                return@launch
            }

            allLocations = locationsResult.getOrThrow().orEmpty()

            weatherResult.onSuccess { weather ->
                weatherCondition = weather.condition.orEmpty().ifBlank { "CLEAR" }
                statusById = weather.allLocationsWithStatus.orEmpty().associate {
                    it.location.id to it.status
                }
                if (statusById.isEmpty()) {
                    // Fallback: compute locally with Riba's rules
                    statusById = allLocations.associate { it.id to WeatherRules.locationStatus(it, weather.condition.orEmpty()) }
                }
                binding.tvMapPlaceholder.text =
                    "${getString(R.string.smart_markers)} • ${WeatherRules.localizedCondition(requireContext(), weather.condition.orEmpty())}"
                Log.i(TAG, "Weather=${weather.condition} markers=${statusById.size}")
            }.onFailure {
                statusById = allLocations.associate { it.id to WeatherRules.locationStatus(it, weatherCondition) }
            }

            applyFilters()
        }
    }

    private fun setupSearchFilter() {
        binding.etSearchLocations.addTextChangedListener { text ->
            searchQuery = text?.toString()?.trim().orEmpty()
            applyFilters()
        }
    }

    private fun setupCategoryToggle() {
        binding.btnFilterAll.setOnClickListener {
            categoryFilter = CategoryFilter.ALL
            applyFilters()
        }
        binding.btnFilterStudy.setOnClickListener {
            categoryFilter = CategoryFilter.STUDY
            applyFilters()
        }
        binding.btnFilterChill.setOnClickListener {
            categoryFilter = CategoryFilter.CHILL
            applyFilters()
        }
    }

    private fun applyFilters() {
        val filtered = allLocations.filter { location ->
            val matchesCategory = when (categoryFilter) {
                CategoryFilter.ALL -> true
                CategoryFilter.STUDY -> location.category in STUDY_CATEGORIES
                CategoryFilter.CHILL -> location.category == "CHILL_SPOT"
            }
            val matchesSearch = searchQuery.isBlank() ||
                location.name.contains(searchQuery, ignoreCase = true) ||
                location.description.contains(searchQuery, ignoreCase = true) ||
                location.category.contains(searchQuery, ignoreCase = true)
            matchesCategory && matchesSearch
        }
        adapter.submitList(
            filtered.map { loc ->
                LocationAdapter.Row(
                    location = loc,
                    weatherStatus = statusById[loc.id] ?: WeatherRules.locationStatus(loc, weatherCondition)
                )
            }
        )
        renderMapMarkers(filtered)
    }

    private fun renderMapMarkers(locations: List<CampusLocation> = filteredLocations()) {
        val map = campusMap ?: return
        val validLocations = locations.filter {
            it.latitude.isFinite() && it.longitude.isFinite() &&
                it.latitude in -90.0..90.0 && it.longitude in -180.0..180.0
        }
        map.clear()
        for (location in validLocations) {
            val status = statusById[location.id]
                ?: WeatherRules.locationStatus(location, weatherCondition)
            val markerColor = WeatherRules.markerColor(status)
            val markerIcon = mapMarkerIcons.getOrPut(markerColor) { circleMarker(markerColor) }
            map.addMarker(
                MarkerOptions()
                    .position(LatLng(location.latitude, location.longitude))
                    .title(location.name)
                    .snippet(WeatherRules.localizedMarkerLabel(requireContext(), status))
                    .icon(markerIcon)
            )?.tag = location.id
        }
        if (!mapHasInitialCamera && validLocations.isNotEmpty()) {
            val center = LatLng(
                validLocations.map { it.latitude }.average(),
                validLocations.map { it.longitude }.average()
            )
            map.moveCamera(CameraUpdateFactory.newLatLngZoom(center, 15f))
            mapHasInitialCamera = true
        }
    }

    private fun circleMarker(color: Int): BitmapDescriptor {
        val density = resources.displayMetrics.density
        val diameter = (18 * density).toInt().coerceAtLeast(18)
        val bitmap = Bitmap.createBitmap(diameter, diameter, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawCircle(
            diameter / 2f,
            diameter / 2f,
            diameter * 0.38f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = color
                style = Paint.Style.FILL
            }
        )
        return BitmapDescriptorFactory.fromBitmap(bitmap)
    }

    private fun filteredLocations(): List<CampusLocation> = allLocations.filter { location ->
        val matchesCategory = when (categoryFilter) {
            CategoryFilter.ALL -> true
            CategoryFilter.STUDY -> location.category in STUDY_CATEGORIES
            CategoryFilter.CHILL -> location.category == "CHILL_SPOT"
        }
        val matchesSearch = searchQuery.isBlank() ||
            location.name.contains(searchQuery, ignoreCase = true) ||
            location.description.contains(searchQuery, ignoreCase = true) ||
            location.category.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesSearch
    }

    private fun openLocationDetails(locationId: String) {
        startActivity(
            Intent(requireContext(), LocationDetailActivity::class.java).apply {
                putExtra(LocationDetailActivity.EXTRA_LOCATION_ID, locationId)
            }
        )
    }

    override fun onDestroyView() {
        mapView?.onDestroy()
        mapView = null
        campusMap = null
        mapMarkerIcons.clear()
        super.onDestroyView()
        _binding = null
    }

    override fun onStart() {
        super.onStart()
        mapView?.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView?.onResume()
    }

    override fun onPause() {
        mapView?.onPause()
        super.onPause()
    }

    override fun onStop() {
        mapView?.onStop()
        super.onStop()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView?.onLowMemory()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        mapView?.onSaveInstanceState(outState)
    }

    private enum class CategoryFilter { ALL, STUDY, CHILL }

    companion object {
        private const val TAG = "NavigateFragment"
        private val DEFAULT_CAMPUS_CENTER = LatLng(-29.8593, 31.0222)
        private const val DEFAULT_CAMPUS_ZOOM = 15.5f
        private val STUDY_CATEGORIES = setOf("STUDY_SPACE", "LIBRARY", "LAB", "LECTURE_VENUE")
    }
}
