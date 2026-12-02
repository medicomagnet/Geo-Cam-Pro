package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.location.LocationRepository
import com.example.data.repository.GeoPhotoRepository
import com.example.domain.model.GeoPhoto
import com.example.domain.model.GpsSignalState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    geoPhotoRepository: GeoPhotoRepository
) : ViewModel() {

    private val restartFlowTrigger = MutableSharedFlow<Unit>(replay = 1).apply { tryEmit(Unit) }
    private val manualRefreshTrigger = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing

    @OptIn(ExperimentalCoroutinesApi::class)
    val gpsState: StateFlow<GpsSignalState> = restartFlowTrigger
        .flatMapLatest {
            locationRepository.observeLocationUpdates(
                intervalMs = 3000L,
                refreshTrigger = manualRefreshTrigger
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = if (locationRepository.hasLocationPermission()) {
                GpsSignalState.Searching
            } else {
                GpsSignalState.PermissionDenied
            }
        )

    val todayCount: StateFlow<Int> = geoPhotoRepository.observeTodayCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = 0
        )

    val todayRecentPhotos: StateFlow<List<GeoPhoto>> = geoPhotoRepository.observeTodayRecent(3)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    fun onPermissionOrSettingsChanged() {
        restartFlowTrigger.tryEmit(Unit)
    }

    fun refreshGps() {
        viewModelScope.launch {
            _isRefreshing.value = true
            if (!locationRepository.hasLocationPermission()) {
                restartFlowTrigger.tryEmit(Unit)
            } else {
                manualRefreshTrigger.tryEmit(Unit)
            }
            kotlinx.coroutines.delay(900L)
            _isRefreshing.value = false
        }
    }
}
