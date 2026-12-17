# 参与 Sorcery Icons Next

请以 seasonyuu/SorceryIconPack-Next 的 master 为基准创建独立分支。社区贡献者可使用自己的 fork 提交 PR，目标仓库请选择 Next。项目不向原作者仓库同步 PR。

1. 图标适配请阅读[操作步骤](docs/CONTRIBUTING_ICONS.md)和[设计规范](docs/ICON_GUIDELINES.md)，提交前运行 `./gradlew validateIcons :packtools:test`。
2. 应用或工具改动运行 `./gradlew clean build`，提供验证结果。UI 和图标变动附截图或前后预览。请说明素材来源、授权和署名。
3. 修改行为、任务或目录时同步更新对应文档及 AGENTS.md。避免提交 IDE 配置、生成物、凭据、APK 和无关格式化。
4. PR 中写明变更范围和测试结果，等待检查通过。修复已有组件时保留仍然有效的历史入口。

报告问题请使用[本仓库模板](https://github.com/seasonyuu/SorceryIconPack-Next/issues/new/choose)，仅提供必要信息。请遵循[行为准则](CODE_OF_CONDUCT.md)。

## 提交规范

每次提交聚焦一个改动。标题采用 `类型(范围): 中文摘要`，范围可省略。例如 `fix(app): 修复搜索后选错图标的问题`。需要说明原因、兼容性影响或验证结果时，空一行再写正文。

- 类型按用途选用 `feat`、`fix`、`perf`、`refactor`、`test`、`docs`、`build`、`ci` 或 `chore`。
- 范围优先使用 `app`、`icons`、`packtools` 或 `tools`。涉及不兼容变更时，在冒号前加 `!`，并在正文说明迁移方式。
- 使用 `git commit -s`，由 Git 根据当前提交者的姓名和邮箱生成 `Signed-off-by`。提交前可用 `git var GIT_COMMITTER_IDENT` 确认身份。该署名不提供密码学验证，如需使用已配置的密钥签名，可同时加 `-S`。
- AI Agent 执行提交时，须根据自身运行环境识别当前 Agent，使用其公开的合作署名或用户为它指定的身份追加 `Co-authored-by`。无法确认邮箱时先向维护者确认。不要照抄历史提交、猜测邮箱或用维护者邮箱代替。人工独立提交时省略 AI 署名。

人工提交可直接使用 `git commit -s -m 'docs: 补充图标导出步骤'`。Agent 提交时，将本次确认的完整署名（格式为 `名称 <邮箱>`）赋给当前会话的 `agent_identity`，再运行以下命令。

```sh
git commit -s -m 'docs: 补充图标导出步骤' \
  --trailer "Co-authored-by: ${agent_identity:?请先确认当前 Agent 的署名}"
```

用 `git log -1 --format=%B` 检查末尾的署名。修改已有提交时保留原有贡献者，同一身份的同类署名只写一次。

可在仓库根目录运行 `git config --local commit.template .gitmessage` 启用编辑器提示。模板仅提供提示，使用 `-m` 时 Git 会跳过模板。
