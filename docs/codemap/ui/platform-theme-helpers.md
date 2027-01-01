# ui: Platform, theme, helpers

[Back to module](README.md). Root: `ui/src/commonMain/kotlin/app/netshareplus/presentation/`.

## Platform.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/Platform.kt). The seam between phone and computer (used instead of `expect`/`actual`). Implemented by [DesktopPlatform](../desktopApp/README.md) and `androidApp/.../presentation/AndroidPlatform.kt`.

| Line | Member | Description |
|---|---|---|
| 11 | `interface Platform` | |
| 12-14 | `versionName`, `versionCode`, `buildTime` | Settings footer |
| 17 | `options` | Which settings switches to show |
| 20 | `canScan` | Camera available |
| 23 | `showsVpn` | VPN status in header |
| 25-28 | `log`, `qr(text)`, `saved(key)`, `save(key, value)` | |
| 31 | `OnAppStart()` | Composable hook |
| 35 | `rememberStartSharing(start, denied)` | Permissions, then start |
| 39 | `SharingSetup(sharing)` | Extra card on the Share pane |
| 42 | `rememberJoiner(viewModel): Joiner` | |
| 45 | `class Joiner(scan, connect, openWifiSettings?)` | |
| 52 | `LocalPlatform` | CompositionLocal; errors if not provided |

## theme/Theme.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/theme/Theme.kt)

| Line | Symbol | Description |
|---|---|---|
| 12 | `private class Accents` | |
| 14 | `private Palette.accents(dark)` | **Palette colours are here** |
| 26 | `private scheme(palette, dark)` | Material3 `ColorScheme` |
| 47 | `NetShareTheme(palette, dark, content)` | |

## theme/StatusColors.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/theme/StatusColors.kt): `StatusOnline` :6 (green), `StatusOffline` :7 (red). Same in every theme.

## helpers/Labels.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/helpers/Labels.kt). Domain value to string resource. Add a branch here when adding an enum value.

| Line | Extension |
|---|---|
| 11 | `ThemeMode.label()` |
| 17 | `Palette.label()` |
| 23 | `Option.title()` |
| 28 | `Option.subtitle()` |
| 33 | `ShareError.message()` |
| 41 | `ClientError.message()` |

## helpers/ModifierExtensions.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/helpers/ModifierExtensions.kt): `Modifier.aura(active)` :16, background glow, stronger while connected. Used by `AppRoot`.
