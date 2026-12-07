package com.kosin.app.presentation.owner

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import com.kosin.app.core.util.AppLogger as Log
import androidx.lifecycle.viewModelScope
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.core.util.ImageUploadHelper
import com.kosin.app.core.util.PaymentMethodUtils
import com.kosin.app.core.util.ResolvedOwnerPaymentInfo
import com.kosin.app.core.util.RoomStatusUtils
import com.kosin.app.core.util.TenantAvatarUtils
import com.kosin.app.core.util.TenantPaymentOption
import com.kosin.app.data.local.AppMode
import com.kosin.app.data.local.NotificationPrivacySettings
import com.kosin.app.data.local.SessionManager
import com.kosin.app.data.local.TenantHousingContext
import com.kosin.app.data.model.UserProfile
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.remote.dto.RoomUiModel
import com.kosin.app.data.repository.AuthRepository
import com.kosin.app.data.repository.PropertyRepository
import com.kosin.app.presentation.owner.model.OwnerRegistrationData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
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
    val priceMonthlyIdr: Int = 0,
    val status: String = "Tersedia", // "Tersedia", "Terisi", "Perbaikan"
    val imageUrl: String = "https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=600&auto=format&fit=crop&q=80",
    val facilities: List<String> = listOf("Wi-Fi", "Lemari", "AC", "Kamar mandi dalam", "Kasur"),
    val propertyId: String = "",
    val roomCode: String = "",
    val tenantName: String? = null,
    val tenantPhone: String? = null,
    val tenantUid: String = "",
    val tenantAvatarUrl: String? = null,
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
    val kosImageUrl: String = "",
    val tenantAvatarUrl: String? = null,
    val updatedAt: Long = 0L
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
    val isOfficial: Boolean = false,
    val avatarUrl: String? = null,
    val tenantUid: String = "",
    val kosName: String = ""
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

