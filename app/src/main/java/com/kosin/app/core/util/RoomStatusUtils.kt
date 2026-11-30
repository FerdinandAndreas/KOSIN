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

    /**
     * Memilih harga sewa efektif pertama yang valid (> 0) tanpa fallback angka fiktif 750.000.
     */
    fun resolveEffectiveRoomPrice(vararg candidates: Int): Int =
        candidates.firstOrNull { it > 0 } ?: 0

    /**
     * Menentukan apakah dokumen kamar masih eksis dan tetap terhubung ke akun penyewa aktif.
     */
    fun isRoomStillAssignedToTenant(
        exists: Boolean,
        rawStatus: String?,
        roomTenantUid: String?,
        currentUid: String
    ): Boolean {
        if (!exists || currentUid.isBlank()) return false
        if (!isOccupied(rawStatus)) return false
        if (!roomTenantUid.isNullOrBlank() && roomTenantUid != currentUid) return false
        return true
    }

    /**
     * Memastikan tagihan yang ditampilkan berasal dari properti dan kamar yang sedang dihuni aktif.
     */
    fun matchesActiveRoomInvoice(
        invoicePropertyId: String,
        invoiceRoomId: String,
        activePropertyId: String,
        activeRoomId: String
    ): Boolean {
        if (activePropertyId.isBlank() && activeRoomId.isBlank()) return false
        if (activeRoomId.isNotBlank()) {
            if (invoiceRoomId.isNotBlank()) {
                val propMatches = activePropertyId.isBlank() ||
                    invoicePropertyId.isBlank() ||
                    invoicePropertyId == activePropertyId
                return propMatches && invoiceRoomId == activeRoomId
            }
            return activePropertyId.isNotBlank() && invoicePropertyId == activePropertyId
        }
        return invoicePropertyId == activePropertyId
    }

    const val INVOICE_UNPAID = "Belum dibayar"
    const val INVOICE_WAITING = "Menunggu"
    const val INVOICE_PAID = "Lunas"
    const val INVOICE_REJECTED = "Ditolak"

    /**
     * Menghitung tagihan yang masih membutuhkan tindakan (belum dibayar atau menunggu verifikasi pemilik).
     */
    fun countPendingInvoices(statuses: Iterable<String>): Int =
        statuses.count {
            it.equals(INVOICE_UNPAID, ignoreCase = true) ||
                it.equals(INVOICE_WAITING, ignoreCase = true)
        }

    /**
     * Memetakan status tagihan Firestore menjadi label status ringkas di sisi penghuni.
     */
    fun toTenantBillStatusLabel(rawStatus: String?): String = when {
        rawStatus.equals(INVOICE_WAITING, ignoreCase = true) ||
            rawStatus.equals("Menunggu Verifikasi", ignoreCase = true) -> "Menunggu Verifikasi"
        rawStatus.equals(INVOICE_PAID, ignoreCase = true) -> INVOICE_PAID
        rawStatus.equals(INVOICE_REJECTED, ignoreCase = true) -> INVOICE_REJECTED
        rawStatus.isNullOrBlank() ||
            rawStatus.equals(INVOICE_UNPAID, ignoreCase = true) -> "Belum Dibayar"
        else -> rawStatus
    }

    /**
     * Mempertahankan ID tagihan terbuka (Belum dibayar / Menunggu / Ditolak) saat unggah ulang,
     * namun membuat ID baru jika tagihan sebelumnya sudah Lunas.
     */
    fun selectActiveTenantInvoiceId(
        currentInvoiceId: String?,
        currentStatus: String?,
        generatedId: String
    ): String {
        val cleanCurrent = currentInvoiceId?.trim().orEmpty()
        if (cleanCurrent.isNotBlank() && !currentStatus.equals(INVOICE_PAID, ignoreCase = true)) {
            return cleanCurrent
        }
        return generatedId
    }
}
