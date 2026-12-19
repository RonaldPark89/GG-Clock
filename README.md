# SyncClock

Galaxy phone + Pixel Watch clock app with alarm, timer, and Do Not Disturb sync.

Samsung phones don't get the Pixel-only alarm/DND sync with Pixel Watch. SyncClock
replaces the phone's clock app and ships a matching Wear OS app, so both devices
share the same alarms, timers, and DND state.

## Modules

| Module   | What it is |
|----------|------------|
| `phone`  | Phone app (Galaxy). Owns alarms and timers; source of truth. |
| `wear`   | Wear OS app (Pixel Watch). Rings locally, sends dismiss/snooze back. |
| `shared` | Data models (`Alarm`, `ClockTimer`, `DndState`) and Data Layer paths. |

`phone` and `wear` use the same `applicationId` (`com.ronald.syncclock`) and must be
signed with the same key. The Wearable Data Layer only connects apps that match.

## Sync model

- **DataItems** (`/syncclock/alarms`, `/syncclock/timers`): replicated state. The watch
  keeps a copy, so alarms still ring when the phone is out of range.
- **Messages** (`/syncclock/dnd/changed`, `/syncclock/alarm/dismiss`, ...): one-shot
  events in both directions.

## Setup

1. Install [Android Studio](https://developer.android.com/studio) and open this folder.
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

   Notification listener access includes DND access. If DND still isn't applied,
   also run `adb -s <watch-serial> shell cmd notification allow_dnd com.ronald.syncclock`.

### Unit tests

```sh
./gradlew :shared:testDebugUnitTest
```

### Checking DND sync

```sh
adb -s <serial> logcat -s SyncClock/Dnd
```

Toggle DND on either device; the other should follow within a second or two.

## Roadmap

- [x] Project scaffold
- [x] DND two-way sync (not yet tested on device)
- [x] Alarms on phone (list, edit, repeat, snooze) + exact scheduling (not yet tested on device)
- [ ] Alarm replication to watch; dismiss/snooze sync
- [ ] Timers with two-way sync
