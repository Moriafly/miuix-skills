package demo.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertAll
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SettingsTest {
    @Test
    fun bottomBarTracksRapidTapsAndSwipingRestoresTheCollapsedHeader() = runComposeUiTest {
        setContent {
            SettingsApp(
                value = Settings(blurEnabled = false),
                onChange = {},
                modifier = Modifier.size(width = 390.dp, height = 720.dp),
                windowInsets = WindowInsets(0)
            )
        }
        val profile = onNode((hasText("Profile") or hasContentDescription("Profile")) and hasClickAction())
        val settings = onNode((hasText("Settings") or hasContentDescription("Settings")) and hasClickAction())
        val heading = onNodeWithText("Appearance")
        val start = heading.getUnclippedBoundsInRoot()
        val bar = profile.getUnclippedBoundsInRoot()
        mainClock.autoAdvance = false
        profile.activate()
        mainClock.advanceTimeBy(64)
        profile.assertIsSelected()
        val moving = heading.getUnclippedBoundsInRoot()
        assertTrue(moving.left > start.left && moving.left < start.left + 390.dp)
        assertEquals(bar, profile.getUnclippedBoundsInRoot())
        settings.activate()
        mainClock.autoAdvance = true
        settings.assertIsSelected()
        assertEquals(start, heading.getUnclippedBoundsInRoot())

        val list = onNode(
            hasScrollToIndexAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        )
        list.performTouchInput { swipeUp(startY = centerY, endY = centerY - 160f) }
        val collapsed = heading.getUnclippedBoundsInRoot().top
        assertTrue(collapsed < start.top)
        list.performTouchInput { swipeRight() }
        profile.assertIsSelected()
        val row = onNodeWithText("Display name")
        row.assertIsDisplayed().activate()
        val field = onNode(hasSetTextAction())
        field.assertIsFocused().performTextReplacement("Uncommitted")
        // The scrim dismisses on release. The horizontal gesture belongs to the overlay.
        onRoot().performTouchInput { swipe(Offset(360f, 75f), Offset(30f, 75f), 220) }
        field.assertDoesNotExist()
        row.assertTextContains("Guest")
        profile.assertIsSelected()
        row.assertIsFocused()
        list.performTouchInput { swipeLeft() }
        settings.assertIsSelected()
        assertEquals(collapsed, heading.getUnclippedBoundsInRoot().top)
    }

    @Test
    fun headerCollapsesOnScrollAndPinsOnlyAcrossTheAspectRatioBoundary() = runComposeUiTest {
        var height by mutableStateOf(720.dp)
        setContent {
            SettingsApp(
                value = Settings(blurEnabled = false),
                onChange = {},
                modifier = Modifier.size(width = 600.dp, height = height),
                windowInsets = WindowInsets(0)
            )
        }
        val list = onNode(
            hasScrollToIndexAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        )

        fun firstTitleTop() = onNodeWithText("Appearance").getUnclippedBoundsInRoot().top
        val expanded = firstTitleTop()
        list.performTouchInput { swipeUp(startY = centerY, endY = centerY - 160f) }
        val collapsed = firstTitleTop()
        assertTrue(collapsed < expanded)
        list.performTouchInput { swipeDown(startY = centerY, endY = centerY + 160f) }
        assertEquals(expanded, firstTitleTop())

        runOnIdle { height = 719.dp }
        assertEquals(collapsed, firstTitleTop())
        list.performTouchInput { swipeDown(startY = centerY, endY = centerY + 160f) }
        assertEquals(collapsed, firstTitleTop())
        runOnIdle { height = 720.dp }
        assertEquals(expanded, firstTitleTop())
    }

    @Test
    fun pullingPastTheTopMovesShortContentAndReturnsToTheSamePlace() = runComposeUiTest {
        setContent {
            SettingsApp(
                value = Settings(),
                onChange = {},
                modifier = Modifier.size(width = 390.dp, height = 720.dp),
                windowInsets = WindowInsets(0)
            )
        }
        val list = onNode(
            hasScrollToIndexAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        )
        val heading = onNodeWithText("Appearance")
        val start = heading.getUnclippedBoundsInRoot()
        val row = onNodeWithText("Color mode", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(row.left, start.left)
        assertEquals(
            8.dp,
            onNodeWithText("Color mode").getUnclippedBoundsInRoot().top - start.bottom
        )
        list.performTouchInput {
            down(center)
            moveBy(Offset(0f, 40f))
            moveBy(Offset(0f, 100f))
        }
        assertTrue(heading.getUnclippedBoundsInRoot().top > start.top)
        list.performTouchInput { up() }
        assertEquals(start, heading.getUnclippedBoundsInRoot())
    }

    @Test
    fun insetFormSpacesGroupsButKeepsEachTitleTogetherWithItsCard() = runComposeUiTest {
        setContent {
            SettingsTheme(
                value = Settings()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InsetSettingsGroup(
                        title = "Security"
                    ) {
                        ArrowPreference(
                            title = "Devices",
                            onClick = {}
                        )
                    }
                    InsetSettingsGroup(
                        title = "Appearance"
                    ) {
                        ArrowPreference(
                            title = "Color",
                            onClick = {}
                        )
                    }
                }
            }
        }
        val heading = onNodeWithText("Appearance").getUnclippedBoundsInRoot()
        val label = onNodeWithText("Color", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(28.dp, heading.left)
        assertEquals(label.left, heading.left)
        assertEquals(8.dp, onNodeWithText("Color").getUnclippedBoundsInRoot().top - heading.bottom)
        assertEquals(
            12.dp + 8.dp,
            heading.top - onNodeWithText("Devices").getUnclippedBoundsInRoot().bottom
        )
    }

    @Test
    fun embeddedBarConsumesOnlyTheRemainingBottomInset() = runComposeUiTest {
        var parentPadding by mutableStateOf(0.dp)
        setContent {
            Box(
                modifier = Modifier
                    .size(width = 390.dp, height = 720.dp)
                    .windowInsetsPadding(WindowInsets(bottom = parentPadding))
            ) {
                SettingsApp(
                    value = Settings(blurEnabled = false),
                    onChange = {},
                    windowInsets = WindowInsets(bottom = 48.dp)
                )
            }
        }
        val profile =
            onNode((hasText("Profile") or hasContentDescription("Profile")) and hasClickAction())
        val start = profile.getUnclippedBoundsInRoot()
        runOnIdle { parentPadding = 20.dp }
        assertEquals(start, profile.getUnclippedBoundsInRoot())
        runOnIdle { parentPadding = 48.dp }
        assertEquals(start, profile.getUnclippedBoundsInRoot())
    }

    @Test
    fun choosingAcrossColorGroupsClosesTheMenuAndPreservesOtherSettings() = runComposeUiTest {
        var value by mutableStateOf(Settings(blurEnabled = false))
        setContent {
            SettingsApp(
                value = value,
                onChange = { edit -> value = edit(value) },
                modifier = Modifier.size(width = 390.dp, height = 720.dp)
            )
        }
        val picker = onNodeWithText("Color mode")
        picker.performClick()
        onNodeWithText("Dynamic (light)").performClick()
        onNodeWithText("Dark").assertDoesNotExist()
        runOnIdle {
            assertEquals(Settings(blurEnabled = false, mode = ColorSchemeMode.MonetLight), value)
        }
        onNodeWithText("Smooth corners").activate()
        picker.performClick()
        onNodeWithText("Dark").performClick()
        onNodeWithText("Dynamic (light)").assertDoesNotExist()
        runOnIdle {
            assertEquals(
                Settings(mode = ColorSchemeMode.Dark, blurEnabled = false, smoothCorners = false),
                value
            )
        }
    }

    @Test
    fun shaderFallbackPreservesIndependentPreferences() = runComposeUiTest {
        val initial = Settings(blurEnabled = true, smoothCorners = true)
        var value by mutableStateOf(initial)
        var supported by mutableStateOf(false)
        setContent {
            SettingsTheme(
                value = value
            ) {
                SettingsHost(
                    value = value,
                    onChange = { edit -> value = edit(value) },
                    modifier = Modifier.size(width = 390.dp, height = 720.dp),
                    windowInsets = WindowInsets(0),
                    runtimeShaderSupported = supported
                )
            }
        }

        // Disabled rows lose their click action; the nested switches expose the effective values.
        val blur = onNodeWithText("Background blur")
        val corners = onNodeWithText("Smooth corners")
        blur.assertHasNoClickAction()
        corners.assertHasNoClickAction()
        onAllNodes(isToggleable()).assertCountEquals(2).assertAll(isNotEnabled() and isOff())
        runOnIdle {
            assertEquals(initial, value)
            supported = true
        }

        fun switchFor(title: String) = onNode(isToggleable() and hasAnyAncestor(hasText(title)))
        val blurSwitch = switchFor("Background blur")
        val cornerSwitch = switchFor("Smooth corners")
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
        setContent {
            SettingsApp(
                value = value,
                onChange = { edit -> value = edit(value) }
            )
        }
        onNode(
            (hasText("Profile") or hasContentDescription("Profile")) and hasClickAction()
        ).activate()
        val row = onNode(hasText("Display name") and hasClickAction())
        val field = onNode(hasSetTextAction())
        val cancel = onNodeWithText("Cancel")
        val save = onNodeWithText("Save")

        fun tab() = onRoot().performKeyInput { pressKey(Key.Tab) }

        fun backTab() = onRoot().performKeyInput {
            withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) }
        }

        row.activate()
        field.assertIsFocused().assertTextContains("Guest")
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
        field.assertIsFocused().performTextReplacement("Temporary name")
        field.assertTextContains("Temporary name")
        cancel.activate()
        row.assertIsFocused().assertTextContains("Guest")
        runOnIdle { assertEquals("Guest", value.name) }

        row.activate()
        field.assertIsFocused().assertTextContains("Guest").performTextReplacement("  Robin  ")
        save.activate()
        field.assertDoesNotExist()
        row.assertIsFocused().assertTextContains("Robin")
        runOnIdle { assertEquals("Robin", value.name) }

        // Paging without clicking the bar must retire the old row's keyboard focus.
        onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.PageRight))
            .performSemanticsAction(SemanticsActions.PageRight) { assertTrue(it()) }
        onNodeWithText("Appearance").assertIsDisplayed()
        onRoot().performKeyInput { pressKey(Key.Enter) }
        field.assertDoesNotExist()
        onNodeWithText("Appearance").assertIsDisplayed()
    }

    @Test
    fun windowShapeAndAvailableSpaceHaveSeparateThresholds() = runSkikoComposeUiTest(
        size = Size(1280f, 1100f)
    ) {
        var width by mutableStateOf(840.dp)
        var inset by mutableStateOf(40.dp)
        var consumed by mutableStateOf(false)
        setContent {
            val safe = WindowInsets(left = inset)
            Box(
                modifier = Modifier
                    .size(width = width, height = 1000.dp)
                    .then(if (consumed) Modifier.windowInsetsPadding(safe) else Modifier)
            ) {
                SettingsApp(
                    value = Settings(blurEnabled = false),
                    onChange = {},
                    windowInsets = safe
                )
            }
        }
        val profile =
            onNode((hasText("Profile") or hasContentDescription("Profile")) and hasClickAction())

        fun atBottom() = profile.getUnclippedBoundsInRoot().top > 850.dp
        assertTrue(!atBottom()) // 840-wide window, 800 usable
        runOnIdle { consumed = true }
        assertTrue(atBottom()) // 800-wide parent, same usable space, taller aspect ratio
        runOnIdle { width = 880.dp }
        assertTrue(!atBottom())
        runOnIdle {
            consumed = false
            width = 840.dp
            inset = 241.dp
        }
        assertTrue(atBottom()) // 599 usable
        runOnIdle { inset = 240.dp }
        assertTrue(!atBottom())
    }

    @Test
    fun defaultAndExplicitInsetsLeaveTheSameBottomGapWithoutObstructions() = runComposeUiTest {
        var insets by mutableStateOf<WindowInsets?>(null)
        setContent {
            SettingsApp(
                value = Settings(blurEnabled = false),
                onChange = {},
                modifier = Modifier.size(width = 390.dp, height = 720.dp),
                windowInsets = insets
            )
        }
        val profile =
            onNode((hasText("Profile") or hasContentDescription("Profile")) and hasClickAction())
        // The docked bar adjusts its internal label padding in automatic mode.
        val bottom = profile.getUnclippedBoundsInRoot().bottom
        runOnIdle { insets = WindowInsets(0) }
        assertEquals(bottom, profile.getUnclippedBoundsInRoot().bottom)
        runOnIdle { insets = WindowInsets(bottom = 48.dp) }
        // The tab is inset inside the capsule. Compare its displacement.
        val raised = profile.getUnclippedBoundsInRoot().bottom
        assertTrue(raised < bottom && raised <= 720.dp - 48.dp)
        runOnIdle { insets = WindowInsets(bottom = 64.dp) }
        assertEquals(raised - 16.dp, profile.getUnclippedBoundsInRoot().bottom)
    }

    @Test
    fun delayedEditsApplyToTheLatestStoredValue() = runComposeUiTest {
        val edits = mutableListOf<SettingsUpdate>()
        setContent {
            SettingsApp(
                value = Settings(),
                onChange = { edits.add(it) },
                modifier = Modifier.size(width = 390.dp, height = 720.dp)
            )
        }
        onNodeWithText("Background blur").activate()
        onNodeWithText("Smooth corners").activate()
        val stored = Settings(name = "Changed elsewhere", mode = ColorSchemeMode.Dark)
        assertEquals(
            stored.copy(blurEnabled = false, smoothCorners = false),
            edits.fold(stored) { value, edit -> edit(value) }
        )
    }

    @Test
    fun removingAndRestoringThePageKeepsItsDraftButCancelDiscardsIt() = runComposeUiTest {
        var shown by mutableStateOf(true)
        setContent {
            val pages = rememberSaveableStateHolder()
            if (shown) {
                pages.SaveableStateProvider("settings") {
                    SettingsApp(
                        value = Settings(),
                        onChange = { error("Unexpected commit") },
                        modifier = Modifier.size(width = 390.dp, height = 720.dp)
                    )
                }
            }
        }
        onNode(
            (hasText("Profile") or hasContentDescription("Profile")) and hasClickAction()
        ).activate()
        val row = onNode(hasText("Display name") and hasClickAction())
        row.activate()
        val field = onNode(hasSetTextAction())
        field.performTextReplacement("Draft")
        runOnIdle { shown = false }
        field.assertDoesNotExist()
        runOnIdle { shown = true }
        field.assertIsFocused().assertTextContains("Draft")
        onNodeWithText("Cancel").activate()
        row.assertIsFocused().assertTextContains("Guest")
    }

    @Test
    fun regroupingPreservesRowsWithColonsAndRemovesEmptyTitles() = runComposeUiTest {
        var rows by mutableStateOf(listOf("a", "b:c", "d"))
        setContent {
            SettingsTheme(
                value = Settings()
            ) {
                LazyColumn {
                    settingsGroup(
                        group = "one",
                        title = "Devices",
                        rows = rows,
                        id = { it }
                    ) { id ->
                        var enabled by remember { mutableStateOf(false) }
                        ArrowPreference(
                            title = id,
                            summary = if (enabled) "Selected" else null,
                            onClick = { enabled = true }
                        )
                    }
                    settingsGroup(
                        group = "one:b",
                        title = "Network",
                        rows = listOf("c"),
                        id = { it }
                    ) { title ->
                        ArrowPreference(
                            title = title,
                            onClick = {}
                        )
                    }
                }
            }
        }
        onNodeWithText("b:c").activate()
        runOnIdle { rows = listOf("b:c", "d") }
        onNodeWithText("b:c").assertTextContains("Selected")
        runOnIdle { rows = emptyList() }
        onNodeWithText("Devices").assertDoesNotExist()
        onNodeWithText("Network").assertIsDisplayed()
        onNodeWithText("c").assertIsDisplayed()
    }

    private fun SemanticsNodeInteraction.activate() = performSemanticsAction(
        SemanticsActions.OnClick
    )
}
