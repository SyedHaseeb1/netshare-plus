# Sharing side (`data/share`)

[Back to index](README.md)

## [AndroidSharingRepository.kt](../../../androidApp/src/main/java/app/netshareplus/data/share/AndroidSharingRepository.kt)
Implements `SharingRepository` (`shared/.../domain/repository/SharingRepository.kt:9`). Owns the hotspot and the proxy.

- `class AndroidSharingRepository(context, settings)` (34)
- State: `state` (49), `devices` (51), `traffic` (53), `sites` (55). Fields: `group` (39), `localHotspot` (40), `proxy` (41), `network` (45), `job` (46)

| Line | Function | What it does |
|---|---|---|
| 57 | `clearSites()` | clears the proxy's site list and the flow |
| 62 | `start()` | ignores if starting or on; starts `ShareService`, creates the network, starts `ProxyServer`, launches the three loops |
| 92 | `stop()` | `shutDown`, state `Off` |
| 98 | `setBlocked(ip, blocked)` | `ProxyServer.block` or removes from `blocked`; updates the device list |
| 104 | `fail(error)` (private) | shut down, state `Failed` |
| 110 | `shutDown()` (private) | cancel job, close proxy, remove both networks, reset flows |
| 126 | `createNetwork()` (private) | Wi-Fi on: Wi-Fi Direct group (gateway 192.168.49.1/24). Wi-Fi off: local-only hotspot |
| 146 | `keepNetworkUp()` (private) | every 3 s recreates a lost network; publishes upstream info and hotspot frequency |
| 167 | `watchInternet()` (private) | `InternetCheck.direct()`; 10 s when online, 3 s when not |
| 179 | `publishStats(server)` (private) | every second: devices (online = open connection or seen within 30 s, not blocked), sites, traffic |
| 200 | `isOn(option)` (private) | settings option lookup |
| 203 | `isOnHotspot(address)` (private) | proxy client filter: loopback or inside the hotspot subnet (`inSubnet`, `shared/.../util/Subnet.kt:6`) |
| 210 | `directHotspot()` (private) | `DIRECT-ns-` + 4 random chars and a 10-char password made once and reused; custom values override |
| 220 | `random(length)` (private) | `SecureRandom` over an alphabet without easily confused characters |

Nested types:
- `private class Network(hotspot, gateway, prefixLength, direct)` (225). This is not `android.net.Network`
- `private class Created(network?, error?)` (227)
- `private companion object` (229): `DIRECT_HOST` (230), `PORT = 8282` (231), `ONLINE_WINDOW` (232), `ALPHABET` (233)

Proxy arguments (72-77): `allowClient = isOnHotspot`; `allowTarget` rejects loopback, wildcard and link-local; log lines starting "connection from" are dropped. A start `IOException` becomes `ShareError.PortInUse` (81).

Used by: `HomeViewModel`, `MainViewModel`, `DevicesViewModel`, `SitesViewModel`, [ShareService](#shareservicekt).
Depends on: `ProxyServer` (`shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/ProxyServer.kt:37`; `start` 53, `block` 66, `close` 77, `clients` 43, `sites` 44, `blocked` 45), `InternetCheck` (`.../proxy/InternetCheck.kt:9`), `ConnectionReader`, `SettingsRepository`.

## [WifiDirectGroup.kt](../../../androidApp/src/main/java/app/netshareplus/data/share/WifiDirectGroup.kt)
The Wi-Fi Direct group other devices join like normal Wi-Fi.

- `class WifiDirectGroup(context)` (16)
  - `suspend create(ssid, password, prefer5Ghz): ShareError?` (22): null on success. Removes any old group, waits 1.2 s, tries the current Wi-Fi's frequency first, then bands (5 GHz then auto, or 2.4 GHz). Maps `P2P_UNSUPPORTED` to `NoWifiDirect`, `BUSY` to `WifiBusy`, else `CreateFailed`
  - `stationFrequency()` (71, private): frequency of the joined Wi-Fi
  - `suspend exists()` (76): whether group info is available
  - `suspend frequency()` (85): group MHz
  - `remove(keepChannel = false)` (93)

Used only by `AndroidSharingRepository`.

## [LocalHotspot.kt](../../../androidApp/src/main/java/app/netshareplus/data/share/LocalHotspot.kt)
Android's local-only hotspot, used when Wi-Fi is off. Android picks a new name and password each start.

- `class LocalHotspot(context)` (21)
  - `sealed interface Result` (23): `Started(ssid, password, address)` (24), `Failed(error)` (25)
  - `isUp` (30)
  - `suspend start(): Result` (33): callbacks `onStarted` (43), `onFailed` (47), `onStopped` (54); waits up to about 5 s for a new private IPv4 address (71-75)
  - `stop()` (84)
  - `credentials(reservation)` (90, private): `softApConfiguration` on API 30+, `wifiConfiguration` below
  - `privateAddresses()` (100, private): site-local IPv4 by `interface/ip`, skipping loopback and point-to-point

Used only by `AndroidSharingRepository`.

## [ShareService.kt](../../../androidApp/src/main/java/app/netshareplus/data/share/ShareService.kt)
Foreground service (`connectedDevice`) that keeps sharing alive in the background.

- `class ShareService : Service` (30), injects `SharingRepository` (31)
  - `onBind()` (37): null
  - `onStartCommand()` (39): `ACTION_STOP` calls `sharing.stop()`; otherwise goes foreground, observes state/devices/traffic, stops itself on `Off` or `Failed`, takes a partial wake lock (no timeout) and a high-performance Wi-Fi lock
  - `notification()` (66, private): paused / no internet / sharing title; device count, speeds, total
  - `onDestroy()` (90): cancels the scope, releases locks
  - `companion object` (97): `NOTIFICATION_ID = 1`, `ACTION_STOP = "app.netshareplus.STOP_SHARING"`

Started by `AndroidSharingRepository.kt:66`.
