# Airside

[English](README.md) | 한국어 | [日本語](README.ja.md)

데이터 연결이나 인터넷 없이 비행기 모드에서도 Bluetooth와 Wi-Fi만으로 주변 친구들과 그룹 채팅 및 사진 전송을 할 수 있는 Android 오프라인 메신저입니다.

---

## 스크린샷

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/ko_oobe.png" width="200" alt="온보딩 화면" /><br /><sub>1. 시작 화면</sub></td>
    <td align="center"><img src="docs/screenshots/ko_lobby.png" width="200" alt="탑승권 프로필 설정" /><br /><sub>2. 탑승권 (프로필)</sub></td>
    <td align="center"><img src="docs/screenshots/ko_gates.png" width="200" alt="게이트 탐색" /><br /><sub>3. 게이트 탐색</sub></td>
    <td align="center"><img src="docs/screenshots/ko_chat.png" width="200" alt="오프라인 그룹 채팅" /><br /><sub>4. 그룹 채팅</sub></td>
    <td align="center"><img src="docs/screenshots/ko_chat_dark.png" width="200" alt="다크 모드 채팅" /><br /><sub>5. 다크 모드</sub></td>
  </tr>
</table>

---

## 다운로드 및 설치

[GitHub Releases](https://github.com/YEONFEEL96/Airside/releases/latest) 페이지에서 최신 서명 APK를 내려받아 Android 8.0 (API 26) 이상 기기에 바로 설치할 수 있습니다.

---

## 사용 방법

1. 기기 준비: 비행기 모드를 켠 상태에서도 Bluetooth와 Wi-Fi만 다시 켜 주세요. Wi-Fi 공유기에 연결하거나 모바일 데이터를 사용할 필요는 없습니다.
2. 권한 허용: 주변 친구를 탐색하고 연결할 수 있도록 근처 기기(Bluetooth, Wi-Fi) 권한을 허용해 주세요. 알림 권한은 선택 사항이며, 허용하면 백그라운드에서도 연결과 메시지 알림을 안정적으로 유지합니다.
3. 탑승권(프로필) 설정: 대화에 사용할 닉네임과 프로필 아이콘, 배경 색상을 선택합니다.
4. 게이트 열기 또는 참여하기:
   - 방장: 방 만들기를 눌러 게이트 이름(원할 경우 비밀번호 포함)을 입력하고 방을 엽니다.
   - 참여자: 방 참여하기를 누르면 주변에서 열린 게이트가 공항 전광판 형태로 나타나며, 원하는 게이트를 눌러 바로 입장할 수 있습니다.
5. 대화 및 사진 공유: 자유롭게 대화를 나누고 `@멘션`으로 친구를 호출하거나 사진을 압축 또는 원본 화질로 전송할 수 있습니다. 상단 방패 아이콘을 누르면 방의 암호화 보안 코드를 확인할 수 있습니다.

---

## 주요 기능

- 완전 오프라인 그룹 채팅: 모바일 데이터나 인터넷 없이 Bluetooth와 Wi-Fi Direct만으로 주변 기기와 직접 연결해 그룹 채팅을 할 수 있습니다.
- 종단간 암호화 (E2EE): 모든 메시지와 사진은 종단간 암호화되어 전송되며, 비밀번호 방 설정과 방 내부 보안 코드 확인을 지원합니다.
- 빠른 사진 공유: 먼저 썸네일 미리보기를 띄우고 전체 이미지를 전송하며, 압축 전송과 원본 전송 선택, 전송 실패 시 재시도, 전체 화면 미리보기 및 갤러리 저장을 지원합니다.
- 연결 유지 및 방장 자동 승계: 포그라운드 서비스로 연결을 유지하며, 방장이 나가거나 연결이 끊겨도 남은 참여자 중 새 방장이 자동으로 승계되고 분리된 방도 자동으로 병합됩니다.
- 편리한 채팅 UX: 동물 및 여행 테마 프로필 아이콘, `@멘션` 자동완성 및 알림, 위로 스크롤 시 새 대화 알림 칩, 기기 내 대화 기록 저장, 시스템 12/24시간 표기 연동, 다크 모드(`#0E0E0E`)를 지원합니다.
- 다국어 지원: 시스템 언어에 따라 한국어, 영어, 일본어(기타 언어는 영어)로 자동 표시됩니다.

---

## 자주 묻는 질문 (Q&A)

### Q. 어떤 기기에서 동작하나요? (동작 조건)
Airside는 Android 8.0 (API 26) 이상에서 실행되며 오프라인 탐색과 전송에 Google [Nearby Connections](https://developers.google.com/nearby/connections/overview)를 사용하므로 Google 모바일 서비스(GMS)가 필요합니다.
- 일반 안드로이드 단말기: 삼성, 구글 픽셀, 모토로라 등 대부분의 Android 스마트폰에서 정상 동작합니다.
- GMS를 지원하는 중국 제조사 단말기: 샤오미, 오포, 비보 등 GMS가 활성화된 기기에서도 동작합니다.
- 화웨이 등 GMS 미지원 기기: GMS(Google Play 서비스)가 없는 화웨이 단말기에서는 주변 기기 탐색 및 연결이 작동하지 않을 수 있습니다.
- 최근 중국 단말기 APK 설치 제한 참고: 최근 출시되거나 업데이트된 중국 안드로이드 단말기에서는 자체 서명(self-signed) APK 설치가 차단되며 개발자 인증서 없음 등의 경고가 표시되는 경우가 있습니다. 설치가 막힐 경우 기기의 설치 보안 설정을 확인하거나 PC에서 `adb install`로 설치해 보시고, 관련 정책은 [Android 개발자 인증 공식 발표](https://android-developers.googleblog.com/2026/06/android-developer-verification.html) 및 [공식 안내 문서](https://developer.android.com/developer-verification)를 참고해 주세요.

### Q. 어떤 언어를 지원하나요?
기기 시스템 언어에 따라 한국어, 영어, 일본어를 자동 지원하며, 그 외 언어 환경에서는 영어로 표시됩니다.

### Q. 정말 비행기 모드에서도 인터넷 없이 작동하나요?
네. 비행기 모드를 켠 뒤 Bluetooth와 Wi-Fi 스위치만 켜 두면(공유기 연결 불필요) 기기끼리 직접 탐색하고 연결됩니다.

### Q. 앱에서 요청하는 권한은 어디에 쓰이나요?
- 근처 기기 (Bluetooth, Wi-Fi): 주변 기기를 탐색하고 오프라인으로 연결하기 위한 필수 권한입니다. Android 12 이상에서는 위치 추적에 사용하지 않도록 명시되어 있습니다.
- 위치 (Android 11 이하 전용): 구버전 Android 정책상 Bluetooth/Wi-Fi 스캔에 필요하며, 실제 GPS 위치 정보는 수집하거나 전송하지 않습니다.
- 알림 (선택): 새 메시지 및 `@멘션` 알림과 백그라운드 연결 유지를 위해 사용합니다.
- 저장 공간 (Android 9 이하 전용): 받은 사진을 갤러리에 저장할 때만 사용합니다.

### Q. 채팅방에서 어떤 기능들을 쓸 수 있나요?
- 커스텀 프로필 아이콘과 색상을 지원하는 실시간 그룹 텍스트 채팅
- `@멘션` 자동완성, 멘션 강조 표시 및 알림
- 사진 전송 (선행 썸네일 미리보기, 압축/원본 선택, 실패 시 재전송, 전체 화면 보기, 갤러리 저장)
- 이전 대화 확인 중 새 메시지 도착 시 하단 이동 칩 표시
- 암호화 보안 코드 확인 및 참여자 목록 드로어
- 기기 내 로컬 대화 기록 저장

### Q. 대략 몇 미터 정도까지 떨어져 있어도 사용할 수 있나요?
- 실내 및 비행기 기내: 좌석이나 벽 같은 장애물과 주변 전파 환경에 따라 보통 약 10m에서 30m 정도 범위에서 안정적으로 사용할 수 있습니다.
- 탁 트인 실외: Wi-Fi Direct로 연결이 유지되는 환경에서는 최대 약 50m에서 100m 정도까지도 동작할 수 있습니다.
- 처음 방을 찾고 입장할 때는 Bluetooth 탐색이 먼저 이루어지므로 방장과 약 10m에서 20m 이내에 있을 때 가장 빠르고 안정적으로 연결됩니다.

### Q. 한 그룹에 최대 몇 명까지 참여할 수 있나요?
앱 자체의 인원 제한은 두지 않았습니다. 다만 Google Nearby Connections의 스타 토폴로지(`P2P_STAR`, 방장이 참여자들에게 중계하는 구조)를 사용하므로, 실제 기기 하드웨어(Wi-Fi Direct 및 Bluetooth 칩셋)와 주변 전파 환경에 따라 약 5명에서 8명 내외가 안정적으로 동시 참여하기 좋습니다. 인원이 많을수록 대용량 원본 사진 전송에는 시간이 더 걸릴 수 있습니다.

### Q. 방장이 나가거나 연결이 끊기면 대화가 끝나나요?
방장이 명시적으로 방을 닫지 않고 갑자기 이탈하거나 연결이 끊기면, 남은 참여자들이 자동으로 새 방장을 승계해 대화를 이어갑니다. 일시적으로 그룹이 나뉘더라도 다시 가까워지면 자동으로 병합됩니다.

### Q. 대화 내용이나 사진이 외부 서버로 전송되나요?
아니요. Airside는 외부 서버나 클라우드를 사용하지 않으며, 모든 메시지와 사진은 암호화된 상태로 주변 기기 간에만 직접 주고받습니다.

---

## 직접 빌드하기

JDK 17과 Android SDK (API 36)가 필요합니다.

```bash
# 단위 테스트 실행
./gradlew testDebugUnitTest

# 디버그 APK 빌드
./gradlew assembleDebug
```

생성 경로: `app/build/outputs/apk/debug/app-debug.apk`

> Android Studio 외부에서 빌드할 경우 프로젝트 루트에 `local.properties`(`sdk.dir=/path/to/Android/Sdk`)를 생성해 주세요.

---

## 기술 스택

- 언어 및 UI: Kotlin, Jetpack Compose (Material 3)
- 오프라인 통신: Google Play Services Nearby Connections (`19.3.0`)
- 로컬 저장소: AndroidX Room (`2.7.1`) + KSP
- 미디어 및 아이콘: Coil Compose, AndroidX ExifInterface, Lucide Icons Compose
- 지원 환경: Android 8.0 이상 (`minSdk 26`, `targetSdk 36`, JDK 17)

---

## 오픈소스 에셋 및 크레딧

- Noonnu Basic Gothic: SIL Open Font License 1.1
- Wanted Sans: SIL Open Font License 1.1 ([wanteddev/wanted-sans](https://github.com/wanteddev/wanted-sans))
- Pretendard & Pretendard JP: SIL Open Font License 1.1 ([orioncactus/pretendard](https://github.com/orioncactus/pretendard))
- Fluent Emoji (3D): MIT License ([microsoft/fluentui-emoji](https://github.com/microsoft/fluentui-emoji))
- Lucide Icons: ISC License ([lucide-icons/lucide](https://github.com/lucide-icons/lucide))

## 라이선스

[MIT License](LICENSE)로 배포됩니다.
