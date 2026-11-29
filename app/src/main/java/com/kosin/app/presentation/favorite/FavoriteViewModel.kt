package com.kosin.app.presentation.favorite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.repository.PropertyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface FavoriteUiState {
    object Loading : FavoriteUiState
    data class Success(
        val allFavorites: List<KosUiModel>,
        val filteredFavorites: List<KosUiModel>,
        val totalSemua: Int,
        val totalTersedia: Int,
        val totalPenuh: Int
    ) : FavoriteUiState
}

@HiltViewModel
class FavoriteViewModel @Inject constructor(
    private val propertyRepository: PropertyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<FavoriteUiState>(FavoriteUiState.Loading)
    val uiState: StateFlow<FavoriteUiState> = _uiState.asStateFlow()

    private val _selectedStatusFilter = MutableStateFlow("Semua")
    val selectedStatusFilter: StateFlow<String> = _selectedStatusFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private var cachedFavorites: List<KosUiModel> = emptyList()

    init {
        observeFavorites()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            propertyRepository.ensureFavoritesLoaded()
            combine(
                propertyRepository.favoriteIds,
                propertyRepository.createdProperties
            ) { favIds, _ -> favIds }
                .collect { favIds ->
                    loadFavoriteItems(favIds)
                }
        }
    }

    fun refreshFavorites() {
        viewModelScope.launch {
            propertyRepository.refreshFavoritesFromCloud()
            if (_uiState.value is FavoriteUiState.Success) {
                loadFavoriteItems(propertyRepository.favoriteIds.value)
            }
        }
    }

    private suspend fun loadFavoriteItems(favIds: Set<String>) {
        try {
            cachedFavorites = propertyRepository.getFavoriteProperties(favIds)
        } catch (_: Exception) {
            cachedFavorites = propertyRepository.getFallbackMadiunProperties()
                .filter { favIds.contains(it.id) }
                .map { it.copy(isFavorite = true) }
        }
        applyFilters()
    }

    fun onStatusFilterChange(status: String) {
        _selectedStatusFilter.value = status
        applyFilters()
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        applyFilters()
    }

    private fun applyFilters() {
        val allFavs = cachedFavorites
        val status = _selectedStatusFilter.value
        val query = _searchQuery.value.trim().lowercase()

        val totalSemua = allFavs.size
        val totalTersedia = allFavs.count { it.availableRooms > 0 }
        val totalPenuh = allFavs.count { it.availableRooms <= 0 }

        // Filter status kamar (Semua / Tersedia / Penuh)
        val statusFiltered = when (status) {
            "Tersedia" -> allFavs.filter { it.availableRooms > 0 }
            "Penuh" -> allFavs.filter { it.availableRooms <= 0 }
            else -> allFavs
        }

        // Filter pencarian nama kos secara real-time
        val finalFiltered = if (query.isBlank()) {
            statusFiltered
        } else {
            statusFiltered.filter { kos ->
                kos.name.lowercase().contains(query) ||
                kos.address.lowercase().contains(query) ||
                kos.district.lowercase().contains(query) ||
                kos.facilities.any { it.lowercase().contains(query) }
            }
        }

        _uiState.value = FavoriteUiState.Success(
            allFavorites = allFavs,
            filteredFavorites = finalFiltered,
            totalSemua = totalSemua,
            totalTersedia = totalTersedia,
            totalPenuh = totalPenuh
        )
    }

    fun toggleFavorite(kosId: String) {
        propertyRepository.toggleFavorite(kosId)
    }
}
