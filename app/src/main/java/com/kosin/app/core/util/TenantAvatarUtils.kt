package com.kosin.app.core.util

import java.util.Locale

/**
 * Helper pemrosesan URL foto profil penghuni dan pencocokan pencarian kontak (nama / nomor HP).
 */
object TenantAvatarUtils {

    fun normalizeRemoteAvatarUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isBlank()) return null
        return trimmed.takeIf {
            it.startsWith("http://", ignoreCase = true) ||
                it.startsWith("https://", ignoreCase = true)
        }
    }

    /**
     * Menentukan URL foto profil penghuni yang paling mutakhir:
     * prioritas dari URL langsung pada item, lalu dicocokkan dengan daftar kamar aktif (UID -> Room ID -> Nama).
     */
    fun resolveTenantAvatarUrl(
        directAvatarUrl: String?,
        tenantUid: String = "",
        roomId: String = "",
        tenantName: String = "",
        avatarByUid: Map<String, String?> = emptyMap(),
        avatarByRoomId: Map<String, String?> = emptyMap(),
        avatarByNameLower: Map<String, String?> = emptyMap()
    ): String? {
        val uidMatch = tenantUid.trim().takeIf { it.isNotBlank() }
            ?.let { normalizeRemoteAvatarUrl(avatarByUid[it]) }
        if (uidMatch != null) return uidMatch

        val roomMatch = roomId.trim().takeIf { it.isNotBlank() }
            ?.let { normalizeRemoteAvatarUrl(avatarByRoomId[it]) }
        if (roomMatch != null) return roomMatch

        val direct = normalizeRemoteAvatarUrl(directAvatarUrl)
        if (direct != null) return direct

        val nameKey = tenantName.trim().lowercase(Locale.ROOT)
        if (nameKey.isNotBlank()) {
            return normalizeRemoteAvatarUrl(avatarByNameLower[nameKey])
        }
        return null
    }

    private fun stripIndonesianPhonePrefix(digits: String): String {
        return when {
            digits.startsWith("62") && digits.length > 2 -> digits.removePrefix("62")
            digits.startsWith("0") && digits.length > 1 -> digits.removePrefix("0")
            else -> digits
        }
    }

    /**
     * Mencocokkan query pencarian berdasarkan nama penghuni, nomor telepon/WA (mendukung 08.. / +628..),
     * label kamar, atau nama kos.
     */
    fun matchesTenantContactQuery(
        name: String,
        roomTag: String,
        phoneNumber: String,
        kosName: String = "",
        query: String
    ): Boolean {
        val cleanQuery = query.trim().lowercase(Locale.ROOT)
        if (cleanQuery.isEmpty()) return true

        if (name.lowercase(Locale.ROOT).contains(cleanQuery)) return true
        if (roomTag.lowercase(Locale.ROOT).contains(cleanQuery)) return true
        if (kosName.isNotBlank() && kosName.lowercase(Locale.ROOT).contains(cleanQuery)) return true

        val phoneDigits = phoneNumber.filter { it.isDigit() }
        if (phoneDigits.isNotEmpty()) {
            val queryDigits = cleanQuery.filter { it.isDigit() }
            if (queryDigits.isNotEmpty()) {
                if (phoneDigits.contains(queryDigits)) return true
                val corePhone = stripIndonesianPhonePrefix(phoneDigits)
                val coreQuery = stripIndonesianPhonePrefix(queryDigits)
                if (coreQuery.isNotEmpty() && corePhone.contains(coreQuery)) return true
            }
        }
        return false
    }
}
