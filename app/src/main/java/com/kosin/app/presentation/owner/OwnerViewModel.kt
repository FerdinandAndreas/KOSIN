package com.kosin.app.presentation.owner

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.core.util.ImageUploadHelper
import com.kosin.app.data.local.AppMode
import com.kosin.app.data.local.SessionManager
import com.kosin.app.data.model.UserProfile
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.repository.PropertyRepository
import com.kosin.app.presentation.owner.model.OwnerRegistrationData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

data class OwnerActivityItem(
    val title: String,
    val time: String,
    val type: ActivityType
)

data class OwnerRoomItem(
    val id: String,
    val name: String,
    val priceMonthlyIdr: Int = 750000,
    val status: String = "Tersedia", // "Tersedia", "Terisi", "Perbaikan"
    val imageUrl: String = "https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=600&auto=format&fit=crop&q=80",
    val facilities: List<String> = listOf("Wi-Fi", "Lemari", "AC", "Kamar mandi dalam", "Kasur"),
    val propertyId: String = "",
    val roomCode: String = "",
    val tenantName: String? = null,
    val tenantPhone: String? = null
)

data class OwnerInvoiceItem(
    val id: String,
    val tenantName: String,
    val roomInfo: String,
    val amountIdr: Int,
    val period: String = "November 2026",
    val status: String, // "Belum dibayar", "Menunggu", "Lunas", "Ditolak"
    val dueDate: String = "10 Nov 2026",
    val hasProof: Boolean = false,
    val paymentMethod: String = "Transfer Bank (BCA)",
    val bankAccountNumber: String = "1234 5678 9012",
    val bankAccountTargetName: String = "Kosin Properti",
    val paymentDate: String = "2 Nov 2026 • 15:30 WIB",
    val rejectionReason: String? = null,
    val tenantPhone: String = "082133064172",
    val chatId: String = "naufal"
)

enum class MessageType {
    TEXT,
    IMAGE,
    DOCUMENT,
    VOICE_NOTE,
    LOCATION
}

data class MessageBubbleItem(
    val id: String,
    val senderName: String,
    val senderRole: String? = null,
    val text: String,
    val time: String,
    val isOutgoing: Boolean,
    val isRead: Boolean = true,
    val messageType: MessageType = MessageType.TEXT,
    val mediaUri: Uri? = null,
    val mediaName: String? = null,
    val voiceDuration: String? = null,
    val isPlayingVoice: Boolean = false
)

data class ChatConversationItem(
    val id: String,
    val name: String,
    val roomTag: String,
    val isOfficial: Boolean = false,
    val lastMessage: String,
    val time: String,
    val unreadCount: Int = 0,
    val isOnline: Boolean = true,
    val phoneNumber: String = "082133064172"
)

data class OwnerTenantContactItem(
    val id: String,
    val name: String,
    val roomTag: String,
    val phoneNumber: String,
    val status: String = "Sewa Aktif",
    val isOfficial: Boolean = false
)

enum class ActivityType {
    PAYMENT_RECEIVED,
    ROOM_ADDED,
    APPLICATION_APPROVED
}

@HiltViewModel
class OwnerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val propertyRepository: PropertyRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    companion object {
        private const val TAG = "OwnerViewModel"

