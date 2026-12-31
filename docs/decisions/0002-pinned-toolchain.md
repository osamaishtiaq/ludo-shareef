# 0002: Toolchain pinned to Android Studio 2025.1

**Status:** accepted, 2026-12-31

**Context.** The development machine has Android Studio 2025.1 (Narwhal), SDK 36 and Gradle 8.13.
Newer releases exist (AGP 9.5, Kotlin 2.5, Compose 2026.12), but this Studio cannot sync AGP newer than 8.12.

**Decision.** AGP 8.12, Gradle 8.13, Kotlin 2.2, compileSdk 36, and the AndroidX versions that accept SDK 36.
Exact numbers are in `gradle/libs.versions.toml`.

**Revisit** when Android Studio is updated. Move Studio, SDK, AGP, Gradle and Kotlin together, in one change.
