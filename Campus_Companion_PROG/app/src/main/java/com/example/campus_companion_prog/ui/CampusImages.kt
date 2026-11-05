package com.example.campus_companion_prog.ui

import com.example.campus_companion_prog.R
import com.example.campus_companion_prog.api.CampusLocation
import com.example.campus_companion_prog.api.EventOrOpportunity
import java.util.Locale

/** Local artwork matching the supplied planning mockups until the API serves image URLs. */
object CampusImages {
    fun forLocation(location: CampusLocation): Int {
        val text = "${location.name} ${location.category}".lowercase()
        return when {
            text.contains("cafe") || text.contains("cafeteria") || text.contains("chill") -> R.drawable.campus_cafe
            text.contains("library") || text.contains("study") || text.contains("lab") -> R.drawable.campus_library
            else -> R.drawable.campus_library
        }
    }

    fun forEvent(event: EventOrOpportunity): Int {
        val text = "${event.title} ${event.type} ${event.tags.orEmpty().joinToString(" ")}"
            .lowercase(Locale.ROOT)
        return when {
            listOf("bursary", "scholarship", "funding", "internship", "career")
                .any { keyword -> text.contains(keyword) } -> R.drawable.campus_bursary
            listOf("workshop", "bootcamp", "meetup", "society", "social", "campus event")
                .any { keyword -> text.contains(keyword) } -> R.drawable.campus_workshop
            else -> R.drawable.campus_workshop
        }
    }
}
