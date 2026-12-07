package com.kosin.app.presentation.owner.model

import android.net.Uri

/**
 * Data formulir multi-langkah Registrasi Pemilik Kos (imutabel agar perubahan state selalu lewat ViewModel).
 */
data class OwnerRegistrationData(
    // Step 1: Data Diri
    val fullName: String = "",
    val email: String = "",
    val nik: String = "",
    val whatsapp: String = "",
    val domicileAddress: String = "",
    val ktpPhotoUri: Uri? = null,
    val ktpAssetName: String = "ktp.webp",

    // Step 2: Informasi Kos
    val kosName: String = "",
    val kosAddress: String = "",
    val district: String = "Kartoharjo",
    val latitude: Double = -7.6298,
    val longitude: Double = 111.5239,
    val propertyType: String = "Campur",
    val totalRooms: Int = 0,
    val priceMonthly: Int = 0,
    val rules: List<String> = listOf(
        "Batas jam bertamu 22.00 WIB",
        "Dilarang merokok di kamar",
        "Tamu lawan jenis di ruang tamu",
        "Dilarang membawa hewan peliharaan"
    ),
    val rulesText: String = "",
    val facilities: List<String> = listOf("Wi-Fi", "Parkir", "AC", "Kamar Mandi Dalam", "Dapur"),

    // Step 3: Dokumen, Rekening Utama & QRIS
    val selfiePhotoUri: Uri? = null,
    val selfieAssetName: String = "Selfie.webp",
    val bankName: String = "BCA",
    val bankAccountNumber: String = "",
    val bankAccountName: String = "",
    val qrisPhotoUri: Uri? = null,
    val qrisImageUrl: String = "",
    val qrisName: String = "",
    val isAgreed: Boolean = false
)
