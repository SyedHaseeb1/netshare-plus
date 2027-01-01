# shared: tests

[Back to module](README.md). Run with `./gradlew :shared:desktopTest`.

## commonTest (`shared/src/commonTest/kotlin/app/netshareplus/`)

| File | Class | Tests (line) |
|---|---|---|
| [CustomHotspotTest](../../../shared/src/commonTest/kotlin/app/netshareplus/domain/CustomHotspotTest.kt) | :7 | `usesValidValues` :9, `fallsBackWhenBlankOrInvalid` :16 |
| [HotspotTest](../../../shared/src/commonTest/kotlin/app/netshareplus/domain/HotspotTest.kt) | :8 | `qrTextRoundTrips` :10, `rejectsOtherQrCodes` :16 |
| [HotspotTypedTest](../../../shared/src/commonTest/kotlin/app/netshareplus/domain/HotspotTypedTest.kt) | :8 | `typedDetailsTravelToTheService` :10 |
| [LinkInfoTest](../../../shared/src/commonTest/kotlin/app/netshareplus/domain/LinkInfoTest.kt) | :8 | `namesBandsAndChannels` :10 |
| [TrafficTest](../../../shared/src/commonTest/kotlin/app/netshareplus/domain/TrafficTest.kt) | :7 | `turnsTotalsIntoSpeedsAndKeepsAMinute` :9 |
| [FormattersTest](../../../shared/src/commonTest/kotlin/app/netshareplus/util/FormattersTest.kt) | :6 | `sizes` :8 |

## jvmSharedTest (`shared/src/jvmSharedTest/kotlin/app/netshareplus/`)

| File | Class | Tests and helpers (line) |
|---|---|---|
| [HostSnifferTest](../../../shared/src/jvmSharedTest/kotlin/app/netshareplus/data/HostSnifferTest.kt) | :10 | helper `clientHello` :12; `readsTheServerNameFromTls` :20, `readsTheHostHeaderFromHttp` :29, `givesUpOnOtherData` :36 |
| [InternetCheckTest](../../../shared/src/jvmSharedTest/kotlin/app/netshareplus/data/InternetCheckTest.kt) | :13 | local 204 server :15; `onlineDirectlyAndThroughTheProxy` :39, `aLoginPageIsNotInternet` :45, `saysWhenTheSharingPhoneIsGone` :52 |
| [ProxyServerTest](../../../shared/src/jvmSharedTest/kotlin/app/netshareplus/data/ProxyServerTest.kt) | :17 | echo server :23, `socksRequest` :47; SOCKS TCP :56, UDP :66, HTTP CONNECT :87, plain HTTP rewrite :98, forbidden target :108, blocked device :114 |
| [SiteTrackerTest](../../../shared/src/jvmSharedTest/kotlin/app/netshareplus/data/SiteTrackerTest.kt) | :9 | `countsAndGroupsBySite` :11 |
| [AppLogTest](../../../shared/src/jvmSharedTest/kotlin/app/netshareplus/util/AppLogTest.kt) | :9 | `writesToFileAndConsole` :11 |
| [SubnetTest](../../../shared/src/jvmSharedTest/kotlin/app/netshareplus/util/SubnetTest.kt) | :8 | `matchesOnlyTheSameNetwork` :12 |

## PortalTest.kt

[File](../../../shared/src/jvmSharedTest/kotlin/app/netshareplus/data/PortalTest.kt). class :15; `offersTheAppToAndroid` :37, `tellsOtherDevicesHowToSetTheProxy` :46, `sendsTheWholeAppFile` :63, `namesTheDownloadAsAsked` :73, `offersNoDownloadWithoutAnApp` :79, `isRecognisedAsANetShareHost` :86, `otherServersAreNotMistakenForAHost` :91, `refusesDevicesThatAreNotAllowed` :99.
