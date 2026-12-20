# Android app

## Entry points

The install ID is io.github.seasonyuu.sorceryiconpack.
The source namespace is com.sorcerer.sorcery.iconpack.
Keep them distinct in explicit intents and launcher mappings.
See [the manifest](src/main/AndroidManifest.xml) for exported entry points.
The Kotlin sources live in the [application package](src/main/java/com/sorcerer/sorcery/iconpack).

- SorceryApplication owns appearance settings. Before API 31, restore AppCompat night
  mode before activities attach. On API 31+, persist per-app night mode through
  UiModeManager so the system can theme the next starting window.
- MainActivity handles browsing, icon previews and launcher picker results.
- AboutDialog shows the visible catalog count and separate Next and original credits.
  Keep each GitHub repository link in its own credits section and only Close in the footer.
- SettingsActivity opens from the drawer and picker. Keep it private and refresh both
  catalog and search labels when MainActivity resumes after settings changes.
- TabLayoutMediator links Material tabs to ViewPager2. CatalogPages saves each grid's
  scroll position by category ID. Icons binds both catalog and search cells.
- IconPreview animates the tapped icon and its visible label in the catalog or search.
  Only Installed passes matched launcher entries to the preview. Keep the pack icon
  as the shared element on the right. Load the original on demand and cancel on
  switch or dismissal. Test rapid switching and missing activities in both themes.
  Fade in non-shared text during the second half of entry. Keep picker results immediate.
  Check Back during entry, outside taps and Close with animations slowed.
  Keep the preview scrim on the edge-to-edge activity decor. In both themes,
  compare status and navigation bar backgrounds before, during and after single
  and Installed previews. Both must dim with the grid and fully recover on exit.
- IconModel loads the repository on Dispatchers.IO.
- IconRepository owns component matching, search and tabs.
  Keep explicit topic labels separate from prefix labels so IDs like
  ai_type_keyboard do not implicitly join the AI tab.
- Installed prefers exact components and falls back only to a unique icon ID per package.
  Keep installed-name search and request eligibility based on exact components.
- SearchPanel animates the title card into a global search surface. Keep its result list separate from the browsing grid and lock the drawer while searching.
- IconRepository.tabKeys provides the default order (New, Installed, All, then
  categories, with All first when New is empty). Build headings only for All.
- HomeTabsActivity manages visibility and order for browsing and external picking.
  HomeTabs stores stable IDs in display preferences, keeps hidden positions,
  requires one visible tab and appends new categories as visible. Reset only these
  preferences. Keep global search independent of visibility.
- Open the first visible tab on cold start. On return from settings, preserve the
  selected ID and grid position or fall back to the first visible tab if hidden.
  Test drag, handle menu, switch, reset, rotation and upgrade reconciliation.
- Unfiltered All uses the generated icon_pack array for full-width headings. Search and other tabs stay flat.
- Launchers builds package-scoped third-party intents.
- IconRequestActivity prepares user-selected, local-only request text.

## Implementation conventions

Use Kotlin with XML ViewBinding, ViewModel and lifecycle-aware flows.
Scope background work to the appropriate lifecycle.
Keep filesystem and package discovery work off the UI thread.
Support API 21 onwards. Guard newer platform calls.
Use [default strings](src/main/res/values/strings.xml) and [Chinese strings](src/main/res/values-zh/strings.xml).
Check edge-to-edge insets, large text, keyboard and dark mode.
Check both label settings in the catalog and search results. Keep icon names
available to screen readers even when labels are hidden.

## Compatibility

Preserve launcher discovery actions even when the app itself never sends them.
Use the Next package in android.resource URIs.
Return one bitmap in the icon extra, the shortcut resource ID and the URI.
A second bitmap extra can exceed the transaction limit.
Slow down animations on a disposable emulator and open and close search.
The tab background and indicator should move with the labels, leaving no stationary strip.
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
Check search by alias and package, installed filtering and copy preview.
On vivo with Sorcery applied, open Bilibili under Installed. The left image
must show the app's own artwork and the right image the Sorcery TV icon.
Load the declared component icon from the app's resources. On vivo,
PackageManager.getActivityIcon can return the themed icon for both sides.
On Request icons, toggle the unmatched filter and rotate after selecting apps.
The default filter excludes every mapped package, including unmatched launcher aliases.
In the full list, only unmapped components are selectable. Hidden entries must never reach the preview.
Scroll All to a section boundary, swipe to Installed, then tap a distant tab.
Return to All and check that the same row is visible. Repeat after a theme change.
Scroll the grid in both directions. Only tabs should remain below the status bar
when collapsed. Check cutouts, navigation modes and IME insets in both themes.
Open the drawer by tap and swipe. Back should close it without changing the current tab.
Verify that external picker mode locks the drawer and still returns a selection.
Check an external launcher separately when modifying apply behavior.
See [release acceptance](../docs/RELEASE.md) before distributing an APK.

### Tree intro

MainActivity and the request shortcut use an in-app tree_intro overlay after setContentView.
Only play on a fresh launch, never on recreation or when opening requests from the drawer.
Keep the platform starting window plain. Do not use the SplashScreen API to play or
time the tree. Start the fade from the AnimatedVectorDrawable completion callback.
Skip the intro on API 21–22 and when animations are disabled.

Keep animator-v23 targets in sync with ic_splash_tree and its static end state.
Record launcher taps in both themes. Verify that the tree grows once, the lights appear
before fading, and the status bar icons return to their normal colors. Check the request
shortcut and external picker as well.

### Cold-start theme regression

1. On a disposable emulator with the system in light mode, choose Dark in the app.
2. Force-stop the app and launch it again. Confirm the dark theme survived.
3. Select Follow system. The menu icon and drawer labels must be dark on light
   backgrounds immediately. Keep Settings open after selection. Return to the grid
   and check logcat for WindowLeaked errors.
4. Repeat with the system dark and the app initially set to Light.

## Signing

Both variants automatically share the configured local key outside Git.
Use `-PsignRelease=false` for unsigned release checks. GitHub Actions builds unsigned
release APKs by default. Keep signed debug APKs private. Never initialize a new
production identity for testing. Use a temporary `SORCERY_SIGNING_DIR` for
[signing tests](../docs/RELEASE.md) and verify the APK certificate with apksigner.
