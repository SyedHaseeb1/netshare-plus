# `iosApp` (Xcode project, not a Gradle module)

A placeholder iPhone app. It cannot connect yet, and per the README it has never been built in Xcode.

## Tree

```
iosApp/
  iosApp.xcodeproj/project.pbxproj
  iosApp/NetShareApp.swift
```

## NetShareApp.swift

[File](../../../iosApp/iosApp/NetShareApp.swift). `struct NetShareApp: App` (line 4, `@main`); `body` (line 5) shows the text "Connecting from this iPhone is not built yet." Imports only SwiftUI, so no shared code is called.

## project.pbxproj

[File](../../../iosApp/iosApp.xcodeproj/project.pbxproj). Hand-sized project file.

| Line | Content |
|---|---|
| 11 | "Build Shared" script phase: `./gradlew :shared:embedAndSignAppleFrameworkForXcode` |
| 15 | Target `iosApp` |
| 19-35 | Debug settings (36-52 Release): bundle id `app.netshareplus`, iOS 16.0, version 0.2, links framework `Shared` from `shared/build/xcode-frameworks` |

## Relation to other modules

The framework comes from [`:shared`](../shared/README.md) iOS targets (`shared/build.gradle.kts:14-19`): `commonMain` only. `:ui` has no iOS target. There are no `expect`/`actual` pairs and no Network Extension; both are only planned in the [KMP spec](../../superpowers/specs/2026-12-31-kmp-design.md).
