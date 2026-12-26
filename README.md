# Tono — Offline Audio Memo & Tone Triage (Android Native)

**Tono** is an Android Native (Kotlin, Jetpack Compose, Material 3) voice memo triage app powered by **MediaPipe Decision Maker** and **EmbeddingGemma 2 (740M, Apache 2.0)**. Without running speech-to-text (ASR) or cloud LLMs, Tono evaluates 16 kHz mono PCM voice memos in a single offline forward pass to classify category, grade vocal urgency/tone on a continuous `0.0–3.0` rubric, and detect deadlines.

## Highlights

- **Zero-Egress Privacy & Zero Play Services**: Audio, embeddings, and triage results stay 100% on-device. The sole network call is the resumable one-time download of `embeddinggemma-2-740m.litertlm` (485 MB) from Hugging Face.
- **Single-Pass Multimodal Triage**: Constructs `DecisionContext(audioSamples, audioSampleRate = 16_000)` and invokes `DecisionMaker.evaluateJson(audioContext, TriageSchema.SCHEMA_JSON)` after a one-time `prewarmJson()`.
- **Confidence-Gated Review**: Memos with `< 0.50` confidence on category or deadline surface a prominent **Needs Review** pill with 1-tap top-2 candidate confirmation/re-tagging.
- **15–30s Silence Chunking**: Clips longer than 30 seconds automatically split along silence valleys into 15–30s segments for sharper vocal tone scoring.
- **16 KB Page Alignment & Lightweight APK (< 25 MB)**: Targets `arm64-v8a` with uncompressed 16 KB ELF aligned `.so` binaries for Android 15+ and Apple Silicon `apksim.dev` hosts.
- **Low-RAM Safeguards**: Inspects `ActivityManager.isLowRamDevice` and available RAM before loading (~567 MB peak multimodal footprint), shows warnings on `< 6 GB` devices, and automatically invokes `decisionMaker.close()` via `ProcessLifecycleOwner` on background transitions.

## Architecture (`com.agnanp.tono`)

- `audio/`: `AudioCaptureManager` (`AudioRecord` 16 kHz mono PCM16 -> normalized `FloatArray`), `AudioChunker`, `WavFileWriter`, `AudioPlayer`, `WavFixtureLoader`.
- `ai/`: `DecisionEngine` interface, `MediaPipeDecisionEngine` (`DecisionMakerDelegate.CPU` default + optional `GPU` toggle), `FakeDecisionEngine` (deterministic simulator/test double), `TriageSchema` (Jev JSON), `DecisionJsonParser`.
- `download/`: `ModelDownloadWorker` (WorkManager + OkHttp HTTP `Range` resume + SHA-256 verification + low-storage guard), `ModelDownloadManager`, `DeviceCompatibility`.
- `data/`: Room database (`TonoDatabase`, `MemoEntity`, `MemoDao`, `MemoRepository`).
- `ui/`: Single-Activity MVVM (`TonoViewModel` + `StateFlow`) with `OnboardingDownloadScreen`, `InboxScreen`, `RecordingSheet`, `MemoDetailSheet`, `QaFixtureDrawer` (debug builds), and `SettingsDialog`.

## Developer Workflow: Google Android CLI & `apksim.dev`

> **Tooling Note**: Local previews, compatibility checks, and headless CI tests use open-source **`aglose/apksim`** ([apksim.dev](https://apksim.dev)), **not** Google's experimental `android apksim` (`droidsim`).

### Setup (macOS Apple Silicon)

```bash
# 1. Google Android CLI
brew tap android/tap && brew install android-cli
android init
android update

# 2. aglose/apksim (apksim.dev)
brew tap aglose/apksim && brew install apksim
```

### Daily Build, Preview & Test Loop

```bash
# Build debug & release APKs
./gradlew assembleDebug assembleRelease

# Run JVM unit tests
./gradlew testDebugUnitTest

# Verify native library compatibility & 16 KB ELF alignment with apksim.dev
apksim compat app/build/outputs/apk/debug/app-debug.apk --json

# Instant warm launch on Apple Silicon Mac
apksim app/build/outputs/apk/debug/app-debug.apk

# Share a live interactive browser preview for QA
apksim serve app/build/outputs/apk/debug/app-debug.apk

# Build & run Compose instrumented tests headless via apksim (no emulator / no KVM)
./gradlew assembleDebugAndroidTest
apksim --instrument \
  app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk \
  app/build/outputs/apk/debug/app-debug.apk

# Deploy to a physical 64-bit Android 12+ device via Android CLI
android run
```

## Debug QA Fixture Mode (`apksim.dev`)

Debug builds bundle five 16 kHz mono `.wav` fixture clips under `app/src/debug/assets/fixtures/` (excluded from release APKs). Tap **Continue in Simulator Mode** on onboarding and open the **QA Fixture Drawer** (flask icon in the top bar) to inject fixtures straight into `DecisionEngine -> Room` without live microphone hardware.
