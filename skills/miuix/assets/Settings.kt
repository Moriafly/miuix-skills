package demo.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.symbol.AppSettings
import top.yukonga.miuix.kmp.icon.symbol.Profile
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.squircle.LocalSquircleEnabled
import top.yukonga.miuix.kmp.symbol.toImageVector
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.utils.overScrollVertical

private const val AdaptiveLayout = true

// Persist these values at the app boundary, not in a page or a dialog.
data class Settings(
    val name: String = "访客",
    val mode: ColorSchemeMode = ColorSchemeMode.System,
    val smoothCorners: Boolean = true,
    val blurEnabled: Boolean = true,
)

internal val tabs = listOf("资料", "设置")
internal val modes = ColorSchemeMode.entries
internal val modeLabels = modes.map { mode ->
    when (mode) {
        ColorSchemeMode.System -> "跟随系统"
        ColorSchemeMode.Light -> "浅色"
        ColorSchemeMode.Dark -> "深色"
        ColorSchemeMode.MonetSystem -> "动态色 · 跟随系统"
        ColorSchemeMode.MonetLight -> "动态色 · 浅色"
        ColorSchemeMode.MonetDark -> "动态色 · 深色"
    }
}

@Composable
internal fun rememberTabIcons() = remember {
    listOf(MiuixIcons.Symbol.Profile.toImageVector(), MiuixIcons.Symbol.AppSettings.toImageVector())
}

@Composable
fun SettingsTheme(value: Settings, content: @Composable () -> Unit) {
    val controller = remember(value.mode) { ThemeController(colorSchemeMode = value.mode) }
    CompositionLocalProvider(LocalSquircleEnabled provides value.smoothCorners) {
        MiuixTheme(controller = controller, content = content)
    }
}

@Composable
private fun settingsInsets() = WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)

@Composable
fun SettingsApp(
    value: Settings,
    onChange: (Settings) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = settingsInsets(),
) {
    SettingsTheme(value) { SettingsScreen(value, onChange, modifier, windowInsets) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    value: Settings,
    onChange: (Settings) -> Unit,
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = settingsInsets(),
) {
    // Only raw measurements need subtraction. Insets padding and Scaffold consume their own share.
    val consumed = remember { MutableWindowInsets() }
    val padding = remember(windowInsets) { windowInsets.exclude(consumed) }.asPaddingValues()
    val direction = LocalLayoutDirection.current
    BoxWithConstraints(modifier.fillMaxSize().onConsumedWindowInsetsChanged { consumed.insets = it }) {
        val usable = maxWidth - padding.calculateLeftPadding(direction) - padding.calculateRightPadding(direction)
        val wide = AdaptiveLayout && usable >= 600.dp && (maxWidth >= 840.dp || maxHeight < maxWidth * 1.2f)
        SettingsShell(
            value, onChange, windowInsets, wide,
            expandRail = maxWidth >= 1200.dp,
            runtimeShaderSupported = isRuntimeShaderSupported(),
        )
    }
}

@Composable
internal fun rememberBodySource(enabled: Boolean): LayerBackdrop? =
    if (enabled) rememberLayerBackdrop(backgroundColor = MiuixTheme.colorScheme.surface) else null

// Match rc06's minimum bottom gap while respecting padding already applied by a parent.
internal fun bottomBarInsets(safe: WindowInsets) = safe
    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    .union(WindowInsets(bottom = 24.dp))

// Keep the draft at a stable call site, outside the popup host and its exit animation.
internal class NameEditor(val draft: TextFieldState, visible: MutableState<Boolean>) {
    val focus = DialogFocus()
    var editing by visible
        private set
    val canSave: Boolean get() = editing && draft.text.isNotBlank()

    fun open(name: String) {
        draft.setTextAndPlaceCursorAtEnd(name)
        editing = true
    }

    fun dismiss() { editing = false }

    fun save(commit: (String) -> Unit) {
        if (!canSave) return
        val name = draft.text.toString().trim()
        editing = false
        commit(name)
    }
}

@Composable
internal fun rememberNameEditor(): NameEditor {
    val draft = rememberTextFieldState()
    val visible = rememberSaveable { mutableStateOf(false) }
    return remember(draft, visible) { NameEditor(draft, visible) }
}

@Composable
internal fun SettingsScaffold(
    tab: Int,
    safe: WindowInsets,
    horizontal: WindowInsets,
    backdrop: LayerBackdrop?,
    topBar: @Composable (ScrollBehavior, LazyListState) -> Unit,
    bottomBar: @Composable () -> Unit,
    rows: @Composable ColumnScope.() -> Unit,
) {
    // The two fixed tabs keep independent offsets. The bars stay mounted across changes.
    val profileList = rememberLazyListState()
    val appearanceList = rememberLazyListState()
    val profileScroll = MiuixScrollBehavior()
    val appearanceScroll = MiuixScrollBehavior()
    val list = if (tab == 0) profileList else appearanceList
    val scroll = if (tab == 0) profileScroll else appearanceScroll
    val bar = scroll.state
    val onOverscroll: (Float) -> Unit = remember(bar) { { bar.overscrollOffset = it } }
    val pages = rememberSaveableStateHolder()
    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = safe.only(WindowInsetsSides.Vertical),
        topBar = { topBar(scroll, list) },
        bottomBar = bottomBar,
    ) { padding ->
        // The recording already fills its background. Keep horizontal insets inside it.
        val surface = if (backdrop == null) {
            Modifier.background(MiuixTheme.colorScheme.surface)
        } else {
            Modifier.layerBackdrop(backdrop)
        }
        Box(
            Modifier.fillMaxSize().then(surface).windowInsetsPadding(horizontal),
            contentAlignment = Alignment.TopCenter,
        ) {
            pages.SaveableStateProvider(tab) {
                LazyColumn(
                    state = list,
                    modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()
                        // The bar handles regular scrolling first. The outer spring takes the remainder.
                        .overScrollVertical(onOffsetChanged = onOverscroll)
                        .nestedScroll(scroll.nestedScrollConnection)
                        .consumeWindowInsets(padding),
                    overscrollEffect = null,
                    contentPadding = padding,
                ) {
                    if (tab == 1) item { SmallTitle("外观") }
                    item {
                        val top = if (tab == 0) 12.dp else 0.dp
                        Card(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = top, bottom = 12.dp)) {
                            rows()
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsRows(
    tab: Int,
    value: Settings,
    onChange: (Settings) -> Unit,
    editor: NameEditor,
    runtimeShaderSupported: Boolean,
    modePicker: @Composable () -> Unit,
) {
    if (tab == 0) {
        ArrowPreference(
            title = "显示名称",
            summary = value.name,
            modifier = Modifier.focusRequester(editor.focus.trigger),
            onClick = { editor.open(value.name) },
            holdDownState = editor.editing,
        )
        return
    }
    modePicker()
    val reason = if (runtimeShaderSupported) null else "当前设备不支持"
    SwitchPreference(
        title = "平滑圆角",
        summary = reason,
        enabled = runtimeShaderSupported,
        checked = value.smoothCorners && runtimeShaderSupported,
        onCheckedChange = { onChange(value.copy(smoothCorners = it)) },
    )
    SwitchPreference(
        title = "背景模糊",
        summary = reason,
        enabled = runtimeShaderSupported,
        checked = value.blurEnabled && runtimeShaderSupported,
        onCheckedChange = { onChange(value.copy(blurEnabled = it)) },
    )
}
