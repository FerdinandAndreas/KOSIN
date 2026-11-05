package com.kosin.app.data.repository

import android.util.Log
import com.kosin.app.BuildConfig
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.remote.dto.PropertyEntity
import com.kosin.app.data.remote.dto.RoomEntity
import com.kosin.app.data.remote.dto.RoomUiModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PropertyRepository @Inject constructor(
    private val supabaseClient: SupabaseClient
) {
    companion object {
        private const val TAG = "PropertyRepository"
    }

    // Properti kos baru yang didaftarkan pemilik di aplikasi
    private val _createdProperties = MutableStateFlow<List<KosUiModel>>(emptyList())
    val createdProperties: StateFlow<List<KosUiModel>> = _createdProperties.asStateFlow()

    // Set ID favorit aktif
    private val _favoriteIds = MutableStateFlow<Set<String>>(setOf("kos-sultan-ageng", "kos-taman-sari", "kos-paviliun-madiun-indah"))
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    fun toggleFavorite(propertyId: String) {
        val current = _favoriteIds.value.toMutableSet()
        if (current.contains(propertyId)) {
            current.remove(propertyId)
        } else {
            current.add(propertyId)
        }
        _favoriteIds.value = current
    }

    fun isFavorite(propertyId: String): Boolean {
        return _favoriteIds.value.contains(propertyId)
    }

    /**
     * Mengambil daftar kos yang sudah terbit (published) di Kota Madiun langsung dari Supabase.
     * Jika terjadi kegagalan jaringan atau database belum terisi, otomatis menggunakan data seed Madiun.
     */
    suspend fun getPublishedProperties(): List<KosUiModel> = withContext(Dispatchers.IO) {
        val created = _createdProperties.value
        try {
            Log.d(TAG, "Fetching properties from Supabase: ${BuildConfig.SUPABASE_URL}")
            val properties = supabaseClient.from("properties")
                .select {
                    filter {
                        eq("status", "published")
                    }
                }
                .decodeList<PropertyEntity>()

            if (properties.isNotEmpty()) {
                Log.d(TAG, "Successfully fetched ${properties.size} properties from Supabase!")
                val remoteList = properties.map { entity ->
                    mapEntityToUiModel(entity).copy(
                        isFavorite = _favoriteIds.value.contains(entity.id)
                    )
                }
                val createdIds = created.map { it.id }.toSet()
                return@withContext created + remoteList.filter { it.id !in createdIds }
            } else {
                Log.w(TAG, "Database query returned 0 rows. Using default Kota Madiun properties.")
                return@withContext created + getFallbackMadiunProperties().map {
                    it.copy(isFavorite = _favoriteIds.value.contains(it.id))
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error connecting to Supabase: ${e.message}. Using fallback data.", e)
            return@withContext created + getFallbackMadiunProperties().map {
                it.copy(isFavorite = _favoriteIds.value.contains(it.id))
            }
        }
    }

    /**
     * Mengambil daftar kos yang dimiliki oleh pemilik tertentu.
     * Dimulai dari KOSONG (0) dan bertambah setelah pemilik mendaftarkan kos.
     */
    suspend fun getOwnerProperties(ownerId: String): List<KosUiModel> = withContext(Dispatchers.IO) {
        val created = _createdProperties.value
        val validOwnerUuid = try {
            if (ownerId.isNotBlank()) UUID.fromString(ownerId).toString() else null
        } catch (_: Exception) {
            null
        }

        if (validOwnerUuid != null) {
            try {
                val properties = supabaseClient.from("properties")
                    .select {
                        filter {
                            eq("owner_id", validOwnerUuid)
                        }
                    }
                    .decodeList<PropertyEntity>()

                if (properties.isNotEmpty()) {
                    val remoteList = properties.map { entity ->
                        mapEntityToUiModel(entity).copy(
                            isFavorite = _favoriteIds.value.contains(entity.id)
                        )
                    }
                    val createdIds = created.map { it.id }.toSet()
                    return@withContext created + remoteList.filter { it.id !in createdIds }
                } else {
                    return@withContext created
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching owner properties: ${e.message}", e)
                return@withContext created
            }
        } else {
            // Pemilik belum login dengan UUID valid / baru mendaftar: kembalikan kos yang baru dibuat di sesi ini
            return@withContext created
        }
    }

    /**
     * Mendaftarkan properti kos baru ke memori reaktif dan menyinkronkan ke Supabase.
     */
    suspend fun createProperty(
        ownerId: String,
        ownerName: String,
        name: String,
        propertyType: String,
        category: String,
        description: String,
        address: String,
        district: String,
        latitude: Double,
        longitude: Double,
        priceMonthly: Int,
        depositPrice: Int,
        facilities: List<String>,
        rules: List<String>,
        photoUris: List<String>,
        contactWhatsapp: String = "6287757771142"
    ): Result<KosUiModel> = withContext(Dispatchers.IO) {
        val newId = UUID.randomUUID().toString()
        val effectiveOwnerId = try {
            if (ownerId.isNotBlank()) UUID.fromString(ownerId).toString() else "b0000000-0000-0000-0000-000000000001"
        } catch (_: Exception) {
            "b0000000-0000-0000-0000-000000000001"
        }
        val primaryPhoto = photoUris.firstOrNull() ?: "https://images.unsplash.com/photo-1555854877-bab0e564b8d5?w=600&auto=format&fit=crop&q=80"
        val normalizedType = if (propertyType.contains("Putri", true)) "putri" else if (propertyType.contains("Putra", true)) "putra" else "campur"

        val newKosUiModel = KosUiModel(
            id = newId,
            name = name,
            propertyType = normalizedType,
            district = district,
            address = address,
            latitude = latitude,
            longitude = longitude,
            priceIdr = priceMonthly,
            imageUrl = primaryPhoto,
            additionalImages = photoUris,
            availableRooms = 4,
            totalRooms = 4,
            isFavorite = false,
            rating = 5.0f,
            reviewCount = 0,
            facilities = if (facilities.isNotEmpty()) facilities else listOf("WiFi", "Parkir Motor", "Dapur Bersama"),
            description = description.ifBlank { "Kos nyaman dan bersih di Kota Madiun." },
            ownerName = ownerName.ifBlank { "Pemilik Kos" },
            ownerPhone = contactWhatsapp,
            primaryBadge = "Baru Terdaftar",
            rooms = listOf(
                RoomUiModel(id = "$newId-r1", name = "Kamar 01", floor = "Lantai 1", typeName = "Standar", size = "3 x 3 m", priceIdr = priceMonthly, isAvailable = true),
                RoomUiModel(id = "$newId-r2", name = "Kamar 02", floor = "Lantai 1", typeName = "Standar", size = "3 x 3 m", priceIdr = priceMonthly, isAvailable = true),
                RoomUiModel(id = "$newId-r3", name = "Kamar 03", floor = "Lantai 1", typeName = "Standar", size = "3 x 3 m", priceIdr = priceMonthly, isAvailable = true),
                RoomUiModel(id = "$newId-r4", name = "Kamar 04", floor = "Lantai 1", typeName = "Standar", size = "3 x 3 m", priceIdr = priceMonthly, isAvailable = true)
            )
        )

        // 1. Simpan di daftar lokal reaktif agar instan muncul di Beranda, Portofolio & Katalog Pencari
        _createdProperties.value = listOf(newKosUiModel) + _createdProperties.value

        // 2. Sinkronisasi ke Supabase PostgreSQL
        try {
            // Pastikan entri owner_profiles tersedia
            try {
                supabaseClient.from("owner_profiles").upsert(
                    buildJsonObject {
                        put("user_id", effectiveOwnerId)
                        put("business_name", name)
                        put("whatsapp_number", contactWhatsapp)
                        put("bank_name", "Bank BRI")
                        put("bank_account_number", "0011-01-088921-50-2")
                        put("bank_account_name", ownerName.ifBlank { "Pemilik Kos" })
                        put("is_active", true)
                    }
                )
            } catch (e: Exception) {
                Log.w(TAG, "Upsert owner profile: ${e.message}")
            }

            // Insert baris properti
            supabaseClient.from("properties").insert(
                buildJsonObject {
                    put("id", newId)
                    put("owner_id", effectiveOwnerId)
                    put("name", name)
                    put("property_type", normalizedType)
                    put("description", description)
                    put("rules", rules.joinToString("\n"))
                    put("address", address)
                    put("district", district)
                    put("city", "Madiun")
                    put("latitude", latitude)
                    put("longitude", longitude)
                    put("contact_whatsapp", contactWhatsapp)
                    put("min_price_idr", priceMonthly)
                    put("status", "published")
                }
            )
            Log.i(TAG, "Sukses menyimpan kos baru ke database Supabase: $name")
        } catch (e: Exception) {
            Log.w(TAG, "Sync remote Supabase gagal, properti tetap aktif di lokal: ${e.message}", e)
        }

        Result.success(newKosUiModel)
    }

    /**
     * Mengambil detail lengkap kos berdasarkan ID (beserta daftar unit kamar).
     */
    suspend fun getPropertyDetail(kosId: String): KosUiModel? = withContext(Dispatchers.IO) {
        try {
            val property = supabaseClient.from("properties")
                .select {
                    filter {
                        eq("id", kosId)
                    }
                }
                .decodeList<PropertyEntity>()
                .firstOrNull()

            if (property != null) {
                val rooms = try {
                    supabaseClient.from("rooms")
                        .select {
                            filter {
                                eq("property_id", kosId)
                            }
                        }
                        .decodeList<RoomEntity>()
                        .map { room ->
                            RoomUiModel(
                                id = room.id,
                                name = room.name,
                                floor = "Lantai ${room.floor}",
                                typeName = "Tipe ${room.roomType}",
                                size = if (room.sizeM2 != null) "${room.sizeM2} m²" else "3 x 3 m",
                                priceIdr = room.priceIdr,
                                isAvailable = room.status == "available"
                            )
                        }
                } catch (e: Exception) {
                    emptyList()
                }

                return@withContext mapEntityToUiModel(property, rooms).copy(
                    isFavorite = _favoriteIds.value.contains(property.id)
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching property detail: ${e.message}", e)
        }

        // Cari di fallback jika tidak ada di remote
        return@withContext getFallbackMadiunProperties().find { it.id == kosId }?.copy(
            isFavorite = _favoriteIds.value.contains(kosId)
        )
    }

    private fun mapEntityToUiModel(
        entity: PropertyEntity,
        customRooms: List<RoomUiModel> = emptyList()
    ): KosUiModel {
        val defaultImage = when {
            entity.name.contains("Putra Madiun", ignoreCase = true) -> "file:///android_asset/kos_putra_madiun_jaya.png"
            entity.name.contains("Melati Indah", ignoreCase = true) -> "file:///android_asset/kos_melati_indah.png"
            entity.name.contains("Omah Arunika", ignoreCase = true) -> "file:///android_asset/kos_omah_arunika.png"
            entity.name.contains("Asri Residence", ignoreCase = true) -> "file:///android_asset/kos_asri_residence.png"
            entity.name.contains("Graha Asri", ignoreCase = true) -> "file:///android_asset/kos_putri_graha_asri.png"
            entity.name.contains("Sultan Ageng", ignoreCase = true) -> "https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?w=800&auto=format&fit=crop&q=80"
            entity.name.contains("Taman Sari", ignoreCase = true) -> "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=800&auto=format&fit=crop&q=80"
            entity.name.contains("Paviliun", ignoreCase = true) -> "https://images.unsplash.com/photo-1505693416388-ac5ce068fe85?w=800&auto=format&fit=crop&q=80"
            entity.propertyType.lowercase() == "putra" -> "https://images.unsplash.com/photo-1555854877-bab0e564b8d5?w=600&auto=format&fit=crop&q=80"
            entity.propertyType.lowercase() == "putri" -> "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=600&auto=format&fit=crop&q=80"
            else -> "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?w=600&auto=format&fit=crop&q=80"
        }

        val rooms = if (customRooms.isNotEmpty()) customRooms else listOf(
            RoomUiModel(
                id = "${entity.id}-r1",
                name = "Kamar A1",
                floor = "Lantai 1",
                typeName = "Tipe Standar",
                size = "3 x 3 m",
                priceIdr = entity.minPriceIdr,
                isAvailable = true,
                facilities = listOf("Kasur", "Lemari", "Kipas Angin")
            ),
            RoomUiModel(
                id = "${entity.id}-r2",
                name = "Kamar A2",
                floor = "Lantai 1",
                typeName = "Tipe Standar",
                size = "3 x 3 m",
                priceIdr = entity.minPriceIdr,
                isAvailable = false,
                facilities = listOf("Kasur", "Lemari", "Kipas Angin")
            ),
            RoomUiModel(
                id = "${entity.id}-r3",
                name = "Kamar B1 (AC)",
                floor = "Lantai 2",
                typeName = "Tipe Eksklusif AC",
                size = "3.5 x 4 m",
                priceIdr = entity.minPriceIdr + 200000,
                isAvailable = true,
                facilities = listOf("AC", "Kasur Springbed", "KM Dalam", "Meja Belajar")
            )
        )

        val availableCount = if (entity.name.contains("Paviliun", ignoreCase = true)) {
            0
        } else if (customRooms.isNotEmpty()) {
            rooms.count { it.isAvailable }
        } else {
            2
        }

        val primaryBadge = when {
            entity.name.contains("Putra Madiun", ignoreCase = true) -> "Dekat Kampus"
            entity.name.contains("Asri Residence", ignoreCase = true) -> "Dekat Kampus"
            entity.name.contains("Omah Arunika", ignoreCase = true) -> "Harga Bersahabat"
            entity.name.contains("Graha Asri", ignoreCase = true) -> "Populer"
            entity.name.contains("Melati Indah (Populer)", ignoreCase = true) -> "Populer"
            entity.name.contains("Melati Indah", ignoreCase = true) -> "Harga Bersahabat"
            entity.name.contains("Sultan Ageng", ignoreCase = true) -> "Business"
            entity.name.contains("Taman Sari", ignoreCase = true) -> "Pro"
            entity.name.contains("Paviliun", ignoreCase = true) -> "Business"
            entity.minPriceIdr <= 600000 -> "Harga Bersahabat"
            entity.minPriceIdr >= 750000 -> "Populer"
            else -> "Dekat Kampus"
        }

        val secondaryBadge = when {
            entity.name.contains("Taman Sari", ignoreCase = true) -> "Co Living"
            entity.name.contains("Paviliun", ignoreCase = true) -> "Bebas Jam Malam"
            else -> entity.propertyType.replaceFirstChar { it.uppercase() }
        }

        val facilities = when {
            entity.name.contains("Putra Madiun", ignoreCase = true) -> listOf("WiFi", "AC", "Parkir")
            entity.name.contains("Melati Indah", ignoreCase = true) -> listOf("WiFi", "KM Dalam")
            entity.name.contains("Omah Arunika", ignoreCase = true) -> listOf("WiFi", "KM Dalam")
            entity.name.contains("Asri Residence", ignoreCase = true) -> listOf("WiFi", "AC", "Parkir")
            entity.name.contains("Graha Asri", ignoreCase = true) -> listOf("WiFi", "AC", "KM Dalam")
            entity.name.contains("Sultan Ageng", ignoreCase = true) -> listOf("WiFi", "AC", "KM Dalam")
            entity.name.contains("Taman Sari", ignoreCase = true) -> listOf("WiFi", "Kasur", "Lemari")
            entity.name.contains("Paviliun", ignoreCase = true) -> listOf("Akses 24 Jam", "Parkir Luas")
            else -> listOf("WiFi", "AC", "KM Dalam")
        }

        val rating = when {
            entity.name.contains("Putra Madiun", ignoreCase = true) -> 4.6f
            entity.name.contains("Melati Indah (Populer)", ignoreCase = true) -> 4.8f
            entity.name.contains("Melati Indah", ignoreCase = true) -> 4.5f
            entity.name.contains("Omah Arunika", ignoreCase = true) -> 4.5f
            entity.name.contains("Asri Residence", ignoreCase = true) -> 4.6f
            entity.name.contains("Graha Asri", ignoreCase = true) -> 4.8f
            entity.name.contains("Sultan Ageng", ignoreCase = true) -> 4.8f
            entity.name.contains("Taman Sari", ignoreCase = true) -> 4.9f
            entity.name.contains("Paviliun", ignoreCase = true) -> 5.0f
            else -> 4.8f
        }

        return KosUiModel(
            id = entity.id,
            name = entity.name,
            propertyType = entity.propertyType,
            district = entity.district,
            address = entity.address,
            latitude = entity.latitude,
            longitude = entity.longitude,
            priceIdr = entity.minPriceIdr,
            imageUrl = defaultImage,
            availableRooms = availableCount,
            totalRooms = rooms.size,
            isFavorite = _favoriteIds.value.contains(entity.id),
            rating = rating,
            reviewCount = 18,
            primaryBadge = primaryBadge,
            secondaryBadge = secondaryBadge,
            facilities = facilities,
            description = entity.description ?: "Kos nyaman, bersih, dan aman di lingkungan strategis Kota Madiun.",
            ownerName = "Pemilik Kos Madiun",
            ownerPhone = entity.contactWhatsapp.ifBlank { "6287757771142" },
            rooms = rooms
        )
    }

    /**
     * Data realistis Kota Madiun (Sesuai Frame Figma Katalog Kos Node: 367:7233 & Homepage Node: 454:49)
     */
    fun getFallbackMadiunProperties(): List<KosUiModel> {
        return listOf(
            // 1. Kos Putra Madiun Jaya (Figma Homepage Card 1)
            KosUiModel(
                id = "kos-putra-madiun-jaya",
                name = "Kos Putra Madiun Jaya",
                propertyType = "putra",
                district = "Taman",
                address = "Jl. Serayu No. 8, Madiun",
                latitude = -7.644120,
                longitude = 111.537250,
                priceIdr = 600000,
                imageUrl = "file:///android_asset/kos_putra_madiun_jaya.png",
                additionalImages = listOf("file:///android_asset/kos_asri_residence.png"),
                availableRooms = 3,
                totalRooms = 10,
                isFavorite = false,
                rating = 4.6f,
                reviewCount = 28,
                primaryBadge = "Dekat Kampus",
                secondaryBadge = "Putra",
                facilities = listOf("WiFi", "AC", "Parkir"),
                description = "Kos Putra Madiun Jaya berada di lokasi strategis Jl. Serayu No. 8, Madiun, dekat dengan kawasan kampus. Dilengkapi fasilitas WiFi cepat, pendingin ruangan AC, dan area parkir aman.",
                ownerName = "Budi Santoso",
                ownerPhone = "6287757771142",
                rooms = listOf(
                    RoomUiModel("pmj-1", "Kamar 01", "Lantai 1", "Tipe AC", "3 x 3.5 m", 600000, true),
                    RoomUiModel("pmj-2", "Kamar 02", "Lantai 1", "Tipe AC", "3 x 3.5 m", 600000, true)
                )
            ),

            // 2. Kos Melati Indah (Figma Homepage Card 2)
            KosUiModel(
                id = "kos-melati-indah-1",
                name = "Kos Melati Indah",
                propertyType = "putri",
                district = "Kartoharjo",
                address = "Jl. Kartini No. 20, Madiun",
                latitude = -7.625120,
                longitude = 111.528410,
                priceIdr = 550000,
                imageUrl = "file:///android_asset/kos_melati_indah.png",
                additionalImages = listOf("file:///android_asset/kos_omah_arunika.png"),
                availableRooms = 2,
                totalRooms = 8,
                isFavorite = false,
                rating = 4.5f,
                reviewCount = 20,
                primaryBadge = "Harga Bersahabat",
                secondaryBadge = "Putri",
                facilities = listOf("WiFi", "Kamar Mandi Dalam"),
                description = "Hunian kos nyaman dan asri di Jl. Kartini No. 20, Madiun dengan harga terjangkau. Tersedia WiFi dan kamar mandi dalam.",
                ownerName = "Ibu Melati",
                ownerPhone = "6287757771142",
                rooms = listOf(
                    RoomUiModel("kmi1-1", "Kamar M1", "Lantai 1", "Tipe KM Dalam", "3 x 3 m", 550000, true)
                )
            ),

            // 3. Kos Melati Indah (Figma Homepage Card 3 - Populer)
            KosUiModel(
                id = "kos-melati-indah-2",
                name = "Kos Melati Indah",
                propertyType = "putri",
                district = "Kartoharjo",
                address = "Jl. Kartini No. 20, Madiun",
                latitude = -7.625120,
                longitude = 111.528410,
                priceIdr = 550000,
                imageUrl = "file:///android_asset/kos_melati_indah.png",
                additionalImages = listOf("file:///android_asset/kos_omah_arunika.png"),
                availableRooms = 1,
                totalRooms = 8,
                isFavorite = false,
                rating = 4.8f,
                reviewCount = 35,
                primaryBadge = "Populer",
                secondaryBadge = "Putri",
                facilities = listOf("WiFi", "Kamar Mandi Dalam"),
                description = "Kos favorit para mahasiswi di Madiun dengan fasilitas lengkap, WiFi super cepat, dan kamar mandi dalam.",
                ownerName = "Ibu Melati",
                ownerPhone = "6287757771142",
                rooms = listOf(
                    RoomUiModel("kmi2-1", "Kamar Utama", "Lantai 1", "Tipe Eksklusif", "3.5 x 3.5 m", 550000, true)
                )
            ),

            // 4. Omah Arunika (Figma Homepage Card 4)
            KosUiModel(
                id = "kos-omah-arunika",
                name = "Omah Arunika",
                propertyType = "campur",
                district = "Kartoharjo",
                address = "Jl. Kartini No. 20, Madiun",
                latitude = -7.626500,
                longitude = 111.529100,
                priceIdr = 550000,
                imageUrl = "file:///android_asset/kos_omah_arunika.png",
                additionalImages = listOf("file:///android_asset/kos_melati_indah.png"),
                availableRooms = 4,
                totalRooms = 12,
                isFavorite = false,
                rating = 4.5f,
                reviewCount = 19,
                primaryBadge = "Harga Bersahabat",
                secondaryBadge = "Campur",
                facilities = listOf("WiFi", "Kamar Mandi Dalam"),
                description = "Omah Arunika menawarkan kenyamanan tempat tinggal modern dan tenang di Kota Madiun dengan biaya terjangkau.",
                ownerName = "Hendra Wijaya",
                ownerPhone = "6287757771142",
                rooms = listOf(
                    RoomUiModel("oa-1", "Kamar Arunika 1", "Lantai 1", "Tipe Standar", "3 x 3 m", 550000, true)
                )
            ),

            // 5. Asri Residence (Figma Homepage Card 5)
            KosUiModel(
                id = "kos-asri-residence",
                name = "Asri Residence",
                propertyType = "putra",
                district = "Taman",
                address = "Jl. Serayu No. 8, Madiun",
                latitude = -7.643800,
                longitude = 111.536900,
                priceIdr = 600000,
                imageUrl = "file:///android_asset/kos_asri_residence.png",
                additionalImages = listOf("file:///android_asset/kos_putra_madiun_jaya.png"),
                availableRooms = 2,
                totalRooms = 10,
                isFavorite = false,
                rating = 4.6f,
                reviewCount = 22,
                primaryBadge = "Dekat Kampus",
                secondaryBadge = "Putra",
                facilities = listOf("WiFi", "AC", "Parkir"),
                description = "Asri Residence berada di jalan Serayu yang sangat dekat dengan berbagai kampus di Madiun. Lingkungan aman dan kondusif.",
                ownerName = "Pak Slamet",
                ownerPhone = "6287757771142",
                rooms = listOf(
                    RoomUiModel("ar-1", "Kamar Asri 1", "Lantai 1", "Tipe AC", "3 x 3 m", 600000, true)
                )
            ),

            // 6. Kos Putri Graha Asri (Figma Homepage Card 6)
            KosUiModel(
                id = "kos-putri-graha-asri",
                name = "Kos Putri Graha Asri",
                propertyType = "putri",
                district = "Taman",
                address = "Jl. Diponegoro Gg. Melati No. 12, ...",
                latitude = -7.635120,
                longitude = 111.534250,
                priceIdr = 750000,
                imageUrl = "file:///android_asset/kos_putri_graha_asri.png",
                additionalImages = listOf("file:///android_asset/kos_melati_indah.png"),
                availableRooms = 3,
                totalRooms = 14,
                isFavorite = false,
                rating = 4.8f,
                reviewCount = 42,
                primaryBadge = "Populer",
                secondaryBadge = "Putri",
                facilities = listOf("WiFi", "AC", "KM Dalam"),
                description = "Kos Putri Graha Asri merupakan kos favorit di Jl. Diponegoro dengan fasilitas AC, WiFi, dan kamar mandi dalam.",
                ownerName = "Ibu Graha",
                ownerPhone = "6287757771142",
                rooms = listOf(
                    RoomUiModel("pga-1", "Kamar Graha 01", "Lantai 1", "Tipe Eksklusif", "3.5 x 4 m", 750000, true)
                )
            ),

            // 3. Kos Exclusive Family (Card 3 di Katalog Kos - Figma)
            KosUiModel(
                id = "kos-exclusive-family",
                name = "Kos Exclusive Family",
                propertyType = "campur",
                district = "Taman",
                address = "Jl. Serayu No. 8, Madiun",
                latitude = -7.644120,
                longitude = 111.537250,
                priceIdr = 1500000,
                imageUrl = "https://images.unsplash.com/photo-1595526114035-0d45ed16cfbf?w=800&auto=format&fit=crop&q=80",
                additionalImages = listOf(
                    "https://images.unsplash.com/photo-1505693416388-ac5ce068fe85?w=800&auto=format&fit=crop&q=80"
                ),
                availableRooms = 2,
                totalRooms = 6,
                isFavorite = false,
                rating = 4.8f,
                reviewCount = 24,
                primaryBadge = "Business",
                secondaryBadge = "Campur",
                facilities = listOf("Springbed", "Smart TV"),
                description = "Kos eksklusif dua lantai di Jl. Serayu No. 8 Madiun. Kamar berukuran lega dengan ranjang springbed premium, Smart TV, AC, dan privasi tinggi.",
                ownerName = "Ibu Maria",
                ownerPhone = "6287757771142",
                rooms = listOf(
                    RoomUiModel("ef-1", "Suite Deluxe", "Lantai 1", "Tipe Suite", "4 x 5 m", 1500000, true)
                )
            ),

            // 4. Kos Harmoni (Card 4 di Katalog Kos - Figma)
            KosUiModel(
                id = "kos-harmoni",
                name = "Kos Harmoni",
                propertyType = "putri",
                district = "Kartoharjo",
                address = "Jl. Melati No. 3, Madiun",
                latitude = -7.621400,
                longitude = 111.521800,
                priceIdr = 900000,
                imageUrl = "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?w=800&auto=format&fit=crop&q=80",
                additionalImages = listOf(
                    "https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?w=800&auto=format&fit=crop&q=80"
                ),
                availableRooms = 3,
                totalRooms = 9,
                isFavorite = false,
                rating = 4.6f,
                reviewCount = 15,
                primaryBadge = "Pro",
                secondaryBadge = "Putri",
                facilities = listOf("WiFi", "Meja Belajar"),
                description = "Kos putri asri dan tenang di Jl. Melati No. 3 Kartoharjo Madiun. Dilengkapi meja belajar luas, kasur empuk, WiFi berkecepatan tinggi, dan penjagaan aman.",
                ownerName = "Ibu Susi",
                ownerPhone = "6287757771142",
                rooms = listOf(
                    RoomUiModel("kh-1", "Kamar 01", "Lantai 1", "Tipe Standar Meja", "3.5 x 3.5 m", 900000, true)
                )
            ),

            // 5. Kos Sultan Ageng (Card 1 di Favorit - Image #3)
            KosUiModel(
                id = "kos-sultan-ageng",
                name = "Kos Sultan Ageng",
                propertyType = "putri",
                district = "Kartoharjo",
                address = "Jl. Ring Road Barat No. 44, Kartoharjo, Ma",
                latitude = -7.618340,
                longitude = 111.512410,
                priceIdr = 800000,
                imageUrl = "https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?w=800&auto=format&fit=crop&q=80",
                availableRooms = 2,
                totalRooms = 10,
                isFavorite = true,
                rating = 4.8f,
                reviewCount = 28,
                primaryBadge = "Business",
                secondaryBadge = "Putri",
                facilities = listOf("WiFi", "AC", "KM Dalam"),
                description = "Kos putri eksklusif dengan fasilitas lengkap di Kartoharjo Madiun. Kamar tidur nyaman dengan pendingin ruangan AC.",
                ownerName = "Ibu Ageng",
                ownerPhone = "6287757771142"
            ),

            // 6. Kos Taman Sari (Card 2 di Favorit - Image #3)
            KosUiModel(
                id = "kos-taman-sari",
                name = "Kos Taman Sari",
                propertyType = "campur",
                district = "Taman",
                address = "Jl. Taman Asri No. 12, Taman, Madiun",
                latitude = -7.635120,
                longitude = 111.534250,
                priceIdr = 750000,
                imageUrl = "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267?w=800&auto=format&fit=crop&q=80",
                additionalImages = listOf(
                    "https://images.unsplash.com/photo-1595526114035-0d45ed16cfbf?w=800&auto=format&fit=crop&q=80"
                ),
                availableRooms = 2,
                totalRooms = 8,
                isFavorite = true,
                rating = 4.9f,
                reviewCount = 18,
                primaryBadge = "Pro",
                secondaryBadge = "Co Living",
                facilities = listOf("WiFi", "Kasur", "Lemari"),
                description = "Hunian kos nyaman di Jl. Taman Asri No. 12 Taman, Madiun. Dekat pusat pertokoan dan kuliner, dilengkapi kamar mandi dalam serta internet WiFi.",
                ownerName = "Bapak Hendra",
                ownerPhone = "6287757771142"
            ),

            // 7. Paviliun Madiun Indah (Card 3 di Favorit - Image #3)
            KosUiModel(
                id = "kos-paviliun-madiun-indah",
                name = "Paviliun Madiun Indah",
                propertyType = "putra",
                district = "Manguharjo",
                address = "Jl. Pahlawan Gg. 3, Manguharjo, Madiun",
                latitude = -7.628900,
                longitude = 111.524500,
                priceIdr = 950000,
                imageUrl = "https://images.unsplash.com/photo-1505693416388-ac5ce068fe85?w=800&auto=format&fit=crop&q=80",
                availableRooms = 0,
                totalRooms = 6,
                isFavorite = true,
                rating = 5.0f,
                reviewCount = 42,
                primaryBadge = "Business",
                secondaryBadge = "Bebas Jam Malam",
                facilities = listOf("Akses 24 Jam", "Parkir Luas"),
                description = "Paviliun eksklusif di pusat kota Madiun dengan kebebasan akses 24 jam dan keamanan terjamin.",
                ownerName = "Pak Wardoyo",
                ownerPhone = "6287757771142"
            ),

            // 7. Kos Griya Asri Magetan (Kawasan Magetan)
            KosUiModel(
                id = "kos-magetan-asri",
                name = "Kos Griya Asri Magetan",
                propertyType = "campur",
                district = "Magetan",
                address = "Jl. Yos Sudarso No. 18, Magetan",
                latitude = -7.653400,
                longitude = 111.328300,
                priceIdr = 650000,
                imageUrl = "https://images.unsplash.com/photo-1555854877-bab0e564b8d5?w=800&auto=format&fit=crop&q=80",
                availableRooms = 2,
                totalRooms = 6,
                isFavorite = false,
                rating = 4.8f,
                reviewCount = 19,
                primaryBadge = "Pro",
                secondaryBadge = "Magetan",
                facilities = listOf("WiFi", "Kasur", "Parkir"),
                description = "Kos asri dan sejuk di pusat kota Magetan, dekat alun-alun dan fasilitas umum. Lingkungan tenang, aman, dan nyaman.",
                ownerName = "Bapak Danu",
                ownerPhone = "6287757771142"
            )
        )
    }
}
