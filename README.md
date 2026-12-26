# Airside

English | [한국어](README.ko.md) | [日本語](README.ja.md)

Offline peer-to-peer group chat for Android, designed for flights, tunnels, camping trips, and anywhere without cellular or internet connectivity.

---

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/en_oobe.png" width="200" alt="Onboarding" /><br /><sub>1. Welcome</sub></td>
    <td align="center"><img src="docs/screenshots/en_lobby.png" width="200" alt="Boarding Pass Lobby" /><br /><sub>2. Boarding Pass (Profile)</sub></td>
    <td align="center"><img src="docs/screenshots/en_gates.png" width="200" alt="Find a Gate" /><br /><sub>3. Find a Gate</sub></td>
    <td align="center"><img src="docs/screenshots/en_chat.png" width="200" alt="Offline Group Chat" /><br /><sub>4. Group Chat</sub></td>
    <td align="center"><img src="docs/screenshots/en_chat_dark.png" width="200" alt="Dark Mode Chat" /><br /><sub>5. Dark Mode</sub></td>
  </tr>
</table>

---

## Download & Install

Download the latest signed Android APK directly from the [GitHub Releases](https://github.com/YEONFEEL96/Airside/releases/latest) page and install it on any device running Android 8.0 (API 26) or higher.

---

## How to Use

1. Prepare your device: Even in Airplane Mode, turn Bluetooth and Wi-Fi back on. You do not need to connect to any Wi-Fi network or use mobile data.
2. Grant nearby permissions: Allow Nearby Devices (Bluetooth and Wi-Fi) so Airside can find friends around you. Notifications are optional and help keep background connections stable.
3. Set up your Boarding Pass: Pick your nickname, profile icon, and badge color.
4. Open or join a Gate:
   - Host: Tap Create room, enter a room name (and an optional password), and open a Gate for nearby friends.
   - Guest: Tap Join room to scan for nearby Gates on the departure board, then tap a Gate to join.
5. Chat and share photos: Send messages, tag friends with `@mention`, share photos in compressed or original quality, and tap the shield icon in the top bar anytime to check your room's encryption verification code.

---

## Key Features

- 100% Offline Group Chat: Connects nearby Android devices directly over Bluetooth and Wi-Fi Direct using Google Nearby Connections.
- End-to-End Encryption: All messages and photos are encrypted end-to-end between participants, with optional room passwords and an in-room verification code.
- Fast Photo Sharing: Sends an instant preview thumbnail while transferring the full image, supports compressed or original quality, retries failed transfers, and lets you save photos to your gallery from the full-screen viewer.
- Automatic Host Recovery: Runs a foreground service to keep chats alive and automatically promotes a new host or merges split rooms if the host drops out.
- Thoughtful Chat UX: Custom animal and travel profile avatars, `@mention` autocomplete and alerts, smart auto-scroll with an unread message chip, local chat history, system 12H/24H clock formatting, and dark mode (`#0E0E0E`).
- Multilingual: Automatically adapts to English, Korean, and Japanese based on your system language.

---

## Q&A

### Q. Which devices are supported, and what are the requirements?
Airside runs on Android 8.0 (API 26) or higher and uses Google [Nearby Connections](https://developers.google.com/nearby/connections/overview) for offline discovery and transfer, so Google Mobile Services (GMS) is required.
- Supported: Most Android phones with GMS, including Samsung, Google Pixel, Motorola, and others.
- Chinese brand devices with GMS: Xiaomi, OPPO, vivo, and similar devices work as long as GMS is enabled.
- Huawei devices without GMS: Devices that do not include Google Play Services may not be able to discover or connect to nearby rooms.
- Sideloading note on recent Chinese devices: Some recent Chinese Android devices and updated Android security policies restrict installing self-signed APKs directly (for example showing a missing developer certificate message). If direct installation is blocked on your phone, check your device's installation security settings, install via `adb install`, or refer to the [Android Developer Verification announcement](https://android-developers.googleblog.com/2026/06/android-developer-verification.html) and [official documentation](https://developer.android.com/developer-verification).

### Q. What languages are supported?
Airside supports English, Korean, and Japanese automatically based on your device's system language (all other locales default to English).

### Q. Does it really work in Airplane Mode without internet?
Yes. Turn on Airplane Mode, then enable Bluetooth and Wi-Fi (without joining any Wi-Fi router). Devices discover and connect to each other directly over local radio.

### Q. Why does Airside ask for permissions?
- Nearby devices (Bluetooth and Wi-Fi): Required to discover and connect to nearby phones offline. On Android 12+, these permissions are explicitly marked as never used for location.
- Location (Android 11 and below only): Required by older Android versions to perform Bluetooth/Wi-Fi scans. Airside never collects, stores, or transmits GPS location data.
- Notifications (optional): Used for new message alerts, `@mention` alerts, and keeping the background connection service running smoothly.
- Storage (Android 9 and below only): Only used when you manually save a received photo to your gallery.

### Q. What features are supported inside the chat?
- Real-time group text messaging with custom avatars
- `@mention` autocomplete and mention notifications
- Photo sharing (instant preview thumbnail, compressed or original transfer, retry on failure, full-screen viewer, gallery download)
- Unread message jump button when scrolled up
- End-to-end encryption verification code dialog and participant drawer
- Local chat history stored on your device

### Q. How far apart can devices be?
- Indoors or inside an airplane cabin: Usually around 10 to 30 meters, depending on seats, walls, and surrounding interference.
- Outdoors with a clear line of sight: Up to roughly 50 to 100 meters once connected over Wi-Fi Direct.
- For initial discovery when joining a room, staying within about 10 to 20 meters of the host works most reliably.

### Q. How many people can join a single group?
Airside does not enforce a hard software limit. Because it uses a star topology (`P2P_STAR`) over Bluetooth and Wi-Fi Direct where one host relays messages to guests, typical Android hardware handles around 5 to 8 simultaneous participants reliably depending on the host device's radio hardware and surrounding interference.

### Q. What happens if the host leaves or loses signal?
Remaining participants automatically run a failover timer and elect a new host so the conversation continues without recreating the room. If devices temporarily separate, rooms automatically merge back when they reconnect.

### Q. Is any message or photo sent to an external server?
No. Airside has no backend server or cloud sync. Every message and photo is encrypted and transmitted directly between nearby devices.

---

## Build from Source

Requires JDK 17 and Android SDK (API 36).

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

Output APK: `app/build/outputs/apk/debug/app-debug.apk`

> Create a `local.properties` file pointing to your Android SDK (`sdk.dir=/path/to/Android/Sdk`) if building outside Android Studio.

---

## Tech Stack

- Language & UI: Kotlin, Jetpack Compose (Material 3)
- Transport: Google Play Services Nearby Connections (`19.3.0`)
- Storage: AndroidX Room (`2.7.1`) with KSP
- Media & Icons: Coil Compose, AndroidX ExifInterface, Lucide Icons Compose
- Requirements: Android 8.0+ (`minSdk 26`, `targetSdk 36`, JDK 17)

---

## Third-Party Assets & Credits

- Noonnu Basic Gothic: SIL Open Font License 1.1
- Wanted Sans: SIL Open Font License 1.1 ([wanteddev/wanted-sans](https://github.com/wanteddev/wanted-sans))
- Pretendard & Pretendard JP: SIL Open Font License 1.1 ([orioncactus/pretendard](https://github.com/orioncactus/pretendard))
- Fluent Emoji (3D): MIT License ([microsoft/fluentui-emoji](https://github.com/microsoft/fluentui-emoji))
- Lucide Icons: ISC License ([lucide-icons/lucide](https://github.com/lucide-icons/lucide))

## License

Released under the [MIT License](LICENSE).
