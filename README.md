# SorceryIconPack

A custom icon pack

[coolapk](http://www.coolapk.com/apk/com.sorcerer.sorcery.iconpack)

## 本地构建

使用 JDK 17 或 21、Android SDK Platform 35 和 Build Tools 35.0.0。用 Android Studio 打开项目，或在本地设置 `ANDROID_HOME`。首次构建需联网下载 Gradle 和依赖。

```sh
./gradlew clean build
```

- 可安装的调试包在 `app/build/outputs/apk/debug/app-debug.apk`。
- 发布包在 `app/build/outputs/apk/release/app-release-unsigned.apk`，安装前需要自行签名。覆盖安装需要与已安装版本使用相同的签名。
- 保留原版的 minSdk 21 和 targetSdk 27，面向本地安装。版本号由 `app/version.properties` 控制。

原始参考包是 `app/release/app-release.apk`（4.6.8012）。其中 1,764 张 PNG 已恢复到 `app/src/main/res/drawable-nodpi`。图标按名称动态加载，请保留这些资源。更改映射后运行 `./gradlew testDebugUnitTest`，检查启动器 XML 副本及动态图标引用。

本地浏览、搜索、选图无需配置服务。未配置 LeanCloud 时停用图标申请提交与统计。原包的酷安接口仅有 32 位 armeabi 库，默认构建跳过该接口。旧版桌面适配、Root、Xposed 和在线服务取决于运行环境。

## 常见问题

https://github.com/sorcererXW/SorceryIconPack/wiki/FAQ

## Todo

[link](https://github.com/sorcererXW/SorceryIconPack/blob/master/Plan.md)

## LICENSE

[licence](https://github.com/sorcererXW/SorceryIconPack/blob/master/LICENSE)
