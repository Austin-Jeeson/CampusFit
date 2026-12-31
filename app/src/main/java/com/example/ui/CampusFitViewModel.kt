package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.ActivityEntry
import com.example.data.ActivityType
import com.example.data.AppLanguage
import com.example.data.CampusDate
import com.example.data.CampusFitRepository
import com.example.data.CampusFitStoreState
import com.example.data.DEFAULT_DAILY_GOAL_MINUTES
import com.example.data.DaySummary
import com.example.data.MinutesValidationResult
import com.example.data.WATER_INCREMENT_ML
import com.example.data.WaterEntry
import com.example.data.parseValidMinutes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class CampusTab {
    TODAY,
    WEEK,
}

data class CampusFitUiState(
    val selectedTab: CampusTab = CampusTab.TODAY,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val todayKey: String = "",
    val dailyGoalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
    val todayActivities: List<ActivityEntry> = emptyList(),
    val todayActiveMinutes: Int = 0,
    val todayWaterMl: Int = 0,
    val todayWaterCount: Int = 0,
    val todayProgressFraction: Float = 0f,
    val todayProgressPercent: Int = 0,
    val weekDays: List<DaySummary> = emptyList(),
    val selectedWeekDateKey: String = "",
    val weeklyActiveTotal: Int = 0,
    val weeklyWaterTotal: Int = 0,
    val weeklyDailyAverage: Int = 0,
    val hasAnyEntries: Boolean = false,
) {
    val selectedDaySummary: DaySummary?
        get() = weekDays.firstOrNull { it.dateKey == selectedWeekDateKey } ?: weekDays.lastOrNull()
}

private data class DeletedActivitySnapshot(
    val entry: ActivityEntry,
    val index: Int,
)

