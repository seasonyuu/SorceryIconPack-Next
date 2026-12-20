---
version: alpha
name: Sorcery Icons Next
description: 离线 Android 图标包。用简洁的经典 Material 界面展示色彩鲜明、具有纸张叠层感的几何图标。
colors:
  light:
    header: "#25B364"
    status-bar: "#1F9855"
    search-status-bar: "#757575"
    surface: "#F5F5F5"
    search-card: "#FFFFFF"
    accent: "#6D4C41"
    primary-text: "#212121"
    secondary-text: "#727272"
  dark:
    header: "#282828"
    status-bar: "#202020"
    search-status-bar: "#202020"
    surface: "#0A0A0A"
    search-card: "#161616"
    accent: "#009688"
    primary-text: "#E6E6E6"
    secondary-text: "#BDBDBD"
  tab-text: "#C3E4C5"
  tab-selected: "#FFFFFF"
  request-accent: "#009688"
typography:
  section: { fontFamily: sans-serif, fontSize: 32px }
  preview-title: { fontFamily: sans-serif, fontSize: 22px, fontWeight: 500 }
  drawer-title: { fontFamily: sans-serif, fontSize: 21px, fontWeight: 500 }
  home-title: { fontFamily: sans-serif, fontSize: 18px }
  query: { fontFamily: sans-serif, fontSize: 17px }
  body: { fontFamily: sans-serif, fontSize: 16px }
  detail: { fontFamily: sans-serif, fontSize: 14px }
  label: { fontFamily: sans-serif, fontSize: 12px }
spacing:
  label-gap: 4px
  cell-inset: 6px
  gutter: 8px
  row-inset: 12px
  action-inset: 16px
  panel-inset: 24px
rounded:
  search-card: 2px
  preview-panel: 24px
motion:
  search-open: { duration: 450ms }
  search-close: { duration: 320ms }
  results-in: { duration: 160ms }
  preview-open: { duration: 300ms }
  preview-close: { duration: 220ms }
  tree-fade: { duration: 120ms }
components:
  title-card:
    height: 48px
    margin: "{spacing.gutter}"
    elevation: 3px
    rounded: "{rounded.search-card}"
    typography: "{typography.home-title}"
  search-bar:
    height: 56px
    elevation: 4px
    typography: "{typography.query}"
  icon-cell:
    iconSize: 58px
    padding: "{spacing.cell-inset}"
    gap: "{spacing.label-gap}"
    typography: "{typography.label}"
  preview-panel:
    iconSize: 128px
    paddingHorizontal: "{spacing.panel-inset}"
    rounded: "{rounded.preview-panel}"
    typography: "{typography.preview-title}"
  settings-row:
    minHeight: 72px
    paddingHorizontal: "{spacing.panel-inset}"
    paddingVertical: "{spacing.row-inset}"
    typography: "{typography.body}"
  request-action:
    backgroundColor: "{colors.request-accent}"
    margin: "{spacing.action-inset}"
---

# Sorcery Icons Next

## Overview

让用户扫一眼就能找到熟悉的图标。经典 Material 界面用整块顶栏、紧凑的分类标签和安静的中性背景组织内容。把鲜明的品牌色、细小的高光和有趣的物件造型留给图标。缩小整屏看，首先应该能分辨一排排不同的轮廓。

延续 SorcererXW 的原版作品与署名。树是贯穿启动和搜索的识别符号，抽屉用原有图标拼贴呼应收藏。常规内容区留白，避免反复铺设品牌图案。

