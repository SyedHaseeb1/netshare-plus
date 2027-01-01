# ui: resources

[Back to module](README.md). Root: `ui/src/commonMain/composeResources/`. Accessed as `Res.string.*`, `Res.plurals.*`, `Res.drawable.*`. English only.

## values/strings.xml

[File](../../../ui/src/commonMain/composeResources/values/strings.xml)

| Lines | Group | Used by |
|---|---|---|
| 3-12 | Share pane tabs, status, permission error, connect button | `HomeScreen` |
| 13-14 | `download`, `upload` | `Live.kt` |
| 15-23 | QR sheet and manual join instructions | `HomeScreen` |
| 24 | `scan_prompt` | `AndroidPlatform` |
| 25-35 | Scan, connecting steps, connected | `HomeScreen` |
| 36-46 | Devices tab | `DevicesScreen` |
| 47-55 | Settings, navigation, app name, VPN header | `SettingsScreen`, `AppRoot` |
| 56-65 | Theme, palette, option labels | `Labels.kt` |
| 66-78 | Share and client errors | `Labels.kt` |
| 79-80 | `notification_sharing`, `notification_channel` | Android `ShareService`, `util/Notifications` |
| 81-83 | Internet status | `HomeScreen`, Android services |
| 84 | `total_transferred` | `Live.kt` |
| 85-86 | `device_joined`, `device_left` | `DeviceBanner` |
| 87-91 | Notifications, `stop_sharing` | Android `TunnelVpnService`, `ShareService` |
| 92-93 | `version`, `built_at` | `SettingsScreen` |
| 94 | `highest` | `Live.kt` |
| 95-99 | Paused, reconnecting, temporary name, QR hint | `HomeScreen`, Android services |
| 100-106 | Hotspot settings card | `SettingsScreen` |
| 107-118 | Sites tab and notice | `SitesScreen`, `HomeScreen` |
| 119-134 | Link description | `ConnectionCard`, `HomeScreen` |
| 135-136 | Wi-Fi off | `Labels.kt`, `HomeScreen` |
| 137-139 | `background_*` | `AndroidPlatform` |
| 140-146 | Manual join form | `HomeScreen` |
| 147-158 | Plurals: `site_count`, `connection_count`, `devices_active` | `SitesScreen`, `HomeScreen`, `ShareService` |
| 159-162 | Desktop-only wording, `no_code` | `HomeScreen` |

## drawable/

| File | Used by |
|---|---|
| [ic_home.xml](../../../ui/src/commonMain/composeResources/drawable/ic_home.xml), [ic_devices.xml](../../../ui/src/commonMain/composeResources/drawable/ic_devices.xml), [ic_sites.xml](../../../ui/src/commonMain/composeResources/drawable/ic_sites.xml), [ic_settings.xml](../../../ui/src/commonMain/composeResources/drawable/ic_settings.xml) | Navigation bar (`AppRoot.kt:59`) |
| [ic_power.xml](../../../ui/src/commonMain/composeResources/drawable/ic_power.xml) | Orb (androidApp has its own `R.drawable.ic_power` for notifications) |
| [ic_scan.xml](../../../ui/src/commonMain/composeResources/drawable/ic_scan.xml) | Scan orb, "Connect a device" button |
| [ic_shield.xml](../../../ui/src/commonMain/composeResources/drawable/ic_shield.xml) | Unused |
