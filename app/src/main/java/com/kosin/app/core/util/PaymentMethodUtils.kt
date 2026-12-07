package com.kosin.app.core.util

/**
 * Representasi informasi rekening bank utama dan QRIS pemilik kos yang dibagikan secara aman ke penghuni.
 */
data class ResolvedOwnerPaymentInfo(
    val bankName: String = "",
    val accountNumber: String = "",
    val accountHolder: String = "",
    val qrisName: String = "",
    val qrisImageUrl: String = ""
) {
    val hasBankTransfer: Boolean
        get() = bankName.isNotBlank() && accountNumber.isNotBlank()

    val hasQris: Boolean
        get() = qrisImageUrl.isNotBlank()
}

data class PaymentValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

enum class TenantPaymentOption {
    BANK_TRANSFER,
    QRIS,
    CASH
}

/**
 * Utilitas terpusat untuk opsi pembayaran pemilik <-> penghuni, validasi input rekening/QRIS,
 * serta penyaringan data dummy lama agar selalu memakai rekening asli pemilik kos.
 */
object PaymentMethodUtils {
    val SUPPORTED_BANKS = listOf("BCA", "Mandiri", "BRI", "BNI", "BTN", "Bank Jatim")

    private val LEGACY_DUMMY_ACCOUNTS = setOf(
        "1234 5678 9012",
        "123456789012",
        "9876 5432 1000",
        "0123 4567 8901",
        "3456 7890 1234",
        "5678 9012 3456",
        "KOSIN-QRIS-MADIUN",
        "TUNAI-DIRECT",
        "-"
    )

    private val LEGACY_DUMMY_NAMES = setOf(
        "Kosin Properti",
        "Transfer Bank"
    )

    fun sanitizeRealAccountNumber(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        val compact = clean.replace(" ", "")
        return if (clean.isBlank() || clean in LEGACY_DUMMY_ACCOUNTS || compact in LEGACY_DUMMY_ACCOUNTS) {
            ""
        } else {
            clean
        }
    }

    fun sanitizeRealAccountHolder(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        return if (clean.isBlank() || clean in LEGACY_DUMMY_NAMES) "" else clean
    }

    fun validateOwnerPaymentInput(
        bankName: String,
        accountNumber: String,
        accountHolder: String,
        hasQrisImage: Boolean,
        qrisName: String,
        requireQris: Boolean = false
    ): PaymentValidationResult {
        if (bankName.isBlank()) {
            return PaymentValidationResult(false, "Pilih bank rekening utama terlebih dahulu.")
        }
        val cleanAccNo = accountNumber.trim()
        if (cleanAccNo.isBlank()) {
            return PaymentValidationResult(false, "Nomor rekening bank wajib diisi.")
        }
        val digitsOnly = cleanAccNo.replace("-", "").replace(" ", "")
        if (digitsOnly.length < 5 || !cleanAccNo.all { it.isDigit() || it == '-' || it == ' ' }) {
            return PaymentValidationResult(false, "Nomor rekening bank minimal 5 digit angka.")
        }
        val cleanAccName = accountHolder.trim()
        if (cleanAccName.isBlank()) {
            return PaymentValidationResult(false, "Nama pemilik rekening wajib diisi sesuai buku tabungan.")
        }
        if (cleanAccName.length < 3) {
            return PaymentValidationResult(false, "Nama pemilik rekening minimal 3 karakter.")
        }
        val cleanQrisName = qrisName.trim()
        if (requireQris && !hasQrisImage) {
            return PaymentValidationResult(false, "Silakan unggah gambar kode QRIS kos.")
        }
        if ((requireQris || hasQrisImage) && cleanQrisName.length < 2) {
            return PaymentValidationResult(false, "Nama QRIS wajib diisi (minimal 2 karakter).")
        }
        if (cleanQrisName.isNotBlank() && !hasQrisImage) {
            return PaymentValidationResult(false, "Silakan unggah gambar kode QRIS atau kosongkan nama QRIS.")
        }
        return PaymentValidationResult(true)
    }

