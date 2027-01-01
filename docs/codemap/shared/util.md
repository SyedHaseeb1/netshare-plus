# shared: `util` (`jvmShared`)

[Back to module](README.md). `toReadableSize` is in `commonMain`: see [domain.md](domain.md#utilformatterskt).

## AppLog.kt

[File](../../../shared/src/jvmShared/kotlin/app/netshareplus/util/AppLog.kt). File log `netshare.log` for connection events. Site names, visited addresses and passwords must never be written here (:11).

| Line | Declaration | Description |
|---|---|---|
| 15 | `object AppLog` | Single-thread daemon writer, rotates to `.old` at 512 KB |
| 23 | `init(directory, console)` | Android: `filesDir` + logcat (`NetShareApp.kt:13`); desktop: `~/.local/state/netshare-plus` ([Main.kt](../../../desktopApp/src/main/kotlin/app/netshareplus/desktop/Main.kt):40-41) |
| 28 | `add(message)` | Console now, file asynchronously; before `init` console only |
| 42 | `flush()` | Wait for queued writes (tests) |

Screens log through `Platform.log`, which both apps route to `AppLog.add`.

## Subnet.kt

[File](../../../shared/src/jvmShared/kotlin/app/netshareplus/util/Subnet.kt)

| Line | Function | Description |
|---|---|---|
| 6 | `InetAddress.inSubnet(of, prefixLength)` | Same-prefix test; false for mixed families or prefix 0. Decides which clients the proxy accepts (`DesktopSharing.isNearby`, `AndroidSharingRepository.kt:206`) |
