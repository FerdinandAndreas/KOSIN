package com.kosin.app.presentation.owner.model

import android.net.Uri

/**
 * Data formulir multi-langkah Registrasi Pemilik Kos
 */
data class OwnerRegistrationData(
    // Step 1: Data Diri (Text field kosong untuk diisi manual, foto KTP tetap otomatis)
    var fullName: String = "",
    var email: String = "",
    var nik: String = "",
    var whatsapp: String = "",
    var domicileAddress: String = "",
    var ktpPhotoUri: Uri? = null,
    var ktpAssetName: String = "ktp.webp",

    // Step 2: Informasi Kos (Text field kosong, pilihan buttongroup tipe kos, fasilitas, & peta GPS tetap aktif otomatis)
    var kosName: String = "",
    var kosAddress: String = "",
    var latitude: Double = -7.6298,
    var longitude: Double = 111.5239,
    var propertyType: String = "Putra", // Buttongroup default: Putra
    var totalRooms: Int = 0,
    var priceMonthly: Int = 0,
    var rules: MutableList<String> = mutableListOf("Batas jam bertamu 22.00 WIB", "Dilarang merokok di kamar", "Tamu lawan jenis di ruang tamu", "Dilarang membawa hewan peliharaan"),
    var rulesText: String = "",
    var facilities: MutableList<String> = mutableListOf("Wi-Fi", "Parkir", "AC", "Kamar Mandi Dalam", "Dapur"),

    // Step 3: Dokumen & Rekening (Text field rekening kosong, pilihan bank, foto selfie, & persetujuan tetap otomatis)
    var selfiePhotoUri: Uri? = null,
    var selfieAssetName: String = "Selfie.webp",
    var bankName: String = "BCA",
    var bankAccountNumber: String = "",
    var bankAccountName: String = "",
    var isAgreed: Boolean = true
)
