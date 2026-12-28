package demo.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.nav.core.NavDisplay
import top.yukonga.miuix.kmp.nav.core.NavDisplayEffects
import top.yukonga.miuix.kmp.nav.core.NavKey
import top.yukonga.miuix.kmp.nav.core.rememberNavController
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Serializable
private sealed interface NotesRoute : NavKey {
    @Serializable data object ListPage : NotesRoute
    @Serializable data class Detail(val id: Long) : NotesRoute
}

@Composable
fun NotesHost(fullScreen: Boolean, modifier: Modifier = Modifier) {
    val nav = rememberNavController<NotesRoute>(NotesRoute.ListPage)
    val radius = if (fullScreen) rememberNavSystemCornerRadius() else 0.dp
    NavDisplay(
        navController = nav,
        modifier = if (fullScreen) modifier else modifier.clipToBounds(),
        effects = remember(radius) { NavDisplayEffects(cornerClipRadius = radius) },
    ) {
        entry<NotesRoute.ListPage> {
            NoteAction("打开笔记 42") {
                val target = NotesRoute.Detail(42L)
                if (target !in nav.backStack) nav.push(target)
            }
        }
        entry<NotesRoute.Detail> { note ->
            NoteAction("笔记 ${note.id} · 返回列表") { nav.pop() }
        }
    }
}

@Composable
private fun NoteAction(label: String, onClick: () -> Unit) {
    Box(Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface), Alignment.Center) {
        TextButton(text = label, onClick = onClick)
    }
}
