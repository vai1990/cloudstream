package com.example

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.catalog.JsonRepoFetcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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

        composeTestRule.onNodeWithTag("hero_details_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("detail_back_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_bar_search").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("search_query_input").fetchSemanticsNode()

        composeTestRule.onNodeWithTag("nav_bar_library").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_bar_sources").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_repo_button").fetchSemanticsNode()
    }

    @Test
    fun parsesM3uAndFlexibleJsonAndDetectsCloudStreamRepoJson() {
        val fetcher = JsonRepoFetcher()

        val m3u = """
            #EXTM3U
            #EXTINF:-1 tvg-logo="https://example.com/logo.png" group-title="Science",NASA Live
            https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8
        """.trimIndent()
        val m3uResult = fetcher.parseFeedBody(m3u, "https://example.com/open-tv.m3u8")
        assertTrue(m3uResult.isSuccess)
        assertEquals("NASA Live", m3uResult.getOrThrow().items.first().title)

        val flexibleJson = """[{"name":"Test Movie","url":"https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4"}]"""
        val jsonResult = fetcher.parseFeedBody(flexibleJson, "https://example.com/movies.json")
        assertTrue(jsonResult.isSuccess)
        assertEquals("Test Movie", jsonResult.getOrThrow().items.first().title)

        val csRepo = """{"name":"Eclipsia","manifestVersion":1,"pluginLists":["https://cs.eclipsia.dpdns.org/plugins.json"]}"""
        val csResult = fetcher.parseFeedBody(csRepo, "https://cs.eclipsia.dpdns.org/repo.json")
        assertTrue(csResult.isFailure)
        assertTrue(csResult.exceptionOrNull()?.message.orEmpty().contains(".cs3"))
    }
}
