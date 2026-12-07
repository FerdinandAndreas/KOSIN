package com.kosin.app.data.remote.dto

data class RoomUiModel(
    val id: String,
    val name: String, // e.g. "Kamar A1"
    val floor: String, // e.g. "Lantai 1"
    val typeName: String, // e.g. "Tipe Standar"
    val size: String = "3 x 3 m",
    val priceIdr: Int,
    val isAvailable: Boolean,
    val facilities: List<String> = listOf("Kasur", "Lemari", "Meja Belajar")
)

data class KosUiModel(
    val id: String,
    val name: String,
    val propertyType: String, // "putra", "putri", "campur"
    val district: String, // "Taman", "Kartoharjo", "Manguharjo"
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val priceIdr: Int,
    val imageUrl: String,
    val additionalImages: List<String> = emptyList(),
    val availableRooms: Int,
    val totalRooms: Int = 8,
    val isFavorite: Boolean = false,
    val rating: Float = 4.8f,
    val reviewCount: Int = 18,
    val facilities: List<String> = listOf("WiFi", "AC", "KM Dalam", "Parkir Motor"),
    val description: String = "Kos nyaman, bersih, dan aman di lingkungan strategis Kota Madiun. Dekat dengan kampus, fasilitas umum, minimarket, dan pusat kuliner.",
    val ownerName: String = "Pemilik Kos",
    val ownerPhone: String = "",
    val ownerId: String = "",
    val primaryBadge: String? = null,
    val secondaryBadge: String? = null,
    val rules: List<String> = emptyList(),
    val rooms: List<RoomUiModel> = emptyList(),
    val createdAt: Long = 0L,
    val paymentBankName: String = "",
    val paymentAccountNumber: String = "",
    val paymentAccountName: String = "",
    val paymentQrisName: String = "",
    val paymentQrisUrl: String = ""
)

data class KosInquiryItem(
    val id: String = "",
    val kosId: String = "",
    val kosName: String = "",
    val kosAddress: String = "",
    val kosImageUrl: String = "",
    val priceMonthlyIdr: Int = 0,
    val ownerId: String = "",
    val userId: String = "",
    val applicantName: String = "",
    val applicantPhone: String = "",
    val message: String = "",
    val status: String = "Menunggu",
    val createdAt: Long = 0L
)
