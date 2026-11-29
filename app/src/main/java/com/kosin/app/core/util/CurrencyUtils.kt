package com.kosin.app.core.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object CurrencyUtils {
    private val indonesiaSymbols = DecimalFormatSymbols(Locale.forLanguageTag("id-ID")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    fun formatRupiah(amount: Int): String {
        return formatRupiah(amount.toLong())
    }

    fun formatRupiah(amount: Long): String {
        val formatter = DecimalFormat("#,##0", indonesiaSymbols)
        return "Rp ${formatter.format(amount)}"
    }
}
