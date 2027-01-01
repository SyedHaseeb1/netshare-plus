# shared: domain and formatting (`commonMain`)

[Back to module](README.md). Root: `shared/src/commonMain/kotlin/app/netshareplus/`. No `java.*` or `android.*` imports.

## domain/model/Models.kt

[File](../../../shared/src/commonMain/kotlin/app/netshareplus/domain/model/Models.kt). State and value types. Used by the repositories, `ui`, `androidApp`, `desktopApp`.

| Line | Declaration | Description |
|---|---|---|
| 3 | `enum ThemeMode` | Light, Dark, System |
| 5 | `enum Palette` | Violet, Emerald, Gold |
| 7 | `enum Option(default)` | Prefer5Ghz (true), KeepScreenAwake (false) |
| 10 | `data class Device(ip, usedBytes, online, blocked)` | A device on the proxy; online = used it in the last 30 s |
| 13 | `data class Traffic` | Speeds, totals, session peaks, 60 s history |
| 23 | `Traffic.next(downloaded, uploaded)` | New reading from session totals, one second later |
| 35 | `Traffic.HISTORY = 60` | Graph length |
| 39 | `enum ShareError` | NoWifiDirect, WifiUnavailable, WifiBusy, CreateFailed, PortInUse |
| 41 | `enum ClientError` | WifiOff, NotOurCode, VpnDenied, JoinFailed, WifiLost, PhoneUnreachable, VpnRefused, EngineFailed, VpnRevoked |
| 43 | `enum InternetStatus` | Checking, Online, Offline |
| 45 | `sealed interface ShareState` | `Off` :46, `Starting` :47, `On` :48 (hotspot, internet, networkUp, temporaryName, upstream, hotspotMhz), `Failed(error)` :60 |
| 63 | `enum ConnectStep` | JoiningWifi, ReachingPhone, StartingVpn |
| 65 | `sealed interface ClientState` | `Idle` :66, `Connecting(step)` :67, `Connected` :68 (hotspot, internet, linkUp, link), `Failed(error)` :76 |

## domain/model/Hotspot.kt

[File](../../../shared/src/commonMain/kotlin/app/netshareplus/domain/model/Hotspot.kt). Connection details and the QR text format `WIFI:T:WPA;S:..;P:..;X-NSP:host:port;;`.

| Line | Declaration | Description |
|---|---|---|
| 4 | `data class Hotspot(ssid, password, host, port)` | Empty ssid means "share on the current network" (desktop) |
| 7 | `toQrText()` | Standard Wi-Fi QR plus the `X-NSP` field |
| 11-12 | `AUTO_HOST = "auto"`, `DEFAULT_PORT = 8282` | |
| 14 | `typed(ssid, password): Hotspot?` | Hand-typed details; null if blank name or password not 8..63 |
| 18 | `fromQrText(text): Hotspot?` | Parses with backslash escapes; requires `X-NSP` |
| 43 | `private escape` | Escapes `\ ; , : "` |

## domain/model/CustomHotspot.kt

[File](../../../shared/src/commonMain/kotlin/app/netshareplus/domain/model/CustomHotspot.kt). User-chosen name suffix and password.

| Line | Declaration | Description |
|---|---|---|
| 7 | `data class CustomHotspot(name, password)` | |
| 8-9 | `nameIsValid`, `passwordIsValid` | ASCII letters, digits, space, `-_`; password 8..63 printable ASCII |
| 11 | `ssidOr(automatic)` | `DIRECT-ns-` + name, or the automatic one |
| 13 | `passwordOr(automatic)` | |
| 18-19 | `PREFIX = "DIRECT-ns-"`, `MAX_NAME = 22` | |

Callers: `SettingsScreen`, `HomeScreen.ManualJoin`, `DesktopSharing.makeHotspot`, `AndroidSharingRepository`.

## domain/model/LinkInfo.kt

[File](../../../shared/src/commonMain/kotlin/app/netshareplus/domain/model/LinkInfo.kt). Used by [ConnectionCard.kt](../ui/screens.md); filled by Android's `ConnectionReader`.

| Line | Declaration |
|---|---|
| 3 | `enum LinkType` (Wifi, Mobile, Ethernet, Other, None) |
| 6 | `data class LinkInfo(type, vpn, frequencyMhz, signalDbm, speedMbps)` |
| 14 | `enum Signal` (Strong, Good, Weak) |
| 16 | `signalOf(dbm)`: >= -55 Strong, >= -70 Good |
| 23 | `bandOf(mhz)`: "2.4 GHz" / "5 GHz" / "6 GHz" |
| 29 | `channelOf(mhz)` |

## domain/model/Sites.kt

[File](../../../shared/src/commonMain/kotlin/app/netshareplus/domain/model/Sites.kt). Domain usage and grouping into services.

| Line | Declaration | Description |
|---|---|---|
| 4 | `data class DomainUsage` | domain, bytes, connections, active, lastSeen, devices |
| 14 | `data class SiteUsage(name, domains)` | Sums over its domains (:15-19) |
| 22 | `enum SiteSort` | Data, Connections, Recent |
| 24 | `List<DomainUsage>.toSites(sort)` | Group and sort |
| 34 | `object SiteNames` | |
| 36 | `UNNAMED = "Other"` | Bare addresses |
| 38 | `private known` | Suffix table (YouTube, WhatsApp, Facebook, ...), longest first. **Add new services here** |
| 55 | `of(domain)` | Service name, else registrable domain (handles `.com.pk`, `.co.uk`) |
| 65 | `isAddress(host)` | IPv4 or IPv6 literal |

## domain/repository/

| File | Interface (line) | Members |
|---|---|---|
| [SharingRepository.kt](../../../shared/src/commonMain/kotlin/app/netshareplus/domain/repository/SharingRepository.kt) | `SharingRepository` :9 | flows `state`, `devices`, `traffic`, `sites`; `clearSites()` :14, `start()` :15, `stop()` :16, `setBlocked(ip, blocked)` :17 |
| [ClientRepository.kt](../../../shared/src/commonMain/kotlin/app/netshareplus/domain/repository/ClientRepository.kt) | `ClientRepository` :9 | `state`, `traffic`; `connect(hotspot)` :14 (VPN consent first), `disconnect()` :15, `fail(error)` :16 |
| [SettingsRepository.kt](../../../shared/src/commonMain/kotlin/app/netshareplus/domain/repository/SettingsRepository.kt) | `SettingsRepository` :9 | flows `themeMode`, `palette`, `options`, `customHotspot`; setters :14-17 |
| [VpnRepository.kt](../../../shared/src/commonMain/kotlin/app/netshareplus/domain/repository/VpnRepository.kt) | `VpnRepository` :5 | `isVpnActive: Flow<Boolean>` |

Consumers: the [ViewModels](../ui/viewmodels.md).

## util/Formatters.kt

[File](../../../shared/src/commonMain/kotlin/app/netshareplus/util/Formatters.kt)

| Line | Function | Description |
|---|---|---|
| 6 | `Long.toReadableSize()` | Decimal units, e.g. "1.2 GB"; no `String.format` so it compiles for iOS |
| 18 | `Long.toReadableSpeed()` | Size + "/s" |
