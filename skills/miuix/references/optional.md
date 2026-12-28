# 可选模块：导航、符号图标与桌面窗口

- [miuix-nav：详情栈、恢复与返回](#nav)
- [miuix-icons-symbol：查找图标并接入栏位](#symbols)
- [miuix-window：桌面宿主与标题栏](#window)

以下示例基于 `0.9.5-rc06`。`miuixVersion` 与主库同版。依赖片段使用 KMP 坐标，纯 Android 和纯 JVM 分别给 Miuix 模块名加 `-android` 和 `-desktop`，见[平台选择](setup.md)。

<a id="nav"></a>
## miuix-nav：详情栈、恢复与返回

只换 UI 时沿用已有导航。需要 Miuix 转场和返回栈时再加 `miuix-nav`。同一导航宿主的 `NavKey`、`NavDisplay` 和控制器统一使用 Miuix 的实现，注意与 AndroidX Navigation 3 的同名类型区分。

在定义路由的模块应用 `id("org.jetbrains.kotlin.plugin.serialization")`，版本与 Kotlin 一致。在 `commonMain.dependencies` 或单平台模块的 `dependencies` 添加：

```kotlin
implementation("top.yukonga.miuix.kmp:miuix-nav:$miuixVersion")
implementation("org.jetbrains.kotlinx:kotlinx-serialization-core:$serializationVersion")
```

rc06 的 `rememberNavController` 和 `entry` 使用 JVM 21 内联字节码。Android 和 Desktop 模块可用 `kotlin { jvmToolchain(21) }`，显式配置过的 Java 和 Kotlin 编译目标也要对齐。运行 Gradle 的 JDK 和输出字节码版本是两项设置。

上游使用 Kotlin `2.5.0`、`serializationVersion = "1.13.0"` 和 `androidx.activity:activity-compose:1.13.0`。直接调用返回 API 时加 `androidx.navigationevent:navigationevent-compose:1.2.0`，见[宿主要求](setup.md#android)。

### 从列表打开一条记录

复制 [NotesHost.kt](../assets/examples/NotesHost.kt)，在主题内调用 `NotesHost`，按[导航宿主的范围](#nav-corners)传入 `fullScreen`。全屏时让导航宿主铺满窗口，由页面内容处理系统边距。宿主持有返回栈，页面只接收数据和点击回调。

- `entry` 是构建器成员。已有 `rememberNavBackStack<NotesRoute>(NotesRoute.ListPage)` 时，直接传给 `NavDisplay(backStack = stack)`。控制器在根页调用 `pop()` 返回 `false`；手动出栈前检查 `stack.size > 1`。
- 显式指定路由父类型 `NotesRoute`，父类型和子类均标 `@Serializable`。仅从 `ListPage` 推断类型可能选错序列化器，直到保存详情栈时才报错。路由只存 ID 等可恢复参数。
- 在支持状态保存的宿主中，重建后沿用恢复的栈和根页。`remember { navBackStackOf(...) }` 只跨重组保留栈；需要重建恢复时用 `rememberNavBackStack` 或 `rememberNavController`。
- `contentKey` 默认是路由值。不同页面的键及其 `toString()` 在当前栈和仍在退场的页面间都要唯一，重建后保持稳定。例如两个模块的 `Card(3)` 会生成相同字符串，可分别用 `entry<Feed.Card>(contentKey = { "feed:${it.id}" })` 和 `"library:${it.id}"`。同一记录允许多开时，在点击时生成可序列化的实例 ID 并放进路由。

<a id="nav-corners"></a>
### 导航转场圆角

按 `NavDisplay` 的实际边界选择 `NavDisplayEffects.cornerClipRadius`。这里的全屏指导航宿主铺满屏幕，状态栏和导航栏可以保持可见。rc06 默认开启 `enableCornerClip`，半径为 `0.dp`。普通滑动转场沿用 `Leading`，只在页面移动时裁剪前缘。

| 导航宿主 | 半径 | 判断依据 |
| --- | --- | --- |
| 全屏单栏，含宽屏单栏 | `rememberNavSystemCornerRadius()` | 页面背景延伸到屏幕边缘，正文可单独限宽 |
| 小窗、系统分屏 | `0.dp` | Activity 处于多窗口模式，转场以应用窗口为界 |
| 双栏或多栏中的独立窗格、占位侧栏旁的内容区 | `0.dp` | 用 `clipToBounds()` 将转场限制在各自的窗格内 |

**Android**：在 Activity 的 `setContent` 中读取 `LocalConfiguration.current`，让窗口配置变化触发重组，再读取 `isInMultiWindowMode`（API 24 起）。下面的 `inPane` 由布局决定，导航宿主只占一个窗格时为 `true`：

```kotlin
LocalConfiguration.current
NotesHost(fullScreen = !isInMultiWindowMode && !inPane)
```

**KMP**：由 Android 宿主把多窗口状态传给共享界面。需要从父布局判断 `inPane` 时，在导航宿主的 `BoxWithConstraints(Modifier.fillMaxSize())` 中比较 `IntSize(constraints.maxWidth, constraints.maxHeight)` 与 `LocalWindowInfo.current.containerSize`。两者都用像素，在给正文添加边距前测量。尺寸相同表示宿主铺满应用窗口，是否全屏还取决于多窗口状态。

**半径与返回栈**：`rememberNavSystemCornerRadius()` 在 Android 12 及以上优先读取屏幕左下角半径。较早版本或读不到有效半径时改查系统资源，最终回退到 `0.dp`。[NotesHost.kt](../assets/examples/NotesHost.kt) 只用半径作为 `NavDisplayEffects` 的缓存键。切换布局时保持导航宿主的组合位置，让控制器继续持有返回栈。参考上游 `AppContent.kt` 与 `AdaptiveUtils.android.kt`。

<a id="tabs"></a>
### 动态标签与外部入口

- **固定标签**：顺序和成员固定时，可像模板一样保存下标。
- **动态标签**：用稳定 ID 标识选中项、快捷方式目标、深链目标和每页状态。底栏、侧栏和 Pager 共用同一份可见列表。显示时由 ID 求下标，点击或滑动结束后由下标取回 ID。
- **列表变化**：例如 `[首页, 模块, 仓库, 设置]` 隐藏“模块”后，“仓库”从下标 2 变为 1。此时按 ID 重新定位。目标已隐藏时，按产品约定回到可见根页或给出提示；列表为空时只显示空态。
- **Android 入口**：首次启动时处理一次启动 `Intent`，宿主重建时优先恢复已有栈。`LaunchedEffect(Unit)` 会随宿主重建再次执行，因此要单独区分首次启动和恢复。每次收到新 `Intent` 都按导航约定处理，包括用户再次打开同一目标。

### 返回与页面状态

- **系统返回**：Android 用提供 NavigationEvent 分发器的 `ComponentActivity`。上游在 `application` 启用 `android:enableOnBackInvokedCallback="true"`。栈深大于 1 时，由 `NavDisplay` 统一处理该栈的预测返回。提交时调用 `onBack`，控制器默认执行 `pop()`；取消时保留原栈。
- **页面内滑动**：给详情 `entry` 传 `swipeDismiss = NavSwipeDirection.LeftToRight`（`.nav.transition` 包），RTL 用 `RightToLeft`。rc06 取消回弹时下层页面可能短暂进入 `RESUMED`，以实际出栈为准。
- **页面状态**：在 `entry` 内获取 ViewModel。页面被覆盖时保留，出栈清理后释放；进程重建时按 ID 重载数据。小型 UI 状态用 `rememberSaveable`。
- **独立历史**：在标签分支外持有各自的栈和 `val pages = rememberSaveableStateHolder()`。仅组合当前标签时，用 `pages.SaveableStateProvider(tabId) { … }` 包住整个 `NavDisplay`。两个标签即使都打开 `Detail(42)`，也各有一份可恢复草稿。需要常驻的 ViewModel 由稳定的父级持有，或保留各标签宿主。
- **返回归属**：rc06 根据外层 entry 的交互状态分发返回。Pager 同时组合多页时，只启用选中标签的返回分发器；当前内栈到根后交还外层。
- **嵌套滑动**：系统返回和内容区滑动分开验证。内外层都能滑动关闭且内容未消费位移时，rc06 外层优先。需要内层优先时，将内栈放在外层根 entry，或在宿主路由设置 `entry(swipeDismiss = NavSwipeDirection.None)`。宽屏常驻侧栏放在宿主外，切换窗格时[移动整个宿主](layout.md)。

<a id="symbols"></a>
## miuix-icons-symbol：查找图标并接入栏位

添加 `implementation("top.yukonga.miuix.kmp:miuix-icons-symbol:$miuixVersion")`。在上游图标浏览器或 IDE 的 `.icon.symbol` 包确认名称，导入 `MiuixIcons` 和所用的扩展属性。`MiuixIcons.Symbol.Search` 的类型是 `VariableSymbol`。

- `Icon` 默认跟随 `LocalContentColor`，保留原色传 `tint = Color.Unspecified`。RTL 仅镜像返回等方向性图标。独立图标按钮要有本地化操作名称；父控件已有名称或图标纯装饰时才用 `contentDescription = null`。
- 直接绘制用 `.symbol.Symbol`，字重范围为 `150f..700f`。省略 `tint` 时优先使用图标内置色，缺少内置色时回退到黑色。暗色界面显式指定颜色。
- 需要 `ImageVector` 时调用 `toImageVector()`，图标或字重可变时将它们作为 `remember` 的键。连续调整字重时直接用 `Symbol`。

<a id="icon-style"></a>
### 按位置选填充或描边

OS3 和 OS4 都按用途选图标。例如“设置”作为底栏或侧栏的页面入口时用 `AppSettings`，作为顶栏操作时用 `Settings`。

| 位置 | 优先风格 | rc06 示例 |
| --- | --- | --- |
| 底栏、悬浮底栏和侧栏的导航项 | 填充（fill） | 首页 `HomeScreen`、资料 `Profile`、笔记 `NotesFill`、设置 `AppSettings` |
| 顶栏、工具栏、设置行、菜单、弹窗和底部面板的操作 | 描边（outline） | 设置 `Settings`、搜索 `Search`、手动输入 `Edit`、OS4 返回 `ChevronBackward` |

- **同组图标**：先按操作含义选符号，再按实际显示尺寸比较轮廓和字重。`AppSettings` 和 `Keyboard` 都是填充图标。与 `Scan`、`Image` 并列的“手动输入”可用描边的 `Edit`。某项缺少对应变体时，优先保留原意，再为整组选择风格相近的图标。
- **选中状态**：优先用栏组件的指示器和颜色区分选中项。需要用图形表示状态时，为同一操作配对选中和未选中的图标。
- **宽窄切换**：[共享模板](../assets/Settings.kt)给底栏和侧栏提供同一组图标。OS3 将 `ImageVector` 传给各导航项，见 [NavigationIcons.kt](../assets/examples/NavigationIcons.kt)。OS4 用 `GlassNavigationItem`，见 [OS4 模板](../assets/os4/SettingsShell.kt)。

<a id="back"></a>
### 详情页返回按钮

- **OS3**：在 `TopAppBar` 中传 `navigationIcon = { GoBack(onBack) }`。[GoBack](../assets/examples/NavigationIcons.kt) 用 `IconButton` 和 `MiuixIcons.Symbol.Back`。
- **OS4**：在 `GlassTopAppBar` 中传 `navigationIcon = { GlassBackButton("返回", onBack) }`。[GlassBackButton](../assets/examples/GlassNavigation.kt) 用 `GlassIconButton` 继承顶栏材质和按钮直径。按上游 `GlassPage.kt` 示例，将内部的 `ChevronBackward` 设为 `28.dp`，保留整个按钮的点击范围。
- **方向与语义**：RTL 下水平镜像返回图标一次。资源自带镜像时沿用资源行为。操作名称用本地化文本，如“返回”或“取消导入”。按钮和系统返回共用页面退出逻辑，根页按导航层级决定是否显示返回按钮。

<a id="window"></a>
## miuix-window：桌面宿主与标题栏

`miuix-window` 仅用于 Desktop JVM（Windows 10/11、macOS、Linux）。上游使用 JDK 21 工具链。保留 Compose Desktop 当前平台运行时。KMP 在桌面 JVM 源集添加 `implementation("top.yukonga.miuix.kmp:miuix-window:$miuixVersion")`，纯 JVM 工程使用 `miuix-window-desktop`。

1. 按[接入步骤](setup.md)准备共享源码、一套样式实现和 [SettingsWindow.kt](../assets/desktop/SettingsWindow.kt)，或用 `--window` 生成。入口局部标注 `@OptIn(ExperimentalComposeUiApi::class)`。已有 `Window` 时用 `MiuixWindow` 替换它。
2. `application` 持有窗口状态。把主题和圆角放在 `MiuixWindow` 外，正文直接调用 `SettingsScreen`。仅在窗口使用自绘装饰、处于非全屏状态且标题栏高度大于零时绘制标题栏。
3. 每个 `MiuixWindow` 或 `MiuixDialogWindow` 最多注册一个活跃的 `WindowDraggableArea`，放在标题栏控件下方、页面转场之外。普通 Popup 和 Dialog 继承原注册，重复注册会抛出 `IllegalStateException`。
4. 需要原生材质时，用 `MiuixWindowBackgroundType` 的 `isSupported()` 依次检查 `Vibrancy`、`Mica`，否则用 `None`。`backgroundIsDarkTheme` 控制窗口背景，Compose 的 `surface` 由主题控制。不透明的内容背景会遮住原生材质。

**窗口与弹层**：`MiuixCaptionBar` 已避让系统按钮，用 `Column` 为正文预留标题栏高度。Skiko 的 `WindowDialog` 在宿主内分层，`WindowComponentHost` 已处理窗口边距。仅自绘整窗覆盖层时读取 `LocalWindowComponentFrame.current?.insets`。

**独立对话窗口**：在父窗口内容中、父 `Scaffold` 外声明 `MiuixDialogWindow`。两个窗口共用主题，各自建立根 `Scaffold` 和采样源。子窗口会继承声明位置的组合上下文；若在父 `Scaffold` 内声明，默认弹层可能注册到父窗口。此时保留子窗口的 `popupHost`，对支持的弹层设置 `renderInRootScaffold = false`。

Linux 支持 X11/XWayland 和 JBR 的 WLToolkit。两者都不可用时，`LinuxWindowBackend.current` 为 `FallbackSystem`，此时即使标题栏高度大于零也使用系统装饰。若光标或触控需要访问 AWT，在 `compose.desktop.application` 的 `jvmArgs` 中逐项加入：

```text
--add-opens=java.desktop/sun.awt=ALL-UNNAMED
--add-opens=java.desktop/sun.awt.X11=ALL-UNNAMED
--add-opens=java.desktop/java.awt=ALL-UNNAMED
```

发布包启用混淆时按[窗口指南](https://github.com/compose-miuix-ui/miuix/blob/v0.9.5-rc06/docs/zh_CN/guide/miuix-window.md)保留 JNA 和窗口类。