本文件采用 [DESIGN.md 格式](https://github.com/google-labs-code/design.md/blob/main/docs/spec.md)。YAML 中的 px 是设计稿逻辑单位。落地 Android 时，字号按同数值的 sp 实现，其余尺寸按 dp 实现，保留系统字体缩放和屏幕密度适配。

## Colors

按当前主题整体选取 `colors.light` 或 `colors.dark`，同名角色成对切换。两组以外的颜色在两种主题下共用。实现沿用[日间资源](app/src/main/res/values/colors.xml)与[夜间资源](app/src/main/res/values-night/colors.xml)，将名称中的连字符对应到资源名下划线。

| 角色 | 用法 |
| --- | --- |
| `header`、`status-bar` | 浅色用树叶绿顶栏和更深的绿色状态栏。深色用炭灰层次区分两者。搜索展开时状态栏使用 `search-status-bar`。 |
| `surface`、`search-card` | 前者铺满目录与搜索结果。后者承载标题卡、搜索输入栏和预览面板。 |
| `primary-text`、`secondary-text` | 主文字突出名称和分组，次文字承载说明及标题卡上的入口文字。在实际背景上检查两级文字的可读性。 |
| `accent`、`request-accent` | 分类指示线和主题强调色从日间棕色切换到夜间青绿。申请页的确认按钮始终使用青绿。 |
| `tab-text`、`tab-selected` | 未选中标签浅绿，选中标签白色，同时用下方指示线标出位置。 |

主题只影响界面和操作符号。目录与预览展示原始彩色 PNG，保留透明边缘。

## Typography

使用系统无衬线字体和系统语言回退。抽屉标题 21sp、预览名称 22sp 使用 Medium。32sp 只用于「全部」中的分组字符。标题卡 18sp，输入搜索词时用 17sp。

列表主行和空结果提示用 16sp，设置摘要与预览详情用 14sp，图标标签与申请列表的组件信息用 12sp。网格标签居中、单行、末尾省略。允许在详情中换行并滚动查看完整名称。

## Layout

- 目录和搜索共用列数公式 `max(3, floor(screenWidthDp / 85))`。例如 360dp 宽排 4 列，600dp 宽排 7 列。目录左右各留 8dp，另计系统安全边距。
- 单元格四周留 6dp，图像框 58 × 58dp，图下间隔 4dp 再放名称。隐藏名称时一并收起标签空间，保留整格点击与读屏名称。
- 仅未筛选的「全部」用通栏分组，数字开头归入 `*`，随后按资源名首字母 A–Z 排列。分类及搜索结果连续排列。
- 顶部避开状态栏与挖孔，底部留足导航栏和键盘空间。用较大字体、中英文长名称检查末行和操作按钮能否到达。

## Elevation & Depth

目录背景和每格图标共用一个平面，让作品自己的投影可见。标题卡悬起 3dp，展开后的搜索栏悬起 4dp。抽屉头图用[灰度拼贴](app/src/main/res/drawable-xxxhdpi/drawer_head_simple.png)向底部背景渐隐，给左下标题留出清晰区域。

## Shapes

标题卡用 2dp 小圆角，展开后输入栏横向铺满。预览面板用 24dp 圆角，四周保留可点按关闭的背景。圆形悬浮按钮用于申请页的确认操作。图标作品各自决定外轮廓，图像框不做二次蒙版。

## Motion & Micro-interaction

| 场景 | 动作与结束状态 |
| --- | --- |
| 启动 | 主入口或申请快捷方式首次启动时，居中的 288dp 树从树干长出树冠、亮灯，动画完成后覆盖层用 120ms 淡出。重建页面、从抽屉进入申请、系统关闭动画或 API 21–22 时跳过。 |
| 搜索 | 用 450ms 将标题卡展开为全宽输入栏，标签文字、背景和指示线一起移走。新结果用 160ms 淡入。退出用 320ms 回到原分类与滚动位置。 |
| 预览 | 用 300ms 将点中的图标和可见名称移动到面板位置，其余文字在后半段淡入。关闭用 220ms 回到来源。入场中也能返回，隐藏标签时只共享图标。 |

## Voice & Content Strategy

用简短的动作词说明后果，例如「清空搜索」「退出搜索」「复制」。区分尚未输入、没有匹配和加载失败。中英文文案保持含义一致。给仅有图形的按钮提供动作名称，装饰插图不参与读屏。

浏览、搜索和申请预览均在本地完成。清楚说明用户会复制哪些条目，由用户决定是否粘贴到 GitHub。避免暗示已发送申请，也不把应用列表拼进链接。

## Components

- **首页与分类** — 48dp 高标题卡两侧放菜单和更多操作，点击标题进入全局搜索。默认打开「最近更新」，没有更新时打开「全部」。上滑收起标题卡，保留分类栏。左右滑动与点击标签都能切换并保留各页位置。
- **抽屉** — 菜单按钮或左缘滑动打开。返回先关闭抽屉。搜索和桌面选图期间锁定抽屉。
- **搜索** — 输入栏左侧返回，右侧清空。空查询居中显示 200dp 的[树与放大镜](app/src/main/res/drawable-xxxhdpi/search_graphic.png)，使用主文字色和 10% 不透明度。有查询但无匹配时显示文字提示。搜索结果使用独立网格。
- **预览与选图** — 浏览时点按打开居中面板，128dp 图像下隔 16dp 放名称，再隔 8dp 放详情。可点外部、关闭按钮或返回键退出。外部桌面选图时点按直接返回结果，搜索后也只需一次点击。
- **设置** — 主题、语言和标签选项纵向排列。整行可点，最小高度 72dp，水平留白 24dp，垂直留白 12dp。切换主题后保持设置页打开。
- **申请** — 列表用 56dp 图像、应用名、组件信息和勾选框。默认排除已有映射的包。选择后用右下角白色对勾预览当前可见的已选项，再由用户复制。

## Iconography

界面中的返回、菜单、关闭等操作沿用简洁的单色符号。以下绘制方法适用于桌面图标作品。先选同类参考，再决定轮廓与光影，允许历史作品保留各自的画法。

| 原作 | 绘制时观察什么 |
| --- | --- |
| ![Telegram](icons/png/telegram.png) ![Telegram X](icons/png/telegram_x.png) | **Telegram / Telegram X**　用几块明度不同的浅色面折出纸飞机，向右下投下柔和长影。变体保留飞机的比例与折线，换用深色圆底。 |
| ![Calculator](icons/png/calculator.png) | **Calculator**　用冷灰色块分隔运算符，让青绿色等号键压在右下角并略微越过底板，形成前后层次。 |
| ![Camera](icons/png/camera.png) | **Camera**　保留横向机身、顶部快门和突出的圆形镜头。用同心圆与一道斜向明暗分界表现玻璃反光。 |
| ![Settings](icons/png/settings.png) | **Settings**　让齿轮本身构成外轮廓，凹槽和青色开关承载功能含义。缩小时仍能看清齿间空隙。 |
| ![Spotify](icons/png/spotify.png) | **Spotify**　保留品牌绿与三条黑色弧线。弧线下方的短阴影和右下长影都弱于主体。 |
| ![Alipay](icons/png/alipay.png) | **Alipay**　用钱包承载白色「支」字，缝线与搭扣提示材质。缩小时先读到字形，再看到细节。 |

### 外阴影

外阴影从整枚图标的剪影向正下方投射，帮助浅色底板在浅色壁纸上显出轮廓。它与底板内向右下延伸的长投影分层绘制。将外阴影合入透明 PNG，目录和启动器无需再加一层阴影。

**历史样本**　沿原始 PNG 的竖直中线，从底板下缘向外读取纯黑阴影的 Alpha，跳过轮廓抗锯齿的混色像素。下表保留原图尺寸，Alpha 满值为 255。

| 原作 | 画布 | 从下缘向外逐像素的 Alpha |
| --- | --- | --- |
| [Telegram](icons/png/telegram.png) | 256 × 256 | 50、47、42、34、25、16、9、4、1、0 |
| [Spotify](icons/png/spotify.png) | 192 × 192 | 51、47、41、31、18、9、3、0 |
| [Chrome](icons/png/google_chrome.png) | 192 × 192 | 51、48、41、31、19、9、3、0 |

**绘制建议**　以下参数根据上述衰减曲线估算，适用于类似的圆底图标。这里的 px 指画布像素。以 [ChatGPT](icons/png/chatgpt.png) 为例，256 × 256 画布上居中放置直径 236 px 的底板，在下方复制一层实心剪影。

| 参数 | 256 px 成品 | 1024 px 工作稿 |
| --- | --- | --- |
| 颜色与不透明度 | 黑色 `#000000`，20% | 同左 |
| 水平、垂直偏移 | 0、向下 4.5 px | 0、向下 18 px |
| 高斯模糊标准差 σ | 2.2 px | 8.8 px |
| 扩展量 | 0 px | 0 px |

不同工具的模糊半径定义有差异，以导出的透明度为准。检查底边外侧是否从约 20% 平滑衰减到全透明，左右对称且明显更淡，上沿几乎无影。浅色背景下避免出现黑描边或悬空椭圆，深色背景下检查白边和杂点。自由轮廓跟随实际剪影投影，按同类作品调整留白。

### 从轮廓到交付

新增图标使用英文 ID，优先采用官方英文名并转换为 `lower_snake_case`，例如 Li Auto 对应 `li_auto`。文件命名和兼容性要求见[图标设计规则](docs/ICON_GUIDELINES.md)。

1. **确定剪影**。提取一个最易辨认的符号或物件。用圆、圆角矩形或自由轮廓组织主体。先看单色剪影，检查负空间和视觉重心。
2. **铺设色块**。保留应用的识别色，用少量同色系明暗面表达折叠或厚度。辅色集中在关键部件，细节服从小尺寸识别。
3. **建立光影**。通常从左上受光，上沿留窄高光，下沿略暗。叠放处加轻微接触阴影，需要时沿右下延伸低对比长影。底板内的投影收在边界内，外轮廓的柔影留足透明空间。
4. **并排校正**。在浅、深背景上与同类原作比较，分别检查桌面实际尺寸、58dp 网格和 128dp 预览。按看起来的大小调整留白，确保轮廓、阴影不被画布裁切。
5. **交付**。新增和替换作品按[四倍超采样导出](docs/ICON_GUIDELINES.md#四倍超采样导出)流程，从源稿渲染 1024 × 1024 px，再按透明度加权缩小为带透明区域的 sRGB 256 × 256 PNG。历史图片保留原尺寸，不放大补齐。遵循[贡献步骤](docs/CONTRIBUTING_ICONS.md)，保留原作者署名并说明素材许可。

### PNG 导出后处理

新增或替换图标时，保留一份合成外阴影后的 256 × 256 原稿，用它对照优化结果。AI 生成的纯色区域容易混入细微色差，先检查这些区域。历史图标保留原文件，不批量重压。

1. **清理颜色**。确认设计只用黑、白、灰时，转为 8 位灰度加 8 位 Alpha。彩色图标保留品牌色和有意绘制的冷暖色差，即使只有一处彩色点缀也保留彩色。完全透明像素的颜色值可归零。
2. **按需量化**。只合并接近的颜色，逐像素保留 Alpha，保护轮廓抗锯齿和外阴影。量化会损失颜色细节，每次从原稿试算。若出现色带、偏色或高光消失，减小量化步长或跳过量化。
3. **无损压缩 PNG**。保留 sRGB 标记，移除无关的 EXIF 和编辑器元数据，使用高压缩级别的 DEFLATE 编码。单张以 **20 KiB 以内**为目标，超过 **30 KiB** 时复查噪点、颜色数量和编码。体积仅供评审参考，保留必要细节和原定分辨率。
4. **验收**。重新解码成品，确认尺寸不变、Alpha 与原稿逐像素一致。在浅深背景上并排检查 58dp 网格和 128dp 预览，重点看细线、渐变和阴影边缘。运行 `./gradlew validateIcons`，构建 Debug APK 并核对包内图标。

**ChatGPT 示例**　按 `0.30R + 0.59G + 0.11B` 四舍五入得到 0–255 灰度值，再取最接近的 4 的倍数，半步向上取整，254–255 保留为纯白。使用 DEFLATE 级别 9 后，文件从 72,214 字节降至 19,049 字节（18.6 KiB），Alpha 完全一致。

## Do's and Don'ts

| 推荐 | 避免 |
| --- | --- |
| 复用现有主题角色，靠留白和文字层级组织界面 | 跟随壁纸动态取色、大片渐变、每格套卡片或把所有控件改成胶囊 |
| 让搜索和预览从操作来源展开，明确返回位置 | 装饰性循环动画、重复播放启动树、选图前增加确认步骤 |
| 让图标保留各自的品牌色、剪影和适量光影 | 统一套底、全套染成主题绿、强制每个图标都有长投影 |
| 在小尺寸下优先保留关键轮廓与负空间 | 照片级拟真、通体磨砂玻璃、霓虹外发光或密集纹理 |
