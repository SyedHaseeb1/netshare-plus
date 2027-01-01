# Build, manifest and resources

[Back to index](README.md)

## [build.gradle.kts](../../../androidApp/build.gradle.kts)

Plugins (4-7): `com.android.application`, Kotlin Compose.

| Line | Setting |
|---|---|
| 10-12 | `nativeWork`, `nativeLibs`, NDK `28.2.13676358` |
| 15-22 | namespace and applicationId `app.netshareplus`, compileSdk 37, minSdk 29, targetSdk 36, versionCode 2, versionName `0.2` |
| 24-25 | `BuildConfig.BUILD_TIME` |
| 28 | unit tests run in `debug-internal` |
| 31-42 | build types `debug-internal` (from debug) and `release-pub` (from release, signed with the debug key); same applicationId |
| 43-46 | Compose and BuildConfig on |
| 47 | adds the built native libs to `jniLibs` |
| 50-79 | `buildTunnel` task ([native.md](native.md)); `preBuild` depends on it |
| 82-95 | disables androidTest and the default `debug`/`release` variants; APK name `netshare-plus-<versionName>.apk` |

Dependencies (96-108): `:shared`, `:ui`, Compose BOM 2025.12.01 (material3, ui), activity-compose 1.13.0, koin-androidx-compose 4.2.2, zxing-android-embedded 4.3.0, zxing core 3.6.0; tests: koin-test-junit4 4.2.2, junit 4.13.2.

Build variants: `assembleDebug-internal`, `assembleRelease-pub` (standard Gradle task naming, not run here).

## [AndroidManifest.xml](../../../androidApp/src/main/AndroidManifest.xml)

### Permissions

| Line | Permission | Note |
|---|---|---|
| 3 | `INTERNET` | |
| 4-5 | `ACCESS_NETWORK_STATE`, `CHANGE_NETWORK_STATE` | |
| 6-7 | `ACCESS_WIFI_STATE`, `CHANGE_WIFI_STATE` | |
| 9-10 | `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | up to API 32 |
| 11 | `NEARBY_WIFI_DEVICES` | `neverForLocation` |
| 12-14 | `FOREGROUND_SERVICE`, `..._CONNECTED_DEVICE`, `..._SYSTEM_EXEMPTED` | |
| 15 | `POST_NOTIFICATIONS` | |
| 16 | `WAKE_LOCK` | |
| 18 | `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | restricted by Play Store policy (per manifest comment) |

Feature (19): camera, not required.

### Components

| Line | Component | Attributes |
|---|---|---|
| 20-24 | `.NetShareApp` | icon `ic_power`, label `app_name`, theme `Theme.NetSharePlus` |
| 25 | activity `MainActivity` | exported, `singleTop`, launcher |
| 34 | activity `PortraitScanActivity` | not exported, portrait, `zxing_CaptureTheme` |
| 39 | service `ShareService` | not exported, type `connectedDevice` |
| 43 | service `TunnelVpnService` | not exported, type `systemExempted`, permission `BIND_VPN_SERVICE`, action `android.net.VpnService` |

No receivers or providers are declared in this manifest.

## Resources (`src/main/res`)

- [drawable/ic_power.xml](../../../androidApp/src/main/res/drawable/ic_power.xml): 24dp power-symbol vector; app icon and notification icon
- [values/themes.xml](../../../androidApp/src/main/res/values/themes.xml): `Theme.NetSharePlus`, Material Light, no action bar (line 2)
- [values/strings.xml](../../../androidApp/src/main/res/values/strings.xml): notification and app-name strings only; screen strings are in `:ui` (`app.netshareplus.ui.Res`)

| String | Used in |
|---|---|
| `app_name` | manifest, `TunnelVpnService.kt:204` |
| `connecting`, `internet_checking`, `notification_online`, `no_internet`, `reconnecting` | `TunnelVpnService.kt:88-92` |
| `notification_vpn_starting`, `notification_vpn_stats`, `disconnect` | `TunnelVpnService.kt:95-101` |
| `notification_paused`, `no_internet_here`, `notification_sharing` | `ShareService.kt:73-75` |
| `notification_share_stats`, plural `devices_active`, `stop_sharing` | `ShareService.kt:79-85` |
| `notification_channel` | `util/Notifications.kt:19` |
