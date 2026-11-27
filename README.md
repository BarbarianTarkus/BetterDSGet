# BetterDSGet

A native Android client for Synology **Download Station**, written from scratch.

BetterDSGet talks to the DSM Web API directly (address, DDNS or LAN) to manage
downloads on your NAS: tasks, RSS, BT search, eMule and server settings — in a
Compose UI built for phones, foldables and tablets.

> Status: working preview. Login (2FA + trusted device), task list and detail,
> new tasks (links and .torrent/.nzb upload), server settings, RSS, BT search,
> eMule filter, RSS feed items, BT search sorting, in-app browser with
> tap-to-add, bookmarks, an app passcode lock, background completion notifications
> and a home screen widget are implemented. Not yet released.

## Why

The official DS get app is a legacy XML-View app that has not kept up with the
platform: no notifications, no background sync, no home screen widget, no
predictable update path. BetterDSGet re-implements the same features natively,
and adds what the NAS should have told you long ago.

## Principles

- Free and open source (GPL-3.0). No ads, no paid tier, no analytics, no telemetry.
- Your credentials stay on the device. HTTPS is the default; certificate pinning
  is per profile (trust on first use, hard fail on change).
- Direct connection only: LAN address, hostname or DDNS. No Synology QuickConnect
  relay.

## Requirements

- A Synology NAS running DSM 6.2 or newer with **Download Station** installed.
- Android 8.0 (API 26) or newer.

## Building

```bash
./gradlew assembleDebug
```

The build needs JDK 17+ (JDK 21 recommended) and Android SDK platform 37.2.
Point `local.properties` at your SDK:

```properties
sdk.dir=/path/to/android-sdk
```

### Modules

| Module | Contents |
|--------|----------|
| `:app` | Compose UI, navigation, platform integration |
| `:dsm` | DSM Web API client (OkHttp, kotlinx.serialization), no Android UI |

## License

GPL-3.0. See [LICENSE](LICENSE).
