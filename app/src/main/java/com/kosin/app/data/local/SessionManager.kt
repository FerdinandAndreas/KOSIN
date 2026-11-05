package com.kosin.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.kosin.app.data.model.UserProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

data class LockoutInfo(
    val isLocked: Boolean,
    val remainingMillis: Long,
    val failedAttempts: Int
) {
    val remainingMinutes: Long
        get() = kotlin.math.max(1L, (remainingMillis + 59_999L) / 60_000L)
}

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

        // Kunci Pembatasan Berbasis Perangkat (Device-based Rate Limiting)
        private val KEY_DEVICE_ID = stringPreferencesKey("kosin_device_id")
        private val KEY_DEVICE_FAILED_ATTEMPTS = intPreferencesKey("dev_failed_attempts")
        private val KEY_DEVICE_VIOLATIONS = intPreferencesKey("dev_violations")
        private val KEY_DEVICE_LOCKOUT_UNTIL = longPreferencesKey("dev_lockout_until")
    }

    val userSession: Flow<UserProfile?> = context.dataStore.data.map { prefs ->
        val isLoggedIn = prefs[KEY_IS_LOGGED_IN] ?: false
        if (!isLoggedIn) {
            null
        } else {
            UserProfile(
                id = prefs[KEY_USER_ID] ?: "",
                fullName = prefs[KEY_FULL_NAME] ?: "Pengguna KOSIN",
                email = prefs[KEY_EMAIL] ?: "",
                phone = prefs[KEY_PHONE] ?: "",
                avatarUrl = prefs[KEY_AVATAR_URL],
                isOwner = prefs[KEY_IS_OWNER] ?: false,
                isAdmin = prefs[KEY_IS_ADMIN] ?: false,
                currentKosName = prefs[KEY_KOS_NAME],
                currentRoomName = prefs[KEY_ROOM_NAME]
            )
        }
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
            prefs[KEY_IS_ADMIN] = profile.isAdmin
            if (profile.currentKosName != null) prefs[KEY_KOS_NAME] = profile.currentKosName
            if (profile.currentRoomName != null) prefs[KEY_ROOM_NAME] = profile.currentRoomName
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            // Hapus hanya data sesi login aktif, jangan menghapus riwayat lockout dan akun terdaftar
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
        }
    }

    suspend fun setOwnerStatus(isOwner: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_IS_OWNER] = isOwner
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
        val prefs = context.dataStore.data.first()
        val savedPassword = prefs[stringPreferencesKey("reg_pwd_$normalized")]
        if (savedPassword != null && savedPassword == password) {
            return UserProfile(
                id = prefs[stringPreferencesKey("reg_uid_$normalized")] ?: "usr-$normalized",
                fullName = prefs[stringPreferencesKey("reg_name_$normalized")] ?: "Pengguna KOSIN",
                email = email.trim(),
                phone = prefs[stringPreferencesKey("reg_phone_$normalized")] ?: "",
                isOwner = prefs[booleanPreferencesKey("reg_is_owner_$normalized")] ?: false,
                currentKosName = "Kos Putra Mandiri",
                currentRoomName = "Kamar A2"
            )
        }
        return null
    }

    suspend fun isEmailRegisteredLocally(email: String): Boolean {
        val normalized = email.trim().lowercase()
        val prefs = context.dataStore.data.first()
        return prefs.contains(stringPreferencesKey("reg_pwd_$normalized"))
    }

    /**
     * Mengambil atau membuat Device Identifier unik yang persisten untuk perangkat ini.
     */
    suspend fun getDeviceId(): String {
        val prefs = context.dataStore.data.first()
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

        context.dataStore.edit { it[KEY_DEVICE_ID] = newId }
        return newId
    }

    /**
     * Memeriksa status pembatasan perangkat saat ini:
     * - Apakah perangkat sedang dibatasi (5 menit untuk pertama kali, 15 menit jika berulang).
     * - Jika masa pembatasan telah berakhir, otomatis mereset hitungan percobaan gagal.
     */
    suspend fun getDeviceLockoutInfo(): LockoutInfo {
        val prefs = context.dataStore.data.first()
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
                context.dataStore.edit {
                    it[KEY_DEVICE_FAILED_ATTEMPTS] = 0
                    it.remove(KEY_DEVICE_LOCKOUT_UNTIL)
                }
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

    // Kompatibilitas mundur
    suspend fun getLockoutInfo(email: String): LockoutInfo = getDeviceLockoutInfo()
    suspend fun recordFailedLogin(email: String): LockoutInfo = recordDeviceFailedLogin()
    suspend fun resetLoginAttempts(email: String) = resetDeviceLoginAttempts()
}
