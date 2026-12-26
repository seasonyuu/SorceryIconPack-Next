# 发布 Sorcery Icons Next

仓库中的 `app/release/app-release.apk` 是原版迁移样本，请勿将它作为 Next 发布。

## 初始化本地签名

仅在首次创建 Next 签名身份时运行一次。已有密钥请恢复原备份，重新生成的密钥无法覆盖升级旧版。

```sh
python3 tools/init-signing.py
```

脚本使用 JDK 21 的 keytool 生成 RSA 4096 位密钥、随机密码和证书指纹。默认目录为 `~/.config/sorcery-icons-next/signing`，已存在时拒绝覆盖。自定义时先设置环境变量 `SORCERY_SIGNING_DIR` 为仓库外的绝对路径，后续构建沿用该设置。

- `release.p12` 包含私钥，别名为 `sorcery-next`。
- `signing.properties` 含明文密码和证书 SHA-256。PKCS12 的两个密码相同。

立即将两个文件加密离线备份，并单独保存证书指纹。不要上传目录、输出密码或在不可信代码上执行签名构建。初始化只写本机，不修改 GitHub。

## 本地签名验证

本机配置完成后，重新同步 Android Studio。直接运行 Debug 和构建 Release 都会使用同一把密钥。两者包名一致，覆盖安装仍需满足系统的版本要求。之前用默认调试证书安装的版本需先卸载，卸载会清除该应用数据。Debug 允许调试，仅限本机使用，请勿分发。

```sh
./gradlew --no-daemon --no-configuration-cache -PsignRelease=true :app:assembleDebug :app:assembleRelease
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --print-certs app/build/outputs/apk/debug/app-debug.apk
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
```

核对两个 APK 的 SHA-256 证书指纹与离线记录一致。签名参数同时控制两个构建类型。

- 默认自动检测。配置目录存在或指定了 `SORCERY_SIGNING_DIR` 时，缺少文件或指纹不符会中止构建。
- `-PsignRelease=true` 强制要求本地签名配置。
- `-PsignRelease=false` 跳过本地签名配置。此时以及本机没有配置目录、GitHub Actions 默认构建时，Debug 使用默认调试证书，Release 输出 `app-release-unsigned.apk`。正式发布仍在受保护环境中单独签名。

## GitHub 发布

只在 seasonyuu/SorceryIconPack-Next 操作。发布之前先确认仓库 Settings → Environments → release 限制为标签 v* 且需维护者审批。正式私钥由维护者保存在离线备份中，首次发布前配置以下环境项。

| 项目 | 内容 |
|---|---|
| Secret KEYSTORE_BASE64 | 仅含正式密钥的 JKS 或 PKCS12 文件，单行 Base64 |
| Secret STORE_PASSWORD | 密钥库口令 |
| Secret KEY_ALIAS | 正式密钥别名 |
| Secret KEY_PASSWORD | 私钥口令 |
| Variable CERT_SHA256 | 独立核对的签名证书 SHA-256，十六进制，无冒号 |

使用上述脚本时，KEYSTORE_BASE64 来自 release.p12，其余四项取自 signing.properties。可在确认备份后通过 gh CLI 单独配置。下列命令会写入远端，请先核对环境和证书，避免覆盖已有密钥。

```bash
(
  set -eo pipefail
  dir="${SORCERY_SIGNING_DIR:-$HOME/.config/sorcery-icons-next/signing}"
  repo=seasonyuu/SorceryIconPack-Next
  base64 < "$dir/release.p12" | tr -d '\n\r' | gh secret set KEYSTORE_BASE64 -R "$repo" --env release
  grep -E '^(KEY_ALIAS|KEY_PASSWORD|STORE_PASSWORD)=' "$dir/signing.properties" | gh secret set -R "$repo" --env release --env-file -
  gh variable set CERT_SHA256 -R "$repo" --env release --body "$(sed -n 's/^CERT_SHA256=//p' "$dir/signing.properties")"
)
```

缺失配置时签名步骤应失败。不要使用调试密钥发布，不把凭据放在仓库、日志或对话里。不要在没有备份的情况下开始首次发布。后续版本必须使用相同证书。

## Android 多版本验收

手动运行 Android CI 和推送发布标签都会调用同一个矩阵，覆盖 API 21、27、33、35、36。每个作业下载本次构建的同一份未签名 Release，使用临时密钥签署测试副本。矩阵无权读取正式密钥。PR 按[变更范围](../CONTRIBUTING.md#pr-自动检查)选择模拟器，合入 master 后仍运行构建和静态检查。

本地复测请使用全新的、可丢弃的中英文模拟器，保留默认分类，明确指定序列号、实际 API 和已签名 APK。例如在 API 33 上运行以下命令。

```sh
python3 tools/test-android.py emulator-5554 33 app/build/outputs/apk/release/app-release.apk
```

脚本安装并冷启动应用，检查「已安装」原图加载、「全部」预览、搜索结果预览和关闭，再调用独立选图客户端。客户端检查返回位图为 256×256、资源 ID 有效且与 URI 一致。仍需在两款真实桌面上验证识别、应用、手选，并检查浅深色界面。已有 Next 正式版时，另外保留旧版数据做覆盖升级测试。

## 正式签名与草稿验收

1. 手工提高 app/version.properties 的 VERSION_CODE，更新 VERSION_NAME 和两份 themeinfo.xml 及 themecfg.xml 版本信息。在 `icons/releases/版本号.json` 中用 `added` 和 `updated` 分别记录新增和重绘的图标 ID，供「最近更新」展示。动态日历有独立代表图标时只列代表图标，跳过每日变体。将变更通过本仓库 PR 合并到 master。
2. 手动运行上述矩阵并完成真实桌面验收。
3. 在已通过测试的 master 提交上创建形如 v5.0.0 的版本标签并只推送该标签到 origin。标签触发 build 作业，验证提交为 master 的祖先、版本匹配、测试和 APK 内容。矩阵全部成功后才能进入 release 环境。仅给可信的工作流及提交审批。
4. 独立签名作业核对未签名包 SHA-256，签名后检查唯一签名人、证书指纹、v1 和 v2 签名，并逐项比较签名前后除签名记录外的文件内容。创建草稿后自动重新下载 APK 和校验文件，逐字节对比、核对 SHA-256 并再次验签。即使草稿已生成，作业失败时也禁止发布。
5. 把两个附件下载到同一个目录，切换到对应标签后从仓库根目录运行核验。使用独立保存的可信证书指纹（64 位十六进制，无冒号），替换示例版本号和路径。检查包名、版本、SDK、调试标志、资源和映射，使用草稿 APK 复测安装和升级。

```sh
export CERT_SHA256="$(gh variable get CERT_SHA256 -R seasonyuu/SorceryIconPack-Next --env release)"
python3 tools/verify-apk.py --signed ~/Downloads/Sorcery-Icons-Next-v5.0.0.apk
```

6. 维护者核对并编辑草稿中的发布说明，检查附件后手动发布。若失败，保留原正式版，修复问题并递增版本。不要覆盖已分发的 APK、复用已发布的版本号或移动已发布标签。
