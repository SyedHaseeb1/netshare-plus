# Module `:shared`

Platform-free domain (models, repository interfaces, formatting) plus the `java.net` code used by Android and desktop (proxy server, sniffing, internet check, logging).

Build file: [shared/build.gradle.kts](../../../shared/build.gradle.kts)

## Pages

- [domain.md](domain.md): models, repository interfaces, formatters (`commonMain`)
- [proxy.md](proxy.md): proxy server, sniffer, site tracker, internet check, setup page, host check (`jvmShared`)
- [util.md](util.md): `AppLog`, `inSubnet` (`jvmShared`)
- [tests.md](tests.md): `commonTest`, `jvmSharedTest`

## Package tree

```
shared/src/
  commonMain/kotlin/app/netshareplus/
    domain/model/        Models.kt Hotspot.kt CustomHotspot.kt LinkInfo.kt Sites.kt
    domain/repository/   Sharing-, Client-, Settings-, VpnRepository
    util/                Formatters.kt
  jvmShared/kotlin/app/netshareplus/
    data/proxy/          ProxyServer.kt HostSniffer.kt SiteTracker.kt InternetCheck.kt
                         Portal.kt NetShareHost.kt
    util/                AppLog.kt Subnet.kt
  commonTest/  jvmSharedTest/
```

## Source sets and targets

| Source set | Depends on | Used by targets |
|---|---|---|
| `commonMain` | coroutines-core (`api`) | all |
| `jvmShared` (custom, line 30) | `commonMain` | `androidMain`, `desktopMain` (lines 32-33) |
| `commonTest` | kotlin test | all |
| `jvmSharedTest` (line 31) | `commonTest` | `desktopTest` only (line 34) |

Targets: `android` (namespace `app.netshareplus.shared`), `jvm("desktop")`, `iosArm64`, `iosSimulatorArm64` (static framework `Shared`, lines 14-19).

There are **no `expect`/`actual` declarations**. Platform differences are handled by interfaces implemented in the app modules (the repositories here, and [`Platform`](../ui/platform-theme-helpers.md) in `ui`). iOS gets `commonMain` only.

## Who implements the interfaces

| Interface | Android (`androidApp`) | Desktop |
|---|---|---|
| `SharingRepository` | `data/share/AndroidSharingRepository.kt` | [DesktopSharing](../desktopApp/data.md) |
| `ClientRepository` | `data/client/AndroidClientRepository.kt` | [DesktopClient](../desktopApp/data.md) |
| `SettingsRepository` | `data/PrefsSettingsRepository.kt` | [Settings](../desktopApp/data.md) |
| `VpnRepository` | `data/AndroidVpnRepository.kt` | [DesktopVpn](../desktopApp/README.md) |

Android bindings are in `androidApp/.../di/AppModules.kt:22-28`; desktop bindings in [Main.kt](../../../desktopApp/src/main/kotlin/app/netshareplus/desktop/Main.kt):76-80.

## How androidApp consumes shared code

| Shared symbol | Android caller (under `androidApp/src/main/java/app/netshareplus/`) |
|---|---|
| `ProxyServer` | `data/share/AndroidSharingRepository.kt:75` |
| `Portal` | `data/share/AndroidSharingRepository.kt:80` |
| `isNetShareHost` | `data/client/NetShareWifi.kt:24` |
| `InternetCheck` | `data/share/AndroidSharingRepository.kt:172`, `data/client/TunnelVpnService.kt:196` |
| `inSubnet` | `data/share/AndroidSharingRepository.kt:215` |
| `CustomHotspot.ssidOr/passwordOr` | `data/share/AndroidSharingRepository.kt:226` |
| `Traffic.next` | `data/share/AndroidSharingRepository.kt:197`, `data/client/AndroidClientRepository.kt:49` |
| `Hotspot.toQrText/fromQrText` | `data/client/AndroidClientRepository.kt:22`, `data/client/TunnelVpnService.kt:62`, `presentation/AndroidPlatform.kt` |
| `AppLog.init` | `NetShareApp.kt:13` |
| `toReadableSize/Speed` | `data/share/ShareService.kt`, `data/client/TunnelVpnService.kt` |
| `ShareError` | `data/share/WifiDirectGroup.kt`, `LocalHotspot.kt` |
| `LinkInfo`, `LinkType` | `data/ConnectionReader.kt` |

## Key runtime flows

**Proxy connection (sharing side)**
[ProxyServer.start](../../../shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/ProxyServer.kt):54 -> `serve` :84 -> `socks` :112 or `http` :206 -> `dial` :252 -> `relay` :274 -> `copy` :308

**Site naming**
`relay` :276-292 -> [HostSniffer.sniff](../../../shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/HostSniffer.kt):17 -> [SiteTracker.Visit.name](../../../shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/SiteTracker.kt):27 -> `snapshot` :57 -> repository `sites` flow -> [toSites](../../../shared/src/commonMain/kotlin/app/netshareplus/domain/model/Sites.kt):24 in `SitesScreen`

**UDP (SOCKS5 UDP ASSOCIATE)**
`socks` :129 -> `udp` :134 (two threads: client to target :146, target to client :175)

**QR code**
[Hotspot.toQrText](../../../shared/src/commonMain/kotlin/app/netshareplus/domain/model/Hotspot.kt):7 (sharer) -> camera -> `Hotspot.fromQrText` :18 (receiver, via [HomeViewModel.onScanned](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/viewmodels/HomeViewModel.kt):45)

## Oddities and risks

Found by reading the code; none was reproduced by running it.

- `SiteTracker.clear()` drops the counters, but open connections keep a reference to their old counter ([SiteTracker.kt](../../../shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/SiteTracker.kt):21,64), so they stay invisible after "Clear" until they reconnect.
- In `ProxyServer.udp`, `clientPort` is a plain local written by one thread and read by another (:144,153,181) with no volatile.
- The proxy has no authentication; access control is the `allowClient` callback and the block list (documented in README).
- UDP port 443 is dropped on purpose to stop QUIC (:159-160).
- `/netshare.id` is a fixed string (`NetShareHost.kt`), so any server can pose as a NetShare+ host; the Android app then connects to it by itself.
