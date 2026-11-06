package com.kosin.app.presentation.owner

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.data.local.AppMode
import com.kosin.app.data.local.SessionManager
import com.kosin.app.data.model.UserProfile
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.repository.PropertyRepository
import com.kosin.app.presentation.owner.model.OwnerRegistrationData
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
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
    val facilities: List<String> = listOf("Wi-Fi", "Lemari", "AC", "Kamar mandi dalam", "Kasur")
)

data class OwnerInvoiceItem(
    val id: String,
    val tenantName: String,
    val roomInfo: String,
    val amountIdr: Int,
    val period: String,
    val status: String, // "Belum dibayar", "Menunggu", "Lunas"
    val dueDate: String = "10 Nov 2026",
    val hasProof: Boolean = false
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

enum class ActivityType {
    PAYMENT_RECEIVED,
    ROOM_ADDED,
    APPLICATION_APPROVED
}

@HiltViewModel
class OwnerViewModel @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val propertyRepository: PropertyRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    companion object {
        private const val TAG = "OwnerViewModel"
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
    private val _totalProperties = MutableStateFlow(2)
    val totalProperties: StateFlow<Int> = _totalProperties.asStateFlow()

    private val _availableRooms = MutableStateFlow(3)
    val availableRooms: StateFlow<Int> = _availableRooms.asStateFlow()

    private val _occupiedRooms = MutableStateFlow(8)
    val occupiedRooms: StateFlow<Int> = _occupiedRooms.asStateFlow()

    private val _overdueInvoices = MutableStateFlow(5)
    val overdueInvoices: StateFlow<Int> = _overdueInvoices.asStateFlow()

    private val _featuredProperty = MutableStateFlow(
        KosUiModel(
            id = "kos-putra-mandiri",
            name = "Kos Putra Mandiri",
            propertyType = "putra",
            district = "Taman",
            address = "Jl. Anggrek No. 12, Madiun",
            latitude = -7.6298,
            longitude = 111.5239,
            priceIdr = 650000,
            imageUrl = "file:///android_asset/kos_putra_madiun_jaya.png",
            rating = 4.8f,
            availableRooms = 3,
            totalRooms = 12,
            facilities = listOf("Wi-Fi", "Parkir", "AC", "Kamar Mandi Dalam")
        )
    )
    val featuredProperty: StateFlow<KosUiModel> = _featuredProperty.asStateFlow()

    // Daftar Properti Kos Pemilik (Image #13)
    private val _ownerProperties = MutableStateFlow(
        listOf(
            KosUiModel(
                id = "kos-putra-mandiri",
                name = "Kos Putra Mandiri",
                propertyType = "putra",
                district = "Taman",
                address = "Jl. Anggrek No. 12, Madiun",
                latitude = -7.6298,
                longitude = 111.5239,
                priceIdr = 650000,
                imageUrl = "file:///android_asset/kos_putra_madiun_jaya.png",
                rating = 4.8f,
                availableRooms = 3,
                totalRooms = 12,
                facilities = listOf("Wi-Fi", "Parkir", "AC", "Kamar Mandi Dalam")
            ),
            KosUiModel(
                id = "kos-melati-indah",
                name = "Kos Melati Indah",
                propertyType = "putri",
                district = "Taman",
                address = "Jl. Anggrek No. 12, Madiun",
                latitude = -7.6320,
                longitude = 111.5260,
                priceIdr = 700000,
                imageUrl = "file:///android_asset/kos_melati_indah.png",
                rating = 4.9f,
                availableRooms = 3,
                totalRooms = 10,
                facilities = listOf("Wi-Fi", "Parkir", "AC", "Dapur")
            )
        )
    )
    val ownerProperties: StateFlow<List<KosUiModel>> = _ownerProperties.asStateFlow()

    // Daftar Kamar Kos (Image #15, #16, #18)
    private val _roomsList = MutableStateFlow(
        listOf(
            OwnerRoomItem(
                id = "room-01",
                name = "Kamar 01",
                priceMonthlyIdr = 750000,
                status = "Tersedia",
                facilities = listOf("Wi-Fi", "Lemari", "AC", "Kamar mandi dalam", "Kasur")
            ),
            OwnerRoomItem(
                id = "room-02",
                name = "Kamar 02",
                priceMonthlyIdr = 750000,
                status = "Terisi",
                facilities = listOf("Wi-Fi", "Lemari", "AC", "Kamar mandi dalam", "Kasur")
            ),
            OwnerRoomItem(
                id = "room-03",
                name = "Kamar 03",
                priceMonthlyIdr = 750000,
                status = "Perbaikan",
                facilities = listOf("Wi-Fi", "Lemari", "AC", "Kamar mandi dalam", "Kasur")
            ),
            OwnerRoomItem(id = "room-04", name = "Kamar 04", priceMonthlyIdr = 750000, status = "Terisi"),
            OwnerRoomItem(id = "room-05", name = "Kamar 05", priceMonthlyIdr = 750000, status = "Terisi"),
            OwnerRoomItem(id = "room-06", name = "Kamar 06", priceMonthlyIdr = 750000, status = "Terisi"),
            OwnerRoomItem(id = "room-07", name = "Kamar 07", priceMonthlyIdr = 750000, status = "Terisi"),
            OwnerRoomItem(id = "room-08", name = "Kamar 08", priceMonthlyIdr = 750000, status = "Terisi"),
            OwnerRoomItem(id = "room-09", name = "Kamar 09", priceMonthlyIdr = 750000, status = "Terisi"),
            OwnerRoomItem(id = "room-10", name = "Kamar 10", priceMonthlyIdr = 750000, status = "Terisi"),
            OwnerRoomItem(id = "room-11", name = "Kamar 11", priceMonthlyIdr = 750000, status = "Tersedia"),
            OwnerRoomItem(id = "room-12", name = "Kamar 12", priceMonthlyIdr = 750000, status = "Tersedia")
        )
    )
    val roomsList: StateFlow<List<OwnerRoomItem>> = _roomsList.asStateFlow()

    // Daftar Tagihan Sewa (Image #19)
    private val _invoicesList = MutableStateFlow(
        listOf(
            OwnerInvoiceItem(
                id = "inv-01",
                tenantName = "Rina Putri",
                roomInfo = "Kos Putri Mandiri - Kamar 03",
                amountIdr = 750000,
                period = "November 2026",
                status = "Belum dibayar",
                dueDate = "10 Nov 2026"
            ),
            OwnerInvoiceItem(
                id = "inv-02",
                tenantName = "Naufal Rizqi",
                roomInfo = "Kos Putra Mandiri - Kamar 02",
                amountIdr = 650000,
                period = "November 2026",
                status = "Menunggu",
                dueDate = "08 Nov 2026",
                hasProof = true
            ),
            OwnerInvoiceItem(
                id = "inv-03",
                tenantName = "Seto Rawon Josjiez",
                roomInfo = "Kos Putra Mandiri - Kamar 04",
                amountIdr = 750000,
                period = "November 2026",
                status = "Menunggu",
                dueDate = "09 Nov 2026",
                hasProof = true
            ),
            OwnerInvoiceItem(
                id = "inv-04",
                tenantName = "Iqbal",
                roomInfo = "Kos Putra Mandiri - Kamar A3",
                amountIdr = 650000,
                period = "November 2026",
                status = "Menunggu",
                dueDate = "05 Nov 2026",
                hasProof = true
            ),
            OwnerInvoiceItem(
                id = "inv-05",
                tenantName = "Ahmad Fajar",
                roomInfo = "Kos Putra Mandiri - Kamar 05",
                amountIdr = 750000,
                period = "November 2026",
                status = "Belum dibayar",
                dueDate = "12 Nov 2026"
            ),
            OwnerInvoiceItem(
                id = "inv-06",
                tenantName = "Dedi Prasetyo",
                roomInfo = "Kos Putra Mandiri - Kamar 06",
                amountIdr = 750000,
                period = "November 2026",
                status = "Belum dibayar",
                dueDate = "15 Nov 2026"
            ),
            OwnerInvoiceItem(
                id = "inv-07",
                tenantName = "Bagas Saputra",
                roomInfo = "Kos Putra Mandiri - Kamar 07",
                amountIdr = 750000,
                period = "November 2026",
                status = "Belum dibayar",
                dueDate = "15 Nov 2026"
            ),
            OwnerInvoiceItem(
                id = "inv-08",
                tenantName = "Cahyo Utomo",
                roomInfo = "Kos Putra Mandiri - Kamar 08",
                amountIdr = 750000,
                period = "November 2026",
                status = "Belum dibayar",
                dueDate = "18 Nov 2026"
            )
        )
    )
    val invoicesList: StateFlow<List<OwnerInvoiceItem>> = _invoicesList.asStateFlow()

    // Percakapan Chat Pemilik Kos (Image #11)
    private val _chatConversations = MutableStateFlow(
        listOf(
            ChatConversationItem(
                id = "naufal",
                name = "Naufal",
                roomTag = "Kamar A2",
                lastMessage = "Baik pak Hadi terimakasih. Apakah untuk...",
                time = "09:28",
                unreadCount = 1,
                isOnline = true,
                phoneNumber = "082133064172"
            ),
            ChatConversationItem(
                id = "seto",
                name = "Seto Rawon Josjiez",
                roomTag = "Kamar A4",
                lastMessage = "siap ndannn",
                time = "14:27",
                unreadCount = 1,
                isOnline = true,
                phoneNumber = "081234567890"
            ),
            ChatConversationItem(
                id = "iqbal",
                name = "Iqbal",
                roomTag = "Kamar A3",
                lastMessage = "Baik Pak, ini saya lagi keluar sebentar, tapi...",
                time = "14:27",
                unreadCount = 1,
                isOnline = true,
                phoneNumber = "085732110099"
            ),
            ChatConversationItem(
                id = "cs",
                name = "Kos Madiun Care",
                roomTag = "Resmi",
                isOfficial = true,
                lastMessage = "Pembayaran tagihan sewa bulan Maret te...",
                time = "20 Okt",
                unreadCount = 0,
                isOnline = false,
                phoneNumber = "087757771142"
            )
        )
    )
    val chatConversations: StateFlow<List<ChatConversationItem>> = _chatConversations.asStateFlow()

    // Map riwayat pesan percakapan untuk tiap kamar (Image #12)
    private val _chatMessagesMap = MutableStateFlow(
        mapOf(
            "iqbal" to listOf(
                MessageBubbleItem(
                    id = "msg-iqbal-1",
                    senderName = "Iqbal",
                    senderRole = "Penghuni",
                    text = "Permisi Pak, mau menginfokan lampu di kamar A3 mati. Kira-kira kapan bisa dibantu perbaiki atau diganti ya, Pak? Terima kasih.",
                    time = "14:22",
                    isOutgoing = false
                ),
                MessageBubbleItem(
                    id = "msg-iqbal-2",
                    senderName = "Pemilik",
                    text = "Iya, baik. Tunggu sebentar ya, nanti sore/ sekitar jam 16.00 saya mampir ke kamar untuk bantu ganti lampunya. Lagi ada orang di kamar ?",
                    time = "14:25",
                    isOutgoing = true,
                    isRead = true
                ),
                MessageBubbleItem(
                    id = "msg-iqbal-3",
                    senderName = "Iqbal",
                    senderRole = "Penghuni",
                    text = "Baik Pak, ini saya lagi keluar sebentar, tapi jam segitu sudah balik ke kos kok. Nanti kabari saja kalau sudah mau ke kamar ya Pak. Terima kasih",
                    time = "14:27",
                    isOutgoing = false
                )
            ),
            "naufal" to listOf(
                MessageBubbleItem(
                    id = "msg-naufal-1",
                    senderName = "Naufal",
                    senderRole = "Penghuni",
                    text = "Selamat pagi Pak Hadi, saya mau konfirmasi untuk perpanjangan sewa Kamar A2 bulan depan.",
                    time = "09:20",
                    isOutgoing = false
                ),
                MessageBubbleItem(
                    id = "msg-naufal-2",
                    senderName = "Pemilik",
                    text = "Pagi Mas Naufal, siap bisa ditransfer seperti biasa ke rekening BCA ya Mas. Nanti bukti transfernya dikirim di sini.",
                    time = "09:25",
                    isOutgoing = true,
                    isRead = true
                ),
                MessageBubbleItem(
                    id = "msg-naufal-3",
                    senderName = "Naufal",
                    senderRole = "Penghuni",
                    text = "Baik pak Hadi terimakasih. Apakah untuk password WiFi kos lantai 1 ada pembaruan?",
                    time = "09:28",
                    isOutgoing = false
                )
            ),
            "seto" to listOf(
                MessageBubbleItem(
                    id = "msg-seto-1",
                    senderName = "Pemilik",
                    text = "Mas Seto, nanti malam pintu gerbang depan digembok jam 23.00 ya, kunci cadangan tetap di pos.",
                    time = "14:20",
                    isOutgoing = true,
                    isRead = true
                ),
                MessageBubbleItem(
                    id = "msg-seto-2",
                    senderName = "Seto Rawon Josjiez",
                    senderRole = "Penghuni",
                    text = "siap ndannn",
                    time = "14:27",
                    isOutgoing = false
                )
            ),
            "cs" to listOf(
                MessageBubbleItem(
                    id = "msg-cs-1",
                    senderName = "Kos Madiun Care",
                    senderRole = "Official",
                    text = "Halo Mitra Pemilik Kos KOSIN! Pemberitahuan pemeliharaan sistem verifikasi sewa otomatis Kota Madiun telah selesai.",
                    time = "20 Okt",
                    isOutgoing = false
                )
            )
        )
    )
    val chatMessagesMap: StateFlow<Map<String, List<MessageBubbleItem>>> = _chatMessagesMap.asStateFlow()

    val activities = listOf(
        OwnerActivityItem(
            title = "Pembayaran diterima",
            time = "Hari ini, 15.25",
            type = ActivityType.PAYMENT_RECEIVED
        ),
        OwnerActivityItem(
            title = "Kamar baru ditambahkan",
            time = "Hari ini, 17.05",
            type = ActivityType.ROOM_ADDED
        ),
        OwnerActivityItem(
            title = "Pengajuan pemilik disetujui",
            time = "2 Hari yang lalu",
            type = ActivityType.APPLICATION_APPROVED
        )
    )

    val lastAppMode = sessionManager.lastAppMode

    init {
        // Pulihkan data formulir pemilik kos dari penyimpanan lokal persisten dan muat properti dari Supabase jika berstatus pemilik
        viewModelScope.launch {
            val isOwner = sessionManager.getIsOwner()
            val savedOwnerData = sessionManager.getOwnerRegistration()
            if (isOwner && savedOwnerData != null) {
                val fixedType = when {
                    savedOwnerData.kosName.contains("Putra", ignoreCase = true) -> "Putra"
                    savedOwnerData.kosName.contains("Putri", ignoreCase = true) -> "Putri"
                    savedOwnerData.propertyType.equals("campur", ignoreCase = true) -> "Putra"
                    else -> savedOwnerData.propertyType
                }
                _registrationData.value = savedOwnerData.copy(
                    propertyType = fixedType,
                    totalRooms = _roomsList.value.size
                )
            }

            val profile = sessionManager.userSession.firstOrNull()
            if (profile != null) {
                _registrationData.value = _registrationData.value.copy(
                    fullName = profile.fullName.ifBlank { _registrationData.value.fullName },
                    email = profile.email.ifBlank { _registrationData.value.email },
                    bankAccountName = profile.fullName.ifBlank { _registrationData.value.bankAccountName },
                    whatsapp = if (profile.phone.isNotBlank()) profile.phone else _registrationData.value.whatsapp
                )

                if (isOwner) {
                    try {
                        val remoteProps = propertyRepository.getOwnerProperties(profile.id)
                        if (remoteProps.isNotEmpty()) {
                            val fixedProps = remoteProps.map { prop ->
                                if (prop.name.contains("Putra", ignoreCase = true)) {
                                    prop.copy(
                                        propertyType = "putra",
                                        availableRooms = _roomsList.value.count { it.status.equals("Tersedia", true) },
                                        totalRooms = _roomsList.value.size
                                    )
                                } else {
                                    prop
                                }
                            }
                            _ownerProperties.value = fixedProps
                            _totalProperties.value = fixedProps.size
                            _featuredProperty.value = fixedProps.first()
                        } else if (savedOwnerData != null && savedOwnerData.kosName.isNotBlank()) {
                            val resolvedType = when {
                                savedOwnerData.kosName.contains("Putra", ignoreCase = true) -> "putra"
                                savedOwnerData.kosName.contains("Putri", ignoreCase = true) -> "putri"
                                savedOwnerData.propertyType.equals("campur", ignoreCase = true) -> "putra"
                                else -> savedOwnerData.propertyType.lowercase()
                            }
                            val availableCount = _roomsList.value.count { it.status.equals("Tersedia", true) }
                            val totalCount = _roomsList.value.size

                            val localKos = KosUiModel(
                                id = "kos-${savedOwnerData.kosName.lowercase().replace(" ", "-")}",
                                name = savedOwnerData.kosName,
                                propertyType = resolvedType,
                                district = "Taman",
                                address = savedOwnerData.kosAddress,
                                latitude = savedOwnerData.latitude,
                                longitude = savedOwnerData.longitude,
                                priceIdr = 650000,
                                imageUrl = "file:///android_asset/kos_putra_madiun_jaya.png",
                                rating = 4.9f,
                                availableRooms = availableCount,
                                totalRooms = totalCount,
                                facilities = savedOwnerData.facilities
                            )
                            _featuredProperty.value = localKos
                            _ownerProperties.value = listOf(localKos)
                            _totalProperties.value = 1
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Init load owner props: ${e.message}")
                    }
                } else {
                    _ownerProperties.value = emptyList()
                    _totalProperties.value = 0
                }
            } else if (isOwner && savedOwnerData != null && savedOwnerData.kosName.isNotBlank()) {
                val resolvedType = when {
                    savedOwnerData.kosName.contains("Putra", ignoreCase = true) -> "putra"
                    savedOwnerData.kosName.contains("Putri", ignoreCase = true) -> "putri"
                    savedOwnerData.propertyType.equals("campur", ignoreCase = true) -> "putra"
                    else -> savedOwnerData.propertyType.lowercase()
                }
                val availableCount = _roomsList.value.count { it.status.equals("Tersedia", true) }
                val totalCount = _roomsList.value.size

                val localKos = KosUiModel(
                    id = "kos-${savedOwnerData.kosName.lowercase().replace(" ", "-")}",
                    name = savedOwnerData.kosName,
                    propertyType = resolvedType,
                    district = "Taman",
                    address = savedOwnerData.kosAddress,
                    latitude = savedOwnerData.latitude,
                    longitude = savedOwnerData.longitude,
                    priceIdr = 650000,
                    imageUrl = "file:///android_asset/kos_putra_madiun_jaya.png",
                    rating = 4.9f,
                    availableRooms = availableCount,
                    totalRooms = totalCount,
                    facilities = savedOwnerData.facilities
                )
                _featuredProperty.value = localKos
                _ownerProperties.value = listOf(localKos)
                _totalProperties.value = 1
            } else {
                _ownerProperties.value = emptyList()
                _totalProperties.value = 0
            }

            // Selalu sinkronkan statistik kamar dengan daftar kamar yang riil
            updateRoomStats()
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
                val profile = sessionManager.userSession.firstOrNull()
                _registrationData.value = OwnerRegistrationData(
                    fullName = profile?.fullName?.ifBlank { "Kuswanto Hadi Wijaya" } ?: "Kuswanto Hadi Wijaya",
                    email = profile?.email ?: "",
                    whatsapp = profile?.phone?.ifBlank { "0800 1263 1284" } ?: "0800 1263 1284",
                    bankAccountName = profile?.fullName?.ifBlank { "Kuswanto Hadi Wijaya" } ?: "Kuswanto Hadi Wijaya"
                )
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

    fun logout(onSuccess: () -> Unit) {
        viewModelScope.launch {
            try {
                supabaseClient.auth.signOut()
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
        facilities: List<String>
    ) {
        _registrationData.value = _registrationData.value.copy(
            kosName = kosName,
            kosAddress = kosAddress,
            latitude = latitude,
            longitude = longitude,
            propertyType = propertyType,
            totalRooms = totalRooms,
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
                val currentUid = profile?.id ?: currentProfile.value?.id ?: supabaseClient.auth.currentUserOrNull()?.id
                val cleanUid = if (!currentUid.isNullOrBlank() && !currentUid.startsWith("usr-") && currentUid.length > 20) currentUid else null
                val currentEmail = form.email.ifBlank { profile?.email ?: currentProfile.value?.email ?: supabaseClient.auth.currentUserOrNull()?.email ?: "" }

                // 1. Simpan ke database Supabase melalui RPC atomik
                var rpcSuccess = false
                try {
                    val params = buildJsonObject {
                        put("p_full_name", form.fullName)
                        put("p_nik", form.nik)
                        put("p_whatsapp", form.whatsapp)
                        put("p_domicile_address", form.domicileAddress)
                        put("p_ktp_url", form.ktpAssetName)
                        put("p_selfie_url", form.selfieAssetName)
                        put("p_bank_name", form.bankName)
                        put("p_account_no", form.bankAccountNumber)
                        put("p_account_name", form.bankAccountName)
                        put("p_kos_name", form.kosName)
                        put("p_kos_address", form.kosAddress)
                        put("p_latitude", form.latitude)
                        put("p_longitude", form.longitude)
                        put("p_property_type", form.propertyType.lowercase())
                        put("p_total_rooms", form.totalRooms)
                        put("p_facilities", buildJsonArray {
                            form.facilities.forEach { add(it) }
                        })
                        if (cleanUid != null) put("p_user_id", cleanUid)
                        if (currentEmail.isNotBlank()) put("p_email", currentEmail)
                    }

                    supabaseClient.postgrest.rpc(
                        function = "rpc_register_owner_complete",
                        parameters = params
                    )
                    rpcSuccess = true
                    Log.i(TAG, "Registrasi pemilik di Supabase via RPC berhasil!")
                } catch (e: Exception) {
                    Log.w(TAG, "Supabase RPC register notice: ${e.message}")
                }

                // Fallback Sinkronisasi Langsung ke Tabel owner_profiles Supabase
                if (!rpcSuccess) {
                    try {
                        val authUser = supabaseClient.auth.currentUserOrNull()
                        val targetUid = authUser?.id ?: cleanUid ?: "b0000000-0000-0000-0000-000000000001"

                        // Pastikan profiles terisi
                        supabaseClient.from("profiles").upsert(
                            buildJsonObject {
                                put("id", targetUid)
                                put("full_name", form.fullName)
                                put("phone", form.whatsapp)
                                put("nik", form.nik)
                                put("is_active", true)
                            }
                        )

                        // Simpan ke owner_profiles
                        supabaseClient.from("owner_profiles").upsert(
                            buildJsonObject {
                                put("user_id", targetUid)
                                put("business_name", form.kosName)
                                put("whatsapp_number", form.whatsapp)
                                put("bank_name", form.bankName)
                                put("bank_account_number", form.bankAccountNumber)
                                put("bank_account_name", form.bankAccountName)
                                put("nik", form.nik)
                                put("domicile_address", form.domicileAddress)
                                put("is_active", true)
                            }
                        )
                        Log.i(TAG, "Direct upsert ke tabel owner_profiles Supabase berhasil!")
                    } catch (directErr: Exception) {
                        Log.w(TAG, "Direct upsert owner_profiles notice: ${directErr.message}")
                    }
                }

                // 2. Terbitkan properti ke memori lokal & sinkronisasi langsung ke tabel properties Supabase
                val effectiveOwnerId = cleanUid ?: supabaseClient.auth.currentUserOrNull()?.id ?: "b0000000-0000-0000-0000-000000000001"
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
                    priceMonthly = 650000,
                    depositPrice = 200000,
                    facilities = form.facilities,
                    rules = listOf("Batas bertamu 22.00 WIB", "Jaga kebersihan lingkungan bersama"),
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
                    val fullKos = newKos.copy(
                        propertyType = resolvedType,
                        totalRooms = _roomsList.value.size,
                        availableRooms = _roomsList.value.count { it.status.equals("Tersedia", true) }
                    )
                    _featuredProperty.value = fullKos
                    _ownerProperties.value = listOf(fullKos) + _ownerProperties.value.filter { it.id != fullKos.id }
                    _totalProperties.value = _ownerProperties.value.size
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
     * Langsung tersinkronisasi ke tabel properties Supabase PostgreSQL
     */
    fun addNewProperty(
        name: String,
        address: String,
        latitude: Double,
        longitude: Double,
        propertyType: String,
        totalRooms: Int,
        facilities: List<String>,
        photoUri: Uri?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val currentUid = currentProfile.value?.id ?: supabaseClient.auth.currentUserOrNull()?.id
            val newKos = KosUiModel(
                id = "kos-${System.currentTimeMillis()}",
                name = name,
                propertyType = propertyType.lowercase(),
                district = "Taman",
                address = address,
                latitude = latitude,
                longitude = longitude,
                priceIdr = 650000,
                imageUrl = photoUri?.toString() ?: "file:///android_asset/kos_omah_arunika.png",
                rating = 4.9f,
                availableRooms = (totalRooms - 2).coerceAtLeast(1),
                totalRooms = totalRooms,
                facilities = facilities
            )

            // Simpan ke database Supabase via RPC aman
            try {
                val params = buildJsonObject {
                    put("p_name", name)
                    put("p_address", address)
                    put("p_latitude", latitude)
                    put("p_longitude", longitude)
                    put("p_property_type", propertyType.lowercase())
                    put("p_total_rooms", totalRooms)
                    put("p_facilities", buildJsonArray { facilities.forEach { add(it) } })
                    if (!currentUid.isNullOrBlank()) put("p_user_id", currentUid)
                    put("p_price_idr", 650000)
                }
                supabaseClient.postgrest.rpc("rpc_owner_add_property", params)
                Log.i(TAG, "Properti baru '$name' sukses tersimpan ke Supabase!")
            } catch (e: Exception) {
                Log.w(TAG, "Sinkronisasi properti ke Supabase: ${e.message}")
            }

            _ownerProperties.value = listOf(newKos) + _ownerProperties.value
            _totalProperties.value = _ownerProperties.value.size
            _featuredProperty.value = newKos
            onSuccess()
        }
    }

    fun getRoomById(roomId: String): OwnerRoomItem? {
        return _roomsList.value.find { it.id == roomId }
    }

    fun addNewRoom(
        name: String,
        priceIdr: Int,
        status: String,
        facilities: List<String>,
        photoUri: Uri?,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val newRoom = OwnerRoomItem(
                id = "room-${System.currentTimeMillis()}",
                name = name,
                priceMonthlyIdr = priceIdr,
                status = status,
                imageUrl = photoUri?.toString() ?: "https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=600&auto=format&fit=crop&q=80",
                facilities = facilities
            )

            // Simpan ke Supabase rooms table via RPC
            try {
                val propId = _featuredProperty.value.id
                val params = buildJsonObject {
                    put("p_property_id", propId)
                    put("p_name", name)
                    put("p_price_idr", priceIdr)
                    put("p_status", when(status.lowercase()) {
                        "terisi" -> "occupied"
                        "perbaikan" -> "unavailable"
                        else -> "available"
                    })
                }
                supabaseClient.postgrest.rpc("rpc_owner_add_room", params)
                Log.i(TAG, "Kamar '$name' sukses tersimpan ke Supabase!")
            } catch (e: Exception) {
                Log.w(TAG, "Sinkronisasi kamar ke Supabase: ${e.message}")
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
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            // Update ke database Supabase
            try {
                val params = buildJsonObject {
                    put("p_room_id", roomId)
                    put("p_name", name)
                    put("p_price_idr", priceIdr)
                    put("p_status", when(status.lowercase()) {
                        "terisi" -> "occupied"
                        "perbaikan" -> "unavailable"
                        else -> "available"
                    })
                }
                supabaseClient.postgrest.rpc("rpc_owner_update_room", params)
                Log.i(TAG, "Update kamar '$name' sukses tersimpan ke Supabase!")
            } catch (e: Exception) {
                Log.w(TAG, "Update kamar ke Supabase: ${e.message}")
            }

            val current = _roomsList.value.toMutableList()
            val index = current.indexOfFirst { it.id == roomId }
            if (index != -1) {
                val existing = current[index]
                current[index] = existing.copy(
                    name = name,
                    priceMonthlyIdr = priceIdr,
                    status = status,
                    facilities = facilities,
                    imageUrl = photoUri?.toString() ?: existing.imageUrl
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
                val params = buildJsonObject {
                    put("p_room_id", roomId)
                }
                supabaseClient.postgrest.rpc("rpc_owner_delete_room", params)
                Log.i(TAG, "Hapus kamar $roomId berhasil disinkronkan ke Supabase!")
            } catch (e: Exception) {
                Log.w(TAG, "Hapus kamar notice: ${e.message}")
            }

            _roomsList.value = _roomsList.value.filter { it.id != roomId }
            updateRoomStats()
            onSuccess()
        }
    }

    private fun updateRoomStats() {
        val list = _roomsList.value
        val available = list.count { it.status.equals("Tersedia", true) }
        val occupied = list.count { it.status.equals("Terisi", true) }
        val total = list.size
        _availableRooms.value = available
        _occupiedRooms.value = occupied

        val currentFeatured = _featuredProperty.value
        val effectiveType = when {
            currentFeatured.name.contains("Putra", ignoreCase = true) -> "putra"
            currentFeatured.name.contains("Putri", ignoreCase = true) -> "putri"
            currentFeatured.propertyType.equals("campur", ignoreCase = true) -> "putra"
            else -> currentFeatured.propertyType
        }
        _featuredProperty.value = currentFeatured.copy(
            propertyType = effectiveType,
            availableRooms = available,
            totalRooms = total
        )

        _ownerProperties.value = _ownerProperties.value.map { prop ->
            if (prop.id == currentFeatured.id || prop.name.contains("Putra", ignoreCase = true)) {
                prop.copy(
                    propertyType = "putra",
                    availableRooms = available,
                    totalRooms = total
                )
            } else {
                prop
            }
        }
    }

    fun verifyInvoicePayment(invoiceId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            // Update status invoice ke database Supabase
            try {
                val params = buildJsonObject {
                    put("p_invoice_id", invoiceId)
                }
                supabaseClient.postgrest.rpc("rpc_verify_invoice", params)
                Log.i(TAG, "Verifikasi invoice $invoiceId sukses tersimpan ke Supabase!")
            } catch (e: Exception) {
                Log.w(TAG, "Verifikasi invoice ke Supabase: ${e.message}")
            }

            val current = _invoicesList.value.toMutableList()
            val index = current.indexOfFirst { it.id == invoiceId }
            if (index != -1) {
                current[index] = current[index].copy(status = "Lunas", hasProof = false)
                _invoicesList.value = current
            }
            onSuccess()
        }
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
        return _chatConversations.value.find { it.id == chatId }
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

        // Sinkronisasi pesan chat ke Supabase
        viewModelScope.launch {
            try {
                supabaseClient.from("chat_messages").insert(
                    buildJsonObject {
                        put("content", text.ifBlank {
                            when (type) {
                                MessageType.IMAGE -> "Foto Terkirim"
                                MessageType.DOCUMENT -> mediaName ?: "Dokumen"
                                MessageType.VOICE_NOTE -> "Pesan Suara ($voiceDuration)"
                                else -> "Pesan"
                            }
                        })
                        put("message_type", type.name.lowercase())
                        if (mediaName != null) put("media_name", mediaName)
                        if (voiceDuration != null) put("voice_duration", voiceDuration)
                    }
                )
                Log.i(TAG, "Pesan chat tersimpan ke database Supabase!")
            } catch (e: Exception) {
                Log.w(TAG, "Kirim chat ke Supabase: ${e.message}")
            }
        }
    }
}
