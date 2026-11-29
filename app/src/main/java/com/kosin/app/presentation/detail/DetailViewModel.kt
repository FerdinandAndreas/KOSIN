package com.kosin.app.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.data.local.SessionManager
import com.kosin.app.data.model.UserProfile
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.repository.PropertyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val propertyRepository: PropertyRepository,
    sessionManager: SessionManager
) : ViewModel() {

    private val _kos = MutableStateFlow<KosUiModel?>(null)
    val kos: StateFlow<KosUiModel?> = _kos.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isSubmittingInquiry = MutableStateFlow(false)
    val isSubmittingInquiry: StateFlow<Boolean> = _isSubmittingInquiry.asStateFlow()

    private val _inquiryError = MutableStateFlow<String?>(null)
    val inquiryError: StateFlow<String?> = _inquiryError.asStateFlow()

    val currentUserProfile: StateFlow<UserProfile?> = sessionManager.userSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            propertyRepository.favoriteIds.collect { favIds ->
                _kos.value?.let { current ->
                    _kos.value = current.copy(isFavorite = favIds.contains(current.id))
                }
            }
        }
    }

    fun loadKosDetail(kosId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = propertyRepository.getPropertyDetail(kosId)
            _kos.value = result
            _isLoading.value = false
        }
    }

    fun toggleFavorite(kosId: String) {
        propertyRepository.toggleFavorite(kosId)
        val isFav = propertyRepository.isFavorite(kosId)
        _kos.value = _kos.value?.copy(isFavorite = isFav)
    }

    fun clearInquiryError() {
        _inquiryError.value = null
    }

    fun submitInquiry(
        kos: KosUiModel,
        applicantName: String,
        applicantPhone: String,
        message: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmittingInquiry.value = true
            _inquiryError.value = null
            propertyRepository.submitInquiry(
                kos = kos,
                applicantName = applicantName,
                applicantPhone = applicantPhone,
                message = message
            ).fold(
                onSuccess = {
                    _isSubmittingInquiry.value = false
                    onSuccess()
                },
                onFailure = { err ->
                    _isSubmittingInquiry.value = false
                    _inquiryError.value = err.message ?: "Gagal mengirim pengajuan minat."
                }
            )
        }
    }
}