        val defaultRooms = listOf(
            OwnerRoomItem(
                id = "room-kpm-01",
                name = "Kamar 01",
                propertyId = "kos-putra-mandiri",
                roomCode = "KOS-01-JFGS",
                priceMonthlyIdr = 750000,
                status = "Tersedia",
                facilities = listOf("Wi-Fi", "AC", "Kamar Mandi Dalam", "Kasur", "Lemari")
            ),
            OwnerRoomItem(
                id = "room-kpm-02",
                name = "Kamar 02",
                propertyId = "kos-putra-mandiri",
                roomCode = "KOS-02-MDR2",
                priceMonthlyIdr = 750000,
                status = "Tersedia",
                facilities = listOf("Wi-Fi", "AC", "Kamar Mandi Dalam")
            ),
            OwnerRoomItem(
                id = "room-kpm-03",
                name = "Kamar 03",
                propertyId = "kos-putra-mandiri",
                roomCode = "KOS-03-PLT3",
                priceMonthlyIdr = 800000,
                status = "Tersedia",
                facilities = listOf("Wi-Fi", "AC", "Kamar Mandi Dalam", "Water Heater")
            )
        )
    }

    // Shared Form Data untuk alur 3 Step Registrasi Pemilik Kos
    private val _registrationData = MutableStateFlow(OwnerRegistrationData())
    val registrationData: StateFlow<OwnerRegistrationData> = _registrationData.asStateFlow()

    // Sesi Pengguna Aktif
    val currentProfile: StateFlow<UserProfile?> = sessionManager.userSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Status Pengiriman Formulir
    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    // Dashboard State (Image #7)
    private val _totalProperties = MutableStateFlow(0)
    val totalProperties: StateFlow<Int> = _totalProperties.asStateFlow()

    private val _availableRooms = MutableStateFlow(0)
    val availableRooms: StateFlow<Int> = _availableRooms.asStateFlow()

    private val _occupiedRooms = MutableStateFlow(0)
    val occupiedRooms: StateFlow<Int> = _occupiedRooms.asStateFlow()

    private val _overdueInvoices = MutableStateFlow(0)
    val overdueInvoices: StateFlow<Int> = _overdueInvoices.asStateFlow()

    private val _featuredProperty = MutableStateFlow(
        KosUiModel(
            id = "",
            name = "",
            propertyType = "putra",
            district = "Taman",
            address = "",
            latitude = -7.6298,
            longitude = 111.5239,
            priceIdr = 0,
            imageUrl = "",
            rating = 5.0f,
            availableRooms = 0,
            totalRooms = 0,
            facilities = emptyList()
        )
    )
    val featuredProperty: StateFlow<KosUiModel> = _featuredProperty.asStateFlow()

    // Daftar Properti Kos Pemilik (Image #13)
    private val _ownerProperties = MutableStateFlow<List<KosUiModel>>(emptyList())
    val ownerProperties: StateFlow<List<KosUiModel>> = _ownerProperties.asStateFlow()

    // Daftar Kamar Kos (Image #15, #16, #18)
    private val _roomsList = MutableStateFlow<List<OwnerRoomItem>>(defaultRooms)
    val roomsList: StateFlow<List<OwnerRoomItem>> = _roomsList.asStateFlow()

    // Daftar Tagihan Sewa (Image #19)
    private val _invoicesList = MutableStateFlow<List<OwnerInvoiceItem>>(emptyList())
    val invoicesList: StateFlow<List<OwnerInvoiceItem>> = _invoicesList.asStateFlow()

    // Percakapan Chat Pemilik Kos (Image #11)
    private val _chatConversations = MutableStateFlow<List<ChatConversationItem>>(emptyList())
    val chatConversations: StateFlow<List<ChatConversationItem>> = _chatConversations.asStateFlow()

    // Daftar Lengkap Kontak Penghuni Kos untuk tombol "Chat Penghuni"
    val allTenantContacts: List<OwnerTenantContactItem>
        get() = _roomsList.value
            .filter { it.status.equals("Terisi", true) && !it.tenantName.isNullOrBlank() }
            .map { room ->
                OwnerTenantContactItem(
                    id = "tenant-${room.id}",
                    name = room.tenantName ?: "Penghuni",
                    roomTag = room.name,
                    phoneNumber = room.tenantPhone ?: "082133064172"
                )
            }

    // Map riwayat pesan percakapan untuk tiap kamar (Image #12)
    private val _chatMessagesMap = MutableStateFlow<Map<String, List<MessageBubbleItem>>>(emptyMap())
    val chatMessagesMap: StateFlow<Map<String, List<MessageBubbleItem>>> = _chatMessagesMap.asStateFlow()

    private val _activities = MutableStateFlow<List<OwnerActivityItem>>(emptyList())
    val activities: List<OwnerActivityItem> get() = _activities.value

    val lastAppMode = sessionManager.lastAppMode

    init {
        viewModelScope.launch {
            val isOwner = sessionManager.getIsOwner()
            val profile = sessionManager.userSession.firstOrNull() ?: currentProfile.value
            val currentUid = profile?.id ?: firebaseAuth.currentUser?.uid

            if (profile != null) {
                _registrationData.value = _registrationData.value.copy(
                    fullName = profile.fullName.ifBlank { _registrationData.value.fullName },
                    email = profile.email.ifBlank { _registrationData.value.email },
                    bankAccountName = profile.fullName.ifBlank { _registrationData.value.bankAccountName },
                    whatsapp = if (profile.phone.isNotBlank()) profile.phone else _registrationData.value.whatsapp
                )
            }

            if (!currentUid.isNullOrBlank() && isOwner) {
                loadOwnerData(currentUid)
            }
        }
    }

    fun loadOwnerData(ownerId: String) {
        viewModelScope.launch {
            try {
                val remoteProps = propertyRepository.getOwnerProperties(ownerId)
                if (remoteProps.isNotEmpty()) {
                    _ownerProperties.value = remoteProps
                    _totalProperties.value = remoteProps.size
                    val featured = remoteProps.first()
                    _featuredProperty.value = featured

                    // Muat daftar kamar dari Firestore
                    try {
                        val roomsSnap = firestore.collection("properties").document(featured.id)
                            .collection("rooms").get().await()
                        if (!roomsSnap.isEmpty) {
                            val rooms = roomsSnap.documents.mapNotNull { doc ->
                                val name = doc.getString("name") ?: return@mapNotNull null
                                val price = (doc.getLong("priceMonthlyIdr") ?: 650000L).toInt()
                                val status = doc.getString("status") ?: "Tersedia"
                                val facilities = (doc.get("facilities") as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
                                OwnerRoomItem(
                                    id = doc.id,
                                    name = name,
                                    propertyId = featured.id,
                                    roomCode = doc.getString("roomCode") ?: "",
                                    priceMonthlyIdr = price,
                                    status = if (status.equals("occupied", true) || status.equals("terisi", true)) "Terisi" else "Tersedia",
                                    tenantName = doc.getString("tenantName"),
                                    tenantPhone = doc.getString("tenantPhone"),
                                    imageUrl = doc.getString("imageUrl") ?: "https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=600&auto=format&fit=crop&q=80",
                                    facilities = facilities
                                )
                            }
                            _roomsList.value = rooms.ifEmpty { defaultPresetRooms }
                            updateRoomStats()
                        } else {
                            if (_roomsList.value.isEmpty()) {
                                _roomsList.value = defaultPresetRooms
                            }
                            _availableRooms.value = featured.availableRooms
                            _occupiedRooms.value = (featured.totalRooms - featured.availableRooms).coerceAtLeast(0)
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Load rooms from Firestore notice: ${e.message}")
                        if (_roomsList.value.isEmpty()) {
                            _roomsList.value = defaultPresetRooms
                        }
                        _availableRooms.value = featured.availableRooms
                        _occupiedRooms.value = (featured.totalRooms - featured.availableRooms).coerceAtLeast(0)
                    }
                } else {
                    _ownerProperties.value = emptyList()
                    _totalProperties.value = 0
                    _availableRooms.value = 0
                    _occupiedRooms.value = 0
                }
            } catch (e: Exception) {
                Log.w(TAG, "Load owner data notice: ${e.message}")
            }
        }
    }

    suspend fun getLastAppModeOnce(): AppMode {
        return sessionManager.getLastAppMode()
    }

    suspend fun isOwner(): Boolean {
        return sessionManager.getIsOwner()
    }

    /**
     * Beralih ke Mode Pemilik Kos:
     * Jika pengguna sudah terdaftar aktif sebagai pemilik, langsung buka dashboard tanpa registrasi ulang.
     * Jika belum / sudah log out, wajibkan registrasi ulang dengan alur form yang bersih.
     */
    fun switchToOwnerMode(
        onAlreadyOwner: () -> Unit,
        onNeedsRegistration: () -> Unit
    ) {
        viewModelScope.launch {
            val isOwner = sessionManager.getIsOwner()
            if (isOwner) {
                sessionManager.setLastAppMode(AppMode.OWNER)
                onAlreadyOwner()
            } else {
                _registrationData.value = OwnerRegistrationData()
                onNeedsRegistration()
            }
        }
    }

    /**
     * Beralih ke Mode Pencari Kos (Dashboard Umum)
     */
    fun switchToSeekerMode(onDone: () -> Unit) {
        viewModelScope.launch {
            sessionManager.setLastAppMode(AppMode.SEEKER)
            onDone()
        }
    }

    /**
     * Beralih ke Mode Penghuni Kos (Kos yang Dihuni)
     */
    fun switchToTenantMode(onDone: () -> Unit) {
        viewModelScope.launch {
            sessionManager.setLastAppMode(AppMode.TENANT)
            onDone()
        }
    }

    /**
     * Keluar dari Mode Penghuni (Logout Akun Penyewa Saja)
     * Mengembalikan status ke Mode Pencari Kos (Mode Umum) tanpa sign-out akun Google/Firebase.
     */
    fun logoutTenantMode(onDone: () -> Unit) {
        viewModelScope.launch {
            sessionManager.setTenantConnected(false)
            sessionManager.setLastAppMode(AppMode.SEEKER)
            val current = sessionManager.userSession.firstOrNull() ?: UserProfile()
            val updated = current.copy(
                currentKosName = "",
                currentRoomName = ""
            )
            sessionManager.saveSession(updated)
            onDone()
        }
    }

    fun recordSeekerMode() {
        viewModelScope.launch {
            sessionManager.setLastAppMode(AppMode.SEEKER)
        }
    }

    fun recordOwnerMode() {
        viewModelScope.launch {
            sessionManager.setLastAppMode(AppMode.OWNER)
        }
    }

    fun recordTenantMode() {
        viewModelScope.launch {
            sessionManager.setLastAppMode(AppMode.TENANT)
        }
    }

    fun updateUserAvatar(avatarUrl: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val current = sessionManager.userSession.firstOrNull() ?: UserProfile()
            val updated = current.copy(avatarUrl = if (avatarUrl.isBlank()) null else avatarUrl)
            sessionManager.saveSession(updated)
            val uid = firebaseAuth.currentUser?.uid ?: current.id
            if (uid.isNotBlank()) {
                try {
                    firestore.collection("users").document(uid).update("avatarUrl", avatarUrl).await()
                } catch (e: Exception) {
                    Log.w(TAG, "Update avatar to Firestore notice: ${e.message}")
                }
            }
            onComplete()
        }
    }

    fun updateUserProfile(fullName: String, phone: String, email: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            val current = sessionManager.userSession.firstOrNull() ?: UserProfile()
            val updated = current.copy(
                fullName = fullName,
                phone = phone,
                email = email
            )
            sessionManager.saveSession(updated)
            val uid = firebaseAuth.currentUser?.uid ?: current.id
            if (uid.isNotBlank()) {
                try {
                    firestore.collection("users").document(uid).update(
                        mapOf(
                            "fullName" to fullName,
                            "phone" to phone,
                            "email" to email
                        )
                    ).await()
                } catch (e: Exception) {
                    Log.w(TAG, "Update profile to Firestore notice: ${e.message}")
                }
            }
            onComplete()
        }
    }

    fun logout(onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                firebaseAuth.signOut()
            } catch (e: Exception) {
                Log.w(TAG, "Logout notice: ${e.message}")
            }
            sessionManager.clearSession()
            sessionManager.setLastAppMode(AppMode.SEEKER)

            // Reset seluruh formulir registrasi dan data pemilik agar jika login lagi wajib mendaftar ulang
            _registrationData.value = OwnerRegistrationData()
            _ownerProperties.value = emptyList()
            _totalProperties.value = 0

            onSuccess()
        }
    }

    fun updateStep1Data(
        fullName: String,
        nik: String,
        whatsapp: String,
        domicileAddress: String
    ) {
        _registrationData.value = _registrationData.value.copy(
            fullName = fullName,
            nik = nik,
            whatsapp = whatsapp,
            domicileAddress = domicileAddress
        )
    }

    fun updateStep2Data(
        kosName: String,
        kosAddress: String,
        latitude: Double,
        longitude: Double,
        propertyType: String,
        totalRooms: Int,
        priceMonthly: Int = 0,
        rules: List<String> = emptyList(),
        rulesText: String = "",
        facilities: List<String>
    ) {
        _registrationData.value = _registrationData.value.copy(
            kosName = kosName,
            kosAddress = kosAddress,
            latitude = latitude,
            longitude = longitude,
            propertyType = propertyType,
            totalRooms = totalRooms,
            priceMonthly = priceMonthly,
            rules = if (rules.isNotEmpty()) rules.toMutableList() else _registrationData.value.rules,
            rulesText = rulesText,
            facilities = facilities.toMutableList()
        )
    }

    fun updateCoordinates(latitude: Double, longitude: Double) {
        _registrationData.value = _registrationData.value.copy(
            latitude = latitude,
            longitude = longitude
        )
    }

    fun updateStep3Data(
        bankName: String,
        bankAccountNumber: String,
        bankAccountName: String,
        isAgreed: Boolean
    ) {
        _registrationData.value = _registrationData.value.copy(
            bankName = bankName,
            bankAccountNumber = bankAccountNumber,
            bankAccountName = bankAccountName,
            isAgreed = isAgreed
        )
    }

    /**
     * Mengirimkan berkas registrasi lengkap pemilik kos ke Supabase RPC dan mengaktifkan mode pemilik
     */
    fun submitCompleteRegistration(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val form = _registrationData.value
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val profile = sessionManager.userSession.firstOrNull()
                val currentUid = profile?.id ?: currentProfile.value?.id ?: firebaseAuth.currentUser?.uid ?: "usr-${System.currentTimeMillis()}"

                // Upload KTP & Foto Selfie ke ImgBB jika dipilih dari galeri
                val ktpUrl = if (form.ktpPhotoUri != null) {
                    ImageUploadHelper.uploadImage(context, form.ktpPhotoUri!!)
                } else form.ktpAssetName

                val selfieUrl = if (form.selfiePhotoUri != null) {
                    ImageUploadHelper.uploadImage(context, form.selfiePhotoUri!!)
                } else form.selfieAssetName

                // 1. Simpan ke database Firestore
                try {
                    val ownerProfileData = hashMapOf(
                        "isOwner" to true,
                        "businessName" to form.kosName,
                        "whatsapp" to form.whatsapp,
                        "nik" to form.nik,
                        "domicileAddress" to form.domicileAddress,
                        "ktpUrl" to ktpUrl,
                        "selfieUrl" to selfieUrl,
                        "bankName" to form.bankName,
                        "bankAccountNumber" to form.bankAccountNumber,
                        "bankAccountName" to form.bankAccountName,
                        "kosName" to form.kosName,
                        "kosAddress" to form.kosAddress,
                        "latitude" to form.latitude,
                        "longitude" to form.longitude,
                        "propertyType" to form.propertyType.lowercase(),
                        "totalRooms" to form.totalRooms,
                        "facilities" to form.facilities,
                        "updatedAt" to System.currentTimeMillis()
                    )
                    firestore.collection("users").document(currentUid).update(
                        mapOf(
                            "isOwner" to true,
                            "ownerData" to ownerProfileData
                        )
                    ).await()
                    Log.i(TAG, "Registrasi pemilik di Firestore berhasil!")
                } catch (e: Exception) {
                    Log.w(TAG, "Firestore update owner notice: ${e.message}")
                }

                // 2. Terbitkan properti ke memori lokal & sinkronisasi langsung ke Firestore
                val effectiveOwnerId = currentUid
                val finalPrice = if (form.priceMonthly > 0) form.priceMonthly else 650000
                val finalRules = if (form.rules.isNotEmpty()) form.rules else listOf("Batas jam bertamu 22.00 WIB", "Dilarang merokok di kamar", "Tamu lawan jenis di ruang tamu", "Dilarang membawa hewan peliharaan")
                val createdKos = propertyRepository.createProperty(
                    ownerId = effectiveOwnerId,
                    ownerName = form.fullName,
                    name = form.kosName,
                    propertyType = form.propertyType,
                    category = "Kos Regular",
                    description = "Kos nyaman dan aman di Kota Madiun, dikelola langsung oleh ${form.fullName}.",
                    address = form.kosAddress,
                    district = "Taman",
                    latitude = form.latitude,
                    longitude = form.longitude,
                    priceMonthly = finalPrice,
                    depositPrice = 200000,
                    facilities = form.facilities,
                    rules = finalRules,
                    photoUris = listOf("https://images.unsplash.com/photo-1555854877-bab0e564b8d5?w=600&auto=format&fit=crop&q=80"),
                    contactWhatsapp = form.whatsapp
                )

                // 3. Perbarui properti yang tampil di Dashboard Pemilik
                createdKos.onSuccess { newKos ->
                    val resolvedType = when {
                        form.kosName.contains("Putra", ignoreCase = true) -> "putra"
                        form.kosName.contains("Putri", ignoreCase = true) -> "putri"
                        form.propertyType.equals("campur", ignoreCase = true) -> "putra"
                        else -> form.propertyType.lowercase()
                    }
                    val targetRoomsCount = if (form.totalRooms > 0) form.totalRooms else 4

                    val fullKos = newKos.copy(
                        propertyType = resolvedType,
                        totalRooms = targetRoomsCount,
                        availableRooms = targetRoomsCount,
                        priceIdr = finalPrice,
                        rules = finalRules
                    )
                    _featuredProperty.value = fullKos
                    _ownerProperties.value = listOf(fullKos)
                    _totalProperties.value = 1
                    _availableRooms.value = targetRoomsCount
                    _occupiedRooms.value = 0

                    // Buat unit kamar awal di Firestore
                    val initialRooms = mutableListOf<OwnerRoomItem>()
                    for (i in 1..targetRoomsCount) {
                        val roomNumStr = i.toString().padStart(2, '0')
                        val roomId = "${fullKos.id}-r$roomNumStr"
                        val roomCode = "KOS-$roomNumStr-${(1..4).map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }.joinToString("")}"
                        val roomItem = OwnerRoomItem(
                            id = roomId,
                            name = "Kamar $roomNumStr",
                            propertyId = fullKos.id,
                            roomCode = roomCode,
                            priceMonthlyIdr = finalPrice,
                            status = "Tersedia",
                            facilities = form.facilities
                        )
                        initialRooms.add(roomItem)
                        val roomData = hashMapOf(
                            "id" to roomId,
                            "propertyId" to fullKos.id,
                            "name" to "Kamar $roomNumStr",
                            "priceMonthlyIdr" to finalPrice,
                            "status" to "available",
                            "roomCode" to roomCode,
                            "facilities" to form.facilities,
                            "createdAt" to System.currentTimeMillis()
                        )
                        try {
                            firestore.collection("properties").document(fullKos.id)
                                .collection("rooms").document(roomId).set(roomData)
                        } catch (_: Exception) {}
                    }
                    _roomsList.value = initialRooms

                    _activities.value = listOf(
                        OwnerActivityItem(
                            title = "Kos '${form.kosName}' berhasil diterbitkan",
                            time = "Baru saja",
                            type = ActivityType.ROOM_ADDED
                        )
                    )
                }

                // 4. Update status session menjadi isOwner = true, simpan formulir registrasi lokal, dan aktifkan mode pemilik
                sessionManager.saveOwnerRegistration(form)
                sessionManager.setOwnerStatus(true)
                sessionManager.setLastAppMode(AppMode.OWNER)

                _isSubmitting.value = false
                onSuccess()
            } catch (e: Exception) {
                Log.e(TAG, "Gagal menyelesaikan registrasi pemilik: ${e.message}", e)
                _isSubmitting.value = false
                onError(e.message ?: "Terjadi kesalahan saat memproses registrasi.")
            }
        }
    }

    /**
     * Mendaftarkan properti baru dari formulir Tambah Properti (Image #14)
     * Langsung tersinkronisasi ke Firebase Firestore dan tampil di dashboard umum
     */
    fun addNewProperty(
        name: String,
        address: String,
        latitude: Double,
        longitude: Double,
        propertyType: String,
        totalRooms: Int,
        priceMonthly: Int = 650000,
        rules: List<String> = listOf("Batas jam bertamu 22.00 WIB", "Dilarang merokok di kamar", "Tamu lawan jenis di ruang tamu", "Dilarang membawa hewan peliharaan"),
        facilities: List<String>,
        photoUri: Uri?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            // Upload foto properti ke ImgBB jika dipilih dari galeri
            val uploadedUrl = if (photoUri != null) {
                ImageUploadHelper.uploadImage(context, photoUri)
            } else {
                "https://images.unsplash.com/photo-1555854877-bab0e564b8d5?w=600&auto=format&fit=crop&q=80"
            }

            val currentUid = currentProfile.value?.id ?: firebaseAuth.currentUser?.uid ?: "usr-${System.currentTimeMillis()}"
            val finalPrice = if (priceMonthly > 0) priceMonthly else 650000
            val finalRules = if (rules.isNotEmpty()) rules else listOf("Batas jam bertamu 22.00 WIB", "Dilarang merokok di kamar", "Tamu lawan jenis di ruang tamu", "Dilarang membawa hewan peliharaan")

            val result = propertyRepository.createProperty(
                ownerId = currentUid,
                ownerName = currentProfile.value?.fullName ?: "Pemilik Kos",
                name = name,
                propertyType = propertyType,
                category = "Kos Regular",
                description = "Kos nyaman dan bersih di Kota Madiun.",
                address = address,
                district = "Taman",
                latitude = latitude,
                longitude = longitude,
                priceMonthly = finalPrice,
                depositPrice = 200000,
                facilities = facilities,
                rules = finalRules,
                photoUris = listOf(uploadedUrl),
                contactWhatsapp = currentProfile.value?.phone ?: "6287757771142"
            )

            result.onSuccess { newKos ->
                val fullKos = newKos.copy(
                    totalRooms = totalRooms,
                    availableRooms = totalRooms,
                    priceIdr = finalPrice,
                    rules = finalRules
                )
                _ownerProperties.value = listOf(fullKos) + _ownerProperties.value.filter { it.id != fullKos.id }
                _totalProperties.value = _ownerProperties.value.size
                _featuredProperty.value = fullKos
                _availableRooms.value = totalRooms
                _occupiedRooms.value = 0

                // Buat unit kamar awal di Firestore
                val initialRooms = mutableListOf<OwnerRoomItem>()
                for (i in 1..totalRooms) {
                    val roomNumStr = i.toString().padStart(2, '0')
                    val roomId = "${fullKos.id}-r$roomNumStr"
                    val roomCode = "KOS-$roomNumStr-${(1..4).map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }.joinToString("")}"
                    val roomItem = OwnerRoomItem(
                        id = roomId,
                        name = "Kamar $roomNumStr",
                        propertyId = fullKos.id,
                        roomCode = roomCode,
                        priceMonthlyIdr = finalPrice,
                        status = "Tersedia",
                        facilities = facilities
                    )
                    initialRooms.add(roomItem)
                    val roomData = hashMapOf(
                        "id" to roomId,
                        "propertyId" to fullKos.id,
                        "name" to "Kamar $roomNumStr",
                        "priceMonthlyIdr" to finalPrice,
                        "status" to "available",
                        "roomCode" to roomCode,
                        "facilities" to facilities,
                        "createdAt" to System.currentTimeMillis()
                    )
                    try {
                        firestore.collection("properties").document(fullKos.id)
                            .collection("rooms").document(roomId).set(roomData)
                    } catch (_: Exception) {}
                }
                _roomsList.value = initialRooms

                _activities.value = listOf(
                    OwnerActivityItem(
                        title = "Kos '$name' berhasil ditambahkan",
                        time = "Baru saja",
                        type = ActivityType.ROOM_ADDED
                    )
                ) + _activities.value
            }

            onSuccess()
        }
    }

    fun getPropertyById(propertyId: String): KosUiModel? {
        return _ownerProperties.value.find { it.id == propertyId }
            ?: if (_featuredProperty.value.id == propertyId) _featuredProperty.value else null
    }

    fun updateProperty(
        propertyId: String,
        name: String,
        address: String,
        latitude: Double,
        longitude: Double,
        propertyType: String,
        totalRooms: Int,
        priceMonthly: Int = 650000,
        rules: List<String> = emptyList(),
        facilities: List<String>,
        photoUri: Uri?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val uploadedUrl = if (photoUri != null) {
                ImageUploadHelper.uploadImage(context, photoUri)
            } else null

            val finalPrice = if (priceMonthly > 0) priceMonthly else 650000
            val finalRules = if (rules.isNotEmpty()) rules else listOf("Batas jam bertamu 22.00 WIB", "Dilarang merokok di kamar", "Tamu lawan jenis di ruang tamu", "Dilarang membawa hewan peliharaan")

            try {
                val updateData = mutableMapOf<String, Any>(
                    "name" to name,
                    "address" to address,
                    "latitude" to latitude,
                    "longitude" to longitude,
                    "propertyType" to propertyType.lowercase(),
                    "totalRooms" to totalRooms,
                    "priceMonthlyIdr" to finalPrice,
                    "rules" to finalRules,
                    "facilities" to facilities
                )
                if (uploadedUrl != null) {
                    updateData["imageUrl"] = uploadedUrl
                }
                firestore.collection("properties").document(propertyId).update(updateData).await()
                Log.i(TAG, "Update properti '$name' sukses tersimpan ke Firestore!")
            } catch (e: Exception) {
                Log.w(TAG, "Update properti notice: ${e.message}")
            }

            val currentList = _ownerProperties.value.toMutableList()
            val index = currentList.indexOfFirst { it.id == propertyId }
            if (index != -1) {
                val existing = currentList[index]
                val updated = existing.copy(
                    name = name,
                    address = address,
                    latitude = latitude,
                    longitude = longitude,
                    propertyType = propertyType.lowercase(),
                    totalRooms = totalRooms,
                    priceIdr = finalPrice,
                    rules = finalRules,
                    facilities = facilities,
                    imageUrl = uploadedUrl ?: existing.imageUrl
                )
                currentList[index] = updated
                _ownerProperties.value = currentList

                if (_featuredProperty.value.id == propertyId) {
                    _featuredProperty.value = updated
                }
            } else if (_featuredProperty.value.id == propertyId) {
                val updated = _featuredProperty.value.copy(
                    name = name,
                    address = address,
                    latitude = latitude,
                    longitude = longitude,
                    propertyType = propertyType.lowercase(),
                    totalRooms = totalRooms,
                    priceIdr = finalPrice,
                    rules = finalRules,
                    facilities = facilities,
                    imageUrl = uploadedUrl ?: _featuredProperty.value.imageUrl
                )
                _featuredProperty.value = updated
            }

            updateRoomStats()
            onSuccess()
        }
    }

    fun deleteProperty(propertyId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                firestore.collection("properties").document(propertyId).delete().await()
                Log.i(TAG, "Hapus properti $propertyId berhasil disinkronkan ke Firestore!")
            } catch (e: Exception) {
                Log.w(TAG, "Hapus properti notice: ${e.message}")
            }

            val remaining = _ownerProperties.value.filter { it.id != propertyId }
            _ownerProperties.value = remaining
            _totalProperties.value = remaining.size

            if (_featuredProperty.value.id == propertyId) {
                if (remaining.isNotEmpty()) {
                    _featuredProperty.value = remaining.first()
                }
            }

            updateRoomStats()
            onSuccess()
        }
    }

    fun getRoomById(roomId: String): OwnerRoomItem? {
        return _roomsList.value.find { it.id == roomId }
    }

    fun addNewRoom(
        propertyId: String = "",
        name: String,
        priceIdr: Int,
        status: String,
        facilities: List<String>,
        photoUri: Uri?,
        tenantName: String? = null,
        tenantPhone: String? = null,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val targetPropId = propertyId.ifBlank { _featuredProperty.value.id }
            val roomNumStr = name.filter { it.isDigit() }.padStart(2, '0').ifBlank { "01" }
            val randomPart = (1..4)
                .map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }
                .joinToString("")
            val generatedCode = "KOS-$roomNumStr-$randomPart"

            // Upload foto kamar ke ImgBB jika dipilih dari galeri
            val uploadedUrl = if (photoUri != null) {
                ImageUploadHelper.uploadImage(context, photoUri)
            } else {
                "https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=600&auto=format&fit=crop&q=80"
            }

            val newRoom = OwnerRoomItem(
                id = "room-${System.currentTimeMillis()}",
                name = name,
                propertyId = targetPropId,
                roomCode = generatedCode,
                priceMonthlyIdr = priceIdr,
                status = status,
                tenantName = if (status.equals("Terisi", true)) tenantName else null,
                tenantPhone = if (status.equals("Terisi", true)) tenantPhone else null,
                imageUrl = uploadedUrl,
                facilities = facilities
            )

            // Simpan ke Firestore
            try {
                val roomData = hashMapOf(
                    "id" to newRoom.id,
                    "propertyId" to targetPropId,
                    "name" to name,
                    "priceMonthlyIdr" to priceIdr,
                    "status" to status,
                    "imageUrl" to uploadedUrl,
                    "roomCode" to generatedCode,
                    "tenantName" to tenantName,
                    "tenantPhone" to tenantPhone,
                    "facilities" to facilities,
                    "createdAt" to System.currentTimeMillis()
                )
                firestore.collection("properties").document(targetPropId)
                    .collection("rooms").document(newRoom.id).set(roomData).await()
                Log.i(TAG, "Kamar '$name' sukses tersimpan ke Firestore!")
            } catch (e: Exception) {
                Log.w(TAG, "Sinkronisasi kamar ke Firestore: ${e.message}")
            }

            _roomsList.value = listOf(newRoom) + _roomsList.value
            updateRoomStats()
            onSuccess()
        }
    }

    fun updateRoom(
        roomId: String,
        name: String,
        priceIdr: Int,
        status: String,
        facilities: List<String>,
        photoUri: Uri?,
        tenantName: String? = null,
        tenantPhone: String? = null,
        roomCode: String? = null,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            // Upload foto kamar baru jika ada foto baru yang dipilih
            val uploadedUrl = if (photoUri != null) {
                ImageUploadHelper.uploadImage(context, photoUri)
            } else null

            // Update ke database Firestore
            try {
                val propId = _featuredProperty.value.id
                val updateMap = mutableMapOf<String, Any>(
                    "name" to name,
                    "priceMonthlyIdr" to priceIdr,
                    "status" to status,
                    "facilities" to facilities
                )
                if (uploadedUrl != null) updateMap["imageUrl"] = uploadedUrl
                if (tenantName != null) updateMap["tenantName"] = tenantName
                if (tenantPhone != null) updateMap["tenantPhone"] = tenantPhone
                if (roomCode != null) updateMap["roomCode"] = roomCode

                firestore.collection("properties").document(propId)
                    .collection("rooms").document(roomId).update(updateMap).await()
                Log.i(TAG, "Update kamar '$name' sukses tersimpan ke Firestore!")
            } catch (e: Exception) {
                Log.w(TAG, "Update kamar notice: ${e.message}")
            }

            val current = _roomsList.value.toMutableList()
            val index = current.indexOfFirst { it.id == roomId }
            if (index != -1) {
                val existing = current[index]
                val finalImageUrl = uploadedUrl ?: existing.imageUrl
                current[index] = existing.copy(
                    name = name,
                    priceMonthlyIdr = priceIdr,
                    status = status,
                    facilities = facilities,
                    imageUrl = finalImageUrl,
                    tenantName = if (status.equals("Terisi", true)) (tenantName ?: existing.tenantName) else null,
                    tenantPhone = if (status.equals("Terisi", true)) (tenantPhone ?: existing.tenantPhone) else null,
                    roomCode = roomCode ?: existing.roomCode
                )
                _roomsList.value = current
                updateRoomStats()
            }
            onSuccess()
        }
    }

    fun deleteRoom(roomId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                val propId = _featuredProperty.value.id
                firestore.collection("properties").document(propId)
                    .collection("rooms").document(roomId).delete().await()
                Log.i(TAG, "Hapus kamar $roomId berhasil disinkronkan ke Firestore!")
            } catch (e: Exception) {
                Log.w(TAG, "Hapus kamar notice: ${e.message}")
            }

            _roomsList.value = _roomsList.value.filter { it.id != roomId }
            updateRoomStats()
            onSuccess()
        }
    }

    fun getRoomsForProperty(propertyId: String): List<OwnerRoomItem> {
        val list = _roomsList.value.filter { it.propertyId == propertyId }
        return if (list.isNotEmpty()) list else _roomsList.value.filter { it.propertyId.isBlank() }
    }

    fun generateRoomInviteCode(roomId: String): String {
        val current = _roomsList.value.toMutableList()
        val index = current.indexOfFirst { it.id == roomId }
        if (index != -1) {
            val existing = current[index]
            val roomNumStr = existing.name.filter { it.isDigit() }.padStart(2, '0').ifBlank { "01" }
            val randomPart = (1..4)
                .map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }
                .joinToString("")
            val newCode = "KOS-$roomNumStr-$randomPart"
            current[index] = existing.copy(roomCode = newCode)
            _roomsList.value = current

            viewModelScope.launch {
                try {
                    val propId = existing.propertyId.ifBlank { _featuredProperty.value.id }
                    firestore.collection("properties").document(propId)
                        .collection("rooms").document(roomId).update("roomCode", newCode).await()
                } catch (e: Exception) {
                    Log.w(TAG, "Sync room invite code notice: ${e.message}")
                }
            }
            return newCode
        }
        return ""
    }

    fun generateAllInviteCodesForProperty(propertyId: String) {
        val current = _roomsList.value.toMutableList()
        var updatedAny = false
        for (i in current.indices) {
            if ((current[i].propertyId == propertyId || propertyId.isBlank()) && current[i].roomCode.isBlank()) {
                val roomNumStr = current[i].name.filter { it.isDigit() }.padStart(2, '0').ifBlank { "01" }
                val randomPart = (1..4)
                    .map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }
                    .joinToString("")
                current[i] = current[i].copy(roomCode = "KOS-$roomNumStr-$randomPart")
                updatedAny = true
            }
        }
        if (updatedAny) {
            _roomsList.value = current
        }
    }

    /**
     * Memproses klaim kode undangan oleh penyewa kamar
     */
    fun claimInviteCode(
        code: String,
        tenantName: String,
        tenantPhone: String = "",
        onSuccess: (OwnerRoomItem) -> Unit,
        onError: (String) -> Unit
    ) {
        val trimmedCode = code.trim().uppercase()
        val current = _roomsList.value.toMutableList()
        val index = current.indexOfFirst { it.roomCode.equals(trimmedCode, ignoreCase = true) }
        if (index != -1) {
            val room = current[index]
            val updatedRoom = room.copy(
                status = "Terisi",
                tenantName = tenantName,
                tenantPhone = tenantPhone
            )
            current[index] = updatedRoom
            _roomsList.value = current
            updateRoomStats()

            viewModelScope.launch {
                try {
                    val propId = room.propertyId.ifBlank { _featuredProperty.value.id }
                    firestore.collection("properties").document(propId)
                        .collection("rooms").document(room.id).update(
                            mapOf(
                                "status" to "occupied",
                                "tenantName" to tenantName,
                                "tenantPhone" to tenantPhone
                            )
                        ).await()
                } catch (e: Exception) {
                    Log.w(TAG, "Claim invite code notice: ${e.message}")
                }
            }

            onSuccess(updatedRoom)
        } else {
            onError("Kode undangan tidak valid atau belum terdaftar.")
        }
    }

    suspend fun isTenantConnected(): Boolean {
        return sessionManager.getIsTenantConnected()
    }

    /**
     * Memvalidasi dan menghubungkan akun penyewa berdasarkan nomor HP dan kode kamar
     */
    fun connectTenantWithRoomCode(
        phone: String,
        roomCode: String,
        onSuccess: (room: OwnerRoomItem, kosName: String) -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanPhone = phone.trim()
        val cleanCode = roomCode.trim().uppercase()

        if (cleanPhone.length < 9) {
            onError("Nomor HP minimal 9 digit angka.")
            return
        }

        if (cleanCode.isBlank()) {
            onError("Kode kamar tidak boleh kosong.")
            return
        }

        val current = _roomsList.value.toMutableList()
        val index = current.indexOfFirst { it.roomCode.equals(cleanCode, ignoreCase = true) }

        if (index != -1) {
            val room = current[index]
            val propName = _ownerProperties.value.find { it.id == room.propertyId }?.name
                ?: if (room.propertyId.contains("putra-mandiri") || room.propertyId.isBlank()) "Kos Putra Mandiri" else "Kos KOSIN"

            val updatedRoom = room.copy(
                status = "Terisi",
                tenantName = currentProfile.value?.fullName?.ifBlank { "Penyewa" } ?: "Penyewa",
                tenantPhone = cleanPhone
            )
            current[index] = updatedRoom
            _roomsList.value = current
            updateRoomStats()

            viewModelScope.launch {
                try {
                    val curProfile = sessionManager.userSession.firstOrNull() ?: UserProfile()
                    val newProfile = curProfile.copy(
                        phone = cleanPhone,
                        currentKosName = propName,
                        currentRoomName = room.name
                    )
                    sessionManager.saveSession(newProfile)
                    sessionManager.setTenantConnected(
                        connected = true,
                        kosName = propName,
                        roomName = room.name,
                        roomCode = room.roomCode,
                        phone = cleanPhone
                    )
                    sessionManager.setLastAppMode(AppMode.TENANT)

                    val propId = room.propertyId.ifBlank { _featuredProperty.value.id }
                    if (propId.isNotBlank()) {
                        firestore.collection("properties").document(propId)
                            .collection("rooms").document(room.id).update(
                                mapOf(
                                    "status" to "occupied",
                                    "tenantName" to newProfile.fullName,
                                    "tenantPhone" to cleanPhone
                                )
                            ).await()
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "Sync tenant room claim notice: ${e.message}")
                }
            }

            onSuccess(updatedRoom, propName)
        } else {
            // Cek juga ke Firestore apakah kode kamar ada di remote database
            viewModelScope.launch {
                try {
                    val querySnap = firestore.collectionGroup("rooms")
                        .whereEqualTo("roomCode", cleanCode)
                        .get().await()

                    if (!querySnap.isEmpty) {
                        val doc = querySnap.documents.first()
                        val roomName = doc.getString("name") ?: "Kamar 01"
                        val propId = doc.getString("propertyId") ?: doc.reference.parent.parent?.id ?: ""
                        val propName = if (propId.isNotBlank()) {
                            try {
                                firestore.collection("properties").document(propId).get().await().getString("name") ?: "Kos Putra Mandiri"
                            } catch (_: Exception) {
                                "Kos Putra Mandiri"
                            }
                        } else "Kos Putra Mandiri"

                        val remoteRoom = OwnerRoomItem(
                            id = doc.id,
                            name = roomName,
                            propertyId = propId,
                            roomCode = cleanCode,
                            priceMonthlyIdr = (doc.getLong("priceMonthlyIdr") ?: 750000L).toInt(),
                            status = "Terisi",
                            tenantName = currentProfile.value?.fullName ?: "Penyewa",
                            tenantPhone = cleanPhone
                        )

                        _roomsList.value = listOf(remoteRoom) + _roomsList.value.filter { it.id != doc.id }

                        val curProfile = sessionManager.userSession.firstOrNull() ?: UserProfile()
                        val newProfile = curProfile.copy(
                            phone = cleanPhone,
                            currentKosName = propName,
                            currentRoomName = roomName
                        )
                        sessionManager.saveSession(newProfile)
                        sessionManager.setTenantConnected(
                            connected = true,
                            kosName = propName,
                            roomName = roomName,
                            roomCode = cleanCode,
                            phone = cleanPhone
                        )
                        sessionManager.setLastAppMode(AppMode.TENANT)

                        doc.reference.update(
                            mapOf(
                                "status" to "occupied",
                                "tenantName" to newProfile.fullName,
                                "tenantPhone" to cleanPhone
                            )
                        ).await()

                        onSuccess(remoteRoom, propName)
                    } else {
                        onError("Kode kamar '$cleanCode' tidak ditemukan. Pastikan kode kamar sesuai dengan yang diberikan oleh pemilik kos.")
                    }
                } catch (e: Exception) {
                    onError("Kode kamar '$cleanCode' tidak ditemukan. Pastikan kode kamar sesuai dengan yang diberikan oleh pemilik kos.")
                }
            }
        }
    }

    private fun updateRoomStats() {
        val list = _roomsList.value
        val currentFeatured = _featuredProperty.value
        val featuredId = currentFeatured.id

        val matchingRooms = if (featuredId.isNotBlank()) list.filter { it.propertyId == featuredId } else list
        val available = matchingRooms.count { it.status.equals("Tersedia", true) }
        val occupied = matchingRooms.count { it.status.equals("Terisi", true) }
        val total = if (matchingRooms.isNotEmpty()) matchingRooms.size else currentFeatured.totalRooms

        _availableRooms.value = available
        _occupiedRooms.value = occupied

        if (featuredId.isNotBlank()) {
            val effectiveType = when {
                currentFeatured.name.contains("Putra", ignoreCase = true) -> "putra"
                currentFeatured.name.contains("Putri", ignoreCase = true) -> "putri"
                currentFeatured.propertyType.equals("campur", ignoreCase = true) -> "campur"
                else -> currentFeatured.propertyType
            }
            _featuredProperty.value = currentFeatured.copy(
                propertyType = effectiveType,
                availableRooms = available,
                totalRooms = total
            )
        }

        _ownerProperties.value = _ownerProperties.value.map { prop ->
            val propRooms = list.filter { it.propertyId == prop.id }
            if (propRooms.isNotEmpty()) {
                val propAvailable = propRooms.count { it.status.equals("Tersedia", true) }
                val propTotal = propRooms.size
                prop.copy(
                    availableRooms = propAvailable,
                    totalRooms = propTotal
                )
            } else {
                prop
            }
        }
    }

    fun verifyInvoicePayment(invoiceId: String, onSuccess: () -> Unit) {
        updateInvoiceDecision(invoiceId, "Setujui") {
            onSuccess()
        }
    }

    fun getInvoiceById(invoiceId: String): OwnerInvoiceItem? {
        return _invoicesList.value.find { it.id == invoiceId }
    }

    fun updateInvoiceDecision(
        invoiceId: String,
        decision: String, // "Setujui", "Tolak", "Tunggu"
        rejectionReason: String? = null,
        onSuccess: (String) -> Unit
    ) {
        viewModelScope.launch {
            val newStatus = when (decision.lowercase()) {
                "setujui" -> "Lunas"
                "tolak" -> "Ditolak"
                else -> "Menunggu"
            }

            try {
                firestore.collection("invoices").document(invoiceId).update(
                    mapOf(
                        "status" to newStatus,
                        "rejectionReason" to (rejectionReason ?: "")
                    )
                ).await()
                Log.i(TAG, "Keputusan tagihan $invoiceId -> $newStatus sukses disinkronkan ke Firestore!")
            } catch (e: Exception) {
                Log.w(TAG, "Sinkronisasi keputusan tagihan: ${e.message}")
            }

            val current = _invoicesList.value.toMutableList()
            val index = current.indexOfFirst { it.id == invoiceId }
            if (index != -1) {
                val existing = current[index]
                current[index] = existing.copy(
                    status = newStatus,
                    rejectionReason = rejectionReason
                )
                _invoicesList.value = current
                _overdueInvoices.value = current.count { it.status.equals("Belum dibayar", true) }
            }
            onSuccess(newStatus)
        }
    }

    fun sendRentReminderMessage(tenantName: String, roomInfo: String, amountIdr: Int, dueDate: String, chatId: String): String {
        val amountFormatted = CurrencyUtils.formatRupiah(amountIdr)
        val messageText = "Halo $tenantName, mengingatkan tagihan sewa bulanan untuk $roomInfo sebesar $amountFormatted telah jatuh tempo pada $dueDate. Mohon segera melakukan transfer pembayaran dan konfirmasi bukti di aplikasi KOSIN. Terima kasih!"
        sendChatMessage(chatId = chatId, text = messageText)
        return messageText
    }

    fun markChatAsRead(chatId: String) {
        val current = _chatConversations.value.toMutableList()
        val index = current.indexOfFirst { it.id == chatId }
        if (index != -1 && current[index].unreadCount > 0) {
            current[index] = current[index].copy(unreadCount = 0)
            _chatConversations.value = current
        }
    }

    fun getChatConversation(chatId: String): ChatConversationItem? {
        val inList = _chatConversations.value.find { it.id == chatId }
        if (inList != null) return inList
        val contact = allTenantContacts.find { it.id == chatId } ?: return null
        return ChatConversationItem(
            id = contact.id,
            name = contact.name,
            roomTag = contact.roomTag,
            isOfficial = contact.isOfficial,
            lastMessage = "Mulai percakapan dengan ${contact.name}",
            time = "Baru saja",
            unreadCount = 0,
            isOnline = true,
            phoneNumber = contact.phoneNumber
        )
    }

    fun startOrGetChat(contact: OwnerTenantContactItem): String {
        val existing = _chatConversations.value.find { it.id == contact.id }
        if (existing == null) {
            val newConv = ChatConversationItem(
                id = contact.id,
                name = contact.name,
                roomTag = contact.roomTag,
                isOfficial = contact.isOfficial,
                lastMessage = "Mulai percakapan dengan ${contact.name}",
                time = "Baru saja",
                unreadCount = 0,
                isOnline = true,
                phoneNumber = contact.phoneNumber
            )
            _chatConversations.value = listOf(newConv) + _chatConversations.value
            if (!_chatMessagesMap.value.containsKey(contact.id)) {
                val currentMap = _chatMessagesMap.value.toMutableMap()
                currentMap[contact.id] = emptyList()
                _chatMessagesMap.value = currentMap
            }
        }
        return contact.id
    }

    fun getMessagesForChat(chatId: String): List<MessageBubbleItem> {
        return _chatMessagesMap.value[chatId] ?: emptyList()
    }

    fun sendChatMessage(
        chatId: String,
        text: String = "",
        type: MessageType = MessageType.TEXT,
        mediaUri: Uri? = null,
        mediaName: String? = null,
        voiceDuration: String? = null
    ) {
        val timeNow = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        val newMsg = MessageBubbleItem(
            id = "msg-${System.currentTimeMillis()}",
            senderName = "Pemilik",
            text = text,
            time = timeNow,
            isOutgoing = true,
            isRead = false,
            messageType = type,
            mediaUri = mediaUri,
            mediaName = mediaName,
            voiceDuration = voiceDuration
        )

        val currentMap = _chatMessagesMap.value.toMutableMap()
        val currentList = (currentMap[chatId] ?: emptyList()).toMutableList()
        currentList.add(newMsg)
        currentMap[chatId] = currentList
        _chatMessagesMap.value = currentMap

        val currentConversations = _chatConversations.value.toMutableList()
        val convIndex = currentConversations.indexOfFirst { it.id == chatId }
        if (convIndex != -1) {
            val previewText = when (type) {
                MessageType.IMAGE -> "📷 Foto terkirim"
                MessageType.DOCUMENT -> "📄 ${mediaName ?: "Dokumen"}"
                MessageType.VOICE_NOTE -> "🎤 Pesan Suara (${voiceDuration ?: "0:05"})"
                MessageType.LOCATION -> "📍 Berbagi Lokasi"
                else -> text
            }
            currentConversations[convIndex] = currentConversations[convIndex].copy(
                lastMessage = previewText,
                time = timeNow
            )
            _chatConversations.value = currentConversations
        }

        // Sinkronisasi pesan chat ke Firestore
        viewModelScope.launch {
            try {
                val chatData = hashMapOf(
                    "chatId" to chatId,
                    "content" to (text.ifBlank {
                        when (type) {
                            MessageType.IMAGE -> "Foto Terkirim"
                            MessageType.DOCUMENT -> mediaName ?: "Dokumen"
                            MessageType.VOICE_NOTE -> "Pesan Suara ($voiceDuration)"
                            else -> "Pesan"
                        }
                    }),
                    "senderRole" to "owner",
                    "messageType" to type.name.lowercase(),
                    "mediaName" to mediaName,
                    "voiceDuration" to voiceDuration,
                    "createdAt" to System.currentTimeMillis()
                )
                firestore.collection("chats").document(chatId).collection("messages").add(chatData).await()
                Log.i(TAG, "Pesan chat tersimpan ke database Firestore!")
            } catch (e: Exception) {
                Log.w(TAG, "Kirim chat ke Firestore: ${e.message}")
            }
        }
    }
}
