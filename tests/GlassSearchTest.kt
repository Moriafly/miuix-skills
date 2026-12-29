package demo.settings

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import top.yukonga.miuix.kmp.preference.ArrowPreference
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class GlassSearchTest {
    private val appearance =
        listOf(SearchItem("corners", "Smooth corners"), SearchItem("blur", "Background blur"))

    @Test
    fun dismissedQueryCanBeRestoredWithoutFilteringTheNextSession() = runComposeUiTest {
        var result = ""
        setContent {
            SettingsTheme(
                value = Settings()
            ) {
                GlassSearch(
                    entries = appearance,
                    blurActive = false,
                    onResult = { result = it }
                )
            }
        }
        val entry = onNodeWithText("Search settings")
        val input = onNode(hasSetTextAction())
        entry.performClick()
        input.performTextReplacement("corners")
        onNodeWithText("Smooth corners").assertIsDisplayed()
        onRoot().performKeyInput { pressKey(Key.Escape) }
        input.assertDoesNotExist()
        entry.assertIsFocused().performClick()
        onNodeWithText("Smooth corners").assertDoesNotExist()
        onNodeWithText("Restore last search").performClick()
        input.assertTextContains("corners")
        onNodeWithText("Background blur").assertDoesNotExist()
        onNodeWithText("Smooth corners").performClick()
        input.assertDoesNotExist()
        assertEquals("corners", result)
    }

    @Test
    fun searchOwnsFocusSemanticsAndTouchUntilDismissal() = runComposeUiTest {
        val opened = mutableListOf<String>()
        setContent {
            SettingsTheme(
                value = Settings()
            ) {
                GlassSearch(
                    entries = appearance,
                    blurActive = false,
                    onResult = { opened.add(it) }
                )
            }
        }
        val row = onNodeWithText("Background blur")
        val position = row.fetchSemanticsNode().boundsInRoot.center
        val entry = onNodeWithText("Search settings")
        entry.performClick()
        onNode(hasSetTextAction()).assertIsFocused()
        entry.assertDoesNotExist()
        row.assertDoesNotExist()
        onRoot().performTouchInput { click(position) }
        repeat(4) {
            onRoot().performKeyInput { pressKey(Key.Tab) }
            onAllNodes(isFocused()).assertCountEquals(1)
        }
        onRoot().performKeyInput { pressKey(Key.Escape) }
        entry.assertIsFocused()
        assertEquals(emptyList(), opened)
        row.performClick()
        assertEquals(listOf("blur"), opened)
    }

    @Test
    fun reopeningFromTheKeyboardDuringExitKeepsTheNewInputAndFocus() = runComposeUiTest {
        setContent {
            SettingsTheme(
                value = Settings()
            ) {
                GlassSearch(
                    entries = appearance,
                    blurActive = false,
                    onResult = { error("Unexpected result: $it") }
                )
            }
        }
        val entry = onNodeWithText("Search settings")
        val input = onNode(hasSetTextAction())
        entry.performClick()
        input.performTextReplacement("corners")
        mainClock.autoAdvance = false
        onRoot().performKeyInput { pressKey(Key.Escape) }
        mainClock.advanceTimeBy(80)
        entry.assertIsFocused()
        onRoot().performKeyInput { pressKey(Key.Enter) }
        mainClock.advanceTimeBy(80)
        input.assertIsFocused()
        onNodeWithText("Restore last search").assertTextContains("corners")
        input.performTextReplacement("blur")
        mainClock.autoAdvance = true
        input.assertIsFocused().assertTextContains("blur")
        onNodeWithText("Background blur").assertIsDisplayed()
        onNodeWithText("Smooth corners").assertDoesNotExist()
    }

    @Test
    fun sameTitleOpensTheChosenIdAndOnlyHistoryReturnsFromDetails() = runComposeUiTest {
        val entries =
            listOf(
                SearchItem(
                    id = "home",
                    title = "Notifications",
                    summary = "Personal profile"
                ),
                SearchItem(
                    id = "work",
                    title = "Notifications",
                    summary = "Work profile"
                )
            )
        var detail by mutableStateOf<String?>(null)
        setContent {
            SettingsTheme(
                value = Settings()
            ) {
                val pages = rememberSaveableStateHolder()
                if (detail == null) {
                    pages.SaveableStateProvider("settings") {
                        GlassSearch(
                            entries = entries,
                            blurActive = false,
                            onResult = { detail = it }
                        )
                    }
                } else {
                    val back = remember { FocusRequester() }
                    ArrowPreference(
                        title = "Back to settings",
                        modifier = Modifier.focusRequester(back),
                        onClick = { detail = null }
                    )
                    LaunchedEffect(Unit) { back.requestFocus() }
                }
            }
        }
        val entry = onNodeWithText("Search settings")
        val input = onNode(hasSetTextAction())
        entry.performClick()
        input.performTextReplacement("Noti")
        onAllNodesWithText("Notifications").assertCountEquals(2)
        onNodeWithText("Work profile").performClick()
        onNodeWithText("Back to settings").assertIsFocused()
        runOnIdle { assertEquals("work", detail) }
        onRoot().performKeyInput { pressKey(Key.Enter) }
        input.assertDoesNotExist()
        entry.performClick()
        onAllNodesWithText("Notifications").assertCountEquals(0)
        onNodeWithText("Restore last search").assertTextContains("Noti").performClick()
        input.assertTextContains("Noti").performTextReplacement("Personal")
        onNodeWithText("Personal profile").assertIsDisplayed()
        onNodeWithText("Work profile").assertDoesNotExist()
    }
}
