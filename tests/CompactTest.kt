package demo.settings

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runSkikoComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CompactTest {
    @Test
    fun compactKeepsBottomNavigationOnAWideWindow() = runSkikoComposeUiTest(
        size = Size(1280f, 1100f)
    ) {
        setContent {
            SettingsApp(
                value = Settings(blurEnabled = false),
                onChange = {},
                modifier = Modifier.size(width = 840.dp, height = 1000.dp),
                windowInsets = WindowInsets(left = 40.dp)
            )
        }
        val profile = onNode(hasText("Profile") and hasClickAction())
        assertTrue(profile.getUnclippedBoundsInRoot().top > 850.dp)
        profile.performClick()
        onNodeWithText("Display name").assertIsDisplayed()
    }
}
