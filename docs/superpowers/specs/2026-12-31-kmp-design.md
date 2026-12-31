# NetShare+ on Kotlin Multiplatform

## Intent
One codebase for Android, iOS, Linux and Windows, so a computer or iPhone can get
internet from a phone running NetShare+. `master` keeps the Android-only app.

## What each platform does
| Platform | Get internet | Share internet |
|---|---|---|
| Android | yes, as today | yes, as today |
| Linux | yes (first) | later |
| Windows | yes | later |
| iOS | yes | no: apps cannot create a hotspot |

Non-goals for this round: desktop sharing, app store releases, iOS sharing.

## Approaches considered
1. **Android and desktop receiving first, iOS alongside as code** (chosen).
2. Desktop sharing and receiving at once: much more work before anything runs.
3. All platforms to the same level: iOS would hold up the rest.

## Structure
- `shared`: domain models, repository interfaces, ViewModels, Compose screens, strings.
  - `commonMain`: everything with no platform API.
  - `jvmShared` (Android + desktop): proxy server, sniffing, probes (they use `java.net`).
  - `androidMain`, `desktopMain`, `iosMain`: the platform parts.
- `androidApp`, `desktopApp`, `iosApp` (Swift shell and Network Extension).

Android keeps its current behaviour. It moves first, with its tests, before any new platform.

## Platform parts
- **Android:** existing hotspot, proxy service and VPN.
- **Desktop:** the person joins the Wi-Fi in the operating system, then enters the address
  in the app (found from the gateway where possible). The app runs
  `hev-socks5-tunnel` on a TUN device (Wintun on Windows). Needs admin rights, asked
  for only on Connect. Routes and DNS must be restored on disconnect and after a crash.
  Joining Wi-Fi from inside the app can come later.
- **iOS:** `NEHotspotConfiguration` to join, `NEPacketTunnelProvider` with
  `hev-socks5-tunnel` for the VPN.

## Testing
- Common tests for models, parsing and sniffing; desktop tests for commands and route
  setup and restore.
- Linux: run for real here. Windows: needs a Windows machine or CI.
- **iOS cannot be linked, run or tested on Linux.** Kotlin iOS code can at best be
  compiled to libraries; Swift code cannot be compiled at all. It is marked untested
  until a macOS machine or a macOS CI runner (for example GitHub Actions) builds it.

## Order
1. Restructure into `shared` + `androidApp`; Android builds and passes tests.
2. Linux receiver, tested against the phone.
3. Windows receiver.
4. iOS code.
