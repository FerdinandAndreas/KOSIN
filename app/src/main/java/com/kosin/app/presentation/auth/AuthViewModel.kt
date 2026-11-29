package com.kosin.app.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.core.security.AuthSecurityException
import com.kosin.app.core.util.PasswordValidator
import com.kosin.app.core.util.PhoneValidator
import com.kosin.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface AuthUiState {
    object Idle : AuthUiState
    object Loading : AuthUiState
    data class Success(val message: String) : AuthUiState
    data class Error(val message: String) : AuthUiState
    data class Suspended(
        val remainingMinutes: Long = 5,
        val email: String = "",
        val message: String = "Terlalu banyak percobaan login. Silakan coba kembali nanti."
    ) : AuthUiState
}

sealed interface ResetPasswordUiState {
    object Idle : ResetPasswordUiState
    object Loading : ResetPasswordUiState
    data class Success(val message: String) : ResetPasswordUiState
    data class Error(val message: String) : ResetPasswordUiState
}

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _resetPasswordState = MutableStateFlow<ResetPasswordUiState>(ResetPasswordUiState.Idle)
    val resetPasswordState: StateFlow<ResetPasswordUiState> = _resetPasswordState.asStateFlow()

    private var countdownJob: Job? = null

    init {
        checkDeviceSuspension()
    }

    /**
     * Memeriksa apakah perangkat saat ini sedang dibatasi (5 menit untuk pertama kali, 15 menit jika berulang).
     */
    fun checkDeviceSuspension() {
        viewModelScope.launch {
            val lockout = authRepository.checkDeviceLockoutStatus()
            if (lockout.isLocked) {
                _uiState.value = AuthUiState.Suspended(
                    remainingMinutes = lockout.remainingMinutes,
                    message = "Terlalu banyak percobaan login. Silakan coba kembali nanti."
                )
                startLockoutCountdown(lockout.remainingMinutes)
            } else if (_uiState.value is AuthUiState.Suspended) {
                _uiState.value = AuthUiState.Idle
            }
        }
    }

    fun checkEmailSuspension(email: String = "") {
        checkDeviceSuspension()
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank()) {
            _uiState.value = AuthUiState.Error("Alamat email wajib diisi.")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.value = AuthUiState.Error("Format alamat email tidak valid.")
            return
        }
        if (password.isBlank()) {
            _uiState.value = AuthUiState.Error("Kata sandi wajib diisi.")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = authRepository.signIn(trimmedEmail, password)
            result.fold(
                onSuccess = {
                    countdownJob?.cancel()
                    _uiState.value = AuthUiState.Success("Berhasil masuk ke akun!")
                    onSuccess()
                },
                onFailure = { error ->
                    if (error is AuthSecurityException.DeviceSuspended || error is AuthSecurityException.AccountSuspended) {
                        val remaining = when (error) {
                            is AuthSecurityException.DeviceSuspended -> error.remainingMinutes
                            is AuthSecurityException.AccountSuspended -> error.remainingMinutes
                            else -> 5L
                        }
                        _uiState.value = AuthUiState.Suspended(
                            remainingMinutes = remaining,
                            message = "Terlalu banyak percobaan login. Silakan coba kembali nanti."
                        )
                        startLockoutCountdown(remaining)
                    } else if (error is AuthSecurityException.NetworkUnavailable || error is AuthSecurityException.ServerRateLimited) {
                        _uiState.value = AuthUiState.Error(
                            error.message ?: "Terjadi kendala koneksi atau batas permintaan server."
                        )
                    } else {
                        val errMsg = error.message.orEmpty()
                        if (errMsg.contains("confirm", ignoreCase = true) || errMsg.contains("verification", ignoreCase = true)) {
                            _uiState.value = AuthUiState.Error(errMsg)
                        } else {
                            _uiState.value = AuthUiState.Error("Email atau kata sandi yang Anda masukkan salah")
                        }
                    }
                }
            )
        }
    }

    private fun startLockoutCountdown(initialMinutes: Long) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            var currentMinutes = initialMinutes
            while (currentMinutes > 0) {
                delay(10_000L)
                val status = authRepository.checkDeviceLockoutStatus()
                if (status.isLocked) {
                    currentMinutes = status.remainingMinutes
                    _uiState.value = AuthUiState.Suspended(
                        remainingMinutes = currentMinutes,
                        message = "Terlalu banyak percobaan login. Silakan coba kembali dalam $currentMinutes menit."
                    )
                } else {
                    _uiState.value = AuthUiState.Idle
                    break
                }
            }
        }
    }

    /**
     * Fitur Lupa Kata Sandi: Mengirimkan tautan reset kata sandi ke email pengguna via Firebase.
     */
    fun sendPasswordReset(email: String, onSent: () -> Unit) {
        val trimmed = email.trim()
        if (trimmed.isBlank()) {
            _resetPasswordState.value = ResetPasswordUiState.Error("Masukkan alamat email akun Anda terlebih dahulu.")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            _resetPasswordState.value = ResetPasswordUiState.Error("Format alamat email tidak valid (contoh: nama@email.com).")
            return
        }

        viewModelScope.launch {
            _resetPasswordState.value = ResetPasswordUiState.Loading
            val result = authRepository.resetPassword(trimmed)
            result.fold(
                onSuccess = {
                    val infoMsg = "Permintaan reset kata sandi telah dikirim ke $trimmed. " +
                        "Periksa Kotak Masuk atau folder Spam untuk tautan ubah kata sandi (bukan kode angka)."
                    _resetPasswordState.value = ResetPasswordUiState.Success(infoMsg)
                    onSent()
                },
                onFailure = { error ->
                    _resetPasswordState.value = ResetPasswordUiState.Error(
                        error.message ?: "Gagal mengirim tautan pemulihan. Silakan coba lagi."
                    )
                }
            )
        }
    }

    fun clearResetPasswordState() {
        _resetPasswordState.value = ResetPasswordUiState.Idle
    }

    fun register(
        fullName: String,
        email: String,
        phone: String,
        gender: String = "Laki-laki",
        password: String,
        role: String = "general",
        onSuccess: () -> Unit
    ) {
        val trimmedFullName = fullName.trim()
        if (trimmedFullName.isBlank()) {
            _uiState.value = AuthUiState.Error("Nama lengkap wajib diisi.")
            return
        }
        if (trimmedFullName.length < 3) {
            _uiState.value = AuthUiState.Error("Nama lengkap minimal 3 karakter.")
            return
        }

        val trimmedEmail = email.trim()
        if (trimmedEmail.isBlank()) {
            _uiState.value = AuthUiState.Error("Alamat email wajib diisi.")
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(trimmedEmail).matches()) {
            _uiState.value = AuthUiState.Error("Format alamat email tidak valid (contoh: nama@email.com).")
            return
        }

        val phoneCheck = PhoneValidator.validateIndonesianPhone(phone)
        if (!phoneCheck.isValid || phoneCheck.normalizedE164.isNullOrBlank()) {
            _uiState.value = AuthUiState.Error(
                phoneCheck.errorMessage ?: "Nomor WhatsApp / HP tidak valid."
            )
            return
        }

        // Validasi kata sandi dinamis (uji nilai persis tanpa silent .trim()):
        val passwordValidation = PasswordValidator.validate(password)
        if (!passwordValidation.isValid) {
            _uiState.value = AuthUiState.Error(
                passwordValidation.errorMessage ?: "Kata sandi belum memenuhi ketentuan."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val isOwnerRole = role == "owner"
            val result = authRepository.signUp(
                fullName = trimmedFullName,
                email = trimmedEmail,
                phone = phoneCheck.normalizedE164,
                gender = gender,
                password = password,
                isOwnerRole = isOwnerRole
            )
            result.fold(
                onSuccess = {
                    _uiState.value = AuthUiState.Success("Pendaftaran berhasil!")
                    onSuccess()
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState.Error(
                        error.localizedMessage ?: "Pendaftaran gagal. Silakan coba lagi."
                    )
                }
            )
        }
    }

    fun resetState() {
        if (_uiState.value is AuthUiState.Suspended) return
        _uiState.value = AuthUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
    }
}
