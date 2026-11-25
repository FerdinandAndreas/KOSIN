package com.kosin.app.data.repository

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.kosin.app.data.local.SessionManager
import com.kosin.app.data.model.UserProfile
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.remote.dto.RoomUiModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PropertyRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val firebaseAuth: FirebaseAuth,
    private val sessionManager: SessionManager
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

    private val repositoryScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val favoritesMutex = Mutex()
    private val initialFavoritesReady = CompletableDeferred<Unit>()
    private var currentFavoriteScopeKey: String? = null

    // Cache properti terbaru di memori agar snapshot favorit selalu lengkap
    private val _knownProperties = MutableStateFlow<List<KosUiModel>>(emptyList())

    // Properti kos baru yang didaftarkan pemilik di aplikasi
    private val _createdProperties = MutableStateFlow<List<KosUiModel>>(emptyList())
    val createdProperties: StateFlow<List<KosUiModel>> = _createdProperties.asStateFlow()

    // Set ID favorit aktif (tersinkronisasi ke DataStore lokal & Firebase Firestore)
    private val _favoriteIds = MutableStateFlow<Set<String>>(emptySet())
    val favoriteIds: StateFlow<Set<String>> = _favoriteIds.asStateFlow()

    init {
        repositoryScope.launch {
            val initialScope = resolveCurrentScopeKey()
            loadLocalFavoritesForScope(initialScope)
            if (!initialFavoritesReady.isCompleted) {
                initialFavoritesReady.complete(Unit)
            }
            if (initialScope != "guest") {
                syncFavoritesWithFirestore(initialScope)
            }

            sessionManager.userSession.collect { session ->
                val nextScope = resolveScopeKeyFromProfile(session)
                if (nextScope != currentFavoriteScopeKey) {
                    loadLocalFavoritesForScope(nextScope)
                    if (nextScope != "guest") {
                        syncFavoritesWithFirestore(nextScope)
                    }
                }
            }
        }
    }

    private fun resolveScopeKeyFromProfile(profile: UserProfile?): String {
        if (profile == null) {
            return firebaseAuth.currentUser?.uid ?: "guest"
        }
        val uid = profile.id.trim()
        if (uid.isNotBlank()) return uid
        val firebaseUid = firebaseAuth.currentUser?.uid.orEmpty()
        if (firebaseUid.isNotBlank()) return firebaseUid
        val email = profile.email.trim().lowercase()
        return email.ifBlank { "guest" }
    }

    private suspend fun resolveCurrentScopeKey(): String {
        val localScope = sessionManager.getCurrentFavoriteScopeKey()
        if (localScope != "guest") return localScope
        return firebaseAuth.currentUser?.uid ?: "guest"
    }

    private suspend fun loadLocalFavoritesForScope(scopeKey: String) {
        favoritesMutex.withLock {
            currentFavoriteScopeKey = scopeKey
            val localIds = sessionManager.getFavoriteIds(scopeKey)
            _favoriteIds.value = localIds
        }
    }

    /**
     * Memastikan daftar favorit persisten lokal telah selesai dimuat sebelum dipakai layar lain.
     */
    suspend fun ensureFavoritesLoaded() {
        initialFavoritesReady.await()
    }

    /**
     * Menyegarkan data favorit dari Firestore jika pengguna terautentikasi.
     */
    suspend fun refreshFavoritesFromCloud() = withContext(Dispatchers.IO) {
        ensureFavoritesLoaded()
        val scopeKey = favoritesMutex.withLock {
            currentFavoriteScopeKey ?: resolveCurrentScopeKey().also {
                currentFavoriteScopeKey = it
            }
        }
        if (scopeKey != "guest") {
            syncFavoritesWithFirestore(scopeKey)
        }
    }

    private suspend fun syncFavoritesWithFirestore(scopeKey: String) {
        try {
            val doc = firestore.collection("users").document(scopeKey).get().await()
            val hasRemoteField = doc.exists() && doc.contains("favoriteIds")
            val remoteIds = if (hasRemoteField) {
                (doc.get("favoriteIds") as? List<*>)?.mapNotNull { it?.toString() }?.toSet() ?: emptySet()
            } else {
                null
            }

            var pendingPush: Set<String>? = null
            favoritesMutex.withLock {
                if (currentFavoriteScopeKey != scopeKey) return

                val isDirty = sessionManager.isFavoritesDirty(scopeKey)
                val currentLocal = sessionManager.getFavoriteIds(scopeKey)

                if (isDirty) {
                    _favoriteIds.value = currentLocal
                    pendingPush = currentLocal
                } else if (remoteIds != null) {
                    if (remoteIds != currentLocal) {
                        _favoriteIds.value = remoteIds
                        sessionManager.saveFavoriteIds(scopeKey, remoteIds, isDirty = false)
                    }
                } else if (currentLocal.isNotEmpty()) {
                    pendingPush = currentLocal
                }
            }

            pendingPush?.let { pushFavoritesToFirestore(scopeKey, it) }
        } catch (e: Exception) {
            Log.w(TAG, "Sinkronisasi favorit dari Firestore tertunda (offline/akses): ${e.message}")
        }
    }

    private suspend fun pushFavoritesToFirestore(scopeKey: String, ids: Set<String>) {
        if (scopeKey == "guest") return
        try {
            firestore.collection("users").document(scopeKey)
                .set(
                    mapOf(
                        "id" to scopeKey,
                        "favoriteIds" to ids.toList(),
                        "favoritesUpdatedAt" to System.currentTimeMillis()
                    ),
                    SetOptions.merge()
                )
                .await()

            favoritesMutex.withLock {
                if (currentFavoriteScopeKey == scopeKey && _favoriteIds.value == ids) {
                    sessionManager.setFavoritesDirty(scopeKey, false)
                }
            }
            Log.d(TAG, "Berhasil menyimpan ${ids.size} favorit ke Firestore untuk $scopeKey")
        } catch (e: Exception) {
            Log.w(TAG, "Gagal sinkronisasi favorit ke Firestore (tersimpan di lokal): ${e.message}")
        }
    }

    private suspend fun updateFavoriteSnapshotsLocked(scopeKey: String, activeFavIds: Set<String>) {
        if (activeFavIds.isEmpty()) {
            sessionManager.saveFavoriteSnapshots(scopeKey, emptyList())
            return
        }
        val existingSnapshots = sessionManager.getFavoriteSnapshots(scopeKey).associateBy { it.id }
        val knownMap = (_createdProperties.value + _knownProperties.value).associateBy { it.id }
        val updatedSnapshots = activeFavIds.mapNotNull { id ->
            knownMap[id]?.copy(isFavorite = true) ?: existingSnapshots[id]?.copy(isFavorite = true)
        }
        sessionManager.saveFavoriteSnapshots(scopeKey, updatedSnapshots)
    }

    fun toggleFavorite(propertyId: String) {
        val optimistic = _favoriteIds.value.toMutableSet()
        val added = if (optimistic.contains(propertyId)) {
            optimistic.remove(propertyId)
            false
        } else {
            optimistic.add(propertyId)
            true
        }
        _favoriteIds.value = optimistic

        repositoryScope.launch {
            ensureFavoritesLoaded()
            var scopeToSync: String? = null
            var setToSync: Set<String> = emptySet()

            favoritesMutex.withLock {
                val scopeKey = currentFavoriteScopeKey ?: resolveCurrentScopeKey().also {
                    currentFavoriteScopeKey = it
                }
                val updated = sessionManager.getFavoriteIds(scopeKey).toMutableSet()
                if (added) {
                    updated.add(propertyId)
                } else {
                    updated.remove(propertyId)
                }
                _favoriteIds.value = updated
                sessionManager.saveFavoriteIds(scopeKey, updated, isDirty = scopeKey != "guest")
                updateFavoriteSnapshotsLocked(scopeKey, updated)
                scopeToSync = scopeKey
                setToSync = updated
            }

            val targetScope = scopeToSync
            if (targetScope != null && targetScope != "guest") {
                pushFavoritesToFirestore(targetScope, setToSync)
            }
        }
    }

    fun isFavorite(propertyId: String): Boolean {
        return _favoriteIds.value.contains(propertyId)
    }

    /**
     * Mengambil daftar kos favorit lengkap dengan fallback snapshot lokal bila sedang offline.
     */
    suspend fun getFavoriteProperties(favIds: Set<String>): List<KosUiModel> = withContext(Dispatchers.IO) {
        ensureFavoritesLoaded()
        if (favIds.isEmpty()) return@withContext emptyList()

        val published = getPublishedProperties()
        val publishedMap = published.associateBy { it.id }

        val result = mutableListOf<KosUiModel>()
        val missingIds = mutableListOf<String>()

        for (id in favIds) {
            val found = publishedMap[id]
            if (found != null) {
                result.add(found.copy(isFavorite = true))
            } else {
                missingIds.add(id)
            }
        }

        if (missingIds.isNotEmpty()) {
            val scopeKey = currentFavoriteScopeKey ?: resolveCurrentScopeKey()
            val snapshotsMap = sessionManager.getFavoriteSnapshots(scopeKey).associateBy { it.id }
            val knownMap = _knownProperties.value.associateBy { it.id }

            for (missingId in missingIds) {
                val recovered = try {
                    if (missingId !in DUMMY_KOS_IDS) {
                        val doc = firestore.collection("properties").document(missingId).get().await()
                        if (doc.exists()) mapDocumentToUiModel(doc).copy(isFavorite = true) else null
                    } else null
                } catch (_: Exception) {
                    null
                } ?: knownMap[missingId]?.copy(isFavorite = true)
                    ?: snapshotsMap[missingId]?.copy(isFavorite = true)

                if (recovered != null) {
                    result.add(recovered)
                }
            }
        }

        val scopeKey = currentFavoriteScopeKey ?: resolveCurrentScopeKey()
        if (result.isNotEmpty()) {
            sessionManager.saveFavoriteSnapshots(scopeKey, result)
        }

        result
    }

    /**
     * Mengambil daftar kos yang sudah terbit (published) langsung dari Firebase Firestore.
     * Hanya menampilkan kos asli yang didaftarkan pemilik dan membersihkan sisa data dummy.
     */
    suspend fun getPublishedProperties(): List<KosUiModel> = withContext(Dispatchers.IO) {
        ensureFavoritesLoaded()
        val favSet = _favoriteIds.value
        val created = _createdProperties.value
            .filter { it.id !in DUMMY_KOS_IDS }
            .map { it.copy(isFavorite = favSet.contains(it.id)) }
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
                val combined = created + remoteList.filter { it.id !in createdIds }
                _knownProperties.value = combined
                return@withContext combined
            } else {
                _knownProperties.value = created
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
        ensureFavoritesLoaded()
        val favSet = _favoriteIds.value
        val created = _createdProperties.value
            .filter { it.id !in DUMMY_KOS_IDS }
            .map { it.copy(isFavorite = favSet.contains(it.id)) }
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
            isFavorite = _favoriteIds.value.contains(newId),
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
        ensureFavoritesLoaded()
        if (kosId in DUMMY_KOS_IDS) return@withContext null
        val isFav = _favoriteIds.value.contains(kosId)
        try {
            val doc = firestore.collection("properties").document(kosId).get().await()
            if (doc.exists()) {
                val kos = mapDocumentToUiModel(doc).copy(isFavorite = isFav)
                _knownProperties.value = listOf(kos) + _knownProperties.value.filter { it.id != kos.id }
                return@withContext kos
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching property detail from Firestore: ${e.message}", e)
        }

        val scopeKey = currentFavoriteScopeKey ?: resolveCurrentScopeKey()
        val localMatch = _createdProperties.value.find { it.id == kosId }
            ?: _knownProperties.value.find { it.id == kosId }
            ?: sessionManager.getFavoriteSnapshots(scopeKey).find { it.id == kosId }
        return@withContext localMatch?.copy(isFavorite = isFav)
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
