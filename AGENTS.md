# Sorcery Icons Next — Agent Guide

## Project overview

Sorcery Icons Next is an independently maintained, offline Android icon pack.
Users browse images and select them in compatible launchers.
Contributors submit PNG artwork with searchable metadata and launcher components.
Preserve SorcererXW's attribution, artwork and the [GPL v2 license](LICENSE).

The repository is [seasonyuu/SorceryIconPack-Next](https://github.com/seasonyuu/SorceryIconPack-Next).
Its base branch is `master`. Keep issue, branch, PR and release operations in this repository.
The original SorceryIconPack is historical context. Never push or open a PR upstream.

Start with the nearest applicable guide. These are complementary to this file.

- [Android application](app/AGENTS.md)
- [Artwork and mappings](icons/AGENTS.md)
- [Offline generator](packtools/AGENTS.md)

## Repository structure

- [app](app) contains the runtime, Android resources, manifest and tests.
- [icons](icons) owns editable images, mappings, special cases and release lists.
- [packtools](packtools) is a host JVM CLI invoked through Gradle.
- [legacy](legacy/README.md) preserves isolated code for historical reference.
- [tools](tools) contains APK checks and a separate picker client.
- [Workflows](.github/workflows) validate changes and build release drafts.
- [Usage](docs/USAGE.md) covers browsing, customization and icon requests.
- [Architecture](docs/ARCHITECTURE.md) describes component matching and output consumers.
- [Migration notes](docs/MIGRATION.md) record exceptions in the 4.6.8012 data.

## Architecture and data flow

1. A PNG and a same-stem JSON record define each stable icon ID.
2. PackTools validates mappings, artwork, variants, calendars and release lists.
3. The generator writes resources into `packtools/build/generated/icons`.
4. Android merges the generated res and assets trees on preBuild.
5. Launchers use the generated XML. The app reads the JSON index locally.
6. The activity returns a selected bitmap, resource ID and URI to external callers.

Do not edit or commit generated resources. Change inputs or the generator instead.
Image names are an API. Static analysis cannot see all name-based references.
Do not remove icons based on Android Lint UnusedResources warnings.
Resource shrinking must preserve all launcher-visible resources.

## Build environment

Use JDK 21, Android SDK Platform 35, Build Tools 35.0.0 and the Gradle wrapper.
Point ANDROID_HOME to the SDK or set sdk.dir in an untracked local.properties.
The Python verification tools expect ANDROID_HOME.
Use Python 3, Git and Bash for the repository checks.
On a fresh checkout allow dependency downloads on the first Gradle invocation.
Use offline mode only when caches are populated.
The default build needs neither a cloud API key nor production signing material.

## Common commands

Run at repository root. Prefer the smallest relevant check while iterating.

```sh
git status -sb
./gradlew validateIcons
./gradlew -q iconReport
./gradlew generateIcons
./gradlew :packtools:test
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleDebug
./gradlew -PsignRelease=false clean build
python3 tools/verify-apk.py app/build/outputs/apk/debug/app-debug.apk
python3 tools/verify-apk.py --release app/build/outputs/apk/release/app-release-unsigned.apk
python3 tools/check-guides.py
git diff --check
```

Run the [Android smoke suite](tools/test-android.py) with an explicit fresh
emulator serial, API level and signed APK. It includes the picker test.
Use the [picker test](tools/test-picker.sh) only on a disposable emulator.
It installs a test caller and simulates a tap. Pass its exact emulator serial.
Never infer a target from the first connected device.

## Common tasks

### Add or replace artwork

1. Read the [design rules](docs/ICON_GUIDELINES.md).
2. Search existing components before choosing a new ID.
3. Add a PNG and matching JSON, or replace an existing PNG in place.
4. Validate and inspect output with the [contribution steps](docs/CONTRIBUTING_ICONS.md).
5. Attach a preview and explain source rights in the PR.

### Repair a mapping

Get the actual launcher component, including aliases, from the request screen or adb.
Look for an existing owner in the mapping directory.
Preserve earlier working components when adding another activity.
Do not guess an activity based on a package name.
Describe any deliberate remapping in the PR.

### Change Android behavior

Use Kotlin, XML ViewBinding and lifecycle-aware flows.
Locate the code path through the module guide.
Keep search, selection and detail views functional offline.
Include a regression test when fixing parsing, matching or UI state.
Test the relevant launcher entry point when changing the manifest or picker.
Verify the packaged app in addition to tests of source data.

### Modify PackTools

Add small fixture tests for validation and generated output.
Show that repeated generation produces the same bytes.
Confirm no changes to the tracked icon source directories after a build.
Keep the original APK optional for normal builds.

## Testing and verification

Verify the affected Gradle tasks before committing.
Use a clean build after changes to paths, plugins or source sets.
Run actionlint after workflow edits and inspect the actual GitHub checks.
Keep PR routing in `tools/pr_checks.py` and test both planned and skipped
jobs. Keep the Required checks job unconditional for master PRs.
Run `python3 -B -m unittest discover -s tools -p test_pr_checks.py`.
For icon review tests and offline previews use the Pillow environment
in the [contribution guide](docs/CONTRIBUTING_ICONS.md).
For visual work, capture the changed screens in light and dark modes.
For a release, verify the API matrix and two actual launchers.
A synthetic picker client covers the result contract only.
Verify downloaded draft assets with `python3 tools/verify-apk.py --signed`
followed by the APK path. Keep the .sha256 file next to it and set CERT_SHA256
in the environment as described in the release guide.
Record which checks passed and which were unavailable.

## Git and pull requests

Check the worktree and avoid mixing unrelated changes.
Create focused branches under codex/ when working as an agent.
Separate artwork imports, infrastructure, runtime behavior and documentation.
Use explicit paths for staging. Inspect the staged diff before committing.
Follow the [commit conventions](CONTRIBUTING.md#提交规范). Use a Chinese
Conventional Commit subject with an optional module scope.
Use `git commit --signoff` for the configured committer. Keep Git author and
committer settings intact. For each agent-run commit, identify the agent
actually executing the commit from its current runtime. Pass its documented
or user-provided identity via `--trailer "Co-authored-by: Name <email>"`.
Never default to a particular agent, infer identity from history, or invent
an address. Ask if no reliable identity is available. Preserve existing
credits on amend and check `git log -1 --format=%B` for missing or duplicate trailers.

Use the [PR template](.github/pull_request_template.md).
Use gh CLI and specify the target repository explicitly.

```sh
git remote get-url origin
gh pr list -R seasonyuu/SorceryIconPack-Next
```

Push, merge and publish only within the user's authorized scope.
Avoid history rewrites, especially for LFS adoption.
Do not silently change the application identity or signing certificate.

## Security and privacy

Keep credentials out of source, build logs, test fixtures and chat.
Do not restore historical endpoints, telemetry or TLS bypasses.
Never automatically submit a user's installed package list.
The request UI lets the user preview and manually copy selected entries.
Prefer package visibility queries limited to launcher activities.
Local Debug and Release share the configured certificate. Keep Debug builds private.
Sign distributed builds in the protected release environment.
Follow the [release guide](docs/RELEASE.md) and require human publication.

## Documentation maintenance

Treat these guides as current operating instructions.
When a command, directory or behavior changes, update its nearest guide in the same PR.
Keep user-facing contributor and maintenance documentation in Chinese.
Keep agent instructions in English and link to additional detail.
Keep future work separate from implemented commands.
See [contributing](CONTRIBUTING.md) and the [release guide](docs/RELEASE.md).
