package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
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
    fun appNameMatchesVmPlayer() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("VM Player", context.getString(R.string.app_name))
    }

    @Test
    fun bottomNavigationTraversesAllFiveTabs() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_music").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("music_library_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_video").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("video_library_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_playlists").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("playlists_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_settings").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_screen").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_screen").assertIsDisplayed()
    }

    @Test
    fun createPlaylistViaUiFlow() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_playlists").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("create_playlist_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("playlist_name_input").performTextInput("Workout Mix")
        composeTestRule.onNodeWithText("Create").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Workout Mix").assertIsDisplayed()
    }
}
