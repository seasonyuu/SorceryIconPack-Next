# Sorcery Icons Next

由 SeasonYuu 独立维护，延续 SorcererXW 的 SorceryIconPack。支持离线浏览、搜索、桌面选图和本地图标申请预览。保留历史图标风格和动态日历，包名为 `io.github.seasonyuu.sorceryiconpack`，可与原版共存。

[下载发布版](https://github.com/seasonyuu/SorceryIconPack-Next/releases) · [适配申请](https://github.com/seasonyuu/SorceryIconPack-Next/issues/new/choose) · [更新记录](CHANGELOG.md)

## 使用

在支持第三方图标包的桌面设置里选择 Sorcery Icons Next，或在应用内点击「应用图标包」。系统自带桌面可能没有此功能。首次从旧版迁移需重新选择图标包。

在菜单中选「申请图标」，勾选应用、预览并复制组件信息，自行在 GitHub Issue 粘贴并提交。Next 不自动上传应用清单，默认 APK 不包含旧在线服务、Root 或 Xposed 功能。浏览和搜索无需联网。

## 开发

使用 JDK 21、Android SDK Platform 35 和 Build Tools 35.0.0。配置 ANDROID_HOME 或 local.properties 中的 sdk.dir。首次构建需联网下载 Gradle 和依赖。

```sh
./gradlew clean build
./gradlew -q iconReport
```

调试包位于 `app/build/outputs/apk/debug/app-debug.apk`。按[签名指南](docs/RELEASE.md)配置本地密钥后，Debug 和 Release 自动使用相同签名。无配置时 Debug 使用默认调试签名，Release 未签名。仓库中的 `app/release/app-release.apk` 为原版迁移样本，请勿当作 Next 分发。

新增图标只需提交同名 PNG 和 JSON。请先看[贡献指南](CONTRIBUTING.md)。

## 维护文档

- [项目架构](docs/ARCHITECTURE.md) · [迁移记录](docs/MIGRATION.md)
- [图标设计](docs/ICON_GUIDELINES.md) · [图标适配](docs/CONTRIBUTING_ICONS.md)
- [发布流程](docs/RELEASE.md) · [AI 开发指南](AGENTS.md)

感谢 [SorcererXW 和原项目贡献者](https://github.com/sorcererxw/SorceryIconPack)。保留原项目的 [GPL v2 许可](LICENSE) 和作品署名。
