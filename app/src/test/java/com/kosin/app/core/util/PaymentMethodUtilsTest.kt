package com.kosin.app.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentMethodUtilsTest {

    @Test
    fun `resolvePaymentInfo ignores legacy dummy account numbers and resolves owner payment info`() {
        val info = PaymentMethodUtils.resolvePaymentInfo(
            propBankName = "BCA",
            propAccountNumber = "8899001122",
            propAccountHolder = "Ferdinand Andrias",
            propQrisName = "QRIS Kos Sangat Mahal",
            propQrisUrl = "https://example.com/qris.png",
            invoicePaymentMethod = "BNI",
            invoiceBankAccount = "3456 7890 1234",
            invoiceAccountHolder = "Kosin Properti"
        )
        assertTrue(info.hasBankTransfer)
        assertTrue(info.hasQris)
        assertEquals("BCA", info.bankName)
        assertEquals("8899001122", info.accountNumber)
        assertEquals("Ferdinand Andrias", info.accountHolder)
        assertEquals("QRIS Kos Sangat Mahal", info.qrisName)
        assertEquals("https://example.com/qris.png", info.qrisImageUrl)
    }

    @Test
    fun `legacy dummy fallback values are sanitized to blank when owner has not configured payment`() {
        val info = PaymentMethodUtils.resolvePaymentInfo(
            invoicePaymentMethod = "BNI",
            invoiceBankAccount = "3456 7890 1234",
            invoiceAccountHolder = "Kosin Properti",
            fallbackOwnerName = "Pemilik Test"
        )
        assertFalse(info.hasBankTransfer)
        assertFalse(info.hasQris)
        assertEquals("", info.accountNumber)
        assertEquals("Pemilik Test", info.accountHolder)
    }

    @Test
    fun `validateOwnerPaymentInput rejects invalid bank or unpaired qris and accepts complete payload`() {
        assertFalse(
            PaymentMethodUtils.validateOwnerPaymentInput(
                bankName = "BCA",
                accountNumber = "12",
                accountHolder = "Budi",
                hasQrisImage = false,
                qrisName = ""
            ).isValid
        )
        assertFalse(
            PaymentMethodUtils.validateOwnerPaymentInput(
                bankName = "BCA",
                accountNumber = "12345678",
                accountHolder = "Budi Santoso",
                hasQrisImage = false,
                qrisName = "QRIS Melati"
            ).isValid
        )
        assertFalse(
            PaymentMethodUtils.validateOwnerPaymentInput(
                bankName = "BCA",
                accountNumber = "12345678",
                accountHolder = "Budi Santoso",
                hasQrisImage = true,
                qrisName = ""
            ).isValid
        )
        assertTrue(
            PaymentMethodUtils.validateOwnerPaymentInput(
                bankName = "Bank Jatim",
                accountNumber = "0041234567",
                accountHolder = "Budi Santoso",
                hasQrisImage = true,
                qrisName = "QRIS Kos Melati"
            ).isValid
        )
    }

    @Test
    fun `formatInvoiceMethodLabel formats bank qris and cash consistently`() {
        val info = ResolvedOwnerPaymentInfo(
            bankName = "Mandiri",
            accountNumber = "140001234567",
            accountHolder = "Hendra Wijaya",
            qrisName = "QRIS Kos Mawar",
            qrisImageUrl = "https://example.com/qris.png"
        )
        assertEquals("Transfer Bank (Mandiri)", PaymentMethodUtils.formatInvoiceMethodLabel(TenantPaymentOption.BANK_TRANSFER, info))
        assertEquals("140001234567", PaymentMethodUtils.resolveInvoiceAccountNumber(TenantPaymentOption.BANK_TRANSFER, info))

        assertEquals("QRIS (QRIS Kos Mawar)", PaymentMethodUtils.formatInvoiceMethodLabel(TenantPaymentOption.QRIS, info))
        assertEquals("-", PaymentMethodUtils.resolveInvoiceAccountNumber(TenantPaymentOption.QRIS, info))

        assertEquals("Tunai", PaymentMethodUtils.formatInvoiceMethodLabel(TenantPaymentOption.CASH, info))
        assertEquals("-", PaymentMethodUtils.resolveInvoiceAccountNumber(TenantPaymentOption.CASH, info))
        assertEquals("Hendra Wijaya", PaymentMethodUtils.resolveInvoiceTargetName(TenantPaymentOption.CASH, info, "Kos Mawar"))
    }
}
