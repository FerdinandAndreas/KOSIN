package com.kosin.app.core.util

import com.kosin.app.data.remote.dto.KosUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Fase3ValidationAndFilterTest {

    @Test
    fun `phone validator rejects 8-digit local number after +62 and accepts valid Indonesian mobile numbers`() {
        val eightDigits = PhoneValidator.validateIndonesianPhone("+6281234567")
        assertFalse(eightDigits.isValid)

        val nonDigits = PhoneValidator.validateIndonesianPhone("+62812abcd890")
        assertFalse(nonDigits.isValid)

        val nineDigitsLocal = PhoneValidator.validateIndonesianPhone("+62812345678")
        assertTrue(nineDigitsLocal.isValid)
        assertEquals("+62812345678", nineDigitsLocal.normalizedE164)

        val standardZeroPrefix = PhoneValidator.validateIndonesianPhone("0812-3456-7890")
        assertTrue(standardZeroPrefix.isValid)
        assertEquals("+6281234567890", standardZeroPrefix.normalizedE164)
    }

    @Test
    fun `currency utils formats rupiah consistently without deprecated locale artifacts`() {
        assertEquals("Rp 0", CurrencyUtils.formatRupiah(0))
        assertEquals("Rp 750.000", CurrencyUtils.formatRupiah(750_000))
        assertEquals("Rp 3.500.000", CurrencyUtils.formatRupiah(3_500_000))
    }

    @Test
    fun `kos filter utils applies multi criteria filters and newest sorting accurately`() {
        val sample = listOf(
            KosUiModel(
                id = "kos-1",
                name = "Kos Lama Murah",
                propertyType = "putri",
                district = "Kartoharjo",
                address = "Jl. Pahlawan",
                latitude = -7.62,
                longitude = 111.52,
                priceIdr = 650_000,
                imageUrl = "",
                availableRooms = 2,
                facilities = listOf("Wi-Fi", "AC"),
                rating = 4.6f,
                createdAt = 1000L
            ),
            KosUiModel(
                id = "kos-2",
                name = "Kos Melati Baru",
                propertyType = "campur",
                district = "Taman",
                address = "Jl. Serayu",
                latitude = -7.64,
                longitude = 111.53,
                priceIdr = 2_400_000,
                imageUrl = "",
                availableRooms = 1,
                facilities = listOf("WiFi", "Kamar Mandi Dalam"),
                rating = 4.9f,
                createdAt = 5000L
            )
        )

        // Default maxPrice >= 3_500_000 should include > 2 juta kos; facility synonym WiFi Cepat matches Wi-Fi
        val unfilteredWithWifi = KosFilterUtils.filterProperties(
            properties = sample,
            facilities = setOf("WiFi Cepat")
        )
        assertEquals(2, unfilteredWithWifi.size)

        // Campur filter + district Taman + newest sort
        val campurOnly = KosFilterUtils.filterProperties(
            properties = sample,
            district = "Taman",
            propertyType = "Campur"
        )
        assertEquals(listOf("kos-2"), campurOnly.map { it.id })

        val sortedNewest = KosFilterUtils.sortProperties(sample, KosFilterUtils.SORT_NEWEST)
        assertEquals(listOf("kos-2", "kos-1"), sortedNewest.map { it.id })

        val sortedCheapest = KosFilterUtils.sortProperties(sample, KosFilterUtils.SORT_CHEAPEST)
        assertEquals(listOf("kos-1", "kos-2"), sortedCheapest.map { it.id })
    }

    @Test
    fun `whatsapp phone normalizer handles 08 +62 and bare digits`() {
        assertEquals("6281234567890", WhatsAppHelper.normalizePhoneForWa("0812-3456-7890"))
        assertEquals("6281234567890", WhatsAppHelper.normalizePhoneForWa("+62 812 3456 7890"))
        assertEquals("", WhatsAppHelper.normalizePhoneForWa(""))
    }
}
