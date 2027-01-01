# androidApp code map

The Android application module (`app.netshareplus`). It holds what only a phone can do: sharing this phone's internet over its own Wi-Fi network through a proxy, joining another phone's network in VPN mode, and the Android side of the UI. Screens and view models are in `:ui`; models, repository interfaces and the proxy are in `:shared` (see [settings.gradle.kts](../../../settings.gradle.kts)).

Line numbers refer to the source at the time of writing. Paths below are relative to `androidApp/src/main/java/app/netshareplus/` unless they start with `ui/`, `shared/` or `androidApp/`.

## Package tree

```
androidApp/
  build.gradle.kts                  build, native library task
  src/main/AndroidManifest.xml
  src/main/java/app/netshareplus/
    NetShareApp.kt                  Application
    di/AppModules.kt                Koin modules
    data/                           settings, VPN status, link info
      share/                        sharing side: hotspot + proxy + foreground service
      client/                       receiving side: VpnService + native tunnel
    presentation/                   AndroidPlatform
      activities/                   MainActivity, PortraitScanActivity
      helpers/                      battery exemption, QR bitmap
      fragments/                    empty (README only)
    util/Notifications.kt
  src/main/res/                     icon, strings, theme
  src/main/jni/hev-socks5-tunnel/   third-party git submodule
  src/test/java/.../di/             AppModulesTest
```

## Pages

| Page | Covers |
|---|---|
| [app-and-di.md](app-and-di.md) | `NetShareApp`, Koin modules, unit test |
| [presentation.md](presentation.md) | activities, `AndroidPlatform`, helpers |
| [data.md](data.md) | settings storage, VPN status, connection info, notifications util |
| [data-share.md](data-share.md) | sharing: repository, Wi-Fi Direct, local hotspot, service |
| [data-client.md](data-client.md) | receiving: repository, `TunnelVpnService`, `TunnelNative` |
| [native.md](native.md) | the tunnel submodule and how we call it |
| [build-manifest-resources.md](build-manifest-resources.md) | Gradle, manifest, permissions, components, resources |

## Where do I find...

| Topic | Go to |
|---|---|
| Hotspot name and password generation | `data/share/AndroidSharingRepository.kt:210` |
| Who may use the proxy | `data/share/AndroidSharingRepository.kt:72`, `:203` |
| Proxy port 8282, owner address 192.168.49.1 | `data/share/AndroidSharingRepository.kt:229` |
| VPN addresses, DNS, MTU, tunnel config | `data/client/TunnelVpnService.kt:193`, `:206`, `:280` |
| Reconnect logic | `data/client/TunnelVpnService.kt:153` |
| Internet check intervals | `data/share/AndroidSharingRepository.kt:175`, `data/client/TunnelVpnService.kt:245` |
| Permission requests | `presentation/AndroidPlatform.kt:85`, `:121` |
| Battery / MIUI prompts | `presentation/helpers/Background.kt` |
| Notifications | `util/Notifications.kt:16`, `data/share/ShareService.kt:66`, `data/client/TunnelVpnService.kt:83` |
| SharedPreferences | [data.md](data.md#sharedpreferences-files) |

## Runtime flows

### Startup
1. `NetShareApp.kt:11` `onCreate`: `AppLog.init` (`:13`), `startKoin` with `appModules` (`:14`, `di/AppModules.kt:36`)
2. `presentation/activities/MainActivity.kt:24` `onCreate`: gets `MainViewModel` (`:26`), creates `AndroidPlatform` (`:49`), renders `AppRoot` (`:52`)
3. `ui/.../screens/AppRoot.kt:84` calls `platform.OnAppStart()`: `presentation/AndroidPlatform.kt:72` asks once for background running

### Start sharing
1. `ui/.../screens/HomeScreen.kt:98` `platform.rememberStartSharing`
2. `presentation/AndroidPlatform.kt:85` requests permissions
3. `ui/.../viewmodels/HomeViewModel.kt:37` `toggleSharing` (disconnects the client first)
4. `data/share/AndroidSharingRepository.kt:62` `start`: starts `ShareService` (`:66`), `createNetwork` (`:126`)
5. Wi-Fi on: `data/share/WifiDirectGroup.kt:22` `create`. Wi-Fi off: `data/share/LocalHotspot.kt:33` `start`
6. `ProxyServer` built and started (`AndroidSharingRepository.kt:72`, `:79`; class at `shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/ProxyServer.kt:37`)
7. `ShareState.On` (`:84`), then `watchInternet` (`:167`), `keepNetworkUp` (`:146`), `publishStats` (`:179`)
8. `data/share/ShareService.kt:39` goes foreground, takes wake and Wi-Fi locks, updates the notification

### Stop sharing
`HomeViewModel.kt:37` or notification button (`ShareService.kt:40`), then `AndroidSharingRepository.kt:92` `stop`, `:110` `shutDown`; `ShareService.kt:49` sees `Off` and calls `stopSelf`

### Join by QR (VPN mode)
1. `ui/.../screens/HomeScreen.kt:216` `platform.rememberJoiner`, `:227` `joiner.scan()`
2. `presentation/AndroidPlatform.kt:121`: Wi-Fi check (`:151`), notification permission (`:159`), scanner (`:140`) in `PortraitScanActivity`
3. `HomeViewModel.kt:45` `onScanned` parses with `Hotspot.fromQrText`
4. `AndroidPlatform.kt:130` `connectTo`: `VpnService.prepare` consent (`:132`)
5. `HomeViewModel.kt:50` `connect` (stops sharing), then `data/client/AndroidClientRepository.kt:20` starts the service with the QR text
6. `data/client/TunnelVpnService.kt:59` `onStartCommand`, `:102` `join`, `:112` `requestWifi`
7. `:180` `start`: find gateway (`:168`), probe the proxy (`:188`), `Builder().establish()` (`:193`), write `tunnel.yml` (`:206`), `TunnelNative.start` (`:219`)
8. `data/client/TunnelNative.kt:17`, then native `TProxyStartService` ([native.md](native.md))
9. `:225` traffic every second, `:236` internet check loop

### Disconnect
`HomeViewModel.kt:55` or notification button, then `AndroidClientRepository.kt:25` / `TunnelVpnService.kt:61`, `:261` `finish`, `:249` `release`

## Observations

- `TunnelNative.TProxyIsRunning` (`data/client/TunnelNative.kt:12`) is declared and never called.
- The build task uses `cp -a` and `ndk-build` (`androidApp/build.gradle.kts:63-66`), so it likely works only on Unix-like hosts (not tested).
- `release-pub` is signed with the debug key (`androidApp/build.gradle.kts:39-40`).
- The manifest does not set `android:allowBackup`, so Android's default (backup allowed) applies. Hotspot passwords are stored in plain SharedPreferences.
- The proxy target filter (`data/share/AndroidSharingRepository.kt:75`) blocks only loopback, wildcard and link-local addresses. Other private addresses are not blocked by this predicate.
- `HomeViewModel.connect` always calls `sharing.stop()`, which logs "sharing: stopped" even when sharing was off (`AndroidSharingRepository.kt:93`).
- Strings `no_internet` and `no_internet_here` have the same text.
