# KMP 1: Shared Foundation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Split the Android app into `shared` (platform-free logic and proxy) and `androidApp`, behaving exactly as before.

**Architecture:** `shared` has `commonMain` (domain), an intermediate `jvmShared` (proxy, `java.net` code) used by `androidMain` and `desktopMain`. UI, hotspot and VPN stay in `androidApp`.

**Tech Stack:** Kotlin 2.4.20, AGP 9.4.0 (`com.android.kotlin.multiplatform.library`), Gradle 9.6.0, coroutines 1.11.0.

**Spec:** docs/superpowers/specs/2026-12-31-kmp-design.md

## Roadmap (one plan each, written when the previous one is done)
1. **This plan:** shared foundation.
2. Linux receiver: theme, components and join screen move to Compose Multiplatform 1.13.0; TUN, routes, DNS.
3. Windows receiver: Wintun.
4. iOS code: app, Network Extension. Untested on Linux.

## Global Constraints
- Branch `kmp`. Never commit: stage, then give the user the commit command.
- `applicationId` `app.netshareplus`, package names, minSdk 29, targetSdk 36, compileSdk 37: unchanged.
- Build types stay `debug-internal` and `release-pub`.
- `commonMain` has no `java.*` or `android.*` imports (iOS compiles it later).
- Logs never contain site names, visited addresses or passwords.
- Verify on phones through logs, never screenshots.

## Review Focus
1. Updating over the installed app: saved theme, hotspot name/password and typed details survive.
2. The `release-pub` APK: native tunnel still found by its JNI class name.
3. A path with spaces: the native build still works from its copy.
4. Sharing with the screen off: the service and locks behave as before.
5. A clean clone: the submodule resolves at its new path.

---

### Task 1: Modules and domain

**Files:**
- Modify: `settings.gradle.kts` (include `:shared`, `:androidApp`), `build.gradle.kts`, `README.md` (paths), `.gitmodules`
- Move with `git mv`: `app/` → `androidApp/` (check `.gitmodules` points to `androidApp/src/main/jni/hev-socks5-tunnel`)
- Create: `shared/build.gradle.kts`
- Move: `androidApp/src/main/java/app/netshareplus/domain/` → `shared/src/commonMain/kotlin/app/netshareplus/domain/`
- Move and convert to `kotlin.test`: `HotspotTest`, `CustomHotspotTest`, `HotspotTypedTest`, `LinkInfoTest`, `TrafficTest` → `shared/src/commonTest/kotlin/app/netshareplus/domain/`

**Interfaces:**
- Produces: Gradle `:shared` with targets `android { namespace = "app.netshareplus.shared" }` and `jvm("desktop")`; `api` of `kotlinx-coroutines-core:1.11.0`; `commonTest` uses `kotlin("test")`. All domain names unchanged.

- [ ] **Step 1: Record the baseline.** `./gradlew test` passes; note the number of tests.
- [ ] **Step 2: Move and configure** as listed. Root adds `org.jetbrains.kotlin.multiplatform` 2.4.20 and `com.android.kotlin.multiplatform.library` 9.4.0, `apply false`. `androidApp` adds `implementation(project(":shared"))`.
- [ ] **Step 3: Verify.** `./gradlew :shared:desktopTest :androidApp:assembleDebug-internal test` → BUILD SUCCESSFUL, same total of distinct tests as Step 1.
- [ ] **Step 4: Stage** and give the user the commit command: `refactor: add shared module and move domain`.

### Task 2: Platform-free formatting

**Files:**
- Move: `util/Formatters.kt` → `shared/src/commonMain/kotlin/app/netshareplus/util/Formatters.kt`
- Test: `shared/src/commonTest/kotlin/app/netshareplus/util/FormattersTest.kt`

**Interfaces:**
- Produces: `fun Long.toReadableSize(): String`, `fun Long.toReadableSpeed(): String` (unchanged).

- [ ] **Step 1: Write the test** (keeps today's output):

```kotlin
@Test fun sizes() {
    mapOf(0L to "0 B", 999L to "999 B", 1_000L to "1.0 KB", 1_250_000L to "1.3 MB",
        99_960_000L to "100.0 MB", 150_000_000L to "150 MB", 1_200_000_000L to "1.2 GB")
        .forEach { (bytes, text) -> assertEquals(text, bytes.toReadableSize()) }
    assertEquals("1.0 KB/s", 1_000L.toReadableSpeed())
}
```

- [ ] **Step 2: Replace `String.format`/`Locale`** with integer half-up rounding (`kotlin.math.roundToLong`), dot as decimal mark.
- [ ] **Step 3: Verify.** `./gradlew :shared:desktopTest` → PASS.
- [ ] **Step 4: Stage**; commit command: `refactor: platform-free size formatting`.

### Task 3: Proxy and log in `jvmShared`

**Files:**
- Modify: `shared/build.gradle.kts` (source set `jvmShared` between `commonMain` and `androidMain`/`desktopMain`, plus `jvmSharedTest`)
- Move: `data/proxy/{HostSniffer,InternetCheck,ProxyServer,SiteTracker}.kt`, `util/Subnet.kt` → `shared/src/jvmShared/kotlin/app/netshareplus/...`
- Create: `shared/src/jvmShared/kotlin/app/netshareplus/util/AppLog.kt` (delete the Android one)
- Modify: `androidApp/.../NetShareApp.kt`
- Move: `HostSnifferTest`, `SiteTrackerTest`, `ProxyServerTest`, `InternetCheckTest`, `SubnetTest` → `shared/src/jvmSharedTest/kotlin/app/netshareplus/...`
- Test: `shared/src/jvmSharedTest/kotlin/app/netshareplus/util/AppLogTest.kt`

**Interfaces:**
- Produces: `object AppLog { fun init(directory: File, console: (String) -> Unit = ::println); fun add(message: String); fun flush() }`. File `netshare.log`, 512 KB rotation to `.old`, stamp `MM-dd HH:mm:ss.SSS`, as today. `flush()` waits for queued writes. Proxy classes keep their signatures; change `internal` to public where `androidApp` uses them.

- [ ] **Step 1: Write `AppLogTest`:**

```kotlin
@Test fun writesToFileAndConsole() {
    val dir = createTempDirectory().toFile()
    val seen = mutableListOf<String>()
    AppLog.init(dir) { seen += it }
    AppLog.add("sharing: on")
    AppLog.flush()
    assertEquals(listOf("sharing: on"), seen)
    assertTrue(File(dir, "netshare.log").readText().endsWith(" sharing: on\n"))
}
```

- [ ] **Step 2: Run** `./gradlew :shared:desktopTest` → FAIL, `AppLog` unresolved.
- [ ] **Step 3: Move the files and write `AppLog`.** `NetShareApp` calls `AppLog.init(filesDir) { Log.i("NetShare", it) }`.
- [ ] **Step 4: Verify.** `./gradlew :shared:desktopTest test assembleDebug-internal assembleRelease-pub` → BUILD SUCCESSFUL.
- [ ] **Step 5: Verify on a phone.** `adb install -r`, open, start sharing; `adb shell run-as app.netshareplus cat files/netshare.log` shows `sharing: on`; no crash in `adb logcat -d -b crash`; settings kept.
- [ ] **Step 6: Stage**; commit command: `refactor: share proxy and logging with desktop`.
