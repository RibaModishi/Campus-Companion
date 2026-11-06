package com.example.campus_companion_prog.ui.fragments

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campus_companion_prog.R
import com.example.campus_companion_prog.api.WeatherRecommendation
import com.example.campus_companion_prog.data.AuthRepository
import com.example.campus_companion_prog.data.CampusRepository
import com.example.campus_companion_prog.data.DeviceLocationProvider
import com.example.campus_companion_prog.databinding.FragmentHomeBinding
import com.example.campus_companion_prog.domain.WeatherRules
import com.example.campus_companion_prog.ui.activities.EventDetailActivity
import com.example.campus_companion_prog.ui.activities.LocationDetailActivity
import com.example.campus_companion_prog.ui.activities.MainActivity
import com.example.campus_companion_prog.ui.adapters.EventAdapter
import com.example.campus_companion_prog.ui.adapters.LocationAdapter
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import java.util.Calendar

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val authRepository = AuthRepository()
    private val campusRepository = CampusRepository()
    private lateinit var locationProvider: DeviceLocationProvider

    private lateinit var spacesAdapter: LocationAdapter
    private lateinit var opportunitiesAdapter: EventAdapter

    private val requestLocationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!granted) {
            Toast.makeText(
                requireContext(),
                getString(R.string.weather_location_denied),
                Toast.LENGTH_LONG
            ).show()
        }
        loadDashboard()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        locationProvider = DeviceLocationProvider(requireContext())

        binding.tvGreeting.text = getDynamicGreeting()
        binding.tvUserName.text =
            authRepository.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: getString(R.string.student)
        loadProfileName()

        spacesAdapter = LocationAdapter { location ->
            startActivity(
                Intent(requireContext(), LocationDetailActivity::class.java).apply {
                    putExtra(LocationDetailActivity.EXTRA_LOCATION_ID, location.id)
                }
            )
        }
        opportunitiesAdapter = EventAdapter { event ->
            startActivity(
                Intent(requireContext(), EventDetailActivity::class.java).apply {
                    putExtra(EventDetailActivity.EXTRA_EVENT_ID, event.id)
                }
            )
        }

        binding.rvNearbySpaces.layoutManager =
            LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvNearbySpaces.adapter = spacesAdapter
        binding.rvOpportunities.layoutManager = LinearLayoutManager(requireContext())
        binding.rvOpportunities.isNestedScrollingEnabled = false
        binding.rvOpportunities.adapter = opportunitiesAdapter

        binding.btnSeeAllSpaces.setOnClickListener {
            (activity as? MainActivity)?.navigateToTab(R.id.nav_navigate)
        }
        binding.btnSeeAllOpportunities.setOnClickListener {
            (activity as? MainActivity)?.navigateToTab(R.id.nav_events)
        }

        binding.btnCheckWeather.setOnClickListener {
            Toast.makeText(requireContext(), getString(R.string.weather_refreshing), Toast.LENGTH_SHORT).show()
            ensureLocationThenLoad()
        }

        ensureLocationThenLoad()
        refreshSavedCount()
    }

    private fun ensureLocationThenLoad() {
        val fine = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fine || coarse) {
            loadDashboard()
        } else {
            requestLocationPermission.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun loadDashboard() {
        viewLifecycleOwner.lifecycleScope.launch {
            val coords = locationProvider.currentCoordinates()
            if (coords == null && locationProvider.hasPermission()) {
                Toast.makeText(
                    requireContext(),
                    getString(R.string.weather_location_unavailable),
                    Toast.LENGTH_SHORT
                ).show()
            }

            campusRepository.getWeatherRecommendation(coords?.latitude, coords?.longitude)
                .onSuccess { weather ->
                    val locationsWithStatus = weather.allLocationsWithStatus.orEmpty()
                    val recommendedLocations = weather.recommendedLocations.orEmpty()
                    Log.i(
                        TAG,
                        "Weather ${weather.condition} place=${weather.placeName} " +
                            "temp=${weather.temperatureCelsius} lat=${weather.latitude} " +
                            "lon=${weather.longitude} mock=${weather.isMock} " +
                            "recommended=${recommendedLocations.size}"
                    )
                    bindWeatherCard(weather, usedDeviceLocation = coords != null)

                    val statusById = locationsWithStatus.associate {
                        it.location.id to it.status
                    }
                    val recommended = recommendedLocations.ifEmpty {
                        locationsWithStatus
                            .filter { it.status == WeatherRules.STATUS_RECOMMENDED }
                            .map { it.location }
                    }

                    spacesAdapter.submitList(
                        recommended.take(8).map { loc ->
                            LocationAdapter.Row(
                                location = loc,
                                weatherStatus = statusById[loc.id]
                                    ?: WeatherRules.locationStatus(loc, weather.condition.orEmpty())
                            )
                        }
                    )
                    binding.tvOpenSpacesCount.text = recommended.size.toString()

                    campusRepository.getEvents().onSuccess { events ->
                        val safeEvents = events.orEmpty()
                        binding.tvNewEventsCount.text = safeEvents.size.toString()
                        val opportunities = safeEvents.filter {
                            it.type in setOf("BURSARY", "INTERNSHIP", "WORKSHOP", "CAMPUS_EVENT", "SOCIETY_ACTIVITY")
                        }.take(5)
                        opportunitiesAdapter.submitList(
                            opportunities.map { event ->
                                EventAdapter.Row(
                                    event = event,
                                    weatherIndicator = WeatherRules.eventWeatherIndicator(
                                        event,
                                        weather.condition.orEmpty()
                                    )
                                )
                            }
                        )
                    }
                }
                .onFailure { error ->
                    Toast.makeText(
                        requireContext(),
                        error.message ?: getString(R.string.could_not_load),
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
    }

    private fun bindWeatherCard(weather: WeatherRecommendation, usedDeviceLocation: Boolean) {
        val condition = weather.condition.orEmpty().ifBlank { "CLEAR" }
        val conditionLabel = WeatherRules.localizedCondition(requireContext(), condition)
        val description = weather.rawDescription
            ?.takeIf { it.isNotBlank() }
            ?: conditionLabel

        binding.tvWeatherCondition.text = conditionLabel
        binding.tvWeatherDescription.text = description.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase() else it.toString()
        }
        binding.tvWeatherMessage.text = weather.message.orEmpty()

        val place = weather.placeName?.takeIf { it.isNotBlank() }
        binding.tvWeatherSource.text = when {
            weather.isMock -> getString(R.string.weather_mock)
            usedDeviceLocation && place != null -> getString(R.string.weather_near_place, place)
            usedDeviceLocation -> getString(R.string.weather_near_you)
            place != null -> getString(R.string.weather_near_place, place)
            else -> getString(R.string.weather_live)
        }

        binding.tvWeatherTemp.text = weather.temperatureCelsius?.let {
            getString(R.string.weather_temp_format, it.roundToInt())
        } ?: "--°"

        binding.tvWeatherFeelsLike.text = weather.feelsLikeCelsius?.let {
            getString(R.string.weather_feels_format, it.roundToInt())
        } ?: "--"

        binding.tvWeatherHumidity.text = weather.humidityPercent?.let {
            getString(R.string.weather_humidity_format, it)
        } ?: "--"

        binding.tvWeatherWind.text = weather.windSpeedMs?.let {
            getString(R.string.weather_wind_format, it)
        } ?: "--"

        binding.weatherPanel.setBackgroundResource(weatherBackgroundFor(condition))
        binding.ivWeatherIcon.setImageResource(weatherIconFor(condition))
    }

    private fun weatherBackgroundFor(condition: String): Int = when (condition.uppercase()) {
        "RAIN" -> R.drawable.bg_weather_rain
        "HOT" -> R.drawable.bg_weather_hot
        "COLD" -> R.drawable.bg_weather_cold
        "WIND" -> R.drawable.bg_weather_wind
        else -> R.drawable.bg_weather_clear
    }

    private fun weatherIconFor(condition: String): Int = when (condition.uppercase()) {
        "RAIN" -> R.drawable.ic_weather_rain
        "WIND", "COLD" -> R.drawable.ic_weather_cloud
        else -> R.drawable.ic_weather_sun
    }

    private fun refreshSavedCount() {
        viewLifecycleOwner.lifecycleScope.launch {
            campusRepository.getFavourites()
                .onSuccess { favs ->
                    binding.tvSavedItemsCount.text = favs.orEmpty().size.toString()
                }
                .onFailure {
                    // Not signed in or API down — leave placeholder
                }
        }
    }

    private fun loadProfileName() {
        viewLifecycleOwner.lifecycleScope.launch {
            authRepository.getProfile()
                .onSuccess { profile ->
                    binding.tvUserName.text = profile.name
                }
        }
    }

    private fun getDynamicGreeting(): String {
        return when (Calendar.getInstance()[Calendar.HOUR_OF_DAY]) {
            in 5..11 -> getString(R.string.good_morning)
            12 -> getString(R.string.good_noon)
            in 13..17 -> getString(R.string.good_afternoon)
            in 18..22 -> getString(R.string.good_evening)
            else -> getString(R.string.good_night)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private const val TAG = "HomeFragment"
    }
}
