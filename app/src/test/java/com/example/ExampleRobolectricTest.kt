package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActivityType
import com.example.data.CampusFitRepository
import com.example.data.MinutesValidationResult
import com.example.ui.CampusFitViewModel
import com.example.ui.CampusTab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var repository: CampusFitRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(CampusFitRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        repository = CampusFitRepository(context)
    }

    @Test
    fun `app name matches CampusFit`() {
        assertEquals("CampusFit", context.getString(R.string.app_name))
    }

    @Test
    fun `starts empty with 30 minute goal`() {
        val vm = CampusFitViewModel(repository, todayProvider = { "2026-12-31" })
        val state = vm.uiState.value

        assertEquals(30, state.dailyGoalMinutes)
        assertEquals(0, state.todayActiveMinutes)
        assertEquals(0, state.todayWaterMl)
        assertEquals(0, state.todayWaterCount)
        assertTrue(state.todayActivities.isEmpty())
        assertEquals(7, state.weekDays.size)
        assertEquals(0, state.weeklyActiveTotal)
        assertFalse(state.hasAnyEntries)
    }

    @Test
    fun `walking 12 plus badminton 18 reaches 30 deleting walk leaves 18 and water undo leaves 250 mL`() {
        var now = 1_700_000_000_000L
        val vm = CampusFitViewModel(
            repository = repository,
            todayProvider = { "2026-12-31" },
            clockProvider = { now.also { now += 60_000L } },
        )

        val walkResult = vm.logActivity(ActivityType.WALKING, "12")
        assertTrue(walkResult is MinutesValidationResult.Valid)
        assertEquals(12, vm.uiState.value.todayActiveMinutes)

        val badmintonResult = vm.logActivity(ActivityType.BADMINTON, "18")
        assertTrue(badmintonResult is MinutesValidationResult.Valid)
        assertEquals(30, vm.uiState.value.todayActiveMinutes)
        assertEquals(1f, vm.uiState.value.todayProgressFraction, 0.001f)
        assertEquals(100, vm.uiState.value.todayProgressPercent)

        val walkEntry = vm.uiState.value.todayActivities.first { it.type == ActivityType.WALKING }
        val removed = vm.deleteActivity(walkEntry.id)
        assertNotNull(removed)
        assertEquals(18, vm.uiState.value.todayActiveMinutes)
        assertEquals(18, vm.uiState.value.weeklyActiveTotal)

        // Two water taps then Undo leaves 250 mL
        vm.addWaterDrink()
        vm.addWaterDrink()
        assertEquals(500, vm.uiState.value.todayWaterMl)
        assertEquals(2, vm.uiState.value.todayWaterCount)

        assertTrue(vm.undoLastWaterDrinkToday())
        assertEquals(250, vm.uiState.value.todayWaterMl)
        assertEquals(1, vm.uiState.value.todayWaterCount)

        // Undo deleted walk restores 30 min
        assertTrue(vm.undoDeleteActivity())
        assertEquals(30, vm.uiState.value.todayActiveMinutes)
    }

    @Test
    fun `ring caps at 100 percent while showing actual total above goal`() {
        val vm = CampusFitViewModel(repository, todayProvider = { "2026-12-31" })
        vm.logActivity(ActivityType.GYM, "45")

        val state = vm.uiState.value
        assertEquals(45, state.todayActiveMinutes)
        assertEquals(1f, state.todayProgressFraction, 0.001f)
        assertEquals(150, state.todayProgressPercent)
    }

    @Test
    fun `rejects invalid minutes and goal inputs`() {
        val vm = CampusFitViewModel(repository, todayProvider = { "2026-12-31" })

        assertEquals(MinutesValidationResult.Empty, vm.logActivity(ActivityType.WALKING, ""))
        assertEquals(MinutesValidationResult.Empty, vm.logActivity(ActivityType.WALKING, "   "))
        assertEquals(MinutesValidationResult.Invalid, vm.logActivity(ActivityType.WALKING, "0"))
        assertEquals(MinutesValidationResult.Invalid, vm.logActivity(ActivityType.WALKING, "-10"))
        assertEquals(MinutesValidationResult.Invalid, vm.logActivity(ActivityType.WALKING, "12.5"))
        assertEquals(MinutesValidationResult.Invalid, vm.logActivity(ActivityType.WALKING, "1441"))
        assertEquals(MinutesValidationResult.Invalid, vm.logActivity(ActivityType.WALKING, "abc"))
        assertEquals(0, vm.uiState.value.todayActiveMinutes)

        assertEquals(MinutesValidationResult.Invalid, vm.updateDailyGoal("0"))
        assertEquals(MinutesValidationResult.Invalid, vm.updateDailyGoal("2000"))
        assertEquals(30, vm.uiState.value.dailyGoalMinutes)

        assertTrue(vm.updateDailyGoal("45") is MinutesValidationResult.Valid)
        assertEquals(45, vm.uiState.value.dailyGoalMinutes)
    }

    @Test
    fun `persists across relaunch and handles date rollover`() {
        var fakeToday = "2026-12-30"
        val vm1 = CampusFitViewModel(repository, todayProvider = { fakeToday })
        vm1.updateDailyGoal("40")
        vm1.logActivity(ActivityType.CYCLING, "20")
        vm1.addWaterDrink()

        // Simulate app relaunch with fresh ViewModel & repository reading same SharedPreferences
        val reloadedRepo = CampusFitRepository(context)
        val vm2 = CampusFitViewModel(reloadedRepo, todayProvider = { fakeToday })
        assertEquals(40, vm2.uiState.value.dailyGoalMinutes)
        assertEquals(20, vm2.uiState.value.todayActiveMinutes)
        assertEquals(250, vm2.uiState.value.todayWaterMl)

        // Simulate midnight rollover to next day
        fakeToday = "2026-12-31"
        vm2.refreshDate()
        assertEquals("2026-12-31", vm2.uiState.value.todayKey)
        assertEquals(0, vm2.uiState.value.todayActiveMinutes)
        assertEquals(0, vm2.uiState.value.todayWaterMl)

        // Previous day remains visible in the 7-day Week summary
        vm2.selectTab(CampusTab.WEEK)
        val yesterday = vm2.uiState.value.weekDays.first { it.dateKey == "2026-12-30" }
        assertEquals(20, yesterday.activeMinutes)
        assertEquals(250, yesterday.waterMl)
        assertEquals(20, vm2.uiState.value.weeklyActiveTotal)
        assertEquals(7, vm2.uiState.value.weekDays.size)
        assertEquals(0, vm2.uiState.value.weekDays.first().activeMinutes)

        // Clear all wipes entries but preserves goal
        vm2.clearAllEntries()
        assertEquals(0, vm2.uiState.value.weeklyActiveTotal)
        assertEquals(0, vm2.uiState.value.weeklyWaterTotal)
        assertEquals(40, vm2.uiState.value.dailyGoalMinutes)
        assertFalse(vm2.uiState.value.hasAnyEntries)
    }

    @Test
    fun `corrupt JSON in SharedPreferences falls back cleanly to empty state`() {
        context.getSharedPreferences(CampusFitRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(CampusFitRepository.KEY_STATE_JSON, "{not valid json")
            .commit()

        val state = CampusFitRepository(context).loadState()
        assertEquals(30, state.dailyGoalMinutes)
        assertEquals(com.example.data.AppLanguage.ENGLISH, state.language)
        assertTrue(state.activities.isEmpty())
        assertTrue(state.waterEntries.isEmpty())
    }

    @Test
    fun `language switch persists across relaunch and clear all`() {
        val vm1 = CampusFitViewModel(repository, todayProvider = { "2026-12-31" })
        assertEquals(com.example.data.AppLanguage.ENGLISH, vm1.uiState.value.language)

        vm1.toggleLanguage()
        assertEquals(com.example.data.AppLanguage.MALAYALAM, vm1.uiState.value.language)
        vm1.logActivity(ActivityType.WALKING, "15")

        // Relaunch with fresh repository and ViewModel
        val reloaded = CampusFitViewModel(
            repository = CampusFitRepository(context),
            todayProvider = { "2026-12-31" },
        )
        assertEquals(com.example.data.AppLanguage.MALAYALAM, reloaded.uiState.value.language)
        assertEquals(15, reloaded.uiState.value.todayActiveMinutes)

        // Clear all entries preserves Malayalam language preference
        reloaded.clearAllEntries()
        assertEquals(0, reloaded.uiState.value.todayActiveMinutes)
        assertEquals(com.example.data.AppLanguage.MALAYALAM, reloaded.uiState.value.language)

        // Toggle back to English
        reloaded.toggleLanguage()
        assertEquals(com.example.data.AppLanguage.ENGLISH, reloaded.uiState.value.language)
    }

    @Test
    fun `malayalam short weekday uses clean abbreviation without splitting characters`() {
        val thursdayMl = com.example.data.CampusDate.formatShortWeekday(
            "2026-12-31",
            java.util.Locale.forLanguageTag("ml"),
        )
        assertEquals("വ്യാ", thursdayMl)
    }
}
