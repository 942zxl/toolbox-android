# 更新日志

本项目的所有重要变更都记录在此文件中，格式参考 [Keep a Changelog 1.1.0](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

## [Unreleased]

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
