# 参与贡献

感谢愿意改进「工具箱」！无论是 Bug 反馈、功能建议还是代码贡献都很欢迎。

## 反馈问题与建议

- 使用仓库的 Issue 表单提交 [Bug 报告](https://github.com/942zxl/toolbox-android/issues/new?template=bug_report.yml) 或 [功能建议](https://github.com/942zxl/toolbox-android/issues/new?template=feature_request.yml)。
- 较大的改动建议先开 Issue 讨论方向，再提交 Pull Request。
- 安全漏洞请不要在公开 Issue 中披露细节，请先私下联系维护者。

## 开发环境

- JDK 25（与 GitHub Actions 使用的版本一致）
- Android SDK，满足 `app/build.gradle.kts` 中的 `compileSdk` / `minSdk`
- 构建与测试：

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

- 如果项目路径包含单引号导致 Gradle 测试 worker 失败，请参考 README 中「构建与测试」的规避方法。

## 开发约定

- 架构与新增工具的步骤见 README 的[如何新增一个工具](README.md#如何新增一个工具)。
- 每个工具放在 `tools/<name>/` 包内：`Screen`（Compose UI）、`ViewModel`（`StateFlow`）、纯 Kotlin 逻辑（不依赖 Android API，必须有单元测试）。
- 界面文案默认中文（`res/values/strings.xml`），英文同步到 `res/values-en/strings.xml`。
- 保持离线：除非有充分理由，不要新增 `INTERNET` 权限或会联网的依赖。
- 提交信息使用简洁的英文祈使句（例如 `Add timer tool`、`Fix sunrise time zone handling`）。

## Pull Request

- 按 [PR 模板](.github/PULL_REQUEST_TEMPLATE.md) 填写原因、改动与检查清单。
- 提交前请确认单元测试与 debug 构建通过。

## 许可

向本仓库提交贡献即表示你同意按 [Apache License 2.0](LICENSE) 授权你的贡献（inbound = outbound）。
