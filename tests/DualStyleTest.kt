package demo.settings

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DualStyleTest {
    @Test
    fun expandedPlainRailUsesMotionAndSwitchingStyleKeepsTheDestination() = runSkikoComposeUiTest(
        size = Size(1320f, 900f)
    ) {
        var style by mutableStateOf(SettingsStyle.OS3)
        setContent {
            DualStyle(
                value = Settings(blurEnabled = false),
                onChange = {},
                style = style,
                modifier = Modifier.size(1260.dp, 820.dp),
                windowInsets = WindowInsets(0)
            )
        }
        val heading = onNodeWithText("Appearance")
        val start = heading.assertIsDisplayed().getUnclippedBoundsInRoot().left
        mainClock.autoAdvance = false
        onNode(hasText("Profile") and hasClickAction()).performClick()
        mainClock.advanceTimeBy(64)
        assertTrue(heading.getUnclippedBoundsInRoot().left > start)
        mainClock.autoAdvance = true
        val displayName = onNodeWithText("Display name")
        displayName.assertIsDisplayed()
        runOnIdle { style = SettingsStyle.OS4 }
        displayName.assertIsDisplayed()
        onNodeWithContentDescription("Collapse navigation rail").assertIsDisplayed()
        onNodeWithContentDescription("Profile").assertIsSelected()
    }

    @Test
    fun switchingDuringEditingRetainsTheTabAndDraftAndCommitsOnce() = runComposeUiTest {
        var style by mutableStateOf(SettingsStyle.OS3)
        var value by mutableStateOf(Settings(blurEnabled = false))
        val names = mutableListOf<String>()
        setContent {
            DualStyle(
                value = value,
                onChange = { edit ->
                    value = edit(value)
                    names.add(value.name)
                },
                style = style,
                modifier = Modifier.size(width = 390.dp, height = 720.dp)
            )
        }
        onNode(
            hasText("Profile") and hasClickAction()
        ).performSemanticsAction(SemanticsActions.OnClick)
        val row = onNode(hasText("Display name") and hasClickAction())
        row.performClick()
        val field = onNode(hasSetTextAction())
        field.performTextReplacement("  Rain  ")
        runOnIdle { style = SettingsStyle.OS4 }
        field.assertIsFocused().assertTextContains("  Rain  ")
        onNodeWithText("Save").performSemanticsAction(SemanticsActions.OnClick)
        row.assertIsFocused().assertTextContains("Rain")
        runOnIdle { style = SettingsStyle.OS3 }
        row.assertTextContains("Rain").performClick()
        field.performTextReplacement("Discarded")
        mainClock.autoAdvance = false
        onNodeWithText("Cancel").performSemanticsAction(SemanticsActions.OnClick)
        mainClock.advanceTimeBy(48)
        runOnIdle { style = SettingsStyle.OS4 }
        mainClock.autoAdvance = true
        field.assertDoesNotExist()
        row.assertTextContains("Rain").performClick()
        field.assertIsFocused().assertTextContains("Rain")
        assertEquals(listOf("Rain"), names)
    }

    @Test
    fun switchingStylesDoesNotResetCollapsedHeaderOrPreferences() = runComposeUiTest {
        var style by mutableStateOf(SettingsStyle.OS4)
        var value by mutableStateOf(Settings(blurEnabled = false))
        setContent {
            DualStyle(
                value = value,
                onChange = { edit -> value = edit(value) },
                style = style,
                modifier = Modifier.size(width = 390.dp, height = 720.dp),
                windowInsets = WindowInsets(0)
            )
        }
        onNodeWithText("Smooth corners").performSemanticsAction(SemanticsActions.OnClick)
        val heading = onNodeWithText("Appearance")
        val expanded = heading.getUnclippedBoundsInRoot().top
        onNode(
            hasScrollToIndexAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        ).performTouchInput {
            swipeUp(
                startY = centerY,
                endY = centerY - 160f
            )
        }
        val collapsed = heading.getUnclippedBoundsInRoot().top
        assertTrue(collapsed < expanded)
        runOnIdle { style = SettingsStyle.OS3 }
        onNode(isToggleable() and hasAnyAncestor(hasText("Smooth corners"))).assertIsOff()
        runOnIdle { style = SettingsStyle.OS4 }
        assertEquals(collapsed, heading.getUnclippedBoundsInRoot().top)
    }
}
