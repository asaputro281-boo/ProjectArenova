package com.example.arenova

import com.example.arenova.data.model.UserModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UserModelUnitTest {

    @Test
    fun toMapAndFromMap_preservesSettingsAndPhotoUrl() {
        val original = UserModel(
            uid = "uid-123",
            fullName = "Budi Santoso",
            email = "budi@arenova.id",
            photoUrl = "https://firebasestorage.googleapis.com/avatars/uid-123.jpg",
            isBookingReminderEnabled = false,
            isPromoInfoEnabled = true,
            role = "member",
            arenaPoints = 300,
            totalMatches = 4,
            createdAt = 1700000000000L
        )

        val mapped = original.toMap()
        val restored = UserModel.fromMap(mapped)

        assertEquals(original, restored)
        assertFalse(restored.isBookingReminderEnabled)
        assertTrue(restored.isPromoInfoEnabled)
        assertEquals(original.photoUrl, restored.photoUrl)
    }

    @Test
    fun fromMap_defaultsWhenOptionalFieldsMissing() {
        val restored = UserModel.fromMap(
            mapOf(
                "uid" to "uid-456",
                "fullName" to "Siti",
                "email" to "siti@arenova.id"
            )
        )

        assertEquals("uid-456", restored.uid)
        assertEquals("Siti", restored.fullName)
        assertEquals("siti@arenova.id", restored.email)
        assertEquals("", restored.photoUrl)
        assertTrue(restored.isBookingReminderEnabled)
        assertFalse(restored.isPromoInfoEnabled)
    }
}
