# NetShare+ design

**Intent:** share one Android phone's internet (including its VPN) with nearby devices, without root and without editing proxy settings where possible.

**Approved UI:** `design/v4.html` (white by default; Light, Dark, System).

**Decided:** Kotlin + Jetpack Compose. Wi-Fi Direct between devices, no server of our own.
- Sharing phone: Wi-Fi Direct group plus proxy.
- Receiving phone with the app: scan QR, join, local VPN mode sends all traffic to the sharing phone.
- Other devices: join and set the proxy by hand.

**Approaches:** (1) manual proxy only: simplest, but every device needs settings and some apps ignore it. (2) Adds VPN mode in our app: no settings, more networking work. Chosen: 2, built after 1. Flutter and KMP were rejected because the hard parts are Android APIs.

**Unproven:** that shared traffic goes through the phone's VPN. Test this first.

**Status:** screens only, with sample data. No networking, camera or VPN mode yet.

## Code layout (clean architecture)
- `domain/`: plain models and repository interfaces. No Android imports.
- `data/`: implementations of those interfaces.
- `presentation/`: MVVM. `activities/`, `fragments/`, `screens/` (shared parts in `screens/components/`), `viewmodels/`, `helpers/` (UI extensions), `theme/`.
- One ViewModel per screen.
- `util/`: helpers and extension functions.
- `di/`: Koin modules.
- Simple classes. Add a use case only when there is logic to put in it.
