# 从设置行到玻璃弹层

OS3 和 OS4 是两种应用样式，共用 `MiuixTheme`。以下包名都以 `top.yukonga.miuix.kmp` 开头：普通组件见 `.basic`、`.preference`、`.overlay`、`.menu`，玻璃组件见 `.glass`。

## 组件对照

| 任务 | OS3 | OS4 |
| --- | --- | --- |
| 页面 | `basic.Scaffold` | 同样用 `basic.Scaffold`，按层录制背景 |
| 顶栏 / 返回、操作 | `TopAppBar` + 矩形 `textureBlur`，按钮用 `IconButton` | `GlassTopAppBar` / `GlassIconButton`，在栏内继承材质 |
| 窄屏导航 | `NavigationBar` + `NavigationBarItem` 全宽模糊，或 `FloatingNavigationBar` + `FloatingNavigationBarItem` 只模糊胶囊 | `GlassNavigationBar`，用 `List<GlassNavigationItem>`、选中项与 `onSelect` |
| 宽屏导航 | 占位的 `NavigationRail` + `NavigationRailItem`；移除底栏但保留顶栏模糊 | `GlassNavigationRail` 与底栏复用同一份导航数据 |
| 页内分类 / 页面操作 | `TabRow`、`FloatingActionButton`、`FloatingToolbar` | `GlassTabRow`、`GlassFloatingActionButton`、`GlassFloatingToolbar`，采样下方内容 |
| 页面分组 | `SmallTitle` → `Card` 或拼接卡片 | 正文沿用不透明卡片，玻璃表面内的分组用 `GlassCard` |
| 跳转、开关、复选、单选、滑杆 | `ArrowPreference`、`SwitchPreference`、`CheckboxPreference`、`RadioButtonPreference`、`SliderPreference` | 同样[优先用这些 Preference](#rows)，包括玻璃弹层内的设置行 |
| 短文本单选 | `OverlayDropdownPreference` | `GlassDropdownPreference` 自带触发行，传入[菜单采样源](#sampling) |
| 带说明、图标或复杂内容的选择 | `OverlaySpinnerPreference` 或 `OverlayDialog` | 先查玻璃选择器；rc06 缺少对应 Spinner 时，用 `ArrowPreference` 打开 `GlassDialog` 或 `GlassBottomSheet`，内部用 `GlassCard` 和现成选项行 |
| 菜单与多级操作 | `OverlayDropdownMenu` 等适配锚点的菜单 | 核对 `BoxScope` 下的 `GlassIconDropdownMenu`、`GlassPopup`、`GlassDropdownPopup`、`GlassTransformPopup`、`GlassSecondaryPopup`，按锚点和内容选 |
| 搜索 | `SearchBar` + 结果列表 | `GlassSearchOverlay` + 结果列表 |
| 对话框、底部面板 | `OverlayDialog`、`OverlayBottomSheet` | `GlassDialog`、`GlassBottomSheet`，默认用最外层 `Scaffold` 的弹层宿主。[独立窗口各建宿主](optional.md#window) |
| 弹层内的卡片、输入和操作 | `Card`、`TextField`、`Button` / `TextButton` | `GlassCard`、`GlassTextField`、`GlassDialogButton` + `Text`，工具图标用 `GlassIconButton` |

**生成单套样式**：[OS3](../assets/os3/SettingsShell.kt) 只为[普通栏模糊](blur.md)录制正文；[OS4](../assets/os4/SettingsShell.kt) 按下表分层录制。两者共用 [Settings.kt](../assets/Settings.kt)。

**运行时切换**：共用一个页面宿主，由外层持有选中项、列表位置、导航栈、草稿、弹层可见性和模糊偏好。只切换样式相关的栏、行、弹层和采样源，避免重复触发业务操作。玻璃默认值仅在 OS4 分支内读取。

<a id="sampling"></a>
## OS4：谁读取哪一层

| 使用方 | 录制内容 | 排除 |
| --- | --- | --- |
| 顶栏、底栏、FAB | `bars`：全宽不透明正文 | 栏和 FAB 本身 |
| 悬浮侧栏 | `behindRail`：页面和顶栏，包括转场画面 | 侧栏和窗口弹层 |
| `GlassDialog`、`GlassBottomSheet` | `page`：整页，含所有可见的顶栏、底栏和侧栏 | 弹层宿主、遮罩和弹层自身 |
| `GlassDropdownPreference`、`GlassDropdownPopup`、`GlassPopup` | 首选 `page`。局部源须覆盖菜单弹出、翻转和移动后的完整区域 | 当前弹层宿主及菜单自身 |
| `GlassTransformPopup`、`GlassIconDropdownMenu` | 展开时用含栏位的 `page`。后者已为子菜单合成页面和一级菜单，传入的场景源只录页面 | 两级菜单自身 |
| 单独使用 `GlassSecondaryPopup` | 将页面源与一级菜单的独立录制叠加，保留到子菜单退场结束 | 二级菜单自身 |
| `GlassSearchOverlay` | 组件内部录制搜索内容。按[搜索布局](#search)传入模糊开关、边距和滚动偏移 | 搜索栏及其模糊带 |

1. 把 `layerBackdrop(page)` 挂在根 `Scaffold` 的内容容器上，让 `popupHost` 留在录制范围外。这样 `GlassDropdownPreference` 的行在列表内，弹出的菜单由根宿主绘制，可以安全采样 `page`。
2. [模糊生效](setup.md#blur)时创建采样源。每份源只挂一次 `layerBackdrop`，可供多个控件读取。正文先铺满窗格并填底，再避让侧栏和限宽。模板的 `bars` 用 `backgroundColor = surface`；`page` 和 `behindRail` 已包含完整正文，直接用 `rememberLayerBackdrop()`，宿主 `Scaffold` 设为透明。
3. 底栏在 Pager 外时可单独录制 Pager，各页为自己的顶栏录制正文。遇到纯色或重影，先查录制顺序、采样范围和遮罩层数。横线若随列表接缝移动，查[拼接补色](groups.md)。

<a id="fallback"></a>
### 模糊关闭时的回退（rc06）

用户关闭模糊或设备能力不足时，保留玻璃控件，停止应用负责的对应录制。`material = null` 仍可能采样背景。若只是关闭弹层，采样源保留到退场结束。例如 `GlassDropdownPreference` 在菜单卸载前就会回调 `onExpandedChange(false)`，因此让页面持有采样源。

| 组件 | 回退方式 |
| --- | --- |
| `GlassNavigationBar`、`GlassNavigationRail`、玻璃 FAB 和工具栏 | 传 `backdrop = null`，使用组件的回退填充。自定义填充要保证图标和文字可读。 |
| `GlassDialog`、`GlassBottomSheet`、`GlassDropdownPreference` | 传 `backdrop = null`，使用不透明填充。 |
| `GlassTopAppBar` | 传 `backdrop = null`，推荐 `progressiveBlur = blurActive`。rc06 需要同时满足两个条件才绘制渐进模糊：`progressiveBlur` 为 `true` 且采样源有效。 |
| `GlassTabRow` | 可传 `backdrop = null`。放在玻璃头部时，还要检查从头部继承的采样源。 |
| `GlassSegmentedTabRow` | 要求非空 `Backdrop`。可传 `source ?: rememberLayerBackdrop()`，备用源仅作参数，保持未挂载。关闭时设 `surfaceAlpha = 0f`，保留轨道和选中态，并检查头部继承的源。 |
| `GlassTransformPopup`、`GlassSecondaryPopup` | `null` 可能沿用锚点的源。同步检查按钮和头部继承的源；用 `GlassIconDropdownMenu` 时还要检查显式传入的 `secondaryBackdrop`。 |
| `GlassSearchOverlay` | 显式传 `blurEnabled = blurActive`，使用 `glassSearchBarTransition` 时也传同一个值。两处默认均为 `true`，独立于页面的 `backdrop`。 |

**rc06 的 `glassPanel` 自定义 `fallback` 会替换默认裁切**：用 `Modifier.clip(shape).background(fill)`，`fill` 取不透明主题色。已有 `surface: @Composable (Shape) -> Modifier` 插槽时可用 `glassSurface(backdrop, GlassPopupDefaults.visuals())`。

<a id="rows"></a>
## 设置行与弹层分开选

1. **设置行**：两代都优先用 `miuix-preference`，背景交给 `Card` 或 `GlassCard`。图标、说明和附加操作先用现有插槽。
2. **OS4 采样表面**：核对目标版本 `.glass` 包的参数、宿主和回调。行内置或点击后打开的弹层都优先用对应的 `GlassDialog`、`GlassBottomSheet`、`GlassDropdownPreference` 等。关闭模糊时保留原组件。
3. **缺少完整封装**：只组装缺失的部分。例如 rc06 缺少玻璃 Spinner，可用 `ArrowPreference` 打开 `GlassDialog`，内部放单选行。特殊布局或独立操作超出行的插槽能力时，再用基础控件。缺少玻璃材质或宿主时说明版本限制和可选方案。

### 行内交互

- **只读**：用 `BasicComponent(title = …, summary = …)`，由组件测量长文字和尾部控件。跳转箭头留给可操作的行。
- **开关**：`SwitchPreference` 保留整行点击、滑块拖动和触觉反馈。rc06 的 `Switch(onCheckedChange = null)` 只展示状态。
- **复选**：各项独立切换用 `CheckboxPreference`，传 `checked` 和 `onCheckedChange`。图标放 `startAction`，尾部复选框用 `checkboxLocation = CheckboxLocation.End`。基础 `Checkbox` 接收 `ToggleableState` 和 `onClick`。
- **单选**：互斥选项共用一个选中 ID，父容器加 `Modifier.selectableGroup()`。每项由 `RadioButtonPreference` 统一处理点击和角色，外层只负责布局。再次选择当前项可关弹窗，保持原值。
- **滑杆**：单值用 `SliderPreference`，区间用 `RangeSliderPreference`。用 `valueText` 显示数值，用 `onClick` 打开[精确输入弹窗](#scale)。
- **选项变化**：用同一份可见列表计算 `selectedIndex` 和处理回调。空列表禁用入口并说明原因。旧值失效时提示重选，确认后写回稳定 ID。父选项关闭时保留从属项原值。

### 带说明的单选

短文本直接用 `GlassDropdownPreference`。逐项说明用 [SyncPolicy.kt](../assets/examples/SyncPolicy.kt)：`ArrowPreference` 打开 `GlassDialog`，`GlassCard` 中放单选组。长列表可改用 `GlassBottomSheet` 和限高的惰性列表。

<a id="scale"></a>
### 滑杆与精确输入

[ScalePreference.kt](../assets/examples/ScalePreference.kt) 用 `SliderPreference` 显示百分比。设置 `onClick` 后自带箭头，点击打开输入框，`holdDownState` 保持按压反馈。调用方同步更新 `percent`，`page` 传[整页采样源](#sampling)。OS3 保留滑杆，弹窗、输入框和按钮换用 [普通组件](../assets/os3/SettingsShell.kt)。

| 调节方式 | rc06 参数 |
| --- | --- |
| 连续 | `steps = 0` |
| 等距分步 | `steps` 是两端之间的位置数。80%–110% 每次 1%，用 `steps = 29`。分步优先于磁吸。 |
| 关键点磁吸 | `steps = 0`，配置 `keyPoints` 和 `magnetThreshold`。标记和触觉分别用 `showKeyPoints`、`hapticEffect`。 |

`onValueChange` 更新预览。rc06 的 `onValueChangeFinished` 在拖动结束或取消、点击轨道、辅助功能调值后都可能触发。缩放示例保留最后一次预览，仅在值变化时提交。需要明确确认的设置先更新草稿，由确认按钮提交。

<a id="dialogs"></a>
## 弹层、输入和返回

两个示例都依赖 [DialogFocus.kt](../assets/DialogFocus.kt) 和[返回宿主](setup.md#android)。复制到同一个包，入口常驻。放进惰性列表时，将弹窗和草稿移到页面层，让入口滚出视口后仍能完成操作。

- **焦点**：打开时聚焦输入框或已选项。Tab 和 Shift+Tab 在可用控件间循环，Enter 激活按钮，Escape 关闭。将 `focus.background` 放在弹窗下方的页面容器上，根弹层宿主留在外面。退场完成后把焦点还给仍在页面中的入口。

- **退场**：用 `show` 控制 Dialog 和 Sheet，关闭时把 `show` 设为 `false`，保留组合直到动画结束。退场期禁用操作，回调也检查最新状态。rc06 中途重新打开会取消退场，`onDismissFinished` 仅用于动画确实结束后的清理。
- **材质**：玻璃弹窗负责采样。内部按需使用 `GlassCard`、`GlassTextField` 和 `GlassDialogButton`，设置行继续用 Preference。`WindowDialog` 由平台宿主承载；Android 使用独立窗口，Skiko 按宿主内分层处理，见[桌面窗口](optional.md#window)。
- **草稿**：参考 [NameEditor](../assets/Settings.kt)，在稳定的页面作用域持有 `rememberTextFieldState` 和可恢复的编辑状态。只在主动打开时从已保存值初始化，重建时保留当前输入。取消、遮罩和返回共用放弃逻辑。同步提交先结束编辑再通知调用者；异步提交先锁定操作，成功再关闭，失败保留草稿供重试。
- **短窗口**：rc06 弹窗限高，滚动由内容实现。[DialogFocus.Panel](../assets/DialogFocus.kt) 已处理纵向滚动和回弹。窗口较矮、键盘弹出或文本较长时，把正文和操作放在同一滚动区。预览可以截断，草稿保留全文。
- **操作**：按钮通常等宽、间隔 `12.dp`，空间不足时纵排。玻璃按钮的取消操作用默认角色，确认用 `Primary`，破坏性操作用 `Destructive`，文字跟随内容色。
- **底部面板**：`GlassBottomSheet` 的内容回调提供 `PaddingValues`，交给内容根或列表应用一次，以避开渐进模糊的头部。`OverlayBottomSheet` 的内容回调无参数。rc06 默认宿主已处理 IME。底部用 `WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Bottom)` 避让，居中面板保持左右对称。
- **面板滚动**：正文接入[纵向回弹](layout.md#overscroll)。`GlassBottomSheet` 默认通过嵌套滚动跟踪正文与标题的重叠。面板内有 Pager 时，`scrollOffset` 可传当前页的像素偏移。允许下拉关闭时，保留面板的嵌套滚动与关闭手势。
- **返回**：先收起输入法或最上层弹层，再退出详情。菜单跟随锚点，锚点消失时关闭。

<a id="search"></a>
## 搜索层（rc06）

替换已有搜索层前，先核对四项行为。`GlassSearchOverlay` 内部持有输入，展开状态改变时清空查询，展开时请求焦点。符合需求就直接用；有差异时保留必要的业务控制，复用玻璃组件和材质。

- **查询**：确认由组件还是页面持有。需要外部填词、恢复查询时，先查目标版本是否支持传入输入状态。
- **焦点**：主动展开时聚焦输入框，收起后交还入口。从详情返回时，分别核对焦点和键盘是否按预期恢复。
- **路由**：只让当前可见标签和路由接收搜索操作与返回。展开时屏蔽底页点击、焦点和读屏语义。
- **退场**：需要保留结果到动画结束时，分开处理收起和清空。快速重开时保留新查询，取消上次清理。

### 结果布局

- 组件自带返回处理和 IME 避让。`horizontalInsetsModifier` 只作用于头部，结果列表单独应用相同的水平安全区和侧栏占位。
- 将顶部安全区传给 `topInsets`，折叠胶囊的额外避让传给 `searchTopPadding`。内容回调只收到查询字符串。结果列表的顶部 `contentPadding` 为安全顶距 + 胶囊避让 + `GlassSearchOverlayDefaults.BarHeight` + 两倍 `GlassSearchOverlayDefaults.VerticalPadding`，底部按可见栏与安全区预留。
- `scrollOffset` 返回结果列表的像素偏移，空列表返回 `0f`。让玻璃效果跟随[越界回弹](layout.md#overscroll)时，用结果列表的 `onOffsetChanged` 更新 `bouncePx`。`firstVisibleItemIndex == 0` 时返回 `firstVisibleItemScrollOffset - bouncePx`；首项滚出后保持已滚动状态。这样每行经过视口顶边时，搜索栏材质都保持稳定。
- 查询变化时结果回顶。分别呈现初始内容、加载、无匹配、错误和结果列表。搜索框和顶栏转场共用[模糊开关](#fallback)。
