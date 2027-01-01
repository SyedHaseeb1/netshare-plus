# shared: `data/proxy` (`jvmShared`)

[Back to module](README.md). Root: `shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/`.

## ProxyServer.kt

[File](../../../shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/ProxyServer.kt). One port speaking SOCKS5 (TCP and UDP) and HTTP proxy. Used by `DesktopSharing`, `AndroidSharingRepository`, tests, `PhoneSimulator`. Depends on `SiteTracker`, `HostSniffer`, `SiteNames`.

**`class ClientStats`** :22: per device `downloaded`, `uploaded`, `connections`, `lastSeen`.

**`class ProxyServer(port, allowClient, allowTarget, log, portal) : Closeable`** :37

Public:

| Line | Member | Description |
|---|---|---|
| 44-46 | `clients`, `sites`, `blocked` | Stats by IP, site counters, blocked IPs |
| 52 | `boundPort` | Real port (port 0 in tests) |
| 54 | `start()` | Bind, accept loop on a cached thread pool |
| 67 | `block(ip)` | Add to block list and close its sockets |
| 73 | `dropConnections()` | Close every open socket |
| 78 | `close()` | Server, connections, pool |

Private:

| Line | Function | Description |
|---|---|---|
| 84 | `serve(client)` | Refuse or count; first byte 5 = SOCKS, else HTTP |
| 112 | `socks` | RFC 1928, no auth; CONNECT or UDP_ASSOCIATE; reply 5 = refused, 7 = unsupported command |
| 134 | `udp` | UDP relay, lives as long as the control TCP connection; drops fragments and port 443; does not count DNS as a site |
| 206 | `http` | A bare path (the server itself was asked) goes to `portal`, if set (:212-218). Else CONNECT tunnel or rewritten plain request (strips `Proxy-*`, `Connection:`; adds `Connection: close`); 400 / 502 on errors |
| 242 | `readHead` | Request head, max 32 KB |
| 252 | `dial` | Resolve, filter by `allowTarget`, try each address (10 s) |
| 274 | `relay` | Both directions; counts bytes; sniffs the site name if the target is a bare address |
| 308 | `copy` | 32 KB pump, forwards before reporting, half-close |
| 326 | `DataInputStream.readHost` | SOCKS address types 1, 3, 4 |
| 333-341 | `skipFully`, `reply`, `shortBytes`, `writeText`, `quietlyClose` | Helpers |
| 345 | companion | SOCKS_VERSION, CONNECT, DNS 53, QUIC 443, UDP_ASSOCIATE, BUFFER, DATAGRAM, MAX_HEAD, HANDSHAKE_TIMEOUT 15 s, CONNECT_TIMEOUT 10 s |

## HostSniffer.kt

[File](../../../shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/HostSniffer.kt). Finds the domain in the first bytes of a connection.

| Line | Declaration | Description |
|---|---|---|
| 7 | `object HostSniffer` | |
| 8 | `sealed interface Result` | `Found(host)`, `NeedMore`, `None` |
| 17 | `sniff(data)` | TLS if first byte 0x16, else HTTP; gives up at 16 KB |
| 23 | `private http` | `Host:` header |
| 34 | `private tls` | Joins records, walks ClientHello, reads SNI extension (type 0) |
| 71 | `private number` | Big-endian integer |
| 74 | `private valid` | Length 1..253, letters/digits/`.-_`, lowercased |

## SiteTracker.kt

[File](../../../shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/SiteTracker.kt). In-memory per-domain counters, capped at 2000 names.

| Line | Declaration | Description |
|---|---|---|
| 8 | `class SiteTracker` | |
| 9 | `private class Counter` | bytes, connections, active, lastSeen, devices |
| 20 | `inner class Visit(device)` | One connection |
| 25 | `Visit.named` | |
| 27 | `Visit.name(domain)` | First call wins; bytes seen earlier are added; over the cap goes to "Other" |
| 40 | `Visit.add(count)` | |
| 50 | `Visit.close(fallback)` | Names if unnamed, lowers `active` |
| 57 | `snapshot(): List<DomainUsage>` | Read by sharing repositories every second |
| 64 | `clear()` | Sites tab "Clear" |

## InternetCheck.kt

[File](../../../shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/InternetCheck.kt). Requests `/generate_204`; only a 204 counts, so captive portals read as offline.

| Line | Declaration | Description |
|---|---|---|
| 9 | `class InternetCheck(targets)` | Default targets: `connectivitycheck.gstatic.com`, `cp.cloudflare.com` (:61) |
| 11 | `enum Result` | Online, Offline, ProxyUnreachable |
| 14 | `direct()` | Own connection (sharer) |
| 19 | `viaProxy(host, port)` | Through SOCKS5 (receiver) |
| 44, 46 | `private address`, `attempt` | 6 s timeout (:60) |

Callers: `DesktopSharing.watch`, `DesktopClient.connect`, `AndroidSharingRepository`, `TunnelVpnService`.

## Portal.kt

[File](../../../shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/Portal.kt). `class Portal(app: File?, fileName: String)` :11: the page for devices without the app, served when a browser opens the proxy's own address (called from `ProxyServer.http`).

| Line | Member | Description |
|---|---|---|
| 13 | `serve` | `/netshare.id` answers the host check; `/netshare.apk` sends the app file, named with its version; other paths return the page; only GET and HEAD |
| 39 | `page` | Picks steps from the User-Agent; offers the download on Android only |

Android passes its own APK (`AndroidSharingRepository.installableApk`); desktop passes the one it carries (`androidApp()` in `DesktopSharing.kt`, copied in by the `copyAndroidApp` Gradle task).

## NetShareHost.kt

[File](../../../shared/src/jvmShared/kotlin/app/netshareplus/data/proxy/NetShareHost.kt). `isNetShareHost(host, port, sockets)`: asks `/netshare.id` to tell whether a router is a NetShare+ host. Used by `androidApp` `NetShareWifi`.
