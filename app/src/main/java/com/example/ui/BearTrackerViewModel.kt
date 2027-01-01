package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BearEntity
import com.example.data.local.SavedPlaceEntity
import com.example.data.local.SavedPlaceRole
import com.example.data.preferences.AppColorTheme
import com.example.data.preferences.DarkModePreference
import com.example.data.preferences.ThemePreferencesRepository
import com.example.data.preferences.ThemeSettings
import com.example.data.repository.BearRepository
import com.example.domain.BearStatsCalculator
import com.example.domain.CalendarSummaryStats
import com.example.domain.LocalDay
import com.example.domain.LocationInsights
import com.example.domain.MonthKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ImportSummary(
    val importedCount: Int,
    val duplicateCount: Int,
    val skippedInvalidCount: Int
)

data class RecentPlace(
    val name: String,
    val latitude: Double?,
    val longitude: Double?
)

class BearTrackerViewModel(
    private val repository: BearRepository,
    private val themePreferences: ThemePreferencesRepository
) : ViewModel() {

    val allBears: StateFlow<List<BearEntity>> = repository.allBears
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val savedPlaces: StateFlow<List<SavedPlaceEntity>> = repository.savedPlaces
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val homePlace: StateFlow<SavedPlaceEntity?> = savedPlaces
        .map { list -> list.firstOrNull { it.isHome } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val workPlace: StateFlow<SavedPlaceEntity?> = savedPlaces
        .map { list -> list.firstOrNull { it.isWork } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null
        )

    val locationInsights: StateFlow<LocationInsights> = combine(
        allBears,
        homePlace,
        workPlace
    ) { bears, home, work ->
        BearStatsCalculator.locationInsights(bears, home, work)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = LocationInsights(0, 0, 0, emptyList())
        )

    val recentPlaces: StateFlow<List<RecentPlace>> = combine(allBears, savedPlaces) { bears, saved ->
        val savedNames = saved.flatMap { place ->
            listOfNotNull(
                place.name.trim().lowercase().takeIf { it.isNotEmpty() },
                place.address?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
            )
        }.toHashSet()
        val seenKeys = mutableSetOf<String>()
        val recents = mutableListOf<RecentPlace>()
        for (bear in bears) {
            val name = bear.placeName?.trim()?.takeIf { it.isNotEmpty() } ?: continue
            val norm = name.lowercase()
            if (norm in savedNames) continue
            if (seenKeys.add(norm)) {
                recents.add(
                    RecentPlace(
                        name = name,
                        latitude = bear.latitude,
                        longitude = bear.longitude
                    )
                )
                if (recents.size >= 10) break
            }
        }
        recents
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val themeSettings: StateFlow<ThemeSettings> = themePreferences.themeSettings
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemeSettings()
        )

    private val _displayedMonth = MutableStateFlow(MonthKey.current())
    val displayedMonth: StateFlow<MonthKey> = _displayedMonth.asStateFlow()

    private val _selectedDay = MutableStateFlow(LocalDay.today())
    val selectedDay: StateFlow<LocalDay> = _selectedDay.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedBristolFilter = MutableStateFlow<Int?>(null)
    val selectedBristolFilter: StateFlow<Int?> = _selectedBristolFilter.asStateFlow()

    private val _selectedMapBearId = MutableStateFlow<Long?>(null)
    val selectedMapBearId: StateFlow<Long?> = _selectedMapBearId.asStateFlow()

    val summaryStats: StateFlow<CalendarSummaryStats> = allBears
        .map { bears -> BearStatsCalculator.computeSummary(bears, LocalDay.today()) }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CalendarSummaryStats(0, 0, null, 0)
        )

    val bearsByDay: StateFlow<Map<LocalDay, List<BearEntity>>> = allBears
        .map { bears ->
            bears.groupBy { LocalDay.fromTimestamp(it.dateTime) }
                .mapValues { (_, list) -> list.sortedByDescending { it.dateTime } }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    val selectedDayBears: StateFlow<List<BearEntity>> = combine(bearsByDay, selectedDay) { map, day ->
        map[day].orEmpty()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val filteredHistoryBears: StateFlow<List<BearEntity>> = combine(
        allBears,
        searchQuery,
        selectedBristolFilter
    ) { bears, query, bristolFilter ->
        val normalizedQuery = query.trim().lowercase()
        bears.filter { bear ->
            val matchesBristol = bristolFilter == null || bear.bristolType == bristolFilter
            val matchesQuery = normalizedQuery.isEmpty() ||
                (bear.placeName?.lowercase()?.contains(normalizedQuery) == true) ||
                (bear.notes?.lowercase()?.contains(normalizedQuery) == true) ||
                ("type ${bear.bristolType}".contains(normalizedQuery))
            matchesBristol && matchesQuery
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    fun setColorTheme(theme: AppColorTheme) {
        viewModelScope.launch {
            themePreferences.setColorTheme(theme)
        }
    }

    fun setDarkMode(mode: DarkModePreference) {
        viewModelScope.launch {
            themePreferences.setDarkMode(mode)
        }
    }

    fun selectDay(day: LocalDay) {
        _selectedDay.value = day
        _displayedMonth.value = day.toMonthKey()
    }

    fun goToToday() {
        val today = LocalDay.today()
        _selectedDay.value = today
        _displayedMonth.value = today.toMonthKey()
    }

    fun goToPreviousMonth() {
        _displayedMonth.value = _displayedMonth.value.previousMonth()
    }

    fun goToNextMonth() {
        _displayedMonth.value = _displayedMonth.value.nextMonth()
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectBristolFilter(type: Int?) {
        _selectedBristolFilter.value = if (_selectedBristolFilter.value == type) null else type
    }

    fun selectMapBear(bearId: Long?) {
        _selectedMapBearId.value = bearId
    }

    suspend fun getBearById(id: Long): BearEntity? = repository.getBearById(id)

    fun saveBear(
        existingId: Long?,
        dateTime: Long,
        bristolType: Int,
        placeName: String?,
        latitude: Double?,
        longitude: Double?,
        notes: String?,
        existingCreatedAt: Long? = null,
        onSaved: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val cleanedPlace = placeName?.trim()?.takeIf { it.isNotEmpty() }
            val cleanedNotes = notes?.trim()?.takeIf { it.isNotEmpty() }
            val entity = BearEntity(
                id = existingId ?: 0L,
                dateTime = dateTime,
                bristolType = bristolType.coerceIn(1, 7),
                placeName = cleanedPlace,
                latitude = latitude,
                longitude = longitude,
                notes = cleanedNotes,
                createdAt = existingCreatedAt ?: System.currentTimeMillis()
            )
            if (existingId != null && existingId > 0L) {
                repository.updateBear(entity)
            } else {
                repository.insertBear(entity)
            }
            val savedDay = LocalDay.fromTimestamp(dateTime)
            _selectedDay.value = savedDay
            _displayedMonth.value = savedDay.toMonthKey()
            onSaved()
        }
    }

    suspend fun importBears(candidates: List<BearEntity>, skippedInvalid: Int): ImportSummary {
        fun dedupeKey(b: BearEntity): String {
            val minuteBucket = b.dateTime / 60_000L
            return "$minuteBucket|${b.bristolType}|${b.placeName.orEmpty().trim()}|${b.notes.orEmpty().trim()}"
        }

        val existingKeys = allBears.value.map { dedupeKey(it) }.toMutableSet()
        val toInsert = mutableListOf<BearEntity>()
        var duplicates = 0

        for (candidate in candidates) {
            val key = dedupeKey(candidate)
            if (existingKeys.add(key)) {
                toInsert.add(candidate)
            } else {
                duplicates++
            }
        }

        if (toInsert.isNotEmpty()) {
            repository.insertBears(toInsert)
        }

        return ImportSummary(
            importedCount = toInsert.size,
            duplicateCount = duplicates,
            skippedInvalidCount = skippedInvalid
        )
    }

    fun saveNamedPlace(name: String, latitude: Double?, longitude: Double?) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.saveOrUpdatePlace(trimmed, latitude, longitude)
        }
    }

    fun setHomeLocation(address: String?, latitude: Double?, longitude: Double?) {
        viewModelScope.launch {
            repository.setRoleLocation(
                role = SavedPlaceRole.HOME,
                displayName = "Home",
                address = address,
                latitude = latitude,
                longitude = longitude
            )
        }
    }

    fun clearHomeLocation() {
        viewModelScope.launch {
            repository.clearRoleLocation(SavedPlaceRole.HOME)
        }
    }

    fun setWorkLocation(address: String?, latitude: Double?, longitude: Double?) {
        viewModelScope.launch {
            repository.setRoleLocation(
                role = SavedPlaceRole.WORK,
                displayName = "Work",
                address = address,
                latitude = latitude,
                longitude = longitude
            )
        }
    }

    fun clearWorkLocation() {
        viewModelScope.launch {
            repository.clearRoleLocation(SavedPlaceRole.WORK)
        }
    }

    fun deleteSavedPlace(place: SavedPlaceEntity) {
        if (place.isSystemRole) return
        viewModelScope.launch {
            repository.deleteSavedPlace(place)
        }
    }

    fun deleteBear(bear: BearEntity) {
        viewModelScope.launch {
            repository.deleteBear(bear)
            if (_selectedMapBearId.value == bear.id) {
                _selectedMapBearId.value = null
            }
        }
    }

    companion object {
        fun factory(
            repository: BearRepository,
            themePreferences: ThemePreferencesRepository
        ): ViewModelProvider.Factory {
            return object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return BearTrackerViewModel(repository, themePreferences) as T
                }
            }
        }
    }
}
