package com.kosin.app.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.data.local.NotificationPrivacySettings
import com.kosin.app.data.local.SessionManager
import com.kosin.app.data.model.UserProfile
import com.kosin.app.data.remote.dto.KosInquiryItem
import com.kosin.app.data.repository.AuthRepository
import com.kosin.app.data.repository.PropertyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ProfileUiState {
    object Loading : ProfileUiState
    object Guest : ProfileUiState
    data class LoggedIn(val profile: UserProfile) : ProfileUiState
}

sealed interface InquiryHistoryUiState {
    object Loading : InquiryHistoryUiState
    data class Success(val items: List<KosInquiryItem>) : InquiryHistoryUiState
    data class Error(val message: String) : InquiryHistoryUiState
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val propertyRepository: PropertyRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _inquiryHistoryState = MutableStateFlow<InquiryHistoryUiState>(InquiryHistoryUiState.Loading)
    val inquiryHistoryState: StateFlow<InquiryHistoryUiState> = _inquiryHistoryState.asStateFlow()

    val notificationPrivacySettings: StateFlow<NotificationPrivacySettings> =
        sessionManager.notificationPrivacySettings
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationPrivacySettings())

    init {
        observeSession()
    }

    private fun observeSession() {
        viewModelScope.launch {
            authRepository.currentSession.collect { session ->
                if (session == null) {
                    _uiState.value = ProfileUiState.Guest
                } else {
                    _uiState.value = ProfileUiState.LoggedIn(session)
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            _uiState.value = ProfileUiState.Loading
            authRepository.signOut()
            _uiState.value = ProfileUiState.Guest
        }
    }

    fun updateUserAvatar(avatarUrl: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            authRepository.updateUserAvatar(avatarUrl)
            onComplete()
        }
    }

    fun loadInquiries() {
        viewModelScope.launch {
            _inquiryHistoryState.value = InquiryHistoryUiState.Loading
            propertyRepository.getUserInquiries().fold(
                onSuccess = { list ->
                    _inquiryHistoryState.value = InquiryHistoryUiState.Success(list)
                },
                onFailure = { err ->
                    _inquiryHistoryState.value = InquiryHistoryUiState.Error(
                        err.message ?: "Gagal memuat riwayat pengajuan kos."
                    )
                }
            )
        }
    }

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

    fun saveNotificationPrivacySettings(
        inquiryEnabled: Boolean,
        promoEnabled: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            sessionManager.saveUserNotificationPrivacySettings(
                inquiryEnabled = inquiryEnabled,
                promoEnabled = promoEnabled
            )
            onComplete()
        }
    }
}
