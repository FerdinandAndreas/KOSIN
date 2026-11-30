package com.kosin.app.core.util

import com.kosin.app.data.remote.dto.KosUiModel
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class MadiunCampus(
    val id: String,
    val name: String,
    val shortName: String,
    val address: String,
    val district: String,
    val latitude: Double,
    val longitude: Double,
    val streetKeywords: List<String>,
    val areaKeywords: List<String> = emptyList()
)

data class CampusProximityResult(
    val campus: MadiunCampus,
    val distanceMeters: Int,
    val isEstimatedFromAddress: Boolean
)

/**
 * Daftar resmi kampus di Kota Madiun beserta koordinat geografis dan kalkulator radius jarak (meter).
 */
object CampusLocationUtils {

    const val DEFAULT_CITY_LAT = -7.6298
    const val DEFAULT_CITY_LNG = 111.5239

    const val MIN_RADIUS_METERS = 100
    const val MAX_RADIUS_METERS = 3000
    const val DEFAULT_RADIUS_METERS = 1000
    const val PASSIVE_CARD_BADGE_MAX_METERS = 3500

    private const val ESTIMATED_CAMPUS_NAME_METERS = 250
    private const val ESTIMATED_STREET_MATCH_METERS = 350
    private const val ESTIMATED_AREA_MATCH_METERS = 650

    val radiusPresetsMeters: List<Int> = listOf(100, 200, 300, 500, 800, 1000, 1500, 2000, 3000)

    val CAMPUSES: List<MadiunCampus> = listOf(
        MadiunCampus(
            id = "unipma",
            name = "Universitas PGRI Madiun",
            shortName = "Universitas PGRI Madiun",
            address = "Jl. Setia Budi No.85, Kanigoro, Kec. Kartoharjo, Kota Madiun, Jawa Timur 63118",
            district = "Kartoharjo",
            latitude = -7.634087,
            longitude = 111.541990,
            streetKeywords = listOf("setia budi", "setiabudi", "universitas pgri madiun", "unipma", "pgri"),
            areaKeywords = listOf("kanigoro")
        ),
        MadiunCampus(
            id = "pnm",
            name = "Politeknik Negeri Madiun",
            shortName = "Politeknik Negeri Madiun",
            address = "Jl. Serayu No.84, Pandean, Kec. Taman, Kota Madiun, Jawa Timur 63133",
            district = "Taman",
            latitude = -7.647686,
            longitude = 111.526543,
            streetKeywords = listOf("serayu", "politeknik negeri madiun", "pnm"),
            areaKeywords = listOf("pandean")
        ),
        MadiunCampus(
            id = "pnm_kampus2",
            name = "Politeknik Negeri Madiun Kampus 2",
            shortName = "PNM Kampus 2",
            address = "9GQ6+48G, Jl. Ring Road Barat, Winongo, Kec. Manguharjo, Kota Madiun, Jawa Timur 63162",
            district = "Manguharjo",
            latitude = -7.612188,
            longitude = 111.510828,
            streetKeywords = listOf("ring road barat", "ringroad barat", "9gq6+48g", "pnm kampus 2", "kampus 2"),
            areaKeywords = listOf("winongo")
        ),
        MadiunCampus(
            id = "unmer",
            name = "Universitas Merdeka Madiun",
            shortName = "Universitas Merdeka Madiun",
            address = "Jl. Serayu No.79, Pandean, Kec. Taman, Kota Madiun, Jawa Timur 63133",
            district = "Taman",
            latitude = -7.648129,
            longitude = 111.526415,
            streetKeywords = listOf("serayu", "universitas merdeka", "merdeka madiun", "unmer"),
            areaKeywords = listOf("pandean")
        ),
        MadiunCampus(
            id = "bhm",
            name = "Universitas Bhakti Hasta Mulia Madiun",
            shortName = "Univ. Bhakti Hasta Mulia",
            address = "Jl. Taman Praja No.25, Mojorejo, Kec. Taman, Kota Madiun, Jawa Timur 63139",
            district = "Taman",
            latitude = -7.642198,
            longitude = 111.536414,
            streetKeywords = listOf("taman praja", "bhakti hasta mulia", "bhakti husada", "bhm"),
            areaKeywords = listOf("mojorejo")
        ),
        MadiunCampus(
            id = "ukwms",
            name = "Universitas Katolik Widya Mandala Surabaya Kampus Kota Madiun",
            shortName = "UKWMS Kampus Madiun",
            address = "Jl. Manggis No.15-17, Kejuron, Kec. Taman, Kota Madiun, Jawa Timur 63131",
            district = "Taman",
            latitude = -7.636935,
            longitude = 111.527938,
            streetKeywords = listOf("manggis", "widya mandala", "ukwms", "wima"),
            areaKeywords = listOf("kejuron")
        ),
        MadiunCampus(
            id = "ummad",
            name = "Universitas Muhammadiyah Madiun",
            shortName = "Univ. Muhammadiyah Madiun",
            address = "Jl. Mayjend. Panjaitan No.18, Banjarejo, Kec. Taman, Kota Madiun, Jawa Timur 63137",
            district = "Taman",
            latitude = -7.652252,
            longitude = 111.529398,
            streetKeywords = listOf("panjaitan", "mayjend. panjaitan", "mayjen panjaitan", "muhammadiyah madiun", "ummad"),
            areaKeywords = listOf("banjarejo")
        )
    )

    fun hasCustomCoordinates(latitude: Double, longitude: Double): Boolean {
        if (latitude == 0.0 || longitude == 0.0) return false
        val nearDefaultLat = abs(latitude - DEFAULT_CITY_LAT) < 0.0005
        val nearDefaultLng = abs(longitude - DEFAULT_CITY_LNG) < 0.0005
        return !(nearDefaultLat && nearDefaultLng)
    }

