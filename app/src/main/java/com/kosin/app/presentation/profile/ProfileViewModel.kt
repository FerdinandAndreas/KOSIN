package com.kosin.app.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.data.model.UserProfile
import com.kosin.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ProfileUiState {
    object Loading : ProfileUiState
    object Guest : ProfileUiState
    data class LoggedIn(val profile: UserProfile) : ProfileUiState
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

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

    fun loginDemoUser(
        fullName: String = "Kuswanto Hadi",
        email: String = "kuswanto.hw@gmail.com",
        phone: String = "0812-9876-5432"
    ) {
        viewModelScope.launch {
            _uiState.value = ProfileUiState.Loading
            authRepository.signIn(email, "demo123456")
        }
    }

    fun updateUserAvatar(avatarUrl: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            authRepository.updateUserAvatar(avatarUrl)
            onComplete()
        }
    }
}
