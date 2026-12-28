package demo.settings

import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassIconButton
import top.yukonga.miuix.kmp.glass.GlassScrollableTabRow
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.ChevronBackward
import top.yukonga.miuix.kmp.symbol.Symbol
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.overScrollHorizontal

// GlassTopAppBar.navigationIcon supplies the glass material and button diameter.
@Composable
internal fun GlassBackButton(label: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val direction = LocalLayoutDirection.current
    GlassIconButton(onClick = onBack, modifier = modifier) {
        Symbol(
            symbol = MiuixIcons.Symbol.ChevronBackward,
            contentDescription = label,
            modifier = Modifier.size(28.dp).graphicsLayer {
                scaleX = if (direction == LayoutDirection.Rtl) -1f else 1f
            },
            tint = MiuixTheme.colorScheme.onSurface,
        )
    }
}

// In GlassTopAppBar.bottomContent, the tab row handles horizontal scrolling internally.
@Composable
internal fun GlassHeaderTabs(
    tabs: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalOverscrollFactory provides null) {
        GlassScrollableTabRow(
            tabs = tabs,
            selectedIndex = selectedIndex,
            onSelect = onSelect,
            backdrop = backdrop,
            modifier = modifier.fillMaxWidth().overScrollHorizontal(),
            contentPadding = PaddingValues(horizontal = 16.dp),
        )
    }
}
