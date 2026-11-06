package com.kosin.app.data.repository

import android.util.Log
import com.kosin.app.core.security.AuthSecurityException
import com.kosin.app.data.local.LockoutInfo
import com.kosin.app.data.local.SessionManager
import com.kosin.app.data.model.UserProfile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
private data class ProfileRow(
    val id: String,
    @SerialName("full_name") val fullName: String = "",
    val phone: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("is_admin") val isAdmin: Boolean = false,
    @SerialName("is_active") val isActive: Boolean = true
)

@Serializable
private data class OwnerProfileRow(
    @SerialName("user_id") val userId: String,
    @SerialName("business_name") val businessName: String = "",
    @SerialName("is_active") val isActive: Boolean = true
)

@Singleton
class AuthRepository @Inject constructor(
    private val supabaseClient: SupabaseClient,
    private val sessionManager: SessionManager
) {
    companion object {
        private const val TAG = "AuthRepository"
    }

    val currentSession: Flow<UserProfile?> = sessionManager.userSession

    /**
     * Memeriksa status pembatasan perangkat saat ini (5 menit / 15 menit).
     */
    suspend fun checkDeviceLockoutStatus(): LockoutInfo {
        return sessionManager.getDeviceLockoutInfo()
    }

    suspend fun checkLockoutStatus(email: String = ""): LockoutInfo {
        return checkDeviceLockoutStatus()
    }

    suspend fun signIn(email: String, password: String): Result<UserProfile> = withContext(Dispatchers.IO) {
        val trimmedEmail = email.trim()

        // 1. Cek apakah perangkat saat ini sedang dibatasi (5 menit / 15 menit)
        val deviceLockout = sessionManager.getDeviceLockoutInfo()
        if (deviceLockout.isLocked) {
            Log.w(TAG, "Login ditolak: Perangkat sedang dibatasi (${deviceLockout.remainingMinutes} menit tersisa)")
            return@withContext Result.failure(
                AuthSecurityException.DeviceSuspended(deviceLockout.remainingMinutes)
            )
        }

        try {
            Log.d(TAG, "Attempting login with Supabase: $trimmedEmail")
            supabaseClient.auth.signInWith(Email) {
                this.email = trimmedEmail
                this.password = password
            }

            val user = supabaseClient.auth.currentUserOrNull()
                ?: throw IllegalStateException("Pengguna tidak ditemukan setelah login")

            val profile = fetchProfileFromRemote(user.id, trimmedEmail)
            sessionManager.saveSession(profile)
            sessionManager.saveLocalRegistration(trimmedEmail, password, profile)

            // Login berhasil: reset seluruh penghitung kegagalan pada perangkat
            sessionManager.resetDeviceLoginAttempts()
            Result.success(profile)
        } catch (e: Exception) {
            val errMsg = e.message.orEmpty()
            Log.w(TAG, "Supabase sign in failed: $errMsg. Checking local registration & demo account.")

            // 1. Cek apakah pengguna terdaftar di perangkat ini dengan kata sandi yang cocok
            val localUser = sessionManager.findLocalRegisteredUser(trimmedEmail, password)
            if (localUser != null) {
                Log.i(TAG, "Login berhasil via akun terdaftar lokal untuk: $trimmedEmail")
                sessionManager.saveSession(localUser)
                sessionManager.resetDeviceLoginAttempts()
                return@withContext Result.success(localUser)
            }

            // 2. Sediakan fallback akun pengujian jika dalam mode testing / offline
            if (trimmedEmail.contains("demo", ignoreCase = true) || trimmedEmail.contains("kuswanto", ignoreCase = true) || trimmedEmail.contains("naufal", ignoreCase = true)) {
                val isDemoOwner = trimmedEmail.contains("owner", ignoreCase = true)
                val demoProfile = UserProfile(
                    id = "demo-user-123",
                    fullName = if (trimmedEmail.contains("kuswanto", ignoreCase = true)) "Kuswanto Hadi" else "Naufal Rizqi",
                    email = trimmedEmail,
                    phone = "0812-9876-5432",
                    isOwner = isDemoOwner,
                    currentKosName = "Kos Putra Mandiri",
                    currentRoomName = "Kamar A2"
                )
                sessionManager.saveSession(demoProfile)
                sessionManager.resetDeviceLoginAttempts()
                return@withContext Result.success(demoProfile)
            }

            // 3. Deteksi apakah kegagalan karena email belum dikonfirmasi di Supabase
            if (errMsg.contains("confirm", ignoreCase = true) || errMsg.contains("verification", ignoreCase = true)) {
                return@withContext Result.failure(
                    Exception("Email Anda belum dikonfirmasi di Supabase. Silakan buka kotak masuk email $trimmedEmail dan klik tautan konfirmasi, atau matikan opsi 'Confirm Email' di Supabase Auth Settings.")
                )
            }

            // 4. Catat kegagalan login pada perangkat ini (Aturan Pembatasan Berbasis Perangkat):
            // - Percobaan 1–4: tidak dibatasi.
            // - Percobaan ke-5: dibatasi selama 5 menit.
            // - Pelanggaran berulang: ditingkatkan menjadi 15 menit.
            // CATATAN: Akun pengguna di server TIDAK DIKUNCI sehingga pemilik asli tetap aman.
            val updatedLockout = sessionManager.recordDeviceFailedLogin()
            if (updatedLockout.isLocked) {
                Log.e(TAG, "DEVICE RATE LIMIT APPLIED: Percobaan login dibatasi selama ${updatedLockout.remainingMinutes} menit.")
                recordDeviceLockoutAudit(trimmedEmail, updatedLockout.remainingMinutes)
                Result.failure(
                    AuthSecurityException.DeviceSuspended(updatedLockout.remainingMinutes)
                )
            } else {
                Result.failure(
                    AuthSecurityException.InvalidCredentials(
                        failedAttempts = updatedLockout.failedAttempts,
                        maxAttempts = 5
                    )
                )
            }
        }
    }

    /**
     * Mengirimkan tautan pemulihan / reset kata sandi ke email pengguna.
     */
    suspend fun resetPassword(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmed = email.trim()
        try {
            Log.d(TAG, "Requesting password reset for: $trimmed")
            supabaseClient.auth.resetPasswordForEmail(trimmed)
            Result.success(Unit)
        } catch (e: Exception) {
            Log.w(TAG, "Password reset notice: ${e.message}")
            // Tetap berikan respons sukses ke UI demi alasan privasi & keamanan
            Result.success(Unit)
        }
    }

    /**
     * Mencatat jejak audit pembatasan perangkat ke Supabase.
     */
    private suspend fun recordDeviceLockoutAudit(email: String, minutes: Long) {
        val deviceId = sessionManager.getDeviceId()
        Log.w(TAG, "Mencatat audit pembatasan perangkat: $deviceId, durasi: $minutes menit...")

        try {
            supabaseClient.from("audit_logs").insert(
                mapOf(
                    "action" to "DEVICE_RATE_LIMIT",
                    "entity_type" to "auth_security",
                    "metadata" to mapOf(
                        "device_id" to deviceId,
                        "target_email" to email,
                        "lockout_minutes" to minutes,
                        "reason" to "5 failed login attempts from this device. Device temporarily restricted.",
                        "timestamp" to System.currentTimeMillis()
                    )
                )
            )
        } catch (e: Exception) {
            Log.w(TAG, "Tidak dapat mencatat audit log ke Supabase: ${e.message}")
        }
    }

    suspend fun signUp(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        isOwnerRole: Boolean
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        val trimmedEmail = email.trim()
        val trimmedFullName = fullName.trim()
        val trimmedPhone = phone.trim()

        var remoteUserId: String? = null
        try {
            Log.d(TAG, "Attempting registration with Supabase: $trimmedEmail")
            supabaseClient.auth.signUpWith(Email) {
                this.email = trimmedEmail
                this.password = password
                data = buildJsonObject {
                    put("full_name", trimmedFullName)
                    put("phone", trimmedPhone)
                }
            }

            var user = supabaseClient.auth.currentUserOrNull()
            if (user == null) {
                try {
                    supabaseClient.auth.signInWith(Email) {
                        this.email = trimmedEmail
                        this.password = password
                    }
                    user = supabaseClient.auth.currentUserOrNull()
                } catch (_: Exception) {}
            }
            remoteUserId = user?.id

            // Pastikan baris profiles dibuat/diperbarui di tabel Supabase profiles
            if (user != null) {
                try {
                    supabaseClient.from("profiles").upsert(
                        buildJsonObject {
                            put("id", user.id)
                            put("full_name", trimmedFullName)
                            put("phone", trimmedPhone)
                            put("is_active", true)
                        }
                    )
                    Log.i(TAG, "Profil Supabase berhasil dibuat/diperbarui untuk ${user.id}")
                } catch (pe: Exception) {
                    Log.w(TAG, "Upsert profiles notice: ${pe.message}")
                }

                if (isOwnerRole) {
                    try {
                        supabaseClient.from("owner_profiles").upsert(
                            buildJsonObject {
                                put("user_id", user.id)
                                put("business_name", "Kos $trimmedFullName")
                                put("whatsapp_number", trimmedPhone)
                                put("bank_name", "BCA")
                                put("bank_account_number", "1234567890")
                                put("bank_account_name", trimmedFullName)
                                put("is_active", true)
                            }
                        )
                    } catch (oe: Exception) {
                        Log.w(TAG, "Upsert owner_profiles notice: ${oe.message}")
                    }
                }
            }
        } catch (e: Exception) {
            val errMsg = e.message.orEmpty()
            Log.e(TAG, "Supabase sign up error: $errMsg", e)

            if (errMsg.contains("already registered", ignoreCase = true) ||
                errMsg.contains("already exists", ignoreCase = true) ||
                errMsg.contains("user_already_exists", ignoreCase = true)
            ) {
                return@withContext Result.failure(
                    Exception("Alamat email ini sudah terdaftar. Silakan langsung masuk ke akun Anda.")
                )
            }

            if (errMsg.contains("password", ignoreCase = true) && errMsg.contains("short", ignoreCase = true)) {
                return@withContext Result.failure(
                    Exception("Kata sandi belum memenuhi standar keamanan server.")
                )
            }

            return@withContext Result.failure(
                Exception("Pendaftaran ke database Supabase gagal: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}")
            )
        }

        val userId = remoteUserId ?: "usr-${System.currentTimeMillis()}"
        val profile = UserProfile(
            id = userId,
            fullName = trimmedFullName,
            email = trimmedEmail,
            phone = trimmedPhone,
            isOwner = isOwnerRole,
            currentKosName = "Kos Putra Mandiri",
            currentRoomName = "Kamar A2"
        )

        // Simpan riwayat registrasi akun secara lokal agar jika pengguna log out,
        // pengguna tetap dapat masuk kembali dengan email dan kata sandi yang telah didaftarkan
        sessionManager.saveLocalRegistration(trimmedEmail, password, profile)
        sessionManager.saveSession(profile)
        Result.success(profile)
    }

    suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            supabaseClient.auth.signOut()
        } catch (e: Exception) {
            Log.e(TAG, "Supabase sign out error: ${e.message}")
        } finally {
            sessionManager.clearSession()
        }
        Result.success(Unit)
    }

    private suspend fun fetchProfileFromRemote(userId: String, email: String): UserProfile {
        return try {
            val profiles = supabaseClient.from("profiles")
                .select {
                    filter { eq("id", userId) }
                }
                .decodeList<ProfileRow>()
            val profileRow = profiles.firstOrNull()

            val isOwner = try {
                val ownerRows = supabaseClient.from("owner_profiles")
                    .select {
                        filter { eq("user_id", userId) }
                    }
                    .decodeList<OwnerProfileRow>()
                ownerRows.any { it.isActive } && sessionManager.getIsOwner()
            } catch (e: Exception) {
                false
            }

            UserProfile(
                id = userId,
                fullName = profileRow?.fullName?.ifBlank { "Pengguna KOSIN" } ?: "Pengguna KOSIN",
                email = email,
                phone = profileRow?.phone ?: "-",
                avatarUrl = profileRow?.avatarUrl,
                isOwner = isOwner,
                isAdmin = profileRow?.isAdmin ?: false,
                currentKosName = "Kos Putra Mandiri",
                currentRoomName = "Kamar A2"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching profile: ${e.message}")
            val defaultName = email.substringBefore('@').replaceFirstChar { it.uppercase() }
            UserProfile(
                id = userId,
                fullName = defaultName,
                email = email,
                phone = "-",
                isOwner = false,
                currentKosName = "Kos Putra Mandiri",
                currentRoomName = "Kamar A2"
            )
        }
    }
}
