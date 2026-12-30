package demo.settings

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.basic.IconButtonDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.basic.TopAppBarDefaults
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.glass.GlassNavigationItem
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class GlassNavigationTest {
    @Test
    fun pageMotionFollowsTheVisibleRailRatherThanWindowWidth() = runSkikoComposeUiTest(
        size = Size(1320f, 900f)
    ) {
        var width by mutableStateOf(900.dp)
        setContent {
            SettingsApp(
                value = Settings(blurEnabled = false),
                onChange = {},
                modifier = Modifier.size(width, 820.dp),
                windowInsets = WindowInsets(0)
            )
        }
        val profile = onNodeWithContentDescription("Profile")
        val settings = onNodeWithContentDescription("Settings")
        val expand = onNodeWithContentDescription("Expand navigation rail")
        val collapse = onNodeWithContentDescription("Collapse navigation rail")
        val heading = onNodeWithText("Appearance")
        val name = onNodeWithText("Display name")

        fun expectAnimatedTap() {
            val left = heading.assertIsDisplayed().getUnclippedBoundsInRoot().left
            mainClock.autoAdvance = false
            profile.performClick()
            mainClock.advanceTimeBy(64)
            profile.assertIsSelected()
            assertTrue(heading.getUnclippedBoundsInRoot().left > left)
            mainClock.autoAdvance = true
            name.assertIsDisplayed()
        }

        fun expectInstantTap() {
            mainClock.autoAdvance = false
            settings.performClick()
            mainClock.advanceTimeBy(64)
            settings.assertIsSelected()
            val position = heading.assertIsDisplayed().getUnclippedBoundsInRoot()
            mainClock.autoAdvance = true
            assertEquals(position, heading.getUnclippedBoundsInRoot())
        }

        expand.assertIsDisplayed()
        expectAnimatedTap()
        expand.performClick()
        collapse.assertIsDisplayed()
        expectInstantTap()
        collapse.performClick()
        expand.assertIsDisplayed()
        expectAnimatedTap()
        runOnIdle { width = 1260.dp }
        collapse.assertIsDisplayed()
        expectInstantTap()
        collapse.performClick()
        expand.assertIsDisplayed()
        expectAnimatedTap()
    }

    @Test
    fun actionsReturnToTheSelectedDestination() = runComposeUiTest {
        var selecting by mutableStateOf(false)
        var tab by mutableIntStateOf(0)
        val actions = mutableListOf<Int>()
        setContent {
            SettingsTheme(
                value = Settings()
            ) {
                val icons = rememberTabIcons()
                GlassSelectionBars(
                    destinations = listOf(
                        GlassNavigationItem(
                            icon = icons[0],
                            label = "Profile"
                        ),
                        GlassNavigationItem(
                            icon = icons[1],
                            label = "Settings"
                        )
                    ),
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    actions = listOf(
                        GlassNavigationItem(
                            icon = icons[0],
                            label = "Share"
                        ),
                        GlassNavigationItem(
                            icon = icons[1],
                            label = "Archive"
                        )
                    ),
                    selecting = selecting,
                    onAction = {
                        actions.add(it)
                        selecting = false
                    },
                    backdrop = null
                )
            }
        }
        val settings = onNodeWithContentDescription("Settings")
        settings.performClick().assertIsSelected()
        runOnIdle { selecting = true }
        mainClock.advanceTimeBy(200)
        settings.assertDoesNotExist()
        onNodeWithText("Share").performClick()
        mainClock.advanceTimeBy(200)
        settings.assertIsSelected()
        onNodeWithText("Archive").assertDoesNotExist()
        assertEquals(listOf(0), actions)
    }

    @Test
    fun releasingAnActionAfterLeavingSelectionModeDoesNotCommit() = runComposeUiTest {
        var selecting by mutableStateOf(true)
        val actions = mutableListOf<Int>()
        setContent {
            SettingsTheme(
                value = Settings()
            ) {
                val icons = rememberTabIcons()
                GlassSelectionBars(
                    destinations = listOf(
                        GlassNavigationItem(
                            icon = icons[0],
                            label = "Profile"
                        ),
                        GlassNavigationItem(
                            icon = icons[1],
                            label = "Settings"
                        )
                    ),
                    selectedIndex = 0,
                    onSelect = { error("Press crossed the visibility boundary") },
                    actions = listOf(GlassNavigationItem(icons[1], "Archive")),
                    selecting = selecting,
                    onAction = { actions.add(it) },
                    backdrop = null
                )
            }
        }
        mainClock.advanceTimeBy(500)
        val action = onNodeWithText("Archive")
        action.performTouchInput { down(center) }
        mainClock.autoAdvance = false
        runOnIdle { selecting = false }
        mainClock.advanceTimeBy(48)
        onRoot().performTouchInput { up() }
        mainClock.autoAdvance = true
        mainClock.advanceTimeBy(500)
        onNodeWithContentDescription("Profile").assertIsSelected()
        assertEquals(emptyList(), actions)
    }

    @Test
    fun groupedDropdownHonorsIndependentChoicesAndDisabledEntries() = runComposeUiTest {
        val choices = mutableListOf<String>()
        var enabled by mutableStateOf(true)
        setContent {
            SettingsTheme(
                value = Settings(blurEnabled = false)
            ) {
                Scaffold { _ ->
                    GlassDropdownPreference(
                        title = "Notification methods",
                        backdrop = null,
                        enabled = enabled,
                        entries = listOf(
                            DropdownEntry(
                                items = listOf(
                                    DropdownItem(
                                        text = "Sound",
                                        selected = false,
                                        onClick = { choices.add("sound") }
                                    ),
                                    DropdownItem(
                                        text = "Vibration",
                                        enabled = false,
                                        selected = false,
                                        onClick = { choices.add("vibration") }
                                    )
                                )
                            ),
                            DropdownEntry(
                                enabled = false,
                                items = listOf(
                                    DropdownItem(
                                        text = "Flash",
                                        selected = false,
                                        onClick = { choices.add("light") }
                                    )
                                )
                            ),
                            DropdownEntry(
                                items = listOf(
                                    DropdownItem(
                                        text = "Notification bar",
                                        selected = false,
                                        onClick = { choices.add("bar") }
                                    )
                                )
                            )
                        )
                    )
                }
            }
        }
        val picker = onNodeWithText("Notification methods")
        picker.performClick()
        onNodeWithText("Vibration").performClick()
        onNodeWithText("Flash").performClick()
        onNodeWithText("Sound").performClick()
        onNodeWithText("Notification bar").performClick()
        onNodeWithText("Sound").assertIsDisplayed()
        assertEquals(listOf("sound", "bar"), choices)
        runOnIdle { enabled = false }
        onNodeWithText("Sound").assertDoesNotExist()
        picker.performTouchInput { click() }
        onNodeWithText("Notification bar").assertDoesNotExist()
    }

    @Test
    fun topBarActionsKeepTheirTargetsAndEndInsetAsSpacingChanges() = runComposeUiTest {
        val barWidth = 320.dp
        var glass by mutableStateOf(false)
        var scrolled by mutableStateOf(false)
        var showMore by mutableStateOf(true)
        var searches = 0
        setContent {
            SettingsTheme(
                value = Settings(blurEnabled = false)
            ) {
                val onSearch: () -> Unit = { searches++ }
                val onMore: (() -> Unit)? = if (showMore) ({ showMore = false }) else null
                if (glass) {
                    GlassTopAppBar(
                        title = "Notes",
                        modifier = Modifier.width(barWidth),
                        isContentScrolled = scrolled,
                        actions = { GlassNotesActions(onSearch, onMore) }
                    )
                } else {
                    TopAppBar(
                        title = "Notes",
                        modifier = Modifier.width(barWidth),
                        actions = { NotesActions(onSearch, onMore) }
                    )
                }
            }
        }

        fun checkActions(gap: Dp, endInset: Dp, iconSize: Dp) {
            val width = if (glass) {
                GlassTopAppBarDefaults.ButtonSize
            } else {
                IconButtonDefaults.MinWidth
            }
            val height = if (glass) {
                GlassTopAppBarDefaults.ButtonSize
            } else {
                IconButtonDefaults.MinHeight
            }

            fun button(label: String): SemanticsNodeInteraction {
                onNodeWithContentDescription(label, useUnmergedTree = true)
                    .assertWidthIsEqualTo(iconSize).assertHeightIsEqualTo(iconSize)
                return onNodeWithContentDescription(label)
                    .assertWidthIsEqualTo(width).assertHeightIsEqualTo(height)
            }

            val search = button("Search")
            val more = button("More options")
            val first = search.getUnclippedBoundsInRoot()
            val last = more.getUnclippedBoundsInRoot()
            assertEquals(gap, last.left - first.right)
            assertEquals(endInset, barWidth - last.right)
            if (glass) {
                runOnIdle { scrolled = true }
                assertEquals(first, search.getUnclippedBoundsInRoot())
                assertEquals(last, more.getUnclippedBoundsInRoot())
            }
            more.performClick()
            more.assertDoesNotExist()
            assertEquals(last, button("Search").getUnclippedBoundsInRoot())
            search.performClick()
        }

        checkActions(0.dp, TopAppBarDefaults.ActionIconPadding, 24.dp)
        runOnIdle {
            glass = true
            showMore = true
        }
        checkActions(8.dp, GlassTopAppBarDefaults.HorizontalPadding, 28.dp)
        assertEquals(2, searches)
    }

    @Test
    fun draggingPastFirstTabReboundsWithoutSelectingOrMovingBackButton() = runComposeUiTest {
        val tabs = listOf("All", "Work", "Personal", "Favorites", "Archive", "Recent")
        var selected by mutableIntStateOf(0)
        var backs = 0
        setContent {
            SettingsTheme(
                value = Settings()
            ) {
                GlassTopAppBar(
                    title = "Details",
                    modifier = Modifier.width(320.dp),
                    isContentScrolled = false,
                    navigationIcon = { GlassBackButton("Back to list", { backs++ }) },
                    bottomContent = {
                        GlassHeaderTabs(
                            tabs = tabs,
                            selectedIndex = selected,
                            onSelect = { selected = it },
                            backdrop = null
                        )
                    }
                )
            }
        }
        val back = onNodeWithContentDescription("Back to list")
        val button = back.getUnclippedBoundsInRoot()
        val first = onNodeWithText("All")
        val start = first.getUnclippedBoundsInRoot()
        first.performTouchInput {
            down(center)
            moveBy(Offset(40f, 0f))
            moveBy(Offset(100f, 0f))
        }
        assertTrue(first.getUnclippedBoundsInRoot().left > start.left)
        assertEquals(button, back.getUnclippedBoundsInRoot())
        first.performTouchInput { up() }
        assertEquals(start, first.getUnclippedBoundsInRoot())
        assertEquals(0, selected)
        onNodeWithText("Work").performClick()
        assertEquals(1, selected)
        back.performClick()
        assertEquals(1, backs)
    }
}
