package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appLaunchesAndNavigatesAllScreensWithoutCrash() {
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeTestRule.onNodeWithTag("profile_card_3").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("profile_card_3").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            runCatching {
                composeTestRule.onNodeWithTag("nav_bar_home").fetchSemanticsNode()
                true
            }.getOrDefault(false)
        }

        // Open hero details screen
        composeTestRule.onNodeWithTag("hero_details_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("detail_back_button").performClick()
        composeTestRule.waitForIdle()

        // Navigate Search -> Library -> Sources
        composeTestRule.onNodeWithTag("nav_bar_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_query_input").fetchSemanticsNode()

        composeTestRule.onNodeWithTag("nav_bar_library").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_bar_sources").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_repo_button").fetchSemanticsNode()
    }
}
