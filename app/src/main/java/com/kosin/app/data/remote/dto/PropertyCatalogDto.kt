package com.kosin.app.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PropertyCatalogDto(
    val id: String,
    val name: String,
    @SerialName("property_type") val propertyType: String,
    val district: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    @SerialName("min_price_idr") val minPriceIdr: Int,
    @SerialName("cover_path") val coverPath: String? = null,
    @SerialName("available_rooms") val availableRooms: Long = 0
)

@Serializable
data class PropertyEntity(
    val id: String,
    val name: String,
    @SerialName("property_type") val propertyType: String = "campur",
    val description: String? = null,
    val rules: String? = null,
    val address: String = "",
    val district: String = "Taman",
    val city: String = "Madiun",
    val latitude: Double = -7.644120,
    val longitude: Double = 111.537250,
    @SerialName("contact_whatsapp") val contactWhatsapp: String = "",
    @SerialName("min_price_idr") val minPriceIdr: Int = 0,
    val status: String = "published"
)

@Serializable
data class PropertyPhotoEntity(
    val id: String,
    @SerialName("property_id") val propertyId: String,
    @SerialName("storage_path") val storagePath: String,
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("is_cover") val isCover: Boolean = false
)

@Serializable
data class RoomEntity(
    val id: String,
    @SerialName("property_id") val propertyId: String,
    val name: String,
    @SerialName("room_type") val roomType: String = "Standar",
    val floor: Int = 1,
    @SerialName("size_m2") val sizeM2: Double? = null,
    val capacity: Int = 1,
    @SerialName("price_idr") val priceIdr: Int,
    val description: String? = null,
    val status: String = "available"
)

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
    val ownerName: String = "Budi Santoso",
    val ownerPhone: String = "6287757771142",
    val primaryBadge: String? = null,
    val secondaryBadge: String? = null,
    val rules: List<String> = listOf("Gerbang malam 23:00", "Kamar dilarang merokok", "Tamu lawan jenis di lobi", "Hewan peliharaan tidak diizinkan"),
    val rooms: List<RoomUiModel> = emptyList()
)
