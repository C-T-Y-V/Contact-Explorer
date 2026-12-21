# Contact Explorer 📱⚡

> **A CTYV PRODUCT** — Engineered by **Priyanshu Sharma (CTYV)**

[![Android CI](https://github.com/C-T-Y-V/Contact-Explorer/actions/workflows/android-ci.yml/badge.svg)](https://github.com/C-T-Y-V/Contact-Explorer/actions/workflows/android-ci.yml)
[![Latest Release](https://img.shields.io/github/v/release/C-T-Y-V/Contact-Explorer?label=Download%20APK&color=D9B25F)](https://github.com/C-T-Y-V/Contact-Explorer/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-blue.svg?logo=kotlin)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4.svg?logo=jetpackcompose)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Design-Material%203-D9B25F.svg)](https://m3.material.io/)
[![Room Database](https://img.shields.io/badge/Storage-Room%20SQLite-009688.svg)](https://developer.android.com/training/data-storage/room)
[![Size](https://img.shields.io/badge/Release%20APK-5.26%20MB-success.svg)](#performance--footprint-optimization)
[![Privacy](https://img.shields.io/badge/Privacy-100%25%20Offline%20%7C%20No%20Internet-brightgreen.svg)](#privacy--security-first)
[![Architecture](https://img.shields.io/badge/Architecture-Modular%20Clean%20%2B%20Plugins-orange.svg)](#architecture)
[![License](https://img.shields.io/badge/License-MIT%20(Attribution)-blue.svg)](LICENSE)

A **5.26 MB**, 100% offline, privacy-first Android dialer, call recorder, and intelligent contact manager. Built with **Kotlin**, **Jetpack Compose**, a **Decoupled Plugin Architecture**, and the **Royal Haveli & Marble Courtyard** design system — zero internet permissions, zero telemetry.

> **[Download Latest Release APK (GitHub Releases)](https://github.com/C-T-Y-V/Contact-Explorer/releases/latest)**

---

## 🌟 Why Contact Explorer?

Default phonebook and dialer apps are often bloated (40 MB – 100 MB+), cloud-coupled, and cluttered with ads or telemetry.

**Contact Explorer** solves three core problems:
1. **Zero Cloud Dependency & True Privacy**: Operates with **zero internet permissions**. Contacts, recordings, call notes, and analytics never leave your device.
2. **Full Dialer & On-Device Call Recording**: Acts as a complete Default Phone App (`InCallService`) with a zero-glitch T9 keypad, call analytics, spam detection, call blocking, follow-up reminders, and foreground audio recording with `0.75x–2.0x` playback speed.
3. **On-Device Intelligence & Heritage UX**: Automatically clusters contacts via offline keyword categorizer (`CategorizeKeywordsUseCase`), maps organizational connections offline (`Connection Map`), and ships in a compact **5.26 MB** R8-shrunk binary.

---

## 🚀 Key Features

### 📞 Complete Dialer, T9 Keypad & Call Recording
- **Custom In-Call Screen (`InCallService`)**: Supports answer/decline, hold/merge multi-party calls, quick-decline SMS, DTMF keypad, live call notes, and 1-tap recording (`CallRecordingService`).
- **Quick Settings Tile & Quick Record**: Start a voice memo or call recording from anywhere via the **Record Call** Quick Settings tile or Contact Details dock.
- **Motorola / Personal Capture Controls**: Echo-cancellation-off `VOICE_RECOGNITION` / `MIC` default capture at `96 kbps` AAC, optional **Auto-Speaker While Recording** toggle with automatic earpiece restore, and experimental `VOICE_CALL` fallback for rooted devices (see [`docs/KNOWN_ISSUES.md`](docs/KNOWN_ISSUES.md)).
- **Recordings Library & Speed Playback**: Label, filter, export, share via `FileProvider`, scrub, and listen at `0.75x`, `1.0x`, `1.25x`, `1.5x`, or `2.0x` speed.
- **Zero-Glitch T9 Keypad & Recents**: Bounded predictive match viewport above a static bottom-anchored keypad deck, Speed Dial `1–9`, Call Analytics, Spam Shield, and Blocked Numbers manager.
- **Android 13+ Sideload Helper**: Built-in coordinator guiding users through *Allow restricted settings* when setting a sideloaded APK as the Default Phone App.

### 🎨 Royal Haveli & Marble Courtyard Design System
- **Royal Haveli (Default Dark)**: Deep midnight slate (`#0D1016`), burnished Jaipur gold (`#D9B25F`), and peacock jade (`#4CB5A5`) with 8 deterministic heritage avatar palettes.
- **Marble Courtyard (Light)** + **6 Additional Presets**: Udaipur marble ivory (`#FAF6EE`) & peacock indigo (`#1E3A5F`), alongside Obsidian Neon, Pitch Black, Midnight Emerald, Solar Amber, Cyber Violet, and Clean Light.
- **4-Tab Navigation & Tools Hub**: Clean bottom bar (`Contacts | Recents | Keypad | Hub`), alphabetical A–Z fast scroller rail, and VIP Favorites strip.

### 🧠 On-Device AI Clustering & Connection Map
- **Clean Architecture Keyword Categorizer**: Automatically groups roles (e.g., *Legal & Advocates*, *Medical & Doctors*), moves already-created groups cleanly to the bottom, and includes an interactive side scroll rail.
- **Visual Connection Map**: Traces relationships offline by shared **Company**, **Group**, **Tag**, or non-public **Work Email Domain** with an interactive constellation graph.
- **Smart Group Rules**: Define dynamic rules (e.g., `company:Google`, `note:Vendor`) that update automatically.

### ⚡ Extreme Performance & Reactivity (0ms Optimistic UI)
- **Instant Mutation Updates**: Favoriting, deleting, tagging, and group assignments update in **0 milliseconds** using Compose `State` tracking and optimistic state caching.
- **Background Persistence**: Seamlessly synchronizes with Android's system `ContactsContract` and local Room DB v7 in the background.

### 🛡️ Privacy, Persistent Vault & Dual-Mode Portability
- **Uninstall Data Retention (`android:hasFragileUserData`)**: Integrates Android's native data retention prompt so users can choose *"Keep app data"* when uninstalling, preserving custom groups, tags, and recordings metadata.
- **Standalone Local Device Vault**: 1-tap export and 1-tap restoration of contact structures, custom groups, tags, notes, favorites, and smart rules into a portable `.cebak` / `.json` backup.
- **Dual-Mode Advanced Export**: Export organized vCard/CSV (with `CATEGORIES:` / `X-TAGS:` / `X-FAVORITE:`) or universal standard format, plus selective field sharing and a 30-day Recycle Bin.

---

## 🏗️ Architecture

Contact Explorer follows **Google's Official Modular Architecture Guidelines** and Clean Architecture principles, decoupling core contracts from feature implementations.

```mermaid
graph TD
    subgraph UI ["App Layer (:app)"]
        A[MainActivity & Shell UI]
        VM[ExplorerViewModel & Optimistic State]
    end

    subgraph Features ["Feature Modules (:feature)"]
        F1[feature:ai <br/> Offline Keyword Clusterer]
        F2[feature:groups <br/> Visual Dashboard & Smart Rules]
        F3[feature:search <br/> Fuzzy Multi-Field Search Engine]
        F4[feature:calling <br/> Dialer, Call Recording, Spam & T9]
        F5[feature:appearance <br/> Royal Haveli & Marble Courtyard]
    end

    subgraph Core ["Core Modules (:core)"]
        C1[core:plugin-api <br/> Plugin Contracts & Extension Points]
        C2[core:plugin-registry <br/> In-Process Compile-Time Registry]
        C3[core:database <br/> Room SQLite, Entities, DAOs]
        C4[core:contacts <br/> ContactsProvider ContentResolver]
        C5[core:permissions <br/> Dynamic Runtime Permissions]
        C6[core:api <br/> Domain Models & Repository Contracts]
    end

    UI --> Features
    Features --> Core
    UI --> Core
```

### Modular Structure

Every module maintains its own architectural contract and auto-generated Mermaid dependency graph (`./gradlew graphUpdate` / `./gradlew graphCheck`):

| Module | Layer | Responsibility | Docs & Graph |
| :--- | :--- | :--- | :--- |
| **`:app`** | App | Jetpack Compose UI shell, `InCallService`, `CallRecordingService`, Quick Settings tile, Navigation & ProGuard rules. | [README](app/README.md) · [Graph](app/README.md#module-dependency-graph) |
| **`:core:api`** | Core | Immutable domain models (`Contact`, `ContactDraft`, `SearchEngine`, `ThemeMode`, `FilterMode`). | [README](core/api/README.md) · [Graph](core/api/README.md#module-dependency-graph) |
| **`:core:plugin-api`** | Core | Extension point contracts: `ContactActionContribution`, `ToolbarActionContribution`, `ScreenContribution`, `ServiceContribution`. | [README](core/plugin-api/README.md) · [Graph](core/plugin-api/README.md#module-dependency-graph) |
| **`:core:plugin-registry`** | Core | In-process `ExplorerPluginRegistry`, validation, dynamic feature toggling, and typed service locator. | [README](core/plugin-registry/README.md) · [Graph](core/plugin-registry/README.md#module-dependency-graph) |
| **`:core:contacts`** | Core | Android `ContactsContract` ContentResolver adapter & RFC vCard / CSV / `.cebak` `ContactTransfer` engine. | [README](core/contacts/README.md) · [Graph](core/contacts/README.md#module-dependency-graph) |
| **`:core:database`** | Core | Room SQLite database (`v7`) for Groups, Tags, Recycle Bin, Recordings, Notes, Timeline & Smart Rules. | [README](core/database/README.md) · [Graph](core/database/README.md#module-dependency-graph) |
| **`:core:permissions`** | Core | Centralized non-mutating runtime permission & microphone state reader (`ContactPermissions`). | [README](core/permissions/README.md) · [Graph](core/permissions/README.md#module-dependency-graph) |
| **`:feature:ai`** | Feature | Offline keyword clustering (`OfflineIntelligence`), Clean Arch `CategorizeKeywordsUseCase`, and duplicate detection. | [README](feature/ai/README.md) · [Graph](feature/ai/README.md#module-dependency-graph) |
| **`:feature:groups`** | Feature | Group state logic (`GroupStateLogic`), Material 3 group dialogs, merge flows, and `BulkGroupPlugin`. | [README](feature/groups/README.md) · [Graph](feature/groups/README.md#module-dependency-graph) |
| **`:feature:search`** | Feature | Local indexed fuzzy/alias search engine (`KotlinSearchEngine`) & `SearchFeaturePlugin`. | [README](feature/search/README.md) · [Graph](feature/search/README.md#module-dependency-graph) |
| **`:feature:calling`** | Feature | Calling state, `CallRecordingEngine`, `CallAudioPlayer` (`0.75x–2.0x`), T9 matcher, spam shield, and Speed Dial. | [README](feature/calling/README.md) · [Graph](feature/calling/README.md#module-dependency-graph) |
| **`:feature:appearance`** | Feature | 8 Material 3 presets including **Royal Haveli** & **Marble Courtyard** + `ExplorerSemanticColors`. | [README](feature/appearance/README.md) · [Graph](feature/appearance/README.md#module-dependency-graph) |

---

## 📈 The Evolution: From V1 to V7

```
[v1.0: Monolithic Prototype] (29.7 MB)
      │
      ▼
[v2.0 – v3.0: Modular Clean Arch & Plugin Registry] (18.2–18.5 MB)
      │
      ▼
[v4.0 – v5.0: R8 Shrinking & Groups Overhaul] (4.4 MB)
      │
      ▼
[v6.0 – v6.3: Direct Calling Suite, Spam Shield & Vault] (4.57 MB)
      │
      ▼
[v7.0: Full Dialer, Call Recording, Speed Playback & Heritage UI] (5.26 MB)
```

---

## 📊 Performance & Footprint Optimization

| Metric | Industry Standard (Default OEM Apps) | Contact Explorer v7.0.0 |
| :--- | :--- | :--- |
| **Release Binary Size** | 25 MB – 100 MB+ | **5.26 MB** (R8 minified & shrunk) |
| **Network Requests** | Regular telemetry & cloud sync | **0 (Zero Internet Permission)** |
| **Local Search Latency** | 120ms – 300ms | **< 15ms** across 2,000+ contacts |
| **Action Reflection Latency** | 200ms – 500ms (Async reload) | **0ms (Instant Optimistic UI)** |
| **Pre-Push CI Verification** | Varies | **Global `lintDebug` (0 errors) + 76 Unit Tests** |

---

## 🛠️ Tech Stack & Libraries

- **Language**: [Kotlin](https://kotlinlang.org) 2.0+ (Coroutines, StateFlow)
- **UI Framework**: [Jetpack Compose](https://developer.android.com/jetpack/compose) with Material 3 Design
- **Local Persistence**: [Room Database](https://developer.android.com/training/data-storage/room) (SQLite) with KSP compiler
- **Android Platform APIs**: `ContactsContract`, `ActivityResultContracts`, `TelecomManager`
- **Build System**: Gradle Kotlin DSL (`build.gradle.kts`) with composite multi-module structure
- **Optimization**: R8 Shrinker, ProGuard dead-code elimination, and resource stripping

---

## 💻 Building from Source

### Prerequisites
- Android Studio Ladybug / Meerkat or later
- JDK 17 or JDK 21
- Android SDK 35 (Android 15)

### Build Commands

Clone the repository:
```bash
git clone https://github.com/C-T-Y-V/contact-explorer.git
cd contact-explorer
```

Build the release APK:
```powershell
# Windows PowerShell
.\gradlew.bat assembleRelease
```
```bash
# macOS / Linux
./gradlew assembleRelease
```

The optimized release APK will be generated at:
```
app/build/outputs/apk/release/app-release.apk
```

---

## 📄 License & Legal Attribution

Distributed under the **MIT License (with Attribution)**. See [`LICENSE`](LICENSE) for complete details.

```text
Copyright © 2026 Priyanshu Sharma (CTYV) — A CTYV Product. All rights reserved.
```

### Derivative Work Attribution Requirement
Any redistribution, fork, modification, or derivative work based upon this software must prominently retain and display credit referencing the original product as:
- **"A CTYV Product"** or
- **"Inspired by A CTYV Product"**
