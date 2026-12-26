# Offline catalog compiler

## Responsibilities

This Gradle subproject runs on the host JVM.
Use Kotlin/JVM and the pinned dependencies in [build.gradle](build.gradle).
Do not depend on the Android runtime or an external service.
Read [Catalog.kt](src/main/kotlin/Catalog.kt) for validation and output contracts.
Read [Import.kt](src/main/kotlin/Import.kt) only for historical migration.

## Inputs and outputs

The [icon directory](../icons) is the maintained source.
The active version comes from [version.properties](../app/version.properties).
Resolve paths relative to the Gradle project, never a developer home.
Generate only beneath packtools/build/generated/icons.
Keep assets and Android XML synchronized.
Retain raw appfilter support for older launchers.
Keep index rows aligned with all visible icons.
Preserve alphabetical groups and the a-number convention.
Calendar actions and static mappings may share the same component.
Different defaults within one mapping type are invalid.

## Design constraints

Validate inputs before clearing the previous output.
Sort paths and maps explicitly. Never use filesystem order.
Keep timestamps, device paths and machine locale out of generated files.
Use UTF-8 for all JSON, XML and reports.
Avoid generated output in source control.
When adding an input, declare its Gradle dependency and update the guides.
Use the same validation path for validateIcons and generateIcons.
Keep the importer isolated from the normal preBuild path.
Pass the original APK via `-PlegacyApk` as described in the [migration guide](../docs/MIGRATION.md).
The importer checks a fixed reference APK digest and writes only into build/imported.
Never copy its output over maintained contributions.

## Tests and commands

Run at repository root.

```sh
./gradlew :packtools:test validateIcons
./gradlew generateIcons iconReport
./gradlew :app:testDebugUnitTest
```

Extend [fixture tests](src/test/kotlin/CatalogTest.kt) for new rules.
Test invalid inputs and repeatable generation, including rejection before output changes.
Check the packaged result with [verify-apk.py](../tools/verify-apk.py).
Keep the [migration report](../docs/MIGRATION.md) specific to the baseline.
Document new compatibility exceptions in the PR.
