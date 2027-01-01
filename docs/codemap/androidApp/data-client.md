# Receiving side (`data/client`)

[Back to index](README.md) | [Native library](native.md)

## [AndroidClientRepository.kt](../../../androidApp/src/main/java/app/netshareplus/data/client/AndroidClientRepository.kt)
Implements `ClientRepository` (`shared/.../domain/repository/ClientRepository.kt:9`). A state holder that commands the VPN service.

- `class AndroidClientRepository(context)` (14); `state` (16), `traffic` (18)

| Line | Function | What it does |
|---|---|---|
| 20 | `connect(hotspot)` | state `Connecting`, starts the foreground service with extra `qr` |
| 26 | `connectCurrent(host)` | state `Connecting(ReachingPhone)`, starts the service with extra `host` (Wi-Fi already joined) |
| 31 | `disconnect()` | sends `ACTION_STOP` if connecting or connected; state `Idle` |
| 38 | `fail(error)` | state `Failed` |
| 43 | `update(state)` | called by the service |
| 48 | `count(downloaded, uploaded)` | next `Traffic` reading |
| 52 | `resetTraffic()` | zero |
| 56 | `service()` (private) | intent for `TunnelVpnService` |

Used by: `HomeViewModel`, `TunnelVpnService`.

## [TunnelVpnService.kt](../../../androidApp/src/main/java/app/netshareplus/data/client/TunnelVpnService.kt)
Joins the sharing phone's Wi-Fi and routes all traffic to its proxy.

- `class TunnelVpnService : VpnService` (44), injects `AndroidClientRepository` (45)
- Fields: `callback` (48), `tunnel` (49), `vpn` (50), `job` (51), `retry` (52), `linkUp` (53), `link` (56, volatile), `notifier` (57)

| Line | Function | What it does |
|---|---|---|
| 59 | `onStartCommand` | reads extra `host` (a `Hotspot` with no name) or `qr`; stop action or neither: `finish(Idle)`; else foreground (type `SYSTEM_EXEMPTED` on API 34+), `join`, notification watcher |
| 75 | `watchForNotification()` (private) | updates the notification from state and traffic |
| 85 | `notification(state, traffic)` (private) | title by internet status, speeds and total |
| 104 | `join(hotspot)` (private) | `release`, check Wi-Fi is on, `requestWifi` |
| 114 | `requestWifi(hotspot)` (private) | Wi-Fi request, 30 s timeout; `WifiNetworkSpecifier` only when there is a name |
| 126 | `.onAvailable` | first time starts `start()`; later rebinds the running tunnel to the new network |
| 139 | `.onUnavailable` | no tunnel: `JoinFailed`; else `rejoin` |
| 144 | `.onCapabilitiesChanged` | stores `link` via `ConnectionReader.of` |
| 148 | `.onLost` | no tunnel: `WifiLost`; no name (auto-connect): `finish(Idle)`; else `rejoin` |
| 163 | `rejoin(hotspot)` (private) | marks offline, keeps the VPN, requests Wi-Fi again after 3 s |
| 178 | `gateway(network)` (private) | DHCP server (API 30+) or IPv4 route gateway, 20 tries 200 ms apart, fallback 192.168.49.1 |
| 190 | `start(requested, network)` (private) | resolve `AUTO_HOST`, probe proxy, establish VPN, write config, start native tunnel, then count traffic and check internet forever |
| 197 | `probe()` (local) | `InternetCheck.viaProxy` on IO |
| 259 | `release()` (private) | cancel jobs, stop tunnel, close VPN fd, unregister callback, unbind process |
| 271 | `finish(state)` (private) | release, publish state, stop the service |
| 279 | `onRevoke()` | `VpnRevoked` |
| 281 | `onDestroy()` | release and cancel scope |
| 286 | `companion object` | `ACTION_STOP = "app.netshareplus.DISCONNECT"`, `EXTRA_QR = "qr"`, `EXTRA_HOST = "host"`, `WIFI_DIRECT_HOST`, `MTU = 8500`, `NOTIFICATION_ID = 2` |

VPN settings (203-212): address 198.18.0.1/32, route 0.0.0.0/0 (no IPv6 added), DNS 1.1.1.1 and 8.8.8.8, own package excluded.

Errors: `WifiOff` (107), `JoinFailed` (141), `WifiLost` (151), `PhoneUnreachable` (199), `VpnRefused` (213), `EngineFailed` (230), `VpnRevoked` (279). `NotOurCode` and `VpnDenied` come from the UI side.

Depends on: `Hotspot.fromQrText` (`shared/.../domain/model/Hotspot.kt:18`), `InternetCheck.viaProxy` (`shared/.../data/proxy/InternetCheck.kt:19`), `ConnectionReader`, `TunnelNative`, `ongoingNotification`, `AppLog`.

## [TunnelNative.kt](../../../androidApp/src/main/java/app/netshareplus/data/client/TunnelNative.kt)
JNI bridge to hev-socks5-tunnel.

- `class TunnelNative` (4)
  - external: `TProxyStartService(configPath, fd): Boolean` (6), `TProxyStopService(): Boolean` (9), `TProxyIsRunning(): Boolean` (12, unused), `TProxyGetStats(): LongArray` (15)
  - `start(configPath, fd)` (17)
  - `totals(): Pair<Long, Long>` (20): (received, sent) bytes, indices 3 and 1
  - `stop()` (22)
  - `companion object` (26): `System.loadLibrary("hev-socks5-tunnel")` (28)

Used only by `TunnelVpnService`. The package and class name must match the `-DPKGNAME` / `-DCLSNAME` flags in `androidApp/build.gradle.kts:75`: update both when renaming or moving this class.

## [NetShareWifi.kt](../../../androidApp/src/main/java/app/netshareplus/data/client/NetShareWifi.kt)
Finds a NetShare+ host on the Wi-Fi the phone is already on. Singleton, driven by `AndroidPlatform.ConnectToNetShareWifi` while the app is open.

- `class NetShareWifi(context)` (15)

| Line | Function | What it does |
|---|---|---|
| 20 | `suspend find(): String?` | for each Wi-Fi not yet used, asks its router with `isNetShareHost` on port 8282; each join is offered once |
| 34 | `markUsed()` | called while connected, so disconnecting is not undone at once |
| 39 | `wifiNetworks()` (private) | Wi-Fi networks that are not VPNs |
| 45 | `router(network)` (private) | DHCP server (API 30+) or IPv4 route gateway |