    /**
     * Menghitung jarak garis lurus antara dua koordinat GPS dalam satuan meter (rumus Haversine).
     */
    fun calculateDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Int {
        val earthRadiusMeters = 6_371_000.0
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val deltaPhi = Math.toRadians(lat2 - lat1)
        val deltaLambda = Math.toRadians(lon2 - lon1)

        val a = sin(deltaPhi / 2) * sin(deltaPhi / 2) +
            cos(phi1) * cos(phi2) * sin(deltaLambda / 2) * sin(deltaLambda / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadiusMeters * c).roundToInt().coerceAtLeast(0)
    }

    private fun mentionsExplicitCampusName(kos: KosUiModel, campus: MadiunCampus): Boolean {
        val hay = "${kos.name} ${kos.address} ${kos.description}".lowercase(Locale.ROOT)
        return when (campus.id) {
            "unipma" -> hay.contains("unipma") || hay.contains("pgri")
            "pnm" -> (hay.contains("politeknik negeri") || hay.contains("pnm")) && !hay.contains("kampus 2")
            "pnm_kampus2" -> hay.contains("kampus 2") || hay.contains("ring road barat") || hay.contains("ringroad barat")
            "unmer" -> hay.contains("merdeka") || hay.contains("unmer")
            "bhm" -> hay.contains("bhakti hasta") || hay.contains("bhakti husada") || hay.contains("bhm")
            "ukwms" -> hay.contains("widya mandala") || hay.contains("ukwms") || hay.contains("wima")
            "ummad" -> hay.contains("muhammadiyah") || hay.contains("ummad")
            else -> false
        }
    }

    private fun estimateDistanceFromAddress(kos: KosUiModel, campus: MadiunCampus): Int? {
        val hay = "${kos.address} ${kos.name} ${kos.description}".lowercase(Locale.ROOT)
        if (mentionsExplicitCampusName(kos, campus)) return ESTIMATED_CAMPUS_NAME_METERS
        if (campus.streetKeywords.any { hay.contains(it) }) return ESTIMATED_STREET_MATCH_METERS
        if (campus.areaKeywords.any { hay.contains(it) }) return ESTIMATED_AREA_MATCH_METERS
        return null
    }

    /**
     * Mencari kampus terdekat yang memenuhi batas radius maksimum (dalam meter).
     * Jika koordinat properti sudah di-pin manual/GPS, memakai jarak Haversine murni.
     * Jika koordinat masih titik pusat default Madiun, memakai pencocokan alamat/kelurahan kampus terlebih dahulu.
     */
    fun findNearestCampusMatch(
        kos: KosUiModel,
        targetCampusIds: Set<String> = emptySet(),
        maxRadiusMeters: Int = PASSIVE_CARD_BADGE_MAX_METERS
    ): CampusProximityResult? {
        val candidates = if (targetCampusIds.isEmpty()) {
            CAMPUSES
        } else {
            CAMPUSES.filter { it.id in targetCampusIds }
        }
        if (candidates.isEmpty()) return null

        val pinned = hasCustomCoordinates(kos.latitude, kos.longitude)
        val evaluated = candidates.mapNotNull { campus ->
            if (pinned) {
                val meters = calculateDistanceMeters(kos.latitude, kos.longitude, campus.latitude, campus.longitude)
                CampusProximityResult(
                    campus = campus,
                    distanceMeters = meters,
                    isEstimatedFromAddress = false
                )
            } else {
                val estimated = estimateDistanceFromAddress(kos, campus)
                if (estimated != null) {
                    CampusProximityResult(
                        campus = campus,
                        distanceMeters = estimated,
                        isEstimatedFromAddress = true
                    )
                } else if (kos.latitude != 0.0 && kos.longitude != 0.0) {
                    val meters = calculateDistanceMeters(kos.latitude, kos.longitude, campus.latitude, campus.longitude)
                    CampusProximityResult(
                        campus = campus,
                        distanceMeters = meters,
                        isEstimatedFromAddress = false
                    )
                } else {
                    null
                }
            }
        }

        val withinRadius = evaluated.filter { it.distanceMeters <= maxRadiusMeters }
        if (withinRadius.isEmpty()) return null

        val minDistance = withinRadius.minOf { it.distanceMeters }
        // Jika jarak dua kampus sangat berdekatan (mis. PNM & UNMER di Jl. Serayu), prioritaskan nama kampus yang disebut di alamat/judul kos
        val namedMatch = withinRadius
            .filter { it.distanceMeters <= minDistance + 150 && mentionsExplicitCampusName(kos, it.campus) }
            .minByOrNull { it.distanceMeters }

        return namedMatch ?: withinRadius.minByOrNull { it.distanceMeters }
    }

    fun formatDistanceMeters(meters: Int): String {
        return if (meters < 1000) {
            "$meters m"
        } else {
            val kmText = String.format(Locale.forLanguageTag("id-ID"), "%.1f", meters / 1000.0)
            "$kmText km"
        }
    }

    fun formatRadiusBadge(meters: Int): String {
        val groupedMeters = String.format(Locale.forLanguageTag("id-ID"), "%,d", meters)
        return if (meters < 1000) {
            "$groupedMeters m"
        } else {
            "$groupedMeters m (${formatDistanceMeters(meters)})"
        }
    }

    fun formatProximityLabel(
        result: CampusProximityResult,
        useFullCampusName: Boolean = false
    ): String {
        val campusLabel = if (useFullCampusName) result.campus.name else result.campus.shortName
        return if (result.isEstimatedFromAddress) {
            "Dekat $campusLabel"
        } else {
            "Dekat $campusLabel • ${formatDistanceMeters(result.distanceMeters)}"
        }
    }
}
