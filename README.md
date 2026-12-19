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
5. Grant DND access on the watch once (it has no settings screen for this):

   ```sh
   adb -s <watch-serial> shell cmd notification allow_dnd com.ronald.syncclock
   ```

## Roadmap

- [x] Project scaffold
- [ ] DND two-way sync
- [ ] Alarms on phone (list, edit, repeat, snooze) + exact scheduling
- [ ] Alarm replication to watch; dismiss/snooze sync
- [ ] Timers with two-way sync
