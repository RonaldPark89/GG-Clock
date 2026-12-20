# 개굴 (GG Clock)

한국어로는 **개굴**, 영어로는 **GG Clock**으로 표시됩니다 (Galaxy + Google). 코드와 패키지 이름은 그대로 SyncClock입니다.

[English](README.md) | **한국어** · [![Sponsor](https://img.shields.io/badge/Sponsor-%E2%9D%A4-ea4aaa?logo=githubsponsors&logoColor=white)](https://github.com/sponsors/RonaldPark89)

갤럭시 폰과 픽셀워치에서 알람, 타이머, 방해금지, 수면/취침 모드를 함께 동기화하는 시계 앱입니다.

픽셀워치의 알람·방해금지 연동은 픽셀 폰 전용이라 삼성 폰에서는 동작하지 않습니다. SyncClock은
폰의 시계 앱을 대신하고 짝이 되는 Wear OS 앱을 함께 제공해서, 두 기기가 같은 알람, 타이머,
방해금지 상태를 공유하게 합니다.

## 디자인

원형 워치 화면과, 여기에 맞춘 폰 앱의 디자인입니다. 이제 두 앱 모두 이 시안대로 구현돼 있습니다
(폰 알람 편집에 라벨 입력이 더 있는 등 작은 차이는 있어요). 시안 이미지는 영어로 만들었고, 원본은
[`docs/design/src`](docs/design/src)에 있습니다(HTML/CSS를 헤드리스 Chrome으로 렌더링).

- **두 기기 모두 같은 세 구역, 같은 순서**: 타이머 → 알람 → 방해금지.
- **색이 기능을 뜻함**: 세이지 그린은 타이머, 민트는 알람, 슬레이트는 방해금지와 수면/취침 모드.
- **시간 설정은 한 가지 방식**: 타이머와 알람이 같은 3칸 숫자 휠을 씁니다. 칸을 탭한 뒤
  워치는 크라운을 돌리고, 폰은 위아래로 스와이프합니다. 셋째 칸은 타이머면 초, 알람이면 AM/PM입니다.

![워치 시안](docs/design/watch.png)

![폰 시안](docs/design/phone.png)

![시간 설정 통일안](docs/design/time-setting.png)

## 모듈

| 모듈     | 설명 |
|----------|------|
| `phone`  | 갤럭시 앱: 알람 목록/편집, 타이머, 방해금지 상태. 알람 목록의 원본을 가집니다. |
| `wear`   | 픽셀워치 앱: 알람 복사본, 타이머, 방해금지 상태. 진동으로만 울립니다. |
| `shared` | 두 앱이 함께 쓰는 코드: 모델, 알람/타이머 예약, 울리기 서비스, Data Layer 동기화, 방해금지 동기화. |

`phone`과 `wear`는 같은 `applicationId`(`com.ronald.syncclock`)를 쓰고 같은 키로 서명해야
합니다. Wearable Data Layer는 이 두 가지가 일치하는 앱끼리만 연결합니다.

## 동기화 방식

| 대상 | 방향 | 방식 |
|------|------|------|
| 워치에서 한 알람 편집 | 워치 → 폰 | 메시지 `/syncclock/alarm/upsert`, `/syncclock/alarm/delete`. 폰이 저장하고 목록을 다시 보냅니다. 폰과 연결되지 않으면 저장하지 않습니다. |
| 알람 목록 | 폰 → 워치 | DataItem `/syncclock/alarms`. 워치가 복사본을 직접 예약하므로 폰과 떨어져 있어도 울립니다. |
| 알람 해제 / 스누즈 | 양방향 | 메시지 `/syncclock/alarm/dismiss`, `/syncclock/alarm/snooze`. 다른 기기도 울림을 멈추고, 스누즈는 양쪽에 적용됩니다. |
| 타이머 | 양방향 | DataItem `/syncclock/timers`, 가장 최근 상태가 우선합니다. 각 기기가 정확한 알람을 따로 예약해서 둘 다 울립니다. 해제하면 타이머가 삭제되고, 다른 기기도 멈춥니다. |
| 방해금지 | 양방향 | 메시지 `/syncclock/dnd/changed`. 되돌아오는 신호와 늦게 도착한 메시지는 무시합니다. |
| 폰 수면 모드 ↔ 워치 취침 모드 | 양방향 | 메시지 `/syncclock/bedtime/changed`. 아래 설명 참고. |

### 수면 모드 ↔ 취침 모드

삼성 수면 모드에는 공개 API가 없어서, 모드 및 루틴 5.1(One UI, Android 17)에서 직접 확인한
방법을 씁니다. 삼성 업데이트로 깨질 수 있습니다.

- **상태 읽기** (폰): 수면 모드가 켜져 있는 동안 Settings.Global `mode_enabled=1`, `mode_id=100`.
- **켜고 끄기** (폰): `com.samsung.android.app.routines/.ui.shortcut.ShortcutLaunchActivity`를
  `EXTRA_KEY_ROUTINE_UUID=100L`로 실행합니다. 홈 화면 바로가기용 화면이고, 실행할 때마다 켜고 끕니다.
  백그라운드에서 실행해야 하므로 "다른 앱 위에 표시" 권한이 필요합니다.
- **워치**: Settings.Global `bedtime_mode`. 값을 쓰려면 `WRITE_SECURE_SETTINGS` 권한이 필요합니다.

두 앱 모두 일부러 targetSdk 34를 씁니다. Android 15부터 targetSdk 35 이상인 앱이
`setInterruptionFilter()`를 호출하면 사용자의 방해금지 스위치가 아니라 앱 전용 방해금지 모드가
따로 만들어지기 때문입니다.

앱별 연결은 각 `Application`에서 호출하는 `SyncClockCore.init(...)`에 있습니다. 폰은
`AlarmRepository`(원본)를 넘기고 소리를 내며, 워치는 `AlarmReplica`를 넘기고 진동만 합니다.

## 설치

1. [Android Studio](https://developer.android.com/studio)를 설치하고 이 폴더를 엽니다.
   평소에는 **릴리스** 빌드를 설치하세요. Compose는 디버그 빌드보다 몇 배 빠르게 동작합니다
   (워치에서 끊긴 프레임이 31%에서 8%로 줄었습니다). debug 키로 서명돼 있어서 디버그 빌드 위에
   데이터 손실 없이 설치됩니다.

   ```sh
   ./gradlew assembleRelease
   adb -s <폰-시리얼> install -r phone/build/outputs/apk/release/phone-release.apk
   adb -s <워치-시리얼> install -r wear/build/outputs/apk/release/wear-release.apk
   ```

   [릴리스 페이지](https://github.com/RonaldPark89/GG-Clock/releases)에서 빌드된 APK를 받아 설치해도 됩니다.

2. Apple Silicon Mac에서는 터미널이 Rosetta로 실행되고 있지 **않은지** 확인하세요.
3. 폰과 워치에서 개발자 옵션과 무선 디버깅을 켭니다.
4. 갤럭시 폰에는 `phone`, 픽셀워치에는 `wear`를 설치합니다.
5. **폰**: SyncClock을 열고 → "알림 접근 허용하기"를 눌러 → SyncClock을 허용합니다.
   스위치가 회색으로 막혀 있으면 앱 정보 → ⋮ → "제한된 설정 허용"을 누른 뒤 다시 시도하세요.
6. **워치**: Wear OS에는 알림 접근 권한을 주는 화면이 없어서 adb로 한 번 허용합니다.

   ```sh
   adb -s <워치-시리얼> shell cmd notification allow_listener \
     com.ronald.syncclock/com.ronald.syncclock.shared.dnd.DndListenerService
   ```

   앱이 알림 권한을 물으면 워치에서도 허용하세요. 울릴 때 전체 화면을 띄우는 데 필요합니다.

   그다음 워치가 취침 모드를 켜고 끌 수 있게 합니다.

   ```sh
   adb -s <워치-시리얼> shell pm grant com.ronald.syncclock android.permission.WRITE_SECURE_SETTINGS
   ```

7. **폰**: "다른 앱 위에 표시"를 허용합니다. 앱 안의 버튼을 누르거나 아래 명령을 실행하세요.
   `adb -s <폰-시리얼> shell appops set com.ronald.syncclock SYSTEM_ALERT_WINDOW allow`

   알림 리스너 권한에는 방해금지 권한이 포함돼 있습니다. 그래도 방해금지가 적용되지 않으면
   `adb -s <워치-시리얼> shell cmd notification allow_dnd com.ronald.syncclock`도 실행하세요.

### 언어

기기 언어가 한국어면 한국어로, 그 외에는 영어로 표시됩니다. 문구는
`shared/src/main/res/values`(영어)와 `values-ko`(한국어)에 있고, 시간·반복 요일·남은 시간 표시는
`AlarmFormat` / `TimerFormat`이 만듭니다. Android 13 이상에서는 SyncClock만 따로 언어를 고를 수도
있습니다: 설정 → 앱 → SyncClock → 언어.

### 앱이 꺼지지 않게 하기

SyncClock은 계속 실행돼 있을 필요가 없습니다. 알람과 타이머는 AlarmManager가, Data Layer
메시지는 Google Play 서비스가 앱을 깨우고, 알림 리스너는 시스템이 계속 연결해 둡니다. 이걸 막을
수 있는 건 배터리 최적화입니다. 삼성은 한동안 열지 않은 앱을 절전 상태로 보낼 수 있어요. 두 기기
모두 예외로 등록하세요. 폰 앱에도 이 설정을 위한 버튼이 있습니다.

```sh
adb -s <시리얼> shell dumpsys deviceidle whitelist +com.ronald.syncclock
```

설정 → 앱 → SyncClock에서 **강제 중지**를 누르면 앱을 다시 열 때까지 알람과 동기화가 멈춥니다.
최근 앱 목록에서 쓸어 넘기는 것은 괜찮습니다.

### 단위 테스트

```sh
./gradlew :shared:testDebugUnitTest
```

### 방해금지 동기화 확인

```sh
adb -s <시리얼> logcat -s SyncClock/Dnd
```

어느 쪽에서든 방해금지를 켜거나 끄면, 1~2초 안에 다른 기기도 따라 바뀌어야 합니다.

## 알람음

알람마다 기기 기본 알람음이나 개구리 소리 6가지 중 하나를 고를 수 있습니다(폰 앱의 알람 편집에서
설정, 새 알람은 *개굴개굴*로 시작). 개구리 소리는 Pixabay 녹음을 편집한 것으로, 이 프로젝트의
라이선스가 아니라 Pixabay Content License를 따릅니다. 출처는
[tools/sounds/CREDITS.md](tools/sounds/CREDITS.md)에 있습니다.

## 후원

개굴은 무료 오픈소스입니다. 도움이 됐다면 [GitHub Sponsors](https://github.com/sponsors/RonaldPark89)로
개발을 후원할 수 있어요. 폰 앱에서도 갈 수 있습니다(방해금지 탭 → 개굴 후원하기).

## 로드맵

- [x] 프로젝트 기본 구조
- [x] 폰 알람 (목록, 편집, 반복, 스누즈) + 정확한 예약 — 기기에서 울림 확인
- [x] 워치로 알람 복제, 해제/스누즈 연동 — 양쪽에서 울림 확인, 해제/스누즈 연동은 일부만 테스트
- [x] 타이머 양방향 연동 — 기기에서 울림 확인
- [x] 방해금지 양방향 연동 — 갤럭시(Android 17) + 픽셀워치 5에서 테스트
- [x] 폰 수면 모드 ↔ 워치 취침 모드 — 기기에서 테스트
- [x] 워치에서 알람 추가/수정/켜고 끄기/삭제 — 일부만 테스트
- [x] 기기 언어에 따라 한국어 / 영어 화면
