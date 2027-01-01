# Application and dependency injection

[Back to index](README.md)

## [NetShareApp.kt](../../../androidApp/src/main/java/app/netshareplus/NetShareApp.kt)
Application entry point, named in the manifest.

- `class NetShareApp : Application` (line 10)
  - `onCreate()` (11): `AppLog.init(filesDir)` mirroring to logcat tag `NetShare` (13); `startKoin` with the Android context and `appModules` (14-17)

Depends on: `AppLog` (`shared/src/jvmShared/kotlin/app/netshareplus/util/AppLog.kt:15`), [di](#appmoduleskt).

## [AppModules.kt](../../../androidApp/src/main/java/app/netshareplus/di/AppModules.kt)
Koin wiring. No classes.

| Line | Module | Definition | Bound as |
|---|---|---|---|
| 23 | `dataModule` (22, private) | `PrefsSettingsRepository` | `SettingsRepository` |
| 24 | | `AndroidVpnRepository` | `VpnRepository` |
| 25 | | `AndroidSharingRepository` | `SharingRepository` |
| 26 | | `AndroidClientRepository` | `ClientRepository` |
| 27 | | `NetShareWifi` | itself |
| 31-35 | `presentationModule` (30, private) | `MainViewModel`, `HomeViewModel`, `DevicesViewModel`, `SitesViewModel`, `SettingsViewModel` (all from `:ui`) | view models |

- `val appModules` (38): both modules.
- All data definitions are singletons (`singleOf`).

`TunnelVpnService` injects the concrete `AndroidClientRepository` (`data/client/TunnelVpnService.kt:45`). `singleOf(...) bind ClientRepository::class` registers both the class and the interface, so it is the same instance the view models use.

Used by: `NetShareApp.kt:16`, `AppModulesTest`.

## [AppModulesTest.kt](../../../androidApp/src/test/java/app/netshareplus/di/AppModulesTest.kt)
The only test in this module. Runs in the `debug-internal` variant (`androidApp/build.gradle.kts:28`).

- `class AppModulesTest` (9)
  - `everyDependencyCanBeResolved()` (12): Koin `verify` of `appModules`, with `Context` as an extra type (13)
