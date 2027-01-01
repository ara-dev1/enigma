# Enigma Machine Simulator (Android & Pure Kotlin Engine)

An Android application and pure Kotlin library simulating the historical WWII Enigma cipher machines, including **Enigma M3** (3-rotor) and **Enigma M4** (4-rotor U-Boat edition).

Designed with a clean **multi-module architecture** separating core cipher logic from the Jetpack Compose user interface.

---

## Project Architecture

The project is divided into two Gradle modules:

* **`:engine`** — Pure Kotlin/JVM module with zero Android dependencies:
  * Core cipher encryption/decryption and rotor stepping mechanics
  * Mechanical double-stepping anomaly implementation
  * Support for Enigma M3 (3-rotor) and M4 (4-rotor with stationary thin Greek rotor)
  * Catalogs for standard rotors (`I`–`VIII`), M4 Greek rotors (`Beta`, `Gamma`), standard reflectors (`A`, `B`, `C`), and thin reflectors (`B Thin`, `C Thin`)
  * Steckerbrett (Plugboard) pair mapping and validation
  * Step-by-step electrical signal path tracing
  * **Stealth AES-256 Mode (`StealthCipher`)**: Authenticated modern cryptography combining the Enigma configuration + personal passphrase via PBKDF2-HMAC-SHA256 (100k rounds) + AES-256-GCM (`ENX1:...`)
  * Historical presets (`Wehrmacht I`, `Kriegsmarine M3`, `Kriegsmarine M4`, `Operation Barbarossa`, `U-505`)
  * JUnit unit tests verifying rotor offsets, double-stepping, symmetry, catalog integrity, and Stealth AES-256

* **`:app`** — Android application built with **Jetpack Compose** and **Material 3**:
  * **Machine**: Live Rotor Window with quick reset, illuminated Lampboard, responsive QWERTZ Enigma Keyboard with haptic feedback, Quick Phone Keyboard typing, 5-letter grouped Output Tape with Share/Copy, and Electrical Signal Path Trace
  * **Message**: Full-message batch encryption & decryption supporting **Stealth AES-256 (`ENX1:`)**, **Persian / Full-Text (UTF-8)**, and **Classic A–Z**, optional **Auto Random Start Key**, quick Key Code import/share, and direct Share
  * **Companion Keyboard (`EnigmaInputMethodService`)**: System keyboard for Telegram, WhatsApp, and SMS with Contact Keybook quick-switching, in-place chat encryption (`Encrypt Chat`), clipboard encryption (`Encrypt Clip`), and private auto-wiping decryption preview (`Decrypt Clip`)
  * **Settings**: Shareable Key Code (`ENIGMA1:...`) export/import, Android Keystore-protected **Contact Keybook**, Companion Keyboard setup, Reflector selector, Rotor & Ring Setting (`Ringstellung`) dials, and Steckerbrett (Plugboard) manager
  * **Guide**: Complete in-app tutorial covering all sections in both **Persian (فارسی)** and **English**

---

## Building & Testing

### Prerequisites
* Java JDK 17+
* Android SDK 34 (Android 8.0 / API 26 minimum)

### Run Engine & App Tests
```bash
./gradlew :engine:test :app:testDebugUnitTest
```

### Build Debug APK
```bash
./gradlew :app:assembleDebug
```

### Build Release APK
```bash
./gradlew :app:assembleRelease
```
The release output is generated at `app/build/outputs/apk/release/app-release-unsigned.apk`. For Play Store or device distribution, sign the release APK/AAB using your release keystore.

---

## Project Structure

```text
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── kotlin/com/enigma/android/
│       │   ├── MainActivity.kt
│       │   ├── data/KeybookStorage.kt
│       │   ├── ime/EnigmaInputMethodService.kt
│       │   ├── ui/
│       │   │   ├── MainScreen.kt
│       │   │   ├── components/
│       │   │   │   ├── DecryptScreen.kt
│       │   │   │   ├── EnigmaUiComponents.kt
│       │   │   │   ├── GuideScreen.kt
│       │   │   │   └── SettingsComponents.kt
│       │   │   └── theme/Theme.kt
│       │   └── viewmodel/EnigmaViewModel.kt
│       └── res/
├── engine/
│   ├── build.gradle.kts
│   └── src/
│       ├── main/kotlin/com/enigma/engine/
│       │   ├── EnigmaMachine.kt
│       │   ├── catalog/Catalogs.kt
│       │   ├── codec/EnigmaCodecs.kt
│       │   ├── codec/StealthCipher.kt
│       │   ├── model/EnigmaModels.kt
│       │   └── preset/Presets.kt
│       └── test/kotlin/com/enigma/engine/
│           └── EnigmaEngineTest.kt
├── gradle/
├── releases/
│   └── Enigma-v3.0-release-unsigned.apk
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradlew
└── README.md
```

---

## License
This project is open-source and available under the MIT License.
