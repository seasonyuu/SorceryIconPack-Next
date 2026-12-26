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
- 「已安装」优先匹配完整启动组件。若组件未命中，仅当该包名的所有映射都指向同一图标时才展示该图标。同一图标只显示一次。按已安装应用名搜索时仍要求组件精确匹配。
- 「已安装」的对比预览按需读取启动入口或应用声明的原图资源，不包含桌面额外应用的蒙版或主题。多个入口共用同一图标时可切换对比对象。
- 主页侧栏和第三方选图页通过应用内的 SettingsActivity 打开设置。切换外观或语言后停留在设置页，返回时主页同步更新分类网格和搜索结果中的图标名称。
- IconRequestActivity 默认排除已有图标映射的包名。显示全部时，精确匹配的组件不可选，同包未匹配的启动入口仍可申请。重新筛选会移除隐藏项的勾选。用户从勾选项构造本地文本，自行复制。外部浏览器负责访问本仓库。
- app 的 namespace 保留 com.sorcerer.sorcery.iconpack，以便沿用原有类名。设备安装身份为 io.github.seasonyuu.sorceryiconpack。静态快捷方式、主题信息和自身映射必须与之相符。
- legacy 保存旧版实现，不参与编译。历史 APK 只用于显式导入，普通构建不读取 APK。

## 启动画面与外观

主页、第三方选图及「申请图标」桌面快捷方式首次打开时，在页面上方显示独立的启动视图。Android 12 起将系统启动窗口图标设为透明，松树由应用自行绘制。页面数据并行加载，启动视图存在时拦截点击，防止误选。

Android 6 起，应用在首帧后为窗口入场预留系统短动画时长，再播放 500 毫秒的松树成长动画。收到矢量动画结束回调后，用 120 毫秒淡出启动视图并恢复系统栏配色。时长随系统动画速度调整。Android 5、关闭动画、页面重建、后台恢复及从侧栏进入申请页时均跳过动画。

外观选择继续保存在 display 的 mode 字段。Android 12 起由 UiModeManager 保存应用级模式，首次升级时同步旧偏好，后续冷启动可在应用进程创建前使用正确配色。首次同步前和旧系统的预览窗口可能采用系统配色。Android 11 及以下由 AppCompat 在 Activity 创建前恢复外观。
