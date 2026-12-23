package com.freeteaspoon.wppenhacer.ui.miuix

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.freeteaspoon.wppenhacer.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test

class ManagerParityTest {
    @get:Rule val rule = createAndroidComposeRule<MiuixMainActivity>()
    private fun text(id: Int) = rule.activity.getString(id)
    private fun primaryTab(destination: PrimaryDestination): SemanticsNodeInteraction {
        val label = text(
            when (destination) {
                PrimaryDestination.HOME -> R.string.manager_home
                PrimaryDestination.FEATURES -> R.string.manager_features
                PrimaryDestination.TOOLS -> R.string.manager_tools
            },
        )
        val matcher = hasTestTag(primaryNavigationTag(destination.ordinal)) or
            (hasContentDescription(label) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))
        return rule.onNode(matcher, useUnmergedTree = true)
    }

    private fun tools() {
        primaryTab(PrimaryDestination.TOOLS).performClick()
        rule.waitForIdle()
    }

    @Test fun launcherVisibilityPreservesManagerAccessAndRestoresTheAlias() {
        val context = rule.activity
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
        val spec = PreferenceRegistry.build(context).single { it.key == "hide_launcher_icon" }
        val controller = PreferenceController(context, prefs)
        val original = prefs.all.filterKeys { it == spec.key || it == "open_wae" }
        val pm = context.packageManager
        val launcher = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        try {
            rule.runOnIdle {
                prefs.edit().putBoolean("open_wae", false).commit()
                controller.put(spec, true)
            }
            rule.waitForIdle()
            assertEquals(null, pm.resolveActivity(launcher, 0)?.activityInfo)
            assertEquals(MiuixMainActivity::class.java.name, pm.getLaunchIntentForPackage(context.packageName)?.component?.className)
            assertEquals(true, prefs.getBoolean("open_wae", false))
            rule.runOnIdle { controller.put(spec, false) }
            rule.waitForIdle()
            assertEquals("com.freeteaspoon.wppenhacer.activities.LauncherActivity", pm.resolveActivity(launcher, 0)?.activityInfo?.name)
        } finally {
            rule.runOnIdle {
                val editor = prefs.edit().remove(spec.key).remove("open_wae")
                original.forEach { (key, value) -> editor.putBoolean(key, value as Boolean) }
                editor.commit()
            }
        }
    }

    @Test fun fileImportMatchesPlatformStorageAccess() {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(rule.activity)
        val previous = prefs.all["wallpaper"] as? Boolean
        try {
            rule.runOnIdle { prefs.edit().putBoolean("wallpaper", true).commit() }
            openFilePreference("wallpaper_file")
            // Configure appops before instrumentation. Android kills this process
            // when MANAGE_EXTERNAL_STORAGE changes, including from system Settings.
            if (android.os.Environment.isExternalStorageManager()) {
                rule.onNodeWithText(text(R.string.storage_permission), true).assertDoesNotExist()
                rule.onNodeWithText(text(R.string.manager_choose_file)).assertIsEnabled()
            } else {
                rule.onNodeWithText(text(R.string.storage_permission), true).assertIsDisplayed()
                rule.onNodeWithText(text(R.string.manager_choose_file)).assertIsNotEnabled()
            }
        } finally {
            rule.runOnIdle {
                prefs.edit().apply { if (previous == null) remove("wallpaper") else putBoolean("wallpaper", previous) }.commit()
            }
        }
    }

    @Test fun xmlImportDoesNotRequirePublicStorageAccess() {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(rule.activity)
        val previous = prefs.all["bootloader_spoofer_custom"] as? Boolean
        try {
            rule.runOnIdle { prefs.edit().putBoolean("bootloader_spoofer_custom", true).commit() }
            openFilePreference("bootloader_spoofer_xml")
            rule.onNodeWithText(text(R.string.storage_permission), true).assertDoesNotExist()
            rule.onNodeWithText(text(R.string.manager_choose_file)).assertIsEnabled()
        } finally {
            rule.runOnIdle {
                prefs.edit().apply { if (previous == null) remove("bootloader_spoofer_custom") else putBoolean("bootloader_spoofer_custom", previous) }.commit()
            }
        }
    }

    private fun openFilePreference(key: String) {
        primaryTab(PrimaryDestination.FEATURES).performClick()
        rule.onNodeWithTag("hyper_topbar_search", true).performClick()
        rule.onNode(androidx.compose.ui.test.hasSetTextAction(), true).performTextInput(key)
        val spec = PreferenceRegistry.build(rule.activity).first { it.key == key }
        rule.onNodeWithText(spec.title, true).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("preference-$key", true).performClick()
        rule.waitForIdle()
    }

    @Test fun featureSwitchRespondsToRowAndThumbTouches() {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(rule.activity)
        val previous = prefs.all["custom_filters"] as? Boolean
        try {
            rule.runOnIdle { prefs.edit().putBoolean("custom_filters", false).commit() }
            primaryTab(PrimaryDestination.FEATURES).performClick()
            rule.onNodeWithTag("hyper_topbar_search", true).performClick()
            rule.onNode(androidx.compose.ui.test.hasSetTextAction(), true).performTextInput("custom_filters")
            val spec = PreferenceRegistry.build(rule.activity).first { it.key == "custom_filters" }
            rule.onNodeWithText(spec.title, true).performClick()
            rule.waitForIdle()
            val row = rule.onNodeWithTag("preference-custom_filters", true)
            row.performTouchInput { click(androidx.compose.ui.geometry.Offset(width * .3f, height * .5f)) }
            rule.waitForIdle()
            org.junit.Assert.assertTrue(prefs.getBoolean("custom_filters", false))
            row.performTouchInput { click(androidx.compose.ui.geometry.Offset(width * .87f, height * .5f)) }
            rule.waitForIdle()
            org.junit.Assert.assertFalse(prefs.getBoolean("custom_filters", true))
        } finally {
            rule.runOnIdle {
                prefs.edit().apply { if (previous == null) remove("custom_filters") else putBoolean("custom_filters", previous) }.commit()
            }
        }
    }

    @Test fun glassNavigationDragCommitsAfterReversalAndRelease() {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(rule.activity)
        val key = ManagerAppearanceSettings.KEY_NAVIGATION_CONTENT
        val previous = prefs.getString(key, null)
        try {
            rule.runOnIdle {
                prefs.edit().putString(key, ManagerNavigationContent.ICON_AND_TEXT.name).commit()
            }
            primaryTab(PrimaryDestination.HOME).performClick()
            rule.waitForIdle()
            val start = primaryTab(PrimaryDestination.HOME).fetchSemanticsNode().boundsInRoot.center
            val end = primaryTab(PrimaryDestination.TOOLS).fetchSemanticsNode().boundsInRoot.center
            rule.onRoot().performTouchInput { down(start); moveTo(start + (end - start) * .1f, 300) }
            primaryTab(PrimaryDestination.HOME).assertIsSelected()
            rule.onRoot().performTouchInput { moveTo(end, 450) }
            // Native GlassNavigationBar previews the pill while held and commits on release.
            primaryTab(PrimaryDestination.HOME).assertIsSelected()
            rule.onRoot().performTouchInput { moveTo(start, 450) }
            primaryTab(PrimaryDestination.HOME).assertIsSelected()
            rule.onRoot().performTouchInput { up() }
            primaryTab(PrimaryDestination.HOME).assertIsSelected()
            rule.onRoot().performTouchInput { down(start); moveTo(start + (end - start) * .1f, 600); up() }
            primaryTab(PrimaryDestination.HOME).assertIsSelected()
            rule.onRoot().performTouchInput { down(start); moveTo(end, 600); up() }
            primaryTab(PrimaryDestination.TOOLS).assertIsSelected()
        } finally {
            rule.runOnIdle {
                prefs.edit().apply {
                    if (previous == null) remove(key) else putString(key, previous)
                }.commit()
            }
        }
    }

    @Test fun togglingPredictiveBackAppliesLiveAndKeepsChildRoute() {
        val prefs = androidx.preference.PreferenceManager.getDefaultSharedPreferences(rule.activity)
        val original = prefs.all.mapValues { requireNotNull(it.value) }
        val key = ManagerAppearanceSettings.KEY_PREDICTIVE_BACK
        try {
            tools()
            rule.onNodeWithText(text(R.string.manager_appearance), true).performClick()
            rule.waitForIdle()
            val initial = original[key] as? Boolean ?: true
            for (enabled in listOf(!initial, initial)) {
                val before = rule.activity
                rule.runOnIdle { PreferenceController(before, prefs).replaceAll(original + (key to enabled)) }
                rule.waitForIdle()
                assertSame("Predictive back updates live without recreating the Activity", before, rule.activity)
                rule.onNodeWithText(text(R.string.manager_predictive_back), true).assertIsDisplayed()
                assertEquals(enabled, prefs.getBoolean(key, true))
            }
        } finally {
            rule.runOnIdle { PreferenceController(rule.activity, prefs).replaceAll(original) }
        }
    }

    @Test fun popupBackAndChildBackKeepActivityAlive() {
        tools()
        rule.onNodeWithText(text(R.string.manager_appearance), true).performClick()
        rule.onNodeWithText(text(R.string.manager_theme_mode), true).performClick()
        rule.waitForIdle()
        androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("input keyevent KEYCODE_BACK").close()
        rule.waitForIdle()
        rule.onNodeWithText(text(R.string.manager_theme_mode), true).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.manager_back), true).performClick()
        rule.waitForIdle()
        primaryTab(PrimaryDestination.TOOLS).assertIsDisplayed()
    }

    @Test fun featureSettingsUseChildRoutesAndReturnToFeatures() {
        primaryTab(PrimaryDestination.FEATURES).performClick()
        rule.onNodeWithTag("hyper_topbar_search", true).performClick()
        rule.onNode(androidx.compose.ui.test.hasSetTextAction(), true).performTextInput("wallpaper_file")
        rule.waitForIdle()
        val spec = PreferenceRegistry.build(rule.activity).first { it.key == "wallpaper_file" }
        rule.onNodeWithText(spec.title, true).performClick()
        rule.waitForIdle()
        // NavDisplay retains the shell underneath the child to preserve its state.
        rule.onNodeWithTag("preference-${spec.key}", true).assertIsDisplayed()
        rule.onNodeWithContentDescription(text(R.string.manager_back), true).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("hyper_topbar_search", true).assertIsDisplayed()
    }

    @Test fun backDuringTabMotionReturnsToHome() {
        rule.mainClock.autoAdvance = false
        try {
            primaryTab(PrimaryDestination.TOOLS).performClick()
            rule.mainClock.advanceTimeByFrame()
            systemBack()
            rule.mainClock.advanceTimeBy(1000)
            primaryTab(PrimaryDestination.HOME).assertIsSelected()
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    @Test fun aboutAnimationAllowsMenuBackAndChildBack() {
        tools()
        rule.onNodeWithText(text(R.string.about), true).performClick()
        rule.waitForIdle()
        rule.onNodeWithContentDescription(text(R.string.manager_more), true).performClick()
        rule.onNodeWithText(text(R.string.manager_credits), true).assertIsDisplayed()
        systemBack()
        rule.waitForIdle()
        rule.onNodeWithContentDescription(text(R.string.manager_back), true).performClick()
        rule.waitForIdle()
        primaryTab(PrimaryDestination.TOOLS).assertIsSelected()
    }

    @Test fun backImmediatelyAfterChildPopReturnsToHome() {
        tools()
        rule.onNodeWithText(text(R.string.manager_appearance), true).performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        try {
            rule.onNodeWithContentDescription(text(R.string.manager_back), true).performClick()
            rule.mainClock.advanceTimeByFrame()
            systemBack()
            rule.mainClock.advanceTimeBy(1000)
            primaryTab(PrimaryDestination.HOME).assertIsSelected()
        } finally {
            rule.mainClock.autoAdvance = true
        }
    }

    private fun systemBack() {
        shell("input keyevent KEYCODE_BACK")
    }

    private fun shell(value: String) {
        val command = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
            .uiAutomation.executeShellCommand(value)
        android.os.ParcelFileDescriptor.AutoCloseInputStream(command).use { it.readBytes() }
    }
}
