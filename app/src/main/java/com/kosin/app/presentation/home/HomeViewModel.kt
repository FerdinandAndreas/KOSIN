package com.kosin.app.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kosin.app.core.util.CampusLocationUtils
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.repository.PropertyRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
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

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Semua")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedFeatureFilter = MutableStateFlow<String?>(null)
    val selectedFeatureFilter: StateFlow<String?> = _selectedFeatureFilter.asStateFlow()

    private val _selectedCampusIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedCampusIds: StateFlow<Set<String>> = _selectedCampusIds.asStateFlow()

    private val _campusRadiusMeters = MutableStateFlow(CampusLocationUtils.DEFAULT_RADIUS_METERS)
    val campusRadiusMeters: StateFlow<Int> = _campusRadiusMeters.asStateFlow()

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

    fun loadProperties(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            if (_uiState.value !is HomeUiState.Success) {
                _uiState.value = HomeUiState.Loading
            }
            propertyRepository.getPublishedPropertiesResult(forceRefresh = forceRefresh)
                .onSuccess { data ->
                    _uiState.value = HomeUiState.Success(
                        allProperties = data,
                        filteredProperties = data
                    )
                    applyFilter()
                }
                .onFailure { err ->
                    _uiState.value = HomeUiState.Error(
                        err.localizedMessage?.takeIf { it.isNotBlank() }
                            ?: "Gagal memuat daftar kos. Periksa koneksi internet Anda."
                    )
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

    fun onCampusToggle(campusId: String) {
        val next = _selectedCampusIds.value.toMutableSet()
        if (!next.add(campusId)) {
            next.remove(campusId)
        }
        _selectedCampusIds.value = next
        _selectedFeatureFilter.value = "Dekat Kampus"
        applyFilter()
    }

    fun onSelectAllCampuses() {
        _selectedCampusIds.value = emptySet()
        _selectedFeatureFilter.value = "Dekat Kampus"
        applyFilter()
    }

    fun onCampusRadiusChange(radiusMeters: Int) {
        _campusRadiusMeters.value = radiusMeters.coerceIn(
            CampusLocationUtils.MIN_RADIUS_METERS,
            CampusLocationUtils.MAX_RADIUS_METERS
        )
        _selectedFeatureFilter.value = "Dekat Kampus"
        applyFilter()
    }

    fun clearFilters() {
        _searchQuery.value = ""
        _selectedCategory.value = "Semua"
        _selectedFeatureFilter.value = null
        _selectedCampusIds.value = emptySet()
        _campusRadiusMeters.value = CampusLocationUtils.DEFAULT_RADIUS_METERS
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
            val campusIds = _selectedCampusIds.value
            val radiusMeters = _campusRadiusMeters.value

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
                    "Dekat Kampus" -> CampusLocationUtils.findNearestCampusMatch(
                        kos = kos,
                        targetCampusIds = campusIds,
                        maxRadiusMeters = radiusMeters
                    ) != null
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

            val sortedFiltered = when (feature) {
                "Baru Ditambah" -> filtered.sortedByDescending { it.createdAt }
                "Dekat Kampus" -> filtered.sortedBy { kos ->
                    CampusLocationUtils.findNearestCampusMatch(
                        kos = kos,
                        targetCampusIds = campusIds,
                        maxRadiusMeters = radiusMeters
                    )?.distanceMeters ?: Int.MAX_VALUE
                }
                else -> filtered
            }

            _uiState.value = state.copy(filteredProperties = sortedFiltered)
        }
    }
}
