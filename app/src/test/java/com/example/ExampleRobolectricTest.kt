package com.example

import android.content.Context
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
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
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Calculator", appName)
  }

  @Test
  fun `standard calculation and live preview flow`() {
    composeTestRule.onNodeWithTag("key_1").performClick()
    composeTestRule.onNodeWithTag("key_2").performClick()
    composeTestRule.onNodeWithTag("key_multiply").performClick()
    composeTestRule.onNodeWithTag("key_5").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("main_display_text").assertTextEquals("12×5")
    composeTestRule.onNodeWithTag("live_preview_text").assertTextEquals("= 60")

    composeTestRule.onNodeWithTag("key_equals").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("previous_expression_text").assertTextEquals("12×5 =")
    composeTestRule.onNodeWithTag("main_display_text").assertTextEquals("60")
  }

  @Test
  fun `toggle scientific panel and compute sqrt`() {
    composeTestRule.onNodeWithTag("toggle_scientific_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("key_sqrt").performClick()
    composeTestRule.onNodeWithTag("key_8").performClick()
    composeTestRule.onNodeWithTag("key_1").performClick()
    composeTestRule.onNodeWithTag("key_equals").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("main_display_text").assertTextEquals("9")
  }
}
