package com.kosin.app.core.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

/**
 * Helper terpusat untuk membuka WhatsApp secara aman lintas modul Pencari, Penghuni, dan Pemilik.
 */
object WhatsAppHelper {

    fun normalizePhoneForWa(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        if (digits.isBlank()) return ""
        return when {
            digits.startsWith("62") -> digits
            digits.startsWith("0") -> "62" + digits.substring(1)
            digits.startsWith("8") -> "62$digits"
            else -> digits
        }
    }

    fun openWhatsApp(
        context: Context,
        phone: String,
        message: String,
        emptyPhoneMessage: String = "Nomor WhatsApp belum tersedia."
    ): Boolean {
        val normalized = normalizePhoneForWa(phone)
        if (normalized.length < 9) {
            Toast.makeText(context, emptyPhoneMessage, Toast.LENGTH_SHORT).show()
            return false
        }
        val uri = Uri.parse("https://wa.me/$normalized?text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, uri)
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                context,
                "Aplikasi WhatsApp atau browser tidak ditemukan pada perangkat.",
                Toast.LENGTH_SHORT
            ).show()
            false
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak dapat membuka WhatsApp saat ini.", Toast.LENGTH_SHORT).show()
            false
        }
    }
}
