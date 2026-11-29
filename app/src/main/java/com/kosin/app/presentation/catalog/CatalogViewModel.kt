package com.kosin.app.presentation.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.core.util.KosFilterUtils
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.repository.PropertyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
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

    private val _uiState = MutableStateFlow<CatalogUiState>(CatalogUiState.Loading)
    val uiState: StateFlow<CatalogUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedDistrict = MutableStateFlow("Semua")
    val selectedDistrict: StateFlow<String> = _selectedDistrict.asStateFlow()

    private val _selectedType = MutableStateFlow("Semua")
    val selectedType: StateFlow<String> = _selectedType.asStateFlow()

    private val _minPrice = MutableStateFlow(KosFilterUtils.DEFAULT_MIN_PRICE)
    val minPrice: StateFlow<Int> = _minPrice.asStateFlow()

    private val _maxPrice = MutableStateFlow(KosFilterUtils.DEFAULT_MAX_PRICE)
    val maxPrice: StateFlow<Int> = _maxPrice.asStateFlow()

    private val _selectedFacilities = MutableStateFlow<Set<String>>(emptySet())
    val selectedFacilities: StateFlow<Set<String>> = _selectedFacilities.asStateFlow()

    private val _sortBy = MutableStateFlow("Terbaru")
    val sortBy: StateFlow<String> = _sortBy.asStateFlow()

    private val _onlyAvailable = MutableStateFlow(false)
    val onlyAvailable: StateFlow<Boolean> = _onlyAvailable.asStateFlow()

    init {
        observeFavorites()
        observeCreatedProperties()
        loadCatalog()
    }

    private fun observeCreatedProperties() {
        viewModelScope.launch {
            propertyRepository.createdProperties.drop(1).collect {
                loadCatalog(forceRefresh = true)
            }
        }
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

    fun loadCatalog(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            if (_uiState.value !is CatalogUiState.Success) {
                _uiState.value = CatalogUiState.Loading
            }
            propertyRepository.getPublishedPropertiesResult(forceRefresh = forceRefresh)
                .onSuccess { data ->
                    _uiState.value = CatalogUiState.Success(
                        allProperties = data,
                        filteredProperties = data
                    )
                    applyFilter()
                }
                .onFailure { err ->
                    _uiState.value = CatalogUiState.Error(
                        err.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Gagal memuat katalog kos. Periksa koneksi internet Anda."
                    )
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

    fun onFacilitiesChange(facilities: Set<String>) {
        _selectedFacilities.value = facilities.toSet()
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
        _minPrice.value = KosFilterUtils.DEFAULT_MIN_PRICE
        _maxPrice.value = KosFilterUtils.DEFAULT_MAX_PRICE
        _selectedFacilities.value = emptySet()
        _onlyAvailable.value = false
        applyFilter()
    }

    fun applyFilter() {
        val state = _uiState.value
        if (state is CatalogUiState.Success) {
            val filtered = KosFilterUtils.filterProperties(
                properties = state.allProperties,
                searchQuery = _searchQuery.value,
                district = _selectedDistrict.value,
                propertyType = _selectedType.value,
                minPrice = _minPrice.value,
                maxPrice = _maxPrice.value,
                facilities = _selectedFacilities.value,
                onlyAvailable = _onlyAvailable.value
            )
            val sorted = KosFilterUtils.sortProperties(filtered, _sortBy.value)
            _uiState.value = state.copy(filteredProperties = sorted)
        }
    }
}
