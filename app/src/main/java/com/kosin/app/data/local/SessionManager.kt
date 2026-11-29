package com.kosin.app.data.local

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kosin.app.data.model.UserProfile
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.presentation.owner.OwnerRoomItem
import com.kosin.app.presentation.owner.model.OwnerRegistrationData
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

enum class AppMode {
    SEEKER, // Mode Pencari Kos / Dashboard Umum
    OWNER,  // Mode Pengelola Kos / Kelola Kos
    TENANT  // Mode Penghuni Kos / Kos yang Dihuni
}

data class LockoutInfo(
    val isLocked: Boolean,
    val remainingMillis: Long,
    val failedAttempts: Int
) {
    val remainingMinutes: Long
        get() = kotlin.math.max(1L, (remainingMillis + 59_999L) / 60_000L)
}

data class TenantHousingContext(
    val propertyId: String = "",
    val ownerId: String = "",
    val roomId: String = "",
    val roomCode: String = "",
    val kosName: String = "",
    val roomName: String = "",
    val kosAddress: String = "",
    val kosImageUrl: String = "",
    val kosType: String = "",
    val tenantPhone: String = ""
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kosin_user_session")

@Singleton
class SessionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private val KEY_IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        private val KEY_USER_ID = stringPreferencesKey("user_id")
        private val KEY_FULL_NAME = stringPreferencesKey("full_name")
        private val KEY_EMAIL = stringPreferencesKey("email")
        private val KEY_PHONE = stringPreferencesKey("phone")
        private val KEY_AVATAR_URL = stringPreferencesKey("avatar_url")
        private val KEY_IS_OWNER = booleanPreferencesKey("is_owner")
        private val KEY_IS_ADMIN = booleanPreferencesKey("is_admin")
        private val KEY_KOS_NAME = stringPreferencesKey("kos_name")
        private val KEY_ROOM_NAME = stringPreferencesKey("room_name")
        private val KEY_IS_TENANT_CONNECTED = booleanPreferencesKey("is_tenant_connected")
        private val KEY_TENANT_ROOM_CODE = stringPreferencesKey("tenant_room_code")
        private val KEY_TENANT_PROPERTY_ID = stringPreferencesKey("tenant_property_id")
        private val KEY_TENANT_OWNER_ID = stringPreferencesKey("tenant_owner_id")
        private val KEY_TENANT_ROOM_ID = stringPreferencesKey("tenant_room_id")
        private val KEY_TENANT_KOS_ADDRESS = stringPreferencesKey("tenant_kos_address")
        private val KEY_TENANT_KOS_IMAGE_URL = stringPreferencesKey("tenant_kos_image_url")
        private val KEY_TENANT_KOS_TYPE = stringPreferencesKey("tenant_kos_type")

        // Mode Navigasi Aktif Terakhir (Pencari Kos, Pengelola Kos, Penghuni Kos)
        private val KEY_LAST_APP_MODE = stringPreferencesKey("last_app_mode")

        // Data Formulir & Status Registrasi Pemilik Kos (Persisten)
        private val KEY_OWNER_REGISTERED = booleanPreferencesKey("owner_registered")
        private val KEY_OWNER_FULL_NAME = stringPreferencesKey("owner_full_name")
        private val KEY_OWNER_NIK = stringPreferencesKey("owner_nik")
        private val KEY_OWNER_WHATSAPP = stringPreferencesKey("owner_whatsapp")
        private val KEY_OWNER_DOMICILE = stringPreferencesKey("owner_domicile")
        private val KEY_OWNER_KOS_NAME = stringPreferencesKey("owner_kos_name")
        private val KEY_OWNER_KOS_ADDRESS = stringPreferencesKey("owner_kos_address")
        private val KEY_OWNER_LATITUDE = stringPreferencesKey("owner_latitude")
        private val KEY_OWNER_LONGITUDE = stringPreferencesKey("owner_longitude")
        private val KEY_OWNER_PROPERTY_TYPE = stringPreferencesKey("owner_property_type")
        private val KEY_OWNER_TOTAL_ROOMS = intPreferencesKey("owner_total_rooms")
        private val KEY_OWNER_FACILITIES = stringPreferencesKey("owner_facilities")
        private val KEY_OWNER_BANK_NAME = stringPreferencesKey("owner_bank_name")
        private val KEY_OWNER_BANK_ACCOUNT_NO = stringPreferencesKey("owner_bank_account_no")
        private val KEY_OWNER_BANK_ACCOUNT_NAME = stringPreferencesKey("owner_bank_account_name")

        // Kunci Pembatasan Berbasis Perangkat (Device-based Rate Limiting)
        private val KEY_DEVICE_ID = stringPreferencesKey("kosin_device_id")
        private val KEY_DEVICE_FAILED_ATTEMPTS = intPreferencesKey("dev_failed_attempts")
        private val KEY_DEVICE_VIOLATIONS = intPreferencesKey("dev_violations")
        private val KEY_DEVICE_LOCKOUT_UNTIL = longPreferencesKey("dev_lockout_until")
        private val KEY_ROOMS_REGISTRY = stringPreferencesKey("rooms_registry_json")
    }

    // Mengamankan DataStore dari IOException (misal saat memori aplikasi dibersihkan)
    private val safePreferencesFlow: Flow<Preferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                Log.w("SessionManager", "Error reading preferences DataStore: ${exception.message}")
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }

    val userSession: Flow<UserProfile?> = safePreferencesFlow.map { prefs ->
        val isLoggedIn = prefs[KEY_IS_LOGGED_IN] ?: false
        if (!isLoggedIn) {
            null
        } else {
            val isOwnerStored = prefs[KEY_IS_OWNER] ?: false
            val isOwnerRegistered = prefs[KEY_OWNER_REGISTERED] ?: false
            UserProfile(
                id = prefs[KEY_USER_ID] ?: "",
                fullName = prefs[KEY_FULL_NAME] ?: "Pengguna KOSIN",
                email = prefs[KEY_EMAIL] ?: "",
                phone = prefs[KEY_PHONE] ?: "",
                avatarUrl = prefs[KEY_AVATAR_URL],
                isOwner = isOwnerStored && isOwnerRegistered,
                isAdmin = prefs[KEY_IS_ADMIN] ?: false,
                currentKosName = prefs[KEY_KOS_NAME] ?: "Kos Putra Mandiri",
                currentRoomName = prefs[KEY_ROOM_NAME] ?: "Kamar 02"
            )
        }
    }

    // Aliran Pemantauan Mode Navigasi Aktif (Pencari Kos, Pengelola Kos, Penghuni Kos)
    val lastAppMode: Flow<AppMode> = safePreferencesFlow.map { prefs ->
        when (prefs[KEY_LAST_APP_MODE]) {
            AppMode.OWNER.name -> AppMode.OWNER
            AppMode.TENANT.name -> AppMode.TENANT
            else -> AppMode.SEEKER
        }
    }

    suspend fun getLastAppMode(): AppMode {
        val prefs = try {
            safePreferencesFlow.first()
        } catch (e: Exception) {
            emptyPreferences()
        }
        return when (prefs[KEY_LAST_APP_MODE]) {
            AppMode.OWNER.name -> AppMode.OWNER
            AppMode.TENANT.name -> AppMode.TENANT
            else -> AppMode.SEEKER
        }
    }

    suspend fun setLastAppMode(mode: AppMode) {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_LAST_APP_MODE] = mode.name
            }
        } catch (e: Exception) {
            Log.w("SessionManager", "Gagal menyimpan lastAppMode: ${e.message}")
        }
    }

    suspend fun getIsOwner(): Boolean {
        val prefs = try {
            safePreferencesFlow.first()
        } catch (e: Exception) {
            emptyPreferences()
        }
        val isOwner = prefs[KEY_IS_OWNER] ?: false
        val isRegistered = prefs[KEY_OWNER_REGISTERED] ?: false

        return isOwner && isRegistered
    }

    val isTenantConnectedFlow: Flow<Boolean> = safePreferencesFlow.map { prefs ->
        prefs[KEY_IS_TENANT_CONNECTED] ?: false
    }

    val tenantHousingContext: Flow<TenantHousingContext> = safePreferencesFlow.map { prefs ->
        prefs.toTenantHousingContext()
    }

    suspend fun getTenantHousingContext(): TenantHousingContext {
        val prefs = try {
            safePreferencesFlow.first()
        } catch (e: Exception) {
            emptyPreferences()
        }
        return prefs.toTenantHousingContext()
    }

    private fun Preferences.toTenantHousingContext(): TenantHousingContext = TenantHousingContext(
        propertyId = this[KEY_TENANT_PROPERTY_ID] ?: "",
        ownerId = this[KEY_TENANT_OWNER_ID] ?: "",
        roomId = this[KEY_TENANT_ROOM_ID] ?: "",
        roomCode = this[KEY_TENANT_ROOM_CODE] ?: "",
        kosName = this[KEY_KOS_NAME] ?: "",
        roomName = this[KEY_ROOM_NAME] ?: "",
        kosAddress = this[KEY_TENANT_KOS_ADDRESS] ?: "",
        kosImageUrl = this[KEY_TENANT_KOS_IMAGE_URL] ?: "",
        kosType = this[KEY_TENANT_KOS_TYPE] ?: "",
        tenantPhone = this[KEY_PHONE] ?: ""
    )

    suspend fun getIsTenantConnected(): Boolean {
        val prefs = try {
            safePreferencesFlow.first()
        } catch (e: Exception) {
            emptyPreferences()
        }
        return prefs[KEY_IS_TENANT_CONNECTED] ?: false
    }

    suspend fun setTenantConnected(
        connected: Boolean,
        kosName: String = "",
        roomName: String = "",
        roomCode: String = "",
        phone: String = "",
        propertyId: String = "",
        ownerId: String = "",
        roomId: String = "",
        kosAddress: String = "",
        kosImageUrl: String = "",
        kosType: String = ""
    ) {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_IS_TENANT_CONNECTED] = connected
                if (connected) {
                    if (kosName.isNotBlank()) prefs[KEY_KOS_NAME] = kosName
                    if (roomName.isNotBlank()) prefs[KEY_ROOM_NAME] = roomName
                    if (roomCode.isNotBlank()) prefs[KEY_TENANT_ROOM_CODE] = roomCode
                    if (phone.isNotBlank()) prefs[KEY_PHONE] = phone
                    if (propertyId.isNotBlank()) prefs[KEY_TENANT_PROPERTY_ID] = propertyId
                    if (ownerId.isNotBlank()) prefs[KEY_TENANT_OWNER_ID] = ownerId
                    if (roomId.isNotBlank()) prefs[KEY_TENANT_ROOM_ID] = roomId
                    if (kosAddress.isNotBlank()) prefs[KEY_TENANT_KOS_ADDRESS] = kosAddress
                    if (kosImageUrl.isNotBlank()) prefs[KEY_TENANT_KOS_IMAGE_URL] = kosImageUrl
                    if (kosType.isNotBlank()) prefs[KEY_TENANT_KOS_TYPE] = kosType
                } else {
                    prefs.remove(KEY_TENANT_ROOM_CODE)
                    prefs.remove(KEY_TENANT_PROPERTY_ID)
                    prefs.remove(KEY_TENANT_OWNER_ID)
                    prefs.remove(KEY_TENANT_ROOM_ID)
                    prefs.remove(KEY_TENANT_KOS_ADDRESS)
                    prefs.remove(KEY_TENANT_KOS_IMAGE_URL)
                    prefs.remove(KEY_TENANT_KOS_TYPE)
                }
            }
        } catch (e: Exception) {
            Log.w("SessionManager", "Gagal menyimpan status tenant: ${e.message}")
        }
    }

    /**
     * Menyimpan seluruh berkas formulir registrasi pemilik kos agar tidak hilang saat aplikasi ditutup
     */
    suspend fun saveOwnerRegistration(data: OwnerRegistrationData) {
        try {
            context.dataStore.edit { prefs ->
                prefs[KEY_OWNER_REGISTERED] = true
                prefs[KEY_IS_OWNER] = true
                prefs[KEY_OWNER_FULL_NAME] = data.fullName
                prefs[KEY_OWNER_NIK] = data.nik
                prefs[KEY_OWNER_WHATSAPP] = data.whatsapp
                prefs[KEY_OWNER_DOMICILE] = data.domicileAddress
                prefs[KEY_OWNER_KOS_NAME] = data.kosName
                prefs[KEY_OWNER_KOS_ADDRESS] = data.kosAddress
                prefs[KEY_OWNER_LATITUDE] = data.latitude.toString()
                prefs[KEY_OWNER_LONGITUDE] = data.longitude.toString()
                prefs[KEY_OWNER_PROPERTY_TYPE] = data.propertyType
                prefs[KEY_OWNER_TOTAL_ROOMS] = data.totalRooms
                prefs[KEY_OWNER_FACILITIES] = data.facilities.joinToString(";")
                prefs[KEY_OWNER_BANK_NAME] = data.bankName
                prefs[KEY_OWNER_BANK_ACCOUNT_NO] = data.bankAccountNumber
                prefs[KEY_OWNER_BANK_ACCOUNT_NAME] = data.bankAccountName

                val email = (data.email.ifBlank { prefs[KEY_EMAIL] }).orEmpty().trim().lowercase()
                if (email.isNotBlank()) {
                    prefs[booleanPreferencesKey("reg_is_owner_$email")] = true
                    if (prefs[KEY_EMAIL].isNullOrBlank()) {
                        prefs[KEY_EMAIL] = email
                    }
                }

                // Pastikan sesi login aktif sehingga pengguna tidak terlempar ke layar login/guest
                prefs[KEY_IS_LOGGED_IN] = true
                if (prefs[KEY_USER_ID].isNullOrBlank()) {
                    prefs[KEY_USER_ID] = if (email.isNotBlank()) "usr-$email" else "usr-owner-${System.currentTimeMillis()}"
                }
                if (prefs[KEY_FULL_NAME].isNullOrBlank() || prefs[KEY_FULL_NAME] == "Pengguna KOSIN") {
                    prefs[KEY_FULL_NAME] = data.fullName
                }
                if (prefs[KEY_PHONE].isNullOrBlank()) {
                    prefs[KEY_PHONE] = data.whatsapp
                }
            }
        } catch (e: Exception) {
            Log.w("SessionManager", "Gagal menyimpan berkas pemilik: ${e.message}")
        }
    }

    /**
     * Mengambil riwayat formulir registrasi pemilik kos yang tersimpan di perangkat
     */
    suspend fun getOwnerRegistration(): OwnerRegistrationData? {
        val prefs = try {
            safePreferencesFlow.first()
        } catch (e: Exception) {
            emptyPreferences()
        }
        val isRegistered = prefs[KEY_OWNER_REGISTERED] ?: false
        val isOwner = prefs[KEY_IS_OWNER] ?: false
        if (!isRegistered || !isOwner) return null

        val lat = prefs[KEY_OWNER_LATITUDE]?.toDoubleOrNull() ?: -7.6298
        val lng = prefs[KEY_OWNER_LONGITUDE]?.toDoubleOrNull() ?: 111.5239
        val facilitiesRaw = prefs[KEY_OWNER_FACILITIES]
        val facilities = if (!facilitiesRaw.isNullOrBlank()) {
            facilitiesRaw.split(";").filter { it.isNotBlank() }.toMutableList()
        } else {
            mutableListOf("Wi-Fi", "Parkir", "AC", "Kamar Mandi Dalam", "Dapur")
        }

        val effectiveKosName = prefs[KEY_OWNER_KOS_NAME] ?: "Kos Putra Mandiri"
        val savedType = prefs[KEY_OWNER_PROPERTY_TYPE]
        val effectiveType = when {
            effectiveKosName.contains("Putra", ignoreCase = true) -> "Putra"
            effectiveKosName.contains("Putri", ignoreCase = true) -> "Putri"
            !savedType.isNullOrBlank() && !savedType.equals("Campur", ignoreCase = true) -> savedType
            else -> "Putra"
        }
        val effectiveTotalRooms = prefs[KEY_OWNER_TOTAL_ROOMS] ?: 12

        return OwnerRegistrationData(
            fullName = prefs[KEY_OWNER_FULL_NAME] ?: prefs[KEY_FULL_NAME] ?: "Contoh :Kuswanto Hadi Wijaya",
            email = prefs[KEY_EMAIL] ?: "",
            nik = prefs[KEY_OWNER_NIK] ?: "3519012345678001",
            whatsapp = prefs[KEY_OWNER_WHATSAPP] ?: prefs[KEY_PHONE] ?: "0800 1263 1284",
            domicileAddress = prefs[KEY_OWNER_DOMICILE] ?: "Jl. Anggrek No. 04 Madiun",
            kosName = effectiveKosName,
            kosAddress = prefs[KEY_OWNER_KOS_ADDRESS] ?: "Jl. Cokroaminoto No.45 Madiun",
            latitude = lat,
            longitude = lng,
            propertyType = effectiveType,
            totalRooms = effectiveTotalRooms,
            facilities = facilities,
            bankName = prefs[KEY_OWNER_BANK_NAME] ?: "BCA",
            bankAccountNumber = prefs[KEY_OWNER_BANK_ACCOUNT_NO] ?: "1234567890",
            bankAccountName = prefs[KEY_OWNER_BANK_ACCOUNT_NAME] ?: (prefs[KEY_OWNER_FULL_NAME] ?: "Kuswanto Hadi Wijaya"),
            isAgreed = true
        )
    }

    suspend fun saveSession(profile: UserProfile) {
        context.dataStore.edit { prefs ->
            prefs[KEY_IS_LOGGED_IN] = true
            prefs[KEY_USER_ID] = profile.id
            prefs[KEY_FULL_NAME] = profile.fullName
            prefs[KEY_EMAIL] = profile.email
            prefs[KEY_PHONE] = profile.phone
            if (profile.avatarUrl != null) {
                prefs[KEY_AVATAR_URL] = profile.avatarUrl
            } else {
                prefs.remove(KEY_AVATAR_URL)
            }
            prefs[KEY_IS_OWNER] = profile.isOwner
            if (profile.isOwner) {
                prefs[KEY_OWNER_REGISTERED] = true
            } else {
                prefs.remove(KEY_OWNER_REGISTERED)
            }
            prefs[KEY_IS_ADMIN] = profile.isAdmin
            if (profile.currentKosName != null) prefs[KEY_KOS_NAME] = profile.currentKosName
            if (profile.currentRoomName != null) prefs[KEY_ROOM_NAME] = profile.currentRoomName
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            // Hapus data sesi login aktif
            prefs.remove(KEY_IS_LOGGED_IN)
            prefs.remove(KEY_USER_ID)
            prefs.remove(KEY_FULL_NAME)
            prefs.remove(KEY_EMAIL)
            prefs.remove(KEY_PHONE)
            prefs.remove(KEY_AVATAR_URL)
            prefs.remove(KEY_IS_OWNER)
            prefs.remove(KEY_IS_ADMIN)
            prefs.remove(KEY_KOS_NAME)
            prefs.remove(KEY_ROOM_NAME)
            prefs.remove(KEY_IS_TENANT_CONNECTED)
            prefs.remove(KEY_TENANT_ROOM_CODE)
            prefs.remove(KEY_TENANT_PROPERTY_ID)
            prefs.remove(KEY_TENANT_OWNER_ID)
            prefs.remove(KEY_TENANT_ROOM_ID)
            prefs.remove(KEY_TENANT_KOS_ADDRESS)
            prefs.remove(KEY_TENANT_KOS_IMAGE_URL)
            prefs.remove(KEY_TENANT_KOS_TYPE)

            // Kembalikan mode ke Pencari Kos / Dashboard Umum saat keluar akun
            prefs[KEY_LAST_APP_MODE] = AppMode.SEEKER.name

            // Hapus seluruh data & status registrasi pemilik kos agar pengguna diwajibkan registrasi ulang
            prefs.remove(KEY_OWNER_REGISTERED)
            prefs.remove(KEY_OWNER_FULL_NAME)
            prefs.remove(KEY_OWNER_NIK)
            prefs.remove(KEY_OWNER_WHATSAPP)
            prefs.remove(KEY_OWNER_DOMICILE)
            prefs.remove(KEY_OWNER_KOS_NAME)
            prefs.remove(KEY_OWNER_KOS_ADDRESS)
            prefs.remove(KEY_OWNER_LATITUDE)
            prefs.remove(KEY_OWNER_LONGITUDE)
            prefs.remove(KEY_OWNER_PROPERTY_TYPE)
            prefs.remove(KEY_OWNER_TOTAL_ROOMS)
            prefs.remove(KEY_OWNER_FACILITIES)
            prefs.remove(KEY_OWNER_BANK_NAME)
            prefs.remove(KEY_OWNER_BANK_ACCOUNT_NO)
            prefs.remove(KEY_OWNER_BANK_ACCOUNT_NAME)

            // Hapus seluruh flag status pemilik akun lokal (reg_is_owner_*)
            val ownerKeys = prefs.asMap().keys.filter { it.name.startsWith("reg_is_owner_") }
            ownerKeys.forEach { prefs.remove(it) }
        }
    }

    suspend fun setOwnerStatus(isOwner: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_IS_OWNER] = isOwner
            if (isOwner) {
                prefs[KEY_OWNER_REGISTERED] = true
            } else {
                prefs.remove(KEY_OWNER_REGISTERED)
            }
            val email = prefs[KEY_EMAIL]?.trim()?.lowercase()
            if (!email.isNullOrBlank()) {
                prefs[booleanPreferencesKey("reg_is_owner_$email")] = isOwner
            }
        }
    }

    /**
     * Menyimpan riwayat pendaftaran akun secara lokal agar pengguna yang telah mendaftar
     * tetap dapat masuk kembali dengan email dan kata sandi yang sama bahkan jika koneksi offline
     * atau sebelum konfirmasi email Supabase selesai.
     */
    suspend fun saveLocalRegistration(email: String, password: String, profile: UserProfile) {
        val normalized = email.trim().lowercase()
        context.dataStore.edit { prefs ->
            prefs[stringPreferencesKey("reg_pwd_$normalized")] = password
            prefs[stringPreferencesKey("reg_name_$normalized")] = profile.fullName
            prefs[stringPreferencesKey("reg_phone_$normalized")] = profile.phone
            prefs[booleanPreferencesKey("reg_is_owner_$normalized")] = profile.isOwner
            prefs[stringPreferencesKey("reg_uid_$normalized")] = profile.id
        }
    }

    /**
     * Memeriksa kecocokan kata sandi untuk akun yang terdaftar di perangkat ini.
     */
    suspend fun findLocalRegisteredUser(email: String, password: String): UserProfile? {
        val normalized = email.trim().lowercase()
        val prefs = try {
            safePreferencesFlow.first()
        } catch (e: Exception) {
            emptyPreferences()
        }
        val savedPassword = prefs[stringPreferencesKey("reg_pwd_$normalized")]
        if (savedPassword != null && savedPassword == password) {
            return UserProfile(
                id = prefs[stringPreferencesKey("reg_uid_$normalized")] ?: "usr-$normalized",
                fullName = prefs[stringPreferencesKey("reg_name_$normalized")] ?: "Pengguna KOSIN",
                email = email.trim(),
                phone = prefs[stringPreferencesKey("reg_phone_$normalized")] ?: "",
                isOwner = prefs[booleanPreferencesKey("reg_is_owner_$normalized")] ?: false,
                currentKosName = "Kos Putra Mandiri",
                currentRoomName = "Kamar 02"
            )
        }
        return null
    }

    suspend fun isEmailRegisteredLocally(email: String): Boolean {
        val normalized = email.trim().lowercase()
        val prefs = try {
            safePreferencesFlow.first()
        } catch (e: Exception) {
            emptyPreferences()
        }
        return prefs.contains(stringPreferencesKey("reg_pwd_$normalized"))
    }

    /**
     * Mengambil atau membuat Device Identifier unik yang persisten untuk perangkat ini.
     */
    suspend fun getDeviceId(): String {
        val prefs = try {
            safePreferencesFlow.first()
        } catch (e: Exception) {
            emptyPreferences()
        }
        val existing = prefs[KEY_DEVICE_ID]
        if (!existing.isNullOrBlank()) return existing

        val newId = try {
            android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ANDROID_ID
            )?.takeIf { it.isNotBlank() } ?: java.util.UUID.randomUUID().toString()
        } catch (e: Exception) {
            java.util.UUID.randomUUID().toString()
        }

        try {
            context.dataStore.edit { it[KEY_DEVICE_ID] = newId }
        } catch (e: Exception) {
            Log.w("SessionManager", "Gagal menyimpan device id: ${e.message}")
        }
        return newId
    }

    /**
     * Memeriksa status pembatasan perangkat saat ini:
     * - Apakah perangkat sedang dibatasi (5 menit untuk pertama kali, 15 menit jika berulang).
     * - Jika masa pembatasan telah berakhir, otomatis mereset hitungan percobaan gagal.
     */
    suspend fun getDeviceLockoutInfo(): LockoutInfo {
        val prefs = try {
            safePreferencesFlow.first()
        } catch (e: Exception) {
            emptyPreferences()
        }
        val attempts = prefs[KEY_DEVICE_FAILED_ATTEMPTS] ?: 0
        val lockoutUntil = prefs[KEY_DEVICE_LOCKOUT_UNTIL] ?: 0L
        val now = System.currentTimeMillis()

        return if (lockoutUntil > now) {
            LockoutInfo(
                isLocked = true,
                remainingMillis = lockoutUntil - now,
                failedAttempts = attempts
            )
        } else {
            // Periode pembatasan telah berakhir -> reset hitungan percobaan gagal
            if (lockoutUntil > 0L) {
                try {
                    context.dataStore.edit {
                        it[KEY_DEVICE_FAILED_ATTEMPTS] = 0
                        it.remove(KEY_DEVICE_LOCKOUT_UNTIL)
                    }
                } catch (_: Exception) {}
            }
            LockoutInfo(
                isLocked = false,
                remainingMillis = 0L,
                failedAttempts = if (lockoutUntil > 0L) 0 else attempts
            )
        }
    }

    /**
     * Mencatat 1 kali percobaan login gagal dari perangkat ini:
     * - Percobaan 1–4: tidak ada pembatasan.
     * - Percobaan ke-5: batasi login selama 5 menit.
     * - Pelanggaran berulang: tingkatkan durasi pembatasan menjadi 15 menit.
     */
    suspend fun recordDeviceFailedLogin(): LockoutInfo {
        val now = System.currentTimeMillis()
        var resultAttempts = 0
        var resultLockoutUntil = 0L

        context.dataStore.edit { prefs ->
            val currentLockout = prefs[KEY_DEVICE_LOCKOUT_UNTIL] ?: 0L
            val currentAttempts = if (currentLockout in 1..now) 0 else (prefs[KEY_DEVICE_FAILED_ATTEMPTS] ?: 0)
            val violations = prefs[KEY_DEVICE_VIOLATIONS] ?: 0

            resultAttempts = currentAttempts + 1
            prefs[KEY_DEVICE_FAILED_ATTEMPTS] = resultAttempts

            if (resultAttempts >= 5) {
                // Tentukan durasi pembatasan:
                // Pertama kali = 5 menit (300.000 ms)
                // Pelanggaran berulang = 15 menit (900.000 ms)
                val durationMillis = if (violations == 0) {
                    5 * 60 * 1000L
                } else {
                    15 * 60 * 1000L
                }

                resultLockoutUntil = now + durationMillis
                prefs[KEY_DEVICE_LOCKOUT_UNTIL] = resultLockoutUntil
                prefs[KEY_DEVICE_VIOLATIONS] = violations + 1
            } else {
                resultLockoutUntil = 0L
                prefs.remove(KEY_DEVICE_LOCKOUT_UNTIL)
            }
        }

        val isLocked = resultLockoutUntil > now
        return LockoutInfo(
            isLocked = isLocked,
            remainingMillis = if (isLocked) resultLockoutUntil - now else 0L,
            failedAttempts = resultAttempts
        )
    }

    /**
     * Mereset seluruh penghitung kegagalan dan riwayat pembatasan setelah login berhasil.
     */
    suspend fun resetDeviceLoginAttempts() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_DEVICE_FAILED_ATTEMPTS)
            prefs.remove(KEY_DEVICE_VIOLATIONS)
            prefs.remove(KEY_DEVICE_LOCKOUT_UNTIL)
        }
    }

    /**
     * Menyimpan daftar kamar kos yang pernah dibuat di perangkat ke penyimpanan persisten.
     * Tidak akan terhapus saat logout sehingga penyewa tetap dapat terhubung.
     */
    suspend fun saveRegisteredRooms(rooms: List<OwnerRoomItem>, fallbackKosName: String? = null) {
        try {
            val existing = getRegisteredRooms().toMutableList()
            rooms.forEach { room ->
                val idx = existing.indexOfFirst {
                    (it.id.isNotBlank() && it.id == room.id) ||
                    (it.roomCode.isNotBlank() && it.roomCode.equals(room.roomCode, ignoreCase = true))
                }
                val resolvedKosName = if (room.kosName.isBlank() && !fallbackKosName.isNullOrBlank()) {
                    fallbackKosName
                } else if (room.kosName.isNotBlank()) {
                    room.kosName
                } else {
                    existing.getOrNull(idx)?.kosName.orEmpty()
                }
                val roomToSave = room.copy(kosName = resolvedKosName)

                if (idx != -1) {
                    existing[idx] = roomToSave
                } else {
                    existing.add(roomToSave)
                }
            }
            val array = JSONArray()
            existing.forEach { r ->
                val obj = JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("propertyId", r.propertyId)
                    put("roomCode", r.roomCode)
                    put("priceMonthlyIdr", r.priceMonthlyIdr)
                    put("status", r.status)
                    put("tenantName", r.tenantName ?: "")
                    put("tenantPhone", r.tenantPhone ?: "")
                    put("imageUrl", r.imageUrl)
                    put("facilities", JSONArray(r.facilities))
                    put("kosName", r.kosName)
                }
                array.put(obj)
            }
            context.dataStore.edit { prefs ->
                prefs[KEY_ROOMS_REGISTRY] = array.toString()
            }
        } catch (e: Exception) {
            Log.w("SessionManager", "Gagal menyimpan daftar kamar ke persisten: ${e.message}")
        }
    }

    /**
     * Mengambil daftar kamar kos yang pernah dibuat di perangkat ini.
     */
    suspend fun getRegisteredRooms(): List<OwnerRoomItem> {
        return try {
            val prefs = safePreferencesFlow.first()
            val jsonStr = prefs[KEY_ROOMS_REGISTRY] ?: return emptyList()
            val array = JSONArray(jsonStr)
            val result = mutableListOf<OwnerRoomItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val facilitiesArr = obj.optJSONArray("facilities")
                val facilities = mutableListOf<String>()
                if (facilitiesArr != null) {
                    for (j in 0 until facilitiesArr.length()) {
                        facilities.add(facilitiesArr.getString(j))
                    }
                }
                result.add(
                    OwnerRoomItem(
                        id = obj.optString("id", ""),
                        name = obj.optString("name", "Kamar 01"),
                        priceMonthlyIdr = obj.optInt("priceMonthlyIdr", 750000),
                        status = obj.optString("status", "Tersedia"),
                        imageUrl = obj.optString("imageUrl", "https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=600&auto=format&fit=crop&q=80"),
                        facilities = if (facilities.isNotEmpty()) facilities else listOf("Wi-Fi", "Kasur", "Lemari"),
                        propertyId = obj.optString("propertyId", ""),
                        roomCode = obj.optString("roomCode", ""),
                        tenantName = obj.optString("tenantName", "").ifBlank { null },
                        tenantPhone = obj.optString("tenantPhone", "").ifBlank { null },
                        kosName = obj.optString("kosName", "")
                    )
                )
            }
            result
        } catch (e: Exception) {
            Log.w("SessionManager", "Gagal memuat daftar kamar persisten: ${e.message}")
            emptyList()
        }
    }

    private fun favoriteIdsKey(scopeKey: String) = stringPreferencesKey("favorite_ids_${scopeKey.ifBlank { "guest" }}")
    private fun favoriteDirtyKey(scopeKey: String) = booleanPreferencesKey("favorite_ids_dirty_${scopeKey.ifBlank { "guest" }}")
    private fun favoriteSnapshotsKey(scopeKey: String) = stringPreferencesKey("favorite_snapshots_${scopeKey.ifBlank { "guest" }}")

    private fun parseJsonStringList(array: JSONArray?): List<String> {
        if (array == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until array.length()) {
            val value = array.optString(i, "")
            if (value.isNotBlank()) list.add(value)
        }
        return list
    }

    /**
     * Menentukan kunci pemilik daftar favorit saat ini (ID pengguna aktif atau "guest").
     */
    suspend fun getCurrentFavoriteScopeKey(): String {
        val prefs = try {
            safePreferencesFlow.first()
        } catch (e: Exception) {
            emptyPreferences()
        }
        val isLoggedIn = prefs[KEY_IS_LOGGED_IN] ?: false
        if (!isLoggedIn) return "guest"
        val uid = prefs[KEY_USER_ID]?.trim().orEmpty()
        if (uid.isNotBlank()) return uid
        val email = prefs[KEY_EMAIL]?.trim()?.lowercase().orEmpty()
        return email.ifBlank { "guest" }
    }

    suspend fun getFavoriteIds(scopeKey: String): Set<String> {
        return try {
            val prefs = safePreferencesFlow.first()
            val raw = prefs[favoriteIdsKey(scopeKey)] ?: return emptySet()
            parseJsonStringList(JSONArray(raw)).toSet()
        } catch (e: Exception) {
            Log.w("SessionManager", "Gagal membaca daftar favorit lokal: ${e.message}")
            emptySet()
        }
    }

    suspend fun saveFavoriteIds(scopeKey: String, ids: Set<String>, isDirty: Boolean) {
        try {
            val json = JSONArray().apply { ids.forEach { put(it) } }.toString()
            context.dataStore.edit { prefs ->
                prefs[favoriteIdsKey(scopeKey)] = json
                prefs[favoriteDirtyKey(scopeKey)] = isDirty
            }
        } catch (e: Exception) {
            Log.w("SessionManager", "Gagal menyimpan daftar favorit lokal: ${e.message}")
        }
    }

    suspend fun isFavoritesDirty(scopeKey: String): Boolean {
        return try {
            val prefs = safePreferencesFlow.first()
            prefs[favoriteDirtyKey(scopeKey)] ?: false
        } catch (e: Exception) {
            false
        }
    }

    suspend fun setFavoritesDirty(scopeKey: String, isDirty: Boolean) {
        try {
            context.dataStore.edit { prefs ->
                prefs[favoriteDirtyKey(scopeKey)] = isDirty
            }
        } catch (e: Exception) {
            Log.w("SessionManager", "Gagal memperbarui status sinkronisasi favorit: ${e.message}")
        }
    }

    /**
     * Menyimpan salinan lokal metadata kos favorit agar tetap tampil saat offline maupun setelah restart.
     */
    suspend fun saveFavoriteSnapshots(scopeKey: String, properties: List<KosUiModel>) {
        try {
            val array = JSONArray()
            properties.forEach { kos ->
                val obj = JSONObject().apply {
                    put("id", kos.id)
                    put("name", kos.name)
                    put("propertyType", kos.propertyType)
                    put("district", kos.district)
                    put("address", kos.address)
                    put("latitude", kos.latitude)
                    put("longitude", kos.longitude)
                    put("priceIdr", kos.priceIdr)
                    put("imageUrl", kos.imageUrl)
                    put("additionalImages", JSONArray(kos.additionalImages))
                    put("availableRooms", kos.availableRooms)
                    put("totalRooms", kos.totalRooms)
                    put("rating", kos.rating.toDouble())
                    put("reviewCount", kos.reviewCount)
                    put("facilities", JSONArray(kos.facilities))
                    put("description", kos.description)
                    put("ownerName", kos.ownerName)
                    put("ownerPhone", kos.ownerPhone)
                    put("primaryBadge", kos.primaryBadge ?: "")
                    put("secondaryBadge", kos.secondaryBadge ?: "")
                    put("rules", JSONArray(kos.rules))
                }
                array.put(obj)
            }
            context.dataStore.edit { prefs ->
                prefs[favoriteSnapshotsKey(scopeKey)] = array.toString()
            }
        } catch (e: Exception) {
            Log.w("SessionManager", "Gagal menyimpan snapshot kos favorit: ${e.message}")
        }
    }

    suspend fun getFavoriteSnapshots(scopeKey: String): List<KosUiModel> {
        return try {
            val prefs = safePreferencesFlow.first()
            val raw = prefs[favoriteSnapshotsKey(scopeKey)] ?: return emptyList()
            val array = JSONArray(raw)
            val result = mutableListOf<KosUiModel>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val facilities = parseJsonStringList(obj.optJSONArray("facilities"))
                val rules = parseJsonStringList(obj.optJSONArray("rules"))
                val additionalImages = parseJsonStringList(obj.optJSONArray("additionalImages"))
                result.add(
                    KosUiModel(
                        id = obj.optString("id", ""),
                        name = obj.optString("name", "Kos Madiun"),
                        propertyType = obj.optString("propertyType", "campur"),
                        district = obj.optString("district", "Taman"),
                        address = obj.optString("address", "Kota Madiun"),
                        latitude = obj.optDouble("latitude", -7.6298),
                        longitude = obj.optDouble("longitude", 111.5239),
                        priceIdr = obj.optInt("priceIdr", 650000),
                        imageUrl = obj.optString("imageUrl", "file:///android_asset/kos_putra_madiun_jaya.png"),
                        additionalImages = additionalImages,
                        availableRooms = obj.optInt("availableRooms", 1),
                        totalRooms = obj.optInt("totalRooms", 4),
                        isFavorite = true,
                        rating = obj.optDouble("rating", 4.8).toFloat(),
                        reviewCount = obj.optInt("reviewCount", 18),
                        facilities = if (facilities.isNotEmpty()) facilities else listOf("WiFi", "AC", "KM Dalam"),
                        description = obj.optString("description", "Kos nyaman di Kota Madiun."),
                        ownerName = obj.optString("ownerName", "Pemilik Kos Madiun"),
                        ownerPhone = obj.optString("ownerPhone", "6287757771142"),
                        primaryBadge = obj.optString("primaryBadge", "").ifBlank { null },
                        secondaryBadge = obj.optString("secondaryBadge", "").ifBlank { null },
                        rules = rules
                    )
                )
            }
            result
        } catch (e: Exception) {
            Log.w("SessionManager", "Gagal memuat snapshot kos favorit: ${e.message}")
            emptyList()
        }
    }

    // Kompatibilitas mundur
    suspend fun getLockoutInfo(email: String): LockoutInfo = getDeviceLockoutInfo()
    suspend fun recordFailedLogin(email: String): LockoutInfo = recordDeviceFailedLogin()
    suspend fun resetLoginAttempts(email: String) = resetDeviceLoginAttempts()
}
