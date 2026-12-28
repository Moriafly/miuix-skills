# miuix-skills 能力与覆盖范围

[`miuix`](skills/miuix/SKILL.md) 是面向 AI 编程助手的 [Miuix](https://github.com/compose-miuix-ui/miuix) 开发技能。可以从设置页模板开始，也可以接入已有 Compose 应用，迁移界面、定位显示和交互问题，或审查一组改动。安装方式见 [README](README.md)。

## 1. 可以用它做什么

| 任务     | 技能提供的帮助                                                                   |
| -------- | -------------------------------------------------------------------------------- |
| 新建页面 | 选择平台、样式和布局，生成设置页 Kotlin 源码及 Gradle Kotlin DSL 依赖片段        |
| 迁移界面 | 对照现有主题、组件和导航，替换界面实现，保留业务数据、资源、回调与无障碍语义     |
| 扩展功能 | 按需接入玻璃弹层、搜索、分组列表、主从双栏、详情导航和桌面窗口                   |
| 排查问题 | 从用户操作追踪到状态、布局、背景采样和绘制，定位重影、细线、遮挡、焦点或状态丢失 |
| 审查代码 | 以工程实际解析的版本为准，列出触发条件、源码位置、用户影响、修改建议和验证方法   |

**生成器直接提供设置页和可选的桌面入口。** 主从双栏、多栈导航、搜索和运行时样式切换等功能由编程助手根据目标应用的页面结构与业务需求接入。

## 2. 平台与工程接入

| 平台                        | 覆盖内容                                                                         |
| --------------------------- | -------------------------------------------------------------------------------- |
| Android Jetpack Compose     | Android 依赖、Activity、混合 View 宿主、边到边布局、系统返回、输入法和低版本回退 |
| Compose Multiplatform       | `commonMain` 共享界面、平台源集、资源与存储边界、跨模块公开类型和依赖            |
| Desktop JVM                 | 纯 JVM 或 KMP 桌面目标、原生窗口、键盘操作、可变窗口尺寸                         |
| iOS、macOS Native、JS、Wasm | 指导核对 KMP 发布目标、依赖变体和平台能力；实际接入以目标工程编译结果为准        |

模板基于 Miuix `0.9.5-rc06`。这一版 Android AAR 要求编译 SDK 至少为 37.2。普通模块从 API 24 起，Blur 声明的最低版本为 API 33。应用覆盖 API 24–32 时，先确认清单合并策略、运行时能力和实色回退。名称弹窗还需要能分发 NavigationEvent 的宿主。

[工程接入指南](skills/miuix/references/setup.md)区分编译 SDK、最低系统版本、构建工具链和运行时能力。使用 `miuix-nav` 的 JVM 内联 API 时，还需[对齐 JVM 21 字节码目标](skills/miuix/references/optional.md#nav)。

## 3. HyperOS 3 与 HyperOS 4 组件选型

两代样式共用 `MiuixTheme`。**设置行按交互选，弹层按材质选。** 开关、滑杆、复选、单选和跳转优先用 `miuix-preference`。OS4 的对话框、底部面板、下拉和菜单先查目标版本的 Glass 实现，只组合缺少的部分。

| 场景             | OS3                                                 | OS4                                                                |
| ---------------- | --------------------------------------------------- | ------------------------------------------------------------------ |
| 页面与正文分组   | `Scaffold`、`SmallTitle`、`Card`                    | 同左，玻璃表面内的分组用 `GlassCard`                               |
| 顶栏与操作       | `TopAppBar`、`IconButton`                           | `GlassTopAppBar`、`GlassIconButton`                                |
| 底部导航         | `NavigationBar` 或 `FloatingNavigationBar`          | `GlassNavigationBar`                                               |
| 宽屏导航         | `NavigationRail`                                    | `GlassNavigationRail`                                              |
| 分类与悬浮操作   | `TabRow`、`FloatingActionButton`、`FloatingToolbar` | `GlassTabRow`、`GlassFloatingActionButton`、`GlassFloatingToolbar` |
| 下拉选择         | `OverlayDropdownPreference`                         | `GlassDropdownPreference`                                          |
| 菜单与子菜单     | `OverlayDropdownMenu` 等                            | `GlassIconDropdownMenu`、`GlassPopup`、`GlassSecondaryPopup` 等    |
| 对话框与底部面板 | `OverlayDialog`、`OverlayBottomSheet`               | `GlassDialog`、`GlassBottomSheet`                                  |
| 弹窗输入与操作   | `TextField`、`TextButton`                           | `GlassTextField`、`GlassDialogButton`                              |
| 搜索             | `SearchBar`                                         | `GlassSearchOverlay`                                               |

例如，短文本单选可直接用玻璃下拉。选项需要逐条说明时，可以让 `ArrowPreference` 打开 `GlassDialog`，里面继续用现成的单选行。运行时切换样式时，两套界面共用选中项、导航栈、列表位置和输入草稿。详见[组件对照](skills/miuix/references/surfaces.md)。

## 4. 背景模糊与玻璃采样

[OS3 模糊指南](skills/miuix/references/blur.md)覆盖顶栏、贴底栏、悬浮胶囊和自定义栏。普通顶底栏可共用正文录制，悬浮底栏只模糊胶囊区域。栏位显示条件和模糊偏好共同决定何时录制与绘制。

[OS4 采样指南](skills/miuix/references/surfaces.md#sampling)按控件所在层次选择背景：

| 采样源       | 录入内容             | 使用方                     |
| ------------ | -------------------- | -------------------------- |
| `bars`       | 铺满窗格的不透明正文 | 顶栏、底栏、悬浮操作按钮   |
| `behindRail` | 正文、顶栏和页面转场 | 悬浮侧栏                   |
| `page`       | 含可见栏位的完整页面 | 弹窗、底部面板、下拉与菜单 |

每层只录入控件下方的内容。正文负责填底，外层复用已有背景。菜单翻转或移动时，采样源需要覆盖整个弹出区域；二级菜单还要考虑一级菜单。弹层退场结束后再释放它依赖的采样源。

用户关闭模糊或设备能力受限时，保留控件和操作，按组件切换到[回退材质](skills/miuix/references/surfaces.md#fallback)。排查纯色、重影和残留模糊时，重点检查采样范围、录制顺序、继承的背景源和渐进模糊开关。

## 5. 主题与个性化

- **明暗与动态色**：普通和 Monet 各提供跟随系统、浅色、深色三种模式。可接入系统调色板或自定义种子色，根据调色板风格显示生效的 2021、2025 或 2026 色彩规范。
- **平滑圆角**：通过 `LocalSquircleEnabled` 统一管理普通表面、背景、边框与裁切。自绘路径、缓存的 Painter 和玻璃轮廓分别按生效值处理。
- **偏好与能力**：平滑圆角和模糊独立保存。设备能力受限时显示实际状态和原因，能力恢复后沿用用户选择。多个 Activity 和窗口共享应用偏好。

详见[主题与圆角](skills/miuix/references/setup.md#corners)及[模糊偏好](skills/miuix/references/setup.md#blur)。

## 6. 自适应布局与安全区

`compact` 始终使用底栏和可折叠大标题。`adaptive` 根据安全区、可用宽度和宽高比，在窄屏用底栏和可折叠大标题，在宽屏用侧栏和固定顶栏。同一断点区间内保留用户手动展开或收起侧栏的选择。

[布局指南](skills/miuix/references/layout.md)把换栏、正文限宽、主从分栏作为三个独立判断。例如，平板上的设置表单可以居中限宽，文件浏览器则可以把剩余空间分给目录和详情。

- 手机横屏、平板、折叠设备与桌面窗口：处理显示缺口、铰链遮挡、窗口缩放、RTL、大字体和长译文。
- 安全区：区分系统栏、桌面标题栏、输入法和父级已消费的边距；嵌套 `Scaffold` 按遮挡关系合并边距。
- [顶栏与正文](skills/miuix/references/layout.md#top-bar)：按页保留列表位置和顶栏滚动状态。详情页按 OS3、OS4 选择[返回按钮](skills/miuix/references/optional.md#back)。
- [越界回弹](skills/miuix/references/layout.md#overscroll)：正文与顶栏同步纵向回弹。横向标签栏、搜索结果和弹窗各自处理滚动。

## 7. 设置行与分组列表

| 需求           | 推荐组件与行为                                                               |
| -------------- | ---------------------------------------------------------------------------- |
| 只读信息与跳转 | `BasicComponent` 展示信息，`ArrowPreference` 打开页面或弹层                  |
| 开关与复选     | `SwitchPreference` 支持整行点击和滑块拖动，`CheckboxPreference` 管理独立选项 |
| 互斥单选       | `RadioButtonPreference` 配合单选组语义，共用一个选中 ID                      |
| 单值与区间     | `SliderPreference`、`RangeSliderPreference`，按需提供精确输入                |
| 动态选项       | 用同一份可见列表处理显示和回调，保存稳定 ID，处理空列表、失效选项和从属设置  |

[滑杆指南](skills/miuix/references/surfaces.md#scale)区分连续调节、等距步进和关键点磁吸。拖动、点击轨道和辅助功能调值都可能结束一次编辑，拖动取消时也可能触发完成回调。需要明确确认的设置先更新草稿，再由确认按钮提交。

[分组指南](skills/miuix/references/groups.md)覆盖 `SmallTitle` 对齐、整张卡片和逐行惰性组合。动态列表使用稳定键和 `contentType`，按位置处理首尾圆角。滚动时出现细线，可检查同色、不透明的内部直边接缝是否需要补色。

## 8. 弹层、输入与无障碍

[弹层指南](skills/miuix/references/surfaces.md#dialogs)覆盖从打开、编辑到退场的操作路径：

- 打开时聚焦输入框或已选项，隔离底页焦点和读屏语义。
- Tab 与 Shift+Tab 在可用控件间循环，跳过禁用按钮。Enter 激活按钮，Escape 关闭弹窗。
- 输入法弹出、窗口较矮或文字较长时，让内容和操作区都能滚动到达。
- 重建时恢复草稿；取消、遮罩和返回共用放弃逻辑。保存时校验输入并防止重复提交。
- 系统返回先处理输入法和最上层弹层。退场期间保护底页，关闭后将焦点交还入口。

## 9. 导航、搜索与状态恢复

**[导航](skills/miuix/references/optional.md#nav)**：支持沿用现有导航，或接入 `miuix-nav` 的类型安全路由、详情栈和序列化恢复。覆盖动态标签、快捷方式与深链、预测返回、内容区滑动和嵌套栈。路由保存键要区分同页多实例及仍在退场的页面。

**[转场圆角](skills/miuix/references/optional.md#nav-corners)**：全屏单栏跟随屏幕圆角，小窗、分屏和多栏内的独立导航窗格用直角。切换布局时沿用原导航控制器。

**[搜索](skills/miuix/references/surfaces.md#search)**：根据查询由谁持有、何时清空、焦点如何恢复来选择普通搜索或玻璃搜索。覆盖搜索转场、快速重开、键盘避让、结果回顶，以及初始、加载、无匹配、错误和结果状态。

**[状态保存](skills/miuix/references/setup.md#state)**：按状态需要保留多久选择持有者。

| 状态                     | 保存方式                                                       |
| ------------------------ | -------------------------------------------------------------- |
| 应用偏好                 | 应用的设置仓库，供各窗口共享                                   |
| 拖动预览等临时状态       | `remember`                                                     |
| 当前标签与弹窗可见性     | `rememberSaveable`                                             |
| 输入草稿                 | 页面层的 `rememberTextFieldState`                              |
| 独立标签的页面和导航历史 | 每个标签持有独立栈，用稳定标签 ID 隔离整个导航宿主的可恢复状态 |

## 10. 桌面窗口与符号图标

- [miuix-window](skills/miuix/references/optional.md#window)：接入 `MiuixWindow`、标题栏和拖动区域，处理最大化、全屏、系统装饰回退和原生背景材质。独立 `MiuixDialogWindow` 与父窗口共享主题，各自承载菜单、弹窗和采样源。
- [miuix-icons-symbol](skills/miuix/references/optional.md#symbols)：底栏和侧栏的导航项优先用填充图标，其他位置优先用描边图标。按目标版本核对[同组图标的风格](skills/miuix/references/optional.md#icon-style)、字重、明暗主题、RTL 镜像和本地化操作名称。

## 11. 源码生成与独立示例

[生成器](skills/miuix/scripts/starter.py)使用 Python 3.9+ 标准库。它将源码写入新目录，在终端打印依赖片段。按[接入指南](skills/miuix/references/setup.md)合入已有 Compose 工程，接上应用的偏好存储和本地化资源。

| 参数           | 选择                                                                             |
| -------------- | -------------------------------------------------------------------------------- |
| `--platform`   | `android`、`kmp` 或 `jvm`，决定源码目录和依赖坐标                                |
| `--theme`      | `os3` 或 `os4`，每次生成一套样式                                                 |
| `--layout`     | `compact` 固定底栏，`adaptive` 自动换栏                                          |
| `--package`    | 点分隔的 Kotlin 包名，例如 `demo.settings`                                       |
| `--out`        | 存放生成结果的新目录，已有目录保留原样                                           |
| `--window`     | 可选，为 JVM 或含 Desktop JVM 的 KMP 工程生成窗口入口                            |
| `--jvm-target` | 仅用于 KMP 的 `--window`。默认 `desktop` 对应 `jvm("desktop")`；`jvm()` 传 `jvm` |

生成的设置页包含资料与设置两个标签、名称编辑、六种配色模式、独立的圆角和模糊开关，以及焦点协调和页面状态恢复。以下示例按需复制到目标包：

| Kotlin 示例                                                           | 用途                             |
| --------------------------------------------------------------------- | -------------------------------- |
| [FloatingTabs.kt](skills/miuix/assets/examples/FloatingTabs.kt)       | OS3 悬浮底栏与胶囊模糊           |
| [GlassNavigation.kt](skills/miuix/assets/examples/GlassNavigation.kt) | OS4 详情返回按钮与横向回弹标签栏 |
| [GroupedSettings.kt](skills/miuix/assets/examples/GroupedSettings.kt) | 已缩进表单分组、惰性列表拼接补色 |
| [MergeEdges.kt](skills/miuix/assets/examples/MergeEdges.kt)           | 合并同一原点的嵌套布局边距       |
| [NavigationIcons.kt](skills/miuix/assets/examples/NavigationIcons.kt) | OS3 返回按钮与导航图标           |
| [NotesHost.kt](skills/miuix/assets/examples/NotesHost.kt)             | 详情导航、返回与转场圆角         |
| [ScalePreference.kt](skills/miuix/assets/examples/ScalePreference.kt) | 百分比滑杆、精确输入和范围校验   |
| [SyncPolicy.kt](skills/miuix/assets/examples/SyncPolicy.kt)           | 带说明的玻璃单选弹窗             |

## 12. 代码审查与验证范围

[审查清单](skills/miuix/references/verify.md)优先核对目标工程实际解析的制品，再查对应标签或提交。Miuix 官方示例、Mishka、LSPosed 和 KernelSU Manager 用于对照应用实践。审查时区分库的约束、产品需求和模板默认值，分别标记静态判断与运行时复现。

`0.9.5-rc06` 模板的验证范围：

| 检查       | 已覆盖场景                                                                                      |
| ---------- | ----------------------------------------------------------------------------------------------- |
| 安装与生成 | 离线安装内容比对、Markdown 链接和表格、28 组合法生成组合、15 组异常输入、已有输出保护           |
| 编译       | OS3、OS4 分别在 Android 和 Desktop 编译；Android OS4 示例应用完成 AAR 检查、清单合并和 APK 构建 |
| Desktop    | 两套样式的顶栏折叠、布局断点、分组对齐、纵向回弹、弹窗键盘操作和着色器回退；OS4 返回按钮与标签栏横向回弹 |
| Android    | API 29、37 模拟器上的 OS4 设置页，覆盖能力回退、输入、取消、保存、连续返回、重开和下拉菜单      |

实体 Android 设备、桌面原生多窗口以及 iOS、macOS Native、JS、Wasm 的实际运行仍需在目标环境验证。绘制优化以减少重复填色为目标，性能收益需单独测量。

<a id="checks"></a>

### 在本地复验

在仓库根目录运行 `python3 tests/check.py`，离线检查文档和生成器。要验证界面，准备 JDK 21、Android SDK 37.2 和 Gradle 9.9.4，选择一个新目录并使用已有的 Gradle Wrapper：

```sh
python3 tests/prepare.py /tmp/miuix-checks
/path/to/gradlew -p /tmp/miuix-checks :os3:desktopTest :os4:desktopTest :android:assembleDebug
```

桌面测试模拟触摸拖动，检查按住时的位移和松手后的复位。将生成的 Android 示例应用安装到模拟器后，按[验收清单](skills/miuix/references/verify.md)验证系统返回、触摸手势和低版本回退。

## 13. 仓库结构

| 位置                       | 内容                                                                                                                                                                                                                                                               |
| -------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `skills/miuix/SKILL.md`    | 技能入口、选型规则与专题索引                                                                                                                                                                                                                                       |
| `skills/miuix/references/` | 工程接入、布局、组件、模糊、分组、可选模块与验收指南                                                                                                                                                                                                               |
| `skills/miuix/assets/`     | [共享页面](skills/miuix/assets/Settings.kt)、[弹窗焦点](skills/miuix/assets/DialogFocus.kt)、[OS3](skills/miuix/assets/os3/SettingsShell.kt)、[OS4](skills/miuix/assets/os4/SettingsShell.kt)、[桌面窗口](skills/miuix/assets/desktop/SettingsWindow.kt)和专题示例 |
| `skills/miuix/scripts/`    | 设置页源码生成器                                                                                                                                                                                                                                                   |
| `tests/`                   | 离线检查、测试工程生成和 Desktop Compose 回归测试，位于技能安装包外                                                                                                                                                                                                |

## 14. 提需求示例

> 用 $miuix 将现有 Material 3 设置页迁移到 HyperOS 4 风格，保留偏好存储、导航和业务回调。

> 用 $miuix 给 OS3 顶栏和底栏增加模糊，提供独立的模糊与平滑圆角开关。

> 用 $miuix 给文件浏览器做自适应布局。手机用底栏，宽屏用侧栏，空间足够时并排显示目录和详情。

> 用 $miuix 排查拼接卡片滚过顶栏时的黑线，以及二级菜单展开后的背景重影。

> 用 $miuix 审查设置页的组件选型、弹窗返回和状态恢复，列出触发条件与验证步骤。

> 用 $miuix 生成 Android 与 Desktop 共用的 OS4 设置页，桌面用 miuix-window，窄屏和宽屏共用选中项。