class CampusFitViewModel(
    private val repository: CampusFitRepository,
    private val todayProvider: () -> String = { CampusDate.todayKey() },
    private val clockProvider: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

    private var storeState: CampusFitStoreState = repository.loadState()
    private var currentTab: CampusTab = CampusTab.TODAY
    private var currentTodayKey: String = todayProvider()
    private var selectedWeekDayKey: String = currentTodayKey
    private var lastDeletedActivity: DeletedActivitySnapshot? = null

    private val _uiState = MutableStateFlow(buildUiState())
    val uiState: StateFlow<CampusFitUiState> = _uiState.asStateFlow()

    fun selectTab(tab: CampusTab) {
        if (currentTab == tab) return
        currentTab = tab
        if (tab == CampusTab.WEEK) {
            val validKeys = CampusDate.lastSevenDayKeys(currentTodayKey)
            if (selectedWeekDayKey !in validKeys) {
                selectedWeekDayKey = currentTodayKey
            }
        }
        publishState()
    }

    fun toggleLanguage() {
        setLanguage(storeState.language.toggled())
    }

    fun setLanguage(language: AppLanguage) {
        if (storeState.language == language) return
        storeState = storeState.copy(language = language)
        repository.saveState(storeState)
        publishState()
    }

    fun selectWeekDay(dateKey: String) {
        val validKeys = CampusDate.lastSevenDayKeys(currentTodayKey)
        if (dateKey !in validKeys) return
        selectedWeekDayKey = dateKey
        publishState()
    }

    /**
     * Refreshes the local calendar date on resume or midnight rollover.
     */
    fun refreshDate() {
        val latestToday = todayProvider()
        if (latestToday == currentTodayKey) return
        val wasViewingToday = selectedWeekDayKey == currentTodayKey
        currentTodayKey = latestToday
        val validKeys = CampusDate.lastSevenDayKeys(currentTodayKey)
        if (wasViewingToday || selectedWeekDayKey !in validKeys) {
            selectedWeekDayKey = currentTodayKey
        }
        publishState()
    }

    fun logActivity(type: ActivityType, rawMinutes: String): MinutesValidationResult {
        val validation = parseValidMinutes(rawMinutes)
        if (validation !is MinutesValidationResult.Valid) {
            return validation
        }
        val today = todayProvider()
        currentTodayKey = today
        val entry = ActivityEntry(
            id = UUID.randomUUID().toString(),
            dateKey = today,
            type = type,
            minutes = validation.minutes,
            createdAtMillis = clockProvider(),
        )
        storeState = storeState.copy(
            activities = storeState.activities + entry,
        )
        repository.saveState(storeState)
        publishState()
        return validation
    }

    fun deleteActivity(entryId: String): ActivityEntry? {
        val idx = storeState.activities.indexOfFirst { it.id == entryId }
        if (idx < 0) return null
        val removed = storeState.activities[idx]
        lastDeletedActivity = DeletedActivitySnapshot(removed, idx)
        storeState = storeState.copy(
            activities = storeState.activities.toMutableList().apply { removeAt(idx) },
        )
        repository.saveState(storeState)
        publishState()
        return removed
    }

    fun undoDeleteActivity(): Boolean {
        val snapshot = lastDeletedActivity ?: return false
        lastDeletedActivity = null
        val updated = storeState.activities.toMutableList()
        val insertIndex = snapshot.index.coerceIn(0, updated.size)
        updated.add(insertIndex, snapshot.entry)
        storeState = storeState.copy(activities = updated)
        repository.saveState(storeState)
        publishState()
        return true
    }

    fun addWaterDrink() {
        val today = todayProvider()
        currentTodayKey = today
        val drink = WaterEntry(
            id = UUID.randomUUID().toString(),
            dateKey = today,
            amountMl = WATER_INCREMENT_ML,
            createdAtMillis = clockProvider(),
        )
        storeState = storeState.copy(
            waterEntries = storeState.waterEntries + drink,
        )
        repository.saveState(storeState)
        publishState()
    }

    fun undoLastWaterDrinkToday(): Boolean {
        val today = todayProvider()
        currentTodayKey = today
        val lastIndex = storeState.waterEntries.indexOfLast { it.dateKey == today }
        if (lastIndex < 0) return false
        val updated = storeState.waterEntries.toMutableList().apply { removeAt(lastIndex) }
        storeState = storeState.copy(waterEntries = updated)
        repository.saveState(storeState)
        publishState()
        return true
    }

    fun updateDailyGoal(rawMinutes: String): MinutesValidationResult {
        val validation = parseValidMinutes(rawMinutes)
        if (validation !is MinutesValidationResult.Valid) {
            return validation
        }
        storeState = storeState.copy(dailyGoalMinutes = validation.minutes)
        repository.saveState(storeState)
        publishState()
        return validation
    }

    fun clearAllEntries() {
        lastDeletedActivity = null
        storeState = storeState.copy(
            activities = emptyList(),
            waterEntries = emptyList(),
        )
        repository.saveState(storeState)
        publishState()
    }

    private fun publishState() {
        _uiState.value = buildUiState()
    }

    private fun buildUiState(): CampusFitUiState {
        val todayKey = currentTodayKey
        val goal = storeState.dailyGoalMinutes.coerceAtLeast(1)

        val todayActivities = storeState.activities
            .filter { it.dateKey == todayKey }
            .sortedByDescending { it.createdAtMillis }
        val todayActiveMinutes = todayActivities.sumOf { it.minutes }

        val todayDrinks = storeState.waterEntries.filter { it.dateKey == todayKey }
        val todayWaterMl = todayDrinks.sumOf { it.amountMl }

        // Always expose actual total/percent, while capping ring sweep at 1f (100%)
        val progressFraction = (todayActiveMinutes.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
        val progressPercent = ((todayActiveMinutes.toFloat() / goal.toFloat()) * 100f).toInt()

        val lastSevenKeys = CampusDate.lastSevenDayKeys(todayKey)
        val weekDays = lastSevenKeys.map { dayKey ->
            val dayActivities = storeState.activities
                .filter { it.dateKey == dayKey }
                .sortedByDescending { it.createdAtMillis }
            val dayWater = storeState.waterEntries
                .filter { it.dateKey == dayKey }
                .sumOf { it.amountMl }
            DaySummary(
                dateKey = dayKey,
                isToday = dayKey == todayKey,
                activeMinutes = dayActivities.sumOf { it.minutes },
                waterMl = dayWater,
                activities = dayActivities,
            )
        }

        val weeklyActiveTotal = weekDays.sumOf { it.activeMinutes }
        val weeklyWaterTotal = weekDays.sumOf { it.waterMl }
        val weeklyDailyAverage = weeklyActiveTotal / 7
        val selectedKey = if (selectedWeekDayKey in lastSevenKeys) selectedWeekDayKey else todayKey

        return CampusFitUiState(
            selectedTab = currentTab,
            language = storeState.language,
            todayKey = todayKey,
            dailyGoalMinutes = goal,
            todayActivities = todayActivities,
            todayActiveMinutes = todayActiveMinutes,
            todayWaterMl = todayWaterMl,
            todayWaterCount = todayDrinks.size,
            todayProgressFraction = progressFraction,
            todayProgressPercent = progressPercent,
            weekDays = weekDays,
            selectedWeekDateKey = selectedKey,
            weeklyActiveTotal = weeklyActiveTotal,
            weeklyWaterTotal = weeklyWaterTotal,
            weeklyDailyAverage = weeklyDailyAverage,
            hasAnyEntries = storeState.activities.isNotEmpty() || storeState.waterEntries.isNotEmpty(),
        )
    }

    class Factory(
        private val repository: CampusFitRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CampusFitViewModel(repository) as T
        }
    }
}
