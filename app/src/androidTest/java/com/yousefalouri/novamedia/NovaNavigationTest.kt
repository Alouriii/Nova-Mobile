package com.yousefalouri.novamedia

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NovaNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeOpensAndBottomNavigationChangesScreens() {
        composeRule.onNodeWithText("A little more wonder.").assertIsDisplayed()
        composeRule.onNodeWithText("Discover").performClick()
        composeRule.onNodeWithText("Discover").assertIsDisplayed()
        composeRule.onNodeWithText("Library").performClick()
        composeRule.onNodeWithText("Your library").assertIsDisplayed()
        composeRule.onNodeWithText("Settings").performClick()
        composeRule.onNodeWithText("Developed by Yousef Alouri").assertIsDisplayed()
    }

    @Test
    fun sampleSearchAndCustomListAreUsableWithoutNetwork() {
        composeRule.onNodeWithContentDescription("Search").performClick()
        composeRule.onNodeWithText("Movie or series").performTextInput("Blue")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Blue Hour").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Blue Hour").assertIsDisplayed()
        composeRule.onNodeWithText("Library").performClick()
        composeRule.onNodeWithText("New list name").performTextInput("Watch Later")
        composeRule.onNodeWithContentDescription("Create list").performClick()
        composeRule.onNodeWithText("Watch Later").assertIsDisplayed()
    }
}
