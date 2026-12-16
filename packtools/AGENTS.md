# Generator
Use Kotlin/JVM with deterministic sorting and explicit UTF-8. Run ./gradlew :packtools:test validateIcons generateIcons.
Keep importLegacyIcons isolated from normal compilation. Never write generator outputs into icons or app/src.
Preserve raw, XML and asset launcher formats. Test malformed input and repeated generation.
