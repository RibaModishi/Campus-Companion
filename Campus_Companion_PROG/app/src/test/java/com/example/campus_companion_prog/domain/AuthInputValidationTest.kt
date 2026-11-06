package com.example.campus_companion_prog.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests for client auth validation (Riba).
 *
 * References (IIE Harvard):
 * Android Developers. 2024. *Test your app*. [Online].
 * Available at: https://developer.android.com/training/testing
 * [Accessed: 6 November 2026].
 */
class AuthInputValidationTest {

    @Test
    fun blankNameRejected() {
        assertNotNull(AuthInputValidation.validateName("   "))
    }

    @Test
    fun shortNameRejected() {
        assertNotNull(AuthInputValidation.validateName("A"))
    }

    @Test
    fun validNameAccepted() {
        assertNull(AuthInputValidation.validateName("Orearabetse Riba"))
    }

    @Test
    fun invalidEmailRejected() {
        val message = AuthInputValidation.validateCredentials("not-an-email", "secret12")
        assertNotNull(message)
        assertEquals("Please enter a valid email address.", message)
    }

    @Test
    fun shortPasswordRejected() {
        val message = AuthInputValidation.validateCredentials("student@campus.ac.za", "123")
        assertEquals("Password must be at least 6 characters.", message)
    }

    @Test
    fun validCredentialsAccepted() {
        assertNull(
            AuthInputValidation.validateCredentials("student@campus.ac.za", "secret12")
        )
    }
}
