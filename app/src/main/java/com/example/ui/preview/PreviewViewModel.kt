package com.example.ui.preview

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.example.data.repository.GeoPhotoRepository
import com.example.domain.model.GeoPhoto
import com.example.ui.navigation.PreviewRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PreviewViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val geoPhotoRepository: GeoPhotoRepository
) : ViewModel() {

    private val route = savedStateHandle.toRoute<PreviewRoute>()

    val photo: StateFlow<GeoPhoto?> = geoPhotoRepository.observePhotoById(route.photoId)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = null
        )

    fun retakePhoto(onDeleted: () -> Unit) {
        val current = photo.value ?: return
        viewModelScope.launch {
            geoPhotoRepository.deletePhoto(current)
            onDeleted()
        }
    }
}
