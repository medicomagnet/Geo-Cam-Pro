package com.example.ui.camera

import androidx.camera.core.ImageCapture
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.location.GeocodingRepository
import com.example.data.location.LocationRepository
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.model.GpsSignalState
import com.example.domain.model.UserPreferences
import com.example.engine.PhotoCaptureManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

@HiltViewModel
class CameraViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    private val geocodingRepository: GeocodingRepository,
    private val photoCaptureManager: PhotoCaptureManager,
    preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    private val restartLocationTrigger = MutableSharedFlow<Unit>(replay = 1).apply { tryEmit(Unit) }

    @OptIn(ExperimentalCoroutinesApi::class)
    val gpsState: StateFlow<GpsSignalState> = restartLocationTrigger
        .flatMapLatest {
            locationRepository.observeLocationUpdates(intervalMs = 2000L)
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

    val userPreferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserPreferences()
        )

    val currentTimeMillis: StateFlow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = System.currentTimeMillis()
    )

    private val _customNote = MutableStateFlow("")
    val customNote: StateFlow<String> = _customNote.asStateFlow()

    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _captureError = MutableStateFlow<String?>(null)
    val captureError: StateFlow<String?> = _captureError.asStateFlow()

    fun updateCustomNote(note: String) {
        _customNote.value = note.take(120)
    }

    fun clearError() {
        _captureError.value = null
    }

    fun onPermissionsOrGpsUpdated() {
        restartLocationTrigger.tryEmit(Unit)
    }

    fun capturePhoto(
        imageCapture: ImageCapture?,
        noGpsMessage: String,
        captureFailedPrefix: String,
        onCaptured: (Long) -> Unit
    ) {
        if (_isCapturing.value || imageCapture == null) return

        viewModelScope.launch {
            _isCapturing.value = true
            _captureError.value = null
            try {
                val readySnapshot = (gpsState.value as? GpsSignalState.Ready)?.snapshot
                val freshSnapshot = if (readySnapshot != null && !readySnapshot.isStale) {
                    readySnapshot
                } else {
                    val freshLoc = withTimeoutOrNull(2500L) {
                        locationRepository.fetchCurrentLocationOnce()
                    }
                    if (freshLoc != null) {
                        val geo = geocodingRepository.reverseGeocode(freshLoc.latitude, freshLoc.longitude)
                        locationRepository.buildSnapshot(
                            location = freshLoc,
                            addressLine = geo.addressLine,
                            locality = geo.locality,
                            isAddressPending = geo.isPending
                        )
                    } else null
                }

                if (freshSnapshot == null) {
                    _captureError.value = noGpsMessage
                    return@launch
                }

                val prefs = userPreferences.value
                val savedPhoto = photoCaptureManager.captureAndSavePhoto(
                    imageCapture = imageCapture,
                    frozenGps = freshSnapshot,
                    watermarkConfig = prefs.watermarkConfig,
                    customNote = _customNote.value,
                    shutterSoundEnabled = prefs.shutterSoundEnabled
                )
                _customNote.value = ""
                onCaptured(savedPhoto.id)
            } catch (t: Throwable) {
                _captureError.value = "$captureFailedPrefix: ${t.localizedMessage ?: "Error"}"
            } finally {
                _isCapturing.value = false
            }
        }
    }
}
