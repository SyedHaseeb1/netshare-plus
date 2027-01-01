# ui: ViewModels

[Back to module](README.md). Root: `ui/src/commonMain/kotlin/app/netshareplus/presentation/viewmodels/`. They depend only on [repository interfaces](../shared/domain.md#domainrepository) and are created by Koin.

## MainViewModel

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/viewmodels/MainViewModel.kt). Class :13 `(SettingsRepository, SharingRepository)`.

- `themeMode` :14, `palette` :15
- `keepScreenOn` :17: KeepScreenAwake option on and sharing is On (applied by Android `MainActivity`; desktop ignores it)

## HomeViewModel

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/viewmodels/HomeViewModel.kt). Class :16 `(SharingRepository, ClientRepository, VpnRepository)`. Used by `AppRoot`, `HomeScreen`, both `Platform.rememberJoiner`.

| Line | Member | Description |
|---|---|---|
| 21-25 | `share`, `devices`, `traffic`, `connection`, `received` | Repository flows |
| 27 | `vpnActive` | StateFlow of `isVpnActive` |
| 31, 33 | `receiving`, `setReceiving` | Which pane |
| 37 | `toggleSharing()` | Stop, or disconnect client then start (never both at once) |
| 45 | `onScanned(text, onValid)` | Parse QR or fail `NotOurCode` |
| 50 | `connect(hotspot)` | Stop sharing, connect |
| 55, 57 | `disconnect()`, `fail(error)` | |

## DevicesViewModel

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/viewmodels/DevicesViewModel.kt). Class :7: `share`, `devices`, `toggleBlocked(device)` :11.

## SitesViewModel

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/viewmodels/SitesViewModel.kt). Class :6: `share`, `sites`, `clear()` :10.

## SettingsViewModel

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/viewmodels/SettingsViewModel.kt). Class :10: flows :11-14; `setCustomHotspot` :16, `setThemeMode` :18, `setPalette` :20, `setOption` :22.
