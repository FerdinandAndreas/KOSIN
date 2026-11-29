package com.kosin.app.core.util

/**
 * Helper bersama pemetaan status kamar antara UI ("Tersedia", "Terisi", "Perbaikan")
 * dan Firestore ("available", "occupied", "perbaikan") agar hitungan statistik konsisten.
 */
object RoomStatusUtils {
    const val UI_AVAILABLE = "Tersedia"
    const val UI_OCCUPIED = "Terisi"
    const val UI_MAINTENANCE = "Perbaikan"

    const val REMOTE_AVAILABLE = "available"
    const val REMOTE_OCCUPIED = "occupied"
    const val REMOTE_MAINTENANCE = "perbaikan"

    fun toUiStatus(rawStatus: String?): String = when {
        rawStatus.equals(REMOTE_OCCUPIED, ignoreCase = true) ||
            rawStatus.equals(UI_OCCUPIED, ignoreCase = true) -> UI_OCCUPIED
        rawStatus.equals(REMOTE_MAINTENANCE, ignoreCase = true) ||
            rawStatus.equals("maintenance", ignoreCase = true) ||
            rawStatus.equals(UI_MAINTENANCE, ignoreCase = true) -> UI_MAINTENANCE
        else -> UI_AVAILABLE
    }

    fun toRemoteStatus(uiStatus: String?): String = when (toUiStatus(uiStatus)) {
        UI_OCCUPIED -> REMOTE_OCCUPIED
        UI_MAINTENANCE -> REMOTE_MAINTENANCE
        else -> REMOTE_AVAILABLE
    }

    fun isAvailable(rawStatus: String?): Boolean = toUiStatus(rawStatus) == UI_AVAILABLE

    fun isOccupied(rawStatus: String?): Boolean = toUiStatus(rawStatus) == UI_OCCUPIED
}
