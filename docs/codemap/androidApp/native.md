# Native library: hev-socks5-tunnel

[Back to index](README.md) | [Caller](data-client.md)

`androidApp/src/main/jni/hev-socks5-tunnel/` is a third-party git submodule (<https://github.com/heiher/hev-socks5-tunnel>, MIT licence, pinned at `74a76b9`, see [.gitmodules](../../../.gitmodules)). It turns VPN (TUN) packets into SOCKS5 connections. There is no first-party C/C++ in this module. The submodule is summarised here, not reviewed.

## Layout

| Directory | Content |
|---|---|
| `src/` | tunnel sources: config, main, JNI, TCP/UDP sessions, per-OS TUN drivers |
| `src/core/` | SOCKS5 core (has its own `.git`) |
| `src/misc/` | logger, lists, ring buffer, utilities |
| `third-part/` | `yaml`, `lwip`, `hev-task-system`, `wintun` |
| `android/`, `conf/`, `tests/`, `docker/` | upstream extras, not used by our build task as a build target |

## How we build it
`androidApp/build.gradle.kts:50-79` (`buildTunnel`) copies the sources to the Gradle user home (`netshare-native/source`, because ndk-build fails on paths with spaces) and runs `ndk-build` with its `Android.mk` and `Application.mk`. Only the shared library module `hev-socks5-tunnel` is built, for `arm64-v8a`, `armeabi-v7a`, `x86_64`, platform `android-29`.

## How we call into it

JNI glue is upstream `src/hev-jni.c`. `JNI_OnLoad` (line 74) finds the class `PKGNAME/CLSNAME` (85), which our flags set to `app/netshareplus/data/client/TunnelNative`, and registers the methods (59-65).

| Kotlin (`TunnelNative.kt`) | C (`src/hev-jni.c`) | Behaviour |
|---|---|---|
| `TProxyStartService(path, fd)` | `native_start_service` (116) | runs `hev_socks5_tunnel_main(path, fd)` on a new thread (105); false if already running or setup fails |
| `TProxyStopService()` | `native_stop_service` (167) | `hev_socks5_tunnel_quit()` and joins the thread |
| `TProxyIsRunning()` | `native_is_running` (188) | not called by us |
| `TProxyGetStats()` | `native_get_stats` (195) | `[tx_packets, tx_bytes, rx_packets, rx_bytes]` from `hev_socks5_tunnel_stats` |

A true result from start means the thread was created, not that the tunnel came up.

## Config we pass
Written by `data/client/TunnelVpnService.kt:206-217` to `cacheDir/tunnel.yml`: `tunnel.mtu` 8500, `tunnel.ipv4` 198.18.0.1, `socks5.address` and `socks5.port` of the sharing phone, `socks5.udp: 'udp'`. The file descriptor is the one from `VpnService.Builder.establish()`.
