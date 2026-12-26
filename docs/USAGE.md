# Sorcery Icons Next 使用指南

## 安装与应用

从[最新发布页](https://github.com/seasonyuu/SorceryIconPack-Next/releases/latest)下载 APK 并安装。Next 的包名为 `io.github.seasonyuu.sorceryiconpack`，可以与原版共存。首次从原版迁移时，请在桌面设置里重新选择 Sorcery Icons Next。

在支持第三方图标包的桌面设置中选择图标包，或从应用左侧边缘滑动、点击左上角菜单，选择「应用图标包」。如果系统自带桌面没有相关设置，请先确认它是否支持第三方图标包。

侧栏也可以调整外观和语言、查看帮助或反馈问题。从桌面进入选图界面时，侧栏会锁定。此时点选图标即可将它返回给桌面。

## 浏览与搜索

默认打开「最近更新」。如果本版没有更新图标，则打开「全部」。左右滑动图标列表或点击顶部标签切换分类，每个分类都会保留自己的滚动位置。「全部」按资源名首字母 A–Z 分组，数字开头的图标归入 `*`。

点击顶部标题栏，在所有分类中搜索图标名、别名、包名或已安装应用名。点右侧叉号清空内容，点左侧箭头回到原分类和浏览位置。浏览和搜索均可离线使用。

### 自定义首页

打开「设置 → 首页分类管理」，拖动左侧手柄排序，或轻点手柄选择上移、下移。右侧开关控制分类是否显示，至少保留一项。隐藏分类会保留它的排序位置，其中的图标仍可通过全局搜索找到。「恢复默认」会显示所有分类并恢复默认顺序。

自定义后，重新启动应用会打开第一个可见分类。从设置返回时会保留原分类和滚动位置。若原分类已隐藏，则打开第一个可见分类。版本更新时，新分类默认显示并追加到列表末尾。

[浅色示例](screenshots/home-tabs-light.png) · [深色示例](screenshots/home-tabs-dark.png)

### 对比已安装应用的图标

在「已安装」分类中点击图标，左侧显示应用原图，右侧显示 Sorcery 图标。多个应用或启动入口共用同一图标时，点击左右箭头切换对比对象。桌面可能给原图添加蒙版或应用主题，因此实际显示效果可能与预览不同。其他分类和全局搜索只显示 Sorcery 图标。

[浅色示例](screenshots/installed-light.png) · [深色示例](screenshots/installed-dark.png)

## 申请图标

1. 打开侧栏的「申请图标」。默认只显示包名尚无图标映射的应用。若要为已有图标补充新的启动入口，取消右上角的筛选。已精确适配的入口无法勾选。
2. 勾选应用，点击右下角的对勾，预览并复制组件信息。应用不会自动上传应用清单。
3. 先[搜索已有申请](https://github.com/seasonyuu/SorceryIconPack-Next/issues)，确认没有重复后，填写[新增图标申请](https://github.com/seasonyuu/SorceryIconPack-Next/issues/new?template=icon-request.md)。只粘贴愿意公开的信息。

若已有图标需要改版或适配失效，请使用[更新图标模板](https://github.com/seasonyuu/SorceryIconPack-Next/issues/new?template=icon-update.md)，说明应用版本、启动组件和更新原因。

默认 APK 不包含旧版在线服务、Root 或 Xposed 功能。
