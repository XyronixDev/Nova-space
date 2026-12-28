package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.ui.navigation.NexusDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Full end-to-end Robolectric Compose UI test verifying MainActivity launches cleanly,
 * all 5 tabs navigate without crashing, interactive controls respond, and destinations are non-null.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class NexusAppUiTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun destinationsHaveUniqueNonNullRoutes() {
        val all = NexusDestination.all
        assertEquals(5, all.size)
        assertTrue(all.all { it.route.isNotBlank() })
        assertEquals(5, all.map { it.route }.toSet().size)
    }

    @Test
    fun mainActivityNavigatesAcrossAllTabsAndControlsWithoutCrash() {
        composeRule.waitForIdle()

        // Home Dashboard renders
        composeRule.onNodeWithTag("home_dashboard_list").assertIsDisplayed()
        composeRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("home_add_app_button"))
        composeRule.onNodeWithTag("home_add_app_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_add_game_button").assertIsDisplayed()

        // Navigate to Virtual Apps tab
        composeRule.onNodeWithTag("nav_apps").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("virtual_apps_list").assertIsDisplayed()
        composeRule.onNodeWithTag("apps_filter_GAMES").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apps_filter_ALL").performClick()
        composeRule.waitForIdle()

        // Open Add Workspace modal bottom sheet and type in search
        composeRule.onNodeWithTag("apps_add_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apps_picker_search").performTextInput("fire")
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        // Navigate to Games tab (rescan)
        composeRule.onNodeWithTag("nav_games").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_manager_list").assertIsDisplayed()
        composeRule.onNodeWithTag("game_rescan_button").performClick()
        composeRule.waitForIdle()

        // Navigate to Storage Vault tab
        composeRule.onNodeWithTag("nav_storage").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("storage_manager_list").assertIsDisplayed()
        composeRule.onNodeWithTag("storage_manager_list")
            .performScrollToNode(hasTestTag("storage_reclaim_cache_button"))
        composeRule.onNodeWithTag("storage_reclaim_cache_button").performClick()
        composeRule.waitForIdle()

        // Navigate to Settings & Diagnostics tab and exercise chips & toggles
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_chip_LIGHT").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_chip_OBSIDIAN").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("perf_chip_LOW_MEMORY").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("perf_chip_BALANCED").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("toggle_sha256"))
        composeRule.onNodeWithTag("toggle_sha256").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("toggle_sha256").performClick()
        composeRule.waitForIdle()

        // Navigate back to Home cleanly
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_dashboard_list").assertIsDisplayed()
    }
}
