package com.example.beanlog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

@RunWith(AndroidJUnit4::class)
class ScaleScreenSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun scaleScreenCanBeOpenedFromMainNavigation() {
        composeRule.onNodeWithText("Scale").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("LIVE WEIGHT").assertIsDisplayed()
    }
}