data class TenantHousingDetails(
    val kosName: String = "",
    val roomName: String = "",
    val kosAddress: String = "",
    val kosImageUrl: String = "",
    val rentPriceIdr: Int = 0,
    val ownerName: String = "",
    val ownerPhone: String = "",
    val facilities: List<String> = emptyList(),
    val paymentBankName: String = "",
    val paymentAccountNumber: String = "",
    val paymentAccountName: String = "",
    val paymentQrisName: String = "",
    val paymentQrisUrl: String = ""
) {
    fun resolvePaymentInfo(): ResolvedOwnerPaymentInfo = PaymentMethodUtils.resolvePaymentInfo(
        propBankName = paymentBankName,
        propAccountNumber = paymentAccountNumber,
        propAccountHolder = paymentAccountName,
        propQrisName = paymentQrisName,
        propQrisUrl = paymentQrisUrl,
        fallbackOwnerName = ownerName
    )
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
    val tenantAvatarUrl: String? = null,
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
    private val authRepository: AuthRepository,
    private val propertyRepository: PropertyRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    companion object {
        private const val TAG = "OwnerViewModel"
        private const val ACTION_ROOM_CODE = "room_code"
    }

    fun isCurrentUserEmailVerified(): Boolean = firebaseAuth.currentUser?.isEmailVerified == true

    fun changePassword(
        oldPassword: String,
        newPassword: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            authRepository.changePassword(oldPassword, newPassword).fold(
                onSuccess = { onSuccess() },
                onFailure = { err -> onError(err.message ?: "Gagal memperbarui kata sandi.") }
            )
        }
    }

    private fun emptyFeaturedProperty() = KosUiModel(
        id = "",
        name = "",
        propertyType = "campur",
        district = "",
        address = "",
        latitude = -7.6298,
        longitude = 111.5239,
        priceIdr = 0,
        imageUrl = "",
        rating = 5.0f,
        reviewCount = 0,
        availableRooms = 0,
        totalRooms = 0,
        facilities = emptyList()
    )

    // Shared Form Data untuk alur 3 Step Registrasi Pemilik Kos
    private val _registrationData = MutableStateFlow(OwnerRegistrationData())
    val registrationData: StateFlow<OwnerRegistrationData> = _registrationData.asStateFlow()

    // Sesi Pengguna Aktif
    val currentProfile: StateFlow<UserProfile?> = sessionManager.userSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Status Pengiriman Formulir
    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    // Dashboard State
    private val _totalProperties = MutableStateFlow(0)
    val totalProperties: StateFlow<Int> = _totalProperties.asStateFlow()

    private val _availableRooms = MutableStateFlow(0)
    val availableRooms: StateFlow<Int> = _availableRooms.asStateFlow()

    private val _occupiedRooms = MutableStateFlow(0)
    val occupiedRooms: StateFlow<Int> = _occupiedRooms.asStateFlow()

    private val _overdueInvoices = MutableStateFlow(0)
    val overdueInvoices: StateFlow<Int> = _overdueInvoices.asStateFlow()

    private val _featuredProperty = MutableStateFlow(emptyFeaturedProperty())
    val featuredProperty: StateFlow<KosUiModel> = _featuredProperty.asStateFlow()

    // Daftar Properti Kos Pemilik
    private val _ownerProperties = MutableStateFlow<List<KosUiModel>>(emptyList())
    val ownerProperties: StateFlow<List<KosUiModel>> = _ownerProperties.asStateFlow()

    // Daftar Kamar Kos nyata dari Firestore
    private val _roomsList = MutableStateFlow<List<OwnerRoomItem>>(emptyList())
    val roomsList: StateFlow<List<OwnerRoomItem>> = _roomsList.asStateFlow()

    // Daftar Tagihan Sewa nyata
    private val _invoicesList = MutableStateFlow<List<OwnerInvoiceItem>>(emptyList())
    val invoicesList: StateFlow<List<OwnerInvoiceItem>> = _invoicesList.asStateFlow()

    // Status Pembayaran & Tagihan Penghuni Kos
    private val _tenantInvoicesList = MutableStateFlow<List<OwnerInvoiceItem>>(emptyList())
    val tenantInvoicesList: StateFlow<List<OwnerInvoiceItem>> = _tenantInvoicesList.asStateFlow()

    private val _tenantHousingDetails = MutableStateFlow(TenantHousingDetails())
    val tenantHousingDetails: StateFlow<TenantHousingDetails> = _tenantHousingDetails.asStateFlow()

    private val _tenantBillStatus = MutableStateFlow("Belum Dibayar")
    val tenantBillStatus: StateFlow<String> = _tenantBillStatus.asStateFlow()

    private val _tenantCurrentInvoice = MutableStateFlow<OwnerInvoiceItem?>(null)
    val tenantCurrentInvoice: StateFlow<OwnerInvoiceItem?> = _tenantCurrentInvoice.asStateFlow()

    private val _isPaymentSubmitting = MutableStateFlow(false)
    val isPaymentSubmitting: StateFlow<Boolean> = _isPaymentSubmitting.asStateFlow()

    // Percakapan Chat Pemilik Kos (Image #11)
    private val _chatConversations = MutableStateFlow<List<ChatConversationItem>>(emptyList())
    val chatConversations: StateFlow<List<ChatConversationItem>> = _chatConversations.asStateFlow()

    // Daftar Lengkap Kontak Penghuni Kos untuk menu Hubungi Penghuni (reaktif terhadap perubahan foto/status kamar)
    val tenantContacts: StateFlow<List<OwnerTenantContactItem>> = _roomsList
        .map { rooms ->
            rooms.filter { it.status.equals("Terisi", true) && !it.tenantName.isNullOrBlank() }
                .map { room ->
                    OwnerTenantContactItem(
                        id = "tenant-${room.id}",
                        name = room.tenantName ?: "Penghuni",
                        roomTag = room.name,
                        phoneNumber = room.tenantPhone.orEmpty(),
                        avatarUrl = room.tenantAvatarUrl?.takeIf { it.isNotBlank() },
                        tenantUid = room.tenantUid,
                        kosName = room.kosName
                    )
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTenantContacts: List<OwnerTenantContactItem>
        get() = tenantContacts.value

    // Map riwayat pesan percakapan untuk tiap kamar (Image #12)
    private val _chatMessagesMap = MutableStateFlow<Map<String, List<MessageBubbleItem>>>(emptyMap())
    val chatMessagesMap: StateFlow<Map<String, List<MessageBubbleItem>>> = _chatMessagesMap.asStateFlow()

    private val _activities = MutableStateFlow<List<OwnerActivityItem>>(emptyList())
    val activities: StateFlow<List<OwnerActivityItem>> = _activities.asStateFlow()

    private val _complaintsList = MutableStateFlow<List<OwnerComplaintItem>>(emptyList())
    val complaintsList: StateFlow<List<OwnerComplaintItem>> = _complaintsList.asStateFlow()

    private val _tenantComplaintsList = MutableStateFlow<List<OwnerComplaintItem>>(emptyList())
    val tenantComplaintsList: StateFlow<List<OwnerComplaintItem>> = _tenantComplaintsList.asStateFlow()

    private val _isComplaintSubmitting = MutableStateFlow(false)
    val isComplaintSubmitting: StateFlow<Boolean> = _isComplaintSubmitting.asStateFlow()

    private val _tenantKickedNotice = MutableStateFlow<String?>(null)
    val tenantKickedNotice: StateFlow<String?> = _tenantKickedNotice.asStateFlow()

    fun clearTenantKickedNotice() {
        _tenantKickedNotice.value = null
    }

    val tenantHousingContext: StateFlow<TenantHousingContext> = sessionManager.tenantHousingContext
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TenantHousingContext())

    private var ownerComplaintsByOwnerListener: ListenerRegistration? = null
    private var ownerComplaintsByPropListener: ListenerRegistration? = null
    private var tenantComplaintsListener: ListenerRegistration? = null
    private var tenantRoomListener: ListenerRegistration? = null
    private var ownerInvoicesByOwnerListener: ListenerRegistration? = null
    private var tenantInvoicesListener: ListenerRegistration? = null
    private val ownerRoomsListeners = mutableListOf<ListenerRegistration>()
    private var ownerSourceComplaints: Map<String, OwnerComplaintItem> = emptyMap()
    private var propSourceComplaints: Map<String, OwnerComplaintItem> = emptyMap()
    private var ownerSourceInvoices: Map<String, OwnerInvoiceItem> = emptyMap()
    private var propSourceInvoices: Map<String, OwnerInvoiceItem> = emptyMap()
    private var ownerRoomsByProperty: MutableMap<String, List<OwnerRoomItem>> = linkedMapOf()

    val lastAppMode = sessionManager.lastAppMode

    val notificationPrivacySettings: StateFlow<NotificationPrivacySettings> =
        sessionManager.notificationPrivacySettings
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationPrivacySettings())

    fun saveTenantNotificationSettings(
        billNotifEnabled: Boolean,
        ownerNotifEnabled: Boolean,
        chatNotifEnabled: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            sessionManager.saveTenantNotificationSettings(
                billNotifEnabled = billNotifEnabled,
                ownerNotifEnabled = ownerNotifEnabled,
                chatNotifEnabled = chatNotifEnabled
            )
            onComplete()
        }
    }

    private var activeObservedUid: String? = null

    init {
        viewModelScope.launch {
            // Jika pengguna menutup aplikasi sebelum verifikasi email selesai, bersihkan sesi Auth yang belum teraktivasi.
            val storedSession = sessionManager.userSession.firstOrNull()
            if (storedSession == null && firebaseAuth.currentUser != null && !authRepository.isPendingEmailVerification()) {
                firebaseAuth.signOut()
            }

            sessionManager.userSession.collect { profile ->
                val resolvedUid = profile?.id?.takeIf { it.isNotBlank() } ?: firebaseAuth.currentUser?.uid
                if (profile == null || resolvedUid.isNullOrBlank()) {
                    if (activeObservedUid != null) {
                        resetAllOwnerAndTenantInMemoryState()
                        activeObservedUid = null
                    }
                    return@collect
                }

                val isAccountSwitch = activeObservedUid != resolvedUid
                if (isAccountSwitch) {
                    resetAllOwnerAndTenantInMemoryState()
                    activeObservedUid = resolvedUid
                }

                val savedReg = if (profile.isOwner) sessionManager.getOwnerRegistration() else null
                _registrationData.value = (savedReg ?: _registrationData.value).let { base ->
                    base.copy(
                        fullName = profile.fullName.ifBlank { base.fullName },
                        email = profile.email.ifBlank { base.email },
                        bankAccountName = base.bankAccountName.ifBlank { profile.fullName },
                        whatsapp = base.whatsapp.ifBlank { profile.phone }
                    )
                }

                if (profile.isOwner && hasAuthenticatedUser() && isAccountSwitch) {
                    loadOwnerData(resolvedUid)
                }
                if (hasAuthenticatedUser() && isAccountSwitch && sessionManager.getIsTenantConnected()) {
                    loadTenantData(resolvedUid)
                }
            }
        }
    }

    private fun resetAllOwnerAndTenantInMemoryState() {
        ownerComplaintsByOwnerListener?.remove()
        ownerComplaintsByOwnerListener = null
        ownerComplaintsByPropListener?.remove()
        ownerComplaintsByPropListener = null
        tenantComplaintsListener?.remove()
        tenantComplaintsListener = null
        tenantRoomListener?.remove()
        tenantRoomListener = null
        ownerInvoicesByOwnerListener?.remove()
        ownerInvoicesByOwnerListener = null
        tenantInvoicesListener?.remove()
        tenantInvoicesListener = null
        clearOwnerRoomListeners()
        ownerSourceComplaints = emptyMap()
        propSourceComplaints = emptyMap()
        ownerSourceInvoices = emptyMap()
        propSourceInvoices = emptyMap()
        ownerRoomsByProperty.clear()

        _registrationData.value = OwnerRegistrationData()
        _ownerProperties.value = emptyList()
        _featuredProperty.value = emptyFeaturedProperty()
        _totalProperties.value = 0
        _availableRooms.value = 0
        _occupiedRooms.value = 0
        _roomsList.value = emptyList()
        _invoicesList.value = emptyList()
        _tenantInvoicesList.value = emptyList()
        _tenantHousingDetails.value = TenantHousingDetails()
        _overdueInvoices.value = 0
        _tenantCurrentInvoice.value = null
        _tenantBillStatus.value = "Belum Dibayar"
        _chatConversations.value = emptyList()
        _chatMessagesMap.value = emptyMap()
        _activities.value = emptyList()
        _complaintsList.value = emptyList()
        _tenantComplaintsList.value = emptyList()
        _tenantKickedNotice.value = null
        propertyRepository.clearSessionCaches()
    }

    private fun mapFirestoreRoomStatus(rawStatus: String?): String = RoomStatusUtils.toUiStatus(rawStatus)

    private fun toFirestoreRoomStatus(uiStatus: String): String = RoomStatusUtils.toRemoteStatus(uiStatus)

    fun loadOwnerData(ownerId: String) {
        viewModelScope.launch {
            try {
                // Muat profil owner (NIK & domisili) dari Firestore agar tetap konsisten lintas perangkat/hapus properti
                try {
                    val userDoc = firestore.collection("users").document(ownerId).get().await()
                    val ownerMap = userDoc.get("ownerData") as? Map<*, *>
                    if (ownerMap != null) {
                        val currentReg = _registrationData.value
                        val restoredNik = (ownerMap["nik"] as? String).orEmpty()
                        val restoredDomicile = (ownerMap["domicileAddress"] as? String).orEmpty()
                        val restoredWa = (ownerMap["whatsapp"] as? String).orEmpty()
                        val restoredBankName = (ownerMap["bankName"] as? String).orEmpty()
                        val restoredBankNo = (ownerMap["bankAccountNumber"] as? String).orEmpty()
                        val restoredBankAccName = (ownerMap["bankAccountName"] as? String).orEmpty()
                        val restoredQrisName = (ownerMap["qrisName"] as? String).orEmpty()
                        val restoredQrisUrl = (ownerMap["qrisImageUrl"] as? String).orEmpty()
                        _registrationData.value = currentReg.copy(
                            nik = restoredNik.ifBlank { currentReg.nik },
                            domicileAddress = restoredDomicile.ifBlank { currentReg.domicileAddress },
                            whatsapp = restoredWa.ifBlank { currentReg.whatsapp },
                            bankName = restoredBankName.ifBlank { currentReg.bankName },
                            bankAccountNumber = restoredBankNo.ifBlank { currentReg.bankAccountNumber },
                            bankAccountName = restoredBankAccName.ifBlank { currentReg.bankAccountName },
                            qrisName = restoredQrisName.ifBlank { currentReg.qrisName },
                            qrisImageUrl = restoredQrisUrl.ifBlank { currentReg.qrisImageUrl }
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Gagal memuat ownerData dari Firestore: ${e.message}")
                }

                val remoteProps = propertyRepository.getOwnerProperties(ownerId)
                if (remoteProps.isNotEmpty()) {
                    val syncedProps = backfillPropertyPaymentFields(remoteProps, _registrationData.value)
                    _ownerProperties.value = syncedProps
                    _totalProperties.value = syncedProps.size
                    val featured = syncedProps.first()
                    _featuredProperty.value = featured

                    // Muat subkoleksi rooms nyata dari SELURUH properti pemilik (SYNC-04 & SYNC-05)
                    val loadedRooms = mutableListOf<OwnerRoomItem>()
                    ownerRoomsByProperty.clear()
                    for (prop in syncedProps) {
                        try {
                            val roomsSnap = firestore.collection("properties").document(prop.id)
                                .collection("rooms").get().await()
                            val propRooms = roomsSnap.documents.mapNotNull { it.toOwnerRoomItem(prop) }
                            ownerRoomsByProperty[prop.id] = propRooms
                            loadedRooms.addAll(propRooms)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "Load rooms properti ${prop.id} notice: ${e.message}")
                        }
                    }

                    _roomsList.value = loadedRooms.distinctBy { it.id }
                    if (loadedRooms.isNotEmpty()) {
                        updateRoomStats()
                    } else {
                        _availableRooms.value = syncedProps.sumOf { it.availableRooms }
                        _occupiedRooms.value = 0
                    }

                    // Pantau kamar secara real-time agar penghuni baru & foto profil penghuni sinkron otomatis
                    observeOwnerRooms(syncedProps)

                    // Muat & pantau tagihan nyata milik owner/properti ini secara real-time dari Firestore
                    loadOwnerInvoices(ownerId, syncedProps.map { it.id })
                } else {
                    clearOwnerRoomListeners()
                    ownerRoomsByProperty.clear()
                    _ownerProperties.value = emptyList()
                    _featuredProperty.value = emptyFeaturedProperty()
                    _totalProperties.value = 0
                    _availableRooms.value = 0
                    _occupiedRooms.value = 0
                    _roomsList.value = emptyList()
                    ownerSourceInvoices = emptyMap()
                    propSourceInvoices = emptyMap()
                    _invoicesList.value = emptyList()
                    _overdueInvoices.value = 0
                }
                observeOwnerInvoices(ownerId)
                observeOwnerComplaints(ownerId, remoteProps.map { it.id })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Load owner data notice: ${e.message}")
                observeOwnerInvoices(ownerId)
                observeOwnerComplaints(ownerId, _ownerProperties.value.map { it.id })
            }
        }
    }

    private fun clearOwnerRoomListeners() {
        ownerRoomsListeners.forEach { it.remove() }
        ownerRoomsListeners.clear()
    }

    private fun DocumentSnapshot.toOwnerRoomItem(prop: KosUiModel): OwnerRoomItem? {
        val name = getString("name") ?: return null
        val price = RoomStatusUtils.resolveEffectiveRoomPrice(
            (getLong("priceMonthlyIdr") ?: getLong("priceIdr") ?: 0L).toInt(),
            prop.priceIdr
        )
        val status = mapFirestoreRoomStatus(getString("status"))
        val facilities = (get("facilities") as? List<*>)
            ?.mapNotNull { it?.toString() } ?: emptyList()
        return OwnerRoomItem(
            id = id,
            name = name,
            propertyId = prop.id,
            roomCode = getString("roomCode") ?: "",
            priceMonthlyIdr = price,
            status = status,
            tenantName = getString("tenantName")?.ifBlank { null },
            tenantPhone = getString("tenantPhone")?.ifBlank { null },
            tenantUid = getString("tenantUid").orEmpty(),
            tenantAvatarUrl = getString("tenantAvatarUrl")?.ifBlank { null },
            imageUrl = getString("imageUrl")
                ?: "https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=600&auto=format&fit=crop&q=80",
            facilities = facilities,
            kosName = prop.name
        )
    }

    private fun observeOwnerRooms(properties: List<KosUiModel>) {
        clearOwnerRoomListeners()
        if (properties.isEmpty()) return

        properties.forEach { prop ->
            val reg = firestore.collection("properties").document(prop.id)
                .collection("rooms")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(TAG, "Listener kamar ${prop.id} notice: ${error.message}")
                        return@addSnapshotListener
                    }
                    if (snapshot != null) {
                        val updatedPropRooms = snapshot.documents.mapNotNull { it.toOwnerRoomItem(prop) }
                        ownerRoomsByProperty[prop.id] = updatedPropRooms
                        val merged = ownerRoomsByProperty.values.flatten().distinctBy { it.id }
                        _roomsList.value = merged
                        if (merged.isNotEmpty()) {
                            updateRoomStats()
                        }
                    }
                }
            ownerRoomsListeners.add(reg)
        }
    }

    fun refreshOwnerContacts() {
        val ownerId = firebaseAuth.currentUser?.uid ?: activeObservedUid ?: return
        if (ownerId.isBlank()) return
        viewModelScope.launch {
            val props = _ownerProperties.value
            if (props.isEmpty()) {
                loadOwnerData(ownerId)
                return@launch
            }
            if (ownerRoomsListeners.isEmpty()) {
                observeOwnerRooms(props)
            }
            val loaded = mutableListOf<OwnerRoomItem>()
            for (prop in props) {
                try {
                    val snap = firestore.collection("properties").document(prop.id)
                        .collection("rooms").get().await()
                    val propRooms = snap.documents.mapNotNull { it.toOwnerRoomItem(prop) }
                    ownerRoomsByProperty[prop.id] = propRooms
                    loaded.addAll(propRooms)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {}
            }
            if (loaded.isNotEmpty()) {
                _roomsList.value = loaded.distinctBy { it.id }
                updateRoomStats()
            }
        }
    }

    fun resolveTenantAvatar(
        directAvatarUrl: String?,
        tenantUid: String = "",
        roomId: String = "",
        tenantName: String = "",
        rooms: List<OwnerRoomItem> = _roomsList.value
    ): String? {
        val occupiedWithAvatar = rooms.filter { room ->
            com.kosin.app.core.util.RoomStatusUtils.isOccupied(room.status) &&
                com.kosin.app.core.util.TenantAvatarUtils.normalizeRemoteAvatarUrl(room.tenantAvatarUrl) != null
        }
        val avatarByUid = occupiedWithAvatar
            .mapNotNull { room ->
                room.tenantUid.trim().takeIf { it.isNotBlank() }?.let { it to room.tenantAvatarUrl }
            }
            .toMap()
        val avatarByRoomId = occupiedWithAvatar.associate { it.id to it.tenantAvatarUrl }
        val avatarByNameLower = occupiedWithAvatar
            .mapNotNull { room ->
                room.tenantName?.trim()?.lowercase(java.util.Locale.ROOT)
                    ?.takeIf { it.isNotBlank() }
                    ?.let { it to room.tenantAvatarUrl }
            }
            .toMap()

        return com.kosin.app.core.util.TenantAvatarUtils.resolveTenantAvatarUrl(
            directAvatarUrl = directAvatarUrl,
            tenantUid = tenantUid,
            roomId = roomId,
            tenantName = tenantName,
            avatarByUid = avatarByUid,
            avatarByRoomId = avatarByRoomId,
            avatarByNameLower = avatarByNameLower
        )
    }

    fun refreshOwnerInvoices() {
        val ownerId = firebaseAuth.currentUser?.uid ?: activeObservedUid ?: return
        if (ownerId.isBlank()) return
        viewModelScope.launch {
            if (_ownerProperties.value.isEmpty()) {
                loadOwnerData(ownerId)
                return@launch
            }
            if (ownerInvoicesByOwnerListener == null) {
                observeOwnerInvoices(ownerId)
            }
            loadOwnerInvoices(ownerId, _ownerProperties.value.map { it.id })
        }
    }

    private fun observeOwnerInvoices(ownerId: String) {
        ownerInvoicesByOwnerListener?.remove()
        ownerInvoicesByOwnerListener = null
        if (ownerId.isBlank()) return

        ownerInvoicesByOwnerListener = firestore.collection("invoices")
            .whereEqualTo("ownerId", ownerId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Listener tagihan owner notice: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    ownerSourceInvoices = snapshot.documents
                        .mapNotNull { it.toOwnerInvoiceItem() }
                        .associateBy { it.id }
                    publishMergedOwnerInvoices()
                }
            }
    }

    private fun publishMergedOwnerInvoices() {
        val merged = (propSourceInvoices + ownerSourceInvoices).values
            .sortedWith(
                compareByDescending<OwnerInvoiceItem> { it.updatedAt }
                    .thenByDescending { docIdOrderKey(it.id, it.period) }
            )
        _invoicesList.value = merged
        _overdueInvoices.value = RoomStatusUtils.countPendingInvoices(merged.map { it.status })
    }

    private suspend fun loadOwnerInvoices(ownerId: String, propertyIds: List<String>) {
        try {
            val ownerMap = linkedMapOf<String, OwnerInvoiceItem>()
            val propMap = linkedMapOf<String, OwnerInvoiceItem>()
            val byOwner = firestore.collection("invoices")
                .whereEqualTo("ownerId", ownerId)
                .get()
                .await()
            byOwner.documents.mapNotNull { it.toOwnerInvoiceItem() }.forEach { ownerMap[it.id] = it }

            for (chunk in propertyIds.filter { it.isNotBlank() }.distinct().chunked(10)) {
                if (chunk.isEmpty()) continue
                try {
                    val byProp = firestore.collection("invoices")
                        .whereIn("propertyId", chunk)
                        .get()
                        .await()
                    byProp.documents.mapNotNull { it.toOwnerInvoiceItem() }.forEach { propMap[it.id] = it }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // Abaikan kegagalan fallback legacy whereIn agar hasil byOwner tetap tampil
                }
            }

            ownerSourceInvoices = ownerMap
            propSourceInvoices = propMap
            publishMergedOwnerInvoices()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Load owner invoices notice: ${e.message}")
        }
    }

    fun refreshTenantData() {
        val uid = firebaseAuth.currentUser?.uid ?: return
        viewModelScope.launch {
            loadTenantData(uid)
        }
    }

    /**
     * Memverifikasi langsung ke Firestore apakah kamar & properti penghuni masih ada dan masih terikat ke akun ini.
     * Bila kamar/properti sudah dihapus pengelola, sesi penghuni lokal dibersihkan otomatis.
     */
    suspend fun verifyActiveTenantConnection(): Boolean {
        val uid = firebaseAuth.currentUser?.uid
        if (uid.isNullOrBlank()) return false

        var housing = sessionManager.getTenantHousingContext()
        if (!sessionManager.getIsTenantConnected() || housing.propertyId.isBlank() || housing.roomId.isBlank()) {
            val restored = authRepository.restoreActiveTenantSessionFromServer(uid)
            if (restored != null) {
                loadTenantData(uid)
                return true
            }
            if (!sessionManager.getIsTenantConnected()) return false
            housing = sessionManager.getTenantHousingContext()
        }

        if (housing.propertyId.isBlank() || housing.roomId.isBlank()) {
            clearLocalTenantSessionState(uid)
            return false
        }

        return try {
            val roomSnap = firestore.collection("properties").document(housing.propertyId)
                .collection("rooms").document(housing.roomId)
                .get(Source.SERVER)
                .await()

            val assigned = RoomStatusUtils.isRoomStillAssignedToTenant(
                exists = roomSnap.exists(),
                rawStatus = roomSnap.getString("status"),
                roomTenantUid = roomSnap.getString("tenantUid"),
                currentUid = uid
            )
            if (!assigned) {
                clearLocalTenantSessionState(uid)
                return false
            }

            val propSnap = firestore.collection("properties").document(housing.propertyId)
                .get(Source.SERVER)
                .await()
            if (!propSnap.exists()) {
                clearLocalTenantSessionState(uid)
                return false
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                val deletedConfirmed = isRoomCodeMissingOnServer(housing.roomCode)
                if (deletedConfirmed) {
                    clearLocalTenantSessionState(uid)
                    return false
                }
            }
            // Bila offline / jaringan sementara tidak tersedia, pertahankan sesi lokal
            true
        } catch (_: Exception) {
            true
        }
    }

    private suspend fun isRoomCodeMissingOnServer(roomCode: String): Boolean {
        val clean = roomCode.trim().uppercase()
        if (clean.isBlank()) return false
        return try {
            val codeSnap = firestore.collection("room_codes").document(clean).get(Source.SERVER).await()
            !codeSnap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private fun observeTenantRoomMembership(
        propId: String,
        roomId: String,
        roomCode: String,
        tenantUid: String
    ) {
        tenantRoomListener?.remove()
        tenantRoomListener = null
        if (propId.isBlank() || roomId.isBlank() || tenantUid.isBlank()) return

        tenantRoomListener = firestore.collection("properties").document(propId)
            .collection("rooms").document(roomId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && roomCode.isNotBlank()) {
                        viewModelScope.launch {
                            if (isRoomCodeMissingOnServer(roomCode)) {
                                revokeDeletedTenantSession(
                                    tenantUid,
                                    "Kamar atau properti Anda telah dihapus oleh pengelola kos."
                                )
                            }
                        }
                    }
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener

                val stillAssigned = RoomStatusUtils.isRoomStillAssignedToTenant(
                    exists = snapshot.exists(),
                    rawStatus = snapshot.getString("status"),
                    roomTenantUid = snapshot.getString("tenantUid"),
                    currentUid = tenantUid
                )
                if (!stillAssigned) {
                    if (snapshot.metadata.isFromCache && !snapshot.exists()) {
                        viewModelScope.launch {
                            val confirmedMissing = try {
                                val srv = firestore.collection("properties").document(propId)
                                    .collection("rooms").document(roomId)
                                    .get(Source.SERVER)
                                    .await()
                                !RoomStatusUtils.isRoomStillAssignedToTenant(
                                    exists = srv.exists(),
                                    rawStatus = srv.getString("status"),
                                    roomTenantUid = srv.getString("tenantUid"),
                                    currentUid = tenantUid
                                )
                            } catch (e: CancellationException) {
                                throw e
                            } catch (fe: FirebaseFirestoreException) {
                                fe.code == FirebaseFirestoreException.Code.PERMISSION_DENIED &&
                                    isRoomCodeMissingOnServer(roomCode)
                            } catch (_: Exception) {
                                false
                            }
                            if (confirmedMissing) {
                                revokeDeletedTenantSession(
                                    tenantUid,
                                    "Kamar Anda telah dihapus atau dilepas oleh pengelola kos."
                                )
                            }
                        }
                    } else {
                        viewModelScope.launch {
                            revokeDeletedTenantSession(
                                tenantUid,
                                "Kamar Anda telah dihapus atau dilepas oleh pengelola kos."
                            )
                        }
                    }
                }
            }
    }

    private suspend fun revokeDeletedTenantSession(uid: String, reason: String) {
        if (!sessionManager.getIsTenantConnected()) return
        clearLocalTenantSessionState(uid)
        _tenantKickedNotice.value = reason
    }

    private suspend fun clearLocalTenantSessionState(
        uid: String? = null,
        markDetached: Boolean = false
    ) {
        tenantComplaintsListener?.remove()
        tenantComplaintsListener = null
        tenantRoomListener?.remove()
        tenantRoomListener = null
        tenantInvoicesListener?.remove()
        tenantInvoicesListener = null
        _tenantComplaintsList.value = emptyList()
        _tenantInvoicesList.value = emptyList()
        _tenantHousingDetails.value = TenantHousingDetails()
        _tenantCurrentInvoice.value = null
        _tenantBillStatus.value = "Belum Dibayar"

        sessionManager.setTenantConnected(false)
        sessionManager.setLastAppMode(AppMode.SEEKER)
        val current = sessionManager.userSession.firstOrNull()
        if (current != null) {
            sessionManager.saveSession(
                current.copy(
                    currentKosName = "",
                    currentRoomName = ""
                )
            )
        }
        val resolvedUid = uid ?: firebaseAuth.currentUser?.uid
        if (!resolvedUid.isNullOrBlank()) {
            try {
                val updatePayload = mutableMapOf<String, Any>(
                    "currentKosName" to "",
                    "currentRoomName" to "",
                    "tenantPropertyId" to "",
                    "tenantRoomId" to "",
                    "tenantRoomCode" to ""
                )
                if (markDetached) {
                    updatePayload["tenantSessionDetached"] = true
                }
                firestore.collection("users").document(resolvedUid).update(updatePayload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {}
        }
    }

    private suspend fun loadTenantData(tenantUid: String) {
        try {
            val housing = sessionManager.getTenantHousingContext()
            val profile = sessionManager.userSession.firstOrNull()

            var propId = housing.propertyId
            var roomId = housing.roomId
            var kosName = housing.kosName.ifBlank { profile?.currentKosName.orEmpty() }
            var roomName = housing.roomName.ifBlank { profile?.currentRoomName.orEmpty() }
            var kosAddress = housing.kosAddress
            var kosImageUrl = housing.kosImageUrl
            var rentPriceIdr = housing.rentPriceIdr
            var ownerId = housing.ownerId
            var ownerName = ""
            var ownerPhone = ""
            var facilities = emptyList<String>()
            var paymentBankName = ""
            var paymentAccountNumber = ""
            var paymentAccountName = ""
            var paymentQrisName = ""
            var paymentQrisUrl = ""

            if (propId.isNotBlank()) {
                var propPrice = 0
                var propExistsOnServer = true
                try {
                    val propSnap = firestore.collection("properties").document(propId)
                        .get(Source.SERVER)
                        .await()
                    if (!propSnap.exists()) {
                        propExistsOnServer = false
                    } else {
                        kosName = propSnap.getString("name").orEmpty().ifBlank { kosName }
                        kosAddress = propSnap.getString("address").orEmpty().ifBlank { kosAddress }
                        kosImageUrl = propSnap.getString("imageUrl").orEmpty().ifBlank { kosImageUrl }
                        ownerId = propSnap.getString("ownerId").orEmpty().ifBlank { ownerId }
                        ownerName = propSnap.getString("ownerName").orEmpty()
                        ownerPhone = propSnap.getString("contactWhatsapp").orEmpty()
                            .ifBlank { propSnap.getString("ownerPhone").orEmpty() }
                        paymentBankName = propSnap.getString("paymentBankName").orEmpty()
                        paymentAccountNumber = propSnap.getString("paymentAccountNumber").orEmpty()
                        paymentAccountName = propSnap.getString("paymentAccountName").orEmpty()
                        paymentQrisName = propSnap.getString("paymentQrisName").orEmpty()
                        paymentQrisUrl = propSnap.getString("paymentQrisUrl").orEmpty()
                        propPrice = (propSnap.getLong("priceMonthlyIdr")
                            ?: propSnap.getLong("priceIdr")
                            ?: 0L).toInt()
                        facilities = (propSnap.get("facilities") as? List<*>)
                            ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotBlank() } }
                            ?.distinct()
                            ?: emptyList()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (fe: FirebaseFirestoreException) {
                    if (fe.code == FirebaseFirestoreException.Code.PERMISSION_DENIED &&
                        isRoomCodeMissingOnServer(housing.roomCode)
                    ) {
                        propExistsOnServer = false
                    } else {
                        val fallbackProp = runCatching {
                            firestore.collection("properties").document(propId).get().await()
                        }.getOrNull()
                        if (fallbackProp != null && fallbackProp.exists()) {
                            kosName = fallbackProp.getString("name").orEmpty().ifBlank { kosName }
                            kosAddress = fallbackProp.getString("address").orEmpty().ifBlank { kosAddress }
                            kosImageUrl = fallbackProp.getString("imageUrl").orEmpty().ifBlank { kosImageUrl }
                            ownerId = fallbackProp.getString("ownerId").orEmpty().ifBlank { ownerId }
                            ownerName = fallbackProp.getString("ownerName").orEmpty()
                            ownerPhone = fallbackProp.getString("contactWhatsapp").orEmpty()
                                .ifBlank { fallbackProp.getString("ownerPhone").orEmpty() }
                            paymentBankName = fallbackProp.getString("paymentBankName").orEmpty()
                            paymentAccountNumber = fallbackProp.getString("paymentAccountNumber").orEmpty()
                            paymentAccountName = fallbackProp.getString("paymentAccountName").orEmpty()
                            paymentQrisName = fallbackProp.getString("paymentQrisName").orEmpty()
                            paymentQrisUrl = fallbackProp.getString("paymentQrisUrl").orEmpty()
                            propPrice = (fallbackProp.getLong("priceMonthlyIdr")
                                ?: fallbackProp.getLong("priceIdr")
                                ?: 0L).toInt()
                            facilities = (fallbackProp.get("facilities") as? List<*>)
                                ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotBlank() } }
                                ?.distinct()
                                ?: emptyList()
                        }
                    }
                } catch (_: Exception) {}

                if (!propExistsOnServer) {
                    revokeDeletedTenantSession(
                        tenantUid,
                        "Properti kos Anda telah dihapus oleh pengelola."
                    )
                    return
                }

                var roomPrice = 0
                if (roomId.isNotBlank()) {
                    var roomValid = true
                    try {
                        val roomSnap = firestore.collection("properties").document(propId)
                            .collection("rooms").document(roomId)
                            .get(Source.SERVER)
                            .await()
                        if (!RoomStatusUtils.isRoomStillAssignedToTenant(
                                exists = roomSnap.exists(),
                                rawStatus = roomSnap.getString("status"),
                                roomTenantUid = roomSnap.getString("tenantUid"),
                                currentUid = tenantUid
                            )
                        ) {
                            roomValid = false
                        } else {
                            roomName = roomSnap.getString("name").orEmpty().ifBlank { roomName }
                            roomPrice = (roomSnap.getLong("priceMonthlyIdr")
                                ?: roomSnap.getLong("priceIdr")
                                ?: 0L).toInt()
                            val roomFacs = (roomSnap.get("facilities") as? List<*>)
                                ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotBlank() } }
                                ?.distinct()
                            if (!roomFacs.isNullOrEmpty()) {
                                facilities = roomFacs
                            }
                            val localAvatar = TenantAvatarUtils.normalizeRemoteAvatarUrl(profile?.avatarUrl)
                            val remoteRoomAvatar = TenantAvatarUtils.normalizeRemoteAvatarUrl(roomSnap.getString("tenantAvatarUrl"))
                            if (localAvatar != null && localAvatar != remoteRoomAvatar) {
                                try {
                                    firestore.collection("properties").document(propId)
                                        .collection("rooms").document(roomId)
                                        .update(
                                            mapOf(
                                                "status" to "occupied",
                                                "tenantAvatarUrl" to localAvatar
                                            )
                                        ).await()
                                    if (housing.roomCode.isNotBlank()) {
                                        firestore.collection("room_codes").document(housing.roomCode.trim())
                                            .update(
                                                mapOf(
                                                    "status" to "occupied",
                                                    "tenantAvatarUrl" to localAvatar
                                                )
                                            ).await()
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {}
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (fe: FirebaseFirestoreException) {
                        if (fe.code == FirebaseFirestoreException.Code.PERMISSION_DENIED &&
                            isRoomCodeMissingOnServer(housing.roomCode)
                        ) {
                            roomValid = false
                        } else {
                            val fallbackRoom = runCatching {
                                firestore.collection("properties").document(propId)
                                    .collection("rooms").document(roomId).get().await()
                            }.getOrNull()
                            if (fallbackRoom != null && fallbackRoom.exists()) {
                                roomName = fallbackRoom.getString("name").orEmpty().ifBlank { roomName }
                                roomPrice = (fallbackRoom.getLong("priceMonthlyIdr")
                                    ?: fallbackRoom.getLong("priceIdr")
                                    ?: 0L).toInt()
                                val roomFacs = (fallbackRoom.get("facilities") as? List<*>)
                                    ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotBlank() } }
                                    ?.distinct()
                                if (!roomFacs.isNullOrEmpty()) {
                                    facilities = roomFacs
                                }
                            }
                        }
                    } catch (_: Exception) {}

                    if (!roomValid) {
                        revokeDeletedTenantSession(
                            tenantUid,
                            "Kamar Anda telah dihapus atau dilepas oleh pengelola kos."
                        )
                        return
                    }
                }

                rentPriceIdr = RoomStatusUtils.resolveEffectiveRoomPrice(
                    roomPrice,
                    propPrice,
                    housing.rentPriceIdr
                )
                observeTenantRoomMembership(propId, roomId, housing.roomCode, tenantUid)
            }

            if ((ownerPhone.isBlank() || paymentAccountNumber.isBlank()) && ownerId.isNotBlank()) {
                val ownerDoc = runCatching {
                    firestore.collection("users").document(ownerId).get().await()
                }.getOrNull()
                if (ownerDoc != null && ownerDoc.exists()) {
                    val ownerMap = ownerDoc.get("ownerData") as? Map<*, *>
                    if (ownerPhone.isBlank()) {
                        ownerPhone = (ownerMap?.get("whatsapp") as? String).orEmpty()
                            .ifBlank { ownerDoc.getString("phone").orEmpty() }
                    }
                    if (ownerName.isBlank()) {
                        ownerName = ownerDoc.getString("fullName").orEmpty()
                    }
                    if (paymentBankName.isBlank()) paymentBankName = (ownerMap?.get("bankName") as? String).orEmpty()
                    if (paymentAccountNumber.isBlank()) paymentAccountNumber = (ownerMap?.get("bankAccountNumber") as? String).orEmpty()
                    if (paymentAccountName.isBlank()) paymentAccountName = (ownerMap?.get("bankAccountName") as? String).orEmpty()
                    if (paymentQrisName.isBlank()) paymentQrisName = (ownerMap?.get("qrisName") as? String).orEmpty()
                    if (paymentQrisUrl.isBlank()) paymentQrisUrl = (ownerMap?.get("qrisImageUrl") as? String).orEmpty()
                }
            }

            if (rentPriceIdr > 0 && rentPriceIdr != housing.rentPriceIdr && sessionManager.getIsTenantConnected()) {
                sessionManager.setTenantConnected(
                    connected = true,
                    kosName = kosName,
                    roomName = roomName,
                    kosAddress = kosAddress,
                    kosImageUrl = kosImageUrl,
                    ownerId = ownerId,
                    rentPriceIdr = rentPriceIdr
                )
            }

            _tenantHousingDetails.value = TenantHousingDetails(
                kosName = kosName,
                roomName = roomName,
                kosAddress = kosAddress,
                kosImageUrl = kosImageUrl,
                rentPriceIdr = rentPriceIdr,
                ownerName = ownerName,
                ownerPhone = ownerPhone,
                facilities = facilities,
                paymentBankName = paymentBankName,
                paymentAccountNumber = paymentAccountNumber,
                paymentAccountName = paymentAccountName,
                paymentQrisName = paymentQrisName,
                paymentQrisUrl = paymentQrisUrl
            )

            val invSnap = firestore.collection("invoices")
                .whereEqualTo("tenantUid", tenantUid)
                .get()
                .await()
            applyTenantInvoices(
                items = invSnap.documents.mapNotNull { it.toOwnerInvoiceItem() },
                activePropertyId = propId,
                activeRoomId = roomId
            )
            observeTenantInvoices(tenantUid, propId, roomId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Load tenant data notice: ${e.message}")
        }
    }

    private fun observeTenantInvoices(tenantUid: String, activePropertyId: String, activeRoomId: String) {
        tenantInvoicesListener?.remove()
        tenantInvoicesListener = null
        if (tenantUid.isBlank()) return

        tenantInvoicesListener = firestore.collection("invoices")
            .whereEqualTo("tenantUid", tenantUid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Listener tagihan penghuni notice: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    applyTenantInvoices(
                        items = snapshot.documents.mapNotNull { it.toOwnerInvoiceItem() },
                        activePropertyId = activePropertyId,
                        activeRoomId = activeRoomId
                    )
                }
            }
    }

    private fun applyTenantInvoices(
        items: List<OwnerInvoiceItem>,
        activePropertyId: String,
        activeRoomId: String
    ) {
        val sortedAll = items.sortedWith(
            compareByDescending<OwnerInvoiceItem> { it.updatedAt }
                .thenByDescending { docIdOrderKey(it.id, it.period) }
        )
        val scopedInvoices = if (activePropertyId.isNotBlank() || activeRoomId.isNotBlank()) {
            sortedAll.filter {
                RoomStatusUtils.matchesActiveRoomInvoice(
                    invoicePropertyId = it.propertyId,
                    invoiceRoomId = it.roomId,
                    activePropertyId = activePropertyId,
                    activeRoomId = activeRoomId
                )
            }
        } else {
            sortedAll
        }
        _tenantInvoicesList.value = scopedInvoices

        val activeInvoice = scopedInvoices.firstOrNull {
            !it.status.equals(RoomStatusUtils.INVOICE_PAID, ignoreCase = true)
        } ?: scopedInvoices.firstOrNull()
        _tenantCurrentInvoice.value = activeInvoice
        _tenantBillStatus.value = RoomStatusUtils.toTenantBillStatusLabel(activeInvoice?.status)
    }

    private fun docIdOrderKey(id: String, period: String): String = "$period-$id"

    private fun DocumentSnapshot.toOwnerInvoiceItem(): OwnerInvoiceItem? {
        if (!exists()) return null
        val tenantName = getString("tenantName").orEmpty().ifBlank { return null }
        return OwnerInvoiceItem(
            id = getString("id").orEmpty().ifBlank { id },
            tenantName = tenantName,
            roomInfo = getString("roomInfo").orEmpty(),
            amountIdr = (getLong("amountIdr") ?: 0L).toInt(),
            period = getString("period").orEmpty().ifBlank { "-" },
            status = getString("status").orEmpty().ifBlank { "Belum dibayar" },
            dueDate = getString("dueDate").orEmpty().ifBlank { "-" },
            hasProof = getBoolean("hasProof") ?: !getString("proofImageUrl").isNullOrBlank(),
            proofImageUrl = getString("proofImageUrl")?.ifBlank { null },
            paymentMethod = getString("paymentMethod").orEmpty(),
            bankAccountNumber = getString("bankAccountNumber").orEmpty(),
            bankAccountTargetName = getString("bankAccountTargetName").orEmpty(),
            paymentDate = getString("paymentDate").orEmpty(),
            rejectionReason = getString("rejectionReason")?.ifBlank { null },
            tenantPhone = getString("tenantPhone").orEmpty(),
            chatId = getString("chatId").orEmpty(),
            propertyId = getString("propertyId").orEmpty(),
            roomId = getString("roomId").orEmpty(),
            tenantUid = getString("tenantUid").orEmpty(),
            kosName = getString("kosName").orEmpty(),
            kosAddress = getString("kosAddress").orEmpty(),
            kosImageUrl = getString("kosImageUrl").orEmpty(),
            tenantAvatarUrl = getString("tenantAvatarUrl")?.ifBlank { null },
            updatedAt = getLong("updatedAt") ?: 0L
        )
    }

    suspend fun getLastAppModeOnce(): AppMode {
        return sessionManager.getLastAppMode()
    }

    fun hasAuthenticatedUser(): Boolean = firebaseAuth.currentUser != null

    suspend fun isOwner(): Boolean {
        return hasAuthenticatedUser() && sessionManager.getIsOwner()
    }

    /**
     * Beralih ke Mode Pemilik Kos:
     * Wajib memiliki sesi Firebase Auth aktif sebelum masuk atau mendaftar ulang.
     */
    fun switchToOwnerMode(
        onAlreadyOwner: () -> Unit,
        onNeedsRegistration: () -> Unit,
        onRequiresAuth: () -> Unit = onNeedsRegistration
    ) {
        viewModelScope.launch {
            if (!hasAuthenticatedUser()) {
                onRequiresAuth()
                return@launch
            }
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
            clearLocalTenantSessionState(markDetached = true)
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
            val cleanUrl = avatarUrl.trim()
            val normalizedAvatar = TenantAvatarUtils.normalizeRemoteAvatarUrl(cleanUrl)
            val uid = firebaseAuth.currentUser?.uid ?: currentProfile.value?.id.orEmpty()

            authRepository.updateUserAvatar(cleanUrl)

            if (uid.isNotBlank()) {
                _roomsList.value = _roomsList.value.map { room ->
                    if (room.tenantUid == uid) room.copy(tenantAvatarUrl = normalizedAvatar) else room
                }
                ownerRoomsByProperty.keys.toList().forEach { key ->
                    val list = ownerRoomsByProperty[key] ?: return@forEach
                    ownerRoomsByProperty[key] = list.map { room ->
                        if (room.tenantUid == uid) room.copy(tenantAvatarUrl = normalizedAvatar) else room
                    }
                }
                _invoicesList.value = _invoicesList.value.map { inv ->
                    if (inv.tenantUid == uid) inv.copy(tenantAvatarUrl = normalizedAvatar) else inv
                }
                _complaintsList.value = _complaintsList.value.map { comp ->
                    if (comp.tenantUid == uid) comp.copy(tenantAvatarUrl = normalizedAvatar) else comp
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
            resetAllOwnerAndTenantInMemoryState()
            activeObservedUid = null

            onSuccess()
        }
    }

    fun updateKtpPhotoUri(uri: Uri?) {
        _registrationData.value = _registrationData.value.copy(ktpPhotoUri = uri)
    }

    fun updateSelfiePhotoUri(uri: Uri?) {
        _registrationData.value = _registrationData.value.copy(selfiePhotoUri = uri)
    }

    fun updateQrisPhotoUri(uri: Uri?) {
        _registrationData.value = _registrationData.value.copy(
            qrisPhotoUri = uri,
            qrisImageUrl = if (uri == null) "" else _registrationData.value.qrisImageUrl
        )
    }

    fun updateStep3Data(
        bankName: String,
        bankAccountNumber: String,
        bankAccountName: String,
        qrisName: String = "",
        qrisPhotoUri: Uri? = _registrationData.value.qrisPhotoUri,
        isAgreed: Boolean
    ) {
        _registrationData.value = _registrationData.value.copy(
            bankName = bankName,
            bankAccountNumber = bankAccountNumber,
            bankAccountName = bankAccountName,
            qrisName = qrisName,
            qrisPhotoUri = qrisPhotoUri,
            isAgreed = isAgreed
        )
    }

    /**
     * Memperbarui pengaturan rekening utama & kode QRIS pemilik kos dari halaman Profil Pemilik Kos,
     * lalu menyinkronkannya ke dokumen users dan seluruh properti kos milik pemilik agar langsung tampil ke penghuni.
     */
    fun updateOwnerPaymentSettings(
        bankName: String,
        bankAccountNumber: String,
        bankAccountName: String,
        qrisName: String,
        newQrisUri: Uri?,
        keepExistingQris: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val uid = firebaseAuth.currentUser?.uid
            if (uid.isNullOrBlank()) {
                onError("Sesi login tidak ditemukan.")
                return@launch
            }
            try {
                val existingQrisUrl = _registrationData.value.qrisImageUrl
                val resolvedQrisUrl = when {
                    newQrisUri != null -> ImageUploadHelper.uploadPaymentProof(context, newQrisUri)
                    keepExistingQris -> existingQrisUrl
                    else -> ""
                }
                if (newQrisUri != null && resolvedQrisUrl.isBlank()) {
                    onError("Gagal memproses gambar kode QRIS. Coba pilih ulang gambar.")
                    return@launch
                }
                val cleanBank = bankName.trim()
                val cleanAccNo = bankAccountNumber.trim()
                val cleanAccName = bankAccountName.trim()
                val cleanQrisName = if (resolvedQrisUrl.isNotBlank()) qrisName.trim() else ""

                val userDoc = firestore.collection("users").document(uid).get().await()
                val existingOwnerData = (userDoc.get("ownerData") as? Map<*, *>)
                    ?.entries
                    ?.associate { (k, v) -> k.toString() to (v ?: "") }
                    ?.toMutableMap()
                    ?: mutableMapOf()
                existingOwnerData["bankName"] = cleanBank
                existingOwnerData["bankAccountNumber"] = cleanAccNo
                existingOwnerData["bankAccountName"] = cleanAccName
                existingOwnerData["qrisName"] = cleanQrisName
                existingOwnerData["qrisImageUrl"] = resolvedQrisUrl
                existingOwnerData["updatedAt"] = System.currentTimeMillis()

                firestore.collection("users").document(uid).set(
                    mapOf("ownerData" to existingOwnerData),
                    SetOptions.merge()
                ).await()

                val paymentPropUpdates = mapOf(
                    "paymentBankName" to cleanBank,
                    "paymentAccountNumber" to cleanAccNo,
                    "paymentAccountName" to cleanAccName,
                    "paymentQrisName" to cleanQrisName,
                    "paymentQrisUrl" to resolvedQrisUrl
                )
                val updatedProps = mutableListOf<KosUiModel>()
                for (prop in _ownerProperties.value) {
                    try {
                        firestore.collection("properties").document(prop.id).update(paymentPropUpdates).await()
                    } catch (_: Exception) {}
                    updatedProps.add(
                        prop.copy(
                            paymentBankName = cleanBank,
                            paymentAccountNumber = cleanAccNo,
                            paymentAccountName = cleanAccName,
                            paymentQrisName = cleanQrisName,
                            paymentQrisUrl = resolvedQrisUrl
                        )
                    )
                }
                if (updatedProps.isNotEmpty()) {
                    _ownerProperties.value = updatedProps
                    _featuredProperty.value = updatedProps.first()
                }

                val updatedReg = _registrationData.value.copy(
                    bankName = cleanBank,
                    bankAccountNumber = cleanAccNo,
                    bankAccountName = cleanAccName,
                    qrisName = cleanQrisName,
                    qrisImageUrl = resolvedQrisUrl,
                    qrisPhotoUri = null
                )
                _registrationData.value = updatedReg
                sessionManager.saveOwnerRegistration(updatedReg)

                val curDetails = _tenantHousingDetails.value
                if (sessionManager.getTenantHousingContext().ownerId == uid) {
                    _tenantHousingDetails.value = curDetails.copy(
                        paymentBankName = cleanBank,
                        paymentAccountNumber = cleanAccNo,
                        paymentAccountName = cleanAccName,
                        paymentQrisName = cleanQrisName,
                        paymentQrisUrl = resolvedQrisUrl
                    )
                }
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gagal update rekening/QRIS pemilik: ${e.message}")
                onError(e.message ?: "Gagal menyimpan perubahan rekening & QRIS.")
            }
        }
    }

    private suspend fun backfillPropertyPaymentFields(
        props: List<KosUiModel>,
        reg: OwnerRegistrationData
    ): List<KosUiModel> {
        val bank = reg.bankName.trim()
        val accNo = reg.bankAccountNumber.trim()
        val accHolder = reg.bankAccountName.trim()
        val qrisName = reg.qrisName.trim()
        val qrisUrl = reg.qrisImageUrl.trim()
        if (accNo.isBlank() && qrisUrl.isBlank()) return props

        return props.map { prop ->
            val needSync = (accNo.isNotBlank() && prop.paymentAccountNumber.isBlank()) ||
                (qrisUrl.isNotBlank() && prop.paymentQrisUrl.isBlank())
            if (!needSync) {
                prop
            } else {
                val updates = mutableMapOf<String, Any>()
                if (prop.paymentBankName.isBlank() && bank.isNotBlank()) updates["paymentBankName"] = bank
                if (prop.paymentAccountNumber.isBlank() && accNo.isNotBlank()) updates["paymentAccountNumber"] = accNo
                if (prop.paymentAccountName.isBlank() && accHolder.isNotBlank()) updates["paymentAccountName"] = accHolder
                if (prop.paymentQrisName.isBlank() && qrisName.isNotBlank()) updates["paymentQrisName"] = qrisName
                if (prop.paymentQrisUrl.isBlank() && qrisUrl.isNotBlank()) updates["paymentQrisUrl"] = qrisUrl
                if (updates.isNotEmpty()) {
                    try {
                        firestore.collection("properties").document(prop.id).update(updates).await()
                    } catch (_: Exception) {}
                }
                prop.copy(
                    paymentBankName = prop.paymentBankName.ifBlank { bank },
                    paymentAccountNumber = prop.paymentAccountNumber.ifBlank { accNo },
                    paymentAccountName = prop.paymentAccountName.ifBlank { accHolder },
                    paymentQrisName = prop.paymentQrisName.ifBlank { qrisName },
                    paymentQrisUrl = prop.paymentQrisUrl.ifBlank { qrisUrl }
                )
            }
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
        district: String = _registrationData.value.district,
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
            district = district.ifBlank { "Kartoharjo" },
            latitude = latitude,
            longitude = longitude,
            propertyType = propertyType,
            totalRooms = totalRooms,
            priceMonthly = priceMonthly,
            rules = if (rules.isNotEmpty()) rules.toList() else _registrationData.value.rules,
            rulesText = rulesText,
            facilities = facilities.toList()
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
    private fun buildRoomCodePayload(
        roomId: String,
        roomName: String,
        propertyId: String,
        ownerId: String,
        kosName: String,
        roomCode: String,
        priceMonthlyIdr: Int,
        status: String,
        facilities: List<String>
    ): HashMap<String, Any> = hashMapOf(
        "id" to roomId,
        "name" to roomName,
        "propertyId" to propertyId,
        "ownerId" to ownerId,
        "kosName" to kosName,
        "roomCode" to roomCode,
        "priceMonthlyIdr" to priceMonthlyIdr,
        "status" to status,
        "facilities" to facilities,
        "createdAt" to System.currentTimeMillis()
    )

    fun submitCompleteRegistration(
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val form = _registrationData.value
        viewModelScope.launch {
            _isSubmitting.value = true
            try {
                val authUser = firebaseAuth.currentUser
                val currentUid = authUser?.uid
                if (currentUid.isNullOrBlank()) {
                    _isSubmitting.value = false
                    onError("Sesi login Firebase tidak ditemukan. Silakan masuk terlebih dahulu sebelum mendaftar sebagai pemilik kos.")
                    return@launch
                }

                // Dokumen KYC sensitif (KTP & Selfie) tidak pernah dikirim ke layanan publik ImgBB.
                val ktpUrl = if (form.ktpPhotoUri != null) {
                    ImageUploadHelper.uploadImage(context, form.ktpPhotoUri!!, isSensitiveKyc = true)
                } else {
                    ImageUploadHelper.KYC_PRIVATE_MARKER
                }

                val selfieUrl = if (form.selfiePhotoUri != null) {
                    ImageUploadHelper.uploadImage(context, form.selfiePhotoUri!!, isSensitiveKyc = true)
                } else {
                    ImageUploadHelper.KYC_PRIVATE_MARKER
                }

                val uploadedQrisUrl = if (form.qrisPhotoUri != null) {
                    // Gambar QRIS bersifat publik untuk penghuni agar dapat dipindai & diunduh, berbeda dengan KYC KTP/Selfie privat.
                    val url = ImageUploadHelper.uploadPaymentProof(context, form.qrisPhotoUri!!)
                    if (url.isBlank()) {
                        _isSubmitting.value = false
                        onError("Gagal memproses gambar kode QRIS. Pastikan gambar valid dan coba lagi.")
                        return@launch
                    }
                    url
                } else {
                    form.qrisImageUrl.trim()
                }
                val resolvedQrisName = if (uploadedQrisUrl.isNotBlank()) {
                    form.qrisName.trim().ifBlank { form.kosName.trim() }
                } else {
                    ""
                }

                // 1. Simpan profil pemilik ke Firestore untuk UID terautentikasi
                val ownerProfileData = hashMapOf(
                    "isOwner" to true,
                    "businessName" to form.kosName,
                    "whatsapp" to form.whatsapp,
                    "nik" to form.nik,
                    "domicileAddress" to form.domicileAddress,
                    "kycStatus" to "LOCAL_PROTECTED",
                    "ktpRef" to ktpUrl,
                    "selfieRef" to selfieUrl,
                    "bankName" to form.bankName,
                    "bankAccountNumber" to form.bankAccountNumber,
                    "bankAccountName" to form.bankAccountName,
                    "qrisName" to resolvedQrisName,
                    "qrisImageUrl" to uploadedQrisUrl,
                    "kosName" to form.kosName,
                    "kosAddress" to form.kosAddress,
                    "district" to form.district.ifBlank { "Kartoharjo" },
                    "latitude" to form.latitude,
                    "longitude" to form.longitude,
                    "propertyType" to form.propertyType.trim().lowercase().ifBlank { "campur" },
                    "totalRooms" to form.totalRooms,
                    "facilities" to form.facilities,
                    "updatedAt" to System.currentTimeMillis()
                )
                firestore.collection("users").document(currentUid).set(
                    mapOf(
                        "id" to currentUid,
                        "isOwner" to true,
                        "ownerData" to ownerProfileData
                    ),
                    SetOptions.merge()
                ).await()
                Log.i(TAG, "Registrasi pemilik di Firestore berhasil!")

                // 2. Terbitkan properti ke Firestore & sinkronisasi cache
                val effectiveOwnerId = currentUid
                val finalPrice = if (form.priceMonthly > 0) form.priceMonthly else 650000
                val finalRules = if (form.rules.isNotEmpty()) form.rules else listOf(
                    "Batas jam bertamu 22.00 WIB",
                    "Dilarang merokok di kamar",
                    "Tamu lawan jenis di ruang tamu",
                    "Dilarang membawa hewan peliharaan"
                )
                val targetRoomsCount = if (form.totalRooms > 0) form.totalRooms else 4
                val resolvedType = form.propertyType.trim().lowercase().ifBlank { "campur" }
                val resolvedDistrict = form.district.ifBlank { "Kartoharjo" }

                val createdKos = propertyRepository.createProperty(
                    ownerId = effectiveOwnerId,
                    ownerName = form.fullName,
                    name = form.kosName,
                    propertyType = resolvedType,
                    category = "Kos Regular",
                    description = "Kos nyaman dan aman di Kota Madiun, dikelola langsung oleh ${form.fullName}.",
                    address = form.kosAddress,
                    district = resolvedDistrict,
                    latitude = form.latitude,
                    longitude = form.longitude,
                    priceMonthly = finalPrice,
                    depositPrice = 200000,
                    facilities = form.facilities,
                    rules = finalRules,
                    photoUris = listOf("https://images.unsplash.com/photo-1555854877-bab0e564b8d5?w=600&auto=format&fit=crop&q=80"),
                    contactWhatsapp = form.whatsapp,
                    totalRooms = targetRoomsCount,
                    availableRooms = targetRoomsCount,
                    paymentBankName = form.bankName.trim(),
                    paymentAccountNumber = form.bankAccountNumber.trim(),
                    paymentAccountName = form.bankAccountName.trim(),
                    paymentQrisName = resolvedQrisName,
                    paymentQrisUrl = uploadedQrisUrl
                )

                val newKos = createdKos.getOrElse { err ->
                    _isSubmitting.value = false
                    onError("Gagal menerbitkan kos ke server: ${err.localizedMessage ?: "Periksa koneksi internet Anda."}")
                    return@launch
                }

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
                    val roomCodeData = buildRoomCodePayload(
                        roomId = roomId,
                        roomName = "Kamar $roomNumStr",
                        propertyId = fullKos.id,
                        ownerId = effectiveOwnerId,
                        kosName = form.kosName,
                        roomCode = roomCode,
                        priceMonthlyIdr = finalPrice,
                        status = "available",
                        facilities = form.facilities
                    )
                    try {
                        firestore.collection("properties").document(fullKos.id)
                            .collection("rooms").document(roomId).set(roomData).await()
                        firestore.collection("room_codes").document(roomCode).set(roomCodeData).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {}
                }
                _roomsList.value = (initialRooms + _roomsList.value).distinctBy { it.id }
                sessionManager.saveRegisteredRooms(initialRooms, form.kosName)
                updateRoomStats()

                _activities.value = listOf(
                    OwnerActivityItem(
                        title = "Kos '${form.kosName}' berhasil diterbitkan",
                        time = "Baru saja",
                        type = ActivityType.ROOM_ADDED
                    )
                )

                // 4. Update status session menjadi isOwner = true, simpan formulir registrasi lokal, dan aktifkan mode pemilik
                val savedForm = form.copy(
                    qrisName = resolvedQrisName,
                    qrisImageUrl = uploadedQrisUrl,
                    qrisPhotoUri = null
                )
                _registrationData.value = savedForm
                sessionManager.saveOwnerRegistration(savedForm)
                sessionManager.setOwnerStatus(true)
                sessionManager.setLastAppMode(AppMode.OWNER)

                _isSubmitting.value = false
                onSuccess()
            } catch (e: CancellationException) {
                _isSubmitting.value = false
                throw e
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
        district: String = "Kartoharjo",
        latitude: Double,
        longitude: Double,
        propertyType: String,
        totalRooms: Int,
        priceMonthly: Int = 650000,
        rules: List<String> = listOf("Batas jam bertamu 22.00 WIB", "Dilarang merokok di kamar", "Tamu lawan jenis di ruang tamu", "Dilarang membawa hewan peliharaan"),
        facilities: List<String>,
        photoUri: Uri?,
        onSuccess: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val currentUid = firebaseAuth.currentUser?.uid
            if (currentUid.isNullOrBlank()) {
                onError("Silakan masuk ke akun KOSIN terlebih dahulu.")
                return@launch
            }
            val uploadedUrl = if (photoUri != null) {
                ImageUploadHelper.uploadImage(context, photoUri)
                    .ifBlank { "file:///android_asset/kos_omah_arunika.png" }
            } else {
                "https://images.unsplash.com/photo-1555854877-bab0e564b8d5?w=600&auto=format&fit=crop&q=80"
            }

            val finalPrice = if (priceMonthly > 0) priceMonthly else 650000
            val finalRules = if (rules.isNotEmpty()) rules else listOf(
                "Batas jam bertamu 22.00 WIB",
                "Dilarang merokok di kamar",
                "Tamu lawan jenis di ruang tamu",
                "Dilarang membawa hewan peliharaan"
            )

            val regPayment = sessionManager.getOwnerRegistration() ?: _registrationData.value
            val result = propertyRepository.createProperty(
                ownerId = currentUid,
                ownerName = currentProfile.value?.fullName ?: "Pemilik Kos",
                name = name,
                propertyType = propertyType,
                category = "Kos Regular",
                description = "Kos nyaman dan bersih di Kota Madiun.",
                address = address,
                district = district.ifBlank { "Kartoharjo" },
                latitude = latitude,
                longitude = longitude,
                priceMonthly = finalPrice,
                depositPrice = 200000,
                facilities = facilities,
                rules = finalRules,
                photoUris = listOf(uploadedUrl),
                contactWhatsapp = currentProfile.value?.phone ?: "6287757771142",
                totalRooms = totalRooms,
                availableRooms = totalRooms,
                paymentBankName = regPayment.bankName.trim(),
                paymentAccountNumber = regPayment.bankAccountNumber.trim(),
                paymentAccountName = regPayment.bankAccountName.trim(),
                paymentQrisName = regPayment.qrisName.trim(),
                paymentQrisUrl = regPayment.qrisImageUrl.trim()
            )

            result.fold(
                onSuccess = { newKos ->
                    val fullKos = newKos.copy(
                        totalRooms = totalRooms,
                        availableRooms = totalRooms,
                        priceIdr = finalPrice,
                        rules = finalRules
                    )
                    _ownerProperties.value = listOf(fullKos) + _ownerProperties.value.filter { it.id != fullKos.id }
                    _totalProperties.value = _ownerProperties.value.size
                    _featuredProperty.value = fullKos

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
                        val roomCodeData = buildRoomCodePayload(
                            roomId = roomId,
                            roomName = "Kamar $roomNumStr",
                            propertyId = fullKos.id,
                            ownerId = currentUid,
                            kosName = name,
                            roomCode = roomCode,
                            priceMonthlyIdr = finalPrice,
                            status = "available",
                            facilities = facilities
                        )
                        try {
                            firestore.collection("properties").document(fullKos.id)
                                .collection("rooms").document(roomId).set(roomData).await()
                            firestore.collection("room_codes").document(roomCode).set(roomCodeData).await()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {}
                    }
                    _roomsList.value = (initialRooms + _roomsList.value).distinctBy { it.id }
                    sessionManager.saveRegisteredRooms(initialRooms, name)
                    updateRoomStats()

                    _activities.value = listOf(
                        OwnerActivityItem(
                            title = "Kos '$name' berhasil ditambahkan",
                            time = "Baru saja",
                            type = ActivityType.ROOM_ADDED
                        )
                    ) + _activities.value
                    onSuccess()
                },
                onFailure = { err ->
                    onError("Gagal menyimpan properti ke Firestore: ${err.localizedMessage ?: "Periksa koneksi internet Anda."}")
                }
            )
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
        onSuccess: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val previousPropPrice = getPropertyById(propertyId)?.priceIdr ?: 0
            val uploadedUrl = if (photoUri != null) {
                ImageUploadHelper.uploadImage(context, photoUri)
                    .takeIf { it.isNotBlank() }
            } else null

            val finalPrice = if (priceMonthly > 0) priceMonthly else 650000
            val finalRules = if (rules.isNotEmpty()) rules else listOf(
                "Batas jam bertamu 22.00 WIB",
                "Dilarang merokok di kamar",
                "Tamu lawan jenis di ruang tamu",
                "Dilarang membawa hewan peliharaan"
            )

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

            val repoResult = propertyRepository.updateProperty(
                propertyId = propertyId,
                updates = updateData
            ) { existing ->
                existing.copy(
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
            }

            repoResult.fold(
                onSuccess = {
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
                        _featuredProperty.value = _featuredProperty.value.copy(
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
                    }
                    // Sinkronkan nama kos serta harga standar kamar milik properti tersebut ke Firestore & lokal
                    val roomsToSync = mutableListOf<OwnerRoomItem>()
                    _roomsList.value = _roomsList.value.map { room ->
                        if (room.propertyId == propertyId) {
                            val shouldUpdatePrice = finalPrice > 0 &&
                                (room.priceMonthlyIdr <= 0 || room.priceMonthlyIdr == previousPropPrice)
                            val syncedRoom = room.copy(
                                kosName = name,
                                priceMonthlyIdr = if (shouldUpdatePrice) finalPrice else room.priceMonthlyIdr
                            )
                            roomsToSync.add(syncedRoom)
                            syncedRoom
                        } else {
                            room
                        }
                    }
                    if (roomsToSync.isNotEmpty()) {
                        sessionManager.saveRegisteredRooms(roomsToSync, name)
                        for (room in roomsToSync) {
                            try {
                                val roomUpdates = mutableMapOf<String, Any>("priceMonthlyIdr" to room.priceMonthlyIdr)
                                firestore.collection("properties").document(propertyId)
                                    .collection("rooms").document(room.id)
                                    .update(roomUpdates)
                                    .await()
                                if (room.roomCode.isNotBlank()) {
                                    firestore.collection("room_codes").document(room.roomCode)
                                        .set(
                                            mapOf(
                                                "kosName" to name,
                                                "priceMonthlyIdr" to room.priceMonthlyIdr
                                            ),
                                            SetOptions.merge()
                                        )
                                        .await()
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {}
                        }
                    }
                    updateRoomStats()
                    onSuccess()
                },
                onFailure = { err ->
                    onError("Gagal memperbarui properti: ${err.localizedMessage ?: "Periksa koneksi internet Anda."}")
                }
            )
        }
    }

    fun deleteProperty(
        propertyId: String,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val result = propertyRepository.deleteProperty(propertyId)
            result.fold(
                onSuccess = {
                    val remaining = _ownerProperties.value.filter { it.id != propertyId }
                    _ownerProperties.value = remaining
                    _totalProperties.value = remaining.size
                    _featuredProperty.value = if (_featuredProperty.value.id == propertyId) {
                        remaining.firstOrNull() ?: emptyFeaturedProperty()
                    } else {
                        _featuredProperty.value
                    }
                    // Hapus seluruh kamar yatim milik properti yang baru dihapus (SYNC-03)
                    _roomsList.value = _roomsList.value.filter { it.propertyId != propertyId }
                    sessionManager.removeRoomsForProperty(propertyId)
                    updateRoomStats()
                    onSuccess()
                },
                onFailure = { err ->
                    onError("Gagal menghapus properti: ${err.localizedMessage ?: "Periksa koneksi internet Anda."}")
                }
            )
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
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val ownerUid = firebaseAuth.currentUser?.uid
            if (ownerUid.isNullOrBlank()) {
                onError("Silakan masuk ke akun KOSIN terlebih dahulu.")
                return@launch
            }
            val targetPropId = propertyId.ifBlank { _featuredProperty.value.id }
            if (targetPropId.isBlank()) {
                onError("Properti tujuan tidak ditemukan.")
                return@launch
            }
            val roomNumStr = name.filter { it.isDigit() }.padStart(2, '0').ifBlank { "01" }
            val randomPart = (1..4)
                .map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }
                .joinToString("")
            val generatedCode = "KOS-$roomNumStr-$randomPart"

            val uploadedUrl = if (photoUri != null) {
                ImageUploadHelper.uploadImage(context, photoUri)
            } else {
                "https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=600&auto=format&fit=crop&q=80"
            }

            val propName = _ownerProperties.value.find { it.id == targetPropId }?.name
                ?: _featuredProperty.value.takeIf { it.id == targetPropId }?.name
                ?: "Kos KOSIN"

            val normalizedUiStatus = mapFirestoreRoomStatus(status)
            val newRoom = OwnerRoomItem(
                id = "room-${System.currentTimeMillis()}",
                name = name,
                propertyId = targetPropId,
                roomCode = generatedCode,
                priceMonthlyIdr = priceIdr,
                status = normalizedUiStatus,
                tenantName = if (normalizedUiStatus == "Terisi") tenantName else null,
                tenantPhone = if (normalizedUiStatus == "Terisi") tenantPhone else null,
                imageUrl = uploadedUrl,
                facilities = facilities,
                kosName = propName
            )

            try {
                val roomData = hashMapOf(
                    "id" to newRoom.id,
                    "propertyId" to targetPropId,
                    "name" to name,
                    "priceMonthlyIdr" to priceIdr,
                    "status" to toFirestoreRoomStatus(normalizedUiStatus),
                    "imageUrl" to uploadedUrl,
                    "roomCode" to generatedCode,
                    "tenantName" to newRoom.tenantName,
                    "tenantPhone" to newRoom.tenantPhone,
                    "facilities" to facilities,
                    "createdAt" to System.currentTimeMillis()
                )
                firestore.collection("properties").document(targetPropId)
                    .collection("rooms").document(newRoom.id).set(roomData).await()

                val roomCodeData = buildRoomCodePayload(
                    roomId = newRoom.id,
                    roomName = name,
                    propertyId = targetPropId,
                    ownerId = ownerUid,
                    kosName = propName,
                    roomCode = generatedCode,
                    priceMonthlyIdr = priceIdr,
                    status = toFirestoreRoomStatus(normalizedUiStatus),
                    facilities = facilities
                )
                firestore.collection("room_codes").document(generatedCode).set(roomCodeData).await()

                _roomsList.value = (listOf(newRoom) + _roomsList.value).distinctBy { it.id }
                sessionManager.saveRegisteredRooms(listOf(newRoom), propName)
                syncPropertyCountsWithRooms(targetPropId)
                updateRoomStats()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Gagal menambah kamar ke Firestore: ${e.message}")
                onError("Gagal menyimpan kamar: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}")
            }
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
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val current = _roomsList.value.toMutableList()
            val index = current.indexOfFirst { it.id == roomId }
            val existing = current.getOrNull(index)
            val targetPropId = existing?.propertyId?.ifBlank { _featuredProperty.value.id }
                ?: _featuredProperty.value.id
            if (targetPropId.isBlank()) {
                onError("Properti induk kamar tidak ditemukan.")
                return@launch
            }

            val uploadedUrl = if (photoUri != null) {
                ImageUploadHelper.uploadImage(context, photoUri)
                    .takeIf { it.isNotBlank() }
            } else null

            val normalizedUiStatus = mapFirestoreRoomStatus(status)
            val firestoreStatus = toFirestoreRoomStatus(normalizedUiStatus)
            val finalTenantName = if (normalizedUiStatus == "Terisi") (tenantName ?: existing?.tenantName) else null
            val finalTenantPhone = if (normalizedUiStatus == "Terisi") (tenantPhone ?: existing?.tenantPhone) else null
            val finalTenantUid = if (normalizedUiStatus == "Terisi") existing?.tenantUid.orEmpty() else ""
            val finalTenantAvatar = if (normalizedUiStatus == "Terisi") existing?.tenantAvatarUrl else null
            val effectiveCode = roomCode ?: existing?.roomCode

            try {
                val updateMap = mutableMapOf<String, Any>(
                    "name" to name,
                    "priceMonthlyIdr" to priceIdr,
                    "status" to firestoreStatus,
                    "facilities" to facilities,
                    "tenantName" to (finalTenantName ?: ""),
                    "tenantPhone" to (finalTenantPhone ?: ""),
                    "tenantUid" to finalTenantUid,
                    "tenantAvatarUrl" to (finalTenantAvatar ?: "")
                )
                if (uploadedUrl != null) updateMap["imageUrl"] = uploadedUrl
                if (effectiveCode != null) updateMap["roomCode"] = effectiveCode

                firestore.collection("properties").document(targetPropId)
                    .collection("rooms").document(roomId).update(updateMap).await()

                if (!effectiveCode.isNullOrBlank()) {
                    try {
                        firestore.collection("room_codes").document(effectiveCode).set(
                            mapOf(
                                "name" to name,
                                "priceMonthlyIdr" to priceIdr,
                                "status" to firestoreStatus,
                                "facilities" to facilities,
                                "tenantName" to (finalTenantName ?: ""),
                                "tenantPhone" to (finalTenantPhone ?: ""),
                                "tenantUid" to finalTenantUid,
                                "tenantAvatarUrl" to (finalTenantAvatar ?: "")
                            ),
                            SetOptions.merge()
                        ).await()
                    } catch (_: Exception) {}
                }

                if (index != -1 && existing != null) {
                    val finalImageUrl = uploadedUrl ?: existing.imageUrl
                    val updated = existing.copy(
                        name = name,
                        propertyId = targetPropId,
                        priceMonthlyIdr = priceIdr,
                        status = normalizedUiStatus,
                        facilities = facilities,
                        imageUrl = finalImageUrl,
                        tenantName = finalTenantName,
                        tenantPhone = finalTenantPhone,
                        tenantUid = finalTenantUid,
                        tenantAvatarUrl = finalTenantAvatar,
                        roomCode = effectiveCode.orEmpty()
                    )
                    current[index] = updated
                    _roomsList.value = current
                    sessionManager.saveRegisteredRooms(listOf(updated), existing.kosName)
                }
                syncPropertyCountsWithRooms(targetPropId)
                updateRoomStats()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update kamar gagal: ${e.message}")
                onError("Gagal memperbarui kamar: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}")
            }
        }
    }

    fun deleteRoom(
        roomId: String,
        onError: (String) -> Unit = {},
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val targetRoom = _roomsList.value.find { it.id == roomId }
            val propId = targetRoom?.propertyId?.ifBlank { _featuredProperty.value.id }
                ?: _featuredProperty.value.id
            if (propId.isBlank()) {
                onError("Properti induk kamar tidak ditemukan.")
                return@launch
            }
            try {
                firestore.collection("properties").document(propId)
                    .collection("rooms").document(roomId).delete().await()
                val rCode = targetRoom?.roomCode.orEmpty().trim()
                if (rCode.isNotBlank()) {
                    try {
                        firestore.collection("room_codes").document(rCode).delete().await()
                    } catch (_: Exception) {}
                }

                _roomsList.value = _roomsList.value.filter { it.id != roomId }
                sessionManager.removeRoomFromRegistry(roomId)
                syncPropertyCountsWithRooms(propId)
                updateRoomStats()
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Hapus kamar gagal: ${e.message}")
                onError("Gagal menghapus kamar: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}")
            }
        }
    }

    private suspend fun syncPropertyCountsWithRooms(propertyId: String) {
        if (propertyId.isBlank()) return
        val propRooms = _roomsList.value.filter { it.propertyId == propertyId }
        val total = propRooms.size
        val avail = propRooms.count { it.status.equals("Tersedia", ignoreCase = true) }
        propertyRepository.updatePropertyRoomCounts(propertyId, total, avail)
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
                        _ownerProperties.value.find { it.id == propId }?.name ?: "Kos KOSIN"
                    }
                    firestore.collection("properties").document(propId)
                        .collection("rooms").document(roomId).update("roomCode", newCode).await()

                    val rCodeData = buildRoomCodePayload(
                        roomId = roomId,
                        roomName = existing.name,
                        propertyId = propId,
                        ownerId = firebaseAuth.currentUser?.uid.orEmpty(),
                        kosName = propName,
                        roomCode = newCode,
                        priceMonthlyIdr = existing.priceMonthlyIdr,
                        status = existing.status,
                        facilities = existing.facilities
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

    fun generateAllInviteCodesForProperty(
        propertyId: String,
        onComplete: (createdCount: Int, errorMessage: String?) -> Unit = { _, _ -> }
    ) {
        val current = _roomsList.value.toMutableList()
        val updatedRooms = mutableListOf<OwnerRoomItem>()
        val targetAll = propertyId.isBlank() || propertyId.equals("ALL", ignoreCase = true)
        for (i in current.indices) {
            if ((targetAll || current[i].propertyId == propertyId) && current[i].roomCode.isBlank()) {
                val roomNumStr = current[i].name.filter { it.isDigit() }.padStart(2, '0').ifBlank { "01" }
                val randomPart = (1..4)
                    .map { "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".random() }
                    .joinToString("")
                val newCode = "KOS-$roomNumStr-$randomPart"
                current[i] = current[i].copy(roomCode = newCode)
                updatedRooms.add(current[i])
            }
        }
        if (updatedRooms.isEmpty()) {
            onComplete(0, null)
            return
        }

        viewModelScope.launch {
            val ownerUid = firebaseAuth.currentUser?.uid.orEmpty()
            var savedCount = 0
            try {
                for (r in updatedRooms) {
                    val propId = r.propertyId.ifBlank { _featuredProperty.value.id }
                    if (propId.isBlank()) continue
                    val propName = r.kosName.ifBlank {
                        _ownerProperties.value.find { it.id == propId }?.name ?: "Kos KOSIN"
                    }
                    firestore.collection("properties").document(propId)
                        .collection("rooms").document(r.id)
                        .update("roomCode", r.roomCode)
                        .await()
                    val rCodeData = buildRoomCodePayload(
                        roomId = r.id,
                        roomName = r.name,
                        propertyId = propId,
                        ownerId = ownerUid,
                        kosName = propName,
                        roomCode = r.roomCode,
                        priceMonthlyIdr = r.priceMonthlyIdr,
                        status = r.status,
                        facilities = r.facilities
                    )
                    firestore.collection("room_codes").document(r.roomCode).set(rCodeData).await()
                    savedCount++
                }
                _roomsList.value = current
                sessionManager.saveRegisteredRooms(updatedRooms)
                onComplete(savedCount, null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gagal membuat kode undangan massal: ${e.message}", e)
                onComplete(
                    savedCount,
                    "Gagal menyimpan kode undangan: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}"
                )
            }
        }
    }

    /**
     * Memproses klaim kode undangan secara terotorisasi
     */
    fun claimInviteCode(
        code: String,
        tenantName: String,
        tenantPhone: String = "",
        onSuccess: (OwnerRoomItem) -> Unit,
        onError: (String) -> Unit
    ) {
        val authUid = firebaseAuth.currentUser?.uid
        if (authUid.isNullOrBlank()) {
            onError("Silakan masuk ke akun terlebih dahulu.")
            return
        }
        val trimmedCode = code.trim().uppercase()
        val current = _roomsList.value.toMutableList()
        val index = current.indexOfFirst { it.roomCode.equals(trimmedCode, ignoreCase = true) }
        if (index != -1) {
            val room = current[index]
            if (room.status.equals("Terisi", ignoreCase = true) || room.status.equals("occupied", ignoreCase = true)) {
                onError("Kamar ini sudah terisi oleh penghuni lain.")
                return
            }
            val tenantAvatar = TenantAvatarUtils.normalizeRemoteAvatarUrl(currentProfile.value?.avatarUrl)
            val updatedRoom = room.copy(
                status = "Terisi",
                tenantName = tenantName,
                tenantPhone = tenantPhone,
                tenantUid = authUid,
                tenantAvatarUrl = tenantAvatar
            )

            viewModelScope.launch {
                try {
                    val propId = room.propertyId.ifBlank { _featuredProperty.value.id }
                    firestore.collection("properties").document(propId)
                        .collection("rooms").document(room.id).update(
                            mapOf(
                                "status" to "occupied",
                                "tenantUid" to authUid,
                                "tenantName" to tenantName,
                                "tenantPhone" to tenantPhone,
                                "tenantAvatarUrl" to (tenantAvatar ?: "")
                            )
                        ).await()
                    current[index] = updatedRoom
                    _roomsList.value = current
                    updateRoomStats()
                    onSuccess(updatedRoom)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Claim invite code notice: ${e.message}")
                    onError("Gagal mengklaim kode kamar ke server. Periksa koneksi Anda.")
                }
            }
        } else {
            onError("Kode undangan tidak valid atau belum terdaftar.")
        }
    }

    suspend fun isTenantConnected(): Boolean {
        return sessionManager.getIsTenantConnected()
    }

    /**
     * Memvalidasi dan menghubungkan akun penghuni terautentikasi memakai transaksi atomik Firestore.
     * Menolak klaim tanpa login Firebase, kamar yang sudah terisi pengguna lain, dan kode palsu (`KOS-*` sintetis).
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

        if (cleanPhone.length < 9) {
            onError("Nomor HP minimal 9 digit angka.")
            return
        }

        if (cleanCode.isBlank()) {
            onError("Kode kamar tidak boleh kosong.")
            return
        }

        viewModelScope.launch {
            val authUser = firebaseAuth.currentUser
            if (authUser == null || authUser.uid.isBlank()) {
                onError("Silakan masuk ke akun KOSIN Anda terlebih dahulu sebelum menghubungkan kode kamar.")
                return@launch
            }

            val rateLimit = sessionManager.checkActionRateLimit(ACTION_ROOM_CODE)
            if (rateLimit.isLocked) {
                onError("Terlalu banyak percobaan kode kamar gagal. Silakan coba lagi dalam ${rateLimit.remainingMinutes} menit.")
                return@launch
            }

            try {
                var targetPropId = ""
                var targetRoomId = ""
                var hasRoomCodeDoc = false

                // 1. Verifikasi kode kamar langsung ke dokumen server 'room_codes/{code}'
                val codeLookupSnap = firestore.collection("room_codes").document(cleanCode).get().await()
                if (codeLookupSnap.exists()) {
                    targetPropId = codeLookupSnap.getString("propertyId").orEmpty()
                    targetRoomId = codeLookupSnap.getString("id").orEmpty()
                    hasRoomCodeDoc = true
                } else {
                    // Fallback aman: cari 1 dokumen kamar exact-match lewat collectionGroup
                    val groupSnap = firestore.collectionGroup("rooms")
                        .whereEqualTo("roomCode", cleanCode)
                        .limit(1)
                        .get()
                        .await()
                    val doc = groupSnap.documents.firstOrNull()
                    if (doc != null && doc.exists()) {
                        targetRoomId = doc.id
                        targetPropId = doc.getString("propertyId")
                            ?: doc.reference.parent.parent?.id.orEmpty()
                    }
                }

                if (targetPropId.isBlank() || targetRoomId.isBlank()) {
                    val updatedLimit = sessionManager.recordActionAttempt(ACTION_ROOM_CODE, maxAttempts = 5, windowMillis = 5 * 60_000L)
                    val msg = if (updatedLimit.isLocked) {
                        "Terlalu banyak percobaan kode kamar gagal. Akun/perangkat dibatasi ${updatedLimit.remainingMinutes} menit."
                    } else {
                        "Kode kamar '$cleanCode' tidak ditemukan. Pastikan kode sesuai dengan yang diberikan oleh pemilik kos."
                    }
                    onError(msg)
                    return@launch
                }

                val curProfile = sessionManager.userSession.firstOrNull()
                    ?: UserProfile(
                        id = authUser.uid,
                        email = authUser.email.orEmpty(),
                        fullName = authUser.displayName ?: "Penyewa"
                    )
                val profileName = curProfile.fullName.ifBlank { "Penyewa" }

                // 2. Eksekusi klaim atomik di Firestore Transaction agar kamar terisi tidak bisa dibajak
                val roomRef = firestore.collection("properties").document(targetPropId)
                    .collection("rooms").document(targetRoomId)
                val codeRef = firestore.collection("room_codes").document(cleanCode)
                val propRef = firestore.collection("properties").document(targetPropId)

                val claimedRoom = firestore.runTransaction { tx ->
                    val roomSnap = tx.get(roomRef)
                    val codeSnap = tx.get(codeRef)
                    val propSnap = tx.get(propRef)

                    if (!roomSnap.exists() && !codeSnap.exists()) {
                        throw IllegalStateException("Data kamar tidak ditemukan di server.")
                    }

                    val sourceSnap = if (roomSnap.exists()) roomSnap else codeSnap
                    val rawStatus = sourceSnap.getString("status").orEmpty()
                    val existingTenantUid = sourceSnap.getString("tenantUid").orEmpty()
                    val existingTenantPhone = sourceSnap.getString("tenantPhone").orEmpty()

                    val isOccupied = rawStatus.equals("occupied", ignoreCase = true) ||
                        rawStatus.equals("terisi", ignoreCase = true)
                    val isSameTenant = (existingTenantUid.isNotBlank() && existingTenantUid == authUser.uid) ||
                        (existingTenantUid.isBlank() && existingTenantPhone == cleanPhone)

                    if (isOccupied && !isSameTenant) {
                        throw IllegalStateException("Kode kamar '$cleanCode' sudah digunakan oleh penghuni lain.")
                    }

                    val rName = sourceSnap.getString("name").orEmpty().ifBlank { "Kamar" }
                    val rPrice = RoomStatusUtils.resolveEffectiveRoomPrice(
                        (roomSnap.getLong("priceMonthlyIdr") ?: roomSnap.getLong("priceIdr") ?: 0L).toInt(),
                        (codeSnap.getLong("priceMonthlyIdr") ?: codeSnap.getLong("priceIdr") ?: 0L).toInt(),
                        (propSnap.getLong("priceMonthlyIdr") ?: propSnap.getLong("priceIdr") ?: 0L).toInt()
                    )
                    val rFac = (sourceSnap.get("facilities") as? List<*>)?.mapNotNull { it?.toString() }
                        ?: listOf("Wi-Fi", "Kasur")
                    val resolvedPropName = propSnap.getString("name").orEmpty()
                        .ifBlank { codeSnap.getString("kosName").orEmpty() }
                    val ownerId = propSnap.getString("ownerId").orEmpty()
                        .ifBlank { codeSnap.getString("ownerId").orEmpty() }

                    val profileAvatar = TenantAvatarUtils.normalizeRemoteAvatarUrl(curProfile.avatarUrl)

                    val roomClaimUpdate = mutableMapOf<String, Any>(
                        "status" to "occupied",
                        "tenantUid" to authUser.uid,
                        "tenantName" to profileName,
                        "tenantPhone" to cleanPhone,
                        "tenantAvatarUrl" to (profileAvatar ?: ""),
                        "roomCode" to cleanCode
                    )
                    if (rPrice > 0) {
                        roomClaimUpdate["priceMonthlyIdr"] = rPrice
                    }
                    tx.set(roomRef, roomClaimUpdate, SetOptions.merge())

                    if (hasRoomCodeDoc || codeSnap.exists()) {
                        val codeClaimUpdate = mapOf(
                            "id" to targetRoomId,
                            "name" to rName,
                            "propertyId" to targetPropId,
                            "ownerId" to ownerId,
                            "kosName" to resolvedPropName,
                            "roomCode" to cleanCode,
                            "priceMonthlyIdr" to rPrice,
                            "status" to "occupied",
                            "tenantUid" to authUser.uid,
                            "tenantName" to profileName,
                            "tenantPhone" to cleanPhone,
                            "tenantAvatarUrl" to (profileAvatar ?: "")
                        )
                        tx.set(codeRef, codeClaimUpdate, SetOptions.merge())
                    }

                    OwnerRoomItem(
                        id = targetRoomId,
                        name = rName,
                        propertyId = targetPropId,
                        roomCode = cleanCode,
                        priceMonthlyIdr = rPrice,
                        status = "Terisi",
                        tenantName = profileName,
                        tenantPhone = cleanPhone,
                        tenantUid = authUser.uid,
                        tenantAvatarUrl = profileAvatar,
                        kosName = resolvedPropName,
                        facilities = rFac
                    )
                }.await()

                // Perbarui jumlah totalRooms & availableRooms properti pada server & cache (SYNC-04)
                try {
                    val serverRoomsSnap = firestore.collection("properties").document(targetPropId)
                        .collection("rooms").get().await()
                    if (!serverRoomsSnap.isEmpty) {
                        val srvTotal = serverRoomsSnap.size()
                        val srvAvail = serverRoomsSnap.documents.count { d ->
                            val st = d.getString("status").orEmpty()
                            st.equals("available", ignoreCase = true) || st.equals("tersedia", ignoreCase = true)
                        }
                        propertyRepository.updatePropertyRoomCounts(targetPropId, srvTotal, srvAvail)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {}

                sessionManager.resetActionRateLimit(ACTION_ROOM_CODE)

                val resolvedMeta = resolvePropertyMetadata(
                    propertyId = claimedRoom.propertyId,
                    roomCode = cleanCode,
                    fallbackKosName = claimedRoom.kosName
                )
                val effectiveKosName = resolvedMeta.kosName.ifBlank { claimedRoom.kosName }.ifBlank { "Kos KOSIN" }
                val finalRoom = claimedRoom.copy(kosName = effectiveKosName)

                val currentList = _roomsList.value.toMutableList()
                val existIdx = currentList.indexOfFirst {
                    it.id == finalRoom.id || (it.roomCode.isNotBlank() && it.roomCode.equals(cleanCode, ignoreCase = true))
                }
                if (existIdx != -1) {
                    currentList[existIdx] = finalRoom
                } else {
                    currentList.add(finalRoom)
                }
                _roomsList.value = currentList
                updateRoomStats()

                sessionManager.saveRegisteredRooms(listOf(finalRoom), effectiveKosName)

                val newProfile = curProfile.copy(
                    id = authUser.uid,
                    phone = cleanPhone,
                    currentKosName = effectiveKosName,
                    currentRoomName = finalRoom.name
                )
                sessionManager.saveSession(newProfile)
                val resolvedPropertyId = resolvedMeta.propertyId.ifBlank { finalRoom.propertyId }
                try {
                    firestore.collection("users").document(authUser.uid).update(
                        mapOf(
                            "currentKosName" to effectiveKosName,
                            "currentRoomName" to finalRoom.name,
                            "tenantPropertyId" to resolvedPropertyId,
                            "tenantRoomId" to finalRoom.id,
                            "tenantRoomCode" to cleanCode,
                            "tenantOwnerId" to resolvedMeta.ownerId,
                            "tenantKosAddress" to resolvedMeta.kosAddress,
                            "tenantKosImageUrl" to resolvedMeta.kosImageUrl,
                            "tenantKosType" to resolvedMeta.kosType,
                            "tenantRentPriceIdr" to finalRoom.priceMonthlyIdr,
                            "tenantSessionDetached" to false
                        )
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {}
                sessionManager.setTenantConnected(
                    connected = true,
                    kosName = effectiveKosName,
                    roomName = finalRoom.name,
                    roomCode = cleanCode,
                    phone = cleanPhone,
                    propertyId = resolvedPropertyId,
                    ownerId = resolvedMeta.ownerId,
                    roomId = finalRoom.id,
                    kosAddress = resolvedMeta.kosAddress,
                    kosImageUrl = resolvedMeta.kosImageUrl,
                    kosType = resolvedMeta.kosType,
                    rentPriceIdr = finalRoom.priceMonthlyIdr
                )
                sessionManager.setLastAppMode(AppMode.TENANT)
                loadTenantData(authUser.uid)

                onSuccess(finalRoom, effectiveKosName)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val errText = e.message.orEmpty()
                if (errText.contains("sudah digunakan", ignoreCase = true) ||
                    errText.contains("tidak ditemukan", ignoreCase = true)
                ) {
                    sessionManager.recordActionAttempt(ACTION_ROOM_CODE, maxAttempts = 5, windowMillis = 5 * 60_000L)
                    onError(errText)
                } else {
                    Log.e(TAG, "Error connecting tenant: ${e.message}", e)
                    onError("Gagal menghubungkan kamar: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}")
                }
            }
        }
    }

    fun getOccupiedCountForProperty(kos: KosUiModel): Int {
        val propRooms = _roomsList.value.filter { it.propertyId == kos.id }
        return if (propRooms.isNotEmpty()) {
            propRooms.count { it.status.equals("Terisi", ignoreCase = true) }
        } else {
            (kos.totalRooms - kos.availableRooms).coerceAtLeast(0)
        }
    }

    private fun updateRoomStats() {
        val list = _roomsList.value
        val currentFeatured = _featuredProperty.value
        val featuredId = currentFeatured.id

        val matchingRooms = if (featuredId.isNotBlank()) list.filter { it.propertyId == featuredId } else emptyList()
        val featuredAvailable = if (matchingRooms.isNotEmpty()) {
            matchingRooms.count { it.status.equals("Tersedia", true) }
        } else {
            currentFeatured.availableRooms
        }
        val featuredTotal = if (matchingRooms.isNotEmpty()) matchingRooms.size else currentFeatured.totalRooms

        // KPI Dashboard menghitung seluruh kamar terisi & tersedia secara eksplisit (tidak menganggap "Perbaikan" sebagai "Terisi")
        _availableRooms.value = list.count { it.status.equals("Tersedia", true) }
        _occupiedRooms.value = list.count { it.status.equals("Terisi", true) }

        if (featuredId.isNotBlank()) {
            _featuredProperty.value = currentFeatured.copy(
                availableRooms = featuredAvailable,
                totalRooms = featuredTotal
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
            val nowMs = System.currentTimeMillis()
            val newStatus = when (decision.lowercase()) {
                "setujui" -> "Lunas"
                "tolak" -> "Ditolak"
                else -> "Menunggu"
            }

            try {
                firestore.collection("invoices").document(invoiceId).update(
                    mapOf(
                        "status" to newStatus,
                        "rejectionReason" to (rejectionReason ?: ""),
                        "updatedAt" to nowMs
                    )
                ).await()
                Log.i(TAG, "Keputusan tagihan $invoiceId -> $newStatus sukses disinkronkan ke Firestore!")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Sinkronisasi keputusan tagihan: ${e.message}")
            }

            val current = _invoicesList.value.toMutableList()
            val index = current.indexOfFirst { it.id == invoiceId }
            if (index != -1) {
                val existing = current[index]
                val updated = existing.copy(
                    status = newStatus,
                    rejectionReason = rejectionReason,
                    updatedAt = nowMs
                )
                current[index] = updated
                if (ownerSourceInvoices.containsKey(invoiceId)) {
                    ownerSourceInvoices = ownerSourceInvoices + (invoiceId to updated)
                }
                if (propSourceInvoices.containsKey(invoiceId)) {
                    propSourceInvoices = propSourceInvoices + (invoiceId to updated)
                }
                _invoicesList.value = current
                _overdueInvoices.value = RoomStatusUtils.countPendingInvoices(current.map { it.status })

                // Sinkronisasi status jika ini adalah invoice penghuni yang sedang aktif
                val curTenant = _tenantCurrentInvoice.value
                if (curTenant?.id == invoiceId ||
                    (curTenant != null && curTenant.tenantUid.isNotBlank() && curTenant.tenantUid == existing.tenantUid) ||
                    curTenant?.tenantName.equals(existing.tenantName, ignoreCase = true)
                ) {
                    _tenantCurrentInvoice.value = updated
                    _tenantBillStatus.value = RoomStatusUtils.toTenantBillStatusLabel(newStatus)
                }
            }
            onSuccess(newStatus)
        }
    }

    /**
     * Membuat tagihan sewa baru dari sisi Pemilik Kos untuk kamar yang sedang ditempati penghuni.
     * Dokumen disimpan ke Firestore (/invoices/{invoiceId}) dengan status "Belum dibayar"
     * sehingga langsung muncul secara real-time di dashboard & menu Tagihan Saya penghuni.
     */
    fun createOwnerInvoice(
        room: OwnerRoomItem,
        amountIdr: Int,
        period: String,
        dueDate: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val ownerId = firebaseAuth.currentUser?.uid ?: activeObservedUid.orEmpty()
            if (ownerId.isBlank()) {
                onError("Sesi pemilik kos tidak ditemukan. Silakan masuk kembali.")
                return@launch
            }
            if (!RoomStatusUtils.isOccupied(room.status) || room.tenantName.isNullOrBlank()) {
                onError("Pilih kamar yang sedang terisi oleh penghuni aktif.")
                return@launch
            }
            if (amountIdr < 10_000) {
                onError("Nominal tagihan minimal Rp 10.000.")
                return@launch
            }
            val cleanPeriod = period.trim()
            if (cleanPeriod.isBlank()) {
                onError("Periode tagihan wajib diisi.")
                return@launch
            }
            val cleanDueDate = dueDate.trim().ifBlank { "-" }

            val duplicateOpen = _invoicesList.value.any { inv ->
                inv.roomId == room.id &&
                    inv.period.equals(cleanPeriod, ignoreCase = true) &&
                    !inv.status.equals(RoomStatusUtils.INVOICE_REJECTED, ignoreCase = true)
            }
            if (duplicateOpen) {
                onError("Tagihan periode $cleanPeriod untuk ${room.name} sudah tersedia.")
                return@launch
            }

            try {
                var resolvedTenantUid = room.tenantUid.trim()
                var resolvedTenantName = room.tenantName.trim()
                var resolvedTenantPhone = room.tenantPhone.orEmpty().trim()
                var resolvedTenantAvatar = TenantAvatarUtils.normalizeRemoteAvatarUrl(room.tenantAvatarUrl)

                if (resolvedTenantUid.isBlank() && room.propertyId.isNotBlank() && room.id.isNotBlank()) {
                    try {
                        val roomDoc = firestore.collection("properties").document(room.propertyId)
                            .collection("rooms").document(room.id)
                            .get()
                            .await()
                        resolvedTenantUid = roomDoc.getString("tenantUid").orEmpty().trim()
                        if (resolvedTenantName.isBlank()) {
                            resolvedTenantName = roomDoc.getString("tenantName").orEmpty().trim()
                        }
                        if (resolvedTenantPhone.isBlank()) {
                            resolvedTenantPhone = roomDoc.getString("tenantPhone").orEmpty().trim()
                        }
                        if (resolvedTenantAvatar == null) {
                            resolvedTenantAvatar = TenantAvatarUtils.normalizeRemoteAvatarUrl(
                                roomDoc.getString("tenantAvatarUrl")
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {}
                }

                if (resolvedTenantUid.isBlank() && room.roomCode.isNotBlank()) {
                    try {
                        val codeDoc = firestore.collection("room_codes")
                            .document(room.roomCode.trim())
                            .get()
                            .await()
                        if (codeDoc.exists()) {
                            resolvedTenantUid = codeDoc.getString("tenantUid").orEmpty().trim()
                            if (resolvedTenantPhone.isBlank()) {
                                resolvedTenantPhone = codeDoc.getString("tenantPhone").orEmpty().trim()
                            }
                            if (resolvedTenantAvatar == null) {
                                resolvedTenantAvatar = TenantAvatarUtils.normalizeRemoteAvatarUrl(
                                    codeDoc.getString("tenantAvatarUrl")
                                )
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {}
                }

                if (resolvedTenantUid.isBlank()) {
                    onError("Penghuni kamar ini belum terhubung ke akun aplikasi. Pastikan penghuni masuk menggunakan kode kamar.")
                    return@launch
                }

                val prop = _ownerProperties.value.find { it.id == room.propertyId }
                val kosName = prop?.name?.ifBlank { room.kosName }
                    ?: room.kosName.ifBlank { "Properti Kos" }
                val kosAddress = prop?.address.orEmpty()
                val kosImageUrl = prop?.imageUrl.orEmpty()
                val roomInfo = "$kosName - ${room.name}"

                val regData = sessionManager.getOwnerRegistration() ?: _registrationData.value
                val paymentMethod = regData.bankName.ifBlank { "Transfer Bank" }
                val bankAccountNo = regData.bankAccountNumber
                val bankAccountTargetName = regData.bankAccountName.ifBlank { kosName }

                val nowMs = System.currentTimeMillis()
                val roomSuffix = room.id.takeLast(4).ifBlank { "room" }
                val invoiceId = "inv-$nowMs-$roomSuffix"

                val newInvoice = OwnerInvoiceItem(
                    id = invoiceId,
                    tenantName = resolvedTenantName,
                    roomInfo = roomInfo,
                    amountIdr = amountIdr,
                    period = cleanPeriod,
                    status = RoomStatusUtils.INVOICE_UNPAID,
                    dueDate = cleanDueDate,
                    hasProof = false,
                    proofImageUrl = null,
                    paymentMethod = paymentMethod,
                    bankAccountNumber = bankAccountNo,
                    bankAccountTargetName = bankAccountTargetName,
                    paymentDate = "",
                    rejectionReason = null,
                    tenantPhone = resolvedTenantPhone,
                    chatId = resolvedTenantUid,
                    propertyId = room.propertyId,
                    roomId = room.id,
                    tenantUid = resolvedTenantUid,
                    kosName = kosName,
                    kosAddress = kosAddress,
                    kosImageUrl = kosImageUrl,
                    tenantAvatarUrl = resolvedTenantAvatar,
                    updatedAt = nowMs
                )

                val invoicePayload = hashMapOf(
                    "id" to newInvoice.id,
                    "ownerId" to ownerId,
                    "tenantName" to newInvoice.tenantName,
                    "roomInfo" to newInvoice.roomInfo,
                    "amountIdr" to newInvoice.amountIdr,
                    "period" to newInvoice.period,
                    "status" to newInvoice.status,
                    "dueDate" to newInvoice.dueDate,
                    "hasProof" to false,
                    "proofImageUrl" to "",
                    "paymentMethod" to newInvoice.paymentMethod,
                    "bankAccountNumber" to newInvoice.bankAccountNumber,
                    "bankAccountTargetName" to newInvoice.bankAccountTargetName,
                    "paymentDate" to "",
                    "rejectionReason" to "",
                    "tenantPhone" to newInvoice.tenantPhone,
                    "chatId" to newInvoice.chatId,
                    "propertyId" to newInvoice.propertyId,
                    "roomId" to newInvoice.roomId,
                    "tenantUid" to newInvoice.tenantUid,
                    "kosName" to newInvoice.kosName,
                    "kosAddress" to newInvoice.kosAddress,
                    "kosImageUrl" to newInvoice.kosImageUrl,
                    "tenantAvatarUrl" to (newInvoice.tenantAvatarUrl ?: ""),
                    "updatedAt" to nowMs
                )

                firestore.collection("invoices").document(invoiceId).set(invoicePayload).await()

                ownerSourceInvoices = ownerSourceInvoices + (invoiceId to newInvoice)
                publishMergedOwnerInvoices()

                if (resolvedTenantUid == firebaseAuth.currentUser?.uid) {
                    applyTenantInvoices(
                        items = (listOf(newInvoice) + _tenantInvoicesList.value.filterNot { it.id == invoiceId }),
                        activePropertyId = sessionManager.getTenantHousingContext().propertyId,
                        activeRoomId = sessionManager.getTenantHousingContext().roomId
                    )
                }

                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gagal membuat tagihan baru: ${e.message}")
                onError(e.message ?: "Gagal menyimpan tagihan baru ke server.")
            }
        }
    }

    /**
     * Mengirimkan konfirmasi dan bukti pembayaran dari sisi Penghuni Kos.
     * Mengkorelasikan status ke Firestore & daftar invoice Pemilik Kos.
     */
    fun submitTenantPayment(
        paymentOption: TenantPaymentOption,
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
                if (tenantUid.isNullOrBlank()) {
                    _isPaymentSubmitting.value = false
                    onError("Sesi login Firebase tidak ditemukan. Silakan masuk terlebih dahulu.")
                    return@launch
                }
                val tenantName = profile?.fullName?.ifBlank { "Penghuni" } ?: "Penghuni"
                val tenantPhone = housing.tenantPhone.ifBlank { profile?.phone.orEmpty() }
                val kosName = housing.kosName.ifBlank { profile?.currentKosName.orEmpty() }.ifBlank { "Hunian Kos" }
                val roomName = housing.roomName.ifBlank { profile?.currentRoomName.orEmpty() }.ifBlank { "-" }
                val roomInfo = "$kosName - $roomName"
                var propId = housing.propertyId
                var roomId = housing.roomId
                var ownerId = housing.ownerId

                var rentAmount = _tenantCurrentInvoice.value?.amountIdr?.takeIf { it > 0 }
                    ?: housing.rentPriceIdr.takeIf { it > 0 }
                    ?: 0
                if ((propId.isBlank() || roomId.isBlank() || ownerId.isBlank() || rentAmount <= 0) && housing.roomCode.isNotBlank()) {
                    try {
                        val codeDoc = firestore.collection("room_codes")
                            .document(housing.roomCode.trim())
                            .get()
                            .await()
                        if (codeDoc.exists()) {
                            if (propId.isBlank()) propId = codeDoc.getString("propertyId").orEmpty()
                            if (roomId.isBlank()) roomId = codeDoc.getString("roomId").orEmpty()
                            if (ownerId.isBlank()) ownerId = codeDoc.getString("ownerId").orEmpty()
                            if (rentAmount <= 0) {
                                rentAmount = (codeDoc.getLong("priceMonthlyIdr") ?: 0L).toInt()
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {}
                }
                if (rentAmount <= 0 && propId.isNotBlank() && roomId.isNotBlank()) {
                    try {
                        val rDoc = firestore.collection("properties").document(propId)
                            .collection("rooms").document(roomId).get().await()
                        rentAmount = (rDoc.getLong("priceMonthlyIdr") ?: 0L).toInt()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {}
                }
                if ((ownerId.isBlank() || rentAmount <= 0) && propId.isNotBlank()) {
                    try {
                        val pDoc = firestore.collection("properties").document(propId).get().await()
                        if (ownerId.isBlank()) ownerId = pDoc.getString("ownerId").orEmpty()
                        if (rentAmount <= 0) {
                            rentAmount = (pDoc.getLong("priceMonthlyIdr") ?: 0L).toInt()
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {}
                }

                if (ownerId.isBlank()) {
                    _isPaymentSubmitting.value = false
                    onError("Data pemilik kos tidak ditemukan. Hubungkan ulang kode kamar Anda terlebih dahulu.")
                    return@launch
                }

                // 1. Unggah bukti pembayaran jika ada foto yang dipilih
                val uploadedUrl = if (proofUri != null) {
                    try {
                        val result = ImageUploadHelper.uploadPaymentProof(context, proofUri)
                        result.ifBlank { null }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Gagal upload gambar bukti pembayaran via helper: ${e.message}")
                        null
                    }
                } else null

                val nowDate = java.util.Date()
                val nowMs = nowDate.time
                val localeId = java.util.Locale("id", "ID")
                val paymentDateStr = java.text.SimpleDateFormat("d MMM yyyy • HH:mm 'WIB'", localeId).format(nowDate)
                val currentMonthPeriod = java.text.SimpleDateFormat("MMMM yyyy", localeId).format(nowDate)

                val existingOpenInvoice = _tenantCurrentInvoice.value?.takeIf {
                    !it.status.equals(RoomStatusUtils.INVOICE_PAID, ignoreCase = true)
                }
                val invoiceId = RoomStatusUtils.selectActiveTenantInvoiceId(
                    currentInvoiceId = _tenantCurrentInvoice.value?.id,
                    currentStatus = _tenantCurrentInvoice.value?.status,
                    generatedId = "inv-$nowMs-${tenantUid.takeLast(4)}"
                )
                val invoicePeriod = existingOpenInvoice?.period?.takeIf { it.isNotBlank() && it != "-" }
                    ?: currentMonthPeriod
                val invoiceDueDate = existingOpenInvoice?.dueDate?.takeIf { it.isNotBlank() } ?: "-"

                val resolvedPaymentInfo = _tenantHousingDetails.value.resolvePaymentInfo().let { detailInfo ->
                    if (detailInfo.accountNumber.isNotBlank() && detailInfo.qrisImageUrl.isNotBlank()) {
                        detailInfo
                    } else {
                        val fallbackReg = if (ownerId == firebaseAuth.currentUser?.uid) {
                            sessionManager.getOwnerRegistration() ?: _registrationData.value
                        } else null
                        PaymentMethodUtils.resolvePaymentInfo(
                            propBankName = detailInfo.bankName,
                            propAccountNumber = detailInfo.accountNumber,
                            propAccountHolder = detailInfo.accountHolder,
                            propQrisName = detailInfo.qrisName,
                            propQrisUrl = detailInfo.qrisImageUrl,
                            ownerBankName = fallbackReg?.bankName.orEmpty(),
                            ownerAccountNumber = fallbackReg?.bankAccountNumber.orEmpty(),
                            ownerAccountHolder = fallbackReg?.bankAccountName.orEmpty(),
                            ownerQrisName = fallbackReg?.qrisName.orEmpty(),
                            ownerQrisUrl = fallbackReg?.qrisImageUrl.orEmpty(),
                            invoicePaymentMethod = existingOpenInvoice?.paymentMethod.orEmpty(),
                            invoiceBankAccount = existingOpenInvoice?.bankAccountNumber.orEmpty(),
                            invoiceAccountHolder = existingOpenInvoice?.bankAccountTargetName.orEmpty(),
                            fallbackOwnerName = _tenantHousingDetails.value.ownerName.ifBlank { kosName }
                        )
                    }
                }
                val finalMethodLabel = PaymentMethodUtils.formatInvoiceMethodLabel(paymentOption, resolvedPaymentInfo)
                val targetBankNo = PaymentMethodUtils.resolveInvoiceAccountNumber(paymentOption, resolvedPaymentInfo)
                val targetAccName = PaymentMethodUtils.resolveInvoiceTargetName(paymentOption, resolvedPaymentInfo, kosName)

                val submittedInvoice = OwnerInvoiceItem(
                    id = invoiceId,
                    tenantName = tenantName,
                    roomInfo = roomInfo,
                    amountIdr = rentAmount,
                    period = invoicePeriod,
                    status = RoomStatusUtils.INVOICE_WAITING,
                    dueDate = invoiceDueDate,
                    hasProof = uploadedUrl != null,
                    proofImageUrl = uploadedUrl,
                    paymentMethod = finalMethodLabel,
                    bankAccountNumber = targetBankNo,
                    bankAccountTargetName = targetAccName,
                    paymentDate = paymentDateStr,
                    rejectionReason = null,
                    tenantPhone = tenantPhone,
                    chatId = tenantUid,
                    propertyId = propId,
                    roomId = roomId,
                    tenantUid = tenantUid,
                    kosName = kosName,
                    kosAddress = housing.kosAddress,
                    kosImageUrl = housing.kosImageUrl,
                    tenantAvatarUrl = TenantAvatarUtils.normalizeRemoteAvatarUrl(profile?.avatarUrl),
                    updatedAt = nowMs
                )

                // 2. Simpan invoice ke Cloud Firestore
                val invoicePayload = hashMapOf(
                    "id" to submittedInvoice.id,
                    "ownerId" to ownerId,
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
                    "kosImageUrl" to submittedInvoice.kosImageUrl,
                    "tenantAvatarUrl" to (submittedInvoice.tenantAvatarUrl ?: ""),
                    "updatedAt" to nowMs
                )
                firestore.collection("invoices").document(invoiceId).set(invoicePayload).await()
                Log.i(TAG, "Invoice $invoiceId berhasil disinkronkan ke Firestore untuk owner $ownerId!")

                // 3. Sinkronkan ke daftar invoice Pemilik & Penghuni
                if (ownerId == firebaseAuth.currentUser?.uid) {
                    ownerSourceInvoices = ownerSourceInvoices + (invoiceId to submittedInvoice)
                    publishMergedOwnerInvoices()
                } else {
                    val currentInvoices = _invoicesList.value.toMutableList()
                    val idx = currentInvoices.indexOfFirst { it.id == invoiceId }
                    if (idx != -1) {
                        currentInvoices[idx] = submittedInvoice
                    } else {
                        currentInvoices.add(0, submittedInvoice)
                    }
                    _invoicesList.value = currentInvoices
                    _overdueInvoices.value = RoomStatusUtils.countPendingInvoices(currentInvoices.map { it.status })
                }

                val updatedTenantInvoices = listOf(submittedInvoice) +
                    _tenantInvoicesList.value.filterNot { it.id == invoiceId }
                _tenantInvoicesList.value = updatedTenantInvoices
                _tenantCurrentInvoice.value = submittedInvoice
                _tenantBillStatus.value = RoomStatusUtils.toTenantBillStatusLabel(submittedInvoice.status)

                _isPaymentSubmitting.value = false
                onSuccess()
            } catch (e: CancellationException) {
                throw e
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
                    resolvedOwnerId = codeDoc.getString("ownerId")?.takeIf { it.isNotBlank() } ?: resolvedOwnerId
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
                    tenantAvatarUrl = TenantAvatarUtils.normalizeRemoteAvatarUrl(profile?.avatarUrl),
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
                    "tenantAvatarUrl" to (complaintItem.tenantAvatarUrl ?: ""),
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
            tenantAvatarUrl = getString("tenantAvatarUrl")?.ifBlank { null },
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
        tenantRoomListener?.remove()
        ownerInvoicesByOwnerListener?.remove()
        tenantInvoicesListener?.remove()
        clearOwnerRoomListeners()
        super.onCleared()
    }
}
