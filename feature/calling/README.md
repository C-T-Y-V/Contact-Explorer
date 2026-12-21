# `:feature:calling`

**Layer:** Isolated Feature (`android-feature`)  
**Package:** `com.example.contactexplorer.feature.calling` / `com.example.contactexplorer.plugins`

## Responsibility & Boundary Contract
- **Owns:**
  - **In-Call & Telecom Logic:** `CallStateManager`, `DefaultDialerManager` (Android 13+ sideload restricted-settings diagnostics), `CallingDispatcher`, and `TelephonyCallLogRepository`.
  - **Call Recording & Playback:** `CallRecordingEngine` (`AUTO_NO_AEC` / `SYSTEM_VOICE_CALL` audio source routing & speaker toggle), `CallRecordingRepository`, `CallAudioPlayer` (`0.75x–2.0x` playback speed), and `CallLogManager`.
  - **Dialer Intelligence & Repositories:** `T9Matcher`, `PhoneNumberMatcher`, `SpamDetectionEngine`, `CallAnalyticsEngine`, `BlockedNumberRepository`, `CallNoteRepository`, `CallReminderRepository`, `SpeedDialRepository`, and `DirectCallingPlugin`.
- **Boundary Invariants:**
  - Contains headless state managers, engines, and Room repositories only; foreground OS `Service` / `InCallService` / `Activity` hosts reside in `:app`.
  - Never imports other `:feature:*` modules directly.

## Key Entry Points
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `CallStateManager` | Live `InCallService` call, hold/merge & audio-route coordinator | [CallStateManager.kt](src/main/java/com/example/contactexplorer/feature/calling/CallStateManager.kt) |
| `CallRecordingEngine`, `CallAudioPlayer` | Audio capture (`96 kbps` AAC fallback chain) & variable-speed player | [CallRecordingEngine.kt](src/main/java/com/example/contactexplorer/feature/calling/CallRecordingEngine.kt) |
| `DefaultDialerManager` | `ROLE_DIALER` verification & sideload restricted-settings diagnostics | [DefaultDialerManager.kt](src/main/java/com/example/contactexplorer/feature/calling/DefaultDialerManager.kt) |
| `T9Matcher`, `SpamDetectionEngine`, `CallAnalyticsEngine` | T9 keypad lookup, spam classifier & call insights engine | [T9Matcher.kt](src/main/java/com/example/contactexplorer/feature/calling/T9Matcher.kt) |
| `DirectCallingPlugin` | Contact call action plugin (`id = "direct-calling"`) | [DirectCallingPlugin.kt](src/main/java/com/example/contactexplorer/plugins/DirectCallingPlugin.kt) |

## Module dependency graph

<!--region graph-->
```mermaid
---
config:
  layout: elk
  elk:
    nodePlacementStrategy: SIMPLE
---
graph TB
  subgraph :feature
    direction TB
    :feature:calling[calling]:::android-feature
  end
  subgraph :core
    direction TB
    :core:api[api]:::android-library
    :core:database[database]:::android-library
    :core:plugin-api[plugin-api]:::android-library
    :core:plugin-registry[plugin-registry]:::android-library
  end

  :core:database --> :core:api
  :core:plugin-api --> :core:api
  :core:plugin-registry --> :core:plugin-api
  :feature:calling --> :core:api
  :feature:calling --> :core:database
  :feature:calling --> :core:plugin-registry

classDef android-application fill:#CAFFBF,stroke:#000,stroke-width:2px,color:#000;
classDef android-feature fill:#FFD6A5,stroke:#000,stroke-width:2px,color:#000;
classDef android-library fill:#9BF6FF,stroke:#000,stroke-width:2px,color:#000;
classDef jvm-library fill:#BDB2FF,stroke:#000,stroke-width:2px,color:#000;
classDef unknown fill:#FFADAD,stroke:#000,stroke-width:2px,color:#000;
```

<details><summary>Graph legend</summary>

```mermaid
graph TB
  application[application]:::android-application
  feature[feature]:::android-feature
  library[library]:::android-library
  jvm[jvm]:::jvm-library

  application -. implementation .-> feature
  library -- api --> jvm

classDef android-application fill:#CAFFBF,stroke:#000,stroke-width:2px,color:#000;
classDef android-feature fill:#FFD6A5,stroke:#000,stroke-width:2px,color:#000;
classDef android-library fill:#9BF6FF,stroke:#000,stroke-width:2px,color:#000;
classDef jvm-library fill:#BDB2FF,stroke:#000,stroke-width:2px,color:#000;
classDef unknown fill:#FFADAD,stroke:#000,stroke-width:2px,color:#000;
```

</details>
<!--endregion-->

## Verification
```bash
# Calling domain unit tests live in :app/src/test/java/.../domain/
./gradlew :feature:calling:lintDebug :feature:calling:compileDebugKotlin :app:testDebugUnitTest :feature:calling:graphCheck
```
