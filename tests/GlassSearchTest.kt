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
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import top.yukonga.miuix.kmp.preference.ArrowPreference
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class GlassSearchTest {
    private val appearance = listOf(
        SearchGroup(
            id = "appearance",
            title = "Appearance",
            rows = listOf(SearchItem("corners", "Smooth corners"), SearchItem("blur", "Background blur"))
        )
    )

    private fun options(count: Int) = SearchGroup(
        id = "options",
        title = "Options",
        rows = List(count) { SearchItem("setting-$it", "Option $it") }
    )

    @Test
    fun settingsRowRestoresFocusAndOffersThePreviousQueryOnDemand() = runComposeUiTest {
        var result = ""
        setContent {
            SettingsTheme(
                value = Settings()
            ) {
                GlassSearch(
                    groups = appearance,
                    blurActive = false,
                    onResult = { result = it },
                    entry = SearchEntry.SettingsRow
                )
            }
        }
        onNodeWithContentDescription("Search settings").assertDoesNotExist()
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
                    groups = appearance,
                    blurActive = false,
                    onResult = { opened.add(it) }
                )
            }
        }
        onNodeWithText("Search settings").assertDoesNotExist()
        val row = onNodeWithText("Background blur")
        val position = row.fetchSemanticsNode().boundsInRoot.center
        val entry = onNodeWithContentDescription("Search settings")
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
                    groups = appearance,
                    blurActive = false,
                    onResult = { error("Unexpected result: $it") }
                )
            }
        }
        val entry = onNodeWithContentDescription("Search settings")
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
    fun touchReopensOnlyAfterExitAndSearchesTheLatestEntries() = runComposeUiTest {
        var groups by mutableStateOf(appearance)
        setContent {
            SettingsTheme(Settings()) {
                GlassSearch(groups, blurActive = false, onResult = { error("Unexpected result: $it") })
            }
        }
        val entry = onNodeWithContentDescription("Search settings")
        val position = entry.fetchSemanticsNode().boundsInRoot.center
        val input = onNode(hasSetTextAction())
        onRoot().performTouchInput { click(position) }
        input.performTextReplacement("blur")
        onNodeWithText("Background blur").assertIsDisplayed()

        mainClock.autoAdvance = false
        onNodeWithContentDescription("Cancel").performTouchInput { click() }
        mainClock.advanceTimeBy(80)
        onRoot().performTouchInput { click(position) }
        mainClock.autoAdvance = true
        entry.assertIsDisplayed()
        input.assertDoesNotExist()

        runOnIdle {
            groups = listOf(SearchGroup("bars", "Bars", listOf(SearchItem("bar", "Top bar blur"))))
        }
        onNodeWithText("Top bar blur").assertIsDisplayed()
        onRoot().performTouchInput { click(position) }
        input.assertIsFocused()
        onNodeWithText("Restore last search").assertTextContains("blur").performClick()
        input.assertTextContains("blur")
        onNodeWithText("Bars").assertIsDisplayed()
        onNodeWithText("Top bar blur").assertIsDisplayed()
        onNodeWithText("Appearance").assertDoesNotExist()
        onNodeWithText("Background blur").assertDoesNotExist()
    }

    @Test
    fun filteringKeepsRowsTogetherAndRemovesEmptyGroupsAndTheirSpacing() = runComposeUiTest {
        val groups = listOf(
            SearchGroup(
                id = "display",
                title = "Display",
                rows = listOf(
                    SearchItem("size", "Text size"),
                    SearchItem("dark", "Dark mode"),
                    SearchItem("color", "Color mode"),
                    SearchItem("brightness", "Brightness")
                )
            ),
            SearchGroup("sound", "Sound", listOf(SearchItem("ring", "Ringtone"))),
            SearchGroup("power", "Battery", listOf(SearchItem("save", "Battery saver", "Low power mode")))
        )
        setContent {
            SettingsTheme(Settings()) {
                GlassSearch(groups, blurActive = false, onResult = { error("Unexpected result: $it") })
            }
        }
        onNodeWithText("Display").assertIsDisplayed()
        onNodeWithText("Sound").assertIsDisplayed()
        onNodeWithContentDescription("Search settings").performClick()
        val input = onNode(hasSetTextAction())
        input.performTextReplacement(" MODE ")
        val display = onNodeWithText("Display").assertIsDisplayed().getUnclippedBoundsInRoot()
        val dark = onNodeWithText("Dark mode").assertIsDisplayed().getUnclippedBoundsInRoot()
        val color = onNodeWithText("Color mode").assertIsDisplayed().getUnclippedBoundsInRoot()
        val battery = onNodeWithText("Battery")
        assertTrue(display.bottom <= dark.top)
        assertEquals(dark.bottom, color.top)
        assertTrue(color.bottom < battery.assertIsDisplayed().getUnclippedBoundsInRoot().top)
        onNodeWithText("Battery saver").assertIsDisplayed()
        onNodeWithText("Text size").assertDoesNotExist()
        onNodeWithText("Brightness").assertDoesNotExist()
        onNodeWithText("Sound").assertDoesNotExist()

        input.performTextReplacement("saver")
        onNodeWithText("Display").assertDoesNotExist()
        assertEquals(display.top, battery.getUnclippedBoundsInRoot().top)
        onNodeWithText("Battery saver").assertIsDisplayed()
        input.performTextReplacement("missing")
        battery.assertDoesNotExist()
        onNodeWithText("No matching settings. Try a different term.").assertIsDisplayed()
        input.assertIsFocused()
    }

    @Test
    fun broadeningTheQueryShowsTheNewFirstGroupEvenWhenAlreadyAtTheTop() = runComposeUiTest {
        val groups = listOf(
            SearchGroup("display", "Display", listOf(SearchItem("dark", "Dark mode"))),
            SearchGroup(
                id = "battery",
                title = "Battery",
                rows = List(40) { SearchItem("power-$it", "Saving mode $it") }
            )
        )
        setContent {
            SettingsTheme(Settings()) {
                GlassSearch(groups, blurActive = false, onResult = { error("Unexpected result: $it") })
            }
        }
        onNodeWithContentDescription("Search settings").performClick()
        val input = onNode(hasSetTextAction())
        input.performTextReplacement("saving mode")
        val top = onNodeWithText("Battery").assertIsDisplayed().getUnclippedBoundsInRoot().top
        onNodeWithText("Display").assertDoesNotExist()

        input.performTextReplacement("mode")
        assertEquals(top, onNodeWithText("Display").assertIsDisplayed().getUnclippedBoundsInRoot().top)
        onNodeWithText("Dark mode").assertIsDisplayed()
        input.assertIsFocused()
    }

    @Test
    fun refreshingGroupsKeepsTheQueryAndRoutesTheMovedRowById() = runComposeUiTest {
        val quiet = SearchItem("quiet", "Quiet mode")
        val display = SearchGroup("display", "Display", listOf(SearchItem("dark", "Dark mode"), quiet))
        val sound = SearchGroup("sound", "Sound", listOf(SearchItem("ring", "Ringtone")))
        var groups by mutableStateOf(listOf(display, sound))
        var selected: String? = null
        setContent {
            SettingsTheme(Settings()) {
                GlassSearch(groups, blurActive = false, onResult = { selected = it })
            }
        }
        onNodeWithContentDescription("Search settings").performClick()
        val input = onNode(hasSetTextAction())
        input.performTextReplacement("mode")
        onNodeWithText("Display").assertIsDisplayed()
        onNodeWithText("Dark mode").assertIsDisplayed()
        onNodeWithText("Quiet mode").assertIsDisplayed()
        onNodeWithText("Sound").assertDoesNotExist()

        runOnIdle {
            groups = listOf(
                display.copy(rows = emptyList()),
                sound.copy(rows = listOf(quiet, SearchItem("silent", "Silent mode")))
            )
        }
        input.assertIsFocused().assertTextContains("mode")
        onNodeWithText("Display").assertDoesNotExist()
        onNodeWithText("Dark mode").assertDoesNotExist()
        onNodeWithText("Sound").assertIsDisplayed()
        onNodeWithText("Silent mode").assertIsDisplayed()
        onNodeWithText("Quiet mode").performClick()
        runOnIdle { assertEquals("quiet", selected) }
    }

    @Test
    fun browsingAndResultsKeepIndependentPositionsUntilTheQueryChanges() = runComposeUiTest {
        val groups = listOf(options(100))
        var blur by mutableStateOf(false)
        setContent {
            SettingsTheme(Settings()) {
                GlassSearch(groups, blur, onResult = { error("Unexpected result: $it") })
            }
        }
        val list = onNode(hasScrollToIndexAction())
        val anchor = onNodeWithText("Option 42")
        list.performScrollToIndex(43)
        val before = anchor.assertIsDisplayed().getUnclippedBoundsInRoot()
        val entry = onNodeWithContentDescription("Search settings")
        entry.performClick()
        val input = onNode(hasSetTextAction())
        input.assertIsFocused().performTextReplacement("Option")
        list.performScrollToIndex(61)
        val result = onNodeWithText("Option 60")
        val scrolled = result.assertIsDisplayed().getUnclippedBoundsInRoot()
        runOnIdle { blur = true }
        assertEquals(scrolled, result.getUnclippedBoundsInRoot())
        input.assertIsFocused().performTextReplacement("Opt")
        onNodeWithText("Options").assertIsDisplayed()
        onNodeWithText("Option 0").assertIsDisplayed()
        result.assertDoesNotExist()
        input.performTextReplacement("missing")
        onNodeWithText("No matching settings. Try a different term.").assertIsDisplayed()
        input.assertIsFocused().performTextReplacement("")
        onNodeWithText("Enter a search term").assertIsDisplayed()
        input.assertIsFocused()
        onNodeWithContentDescription("Cancel").performClick()
        entry.assertIsFocused()
        assertEquals(before, anchor.getUnclippedBoundsInRoot())
    }

    @Test
    fun sameTitleOpensTheChosenIdAndOnlyHistoryReturnsFromDetails() = runComposeUiTest {
        val groups = listOf(
            options(60),
            SearchGroup("personal", "Home", listOf(SearchItem("home", "Notifications", "Personal profile"))),
            SearchGroup("business", "Business", listOf(SearchItem("work", "Notifications", "Work profile")))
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
                            groups = groups,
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
        val entry = onNodeWithContentDescription("Search settings")
        val input = onNode(hasSetTextAction())
        onNode(hasScrollToIndexAction()).performScrollToIndex(31)
        val anchor = onNodeWithText("Option 30")
        val before = anchor.assertIsDisplayed().getUnclippedBoundsInRoot()
        entry.performClick()
        input.performTextReplacement("Noti")
        onNodeWithText("Options").assertDoesNotExist()
        onNodeWithText("Home").assertIsDisplayed()
        onNodeWithText("Business").assertIsDisplayed()
        onAllNodesWithText("Notifications").assertCountEquals(2)
        onNodeWithText("Work profile").performClick()
        onNodeWithText("Back to settings").assertIsFocused()
        runOnIdle { assertEquals("work", detail) }
        onRoot().performKeyInput { pressKey(Key.Enter) }
        input.assertDoesNotExist()
        assertEquals(before, anchor.getUnclippedBoundsInRoot())
        entry.performClick()
        onAllNodesWithText("Notifications").assertCountEquals(0)
        onNodeWithText("Restore last search").assertTextContains("Noti").performClick()
        input.assertTextContains("Noti").performTextReplacement("Personal")
        onNodeWithText("Home").assertIsDisplayed()
        onNodeWithText("Personal profile").assertIsDisplayed()
        onNodeWithText("Business").assertDoesNotExist()
        onNodeWithText("Work profile").assertDoesNotExist()
    }
}
