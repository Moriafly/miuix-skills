package demo.settings

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SettingsTest {
    @Test
    fun shaderFallbackPreservesIndependentPreferences() = runComposeUiTest {
        val initial = Settings(blurEnabled = true, smoothCorners = true)
        var value by mutableStateOf(initial)
        var supported by mutableStateOf(false)
        setContent {
            SettingsTheme(value) {
                SettingsShell(value, { value = it }, WindowInsets(0), false, false, supported)
            }
        }

        // Disabled rows lose their click action; the nested switches expose the effective values.
        val blur = onNodeWithText("背景模糊")
        val corners = onNodeWithText("平滑圆角")
        blur.assertHasNoClickAction()
        corners.assertHasNoClickAction()
        onAllNodes(isToggleable()).assertCountEquals(2).assertAll(isNotEnabled() and isOff())
        runOnIdle {
            assertEquals(initial, value)
            supported = true
        }

        fun switchFor(title: String) = onNode(isToggleable() and hasAnyAncestor(hasText(title)))
        val blurSwitch = switchFor("背景模糊")
        val cornerSwitch = switchFor("平滑圆角")
        blurSwitch.assertIsEnabled().assertIsOn()
        cornerSwitch.assertIsEnabled().assertIsOn()
        blur.activate()
        blurSwitch.assertIsOff()
        cornerSwitch.assertIsOn()
        runOnIdle { assertEquals(initial.copy(blurEnabled = false), value) }

        blur.activate()
        corners.activate()
        blurSwitch.assertIsOn()
        cornerSwitch.assertIsOff()
        runOnIdle { assertEquals(initial.copy(smoothCorners = false), value) }
    }

    @Test
    fun nameEditorCyclesFocusDiscardsDraftsAndSavesTrimmedName() = runComposeUiTest {
        var value by mutableStateOf(Settings())
        setContent { SettingsApp(value, { value = it }) }
        onNode((hasText("资料") or hasContentDescription("资料")) and hasClickAction()).activate()
        val row = onNode(hasText("显示名称") and hasClickAction())
        val field = onNode(hasSetTextAction())
        val cancel = onNodeWithText("取消")
        val save = onNodeWithText("保存")
        fun tab() = onRoot().performKeyInput { pressKey(Key.Tab) }
        fun backTab() = onRoot().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) } }

        row.activate()
        field.assertIsFocused().assertTextContains("访客")
        tab()
        cancel.assertIsFocused()
        tab()
        save.assertIsFocused()
        tab()
        field.assertIsFocused()
        backTab()
        save.assertIsFocused()
        onRoot().performKeyInput { pressKey(Key.Escape) }
        field.assertDoesNotExist()
        row.assertIsFocused()

        row.activate()
        field.assertIsFocused().performTextClearance()
        backTab()
        cancel.assertIsFocused()
        tab()
        field.assertIsFocused().performTextReplacement("临时名称")
        field.assertTextContains("临时名称")
        cancel.activate()
        row.assertIsFocused().assertTextContains("访客")
        runOnIdle { assertEquals("访客", value.name) }

        row.activate()
        field.assertIsFocused().assertTextContains("访客").performTextReplacement("  小林  ")
        save.activate()
        field.assertDoesNotExist()
        row.assertIsFocused().assertTextContains("小林")
        runOnIdle { assertEquals("小林", value.name) }
    }

    private fun SemanticsNodeInteraction.activate() = performSemanticsAction(SemanticsActions.OnClick)
}
