package com.kosin.app.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.kosin.app.BuildConfig
import com.kosin.app.core.util.AppLogger as Log
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.kosin.app.core.util.ImageUploadHelper
import com.kosin.app.core.util.PhoneValidator
import com.kosin.app.core.util.RoomStatusUtils
import com.kosin.app.data.local.SessionManager
import com.kosin.app.data.model.UserProfile
import com.kosin.app.data.remote.dto.KosInquiryItem
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.remote.dto.RoomUiModel
import kotlinx.coroutines.CancellationException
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
    private val publishedPropertiesMutex = Mutex()
    private val initialFavoritesReady = CompletableDeferred<Unit>()
    private var currentFavoriteScopeKey: String? = null
    @Volatile
    private var lastPublishedFetchAtMs: Long = 0L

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
                    _createdProperties.value = emptyList()
                    loadLocalFavoritesForScope(nextScope)
                    if (nextScope != "guest") {
                        syncFavoritesWithFirestore(nextScope)
                    }
                }
            }
        }
    }

    /**
     * Membersihkan cache properti in-memory saat logout / pergantian akun (SYNC-02).
     */
    fun clearSessionCaches() {
        _createdProperties.value = emptyList()
        lastPublishedFetchAtMs = 0L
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
        } catch (e: CancellationException) {
            throw e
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
            Log.d(TAG, "Berhasil menyimpan ${ids.size} favorit ke Firestore untuk scope aktif")
        } catch (e: CancellationException) {
            throw e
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
                if (scopeKey != "guest") {
                    pushFavoritesToFirestore(scopeKey, updated)
                }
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
                } catch (e: CancellationException) {
                    throw e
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
    suspend fun getPublishedPropertiesResult(forceRefresh: Boolean = false): Result<List<KosUiModel>> = withContext(Dispatchers.IO) {
        ensureFavoritesLoaded()
        publishedPropertiesMutex.withLock {
            val favSet = _favoriteIds.value
            val created = _createdProperties.value
                .filter { it.id !in DUMMY_KOS_IDS }
                .map { it.copy(isFavorite = favSet.contains(it.id)) }
            val cachedKnown = _knownProperties.value
            if (!forceRefresh && cachedKnown.isNotEmpty() &&
                (System.currentTimeMillis() - lastPublishedFetchAtMs) < 15_000L
            ) {
                val refreshed = cachedKnown
                    .filter { it.id !in DUMMY_KOS_IDS }
                    .map { it.copy(isFavorite = favSet.contains(it.id)) }
                return@withContext Result.success(refreshed)
            }
            try {
                val snapshot = firestore.collection("properties")
                    .whereEqualTo("status", "published")
                    .get()
                    .await()

                val combined = if (!snapshot.isEmpty) {
                    val remoteList = snapshot.documents
                        .filter { it.id !in DUMMY_KOS_IDS }
                        .mapNotNull { doc ->
                            mapDocumentToUiModel(doc).copy(
                                isFavorite = _favoriteIds.value.contains(doc.id)
                            )
                        }
                    val remoteIds = remoteList.map { it.id }.toSet()
                    remoteList + created.filter { it.id !in remoteIds }
                } else {
                    created
                }
                _knownProperties.value = combined
                lastPublishedFetchAtMs = System.currentTimeMillis()
                Result.success(combined)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "Error connecting to Firestore: ${e.message}", e)
                }
                Result.failure(e)
            }
        }
    }

    suspend fun getPublishedProperties(): List<KosUiModel> {
        val created = _createdProperties.value
            .filter { it.id !in DUMMY_KOS_IDS }
            .map { it.copy(isFavorite = _favoriteIds.value.contains(it.id)) }
        return getPublishedPropertiesResult().getOrElse { created }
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
                    val remoteIds = remoteList.map { it.id }.toSet()
                    return@withContext remoteList + created.filter { it.id !in remoteIds }
                } else {
                    return@withContext emptyList()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching owner properties from Firestore: ${e.message}", e)
            }
        }
        return@withContext created
    }

    /**
     * Mendaftarkan properti kos baru ke Firestore lalu menyinkronkannya ke cache lokal reaktif.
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
        contactWhatsapp: String = "6287757771142",
        totalRooms: Int = 0,
        availableRooms: Int = totalRooms,
        rooms: List<RoomUiModel> = emptyList(),
        paymentBankName: String = "",
        paymentAccountNumber: String = "",
        paymentAccountName: String = "",
        paymentQrisName: String = "",
        paymentQrisUrl: String = ""
    ): Result<KosUiModel> = withContext(Dispatchers.IO) {
        val newId = "kos-" + UUID.randomUUID().toString().take(8)
        val shareablePhotos = photoUris.filter {
            ImageUploadHelper.isShareableImageUrl(it) || it.startsWith("file:///")
        }
        val primaryPhoto = shareablePhotos.firstOrNull().orEmpty()
        val extraPhotos = shareablePhotos.drop(1)
        val normalizedType = when {
            propertyType.contains("Putri", true) -> "putri"
            propertyType.contains("Putra", true) -> "putra"
            else -> "campur"
        }
        val cleanTotalRooms = totalRooms.coerceAtLeast(0)
        val cleanAvailRooms = availableRooms.coerceIn(0, cleanTotalRooms)
        val createdAtMs = System.currentTimeMillis()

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
            additionalImages = extraPhotos,
            availableRooms = cleanAvailRooms,
            totalRooms = cleanTotalRooms,
            isFavorite = _favoriteIds.value.contains(newId),
            rating = 5.0f,
            reviewCount = 0,
            facilities = facilities,
            description = description.ifBlank { "Kos nyaman dan bersih di Kota Madiun." },
            ownerName = ownerName.ifBlank { "Pemilik Kos" },
            ownerPhone = contactWhatsapp,
            ownerId = ownerId,
            primaryBadge = "Baru Terdaftar",
            rules = rules,
            rooms = rooms,
            createdAt = createdAtMs,
            paymentBankName = paymentBankName,
            paymentAccountNumber = paymentAccountNumber,
            paymentAccountName = paymentAccountName,
            paymentQrisName = paymentQrisName,
            paymentQrisUrl = paymentQrisUrl
        )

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
                "additionalImages" to extraPhotos,
                "facilities" to facilities,
                "totalRooms" to cleanTotalRooms,
                "availableRooms" to cleanAvailRooms,
                "rating" to 5.0,
                "reviewCount" to 0,
                "status" to "published",
                "createdAt" to createdAtMs,
                "paymentBankName" to paymentBankName,
                "paymentAccountNumber" to paymentAccountNumber,
                "paymentAccountName" to paymentAccountName,
                "paymentQrisName" to paymentQrisName,
                "paymentQrisUrl" to paymentQrisUrl
            )
            firestore.collection("properties").document(newId).set(propData).await()
            _createdProperties.value = listOf(newKosUiModel) + _createdProperties.value.filter { it.id != newId }
            _knownProperties.value = listOf(newKosUiModel) + _knownProperties.value.filter { it.id != newId }
            lastPublishedFetchAtMs = System.currentTimeMillis()
            Result.success(newKosUiModel)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gagal menyimpan kos baru ke Firestore: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Memperbarui properti kos di Firestore & cache lokal secara konsisten (SYNC-06).
     */
    suspend fun updateProperty(
        propertyId: String,
        updates: Map<String, Any>,
        transformLocal: (KosUiModel) -> KosUiModel
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firestore.collection("properties").document(propertyId).update(updates).await()
            _createdProperties.value = _createdProperties.value.map {
                if (it.id == propertyId) transformLocal(it) else it
            }
            _knownProperties.value = _knownProperties.value.map {
                if (it.id == propertyId) transformLocal(it) else it
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gagal memperbarui properti $propertyId: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Menghapus properti kos, seluruh subkoleksi rooms, & kode kamar terkait dari Firestore dan cache lokal (SYNC-03/06).
     */
    suspend fun deleteProperty(propertyId: String): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val propRef = firestore.collection("properties").document(propertyId)
            val roomsSnap = propRef.collection("rooms").get().await()
            val removedRoomCodes = mutableListOf<String>()
            for (roomDoc in roomsSnap.documents) {
                val rCode = roomDoc.getString("roomCode").orEmpty().trim()
                if (rCode.isNotBlank()) {
                    removedRoomCodes.add(rCode)
                    try {
                        firestore.collection("room_codes").document(rCode).delete().await()
                    } catch (_: Exception) {}
                }
                roomDoc.reference.delete().await()
            }
            propRef.delete().await()
            _createdProperties.value = _createdProperties.value.filter { it.id != propertyId }
            _knownProperties.value = _knownProperties.value.filter { it.id != propertyId }
            Result.success(removedRoomCodes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gagal menghapus properti $propertyId: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Menyinkronkan totalRooms & availableRooms ke Firestore dan cache lokal pasca perubahan kamar/klaim (SYNC-04).
     */
    suspend fun updatePropertyRoomCounts(
        propertyId: String,
        totalRooms: Int,
        availableRooms: Int
    ) = withContext(Dispatchers.IO) {
        if (propertyId.isBlank()) return@withContext
        val safeTotal = totalRooms.coerceAtLeast(0)
        val safeAvailable = availableRooms.coerceIn(0, safeTotal)
        try {
            firestore.collection("properties").document(propertyId)
                .update(mapOf("totalRooms" to safeTotal, "availableRooms" to safeAvailable))
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Sync room counts ke Firestore tertunda: ${e.message}")
        }
        _createdProperties.value = _createdProperties.value.map {
            if (it.id == propertyId) it.copy(totalRooms = safeTotal, availableRooms = safeAvailable) else it
        }
        _knownProperties.value = _knownProperties.value.map {
            if (it.id == propertyId) it.copy(totalRooms = safeTotal, availableRooms = safeAvailable) else it
        }
    }

    /**
     * Mengambil detail lengkap kos berdasarkan ID (beserta subkoleksi unit kamar nyata dari Firestore).
     */
    suspend fun getPropertyDetail(kosId: String): KosUiModel? = withContext(Dispatchers.IO) {
        ensureFavoritesLoaded()
        if (kosId.isBlank() || kosId in DUMMY_KOS_IDS) return@withContext null
        val isFav = _favoriteIds.value.contains(kosId)
        try {
            val docRef = firestore.collection("properties").document(kosId)
            val doc = docRef.get().await()
            if (doc.exists()) {
                val basePrice = (doc.getLong("priceMonthlyIdr") ?: doc.getLong("priceIdr") ?: 0L).toInt()
                val realRooms = try {
                    val roomsSnap = docRef.collection("rooms").get().await()
                    roomsSnap.documents.mapNotNull { roomDoc ->
                        val roomName = roomDoc.getString("name") ?: return@mapNotNull null
                        val status = roomDoc.getString("status")
                        val uiStatus = RoomStatusUtils.toUiStatus(status)
                        val isAvail = RoomStatusUtils.isAvailable(status)
                        val rFac = (roomDoc.get("facilities") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                        val typeLabel = when (uiStatus) {
                            RoomStatusUtils.UI_MAINTENANCE -> "Sedang Perbaikan"
                            RoomStatusUtils.UI_AVAILABLE -> "Tersedia"
                            else -> "Terisi"
                        }
                        RoomUiModel(
                            id = roomDoc.id,
                            name = roomName,
                            floor = roomDoc.getString("floor") ?: "Lantai 1",
                            typeName = roomDoc.getString("roomType") ?: typeLabel,
                            size = roomDoc.getString("size") ?: "3 x 3 m",
                            priceIdr = (roomDoc.getLong("priceMonthlyIdr") ?: basePrice.toLong()).toInt(),
                            isAvailable = isAvail,
                            facilities = rFac
                        )
                    }.sortedBy { it.name }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Gagal memuat subkoleksi rooms untuk $kosId: ${e.message}")
                    emptyList()
                }
                val kos = mapDocumentToUiModel(doc, realRooms).copy(isFavorite = isFav)
                _knownProperties.value = listOf(kos) + _knownProperties.value.filter { it.id != kos.id }
                return@withContext kos
            }
            return@withContext null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching property detail from Firestore: ${e.message}", e)
        }

        val scopeKey = currentFavoriteScopeKey ?: resolveCurrentScopeKey()
        val localMatch = _createdProperties.value.find { it.id == kosId }
            ?: _knownProperties.value.find { it.id == kosId }
            ?: sessionManager.getFavoriteSnapshots(scopeKey).find { it.id == kosId }
        return@withContext localMatch?.copy(isFavorite = isFav)
    }

    private fun mapDocumentToUiModel(
        doc: DocumentSnapshot,
        realRooms: List<RoomUiModel> = emptyList()
    ): KosUiModel {
        val id = doc.getString("id") ?: doc.id
        val name = doc.getString("name") ?: "Kos KOSIN"
        val propertyType = doc.getString("propertyType") ?: "campur"
        val district = doc.getString("district") ?: "Taman"
        val address = doc.getString("address") ?: "Kota Madiun"
        val latitude = doc.getDouble("latitude") ?: -7.6298
        val longitude = doc.getDouble("longitude") ?: 111.5239
        val priceIdr = (doc.getLong("priceMonthlyIdr") ?: doc.getLong("priceIdr") ?: 0L).toInt()
        val defaultImage = doc.getString("imageUrl") ?: ""
        val additionalImages = (doc.get("additionalImages") as? List<*>)
            ?.mapNotNull { it?.toString()?.takeIf { url -> url.isNotBlank() && url != defaultImage } }
            ?: emptyList()
        val facilities = (doc.get("facilities") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
        val docTotalRooms = (doc.getLong("totalRooms") ?: 0L).toInt()
        val docAvailableRooms = (doc.getLong("availableRooms") ?: docTotalRooms.toLong()).toInt()
        val totalRooms = if (realRooms.isNotEmpty()) realRooms.size else docTotalRooms
        val availableRooms = if (realRooms.isNotEmpty()) realRooms.count { it.isAvailable } else docAvailableRooms
        val rating = (doc.getDouble("rating") ?: 5.0).toFloat()
        val reviewCount = (doc.getLong("reviewCount") ?: 0L).toInt()
        val rules = (doc.get("rules") as? List<*>)?.mapNotNull { it?.toString() }?.filter { it.isNotBlank() }
            ?: emptyList()
        val createdAt = when (val raw = doc.get("createdAt")) {
            is Number -> raw.toLong()
            is com.google.firebase.Timestamp -> raw.toDate().time
            else -> 0L
        }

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
            additionalImages = additionalImages,
            availableRooms = availableRooms,
            totalRooms = totalRooms,
            isFavorite = _favoriteIds.value.contains(id),
            rating = rating,
            reviewCount = reviewCount,
            primaryBadge = doc.getString("primaryBadge") ?: "Baru Terdaftar",
            secondaryBadge = doc.getString("secondaryBadge") ?: propertyType.replaceFirstChar { it.uppercase() },
            facilities = facilities,
            description = doc.getString("description") ?: "Kos nyaman dan strategis di Kota Madiun.",
            ownerName = doc.getString("ownerName") ?: "Pemilik Kos",
            ownerPhone = doc.getString("contactWhatsapp") ?: doc.getString("ownerPhone") ?: "",
            ownerId = doc.getString("ownerId").orEmpty(),
            rules = rules,
            rooms = realRooms,
            createdAt = createdAt,
            paymentBankName = doc.getString("paymentBankName").orEmpty(),
            paymentAccountNumber = doc.getString("paymentAccountNumber").orEmpty(),
            paymentAccountName = doc.getString("paymentAccountName").orEmpty(),
            paymentQrisName = doc.getString("paymentQrisName").orEmpty(),
            paymentQrisUrl = doc.getString("paymentQrisUrl").orEmpty()
        )
    }

    suspend fun submitInquiry(
        kos: KosUiModel,
        applicantName: String,
        applicantPhone: String,
        message: String
    ): Result<KosInquiryItem> = withContext(Dispatchers.IO) {
        val uid = firebaseAuth.currentUser?.uid
            ?: return@withContext Result.failure(Exception("Silakan masuk ke akun KOSIN terlebih dahulu untuk mengirim pengajuan minat."))
        val trimmedName = applicantName.trim()
        if (trimmedName.length < 3) {
            return@withContext Result.failure(Exception("Nama lengkap minimal 3 karakter."))
        }
        val phoneCheck = PhoneValidator.validateIndonesianPhone(applicantPhone)
        if (!phoneCheck.isValid || phoneCheck.normalizedE164.isNullOrBlank()) {
            return@withContext Result.failure(Exception(phoneCheck.errorMessage ?: "Nomor WhatsApp tidak valid."))
        }
        val cleanKosId = kos.id.trim()
        if (cleanKosId.isBlank()) {
            return@withContext Result.failure(Exception("Data kos tidak valid."))
        }

        try {
            val resolvedOwnerId = kos.ownerId.ifBlank {
                runCatching {
                    firestore.collection("properties").document(cleanKosId).get().await().getString("ownerId").orEmpty()
                }.getOrDefault("")
            }
            val inquiryId = "inq-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(6)}"
            val createdAtMs = System.currentTimeMillis()
            val cleanMessage = message.trim().ifBlank {
                "Halo, saya tertarik dengan ${kos.name} dan ingin mengajukan minat sewa."
            }
            val payload = hashMapOf(
                "id" to inquiryId,
                "userId" to uid,
                "ownerId" to resolvedOwnerId,
                "kosId" to cleanKosId,
                "kosName" to kos.name,
                "kosAddress" to kos.address,
                "kosImageUrl" to kos.imageUrl,
                "priceMonthlyIdr" to kos.priceIdr,
                "applicantName" to trimmedName,
                "applicantPhone" to phoneCheck.normalizedE164,
                "message" to cleanMessage,
                "status" to "Menunggu",
                "createdAt" to createdAtMs
            )
            firestore.collection("inquiries").document(inquiryId).set(payload).await()
            Result.success(
                KosInquiryItem(
                    id = inquiryId,
                    kosId = cleanKosId,
                    kosName = kos.name,
                    kosAddress = kos.address,
                    kosImageUrl = kos.imageUrl,
                    priceMonthlyIdr = kos.priceIdr,
                    ownerId = resolvedOwnerId,
                    userId = uid,
                    applicantName = trimmedName,
                    applicantPhone = phoneCheck.normalizedE164,
                    message = cleanMessage,
                    status = "Menunggu",
                    createdAt = createdAtMs
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gagal mengirim pengajuan minat ke Firestore: ${e.message}", e)
            Result.failure(
                Exception("Gagal mengirim pengajuan minat: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}")
            )
        }
    }

    suspend fun getUserInquiries(): Result<List<KosInquiryItem>> = withContext(Dispatchers.IO) {
        val uid = firebaseAuth.currentUser?.uid
            ?: return@withContext Result.failure(Exception("Silakan masuk terlebih dahulu untuk melihat riwayat pengajuan."))
        try {
            val snapshot = firestore.collection("inquiries")
                .whereEqualTo("userId", uid)
                .get()
                .await()
            val list = snapshot.documents.map { doc ->
                val createdAt = when (val raw = doc.get("createdAt")) {
                    is Number -> raw.toLong()
                    is com.google.firebase.Timestamp -> raw.toDate().time
                    else -> 0L
                }
                KosInquiryItem(
                    id = doc.getString("id") ?: doc.id,
                    kosId = doc.getString("kosId").orEmpty(),
                    kosName = doc.getString("kosName").orEmpty(),
                    kosAddress = doc.getString("kosAddress").orEmpty(),
                    kosImageUrl = doc.getString("kosImageUrl").orEmpty(),
                    priceMonthlyIdr = (doc.getLong("priceMonthlyIdr") ?: 0L).toInt(),
                    ownerId = doc.getString("ownerId").orEmpty(),
                    userId = doc.getString("userId").orEmpty(),
                    applicantName = doc.getString("applicantName").orEmpty(),
                    applicantPhone = doc.getString("applicantPhone").orEmpty(),
                    message = doc.getString("message").orEmpty(),
                    status = doc.getString("status").orEmpty().ifBlank { "Menunggu" },
                    createdAt = createdAt
                )
            }.sortedByDescending { it.createdAt }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gagal memuat riwayat pengajuan kos: ${e.message}", e)
            Result.failure(
                Exception("Gagal memuat riwayat pengajuan: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}")
            )
        }
    }

    /**
     * Data fallback dinonaktifkan agar tidak ada data dummy yang menumpuk.
     */
    fun getFallbackMadiunProperties(): List<KosUiModel> = emptyList()
}
