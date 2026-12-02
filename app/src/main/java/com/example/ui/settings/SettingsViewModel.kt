package com.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.preferences.UserPreferencesRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppThemeMode
import com.example.domain.model.UserPreferences
import com.example.domain.model.WatermarkCardStyle
import com.example.domain.model.WatermarkFontSize
import com.example.domain.model.WatermarkPosition
import com.example.domain.model.WatermarkTemplate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserPreferences()
        )

    fun setTemplate(template: WatermarkTemplate) = viewModelScope.launch {
        preferencesRepository.updateTemplate(template)
    }

    fun setPosition(position: WatermarkPosition) = viewModelScope.launch {
        preferencesRepository.updatePosition(position)
    }

    fun setCardStyle(cardStyle: WatermarkCardStyle) = viewModelScope.launch {
        preferencesRepository.updateCardStyle(cardStyle)
    }

    fun setFontSize(fontSize: WatermarkFontSize) = viewModelScope.launch {
        preferencesRepository.updateFontSize(fontSize)
    }

    fun setOpacity(opacity: Float) = viewModelScope.launch {
        preferencesRepository.updateOpacity(opacity)
    }

    fun toggleShowDateTime(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.updateWatermarkField(showDateTime = enabled)
    }

    fun toggleShowAddress(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.updateWatermarkField(showAddress = enabled)
    }

    fun toggleShowCoordinates(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.updateWatermarkField(showCoordinates = enabled)
    }

    fun toggleShowAccuracy(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.updateWatermarkField(showAccuracy = enabled)
    }

    fun toggleShowMapsUrl(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.updateWatermarkField(showMapsUrl = enabled)
    }

    fun toggleShowCustomNote(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.updateWatermarkField(showCustomNote = enabled)
    }

    fun setShutterSound(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setShutterSoundEnabled(enabled)
    }

    fun setGridLines(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setGridLinesEnabled(enabled)
    }

    fun setGpsWarningThreshold(meters: Int) = viewModelScope.launch {
        preferencesRepository.setGpsWarningThreshold(meters)
    }

    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch {
        preferencesRepository.setThemeMode(mode)
    }

    fun setLanguage(language: AppLanguage, onUpdated: () -> Unit) = viewModelScope.launch {
        preferencesRepository.setLanguage(language)
        onUpdated()
    }
}
