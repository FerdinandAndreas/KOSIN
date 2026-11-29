package com.kosin.app.core.util

import com.kosin.app.data.remote.dto.KosUiModel

/**
 * Helper terpusat untuk penyaringan dan pengurutan daftar properti kos.
 * Dipakai bersama oleh Katalog, Peta, dan FilterBottomSheet agar konsisten.
 */
object KosFilterUtils {
    const val DEFAULT_MIN_PRICE = 350_000
    const val DEFAULT_MAX_PRICE = 3_500_000

    const val SORT_NEWEST = "Terbaru"
    const val SORT_CHEAPEST = "Termurah"
    const val SORT_EXPENSIVE = "Termahal"
    const val SORT_HIGHEST_RATED = "Rating Tertinggi"

    val sortOptions = listOf(
        SORT_NEWEST,
        SORT_CHEAPEST,
        SORT_EXPENSIVE,
        SORT_HIGHEST_RATED
    )

    fun filterProperties(
        properties: List<KosUiModel>,
        searchQuery: String = "",
        district: String = "Semua",
        propertyType: String = "Semua",
        minPrice: Int = DEFAULT_MIN_PRICE,
        maxPrice: Int = DEFAULT_MAX_PRICE,
        facilities: Set<String> = emptySet(),
        onlyAvailable: Boolean = false
    ): List<KosUiModel> {
        val q = searchQuery.trim().lowercase()
        val effectiveMin = minPrice.coerceAtMost(maxPrice)
        val effectiveMax = maxPrice.coerceAtLeast(minPrice)

        return properties.filter { kos ->
            val matchesQuery = q.isEmpty() ||
                kos.name.lowercase().contains(q) ||
                kos.district.lowercase().contains(q) ||
                kos.address.lowercase().contains(q) ||
                kos.facilities.any { it.lowercase().contains(q) }

            val matchesDistrict = district.equals("Semua", ignoreCase = true) ||
                kos.district.equals(district, ignoreCase = true)

            val matchesType = propertyType.equals("Semua", ignoreCase = true) ||
                kos.propertyType.equals(propertyType, ignoreCase = true)

            val matchesPrice = if (effectiveMax >= DEFAULT_MAX_PRICE) {
                kos.priceIdr >= effectiveMin
            } else {
                kos.priceIdr in effectiveMin..effectiveMax
            }

            val matchesFacilities = FacilityUtils.matchesAll(kos.facilities, facilities)
            val matchesAvailability = !onlyAvailable || kos.availableRooms > 0

            matchesQuery && matchesDistrict && matchesType && matchesPrice && matchesFacilities && matchesAvailability
        }
    }

    fun sortProperties(properties: List<KosUiModel>, sortBy: String): List<KosUiModel> {
        return when (sortBy) {
            SORT_CHEAPEST -> properties.sortedBy { it.priceIdr }
            SORT_EXPENSIVE -> properties.sortedByDescending { it.priceIdr }
            SORT_HIGHEST_RATED -> properties.sortedByDescending { it.rating }
            else -> properties.sortedByDescending { it.createdAt }
        }
    }
}
