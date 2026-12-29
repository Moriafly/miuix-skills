package demo.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.awt.LocalAwtWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.window.application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.window.MiuixDialogWindow
import top.yukonga.miuix.kmp.window.MiuixWindow
import java.awt.Window
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNotSame
import kotlin.test.assertSame

@OptIn(ExperimentalComposeUiApi::class)
class WindowHostTest {
    @Test
    fun eachDialogIsPlacedInItsOwnNativeWindow() {
        var parent: Window? = null
        var child: Window? = null
        var parentOverlay by mutableStateOf<Window?>(null)
        var childOverlay by mutableStateOf<Window?>(null)
        application(exitProcessOnExit = false) {
            SettingsTheme(
                value = Settings(blurEnabled = false)
            ) {
                MiuixWindow(
                    onCloseRequest = ::exitApplication,
                    init = { parent = it }
                ) {
                    WindowContent(
                        label = "Parent window"
                    ) { parentOverlay = it }
                    if (parentOverlay != null) {
                        MiuixDialogWindow(
                            onCloseRequest = ::exitApplication,
                            init = { child = it }
                        ) {
                            WindowContent(
                                label = "Child window"
                            ) { childOverlay = it }
                        }
                    }
                }
            }
            LaunchedEffect(Unit) {
                withTimeoutOrNull(10_000) { snapshotFlow { childOverlay }.first { it != null } }
                exitApplication()
            }
        }
        assertSame(assertNotNull(parent), assertNotNull(parentOverlay))
        assertSame(assertNotNull(child), assertNotNull(childOverlay))
        assertNotSame(parentOverlay, childOverlay)
    }

    @Composable
    private fun WindowContent(
        label: String,
        onPlaced: (Window) -> Unit
    ) {
        Scaffold { _ ->
            OverlayDialog(
                show = true
            ) {
                val owner = checkNotNull(LocalAwtWindow.current)
                Text(
                    text = label,
                    modifier = Modifier.onGloballyPositioned { onPlaced(owner) }
                )
            }
        }
    }
}
