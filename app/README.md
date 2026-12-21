# `:app`

**Layer:** Presentation & Composition Root (`android-application`)  
**Package:** `com.example.contactexplorer`

## Responsibility & Boundary Contract
- **Owns:**
  - Application entry point (`MainActivity`), edge-to-edge system bar setup, splash reveal, and Compose navigation (`ContactExplorerNavHost`).
  - Root state orchestration (`ExplorerViewModel`, `ExplorerUiState`) bridging 0ms optimistic UI updates with background Room/ContactsProvider persistence.
  - Android OS system integration: `ExplorerInCallService`, `CallRecordingService`, `CallRecordTileService`, `InCallActivity`, `QuickRecordActivity`, `FileProvider` export, and `DefaultDialerSetupHelper`.
  - Compile-time plugin composition (`CoreServicesPlugin`, `NavigationFeaturesPlugin`, `FeatureManagerPlugin`, `FeatureScreenBindings`) plus R8 release shrinking and `lint-baseline.xml`.
- **Boundary Invariants:**
  - Zero internet permissions (`android.permission.INTERNET` is forbidden).
  - Feature modules (`:feature:*`) stay isolated from one another and are wired together only at this composition root.

## Key Entry Points
| Symbol | Role | Source |
| :--- | :--- | :--- |
| `MainActivity` | Edge-to-edge Compose host & splash transition | [MainActivity.kt](src/main/java/com/example/contactexplorer/MainActivity.kt) |
| `ExplorerViewModel` | Unidirectional MVI state container & optimistic actions | [ExplorerViewModel.kt](src/main/java/com/example/contactexplorer/ExplorerViewModel.kt) |
| `ContactExplorerNavHost` | 4-tab navigation & screen routing | [NavigationGraph.kt](src/main/java/com/example/contactexplorer/ui/navigation/NavigationGraph.kt) |
| `ExplorerInCallService` | OS-bound `InCallService` for default dialer calls | [ExplorerInCallService.kt](src/main/java/com/example/contactexplorer/telecom/ExplorerInCallService.kt) |
| `CallRecordingService` | Foreground audio capture lifecycle service | [CallRecordingService.kt](src/main/java/com/example/contactexplorer/telecom/CallRecordingService.kt) |
| `CallRecordTileService` | Quick Settings `"Record Call"` tile | [CallRecordTileService.kt](src/main/java/com/example/contactexplorer/telecom/CallRecordTileService.kt) |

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
    :feature:ai[ai]:::android-feature
    :feature:appearance[appearance]:::android-feature
    :feature:calling[calling]:::android-feature
    :feature:groups[groups]:::android-feature
    :feature:search[search]:::android-feature
  end
  subgraph :core
    direction TB
    :core:api[api]:::android-library
    :core:contacts[contacts]:::android-library
    :core:database[database]:::android-library
    :core:permissions[permissions]:::android-library
    :core:plugin-api[plugin-api]:::android-library
    :core:plugin-registry[plugin-registry]:::android-library
  end
  :app[app]:::android-application

  :app -.-> :core:api
  :app -.-> :core:contacts
  :app -.-> :core:database
  :app -.-> :core:permissions
  :app -.-> :core:plugin-api
  :app -.-> :core:plugin-registry
  :app -.-> :feature:ai
  :app -.-> :feature:appearance
  :app -.-> :feature:calling
  :app -.-> :feature:groups
  :app -.-> :feature:search
  :core:contacts --> :core:api
  :core:database --> :core:api
  :core:plugin-api --> :core:api
  :core:plugin-registry --> :core:plugin-api
  :feature:ai --> :core:api
  :feature:ai --> :core:database
  :feature:ai --> :core:plugin-registry
  :feature:appearance --> :core:api
  :feature:appearance --> :core:plugin-registry
  :feature:calling --> :core:api
  :feature:calling --> :core:database
  :feature:calling --> :core:plugin-registry
  :feature:groups --> :core:api
  :feature:groups --> :core:database
  :feature:groups --> :core:plugin-registry
  :feature:search --> :core:plugin-registry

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
./gradlew :app:lintDebug :app:testDebugUnitTest :app:graphCheck
```
