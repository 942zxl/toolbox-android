# 工具箱 (Toolbox)

[![Android CI](https://github.com/942zxl/toolbox-android/actions/workflows/android.yml/badge.svg)](https://github.com/942zxl/toolbox-android/actions/workflows/android.yml)
[![License](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
[![Release](https://img.shields.io/github/v/release/942zxl/toolbox-android)](https://github.com/942zxl/toolbox-android/releases/latest)

Android 原生万能工具箱，Kotlin + Jetpack Compose（Material 3）。采用「工具注册表」架构：新增一个工具只需要新建一个包，并在注册表和路由里各加一行。

设计上参考了 GitHub 上的开源工具箱项目（如 [T8RIN/ImageToolbox](https://github.com/T8RIN/ImageToolbox)、[akash705/Toolbox-Android](https://github.com/akash705/Toolbox-Android)）：中小规模工具箱保持单 module、注册表驱动、类型安全 Navigation Compose 路由，不需要 DI 框架或多 module。

## 现有工具

| 工具 | 说明 |
|---|---|
| 单位换算 | 长度、重量、温度、面积、体积、数据存储，6 类完全离线；记住上次的类别和单位 |
| 计算器 | 表达式计算：四则运算、括号、小数、百分号、负号，实时出结果；科学函数 √、x²、x^y、sin/cos/tan、ln/log、π/e、n!，DEG/RAD 可切换并记住 |
| 计时器 | 秒表（暂停/继续、计次）与多倒计时：可新建多个带标签的倒计时并行运行，各自开始/暂停、重置、删除、运行中 +1 分钟，长按拖动排序；结束用闹钟音频流响铃，静音/振动模式下也响，无需通知权限 |
| 闹钟 | 多个闹钟，支持仅一次、每周重复、指定日期；重复闹钟可跳过下一次；响铃用闹钟音频流并振动，静音/振动模式下也响，锁屏全屏弹出响铃页，通知栏可关闭或贪睡 10 分钟，5 分钟无人处理自动停止；重启、改时间/时区后自动重排；可选系统闹钟铃声 |
| 二维码 | 生成（输入文本/链接）与扫描（CameraX + ML Kit 离线识别），可复制结果或打开链接 |
| 日月 | 日出日落、民用/航海/天文晨昏、月出月落、月相与此刻日月高度角/方位角，并显示日出/日落/月出/月落方向（八方位 + 方位角）；内置常见城市或手动经纬度，完全离线 |
| 设置 | 主题：跟随系统 / 浅色 / 深色 |

界面文案中文为默认语言，英文在 `values-en/`。

## 截图

| 首页 | 计时器 | 日月 | 二维码生成 | 扫码结果 |
|---|---|---|---|---|
| ![首页](docs/screenshots/home.png) | ![计时器](docs/screenshots/timer.png) | ![日月](docs/screenshots/astronomy.png) | ![二维码生成](docs/screenshots/qr-generated.png) | ![扫码结果](docs/screenshots/scan-result.png) |

截图来自真机（vivo V2361A，Android 16）。

## 技术栈

- Kotlin、Jetpack Compose、Material 3（动态取色）
- Navigation Compose（`@Serializable` 类型安全路由）
- Jetpack DataStore（仅存少量偏好：主题模式、单位换算上次选择）
- CameraX + ML Kit Barcode Scanning（bundled 离线版）负责扫码；ZXing core（Apache-2.0）负责生成二维码
- 权限：`CAMERA`，以及闹钟所需的本地权限（`POST_NOTIFICATIONS`、`SCHEDULE_EXACT_ALARM`、`USE_FULL_SCREEN_INTENT`、`RECEIVE_BOOT_COMPLETED`、`VIBRATE`、`WAKE_LOCK`、`FOREGROUND_SERVICE`、`FOREGROUND_SERVICE_MEDIA_PLAYBACK`）；无 `INTERNET` 权限

## 项目结构

```
app/src/main/java/com/toolbox/app/
  MainActivity.kt / ToolboxApp.kt   入口：主题 + NavHost
  data/UserPreferences.kt           DataStore 偏好读写
  tools/ToolDescriptor.kt           工具描述数据类
  tools/ToolRegistry.kt             工具注册表（首页从这里渲染）
  ui/home/HomeScreen.kt             首页：搜索过滤 + 网格卡片
  ui/settings/                      设置页（主题三选一）
  tools/converter/                  单位换算：Screen / ViewModel / UnitConverter.kt
  tools/calculator/                 计算器：Screen / ViewModel / ExpressionEvaluator.kt
  tools/timer/                      计时器：Screen / ViewModel / TimerLogic.kt
  tools/alarm/                      闹钟：Screen / ViewModel / AlarmLogic.kt / AlarmScheduler.kt / AlarmReceiver.kt / AlarmService.kt / AlarmRingActivity.kt
  tools/qrcode/                     二维码：Screen / ViewModel / QrEncoder.kt / QrScannerView.kt / QrResult.kt
  tools/astronomy/                  日月：Screen / ViewModel / SunMoonCalculator.kt / BuiltinCities.kt
app/src/test/java/com/toolbox/app/  纯逻辑单元测试（换算、表达式求值、计时器、URL 判断、日月计算）
```

每个工具的约定：一个包内包含 `XxxScreen`（Compose UI）、`XxxViewModel`（StateFlow 状态）、纯 Kotlin 的逻辑文件（可单测，不依赖 Android 框架）。

## 如何新增一个工具

以新增「计时器」为例：

1. **新建包** `app/src/main/java/com/toolbox/app/tools/timer/`，放入四个文件：
   - `TimerRoute.kt`：路由 `@Serializable data object TimerRoute`
   - `TimerScreen.kt`：`@Composable fun TimerScreen(onBack: () -> Unit, viewModel: TimerViewModel = viewModel())`，使用 `Scaffold` + `TopAppBar`（左侧返回按钮调用 `onBack`），与其它工具页保持一致的写法可参考 `tools/calculator/CalculatorScreen.kt`
   - `TimerViewModel.kt`：用 `MutableStateFlow`/`StateFlow` 暴露 UI 状态
   - `TimerLogic.kt`：纯 Kotlin 逻辑，不引用 Android API，便于写单测
2. **加字符串**：在 `res/values/strings.xml`（中文）和 `res/values-en/strings.xml`（英文）中各加 `tool_timer_title`、`tool_timer_desc` 以及页面内文案
3. **注册工具**：在 `tools/ToolRegistry.kt` 的 `tools` 列表加一条 `ToolDescriptor(id = "timer", titleRes = ..., descriptionRes = ..., icon = ..., route = TimerRoute)`
4. **注册路由**：在 `ToolboxApp.kt` 的 `NavHost` 中加一行 `composable<TimerRoute> { TimerScreen(onBack = back) }`
5. **写测试**：在 `app/src/test/java/com/toolbox/app/tools/timer/` 给逻辑文件写 JUnit 测试
6. 运行 `./gradlew :app:testDebugUnitTest :app:assembleDebug` 并在模拟器上走一遍主路径

首页的网格和搜索会自动包含新工具，无需改动首页代码。

## 构建与测试

```bash
./gradlew :app:testDebugUnitTest    # 逻辑层单元测试
./gradlew :app:assembleDebug        # 构建 debug APK
```

> 注意：如果项目所在路径包含单引号（如 `C:\Users\x'f\...`），Gradle 9 的测试 worker 会因 classpath 解析失败报 `ClassNotFoundException: ...GradleWorkerMain` 或找不到测试类。规避方法：把 `GRADLE_USER_HOME` 和构建输出目录指到不含单引号的路径（例如用 init 脚本把 `layout.buildDirectory` 设为 `D:/toolbox-build/<project>`），再运行测试；`assembleDebug` 不受影响。

GitHub Actions 会在 `main` 分支的 push 与 Pull Request 上运行 `testDebugUnitTest` 和 `assembleDebug`（见 `.github/workflows/android.yml`）。

## 参与贡献

欢迎提交 Issue 和 Pull Request：功能建议与 Bug 反馈请使用仓库的 Issue 表单，贡献流程与开发约定见 [CONTRIBUTING.md](CONTRIBUTING.md)。安装包可在 [Releases](https://github.com/942zxl/toolbox-android/releases/latest) 页面下载。

## 许可证

本项目以 [Apache License 2.0](LICENSE) 开源。

第三方组件：

- AndroidX / Jetpack Compose、ZXing core：Apache-2.0
- ML Kit Barcode Scanning（bundled，设备端离线识别，App 不申请网络权限）：Google 闭源 SDK，按 Google 的条款使用
- 日月计算为自行用 Kotlin 实现，算法思路参考 [mourner/suncalc](https://github.com/mourner/suncalc)（BSD-2-Clause）与 [kylecorry31/sol](https://github.com/kylecorry31/sol)（MIT），未引入其代码或依赖
- 闹钟的 AlarmManager / 通知 / 响铃架构参考 AOSP [DeskClock](https://github.com/aosp-mirror/platform_packages_apps_deskclock)（Apache-2.0）；[Fossify Clock](https://github.com/FossifyOrg/Clock) 与 [SimpleMobileTools/Simple-Clock](https://github.com/SimpleMobileTools/Simple-Clock)（GPL-3.0）仅作为需求与行为参考，未复制其代码
