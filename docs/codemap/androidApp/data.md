# Data (root package) and utilities

[Back to index](README.md) | [Sharing](data-share.md) | [Receiving](data-client.md)

## [PrefsSettingsRepository.kt](../../../androidApp/src/main/java/app/netshareplus/data/PrefsSettingsRepository.kt)
Implements `SettingsRepository` (`shared/src/commonMain/kotlin/app/netshareplus/domain/repository/SettingsRepository.kt:9`) over SharedPreferences `settings`.

- `class PrefsSettingsRepository(context)` (12)

| Line | Member | Keys / default |
|---|---|---|
| 18 | `themeMode` | `theme`, default `Light` |
| 23 | `palette` | `palette`, default `Violet` |
| 28 | `options` | one boolean per `Option` name, defaults from the enum |
| 33 | `customHotspot` | `hotspot_name`, `hotspot_password`, default empty |
| 35 | `setCustomHotspot(value)` | saves and emits |
| 40 | `setThemeMode(mode)` | saves and emits |
| 45 | `setPalette(palette)` | saves and emits |
| 50 | `setOption(option, enabled)` | saves and emits |

Used by: `MainViewModel`, `SettingsViewModel` (`:ui`), [AndroidSharingRepository](data-share.md).

## [AndroidVpnRepository.kt](../../../androidApp/src/main/java/app/netshareplus/data/AndroidVpnRepository.kt)
Implements `VpnRepository` (`shared/.../domain/repository/VpnRepository.kt:5`).

- `class AndroidVpnRepository(context)` (13)
  - `isVpnActive: Flow<Boolean>` (16): default-network callback; `onCapabilitiesChanged` (18) reports the VPN transport, `onLost` (22) sends false; unregistered when collection ends (27)

Used by: `HomeViewModel.vpnActive`.

## [ConnectionReader.kt](../../../androidApp/src/main/java/app/netshareplus/data/ConnectionReader.kt)
Turns Android network properties into `LinkInfo` (`shared/.../domain/model/LinkInfo.kt:6`).

- `object ConnectionReader` (12)
  - `active(context)` (14): the current default network; `LinkType.None` if there is none
  - `of(caps, wifi)` (23): type (Wifi, Mobile, Ethernet, Other), VPN flag, and for Wi-Fi only the frequency, signal (-126..-1 dBm) and link speed

Used by: `AndroidSharingRepository.kt:163` (upstream), `TunnelVpnService.kt:145` (link to the sharing phone).

## [util/Notifications.kt](../../../androidApp/src/main/java/app/netshareplus/util/Notifications.kt)
- `Service.ongoingNotification(title, text, stopLabel, stopAction): Notification` (16): creates low-importance channel `running`; tapping opens the launcher activity; the action button sends `stopAction` back to the same service
- `Notification.Builder.setForegroundServiceBehavior31()` (39, private): show immediately on API 31+

Used by: `ShareService.kt:70`, `TunnelVpnService.kt:101`.

## SharedPreferences files

| Name | Written at | Content |
|---|---|---|
| `settings` | `data/PrefsSettingsRepository.kt:13` | theme, palette, options, custom hotspot name and password |
| `hotspot` | `data/share/AndroidSharingRepository.kt:220` | generated `ssid` and `password` |
| `manual` | `presentation/AndroidPlatform.kt:63` | hand-typed join fields `name`, `password`, `full` |
| `prompts` | `presentation/AndroidPlatform.kt:86` | `background`: battery question already asked |