    fun resolvePaymentInfo(
        propBankName: String = "",
        propAccountNumber: String = "",
        propAccountHolder: String = "",
        propQrisName: String = "",
        propQrisUrl: String = "",
        ownerBankName: String = "",
        ownerAccountNumber: String = "",
        ownerAccountHolder: String = "",
        ownerQrisName: String = "",
        ownerQrisUrl: String = "",
        invoicePaymentMethod: String = "",
        invoiceBankAccount: String = "",
        invoiceAccountHolder: String = "",
        fallbackOwnerName: String = ""
    ): ResolvedOwnerPaymentInfo {
        val bank = listOf(propBankName, ownerBankName, extractBankFromMethod(invoicePaymentMethod))
            .firstOrNull { it.isNotBlank() && !it.equals("QRIS", true) && !it.equals("Tunai", true) }
            .orEmpty()

        val accNo = listOf(
            sanitizeRealAccountNumber(propAccountNumber),
            sanitizeRealAccountNumber(ownerAccountNumber),
            sanitizeRealAccountNumber(invoiceBankAccount)
        ).firstOrNull { it.isNotBlank() }.orEmpty()

        val holder = listOf(
            sanitizeRealAccountHolder(propAccountHolder),
            sanitizeRealAccountHolder(ownerAccountHolder),
            sanitizeRealAccountHolder(invoiceAccountHolder),
            fallbackOwnerName.trim()
        ).firstOrNull { it.isNotBlank() }.orEmpty()

        val qrisUrl = listOf(propQrisUrl.trim(), ownerQrisUrl.trim()).firstOrNull { it.isNotBlank() }.orEmpty()
        val qrisName = listOf(propQrisName.trim(), ownerQrisName.trim()).firstOrNull { it.isNotBlank() }.orEmpty()

        return ResolvedOwnerPaymentInfo(
            bankName = bank,
            accountNumber = accNo,
            accountHolder = holder,
            qrisName = qrisName,
            qrisImageUrl = qrisUrl
        )
    }

    private fun extractBankFromMethod(rawMethod: String): String {
        val clean = rawMethod.trim()
        if (clean.isBlank()) return ""
        if (clean.startsWith("Transfer Bank (", ignoreCase = true) && clean.endsWith(")")) {
            return clean.substringAfter("(").substringBeforeLast(")").trim()
        }
        return SUPPORTED_BANKS.firstOrNull { it.equals(clean, ignoreCase = true) } ?: ""
    }

    fun formatInvoiceMethodLabel(
        option: TenantPaymentOption,
        info: ResolvedOwnerPaymentInfo
    ): String = when (option) {
        TenantPaymentOption.BANK_TRANSFER -> {
            val bank = info.bankName.trim()
            if (bank.isNotBlank()) "Transfer Bank ($bank)" else "Transfer Bank"
        }
        TenantPaymentOption.QRIS -> {
            val qris = info.qrisName.trim()
            if (qris.isNotBlank()) "QRIS ($qris)" else "QRIS"
        }
        TenantPaymentOption.CASH -> "Tunai"
    }

    fun resolveInvoiceAccountNumber(
        option: TenantPaymentOption,
        info: ResolvedOwnerPaymentInfo
    ): String = when (option) {
        TenantPaymentOption.BANK_TRANSFER -> info.accountNumber.ifBlank { "-" }
        TenantPaymentOption.QRIS -> "-"
        TenantPaymentOption.CASH -> "-"
    }

    fun resolveInvoiceTargetName(
        option: TenantPaymentOption,
        info: ResolvedOwnerPaymentInfo,
        kosName: String
    ): String = when (option) {
        TenantPaymentOption.BANK_TRANSFER -> info.accountHolder.ifBlank { kosName }
        TenantPaymentOption.QRIS -> info.qrisName.ifBlank { info.accountHolder.ifBlank { kosName } }
        TenantPaymentOption.CASH -> info.accountHolder.ifBlank { kosName }
    }
}
