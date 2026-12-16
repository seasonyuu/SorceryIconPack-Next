# 参与 Sorcery Icons Next

请以 seasonyuu/SorceryIconPack-Next 的 master 为基准创建独立分支。社区贡献者可使用自己的 fork 提交 PR，目标仓库请选择 Next。项目不向原作者仓库同步 PR。

1. 图标适配请阅读[操作步骤](docs/CONTRIBUTING_ICONS.md)和[设计规范](docs/ICON_GUIDELINES.md)，提交前运行 `./gradlew validateIcons :packtools:test`。
2. 应用或工具改动运行 `./gradlew clean build`，提供验证结果。UI 和图标变动附截图或前后预览。请说明素材来源、授权和署名。
3. 修改行为、任务或目录时同步更新对应文档及 AGENTS.md。避免提交 IDE 配置、生成物、凭据、APK 和无关格式化。
4. PR 中写明变更范围和测试结果，等待检查通过。修复已有组件时保留仍然有效的历史入口。

报告问题请使用[本仓库模板](https://github.com/seasonyuu/SorceryIconPack-Next/issues/new/choose)，仅提供必要信息。请遵循[行为准则](CODE_OF_CONDUCT.md)。
