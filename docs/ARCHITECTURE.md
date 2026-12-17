# 项目架构

Gradle 只加载 app 和 packtools。生成器运行在宿主 JVM 上，不会作为运行时依赖进入 APK。

```text
icons/{png,mappings,special,releases}
    → :packtools:generateIcons
    → packtools/build/generated/icons/{assets,res}
    → :app:preBuild → APK
```

- PNG 文件名即资源 ID。普通组件、搜索名和分类来自 JSON。默认厂商分类按 ID 前缀推断。索引与 XML 从同一份数据生成。
- 桌面读取 XML、raw 和 assets 中的 appfilter 及 drawable 清单。日历组件与普通映射可共存，日期按 1 到 31 匹配。
- IconModel 在 IO 调度器上解析索引和系统可见的 launcher activity。IconRepository 负责组件匹配及搜索，MainActivity 使用 TabLayoutMediator 同步分类标签和 ViewPager2。CatalogPages 为每个分类绑定独立的 RecyclerView，按分类 ID 保存网格位置。搜索结果使用独立列表。第三方选图时返回位图、资源 URI 与资源 ID。
- IconRequestActivity 默认排除已有图标映射的包名。显示全部时，精确匹配的组件不可选，同包未匹配的启动入口仍可申请。重新筛选会移除隐藏项的勾选。用户从勾选项构造本地文本，自行复制。外部浏览器负责访问本仓库。
- app 的 namespace 保留 com.sorcerer.sorcery.iconpack，以便沿用原有类名。设备安装身份为 io.github.seasonyuu.sorceryiconpack。静态快捷方式、主题信息和自身映射必须与之相符。
- legacy 保存旧版实现，不参与编译。历史 APK 只用于显式导入，普通构建不读取 APK。

## 启动画面与外观

桌面图标、第三方选图和「申请图标」快捷方式使用 AndroidX SplashScreen。两个入口在 Activity 初始化前安装启动主题，随后切回 AppTheme，沿用现有的沉浸式布局。首帧就绪即退出启动画面，图标索引和已安装应用仍在后台加载。

Android 12 起，系统可播放 500 毫秒的松树成长动画。树干、三层树冠和五组彩灯共用静态矢量图的分组。动画可以提前结束，应用内不会补播。旧系统使用完整静态松树，Android 5 的启动窗口可能只显示背景色。

外观选择继续保存在 display 的 mode 字段。Android 12 起由 UiModeManager 保存应用级模式，首次升级时同步旧偏好，后续冷启动可在应用进程创建前使用正确配色。首次同步前和旧系统的预览窗口可能采用系统配色。Android 11 及以下由 AppCompat 在 Activity 创建前恢复外观。
