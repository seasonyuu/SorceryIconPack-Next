# 图标贡献步骤

先查找现有图标和组件。应用内申请页能复制真实的启动组件，命令行也可用以下方式查询已连接测试设备。

```sh
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.LAUNCHER com.example.app
```

组件采用包名/完整类名。若工具显示 com.example.app/.MainActivity，需展开成 com.example.app/com.example.app.MainActivity。留意 activity-alias 和同一应用的多个桌面入口。

新增图标使用英文 ID，优先将官方英文名转为 `lower_snake_case`。PNG、JSON 和可选 SVG 使用同一文件名主干。工具从 JSON 文件名读取 ID，文件内无需填写 `id`。例如理想汽车使用 `li_auto.json`，可将 `name` 设为 `Li Auto`，将「理想汽车」放入 `aliases` 供中文搜索。

新增或替换图标时，按[四倍超采样导出](ICON_GUIDELINES.md#四倍超采样导出)流程从源稿生成 256 × 256 PNG。提交前在浅、深背景上检查桌面尺寸和放大后的边缘。替换时附上前后对比图。

新增时提交 `icons/png/example.png` 和 `icons/mappings/example.json`，例如：

```json
{
  "name": "Example",
  "components": ["com.example.app/com.example.app.MainActivity"],
  "aliases": ["示例"],
  "category": "tools"
}
```

- name 和 components 必填。纯手选图标使用空数组。可选 variantOf 指向现有主图标 ID。组件只能绑定一个默认图标。
- aliases 为可选搜索别名，category 为可选分类 ID。未填分类时按文件名前缀推断厂商。hidden 仅供不展示的内部资源。
- OPPO 系统图标使用 `coloros_` 前缀，自动归入「OPPO」分类。日历日期图使用 `coloros_calendar_1` 至 `coloros_calendar_31`，按日期顺序展示。
- AI 和汽车分类分别填写 `"category": "ai"` 和 `"category": "cars"`。这两个分类只收录明确标记的图标，同时保留原有的厂商分类。例如百度导航同时出现在「百度」和「汽车」中。
- 更新适配只需修改对应 JSON。更新设计只需替换同名 PNG。请勿直接编辑生成的 XML。
- 动态日历在 special/calendars.json 登记完整组件与前缀，准备前缀后缀为 1 至 31 的 PNG 和 JSON。特殊桌面动作在 special/actions.json 登记。
- 由维护者在发版时汇总 releases/版本号.json 的 added、updated 数组。日常贡献不要求编辑版本记录。

```sh
./gradlew validateIcons generateIcons iconReport :packtools:test
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

安装后检查搜索、详情、桌面自动替换和手动选图。详细设计要求见 [图标设计](ICON_GUIDELINES.md)。

## 查看图标变更

PR 的 Actions 摘要显示图标和启动入口变更数量。在运行页下载 `icon-review`（保留 7 天），解压并打开 `index.html`，可以离线切换浅色、深色背景以及 48、64、256 像素预览。页面按新增、重绘、删除、仅映射或资料变更分组，列出组件新增、删除和迁移。另附每页最多 40 款的浅色、深色 PNG，重绘图标左侧为旧版，右侧为新版。

本地使用 Python 3.12 或 3.13，从仓库根目录比较两个已提交的版本。以下示例只统计本分支自分叉以来的变更，忽略未提交文件。

```sh
python3 -m venv build/review-env
build/review-env/bin/pip install Pillow==13.0.0
build/review-env/bin/python -B -m unittest discover -s tools -p test_icon_review.py
build/review-env/bin/python tools/icon_review.py "$(git merge-base origin/master HEAD)" HEAD
```

报告写入 `build/icon-review/`，可用 `--out` 另选目录。预览只比较 PNG 与对应 JSON，特殊规则、素材授权和实际桌面效果仍需人工核对。
