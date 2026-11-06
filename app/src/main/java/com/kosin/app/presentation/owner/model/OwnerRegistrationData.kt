package com.kosin.app.presentation.owner.model

import android.net.Uri

/**
 * Data formulir multi-langkah Registrasi Pemilik Kos
 */
data class OwnerRegistrationData(
    // Step 1: Data Diri
    var fullName: String = "Kuswanto Hadi Wijaya",
    var email: String = "",
    var nik: String = "3519012345678001",
    var whatsapp: String = "0800 1263 1284",
    var domicileAddress: String = "Jl. Anggrek No. 04 Madiun",
    var ktpPhotoUri: Uri? = null,
    var ktpAssetName: String = "ktp.webp",

    // Step 2: Informasi Kos
    var kosName: String = "Kos Putra Mandiri",
    var kosAddress: String = "Jl. Cokroaminoto No.45 Madiun",
    var latitude: Double = -7.6298,
    var longitude: Double = 111.5239,
    var propertyType: String = "Putra", // Campur, Putra, Putri
    var totalRooms: Int = 12,
    var facilities: MutableList<String> = mutableListOf("Wi-Fi", "Parkir", "AC", "Kamar Mandi Dalam", "Dapur"),

    // Step 3: Dokumen & Rekening
    var selfiePhotoUri: Uri? = null,
    var selfieAssetName: String = "Selfie.webp",
    var bankName: String = "BCA",
    var bankAccountNumber: String = "1234567890",
    var bankAccountName: String = "Kuswanto Hadi Wijaya",
    var isAgreed: Boolean = true
)
