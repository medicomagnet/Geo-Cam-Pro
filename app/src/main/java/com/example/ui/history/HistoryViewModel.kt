package com.example.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.GeoPhotoRepository
import com.example.domain.model.GeoPhoto
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

enum class HistoryDateFilter {
    ALL,
    TODAY,
    YESTERDAY,
    THIS_WEEK,
    THIS_MONTH,
    CUSTOM_RANGE
}

data class HistoryFilterState(
    val searchQuery: String = "",
    val dateFilter: HistoryDateFilter = HistoryDateFilter.ALL,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val geoPhotoRepository: GeoPhotoRepository
) : ViewModel() {

    private val istZone: ZoneId = ZoneId.of("Asia/Kolkata")

    private val _filterState = MutableStateFlow(HistoryFilterState())
    val filterState: StateFlow<HistoryFilterState> = _filterState.asStateFlow()

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _isResolvingAddresses = MutableStateFlow(false)
    val isResolvingAddresses: StateFlow<Boolean> = _isResolvingAddresses.asStateFlow()

    private val _lastResolvedCount = MutableStateFlow<Int?>(null)
    val lastResolvedCount: StateFlow<Int?> = _lastResolvedCount.asStateFlow()

    val pendingAddressCount: StateFlow<Int> = geoPhotoRepository.observePendingAddressCount()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = 0
        )

    val filteredPhotos: StateFlow<List<GeoPhoto>> = combine(
        geoPhotoRepository.observeAllPhotos(),
        _filterState
    ) { allPhotos, filter ->
        val query = filter.searchQuery.trim()
        val today = LocalDate.now(istZone)

        allPhotos.filter { photo ->
            val matchesQuery = if (query.isBlank()) {
                true
            } else {
                photo.address.contains(query, ignoreCase = true) ||
                    photo.locality.contains(query, ignoreCase = true) ||
                    photo.customNote.contains(query, ignoreCase = true)
            }

            if (!matchesQuery) return@filter false

            val photoDate = Instant.ofEpochMilli(photo.captureTimeMillis).atZone(istZone).toLocalDate()
            when (filter.dateFilter) {
                HistoryDateFilter.ALL -> true
                HistoryDateFilter.TODAY -> photoDate == today
                HistoryDateFilter.YESTERDAY -> photoDate == today.minusDays(1)
                HistoryDateFilter.THIS_WEEK -> !photoDate.isBefore(today.minusDays(6)) && !photoDate.isAfter(today)
                HistoryDateFilter.THIS_MONTH -> photoDate.year == today.year && photoDate.month == today.month
                HistoryDateFilter.CUSTOM_RANGE -> {
                    val start = filter.customStartMillis
                    val end = filter.customEndMillis
                    if (start != null && end != null) {
                        val startDate = Instant.ofEpochMilli(start).atZone(istZone).toLocalDate()
                        val endDate = Instant.ofEpochMilli(end).atZone(istZone).toLocalDate()
                        !photoDate.isBefore(startDate) && !photoDate.isAfter(endDate)
                    } else {
                        true
                    }
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    fun updateSearchQuery(query: String) {
        _filterState.value = _filterState.value.copy(searchQuery = query)
    }

    fun selectDateFilter(filter: HistoryDateFilter) {
        _filterState.value = _filterState.value.copy(dateFilter = filter)
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        _filterState.value = _filterState.value.copy(
            dateFilter = HistoryDateFilter.CUSTOM_RANGE,
            customStartMillis = startMillis,
            customEndMillis = endMillis
        )
    }

    fun toggleSelection(photoId: Long) {
        val current = _selectedIds.value.toMutableSet()
        if (!current.add(photoId)) current.remove(photoId)
        _selectedIds.value = current
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun selectAllVisible() {
        _selectedIds.value = filteredPhotos.value.map { it.id }.toSet()
    }

    fun deleteSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        val toDelete = filteredPhotos.value.filter { it.id in ids }
        viewModelScope.launch {
            geoPhotoRepository.deletePhotos(toDelete)
            _selectedIds.value = emptySet()
        }
    }

    fun getSelectedPhotos(): List<GeoPhoto> {
        val ids = _selectedIds.value
        return filteredPhotos.value.filter { it.id in ids }
    }

    fun fetchPendingAddresses() {
        if (_isResolvingAddresses.value) return
        viewModelScope.launch {
            _isResolvingAddresses.value = true
            val resolved = geoPhotoRepository.resolvePendingAddresses()
            _lastResolvedCount.value = resolved
            _isResolvingAddresses.value = false
        }
    }

    fun clearResolvedFeedback() {
        _lastResolvedCount.value = null
    }
}
