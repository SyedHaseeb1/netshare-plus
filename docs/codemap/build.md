# Root build, config, docs and prototypes

Everything outside the modules. Module maps: [shared](shared/README.md), [ui](ui/README.md), [desktopApp](desktopApp/README.md), [iosApp](iosApp/README.md), [androidApp](androidApp/README.md).

There is no CI configuration (no `.github/` or other pipeline file) and no version catalog: versions are written inline in the build files.

## Module graph

```
androidApp  --> ui --> shared
desktopApp  --> ui --> shared
androidApp  --> shared
iosApp (Xcode project) --> shared.framework ("Shared")
```

## Where to change a version or setting

| What | Where |
|---|---|
| Module list, repositories | [settings.gradle.kts](../../settings.gradle.kts):1-9 |
| Kotlin 2.4.20, AGP 9.4.0, Compose 1.12.2 plugin versions | [build.gradle.kts](../../build.gradle.kts):1-8 |
| Gradle 9.6.0 | [gradle-wrapper.properties](../../gradle/wrapper/gradle-wrapper.properties) |
| Daemon JDK 25 (foojay download URLs per OS) | [gradle-daemon-jvm.properties](../../gradle/gradle-daemon-jvm.properties) |
| Coroutines 1.11.0 | [shared/build.gradle.kts](../../shared/build.gradle.kts):23 |
| Compose libraries, material3 1.9.0, koin-compose-viewmodel 4.2.2 | [ui/build.gradle.kts](../../ui/build.gradle.kts):60-64 |
| compileSdk 37, minSdk 29 | [shared](../../shared/build.gradle.kts):9-10, [ui](../../ui/build.gradle.kts):51-52, [androidApp](../../androidApp/build.gradle.kts) |
| Desktop app version 0.2.0 | [desktopApp/build.gradle.kts](../../desktopApp/build.gradle.kts):87 and [DesktopPlatform.kt](../../desktopApp/src/main/kotlin/app/netshareplus/desktop/DesktopPlatform.kt):20-21 |
| Android version 0.2 (code 2) | [androidApp/build.gradle.kts](../../androidApp/build.gradle.kts) |
| iOS version 0.2 | [project.pbxproj](../../iosApp/iosApp.xcodeproj/project.pbxproj):28,45 |

## Files

| File | Purpose |
|---|---|
| [settings.gradle.kts](../../settings.gradle.kts) | Repositories (`FAIL_ON_PROJECT_REPOS`), root name `NetSharePlus`, includes `:shared :ui :androidApp :desktopApp` (line 9) |
| [build.gradle.kts](../../build.gradle.kts) | Declares plugin versions with `apply false` |
| [gradle.properties](../../gradle.properties) | 3 GB daemon heap, AndroidX, turns off the default KMP hierarchy template (line 4) because `shared` wires `jvmShared` itself |
| `gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.jar` | Stock Gradle wrapper (the jar is binary) |
| [.gitignore](../../.gitignore) | `.gradle/ .kotlin/ .idea/ build/ local.properties *.iml` |
| [.gitmodules](../../.gitmodules) | Submodule `hev-socks5-tunnel` at `androidApp/src/main/jni/hev-socks5-tunnel`. The submodule's section name still says `app/src/main/jni/...` |
| `local.properties` | Untracked, local SDK path |
| [.run/desktop.run.xml](../../.run/desktop.run.xml) | IDE run configuration: `:desktopApp:run` |
| [.run/ios.run.xml](../../.run/ios.run.xml) | IDE run configuration: `:shared:compileKotlinIosSimulatorArm64` (compile only) |

## Scripts (they live inside modules)

| Script | Documented in |
|---|---|
| `desktopApp/src/main/resources/hotspot.sh`, `tunnel.sh` | [desktopApp/scripts.md](desktopApp/scripts.md) |
| `desktopApp/tunnel-test.sh` | [desktopApp/tests.md](desktopApp/tests.md) |

## Commands

| Command | Effect | Defined at |
|---|---|---|
| `./gradlew test` | Includes `:shared:desktopTest` through a `test` task | [shared/build.gradle.kts](../../shared/build.gradle.kts):39 |
| `./gradlew assembleDebug-internal` / `assembleRelease-pub` | APKs (native tunnel built by `buildTunnel`) | [androidApp/build.gradle.kts](../../androidApp/build.gradle.kts) |
| `./gradlew :desktopApp:run` | Run the desktop app | Compose plugin |
| `copyAndroidApp` (runs before desktop resources) | Builds `release-pub` and bundles it in the desktop app | [desktopApp/build.gradle.kts](../../desktopApp/build.gradle.kts):45 |
| `./gradlew :desktopApp:setupLinux` | Per-user install | [desktopApp/build.gradle.kts](../../desktopApp/build.gradle.kts):109 |
| `./gradlew :desktopApp:tunnelTest` | End to end tunnel test | same file:147 |
| `./gradlew :desktopApp:render -Pinto=DIR` | Screens to PNG | same file:161 |

## Documents

| File | Content | Note |
|---|---|---|
| [README.md](../../README.md) | Features, usage, how it works, build, limits | See [oddities](desktopApp/README.md#oddities-and-risks) on the Windows claim |
| [docs/design.md](../design.md) | Original design note | Out of date: says KMP was rejected, and lists `activities/`, `fragments/`, `di/` layout of the Android-only app |
| [KMP spec](../superpowers/specs/2026-12-31-kmp-design.md) | Multiplatform intent | Differs from code: ViewModels and screens are in `ui`, not `shared`; desktop sharing was a non-goal but exists |
| [KMP plan 1](../superpowers/plans/2026-12-31-kmp-1-shared-foundation.md) | Steps that created `shared` | Historical |
| `docs/screenshots/0.2/*.png` | README images | Binary, not reviewed |

## Design prototypes (`design/`)

Standalone HTML mock-ups with inline CSS and JS. Not part of any build. Each has a side panel to switch palette, theme and state, and accepts URL hash flags.

| File | Lines | What it shows |
|---|---|---|
| [index.html](../../design/index.html) | 185 | First prototype: Home, Devices, Guide, Settings. JS `pick`, `paint` (lines 163-168) |
| [v2.html](../../design/v2.html) | 223 | Glass cards, orb button, route diagram, QR bottom sheet |
| [v3.html](../../design/v3.html) | 290 | Adds Share / Get internet switch and the join states idle, scan, busy, done |
| [v4.html](../../design/v4.html) | 314 | Light theme default, theme selector, "VPN mode" pill. [Theme.kt](../../ui/src/commonMain/kotlin/app/netshareplus/presentation/theme/Theme.kt):11 says its accents came from here |
| [v5.html](../../design/v5.html) | 301 | Matches app 0.2. JS `render()` is the whole state machine; `joinTo()` fakes connect steps |

The prototypes contain made-up sample network names and passwords.
