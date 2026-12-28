# 自适应布局与安全区

生成器的 `compact` 始终用底栏，`adaptive` 在宽屏换成侧栏和固定顶栏。两者都处理系统安全区、表单限宽和各标签页的状态。主从双栏由应用根据内容和剩余宽度单独实现。

<a id="breakpoints"></a>
## 何时换侧栏

[共享模板](../assets/Settings.kt) 用根 `BoxWithConstraints` 测量桌面标题栏等已占空间之外的可用区域。下表的宽、高指这个区域的尺寸。全屏应用若覆盖了 `LocalDensity`，先保存平台密度，用它将 `LocalWindowInfo.current.containerSize` 从 px 换为 dp，再按实际排版宽度判断内容能否放下。

| 条件 | 模板行为 |
| --- | --- |
| `compact` | 始终用底栏，可折叠大标题 |
| `adaptive`：扣除两侧安全区后至少剩 `600.dp`，且满足以下任一条件：宽 `>= 840.dp`、高 `< 宽 × 1.2` | 侧栏，固定顶栏 |
| `adaptive` 的其余窗口 | 底栏，可折叠大标题 |

例如 `adaptive` 模式下，两侧安全区为零时，`600 × 720 dp` 用底栏，`600 × 719 dp` 用侧栏。模板在宽度达到 `1200.dp` 时默认展开侧栏。已有项目可沿用自己的断点，或按用户选择保留悬浮底栏。只为实际显示的栏录制背景、预留空间。

## 导航层级

以下结构适用于多个同级页面和详情栈。单页可省去栈和同级导航。只用点击切换标签时，可像模板一样让顶底栏共用一个页面 `Scaffold`。

```text
根主题 → Miuix Scaffold（仅承载浮层时 contentWindowInsets = WindowInsets(0)）
├─ 页面区域（OS4 整页采样）
│  ├─ 常驻侧栏：OS3 与内容并排；OS4 叠在内容上方
│  └─ 导航宿主（已有框架或 NavDisplay）
│     ├─ 主页：窄屏底栏 + 当前标签页或 HorizontalPager
│     │  └─ 各页 Scaffold → 顶栏 + 可滚动正文
│     └─ 详情：独立 Scaffold → 返回顶栏 + 正文，默认无主页底栏
└─ 根 popup host（含菜单、弹窗、底部面板和遮罩）
```

