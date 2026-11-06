package com.example.campus_companion_prog.ui.activities

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.example.campus_companion_prog.R
import com.example.campus_companion_prog.api.EventOrOpportunity
import com.example.campus_companion_prog.data.CampusRepository
import com.example.campus_companion_prog.data.FavouriteOfflineRepository
import com.example.campus_companion_prog.databinding.ActivityEventDetailBinding
import com.example.campus_companion_prog.ui.CampusImages
import kotlinx.coroutines.launch

class EventDetailActivity : LocalizedActivity() {

    private lateinit var binding: ActivityEventDetailBinding
    private val repository = CampusRepository()
    private var currentEvent: EventOrOpportunity? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEventDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnBack.setOnClickListener { finish() }

        binding.btnBookmark.setOnClickListener {
            val event = currentEvent ?: return@setOnClickListener
            lifecycleScope.launch {
                FavouriteOfflineRepository(this@EventDetailActivity)
                    .saveFavourite("EVENT", event.id)
                    .onSuccess {
                        Toast.makeText(this@EventDetailActivity, getString(R.string.saved_to_items), Toast.LENGTH_SHORT).show()
                    }
                    .onFailure { error ->
                        Toast.makeText(
                            this@EventDetailActivity,
                            error.message ?: getString(R.string.could_not_save),
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }
        }

        val eventId = intent.getStringExtra(EXTRA_EVENT_ID)
        if (eventId.isNullOrBlank()) {
            Toast.makeText(this, getString(R.string.could_not_load), Toast.LENGTH_LONG).show()
            finish()
            return
        }
        loadEvent(eventId)
    }

    private fun loadEvent(id: String) {
        lifecycleScope.launch {
            repository.getEvent(id)
                .onSuccess { event ->
                    Log.i(TAG, "Loaded event ${event.title}")
                    currentEvent = event
                    populateEventDetails(event)
                    configureActionButton(event)
                }
                .onFailure { error ->
                    Toast.makeText(
                        this@EventDetailActivity,
                        error.message ?: getString(R.string.could_not_load),
                        Toast.LENGTH_LONG
                    ).show()
                    finish()
                }
        }
    }

    private fun populateEventDetails(event: EventOrOpportunity) {
        binding.ivEventHero.setImageResource(CampusImages.forEvent(event))
        binding.tvTag.text = event.type.replace('_', ' ')
        binding.tvTitle.text = event.title
        binding.tvOrganisation.text = event.organiser
        binding.tvDeadline.text = event.endDateTime?.take(10)
            ?: event.startDateTime.take(10)
        binding.tvValue.text = if (event.isOutdoor) {
            getString(R.string.marker_outdoor)
        } else {
            getString(R.string.indoor_online)
        }
        binding.tvEligibility.text = event.tags.orEmpty().joinToString(", ")
            .ifBlank { getString(R.string.open_to_all) }
        binding.tvAbout.text = event.description
    }

    private fun configureActionButton(event: EventOrOpportunity) {
        val url = usableExternalUrl(event.externalUrl)
        val locationId = event.locationId?.trim().orEmpty()
        val isOpportunity = event.type == "BURSARY" || event.type == "INTERNSHIP"

        // Campus events stay in-app (venue). Only real bursary/internship links leave the app.
        when {
            isOpportunity && url != null -> {
                binding.btnApplyNow.isEnabled = true
                binding.btnApplyNow.text = getString(R.string.apply_now)
                binding.btnApplyNow.setOnClickListener { openExternalUrl(url) }
            }
            locationId.isNotEmpty() -> {
                binding.btnApplyNow.isEnabled = true
                binding.btnApplyNow.text = getString(R.string.view_venue)
                binding.btnApplyNow.setOnClickListener { openVenue(locationId) }
            }
            url != null -> {
                binding.btnApplyNow.isEnabled = true
                binding.btnApplyNow.text = getString(R.string.view_details)
                binding.btnApplyNow.setOnClickListener { openExternalUrl(url) }
            }
            else -> {
                binding.btnApplyNow.isEnabled = true
                binding.btnApplyNow.text = if (isOpportunity) {
                    getString(R.string.apply_now)
                } else {
                    getString(R.string.view_venue)
                }
                binding.btnApplyNow.setOnClickListener {
                    Toast.makeText(this, getString(R.string.no_venue_or_link), Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun openVenue(locationId: String) {
        startActivity(
            Intent(this, LocationDetailActivity::class.java).apply {
                putExtra(LocationDetailActivity.EXTRA_LOCATION_ID, locationId)
            }
        )
    }

    /** Reject placeholder demo hosts so campus events never dump users on example.edu. */
    private fun usableExternalUrl(raw: String?): String? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        val host = try {
            Uri.parse(
                when {
                    value.startsWith("http://", ignoreCase = true) -> value
                    value.startsWith("https://", ignoreCase = true) -> value
                    else -> "https://$value"
                }
            ).host?.lowercase().orEmpty()
        } catch (_: Exception) {
            return null
        }
        if (host.isEmpty()) return null
        if (host == "example.com" || host == "example.edu" || host == "example.org" ||
            host.endsWith(".example.com") || host.endsWith(".example.edu") || host.endsWith(".example.org")
        ) {
            return null
        }
        return value
    }

    private fun openExternalUrl(rawUrl: String) {
        val normalized = when {
            rawUrl.startsWith("http://", ignoreCase = true) -> rawUrl
            rawUrl.startsWith("https://", ignoreCase = true) -> rawUrl
            else -> "https://$rawUrl"
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, getString(R.string.no_external_link), Toast.LENGTH_LONG).show()
        }
    }

    companion object {
        const val EXTRA_EVENT_ID = "EVENT_ID"
        private const val TAG = "EventDetailActivity"
    }
}
