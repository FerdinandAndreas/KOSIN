package com.kosin.app.presentation.detail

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

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val propertyRepository: PropertyRepository
) : ViewModel() {

    private val _kos = MutableStateFlow<KosUiModel?>(null)
    val kos: StateFlow<KosUiModel?> = _kos.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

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
}
