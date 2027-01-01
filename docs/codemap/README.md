# NetShare+ code map

Start here. Find the topic below, open the linked page, then go to the `file:line` it gives. Line numbers were correct when written; if one is off, search for the symbol name.

## Modules

```
androidApp  --> ui --> shared
desktopApp  --> ui --> shared
iosApp      --> shared.framework
```

| Module | What it holds | Index |
|---|---|---|
| `shared` | Models, repository interfaces, formatters, proxy server, internet check, logging | [shared](shared/README.md) |
| `ui` | Compose screens, ViewModels, theme, strings, `Platform` interface | [ui](ui/README.md) |
| `androidApp` | Wi-Fi sharing, foreground service, VPN service, Android `Platform` | [androidApp](androidApp/README.md) |
| `desktopApp` | Linux tunnel and hotspot, desktop `Platform` | [desktopApp](desktopApp/README.md) |
| `iosApp` | Placeholder Xcode app | [iosApp](iosApp/README.md) |
| root | Gradle, versions, commands | [build.md](build.md) |

## All pages

| Module | Pages |
|---|---|
| shared | [domain](shared/domain.md), [proxy](shared/proxy.md), [util](shared/util.md), [tests](shared/tests.md) |
| ui | [screens](ui/screens.md), [viewmodels](ui/viewmodels.md), [platform, theme, helpers](ui/platform-theme-helpers.md), [resources](ui/resources.md) |
| androidApp | [app and DI](androidApp/app-and-di.md), [presentation](androidApp/presentation.md), [data](androidApp/data.md), [sharing](androidApp/data-share.md), [receiving](androidApp/data-client.md), [native](androidApp/native.md), [build, manifest, resources](androidApp/build-manifest-resources.md) |
| desktopApp | [data](desktopApp/data.md), [scripts](desktopApp/scripts.md), [tests](desktopApp/tests.md) |

## Where do I change...

| Topic | Page |
|---|---|
| A screen or component | [ui/screens](ui/screens.md) |
| Screen state or actions | [ui/viewmodels](ui/viewmodels.md) |
| Text, icons | [ui/resources](ui/resources.md) |
| Colours, theme | [ui/platform, theme, helpers](ui/platform-theme-helpers.md) |
| Models, repository interfaces | [shared/domain](shared/domain.md) |
| HTTP/SOCKS proxy, UDP, site names | [shared/proxy](shared/proxy.md) |
| Setup page and app download for devices without the app | [shared/proxy](shared/proxy.md) |
| Auto-connect on a NetShare+ Wi-Fi (Android) | [androidApp/receiving](androidApp/data-client.md) |
| Logging | [shared/util](shared/util.md) |
| Hotspot creation and sharing (Android) | [androidApp/sharing](androidApp/data-share.md) |
| VPN tunnel, reconnect (Android) | [androidApp/receiving](androidApp/data-client.md) |
| Native tunnel calls | [androidApp/native](androidApp/native.md) |
| Permissions, manifest, QR scanner | [androidApp/build, manifest](androidApp/build-manifest-resources.md), [androidApp/presentation](androidApp/presentation.md) |
| Saved settings | [androidApp/data](androidApp/data.md), [desktopApp/data](desktopApp/data.md) |
| Hotspot and tunnel on Linux | [desktopApp/data](desktopApp/data.md), [desktopApp/scripts](desktopApp/scripts.md) |
| Dependency injection | [androidApp/app and DI](androidApp/app-and-di.md), [desktopApp](desktopApp/README.md) |
| Versions, build commands | [build.md](build.md) |

## Who implements each interface

| Interface (`shared` unless noted) | Android | Desktop |
|---|---|---|
| `SharingRepository` | `AndroidSharingRepository` | `DesktopSharing` |
| `ClientRepository` | `AndroidClientRepository` | `DesktopClient` |
| `SettingsRepository` | `PrefsSettingsRepository` | `Settings` |
| `VpnRepository` | `AndroidVpnRepository` | `DesktopVpn` |
| `Platform` (`ui`) | `AndroidPlatform` | `DesktopPlatform` |

## Not covered line by line

The `hev-socks5-tunnel` git submodule is third-party. [androidApp/native](androidApp/native.md) summarises it and how the app calls it.

## Oddities found while mapping

Each module index or page lists its own. These came from reading the code and were not reproduced by running it.
