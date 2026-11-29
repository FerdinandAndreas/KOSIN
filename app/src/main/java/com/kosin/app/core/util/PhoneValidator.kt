package com.kosin.app.core.util

/**
 * Validator nomor WhatsApp / HP Indonesia yang konsisten untuk pendaftaran,
 * pengajuan minat sewa, dan perubahan kontak.
 */
object PhoneValidator {
    data class ValidationResult(
        val isValid: Boolean,
        val normalizedE164: String? = null,
        val errorMessage: String? = null
    )

    fun validateIndonesianPhone(rawPhone: String): ValidationResult {
        val stripped = rawPhone.trim()
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")
        if (stripped.isBlank()) {
            return ValidationResult(false, errorMessage = "Nomor WhatsApp / HP wajib diisi.")
        }

        val withoutPlus = if (stripped.startsWith("+")) stripped.substring(1) else stripped
        if (withoutPlus.isBlank() || !withoutPlus.all { it.isDigit() }) {
            return ValidationResult(false, errorMessage = "Nomor WhatsApp / HP hanya boleh berisi angka.")
        }

        val localNormalized = when {
            withoutPlus.startsWith("62") -> "0" + withoutPlus.substring(2)
            withoutPlus.startsWith("0") -> withoutPlus
            else -> "0$withoutPlus"
        }

        if (!localNormalized.startsWith("08")) {
            return ValidationResult(false, errorMessage = "Nomor HP Indonesia harus diawali 08 atau +628.")
        }
        if (localNormalized.length < 10) {
            return ValidationResult(false, errorMessage = "Nomor WhatsApp / HP minimal 10 digit (contoh: 081234567890).")
        }
        if (localNormalized.length > 13) {
            return ValidationResult(false, errorMessage = "Nomor WhatsApp / HP maksimal 13 digit.")
        }

        return ValidationResult(
            isValid = true,
            normalizedE164 = "+62" + localNormalized.substring(1)
        )
    }
}
