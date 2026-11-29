package com.kosin.app.core.util

import com.kosin.app.data.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomStatsAndStatusTest {

    @Test
    fun `maintenance room status is preserved and never counted as available or occupied`() {
        val rawStatuses = listOf("available", "occupied", "perbaikan", "maintenance", "Tersedia", "Terisi")
        val uiStatuses = rawStatuses.map { RoomStatusUtils.toUiStatus(it) }

        assertEquals(
            listOf("Tersedia", "Terisi", "Perbaikan", "Perbaikan", "Tersedia", "Terisi"),
            uiStatuses
        )
        assertEquals(2, rawStatuses.count { RoomStatusUtils.isAvailable(it) })
        assertEquals(2, rawStatuses.count { RoomStatusUtils.isOccupied(it) })
        assertFalse(RoomStatusUtils.isAvailable("Perbaikan"))
        assertFalse(RoomStatusUtils.isOccupied("Perbaikan"))
        assertEquals("perbaikan", RoomStatusUtils.toRemoteStatus("Perbaikan"))
        assertEquals("occupied", RoomStatusUtils.toRemoteStatus("Terisi"))
        assertEquals("available", RoomStatusUtils.toRemoteStatus("Tersedia"))
    }

    @Test
    fun `user profile occupancy defaults cleanly when not connected to kos`() {
        val freshUser = UserProfile(id = "uid-1", fullName = "Tester", currentKosName = null, currentRoomName = null)
        assertEquals("Belum ada kos yang dihuni", freshUser.displayOccupancy)

        val connectedTenant = freshUser.copy(currentKosName = "[QA TEST] Kos Melati", currentRoomName = "Kamar 01")
        assertEquals("[QA TEST] Kos Melati Kamar 01", connectedTenant.displayOccupancy)
        assertTrue(connectedTenant.displayOccupancy.contains("Kos Melati"))
    }
}
