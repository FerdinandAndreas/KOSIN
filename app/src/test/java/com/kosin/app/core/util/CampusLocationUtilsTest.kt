package com.kosin.app.core.util

import com.kosin.app.data.remote.dto.KosUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CampusLocationUtilsTest {

    private fun sampleKos(
        id: String = "kos-test",
        name: String = "Kos Contoh",
        address: String = "Jl. Contoh No. 1, Madiun",
        latitude: Double = -7.6298,
        longitude: Double = 111.5239
    ) = KosUiModel(
        id = id,
        name = name,
        propertyType = "putra",
        district = "Taman",
        address = address,
        latitude = latitude,
        longitude = longitude,
        priceIdr = 900_000,
        imageUrl = "",
        availableRooms = 2
    )

    @Test
    fun `registry contains all 7 requested Madiun campuses with distinct valid coordinates`() {
        assertEquals(7, CampusLocationUtils.CAMPUSES.size)
        val ids = CampusLocationUtils.CAMPUSES.map { it.id }.toSet()
        assertEquals(
            setOf("unipma", "pnm", "pnm_kampus2", "unmer", "bhm", "ukwms", "ummad"),
            ids
        )
        CampusLocationUtils.CAMPUSES.forEach { campus ->
            assertTrue("Koordinat ${campus.id} harus di wilayah Madiun", campus.latitude in -7.8..-7.5)
            assertTrue("Longitude ${campus.id} harus di wilayah Madiun", campus.longitude in 111.4..111.7)
            assertTrue(campus.address.isNotBlank())
        }
    }

    @Test
    fun `pinned GPS coordinates strictly respect meter radius and distinguish Serayu vs Setia Budi`() {
        val kosNearUnipma = sampleKos(
            id = "kos-unipma",
            name = "Kos Setia Budi",
            address = "Jl. Setia Budi No. 90, Kanigoro, Kartoharjo, Madiun",
            latitude = -7.634500,
            longitude = 111.542200
        )

        val tightMatch = CampusLocationUtils.findNearestCampusMatch(
            kos = kosNearUnipma,
            targetCampusIds = setOf("unipma"),
            maxRadiusMeters = 200
        )
        assertNotNull(tightMatch)
        assertEquals("unipma", tightMatch!!.campus.id)
        assertTrue(tightMatch.distanceMeters in 1..200)
        assertEquals(
            "Dekat Universitas PGRI Madiun • ${tightMatch.distanceMeters} m",
            CampusLocationUtils.formatProximityLabel(tightMatch)
        )

        val tooTightMatch = CampusLocationUtils.findNearestCampusMatch(
            kos = kosNearUnipma,
            targetCampusIds = setOf("unipma"),
            maxRadiusMeters = 10
        )
        assertNull(tooTightMatch)

        // Tidak boleh cocok jika filter dipilih hanya PNM Jl. Serayu dalam radius 500 m
        val wrongCampusMatch = CampusLocationUtils.findNearestCampusMatch(
            kos = kosNearUnipma,
            targetCampusIds = setOf("pnm"),
            maxRadiusMeters = 500
        )
        assertNull(wrongCampusMatch)
    }

    @Test
    fun `multi-campus selection picks closest among selected campuses`() {
        val kosNearUkwms = sampleKos(
            id = "kos-manggis",
            name = "Kos Kejuron Asri",
            address = "Jl. Manggis No. 20, Kejuron, Taman",
            latitude = -7.637100,
            longitude = 111.528100
        )

        val multiMatch = CampusLocationUtils.findNearestCampusMatch(
            kos = kosNearUkwms,
            targetCampusIds = setOf("unipma", "ukwms", "ummad"),
            maxRadiusMeters = 500
        )
        assertNotNull(multiMatch)
        assertEquals("ukwms", multiMatch!!.campus.id)
    }

    @Test
    fun `serayu tie-break respects explicit campus name when PNM and UNMER are adjacent`() {
        val kosMentioningUnmer = sampleKos(
            id = "kos-unmer",
            name = "Kos Putra Dekat UNMER",
            address = "Jl. Serayu No. 81, Pandean, Taman",
            latitude = -7.647800,
            longitude = 111.526500
        )

        val match = CampusLocationUtils.findNearestCampusMatch(
            kos = kosMentioningUnmer,
            targetCampusIds = emptySet(),
            maxRadiusMeters = 300
        )
        assertNotNull(match)
        assertEquals("unmer", match!!.campus.id)
    }

    @Test
    fun `unpinned default coordinates fall back cleanly to campus street keywords`() {
        val unpinnedSetiaBudiKos = sampleKos(
            id = "kos-unpinned",
            name = "Kos Kanigoro",
            address = "Jl. Setia Budi No. 40, Madiun",
            latitude = CampusLocationUtils.DEFAULT_CITY_LAT,
            longitude = CampusLocationUtils.DEFAULT_CITY_LNG
        )

        val match500 = CampusLocationUtils.findNearestCampusMatch(
            kos = unpinnedSetiaBudiKos,
            targetCampusIds = setOf("unipma"),
            maxRadiusMeters = 500
        )
        assertNotNull(match500)
        assertEquals("unipma", match500!!.campus.id)
        assertTrue(match500.isEstimatedFromAddress)
        assertEquals("Dekat Universitas PGRI Madiun", CampusLocationUtils.formatProximityLabel(match500))

        // Jika radius diperketat di bawah estimasi jalan (mis. 100 m), tetap tersaring keluar
        val tooTightUnpinned = CampusLocationUtils.findNearestCampusMatch(
            kos = unpinnedSetiaBudiKos,
            targetCampusIds = setOf("unipma"),
            maxRadiusMeters = 100
        )
        assertNull(tooTightUnpinned)
    }
}
