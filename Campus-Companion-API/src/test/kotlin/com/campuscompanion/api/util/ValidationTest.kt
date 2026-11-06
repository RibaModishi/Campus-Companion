package com.campuscompanion.api.util

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertEquals

/**
 * API validation unit tests (Riba ownership).
 *
 * Run: `./gradlew test` from `Campus-Companion-API/`.
 *
 * References (IIE Harvard):
 * Android Developers. 2024. *Test your app*. [Online].
 * Available at: https://developer.android.com/training/testing
 * [Accessed: 6 November 2026].
 */
class ValidationTest {

    @Test
    fun `requireValidEmail accepts a normal email`() {
        Validation.requireValidEmail("student@example.ac.za") // should not throw
    }

    @Test
    fun `requireValidEmail rejects a malformed email`() {
        assertFailsWith<BadRequestException> {
            Validation.requireValidEmail("not-an-email")
        }
    }

    @Test
    fun `requireValidLanguage accepts en zu af`() {
        listOf("en", "zu", "af").forEach { Validation.requireValidLanguage(it) }
    }

    @Test
    fun `requireValidLanguage rejects unsupported codes`() {
        assertFailsWith<BadRequestException> {
            Validation.requireValidLanguage("fr")
        }
    }

    @Test
    fun `requireValidLocationCategory rejects unknown categories`() {
        assertFailsWith<BadRequestException> {
            Validation.requireValidLocationCategory("SWIMMING_POOL")
        }
    }

    @Test
    fun `requireValidCoordinates rejects out-of-range latitude`() {
        assertFailsWith<BadRequestException> {
            Validation.requireValidCoordinates(999.0, 31.0)
        }
    }

    @Test
    fun `requireQuietLevel rejects values outside 1 to 5`() {
        assertFailsWith<BadRequestException> {
            Validation.requireQuietLevel(0)
        }
        assertFailsWith<BadRequestException> {
            Validation.requireQuietLevel(6)
        }
    }
}
