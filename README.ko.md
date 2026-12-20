# 개굴 (GG Clock)

[English](README.md) | **한국어** · [![Sponsor](https://img.shields.io/badge/Sponsor-%E2%9D%A4-ea4aaa?logo=githubsponsors&logoColor=white)](https://github.com/sponsors/RonaldPark89) · [다운로드](https://github.com/RonaldPark89/GG-Clock/releases/latest)

**갤럭시 폰과 픽셀워치**에서 알람, 타이머, 방해금지, 수면·취침 모드를 함께 맞춰 주는
시계 앱입니다. 개굴은 개구리 울음소리이고, 영어 이름 GG는 Galaxy + Google이에요.

픽셀워치의 알람·방해금지 연동은 픽셀 폰에서만 동작합니다. 개굴은 갤럭시 폰의 시계 앱을
대신하고 짝이 되는 워치 앱을 함께 제공해서, 두 기기가 같은 알람, 타이머, 모드를 공유하게
합니다.

## 기능

- **두 기기에서 함께 울리는 알람.** 폰이나 워치에서 맞추면 둘 다 울리고, 한쪽에서 해제하거나
  스누즈하면 다른 쪽도 멈춥니다. 워치가 알람 복사본을 갖고 있어서 폰과 떨어져 있어도 울려요.
- **두 기기에서 함께 쓰는 타이머.** 어느 쪽에서든 시작, 일시정지, 1분 추가, 삭제할 수 있고,
  시간이 되면 둘 다 울립니다.
- **방해금지 양방향 연동.** 한쪽에서 켜거나 끄면 다른 쪽도 똑같이 바뀝니다.
- **수면 모드 ↔ 취침 모드.** 폰의 삼성 수면 모드와 워치의 취침 모드가 서로 따라갑니다.
- **시간 설정은 한 가지 방식으로.** 타이머와 알람이 같은 3칸 숫자 휠을 씁니다. 칸을 탭한 뒤
  워치는 크라운을 돌리고, 폰은 위아래로 밀어요.
- **개구리 알람음.** 알람마다 6가지 중에서 고르고 미리 들어볼 수 있습니다.
- **한국어와 영어**, 기기 언어를 따라갑니다.

## 화면

두 기기 모두 같은 세 구역이 같은 순서로 있습니다: 타이머 → 알람 → 방해금지. 색으로 기능을
구분해요. 세이지는 타이머, 민트는 알람, 슬레이트는 방해금지와 수면·취침 모드입니다.

![워치](docs/design/watch.png)

![폰](docs/design/phone.png)

![시간 설정 통일안](docs/design/time-setting.png)

디자인 시안이며(원본은 [`docs/design/src`](docs/design/src)), 실제 앱도 거의 그대로 따릅니다.

## 설치

**필요한 것:** 삼성 갤럭시 폰(Android 8.0 이상)과 Wear OS 3 이상 워치(픽셀워치용으로
만들었습니다). 갤럭시 Z 폴드8과 픽셀워치 5(둘 다 Android 17)에서 테스트했어요. 워치에는
권한을 줄 화면이 없는 것들이 있어서, 한 번만 쓰면 되는 [adb](https://developer.android.com/tools/adb)가
설치된 컴퓨터가 필요합니다.

1. [최신 릴리스](https://github.com/RonaldPark89/GG-Clock/releases/latest)에서
   `GG-Clock-phone-*.apk`와 `GG-Clock-watch-*.apk`를 받습니다.
2. 폰과 워치에서 개발자 옵션과 무선 디버깅을 켜고, 둘 다 adb로 연결합니다.
3. 설치합니다.

   ```sh
   adb -s <폰> install -r GG-Clock-phone-*.apk
   adb -s <워치> install -r GG-Clock-watch-*.apk
   ```

4. **폰:** 개굴을 열고 알림을 허용한 뒤, **방해금지** 탭에서 각 줄의 **허용하기**를 누릅니다
   (알림 접근, 다른 앱 위에 표시, 배터리, 잠금화면 알람). 알림 접근이 회색으로 막혀 있으면
   앱 정보 → ⋮ → 제한된 설정 허용을 누른 뒤 다시 시도하세요.
5. **워치:** 개굴을 한 번 열어 알림을 허용합니다. 그다음 방해금지 접근, 취침 모드 제어,
   배터리 예외를 허용합니다.

   ```sh
   adb -s <워치> shell cmd notification allow_listener app.ggclock/app.ggclock.shared.dnd.DndListenerService
   adb -s <워치> shell pm grant app.ggclock android.permission.WRITE_SECURE_SETTINGS
   adb -s <워치> shell dumpsys deviceidle whitelist +app.ggclock
   ```

업데이트할 때도 새 APK를 같은 방법으로 설치하면 됩니다. 알람과 권한은 그대로 유지돼요.

### 권한이 필요한 이유

| 권한 | 이유 |
|---|---|
| 알림 접근 (양쪽) | 방해금지 변화를 알아채고 다른 기기의 방해금지를 바꾸기 위해 |
| 다른 앱 위에 표시 (폰) | 워치가 취침 모드에 들어갈 때 삼성 수면 모드를 켜기 위해 |
| `WRITE_SECURE_SETTINGS` (워치) | 워치 취침 모드를 켜고 끄기 위해 |
| 배터리 예외 (양쪽) | 삼성이 앱을 절전 상태로 보내 알람과 동기화가 멈추지 않도록 |
| 잠금화면 알람 (폰) | 울리는 알람을 잠금화면 위에 전체 화면으로 띄우기 위해 |

개굴은 계속 실행돼 있을 필요가 없습니다. 알람과 타이머는 시스템이, 다른 기기의 메시지는
Google Play 서비스가 앱을 깨워요. 이걸 막을 수 있는 건 배터리 최적화뿐이라 예외 설정이
필요합니다. 앱을 **강제 중지**하면 다시 열 때까지 알람이 울리지 않아요.

## 알람음

알람마다 기기 기본 알람음이나 개구리 소리 6가지 중 하나로 울립니다(폰의 알람 편집에서 선택,
새 알람은 *개굴개굴*로 시작). 워치는 진동으로 울려요. 개구리 소리는 Pixabay 녹음을 편집한
것으로, 이 프로젝트의 라이선스가 아니라 Pixabay Content License를 따릅니다.
[tools/sounds/CREDITS.md](tools/sounds/CREDITS.md)를 참고하세요.

## 언어

기기 언어가 한국어면 한국어로, 그 외에는 영어로 표시됩니다. Android 13 이상에서는 개굴만
따로 언어를 고를 수도 있어요: 설정 → 앱 → 개굴 → 언어.

## 직접 빌드하기

[Android Studio](https://developer.android.com/studio)로 열거나 명령줄에서 빌드합니다.

```sh
./gradlew assembleRelease            # phone/build/outputs/apk/release, wear/build/outputs/apk/release
./gradlew :shared:testDebugUnitTest  # 단위 테스트
```

- 평소에는 **릴리스** 빌드를 설치하세요. Compose가 디버그 빌드보다 몇 배 빠르게 동작합니다
  (워치에서 끊긴 프레임이 31%에서 8%로 줄었어요).
- 두 앱은 debug 키로 서명합니다. Wearable Data Layer는 `applicationId`와 서명이 같은 앱끼리만
  연결해요.
- Apple Silicon Mac에서는 터미널이 Rosetta로 실행되고 있지 않은지 확인하세요.
- 동기화 로그 보기: `adb logcat -s GGClock/Dnd GGClock/Sync GGClock/Bedtime`

AGP 9.5, Kotlin 2.5, Jetpack Compose, Wear Compose Material 3로 만들었습니다.

## 동작 원리

| 모듈 | 설명 |
|---|---|
| `phone` | 갤럭시 앱. 알람 목록의 원본을 갖고, 소리를 냅니다. |
| `wear` | 픽셀워치 앱. 알람 복사본을 갖고, 진동합니다. |
| `shared` | 두 앱이 함께 쓰는 부분: 모델, 예약, 울리기 서비스, Data Layer 동기화, 방해금지·취침 연동, 문구. |

각 앱은 `Application`에서 `GGClockCore.init(...)`으로 공용 엔진을 연결합니다.

| 대상 | 방향 | 방식 |
|---|---|---|
| 알람 목록 | 폰 → 워치 | DataItem `/ggclock/alarms`. 워치가 복사본을 직접 예약 |
| 워치에서 한 알람 편집 | 워치 → 폰 | 메시지 `/ggclock/alarm/upsert`, `/ggclock/alarm/delete`. 폰과 연결되지 않으면 저장하지 않음 |
| 알람 해제 / 스누즈 | 양방향 | 메시지 `/ggclock/alarm/dismiss`, `/ggclock/alarm/snooze` |
| 타이머 | 양방향 | DataItem `/ggclock/timers`, 가장 최근 상태가 우선. 각 기기가 알람을 따로 예약 |
| 방해금지 | 양방향 | 메시지 `/ggclock/dnd/changed`. 되돌아오는 신호와 늦게 온 메시지는 무시 |
| 수면 ↔ 취침 모드 | 양방향 | 메시지 `/ggclock/bedtime/changed` |

**수면 모드 ↔ 취침 모드.** 삼성 수면 모드에는 공개 API가 없어서, 모드 및 루틴 5.1(One UI,
Android 17)에서 직접 확인한 방법을 씁니다. 삼성 업데이트로 깨질 수 있어요. 폰은 Settings.Global
`mode_enabled` / `mode_id`로 실행 중인 모드를 읽고(수면 모드는 `100`), 루틴 앱의 홈 화면
바로가기용 화면을 `EXTRA_KEY_ROUTINE_UUID=100`으로 실행해 켜고 끕니다. 워치는 Settings.Global
`bedtime_mode`를 읽고 씁니다.

**targetSdk가 34인 이유.** Android 15부터 targetSdk 35 이상인 앱이 `setInterruptionFilter()`를
부르면 사용자의 방해금지 스위치가 아니라 앱 전용 방해금지 모드가 따로 만들어집니다. 그러면
워치는 알림을 막으면서도 방해금지 타일은 꺼진 것처럼 보여요. 34로 두면 진짜 방해금지 스위치를
켜고 끕니다. (Google Play는 더 높은 targetSdk를 요구해서, 개굴을 여기서 배포하는 이유 중
하나이기도 합니다.)

## 후원

개굴은 무료입니다. 도움이 됐다면 [GitHub Sponsors](https://github.com/sponsors/RonaldPark89)로
개발을 후원할 수 있어요. 폰 앱에서도 갈 수 있습니다(방해금지 탭 → 개굴 후원하기).

## 진행 상황

- [x] 두 기기에서 함께 울리는 알람과 타이머
- [x] 해제 / 스누즈 연동 (일부만 테스트)
- [x] 워치에서 알람 편집 (일부만 테스트)
- [x] 방해금지 연동, 수면 ↔ 취침 모드 연동
- [x] 원형 워치 화면과 그에 맞춘 폰 디자인
- [x] 개구리 알람음
- [x] 한국어 / 영어
