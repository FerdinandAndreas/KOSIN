package com.kosin.app.presentation.map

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

sealed interface MapUiState {
    object Loading : MapUiState
    data class Success(
        val allProperties: List<KosUiModel>,
        val filteredProperties: List<KosUiModel>
    ) : MapUiState
    data class Error(val message: String) : MapUiState
}

@HiltViewModel
class MapViewModel @Inject constructor(
    private val propertyRepository: PropertyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<MapUiState>(MapUiState.Loading)
    val uiState: StateFlow<MapUiState> = _uiState.asStateFlow()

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

    private val _sortBy = MutableStateFlow(KosFilterUtils.SORT_NEWEST)
    val sortBy: StateFlow<String> = _sortBy.asStateFlow()

    init {
        observeFavorites()
        observeCreatedProperties()
        loadProperties()
    }

    private fun observeCreatedProperties() {
        viewModelScope.launch {
            propertyRepository.createdProperties.drop(1).collect {
                loadProperties(forceRefresh = true)
            }
        }
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            propertyRepository.favoriteIds.collect { favSet ->
                val state = _uiState.value
                if (state is MapUiState.Success) {
                    _uiState.value = state.copy(
                        allProperties = state.allProperties.map { it.copy(isFavorite = favSet.contains(it.id)) },
                        filteredProperties = state.filteredProperties.map { it.copy(isFavorite = favSet.contains(it.id)) }
                    )
                }
            }
        }
    }

    fun loadProperties(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            if (_uiState.value !is MapUiState.Success) {
                _uiState.value = MapUiState.Loading
            }
            propertyRepository.getPublishedPropertiesResult(forceRefresh = forceRefresh)
                .onSuccess { data ->
                    _uiState.value = MapUiState.Success(
                        allProperties = data,
                        filteredProperties = data
                    )
                    applyFiltersAndSort()
                }
                .onFailure { err ->
                    _uiState.value = MapUiState.Error(
                        err.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Gagal memuat peta kos. Periksa koneksi internet Anda."
                    )
                }
        }
    }

    fun applyFilterSheet(
        minPrice: Int,
        maxPrice: Int,
        type: String,
        district: String,
        facilities: Set<String>
    ) {
        _minPrice.value = minPrice
        _maxPrice.value = maxPrice
        _selectedType.value = type
        _selectedDistrict.value = district
        _selectedFacilities.value = facilities.toSet()
        applyFiltersAndSort()
    }

    fun onDistrictFilter(district: String) {
        _selectedDistrict.value = district
        applyFiltersAndSort()
    }

    fun onSortChange(sortOption: String) {
        _sortBy.value = sortOption
        applyFiltersAndSort()
    }

    fun resetFilters() {
        _selectedDistrict.value = "Semua"
        _selectedType.value = "Semua"
        _minPrice.value = KosFilterUtils.DEFAULT_MIN_PRICE
        _maxPrice.value = KosFilterUtils.DEFAULT_MAX_PRICE
        _selectedFacilities.value = emptySet()
        applyFiltersAndSort()
    }

    fun hasActiveFilters(): Boolean {
        return _selectedDistrict.value != "Semua" ||
            _selectedType.value != "Semua" ||
            _minPrice.value > KosFilterUtils.DEFAULT_MIN_PRICE ||
            _maxPrice.value < KosFilterUtils.DEFAULT_MAX_PRICE ||
            _selectedFacilities.value.isNotEmpty()
    }

    private fun applyFiltersAndSort() {
        val state = _uiState.value
        if (state is MapUiState.Success) {
            val filtered = KosFilterUtils.filterProperties(
                properties = state.allProperties,
                district = _selectedDistrict.value,
                propertyType = _selectedType.value,
                minPrice = _minPrice.value,
                maxPrice = _maxPrice.value,
                facilities = _selectedFacilities.value
            )
            val sorted = KosFilterUtils.sortProperties(filtered, _sortBy.value)
            _uiState.value = state.copy(filteredProperties = sorted)
        }
    }
}
