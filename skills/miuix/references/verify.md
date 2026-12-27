# 版本核对与验收

## 依据优先级

1. **工程实际解析的制品**。检查 UI 模块、目标 variant、版本目录、锁文件和 `includeBuild` 替换。优先用 IDE 或匹配的源码包确认包名、重载、接收者、宿主和回调。
2. **对应 tag 或 commit**。本技能示例基于 [v0.9.5-rc06](https://github.com/compose-miuix-ui/miuix/tree/v0.9.5-rc06)，可对照[应用示例](https://github.com/compose-miuix-ui/miuix/tree/v0.9.5-rc06/example/shared/src/commonMain/kotlin)和[中文指南](https://github.com/compose-miuix-ui/miuix/tree/v0.9.5-rc06/docs/zh_CN/guide)。[在线文档](https://compose-miuix-ui.github.io/miuix/zh_CN/)只用于查找。快照要对应到具体构建，例如 [853eaa33](https://github.com/compose-miuix-ui/miuix/tree/853eaa33cd23378ad3e1857cedb794f1c841fb89/example/shared/src/commonMain/kotlin) 的 `GlassActionBar`、`GlassNavigationRailDefaults.MinTopInset` 不在 rc06 中。
3. **应用实践**。参考项目的组织方式。`AdaptiveTopAppBar`、`AppPageInsets`、`groupedCardItems` 都是应用内部实现，接入时优先复用目标项目的同类代码。

| 参考项目 | 主要文件 | 可借鉴的做法 |
| --- | --- | --- |
| miuix example | `App.kt`、`AppContent.kt`、`utils/PageUtils.kt`、`GlassPage.kt`、`component/GlassDialogDemo.kt`、`component/GroupedCardItems.kt` | 主题、布局、分层采样、弹层和拼接卡片。各栏独立切换样式是演示功能。 |
| Mishka | `AppNavigation.kt`、`WindowSize.kt`、`AdaptiveTopAppBar.kt`、`NetworkSettingsScreen.kt`、`GroupedCardItems.kt` | 按剩余宽度拆主从页，拼接边逐缝补色。 |
| LSPosed | `LSPosedApp.kt`、`NavigationRailMiuix.kt`、`GlassListMenu.kt`、`SettingsMiuix.kt` | 分离整页录制和菜单宿主，协调返回。 |
| KernelSU Manager | `MainActivity.kt`、`NavigationRailMiuix.kt`、`ContentPadding.kt`、`ColorPaletteScreenMiuix.kt` | 布局时读取边距，侧栏动画期间固定离屏页边距，按场景选择分组间距。 |

新工程选满足需求的同版发布件。升级时核对弃用、模块迁移、平台门槛和已有补丁。非采样行先查 Preference；OS4 采样表面先查 Glass。只有缺少对应封装时才按[选型规则](surfaces.md#rows)组装，缺少材质或宿主时说明版本限制。

## 如何判断差异

从用户入口追到状态、录制与绘制，再看关闭或重建后的行为。

- **规则适用范围**：以目标版本的签名和实现为准。例如 rc06 的 `GlassSegmentedTabRow` 要求非空源，按[回退方式](surfaces.md#fallback)检查实际录制和绘制。
- **应用实现**：对照用户可见的承诺。例如开关说明覆盖顶底栏，关闭后自定义底栏仍绘制模糊，就要检查该分支是否读取了偏好。
- **产品或演示选择**：断点、底栏样式和演示组合以项目需求为准。指出具体影响后再判断是否需要修改。

报告写明触发条件、源码位置、影响和建议，区分静态推断与运行时复现。

## 按改动选择检查

按工程说明用 Gradle wrapper 编译受影响的模块和目标。常见任务：Android `:app:compileDebugKotlin`，KMP Desktop `:shared:compileKotlinDesktop`，纯 JVM `:app:compileKotlin`。任务名和变体以工程为准。共享代码改动还要检查实际支持的 Android、iOS、Web 等目标。

| 场景 | 操作与预期 |
| --- | --- |
| 接入 | 用生成的 Gradle 片段验证源集及消费模块访问 `Settings.mode`。两套模板都有 Preference，纯 OS3 仅用普通组件和 Blur。Android 另查 [AAR 编译门槛、合并清单和返回宿主](setup.md#android)。 |
| 选型 | 检查开关、滑杆、复选和单选是否直接使用现成 Preference。OS4 逐一打开下拉、弹窗和面板，确认采用目标版本已有的 Glass 组件。双样式切回 OS3 时只创建普通组件、读取普通样式默认值。 |
| 主题 | 重启后核对产品偏好。分别切换模糊和圆角，检查普通表面、自绘和可配置的玻璃形状。演示参数按约定重置。 |
| Monet | 核对平台色与显式种子色。用同一种子色从 `TonalSpot` 的 2025 切到 `Rainbow`、`Cmf` 再切回，显示值依次为 2021、2026、2025。 |
| Android 宿主 | 在主 Activity 和独立 Activity 打开名称弹窗，系统返回后重开。切换语言或旋转后，核对偏好、详情栈、草稿、触摸和键盘输入。混合 View 宿主检查 Insets 与 IME 回调。 |
| 宽窄切换 | 反复跨过项目断点（模板为 600、840、1200.dp）。检查表单宽度、导航占位和标题与胶囊的间距。列表位置、选中详情和草稿得以保留；同区间重建后侧栏保留手动展开状态。 |
| 安全区 | 测试横屏缺口与系统栏同侧、父层已消费部分或全部边距。相同剩余宽度应选相同栏位。切换手势/三键、IME、RTL、大字体和长译文，确保末项和保存操作可达。 |
| 底栏与悬浮控件 | 逐一测试默认栏、自定义栏、FAB 和工具栏。滚动时关模糊，检查实色回退、选中项和手势。换组件库或切到侧栏，确认旧栏专用录制和折射停止。重新开启后核对采样范围。 |
| OS3 模糊 | 开启模糊，让长列表滚过顶栏和贴底栏或悬浮栏。文字保持清晰，悬浮栏只模糊胶囊内部，切宽后顶栏仍有模糊效果。 |
| OS4 玻璃 | 靠近栏边打开下拉、二级菜单、Dialog 和 Sheet。核对采样背景，排查重影和重复遮罩。关闭模糊后分段标签和弹层仍可操作，一次返回只关一层。 |
| 设备能力 | 若覆盖 API 24–32，分别在该范围和 33+ 检查圆角与模糊。能力受限时显示禁用原因或隐藏入口，恢复后沿用各自偏好。 |
| 搜索 | 关模糊后展开，检查顶栏转场与首项避让。查询变化后回顶，区分加载、无匹配、失败和重试。切换路由、返回、快速重开，核对查询、焦点、键盘和退场内容。 |
| 编辑 | 编辑中重建恢复草稿。分别用取消、遮罩、返回关闭，重开同一项显示已保存值。检查短窗口、IME 和退场中重新打开。 |
| 提交 | 连点保存只提交一次；取消后即使在退场期间点击保存，也保留原值。失败可重试，失效选项待重选后写回。破坏性操作说明后果并使用对应角色。 |
| 交互与无障碍 | 用触控、键盘和读屏核对名称、角色、当前值与禁用状态。开关支持拖动；每次单选只选中一项，复选可独立切换。装饰图标从朗读内容中略去。 |
| 弹窗焦点 | Tab 和 Shift+Tab 循环并跳过禁用按钮。Enter 激活当前按钮，Escape 关闭并还原焦点。退场时再按返回，底页保持原位。 |
| 滑杆 | 分别验证等距分步、关键点磁吸、拖动中断和辅助功能调值。精确输入覆盖上下限、越界、空值、取消和重建。 |
| 拼接卡片 | 空组连同标题消失。测试单行、双行、多行、过滤首尾和展开收起。组 ID 和行 ID 含冒号时键仍唯一。慢滚过模糊带检查横线、补色外溢和半透明层重叠。 |
| 导航 | 过滤或重排标签后，测试快捷方式与深链目标可见、隐藏及空列表。由快捷方式进入详情再重建，保留详情；再次发送同一入口时响应新请求。快速切换时指示器连续，各页滚动位置独立。 |
| 多栈与退场 | 两个标签打开同一记录，分别编辑并切换，草稿各自恢复。用不同模块的同名路由做同帧替换，核对退场期间的保存键。 |
| 嵌套返回 | 隐藏标签停在详情、当前标签停在根页。分别测试系统返回和内容区滑动，只有当前栈响应；取消手势保留原栈，提交只退一层。 |
| 图标与窗口 | 核对图标操作名称、明暗和 RTL。JVM 测试拖动、最大化、全屏；分别从父窗口和独立子窗口打开弹窗和菜单，确认各自承载。Linux 回退时只显示系统标题栏。 |

性能变更用相同数据和操作比较组合、测量与帧耗时。交付时区分编译、渲染、交互和真机结果，列出未覆盖的目标。
