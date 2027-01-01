# Module `:ui`

The Compose Multiplatform screens, theme, ViewModels, texts and icons of both the Android and desktop apps.

Build file: [ui/build.gradle.kts](../../../ui/build.gradle.kts). Targets: `android` (namespace `app.netshareplus.ui`, Android resources enabled, line 53) and `jvm("desktop")`. Only source set with code: `commonMain`. No iOS target, no tests, no `expect`/`actual`. Resources are generated as the public class `app.netshareplus.ui.Res` (lines 69-72). It exposes `:shared` and Compose libraries as `api`.

## Pages

- [screens.md](screens.md): screens and components
- [viewmodels.md](viewmodels.md)
- [platform-theme-helpers.md](platform-theme-helpers.md): `Platform` interface, theme, labels, modifiers
- [resources.md](resources.md): strings and icons

## Package tree

```
ui/src/commonMain/
  kotlin/app/netshareplus/presentation/
    Platform.kt
    helpers/      Labels.kt ModifierExtensions.kt
    theme/        Theme.kt StatusColors.kt
    viewmodels/   Main, Home, Devices, Sites, Settings
    screens/      AppRoot, HomeScreen, DevicesScreen, SitesScreen, SettingsScreen
      components/ Components, Live, ConnectionCard, DeviceBanner
  composeResources/ values/strings.xml, drawable/*.xml
```

## What an app must provide

1. A Koin module binding the four repositories and five ViewModels ([desktop](../../../desktopApp/src/main/kotlin/app/netshareplus/desktop/Main.kt):76-86, Android `di/AppModules.kt:22-36`).
2. A [`Platform`](platform-theme-helpers.md) through `LocalPlatform` (`DesktopPlatform`, `AndroidPlatform`).
3. `NetShareTheme(palette, dark) { AppRoot() }` (desktop `Main.kt:70`, Android `presentation/activities/MainActivity.kt`, which also applies `MainViewModel.keepScreenOn`).

`AndroidPlatform` also reuses `FrostCard`, `Muted`, `WideButton` and `Res` strings (`scan_prompt`, `background_*`).

## Key runtime flows

Paths are relative to `ui/src/commonMain/kotlin/app/netshareplus/presentation/`.

**Start sharing**
`screens/HomeScreen.kt:98` `platform.rememberStartSharing` -> orb tap :105 -> `viewmodels/HomeViewModel.kt:37` `toggleSharing` -> `client.disconnect()` then `sharing.start()` -> `ShareState` back to `HomeScreen.kt:103`

**Show QR**
`HomeScreen.kt:124` button -> :140 `QrSheet` :169 -> `platform.qr(...)` :177 (the QR text, or the setup page address for No app yet)

**Get internet by scanning**
`HomeScreen.kt:234` `joiner.scan()` -> platform scanner -> `HomeViewModel.onScanned` :45 -> VPN consent (platform) -> `connect` :50 -> `ClientRepository.connect` -> `ClientState` -> `JoinPane` `when` :230

**Get internet by typing**
`HomeScreen.kt:240` `ManualJoin` :277 -> builds `Hotspot` :287-290 -> `platform.save` :303-305 -> `joiner.connect`

**Device joined or left banner**
`screens/AppRoot.kt:65-74` -> `DeviceBanner` :127, hidden after 3.5 s :75-80

**Theme change**
`screens/SettingsScreen.kt:49-51` -> `SettingsViewModel` -> repository flow -> `MainViewModel` -> `NetShareTheme`

## Oddities and risks

- `HomeScreen` calls `viewModel.toggleSharing()` to **stop** directly on the UI thread (:106). On desktop `stop()` can wait up to 10 s for the hotspot script ([DesktopSharing.kt](../../../desktopApp/src/main/kotlin/app/netshareplus/desktop/data/DesktopSharing.kt):186-189); `viewModel::disconnect` (:259, :262, :270) likewise waits for the tunnel. Read from code, not measured.
- `ic_shield.xml` is not referenced anywhere.
- The connection card log line builds English text in code (`HomeScreen.kt:126`); it is only logged, not shown.
