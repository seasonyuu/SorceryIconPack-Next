# 4.6.8012 → Next

常规构建无需原版 APK。仅在重建历史数据时，指定原版 4.6.8012 APK 的绝对路径或相对于仓库根目录的路径。

```sh
./gradlew importLegacyIcons -PlegacyApk=/path/to/4.6.8012.apk
```

导入前会校验原版 APK 的 SHA-256。输出位于 `packtools/build/imported`，可安全删除。请勿用导入结果覆盖当前图标。

迁移时已按字节核对全部 1,764 张 PNG。原包 17 个大写 .PNG 扩展名已规范化，原版列表漏收的 17 张一并恢复。仅 _readme 隐藏。

原始 assets/appfilter.xml 有 2,534 条记录。去除 9 条完全重复记录、按原版 PackageUtil 的最后一次赋值处理两组冲突后，保留 2,499 个普通组件、12 个特殊动作和 12 个日历组件（9 套前缀）。具体调整如下。

- `:CONTACTS` 的 contracts 拼写错误修正为 contacts。
- `com.android.calendar/com.android.calendar.homepage.AllInOneActivity` 采用 xiaomi_calendar_，仍保留 google_calendar_ 的整套图片及其他组件。
- `com.android.contacts/com.oneplus.contacts.activities.OPDialtactsActivity` 采用 oneplus_dialer，仍保留 dialer。
- Next 另加独立应用自身的映射。原包名对应的历史入口仍然保留。
