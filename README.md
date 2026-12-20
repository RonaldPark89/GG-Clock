# GG Clock

Shown as **GG Clock** in English and **개굴** in Korean (Galaxy + Google). The code and package still use the name SyncClock.

**English** | [한국어](README.ko.md) · [![Sponsor](https://img.shields.io/badge/Sponsor-%E2%9D%A4-ea4aaa?logo=githubsponsors&logoColor=white)](https://github.com/sponsors/RonaldPark89)

Galaxy phone + Pixel Watch clock app with alarm, timer, Do Not Disturb, and sleep/bedtime mode sync.

Samsung phones don't get the Pixel-only alarm/DND sync with Pixel Watch. SyncClock
replaces the phone's clock app and ships a matching Wear OS app, so both devices
share the same alarms, timers, and DND state.

## Design

Design for the round watch UI and the matching phone app. Both apps now follow
these mockups (small details differ, e.g. the phone's alarm editor also has a
label field). Sources are in [`docs/design/src`](docs/design/src) (HTML/CSS,
rendered with headless Chrome).

- **Same three sections, same order** on both devices: Timer → Alarm → Do Not Disturb.
- **Color means feature**: sage green for timers, mint for alarms, slate for DND and sleep/bedtime.
- **One way to set time**: timers and alarms share a three-column time wheel.
  Tap a column, then turn the crown (watch) or swipe (phone).

![Watch mockups](docs/design/watch.png)

![Phone mockups](docs/design/phone.png)

![One way to set time](docs/design/time-setting.png)

## Modules

| Module   | What it is |
|----------|------------|
| `phone`  | Galaxy app: alarm list/editor, timers, DND status. Owns the alarm list. |
| `wear`   | Pixel Watch app: alarm replica, timers, DND status. Vibrates only. |
| `shared` | Everything both apps run: models, alarm/timer scheduling, ringing service, Data Layer sync, DND sync. |

`phone` and `wear` use the same `applicationId` (`com.ronald.syncclock`) and must be
signed with the same key. The Wearable Data Layer only connects apps that match.

## How sync works

| What | Direction | Mechanism |
|------|-----------|-----------|
| Alarm edits from the watch | watch → phone | Messages `/syncclock/alarm/upsert`, `/syncclock/alarm/delete`. The phone saves and republishes the list; refused while the phone is unreachable. |
| Alarm list | phone → watch | DataItem `/syncclock/alarms`. The watch schedules its own copy, so it rings even when the phone is out of range. |
| Alarm dismiss / snooze | both ways | Messages `/syncclock/alarm/dismiss`, `/syncclock/alarm/snooze`. The other device stops ringing; a snooze is applied on both. |
| Timers | both ways | DataItem `/syncclock/timers`, newest snapshot wins. Each device schedules its own exact alarm, so both ring. Dismissing removes the timer, which stops the other device. |
| Do Not Disturb | both ways | Message `/syncclock/dnd/changed`, with echo and stale-message suppression. |
| Phone sleep mode ↔ watch bedtime mode | both ways | Message `/syncclock/bedtime/changed`. See below. |

### Sleep mode ↔ bedtime mode

Samsung's sleep mode has no public API, so this relies on details verified on
Modes & Routines 5.1 (One UI, Android 17) and may break with a Samsung update:

- **Reading** (phone): Settings.Global `mode_enabled=1` and `mode_id=100` while sleep mode runs.
- **Toggling** (phone): launching `com.samsung.android.app.routines/.ui.shortcut.ShortcutLaunchActivity`
  with `EXTRA_KEY_ROUTINE_UUID=100L` (the home-screen shortcut activity; it toggles).
  Needs "display over other apps" so it can start from the background.
- **Watch**: Settings.Global `bedtime_mode` (writing needs `WRITE_SECURE_SETTINGS`).

Both apps target SDK 34 on purpose: from Android 15, an app targeting 35 that calls
`setInterruptionFilter()` gets its own app-owned DND mode instead of toggling the
user's DND switch.

Per-app wiring is in `SyncClockCore.init(...)`, called from each `Application`.
The phone passes `AlarmRepository` (source of truth) and plays sound; the watch passes
`AlarmReplica` and vibrates only.

## Setup

1. Install [Android Studio](https://developer.android.com/studio) and open this folder.
   For daily use install the **release** build: Compose runs several times faster than
   in debug (on the watch, janky frames dropped from 31% to 8%). It is signed with the
   debug key, so it installs over a debug build without losing data:

   ```sh
   ./gradlew assembleRelease
   adb -s <phone-serial> install -r phone/build/outputs/apk/release/phone-release.apk
   adb -s <watch-serial> install -r wear/build/outputs/apk/release/wear-release.apk
   ```

   Or download the built APKs from the [Releases page](https://github.com/RonaldPark89/GG-Clock/releases).

2. On Apple Silicon, make sure your terminal is **not** running under Rosetta.
3. Enable developer options + wireless debugging on the phone and the watch.
4. Run `phone` on the Galaxy phone and `wear` on the Pixel Watch.
5. **Phone**: open SyncClock → tap 알림 접근 허용하기 → allow SyncClock.
   If the toggle is greyed out: App info → ⋮ → Allow restricted settings, then retry.
6. **Watch**: Wear OS has no screen for notification access, so grant it once over adb:

   ```sh
   adb -s <watch-serial> shell cmd notification allow_listener \
     com.ronald.syncclock/com.ronald.syncclock.shared.dnd.DndListenerService
   ```

   Also allow notifications on the watch when the app asks (needed for the ringing screen).

   Then let the watch switch bedtime mode:

   ```sh
   adb -s <watch-serial> shell pm grant com.ronald.syncclock android.permission.WRITE_SECURE_SETTINGS
   ```

7. **Phone**: allow "display over other apps" (button in the app, or
   `adb -s <phone-serial> shell appops set com.ronald.syncclock SYSTEM_ALERT_WINDOW allow`).

   Notification listener access includes DND access. If DND still isn't applied,
   also run `adb -s <watch-serial> shell cmd notification allow_dnd com.ronald.syncclock`.

### Language

The UI is in Korean when the device language is Korean and in English otherwise.
Strings live in `shared/src/main/res/values` (English) and `values-ko` (Korean);
time, repeat-day, and duration text comes from `AlarmFormat` / `TimerFormat`.
On Android 13+ you can also pick SyncClock's language on its own:
Settings → Apps → SyncClock → Language.

### Keeping it alive

SyncClock never needs to stay running: AlarmManager wakes it for alarms and
timers, Play services wakes it for Data Layer messages, and the system keeps the
notification listener bound. What can break this is battery optimization:
Samsung may put an app that isn't opened for a while to sleep. Exempt it on both
devices (the phone app also has a button for this):

```sh
adb -s <serial> shell dumpsys deviceidle whitelist +com.ronald.syncclock
```

### Unit tests

```sh
./gradlew :shared:testDebugUnitTest
```

### Checking DND sync

```sh
adb -s <serial> logcat -s SyncClock/Dnd
```

Toggle DND on either device; the other should follow within a second or two.

## Alarm sounds

Each alarm can ring with the device's alarm sound or one of six frog sounds
(set in the phone app's alarm editor; new alarms start with *Croaking frog*).
The frog sounds are edited Pixabay recordings under the Pixabay Content
License, not this project's license; see [tools/sounds/CREDITS.md](tools/sounds/CREDITS.md).

## Support

GG Clock is free and open source. If it's useful to you, you can support its
development on [GitHub Sponsors](https://github.com/sponsors/RonaldPark89).
The phone app links there too (DND tab → Support GG Clock).

## Roadmap

- [x] Project scaffold
- [x] Alarms on phone (list, edit, repeat, snooze) + exact scheduling — ring on device
- [x] Alarm replication to watch; dismiss/snooze sync — rings on both; dismiss/snooze sync lightly tested
- [x] Timers with two-way sync — ring on device
- [x] DND two-way sync — tested on Galaxy (Android 17) + Pixel Watch 5
- [x] Phone sleep mode ↔ watch bedtime mode — tested on device
- [x] Alarm add/edit/toggle/delete from the watch — lightly tested
- [x] Korean / English UI following the device language
