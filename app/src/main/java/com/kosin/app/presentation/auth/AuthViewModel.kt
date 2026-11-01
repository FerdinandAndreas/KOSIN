package com.kosin.app.presentation.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.core.security.AuthSecurityException
import com.kosin.app.core.util.PasswordValidator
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

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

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
        if (trimmedEmail.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState.Error("Email atau kata sandi yang Anda masukkan salah")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = authRepository.signIn(trimmedEmail, password.trim())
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
                    } else {
                        _uiState.value = AuthUiState.Error("Email atau kata sandi yang Anda masukkan salah")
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
                delay(60_000L) // Hitung mundur per menit
                val status = authRepository.checkDeviceLockoutStatus()
                if (status.isLocked) {
                    currentMinutes = status.remainingMinutes
                    _uiState.value = AuthUiState.Suspended(
                        remainingMinutes = currentMinutes,
                        message = "Terlalu banyak percobaan login. Silakan coba kembali nanti."
                    )
                } else {
                    _uiState.value = AuthUiState.Idle
                    break
                }
            }
        }
    }

    /**
     * Fitur Lupa Kata Sandi: Mengirimkan tautan reset kata sandi ke email pengguna via Supabase.
     */
    fun sendPasswordReset(email: String, onSent: () -> Unit) {
        val trimmed = email.trim()
        if (trimmed.isBlank()) {
            _uiState.value = AuthUiState.Error("Masukkan alamat email untuk pemulihan kata sandi.")
            return
        }

        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            val result = authRepository.resetPassword(trimmed)
            result.fold(
                onSuccess = {
                    _uiState.value = AuthUiState.Success("Tautan pemulihan kata sandi telah dikirim ke $trimmed. Silakan periksa kotak masuk email Anda.")
                    onSent()
                },
                onFailure = { error ->
                    _uiState.value = AuthUiState.Error(
                        error.localizedMessage ?: "Gagal mengirim email pemulihan. Silakan coba lagi."
                    )
                }
            )
        }
    }

    fun register(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        role: String,
        onSuccess: () -> Unit
    ) {
        if (fullName.isBlank()) {
            _uiState.value = AuthUiState.Error("Nama lengkap wajib diisi.")
            return
        }
        if (email.isBlank()) {
            _uiState.value = AuthUiState.Error("Alamat email wajib diisi.")
            return
        }
        if (phone.isBlank()) {
            _uiState.value = AuthUiState.Error("Nomor WhatsApp / HP wajib diisi.")
            return
        }

        // Validasi kata sandi dinamis:
        // 1. Belum 8 karakter: "Kata sandi minimal 8 karakter."
        // 2. Belum ada huruf besar: "Kata sandi harus mengandung huruf besar."
        // 3. Belum ada angka: "Kata sandi harus mengandung angka."
        // 4. Belum ada simbol: "Kata sandi harus mengandung karakter khusus."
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
                fullName = fullName.trim(),
                email = email.trim(),
                phone = phone.trim(),
                password = password.trim(),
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
        countdownJob?.cancel()
        _uiState.value = AuthUiState.Idle
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
    }
}
