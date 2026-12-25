# Airside

Offline peer-to-peer group chat for Android — designed for flights, tunnels, and anywhere without cellular or internet connectivity.

데이터 연결 없이 비행기 모드에서도 Bluetooth와 Wi-Fi만으로 주변 친구들과 그룹 채팅 및 사진 전송을 할 수 있는 Android 오프라인 메신저입니다.

---

## Features

- **Offline Group Chat**: Discovers and connects nearby devices over Bluetooth and Wi-Fi Direct using Google Nearby Connections (`P2P_STAR`). Works in airplane mode as long as Bluetooth and Wi-Fi are enabled.
- **End-to-End Encryption**:
  - Ephemeral **ECDH (P-256)** + **HKDF-SHA256** key exchange on join (combined with **PBKDF2-HMAC-SHA256** when a room password is set).
  - All messages and photo transfers are encrypted with **AES-256-GCM** using a per-room 256-bit key, with an in-room security fingerprint for verification.
- **Fast Photo Sharing**: Sends an instant low-res preview thumbnail alongside WebP-compressed (or original) full-image file transfers, with retry support on failure and gallery download from the full-screen viewer.
- **Host Failover & Split-Brain Recovery**: Foreground service (`WakeLock` / `WifiLock`) keeps connections alive; deterministic staggered host handoff and epoch-based split-brain merging recover rooms automatically when the host drops.
- **Rich Chat UX**: Custom Lucide animal/travel profile avatars, `@mention` autocomplete and notifications, smart auto-scroll with floating unread chip, system 12H/24H clock formatting, and Room-backed local chat history.
- **Multilingual & Dark Mode**: Supports **English** (default), **Korean**, and **Japanese** (with Pretendard JP), plus unified dark mode (`#0E0E0E`).

---

## Tech Stack

- **Language**: Kotlin, Jetpack Compose (Material 3)
- **Transport**: Google Play Services Nearby Connections (`19.3.0`)
- **Storage**: AndroidX Room (`2.7.1`) with KSP
- **Cryptography**: JCA (`ECDH P-256`, `HKDF-SHA256`, `PBKDF2WithHmacSHA256`, `AES/GCM/NoPadding`)
- **Media & Icons**: Coil Compose, AndroidX ExifInterface, Lucide Icons Compose
- **Requirements**: Android 8.0+ (`minSdk 26`, `targetSdk 36`, JDK 17)

---

## Build & Test

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

> **Note**: Create a `local.properties` file pointing to your Android SDK (`sdk.dir=/path/to/Android/Sdk`) if building from the command line outside Android Studio.

---

## 한국어 요약

- **완전 오프라인 그룹 채팅**: 인터넷이나 모바일 데이터 없이 비행기 모드에서 Bluetooth/Wi-Fi만으로 방(게이트)을 열고 주변 친구와 대화할 수 있습니다.
- **종단간 암호화 (E2EE)**: 방 참여 시 임시 ECDH(P-256) + HKDF-SHA256(비밀번호 방은 PBKDF2 결합)으로 안전하게 키를 교환하고, 모든 메시지와 이미지를 방 전용 AES-256-GCM 키로 암호화합니다.
- **사진 고속 전송**: 선행 썸네일 미리보기 + WebP 압축/원본 선택 전송, 실패 시 재전송, 프리뷰 화면 갤러리 저장을 지원합니다.
- **연결 유지 및 방장 자동 승계**: 포그라운드 서비스와 단계적 Failover 및 Split-Brain 자동 병합 로직으로 방장 이탈 시에도 대화를 이어갑니다.
- **다국어 및 다크 모드**: 시스템 언어에 따라 한국어·영어·일본어(기타 언어는 영어)로 자동 표시되며, `#0E0E0E` 기반 다크 모드를 지원합니다.

---

## Third-Party Assets & Credits

- **Noonnu Basic Gothic**: SIL Open Font License 1.1
- **Wanted Sans**: SIL Open Font License 1.1 ([wanteddev/wanted-sans](https://github.com/wanteddev/wanted-sans))
- **Pretendard & Pretendard JP**: SIL Open Font License 1.1 ([orioncactus/pretendard](https://github.com/orioncactus/pretendard))
- **Fluent Emoji (3D)**: MIT License ([microsoft/fluentui-emoji](https://github.com/microsoft/fluentui-emoji))
- **Lucide Icons**: ISC License ([lucide-icons/lucide](https://github.com/lucide-icons/lucide))

## License

Released under the [MIT License](LICENSE).
