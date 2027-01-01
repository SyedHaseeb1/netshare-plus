# NetShare+

Share one Android phone's internet with other devices. No root, no server. A second phone running NetShare+ connects by scanning a QR code, with no proxy settings to edit.

**Version 0.2** · Android 10 (API 29) or newer · Kotlin + Jetpack Compose

## Screenshots

From the app (Xiaomi, Android 12):

| Ready | Sharing | Get internet | Settings |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/ready.png" width="200" alt="Ready to share"> | <img src="docs/screenshots/sharing.png" width="200" alt="Sharing, internet is working"> | <img src="docs/screenshots/get-internet.png" width="200" alt="Scan to connect"> | <img src="docs/screenshots/settings.png" width="200" alt="Settings"> |

Design previews, rendered from [`design/v5.html`](design/v5.html) with sample data:

| Connect a device | Connected (dark) | Devices |
|:---:|:---:|:---:|
| <img src="docs/screenshots/design-qr.png" width="200" alt="QR code sheet"> | <img src="docs/screenshots/design-connected-dark.png" width="200" alt="Connected, dark theme"> | <img src="docs/screenshots/design-devices.png" width="200" alt="Device list"> |

## Features

- **Share internet** over your own Wi-Fi network, from Wi-Fi or mobile data
- **Your own network name and password** (Settings, used while Wi-Fi is on)
- **QR connect:** the other phone joins and turns on VPN mode by itself
- **Other devices** (laptop, TV) can join by hand and set a proxy
- **Live view:** speeds, session peaks, a traffic graph and the session total
- **Internet check:** green when the internet works, red when it does not
- **Devices list** with per-device usage and blocking
- **Sites list:** data and connections per site, grouped (for example all YouTube addresses together)
- **Stays connected:** the receiving phone rejoins after a Wi-Fi drop; only *Disconnect* ends it
- Light, dark and system themes in Violet, Emerald or Gold

## How to use

**On the phone that has internet**
1. Open NetShare+ and tap the power button.
2. Allow the permissions.
3. Tap **Connect a device** to show the QR code.

**On a second Android phone**

Already on the sharing device's Wi-Fi? Just open NetShare+ and it connects by itself (Android asks once to allow the VPN). Otherwise:

1. Install NetShare+ and choose **Get internet**.
2. Tap scan and point at the code.
3. Accept the Wi-Fi and VPN prompts.

**Without the app:** on a hotspot made by a Linux computer, the page opens by itself as a "sign in to network" prompt (needs `nft`) and offers Android phones the app, which the desktop build carries inside it. A phone cannot do that without root, so there: join the Wi-Fi, then choose **No app yet** on the QR screen and scan that code (or type `http://192.168.49.1:8282`). The page shows steps for that device and, on Android, downloads the app from the sharing phone.

**On any other device:** choose **Other device** on the QR screen, join that Wi-Fi, then set its proxy to manual with the host and port shown (`192.168.49.1:8282` while Wi-Fi is on). Apps that ignore the system proxy will not connect.

### Wi-Fi on or off?

| Sharing phone's Wi-Fi | Hotspot used | Name and password |
|---|---|---|
| On (connected or not) | Wi-Fi Direct | Same every time |
| Off | Android local-only hotspot | New every time, so scan again |

To share mobile data, turn mobile data on. Wi-Fi may be on or off.

## How it works

```
 Receiving phone                          Sharing phone
 ┌──────────────────────┐   Wi-Fi    ┌──────────────────────┐
 │ apps → VPN → tun2socks├──────────►│ SOCKS5 / HTTP proxy  ├──► internet
 └──────────────────────┘            └──────────────────────┘
```

- The sharing phone creates the hotspot and runs a proxy for SOCKS5 (TCP and UDP) and HTTP on one port.
- The receiving phone joins with `WifiNetworkSpecifier` and runs a local `VpnService`. [hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel) turns its traffic into SOCKS5.

## Build

Needs Android Studio (or the Android SDK) with SDK 37 and NDK `28.2.13676358`.

