package com.freeteaspoon.wppenhacer.ui.miuix

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.freeteaspoon.wppenhacer.R
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ManagerShellTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MiuixMainActivity>()

    private fun primaryTab(destination: PrimaryDestination): SemanticsNodeInteraction {
        val label = composeRule.activity.getString(
            when (destination) {
                PrimaryDestination.HOME -> R.string.manager_home
                PrimaryDestination.FEATURES -> R.string.manager_features
                PrimaryDestination.TOOLS -> R.string.manager_tools
            },
        )
        val matcher = hasTestTag(primaryNavigationTag(destination.ordinal)) or
            (hasContentDescription(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        return composeRule.onNode(matcher, useUnmergedTree = true)
    }

    @Test
    fun threePrimaryDestinationsAreReachable() {
        val activity = composeRule.activity
        PrimaryDestination.entries.zip(
            listOf(
                R.string.manager_home,
                R.string.manager_features,
                R.string.manager_tools,
            ),
        ).forEach { (destination, resource) ->
            val label = activity.getString(resource)
            primaryTab(destination).performClick()
            composeRule.waitForIdle()
            composeRule.onAllNodesWithText(label, useUnmergedTree = true).onFirst().assertIsDisplayed()
        }
    }

    @Test
    fun featuresTabShowsSearchActionAndCategories() {
        val activity = composeRule.activity
        primaryTab(PrimaryDestination.FEATURES).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hyper_topbar_search", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText(activity.getString(R.string.manager_customize), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun featuresSearchFindsPreferencesFromOtherPages() {
        val activity = composeRule.activity
        primaryTab(PrimaryDestination.FEATURES).performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hyper_topbar_search", true).performClick()
        composeRule.onNode(androidx.compose.ui.test.hasSetTextAction(), true).performTextInput("block calls")
        composeRule.waitForIdle()

        composeRule.onNodeWithText(activity.getString(R.string.call_blocker), useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun tappingAbovePreferenceDialogWaitsForExitAnimation() {
        val title = composeRule.activity.getString(R.string.textonahora)
        primaryTab(PrimaryDestination.FEATURES).performClick()
        composeRule.onNodeWithTag("hyper_topbar_search", true).performClick()
        composeRule.onNode(androidx.compose.ui.test.hasSetTextAction(), true).performTextInput("text_in_hour")
        composeRule.onNodeWithText(title, useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        // Search highlights the matching preference in its destination page.
        composeRule.onNodeWithTag("preference-text_in_hour", useUnmergedTree = true).performClick()
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction()).assertExists()

        composeRule.mainClock.autoAdvance = false
        try {
            composeRule.onRoot().performTouchInput {
                click(Offset(center.x, height * 0.1f))
            }
            composeRule.mainClock.advanceTimeBy(32)
            composeRule.onNode(hasSetTextAction()).assertExists()
        } finally {
            composeRule.mainClock.autoAdvance = true
        }
        // Let the glass spring and the keyboard finish independently.
        composeRule.waitForIdle()
        composeRule.onNode(hasSetTextAction()).assertDoesNotExist()

        composeRule.onNodeWithTag("preference-text_in_hour", useUnmergedTree = true).performClick()
        composeRule.onNode(hasSetTextAction()).assertExists()
    }
}
