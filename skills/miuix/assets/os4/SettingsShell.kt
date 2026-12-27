package demo.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.*
import top.yukonga.miuix.kmp.theme.MiuixTheme

private fun Modifier.record(source: LayerBackdrop?) = if (source == null) this else layerBackdrop(source)

// Read the animation during layout, and only add it on the logical start edge.
private class RailInsets(private val rail: GlassNavigationRailState) : WindowInsets {
    private fun width(density: Density) = with(density) {
        ((GlassNavigationRailDefaults.Margin + GlassNavigationRailDefaults.ExpandedWidth) * rail.progress).roundToPx()
    }

    override fun getLeft(density: Density, layoutDirection: LayoutDirection) =
        if (layoutDirection == LayoutDirection.Ltr) width(density) else 0

    override fun getRight(density: Density, layoutDirection: LayoutDirection) =
        if (layoutDirection == LayoutDirection.Rtl) width(density) else 0

    override fun getTop(density: Density) = 0
    override fun getBottom(density: Density) = 0
}

@Composable
internal fun SettingsShell(
    value: Settings,
    onChange: (Settings) -> Unit,
    safe: WindowInsets,
    wide: Boolean,
    expandRail: Boolean,
    runtimeShaderSupported: Boolean,
) {
    var tab by rememberSaveable { mutableIntStateOf(1) }
    val editor = rememberNameEditor()
    val icons = rememberTabIcons()
    val items = remember(icons) { tabs.mapIndexed { i, title -> GlassNavigationItem(icons[i], title) } }
    val focus = editor.focus
    val blur = value.blurEnabled && runtimeShaderSupported
    // Both enclosing layers already contain the opaque body.
    val page = if (blur) rememberLayerBackdrop() else null
    val behindRail = if (blur && wide) rememberLayerBackdrop() else null
    val rail = rememberGlassNavigationRailState(initialExpanded = expandRail)
    // Only crossing the breakpoint overrides a restored manual choice.
    var previousExpandRail by rememberSaveable { mutableStateOf(expandRail) }
    LaunchedEffect(expandRail) {
        if (previousExpandRail != expandRail) {
            rail.expanded = expandRail
            previousExpandRail = expandRail
        }
    }
    val horizontal = safe.only(WindowInsetsSides.Horizontal)
    // A floating rail adds start clearance to the safe area; it does not replace it.
    val clearance = remember(horizontal, rail, wide) {
        if (wide) horizontal.add(RailInsets(rail)) else horizontal
    }

    Scaffold(containerColor = Color.Transparent, contentWindowInsets = WindowInsets(0)) { _ ->
        Box(Modifier.fillMaxSize().then(focus.background).record(page)) {
            Box(Modifier.fillMaxSize().record(behindRail)) {
                val bars = rememberBodySource(blur)
                SettingsScaffold(
                    tab, safe, clearance, bars,
                    topBar = { scroll, list ->
                        GlassTopAppBar(
                            title = tabs[tab],
                            expandable = !wide,
                            isContentScrolled = list.canScrollBackward,
                            scrollBehavior = scroll,
                            backdrop = bars,
                            progressiveBlur = blur,
                            contentModifier = Modifier.windowInsetsPadding(clearance)
                                .windowInsetsPadding(safe.only(WindowInsetsSides.Top)),
                            defaultWindowInsetsPadding = false,
                            titleAlpha = { if (wide) rail.progress else 1f },
                            centerObstructionStart = if (wide && !rail.expanded && rail.collapsedWidth > 0.dp) {
                                rail.collapsedStart
                            } else Dp.Unspecified,
                        )
                    },
                    bottomBar = {
                        if (!wide) {
                            Box(
                                Modifier.fillMaxWidth().windowInsetsPadding(bottomBarInsets(safe)),
                                contentAlignment = Alignment.BottomCenter,
                            ) {
                                GlassNavigationBar(
                                    items = items,
                                    selectedIndex = tab,
                                    onSelect = { tab = it },
                                    backdrop = bars,
                                    defaultWindowInsetsPadding = false,
                                    modifier = Modifier.widthIn(max = 440.dp).padding(horizontal = 24.dp),
                                )
                            }
                        }
                    },
                ) {
                    SettingsRows(tab, value, onChange, editor, runtimeShaderSupported) {
                        GlassDropdownPreference(
                            title = "颜色模式",
                            items = modeLabels,
                            selectedIndex = modes.indexOf(value.mode),
                            onSelectedIndexChange = { onChange(value.copy(mode = modes[it])) },
                            backdrop = page,
                        )
                    }
                }
            }
            if (wide) {
                GlassNavigationRail(
                    items = items,
                    selectedIndex = tab,
                    onSelect = { tab = it },
                    state = rail,
                    backdrop = behindRail,
                    modifier = Modifier.windowInsetsPadding(safe),
                    defaultWindowInsetsPadding = false,
                    expandContentDescription = "展开侧栏",
                    collapseContentDescription = "收起侧栏",
                )
            }
        }
        GlassDialog(
            show = editor.editing,
            title = "修改显示名称",
            backdrop = page,
            onDismissRequest = editor::dismiss,
            onDismissFinished = focus::restore,
        ) {
            focus.Panel(editor.editing, editor::dismiss, lastEnabled = editor.canSave) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    insideMargin = PaddingValues(16.dp),
                ) {
                    Text("当前名称：${value.name}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                GlassTextField(
                    state = editor.draft,
                    label = "新名称",
                    lineLimits = TextFieldLineLimits.SingleLine,
                    modifier = Modifier.focusRequester(focus.first).fillMaxWidth().padding(bottom = 12.dp),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassDialogButton(
                        onClick = editor::dismiss,
                        enabled = editor.editing,
                        modifier = Modifier.weight(1f).focusRequester(focus.cancel),
                    ) {
                        Text("取消", style = MiuixTheme.textStyles.button)
                    }
                    GlassDialogButton(
                        onClick = { editor.save { onChange(value.copy(name = it)) } },
                        enabled = editor.canSave,
                        role = GlassDialogButtonRole.Primary,
                        modifier = Modifier.weight(1f).focusRequester(focus.last),
                    ) {
                        Text("保存", style = MiuixTheme.textStyles.button)
                    }
                }
            }
        }
    }
}