```bash
git clone --recurse-submodules <repo-url>
cd netshare-plus
./gradlew assembleDebug-internal      # or assembleRelease-pub
adb install -r androidApp/build/outputs/apk/debug-internal/*.apk
./gradlew test
```

In Android Studio, pick the version under **Build Variants**.

| Variant | Use | Note |
|---|---|---|
| `debug-internal` | Daily development | Installs as a separate `-debug-internal` version |
| `release-pub` | For sharing | Signed with the **debug key**. Use your own key before publishing |

The native tunnel is built from a copy under `~/.gradle/netshare-native/`, because `ndk-build` fails on paths with spaces.

## Project layout

```
shared/src/
├── commonMain/    models, repository interfaces, formatting (no platform code)
└── jvmShared/     proxy, site sniffing and logging, for Android and desktop
ui/src/commonMain/   the screens, theme, view models, texts and icons of both apps
androidApp/          hotspots, VPN, camera and permissions
desktopApp/          Linux tunnel, sharing and settings
iosApp/              empty app (setup only)
design/            HTML design prototypes (v5 matches the app)
docs/              design note and screenshots
```

## Desktop

**Linux** gets and shares internet. **Windows** can only share on the current network, and
has not been run.

- **Get internet:** enter the phone's Wi-Fi name and password (or join it yourself), then
  Connect. It asks for your admin password and sends all traffic through the phone.
  Disconnecting, closing or a crash restores your network.
- **Share:** creates a Wi-Fi Direct network with a QR code, like the phone, and the computer
  stays on its own Wi-Fi. Asks for your admin password. Without a Wi-Fi card it shares on the
  current network instead.
- Needs NetworkManager, `wpa_supplicant`, `pkexec`, `iw`, and `dnsmasq` for the hotspot.
- `./gradlew :desktopApp:tunnelTest` tests the connection in a private network, without
  admin rights.

| Command | Result |
|---|---|
| `./gradlew :desktopApp:run` | run it |
| `./gradlew :desktopApp:setupLinux` | install for your user into `~/.local`, with a menu entry |
| `./gradlew :desktopApp:packageDeb` | `.deb` for Debian and Ubuntu |
| `./gradlew :desktopApp:packageRpm` | `.rpm` (needs `rpmbuild`) |
| `.\gradlew :desktopApp:packageMsi` or `packageExe` | Windows installer (run on Windows) |

Installers are written to `desktopApp/build/compose/binaries/main/`.

## iOS (setup only)

`iosApp/` is an empty app linked to the shared code. It **cannot connect yet** and has
never been built in Xcode. On a Mac: open `iosApp/iosApp.xcodeproj`, choose your team
under Signing, and run.

## Status

**Tested:** two real phones (Android 12 sharing, Android 13 receiving) connected with working internet over Wi-Fi Direct.

**Not yet tested**
- Whether shared traffic goes through a VPN running on the sharing phone
- A second phone connecting to the Wi-Fi-off hotspot
- Automatic rejoin after Wi-Fi is switched off and on
- Joining by hand from a laptop or TV

## Limits and safety

- The proxy has **no password**. Only devices on the hotspot can use it, so share the QR code with people you trust.
- If a VPN on the sharing phone drops, sharing **continues without it**.
- VPN mode on the receiving phone carries IPv4 only.
- A phone receiving internet cannot share it onward.
- Emulators and WayDroid cannot create or join the hotspot.

## What the sharing phone can see

The **Sites** tab lists the domains connected devices use, read from the start of each connection. It cannot see pages or messages inside HTTPS. The list stays in memory and is cleared when sharing stops. NetShare+ tells the receiving phone about this; tell people who join by hand yourself. To name sites, QUIC (UDP port 443) is blocked, so apps use ordinary HTTPS.

## Third-party

- [hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel) (MIT)
- [ZXing](https://github.com/zxing/zxing) and [zxing-android-embedded](https://github.com/journeyapps/zxing-android-embedded) (Apache 2.0)
- [Koin](https://insert-koin.io) (Apache 2.0)
