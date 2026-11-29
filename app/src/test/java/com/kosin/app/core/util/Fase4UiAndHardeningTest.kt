package com.kosin.app.core.util

import com.kosin.app.presentation.owner.model.OwnerRegistrationData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Fase4UiAndHardeningTest {

    @Test
    fun `owner registration agreement checkbox defaults to unchecked and propertyType defaults to Campur`() {
        val data = OwnerRegistrationData()
        assertFalse(data.isAgreed)
        assertEquals("Campur", data.propertyType)
        assertTrue(data.district.isNotBlank())
    }

    @Test
    fun `image upload helper calculates power-of-two sample size to prevent OOM on large camera photos`() {
        val sample = ImageUploadHelper.calculateInSampleSize(4032, 3024, 1280, 1280)
        assertEquals(2, sample)

        assertEquals(1, ImageUploadHelper.calculateInSampleSize(800, 600, 1280, 1280))
    }

    @Test
    fun `room status preserves maintenance without inflating availability`() {
        assertEquals(RoomStatusUtils.UI_MAINTENANCE, RoomStatusUtils.toUiStatus("maintenance"))
        assertEquals(RoomStatusUtils.REMOTE_MAINTENANCE, RoomStatusUtils.toRemoteStatus("Perbaikan"))
        assertFalse(RoomStatusUtils.isAvailable("Perbaikan"))
        assertFalse(RoomStatusUtils.isOccupied("Perbaikan"))
        assertTrue(ImageUploadHelper.isShareableImageUrl("https://example.com/kos.jpg"))
        assertFalse(ImageUploadHelper.isShareableImageUrl("content://media/external/images/media/12"))
    }
}
