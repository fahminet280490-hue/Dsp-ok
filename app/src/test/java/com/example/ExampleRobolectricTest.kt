package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  @Config(qualifiers = "w360dp-h780dp")
  fun `all six tabs render without crash in portrait`() {
    listOf("tab_equalizer", "tab_delay", "tab_volume", "tab_effect", "tab_frequency", "tab_tuning")
      .forEach { tag ->
        composeTestRule.onNodeWithTag(tag).performClick()
        composeTestRule.waitForIdle()
      }
  }

  @Test
  @Config(qualifiers = "w800dp-h400dp")
  fun `all six tabs render without crash in landscape`() {
    listOf("tab_equalizer", "tab_delay", "tab_volume", "tab_effect", "tab_frequency", "tab_tuning")
      .forEach { tag ->
        composeTestRule.onNodeWithTag(tag).performClick()
        composeTestRule.waitForIdle()
      }
  }
}
