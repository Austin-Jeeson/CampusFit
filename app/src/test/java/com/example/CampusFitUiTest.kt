package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.CampusFitRepository
import com.example.ui.CampusFitViewModel
import com.example.ui.theme.CampusFitTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CampusFitUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var viewModel: CampusFitViewModel

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(CampusFitRepository.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        viewModel = CampusFitViewModel(
            repository = CampusFitRepository(context),
            todayProvider = { "2026-12-31" },
        )
    }

    @Test
    fun `end to end UI flow for activities delete water undo and week tab`() {
        composeRule.setContent {
            CampusFitTheme(darkTheme = false) {
                CampusFitApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        // Starts at 0 min and 0 mL
        composeRule.onNodeWithTag("today_active_minutes_value").assertTextEquals("0")
        composeRule.onNodeWithTag("today_water_value").assertTextEquals("0 mL")

        // Log 12 min walking
        composeRule.onNodeWithTag("log_activity_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("activity_chip_walking").performClick()
        composeRule.onNodeWithTag("log_minutes_input").performTextInput("12")
        composeRule.onNodeWithTag("log_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_active_minutes_value").assertTextEquals("12")

        // Log 18 min badminton -> 30 total
        composeRule.onNodeWithTag("log_activity_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("activity_chip_badminton").performClick()
        composeRule.onNodeWithTag("log_minutes_input").performTextInput("18")
        composeRule.onNodeWithTag("log_save_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_active_minutes_value").assertTextEquals("30")
        composeRule.onNodeWithTag("today_goal_status").assertTextEquals("Goal reached")

        // Delete Walking (12 min) -> leaves 18 min
        composeRule.onNodeWithContentDescription("Delete Walking, 12 minutes")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_active_minutes_value").assertTextEquals("18")

        // Tap +250 mL twice -> 500 mL, then Undo -> 250 mL
        composeRule.onNodeWithTag("add_water_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("add_water_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_water_value").assertTextEquals("500 mL")

        composeRule.onNodeWithTag("undo_water_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("today_water_value").assertTextEquals("250 mL")

        // Switch to Week tab -> weekly total shows 18 min and selected day shows 250 mL
        composeRule.onNodeWithTag("tab_week").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("week_total_minutes").assertTextEquals("18")
        composeRule.onNodeWithTag("week_selected_day_water")
            .performScrollTo()
            .assertIsDisplayed()
            .assertTextEquals("250 mL water")
    }

    @Test
    fun `language switch toggles UI live between English and Malayalam`() {
        composeRule.setContent {
            CampusFitTheme(darkTheme = false) {
                CampusFitApp(viewModel = viewModel)
            }
        }
        composeRule.waitForIdle()

        // Default English
        composeRule.onNodeWithTag("language_switch_button").assertIsDisplayed()
        composeRule.onNodeWithTag("log_activity_button").assertTextEquals("Log activity")
        composeRule.onNodeWithContentDescription("Switch language to Malayalam").performClick()
        composeRule.waitForIdle()

        // Switched to Malayalam
        composeRule.onNodeWithContentDescription("Switch language to English").assertIsDisplayed()
        composeRule.onNodeWithTag("log_activity_button").assertTextEquals("വ്യായാമം ചേർക്കുക")
        composeRule.onNodeWithTag("tab_today").assertTextEquals("ഇന്ന്")
        composeRule.onNodeWithTag("tab_week").assertTextEquals("ആഴ്ച")
        composeRule.onNodeWithContentDescription("Switch language to English").performClick()
        composeRule.waitForIdle()

        // Back to English
        composeRule.onNodeWithContentDescription("Switch language to Malayalam").assertIsDisplayed()
        composeRule.onNodeWithTag("log_activity_button").assertTextEquals("Log activity")
    }
}
