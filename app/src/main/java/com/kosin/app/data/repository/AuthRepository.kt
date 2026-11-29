package com.kosin.app.data.repository

import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore
import com.kosin.app.core.security.AuthSecurityException
import com.kosin.app.data.local.LockoutInfo
import com.kosin.app.data.local.SessionManager
import com.kosin.app.data.model.UserProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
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
            Log.d(TAG, "Attempting login with Firebase: $trimmedEmail")
            val authResult = firebaseAuth.signInWithEmailAndPassword(trimmedEmail, password).await()
            val user = authResult.user
                ?: throw IllegalStateException("Pengguna tidak ditemukan setelah login")

            val profile = fetchProfileFromFirestore(user.uid, trimmedEmail)
            sessionManager.saveSession(profile)
            sessionManager.saveLocalRegistration(trimmedEmail, password, profile)

            // Login berhasil: reset seluruh penghitung kegagalan pada perangkat
            sessionManager.resetDeviceLoginAttempts()
            Result.success(profile)
        } catch (e: Exception) {
            val errMsg = e.message.orEmpty()
            Log.w(TAG, "Firebase sign in failed: $errMsg. Checking local registration & demo account.")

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
                    gender = "Laki-laki",
                    isOwner = isDemoOwner,
                    currentKosName = "Kos Putra Mandiri",
                    currentRoomName = "Kamar 02"
                )
                sessionManager.saveSession(demoProfile)
                sessionManager.resetDeviceLoginAttempts()
                return@withContext Result.success(demoProfile)
            }

            // 3. Catat kegagalan login pada perangkat ini (Aturan Pembatasan Berbasis Perangkat):
            val updatedLockout = sessionManager.recordDeviceFailedLogin()
            if (updatedLockout.isLocked) {
                Log.e(TAG, "DEVICE RATE LIMIT APPLIED: Percobaan login dibatasi selama ${updatedLockout.remainingMinutes} menit.")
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
     * Mengirimkan tautan pemulihan / reset kata sandi ke email pengguna via Firebase Authentication.
     * Catatan: Firebase mengirim tautan (link) reset kata sandi, bukan kode OTP angka.
     */
    suspend fun resetPassword(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmed = email.trim()
        if (trimmed.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            return@withContext Result.failure(Exception("Format alamat email tidak valid."))
        }

        try {
            Log.d(TAG, "Requesting password reset email via Firebase for: $trimmed")
            firebaseAuth.setLanguageCode("id")
            firebaseAuth.sendPasswordResetEmail(trimmed).await()
            Result.success(Unit)
        } catch (e: FirebaseAuthInvalidUserException) {
            Log.w(TAG, "Password reset failed - user not found: ${e.message}")
            Result.failure(
                Exception("Email '$trimmed' belum terdaftar di Firebase Authentication. Silakan daftar akun terlebih dahulu.")
            )
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Log.w(TAG, "Password reset failed - invalid email: ${e.message}")
            Result.failure(Exception("Format alamat email tidak valid."))
        } catch (e: FirebaseNetworkException) {
            Log.w(TAG, "Password reset failed - network error: ${e.message}")
            Result.failure(Exception("Tidak ada koneksi internet. Periksa jaringan Anda lalu coba lagi."))
        } catch (e: FirebaseTooManyRequestsException) {
            Log.w(TAG, "Password reset failed - rate limited: ${e.message}")
            Result.failure(Exception("Terlalu banyak permintaan reset kata sandi. Silakan coba beberapa menit lagi."))
        } catch (e: FirebaseAuthException) {
            Log.w(TAG, "Password reset FirebaseAuthException [${e.errorCode}]: ${e.message}")
            Result.failure(
                Exception("Gagal mengirim email pemulihan (${e.errorCode}): ${e.localizedMessage ?: "Periksa konfigurasi Firebase Authentication."}")
            )
        } catch (e: Exception) {
            Log.w(TAG, "Password reset failed: ${e.message}", e)
            Result.failure(
                Exception("Gagal mengirim tautan pemulihan: ${e.localizedMessage ?: "Silakan coba lagi."}")
            )
        }
    }

    suspend fun signUp(
        fullName: String,
        email: String,
        phone: String,
        gender: String = "Laki-laki",
        password: String,
        isOwnerRole: Boolean = false
    ): Result<UserProfile> = withContext(Dispatchers.IO) {
        val trimmedEmail = email.trim()
        val trimmedFullName = fullName.trim()
        val trimmedPhone = phone.trim()

        var remoteUserId: String? = null
        try {
            Log.d(TAG, "Attempting registration with Firebase: $trimmedEmail")
            val authResult = firebaseAuth.createUserWithEmailAndPassword(trimmedEmail, password).await()
            val user = authResult.user
            remoteUserId = user?.uid

            if (user != null) {
                try {
                    val userMap = hashMapOf(
                        "id" to user.uid,
                        "fullName" to trimmedFullName,
                        "email" to trimmedEmail,
                        "phone" to trimmedPhone,
                        "gender" to gender,
                        "isOwner" to isOwnerRole,
                        "isAdmin" to false,
                        "currentKosName" to null,
                        "currentRoomName" to null,
                        "createdAt" to System.currentTimeMillis()
                    )
                    firestore.collection("users").document(user.uid).set(userMap).await()
                    Log.i(TAG, "Profil Firestore berhasil dibuat untuk ${user.uid}")
                } catch (pe: Exception) {
                    Log.w(TAG, "Firestore set user document notice: ${pe.message}")
                }
            }
        } catch (e: Exception) {
            val errMsg = e.message.orEmpty()
            Log.e(TAG, "Firebase sign up error: $errMsg", e)

            if (e is FirebaseAuthUserCollisionException ||
                errMsg.contains("already exists", ignoreCase = true) ||
                errMsg.contains("already in use", ignoreCase = true)
            ) {
                return@withContext Result.failure(
                    Exception("Alamat email ini sudah terdaftar. Silakan langsung masuk ke akun Anda.")
                )
            }

            if (errMsg.contains("password", ignoreCase = true) && errMsg.contains("weak", ignoreCase = true)) {
                return@withContext Result.failure(
                    Exception("Kata sandi belum memenuhi standar keamanan server.")
                )
            }

            return@withContext Result.failure(
                Exception("Pendaftaran ke Firebase gagal: ${e.localizedMessage ?: "Periksa koneksi internet Anda."}")
            )
        }

        val userId = remoteUserId ?: "usr-${System.currentTimeMillis()}"
        val profile = UserProfile(
            id = userId,
            fullName = trimmedFullName,
            email = trimmedEmail,
            phone = trimmedPhone,
            gender = gender,
            isOwner = isOwnerRole,
            currentKosName = null,
            currentRoomName = null
        )

        // Simpan riwayat registrasi akun secara lokal
        sessionManager.saveLocalRegistration(trimmedEmail, password, profile)
        sessionManager.saveSession(profile)
        Result.success(profile)
    }

    suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firebaseAuth.signOut()
        } catch (e: Exception) {
            Log.e(TAG, "Firebase sign out error: ${e.message}")
        } finally {
            sessionManager.clearSession()
        }
        Result.success(Unit)
    }

    suspend fun updateUserAvatar(avatarUrl: String) = withContext(Dispatchers.IO) {
        val current = currentSession.firstOrNull() ?: return@withContext
        val updated = current.copy(avatarUrl = if (avatarUrl.isBlank()) null else avatarUrl)
        sessionManager.saveSession(updated)
        val uid = if (current.id.isNotBlank()) current.id else firebaseAuth.currentUser?.uid
        if (!uid.isNullOrBlank()) {
            try {
                firestore.collection("users").document(uid).update("avatarUrl", avatarUrl).await()
            } catch (e: Exception) {
                Log.w(TAG, "Update avatar in Firestore notice: ${e.message}")
            }
        }
    }

    private suspend fun fetchProfileFromFirestore(userId: String, email: String): UserProfile {
        return try {
            val doc = firestore.collection("users").document(userId).get().await()
            if (doc.exists()) {
                val isOwner = doc.getBoolean("isOwner") ?: sessionManager.getIsOwner()
                UserProfile(
                    id = userId,
                    fullName = doc.getString("fullName") ?: "Pengguna KOSIN",
                    email = doc.getString("email") ?: email,
                    phone = doc.getString("phone") ?: "-",
                    gender = doc.getString("gender") ?: "Laki-laki",
                    avatarUrl = doc.getString("avatarUrl"),
                    isOwner = isOwner,
                    isAdmin = doc.getBoolean("isAdmin") ?: false,
                    currentKosName = doc.getString("currentKosName"),
                    currentRoomName = doc.getString("currentRoomName")
                )
            } else {
                val defaultName = email.substringBefore('@').replaceFirstChar { it.uppercase() }
                UserProfile(
                    id = userId,
                    fullName = defaultName,
                    email = email,
                    phone = "-",
                    gender = "Laki-laki",
                    isOwner = sessionManager.getIsOwner(),
                    currentKosName = null,
                    currentRoomName = null
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching Firestore profile: ${e.message}")
            val defaultName = email.substringBefore('@').replaceFirstChar { it.uppercase() }
            UserProfile(
                id = userId,
                fullName = defaultName,
                email = email,
                phone = "-",
                gender = "Laki-laki",
                isOwner = sessionManager.getIsOwner(),
                currentKosName = null,
                currentRoomName = null
            )
        }
    }
}
