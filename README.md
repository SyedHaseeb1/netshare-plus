# NetShare+

Share one Android phone's internet with other devices. No root, no server. A second phone running NetShare+ connects by scanning a QR code, with no proxy settings to edit.

**Version 0.2** · Android 10 (API 29) or newer · Kotlin + Jetpack Compose

## Screenshots

The app's screens with sample data, made by `./gradlew :desktopApp:screenshots`.

| Ready | Sharing | Connect a device | Without the app |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/0.2/ready.png" width="200" alt="Ready"> | <img src="docs/screenshots/0.2/sharing.png" width="200" alt="Sharing"> | <img src="docs/screenshots/0.2/qr.png" width="200" alt="Connect a device"> | <img src="docs/screenshots/0.2/no-app.png" width="200" alt="Without the app"> |

| Devices | Sites | Settings |
|:---:|:---:|:---:|
| <img src="docs/screenshots/0.2/devices.png" width="200" alt="Devices"> | <img src="docs/screenshots/0.2/sites.png" width="200" alt="Sites"> | <img src="docs/screenshots/0.2/settings.png" width="200" alt="Settings"> |

| Get internet | Connected (dark) |
|:---:|:---:|
| <img src="docs/screenshots/0.2/get-internet.png" width="200" alt="Get internet"> | <img src="docs/screenshots/0.2/connected-dark.png" width="200" alt="Connected (dark)"> |

## Features

- **Share internet** over your own Wi-Fi network, from Wi-Fi or mobile data
- **Your own network name and password** (Settings, used while Wi-Fi is on)
- **QR connect:** the other phone joins and turns on VPN mode by itself
- **Auto-connect:** an open NetShare+ on a NetShare+ Wi-Fi connects without a scan
- **Setup page** for devices without the app, with the Android app to download
- **Other devices** (laptop, TV) can join by hand and set a proxy
- **Live view:** speeds, session peaks, a traffic graph and the session total
- **Internet check:** green when the internet works, red when it does not
- **Devices list** with per-device usage and blocking
- **Sites list:** data and connections per site, grouped (for example all YouTube addresses together)
- **Stays connected:** after a QR or typed join, the receiving phone rejoins after a Wi-Fi drop; only *Disconnect* ends it (an auto-connected session ends when that Wi-Fi is lost)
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
- The receiving phone joins with `WifiNetworkSpecifier` (or uses the Wi-Fi it is already on) and runs a local `VpnService`. [hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel) turns its traffic into SOCKS5.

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

### Export all builds

```bash
# Android (both APKs and the release bundle)
./gradlew assembleDebug-internal assembleRelease-pub bundleRelease-pub

# Desktop, on Linux
./gradlew :desktopApp:createDistributable          # app folder
./gradlew :desktopApp:packageUberJarForCurrentOS   # single .jar, needs Java
./gradlew :desktopApp:packageDeb                   # needs dpkg-deb and fakeroot
./gradlew :desktopApp:packageRpm                   # needs rpmbuild
./gradlew :desktopApp:setupLinux                   # installs for your user

# Desktop, on Windows
.\gradlew :desktopApp:packageMsi :desktopApp:packageExe

# iOS framework only, on macOS
./gradlew :shared:linkReleaseFrameworkIosArm64 :shared:linkReleaseFrameworkIosSimulatorArm64
```

| Build | Output |
|---|---|
| Debug APK | `androidApp/build/outputs/apk/debug-internal/netshare-plus-0.2-debug-internal.apk` |
| Release APK | `androidApp/build/outputs/apk/release-pub/netshare-plus-0.2-release-pub.apk` |
| Release bundle | `androidApp/build/outputs/bundle/release-pub/androidApp-release-pub.aab` |
| App folder | `desktopApp/build/compose/binaries/main/app/netshare-plus/` |
| Jar | `desktopApp/build/compose/jars/netshare-plus-linux-x64-0.2.0.jar` |
| `.deb` | `desktopApp/build/compose/binaries/main/deb/netshare-plus_0.2.0_amd64.deb` |
| `.rpm`, `.msi`, `.exe` | `desktopApp/build/compose/binaries/main/rpm/`, `msi/`, `exe/` |
| `setupLinux` | `~/.local/share/netshare-plus/` and `~/.local/share/applications/netshare-plus.desktop` |
| iOS framework | `shared/build/bin/<target>/releaseFramework/Shared.framework` |

- The desktop packages need `jpackage`, which Android Studio's JDK lacks. The build then uses an
  installed Temurin JDK of the same version. If you still see `'jpackage' is missing`, install one or
  run with a full JDK: `JAVA_HOME=/path/to/jdk ./gradlew --no-daemon ...`
- On Linux `packageMsi` and `packageExe` are skipped and produce nothing.
- The Windows build is untested, and probably fails now that the desktop app builds the Android
  app with Unix commands (`cp`, `ndk-build`).
- iOS has no installable export: the app cannot connect yet and has not been built in Xcode.

Checked on Linux: the Android command, app folder, jar, `.deb` and `setupLinux` (into a
temporary folder) built. `.rpm` failed here for lack of `rpmbuild`. The Windows and macOS
commands have only been checked as task names.

## Project layout

```
shared/src/
├── commonMain/    models, repository interfaces, formatting (no platform code)
└── jvmShared/     proxy, setup page, site sniffing and logging, for Android and desktop
ui/src/commonMain/   the screens, theme, view models, texts and icons of both apps
androidApp/          hotspots, VPN, camera and permissions
desktopApp/          Linux tunnel, sharing and settings; bundles the Android app
iosApp/              empty app (setup only)
design/            HTML design prototypes (v5 matches the app)
docs/              design note, code map and screenshots
```

## Desktop

**Linux** gets and shares internet. **Windows** can only share on the current network, and
has not been run.

- **Get internet:** enter the phone's Wi-Fi name and password (or join it yourself), then
  Connect. It asks for your admin password and sends all traffic through the phone.
  Disconnecting, closing or a crash restores your network.
- **Share:** creates a Wi-Fi Direct network with a QR code, like the phone, and the computer
  stays on its own Wi-Fi. Asks for your admin password. Without a Wi-Fi card it shares on the
  current network instead. With `nft`, devices that join its network get the setup page by
  themselves.
- Needs NetworkManager, `wpa_supplicant`, `pkexec`, `iw`, and `dnsmasq` for the hotspot.
- `./gradlew :desktopApp:tunnelTest` tests the connection in a private network, without
  admin rights (needs `dnsmasq`, `nft`, `dig` and `curl`).
- The desktop build includes the Android `release-pub` APK, so it needs the Android SDK and
  NDK too.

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
- The open app connects **without asking** to any Wi-Fi whose router answers as NetShare+ on port 8282 (Android asks for the VPN only the first time). The answer is not authenticated, so such a network can see and redirect the phone's traffic.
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
