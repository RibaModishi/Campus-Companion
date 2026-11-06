package com.campuscompanion.api.services

import com.campuscompanion.api.util.BadRequestException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Unit tests for avatar blob validation (Riba).
 */
class AvatarStorageTest {

    @Test
    fun rejectsOversizedPayload() {
        assertFailsWith<BadRequestException> {
            AvatarStorage.validate("image/jpeg", AvatarStorage.MAX_BYTES + 1)
        }
    }

    @Test
    fun rejectsEmptyPayload() {
        assertFailsWith<BadRequestException> {
            AvatarStorage.validate("image/jpeg", 0)
        }
    }

    @Test
    fun rejectsUnsupportedType() {
        assertFailsWith<BadRequestException> {
            AvatarStorage.validate("application/pdf", 100)
        }
    }

    @Test
    fun acceptsJpegPngWebp() {
        AvatarStorage.validate("image/jpeg", 100)
        AvatarStorage.validate("image/png", 100)
        AvatarStorage.validate("image/webp", 100)
    }

    @Test
    fun extensionMapping() {
        assertEquals("png", AvatarStorage.extensionFor("image/png"))
        assertEquals("webp", AvatarStorage.extensionFor("image/webp"))
        assertEquals("jpg", AvatarStorage.extensionFor("image/jpeg"))
        assertTrue(AvatarStorage.relativePublicPath("uid1", "jpg").endsWith("/uid1.jpg"))
    }
}
