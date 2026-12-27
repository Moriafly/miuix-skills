# 接入工程与全局主题

## 选择源码目录和依赖

检查 UI 模块、`settings.gradle.kts` 和版本目录。Miuix 坐标为 `top.yukonga.miuix.kmp:<模块>:<版本>`，各模块使用同一版本。沿用项目的 Compose 编译器和运行时，确认仓库包含 `google()` 和 `mavenCentral()`。

模板基于 `0.9.5-rc06`。上游使用 Kotlin 2.5.0、Compose Multiplatform 1.13.0、JDK 21。已有项目按[实际解析版本](verify.md)适配。含 Android 目标时先查[编译 SDK 与宿主](#android)。

| 工程 | 源码目录 | 依赖写在哪里 | 模块示例 |
| --- | --- | --- | --- |
| 纯 Android | `src/main/kotlin` 或 `src/main/java` | 模块 `dependencies` | `miuix-ui-android` |
| KMP 共享 UI | `src/commonMain/kotlin` | `commonMain.dependencies` | `miuix-ui` |
| KMP 的 JVM 窗口 | `src/desktopMain/kotlin` 或 `src/jvmMain/kotlin` | 对应 JVM 源集 | `miuix-window` |
| 纯 JVM Desktop | `src/main/kotlin` | 模块 `dependencies` | `miuix-ui-desktop`、`miuix-window-desktop` |

下文使用模块基础名。KMP 直接使用基础名，纯 Android 加 `-android`，纯 JVM 加 `-desktop`。

- 两代都用 `miuix-ui`，它已包含 `miuix-core` 和 `miuix-squircle`。模板导航图标另需 `miuix-icons-symbol`。已有 `ImageVector` 可替换 `rememberTabIcons` 并移除这项直接依赖。
- 两套模板都直接依赖 `miuix-preference` 和 `androidx.navigationevent:navigationevent-compose:1.2.0`。前者提供设置行，后者供 [DialogFocus](../assets/DialogFocus.kt) 在弹窗退场时接管返回。
- 纯 OS3 用普通组件，栏位模糊另加 `miuix-blur`（含 `miuix-material`）。仅用实色时可一起移除 Blur 依赖、录制、绘制和开关代码。
- OS4 加 `miuix-glass`，rc06 已包含 Blur、Material 和 UI，Preference 仍需单独声明。关闭模糊时保留 Glass 组件。双样式应用合并两套依赖。
- [导航和窗口](optional.md)按需添加。KMP 共享代码用共享资源；Activity、文件选择、AWT 和存储由平台层提供。iOS、macOS Native、JS、Wasm 先核实发布目标和 Kotlin Archive 支持，交给 Gradle 从基础坐标解析平台变体。

## 生成与手动接入

在目标工程根目录调用已安装的[生成器](../scripts/starter.py)。`--out` 指向尚未创建的目录。以下命令使用项目级 `.agents` 安装路径：

```sh
python3 .agents/skills/miuix/scripts/starter.py --platform android --theme os3 --layout adaptive --package app.example.settings --out generated-settings
```

脚本将源码写入新目录的 `src/`，在终端打印 Gradle Kotlin DSL。

- **平台和样式**：`--platform android|kmp|jvm`，`--theme os3|os4`。`--layout compact` 固定底栏，`adaptive` 按可用宽度换栏。
- **包名**：`--package` 用点分隔，每段以英文字母开头，后接字母、数字或下划线。避开 Kotlin 硬关键字和 `kotlin` 根包。KMP、JVM 还要避开 `java` 根包。
- **窗口**：`--window` 生成 [Desktop 入口](../assets/desktop/SettingsWindow.kt)。KMP 的 `--jvm-target` 接收目标名：默认 `desktop` 对应 `jvm("desktop")`，`jvm()` 传 `jvm`，`jvm("workstation")` 传 `workstation`。
- **单模块**：合入已有 Compose 模块。KMP 片段放在目标声明之后，窗口依赖只放在对应 JVM 源集。
- **多模块**：共享模块接收 `commonMain` 源码和依赖。`Settings.mode` 公开 `ColorSchemeMode`，用 `api` 导出 `miuix-ui`。桌面启动模块依赖共享模块，接收 `SettingsWindow.kt`、[窗口依赖](optional.md#window)和 Desktop 运行时。纯 JVM 启动模块用 `src/main/kotlin` 和 `miuix-window-desktop`。仅供模块内部使用的依赖用 `implementation`。

手动接入时，将 [Settings.kt](../assets/Settings.kt)、[DialogFocus.kt](../assets/DialogFocus.kt) 与一份样式实现（[OS3](../assets/os3/SettingsShell.kt) 或 [OS4](../assets/os4/SettingsShell.kt)）放进同一个包。`AdaptiveLayout` 控制自动换栏。[运行时切换样式](surfaces.md)由外层共享状态。专题示例独立复制，统一改为目标包名。

在 Android `setContent` 或已有 Compose 宿主内调用 `SettingsApp`。下面是放在同包中的内存演示，便于先确认能运行：

```kotlin
import androidx.compose.runtime.*

@Composable
fun SettingsDemo() {
    var value by remember { mutableStateOf(Settings()) }
    SettingsApp(value, onChange = { value = it })
}
```

已有根主题时，把 `SettingsTheme` 的配置合入根，页面调用 `SettingsScreen(value, onChange)`。接入应用时替换示例数据，字符串迁入本地化资源。单页可直接复用所需内容。

<a id="state"></a>
## 按保存周期分配状态

| 状态 | 持有者与恢复方式 |
| --- | --- |
| 产品偏好 | 设置仓库持久化稳定 ID 和用户选择。应用重启后恢复，各窗口共用。 |
| 演示参数 | 如材质预览、独立栏位样式，由示例页用 `remember` 持有，重新进入可恢复演示默认值。 |
| 临时交互 | 拖动预览用 `remember`。需要跨重建保留的弹窗可见性和输入草稿放在页面层，用 `rememberSaveable` 和 `rememberTextFieldState` 恢复。确认后才写入仓库。 |

仓库保留用户选择，界面显示当前设备和样式下的生效值。选项受限时说明原因，条件恢复后沿用原选择。

<a id="android"></a>
## Android 编译与宿主

rc06 的 Android AAR 要求 **编译 SDK 至少为 37.2**，纯 Android 和 KMP 的 Android 目标都适用。上游使用 AGP 9.5.3，在模块的 `android { … }` 中指定次版本：

```kotlin
compileSdk {
    version = release(37) { minorApiLevel = 2 }
}
```

`targetSdk` 按应用发布计划设置。`minSdk` 决定可安装的系统版本，普通模块从 API 24 起，Blur 从 API 33 起。清单豁免只影响 `minSdk` 合并。

**返回宿主**：即使只用设置模板，打开名称弹窗也会注册 `NavigationBackHandler`。上游用 `androidx.activity:activity-compose:1.13.0` 的 `ComponentActivity` 提供 `NavigationEventDispatcherOwner`。混合 View 或自定义宿主先确认 `LocalNavigationEventDispatcherOwner.current` 可用，再实测弹窗打开、系统返回和重开。

**窗口**：用 `enableEdgeToEdge()` 和 `setContent`，系统栏图标明暗跟随主题。有输入框时检查 `android:windowSoftInputMode="adjustResize"`。独立页面铺满窗口，嵌入页面按[剩余安全区](layout.md#insets)布局。

主 Activity 和独立 Activity 共用主题、圆角和模糊偏好，各自管理窗口边距、焦点和采样源。重建时先恢复页面与草稿，区分[启动 Intent 和新 Intent](optional.md#tabs)。切换语言若需暂时拦截输入，将标记限定在即将退出的 Activity 实例。

**混合 View 宿主**：rc06 的 `MiuixTheme` 在 API 30+ 默认启用挖孔修正。它会给 `LocalView` 的父 View（否则根 View）设置 Insets 监听器和动画回调，最后一个使用者退出时清空回调。若同一 View 已由宿主管理这两项，在主题外提供 `LocalDisplayCutoutFixEnabled provides false`（`.theme` 包），由宿主统一处理，并验证横屏缺口与 IME 动画。其他情况保留默认修正。

### API 24–32 兼容

检查最终依赖中的 Blur，包括 OS3 直接引入、OS4 通过 Glass 引入和 KMP 共享模块带入的版本。若应用覆盖 API 24–32 且使用 rc06 Blur，先为每个入口提供能力判断和实色回退，再按项目策略合入以下豁免。保留已有 `tools:overrideLibrary` 项。需要其他兼容方案时，先确认依赖选择和最低系统版本。

```xml
<manifest xmlns:tools="http://schemas.android.com/tools">
    <uses-sdk tools:overrideLibrary="top.yukonga.miuix.kmp.blur" />
</manifest>
```

运行时用 `top.yukonga.miuix.kmp.material.isRuntimeShaderSupported()` 判断能力。Android 从 API 33 支持运行时着色器，`isRenderEffectSupported()` 对应的是 API 31 起的另一项能力。

<a id="blur"></a>
## 模糊偏好与实际效果

- **生效条件**：`blurActive = value.blurEnabled && isRuntimeShaderSupported()`。圆角单独计算。模板在 API 24–32 将两项显示为关闭并禁用，保留各自偏好。
- **自定义栏**：先按当前组件库和布局确认栏是否显示，再用同一条件控制[专用录制、绘制与回退](blur.md#custom)。例如 `sampleBar = showFloatingBar && blurActive`。顶底栏共用源时，按仍在采样的栏决定是否保留录制。
- **关闭模糊**：恢复实色背景，保留控件、选中项和交互。OS4 按[各组件的采样规则](surfaces.md#fallback)回退。

<a id="corners"></a>
## 主题和圆角

根主题以配色参数为键，用 `remember` 持有 `ThemeController`。普通模式为 `System`、`Light`、`Dark`，动态色为 `MonetSystem`、`MonetLight`、`MonetDark`。切换动态色时保留明暗选择。页面从 `MiuixTheme` 读取 `colorScheme` 和 `textStyles`。

### Monet：显示生效的色彩规范（rc06）

`keyColor` 为空时走平台配色：Android 12+ 取系统调色板，较早的 Android 和 Skiko 使用内置种子色 `0xFF6750A4`。此时可收起种子色专用的风格和规范选项。显式传入 `keyColor` 时，按调色板风格提供选项：

| `ThemePaletteStyle` | 规范选择器 |
| --- | --- |
| `TonalSpot`、`Neutral`、`Vibrant`、`Expressive` | 可选 `Spec2021` 或 `Spec2025` |
| `Cmf` | 固定显示 2026，由库自动采用 |
| 其余风格，如 `Rainbow` | 固定显示 2021 |

固定规范时禁用选择器，保留原偏好。例如先选 `Spec2025`，切到 `Rainbow` 显示 2021，切回 `TonalSpot` 恢复 2025。

### 平滑圆角

`smoothCorners` 和 `blurEnabled` 分别持久化，缺键时均为 `true`。在每个 Compose 根用 `CompositionLocalProvider(LocalSquircleEnabled provides value.smoothCorners)` 覆盖主题、导航和弹层。`isSquircleEnabled()` 返回结合平台能力的生效值。

关闭平滑圆角时，保持半径，改用普通圆弧。按绘制方式接入：

- **普通表面**：用 `.squircle` 包的 `squircleBackground`、`squircleClip`、`squircleSurface`（背景与涟漪一起裁）和同半径的 `squircleBorder`。用 start/end 支持 RTL。
- **自绘路径**：在组合中读取 `isSquircleEnabled()`，显式传给 `Path.addSquircleRect` 的 `squircleEnabled`。缓存路径或 Painter 时包含生效值和尺寸。
- **玻璃轮廓**：rc06 的 `GlassShape` 单独使用 `smoothing`。自定义形状时，按生效值传 `1f`（平滑）或 `0f`（普通圆弧），并将其纳入缓存键。该参数只影响玻璃渲染，`Modifier.clip` 仍用普通圆弧。`GlassDialog` 等组件内部固定的轮廓由库控制，保留原有裁切。
