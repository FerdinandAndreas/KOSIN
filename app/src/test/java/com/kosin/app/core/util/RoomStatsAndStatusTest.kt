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

    @Test
    fun `effective room price falls back to property price instead of hardcoded 750k`() {
        assertEquals(5_400_000, RoomStatusUtils.resolveEffectiveRoomPrice(5_400_000, 0, 0))
        assertEquals(5_400_000, RoomStatusUtils.resolveEffectiveRoomPrice(0, 5_400_000, 0))
        assertEquals(5_400_000, RoomStatusUtils.resolveEffectiveRoomPrice(0, 0, 5_400_000))
        assertEquals(0, RoomStatusUtils.resolveEffectiveRoomPrice(0, -1, 0))
    }

    @Test
    fun `room membership check rejects deleted or unassigned rooms`() {
        assertTrue(
            RoomStatusUtils.isRoomStillAssignedToTenant(
                exists = true,
                rawStatus = "occupied",
                roomTenantUid = "tenant-1",
                currentUid = "tenant-1"
            )
        )
        assertFalse(
            RoomStatusUtils.isRoomStillAssignedToTenant(
                exists = false,
                rawStatus = "occupied",
                roomTenantUid = "tenant-1",
                currentUid = "tenant-1"
            )
        )
        assertFalse(
            RoomStatusUtils.isRoomStillAssignedToTenant(
                exists = true,
                rawStatus = "available",
                roomTenantUid = "",
                currentUid = "tenant-1"
            )
        )
        assertFalse(
            RoomStatusUtils.isRoomStillAssignedToTenant(
                exists = true,
                rawStatus = "occupied",
                roomTenantUid = "tenant-other",
                currentUid = "tenant-1"
            )
        )
    }

    @Test
    fun `active room invoice scoping ignores old invoices from other or deleted rooms`() {
        assertTrue(RoomStatusUtils.matchesActiveRoomInvoice("kos-1", "kos-1-r02", "kos-1", "kos-1-r02"))
        assertFalse(RoomStatusUtils.matchesActiveRoomInvoice("kos-old", "kos-old-r01", "kos-1", "kos-1-r02"))
        assertFalse(RoomStatusUtils.matchesActiveRoomInvoice("kos-1", "kos-1-r01", "kos-1", "kos-1-r02"))
        assertTrue(RoomStatusUtils.matchesActiveRoomInvoice("kos-1", "", "kos-1", "kos-1-r02"))
    }

    @Test
    fun `pending invoice count includes unpaid and waiting statuses cleanly`() {
        val statuses = listOf("Belum dibayar", "menunggu", "Lunas", "Ditolak", "MENUNGGU", "belum dibayar")
        assertEquals(4, RoomStatusUtils.countPendingInvoices(statuses))
        assertEquals(0, RoomStatusUtils.countPendingInvoices(listOf("Lunas", "Ditolak")))
    }

    @Test
    fun `tenant bill status mapping handles waiting unpaid rejected and settled states`() {
        assertEquals("Menunggu Verifikasi", RoomStatusUtils.toTenantBillStatusLabel("Menunggu"))
        assertEquals("Menunggu Verifikasi", RoomStatusUtils.toTenantBillStatusLabel("menunggu"))
        assertEquals("Belum Dibayar", RoomStatusUtils.toTenantBillStatusLabel("Belum dibayar"))
        assertEquals("Belum Dibayar", RoomStatusUtils.toTenantBillStatusLabel(null))
        assertEquals("Ditolak", RoomStatusUtils.toTenantBillStatusLabel("Ditolak"))
        assertEquals("Lunas", RoomStatusUtils.toTenantBillStatusLabel("Lunas"))
    }

    @Test
    fun `active tenant invoice id selection preserves open invoices and creates new after paid`() {
        assertEquals(
            "inv-open-1",
            RoomStatusUtils.selectActiveTenantInvoiceId("inv-open-1", "Ditolak", "inv-new-2")
        )
        assertEquals(
            "inv-open-2",
            RoomStatusUtils.selectActiveTenantInvoiceId("inv-open-2", "Menunggu", "inv-new-2")
        )
        assertEquals(
            "inv-new-3",
            RoomStatusUtils.selectActiveTenantInvoiceId("inv-paid-1", "Lunas", "inv-new-3")
        )
        assertEquals(
            "inv-new-4",
            RoomStatusUtils.selectActiveTenantInvoiceId(null, null, "inv-new-4")
        )
    }
}
