# ui: resources

[Back to module](README.md). Root: `ui/src/commonMain/composeResources/`. Accessed as `Res.string.*`, `Res.plurals.*`, `Res.drawable.*`. English only.

## values/strings.xml

[File](../../../ui/src/commonMain/composeResources/values/strings.xml)

| Lines | Group | Used by |
|---|---|---|
| 3-12 | Share pane tabs, status, permission error, connect button | `HomeScreen` |
| 13-14 | `download`, `upload` | `Live.kt` |
| 15-26 | QR sheet (incl. `kind_setup`, `setup_hint`, `setup_address`) and manual join instructions | `HomeScreen` |
| 27 | `scan_prompt` | `AndroidPlatform` |
| 28-38 | Scan, connecting steps, connected | `HomeScreen` |
| 39-49 | Devices tab | `DevicesScreen` |
| 50-58 | Settings, navigation, app name, VPN header | `SettingsScreen`, `AppRoot` |
| 59-68 | Theme, palette, option labels | `Labels.kt` |
| 69-81 | Share and client errors | `Labels.kt` |
| 82-83 | `notification_sharing`, `notification_channel` | Android `ShareService`, `util/Notifications` |
| 84-86 | Internet status | `HomeScreen`, Android services |
| 87 | `total_transferred` | `Live.kt` |
| 88-89 | `device_joined`, `device_left` | `DeviceBanner` |
| 90-94 | Notifications, `stop_sharing` | Android `TunnelVpnService`, `ShareService` |
| 95-96 | `version`, `built_at` | `SettingsScreen` |
| 97 | `highest` | `Live.kt` |
| 98-102 | Paused, reconnecting, temporary name, QR hint | `HomeScreen`, Android services |
| 103-109 | Hotspot settings card | `SettingsScreen` |
| 110-121 | Sites tab and notice | `SitesScreen`, `HomeScreen` |
| 122-137 | Link description | `ConnectionCard`, `HomeScreen` |
| 138-139 | Wi-Fi off | `Labels.kt`, `HomeScreen` |
| 140-142 | `background_*` | `AndroidPlatform` |
| 143-149 | Manual join form | `HomeScreen` |
| 150-161 | Plurals: `site_count`, `connection_count`, `devices_active` | `SitesScreen`, `HomeScreen`, `ShareService` |
| 162-165 | Desktop-only wording, `no_code` | `HomeScreen` |

## drawable/

| File | Used by |
|---|---|
| [ic_home.xml](../../../ui/src/commonMain/composeResources/drawable/ic_home.xml), [ic_devices.xml](../../../ui/src/commonMain/composeResources/drawable/ic_devices.xml), [ic_sites.xml](../../../ui/src/commonMain/composeResources/drawable/ic_sites.xml), [ic_settings.xml](../../../ui/src/commonMain/composeResources/drawable/ic_settings.xml) | Navigation bar (`AppRoot.kt:59`) |
| [ic_power.xml](../../../ui/src/commonMain/composeResources/drawable/ic_power.xml) | Orb (androidApp has its own `R.drawable.ic_power` for notifications) |
| [ic_scan.xml](../../../ui/src/commonMain/composeResources/drawable/ic_scan.xml) | Scan orb, "Connect a device" button |
| [ic_shield.xml](../../../ui/src/commonMain/composeResources/drawable/ic_shield.xml) | Unused |
