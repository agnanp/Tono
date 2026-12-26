package com.agnanp.tono

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end Compose UI instrumented test designed to run headless via `apksim --instrument`
 * as well as on physical Android 12+ devices.
 */
@RunWith(AndroidJUnit4::class)
class TonoInboxInstrumentedTest {

  @get:Rule
  val composeRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun simulatorModeFixtureInjectionReviewAndFilteringFlow() {
    // 1. Enter Simulator Mode from Onboarding screen
    composeRule.onNodeWithTag("btn_enter_simulator_mode").assertIsDisplayed().performClick()

    // 2. Open QA Fixture Drawer & inject all 5 bundled 16 kHz mono .wav fixtures
    composeRule.onNodeWithTag("btn_open_qa_drawer").assertIsDisplayed().performClick()
    composeRule.onNodeWithTag("btn_inject_all_fixtures").assertIsDisplayed().performClick()

    // 3. Wait for Room + FakeDecisionEngine pipeline to render cards
    composeRule.waitUntil(timeoutMillis = 5_000L) {
      composeRule.onAllNodesWithText("Checkout API outage before 5 PM").fetchSemanticsNodes().isNotEmpty()
    }
    composeRule.onNodeWithText("Checkout API outage before 5 PM").assertIsDisplayed()
    composeRule.onNodeWithText("Needs Review").assertIsDisplayed()

    // 4. Filter by Issue Alert and open detail sheet
    composeRule.onNodeWithTag("filter_issue_alert").performClick()
    composeRule.onNodeWithText("Checkout API outage before 5 PM").performClick()
    composeRule.onNodeWithTag("memo_detail_sheet").assertIsDisplayed()
    composeRule.onNodeWithText("Category Probability Distribution").assertIsDisplayed()
  }
}
