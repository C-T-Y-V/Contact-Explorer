# Known Issues, Engineering Decisions & Device Constraints

> Last Updated: 2026-12-18  
> Project: **Contact Explorer** (`01_products/contact_explorer/kotlin_app`)

---

## 1. Lint & Build Hygiene Inventory

### 1.1 Global `./gradlew lintDebug` Status
- **Errors Across All Modules:** `0` (`:app`, `:core:*`, `:feature:*`)
- **`:app` Warnings / Hints (`24 warnings, 3 hints`):**
  - `17` dependency/tooling upgrade notices (`12` `GradleDependency`, `3` `AndroidGradlePluginVersion`, `2` `NewerVersionAvailable`).
  - `2` `UnusedAttribute`, `1` `LockedOrientationActivity` (`InCallActivity` locked portrait), `1` `ObsoleteSdkInt`, `1` `DiscouragedApi`, `2` `ModifierParameter` signature order guidelines.
  - `3` `AutoboxingStateCreation` hints (`mutableStateOf<Int>` can be swapped for `mutableIntStateOf`).
  - `lint-baseline.xml` filters `16` legacy warnings cleanly.
- **Assessment:** Global CI lint passes cleanly with zero errors. Dependency updates are intentionally deferred until scheduled SDK bumps.

### 1.2 `:feature:calling` `SpeedDialRepository` (`READ_PHONE_STATE`) — Resolved
- **Location:** `feature/calling/src/main/java/com/example/contactexplorer/feature/calling/SpeedDialRepository.kt` (`getCarrierVoicemailNumber()`).
- **Resolution:** Added an explicit `ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED` guard plus `@SuppressLint("MissingPermission")` so the app maintains a least-privilege manifest (does not request `READ_PHONE_STATE`), safely falls back to custom override or `"voicemail:"`, and passes global `./gradlew lintDebug` with `0` errors.

### 1.3 Release APK Size Assessment
- **`assembleRelease` (R8 Minified):** `5.26 MB` (`5,514,459` bytes) vs the optional `5.0 MB` benchmark (`+0.26 MB` advisory; `verify-apk-size.ps1` passes cleanly with `STRICT_BUDGET=false`).

---

## 2. Theme Persistence Across Existing Installs

- **Default for New Installs:** `ThemeMode.ROYAL_HAVELI` (Midnight Slate `#0D1016` + Burnished Jaipur Gold `#D9B25F` + Peacock Jade `#4CB5A5`), paired with `ThemeMode.MARBLE_COURTYARD` (Warm Udaipur Marble `#FAF6EE` + Peacock Indigo `#1E3A5F` + Antique Brass `#A67B2E`).
- **Existing Device Behavior:** `ThemePreferences` reads any previously persisted `"theme_mode"` from `SharedPreferences`. Upgrades on devices that previously ran `OBSIDIAN_NEON` (cyan `#00D2FF` primary + amber `#FFB020` secondary) will continue showing `Obsidian Neon` until switched in **Hub -> Settings & Plugins -> Appearance**.

---

## 3. Motorola (Android 13 / 14 / 15) Personal Call Recording Behavior

### 3.1 OS & Hardware Reality
- On Android 9–15, `MediaRecorder.AudioSource.VOICE_CALL` (`4`), `VOICE_UPLINK`, and `VOICE_DOWNLINK` require the signature-level system permission `CAPTURE_AUDIO_OUTPUT`.
- On stock unrooted Motorola Android 13/14/15 devices, `AudioPolicyManager` and `AudioFlinger` isolate cellular downlink **earpiece** audio from regular third-party app microphone capture (even when the app is set as **Default Phone App** / `ROLE_DIALER`, and even with an `AccessibilityService`).
- Standard third-party mic capture (`VOICE_RECOGNITION` / `MIC`) during an **earpiece-only** call captures local voice clearly, while the remote caller's voice via the top earpiece is isolated or very faint.

### 3.2 Implemented Personal-Use Capabilities in Contact Explorer
1. **Unrooted Motorola (`Auto-Speaker While Recording` + Echo-Cancel Off):**
   - Toggled under **Settings -> In-Call Recording Setup -> Auto-Speaker While Recording**.
   - Defaults to **Voice Recognition / Mic** (`AUTO_NO_AEC`, disabling VoIP echo suppression) at `96 kbps` AAC, automatically turns Speakerphone ON when recording starts during a call, and restores Earpiece automatically when recording stops.
2. **Rooted / Privileged Motorola (`Direct Line / Rooted (VOICE_CALL)`):**
   - `RecordingAudioSourcePreference.SYSTEM_VOICE_CALL` attempts `MediaRecorder.AudioSource.VOICE_CALL` first for silent two-way earpiece recording when system/root privileges permit, falling back cleanly through `VOICE_RECOGNITION -> MIC -> UNPROCESSED -> VOICE_COMMUNICATION` on stock ROMs.
   - For seamless always-on silent earpiece recording on rooted Android 13–15 Motorola hardware, **BCR (Basic Call Recorder)** via Magisk/KernelSU remains the standard system-level audio-hook solution.
3. **Android 13+ Sideload Restricted Settings Recovery:**
   - Guided dialog (`DefaultDialerSetupHelper`) lets users open App Info directly to grant **Allow restricted settings** when becoming Default Phone App from an APK sideload.

---

## 4. Clean Architecture Notes

- **`KeywordCategorizerDialog` (`:feature:ai`):** Clustered detection and post-assignment sorting are separated into pure-Kotlin `CategorizeKeywordsUseCase`, keeping actionable (`PENDING` / `PARTIAL`) suggestions at the top and moving created (`GROUPED`) suggestions automatically to the bottom alongside a shared interactive side scroll rail.
