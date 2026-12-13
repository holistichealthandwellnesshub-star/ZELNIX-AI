# ZELNIX AI

ZELNIX AI is an Android assistant project built with Kotlin, Jetpack Compose, Gradle Kotlin DSL, Room, DataStore, Retrofit, OkHttp, and Android Keystore.

## Project status

The current app version is `0.3.0-phase3`. The repository contains the Phase 1–3 foundation and implementation:

- Compose dashboard, navigation, settings, feature catalog, and assistant orb.
- Local chat persistence with Room.
- OpenAI and Google Gemini provider clients, model discovery, provider routing, and chat context handling.
- Encrypted API-key storage backed by Android Keystore.
- Android speech recognition and on-device text-to-speech.
- Optional ElevenLabs speech synthesis and audio playback.
- Voice conversation state handling, microphone permission checks, and foreground wake-word service.
- Unit tests for domain logic, repositories, provider clients, voice flows, view models, navigation, and feature registry.

A successful CI build proves compilation, configured lint checks, and automated tests on the CI runner. It does **not** prove behavior on every Android device or that external provider credentials/network access are configured.

## Requirements

- Android Studio with Android SDK Platform 35 (for local IDE builds).
- JDK 17.
- Gradle wrapper included in this repository.
- Android device or emulator running Android 8.0 (API 26) or newer.

## Build

From the repository root:

```bash
./gradlew clean
./gradlew lintDebug
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew assembleRelease
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

The debug APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions runs lint, unit tests, debug/release APK builds, and the Room instrumentation tests on an Android 15 (API 35) emulator. It uploads the debug APK, the unsigned release APK, and the lint/unit-test reports as workflow artifacts. The debug APK is signed with the development debug key and is suitable for device testing. The release APK is intentionally unsigned until you configure your own private release-signing key; do not distribute an unsigned APK.

## AI provider setup

1. Install and open the app.
2. Open AI Settings.
3. Choose OpenAI or Gemini.
4. Enter your own provider API key and select a model.
5. Save the settings and send a test message.

API keys are stored through the encrypted secret store; do not commit API keys, signing keys, or other credentials to Git.

## Voice setup

- Grant microphone permission when Android asks.
- Choose the phone speech recognizer and text-to-speech voice in Voice Settings.
- For cloud speech output, configure your own ElevenLabs API key and voice/model in Voice Settings.
- Wake-word listening uses a foreground microphone service and a persistent notification. Start it while the app is visible and permission is granted. Android may restrict microphone foreground services depending on OS version and device policy.

Speech recognition may use the phone's configured recognition provider. Chat text is sent to the selected AI provider; ElevenLabs receives reply text when cloud speech output is selected.

## Security and privacy notes

- Do not put secrets in source files, Gradle files, README examples, screenshots, or issue reports.
- Keep Android cleartext traffic disabled; provider requests use HTTPS.
- API keys are encrypted with AES-GCM using an Android Keystore key.
- Voice and cloud-provider features require user permission/configuration and network connectivity.

## Verification boundaries

CI runs automated unit tests, lint, debug/release builds, and Room instrumentation tests on an API 35 emulator. Real-device checks (microphone permission flows, speech recognizer availability, audio focus, foreground-service restrictions, provider API calls, and ElevenLabs playback) still need to be exercised on a physical Android device.
