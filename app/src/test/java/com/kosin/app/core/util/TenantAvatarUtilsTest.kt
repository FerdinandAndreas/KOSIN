package com.kosin.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TenantAvatarUtilsTest {

    @Test
    fun `normalizeRemoteAvatarUrl hanya menerima URL http atau https valid`() {
        assertNull(TenantAvatarUtils.normalizeRemoteAvatarUrl(null))
        assertNull(TenantAvatarUtils.normalizeRemoteAvatarUrl("   "))
        assertNull(TenantAvatarUtils.normalizeRemoteAvatarUrl("content://media/external/images/1"))
        assertNull(TenantAvatarUtils.normalizeRemoteAvatarUrl("file:///storage/emulated/0/pp.jpg"))

        assertEquals(
            "https://i.ibb.co/example/avatar.jpg",
            TenantAvatarUtils.normalizeRemoteAvatarUrl("  https://i.ibb.co/example/avatar.jpg  ")
        )
        assertEquals(
            "http://example.com/avatar.png",
            TenantAvatarUtils.normalizeRemoteAvatarUrl("http://example.com/avatar.png")
        )
    }

    @Test
    fun `resolveTenantAvatarUrl memprioritaskan UID lalu roomId lalu direct lalu nama`() {
        val avatarByUid = mapOf("uid-arinda" to "https://i.ibb.co/uid/arinda.jpg")
        val avatarByRoomId = mapOf("room-01" to "https://i.ibb.co/room/room01.jpg")
        val avatarByName = mapOf("arinda" to "https://i.ibb.co/name/arinda.jpg")

        assertEquals(
            "https://i.ibb.co/uid/arinda.jpg",
            TenantAvatarUtils.resolveTenantAvatarUrl(
                directAvatarUrl = "https://i.ibb.co/direct/old.jpg",
                tenantUid = "uid-arinda",
                roomId = "room-01",
                tenantName = "Arinda",
                avatarByUid = avatarByUid,
                avatarByRoomId = avatarByRoomId,
                avatarByNameLower = avatarByName
            )
        )

        assertEquals(
            "https://i.ibb.co/room/room01.jpg",
            TenantAvatarUtils.resolveTenantAvatarUrl(
                directAvatarUrl = "https://i.ibb.co/direct/old.jpg",
                tenantUid = "uid-lain",
                roomId = "room-01",
                tenantName = "Arinda",
                avatarByUid = avatarByUid,
                avatarByRoomId = avatarByRoomId,
                avatarByNameLower = avatarByName
            )
        )

        assertEquals(
            "https://i.ibb.co/direct/invoice.jpg",
            TenantAvatarUtils.resolveTenantAvatarUrl(
                directAvatarUrl = "https://i.ibb.co/direct/invoice.jpg",
                tenantUid = "",
                roomId = "room-99",
                tenantName = "Arinda",
                avatarByUid = avatarByUid,
                avatarByRoomId = avatarByRoomId,
                avatarByNameLower = avatarByName
            )
        )

        assertEquals(
            "https://i.ibb.co/name/arinda.jpg",
            TenantAvatarUtils.resolveTenantAvatarUrl(
                directAvatarUrl = "content://local-uri/stale",
                tenantUid = "",
                roomId = "",
                tenantName = "  ARINDA ",
                avatarByUid = avatarByUid,
                avatarByRoomId = avatarByRoomId,
                avatarByNameLower = avatarByName
            )
        )

        assertNull(
            TenantAvatarUtils.resolveTenantAvatarUrl(
                directAvatarUrl = null,
                tenantUid = "unknown",
                roomId = "unknown",
                tenantName = "Budi"
            )
        )
    }

    @Test
    fun `matchesTenantContactQuery mencocokkan nama, nomor telepon 08 dan +62, serta kamar`() {
        assertTrue(
            TenantAvatarUtils.matchesTenantContactQuery(
                name = "arinda",
                roomTag = "Kamar 01",
                phoneNumber = "876104546949",
                kosName = "Kos Melati",
                query = ""
            )
        )
        assertTrue(
            TenantAvatarUtils.matchesTenantContactQuery(
                name = "arinda",
                roomTag = "Kamar 01",
                phoneNumber = "876104546949",
                kosName = "Kos Melati",
                query = "ARIN"
            )
        )
        assertTrue(
            TenantAvatarUtils.matchesTenantContactQuery(
                name = "Ranin Denisa",
                roomTag = "Kamar 02",
                phoneNumber = "+6287737141852",
                kosName = "Kos Melati",
                query = "08773714"
            )
        )
        assertTrue(
            TenantAvatarUtils.matchesTenantContactQuery(
                name = "Haki Eko Saputra",
                roomTag = "Kamar 03",
                phoneNumber = "082228456951",
                kosName = "Kos Melati",
                query = "+62822284"
            )
        )
        assertTrue(
            TenantAvatarUtils.matchesTenantContactQuery(
                name = "Ranin Denisa",
                roomTag = "Kamar 02",
                phoneNumber = "+6287737141852",
                kosName = "Kos Melati",
                query = "Kamar 02"
            )
        )
        assertFalse(
            TenantAvatarUtils.matchesTenantContactQuery(
                name = "arinda",
                roomTag = "Kamar 01",
                phoneNumber = "876104546949",
                kosName = "Kos Melati",
                query = "089999999"
            )
        )
    }
}
