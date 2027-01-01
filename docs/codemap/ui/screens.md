# ui: screens and components

[Back to module](README.md). Root: `ui/src/commonMain/kotlin/app/netshareplus/presentation/screens/`.

## AppRoot.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/screens/AppRoot.kt). Bottom navigation, header, device banner. Called by `MainActivity`, desktop `Main.kt`, `Render.kt`.

| Line | Symbol | Description |
|---|---|---|
| 51 | `AppRoot(home)` | 4 tabs (Home, Devices, Sites, Settings) :59; VPN header text :111-117 (hidden if `!platform.showsVpn`); `platform.OnAppStart()` :84; tab body :119-124 |
| 131 | `SITES_TAB = 2` | Sites scrolls its own list, others scroll the whole column (:105) |
| 133 | `private List<Device>.onlineIps()` | For join/leave detection |

## HomeScreen.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/screens/HomeScreen.kt). Share / Get internet tab. Uses `HomeViewModel`, `LocalPlatform`.

| Line | Symbol | Description |
|---|---|---|
| 69-70 | `Warning`, `BUSY` | Warning colour; 50 KB/s makes the orb wobble faster |
| 73 | `HomeScreen` | Segmented switch between the two panes |
| 80 | `private Centered` | |
| 84 | `private Title` | Heading and subtitle |
| 90 | `private SharePane` | Orb, status, errors, `SharingSetup`, internet line, QR button, upstream/hotspot card with channel mismatch warning (:133), `TrafficCard` |
| 144 | `private InternetLine(status, offlineText)` | Checking / Online / Offline dot and text |
| 169 | `private QrSheet(hotspot, temporaryName, onClose)` | Bottom sheet with three choices: app QR, Other device (Wi-Fi and proxy details, setup page address), No app yet (QR of `http://host:port`); no QR or choices if ssid empty |
| 219 | `private JoinPane` | `ClientState` switch: Idle/Failed :231, Connecting :248, Connected :261 |
| 277 | `private ManualJoin(open, onOpen, onConnect)` | Name (with or without `DIRECT-ns-` prefix) and password; remembered through `platform.saved/save`; desktop may leave name empty (:289) |

## DevicesScreen.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/screens/DevicesScreen.kt). `DevicesScreen(viewModel)` :32: empty state, session total, one card per device with usage bar and Block/Unblock (:66).

## SitesScreen.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/screens/SitesScreen.kt). Uses `SitesViewModel`, `toSites`.

| Line | Symbol | Description |
|---|---|---|
| 48 | `ROWS = 50` | Max sites shown and max domains per site; the summary counts all |
| 51 | `SitesScreen` | Clear, summary, sort selector, lazy list that stays at the top when rows arrive there; logs counts only |
| 102 | `private SiteRow` | Expandable row with domains and device IPs |

## SettingsScreen.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/screens/SettingsScreen.kt)

| Line | Symbol | Description |
|---|---|---|
| 42 | `SettingsScreen` | Theme, colour, hotspot card, platform options (hidden if none), version |
| 69 | `private Toggle` | Title, subtitle, switch |
| 81 | `private HotspotCard(saved, onSave)` | Draft with validation; stored only on Save |

## components/Components.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/screens/components/Components.kt)

| Line | Composable | Description |
|---|---|---|
| 35 | `FrostCard(modifier, content)` | Translucent rounded card |
| 45 | `Muted(text, modifier)` | Secondary text |
| 49 | `Segmented(options, selected, onSelect)` | Pill selector |
| 71 | `WideButton(text, onClick)` | Full width button |
| 85 | `SoftField(value, onValueChange, placeholder, modifier, prefix, error)` | Text field, autocorrect off |

## components/Live.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/screens/components/Live.kt)

| Line | Composable | Description |
|---|---|---|
| 50 | `Orb(active, icon, label, busy, onClick)` | Big round button, wobbles when active |
| 78 | `PulsingDot(color)` | Live indicator |
| 90 | `PrimaryButton(text, icon, onClick)` | Main action |
| 106 | `TrafficCard(traffic)` | Speeds, peaks, 60 s graph, total |
| 141 | `private Speed` | One speed column |

## components/ConnectionCard.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/screens/components/ConnectionCard.kt)

| Line | Composable | Description |
|---|---|---|
| 22 | `channelText(mhz)` | Band and channel |
| 26 | `linkText(link)` | "Wi-Fi · 5 GHz ch 157 · Strong · 400 Mbps · VPN" |
| 54 | `LinkRow(label, value)` | |

## components/DeviceBanner.kt

[File](../../../ui/src/commonMain/kotlin/app/netshareplus/presentation/screens/components/DeviceBanner.kt)

| Line | Symbol |
|---|---|
| 25 | `data class DeviceAlert(ip, joined)` |
| 29 | `DeviceBanner(alert, modifier)`: slides in from the top |
