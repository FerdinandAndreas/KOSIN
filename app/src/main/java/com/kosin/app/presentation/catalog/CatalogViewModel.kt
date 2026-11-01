package com.kosin.app.presentation.catalog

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

sealed interface CatalogUiState {
    object Loading : CatalogUiState
    data class Success(
        val allProperties: List<KosUiModel>,
        val filteredProperties: List<KosUiModel>
    ) : CatalogUiState
    data class Error(val message: String) : CatalogUiState
}

@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val propertyRepository: PropertyRepository
) : ViewModel() {

    private val initialData = propertyRepository.getFallbackMadiunProperties().map {
        it.copy(isFavorite = propertyRepository.isFavorite(it.id))
    }

    private val _uiState = MutableStateFlow<CatalogUiState>(
        CatalogUiState.Success(
            allProperties = initialData,
            filteredProperties = initialData
        )
    )
    val uiState: StateFlow<CatalogUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedDistrict = MutableStateFlow("Semua")
    val selectedDistrict: StateFlow<String> = _selectedDistrict.asStateFlow()

    private val _selectedType = MutableStateFlow("Semua")
    val selectedType: StateFlow<String> = _selectedType.asStateFlow()

    private val _minPrice = MutableStateFlow(350000)
    val minPrice: StateFlow<Int> = _minPrice.asStateFlow()

    private val _maxPrice = MutableStateFlow(2000000)
    val maxPrice: StateFlow<Int> = _maxPrice.asStateFlow()

    private val _selectedFacilities = MutableStateFlow<Set<String>>(emptySet())
    val selectedFacilities: StateFlow<Set<String>> = _selectedFacilities.asStateFlow()

    private val _sortBy = MutableStateFlow("Terbaru")
    val sortBy: StateFlow<String> = _sortBy.asStateFlow()

    private val _onlyAvailable = MutableStateFlow(false)
    val onlyAvailable: StateFlow<Boolean> = _onlyAvailable.asStateFlow()

    init {
        observeFavorites()
        loadCatalog()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            propertyRepository.favoriteIds.collect { favSet ->
                val state = _uiState.value
                if (state is CatalogUiState.Success) {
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

    fun loadCatalog() {
        viewModelScope.launch {
            try {
                val data = propertyRepository.getPublishedProperties()
                if (data.isNotEmpty()) {
                    _uiState.value = CatalogUiState.Success(
                        allProperties = data,
                        filteredProperties = data
                    )
                    applyFilter()
                }
            } catch (e: Exception) {
                val current = _uiState.value
                if (current !is CatalogUiState.Success) {
                    _uiState.value = CatalogUiState.Success(
                        allProperties = initialData,
                        filteredProperties = initialData
                    )
                }
            }
        }
    }

    fun toggleFavorite(kosId: String) {
        propertyRepository.toggleFavorite(kosId)
    }

    fun setInitialTypeFilter(typeFilter: String?) {
        if (!typeFilter.isNullOrBlank()) {
            _selectedType.value = typeFilter
            applyFilter()
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
        applyFilter()
    }

    fun onDistrictChange(district: String) {
        _selectedDistrict.value = district
        applyFilter()
    }

    fun onTypeChange(type: String) {
        _selectedType.value = type
        applyFilter()
    }

    fun onPriceRangeChange(min: Int, max: Int) {
        _minPrice.value = min
        _maxPrice.value = max
        applyFilter()
    }

    fun toggleFacility(facility: String) {
        val current = _selectedFacilities.value.toMutableSet()
        if (current.contains(facility)) {
            current.remove(facility)
        } else {
            current.add(facility)
        }
        _selectedFacilities.value = current
        applyFilter()
    }

    fun onSortToggle() {
        val next = when (_sortBy.value) {
            "Terbaru" -> "Termurah"
            "Termurah" -> "Termahal"
            "Termahal" -> "Rating Tertinggi"
            else -> "Terbaru"
        }
        _sortBy.value = next
        applyFilter()
    }

    fun resetFilters() {
        _searchQuery.value = ""
        _selectedDistrict.value = "Semua"
        _selectedType.value = "Semua"
        _minPrice.value = 350000
        _maxPrice.value = 2000000
        _selectedFacilities.value = emptySet()
        _onlyAvailable.value = false
        applyFilter()
    }

    fun applyFilter() {
        val state = _uiState.value
        if (state is CatalogUiState.Success) {
            val q = _searchQuery.value.trim().lowercase()
            val district = _selectedDistrict.value
            val type = _selectedType.value
            val minP = _minPrice.value
            val maxP = _maxPrice.value
            val facs = _selectedFacilities.value
            val onlyAvail = _onlyAvailable.value

            var list = state.allProperties.filter { kos ->
                val matchesQuery = q.isEmpty() ||
                        kos.name.lowercase().contains(q) ||
                        kos.district.lowercase().contains(q) ||
                        kos.address.lowercase().contains(q) ||
                        kos.facilities.any { it.lowercase().contains(q) }

                val matchesDistrict = district == "Semua" || kos.district.equals(district, ignoreCase = true)
                val matchesType = type == "Semua" || kos.propertyType.equals(type, ignoreCase = true)
                val matchesPrice = kos.priceIdr in minP..maxP
                val matchesFacilities = facs.isEmpty() || facs.any { targetFac ->
                    kos.facilities.any { it.contains(targetFac, ignoreCase = true) }
                }
                val matchesAvailability = !onlyAvail || kos.availableRooms > 0

                matchesQuery && matchesDistrict && matchesType && matchesPrice && matchesFacilities && matchesAvailability
            }

            // Urutkan
            list = when (_sortBy.value) {
                "Termurah" -> list.sortedBy { it.priceIdr }
                "Termahal" -> list.sortedByDescending { it.priceIdr }
                "Rating Tertinggi" -> list.sortedByDescending { it.rating }
                else -> list
            }

            _uiState.value = state.copy(filteredProperties = list)
        }
    }
}
