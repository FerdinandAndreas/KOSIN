package com.kosin.app.core.util

/**
 * Validator kata sandi sesuai standar keamanan:
 * 1. Minimal 8 karakter
 * 2. Mengandung huruf besar (A-Z)
 * 3. Mengandung huruf kecil (a-z)
 * 4. Mengandung angka (0-9)
 * 5. Mengandung karakter unik / simbol khusus (@, #, $, dll.)
 */
object PasswordValidator {
    const val MIN_LENGTH = 8

    data class ValidationResult(
        val isValid: Boolean,
        val errorMessage: String? = null,
        val hasMinLength: Boolean = false,
        val hasUppercase: Boolean = false,
        val hasLowercase: Boolean = false,
        val hasDigit: Boolean = false,
        val hasSpecialChar: Boolean = false
    )

    // Karakter unik / simbol khusus
    private val SPECIAL_CHAR_REGEX = Regex("[!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?`~]")

    fun validate(password: String): ValidationResult {
        val hasMinLength = password.length >= MIN_LENGTH
        val hasUppercase = password.any { it.isUpperCase() }
        val hasLowercase = password.any { it.isLowerCase() }
        val hasDigit = password.any { it.isDigit() }
        val hasSpecialChar = SPECIAL_CHAR_REGEX.containsMatchIn(password)

        val isValid = hasMinLength && hasUppercase && hasLowercase && hasDigit && hasSpecialChar

        val errorMessage = when {
            !hasMinLength -> "Kata sandi minimal 8 karakter."
            !hasUppercase -> "Kata sandi harus mengandung huruf besar (A-Z)."
            !hasLowercase -> "Kata sandi harus mengandung huruf kecil (a-z)."
            !hasDigit -> "Kata sandi harus mengandung angka (0-9)."
            !hasSpecialChar -> "Kata sandi harus mengandung karakter khusus (!@#\$%^&*)."
            else -> null
        }

        return ValidationResult(
            isValid = isValid,
            errorMessage = errorMessage,
            hasMinLength = hasMinLength,
            hasUppercase = hasUppercase,
            hasLowercase = hasLowercase,
            hasDigit = hasDigit,
            hasSpecialChar = hasSpecialChar
        )
    }
}
