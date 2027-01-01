# desktopApp: tests and tools

[Back to module](README.md). Root: `desktopApp/src/test/kotlin/app/netshareplus/desktop/`.

| File | Kind | Content (line) |
|---|---|---|
| [HotspotChannelTest.kt](../../../desktopApp/src/test/kotlin/app/netshareplus/desktop/HotspotChannelTest.kt) | Unit | class :7; `sharesTheChannelWhenAHotspotMayUseIt` :11, `otherwiseUsesChannelSix` :17 |
| [NetworkTest.kt](../../../desktopApp/src/test/kotlin/app/netshareplus/desktop/NetworkTest.kt) | Unit | class :8; gateways :10, uplink :20, address :27, wifiDevice :34, ipv4 :41 |
| [SitesScreenTest.kt](../../../desktopApp/src/test/kotlin/app/netshareplus/desktop/SitesScreenTest.kt) | Screen test | class :21; `staysAtTheTopWhenASiteArrivesAboveTheFirstRow` :37 |
| [AndroidAppTest.kt](../../../desktopApp/src/test/kotlin/app/netshareplus/desktop/AndroidAppTest.kt) | Unit | class :10; `carriesAnInstallableAndroidAppToHandOut` :12 |
| [Screenshots.kt](../../../desktopApp/src/test/kotlin/app/netshareplus/desktop/Screenshots.kt) | Tool | `./gradlew :desktopApp:screenshots`: the README pictures, real screens with sample data; taps use fixed coordinates |
| [PhoneSimulator.kt](../../../desktopApp/src/test/kotlin/app/netshareplus/desktop/PhoneSimulator.kt) | Helper program | `main` :10: real `ProxyServer` with a `Portal` on 8282, and a web server that echoes the caller's address |
| [ClientCheck.kt](../../../desktopApp/src/test/kotlin/app/netshareplus/desktop/ClientCheck.kt) | Integration program | `main` :15 (`check` :16, `waitFor` :22): `DesktopClient` connect/disconnect, then `DesktopSharing` without hotspot |
| [Render.kt](../../../desktopApp/src/test/kotlin/app/netshareplus/desktop/Render.kt) | Tool | `main(args)` :25: writes `share.png`, `get.png`, `form.png` |
| [tunnel-test.sh](../../../desktopApp/tunnel-test.sh) | End to end | See below |

## tunnel-test.sh

Run with `./gradlew :desktopApp:tunnelTest`. No admin rights: re-executes itself under `unshare` (line 5). The portal step needs `dnsmasq`, `nft`, `dig` and `curl`.

| Lines | Step |
|---|---|
| 10-12 | cleanup trap, `failed`, `wait_for` |
| 14-21 | Build "computer" and "phone" namespaces, start `PhoneSimulatorKt` |
| 23-33 | Run `tunnel.sh`; traffic must go through the proxy, DNS set |
| 35-40 | Close stdin; routes and DNS restored |
| 43-44 | A phone outside the network is refused |
| 45-48 | Run `ClientCheckKt` |
| 49-63 | Captive portal from `hotspot.sh`: a name resolves to the host and `/generate_204` returns the setup page |

Only the portal block of `hotspot.sh` is tested.
