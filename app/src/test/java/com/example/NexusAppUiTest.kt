package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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
    fun cloneXProSecretZonePinPadCreatesAndDismisses() {
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_safe_secure_card").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("secret_pin_input").assertIsDisplayed()
        listOf("4", "8", "2", "6").forEach { digit ->
            composeRule.onNodeWithTag("secret_pin_key_$digit").performClick()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("secret_pin_save").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Secret Zone").assertIsDisplayed()
        composeRule.onNodeWithTag("secret_zone_close").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun cloneXProNavigatesAllTabsAndMenuFeaturesWithoutCrash() {
        composeRule.waitForIdle()

        // CloneX Pro Home Dashboard renders
        composeRule.onNodeWithTag("home_dashboard_list").assertIsDisplayed()
        composeRule.onNodeWithTag("home_add_app_button").assertIsDisplayed()
        composeRule.onNodeWithTag("home_safe_secure_card").assertIsDisplayed()

        // Open overflow menu and inspect Device Info
        composeRule.onNodeWithTag("home_menu_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Device Info").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("device_info_close").performClick()
        composeRule.waitForIdle()

        // Navigate to Virtual Apps tab
        composeRule.onNodeWithTag("nav_apps").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("virtual_apps_list").assertIsDisplayed()
        composeRule.onNodeWithTag("apps_add_fab").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("apps_picker_search").performTextInput("fire")
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()

        // Navigate to Games tab
        composeRule.onNodeWithTag("nav_games").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("game_manager_list").assertIsDisplayed()
        composeRule.onNodeWithTag("game_rescan_button").performClick()
        composeRule.waitForIdle()

        // Navigate to Storage tab
        composeRule.onNodeWithTag("nav_storage").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("storage_manager_list").assertIsDisplayed()
        composeRule.onNodeWithTag("storage_manager_list")
            .performScrollToNode(hasTestTag("storage_reclaim_cache_button"))
        composeRule.onNodeWithTag("storage_reclaim_cache_button").performClick()
        composeRule.waitForIdle()

        // Navigate to Settings tab & switch themes
        composeRule.onNodeWithTag("nav_settings").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_list").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_chip_OBSIDIAN").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("theme_chip_LIGHT").performClick()
        composeRule.waitForIdle()

        // Back to CloneX Pro Home
        composeRule.onNodeWithTag("nav_home").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_dashboard_list").assertIsDisplayed()
    }
}
