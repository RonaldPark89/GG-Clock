# GG Clock (개굴)

**English** | [한국어](README.ko.md) · [![Sponsor](https://img.shields.io/badge/Sponsor-%E2%9D%A4-ea4aaa?logo=githubsponsors&logoColor=white)](https://github.com/sponsors/RonaldPark89) · [Download](https://github.com/RonaldPark89/GG-Clock/releases/latest)

A clock app for a **Galaxy phone + Pixel Watch** that keeps alarms, timers, Do Not
Disturb, and sleep/bedtime mode in sync between the two. Its Korean name, 개굴, is
the sound a frog makes, and GG stands for Galaxy + Google.

The Pixel Watch syncs alarms and DND only with Pixel phones. GG Clock replaces
the clock app on your Galaxy phone and comes with a matching watch app, so both
devices share the same alarms, timers, and modes.

## Features

- **Alarms on both devices.** Set them on the phone or the watch. Both ring;
  dismiss or snooze on one and the other stops too. The watch keeps its own
  copy, so it still rings when the phone is out of range.
- **Timers on both devices.** Start, pause, add a minute, or delete from either
  side; both ring when time is up.
- **Do Not Disturb, both ways.** Turning DND on or off on one device does the same
  on the other.
- **Sleep mode ↔ bedtime mode.** Samsung sleep mode on the phone and bedtime mode
  on the watch follow each other.
- **One way to set time.** Timers and alarms share a three-column time wheel: tap
  a column, then turn the crown (watch) or swipe (phone).
- **Frog alarm sounds.** Six to choose from per alarm, with preview.
- **Korean and English**, following the device language.

## Screens

Same three sections, in the same order, on both devices: Timer → Alarm → Do Not
Disturb. Color tells you the feature: sage for timers, mint for alarms, slate for
DND and sleep/bedtime.

![Watch](docs/design/watch.png)

![Phone](docs/design/phone.png)

![One way to set time](docs/design/time-setting.png)

These are design mockups (sources in [`docs/design/src`](docs/design/src)); the
apps follow them closely.

## Install

**Requirements:** a Samsung Galaxy phone (Android 8.0+) and a Wear OS 3+ watch
(made for the Pixel Watch). Tested on a Galaxy Z Fold8 and a Pixel Watch 5, both
on Android 17. You need a computer with [adb](https://developer.android.com/tools/adb)
for a few one-time permissions the watch has no screen for.

1. Download `GG-Clock-phone-*.apk` and `GG-Clock-watch-*.apk` from the
   [latest release](https://github.com/RonaldPark89/GG-Clock/releases/latest).
2. Turn on developer options and wireless debugging on the phone and the watch,
   and connect both with adb.
3. Install:

   ```sh
   adb -s <phone> install -r GG-Clock-phone-*.apk
   adb -s <watch> install -r GG-Clock-watch-*.apk
   ```

4. **Phone:** open GG Clock, allow notifications, then go to the **DND** tab and
   tap **Allow** on each row (notification access, display over other apps,
   battery, lock screen alarms). If notification access is greyed out:
   App info → ⋮ → Allow restricted settings, then try again.
5. **Watch:** open GG Clock once and allow notifications. Then grant DND access,
   bedtime control, and battery exemption:

   ```sh
   adb -s <watch> shell cmd notification allow_listener app.ggclock/app.ggclock.shared.dnd.DndListenerService
   adb -s <watch> shell pm grant app.ggclock android.permission.WRITE_SECURE_SETTINGS
   adb -s <watch> shell dumpsys deviceidle whitelist +app.ggclock
   ```

To update, install the new APKs the same way; your alarms and permissions stay.

### Why these permissions

| Permission | Why |
|---|---|
| Notification access (both) | To notice DND changes and switch DND on the other device |
| Display over other apps (phone) | To start Samsung sleep mode when the watch enters bedtime mode |
| `WRITE_SECURE_SETTINGS` (watch) | To switch the watch's bedtime mode |
| Battery exemption (both) | So Samsung doesn't put the app to sleep and stop alarms and sync |
| Lock screen alarms (phone) | To show a ringing alarm full screen over the lock screen |

GG Clock never needs to stay running: the system wakes it for alarms and timers,
and Play services wakes it for messages from the other device. Only battery
optimization can get in the way, hence the exemption. Force-stopping the app
stops alarms until you open it again.

## Alarm sounds

Each alarm rings with the device's alarm sound or one of six frog sounds (pick
it in the phone's alarm editor; new alarms start with *Croaking frog*). The watch
vibrates. The frog sounds are edited Pixabay recordings under the Pixabay Content
License, not this project's license; see [tools/sounds/CREDITS.md](tools/sounds/CREDITS.md).

## Language

The app is in Korean when the device language is Korean and in English
otherwise. On Android 13+ you can also choose it for GG Clock alone:
Settings → Apps → GG Clock → Language.

## Building from source

Open the project in [Android Studio](https://developer.android.com/studio), or
build from the command line:

```sh
./gradlew assembleRelease            # phone/build/outputs/apk/release, wear/build/outputs/apk/release
./gradlew :shared:testDebugUnitTest  # unit tests
```

- Install the **release** build for daily use: Compose runs several times faster
  than in debug (on the watch, janky frames dropped from 31% to 8%).
- Both apps are signed with the debug key so they pair over the Wearable Data
  Layer, which only connects apps with the same `applicationId` and signature.
- On Apple Silicon, make sure your terminal isn't running under Rosetta.
- Watch sync in action: `adb logcat -s GGClock/Dnd GGClock/Sync GGClock/Bedtime`.

Built with AGP 9.5, Kotlin 2.5, Jetpack Compose, and Wear Compose Material 3.

## How it works

| Module | What it is |
|---|---|
| `phone` | Galaxy app. Owns the alarm list. Plays sound. |
| `wear` | Pixel Watch app. Keeps a copy of the alarms. Vibrates. |
| `shared` | What both run: models, scheduling, the ringing service, Data Layer sync, DND and bedtime sync, strings. |

Each app wires the shared engine in `GGClockCore.init(...)` from its `Application`.

| What | Direction | How |
|---|---|---|
| Alarm list | phone → watch | DataItem `/ggclock/alarms`; the watch schedules its own copy |
| Alarm edits from the watch | watch → phone | Messages `/ggclock/alarm/upsert`, `/ggclock/alarm/delete`; refused while the phone is unreachable |
| Alarm dismiss / snooze | both ways | Messages `/ggclock/alarm/dismiss`, `/ggclock/alarm/snooze` |
| Timers | both ways | DataItem `/ggclock/timers`, newest snapshot wins; each device schedules its own alarm |
| Do Not Disturb | both ways | Message `/ggclock/dnd/changed`, with echo and stale-message suppression |
| Sleep ↔ bedtime mode | both ways | Message `/ggclock/bedtime/changed` |

**Sleep mode ↔ bedtime mode.** Samsung's sleep mode has no public API, so this
relies on details verified on Modes & Routines 5.1 (One UI, Android 17) and may
break with a Samsung update. The phone reads the running mode from Settings.Global
`mode_enabled` / `mode_id` (sleep mode is `100`) and toggles it by launching the
Routines app's home-screen shortcut activity with `EXTRA_KEY_ROUTINE_UUID=100`.
The watch reads and writes Settings.Global `bedtime_mode`.

**Why targetSdk 34.** From Android 15, an app targeting 35+ that calls
`setInterruptionFilter()` gets its own app-owned DND mode instead of switching
the user's DND, so the watch would filter notifications while its DND tile stayed
off. Staying on 34 keeps DND sync switching the real toggle. (Google Play would
require a newer targetSdk, which is one reason GG Clock is distributed here.)

## Support

GG Clock is free. If it's useful to you, you can support its development on
[GitHub Sponsors](https://github.com/sponsors/RonaldPark89). The phone app links
there too (DND tab → Support GG Clock).

## Status

- [x] Alarms and timers on both devices, ringing together
- [x] Dismiss / snooze sync (lightly tested)
- [x] Alarm editing on the watch (lightly tested)
- [x] DND sync, sleep ↔ bedtime mode sync
- [x] Round watch UI and matching phone design
- [x] Frog alarm sounds
- [x] Korean / English
