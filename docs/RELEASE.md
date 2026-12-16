# 发布 Sorcery Icons Next

只在 seasonyuu/SorceryIconPack-Next 操作。发布之前先确认仓库 Settings → Environments → release 限制为标签 v* 且需维护者审批。正式私钥由维护者保存在离线备份中，首次发布前配置以下环境项。

| 项目 | 内容 |
|---|---|
| Secret KEYSTORE_BASE64 | 仅含正式密钥的 JKS 或 PKCS12 文件，单行 Base64 |
| Secret STORE_PASSWORD | 密钥库口令 |
| Secret KEY_ALIAS | 正式密钥别名 |
| Secret KEY_PASSWORD | 私钥口令 |
| Variable CERT_SHA256 | 独立核对的签名证书 SHA-256，十六进制，无冒号 |

缺失配置时签名步骤应失败。不要使用调试密钥发布，不把凭据放在仓库、日志或对话里。不要在没有备份的情况下开始首次发布。后续版本必须使用相同证书。

1. 手工提高 app/version.properties 的 VERSION_CODE，更新 VERSION_NAME 和两份 themeinfo.xml 及 themecfg.xml 版本信息。同步 icons/releases/版本号.json 和 CHANGELOG.md 的二级版本标题。将变更通过本仓库 PR 合并到 master。
2. 使用 Android CI 的手动运行入口验证 21、27、33、35、36 的选图结果。使用至少两款真实桌面验证自动识别、应用图标和手选。确认新的 APK 可以覆盖上一个 Next 正式版并保留设置。
3. 在已通过测试的 master 提交上创建形如 v5.0.0 的版本标签并只推送该标签到 origin。标签触发 build 作业，验证提交为 master 的祖先、版本匹配、测试和 APK 内容。仅给可信的工作流及提交审批。
4. 签名作业使用独立 runner，下载构建产物，核对证书指纹，生成 APK 和 SHA-256，创建 GitHub Release 草稿。下载草稿，运行 sha256sum -c 和 apksigner verify --verbose --print-certs，再次核对证书、签名及升级安装。
5. 维护者检查更新记录与附件后手动发布。若失败，保留原正式版，修复问题并递增版本。不要覆盖已分发的 APK、复用已发布的版本号或移动已发布标签。
