# Module `:desktopApp`

The desktop app (Kotlin/JVM, Compose Desktop): on Linux it receives internet from a phone through a TUN tunnel and shares its own through a Wi-Fi Direct hotspot and proxy.

Build file: [desktopApp/build.gradle.kts](../../../desktopApp/build.gradle.kts). Depends on `:ui` (and `:shared` through it), Compose Desktop, coroutines-swing, ZXing.

## Pages

- [data.md](data.md): repositories and OS commands
- [scripts.md](scripts.md): root shell scripts
- [tests.md](tests.md): unit tests, tunnel test, renderer

## Package tree

```
desktopApp/src/main/
  kotlin/app/netshareplus/desktop/   Main.kt DesktopPlatform.kt
    data/                            DesktopClient DesktopSharing Network Settings
  resources/                         hotspot.sh tunnel.sh
desktopApp/src/test/kotlin/app/netshareplus/desktop/
desktopApp/tunnel-test.sh
```

## Main.kt

[File](../../../desktopApp/src/main/kotlin/app/netshareplus/desktop/Main.kt). Entry point.

| Line | Symbol | Description |
|---|---|---|
| 39 | `main()` | Log setup, creates repositories, shutdown hook that disconnects and stops (:46-51), Koin, 430x860 window with theme and `AppRoot` |
| 72 | `desktopModule(settings, client, sharing)` | Koin bindings; also used by `Render.kt` |
| 85 | `class DesktopVpn : VpnRepository` | Every 3 s: any interface up starting with `tun` or `wg` |

## DesktopPlatform.kt

[File](../../../desktopApp/src/main/kotlin/app/netshareplus/desktop/DesktopPlatform.kt). `class DesktopPlatform(settings) : Platform` :19.

| Line | Member | Description |
|---|---|---|
| 20-25 | version 0.2.0 / 2, `buildTime` = OS name, no options, `canScan = false`, `showsVpn = true` | |
| 27 | `log` | `AppLog` |
| 29 | `qr` | ZXing 320x320 |
| 38, 40 | `saved`, `save` | `Settings` keys prefixed `join.` |
| 43 | `OnAppStart` | Nothing |
| 47 | `rememberStartSharing` | Runs `start` on a new thread |
| 50 | `SharingSetup` | Nothing |
| 53 | `rememberJoiner` | No scan; connect on a new thread |

## Build tasks

| Line | Task | Description |
|---|---|---|
| 20 | `buildTunnelLinux` | `make` of the `hev-socks5-tunnel` submodule (copied to the Gradle home to avoid spaces), Linux only; output is a resource (:40-41) |
| 45 | `compose.desktop` | Main class `app.netshareplus.desktop.MainKt`, Deb/Rpm/Msi/Exe, version 0.2.0 |
| 74 | `setupLinux` | Copy to `~/.local` and add a `.desktop` entry (`-PinstallRoot=`) |
| 107 | `tunnelTest` | Runs `tunnel-test.sh` |
| 121 | `render` | Runs `RenderKt` |

## Key runtime flows

Paths relative to `desktopApp/src/main/kotlin/app/netshareplus/desktop/`.

**Receive internet**
`DesktopPlatform.kt:54` -> `HomeViewModel.connect` -> `data/DesktopClient.kt:41` `connect` -> `join` :94 (nmcli, gateway search) -> `InternetCheck.viaProxy` :48 -> `start` :122 -> `pkexec sh tunnel.sh` :126 -> waits for `ready` :135 -> 1 s loop reading `/sys/class/net/netshare0` counters :59-70

**Disconnect**
`DesktopClient.kt:75` -> `stop` :148 writes `stop` to the script -> script trap removes the tunnel, routes and DNS

**Share internet**
`data/DesktopSharing.kt:58` `start` -> `makeHotspot` :108 (`pkexec sh hotspot.sh`, password on stdin) or `useNetwork` :103 -> `ProxyServer` on 8282 :66 -> `ShareState.On` :79 -> `watch` :145

## Oddities and risks

Found by reading the code; not reproduced.

- **README says Windows can share on the current network. The code looks unable to:** `useNetwork` and `watch` setup rely on the Linux `ip` command (`Network.uplink` :20, `Network.addressOf` :34). Without `ip`, sharing ends in `WifiUnavailable`. README also says Windows has never been run.
- `hotspot.sh` takes the password on stdin to keep it off command lines, but then passes it to `busctl` as an argument (line 56), so it is briefly visible in the process list.
- `stop()` paths block the caller for up to 10 s (see [ui oddities](../ui/README.md#oddities-and-risks)).
- In `DesktopClient.connect`, `result` is written by a child coroutine and read by the loop without synchronisation (:48, :64), and `val hotspot` shadows the parameter (:45).
- Windows installers (Msi, Exe) are configured although receiving is Linux only.
