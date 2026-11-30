package com.kosin.app.data.repository

import com.google.firebase.FirebaseNetworkException
import com.kosin.app.core.util.AppLogger as Log
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.firestore.FirebaseFirestore
import com.kosin.app.BuildConfig
import com.kosin.app.core.security.AuthSecurityException
import com.kosin.app.core.util.PasswordValidator
import com.kosin.app.data.local.LockoutInfo
import com.kosin.app.data.local.SessionManager
import com.kosin.app.data.model.UserProfile
import kotlinx.coroutines.CancellationException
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
        private const val ACTION_REGISTER = "register"
        private const val ACTION_RESET_PASSWORD = "reset_password"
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

        // Bersihkan sisa kunci kredensial plaintext legacy bila masih ada dari versi terdahulu
        sessionManager.scrubLegacyCredentials()

        // 1. Cek apakah perangkat saat ini sedang dibatasi (5 menit / 15 menit)
        val deviceLockout = sessionManager.getDeviceLockoutInfo()
        if (deviceLockout.isLocked) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Login ditolak: Perangkat sedang dibatasi (${deviceLockout.remainingMinutes} menit tersisa)")
            }
            return@withContext Result.failure(
                AuthSecurityException.DeviceSuspended(deviceLockout.remainingMinutes)
            )
        }

        try {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Attempting login with Firebase Auth")
            }
            val authResult = firebaseAuth.signInWithEmailAndPassword(trimmedEmail, password).await()
            val user = authResult.user
                ?: throw IllegalStateException("Pengguna tidak ditemukan setelah login")

            val profile = fetchProfileFromFirestore(user.uid, user.email ?: trimmedEmail)
            sessionManager.saveSession(profile)

            // Login berhasil: reset seluruh penghitung kegagalan pada perangkat
            sessionManager.resetDeviceLoginAttempts()
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseNetworkException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Firebase sign in network error: ${e.message}")
            }
            Result.failure(AuthSecurityException.NetworkUnavailable)
        } catch (e: FirebaseTooManyRequestsException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Firebase sign in throttled: ${e.message}")
            }
            Result.failure(AuthSecurityException.ServerRateLimited)
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Firebase sign in failed: ${e.javaClass.simpleName}")
            }

            // Catat kegagalan login pada perangkat ini (Aturan Pembatasan Berbasis Perangkat)
            val updatedLockout = sessionManager.recordDeviceFailedLogin()
            if (updatedLockout.isLocked) {
                if (BuildConfig.DEBUG) {
                    Log.e(TAG, "DEVICE RATE LIMIT APPLIED: ${updatedLockout.remainingMinutes} menit.")
                }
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
     * Menggunakan respons netral seragam di klien & server untuk mencegah enumerasi akun.
     */
    suspend fun resetPassword(email: String): Result<Unit> = withContext(Dispatchers.IO) {
        val trimmed = email.trim()
        if (trimmed.isBlank() || !android.util.Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            return@withContext Result.failure(Exception("Format alamat email tidak valid."))
        }

        val actionLockout = sessionManager.checkActionRateLimit(ACTION_RESET_PASSWORD)
        if (actionLockout.isLocked) {
            return@withContext Result.failure(
                Exception("Terlalu banyak permintaan reset kata sandi. Silakan coba lagi dalam ${actionLockout.remainingMinutes} menit.")
            )
        }

        try {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Requesting password reset email via Firebase")
            }
            firebaseAuth.setLanguageCode("id")
            firebaseAuth.sendPasswordResetEmail(trimmed).await()
            sessionManager.recordActionAttempt(ACTION_RESET_PASSWORD, maxAttempts = 5, windowMillis = 5 * 60_000L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseAuthInvalidUserException) {
            // Tetap kembalikan respons netral bila proteksi enumerasi di Console tidak aktif.
            sessionManager.recordActionAttempt(ACTION_RESET_PASSWORD, maxAttempts = 5, windowMillis = 5 * 60_000L)
            Result.success(Unit)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Password reset failed - invalid email: ${e.message}")
            }
            Result.failure(Exception("Format alamat email tidak valid."))
        } catch (e: FirebaseNetworkException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Password reset failed - network error: ${e.message}")
            }
            Result.failure(Exception("Tidak ada koneksi internet. Periksa jaringan Anda lalu coba lagi."))
        } catch (e: FirebaseTooManyRequestsException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Password reset failed - rate limited: ${e.message}")
            }
            Result.failure(Exception("Terlalu banyak permintaan reset kata sandi. Silakan coba beberapa menit lagi."))
        } catch (e: FirebaseAuthException) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Password reset FirebaseAuthException [${e.errorCode}]")
            }
            Result.failure(
                Exception("Gagal mengirim tautan pemulihan (${e.errorCode}). Silakan coba lagi nanti.")
            )
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.w(TAG, "Password reset failed: ${e.message}")
            }
            Result.failure(
                Exception("Gagal mengirim tautan pemulihan: ${e.localizedMessage ?: "Silakan coba lagi."}")
            )
        }
    }

    suspend fun changePassword(oldPassword: String, newPassword: String): Result<Unit> = withContext(Dispatchers.IO) {
        val user = firebaseAuth.currentUser
            ?: return@withContext Result.failure(Exception("Silakan masuk ke akun terlebih dahulu."))
        val email = user.email?.takeIf { it.isNotBlank() }
            ?: return@withContext Result.failure(Exception("Email akun tidak ditemukan."))
        if (oldPassword.isBlank()) {
            return@withContext Result.failure(Exception("Kata sandi lama wajib diisi."))
        }
        val validation = PasswordValidator.validate(newPassword)
        if (!validation.isValid) {
            return@withContext Result.failure(
                Exception(validation.errorMessage ?: "Kata sandi baru belum memenuhi ketentuan.")
            )
        }
        if (oldPassword == newPassword) {
            return@withContext Result.failure(
                Exception("Kata sandi baru harus berbeda dari kata sandi lama.")
            )
        }

        try {
            val credential = EmailAuthProvider.getCredential(email, oldPassword)
            user.reauthenticate(credential).await()
            user.updatePassword(newPassword).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("Kata sandi lama yang Anda masukkan salah."))
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(Exception("Sesi login Anda sudah kedaluwarsa. Silakan masuk ulang lalu coba kembali."))
        } catch (_: FirebaseNetworkException) {
            Result.failure(Exception("Tidak ada koneksi internet. Periksa jaringan Anda lalu coba lagi."))
        } catch (_: FirebaseTooManyRequestsException) {
            Result.failure(Exception("Terlalu banyak percobaan. Silakan tunggu beberapa saat lagi."))
        } catch (e: FirebaseAuthException) {
            Result.failure(Exception("Gagal memperbarui kata sandi (${e.errorCode})."))
        } catch (e: Exception) {
            Result.failure(Exception(e.localizedMessage ?: "Gagal memperbarui kata sandi."))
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

        sessionManager.scrubLegacyCredentials()

        val registerLockout = sessionManager.checkActionRateLimit(ACTION_REGISTER)
        if (registerLockout.isLocked) {
            return@withContext Result.failure(
                Exception("Terlalu banyak percobaan pendaftaran. Silakan tunggu ${registerLockout.remainingMinutes} menit.")
            )
        }

        try {
            if (BuildConfig.DEBUG) {
                Log.d(TAG, "Attempting registration with Firebase Auth")
            }
            val authResult = firebaseAuth.createUserWithEmailAndPassword(trimmedEmail, password).await()
            val user = authResult.user
                ?: throw IllegalStateException("Gagal membuat akun pengguna di server.")

            // Peran pemilik (isOwner) hanya diaktifkan lewat alur verifikasi/registrasi properti pemilik, bukan eskalasi saat daftar dasar.
            val userMap = hashMapOf(
                "id" to user.uid,
                "fullName" to trimmedFullName,
                "email" to trimmedEmail,
                "phone" to trimmedPhone,
                "gender" to gender,
                "isOwner" to false,
                "isAdmin" to false,
                "currentKosName" to null,
                "currentRoomName" to null,
                "createdAt" to System.currentTimeMillis()
            )
            try {
                firestore.collection("users").document(user.uid).set(userMap).await()
            } catch (pe: CancellationException) {
                throw pe
            } catch (pe: Exception) {
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Firestore set user document notice: ${pe.message}")
                }
            }

            val profile = UserProfile(
                id = user.uid,
                fullName = trimmedFullName,
                email = trimmedEmail,
                phone = trimmedPhone,
                gender = gender,
                isOwner = false,
                isAdmin = false,
                currentKosName = null,
                currentRoomName = null
            )

            sessionManager.saveSession(profile)
            sessionManager.resetActionRateLimit(ACTION_REGISTER)
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val errMsg = e.message.orEmpty()
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Firebase sign up error: ${e.javaClass.simpleName}")
            }

            sessionManager.recordActionAttempt(ACTION_REGISTER, maxAttempts = 5, windowMillis = 5 * 60_000L)

            if (e is FirebaseAuthUserCollisionException ||
                errMsg.contains("already exists", ignoreCase = true) ||
                errMsg.contains("already in use", ignoreCase = true)
            ) {
                return@withContext Result.failure(
                    Exception("Alamat email ini sudah terdaftar. Silakan langsung masuk ke akun Anda.")
                )
            }

            if (e is FirebaseNetworkException) {
                return@withContext Result.failure(
                    Exception("Tidak ada koneksi internet. Pendaftaran memerlukan koneksi aktif.")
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
    }

    suspend fun signOut(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            firebaseAuth.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase sign out error: ${e.message}")
        } finally {
            sessionManager.clearSession()
        }
        Result.success(Unit)
    }

    suspend fun updateUserAvatar(avatarUrl: String) = withContext(Dispatchers.IO) {
        val current = currentSession.firstOrNull()
        val uid = current?.id?.takeIf { it.isNotBlank() } ?: firebaseAuth.currentUser?.uid
        val cleanUrl = avatarUrl.trim()
        if (current != null) {
            val updated = current.copy(avatarUrl = cleanUrl.ifBlank { null })
            sessionManager.saveSession(updated)
        }
        if (!uid.isNullOrBlank()) {
            try {
                firestore.collection("users").document(uid).update("avatarUrl", cleanUrl).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Update avatar in Firestore notice: ${e.message}")
            }
            syncTenantAvatarToLinkedRecords(uid, cleanUrl)
        }
    }

    /**
     * Menyebarkan pembaruan foto profil ke dokumen kamar, room_code, dan tagihan terbuka milik penghuni
     * agar akun pemilik kos selalu menerima foto terbaru tanpa melanggar aturan privasi /users/{uid}.
     */
    private suspend fun syncTenantAvatarToLinkedRecords(uid: String, avatarUrl: String) {
        data class RoomTarget(val propertyId: String, val roomId: String, val roomCode: String)

        val targets = linkedMapOf<String, RoomTarget>()
        try {
            val housing = sessionManager.getTenantHousingContext()
            if (housing.propertyId.isNotBlank() && housing.roomId.isNotBlank()) {
                targets["${housing.propertyId}/${housing.roomId}"] = RoomTarget(
                    propertyId = housing.propertyId,
                    roomId = housing.roomId,
                    roomCode = housing.roomCode
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {}

        try {
            val occupiedRooms = firestore.collectionGroup("rooms")
                .whereEqualTo("tenantUid", uid)
                .get()
                .await()
            for (doc in occupiedRooms.documents) {
                val propId = doc.getString("propertyId").orEmpty()
                    .ifBlank { doc.reference.parent.parent?.id.orEmpty() }
                val roomId = doc.id
                val code = doc.getString("roomCode").orEmpty()
                if (propId.isNotBlank() && roomId.isNotBlank()) {
                    val key = "$propId/$roomId"
                    val existingCode = targets[key]?.roomCode.orEmpty()
                    targets[key] = RoomTarget(
                        propertyId = propId,
                        roomId = roomId,
                        roomCode = code.ifBlank { existingCode }
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Query room untuk sinkronisasi foto profil notice: ${e.message}")
        }

        val roomCodes = linkedSetOf<String>()
        targets.values.forEach { target ->
            if (target.roomCode.isNotBlank()) roomCodes.add(target.roomCode)
            try {
                firestore.collection("properties").document(target.propertyId)
                    .collection("rooms").document(target.roomId)
                    .update(
                        mapOf(
                            "status" to "occupied",
                            "tenantAvatarUrl" to avatarUrl
                        )
                    )
                    .await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Sinkronisasi avatar kamar ${target.roomId} notice: ${e.message}")
            }
        }

        roomCodes.forEach { code ->
            try {
                val codeRef = firestore.collection("room_codes").document(code)
                val codeSnap = codeRef.get().await()
                if (codeSnap.exists() && codeSnap.getString("tenantUid") == uid) {
                    codeRef.update(
                        mapOf(
                            "status" to "occupied",
                            "tenantAvatarUrl" to avatarUrl
                        )
                    ).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {}
        }

        try {
            val invSnap = firestore.collection("invoices")
                .whereEqualTo("tenantUid", uid)
                .get()
                .await()
            for (invDoc in invSnap.documents) {
                val status = invDoc.getString("status").orEmpty()
                if (!status.equals("Lunas", ignoreCase = true)) {
                    try {
                        invDoc.reference.update("tenantAvatarUrl", avatarUrl).await()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {}
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {}
    }

    private suspend fun fetchProfileFromFirestore(userId: String, email: String): UserProfile {
        return try {
            val doc = firestore.collection("users").document(userId).get().await()
            if (doc.exists()) {
                val isOwner = doc.getBoolean("isOwner") ?: false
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
                    isOwner = false,
                    isAdmin = false,
                    currentKosName = null,
                    currentRoomName = null
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (BuildConfig.DEBUG) {
                Log.e(TAG, "Error fetching Firestore profile: ${e.message}")
            }
            val defaultName = email.substringBefore('@').replaceFirstChar { it.uppercase() }
            UserProfile(
                id = userId,
                fullName = defaultName,
                email = email,
                phone = "-",
                gender = "Laki-laki",
                isOwner = false,
                isAdmin = false,
                currentKosName = null,
                currentRoomName = null
            )
        }
    }
}
