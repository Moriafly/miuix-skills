---
name: miuix
description: >-
  用 Miuix（top.yukonga.miuix.kmp）开发、迁移或审查 Android Jetpack Compose、Compose Multiplatform 和 Desktop JVM 界面。适用于 HyperOS 3/4、OS3/OS4、miuix-blur、miuix-glass、折叠顶栏、返回按钮、越界回弹、Preference、SmallTitle、宽屏侧栏与双栏、insets、弹层、平滑圆角、拼接卡片细线、miuix-nav、miuix-icons-symbol 和 miuix-window。Use for Miuix UI, adaptive layouts, blur and glass. 仅在项目已使用 Miuix 或任务明确选用 Miuix 时启用。
---

# Miuix 应用开发

先检查目标模块的构建文件、版本目录、主题、导航和相似页面。按工程实际解析的 Miuix 版本调整模板，依赖升级单独评估。改已有应用时，保留数据、资源、回调、返回逻辑和无障碍语义。

## 先判断，再按需阅读

| 判断项 | 选择与参考 |
| --- | --- |
| 平台 | 按 UI 所在模块和源集选择[依赖坐标与宿主](references/setup.md)。区分纯 Android、KMP 和纯 JVM；含 Android 目标的 KMP 模块仍按 KMP 接入。 |
| 布局 | 结合[可用宽度与内容](references/layout.md)，分别决定是否换侧栏、限制正文宽度或拆成主从双栏。 |
| 样式 | 按产品设计选择 [OS3 或 OS4](references/surfaces.md)。Android 版本、明暗模式和着色器能力与样式选择相互独立。 |
| 模糊 | 两种样式共用[偏好与能力判断](references/setup.md#blur)。OS3 用[普通栏模糊](references/blur.md)，OS4 用[玻璃组件的采样与回退](references/surfaces.md#sampling)。 |

已有项目沿用现有方案。新项目只问影响实现的待定项。用户授权自行决定时，手机默认纯 Android 和底栏，桌面或多端默认自适应布局；样式默认 OS3。说明所选方案。

- **新页面**：按[接入指南](references/setup.md)使用[生成器](scripts/starter.py)，或将 [Settings](assets/Settings.kt)、[DialogFocus](assets/DialogFocus.kt) 与 [OS3](assets/os3/SettingsShell.kt) 或 [OS4](assets/os4/SettingsShell.kt) 配对。Android 先核对[编译 SDK 和返回宿主](references/setup.md#android)。
- **局部改动**：沿用页面结构和[状态保存周期](references/setup.md#state)。按需查[设置行与单选](references/surfaces.md#rows)、[滑杆](references/surfaces.md#scale)、[弹窗与焦点](references/surfaces.md#dialogs)、[搜索](references/surfaces.md#search)或[分组与拼接补色](references/groups.md)。各专题链接到可复制的 Kotlin 示例。
- **审查**：沿实际操作路径核对[版本与验收项](references/verify.md)，区分 API 约束、产品要求和模板默认值。先确认产品切换的是组件库（Miuix / Material）、整套样式（OS3 / OS4），还是单个栏的外观。
- **可选模块**：按任务读[导航与恢复](references/optional.md#nav)、[符号图标](references/optional.md#symbols)或 [JVM 窗口](references/optional.md#window)。

## 实现要点

1. **设置行与弹层分开选**：两代的开关、滑杆、复选、单选和跳转行都优先用 `miuix-preference`。纯 OS3 用普通组件。OS4 的 Dialog、BottomSheet、Dropdown 等采样表面先查目标版本的 Glass 实现，有对应组件就直接用，只组装缺失的部分。
2. **主题**：各窗口的 `MiuixTheme` 和 `LocalSquircleEnabled` 共用应用偏好。平滑圆角与模糊独立，默认均开启。有主题设置时提供持久化的全局开关。界面显示[实际生效值](references/setup.md#corners)。
3. **布局与采样**：用 Miuix `Scaffold`，安全区只扣一次。背景和录制层铺满窗格，采样范围排除控件自身。仅对同色、不透明的内部直边接缝补色。
4. **顶栏与返回**：普通竖屏默认展开大标题，上滑收起，回到顶部继续下拉展开。[自适应布局](references/layout.md#top-bar)在宽屏固定紧凑标题。OS4 [返回按钮](references/optional.md#back)用 `GlassIconButton`，内放 `28.dp` 的 `ChevronBackward`。
5. **分组标题**：[SmallTitle](references/groups.md#small-title) 放在卡外、组前。默认水平缩进共 `28.dp`，含父级缩进；上下各 `8.dp`。组间距加在整组之间。
6. **越界回弹**：按滚动方向接入 [Miuix 回弹](references/layout.md#overscroll)，关闭该滚动区的 Compose 默认效果。正文与顶栏联动时，先 `overScrollVertical` 再 `nestedScroll`，把回弹位移赋给 `overscrollOffset`。
7. **图标风格**：底栏和侧栏的导航项优先用填充图标，其他位置优先用描边图标。同组保持[风格一致](references/optional.md#icon-style)。例如“设置”在底栏用 `AppSettings`，在顶栏用 `Settings`。
8. **[导航转场圆角](references/optional.md#nav-corners)**：全屏单窗格的 `NavDisplay` 用 `rememberNavSystemCornerRadius()` 读取屏幕圆角。小窗、分屏和多栏内的独立窗格用 `0.dp`，各窗格用 `clipToBounds()` 限制转场范围。

改动代码后按[版本与验收清单](references/verify.md)编译受影响目标、操作改动路径，区分已验证行为和未覆盖的平台。
