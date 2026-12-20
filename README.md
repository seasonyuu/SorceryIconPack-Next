# Sorcery Icons Next

由 SeasonYuu 独立维护，延续 SorcererXW 的 SorceryIconPack。支持离线浏览、搜索、桌面选图和本地图标申请预览。保留历史图标风格和动态日历，包名为 `io.github.seasonyuu.sorceryiconpack`，可与原版共存。

[下载发布版](https://github.com/seasonyuu/SorceryIconPack-Next/releases) · [适配申请](https://github.com/seasonyuu/SorceryIconPack-Next/issues/new/choose) · [更新记录](CHANGELOG.md)

## 使用

在支持第三方图标包的桌面设置里选择 Sorcery Icons Next，或在应用侧栏点击「应用图标包」。系统自带桌面可能没有此功能。首次从旧版迁移需重新选择图标包。

未自定义分类时，启动后默认显示「最近更新」，若本版没有更新图标则显示「全部」。左右滑动图标列表或点击顶部标签切换分类，每个分类独立保留滚动位置。「全部」沿用原版分组，数字开头的图标归入 `*`，其余按资源名首字母 A–Z 排列。点击顶部标题栏进入全局搜索。可输入图标名、别名、包名或已安装应用名，点右侧叉号清空，点左侧箭头回到原分类和浏览位置。

打开「设置 → 首页分类管理」，拖动左侧手柄排序，或轻点手柄选择上移、下移。右侧开关控制分类是否显示，至少保留一项。隐藏后仍保留排序位置，也能通过全局搜索找到相关图标。点「恢复默认」可重新显示所有分类并恢复默认顺序。查看[浅色示例](docs/screenshots/home-tabs-light.png)和[深色示例](docs/screenshots/home-tabs-dark.png)。

自定义后，重新启动应用会打开第一个可见分类。从设置返回时会保留原分类和滚动位置，若该分类已隐藏则打开第一个可见分类。版本更新时，新分类默认显示并追加到列表末尾。

在「已安装」分类中点击图标，可并排对比左侧的应用原图和右侧的 Sorcery 图标。多个应用或启动入口共用同一图标时，点击左右箭头切换对比对象。原图直接从应用的启动入口或应用本身声明的图标资源读取，可能与桌面应用添加蒙版或主题后的效果不同。其他分类和全局搜索保留单图预览。查看[浅色示例](docs/screenshots/installed-light.png)和[深色示例](docs/screenshots/installed-dark.png)。

从左侧边缘滑动或点击左上角菜单，可应用图标包、调整外观和语言、查看帮助或反馈问题。外部桌面选图时抽屉锁定。

在侧栏中选「申请图标」，默认只显示包名没有图标映射的应用。取消右上角的筛选后，可查看已适配项，也可申请补充已有图标的新启动入口。勾选应用，点击右下角的对勾预览并复制组件信息，自行在 GitHub Issue 粘贴并提交。Next 不自动上传应用清单，默认 APK 不包含旧在线服务、Root 或 Xposed 功能。浏览和搜索无需联网。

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
- [界面与图标设计规范](DESIGN.md) · [图标设计](docs/ICON_GUIDELINES.md) · [图标适配](docs/CONTRIBUTING_ICONS.md)
- [发布流程](docs/RELEASE.md) · [AI 开发指南](AGENTS.md)

感谢 [SorcererXW 和原项目贡献者](https://github.com/sorcererxw/SorceryIconPack)。保留原项目的 [GPL v2 许可](LICENSE) 和作品署名。
