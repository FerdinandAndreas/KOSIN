package com.kosin.app.core.util

/**
 * Utilitas normalisasi dan pencocokan fasilitas kos.
 * Menyelesaikan ketidakcocokan penamaan (sinonim) antara filter Seeker dan data Properti Pemilik.
 * Contoh: "WiFi Cepat" <-> "Wi-Fi" / "WiFi", "AC Dingin" <-> "AC", "KM Dalam" <-> "Kamar Mandi Dalam".
 */
object FacilityUtils {

    /**
     * Menghasilkan himpunan token kanonik dari string fasilitas untuk pencocokan toleran.
     */
    fun normalize(facility: String): Set<String> {
        val clean = facility.lowercase()
            .replace("-", "")
            .replace(" ", "")
            .trim()

        return when {
            clean.contains("wifi") || clean.contains("internet") -> setOf("wifi")
            clean.contains("kmdalam") || (clean.contains("kamar") && clean.contains("mandi") && clean.contains("dalam")) -> setOf("kmdalam")
            clean.contains("kmluar") || (clean.contains("kamar") && clean.contains("mandi") && clean.contains("luar")) -> setOf("kmluar")
            clean.contains("ac") -> setOf("ac")
            clean.contains("parkir") -> setOf("parkir")
            clean.contains("dapur") -> setOf("dapur")
            clean.contains("kasur") && clean.contains("lemari") -> setOf("kasur", "lemari")
            clean.contains("kasur") -> setOf("kasur")
            clean.contains("lemari") -> setOf("lemari")
            clean.contains("waterheater") -> setOf("waterheater")
            clean.contains("cctv") -> setOf("cctv")
            clean.contains("listrik") -> setOf("listrik")
            clean.contains("laundry") || clean.contains("cucian") -> setOf("laundry")
            else -> setOf(clean)
        }
    }

    /**
     * Memeriksa apakah daftar fasilitas kos memenuhi seluruh fasilitas wajib yang dipilih (logika AND).
     */
    fun matchesAll(kosFacilities: List<String>, requiredFacilities: Set<String>): Boolean {
        if (requiredFacilities.isEmpty()) return true
        val kosTokens = kosFacilities.flatMap { normalize(it) }.toSet()
        return requiredFacilities.all { req ->
            val reqTokens = normalize(req)
            reqTokens.any { it in kosTokens }
        }
    }
}
