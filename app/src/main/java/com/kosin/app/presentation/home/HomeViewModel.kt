package com.kosin.app.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.repository.PropertyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface HomeUiState {
    object Loading : HomeUiState
    data class Success(
        val allProperties: List<KosUiModel>,
        val filteredProperties: List<KosUiModel>
    ) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val propertyRepository: PropertyRepository
) : ViewModel() {

    // Inisialisasi awal langsung dengan data siap pakai agar layar tidak pernah blank/stuck
    private val initialData = propertyRepository.getFallbackMadiunProperties().map {
        it.copy(isFavorite = propertyRepository.isFavorite(it.id))
    }

    private val _uiState = MutableStateFlow<HomeUiState>(
        HomeUiState.Success(
            allProperties = initialData,
            filteredProperties = initialData
        )
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Semua")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedFeatureFilter = MutableStateFlow<String?>(null)
    val selectedFeatureFilter: StateFlow<String?> = _selectedFeatureFilter.asStateFlow()

    init {
        observeFavorites()
        loadProperties()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            propertyRepository.favoriteIds.collect { favSet ->
                val state = _uiState.value
                if (state is HomeUiState.Success) {
                    val updatedAll = state.allProperties.map {
                        it.copy(isFavorite = favSet.contains(it.id))
                    }
                    val updatedFiltered = state.filteredProperties.map {
                        it.copy(isFavorite = favSet.contains(it.id))
                    }
                    _uiState.value = state.copy(
                        allProperties = updatedAll,
                        filteredProperties = updatedFiltered
                    )
                }
            }
        }
    }

    fun loadProperties() {
        viewModelScope.launch {
            try {
                val data = propertyRepository.getPublishedProperties()
                if (data.isNotEmpty()) {
                    val state = _uiState.value
                    if (state is HomeUiState.Success) {
                        _uiState.value = state.copy(
                            allProperties = data,
                            filteredProperties = data
                        )
                        applyFilter()
                    } else {
                        _uiState.value = HomeUiState.Success(
                            allProperties = data,
                            filteredProperties = data
                        )
                        applyFilter()
                    }
                }
            } catch (e: Exception) {
                // Pertahankan data fallback jika terjadi kegagalan jaringan
                val current = _uiState.value
                if (current !is HomeUiState.Success) {
                    _uiState.value = HomeUiState.Success(
                        allProperties = initialData,
                        filteredProperties = initialData
                    )
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        applyFilter()
    }

    fun onCategorySelect(category: String) {
        _selectedCategory.value = category
        applyFilter()
    }

    fun onFeatureFilterSelect(filterName: String) {
        if (_selectedFeatureFilter.value == filterName) {
            _selectedFeatureFilter.value = null
        } else {
            _selectedFeatureFilter.value = filterName
        }
        applyFilter()
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedCategory.value = "Semua"
        _selectedFeatureFilter.value = null
        applyFilter()
    }

    fun toggleFavorite(kosId: String) {
        propertyRepository.toggleFavorite(kosId)
    }

    private fun applyFilter() {
        val state = _uiState.value
        if (state is HomeUiState.Success) {
            val q = _searchQuery.value.trim().lowercase()
            val cat = _selectedCategory.value.lowercase()
            val feature = _selectedFeatureFilter.value

            val filtered = state.allProperties.filter { kos ->
                val matchesQuery = q.isEmpty() ||
                        kos.name.lowercase().contains(q) ||
                        kos.district.lowercase().contains(q) ||
                        kos.address.lowercase().contains(q) ||
                        kos.facilities.any { it.lowercase().contains(q) }

                val matchesCat = when (cat) {
                    "semua" -> true
                    "putra" -> kos.propertyType.equals("putra", ignoreCase = true)
                    "putri" -> kos.propertyType.equals("putri", ignoreCase = true)
                    "campur" -> kos.propertyType.equals("campur", ignoreCase = true)
                    else -> true
                }

                val matchesFeature = when (feature) {
                    "Lagi Populer" -> kos.rating >= 4.7f || kos.primaryBadge.equals("Populer", ignoreCase = true)
                    "Dekat Kampus" -> kos.primaryBadge.equals("Dekat Kampus", ignoreCase = true) || kos.address.contains("Serayu", ignoreCase = true)
                    "Harga Bersahabat" -> kos.priceIdr <= 600000 || kos.primaryBadge.equals("Harga Bersahabat", ignoreCase = true)
                    "Baru Ditambah" -> true
                    "Harga Terjangkau" -> kos.priceIdr <= 800000
                    "Fasilitas Lengkap" -> kos.facilities.size >= 3
                    "Aman dan Terpercaya" -> kos.rating >= 4.8f
                    "Lokasi Strategis" -> true
                    else -> true
                }

                matchesQuery && matchesCat && matchesFeature
            }

            _uiState.value = state.copy(filteredProperties = filtered)
        }
    }
}
