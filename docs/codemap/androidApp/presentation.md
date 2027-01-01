# Presentation

[Back to index](README.md)

Only the Android-specific parts. Screens, theme and view models are in `ui/src/commonMain/kotlin/app/netshareplus/presentation/`.

## [MainActivity.kt](../../../androidApp/src/main/java/app/netshareplus/presentation/activities/MainActivity.kt)
Launcher activity, `singleTop`.

- `class MainActivity : ComponentActivity` (23)
  - `onCreate()` (24):
    - `MainViewModel` through Koin (26)
    - theme mode to dark flag (28-34)
    - keep-screen-on window flag (36-39)
    - status and navigation bar style follows the app theme (41-48)
    - provides `LocalPlatform` = `AndroidPlatform`, wraps `AppRoot` in `NetShareTheme` (49-54)

## [PortraitScanActivity.kt](../../../androidApp/src/main/java/app/netshareplus/presentation/activities/PortraitScanActivity.kt)
- `class PortraitScanActivity : CaptureActivity` (6): ZXing scanner, declared portrait in the manifest. Launched from `AndroidPlatform.kt:196`.

## [AndroidPlatform.kt](../../../androidApp/src/main/java/app/netshareplus/presentation/AndroidPlatform.kt)
Implements `Platform` (`ui/src/commonMain/kotlin/app/netshareplus/presentation/Platform.kt:11`): permissions, camera and system settings screens.

- `class AndroidPlatform(context) : Platform` (61)

| Line | Member | What it does |
|---|---|---|
| 63 | `manual` (private) | SharedPreferences `manual` |
| 65-67 | `versionName`, `versionCode`, `buildTime` | from `BuildConfig` |
| 68-70 | `options`, `canScan`, `showsVpn` | all `Option` entries, true, true |
| 72 | `log(message)` | `AppLog.add` |
| 74 | `qr(text)` | `qrBitmap` as `ImageBitmap` |
| 77 | `saved(key)` | reads any stored type as a string (older builds stored `full` as a boolean) |
| 79 | `save(key, value)` | writes a string |
| 82 | `OnAppStart()` | once (flag `background` in prefs `prompts`), asks to run in background; then `ConnectToNetShareWifi` |
| 97 | `ConnectToNetShareWifi()` (private) | while resumed, every 3 s: if on a NetShare+ Wi-Fi and neither sharing nor connected, asks VPN consent if needed and calls `connectCurrent` |
| 135 | `rememberStartSharing(start, denied)` | API 33+: `NEARBY_WIFI_DEVICES` and `POST_NOTIFICATIONS`; below: fine and coarse location. Only the first decides `start` or `denied` |
| 150 | `SharingSetup(sharing)` | card to allow background running, plus Autostart button on Xiaomi; hidden once allowed. Rechecked on resume. The `sharing` argument is unused |
| 171 | `rememberJoiner(viewModel)` | returns `Joiner(scan, connect, openWifiSettings)` |

Local functions inside `rememberJoiner`:
- `connectTo(hotspot)` (180): VPN consent if needed, then `viewModel.connect`; the chosen hotspot is saved as QR text across recreation
- `openScanner()` (190): QR only, portrait activity
- `wifiOff()` (201): fails with `ClientError.WifiOff` when Wi-Fi is off

Used by: `MainActivity.kt:49`; consumed by screens through `LocalPlatform` (`AppRoot.kt:84`, `HomeScreen.kt:98`, `:119`, `:223`, `SettingsScreen.kt:56-64`).

## [Background.kt](../../../androidApp/src/main/java/app/netshareplus/presentation/helpers/Background.kt)
Top-level functions only.

| Line | Symbol | What it does |
|---|---|---|
| 14 | `Context.mayRunInBackground()` | true if battery optimisation is ignored (or no `PowerManager`) |
| 19 | `Context.askToRunInBackground()` | system battery-exemption request; on Xiaomi tries the MIUI power page first, falls back to the system one |
| 31 | `isXiaomi` | manufacturer check |
| 34 | `Context.openAutostartSettings()` | MIUI Autostart page, else app details |

Used by: `AndroidPlatform.kt` (87-163).

## [QrImage.kt](../../../androidApp/src/main/java/app/netshareplus/presentation/helpers/QrImage.kt)
- `qrBitmap(text): Bitmap` (9): ZXing QR at one pixel per module. Used by `AndroidPlatform.kt:74`.

## [fragments/README.md](../../../androidApp/src/main/java/app/netshareplus/presentation/fragments/README.md)
Placeholder: there are no fragments, the screens are Compose.
