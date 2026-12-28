package demo.settings

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.glass.GlassTopAppBar
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class GlassNavigationTest {
    @Test
    fun draggingPastFirstTabReboundsWithoutSelectingOrMovingBackButton() = runComposeUiTest {
        val tabs = listOf("全部", "工作", "个人", "收藏", "归档", "最近使用")
        var selected by mutableStateOf(0)
        var backs = 0
        setContent {
            SettingsTheme(Settings()) {
                GlassTopAppBar(
                    title = "详情",
                    modifier = Modifier.width(320.dp),
                    isContentScrolled = false,
                    navigationIcon = { GlassBackButton("返回列表", { backs++ }) },
                    bottomContent = { GlassHeaderTabs(tabs, selected, { selected = it }, backdrop = null) },
                )
            }
        }
        val back = onNodeWithContentDescription("返回列表")
        val button = back.getUnclippedBoundsInRoot()
        val first = onNodeWithText("全部")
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
        onNodeWithText("工作").performClick()
        assertEquals(1, selected)
        back.performClick()
        assertEquals(1, backs)
    }
}
