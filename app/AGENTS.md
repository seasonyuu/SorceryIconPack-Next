# Android app

## Entry points

The install ID is io.github.seasonyuu.sorceryiconpack.
The source namespace is com.sorcerer.sorcery.iconpack.
Keep them distinct in explicit intents and launcher mappings.
See [the manifest](src/main/AndroidManifest.xml) for exported entry points.
The Kotlin sources live in the [application package](src/main/java/com/sorcerer/sorcery/iconpack).

- SorceryApplication restores the saved night mode before AppCompat attaches activity contexts.
- MainActivity handles browsing, settings, icon previews and launcher picker results.
- IconModel loads the repository on Dispatchers.IO.
- IconRepository owns component matching, search and tabs.
- Launchers builds package-scoped third-party intents.
- IconRequestActivity prepares user-selected, local-only request text.

## Implementation conventions

Use Kotlin with XML ViewBinding, ViewModel and lifecycle-aware flows.
Scope background work to the appropriate lifecycle.
Keep filesystem and package discovery work off the UI thread.
Support API 21 onwards. Guard newer platform calls.
Use [default strings](src/main/res/values/strings.xml) and [Chinese strings](src/main/res/values-zh/strings.xml).
Check edge-to-edge insets, large text, keyboard and dark mode.
Keep icon names available to screen readers even when labels are hidden.

## Compatibility

Preserve launcher discovery actions even when the app itself never sends them.
Use the Next package in android.resource URIs.
Return one bitmap in the icon extra, the shortcut resource ID and the URI.
A second bitmap extra can exceed the transaction limit.
Test selecting an icon after a search with a single tap.
When changing the app identity check shortcuts, theme metadata and self-mappings.
Do not reintroduce network, storage or package enumeration permissions.
Only open the public issue form on user action. Never append installed packages to the URL.

## Tests

Run from the repository root with the configured Android SDK.

```sh
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
python3 tools/verify-apk.py app/build/outputs/apk/debug/app-debug.apk
```

Install the debug APK on a disposable emulator, then run
`tools/test-picker.sh emulator-5554` with the actual serial.
Check search by alias and package, installed filtering, drawer actions and copy preview.
Check an external launcher separately when modifying apply behavior.
See [release acceptance](../docs/RELEASE.md) before distributing an APK.

## Signing

Both variants automatically share the configured local key outside Git.
Use `-PsignRelease=false` for unsigned release checks. GitHub Actions builds unsigned
release APKs by default. Keep signed debug APKs private. Never initialize a new
production identity for testing. Use a temporary `SORCERY_SIGNING_DIR` for
[signing tests](../docs/RELEASE.md) and verify the APK certificate with apksigner.
