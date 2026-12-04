package com.kosin.app.core.security

sealed class AuthSecurityException(message: String) : Exception(message) {
    /**
     * Dilemparkan saat perangkat dibatasi login (5 menit pertama kali, 15 menit jika berulang)
     * setelah 5 kali percobaan gagal berturut-turut.
     */
    data class DeviceSuspended(
        val remainingMinutes: Long
    ) : AuthSecurityException(
        "Terlalu banyak percobaan login. Silakan coba kembali nanti."
    )

    /**
     * Kompatibilitas mundur
     */
    data class AccountSuspended(
        val email: String,
        val remainingMinutes: Long
    ) : AuthSecurityException(
        "Terlalu banyak percobaan login. Silakan coba kembali nanti."
    )

    /**
     * Dilemparkan saat password atau email salah dengan menyertakan jumlah percobaan gagal.
     */
    data class InvalidCredentials(
        val failedAttempts: Int = 1,
        val maxAttempts: Int = 5
    ) : AuthSecurityException(
        "Email atau kata sandi yang Anda masukkan salah"
    )

    /**
     * Dilemparkan saat permintaan autentikasi gagal karena perangkat sedang offline.
     */
    object NetworkUnavailable : AuthSecurityException(
        "Tidak ada koneksi internet. Login memerlukan koneksi aktif ke server."
    ) {
        private fun readResolve(): Any = NetworkUnavailable
    }

    /**
     * Dilemparkan saat Firebase menolak permintaan karena terlalu banyak percobaan.
     */
    object ServerRateLimited : AuthSecurityException(
        "Terlalu banyak permintaan ke server. Silakan tunggu beberapa menit sebelum mencoba lagi."
    ) {
        private fun readResolve(): Any = ServerRateLimited
    }

    /**
     * Dilemparkan saat akun baru mencoba login sebelum menuntaskan verifikasi email.
     */
    data class EmailNotVerified(
        val email: String
    ) : AuthSecurityException(
        "Email akun belum diverifikasi. Silakan periksa Kotak Masuk atau Spam email Anda."
    )

    /**
     * Dilemparkan saat pengecekan ulang status verifikasi email mendapati tautan belum diklik.
     */
    data class EmailVerificationPendingCheck(
        override val message: String = "Email belum terverifikasi. Pastikan Anda sudah menekan tautan pada email lalu coba lagi."
    ) : AuthSecurityException(message)
}
