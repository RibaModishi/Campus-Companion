package com.example.campus_companion_prog.domain

/**
 * Client-side auth input validation (Riba). Mirrors the spirit of API
 * [com.campuscompanion.api.util.Validation] so bad input fails early with
 * friendly messages instead of crashing activities.
 *
 * References (IIE Harvard):
 * Android Developers. 2024. *Test your app*. [Online].
 * Available at: https://developer.android.com/training/testing
 * [Accessed: 6 November 2026].
 */
object AuthInputValidation {

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateName(name: String): String? = when {
        name.isBlank() -> "Please enter your full name."
        name.trim().length < 2 -> "Name looks too short."
        else -> null
    }

    fun validateCredentials(email: String, password: String): String? = when {
        email.isBlank() -> "Please enter your student email."
        !EMAIL_REGEX.matches(email) -> "Please enter a valid email address."
        password.isBlank() -> "Please enter your password."
        password.length < 6 -> "Password must be at least 6 characters."
        else -> null
    }
}
