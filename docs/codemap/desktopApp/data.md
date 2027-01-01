# desktopApp: `data`

[Back to module](README.md). Root: `desktopApp/src/main/kotlin/app/netshareplus/desktop/data/`.

## DesktopClient.kt

[File](../../../desktopApp/src/main/kotlin/app/netshareplus/desktop/data/DesktopClient.kt). `class DesktopClient(asAdmin = ["pkexec"]) : ClientRepository` :27. Depends on `Network`, `InternetCheck`, `AppLog`, `tunnel.sh`, the bundled `hev-socks5-tunnel`.

| Line | Member | Description |
|---|---|---|
| 41 | `connect(hotspot)` | Join, check proxy, start tunnel, monitor each second, recheck internet every 10 s |
| 75 | `disconnect()` | Cancel job, stop tunnel, `Idle` |
| 83 | `fail(error)` | Stop tunnel, `Failed` |
| 94 | `private join` | `nmcli` connect (4 tries) when a name was given; fills `auto` host from default gateways that answer on the port |
| 122 | `private start` | Runs the script; maps pkexec exit 126/127 to `VpnDenied`, other failures to `VpnRefused` or `EngineFailed` |
| 148 | `private stop` | Writes `stop`, waits 10 s |
| 153 | `private counter` | `rx_bytes` / `tx_bytes` of `netshare0` |
| 156 | `private resource` | |
| 159 | `private program` | Copies the tunnel binary to `~/.cache/netshare-plus/` |

## DesktopSharing.kt

[File](../../../desktopApp/src/main/kotlin/app/netshareplus/desktop/data/DesktopSharing.kt). `class DesktopSharing(settings, wantsHotspot, asAdmin) : SharingRepository` :39. Depends on `ProxyServer`, `Portal`, `InternetCheck`, `Network`, `inSubnet`, `hotspot.sh`.

| Line | Member | Description |
|---|---|---|
| 62 | `start()` | Hotspot or current network, then proxy; targets exclude loopback, any-local, link-local (:73); the proxy also serves the setup page (:75) |
| 90 | `stop()` | |
| 96 | `setBlocked` | |
| 102 | `clearSites` | |
| 108 | `private useNetwork` | Device from `Network.uplink`; empty ssid |
| 113 | `private makeHotspot` | Custom or remembered random name and password (`autoName`, `autoSecret`), channel choice, runs `hotspot.sh` |
| 142 | `private random` | Readable characters |
| 144 | `private isNearby` | Loopback or same subnet |
| 150 | `private watch` | Every second publish devices, traffic, sites; internet check every 10 s |
| 174 | `private fail` | |
| 180 | `private shutDown` | Cancel, close proxy, close script input (takes hotspot down) |

## Network.kt

[File](../../../desktopApp/src/main/kotlin/app/netshareplus/desktop/data/Network.kt). `object Network` :4: OS commands and output parsing. Parsers take the text as a defaulted argument so tests can pass samples.

| Line | Member | Description |
|---|---|---|
| 5 | `class Output(code, text)` | |
| 7 | `run(vararg command)` | Code 127 if it cannot start |
| 15 | `listens(host, port)` | TCP connect, 3 s |
| 20 | `uplink(route)` | Device and own address |
| 27 | `gateways(routes)` | Default routers |
| 31, 34 | `address(line)`, `addressOf(device)` | IPv4 and prefix |
| 37 | `wifiDevice(devices)` | First `wifi` device from `nmcli` |
| 44 | `hotspotFrequency(info)` | Own channel if 2.4 GHz or 5745-5825, else 2437 |
| 50 | `ipv4(text)` | Strict check before passing to a root script |

## Settings.kt

[File](../../../desktopApp/src/main/kotlin/app/netshareplus/desktop/data/Settings.kt). `class Settings(store = Preferences "app/netshareplus") : SettingsRepository` :13.

| Line | Member | Description |
|---|---|---|
| 14-30 | `themeMode` (default Light), `palette` (Violet), `options` (always empty), `customHotspot` | |
| 32-46 | `setCustomHotspot`, `setThemeMode`, `setPalette` | Persist and emit |
| 48 | `setOption` | No-op |
| 50, 52 | `text`, `setText` | Raw values for `DesktopPlatform` |
| 55 | `saved(key, make)` | Create once, reuse |

The custom hotspot password is stored in Java Preferences as plain text.

## androidApp()

`internal fun androidApp(folder)` at `DesktopSharing.kt:198`: copies the bundled `netshare-plus.apk` to `~/.cache/netshare-plus` for the setup page, under its versioned name (resource `netshare-plus.apk.name`); null if none is bundled. The `copyAndroidApp` task in `desktopApp/build.gradle.kts` puts it there from `:androidApp:assembleRelease-pub`.
