# desktopApp: root shell scripts

[Back to module](README.md). Both are bundled resources, read as text and run with `pkexec /bin/sh -c`. Both print `ready...` or `error: ...` and stay up until a line or EOF on stdin.

## tunnel.sh

[File](../../../desktopApp/src/main/resources/tunnel.sh). Args: tunnel program, phone IPv4, port. Caller: `DesktopClient.start`.

| Lines | Step |
|---|---|
| 11-17 | `cleanup` trap: unmount DNS file, kill tunnel |
| 19 | `fail()` |
| 21-23 | Phone must be on the local network; `netshare0` must not exist |
| 25-37 | Write config (TUN 198.18.0.1, MTU 8500, SOCKS5 with UDP), start `hev-socks5-tunnel` |
| 39-45 | Wait for the device |
| 48-51 | Two half routes for IPv4 and IPv6 |
| 54-62 | DNS 1.1.1.1/8.8.8.8 through systemd-resolved, else bind-mount `resolv.conf` |
| 64-65 | `ready`, wait |

## hotspot.sh

[File](../../../desktopApp/src/main/resources/hotspot.sh). Args: Wi-Fi card, name, frequency; password is the first stdin line. Prints `ready <device>`. Caller: `DesktopSharing.makeHotspot`. Needs `busctl`, `iw`, `nmcli`, `ip`, `dnsmasq`, wpa_supplicant over D-Bus; `nft` is optional (captive portal).

| Lines | Function or step |
|---|---|
| 16-22 | `fail`, `call` (busctl), `path_of` (interface object), `broadcasting`, `reload_messages` |
| 25-29 | `hide_start` / `show_start`: temporarily block the `GroupStarted` D-Bus signal so NetworkManager does not remove the group |
| 31-44 | `cleanup` and traps |
| 46-49 | Remove leftovers |
| 52-54 | Tell NetworkManager not to manage `p2p-<card>-*` |
| 56-64 | `AddPersistentGroup`, `GroupAdd` on the chosen frequency |
| 65-74 | Wait for the new device to broadcast |
| 76-121 | Address 192.168.49.1/24; captive portal: `portal_rules`/`remove_portal` (`nft` table `netshare_portal`, port 80 to 8282), `start_dnsmasq`, `serve_addresses` (DHCP, and DNS answering every name with the host; plain DHCP if that fails). The block between `portal-begin` and `portal-end` is run by `tunnel-test.sh` |
| 122-123 | `ready`, wait |

Files it touches while running: `/run/NetworkManager/conf.d/90-netshare.conf`, `/etc/dbus-1/system.d/netshare.conf`.
