# 更新日志

本项目的所有重要变更都记录在此文件中，格式参考 [Keep a Changelog 1.1.0](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

## [Unreleased]

## [1.6.0] - 2026-12-20

### Added

- 新增「闹钟」工具：多个闹钟，支持仅一次、每周重复、指定日期；重复闹钟可「跳过下一次」；响铃用闹钟音频流并振动（静音/振动模式下也响），锁屏全屏弹出响铃页，通知栏可关闭或贪睡 10 分钟，响铃 5 分钟无人处理自动停止；重启、改时间/时区后自动重排；可选系统闹钟铃声；按需引导通知、精确闹钟、全屏通知权限，未授予精确闹钟权限时降级为不精确调度
- 闹钟用 `setAlarmClock` 调度（与 AOSP DeskClock 一致）并在响铃时持有 `WakeLock`，避免被会冻结缓存进程的厂商系统（如 vivo）跳过
- 需求来源：[FossifyOrg/Clock #13](https://github.com/FossifyOrg/Clock/issues/13)、[#75](https://github.com/FossifyOrg/Clock/issues/75)、[#42](https://github.com/FossifyOrg/Clock/issues/42)、[#262](https://github.com/FossifyOrg/Clock/issues/262)、[SimpleMobileTools/Simple-Clock #36](https://github.com/SimpleMobileTools/Simple-Clock/issues/36)、[#58](https://github.com/SimpleMobileTools/Simple-Clock/issues/58)、[#38](https://github.com/SimpleMobileTools/Simple-Clock/issues/38)、[#127](https://github.com/SimpleMobileTools/Simple-Clock/issues/127)（同类开源时钟 App 中 👍/❤️ 最高的未实现需求簇：一次性/指定日期/跳过下一次闹钟）

## [1.5.0] - 2026-12-20

### Added

- 日月工具为日出/日落/月出/月落显示方向：八方位名称 + 以正北为 0° 的方位角（如「东南 121°」）
- 「此刻太阳/月亮」的方位角行统一显示方向名（如「西南 210°」），晨昏 6 行与极昼/极夜无事件行保持不变
- 需求来源：[kylecorry31/Trail-Sense #1339](https://github.com/kylecorry31/Trail-Sense/issues/1339)（同类开源工具箱 App 中开放的、👍 最高且符合离线与架构约束的需求）

## [1.4.0] - 2026-12-20

### Added

- 计时器支持多个倒计时并行：倒计时页改为计时器列表，右下角 + 新建（预设 1/3/5/10/15/30 分钟或自定义分/秒，可选标签），创建后立即开始
- 每个计时器可单独开始/暂停、重置、+1 分钟、删除；长按拖动调整顺序
- 多个到点共用一套响铃，同时到点只响一次；到点项保持「时间到」直到重置或删除；离开或进程被杀期间到期的，回来按截止时间结算
- 计时器列表与状态用 JSON 持久化；旧版单个进行中的倒计时自动迁移为第一个计时器
- 需求来源：[SimpleMobileTools/Simple-Clock #28](https://github.com/SimpleMobileTools/Simple-Clock/issues/28)（同类开源工具 App 中 👍 最高的未实现需求）

### Changed

- 移除原单倒计时界面的「快捷预设 / 自定义时长」行内输入，改为新建弹窗内选择

## [1.3.0] - 2026-12-19

### Added

- 新增「计时器」工具：秒表（暂停/继续、计次）与倒计时（1/3/5/10/15/30 分钟预设、自定义分/秒、运行中可 +1 分钟）
- 倒计时结束用闹钟音频流循环响铃，静音/振动模式下也会响；离开 App 或进程被杀后回来按截止时间结算
- 记住上次停留的页签与上次自定义时长；不新增任何权限

## [1.2.0] - 2026-12-19

### Added

- 新增「日月」工具：日出、日落、太阳正午、昼长
- 民用 / 航海 / 天文晨昏的开始与结束时刻
- 月出、月落、月相名称与照明百分比
- 此刻太阳和月亮的地平高度角与方位角
- 内置 26 个常见城市，或手动输入经纬度并校验范围；记住上次选择的地点
- 极昼 / 极夜与当日无事件的处理与提示
- 日月计算的单元测试（对照公开天文年历基准值）

### Changed

- GitHub Release 更新说明改为从本文件的对应版本段落自动提取，不再写死在 workflow 中

### 说明

- 附件为 debug 签名 APK，可直接安装体验
- 完全离线，仅申请 CAMERA 权限（二维码扫描）；日月工具不新增任何权限或依赖

## [1.1.0] - 2026-12-19

### Added

- 计算器新增科学函数：√、x²、x^y、sin/cos/tan、ln/log、π/e、n!
- 新增「科学」键盘切换（5 列），基础键盘保持不变
- 三角函数支持 DEG / RAD 切换并记住上次选择
- 标准运算优先级（幂右结合、阶乘高于乘除），非法输入显示「表达式有误」

## [1.0.0] - 2026-12-19

### Added

- 工具箱初始版本：单位换算、计算器、二维码（生成 + 扫描）、主题设置
- 工具注册表架构与类型安全 Navigation Compose 路由
- 单元测试与 GitHub Actions CI

[Unreleased]: https://github.com/942zxl/toolbox-android/compare/v1.4.0...HEAD
[1.4.0]: https://github.com/942zxl/toolbox-android/compare/v1.3.0...v1.4.0
[1.3.0]: https://github.com/942zxl/toolbox-android/compare/v1.2.0...v1.3.0
[1.2.0]: https://github.com/942zxl/toolbox-android/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/942zxl/toolbox-android/releases/tag/v1.1.0
