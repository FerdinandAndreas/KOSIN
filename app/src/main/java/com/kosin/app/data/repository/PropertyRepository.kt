package com.kosin.app.data.repository

import android.util.Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.remote.dto.RoomUiModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PropertyRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val TAG = "PropertyRepository"
        val DUMMY_KOS_IDS = setOf(
            "kos-putra-madiun-jaya",
            "kos-melati-indah",
            "kos-omah-arunika",
            "kos-asri-residence",
            "kos-putri-graha-asri",
            "kos-melati-indah-populer",
            "kos-sultan-ageng",
            "kos-taman-sari",
            "kos-paviliun-madiun-indah",
            "kos-putra-mandiri"
        )
    }

    // Properti kos baru yang didaftarkan pemilik di aplikasi
    private val _createdProperties = MutableStateFlow<List<KosUiModel>>(emptyList())
    val createdProperties: StateFlow<List<KosUiModel>> = _createdProperties.asStateFlow()

    // Set ID favorit aktif
    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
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
     * Mengambil daftar kos yang sudah terbit (published) langsung dari Firebase Firestore.
     * Hanya menampilkan kos asli yang didaftarkan pemilik dan membersihkan sisa data dummy.
     */
    suspend fun getPublishedProperties(): List<KosUiModel> = withContext(Dispatchers.IO) {
        val created = _createdProperties.value.filter { it.id !in DUMMY_KOS_IDS }
        try {
            Log.d(TAG, "Fetching properties from Firebase Firestore...")
            val snapshot = firestore.collection("properties")
                .whereEqualTo("status", "published")
                .get()
                .await()

            if (!snapshot.isEmpty) {
                // Bersihkan dokumen dummy lama dari Firestore jika ada
                snapshot.documents.forEach { doc ->
                    if (doc.id in DUMMY_KOS_IDS) {
                        try {
                            firestore.collection("properties").document(doc.id).delete()
                        } catch (_: Exception) {}
                    }
                }

                val remoteList = snapshot.documents
                    .filter { it.id !in DUMMY_KOS_IDS }
                    .mapNotNull { doc ->
                        mapDocumentToUiModel(doc).copy(
                            isFavorite = _favoriteIds.value.contains(doc.id)
                        )
                    }
                val createdIds = created.map { it.id }.toSet()
                return@withContext created + remoteList.filter { it.id !in createdIds }
            } else {
                return@withContext created
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error connecting to Firestore: ${e.message}", e)
            return@withContext created
        }
    }

    /**
     * Mengambil daftar kos yang dimiliki oleh pemilik tertentu dari Firestore.
     */
    suspend fun getOwnerProperties(ownerId: String): List<KosUiModel> = withContext(Dispatchers.IO) {
        val created = _createdProperties.value.filter { it.id !in DUMMY_KOS_IDS }
        if (ownerId.isNotBlank()) {
            try {
                val snapshot = firestore.collection("properties")
                    .whereEqualTo("ownerId", ownerId)
                    .get()
                    .await()

                if (!snapshot.isEmpty) {
                    val remoteList = snapshot.documents
                        .filter { it.id !in DUMMY_KOS_IDS }
                        .mapNotNull { doc ->
                            mapDocumentToUiModel(doc).copy(
                                isFavorite = _favoriteIds.value.contains(doc.id)
                            )
                        }
                    val createdIds = created.map { it.id }.toSet()
                    return@withContext created + remoteList.filter { it.id !in createdIds }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching owner properties from Firestore: ${e.message}", e)
            }
        }
        return@withContext created
    }

    /**
     * Mendaftarkan properti kos baru ke memori reaktif dan menyinkronkan ke Firebase Firestore.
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
        val newId = "kos-" + UUID.randomUUID().toString().take(8)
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
            rules = if (rules.isNotEmpty()) rules else listOf("Gerbang malam 23:00", "Kamar dilarang merokok", "Tamu lawan jenis di lobi", "Hewan peliharaan tidak diizinkan"),
            rooms = listOf(
                RoomUiModel(id = "$newId-r1", name = "Kamar 01", floor = "Lantai 1", typeName = "Standar", size = "3 x 3 m", priceIdr = priceMonthly, isAvailable = true),
                RoomUiModel(id = "$newId-r2", name = "Kamar 02", floor = "Lantai 1", typeName = "Standar", size = "3 x 3 m", priceIdr = priceMonthly, isAvailable = true),
                RoomUiModel(id = "$newId-r3", name = "Kamar 03", floor = "Lantai 1", typeName = "Standar", size = "3 x 3 m", priceIdr = priceMonthly, isAvailable = true),
                RoomUiModel(id = "$newId-r4", name = "Kamar 04", floor = "Lantai 1", typeName = "Standar", size = "3 x 3 m", priceIdr = priceMonthly, isAvailable = true)
            )
        )

        // 1. Simpan di daftar lokal reaktif agar instan muncul di Beranda & Katalog
        _createdProperties.value = listOf(newKosUiModel) + _createdProperties.value

        // 2. Sinkronisasi ke Firestore
        try {
            val propData = hashMapOf(
                "id" to newId,
                "ownerId" to ownerId,
                "ownerName" to ownerName,
                "name" to name,
                "propertyType" to normalizedType,
                "category" to category,
                "description" to description,
                "rules" to rules,
                "address" to address,
                "district" to district,
                "city" to "Madiun",
                "latitude" to latitude,
                "longitude" to longitude,
                "contactWhatsapp" to contactWhatsapp,
                "priceMonthlyIdr" to priceMonthly,
                "imageUrl" to primaryPhoto,
                "additionalImages" to photoUris,
                "facilities" to facilities,
                "totalRooms" to 4,
                "availableRooms" to 4,
                "rating" to 5.0,
                "status" to "published",
                "createdAt" to System.currentTimeMillis()
            )
            firestore.collection("properties").document(newId).set(propData).await()
            Log.i(TAG, "Sukses menyimpan kos baru ke Firestore: $name")
        } catch (e: Exception) {
            Log.w(TAG, "Sync remote Firestore gagal, properti tetap aktif di lokal: ${e.message}", e)
        }

        Result.success(newKosUiModel)
    }

    /**
     * Mengambil detail lengkap kos berdasarkan ID (beserta daftar unit kamar).
     */
    suspend fun getPropertyDetail(kosId: String): KosUiModel? = withContext(Dispatchers.IO) {
        if (kosId in DUMMY_KOS_IDS) return@withContext null
        try {
            val doc = firestore.collection("properties").document(kosId).get().await()
            if (doc.exists()) {
                val kos = mapDocumentToUiModel(doc)
                return@withContext kos.copy(isFavorite = _favoriteIds.value.contains(kosId))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching property detail from Firestore: ${e.message}", e)
        }

        // Cari di daftar properti lokal yang baru dibuat
        return@withContext _createdProperties.value.find { it.id == kosId }
    }

    private fun mapDocumentToUiModel(doc: DocumentSnapshot): KosUiModel {
        val id = doc.getString("id") ?: doc.id
        val name = doc.getString("name") ?: "Kos Madiun"
        val propertyType = doc.getString("propertyType") ?: "campur"
        val district = doc.getString("district") ?: "Taman"
        val address = doc.getString("address") ?: "Kota Madiun"
        val latitude = doc.getDouble("latitude") ?: -7.6298
        val longitude = doc.getDouble("longitude") ?: 111.5239
        val priceIdr = (doc.getLong("priceMonthlyIdr") ?: doc.getLong("priceIdr") ?: 650000L).toInt()
        val defaultImage = doc.getString("imageUrl") ?: "file:///android_asset/kos_putra_madiun_jaya.png"
        val facilities = (doc.get("facilities") as? List<*>)?.mapNotNull { it?.toString() } ?: listOf("WiFi", "AC", "KM Dalam")
        val totalRooms = (doc.getLong("totalRooms") ?: 4L).toInt()
        val availableRooms = (doc.getLong("availableRooms") ?: 2L).toInt()
        val rating = (doc.getDouble("rating") ?: 4.8).toFloat()
        val rules = (doc.get("rules") as? List<*>)?.mapNotNull { it?.toString() }?.filter { it.isNotBlank() }
            ?: listOf("Gerbang malam 23:00", "Kamar dilarang merokok", "Tamu lawan jenis di lobi", "Hewan peliharaan tidak diizinkan")

        return KosUiModel(
            id = id,
            name = name,
            propertyType = propertyType,
            district = district,
            address = address,
            latitude = latitude,
            longitude = longitude,
            priceIdr = priceIdr,
            imageUrl = defaultImage,
            availableRooms = availableRooms,
            totalRooms = totalRooms,
            isFavorite = _favoriteIds.value.contains(id),
            rating = rating,
            reviewCount = 18,
            primaryBadge = doc.getString("primaryBadge") ?: "Baru Terdaftar",
            secondaryBadge = doc.getString("secondaryBadge") ?: propertyType.replaceFirstChar { it.uppercase() },
            facilities = facilities,
            description = doc.getString("description") ?: "Kos nyaman, bersih, dan aman di lingkungan strategis Kota Madiun.",
            ownerName = doc.getString("ownerName") ?: "Pemilik Kos Madiun",
            ownerPhone = doc.getString("contactWhatsapp") ?: doc.getString("ownerPhone") ?: "6287757771142",
            rules = rules,
            rooms = listOf(
                RoomUiModel(id = "$id-r1", name = "Kamar A1", floor = "Lantai 1", typeName = "Tipe Standar", size = "3 x 3 m", priceIdr = priceIdr, isAvailable = true),
                RoomUiModel(id = "$id-r2", name = "Kamar A2", floor = "Lantai 1", typeName = "Tipe Standar", size = "3 x 3 m", priceIdr = priceIdr, isAvailable = true),
                RoomUiModel(id = "$id-r3", name = "Kamar A3", floor = "Lantai 1", typeName = "Tipe Standar", size = "3 x 3 m", priceIdr = priceIdr, isAvailable = false),
                RoomUiModel(id = "$id-r4", name = "Kamar A4", floor = "Lantai 1", typeName = "Tipe Standar", size = "3 x 3 m", priceIdr = priceIdr, isAvailable = false)
            )
        )
    }

    /**
     * Data fallback dinonaktifkan agar tidak ada data dummy yang menumpuk.
     */
    fun getFallbackMadiunProperties(): List<KosUiModel> = emptyList()
}
