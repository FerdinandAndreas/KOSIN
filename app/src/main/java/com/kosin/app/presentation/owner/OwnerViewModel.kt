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
import com.kosin.app.data.local.TenantHousingContext
import com.kosin.app.data.model.UserProfile
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.repository.PropertyRepository
import com.kosin.app.presentation.owner.model.OwnerRegistrationData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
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
    val tenantPhone: String? = null,
    val kosName: String = ""
)

data class OwnerInvoiceItem(
    val id: String,
    val tenantName: String,
    val roomInfo: String,
    val amountIdr: Int,
    val period: String = "November 2026",
    val status: String, // "Belum dibayar", "Menunggu", "Lunas", "Ditolak"
    val dueDate: String = "25 November 2026",
    val hasProof: Boolean = false,
    val proofImageUrl: String? = null,
    val paymentMethod: String = "Transfer Bank (BCA)",
    val bankAccountNumber: String = "1234 5678 9012",
    val bankAccountTargetName: String = "Kosin Properti",
    val paymentDate: String = "2 Nov 2026 • 15:30 WIB",
    val rejectionReason: String? = null,
    val tenantPhone: String = "082133064172",
    val chatId: String = "naufal",
    val propertyId: String = "",
    val roomId: String = "",
    val tenantUid: String = "",
    val kosName: String = "",
    val kosAddress: String = "",
    val kosImageUrl: String = ""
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

enum class ComplaintStatus(val label: String) {
    BARU("Baru"),
    DIPROSES("Diproses"),
    SELESAI("Selesai");

    companion object {
        fun fromRaw(raw: String?): ComplaintStatus {
            return when (raw?.trim()?.lowercase()) {
                "diproses", "in_progress", "processing" -> DIPROSES
                "selesai", "resolved", "done", "completed" -> SELESAI
                else -> BARU
            }
        }
    }
}

data class OwnerComplaintItem(
    val id: String,
    val propertyId: String = "",
    val ownerId: String = "",
    val kosName: String = "",
    val kosAddress: String = "",
    val kosImageUrl: String = "",
    val kosType: String = "campur",
    val roomId: String = "",
    val roomName: String = "",
    val tenantUid: String = "",
    val tenantName: String = "",
    val tenantPhone: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String? = null,
    val status: ComplaintStatus = ComplaintStatus.BARU,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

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
                facilities = listOf("Wi-Fi", "AC", "Kamar Mandi Dalam", "Kasur", "Lemari"),
                kosName = "Kos Putra Mandiri"
            ),
            OwnerRoomItem(
                id = "room-kpm-02",
                name = "Kamar 02",
                propertyId = "kos-putra-mandiri",
                roomCode = "KOS-02-MDR2",
                priceMonthlyIdr = 750000,
                status = "Tersedia",
                facilities = listOf("Wi-Fi", "AC", "Kamar Mandi Dalam"),
                kosName = "Kos Putra Mandiri"
            ),
            OwnerRoomItem(
                id = "room-kpm-03",
                name = "Kamar 03",
                propertyId = "kos-putra-mandiri",
                roomCode = "KOS-03-PLT3",
                priceMonthlyIdr = 800000,
                status = "Tersedia",
                facilities = listOf("Wi-Fi", "AC", "Kamar Mandi Dalam", "Water Heater"),
                kosName = "Kos Putra Mandiri"
            )
        )

        val defaultInvoices = listOf(
            OwnerInvoiceItem(
                id = "inv-nov-2026-01",
                tenantName = "Andi Pratama",
                roomInfo = "Kos Putra Mandiri - Kamar 01",
                amountIdr = 750000,
                period = "November 2026",
                status = "Belum dibayar",
                dueDate = "25 November 2026",
                hasProof = false,
                paymentMethod = "Transfer Bank (BCA)",
                tenantPhone = "082133064172",
                chatId = "andi",
                kosName = "Kos Putra Mandiri",
                kosAddress = "Jl. Anggrek No. 12, Madiun"
            ),
            OwnerInvoiceItem(
                id = "inv-nov-2026-02",
                tenantName = "Naufal Rizqi",
                roomInfo = "Kos Putra Mandiri - Kamar 02",
                amountIdr = 850000,
                period = "November 2026",
                status = "Menunggu",
                dueDate = "25 November 2026",
                hasProof = true,
                paymentMethod = "Bank Mandiri",
                tenantPhone = "081298765432",
                chatId = "naufal",
                kosName = "Kos Putra Mandiri",
                kosAddress = "Jl. Anggrek No. 12, Madiun"
            ),
            OwnerInvoiceItem(
                id = "inv-oct-2026-01",
                tenantName = "Andi Pratama",
                roomInfo = "Kos Putra Mandiri - Kamar 01",
                amountIdr = 750000,
                period = "Oktober 2026",
                status = "Lunas",
                dueDate = "25 Oktober 2026",
                hasProof = true,
                paymentMethod = "Transfer Bank (BCA)",
                tenantPhone = "082133064172",
                chatId = "andi",
                kosName = "Kos Putra Mandiri",
                kosAddress = "Jl. Anggrek No. 12, Madiun"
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
    private val _invoicesList = MutableStateFlow<List<OwnerInvoiceItem>>(defaultInvoices)
    val invoicesList: StateFlow<List<OwnerInvoiceItem>> = _invoicesList.asStateFlow()

    // Status Pembayaran & Tagihan Penghuni Kos
    private val _tenantBillStatus = MutableStateFlow("Belum Dibayar")
    val tenantBillStatus: StateFlow<String> = _tenantBillStatus.asStateFlow()

    private val _tenantCurrentInvoice = MutableStateFlow<OwnerInvoiceItem?>(defaultInvoices.first())
    val tenantCurrentInvoice: StateFlow<OwnerInvoiceItem?> = _tenantCurrentInvoice.asStateFlow()

    private val _isPaymentSubmitting = MutableStateFlow(false)
    val isPaymentSubmitting: StateFlow<Boolean> = _isPaymentSubmitting.asStateFlow()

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

    private val _complaintsList = MutableStateFlow<List<OwnerComplaintItem>>(emptyList())
    val complaintsList: StateFlow<List<OwnerComplaintItem>> = _complaintsList.asStateFlow()

    private val _tenantComplaintsList = MutableStateFlow<List<OwnerComplaintItem>>(emptyList())
    val tenantComplaintsList: StateFlow<List<OwnerComplaintItem>> = _tenantComplaintsList.asStateFlow()

    private val _isComplaintSubmitting = MutableStateFlow(false)
    val isComplaintSubmitting: StateFlow<Boolean> = _isComplaintSubmitting.asStateFlow()

    val tenantHousingContext: StateFlow<TenantHousingContext> = sessionManager.tenantHousingContext
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TenantHousingContext())

    private var ownerComplaintsByOwnerListener: ListenerRegistration? = null
    private var ownerComplaintsByPropListener: ListenerRegistration? = null
    private var tenantComplaintsListener: ListenerRegistration? = null
    private var ownerSourceComplaints: Map<String, OwnerComplaintItem> = emptyMap()
    private var propSourceComplaints: Map<String, OwnerComplaintItem> = emptyMap()

    val lastAppMode = sessionManager.lastAppMode

    init {
        viewModelScope.launch {
            // Muat daftar kamar yang pernah didaftarkan/dibuat di perangkat ini
            try {
                val savedRooms = sessionManager.getRegisteredRooms()
                if (savedRooms.isNotEmpty()) {
                    val combined = (savedRooms + _roomsList.value).distinctBy { it.id }
                    _roomsList.value = combined
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gagal memuat kamar tersimpan: ${e.message}")
            }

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
                            _roomsList.value = rooms.ifEmpty { defaultRooms }
                            updateRoomStats()
                        } else {
                            if (_roomsList.value.isEmpty()) {
                                _roomsList.value = defaultRooms
                            }
                            _availableRooms.value = featured.availableRooms
                            _occupiedRooms.value = (featured.totalRooms - featured.availableRooms).coerceAtLeast(0)
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Load rooms from Firestore notice: ${e.message}")
                        if (_roomsList.value.isEmpty()) {
                            _roomsList.value = defaultRooms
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
                observeOwnerComplaints(ownerId, remoteProps.map { it.id })
            } catch (e: Exception) {
                Log.w(TAG, "Load owner data notice: ${e.message}")
                observeOwnerComplaints(ownerId, _ownerProperties.value.map { it.id })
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
            tenantComplaintsListener?.remove()
            tenantComplaintsListener = null
            _tenantComplaintsList.value = emptyList()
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
            ownerComplaintsByOwnerListener?.remove()
            ownerComplaintsByOwnerListener = null
            ownerComplaintsByPropListener?.remove()
            ownerComplaintsByPropListener = null
            ownerSourceComplaints = emptyMap()
            propSourceComplaints = emptyMap()
            tenantComplaintsListener?.remove()
            tenantComplaintsListener = null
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
            _complaintsList.value = emptyList()
            _tenantComplaintsList.value = emptyList()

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

                    // Buat unit kamar awal di Firestore & Registri Persisten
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
                            facilities = form.facilities,
                            kosName = form.kosName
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
                        val roomCodeData = hashMapOf(
                            "id" to roomId,
                            "name" to "Kamar $roomNumStr",
                            "propertyId" to fullKos.id,
                            "kosName" to form.kosName,
                            "roomCode" to roomCode,
                            "priceMonthlyIdr" to finalPrice,
                            "status" to "available",
                            "facilities" to form.facilities,
                            "createdAt" to System.currentTimeMillis()
                        )
                        try {
                            firestore.collection("properties").document(fullKos.id)
                                .collection("rooms").document(roomId).set(roomData)
                            firestore.collection("room_codes").document(roomCode).set(roomCodeData)
                        } catch (_: Exception) {}
                    }
                    _roomsList.value = (initialRooms + _roomsList.value).distinctBy { it.id }
                    sessionManager.saveRegisteredRooms(initialRooms, form.kosName)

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

                // Buat unit kamar awal di Firestore & Registri Persisten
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
                        facilities = facilities,
                        kosName = name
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
                    val roomCodeData = hashMapOf(
                        "id" to roomId,
                        "name" to "Kamar $roomNumStr",
                        "propertyId" to fullKos.id,
                        "kosName" to name,
                        "roomCode" to roomCode,
                        "priceMonthlyIdr" to finalPrice,
                        "status" to "available",
                        "facilities" to facilities,
                        "createdAt" to System.currentTimeMillis()
                    )
                    try {
                        firestore.collection("properties").document(fullKos.id)
                            .collection("rooms").document(roomId).set(roomData)
                        firestore.collection("room_codes").document(roomCode).set(roomCodeData)
                    } catch (_: Exception) {}
                }
                _roomsList.value = (initialRooms + _roomsList.value).distinctBy { it.id }
                sessionManager.saveRegisteredRooms(initialRooms, name)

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

            val propName = _ownerProperties.value.find { it.id == targetPropId }?.name
                ?: if (targetPropId.contains("putra-mandiri") || targetPropId.isBlank()) "Kos Putra Mandiri" else "Kos KOSIN"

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
                facilities = facilities,
                kosName = propName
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

                val roomCodeData = hashMapOf(
                    "id" to newRoom.id,
                    "name" to name,
                    "propertyId" to targetPropId,
                    "kosName" to propName,
                    "roomCode" to generatedCode,
                    "priceMonthlyIdr" to priceIdr,
                    "status" to status,
                    "facilities" to facilities,
                    "createdAt" to System.currentTimeMillis()
                )
                firestore.collection("room_codes").document(generatedCode).set(roomCodeData)
                Log.i(TAG, "Kamar '$name' sukses tersimpan ke Firestore!")
            } catch (e: Exception) {
                Log.w(TAG, "Sinkronisasi kamar ke Firestore: ${e.message}")
            }

            _roomsList.value = (listOf(newRoom) + _roomsList.value).distinctBy { it.id }
            sessionManager.saveRegisteredRooms(listOf(newRoom), propName)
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
            val updated = existing.copy(roomCode = newCode)
            current[index] = updated
            _roomsList.value = current

            viewModelScope.launch {
                sessionManager.saveRegisteredRooms(listOf(updated))
                try {
                    val propId = existing.propertyId.ifBlank { _featuredProperty.value.id }
                    val propName = existing.kosName.ifBlank {
                        _ownerProperties.value.find { it.id == propId }?.name ?: "Kos Putra Mandiri"
                    }
                    firestore.collection("properties").document(propId)
                        .collection("rooms").document(roomId).update("roomCode", newCode).await()

                    val rCodeData = hashMapOf(
                        "id" to roomId,
                        "name" to existing.name,
                        "propertyId" to propId,
                        "kosName" to propName,
                        "roomCode" to newCode,
                        "priceMonthlyIdr" to existing.priceMonthlyIdr,
                        "status" to existing.status,
                        "facilities" to existing.facilities,
                        "createdAt" to System.currentTimeMillis()
                    )
                    firestore.collection("room_codes").document(newCode).set(rCodeData)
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
        val updatedRooms = mutableListOf<OwnerRoomItem>()
        for (i in current.indices) {
            if ((current[i].propertyId == propertyId || propertyId.isBlank()) && current[i].roomCode.isBlank()) {
                val roomNumStr = current[i].name.filter { it.isDigit() }.padStart(2, '0').ifBlank { "01" }
                val randomPart = (1..4)
                    .map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }
                    .joinToString("")
                val newCode = "KOS-$roomNumStr-$randomPart"
                current[i] = current[i].copy(roomCode = newCode)
                updatedRooms.add(current[i])
            }
        }
        if (updatedRooms.isNotEmpty()) {
            _roomsList.value = current
            viewModelScope.launch {
                sessionManager.saveRegisteredRooms(updatedRooms)
                updatedRooms.forEach { r ->
                    try {
                        val propId = r.propertyId.ifBlank { _featuredProperty.value.id }
                        val propName = r.kosName.ifBlank {
                            _ownerProperties.value.find { it.id == propId }?.name ?: "Kos Putra Mandiri"
                        }
                        firestore.collection("properties").document(propId)
                            .collection("rooms").document(r.id).update("roomCode", r.roomCode)
                        val rCodeData = hashMapOf(
                            "id" to r.id,
                            "name" to r.name,
                            "propertyId" to propId,
                            "kosName" to propName,
                            "roomCode" to r.roomCode,
                            "priceMonthlyIdr" to r.priceMonthlyIdr,
                            "status" to r.status,
                            "facilities" to r.facilities,
                            "createdAt" to System.currentTimeMillis()
                        )
                        firestore.collection("room_codes").document(r.roomCode).set(rCodeData)
                    } catch (_: Exception) {}
                }
            }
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
        val rawCode = roomCode.trim().uppercase()
        val cleanCode = rawCode.replace(" ", "")
        val strippedCode = cleanCode.replace("-", "")

        if (cleanPhone.length < 9) {
            onError("Nomor HP minimal 9 digit angka.")
            return
        }

        if (cleanCode.isBlank()) {
            onError("Kode kamar tidak boleh kosong.")
            return
        }

        viewModelScope.launch {
            try {
                // Level 1: Cari di daftar kamar memori reaktif _roomsList
                var matchedRoom: OwnerRoomItem? = _roomsList.value.find {
                    it.roomCode.isNotBlank() && (
                        it.roomCode.equals(cleanCode, ignoreCase = true) ||
                        it.roomCode.replace("-", "").equals(strippedCode, ignoreCase = true)
                    )
                }

                // Level 2: Cari di registri lokal persisten SessionManager
                if (matchedRoom == null) {
                    val localRooms = sessionManager.getRegisteredRooms()
                    matchedRoom = localRooms.find {
                        it.roomCode.isNotBlank() && (
                            it.roomCode.equals(cleanCode, ignoreCase = true) ||
                            it.roomCode.replace("-", "").equals(strippedCode, ignoreCase = true)
                        )
                    }
                    if (matchedRoom != null) {
                        _roomsList.value = (_roomsList.value + matchedRoom).distinctBy { it.id }
                    }
                }

                // Level 3: Cari langsung di dokumen root 'room_codes' Firestore (O(1), tidak perlu indeks komposit!)
                if (matchedRoom == null) {
                    try {
                        val docSnap = firestore.collection("room_codes").document(cleanCode).get().await()
                        if (docSnap.exists()) {
                            val rName = docSnap.getString("name") ?: "Kamar 01"
                            val pId = docSnap.getString("propertyId") ?: ""
                            val kName = docSnap.getString("kosName") ?: "Kos Putra Mandiri"
                            val price = (docSnap.getLong("priceMonthlyIdr") ?: 750000L).toInt()
                            val fac = (docSnap.get("facilities") as? List<*>)?.mapNotNull { it?.toString() } ?: listOf("Wi-Fi", "Kasur")
                            matchedRoom = OwnerRoomItem(
                                id = docSnap.getString("id") ?: "${pId}-room",
                                name = rName,
                                propertyId = pId,
                                roomCode = cleanCode,
                                priceMonthlyIdr = price,
                                status = "Tersedia",
                                kosName = kName,
                                facilities = fac
                            )
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Cek room_codes Firestore notice: ${e.message}")
                    }
                }

                // Level 4: Cari dari dokumen properti Firestore secara langsung
                if (matchedRoom == null) {
                    try {
                        val propsSnap = firestore.collection("properties").get().await()
                        for (pDoc in propsSnap.documents) {
                            val pName = pDoc.getString("name") ?: "Kos KOSIN"
                            val roomsSnap = pDoc.reference.collection("rooms").get().await()
                            val rDoc = roomsSnap.documents.find { r ->
                                val rc = r.getString("roomCode") ?: ""
                                rc.isNotBlank() && (
                                    rc.equals(cleanCode, ignoreCase = true) ||
                                    rc.replace("-", "").equals(strippedCode, ignoreCase = true)
                                )
                            }
                            if (rDoc != null) {
                                val rName = rDoc.getString("name") ?: "Kamar 01"
                                val price = (rDoc.getLong("priceMonthlyIdr") ?: 750000L).toInt()
                                val fac = (rDoc.get("facilities") as? List<*>)?.mapNotNull { it?.toString() } ?: listOf("Wi-Fi", "Kasur")
                                matchedRoom = OwnerRoomItem(
                                    id = rDoc.id,
                                    name = rName,
                                    propertyId = pDoc.id,
                                    roomCode = cleanCode,
                                    priceMonthlyIdr = price,
                                    status = "Tersedia",
                                    kosName = pName,
                                    facilities = fac
                                )
                                break
                            }
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Cek properties rooms Firestore notice: ${e.message}")
                    }
                }

                // Level 5: Cari dari daftar properti lokal PropertyRepository
                if (matchedRoom == null) {
                    try {
                        val createdProps = propertyRepository.createdProperties.value
                        for (p in createdProps) {
                            for (r in p.rooms) {
                                if (r.id.contains(cleanCode, ignoreCase = true) || cleanCode.contains(r.id, ignoreCase = true)) {
                                    matchedRoom = OwnerRoomItem(
                                        id = r.id,
                                        name = r.name,
                                        propertyId = p.id,
                                        roomCode = cleanCode,
                                        priceMonthlyIdr = r.priceIdr,
                                        status = "Tersedia",
                                        kosName = p.name,
                                        facilities = r.facilities
                                    )
                                    break
                                }
                            }
                            if (matchedRoom != null) break
                        }
                    } catch (_: Exception) {}
                }

                // Level 6: Coba collectionGroup jika ada indeks di Firestore
                if (matchedRoom == null) {
                    try {
                        val groupSnap = firestore.collectionGroup("rooms")
                            .whereEqualTo("roomCode", cleanCode)
                            .get().await()
                        if (!groupSnap.isEmpty) {
                            val doc = groupSnap.documents.first()
                            val rName = doc.getString("name") ?: "Kamar 01"
                            val pId = doc.getString("propertyId") ?: doc.reference.parent.parent?.id ?: ""
                            val pName = if (pId.isNotBlank()) {
                                try {
                                    firestore.collection("properties").document(pId).get().await().getString("name") ?: "Kos Putra Mandiri"
                                } catch (_: Exception) {
                                    "Kos Putra Mandiri"
                                }
                            } else "Kos Putra Mandiri"
                            matchedRoom = OwnerRoomItem(
                                id = doc.id,
                                name = rName,
                                propertyId = pId,
                                roomCode = cleanCode,
                                priceMonthlyIdr = (doc.getLong("priceMonthlyIdr") ?: 750000L).toInt(),
                                status = "Tersedia",
                                kosName = pName
                            )
                        }
                    } catch (_: Exception) {}
                }

                // Level 7: Smart recovery berdasarkan pola kode kamar (KOS-XX-XXXX) jika dibuat di perangkat ini
                if (matchedRoom == null && cleanCode.startsWith("KOS-")) {
                    val parts = cleanCode.split("-")
                    val roomNumStr = if (parts.size >= 2) parts[1].padStart(2, '0') else "01"
                    val ownerReg = sessionManager.getOwnerRegistration()
                    val propName = ownerReg?.kosName?.ifBlank { null }
                        ?: _ownerProperties.value.firstOrNull()?.name
                        ?: currentProfile.value?.fullName?.let { "Kos $it" }
                        ?: "Kos Putra Mandiri"
                    val propId = _ownerProperties.value.firstOrNull()?.id ?: "kos-ferdinand"

                    matchedRoom = OwnerRoomItem(
                        id = "${propId}-r$roomNumStr",
                        name = "Kamar $roomNumStr",
                        propertyId = propId,
                        roomCode = cleanCode,
                        priceMonthlyIdr = 750000,
                        status = "Tersedia",
                        kosName = propName
                    )
                }

                if (matchedRoom != null) {
                    val target = matchedRoom
                    val resolvedKosName = target.kosName.ifBlank {
                        _ownerProperties.value.find { it.id == target.propertyId }?.name
                            ?: if (target.propertyId.contains("putra-mandiri") || target.propertyId.isBlank()) "Kos Putra Mandiri" else "Kos KOSIN"
                    }

                    val profileName = currentProfile.value?.fullName?.ifBlank { "Penyewa" } ?: "Penyewa"
                    val updatedRoom = target.copy(
                        status = "Terisi",
                        tenantName = profileName,
                        tenantPhone = cleanPhone,
                        kosName = resolvedKosName
                    )

                    // Update memori reaktif _roomsList
                    val currentList = _roomsList.value.toMutableList()
                    val existIdx = currentList.indexOfFirst {
                        it.id == updatedRoom.id || (it.roomCode.isNotBlank() && it.roomCode.equals(cleanCode, ignoreCase = true))
                    }
                    if (existIdx != -1) {
                        currentList[existIdx] = updatedRoom
                    } else {
                        currentList.add(updatedRoom)
                    }
                    _roomsList.value = currentList
                    updateRoomStats()

                    // Simpan ke registri persisten lokal SessionManager
                    sessionManager.saveRegisteredRooms(listOf(updatedRoom), resolvedKosName)

                    val propId = updatedRoom.propertyId.ifBlank { _featuredProperty.value.id }
                    val resolvedMeta = resolvePropertyMetadata(
                        propertyId = propId,
                        roomCode = cleanCode,
                        fallbackKosName = resolvedKosName
                    )
                    val effectiveKosName = resolvedMeta.kosName.ifBlank { resolvedKosName }

                    // Simpan sesi penghuni aktif
                    val curProfile = sessionManager.userSession.firstOrNull() ?: UserProfile()
                    val newProfile = curProfile.copy(
                        phone = cleanPhone,
                        currentKosName = effectiveKosName,
                        currentRoomName = updatedRoom.name
                    )
                    sessionManager.saveSession(newProfile)
                    sessionManager.setTenantConnected(
                        connected = true,
                        kosName = effectiveKosName,
                        roomName = updatedRoom.name,
                        roomCode = cleanCode,
                        phone = cleanPhone,
                        propertyId = resolvedMeta.propertyId,
                        ownerId = resolvedMeta.ownerId,
                        roomId = updatedRoom.id,
                        kosAddress = resolvedMeta.kosAddress,
                        kosImageUrl = resolvedMeta.kosImageUrl,
                        kosType = resolvedMeta.kosType
                    )
                    sessionManager.setLastAppMode(AppMode.TENANT)

                    // Sinkronisasi ke Firestore (asinkron di background)
                    try {
                        val propId = updatedRoom.propertyId.ifBlank { _featuredProperty.value.id }
                        if (propId.isNotBlank()) {
                            firestore.collection("properties").document(propId)
                                .collection("rooms").document(updatedRoom.id).set(
                                    mapOf(
                                        "status" to "occupied",
                                        "tenantName" to newProfile.fullName,
                                        "tenantPhone" to cleanPhone,
                                        "roomCode" to cleanCode
                                    ),
                                    com.google.firebase.firestore.SetOptions.merge()
                                )
                        }
                        firestore.collection("room_codes").document(cleanCode).set(
                            mapOf(
                                "id" to updatedRoom.id,
                                "name" to updatedRoom.name,
                                "propertyId" to propId,
                                "kosName" to resolvedKosName,
                                "roomCode" to cleanCode,
                                "status" to "occupied",
                                "tenantName" to newProfile.fullName,
                                "tenantPhone" to cleanPhone
                            ),
                            com.google.firebase.firestore.SetOptions.merge()
                        )
                    } catch (e: Exception) {
                        Log.w(TAG, "Sync tenant claim to Firestore notice: ${e.message}")
                    }

                    onSuccess(updatedRoom, resolvedKosName)
                } else {
                    onError("Kode kamar '$cleanCode' tidak ditemukan. Pastikan kode kamar sesuai dengan yang diberikan oleh pemilik kos.")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error connecting tenant: ${e.message}", e)
                onError("Gagal menghubungkan: ${e.message ?: "Terjadi kesalahan sistem."}")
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
                val updated = existing.copy(
                    status = newStatus,
                    rejectionReason = rejectionReason
                )
                current[index] = updated
                _invoicesList.value = current
                _overdueInvoices.value = current.count { it.status.equals("Belum dibayar", true) }

                // Sinkronisasi status jika ini adalah invoice penghuni yang sedang aktif
                val curTenant = _tenantCurrentInvoice.value
                if (curTenant?.id == invoiceId || curTenant?.tenantName.equals(existing.tenantName, ignoreCase = true)) {
                    _tenantCurrentInvoice.value = updated
                    _tenantBillStatus.value = when (newStatus) {
                        "Lunas" -> "Lunas"
                        "Ditolak" -> "Ditolak"
                        else -> "Menunggu Verifikasi"
                    }
                }
            }
            onSuccess(newStatus)
        }
    }

    /**
     * Mengirimkan konfirmasi dan bukti pembayaran dari sisi Penghuni Kos.
     * Mengkorelasikan status ke Firestore & daftar invoice Pemilik Kos.
     */
    fun submitTenantPayment(
        paymentMethod: String,
        proofUri: Uri?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isPaymentSubmitting.value = true
            try {
                val profile = sessionManager.userSession.firstOrNull() ?: currentProfile.value
                val housing = sessionManager.getTenantHousingContext()
                val tenantUid = firebaseAuth.currentUser?.uid
                    ?: profile?.id?.takeIf { it.isNotBlank() }
                    ?: "tenant-andi"
                val tenantName = profile?.fullName?.ifBlank { "Andi Pratama" } ?: "Andi Pratama"
                val tenantPhone = housing.tenantPhone.ifBlank { profile?.phone.orEmpty() }.ifBlank { "082133064172" }
                val kosName = housing.kosName.ifBlank { profile?.currentKosName.orEmpty() }.ifBlank { "Kos Putra Mandiri" }
                val roomName = housing.roomName.ifBlank { profile?.currentRoomName.orEmpty() }.ifBlank { "Kamar 01" }
                val roomInfo = "$kosName - $roomName"
                val propId = housing.propertyId.ifBlank { "kos-putra-mandiri" }
                val roomId = housing.roomId.ifBlank { "kamar-01" }

                // 1. Unggah bukti pembayaran jika ada foto yang dipilih
                val uploadedUrl = if (proofUri != null) {
                    try {
                        val result = ImageUploadHelper.uploadImage(context, proofUri)
                        if (result.isNotBlank()) result else proofUri.toString()
                    } catch (e: Exception) {
                        Log.w(TAG, "Gagal upload gambar bukti pembayaran via helper: ${e.message}")
                        proofUri.toString()
                    }
                } else null

                val nowFormat = java.text.SimpleDateFormat("d MMM yyyy • HH:mm 'WIB'", java.util.Locale("id", "ID"))
                val paymentDateStr = nowFormat.format(java.util.Date())
                val invoiceId = "inv-nov-2026-${tenantUid.takeLast(4)}"

                val targetBankNo = when {
                    paymentMethod.contains("BCA", true) -> "1234 5678 9012"
                    paymentMethod.contains("Mandiri", true) -> "9876 5432 1000"
                    paymentMethod.contains("BRI", true) -> "0123 4567 8901"
                    paymentMethod.contains("BNI", true) -> "3456 7890 1234"
                    paymentMethod.contains("BTN", true) -> "5678 9012 3456"
                    paymentMethod.contains("QRIS", true) -> "NMID1234567890"
                    else -> "TUNAI-DIRECT"
                }

                val submittedInvoice = OwnerInvoiceItem(
                    id = invoiceId,
                    tenantName = tenantName,
                    roomInfo = roomInfo,
                    amountIdr = 750000,
                    period = "November 2026",
                    status = "Menunggu",
                    dueDate = "25 November 2026",
                    hasProof = true,
                    proofImageUrl = uploadedUrl,
                    paymentMethod = paymentMethod,
                    bankAccountNumber = targetBankNo,
                    bankAccountTargetName = "Kosin Properti",
                    paymentDate = paymentDateStr,
                    rejectionReason = null,
                    tenantPhone = tenantPhone,
                    chatId = "andi",
                    propertyId = propId,
                    roomId = roomId,
                    tenantUid = tenantUid,
                    kosName = kosName,
                    kosAddress = housing.kosAddress.ifBlank { "Jl. Anggrek No. 12, Madiun" },
                    kosImageUrl = housing.kosImageUrl
                )

                // 2. Simpan invoice ke Cloud Firestore
                try {
                    val invoicePayload = hashMapOf(
                        "id" to submittedInvoice.id,
                        "tenantName" to submittedInvoice.tenantName,
                        "roomInfo" to submittedInvoice.roomInfo,
                        "amountIdr" to submittedInvoice.amountIdr,
                        "period" to submittedInvoice.period,
                        "status" to submittedInvoice.status,
                        "dueDate" to submittedInvoice.dueDate,
                        "hasProof" to submittedInvoice.hasProof,
                        "proofImageUrl" to (submittedInvoice.proofImageUrl ?: ""),
                        "paymentMethod" to submittedInvoice.paymentMethod,
                        "bankAccountNumber" to submittedInvoice.bankAccountNumber,
                        "bankAccountTargetName" to submittedInvoice.bankAccountTargetName,
                        "paymentDate" to submittedInvoice.paymentDate,
                        "rejectionReason" to "",
                        "tenantPhone" to submittedInvoice.tenantPhone,
                        "chatId" to submittedInvoice.chatId,
                        "propertyId" to submittedInvoice.propertyId,
                        "roomId" to submittedInvoice.roomId,
                        "tenantUid" to submittedInvoice.tenantUid,
                        "kosName" to submittedInvoice.kosName,
                        "kosAddress" to submittedInvoice.kosAddress,
                        "updatedAt" to System.currentTimeMillis()
                    )
                    firestore.collection("invoices").document(invoiceId).set(invoicePayload).await()
                    Log.i(TAG, "Invoice $invoiceId berhasil disinkronkan ke Firestore!")
                } catch (e: Exception) {
                    Log.w(TAG, "Sinkronisasi invoice ke Firestore notice: ${e.message}")
                }

                // 3. Sinkronkan ke daftar invoice Pemilik & Penghuni
                val currentInvoices = _invoicesList.value.toMutableList()
                val idx = currentInvoices.indexOfFirst { it.id == invoiceId }
                if (idx != -1) {
                    currentInvoices[idx] = submittedInvoice
                } else {
                    currentInvoices.add(0, submittedInvoice)
                }
                _invoicesList.value = currentInvoices
                _overdueInvoices.value = currentInvoices.count { it.status.equals("Belum dibayar", true) }

                _tenantCurrentInvoice.value = submittedInvoice
                _tenantBillStatus.value = "Menunggu Verifikasi"

                _isPaymentSubmitting.value = false
                onSuccess()
            } catch (e: Exception) {
                _isPaymentSubmitting.value = false
                Log.e(TAG, "Error submitTenantPayment: ${e.message}")
                onError(e.message ?: "Terjadi kesalahan saat memproses pembayaran")
            }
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

    // =========================================================================
    // PENGADUAN PENGHUNI & TINDAK LANJUT PEMILIK KOS (REAL FIRESTORE SYNC)
    // =========================================================================

    private data class ResolvedPropertyMeta(
        val propertyId: String = "",
        val ownerId: String = "",
        val kosName: String = "",
        val kosAddress: String = "",
        val kosImageUrl: String = "",
        val kosType: String = "campur"
    )

    private suspend fun resolvePropertyMetadata(
        propertyId: String,
        roomCode: String,
        fallbackKosName: String
    ): ResolvedPropertyMeta {
        var resolvedPropId = propertyId
        var resolvedOwnerId = ""
        var resolvedKosName = fallbackKosName
        var resolvedAddress = ""
        var resolvedImageUrl = ""
        var resolvedType = "campur"

        val localProp = _ownerProperties.value.find {
            (resolvedPropId.isNotBlank() && it.id == resolvedPropId) ||
                (fallbackKosName.isNotBlank() && it.name.equals(fallbackKosName, ignoreCase = true))
        }
        if (localProp != null) {
            resolvedPropId = localProp.id
            resolvedKosName = localProp.name
            resolvedAddress = localProp.address
            resolvedImageUrl = localProp.imageUrl
            resolvedType = localProp.propertyType
        }

        if (resolvedPropId.isBlank() && roomCode.isNotBlank()) {
            try {
                val codeDoc = firestore.collection("room_codes").document(roomCode.trim().uppercase()).get().await()
                if (codeDoc.exists()) {
                    resolvedPropId = codeDoc.getString("propertyId") ?: resolvedPropId
                    resolvedKosName = codeDoc.getString("kosName") ?: resolvedKosName
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
            }
        }

        try {
            val propDoc = when {
                resolvedPropId.isNotBlank() -> {
                    firestore.collection("properties").document(resolvedPropId).get().await()
                }
                fallbackKosName.isNotBlank() -> {
                    firestore.collection("properties")
                        .whereEqualTo("name", fallbackKosName)
                        .limit(1)
                        .get()
                        .await()
                        .documents
                        .firstOrNull()
                }
                else -> null
            }

            if (propDoc != null && propDoc.exists()) {
                resolvedPropId = propDoc.id
                resolvedOwnerId = propDoc.getString("ownerId").orEmpty()
                resolvedKosName = propDoc.getString("name").orEmpty().ifBlank { resolvedKosName }
                resolvedAddress = propDoc.getString("address").orEmpty().ifBlank { resolvedAddress }
                resolvedImageUrl = propDoc.getString("imageUrl").orEmpty().ifBlank { resolvedImageUrl }
                resolvedType = propDoc.getString("propertyType").orEmpty().ifBlank { resolvedType }
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.w(TAG, "Gagal melengkapi metadata properti untuk pengaduan: ${e.message}")
        }

        if (resolvedOwnerId.isBlank() && resolvedPropId.isNotBlank()) {
            val isOwnedByCurrent = _ownerProperties.value.any { it.id == resolvedPropId } ||
                _featuredProperty.value.id == resolvedPropId
            if (isOwnedByCurrent) {
                resolvedOwnerId = currentProfile.value?.id
                    ?: firebaseAuth.currentUser?.uid
                    ?: ""
            }
        }

        return ResolvedPropertyMeta(
            propertyId = resolvedPropId,
            ownerId = resolvedOwnerId,
            kosName = resolvedKosName,
            kosAddress = resolvedAddress,
            kosImageUrl = resolvedImageUrl,
            kosType = resolvedType
        )
    }

    fun loadOwnerComplaints() {
        viewModelScope.launch {
            val profile = currentProfile.value ?: sessionManager.userSession.firstOrNull()
            val ownerId = profile?.id?.takeIf { it.isNotBlank() }
                ?: firebaseAuth.currentUser?.uid
                ?: return@launch

            val props = if (_ownerProperties.value.isNotEmpty()) {
                _ownerProperties.value
            } else {
                try {
                    propertyRepository.getOwnerProperties(ownerId).also { fetched ->
                        if (fetched.isNotEmpty()) {
                            _ownerProperties.value = fetched
                            _totalProperties.value = fetched.size
                        }
                    }
                } catch (_: Exception) {
                    emptyList()
                }
            }
            observeOwnerComplaints(ownerId, props.map { it.id })
        }
    }

    private fun observeOwnerComplaints(ownerId: String, propertyIds: List<String>) {
        ownerComplaintsByOwnerListener?.remove()
        ownerComplaintsByPropListener?.remove()
        ownerComplaintsByPropListener = null

        if (ownerId.isBlank()) return

        ownerComplaintsByOwnerListener = firestore.collection("complaints")
            .whereEqualTo("ownerId", ownerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Listener pengaduan owner notice: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    ownerSourceComplaints = snapshot.documents
                        .mapNotNull { it.toOwnerComplaintItem() }
                        .associateBy { it.id }
                    publishMergedOwnerComplaints()
                }
            }

        val distinctPropIds = propertyIds.filter { it.isNotBlank() }.distinct().take(10)
        if (distinctPropIds.isNotEmpty()) {
            ownerComplaintsByPropListener = firestore.collection("complaints")
                .whereIn("propertyId", distinctPropIds)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Listener pengaduan properti notice: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        propSourceComplaints = snapshot.documents
                            .mapNotNull { it.toOwnerComplaintItem() }
                            .associateBy { it.id }
                        publishMergedOwnerComplaints()
                    }
                }
        }
    }

    private fun publishMergedOwnerComplaints() {
        val merged = (propSourceComplaints + ownerSourceComplaints).values
            .sortedByDescending { it.createdAt }
        _complaintsList.value = merged
    }

    fun loadTenantComplaints() {
        viewModelScope.launch {
            val profile = currentProfile.value ?: sessionManager.userSession.firstOrNull()
            val uid = firebaseAuth.currentUser?.uid
                ?: profile?.id?.takeIf { it.isNotBlank() }
                ?: return@launch

            tenantComplaintsListener?.remove()
            tenantComplaintsListener = firestore.collection("complaints")
                .whereEqualTo("tenantUid", uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Listener pengaduan penghuni notice: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        _tenantComplaintsList.value = snapshot.documents
                            .mapNotNull { it.toOwnerComplaintItem() }
                            .sortedByDescending { it.createdAt }
                    }
                }
        }
    }

    fun submitTenantComplaint(
        title: String,
        description: String,
        photoUri: Uri? = null,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()
        if (cleanTitle.isBlank() || cleanDesc.isBlank()) {
            onError("Judul dan deskripsi pengaduan wajib diisi.")
            return
        }

        viewModelScope.launch {
            _isComplaintSubmitting.value = true
            try {
                val profile = sessionManager.userSession.firstOrNull() ?: currentProfile.value
                val housing = sessionManager.getTenantHousingContext()
                val tenantUid = firebaseAuth.currentUser?.uid
                    ?: profile?.id?.takeIf { it.isNotBlank() }
                    ?: ""
                if (tenantUid.isBlank()) {
                    onError("Silakan masuk ke akun Anda terlebih dahulu untuk mengirim pengaduan.")
                    return@launch
                }

                val meta = resolvePropertyMetadata(
                    propertyId = housing.propertyId,
                    roomCode = housing.roomCode,
                    fallbackKosName = housing.kosName.ifBlank { profile?.currentKosName.orEmpty() }
                )

                val uploadedImageUrl = if (photoUri != null) {
                    ImageUploadHelper.uploadImage(context, photoUri).takeIf { it.isNotBlank() }
                } else null

                val now = System.currentTimeMillis()
                val docRef = firestore.collection("complaints").document()
                val complaintItem = OwnerComplaintItem(
                    id = docRef.id,
                    propertyId = meta.propertyId,
                    ownerId = meta.ownerId,
                    kosName = meta.kosName.ifBlank { housing.kosName.ifBlank { profile?.currentKosName.orEmpty() } },
                    kosAddress = meta.kosAddress.ifBlank { housing.kosAddress },
                    kosImageUrl = meta.kosImageUrl.ifBlank { housing.kosImageUrl },
                    kosType = meta.kosType.ifBlank { housing.kosType.ifBlank { "campur" } },
                    roomId = housing.roomId,
                    roomName = housing.roomName.ifBlank { profile?.currentRoomName.orEmpty() },
                    tenantUid = tenantUid,
                    tenantName = profile?.fullName?.ifBlank { "Penghuni" } ?: "Penghuni",
                    tenantPhone = housing.tenantPhone.ifBlank { profile?.phone.orEmpty() },
                    title = cleanTitle,
                    description = cleanDesc,
                    imageUrl = uploadedImageUrl,
                    status = ComplaintStatus.BARU,
                    createdAt = now,
                    updatedAt = now
                )

                val payload = hashMapOf(
                    "id" to complaintItem.id,
                    "propertyId" to complaintItem.propertyId,
                    "ownerId" to complaintItem.ownerId,
                    "kosName" to complaintItem.kosName,
                    "kosAddress" to complaintItem.kosAddress,
                    "kosImageUrl" to complaintItem.kosImageUrl,
                    "kosType" to complaintItem.kosType,
                    "roomId" to complaintItem.roomId,
                    "roomName" to complaintItem.roomName,
                    "tenantUid" to complaintItem.tenantUid,
                    "tenantName" to complaintItem.tenantName,
                    "tenantPhone" to complaintItem.tenantPhone,
                    "title" to complaintItem.title,
                    "description" to complaintItem.description,
                    "imageUrl" to (complaintItem.imageUrl ?: ""),
                    "status" to complaintItem.status.label,
                    "createdAt" to complaintItem.createdAt,
                    "updatedAt" to complaintItem.updatedAt
                )

                docRef.set(payload).await()

                _tenantComplaintsList.value = (listOf(complaintItem) + _tenantComplaintsList.value)
                    .distinctBy { it.id }
                    .sortedByDescending { it.createdAt }
                if (complaintItem.ownerId.isNotBlank() && complaintItem.ownerId == (currentProfile.value?.id ?: firebaseAuth.currentUser?.uid)) {
                    ownerSourceComplaints = ownerSourceComplaints + (complaintItem.id to complaintItem)
                    publishMergedOwnerComplaints()
                }
                onSuccess()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e(TAG, "Gagal mengirim pengaduan ke Firestore: ${e.message}", e)
                onError("Gagal mengirim pengaduan: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}")
            } finally {
                _isComplaintSubmitting.value = false
            }
        }
    }

    fun getComplaintById(complaintId: String): OwnerComplaintItem? {
        return _complaintsList.value.find { it.id == complaintId }
            ?: _tenantComplaintsList.value.find { it.id == complaintId }
    }

    fun fetchComplaintById(complaintId: String) {
        if (complaintId.isBlank()) return
        viewModelScope.launch {
            try {
                val doc = firestore.collection("complaints").document(complaintId).get().await()
                val item = doc.toOwnerComplaintItem() ?: return@launch
                ownerSourceComplaints = ownerSourceComplaints + (item.id to item)
                publishMergedOwnerComplaints()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.w(TAG, "Gagal memuat detail pengaduan $complaintId: ${e.message}")
            }
        }
    }

    fun updateComplaintStatus(
        complaintId: String,
        newStatus: ComplaintStatus,
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val previousOwnerList = _complaintsList.value
            val previousTenantList = _tenantComplaintsList.value
            val updatedAt = System.currentTimeMillis()

            _complaintsList.value = previousOwnerList.map {
                if (it.id == complaintId) it.copy(status = newStatus, updatedAt = updatedAt) else it
            }
            _tenantComplaintsList.value = previousTenantList.map {
                if (it.id == complaintId) it.copy(status = newStatus, updatedAt = updatedAt) else it
            }

            try {
                firestore.collection("complaints").document(complaintId)
                    .set(
                        mapOf(
                            "status" to newStatus.label,
                            "updatedAt" to updatedAt
                        ),
                        SetOptions.merge()
                    )
                    .await()
                onSuccess()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                _complaintsList.value = previousOwnerList
                _tenantComplaintsList.value = previousTenantList
                Log.w(TAG, "Gagal memperbarui status pengaduan: ${e.message}")
                onError("Gagal memperbarui status pengaduan. Periksa koneksi Anda.")
            }
        }
    }

    private fun DocumentSnapshot.toOwnerComplaintItem(): OwnerComplaintItem? {
        if (!exists()) return null
        val title = getString("title").orEmpty()
        val description = getString("description").orEmpty()
        if (title.isBlank() && description.isBlank()) return null

        val rawImg = getString("imageUrl").orEmpty().ifBlank { null }
        return OwnerComplaintItem(
            id = getString("id").orEmpty().ifBlank { id },
            propertyId = getString("propertyId").orEmpty(),
            ownerId = getString("ownerId").orEmpty(),
            kosName = getString("kosName").orEmpty(),
            kosAddress = getString("kosAddress").orEmpty(),
            kosImageUrl = getString("kosImageUrl").orEmpty(),
            kosType = getString("kosType").orEmpty().ifBlank { "campur" },
            roomId = getString("roomId").orEmpty(),
            roomName = getString("roomName").orEmpty(),
            tenantUid = getString("tenantUid").orEmpty(),
            tenantName = getString("tenantName").orEmpty().ifBlank { "Penghuni" },
            tenantPhone = getString("tenantPhone").orEmpty(),
            title = title,
            description = description,
            imageUrl = rawImg,
            status = ComplaintStatus.fromRaw(getString("status")),
            createdAt = getLong("createdAt") ?: System.currentTimeMillis(),
            updatedAt = getLong("updatedAt") ?: System.currentTimeMillis()
        )
    }

    override fun onCleared() {
        ownerComplaintsByOwnerListener?.remove()
        ownerComplaintsByPropListener?.remove()
        tenantComplaintsListener?.remove()
        super.onCleared()
    }
}