- **标签**：在宽窄分支外持有导航栈和选中 ID。[固定标签模板](../assets/Settings.kt) 用 `rememberSaveable` 保存选中项，每页保留自己的列表和顶栏滚动状态。`SaveableStateProvider` 只包正文；共享 `Scaffold`、底栏和录制层保持挂载，让指示器从原位置过渡。支持横滑时，手势与点击共用一个 `PagerState`。[动态标签按 ID 定位](optional.md#tabs)。
- **正文**：同一栈始终由同一个 `NavDisplay` 承载。保持正文宿主的调用位置；需要换位时，用 `remember` 持有 `movableContentOf`，移动整个宿主。仅复用同一个 Composable 函数和 `PagerState`，页内列表和草稿仍可能重建。转场中各页独立持有列表、滚动行为和顶栏采样源。
- **侧栏**：首次进入或跨过展开断点时采用默认值。同一区间内优先恢复用户的手动选择。[OS4 模板](../assets/os4/SettingsShell.kt) 保存上一次断点区间，`LaunchedEffect` 只在区间变化时更新展开状态。
- **弹层**：保留根 `popupHost`。支持 `renderInRootScaffold` 的弹层默认由根宿主承载。只有内层弹层都有其他宿主时才可在内层设置 `popupHost = {}`。直接在 `BoxScope` 绘制的菜单放在[采样范围](surfaces.md#sampling)之外，给菜单留出完整显示区域。

<a id="insets"></a>
## 边距只算一次

同一原点的遮挡用 `union` 逐边取最大值，依次占位才用 `add`。`SettingsApp` 和 `SettingsScreen` 的 `windowInsets` 默认取整窗安全区：

- 父层通过 `windowInsetsPadding` 或 `consumeWindowInsets` 标记已占空间时，沿用默认值。断点测量用 `exclude(consumed)` 扣掉已消费部分，布局修饰符和 `Scaffold` 各自处理剩余边距。
- 父层只用普通 `padding` 时，传入剩余的 `windowInsets`。例如左右已预留就传 `safe.only(WindowInsetsSides.Vertical)`，四边均已预留就传 `WindowInsets(0)`。普通 `padding` 也可配合 `consumeWindowInsets` 走上一种方式。

| 位置 | 做法 |
| --- | --- |
| 窗口 | 主页和详情都用 `WindowInsets.systemBars.union(WindowInsets.captionBar).union(WindowInsets.displayCutout)`。`union` 对同侧遮挡取最大值。桌面 `Column` 已预留的标题栏高度计入已占空间。 |
| [OS3 侧栏](../assets/os3/SettingsShell.kt) | `NavigationRail` 在 `Row` 中占宽，处理 start 和上下安全区。`weight(1f)` 的内容消费已占的 start，保留 end。顶栏可模糊，录制整个剩余窗格。 |
| [OS4 侧栏](../assets/os4/SettingsShell.kt) | `GlassNavigationRail` 悬浮，背景和录制层保持全宽。用 `safeHorizontal.add(railInsets)` 在 start 侧额外留出 `(Margin + ExpandedWidth) * progress`。自定义侧栏时换成实际宽度。 |
| 顶底栏 | 有栏用 `Scaffold` 实测栏高，空栏保留对应安全区。rc06 顶栏的 `defaultWindowInsetsPadding = false` 只关闭默认水平避让，顶部用 `windowInsetsPadding` 同步消费。模板手动处理底栏边距，底部安全区与 `24.dp` 最小间距取较大值。 |
| 正文 | 模板给页面 `Scaffold` 传 `safe.only(WindowInsetsSides.Vertical)`，内容容器负责水平避让。列表通过 `contentPadding` 应用边距，用 `consumeWindowInsets` 标记已消费的空间。 |

**嵌套 Scaffold**：Pager 铺满窗格，将外层底栏的 `PaddingValues` 传给各页滚动内容。两层都以同一原点返回完整边距时，用 `remember(inner, outer) { mergeEdges(inner, outer) }` 在布局阶段逐边取最大值。见 [MergeEdges.kt](../assets/examples/MergeEdges.kt)。

下拉刷新指示器需要居中时，刷新容器负责水平避让，列表只接收垂直边距。选择底栏或列表中的一层处理 `imePadding()`。

<a id="top-bar"></a>
## 顶栏与内容联动

`expandable` 决定顶栏能否展开，`scrollBehavior` 控制滚动时的折叠进度。`adaptive` 模板按[换栏条件](#breakpoints)判断 `wide`。例如，两侧安全区为零时，`700 × 900 dp` 用可折叠大标题，`700 × 780 dp` 和 `840 × 1000 dp` 用固定的紧凑标题。单页应用也可沿用这一判断。

- **滚动**：普通竖屏首次进入时展开大标题。上滑先收起标题，再滚动正文。回到顶部后继续下拉，标题重新展开。内容较短时也保留可滚动的容器。
- **宽窄切换**：每页的列表状态和 `MiuixScrollBehavior()` 都保留在宽窄布局分支外。宽屏固定标题，列表继续记录滚动位置。切回窄屏时，正文已滚动的页面保持收起，位于顶部的页面展开。
- **顶栏参数**：[OS3](../assets/os3/SettingsShell.kt) 的 `TopAppBar` 和 [OS4](../assets/os4/SettingsShell.kt) 的 `GlassTopAppBar` 都传 `expandable = !wide` 和 `scrollBehavior = scroll`。OS4 另传 `isContentScrolled = list.canScrollBackward`，让按钮材质跟随正文的滚动状态。详情页在 `navigationIcon` 放[返回按钮](optional.md#back)。
- **OS4 侧栏**：通过 `GlassTopAppBar.contentModifier` 移动顶栏内容，正文同步避让，模糊带保持全宽。在 `WindowInsets.getLeft/getRight` 中按布局方向将 `progress` 应用于 start 侧。
- **折叠胶囊**：显示玻璃侧栏时用 `titleAlpha = { rail.progress }`。收起且 `collapsedWidth > 0.dp` 时给 `centerObstructionStart` 传 `collapsedStart`，否则传 `Dp.Unspecified`。检查返回键、操作按钮和搜索框。搜索区在安全顶距下额外预留 `(CollapsedTop + CollapsedHeight + 4.dp) * (1f - progress)`。

<a id="overscroll"></a>
## 纵向与横向越界回弹

每个滚动区用一套回弹效果。使用 `.utils` 包的 `overScrollVertical` 或 `overScrollHorizontal` 时，给对应的滚动容器传 `overscrollEffect = null`，关闭 Compose 默认效果。

[共享模板](../assets/Settings.kt)中，顶栏与列表共用 `scroll`。把 `overScrollVertical` 写在 `nestedScroll` 前面，让顶栏和列表先处理正常滚动，剩余拖动量交给回弹。下面的 `padding` 来自页面 `Scaffold`，`rows` 是设置行内容。

```kotlin
val list = rememberLazyListState()
val scroll = MiuixScrollBehavior()
val bar = scroll.state
val onOverscroll: (Float) -> Unit = remember(bar) { { bar.overscrollOffset = it } }

LazyColumn(
    state = list,
    modifier = Modifier.fillMaxSize()
        .overScrollVertical(onOffsetChanged = onOverscroll)
        .nestedScroll(scroll.nestedScrollConnection)
        .consumeWindowInsets(padding),
    contentPadding = padding,
    overscrollEffect = null,
) {
    item { SmallTitle("外观") }
    item { Card(Modifier.padding(horizontal = 12.dp)) { rows() } }
}
```

`onOffsetChanged` 在拖动和松手回弹期间报告当前位移（px）。每次用这个值更新 `overscrollOffset`，让玻璃顶栏跟随回弹。`contentOffset` 记录实际滚动量，`heightOffset` 控制标题高度，两者由滚动行为维护。回弹位移只在当前手势和动画期间有效。rc06 在复位、卸载或更换回调时向原回调发送 `0f`，新回调接收当前位移。

| 滚动区 | 接法 |
| --- | --- |
| 带顶栏的表单 | `Column` 在 `nestedScroll` 后接 `.verticalScroll(rememberScrollState(), overscrollEffect = null)`，再给内容应用页面边距。 |
| 独立表单和弹窗 | 用 `.overScrollVertical().verticalScroll(rememberScrollState(), overscrollEffect = null)`。见 [DialogFocus.kt](../assets/DialogFocus.kt)。 |
| 独立惰性列表 | `LazyColumn` 用 `Modifier.overScrollVertical()`，`LazyRow` 用 `Modifier.overScrollHorizontal()`。两者都传 `overscrollEffect = null`。 |
| 横向工具行 | `Row` 用 `.overScrollHorizontal().horizontalScroll(rememberScrollState(), overscrollEffect = null)`，与纵向顶栏各自处理滚动。 |
| 内置滚动的标签栏 | rc06 的 `GlassScrollableTabRow` 已有 `horizontalScroll`。在组件的 `modifier` 上加 `overScrollHorizontal()`，用 `CompositionLocalProvider(LocalOverscrollFactory provides null)` 仅包住该组件。见 [GlassHeaderTabs](../assets/examples/GlassNavigation.kt)。 |
| 搜索结果和底部面板 | 各自持有列表状态，按[搜索层](surfaces.md#search)或[底部面板](surfaces.md#dialogs)的接口传递偏移。 |

**嵌套手势**：列表和外层 `PullToRefresh` 选一处连接顶栏。rc06 的纵向回弹会把下拉手势让给正在处理刷新的容器或可下拉关闭的面板。验收回弹时按住拖动；滚轮、键盘和发出滚轮事件的触控板用于验证普通滚动。

## 按内容决定宽度

- 设置表单、长文在剩余窗格内居中限宽。模板用 `Box(contentAlignment = Alignment.TopCenter)`，子列表先用 `widthIn(max = 840.dp)` 设上限，再用 `fillMaxSize()` 填满限定区域。表单上限与换栏断点独立设置。
- 应用和模块列表可铺满剩余宽度；图标墙、图片和表格按最小单元宽度决定列数。只限制内容，背景和采样源仍铺满窗格。

## 何时拆主从双栏

设置目录、会话或文件浏览需要同时展示列表和详情时，用剩余宽度 `available` 判断是否分栏。若从整窗测量，扣除两侧安全区和侧栏**目标**占宽，让分栏决策在侧栏动画期间保持稳定。若父层已预留这些空间，直接用剩余窗格宽度。以下参数来自 Mishka，可按内容调整：

```kotlin
val split = wide && available >= 360.dp + 1.dp + 400.dp
val master = (available * 0.36f).coerceIn(360.dp, 400.dp)
```

- `split` 为真时，目录宽度为 `master`，分隔线宽 `1.dp`，详情占剩余空间。仅在整窗坐标系下，给目录加回 start 安全区和侧栏占位，目录内部只处理 start，详情只处理 end。
- 各窗格用 `clipToBounds()`，窗格内导航转场用 `cornerClipRadius = 0.dp`。切回全屏单窗格时恢复[屏幕圆角](optional.md#nav-corners)。胶囊遮到详情时补顶部空间；铰链遮挡时按两侧实际矩形布局。
- 同一选中 ID 在窄屏打开详情，在宽屏驱动详情窗格。无选择时显示空态，独立详情栈仍须有根页。详情覆盖主页时，点击常驻侧栏先退回对应根页。返回先关弹层，再退详情，最后退出。见[导航与恢复](optional.md#nav)。
