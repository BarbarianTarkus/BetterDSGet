# BetterDSGet

A native Android client for Synology **Download Station**, written from scratch.

BetterDSGet talks to the DSM Web API directly (address, DDNS or LAN) to manage
downloads on your NAS: tasks, RSS, BT search, eMule and server settings — in a
Compose UI built for phones, foldables and tablets.

> Status: **v0.1.0** (Material 3 + Monet release). Login (2FA + trusted device), task list and detail,
> new tasks (links and `.torrent`/`.nzb` upload), server settings, RSS, BT search,
> eMule filter, verification codes, RSS feed items, BT search sorting and categories, in-app browser with
> tap-to-add, bookmarks, app passcode lock, background completion notifications,
> and Glance home screen widgets are implemented.

## Install

[<img src="docs/assets/badge-obtainium.png" alt="Get it on Obtainium" height="60">](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22dev.betterdsget%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FBarbarianTarkus%2FBetterDSGet%22%2C%22author%22%3A%22BarbarianTarkus%22%2C%22name%22%3A%22BetterDSGet%22%2C%22preferredApkIndex%22%3A-1%2C%22additionalSettings%22%3A%22%7B%5C%22autoApkFilterByArch%5C%22%3Atrue%7D%22%7D)

Tap the badge on an Android device to add BetterDSGet to
[Obtainium](https://github.com/ImranR98/Obtainium); it installs from GitHub
releases, picks the APK for your device architecture and updates
automatically.

Each [release](https://github.com/BarbarianTarkus/BetterDSGet/releases)
publishes signed APKs:

| File | Use |
|------|-----|
| `BetterDSGet-<version>-arm64-v8a.apk` | Most phones and tablets |
| `BetterDSGet-<version>-armeabi-v7a.apk` | Older 32-bit ARM devices |
| `BetterDSGet-<version>-x86_64.apk` | x86_64 emulators |
| `BetterDSGet-<version>-x86.apk` | Older x86 emulators |
| `BetterDSGet-<version>-universal.apk` | Any supported device |

## Previews

| Downloads | Task Detail | BT Search |
| :---: | :---: | :---: |
| <img src="docs/screenshots/downloads-sage-dark.png" width="220" alt="Downloads" /> | <img src="docs/screenshots/task-detail.png" width="220" alt="Task Detail" /> | <img src="docs/screenshots/bt-search.png" width="220" alt="BT Search" /> |

### Tablet & Foldables

<img src="docs/screenshots/tablet-split.png" width="600" alt="Tablet Adaptive Split View" />

## Features

**Connect**
- Address, host:port or full URL; HTTP (5000/8000) and HTTPS (5001/8001) with
  the scheme chosen from the port unless you type one.
- 2FA: OTP entry, trusted device token so the next sign-in skips the code.
- Session resume after a restart without keeping the password.
- Several NAS accounts stored on the device: switch between them in Settings.
- LAN discovery of NAS devices (Bonjour _http._tcp / _https._tcp) fills the address field.
- TOFU certificate pinning per host, hard fail if the certificate changes.

**Download Station**
- Live task list with configurable polling (`3s`, `5s`, `15s`, or `Manual`), status, progress, speeds.
- Pause, resume, delete (with optional delete confirmation), finish now (force complete),
  change destination, clear completed.
- Task detail with transfer figures, the file list, connected seeds/leechers, trackers and peers.
- Full-title viewer on tasks and RSS items for long release names.
- New task from links, magnets and eD2k - with username and password for protected links - or by uploading a `.torrent`/`.nzb`.
- Torrent uploads list their files so you can untick the ones you do not want.
- Tasks waiting on a verification image show it in the app and send the typed code back.
- Enhanced destination folder picker backed by `SYNO.Core.File` with folder search and recent folders.
- Persisted filter (all, active, inactive and eMule tasks) and sort (name, size or progress); search by title;
  select several tasks and pause, resume or delete them in one request.
- Shared text and opened magnet, eD2k and `.torrent`/`.nzb` links land on the new-task screen.

**Server**
- Download, upload and per-category speed limits, default destination,
  download schedule, eMule switches and a separate eMule download folder.

**RSS and search**
- Feed list with update-one/update-all, add a feed site by URL, remove one, browse a
  feed's items (with full-title viewer) and send one straight to the queue.
- BT search on the NAS indexes with sorting by seeds, size, date or title, and the categories the NAS reports for the search.

**Browser**
- Built-in browser with a configurable default website; torrent, magnet, ed2k and NZB links open the new-task screen
  prefilled. Bookmarks stored on the device.

**Appearance & Platform**
- Material 3 + Monet theming: Sage (default), Dynamic (Android 12+ wallpaper colors),
  Lavender, Ocean Blue, Warm Amber, and an OLED pure black dark mode option.
- App passcode lock, with fingerprint / device-PIN unlock.
- Background check every 15 minutes (WorkManager) with completion and failure
  notifications, notification and badge toggles; a notification opens its task.
- Two Jetpack Glance home screen widgets: Summary and Recent Downloads.

## Not yet implemented

- QuickConnect is a non-goal (direct connections only).

## Testing

`:dsm` has unit tests that run against an in-process HTTP stub of the DSM API:

```bash
./gradlew :dsm:testDebugUnitTest
```

UI work was verified on an Android 36 emulator against a small mock DSM server
(`query.cgi`, `auth.cgi`, tasks, RSS, BT search, Core.File and settings), so the
flows can be exercised without a NAS.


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
