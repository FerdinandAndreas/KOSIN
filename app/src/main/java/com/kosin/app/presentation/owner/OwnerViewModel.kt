package com.kosin.app.presentation.owner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.data.local.SessionManager
import com.kosin.app.data.model.UserProfile
import com.kosin.app.data.repository.PropertyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface OwnerUiState {
    object Loading : OwnerUiState
    data class Success(val properties: List<OwnerPropertyItem>) : OwnerUiState
    data class Error(val message: String) : OwnerUiState
}

@HiltViewModel
class OwnerViewModel @Inject constructor(
    private val propertyRepository: PropertyRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    val currentProfile: StateFlow<UserProfile?> = sessionManager.userSession
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _uiState = MutableStateFlow<OwnerUiState>(OwnerUiState.Loading)
    val uiState: StateFlow<OwnerUiState> = _uiState.asStateFlow()

    init {
        loadOwnerProperties()
    }

    fun loadOwnerProperties() {
        viewModelScope.launch {
            _uiState.value = OwnerUiState.Loading
            try {
                val profile = sessionManager.userSession.firstOrNull()
                val ownerId = profile?.id.orEmpty()
                val published = propertyRepository.getOwnerProperties(ownerId)
                val ownerItems = published.map { kos ->
                    OwnerPropertyItem(
                        id = kos.id,
                        name = kos.name,
                        propertyType = kos.propertyType,
                        district = kos.district,
                        address = kos.address,
                        totalRooms = kos.totalRooms,
                        occupiedRooms = (kos.totalRooms - kos.availableRooms).coerceAtLeast(0),
                        availableRooms = kos.availableRooms,
                        priceMonthly = kos.priceIdr,
                        imageUrl = kos.imageUrl,
                        isCatalogActive = true
                    )
                }
                _uiState.value = OwnerUiState.Success(ownerItems)
            } catch (e: Exception) {
                _uiState.value = OwnerUiState.Error(e.message ?: "Gagal memuat data properti pemilik")
            }
        }
    }

    suspend fun publishNewProperty(formData: PropertyFormData): Result<com.kosin.app.data.remote.dto.KosUiModel> {
        val profile = sessionManager.userSession.firstOrNull()
        val ownerId = profile?.id.orEmpty()
        val ownerName = profile?.fullName ?: "Pemilik Kos Madiun"

        val result = propertyRepository.createProperty(
            ownerId = ownerId,
            ownerName = ownerName,
            name = formData.name,
            propertyType = formData.genderType,
            category = formData.buildingCategory,
            description = formData.description,
            address = formData.address,
            district = formData.district,
            latitude = formData.latitude,
            longitude = formData.longitude,
            priceMonthly = formData.minPrice,
            depositPrice = formData.depositPrice,
            facilities = formData.facilities.toList(),
            rules = formData.rules.toList(),
            photoUris = formData.photoUris.toList()
        )
        loadOwnerProperties()
        return result
    }
}
